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
package com.dpkydv.nggram.later;

import android.os.Build;
import android.text.InputFilter;
import android.text.InputType;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;

import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramR5Chat;
import com.dpkydv.nggram.appearance.NggramSnackbar;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.ChatsController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import tgx.td.ChatId;

/**
 * The presets sheet of Later (one builder for a message, a chat or several chats), its feedback, the Snoozed row's
 * menu, the in-chat notices and the notification permission. Expressive design: the M3E grouped sheet, snackbars with
 * Undo; classic: Telegram X's options sheet and toasts.
 */
public final class NggramLaterPicker {
  private NggramLaterPicker () { }

  private static final long MIN_AHEAD_MS = 30_000L;

  /** What the sheet is for: a message, or chats to snooze. */
  private static final class Target {
    final Tdlib tdlib;
    @Nullable final TdApi.Message message;
    final long[] chatIds;
    @Nullable final TdApi.ChatList chatList;
    @Nullable final Runnable after;
    @Nullable String note;

    Target (Tdlib tdlib, @Nullable TdApi.Message message, long[] chatIds, @Nullable TdApi.ChatList chatList, @Nullable Runnable after) {
      this.tdlib = tdlib;
      this.message = message;
      this.chatIds = chatIds;
      this.chatList = chatList;
      this.after = after;
    }

    boolean isMessage () {
      return message != null;
    }

    /** The record of the message, or of the one chat, if any (pending or due). */
    @Nullable
    NggramLaterRecord existing () {
      NggramLaterRecord r;
      if (message != null) {
        r = NggramLater.record(tdlib.id(), message.chatId, message.id);
      } else if (chatIds.length == 1) {
        r = NggramLater.record(tdlib.id(), chatIds[0], 0);
      } else {
        return null;
      }
      return r != null && (r.isPending() || r.isDue()) && r.isVisibleItem() ? r : null;
    }
  }

  // Entry points

  /** The message menu's "Remind me…". */
  public static void showForMessage (MessagesController m, TGMessage msg) {
    TdApi.Message message = msg.getMessage();
    if (message == null || message.id == 0) {
      return;
    }
    showSheet(m, new Target(m.tdlib(), message, new long[] {message.chatId}, null, null));
  }

  /** Snooze for one chat or several (selection mode). {@code after} runs once something was snoozed. */
  public static void showForChats (ViewController<?> c, Tdlib tdlib, long[] chatIds, @Nullable TdApi.ChatList chatList, @Nullable Runnable after) {
    if (chatIds.length == 0) {
      return;
    }
    showSheet(c, new Target(tdlib, null, chatIds, chatList, after));
  }

  /** "Unsnooze" from a chat's menu or the chat screen: back in the lists at once. */
  public static void unsnooze (ViewController<?> c, Tdlib tdlib, long chatId) {
    final String key = NggramLaterRecord.key(tdlib.id(), chatId, 0);
    final NggramLaterRecord previous = NggramLaterEngine.markDone(tdlib.id(), key);
    if (previous != null && !previous.isDone()) {
      feedbackUndo(c, Lang.getString(R.string.NggramLaterUnsnoozed), single(key), single(previous), tdlib.id(), false);
    }
  }

  // The sheet

  private static void showSheet (ViewController<?> c, Target t) {
    if (c == null || c.isDestroyed()) {
      return;
    }
    final Tdlib tdlib = t.tdlib;
    final long now = System.currentTimeMillis();
    final TimeZone tz = TimeZone.getDefault();
    final Locale locale = NggramLaterTimes.locale();
    final NggramLaterRecord existing = t.existing();
    final boolean oneChat = !t.isMessage() && t.chatIds.length == 1;

    // Title and the hint line: an item that exists (pending or due) titles the sheet, as its actions below are its own
    CharSequence title;
    if (existing != null) {
      title = sheetTitle(existing);
    } else if (t.isMessage()) {
      title = Lang.getString(R.string.NggramLaterSheetMessage);
    } else if (oneChat) {
      title = Lang.getString(R.string.NggramLaterSheetChat, tdlib.chatTitle(t.chatIds[0]));
    } else {
      title = Lang.getString(R.string.NggramLaterSheetChat, Lang.plural(R.string.xChats, t.chatIds.length));
    }
    StringBuilder info = new StringBuilder();
    if (t.isMessage()) {
      String preview = previewOf(tdlib, t.message);
      if (!preview.isEmpty()) {
        info.append(preview).append('\n');
      }
      String note = t.note != null ? t.note : existing != null ? existing.note : "";
      info.append(note.isEmpty() ? Lang.getString(R.string.NggramLaterHintLocal) : Lang.getString(R.string.NggramLaterNoteShown, note));
    } else {
      info.append(Lang.getString(R.string.NggramLaterHintHidden));
      int mode = NggramLater.wakeEarlyMode();
      if (mode == NggramLaterRecord.WAKE_TO_ME) {
        info.append(' ').append(Lang.getString(R.string.NggramLaterHintWakeToMe));
      } else if (mode == NggramLaterRecord.WAKE_ANY) {
        info.append(' ').append(Lang.getString(R.string.NggramLaterHintWakeAny));
      }
    }

    ViewController.Options.Builder b = new ViewController.Options.Builder()
      .title(title)
      .info(info.toString());

    // A: times
    if (t.isMessage()) {
      b.item(item(R.id.btn_nggramLaterP20m, Lang.getString(R.string.NggramLaterIn20Min), R.drawable.baseline_watch_later_24, false));
    }
    b.item(item(R.id.btn_nggramLaterP1h, Lang.getString(R.string.NggramLaterIn1Hour), R.drawable.baseline_watch_later_24, false));
    final long tonight = NggramLaterTimes.tonight(now, tz, locale);
    if (tonight != 0) {
      b.item(item(R.id.btn_nggramLaterPTonight, Lang.getString(R.string.NggramLaterTonight, NggramLaterTimes.time(tonight)), R.drawable.baseline_brightness_2_24, false));
    }
    final long morning = NggramLaterTimes.tomorrowMorning(now, tz, locale);
    b.item(item(R.id.btn_nggramLaterPTomorrow, Lang.getString(NggramLaterTimes.isEarlyMorning(now, tz, locale) ? R.string.NggramLaterThisMorning : R.string.NggramLaterTomorrow, NggramLaterTimes.time(morning)), R.drawable.baseline_access_time_24, false));
    final long nextWeek = NggramLaterTimes.nextWeek(now, tz, locale);
    b.item(item(R.id.btn_nggramLaterPNextWeek, Lang.getString(R.string.NggramLaterNextWeek, NggramLaterTimes.weekday(nextWeek) + " " + NggramLaterTimes.time(nextWeek)), R.drawable.baseline_schedule_24, false));

    // B: conditions
    List<ViewController.OptionItem> conditions = new ArrayList<>(3);
    if (!t.isMessage()) {
      int untilRes = untilLabel(tdlib, t.chatIds);
      if (untilRes != 0) {
        conditions.add(item(R.id.btn_nggramLaterPUntil, Lang.getString(untilRes), R.drawable.baseline_reply_24, false));
      }
    } else if (canFollowUp(tdlib, t.message)) {
      if (org.thunderdog.challegram.BuildConfig.DEBUG) {
        // Debug builds: the follow-up's device test without waiting a day or changing the clock
        conditions.add(item(R.id.btn_nggramLaterPNoReply2m, Lang.getString(R.string.NggramLaterNoReply2m), R.drawable.baseline_reply_24, false));
      }
      conditions.add(item(R.id.btn_nggramLaterPNoReply1d, Lang.getString(R.string.NggramLaterNoReply1d), R.drawable.baseline_reply_24, false));
      conditions.add(item(R.id.btn_nggramLaterPNoReply3d, Lang.getString(R.string.NggramLaterNoReply3d), R.drawable.baseline_reply_24, false));
      conditions.add(item(R.id.btn_nggramLaterPNoReply1w, Lang.getString(R.string.NggramLaterNoReply1w), R.drawable.baseline_reply_24, false));
    }
    if (!conditions.isEmpty()) {
      b.item(ViewController.OptionItem.SEPARATOR);
      for (ViewController.OptionItem item : conditions) {
        b.item(item);
      }
    }

    // C: any time, a note
    b.item(ViewController.OptionItem.SEPARATOR);
    b.item(item(R.id.btn_nggramLaterPCustom, Lang.getString(R.string.NggramLaterCustom), R.drawable.baseline_date_range_24, false));
    if (t.isMessage() && existing == null) {
      b.item(item(R.id.btn_nggramLaterPNote, Lang.getString(R.string.NggramLaterAddNote), R.drawable.baseline_create_24, false));
    }

    // D: the record that exists
    if (existing != null) {
      b.item(ViewController.OptionItem.SEPARATOR);
      b.item(item(R.id.btn_nggramLaterPEditNote, Lang.getString(R.string.NggramLaterEditNote), R.drawable.baseline_create_24, false));
      if (existing.isDue()) {
        b.item(item(R.id.btn_nggramLaterPMarkDone, Lang.getString(R.string.NggramLaterMarkDone), R.drawable.baseline_check_circle_24, false));
      }
      if (!existing.isSnooze() || existing.isPending()) {
        // A woken chat is back already: Mark as done covers it
        b.item(item(R.id.btn_nggramLaterPCancel, Lang.getString(existing.isSnooze() ? R.string.NggramLaterUnsnooze : R.string.NggramLaterCancelReminder), existing.isSnooze() ? R.drawable.baseline_notifications_24 : R.drawable.baseline_delete_24, true));
      }
    }
    b.cancelItem();

    c.showOptions(b.build(), (view, id) -> {
      onSheetItem(c, t, existing, id, tonight, morning, nextWeek);
      return true;
    });
  }

  private static ViewController.OptionItem item (int id, String name, int icon, boolean red) {
    return new ViewController.OptionItem(id, name, red ? ViewController.OptionColor.RED : ViewController.OptionColor.NORMAL, icon);
  }

  private static void onSheetItem (ViewController<?> c, Target t, @Nullable NggramLaterRecord existing, int id, long tonight, long morning, long nextWeek) {
    if (c.isDestroyed()) {
      return;
    }
    final long now = System.currentTimeMillis();
    if (id == R.id.btn_nggramLaterP20m) {
      apply(c, t, NggramLaterTimes.in20Minutes(now), NggramLaterRecord.KIND_REMIND);
    } else if (id == R.id.btn_nggramLaterP1h) {
      apply(c, t, NggramLaterTimes.in1Hour(now), NggramLaterRecord.KIND_REMIND);
    } else if (id == R.id.btn_nggramLaterPTonight) {
      apply(c, t, tonight, NggramLaterRecord.KIND_REMIND);
    } else if (id == R.id.btn_nggramLaterPTomorrow) {
      apply(c, t, morning, NggramLaterRecord.KIND_REMIND);
    } else if (id == R.id.btn_nggramLaterPNextWeek) {
      apply(c, t, nextWeek, NggramLaterRecord.KIND_REMIND);
    } else if (id == R.id.btn_nggramLaterPUntil) {
      apply(c, t, 0, NggramLaterRecord.KIND_SNOOZE_UNTIL);
    } else if (id == R.id.btn_nggramLaterPNoReply2m) {
      apply(c, t, NggramLaterTimes.ceilToMinute(now + 2 * NggramLaterTimes.MINUTE), NggramLaterRecord.KIND_FOLLOWUP);
    } else if (id == R.id.btn_nggramLaterPNoReply1d) {
      apply(c, t, NggramLaterTimes.ceilToMinute(now + NggramLaterTimes.DAY), NggramLaterRecord.KIND_FOLLOWUP);
    } else if (id == R.id.btn_nggramLaterPNoReply3d) {
      apply(c, t, NggramLaterTimes.ceilToMinute(now + 3 * NggramLaterTimes.DAY), NggramLaterRecord.KIND_FOLLOWUP);
    } else if (id == R.id.btn_nggramLaterPNoReply1w) {
      apply(c, t, NggramLaterTimes.ceilToMinute(now + NggramLaterTimes.WEEK), NggramLaterRecord.KIND_FOLLOWUP);
    } else if (id == R.id.btn_nggramLaterPCustom) {
      pickTime(c, wakeAt -> apply(c, t, wakeAt, NggramLaterRecord.KIND_REMIND));
    } else if (id == R.id.btn_nggramLaterPNote) {
      askNote(c, t.note, note -> {
        t.note = note;
        showSheet(c, t); // the same sheet again, the note in its hint line
      });
    } else if (id == R.id.btn_nggramLaterPEditNote && existing != null) {
      editNote(c, t.tdlib.id(), existing.key);
    } else if (id == R.id.btn_nggramLaterPMarkDone && existing != null) {
      markDone(c, t.tdlib.id(), existing.key);
    } else if (id == R.id.btn_nggramLaterPCancel && existing != null) {
      if (existing.isSnooze()) {
        unsnooze(c, t.tdlib, existing.chatId);
      } else {
        delete(c, t.tdlib.id(), existing.key);
      }
    }
  }

  /** Saves the choice: a reminder or follow-up of the message, or the chats' snooze (wakeAt 0: until). */
  private static void apply (ViewController<?> c, Target t, long wakeAt, int kind) {
    final Tdlib tdlib = t.tdlib;
    final int accountId = tdlib.id();
    if (t.isMessage()) {
      final TdApi.Message message = t.message;
      final String key = NggramLaterRecord.key(accountId, message.chatId, message.id);
      final NggramLaterRecord previous = NggramLaterEngine.remind(tdlib, message, kind, wakeAt, t.note);
      String when = NggramLaterTimes.formatWake(wakeAt);
      String text = kind == NggramLaterRecord.KIND_FOLLOWUP ? Lang.getString(R.string.NggramLaterFollowUpSet, when) : Lang.getString(R.string.NggramLaterSetFor, when);
      feedbackUndo(c, text, single(key), single(previous), accountId, true);
    } else {
      List<Long> allowed = new ArrayList<>(t.chatIds.length);
      int skipped = 0, skippedSelf = 0;
      for (long chatId : t.chatIds) {
        if (!NggramLater.canSnooze(tdlib, tdlib.chat(chatId), t.chatList)) {
          skipped++;
        } else if (kind == NggramLaterRecord.KIND_SNOOZE_UNTIL && tdlib.isSelfChat(chatId)) {
          // "Until they write to me" never comes in Saved Messages: it would stay hidden
          skippedSelf++;
        } else {
          allowed.add(chatId);
        }
      }
      if (allowed.isEmpty()) {
        UI.showToast(skipped == 0 && skippedSelf > 0 ? R.string.NggramLaterSelfNo : R.string.NggramLaterCommunityNo, Toast.LENGTH_SHORT);
        return;
      }
      long[] chatIds = new long[allowed.size()];
      List<String> keys = new ArrayList<>(chatIds.length);
      for (int i = 0; i < chatIds.length; i++) {
        chatIds[i] = allowed.get(i);
        keys.add(NggramLaterRecord.key(accountId, chatIds[i], 0));
      }
      final List<NggramLaterRecord> previous = NggramLaterEngine.snoozeChats(tdlib, chatIds, kind == NggramLaterRecord.KIND_SNOOZE_UNTIL ? 0 : wakeAt, null);
      String text;
      if (chatIds.length == 1) {
        text = snoozedText(tdlib, chatIds[0], kind == NggramLaterRecord.KIND_SNOOZE_UNTIL ? 0 : wakeAt);
      } else if (kind == NggramLaterRecord.KIND_SNOOZE_UNTIL) {
        text = Lang.getString(R.string.NggramLaterXChatsSnoozedUntil, Lang.plural(R.string.xChats, chatIds.length));
      } else {
        text = Lang.getString(R.string.NggramLaterXChatsSnoozed, Lang.plural(R.string.xChats, chatIds.length), NggramLaterTimes.formatWake(wakeAt));
      }
      String skipNote = skipped > 0 ? Lang.getString(R.string.NggramLaterCommunityNo) : null;
      if (skippedSelf > 0) {
        skipNote = skipNote != null ? skipNote + " · " + Lang.getString(R.string.NggramLaterSelfNo) : Lang.getString(R.string.NggramLaterSelfNo);
      }
      if (skipNote != null) {
        if (NggramExpressive.isEnabled()) {
          text = text + " · " + skipNote; // one snackbar: a second one would replace this one and drop its Undo
        } else {
          UI.showToast(skipNote, Toast.LENGTH_SHORT); // system toasts queue
        }
      }
      feedbackUndo(c, text, keys, previous, accountId, true);
      if (t.after != null) {
        t.after.run();
      }
    }
    haptic(c);
    ensureNotificationPermission(c);
  }

  /** "Snoozed until Tue, 9:00", or the until wording of the chat's kind. */
  static String snoozedText (Tdlib tdlib, long chatId, long wakeAt) {
    if (wakeAt != 0) {
      return Lang.getString(R.string.NggramLaterSnoozedUntil, NggramLaterTimes.formatWake(wakeAt));
    }
    if (ChatId.isUserChat(chatId)) {
      return Lang.getString(R.string.NggramLaterSnoozedUntilReply);
    }
    return Lang.getString(NggramLater.isChannel(tdlib, chatId) ? R.string.NggramLaterSnoozedUntilPost : R.string.NggramLaterSnoozedUntilMention);
  }

  /** The "until" preset of the chats, or 0 (Saved Messages only). */
  private static int untilLabel (Tdlib tdlib, long[] chatIds) {
    if (chatIds.length > 1) {
      for (long chatId : chatIds) {
        if (!tdlib.isSelfChat(chatId)) {
          return R.string.NggramLaterUntilWrite;
        }
      }
      return 0;
    }
    long chatId = chatIds[0];
    if (tdlib.isSelfChat(chatId)) {
      return 0;
    }
    if (ChatId.isUserChat(chatId)) {
      return R.string.NggramLaterUntilReply;
    }
    return NggramLater.isChannel(tdlib, chatId) ? R.string.NggramLaterUntilPost : R.string.NggramLaterUntilMention;
  }

  /** Your own sent message in a private chat or a group: not channels, Saved Messages or secret chats. */
  private static boolean canFollowUp (Tdlib tdlib, @Nullable TdApi.Message message) {
    if (message == null || !message.isOutgoing || message.sendingState != null || message.schedulingState != null) {
      return false;
    }
    long chatId = message.chatId;
    return !ChatId.isSecret(chatId) && !tdlib.isSelfChat(chatId) && !NggramLater.isChannel(tdlib, chatId);
  }

  private static String previewOf (Tdlib tdlib, TdApi.Message message) {
    if (ChatId.isSecret(message.chatId)) {
      return "";
    }
    try {
      String text = org.thunderdog.challegram.data.ContentPreview.getChatListPreview(tdlib, message.chatId, message, true).buildText(false);
      return text != null ? text.replace('\n', ' ') : "";
    } catch (Throwable t) {
      return "";
    }
  }

  /** "Reminder · Tue, 9:00", "Follow-up · Fri, 10:00" or "Snoozed until Tue, 9:00". */
  static String recordTitle (NggramLaterRecord r) {
    if (r.isSnooze()) {
      return r.isTimed() ? Lang.getString(R.string.NggramLaterSnoozedUntil, NggramLaterTimes.formatWake(r.wakeAt)) : untilText(r);
    }
    String when = NggramLaterTimes.formatWake(r.wakeAt);
    return Lang.getString(r.kind == NggramLaterRecord.KIND_FOLLOWUP ? R.string.NggramLaterFollowUpAt : R.string.NggramLaterReminderAt, when);
  }

  /**
   * The sheet's title for an item that exists: {@link #recordTitle}, with "Due · " in front once it came due, as Later's
   * classic rows. A woken chat says why it is back instead of the snooze it no longer is.
   */
  private static String sheetTitle (NggramLaterRecord r) {
    if (!r.isDue()) {
      return recordTitle(r);
    }
    String what;
    if (r.isSnooze()) {
      what = Lang.getString(r.doneReason == NggramLaterRecord.DONE_WOKE ? R.string.NggramLaterDoneWoke : R.string.NggramLaterNotifBack);
    } else {
      what = recordTitle(r);
    }
    return Lang.getString(R.string.NggramLaterBadgeDue) + " · " + what;
  }

  /** "Until they reply", "Until I'm mentioned or replied to" or "Until a new post". */
  static String untilText (NggramLaterRecord r) {
    if (ChatId.isUserChat(r.chatId)) {
      return Lang.getString(R.string.NggramLaterUntilReply);
    }
    return Lang.getString(r.wakeMode == NggramLaterRecord.WAKE_ANY ? R.string.NggramLaterUntilPost : R.string.NggramLaterUntilMention);
  }

  // Steps

  public interface TimeCallback {
    void onTime (long wakeAt);
  }

  /** Telegram X's date and time picker (the M3 dialogs with Expressive design), then a check for a time ahead. */
  static void pickTime (ViewController<?> c, TimeCallback callback) {
    c.showDateTimePicker(Lang.getString(R.string.SendReminder), R.string.RemindTodayAt, R.string.RemindTomorrowAt, R.string.RemindDateAt, millis -> {
      // The M3 picker checks against the server's clock: the device's decides here
      if (millis < System.currentTimeMillis() + MIN_AHEAD_MS) {
        UI.showToast(R.string.NggramLaterPastTime, Toast.LENGTH_SHORT);
        return;
      }
      callback.onTime(millis);
    }, null);
  }

  public interface NoteCallback {
    void onNote (String note);
  }

  /** "Add note": sentence capitals, at most 200 characters. */
  static void askNote (ViewController<?> c, @Nullable String current, NoteCallback callback) {
    org.thunderdog.challegram.widget.MaterialEditTextGroup input = c.openInputAlert(Lang.getString(R.string.NggramLaterNoteTitle), Lang.getString(R.string.NggramLaterNoteHint), R.string.Save, R.string.Cancel,
      current, (inputView, result) -> {
        callback.onNote(result.trim());
        return true;
      }, true);
    if (input != null) {
      input.getEditText().setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
      input.getEditText().setFilters(new InputFilter[] {new InputFilter.LengthFilter(NggramLaterRecord.NOTE_MAX_LENGTH)});
    }
  }

  static void editNote (ViewController<?> c, int accountId, String key) {
    NggramLaterRecord r = NggramLaterEngine.current(accountId, key);
    if (r == null) {
      return;
    }
    askNote(c, r.note, note -> NggramLaterEngine.setNote(accountId, key, note));
  }

  static void markDone (ViewController<?> c, int accountId, String key) {
    NggramLaterRecord previous = NggramLaterEngine.markDone(accountId, key);
    if (previous != null && !previous.isDone()) {
      feedbackUndo(c, Lang.getString(R.string.NggramLaterMarkedDone), single(key), single(previous), accountId, false);
    }
  }

  static void delete (ViewController<?> c, int accountId, String key) {
    NggramLaterRecord previous = NggramLaterEngine.delete(accountId, key);
    if (previous != null) {
      feedbackUndo(c, Lang.getString(R.string.NggramLaterDeleted), single(key), single(previous), accountId, false);
    }
  }

  /** A new time for an existing record (Change time, Snooze again, Remind again): back to pending at it. */
  static void showReschedule (ViewController<?> c, Tdlib tdlib, NggramLaterRecord r) {
    final long now = System.currentTimeMillis();
    final TimeZone tz = TimeZone.getDefault();
    final Locale locale = NggramLaterTimes.locale();
    final long tonight = NggramLaterTimes.tonight(now, tz, locale);
    final long morning = NggramLaterTimes.tomorrowMorning(now, tz, locale);
    final long nextWeek = NggramLaterTimes.nextWeek(now, tz, locale);
    ViewController.Options.Builder b = new ViewController.Options.Builder()
      .title(r.title.isEmpty() ? tdlib.chatTitle(r.chatId) : r.title)
      .info(r.isTimed() ? recordTitle(r) : null);
    if (!r.isSnooze()) {
      b.item(item(R.id.btn_nggramLaterP20m, Lang.getString(R.string.NggramLaterIn20Min), R.drawable.baseline_watch_later_24, false));
    }
    b.item(item(R.id.btn_nggramLaterP1h, Lang.getString(R.string.NggramLaterIn1Hour), R.drawable.baseline_watch_later_24, false));
    if (tonight != 0) {
      b.item(item(R.id.btn_nggramLaterPTonight, Lang.getString(R.string.NggramLaterTonight, NggramLaterTimes.time(tonight)), R.drawable.baseline_brightness_2_24, false));
    }
    b.item(item(R.id.btn_nggramLaterPTomorrow, Lang.getString(NggramLaterTimes.isEarlyMorning(now, tz, locale) ? R.string.NggramLaterThisMorning : R.string.NggramLaterTomorrow, NggramLaterTimes.time(morning)), R.drawable.baseline_access_time_24, false));
    b.item(item(R.id.btn_nggramLaterPNextWeek, Lang.getString(R.string.NggramLaterNextWeek, NggramLaterTimes.weekday(nextWeek) + " " + NggramLaterTimes.time(nextWeek)), R.drawable.baseline_schedule_24, false));
    // The until wording of the chat's kind (the stored wake rule may be a timed snooze's)
    final int untilRes = r.isSnooze() ? untilLabel(tdlib, new long[] {r.chatId}) : 0;
    if (untilRes != 0) {
      b.item(ViewController.OptionItem.SEPARATOR);
      b.item(item(R.id.btn_nggramLaterPUntil, Lang.getString(untilRes), R.drawable.baseline_reply_24, false));
    }
    b.item(ViewController.OptionItem.SEPARATOR);
    b.item(item(R.id.btn_nggramLaterPCustom, Lang.getString(R.string.NggramLaterCustom), R.drawable.baseline_date_range_24, false));
    b.cancelItem();
    final int accountId = tdlib.id();
    final String key = r.key;
    c.showOptions(b.build(), (view, id) -> {
      long at = 0;
      boolean until = false;
      long nowTap = System.currentTimeMillis();
      if (id == R.id.btn_nggramLaterP20m) {
        at = NggramLaterTimes.in20Minutes(nowTap);
      } else if (id == R.id.btn_nggramLaterP1h) {
        at = NggramLaterTimes.in1Hour(nowTap);
      } else if (id == R.id.btn_nggramLaterPTonight) {
        at = tonight;
      } else if (id == R.id.btn_nggramLaterPTomorrow) {
        at = morning;
      } else if (id == R.id.btn_nggramLaterPNextWeek) {
        at = nextWeek;
      } else if (id == R.id.btn_nggramLaterPUntil) {
        until = true;
      } else if (id == R.id.btn_nggramLaterPCustom) {
        pickTime(c, wakeAt -> reschedule(c, accountId, key, wakeAt));
        return true;
      }
      if (at != 0 || until) {
        reschedule(c, accountId, key, at);
      }
      return true;
    });
  }

  private static void reschedule (ViewController<?> c, int accountId, String key, long wakeAt) {
    NggramLaterRecord previous = NggramLaterEngine.reschedule(accountId, key, wakeAt);
    if (previous == null) {
      return;
    }
    NggramLaterRecord now = NggramLaterEngine.current(accountId, key);
    feedbackUndo(c, now != null ? recordTitle(now) : Lang.getString(R.string.NggramLater), single(key), single(previous), accountId, true);
    haptic(c);
  }

  // Feedback

  private static <T> List<T> single (T value) {
    List<T> list = new ArrayList<>(1);
    list.add(value);
    return list;
  }

  /**
   * Expressive design: a snackbar whose Undo puts back exactly what was there (or nothing). Classic: a toast with
   * " · Find it in Later" when it was a new item, and no Undo.
   */
  private static void feedbackUndo (ViewController<?> c, String text, List<String> keys, List<NggramLaterRecord> previous, int accountId, boolean pointToLater) {
    Runnable undo = () -> NggramLaterEngine.restore(accountId, keys, previous);
    if (!NggramSnackbar.showUndo(text, undo)) {
      UI.showToast(pointToLater && !NggramExpressive.isEnabled() ? text + Lang.getString(R.string.NggramLaterFindInLater) : text, Toast.LENGTH_SHORT);
    }
  }

  private static void haptic (ViewController<?> c) {
    com.dpkydv.nggram.NggramHaptics.confirm(c.getValue()); // a tap before Android 11
  }

  // In the chat

  /** A due reminder or follow-up in the chat on screen: "Reminder: …" with Done (Expressive) or a toast. UI thread. */
  static void showInChat (Tdlib tdlib, NggramLaterRecord r) {
    String about = !r.note.isEmpty() ? r.note : !r.preview.isEmpty() ? r.preview : Lang.getString(R.string.NggramLaterNotifGeneric);
    String text = Lang.getString(R.string.NggramLaterInChatReminder, about);
    final int accountId = r.accountId;
    final String key = r.key;
    if (!NggramSnackbar.show(text, Toast.LENGTH_LONG, Lang.getString(R.string.NggramLaterNotifDone), () -> NggramLaterEngine.markDone(accountId, key))) {
      UI.showToast(text, Toast.LENGTH_LONG);
    }
  }

  /** Opening a snoozed chat: "Snoozed until …" with Unsnooze (Expressive) or a toast. UI thread. */
  static void showSnoozedInChat (MessagesController c, NggramLaterRecord r) {
    String text = r.isTimed() ? Lang.getString(R.string.NggramLaterSnoozedUntil, NggramLaterTimes.formatWake(r.wakeAt)) : snoozedText(c.tdlib(), r.chatId, 0);
    final Tdlib tdlib = c.tdlib();
    final long chatId = r.chatId;
    if (!NggramSnackbar.show(text, Toast.LENGTH_LONG, Lang.getString(R.string.NggramLaterUnsnooze), () -> unsnooze(c, tdlib, chatId))) {
      UI.showToast(text, Toast.LENGTH_SHORT);
    }
  }

  // The Snoozed row's long press

  public static void showSnoozedRowMenu (ChatsController c, View anchor, TdApi.ChatList chatList) {
    final Tdlib tdlib = c.tdlib();
    Runnable wakeAll = () -> NggramLaterEngine.wakeAllNow(tdlib, chatList);
    Runnable hide = () -> {
      NggramLater.setShowRow(false);
      if (!NggramSnackbar.showUndo(Lang.getString(R.string.NggramLaterRowHidden), () -> NggramLater.setShowRow(true))) {
        UI.showToast(R.string.NggramLaterRowHiddenHint, Toast.LENGTH_LONG);
      }
    };
    if (NggramExpressive.isEnabled()) {
      List<NggramR5Chat.MenuEntry> entries = new ArrayList<>(2);
      entries.add(new NggramR5Chat.MenuEntry(R.id.btn_nggramLaterRowWakeAll, Lang.getString(R.string.NggramLaterRowWakeAll), R.drawable.baseline_notifications_active_24, wakeAll));
      entries.add(new NggramR5Chat.MenuEntry(R.id.btn_nggramLaterRowHide, Lang.getString(R.string.NggramLaterRowHide), R.drawable.baseline_close_24, hide));
      NggramR5Chat.showMenu(anchor, c.getThemeListeners(), entries);
      return;
    }
    c.showOptions(null,
      new int[] {R.id.btn_nggramLaterRowWakeAll, R.id.btn_nggramLaterRowHide, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.NggramLaterRowWakeAll), Lang.getString(R.string.NggramLaterRowHide), Lang.getString(R.string.Cancel)},
      null,
      new int[] {R.drawable.baseline_notifications_active_24, R.drawable.baseline_close_24, R.drawable.baseline_cancel_24},
      (view, id) -> {
        if (id == R.id.btn_nggramLaterRowWakeAll) {
          wakeAll.run();
        } else if (id == R.id.btn_nggramLaterRowHide) {
          hide.run();
        }
        return true;
      });
  }

  // Notification permission (Android 13+), asked once; the item is saved either way

  static void ensureNotificationPermission (ViewController<?> c) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || c.isDestroyed()) {
      return;
    }
    if (NotificationManagerCompat.from(c.context()).areNotificationsEnabled()) {
      return;
    }
    if (Settings.instance().getBoolean(NggramLater.KEY_NOTIF_ASKED, false)) {
      return;
    }
    Settings.instance().putBoolean(NggramLater.KEY_NOTIF_ASKED, true);
    boolean asked = c.context().permissions().requestPostNotifications(granted -> {
      if (!granted && !c.isDestroyed()) {
        showNotificationPrompt(c);
      }
    });
    if (!asked) {
      showNotificationPrompt(c);
    }
  }

  static void showNotificationPrompt (ViewController<?> c) {
    Runnable open = () -> NggramLaterNotifications.openAppNotificationSettings(c.context());
    String headline = Lang.getString(R.string.NggramLaterNotifPromptTitle);
    String reason = Lang.getString(R.string.NggramLaterNotifPromptReason);
    if (!com.dpkydv.nggram.appearance.NggramR6B1Prompts.showSettingsPrompt(c, R.drawable.baseline_notifications_24, headline, reason, open)) {
      c.openAlert(R.string.NggramLaterNotifPromptTitle, reason, (dialog, which) -> open.run(), true);
    }
  }

}
