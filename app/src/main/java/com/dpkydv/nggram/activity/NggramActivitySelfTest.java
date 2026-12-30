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
package com.dpkydv.nggram.activity;

import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import org.drinkless.tdlib.TdApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Debug builds only: run once on the store thread when the store opens, logged under NGgramActivity. Checks the
 * classifier, the flood wait parsing and backoff, and the state machine on an in-memory database. (The app has no
 * unit test source set.)
 */
final class NggramActivitySelfTest {
  private NggramActivitySelfTest () { }

  private static final String TAG = NggramActivityStore.TAG;
  private static boolean ran;
  private static int failures;

  static void run (NggramActivityStore store) {
    if (ran) {
      return;
    }
    ran = true;
    failures = 0;
    classifier();
    flood();
    stateMachine();
    if (failures == 0) {
      Log.i(TAG, "Self test passed");
    } else {
      Log.e(TAG, "Self test: " + failures + " failed");
    }
  }

  private static void check (boolean ok, String what) {
    if (!ok) {
      failures++;
      Log.e(TAG, "Self test failed: " + what);
    }
  }

  // Classifier

  private static final long ME = 1000L, OTHER = 2000L, CHAT = -100123L, CHAT_2 = -100124L;

  private static TdApi.Message message (long id, String text, TdApi.TextEntity[] entities, boolean flagged, TdApi.MessageReplyTo replyTo, boolean outgoing) {
    TdApi.Message m = new TdApi.Message();
    m.id = id;
    m.chatId = CHAT;
    m.senderId = new TdApi.MessageSenderUser(OTHER);
    m.isOutgoing = outgoing;
    m.containsUnreadMention = flagged;
    m.replyTo = replyTo;
    m.content = new TdApi.MessageText(new TdApi.FormattedText(text, entities != null ? entities : new TdApi.TextEntity[0]), null, null);
    return m;
  }

  private static TdApi.MessageReplyToMessage replyTo (long chatId, long messageId) {
    TdApi.MessageReplyToMessage r = new TdApi.MessageReplyToMessage();
    r.chatId = chatId;
    r.messageId = messageId;
    return r;
  }

  private static void classifier () {
    String[] usernames = {"Deepak"};
    // A mention by name
    TdApi.Message m = message(1, "hi Deepak", new TdApi.TextEntity[] {new TdApi.TextEntity(3, 5, new TdApi.TextEntityTypeMentionName(ME))}, true, null, false);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == NggramActivityItem.KIND_MENTION, "mention name");
    // An @username in another case
    m = message(2, "@deepak look", new TdApi.TextEntity[] {new TdApi.TextEntity(0, 6, new TdApi.TextEntityTypeMention())}, true, null, false);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == NggramActivityItem.KIND_MENTION, "mention username case");
    int[] span = NggramActivityClassifier.findMentionSpan(((TdApi.MessageText) m.content).text, ME, usernames);
    check(span != null && span[0] == 0 && span[1] == 6, "mention span");
    // Someone else's username is no mention
    m = message(3, "@other look", new TdApi.TextEntity[] {new TdApi.TextEntity(0, 6, new TdApi.TextEntityTypeMention())}, false, null, false);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == 0, "other username");
    // A reply that also mentions you
    m = message(4, "@Deepak yes", new TdApi.TextEntity[] {new TdApi.TextEntity(0, 6, new TdApi.TextEntityTypeMention())}, true, replyTo(CHAT, 77), false);
    int r = NggramActivityClassifier.classify(m, ME, usernames, false);
    check(NggramActivityClassifier.kindOf(r) == NggramActivityItem.KIND_MENTION && (NggramActivityClassifier.flagsOf(r) & NggramActivityItem.FLAG_ALSO_REPLY) != 0, "reply and mention");
    // A flagged reply without an entity
    m = message(5, "yes", null, true, replyTo(0, 77), false);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == NggramActivityItem.KIND_REPLY, "flagged reply");
    // Flagged without an entity or a reply: a mention by name or an old username
    m = message(6, "hey you", null, true, null, false);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == NggramActivityItem.KIND_MENTION, "flagged mention");
    // A reply to another chat (a quote from elsewhere), not flagged
    m = message(7, "look", null, false, replyTo(-100999L, 5), false);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == 0, "external reply");
    // Your own message
    m = message(8, "@Deepak", new TdApi.TextEntity[] {new TdApi.TextEntity(0, 6, new TdApi.TextEntityTypeMention())}, true, null, true);
    check(NggramActivityClassifier.classify(m, ME, usernames, false) == 0, "outgoing");
    // A search result counts as flagged
    m = message(9, "ok", null, false, replyTo(CHAT, 77), false);
    check(NggramActivityClassifier.classify(m, ME, usernames, true) == NggramActivityItem.KIND_REPLY, "search reply");
    // Spoilers are masked, the length is capped without cutting a pair
    TdApi.FormattedText spoiler = new TdApi.FormattedText("ab secret", new TdApi.TextEntity[] {new TdApi.TextEntity(3, 6, new TdApi.TextEntityTypeSpoiler())});
    String masked = NggramActivityClassifier.snapshotText(spoiler, 300);
    check(masked != null && !masked.contains("secret") && masked.startsWith("ab "), "spoiler masked");
    check("e:\u2764".equals(NggramActivityClassifier.reactionKey(new TdApi.ReactionTypeEmoji("\u2764"))), "reaction key");
    check(NggramActivityClassifier.decodeSender(NggramActivityClassifier.encodeSender(new TdApi.MessageSenderChat(CHAT))) instanceof TdApi.MessageSenderChat, "sender chat");
  }

  // Flood waits

  private static void flood () {
    check(NggramActivityClassifier.retryAfterSeconds(new TdApi.Error(429, "Too Many Requests: retry after 1200")) == 1200, "retry after, no cap");
    check(NggramActivityClassifier.retryAfterSeconds(new TdApi.Error(420, "FLOOD_WAIT_45")) == 45, "flood wait");
    check(NggramActivityClassifier.retryAfterSeconds(new TdApi.Error(400, "CHANNEL_PRIVATE")) == -1, "not a flood");
    check(NggramActivityClassifier.nextBackoffMs(10_000L, 1) == 60_000L, "backoff floor");
    check(NggramActivityClassifier.nextBackoffMs(100_000L, 1) == 120_000L, "backoff 1.2");
    check(NggramActivityClassifier.nextBackoffMs(100_000L, 2) == 240_000L, "backoff doubles");
    check(NggramActivityClassifier.nextBackoffMs(100_000L, 30) == NggramActivityClassifier.MAX_BACKOFF_MS, "backoff cap");
  }

  // State machine

  private static final int ACCOUNT = 0;

  private static NggramActivityStore.Snapshot snapshot (long messageId, int kind, int state, int date) {
    NggramActivityStore.Snapshot s = new NggramActivityStore.Snapshot();
    s.accountId = ACCOUNT;
    s.chatId = CHAT;
    s.messageId = messageId;
    s.kind = kind;
    s.state = state;
    s.messageDate = date;
    s.eventDate = date;
    s.text = "text " + messageId;
    return s;
  }

  private static int state (SQLiteDatabase db, long messageId, int kind) {
    return NggramActivityStore.stateOf(db, ACCOUNT, CHAT, messageId, kind);
  }

  private static NggramActivityStore.Reactions reactions (long messageId, int source, long... senders) {
    NggramActivityStore.Reactions r = new NggramActivityStore.Reactions();
    r.accountId = ACCOUNT;
    r.chatId = CHAT;
    r.messageId = messageId;
    r.source = source;
    r.messageDate = (int) NggramActivityStore.nowSeconds();
    for (long sender : senders) {
      r.reactors.add(new NggramActivityItem.Reactor(sender, "e:x", false, 0));
    }
    return r;
  }

  private static void stateMachine () {
    SQLiteDatabase db = null;
    try {
      db = SQLiteDatabase.create(null);
      NggramActivityStore.createSchema(db);
      final int now = (int) NggramActivityStore.nowSeconds();
      final int M = NggramActivityItem.KIND_MENTION, REACTION = NggramActivityItem.KIND_REACTION;

      // New, then read: Read; a later New upsert stays Read
      NggramActivityStore.upsert(db, snapshot(1, M, NggramActivityItem.STATE_NEW, now));
      check(state(db, 1, M) == NggramActivityItem.STATE_NEW, "insert new");
      NggramActivityStore.markRead(db, ACCOUNT, CHAT, 1, NggramActivityItem.MASK_MENTION_GROUP, false);
      check(state(db, 1, M) == NggramActivityItem.STATE_READ, "mark read");
      NggramActivityStore.upsert(db, snapshot(1, M, NggramActivityItem.STATE_NEW, now));
      check(state(db, 1, M) == NggramActivityItem.STATE_READ, "upsert keeps read");

      // A message is one item: a reply after a mention of the same message joins it
      NggramActivityStore.upsert(db, snapshot(1, NggramActivityItem.KIND_REPLY, NggramActivityItem.STATE_NEW, now));
      check(state(db, 1, NggramActivityItem.KIND_REPLY) == -1, "one item per message");

      // Clear, then undo
      List<NggramActivityItem> items = NggramActivityStore.queryItems(db, ACCOUNT, NggramActivityStore.FILTER_ALL, false, true, true, 10);
      check(items.size() == 1, "query");
      NggramActivityStore.setState(db, items, -1, NggramActivityItem.STATE_CLEARED, false);
      check(state(db, 1, M) == NggramActivityItem.STATE_CLEARED, "clear");
      check(NggramActivityStore.queryItems(db, ACCOUNT, NggramActivityStore.FILTER_ALL, false, true, true, 10).isEmpty(), "cleared hidden");
      NggramActivityStore.restoreStates(db, items);
      check(state(db, 1, M) == NggramActivityItem.STATE_READ, "undo");

      // A live new reactor revives a Cleared row; a search reactor does not
      NggramActivityStore.reactions(db, reactions(10, NggramActivityItem.SOURCE_LIVE, 5));
      check(state(db, 10, REACTION) == NggramActivityItem.STATE_NEW, "reaction new");
      List<NggramActivityItem> reaction = Collections.singletonList(NggramActivityStore.queryItems(db, ACCOUNT, NggramActivityStore.FILTER_REACTIONS, false, true, true, 10).get(0));
      NggramActivityStore.setState(db, reaction, -1, NggramActivityItem.STATE_CLEARED, false);
      NggramActivityStore.reactions(db, reactions(10, NggramActivityItem.SOURCE_UNREAD_SYNC, 5, 6));
      check(state(db, 10, REACTION) == NggramActivityItem.STATE_CLEARED, "sync reactor keeps cleared");
      NggramActivityStore.reactions(db, reactions(10, NggramActivityItem.SOURCE_LIVE, 5, 6, 7));
      check(state(db, 10, REACTION) == NggramActivityItem.STATE_NEW, "live reactor revives");
      // Taken back while New: the reactor goes
      NggramActivityStore.reactions(db, reactions(10, NggramActivityItem.SOURCE_LIVE, 5));
      check(NggramActivityStore.count(db, "SELECT COUNT(*) FROM reactors WHERE msg = 10") == 1, "withdrawn reactors");

      // Older than the horizon: ignored
      NggramActivityStore.upsert(db, snapshot(2, M, NggramActivityItem.STATE_NEW, now - (int) NggramActivityStore.HORIZON_SECONDS - 100));
      check(state(db, 2, M) == -1, "horizon");

      // Prune never removes New rows, and removes old Read ones
      NggramActivityStore.upsert(db, snapshot(3, M, NggramActivityItem.STATE_NEW, now));
      db.execSQL("UPDATE items SET event_date = ? WHERE msg = 3", new Object[] {now - (int) NggramActivityStore.HORIZON_SECONDS - 100});
      NggramActivityStore.upsert(db, snapshot(4, M, NggramActivityItem.STATE_READ, now));
      db.execSQL("UPDATE items SET event_date = ? WHERE msg = 4", new Object[] {now - (int) NggramActivityStore.HORIZON_SECONDS - 100});
      NggramActivityStore.prune(db);
      check(state(db, 3, M) == NggramActivityItem.STATE_NEW, "prune keeps new");
      check(state(db, 4, M) == -1, "prune drops old read");

      // Reconcile skips items stored after the request went out
      long sentAt = System.currentTimeMillis();
      db.execSQL("UPDATE items SET updated = ? WHERE msg = 3", new Object[] {sentAt - 1000});
      NggramActivityStore.upsert(db, snapshot(5, M, NggramActivityItem.STATE_NEW, now));
      db.execSQL("UPDATE items SET updated = ? WHERE msg = 5", new Object[] {sentAt + 1000});
      NggramActivityStore.reconcile(db, ACCOUNT, CHAT, NggramActivityItem.MASK_MENTION_GROUP, new long[0], sentAt, true, 0, 0);
      check(state(db, 3, M) == NggramActivityItem.STATE_READ, "reconcile reads missing");
      check(state(db, 5, M) == NggramActivityItem.STATE_NEW, "reconcile skips newer");

      // A Read row's reactors are read: a later live list without them (only the new unread ones) keeps them
      NggramActivityStore.reactions(db, reactions(11, NggramActivityItem.SOURCE_LIVE, 100));
      NggramActivityStore.markRead(db, ACCOUNT, CHAT, 11, NggramActivityItem.MASK_REACTION, false);
      NggramActivityStore.reactions(db, reactions(11, NggramActivityItem.SOURCE_LIVE, 101));
      check(state(db, 11, REACTION) == NggramActivityItem.STATE_NEW, "new reactor after read revives");
      NggramActivityStore.reactions(db, reactions(11, NggramActivityItem.SOURCE_LIVE, 101, 102));
      check(NggramActivityStore.count(db, "SELECT COUNT(*) FROM reactors WHERE msg = 11") == 3, "read reactors stay");

      // Clear Activity: tombstones without text, nothing comes back from a search
      NggramActivityStore.clearAllRows(db, ACCOUNT);
      check(NggramActivityStore.count(db, "SELECT COUNT(*) FROM items WHERE state != 2") == 0, "clear all");
      check(NggramActivityStore.count(db, "SELECT COUNT(*) FROM items WHERE text IS NOT NULL") == 0, "clear all text");
      NggramActivityStore.upsert(db, snapshot(5, M, NggramActivityItem.STATE_NEW, now));
      check(state(db, 5, M) == NggramActivityItem.STATE_CLEARED, "cleared stays");
      check(NggramActivityStore.count(db, "SELECT COUNT(*) FROM items WHERE msg = 5 AND text IS NOT NULL") == 0, "cleared stays empty");
      // ... nor from a live list of the same people (one took theirs back): only someone new revives
      NggramActivityStore.reactions(db, reactions(11, NggramActivityItem.SOURCE_LIVE, 101));
      check(state(db, 11, REACTION) == NggramActivityItem.STATE_CLEARED, "clear all keeps who reacted");

      // Summary
      NggramActivityStore.upsert(db, snapshot(20, M, NggramActivityItem.STATE_NEW, now));
      NggramActivityStore.Summary summary = NggramActivityStore.buildSummary(db, ACCOUNT);
      check(summary.chatHasNew(CHAT) && summary.knows(CHAT) && summary.newCount(CHAT, NggramActivityItem.MASK_MENTION_GROUP) == 1, "summary");

      // Mark as unread (read on the server): counters, searches and the read position leave it New
      NggramActivityStore.Snapshot unread = snapshot(30, M, NggramActivityItem.STATE_READ, now);
      unread.chatId = CHAT_2;
      NggramActivityStore.upsert(db, unread);
      List<NggramActivityItem> marked = new ArrayList<>();
      for (NggramActivityItem item : NggramActivityStore.queryItems(db, ACCOUNT, NggramActivityStore.FILTER_ALL, false, true, true, 100)) {
        if (item.chatId == CHAT_2) {
          marked.add(item);
        }
      }
      NggramActivityStore.setState(db, marked, NggramActivityItem.STATE_READ, NggramActivityItem.STATE_NEW, NggramActivityItem.FLAG_USER_UNREAD, NggramActivityItem.FLAG_READ_LOCAL);
      NggramActivityStore.reconcile(db, ACCOUNT, CHAT_2, NggramActivityItem.MASK_MENTION_GROUP, new long[0], System.currentTimeMillis() + 60_000L, true, 0, 0);
      NggramActivityStore.markReadChat(db, ACCOUNT, CHAT_2, NggramActivityItem.MASK_MENTION_GROUP);
      NggramActivityStore.markReadUpTo(db, ACCOUNT, CHAT_2, 30, NggramActivityItem.MASK_MENTION_GROUP);
      check(NggramActivityStore.stateOf(db, ACCOUNT, CHAT_2, 30, M) == NggramActivityItem.STATE_NEW, "user unread stays");
      check(NggramActivityCollector.newCount(db, ACCOUNT, CHAT_2, NggramActivityItem.MASK_MENTION_GROUP) == 0, "user unread not counted");
      check(NggramActivityStore.buildSummary(db, ACCOUNT).syncCount(CHAT_2, NggramActivityItem.MASK_MENTION_GROUP) == 0, "user unread sync count");
      NggramActivityStore.markRead(db, ACCOUNT, CHAT_2, 30, NggramActivityItem.MASK_MENTION_GROUP, false);
      check(NggramActivityStore.count(db, "SELECT COUNT(*) FROM items WHERE msg = 30 AND state = 1 AND (flags & 64) = 0") == 1, "read ends user unread");
    } catch (Throwable t) {
      failures++;
      Log.e(TAG, "Self test crashed", t);
    } finally {
      if (db != null) {
        try {
          db.close();
        } catch (Throwable ignored) { }
      }
    }
  }
}
