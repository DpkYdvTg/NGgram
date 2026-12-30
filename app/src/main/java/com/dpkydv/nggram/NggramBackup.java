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

import org.json.JSONArray;
import org.json.JSONObject;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.Iterator;

import me.vkryl.leveldb.LevelDB;

/**
 * Export, import and reset of NGgram's settings (NagramX / exteraGram backup). Settings are stored untyped, so every
 * key prefix is listed here with its type. Local data (message history, local reads, last seen, Activity's items) is
 * not included.
 */
public final class NggramBackup {
  private NggramBackup () { }

  private static final String[] BOOLEAN_PREFIXES = {
    // NggramSettings toggles
    "nggram_ghost_dont_read", "nggram_ghost_dont_type", "nggram_ghost_offline", "nggram_ghost_schedule_send", "nggram_ghost_silent", "nggram_ghost_read_on_send",
    "nggram_ghost_local_read", "nggram_history_save_deleted", "nggram_history_save_edits", "nggram_history_save_media", "nggram_history_red_deleted",
    "nggram_hide_sponsored", "nggram_show_peer_ids", "nggram_two_pane", "nggram_icon_theme", "nggram_merge_communities", "nggram_save_last_seen", "nggram_show_seconds", "nggram_tap_time_details",
    "nggram_clean_links", "nggram_fix_link_previews", "nggram_ghost_typing_for_stickers", "nggram_allow_screenshots", "nggram_save_protected", "nggram_proxy_off_vpn", "nggram_proxy_off_wifi", "nggram_proxy_off_mobile", "nggram_hide_phone", "nggram_block_content_capture", "nggram_prefer_ipv6", "nggram_limit_message_width", "nggram_delete_for_everyone", "nggram_hide_blocked", "nggram_forward_without_author", "nggram_ai_tools", "nggram_hide_fab", "nggram_all_chats_label", "nggram_pull_to_next", "nggram_bubble_tail", "nggram_download_boost_on", "nggram_tap_to_record", "nggram_system_emoji", "nggram_tr_always", "nggram_tr_fallback", NggramSettings.KEY_TR_AUTO_ALL,
    NggramSettings.KEY_INLINE_VIDEO, NggramSettings.KEY_VIDEO_AUTO_HIDE,
    // Lyrics in the music player (Media, links and camera): on by default, so turning it off is kept too
    NggramSettings.KEY_PLAYER_LYRICS,
    // Foldables (Appearance > Large screens and foldables)
    NggramSettings.KEY_FOLD_HINGE_SPLIT, NggramSettings.KEY_FOLD_TABLETOP,
    NggramSettings.KEY_PANE_SPLIT_EVENLY, NggramSettings.KEY_PANE_RESIZABLE, NggramSettings.KEY_NAV_RAIL, NggramSettings.KEY_NAV_RAIL_NAMES, NggramSettings.KEY_BOTTOM_NAV, NggramSettings.KEY_NAV_GLIDE, NggramSettings.KEY_NAV_HIDE_DRAWER,
    NggramSettings.KEY_NAV_ACCOUNT_SWIPE, // no int prefix may match it ("nggram_nav_profile", "nggram_swipe_"...)
    // Pure black night mode (Appearance, with Expressive design)
    NggramSettings.KEY_PURE_BLACK,
    // Frosted bars, Hide the time on stickers and GIFs (Appearance)
    NggramSettings.KEY_FROSTED_BARS, NggramSettings.KEY_AVATAR_TINT, NggramSettings.KEY_MATCH_ICON_PACK, NggramSettings.KEY_HIDE_MEDIA_TIME,
    // Icons at the top of a chat's menu (Chats and messages > Chat menu): on by default, so turning it off is kept too
    com.dpkydv.nggram.chats.NggramChatMenu.KEY_ICONS,
    // Short menus (Appearance) and the icons at the top of a message's menu: on by default too
    NggramSettings.KEY_SHORT_MENUS, com.dpkydv.nggram.chats.NggramMessageMenu.KEY_ICONS,
    // Chat buttons match avatar shape (Appearance, with Expressive design)
    NggramSettings.KEY_CHAT_FABS_AVATAR_SHAPE,
    // Material icons on bot buttons (Appearance, with Expressive design): on by default, so turning it off is kept too
    NggramSettings.KEY_BOT_BUTTON_ICONS,
    NggramSettings.KEY_DRAG_DROP, NggramSettings.KEY_OPEN_BESIDE,
    // Reactions in channels (Messages)
    NggramSettings.KEY_CHANNEL_REACTIONS,
    // Bigger text, kept for three lines (Chat list view)
    NggramSettings.KEY_CHAT_LIST_BIG_TEXT,
    // Undo send: voice and video messages wait too, faded bubbles in the chat, only the newest waits (Message box and sending)
    NggramSettings.KEY_UNDO_SEND_VOICE, NggramSettings.KEY_UNDO_SEND_BUBBLES, NggramSettings.KEY_UNDO_SEND_NEWEST,
    // Activity (Chat list), one by one: no prefix may match the per-viewer filter "nggram_actview_filter" (not a setting)
    NggramSettings.KEY_ACTIVITY_ON, NggramSettings.KEY_ACTIVITY_REACTIONS, NggramSettings.KEY_ACTIVITY_MUTED, NggramSettings.KEY_ACTIVITY_DISCUSSION,
    NggramSettings.KEY_ACTIVITY_LOOKBACK, NggramSettings.KEY_ACTIVITY_BADGE, NggramSettings.KEY_ACTIVITY_HEADER,
    // Later (Chat list)
    com.dpkydv.nggram.later.NggramLater.KEY_ROW, com.dpkydv.nggram.later.NggramLater.KEY_RAISE,
    // Check In defaults (Messages); the live Check Ins ("nggram_ci_") are not settings and never listed here
    NggramSettings.KEY_CHECKIN_LOCATION, NggramSettings.KEY_CHECKIN_BATTERY, NggramSettings.KEY_CHECKIN_FOLLOW,
    // Developer (debug builds): test items in the send menu; a release build never shows them, whatever is imported
    NggramSettings.KEY_SEND_MENU_TESTS,
    // Attach button while typing (Message box buttons), avatar next to the last message (Chat look)
    NggramSettings.KEY_INPUT_ATTACH_TYPING, NggramSettings.KEY_COMPOSER_SIZE, NggramSettings.KEY_AVATAR_AT_LAST, NggramSettings.KEY_AVATAR_INLINE,
    // Lock button in the chat list (Passcode lock), Popup menu (Message menu)
    NggramSettings.KEY_HIDE_LOCK_BUTTON, NggramSettings.KEY_MESSAGE_POPUP,
    // Header buttons (Chat list): the ghost mode indicator and Search ("nggram_header_hide_" + the button)
    NggramSettings.KEY_HEADER_BUTTON_HIDDEN,
    // Forwarding (Messages): the last choice, for Remember my last choice (messages, and selected text)
    NggramSettings.KEY_FORWARD_LAST_HIDDEN, NggramSettings.KEY_FORWARD_LAST_TEXT_ONLY,
    // Long press on text selects it, Double tap to react, Swipe between emoji categories (on by default, so turning it
    // off is kept too) (Messages > Gestures)
    NggramSettings.KEY_TEXT_SELECT_DRAG, NggramSettings.KEY_DOUBLE_TAP_REACT, NggramSettings.KEY_EMOJI_CATEGORY_SWIPE, NggramSettings.KEY_WORD_EMOJI, NggramSettings.KEY_MENTION_COMMA, NggramSettings.KEY_CHAT_LIST_THUMBS, NggramSettings.KEY_CHANNEL_FORWARD_BUTTON, NggramSettings.KEY_PROXY_AUTO_SORT, NggramSettings.KEY_PROXY_SUB_AUTO, NggramSettings.KEY_LIVE_CAPTIONS,
    // Add to group or channel (a bot's profile): as an admin, with every right
    NggramSettings.KEY_ADD_BOT_ADMIN, NggramSettings.KEY_ADD_BOT_ALL_RIGHTS,
    // Expressive design and New look for Telegram X pages (Appearance): on by default, so turning one off is kept too
    com.dpkydv.nggram.appearance.NggramExpressive.KEY, NggramSettings.KEY_COMPOSE_TGX_PAGES,
    // Haptic feedback (Appearance): on by default, so turning it off is kept too
    NggramSettings.KEY_HAPTICS,
    // Tips now and then (Know NGgram): on by default too
    NggramSettings.KEY_TIPS,
    // Keyword alerts (Notifications and sounds), Local time in profiles (Messages): on by default, so turning one off is kept too
    NggramSettings.KEY_KEYWORD_ALERTS, NggramSettings.KEY_KEYWORD_CHANNELS, NggramSettings.KEY_PROFILE_LOCAL_TIME,
    // per chat / per sender
    "nggram_sb_", "nggram_ghost_ex_", "nggram_tabs_side_", "nggram_drawer_hide_", "nggram_input_hide_", NggramSettings.KEY_UNDO_SEND_EXCLUDE,
    // per account: removed by reset, but exported by Telegram user in "accounts" (see exportAccounts)
    NggramSettings.KEY_HIDE_FOLDERS, NggramSettings.KEY_HIDE_ALL_CHATS, com.dpkydv.nggram.chats.NggramAutoTranslate.KEY_PREFIX,
    NggramSettings.KEY_START_FOLDER_PREFIX // ints, never exported as booleans: isPerAccountKey
  };

  /** Kept per account slot, so exported by Telegram user in "accounts" instead of as they are. */
  private static boolean isPerAccountKey (String key) {
    return key.startsWith(NggramSettings.KEY_HIDE_FOLDERS) || key.startsWith(NggramSettings.KEY_HIDE_ALL_CHATS) || key.startsWith(com.dpkydv.nggram.chats.NggramAutoTranslate.KEY_PREFIX) || key.startsWith(NggramSettings.KEY_START_FOLDER_PREFIX);
  }
  /** Telegram X's own per account list of folders hidden on this device ("Hide in NGgram" in Chat folders). */
  private static final String HIDDEN_FOLDERS_KEY = "disabled_chat_filter_ids";

  /** The Telegram user logged in to an account slot, or null: per account settings follow the user, not the slot. */
  private static String accountUser (TdlibAccount account) {
    long userId = account.isUnauthorized() ? 0 : account.getKnownUserId();
    return userId != 0 ? (account.isDebug() ? "test_" : "") + userId : null;
  }

  /** Every logged in account's per account settings, empty ones too, so a restore brings back what was shown. */
  private static JSONObject exportAccounts () throws org.json.JSONException {
    JSONObject accounts = new JSONObject();
    for (TdlibAccount account : TdlibManager.instance()) {
      String user = accountUser(account);
      if (user == null || accounts.has(user)) {
        continue;
      }
      JSONArray hiddenFolders = new JSONArray();
      int[] ids = Settings.instance().getIntArray(TdlibSettingsManager.key(HIDDEN_FOLDERS_KEY, account.id));
      if (ids != null) {
        for (int id : ids) {
          hiddenFolders.put(id);
        }
      }
      JSONObject values = new JSONObject();
      values.put("hideFolders", NggramSettings.instance().hideFolders(account.id));
      values.put("hideAllChats", NggramSettings.instance().hideAllChats(account.id));
      values.put("hiddenFolders", hiddenFolders);
      values.put("startFolder", NggramSettings.instance().startFolder(account.id)); // Start folder (Chat list)
      values.put("hideArchive", TdlibSettingsManager.nggramHideArchive(account)); // Archive: pinned at the top or hidden (Chat list)
      values.put("autoTranslate", com.dpkydv.nggram.chats.NggramAutoTranslate.exportAccount(account.id)); // chats set in their menu
      values.put("later", com.dpkydv.nggram.later.NggramLater.exportAccount(account.id)); // Later: pending and due items
      accounts.put(user, values);
    }
    return accounts;
  }

  /** Sets the per account settings of each account here whose user is in the backup; returns how many. */
  private static int importAccounts (JSONObject accounts) throws org.json.JSONException {
    int count = 0;
    for (TdlibAccount account : TdlibManager.instance()) {
      String user = accountUser(account);
      JSONObject values = user != null ? accounts.optJSONObject(user) : null;
      if (values == null) {
        continue;
      }
      if (values.optBoolean("hideFolders", false)) {
        pmc().putBoolean(NggramSettings.hideFoldersKey(account.id), true);
      } else {
        pmc().remove(NggramSettings.hideFoldersKey(account.id));
      }
      if (values.optBoolean("hideAllChats", false)) {
        pmc().putBoolean(NggramSettings.hideAllChatsKey(account.id), true);
      } else {
        pmc().remove(NggramSettings.hideAllChatsKey(account.id));
      }
      JSONArray hiddenFolders = values.optJSONArray("hiddenFolders");
      String key = TdlibSettingsManager.key(HIDDEN_FOLDERS_KEY, account.id);
      if (hiddenFolders == null || hiddenFolders.length() == 0) {
        Settings.instance().remove(key);
      } else {
        int[] ids = new int[hiddenFolders.length()];
        for (int i = 0; i < ids.length; i++) {
          ids[i] = hiddenFolders.getInt(i);
        }
        Settings.instance().putIntArray(key, ids);
      }
      if (values.has("startFolder")) {
        pmc().putInt(NggramSettings.startFolderKey(account.id), values.optInt("startFolder", NggramSettings.START_FOLDER_FIRST));
      }
      if (values.has("hideArchive")) {
        TdlibSettingsManager.nggramSetHideArchive(account, values.optBoolean("hideArchive", false)); // older backups keep the choice
      }
      if (values.has("autoTranslate")) {
        com.dpkydv.nggram.chats.NggramAutoTranslate.importAccount(account.id, values.optJSONObject("autoTranslate"));
      }
      com.dpkydv.nggram.later.NggramLater.importAccount(account.id, values.optJSONArray("later")); // Later: merged, local items win
      count++;
    }
    return count;
  }
  private static final String[] STRING_PREFIXES = {"nggram_filters", "nggram_ln_", com.dpkydv.nggram.chats.NggramListMenu.KEY_PREFIX, com.dpkydv.nggram.chats.NggramLocalTime.PREFIX, NggramSettings.KEY_KEYWORDS, "nggram_menu_hidden", com.dpkydv.nggram.chats.NggramMessageMenu.KEY_MORE, com.dpkydv.nggram.chats.NggramChatMenu.KEY_HIDDEN, com.dpkydv.nggram.chats.NggramChatMenu.KEY_MORE, com.dpkydv.nggram.chats.NggramMessageMenu.KEY_IN_MENU, NggramReorder.KEY_PREFIX, NggramSettings.KEY_TR_TARGET};
  private static final String[] INT_PREFIXES = {"nggram_tab_", "nggram_history_retention", "nggram_avatar_corners", "nggram_chat_long_press", "nggram_look_", "nggram_icon_pack", "nggram_cmode_", "nggram_update_channel", "nggram_download_boost_level", "nggram_swipe_", "nggram_tr_provider", NggramSettings.KEY_INLINE_VIDEO_START, NggramSettings.KEY_ENTER_TO_SEND, NggramSettings.KEY_PANE_LIST_WIDTH, NggramSettings.KEY_NOTIFICATION_ICON, NggramSettings.KEY_REACTION_BAR, NggramSettings.KEY_NAV_TABS, NggramSettings.KEY_NAV_PROFILE, NggramSettings.KEY_NAV_STYLE, NggramSettings.KEY_NAV_FAB, NggramSettings.KEY_NAV_SCROLL, NggramSettings.KEY_UNDO_SEND, NggramSettings.KEY_ACTIVITY_BAR,
    com.dpkydv.nggram.later.NggramLater.KEY_WAKE_EARLY, // Later
    NggramSettings.KEY_GRID_COLUMNS, // Photo grids resized with two fingers
    NggramSettings.KEY_TIME_PICKER, // Wheels, clock or typing, as used last
    NggramSettings.KEY_APP_FONT, // Font (Appearance): applies at the next start
    NggramSettings.KEY_APP_SIZE, // App size (Appearance): applies at the next start
    NggramSettings.KEY_KEEP_SCREEN_ON, // Keep screen on (Media, links and camera)
    NggramSettings.KEY_CHECKIN_TIMER, NggramSettings.KEY_CHECKIN_GRACE, NggramSettings.KEY_CHECKIN_RADIUS, // Check In
    NggramSettings.KEY_COLOR_SOURCE, NggramSettings.KEY_COLOR_SEED, NggramSettings.KEY_COLOR_STYLE, // Colours (Appearance)
    NggramSettings.KEY_FORWARD_SENDER, // Forwarding (Messages)
    NggramSettings.KEY_MENU_STYLE, // Menus (Appearance): Sheets or Compact popups
    NggramSettings.KEY_SETTINGS_HOME, // Settings page (Appearance): List or Cards
    NggramSettings.KEY_LOADING_SHAPES, // Loading shapes (Appearance)
    NggramSettings.KEY_CHAT_SWIPE, // Swipe a chat left (Chat list)
    NggramSettings.KEY_PROFILE_TAB, // Default profile tab (Messages)
    NggramSettings.KEY_NIGHT_SURFACES, // Pure black or Night blue (Appearance)
    // Chat export's last media types and size limit: the exact keys (a bare "nggram_export_" prefix would read the
    // running export's string key as an int)
    com.dpkydv.nggram.export.ExportOptions.KEY_TYPES, com.dpkydv.nggram.export.ExportOptions.KEY_SIZE_MB};
  /** Data rather than settings: exported and imported, but kept by {@link #reset}. */
  private static final String[] LONG_PREFIXES = {"nggram_bm_"};

  private static LevelDB pmc () {
    return Settings.instance().pmc();
  }

  /** All settings as JSON. */
  public static String export () {
    try {
      JSONObject booleans = new JSONObject(), strings = new JSONObject(), ints = new JSONObject();
      for (String prefix : BOOLEAN_PREFIXES) {
        for (LevelDB.Entry entry : pmc().find(prefix)) {
          if (isBooleanKey(entry.key()) && !isPerAccountKey(entry.key())) {
            booleans.put(entry.key(), entry.asBoolean());
          }
        }
      }
      for (String prefix : STRING_PREFIXES) {
        for (LevelDB.Entry entry : pmc().find(prefix)) {
          strings.put(entry.key(), pmc().getString(entry.key(), ""));
        }
      }
      for (String prefix : INT_PREFIXES) {
        for (LevelDB.Entry entry : pmc().find(prefix)) {
          // A font of your own is a file, which isn't in the backup (and its name is no number)
          final boolean isOwnFont = entry.key().equals(NggramSettings.KEY_APP_FONT_OWN) || entry.key().equals(NggramSettings.KEY_APP_FONT) && entry.asInt() == com.dpkydv.nggram.appearance.NggramFonts.OWN;
          if (!entry.key().startsWith("nggram_tabs_side_") && !isOwnFont) {
            ints.put(entry.key(), entry.asInt());
          }
        }
      }
      JSONObject longs = new JSONObject();
      for (String prefix : LONG_PREFIXES) {
        for (LevelDB.Entry entry : pmc().find(prefix)) {
          longs.put(entry.key(), entry.asLong());
        }
      }
      JSONObject root = new JSONObject();
      root.put("app", "NGgram");
      root.put("version", 1);
      root.put("booleans", booleans);
      root.put("strings", strings);
      root.put("ints", ints);
      root.put("longs", longs);
      root.put("accounts", exportAccounts());
      return root.toString(2);
    } catch (Throwable t) {
      return "{}";
    }
  }

  private static boolean hasPrefix (String key, String[] prefixes) {
    for (String prefix : prefixes) {
      if (key.startsWith(prefix)) {
        return true;
      }
    }
    return false;
  }

  private static boolean isBooleanKey (String key) {
    for (String prefix : BOOLEAN_PREFIXES) {
      if (prefix.endsWith("_") ? key.startsWith(prefix) : key.equals(prefix)) {
        return true;
      }
    }
    return false;
  }

  /** {@code json} is a settings backup made by {@link #export} (the app marker), without importing anything. */
  public static boolean isBackup (String json) {
    try {
      return "NGgram".equals(new JSONObject(json.trim()).optString("app"));
    } catch (Throwable t) {
      return false;
    }
  }

  /** Imports settings exported by {@link #export}. Returns the number of values set, or -1 if it isn't a backup. */
  public static int importJson (String json) {
    try {
      JSONObject root = new JSONObject(json.trim());
      if (!"NGgram".equals(root.optString("app"))) {
        return -1;
      }
      int count = 0;
      JSONObject booleans = root.optJSONObject("booleans");
      if (booleans != null) {
        for (Iterator<String> it = booleans.keys(); it.hasNext(); ) {
          String key = it.next();
          if (key.startsWith("nggram_") && isBooleanKey(key) && !isPerAccountKey(key)) {
            pmc().putBoolean(key, booleans.getBoolean(key));
            count++;
          }
        }
        if (booleans.has(NggramSettings.KEY_INLINE_VIDEO)) {
          // The restored Play videos in chat choice counts as one made after the one-time switch-on
          // (NggramSettings.loadInlineVideo), which would otherwise turn it back on at the next start.
          pmc().putBoolean(NggramSettings.KEY_INLINE_VIDEO_V2, true);
        }
      }
      JSONObject strings = root.optJSONObject("strings");
      if (strings != null) {
        for (Iterator<String> it = strings.keys(); it.hasNext(); ) {
          String key = it.next();
          if (key.equals("nggram_filters") || key.startsWith("nggram_ln_") || key.startsWith(com.dpkydv.nggram.chats.NggramListMenu.KEY_PREFIX) || key.startsWith(com.dpkydv.nggram.chats.NggramLocalTime.PREFIX) || key.equals(NggramSettings.KEY_KEYWORDS) || key.equals("nggram_menu_hidden") || key.equals(com.dpkydv.nggram.chats.NggramMessageMenu.KEY_MORE) || key.equals(com.dpkydv.nggram.chats.NggramChatMenu.KEY_HIDDEN) || key.equals(com.dpkydv.nggram.chats.NggramChatMenu.KEY_MORE) || key.equals(com.dpkydv.nggram.chats.NggramMessageMenu.KEY_IN_MENU) || key.startsWith(NggramReorder.KEY_PREFIX) || key.equals(NggramSettings.KEY_TR_TARGET)) {
            pmc().putString(key, strings.getString(key));
            count++;
          }
        }
      }
      JSONObject ints = root.optJSONObject("ints");
      if (ints != null) {
        for (Iterator<String> it = ints.keys(); it.hasNext(); ) {
          String key = it.next();
          if (key.startsWith("nggram_tab_") || key.startsWith("nggram_cmode_") || key.equals("nggram_history_retention") || key.equals("nggram_avatar_corners") || key.equals("nggram_chat_long_press") || key.equals("nggram_download_boost_level") || key.equals("nggram_swipe_left") || key.equals("nggram_swipe_right") || key.equals(NggramSettings.KEY_DOUBLE_TAP_RECEIVED) || key.equals(NggramSettings.KEY_DOUBLE_TAP_OWN) || key.equals("nggram_tr_provider") || key.equals(NggramSettings.KEY_INLINE_VIDEO_START) || key.equals(NggramSettings.KEY_ENTER_TO_SEND) || key.equals(NggramSettings.KEY_PANE_LIST_WIDTH) || key.equals(NggramSettings.KEY_NOTIFICATION_ICON) || key.equals(NggramSettings.KEY_REACTION_BAR) || key.equals(NggramSettings.KEY_NAV_TABS) || key.equals(NggramSettings.KEY_NAV_PROFILE) || key.equals(NggramSettings.KEY_NAV_STYLE) || key.equals(NggramSettings.KEY_NAV_FAB) || key.equals(NggramSettings.KEY_NAV_SCROLL) || key.equals(NggramSettings.KEY_UNDO_SEND) || key.equals(NggramSettings.KEY_ACTIVITY_BAR) ||
            key.startsWith("nggram_look_") || key.equals(com.dpkydv.nggram.appearance.NggramIconPack.KEY) || key.equals("nggram_update_channel") || // Chat look, Icons, Updates
            key.equals(com.dpkydv.nggram.later.NggramLater.KEY_WAKE_EARLY) || // Later
            key.equals(NggramSettings.KEY_APP_FONT) || // Font
            key.equals(NggramSettings.KEY_APP_SIZE) || // App size
            key.equals(NggramSettings.KEY_KEEP_SCREEN_ON) || // Keep screen on
            key.equals(NggramSettings.KEY_CHECKIN_TIMER) || key.equals(NggramSettings.KEY_CHECKIN_GRACE) || key.equals(NggramSettings.KEY_CHECKIN_RADIUS) || // Check In
            key.equals(NggramSettings.KEY_COLOR_SOURCE) || key.equals(NggramSettings.KEY_COLOR_SEED) || key.equals(NggramSettings.KEY_COLOR_STYLE) || // Colours
            key.equals(NggramSettings.KEY_FORWARD_SENDER) || // Forwarding
            key.equals(NggramSettings.KEY_MENU_STYLE) || // Menus
            key.equals(NggramSettings.KEY_SETTINGS_HOME) || // Settings page
            key.equals(NggramSettings.KEY_LOADING_SHAPES) || // Loading shapes
            key.equals(NggramSettings.KEY_CHAT_SWIPE) || // Swipe a chat left
            key.equals(NggramSettings.KEY_TIME_PICKER) || // Wheels, clock or typing
            key.startsWith(NggramSettings.KEY_GRID_COLUMNS) || // Photo grids resized with two fingers
            key.equals(NggramSettings.KEY_NIGHT_SURFACES) || // Pure black or Night blue
            key.equals(com.dpkydv.nggram.export.ExportOptions.KEY_TYPES) || key.equals(com.dpkydv.nggram.export.ExportOptions.KEY_SIZE_MB)) { // Chat export
            pmc().putInt(key, ints.getInt(key));
            count++;
          }
        }
      }
      JSONObject longs = root.optJSONObject("longs");
      if (longs != null) {
        for (Iterator<String> it = longs.keys(); it.hasNext(); ) {
          String key = it.next();
          if (hasPrefix(key, LONG_PREFIXES)) {
            pmc().putLong(key, longs.getLong(key));
            count++;
          }
        }
      }
      JSONObject accounts = root.optJSONObject("accounts");
      if (accounts != null) {
        count += importAccounts(accounts);
      }
      com.dpkydv.nggram.alerts.NggramKeywordAlerts.onWordsChanged();
      return count;
    } catch (Throwable t) {
      return -1;
    }
  }

  /** Removes every NGgram setting (not the message history or the login). The app restarts to apply defaults. */
  public static void reset () {
    for (String prefix : BOOLEAN_PREFIXES) {
      pmc().removeByPrefix(prefix);
    }
    for (String prefix : STRING_PREFIXES) {
      pmc().removeByPrefix(prefix);
    }
    for (String prefix : INT_PREFIXES) {
      pmc().removeByPrefix(prefix);
    }
    // Ghost mode is off after a reset: counters lowered on this device go back to the server's.
    com.dpkydv.nggram.ghost.NggramLocalRead.clearAll();
    com.dpkydv.nggram.chats.NggramAutoTranslate.reload();
    com.dpkydv.nggram.chats.NggramChatMenu.reload();
    com.dpkydv.nggram.chats.NggramListMenu.reload();
    com.dpkydv.nggram.alerts.NggramKeywordAlerts.onWordsChanged();
  }
}
