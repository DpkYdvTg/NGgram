/*
 * This file is a part of NGgram, a fork of Telegram X
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.dpkydv.nggram.ghost;

import androidx.annotation.AnyThread;
import androidx.annotation.Nullable;

import com.dpkydv.nggram.NggramSettings;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Local last seen (AyuGram): people who hide their last seen show "last seen recently". NGgram remembers when it last
 * saw them active (online, typing, sending a message) and shows that time instead. Only on this device.
 */
public final class NggramLastSeen {
  private NggramLastSeen () { }

  private static final String PREFIX = "nggram_ls_";
  private static final Map<String, Integer> cache = new ConcurrentHashMap<>();
  /** Users whose status came hidden from the server and was replaced. */
  private static final Set<String> hidden = ConcurrentHashMap.newKeySet();

  public static void forgetAccount (int accountId) {
    String prefix = PREFIX + accountId + "_";
    com.dpkydv.nggram.NggramAccountData.removeKeys(cache.keySet(), prefix);
    com.dpkydv.nggram.NggramAccountData.removeKeys(hidden, prefix);
    com.dpkydv.nggram.NggramAccountData.removeKeys(persisted.keySet(), prefix);
  }

  private static String key (Tdlib tdlib, long userId) {
    return PREFIX + tdlib.id() + "_" + userId;
  }

  private static boolean isEnabled () {
    return NggramSettings.instance().saveLastSeen();
  }

  private static volatile boolean loaded;

  /** One prefix scan instead of a database read for every user status TDLib sends at startup. */
  private static void ensureLoaded () {
    if (loaded) {
      return;
    }
    synchronized (cache) {
      if (loaded) {
        return;
      }
      for (me.vkryl.leveldb.LevelDB.Entry entry : Settings.instance().pmc().find(PREFIX)) {
        cache.put(entry.key(), entry.asInt());
      }
      loaded = true;
    }
  }

  private static int get (Tdlib tdlib, long userId) {
    ensureLoaded();
    Integer value = cache.get(key(tdlib, userId));
    return value != null ? value : 0;
  }

  private static final Map<String, Integer> persisted = new ConcurrentHashMap<>();

  /** Returns true if the stored time moved forward. Written to disk at most once a minute per person. */
  private static boolean record (Tdlib tdlib, long userId, int time) {
    int old = get(tdlib, userId);
    if (time <= old) {
      return false;
    }
    String key = key(tdlib, userId);
    cache.put(key, time);
    Integer lastWritten = persisted.get(key);
    if (lastWritten == null || time - lastWritten >= 60) {
      persisted.put(key, time);
      Settings.instance().pmc().putInt(key, time);
    }
    return true;
  }

  private static int now () {
    return (int) (System.currentTimeMillis() / 1000L);
  }

  /** TDLib thread: a status from the server, replaced if it's hidden and NGgram saw the user active. */
  @AnyThread
  @Nullable
  public static TdApi.UserStatus onStatus (Tdlib tdlib, long userId, @Nullable TdApi.UserStatus status) {
    if (status == null || !isEnabled() || userId == tdlib.myUserId()) {
      return status;
    }
    switch (status.getConstructor()) {
      case TdApi.UserStatusOnline.CONSTRUCTOR:
        record(tdlib, userId, now());
        hidden.remove(key(tdlib, userId));
        return status;
      case TdApi.UserStatusRecently.CONSTRUCTOR:
      case TdApi.UserStatusLastWeek.CONSTRUCTOR:
      case TdApi.UserStatusLastMonth.CONSTRUCTOR: {
        int seen = get(tdlib, userId);
        // Only a time that fits what the server says: "recently" is the last 3 days (Telegram), "last week" 7, "last
        // month" 30. An older stored time (NGgram didn't see them since) would say "November" for someone online now.
        final int maxAge = status.getConstructor() == TdApi.UserStatusRecently.CONSTRUCTOR ? 3 * 86400 :
          status.getConstructor() == TdApi.UserStatusLastWeek.CONSTRUCTOR ? 7 * 86400 : 30 * 86400;
        if (seen > 0 && now() - seen <= maxAge) {
          hidden.add(key(tdlib, userId));
          return new TdApi.UserStatusOffline(seen);
        }
        return status;
      }
      default:
        hidden.remove(key(tdlib, userId));
        return status;
    }
  }

  /** TDLib thread: the user did something (sent a message, typed). Refreshes a replaced status. */
  @AnyThread
  public static void onActivity (Tdlib tdlib, @Nullable TdApi.MessageSender sender, int time) {
    if (!(sender instanceof TdApi.MessageSenderUser) || !isEnabled()) {
      return;
    }
    long userId = ((TdApi.MessageSenderUser) sender).userId;
    if (userId == tdlib.myUserId()) {
      return;
    }
    if (record(tdlib, userId, Math.min(time, now())) && hidden.contains(key(tdlib, userId))) {
      tdlib.nggramRefreshUserStatus(userId);
    }
  }

  public static void onActivity (Tdlib tdlib, long userId) {
    onActivity(tdlib, new TdApi.MessageSenderUser(userId), now());
  }
}
