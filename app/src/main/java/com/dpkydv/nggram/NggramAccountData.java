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
package com.dpkydv.nggram;

import com.dpkydv.nggram.chats.NggramFilters;
import com.dpkydv.nggram.chats.NggramLocalNames;
import com.dpkydv.nggram.ghost.NggramGhost;
import com.dpkydv.nggram.ghost.NggramLastSeen;
import com.dpkydv.nggram.ghost.NggramLocalRead;
import com.dpkydv.nggram.history.NggramDeleted;
import com.dpkydv.nggram.history.NggramHistory;

import org.thunderdog.challegram.unsorted.Settings;

import java.util.Collection;
import java.util.Iterator;

import me.vkryl.leveldb.LevelDB;

/**
 * NGgram data kept per account slot. Telegram X gives a logged out slot to the next login, so everything an account
 * left behind (saved deleted messages, local names, last seen, local reads, bans, bookmarks…) is erased on logout.
 */
public final class NggramAccountData {
  private NggramAccountData () { }

  private static final String[] PREFIXES = {
    "nggram_bm_", "nggram_sb_", "nggram_ln_", "nggram_ghost_ex_", "nggram_ls_", "nggram_lr_", "nggram_tab_", "nggram_tabs_side_",
    "nggram_cm_", "nggram_cmode_", com.dpkydv.nggram.chats.NggramAutoTranslate.KEY_PREFIX,
    // Undo send: waiting messages (journal), "your message is back" hints, chats where messages don't wait
    "nggram_usq_", "nggram_usqh_", NggramSettings.KEY_UNDO_SEND_EXCLUDE,
    com.dpkydv.nggram.later.NggramLaterRecord.PREFIX, // Later
    com.dpkydv.nggram.chats.NggramLocalArchive.PREFIX, // Archive on this phone
    com.dpkydv.nggram.chats.NggramHiddenChats.PREFIX, com.dpkydv.nggram.chats.NggramHiddenChats.PIN_PREFIX, // Hidden chats
    com.dpkydv.nggram.topics.NggramChannelInbox.KEY_MERGED_PREFIX, // Messages to a channel shown in one chat
    com.dpkydv.nggram.chats.NggramLocalTime.PREFIX, // Local time set for someone
    "nggram_ci_", // Check In's live state (com.dpkydv.nggram.checkin)
    NggramSettings.KEY_START_FOLDER_PREFIX // Start folder: the choice and the tab open last
  };

  /** TDLib thread: the account in this slot logged out. */
  public static void eraseAccount (int accountId) {
    try {
      // Undo send first: from here on it writes nothing of this account, so its erased journal stays erased.
      com.dpkydv.nggram.chats.NggramUndoSend.forgetAccount(accountId);
      // Before the keys go: Check In reads its record to stop tracking and say the alert is still scheduled.
      com.dpkydv.nggram.checkin.NggramCheckIn.forgetAccount(accountId);
      String suffix = accountId + "_";
      LevelDB pmc = Settings.instance().pmc();
      for (String prefix : PREFIXES) {
        pmc.removeByPrefix(prefix + suffix);
      }
      pmc.remove(NggramSettings.hideFoldersKey(accountId));
      pmc.remove(NggramSettings.hideAllChatsKey(accountId));
      NggramLocalNames.forgetAccount(accountId);
      NggramLastSeen.forgetAccount(accountId);
      NggramGhost.forgetAccount(accountId);
      com.dpkydv.nggram.chats.NggramAutoTranslate.forgetAccount(accountId);
      NggramFilters.forgetAccount(accountId);
      com.dpkydv.nggram.chats.NggramLocalArchive.forgetAccount(accountId);
      com.dpkydv.nggram.chats.NggramHiddenChats.forgetAccount(accountId);
      NggramDeleted.forgetAccount(accountId);
      NggramLocalRead.forgetAccount(accountId);
      com.dpkydv.nggram.topics.NggramForumUnread.forgetAccount(accountId);
      com.dpkydv.nggram.chats.NggramUnreadTotals.forgetAccount(accountId);
      com.dpkydv.nggram.topics.NggramTopicMute.forgetAccount(accountId);
      com.dpkydv.nggram.topics.NggramChannelInbox.forgetAccount(accountId);
      com.dpkydv.nggram.chats.NggramAiTools.forgetAccount(accountId);
      com.dpkydv.nggram.chats.NggramCommunities.forgetAccount(accountId);
      com.dpkydv.nggram.later.NggramLater.forgetAccount(accountId); // Later: its notifications and alarm too
      NggramHistory.instance().clearAccount(accountId);
      com.dpkydv.nggram.activity.NggramActivity.forgetAccount(accountId); // its own store, not prefixed settings
      com.dpkydv.nggram.xdrive.XDriveIndex.forgetAccount(accountId); // NGgram XDrive: its folders in memory
      com.dpkydv.nggram.xdrive.XDriveOrganizeRun.forgetAccount(accountId); // and Organize with AI, if it runs
    } catch (Throwable t) {
      android.util.Log.e("NGgram", "Cannot erase account data", t);
    }
  }

  /** Removes the keys of a cache that start with {@code prefix}. */
  public static void removeKeys (Collection<String> keys, String prefix) {
    Iterator<String> it = keys.iterator();
    while (it.hasNext()) {
      if (it.next().startsWith(prefix)) {
        it.remove();
      }
    }
  }
}
