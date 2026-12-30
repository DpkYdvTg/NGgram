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

import android.util.Log;

import org.drinkless.tdlib.TdApi;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Debug builds only, once per process: checks the pieces of Later that need no device state (JSON, keys, presets,
 * transitions, the chat list's position math) and logs the result under NGgramLater:
 * adb logcat -c, open NGgram, then adb logcat -d -s NGgramLater
 */
final class NggramLaterSelfTest {
  private NggramLaterSelfTest () { }

  private static int passed, failed;

  private static void check (boolean ok, String what) {
    if (ok) {
      passed++;
    } else {
      failed++;
      Log.e(NggramLaterStore.TAG, "Self-test FAILED: " + what);
    }
  }

  static void run () {
    passed = failed = 0;
    try {
      json();
      keys();
      presets();
      transitions();
      importAndPrune();
      positions();
    } catch (Throwable t) {
      failed++;
      Log.e(NggramLaterStore.TAG, "Self-test crashed", t);
    }
    Log.i(NggramLaterStore.TAG, "Self-test: " + passed + " passed, " + failed + " failed; LevelDB on the TDLib thread so far: " + NggramLaterStore.tdlibThreadAccess());
  }

  private static void json () {
    String[] notes = {"", "Call \"Alex\" back", "😀 emoji", "مرحبا RTL", "two\nlines"};
    int[] kinds = {NggramLaterRecord.KIND_REMIND, NggramLaterRecord.KIND_FOLLOWUP, NggramLaterRecord.KIND_DISMISS};
    for (int kind : kinds) {
      for (int state = NggramLaterRecord.STATE_PENDING; state <= NggramLaterRecord.STATE_DONE; state++) {
        for (String note : notes) {
          NggramLaterRecord r = new NggramLaterRecord.Builder(3, -1001234567890L, 77L << 20, kind)
            .state(state).wakeAt(1_700_000_000_000L).createdAt(1_699_000_000_000L).dueAt(state > 0 ? 1_700_000_001_000L : 0)
            .doneAt(state == 2 ? 1_700_000_002_000L : 0).doneReason(NggramLaterRecord.DONE_REPLIED).wakeMode(NggramLaterRecord.WAKE_ANY)
            .since(55).mentionsAt(2).topicId(9).topic("Releases").flags(127).note(note).title("Design team").preview("Hi there").build();
          NggramLaterRecord back = NggramLaterRecord.fromJson(3, r.chatId, r.messageId, r.toJson());
          check(r.sameAs(back), "JSON round trip kind " + kind + " state " + state);
        }
      }
    }
    NggramLaterRecord snooze = new NggramLaterRecord.Builder(1, 42, 0, NggramLaterRecord.KIND_SNOOZE_UNTIL).build();
    check(snooze.sameAs(NggramLaterRecord.fromJson(1, 42, 0, snooze.toJson())), "JSON round trip snooze");
    NggramLaterRecord timedSnooze = new NggramLaterRecord.Builder(2, -1001234567890L, 0, NggramLaterRecord.KIND_SNOOZE)
      .wakeAt(1_700_000_000_000L).createdAt(1_699_000_000_000L).wakeMode(NggramLaterRecord.WAKE_TIME_ONLY).since(77L << 20)
      .mentionsAt(3).flags(NggramLaterRecord.FLAG_RESYNC | NggramLaterRecord.FLAG_SECRET).note("Weekend 😀").title("Design team").build();
    check(timedSnooze.sameAs(NggramLaterRecord.fromJson(2, timedSnooze.chatId, 0, timedSnooze.toJson())), "JSON round trip timed snooze");
    NggramLaterRecord noTopic = NggramLaterRecord.fromJson(3, -1001234567890L, 5, "{\"v\":1,\"kind\":1,\"state\":0,\"topicId\":9,\"title\":\"Design team\"}");
    check(noTopic != null && noTopic.topicId == 9 && noTopic.topic.isEmpty(), "a record stored before topic names reads with none");
    check(noTopic != null && noTopic.sameAs(NggramLaterRecord.fromJson(3, noTopic.chatId, noTopic.messageId, noTopic.toJson())), "JSON round trip without a topic name");
    check(NggramLaterRecord.fromJson(1, 42, 0, "{\"v\":99,\"kind\":2,\"state\":0}") == null, "a newer version is skipped");
    check(NggramLaterRecord.fromJson(1, 42, 0, "not json") == null, "broken JSON is skipped");
    check(NggramLaterRecord.fromJson(1, 42, 5, snooze.toJson()) == null, "a snooze with a message id is refused");
    StringBuilder longNote = new StringBuilder();
    for (int i = 0; i < 250; i++) {
      longNote.append('x');
    }
    check(new NggramLaterRecord.Builder(1, 1, 1, NggramLaterRecord.KIND_REMIND).note(longNote.toString()).build().note.length() == NggramLaterRecord.NOTE_MAX_LENGTH, "notes are cut at 200");
  }

  private static void keys () {
    String key = NggramLaterRecord.key(10, -1001234567890L, 0);
    long[] parts = NggramLaterRecord.parseKey(key);
    check(parts != null && parts[0] == 10 && parts[1] == -1001234567890L && parts[2] == 0, "key with a negative chat id parses");
    check(!key.startsWith(NggramLaterRecord.PREFIX + 1 + "_"), "account 1's prefix doesn't match account 10");
    check(NggramLaterRecord.parseKey("nggram_lt_1_2") == null, "a short key is refused");
    check(NggramLaterRecord.parseKey("nggram_bm_1_2_3") == null, "another prefix is refused");
  }

  private static long at (TimeZone tz, int year, int month, int day, int hour, int minute) {
    Calendar c = Calendar.getInstance(tz, Locale.US);
    c.clear();
    c.set(year, month, day, hour, minute, 0);
    return c.getTimeInMillis();
  }

  private static void presets () {
    TimeZone berlin = TimeZone.getTimeZone("Europe/Berlin");
    Locale en = Locale.US;
    check(NggramLaterTimes.tonight(at(berlin, 2026, Calendar.MARCH, 10, 18, 59), berlin, en) == at(berlin, 2026, Calendar.MARCH, 10, 20, 0), "Tonight at 18:59");
    check(NggramLaterTimes.tonight(at(berlin, 2026, Calendar.MARCH, 10, 19, 0), berlin, en) == 0, "no Tonight from 19:00");
    check(NggramLaterTimes.isEarlyMorning(at(berlin, 2026, Calendar.MARCH, 10, 0, 30), berlin, en), "00:30 is early morning");
    check(NggramLaterTimes.tomorrowMorning(at(berlin, 2026, Calendar.MARCH, 10, 0, 30), berlin, en) == at(berlin, 2026, Calendar.MARCH, 10, 9, 0), "This morning, 9:00 at 00:30");
    // DST: Berlin springs forward on 29 March 2026 and falls back on 25 October 2026
    check(NggramLaterTimes.tomorrowMorning(at(berlin, 2026, Calendar.MARCH, 28, 22, 0), berlin, en) == at(berlin, 2026, Calendar.MARCH, 29, 9, 0), "Tomorrow 9:00 over the March change");
    check(NggramLaterTimes.tomorrowMorning(at(berlin, 2026, Calendar.OCTOBER, 24, 22, 0), berlin, en) == at(berlin, 2026, Calendar.OCTOBER, 25, 9, 0), "Tomorrow 9:00 over the October change");
    check(NggramLaterTimes.daysBetween(at(berlin, 2026, Calendar.MARCH, 28, 23, 0), at(berlin, 2026, Calendar.MARCH, 29, 23, 0), berlin, en) == 1, "one day over DST");
    long now = at(berlin, 2026, Calendar.OCTOBER, 20, 10, 0, 7);
    check(NggramLaterTimes.in20Minutes(now) == at(berlin, 2026, Calendar.OCTOBER, 20, 10, 21), "in 20 minutes rounds up to the minute");
    // Next week: the next first day of the week, at least a day ahead (20 October 2026 is a Tuesday)
    Locale[] locales = {Locale.US, Locale.UK, new Locale("ar", "SA")};
    for (Locale locale : locales) {
      long next = NggramLaterTimes.nextWeek(now, berlin, locale);
      Calendar c = Calendar.getInstance(berlin, locale);
      c.setTimeInMillis(next);
      check(c.get(Calendar.DAY_OF_WEEK) == c.getFirstDayOfWeek() && c.get(Calendar.HOUR_OF_DAY) == 9 && next > now + NggramLaterTimes.HOUR, "next week for " + locale);
    }
    long monday = at(berlin, 2026, Calendar.OCTOBER, 19, 10, 0);
    check(NggramLaterTimes.daysBetween(monday, NggramLaterTimes.nextWeek(monday, berlin, Locale.UK), berlin, Locale.UK) == 7, "next week on its first day is a week on");
  }

  private static long at (TimeZone tz, int year, int month, int day, int hour, int minute, int second) {
    return at(tz, year, month, day, hour, minute) + second * 1000L;
  }

  private static void transitions () {
    long now = 1_700_000_000_000L;
    NggramLaterRecord r = new NggramLaterRecord.Builder(1, 5, 100, NggramLaterRecord.KIND_REMIND).wakeAt(now).createdAt(now - 1000).build();
    NggramLaterRecord due = NggramLaterEngine.toDue(r, now);
    check(due.isDue() && due.hasBell(), "pending to due, with the bell");
    NggramLaterRecord done = NggramLaterEngine.toDone(due, NggramLaterRecord.DONE_USER, now + 1);
    check(done.isDone() && !done.hasBell(), "due to done");
    check(NggramLaterEngine.toDone(done, NggramLaterRecord.DONE_USER, now + 1).sameAs(done), "done twice is the same");
    NggramLaterRecord again = NggramLaterEngine.toPending(done.buildUpon().addFlags(NggramLaterRecord.FLAG_NOTIFIED).build(), now + 3600_000L);
    check(again.isPending() && !again.hasFlag(NggramLaterRecord.FLAG_SEEN) && !again.hasFlag(NggramLaterRecord.FLAG_NOTIFIED) && again.wakeAt == now + 3600_000L, "snooze again clears seen and notified");

    // Follow-ups: any incoming message in a private chat, only a reply to the message in a group
    NggramLaterRecord privateFollowUp = new NggramLaterRecord.Builder(1, 5, 100, NggramLaterRecord.KIND_FOLLOWUP).since(100).build();
    TdApi.Message incoming = new TdApi.Message();
    incoming.chatId = 5;
    incoming.id = 101;
    check(NggramLaterEngine.answers(privateFollowUp, incoming), "a private answer completes the follow-up");
    incoming.isOutgoing = true;
    check(!NggramLaterEngine.answers(privateFollowUp, incoming), "your own message doesn't");
    long group = -1001234567890L;
    NggramLaterRecord groupFollowUp = new NggramLaterRecord.Builder(1, group, 200, NggramLaterRecord.KIND_FOLLOWUP).since(200).build();
    TdApi.Message chatter = new TdApi.Message();
    chatter.chatId = group;
    chatter.id = 201;
    check(!NggramLaterEngine.answers(groupFollowUp, chatter), "group chatter doesn't complete it");
    TdApi.MessageReplyToMessage reply = new TdApi.MessageReplyToMessage();
    reply.chatId = group;
    reply.messageId = 200;
    chatter.replyTo = reply;
    check(NggramLaterEngine.answers(groupFollowUp, chatter), "a reply to the message does");

    // Wake rules
    NggramLaterRecord toMe = new NggramLaterRecord.Builder(1, group, 0, NggramLaterRecord.KIND_SNOOZE).since(10).wakeMode(NggramLaterRecord.WAKE_TO_ME).build();
    TdApi.Message message = new TdApi.Message();
    message.chatId = group;
    message.id = 11;
    check(!NggramLaterEngine.qualifies(toMe, message), "group chatter doesn't wake a messages-to-me snooze");
    message.containsUnreadMention = true;
    check(NggramLaterEngine.qualifies(toMe, message), "a mention wakes it");
    NggramLaterRecord timeOnly = toMe.buildUpon().wakeMode(NggramLaterRecord.WAKE_TIME_ONLY).build();
    check(!NggramLaterEngine.qualifies(timeOnly, message), "only at the time set never wakes on messages");

    // Pushes (no message object): the mentions group stands for the mention
    check(!NggramLaterEngine.qualifies(toMe, false, 11, false), "a group push doesn't wake a messages-to-me snooze");
    check(NggramLaterEngine.qualifies(toMe, false, 11, true), "a mention push does");
    check(!NggramLaterEngine.qualifies(toMe, false, 10, true), "a push older than the snooze doesn't");
    check(!NggramLaterEngine.qualifies(toMe, true, 12, true), "your own push doesn't");
    NggramLaterRecord privateSnooze = new NggramLaterRecord.Builder(1, 5, 0, NggramLaterRecord.KIND_SNOOZE_UNTIL).since(100).wakeMode(NggramLaterRecord.WAKE_TO_ME).build();
    check(NggramLaterEngine.qualifies(privateSnooze, false, 101, false), "any private push wakes a messages-to-me snooze");

    // A snooze started again without its chat: no wake by the chat's state until it is taken
    NggramLaterRecord restarted = NggramLaterEngine.restartSnooze(privateSnooze.buildUpon().wakeMode(NggramLaterRecord.WAKE_TIME_ONLY).build(), null);
    check(restarted.hasFlag(NggramLaterRecord.FLAG_RESYNC) && restarted.wakeMode == NggramLaterRecord.WAKE_TO_ME, "an until-snooze started again never keeps 'only at the time set'");
    TdApi.Chat chat = new TdApi.Chat();
    chat.id = 5;
    chat.lastMessage = new TdApi.Message();
    chat.lastMessage.chatId = 5;
    chat.lastMessage.id = 150;
    check(NggramLaterEngine.wokenByState(privateSnooze, chat), "an answer in the chat wakes it");
    check(!NggramLaterEngine.wokenByState(restarted, chat), "not before the chat's state is taken");

    // Summary: one notification from 4 due items in a pass
    check(!NggramLaterEngine.needsSummary(3) && NggramLaterEngine.needsSummary(4), "summary at 4 or more");
  }

  private static void importAndPrune () {
    long now = 1_700_000_000_000L;
    // Import: overdue becomes due and silent, local records win, only pending and due ones come
    NggramLaterRecord overdue = new NggramLaterRecord.Builder(1, 5, 300, NggramLaterRecord.KIND_REMIND).wakeAt(now - 1000).build();
    NggramLaterRecord imported = NggramLaterStore.importConversion(overdue, false, now);
    check(imported != null && imported.isDue() && imported.hasFlag(NggramLaterRecord.FLAG_SILENT) && imported.dueAt == now, "an overdue import is due and silent");
    NggramLaterRecord ahead = overdue.buildUpon().wakeAt(now + 60_000L).build();
    check(NggramLaterStore.importConversion(ahead, false, now) == ahead, "a future import stays pending");
    check(NggramLaterStore.importConversion(overdue, true, now) == null, "a local record wins");
    check(NggramLaterStore.importConversion(NggramLaterEngine.toDone(overdue, NggramLaterRecord.DONE_USER, now), false, now) == null, "a done record isn't imported");
    check(NggramLaterStore.importConversion(null, false, now) == null, "an unreadable record isn't imported");

    // Prune: never pending or due; done ones past 30 days or beyond the newest 200 go
    java.util.List<NggramLaterRecord> list = new java.util.ArrayList<>();
    long day = NggramLaterTimes.DAY;
    for (int i = 0; i < 250; i++) {
      NggramLaterRecord r = new NggramLaterRecord.Builder(1, 5, 1000 + i, NggramLaterRecord.KIND_REMIND).createdAt(now - 40 * day).build();
      list.add(NggramLaterEngine.toDone(r, NggramLaterRecord.DONE_USER, now - i * 60_000L)); // all within a day
    }
    for (int i = 0; i < 5; i++) {
      list.add(new NggramLaterRecord.Builder(1, 6, 2000 + i, NggramLaterRecord.KIND_FOLLOWUP).wakeAt(now - 40 * day).createdAt(now - 50 * day).build());
      list.add(NggramLaterEngine.toDue(new NggramLaterRecord.Builder(1, 7, 3000 + i, NggramLaterRecord.KIND_REMIND).createdAt(now - 50 * day).build(), now - 45 * day));
    }
    NggramLaterRecord old = NggramLaterEngine.toDone(new NggramLaterRecord.Builder(1, 8, 4000, NggramLaterRecord.KIND_REMIND).build(), NggramLaterRecord.DONE_USER, now - 31 * day);
    list.add(old);
    java.util.List<NggramLaterRecord> selected = NggramLaterStore.pruneSelection(list, now);
    boolean anyKept = false;
    for (NggramLaterRecord r : selected) {
      anyKept |= r.isPending() || r.isDue();
    }
    check(!anyKept, "prune never takes pending or due records");
    check(selected.contains(old), "prune takes a record done over 30 days ago");
    check(selected.size() == 51, "prune keeps the newest 200 done records (" + selected.size() + ")");
  }

  /** The Snoozed row between the archive and the chats, every combination of card, archive, row and chats. */
  private static void positions () {
    for (int s = 0; s <= 1; s++) {
      for (int a = 0; a <= 1; a++) {
        for (int r = 0; r <= 1; r++) {
          for (int n = 0; n <= 3; n += 3) {
            if (a == 1 && n == 0) {
              continue; // the archive needs chats
            }
            int chats = n + a; // the adapter's list holds the archive as index 0
            int count = NggramLaterUi.itemCount(s, r, chats);
            int rowPosition = NggramLaterUi.rowPosition(s, a, r);
            check(r == 0 ? rowPosition == -1 : rowPosition >= 0 && rowPosition < count, "row position s" + s + " a" + a + " r" + r + " n" + n);
            for (int ci = 0; ci < chats; ci++) {
              int position = NggramLaterUi.positionOfChatIndex(ci, s, a, r);
              check(position != rowPosition && position >= s && position < count, "chat " + ci + " in range s" + s + " a" + a + " r" + r);
              check(NggramLaterUi.chatIndexOfPosition(position, s, a, r) == ci, "inverse for chat " + ci + " s" + s + " a" + a + " r" + r);
            }
            if (rowPosition != -1) {
              check(NggramLaterUi.chatIndexOfPosition(rowPosition, s, a, r) == -1, "the row is no chat");
            }
            if (chats > 0) {
              int info = NggramLaterUi.positionOfChatIndex(chats, s, a, r);
              check(info == count - 1, "the info row is last s" + s + " a" + a + " r" + r);
            }
            // Every position has a view type: the card, the row, a chat or the info row (ChatsAdapter.getItemViewType)
            for (int p = 0; p < count; p++) {
              boolean typed;
              if (p < s || p == rowPosition) {
                typed = true;
              } else {
                int ci = NggramLaterUi.chatIndexOfPosition(p, s, a, r);
                typed = ci >= 0 && ci <= chats;
              }
              check(typed, "position " + p + " has a view type s" + s + " a" + a + " r" + r + " n" + n);
            }
          }
        }
      }
    }
  }
}
