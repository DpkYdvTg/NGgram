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

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.dpkydv.nggram.appearance.NggramChoice;
import com.dpkydv.nggram.ghost.NggramGhost;
import com.dpkydv.nggram.update.NggramUpdateScreen;
import com.dpkydv.nggram.update.NggramUpdates;

import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.component.base.TogglerView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.AppUpdater;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * NGgram's own settings: a short list of categories, each opening its own page (the same controller with a section).
 * Every setting has one home page: Settings › NGgram › category › page at most. A row that also fits elsewhere (Telegram
 * X's pages, another category) is a link there that opens its home and points at it. The Compose pages
 * (com.dpkydv.nggram.compose.pages) show the same rows with the same words.
 */
public final class NggramSettingsController extends RecyclerViewController<Integer> implements View.OnClickListener, View.OnLongClickListener, AppUpdater.Listener {
  // Never renumber: new sections get the next number (search recents and deep links keep them).
  public static final int SECTION_MAIN = 0, SECTION_APPEARANCE = 1, SECTION_GHOST = 2, SECTION_HISTORY = 3,
    SECTION_CHATS = 4, SECTION_PRIVACY = 5, SECTION_NETWORK = 6, SECTION_BACKUP = 7, SECTION_UPDATES = 8,
    SECTION_CHAT_LIST = 9, SECTION_TRANSLATION = 10, SECTION_FILTERS = 11, SECTION_ACTIVITY = 12, SECTION_LARGE_SCREENS = 13,
    SECTION_MESSAGE_BOX = 14, SECTION_VOICE_TO_TEXT = 15, SECTION_XDRIVE = 16, SECTION_CHECK_IN = 17,
    SECTION_KEYWORDS = 18, SECTION_TEXT_ICONS = 19, SECTION_MENUS_BARS = 20, SECTION_COLORS_NIGHT = 21, SECTION_GESTURES = 22,
    SECTION_CHAT_MENUS = 23, SECTION_GROUPS_PROFILES = 24;
  /** Chats and messages: the page that was Chats, then Messages (same id). */
  public static final int SECTION_MESSAGES = SECTION_CHATS;
  // SECTION_GHOST and SECTION_PRIVACY are one page, Ghost mode, saved as SECTION_PRIVACY (see section() and ghost()). The
  // rest of NGgram's privacy is on Telegram X's Privacy and Security › This device (SettingsPrivacyController).

  /** Pages the settings search reads, in the main page's order. Add a new section here. */
  static final int[] SEARCH_SECTIONS = {
    SECTION_MAIN, SECTION_APPEARANCE, SECTION_COLORS_NIGHT, SECTION_TEXT_ICONS, SECTION_MENUS_BARS, SECTION_LARGE_SCREENS, SECTION_CHAT_LIST, SECTION_MESSAGES, SECTION_GESTURES, SECTION_MESSAGE_BOX, SECTION_CHAT_MENUS, SECTION_GROUPS_PROFILES,
    SECTION_VOICE_TO_TEXT, SECTION_XDRIVE, SECTION_PRIVACY,
    SECTION_ACTIVITY, SECTION_KEYWORDS, SECTION_CHECK_IN, SECTION_TRANSLATION, SECTION_FILTERS, SECTION_HISTORY, SECTION_BACKUP,
    SECTION_UPDATES
  };

  /**
   * The section whose page opens [section] (Large screens and foldables is a page of Appearance, Gestures, Message box and
   * sending, Chat menus, Groups, channels and profiles, Voice to text and XDrive are pages of Chats and messages), or SECTION_MAIN for the categories (App updates too: About ›
   * Version and Telegram X's App updates open it).
   */
  static int sectionParent (int section) {
    switch (section) {
      case SECTION_COLORS_NIGHT:
      case SECTION_TEXT_ICONS:
      case SECTION_MENUS_BARS:
      case SECTION_LARGE_SCREENS: return SECTION_APPEARANCE;
      case SECTION_GESTURES:
      case SECTION_CHAT_MENUS:
      case SECTION_GROUPS_PROFILES:
      case SECTION_MESSAGE_BOX:
      case SECTION_VOICE_TO_TEXT:
      case SECTION_XDRIVE: return SECTION_MESSAGES;
      default: return SECTION_MAIN;
    }
  }

  /** One Settings: Telegram X's Settings with NGgram's pages in its groups (Settings layout: not Classic). */
  static boolean oneSettings () {
    return !NggramSettings.instance().classicSettingsLayout();
  }

  /**
   * The path to a page as the user walks it, from below Settings to the page itself: Privacy and security › Filters,
   * Chats and messages › Message box and sending. With Classic settings layout, from below the NGgram page.
   */
  static List<String> sectionPath (int section) {
    List<String> path = new ArrayList<>(3);
    @StringRes int group = oneSettings() ? sectionGroup(section) : 0;
    if (group != 0) {
      path.add(com.dpkydv.nggram.appearance.NggramR5Lists.label(group));
    }
    int parent = sectionParent(section);
    if (parent != SECTION_MAIN) {
      path.add(Lang.getString(sectionTitleRes(parent)));
    }
    path.add(Lang.getString(sectionTitleRes(section)));
    return path;
  }

  /** One Settings: the row of the main Settings page whose page opens [section] (NggramSettingsLinks); 0: a row of its own. */
  private static @StringRes int sectionGroup (int section) {
    switch (section) {
      case SECTION_GHOST:
      case SECTION_PRIVACY:
      case SECTION_FILTERS:
      case SECTION_HISTORY: return R.string.PrivacySettings;
      case SECTION_ACTIVITY:
      case SECTION_KEYWORDS:
      case SECTION_CHECK_IN: return R.string.NggramMainNotifications;
      case SECTION_TRANSLATION: return R.string.NggramMainLanguage;
      case SECTION_BACKUP: return R.string.NggramMainAdvanced;
      default: return 0;
    }
  }

  /**
   * One Settings: where a row of NGgram's own main page (Classic settings layout only) is now, for the settings search;
   * null: it has no row, or Telegram X's part of the search has it (Translation, the version).
   */
  static @androidx.annotation.Nullable List<String> mainRowPath (@IdRes int id) {
    List<String> path = new ArrayList<>(2);
    if (id == R.id.btn_nggramLogsShare) {
      path.add(Lang.getString(R.string.NggramMainAdvanced));
    } else if (id == R.id.btn_nggramGuide || id == R.id.btn_nggramWhatsNew || id == R.id.btn_nggramAboutSupport) {
      path.add(Lang.getString(R.string.Settings));
      path.add(Lang.getString(R.string.NggramAbout));
    } else {
      int section = sectionOfMainRow(id);
      if (section == SECTION_MAIN || section == SECTION_TRANSLATION) {
        return null;
      }
      @StringRes int group = sectionGroup(section);
      path.add(group != 0 ? com.dpkydv.nggram.appearance.NggramR5Lists.label(group) : Lang.getString(R.string.Settings));
    }
    return path;
  }

  /** Pages further in (their own controllers) that the settings search reads too. */
  static final int SUB_SIDE_MENU = 1, SUB_CHAT_ACTIONS = 2, SUB_MESSAGE_MENU = 3, SUB_INPUT_BUTTONS = 4,
    SUB_WORD_FILTERS = 5, SUB_HIDDEN_PEOPLE = 6, SUB_HEADER_BUTTONS = 7, SUB_CHAT_MENU = 8, SUB_SHARE_OPTIONS = 9, SUB_ROW_MENU = 10, SUB_PROFILE_MENU = 11, SUB_ATTACH_TABS = 12;
  static final int[] SEARCH_SUB_PAGES = {
    SUB_SIDE_MENU, SUB_CHAT_ACTIONS, SUB_ROW_MENU, SUB_MESSAGE_MENU, SUB_CHAT_MENU, SUB_PROFILE_MENU, SUB_SHARE_OPTIONS, SUB_INPUT_BUTTONS, SUB_ATTACH_TABS, SUB_WORD_FILTERS, SUB_HIDDEN_PEOPLE, SUB_HEADER_BUTTONS
  };

  private SettingsAdapter adapter;

  // Settings search (the universal one: NGgram's rows first, then Telegram X's)
  private @IdRes int highlightId; // row to scroll to and flash once shown
  private com.dpkydv.nggram.search.SearchIndex searchIndex;
  private boolean showingResults;
  private View lastTouchView; // where a result row was last touched (switch vs. row)
  private float lastTouchX;

  private boolean manualUpdateCheck; // Updates: show the result of "Check for updates"

  public NggramSettingsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  public static NggramSettingsController section (Context context, Tdlib tdlib, int section) {
    NggramSettingsController c = new NggramSettingsController(context, tdlib);
    c.setArguments(section == SECTION_GHOST ? SECTION_PRIVACY : section);
    return c;
  }

  /**
   * A section page that scrolls to one row and flashes it once shown: settings search, and shortcuts from Telegram X's
   * pages (for example Translation at R.id.btn_nggramTrProvider).
   */
  public static NggramSettingsController section (Context context, Tdlib tdlib, int section, @IdRes int highlightId) {
    NggramSettingsController c = section(context, tdlib, section);
    c.highlightId = highlightId;
    return c;
  }

  /**
   * Ghost mode settings. Opened by Privacy and Security's Ghost mode row, the main screen's ghost button, a long
   * press on the side menu's Ghost mode switch, a long press on the Quick Settings tile and What's new.
   */
  public static NggramSettingsController ghost (Context context, Tdlib tdlib) {
    return section(context, tdlib, SECTION_PRIVACY);
  }

  private int section () {
    Integer section = getArguments();
    return section != null ? section : SECTION_MAIN;
  }

  @Override
  public int getId () {
    return section() == SECTION_MAIN ? R.id.controller_nggramSettings : R.id.controller_nggramSettingsSection;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(sectionTitleRes(section()));
  }

  static @StringRes int sectionTitleRes (int section) {
    switch (section) {
      case SECTION_APPEARANCE: return R.string.NggramAppearance;
      case SECTION_CHAT_LIST: return R.string.NggramChatList;
      case SECTION_MESSAGES: return R.string.NggramMessages;
      case SECTION_GESTURES: return R.string.NggramHeaderGestures;
      case SECTION_CHAT_MENUS: return R.string.NggramChatMenus;
      case SECTION_GROUPS_PROFILES: return R.string.NggramGroupsProfiles;
      case SECTION_MESSAGE_BOX: return R.string.NggramMessageBoxPage;
      case SECTION_VOICE_TO_TEXT: return R.string.NggramSpeechTitle;
      case SECTION_XDRIVE: return R.string.NggramXDrive;
      case SECTION_TRANSLATION: return R.string.NggramTranslation;
      case SECTION_GHOST:
      case SECTION_PRIVACY: return R.string.NggramGhostMode;
      case SECTION_FILTERS: return R.string.NggramFilters;
      case SECTION_HISTORY: return R.string.NggramHistory;
      case SECTION_BACKUP: return R.string.NggramBackup;
      case SECTION_UPDATES: return R.string.NggramUpdates;
      case SECTION_ACTIVITY: return R.string.NggramActivitySection;
      case SECTION_CHECK_IN: return R.string.NggramCheckInHeader;
      case SECTION_KEYWORDS: return R.string.NggramKeywords;
      case SECTION_LARGE_SCREENS: return R.string.NggramLargeScreens;
      case SECTION_TEXT_ICONS: return R.string.NggramTextIcons;
      case SECTION_MENUS_BARS: return R.string.NggramMenusBars;
      case SECTION_COLORS_NIGHT: return R.string.NggramColorsNight;
      default: return R.string.NggramSettings;
    }
  }

  /** Same icons as the main page's category rows; search results without their own icon use them. */
  static @DrawableRes int sectionIcon (int section) {
    switch (section) {
      case SECTION_APPEARANCE: return R.drawable.baseline_palette_24;
      case SECTION_CHAT_LIST: return R.drawable.baseline_forum_24;
      case SECTION_MESSAGES: return R.drawable.baseline_chat_bubble_24;
      case SECTION_GESTURES: return R.drawable.baseline_gesture_24;
      case SECTION_CHAT_MENUS: return R.drawable.baseline_more_horiz_24;
      case SECTION_GROUPS_PROFILES: return R.drawable.baseline_group_24;
      case SECTION_MESSAGE_BOX: return R.drawable.deproko_baseline_send_24;
      case SECTION_VOICE_TO_TEXT: return R.drawable.baseline_mic_24;
      case SECTION_XDRIVE: return R.drawable.baseline_cloud_24;
      case SECTION_TRANSLATION: return R.drawable.baseline_translate_24;
      case SECTION_GHOST:
      case SECTION_PRIVACY: return R.drawable.baseline_ghost_24;
      case SECTION_FILTERS: return R.drawable.baseline_filter_variant_remove_24;
      case SECTION_HISTORY: return R.drawable.baseline_history_24;
      case SECTION_BACKUP: return R.drawable.baseline_import_export_24;
      case SECTION_UPDATES: return R.drawable.baseline_system_update_24;
      case SECTION_ACTIVITY: return R.drawable.baseline_notifications_active_24;
      case SECTION_CHECK_IN: return R.drawable.baseline_location_on_24;
      case SECTION_KEYWORDS: return R.drawable.baseline_search_24;
      case SECTION_LARGE_SCREENS: return R.drawable.baseline_devices_other_24;
      case SECTION_TEXT_ICONS: return R.drawable.baseline_format_text_24;
      case SECTION_MENUS_BARS: return R.drawable.baseline_layers_24;
      case SECTION_COLORS_NIGHT: return R.drawable.baseline_palette_24;
      default: return R.drawable.baseline_settings_24;
    }
  }

  // Pages further in, for the settings search

  /** The section whose page opens it. */
  static int subPageParent (int subPage) {
    switch (subPage) {
      case SUB_SIDE_MENU:
      case SUB_CHAT_ACTIONS:
      case SUB_ROW_MENU:
      case SUB_HEADER_BUTTONS: return SECTION_CHAT_LIST;
      case SUB_MESSAGE_MENU:
      case SUB_CHAT_MENU:
      case SUB_PROFILE_MENU: return SECTION_CHAT_MENUS;
      case SUB_SHARE_OPTIONS:
      case SUB_ATTACH_TABS:
      case SUB_INPUT_BUTTONS: return SECTION_MESSAGE_BOX;
      case SUB_WORD_FILTERS:
      case SUB_HIDDEN_PEOPLE: return SECTION_FILTERS;
      default: return SECTION_MAIN;
    }
  }

  static @StringRes int subPageTitleRes (int subPage) {
    switch (subPage) {
      case SUB_CHAT_ACTIONS: return R.string.NggramChatActionsOrder;
      case SUB_HEADER_BUTTONS: return R.string.NggramHeaderButtons;
      case SUB_MESSAGE_MENU: return R.string.NggramMessageMenu;
      case SUB_CHAT_MENU: return R.string.NggramChatMenu;
      case SUB_ROW_MENU: return R.string.NggramRowMenu;
      case SUB_PROFILE_MENU: return R.string.NggramProfileMenu;
      case SUB_ATTACH_TABS: return R.string.NggramAttachTabs;
      case SUB_SHARE_OPTIONS: return R.string.NggramShareOptions;
      case SUB_INPUT_BUTTONS: return R.string.NggramInputButtons;
      case SUB_WORD_FILTERS: return R.string.NggramWordFilters;
      case SUB_HIDDEN_PEOPLE: return R.string.NggramShadowBanned;
      case SUB_SIDE_MENU:
      default: return R.string.NggramSideMenu;
    }
  }

  static @DrawableRes int subPageIcon (int subPage) {
    return sectionIcon(subPageParent(subPage));
  }

  /** Rows of a page further in, read from that page's own list. */
  List<ListItem> buildSubPageItems (int subPage) {
    switch (subPage) {
      case SUB_CHAT_ACTIONS: return com.dpkydv.nggram.chats.NggramChatActionsController.buildItems();
      case SUB_HEADER_BUTTONS: return com.dpkydv.nggram.chats.NggramHeaderButtonsController.buildItems();
      case SUB_MESSAGE_MENU: return com.dpkydv.nggram.chats.NggramMessageMenuController.buildItems();
      case SUB_CHAT_MENU: return com.dpkydv.nggram.chats.NggramChatMenuController.buildItems();
      case SUB_ROW_MENU: return com.dpkydv.nggram.chats.NggramListMenuController.buildItems(com.dpkydv.nggram.chats.NggramListMenu.ROW);
      case SUB_PROFILE_MENU: return com.dpkydv.nggram.chats.NggramListMenuController.buildItems(com.dpkydv.nggram.chats.NggramListMenu.PROFILE);
      case SUB_ATTACH_TABS: return com.dpkydv.nggram.chats.NggramListMenuController.buildItems(com.dpkydv.nggram.chats.NggramListMenu.ATTACH);
      case SUB_SHARE_OPTIONS: return com.dpkydv.nggram.chats.NggramShareOptionsController.buildItems();
      case SUB_INPUT_BUTTONS: return com.dpkydv.nggram.chats.NggramInputButtonsController.buildItems();
      case SUB_WORD_FILTERS: {
        List<ListItem> items = com.dpkydv.nggram.chats.NggramFiltersController.buildItems(false);
        List<ListItem> rows = new ArrayList<>(items.size());
        for (ListItem item : items) {
          if (item.getId() != R.id.btn_nggramFilter) { // the words themselves are the user's, not settings
            rows.add(item);
          }
        }
        return rows;
      }
      case SUB_HIDDEN_PEOPLE: return com.dpkydv.nggram.chats.NggramFiltersController.buildItems(true);
      case SUB_SIDE_MENU: return NggramDrawerItemsController.buildItems();
      default: return new ArrayList<>();
    }
  }

  private RecyclerViewController<?> openSubPage (int subPage) {
    return subPage(context, tdlib, subPage);
  }

  /** A page further in (SUB_*), as its row opens it; the settings search opens it the same way. */
  public static RecyclerViewController<?> subPage (Context context, Tdlib tdlib, int subPage) {
    switch (subPage) {
      case SUB_CHAT_ACTIONS: return new com.dpkydv.nggram.chats.NggramChatActionsController(context, tdlib);
      case SUB_HEADER_BUTTONS: return new com.dpkydv.nggram.chats.NggramHeaderButtonsController(context, tdlib);
      case SUB_MESSAGE_MENU: return new com.dpkydv.nggram.chats.NggramMessageMenuController(context, tdlib);
      case SUB_CHAT_MENU: return new com.dpkydv.nggram.chats.NggramChatMenuController(context, tdlib);
      case SUB_ROW_MENU: return new com.dpkydv.nggram.chats.NggramListMenuController(context, tdlib, com.dpkydv.nggram.chats.NggramListMenu.ROW);
      case SUB_PROFILE_MENU: return new com.dpkydv.nggram.chats.NggramListMenuController(context, tdlib, com.dpkydv.nggram.chats.NggramListMenu.PROFILE);
      case SUB_ATTACH_TABS: return new com.dpkydv.nggram.chats.NggramListMenuController(context, tdlib, com.dpkydv.nggram.chats.NggramListMenu.ATTACH);
      case SUB_SHARE_OPTIONS: return new com.dpkydv.nggram.chats.NggramShareOptionsController(context, tdlib);
      case SUB_INPUT_BUTTONS: return new com.dpkydv.nggram.chats.NggramInputButtonsController(context, tdlib);
      case SUB_WORD_FILTERS: return com.dpkydv.nggram.chats.NggramFiltersController.words(context, tdlib);
      case SUB_HIDDEN_PEOPLE: return com.dpkydv.nggram.chats.NggramFiltersController.people(context, tdlib);
      case SUB_SIDE_MENU:
      default: return new NggramDrawerItemsController(context, tdlib);
    }
  }

  /** The section a category row of the main page opens; SECTION_MAIN for its other rows. */
  static int sectionOfMainRow (@IdRes int id) {
    if (id == R.id.btn_nggramSectionAppearance) {
      return SECTION_APPEARANCE;
    } else if (id == R.id.btn_nggramSectionChatList) {
      return SECTION_CHAT_LIST;
    } else if (id == R.id.btn_nggramSectionChats) {
      return SECTION_MESSAGES;
    } else if (id == R.id.btn_nggramSectionTranslation) {
      return SECTION_TRANSLATION;
    } else if (id == R.id.btn_nggramSectionActivity) {
      return SECTION_ACTIVITY;
    } else if (id == R.id.btn_nggramSectionCheckIn) {
      return SECTION_CHECK_IN;
    } else if (id == R.id.btn_nggramSectionKeywords) {
      return SECTION_KEYWORDS;
    } else if (id == R.id.btn_nggramSectionPrivacy) {
      return SECTION_PRIVACY;
    } else if (id == R.id.btn_nggramSectionFilters) {
      return SECTION_FILTERS;
    } else if (id == R.id.btn_nggramSectionHistory) {
      return SECTION_HISTORY;
    } else if (id == R.id.btn_nggramSectionUpdates) {
      return SECTION_UPDATES;
    } else if (id == R.id.btn_nggramSectionBackup) {
      return SECTION_BACKUP;
    }
    return SECTION_MAIN;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    // The owner's test channel: looked up now, so Test builds shows in the update channels without waiting for a check
    if (section() == SECTION_UPDATES) {
      NggramUpdates.findTestChannel(tdlib, () -> {
        if (!isDestroyed()) {
          updateUpdateRows();
        }
      });
    }
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        NggramSettings settings = NggramSettings.instance();
        @IdRes int id = item.getId();
        // A fixed line under the title (toggle(), link() with a subtitle); values below replace it.
        CharSequence subtitle = item.getCharSequenceValue();
        if (subtitle != null) {
          view.setData(subtitle);
        }
        if (id == R.id.btn_nggramSectionAppearance) {
          view.setData(R.string.NggramAppearanceSummary);
        } else if (id == R.id.btn_nggramSectionChatList) {
          view.setData(R.string.NggramChatListSummary);
        } else if (id == R.id.btn_nggramSectionChats) {
          view.setData(R.string.NggramMessagesSummary);
        } else if (id == R.id.btn_nggramSectionTranslation) {
          view.setData(R.string.NggramTranslationSummary);
        } else if (id == R.id.btn_nggramSectionActivity) {
          view.setData(R.string.NggramActivitySectionSummary);
        } else if (id == R.id.btn_nggramSectionCheckIn) {
          view.setData(R.string.NggramCheckInPageSub);
        } else if (id == R.id.btn_nggramSectionKeywords) {
          view.setData(R.string.NggramKeywordsPageSub);
        } else if (id == R.id.btn_nggramKeywordAlerts) {
          view.getToggler().setRadioEnabled(settings.keywordAlerts(), isUpdate);
        } else if (id == R.id.btn_nggramKeywordChannels) {
          view.getToggler().setRadioEnabled(settings.keywordChannels(), isUpdate);
          setReason(view, NggramSettingDeps.keywordReason());
        } else if (id == R.id.btn_nggramSideMenu) {
          int hidden = NggramDrawerItemsController.hiddenCount();
          view.setData(hidden > 0 ? Lang.getString(R.string.NggramHiddenCount, hidden) : Lang.getString(R.string.NggramSideMenuSummary));
        } else if (id == R.id.btn_nggramSectionPrivacy) {
          view.setData(NggramSettingDeps.ghostSummary());
        } else if (id == R.id.btn_nggramSectionFilters) {
          view.setData(R.string.NggramFiltersSummary);
        } else if (id == R.id.btn_nggramSectionHistory) {
          view.setData(R.string.NggramHistorySummary);
        } else if (id == R.id.btn_nggramSectionBackup) {
          view.setData(R.string.NggramBackupSummary);
        } else if (id == R.id.btn_nggramSectionUpdates) {
          view.setData(R.string.NggramUpdatesSummary);
        } else if (id == R.id.btn_nggramUpdateChannel) {
          view.setData(NggramUpdates.channelName(NggramUpdates.channel()));
        } else if (id == R.id.btn_nggramUpdateMode) {
          view.setData(NggramUpdates.modeName(Settings.instance().getAutoUpdateMode()));
          view.setEnabled(NggramUpdates.channel() != NggramUpdates.CHANNEL_OFF);
        } else if (id == R.id.btn_nggramUpdateInstalled) {
          // The build's own kind, from its post; the channel picked above is a separate setting.
          int kind = NggramUpdates.installedKind();
          view.setData(kind == -1 ? com.dpkydv.nggram.update.NggramVersion.withBuild() : Lang.getString(R.string.NggramUpdateInstalledValue, com.dpkydv.nggram.update.NggramVersion.withBuild(), Lang.getString(NggramUpdates.kindName(kind))));
        } else if (id == R.id.btn_nggramUpdateCheck) {
          if (!(item.getData() instanceof NggramSettingsSearch.Entry)) { // a search result keeps its title
            bindUpdateCheck(view, isUpdate);
          }
        } else if (id == R.id.btn_nggramThemes) {
          // Expressive design draws with the Material You colors whatever the theme: locked, the reason instead.
          boolean locked = NggramSettingDeps.themesLocked();
          view.setData(locked ? Lang.getString(R.string.NggramThemesExpressive) : currentThemeName());
          view.setEnabled(!locked);
        } else if (id == R.id.btn_nggramMaterialYou) {
          // Shown on and locked with Expressive design; the saved choice is kept for when it is off.
          boolean locked = NggramSettingDeps.themesLocked();
          view.getToggler().setRadioEnabled(locked || com.dpkydv.nggram.appearance.NggramMaterialYou.isEnabled(), isUpdate);
          if (locked) {
            view.setData(R.string.NggramMaterialYouExpressive);
          }
          view.setEnabled(!locked);
        } else if (id == R.id.btn_nggramAutoNightMode) {
          view.setData(NggramSettingDeps.autoNightModeName());
        } else if (id == R.id.btn_nggramExpressive) {
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled(), isUpdate);
        } else if (id == R.id.btn_reduceMotion) {
          view.getToggler().setRadioEnabled(Settings.instance().needReduceMotion(), isUpdate);
        } else if (id == R.id.btn_nggramShortMenus) {
          view.getToggler().setRadioEnabled(settings.shortMenus(), isUpdate);
        } else if (id == R.id.btn_nggramAvatarTint) {
          view.getToggler().setRadioEnabled(settings.avatarTint(), isUpdate);
        } else if (id == R.id.btn_nggramFrostedBars) {
          view.getToggler().setRadioEnabled(settings.frostedBars(), isUpdate);
        } else if (id == R.id.btn_nggramHaptics) {
          view.getToggler().setRadioEnabled(settings.hapticFeedback(), isUpdate);
        } else if (id == R.id.btn_nggramSnow) {
          view.getToggler().setRadioEnabled(settings.snow(), isUpdate);
        } else if (id == R.id.btn_nggramHoliday) {
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.appearance.NggramFestive.anyOn(), isUpdate);
        } else if (id == R.id.btn_nggramSantaHat) {
          view.getToggler().setRadioEnabled(settings.santaHat(), isUpdate);
        } else if (id == R.id.btn_nggramChristmasColors) {
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.appearance.NggramFestive.christmasColors(), isUpdate);
        } else if (id == R.id.btn_nggramChristmasThemes) {
          view.setData(R.string.NggramChristmasThemesSub);
        } else if (id == R.id.btn_nggramLoadingShapes) {
          view.setData(com.dpkydv.nggram.appearance.NggramLoadingShapes.name(com.dpkydv.nggram.appearance.NggramLoadingShapes.current()));
        } else if (id == R.id.btn_nggramSettingsHome) {
          view.setData(settings.settingsHome() == NggramSettings.SETTINGS_HOME_CARDS ? R.string.NggramSettingsHomeCards : R.string.NggramSettingsHomeList);
        } else if (id == R.id.btn_nggramMenuStyle) {
          view.setData(com.dpkydv.nggram.appearance.NggramCompactMenu.styleName(settings.menuStyle()));
        } else if (id == R.id.btn_nggramComposeTgx) {
          view.getToggler().setRadioEnabled(settings.composeTgxPages(), isUpdate);
        } else if (id == R.id.btn_nggramColorSource) {
          view.setData(com.dpkydv.nggram.appearance.NggramColorSource.summary());
          view.setEnabled(com.dpkydv.nggram.appearance.NggramColorSource.isAvailable());
        } else if (id == R.id.btn_nggramEmojiSet) {
          view.setData(emojiSetName());
        } else if (id == R.id.btn_nggramFont) {
          view.setData(com.dpkydv.nggram.appearance.NggramFonts.name(settings.appFont()));
        } else if (id == R.id.btn_systemFonts) {
          view.getToggler().setRadioEnabled(Settings.instance().useSystemFonts(), isUpdate);
        } else if (id == R.id.btn_nggramAppSize) {
          view.setData(com.dpkydv.nggram.appearance.NggramAppSize.name(settings.appSize()));
        } else if (id == R.id.btn_nggramHistoryRetention) {
          int days = settings.historyRetentionDays();
          view.setData(days == 0 ? Lang.getString(R.string.NggramRetentionForever) : Lang.getString(R.string.NggramRetentionDays, days));
        } else if (id == R.id.btn_nggramAppIcon) {
          view.setData(Lang.getString(com.dpkydv.nggram.appicons.NggramAppIcons.current(context).nameRes));
        } else if (id == R.id.btn_nggramNotificationIcon) {
          view.setData(notificationIconName(settings.notificationIcon()));
        } else if (id == R.id.btn_nggramAboutVersion) {
          view.setData(aboutVersionValue(context().appUpdater()));
        } else if (id == R.id.btn_nggramLogsShare) {
          view.setData(R.string.NggramLogsShareInfo);
        } else if (id == R.id.btn_nggramAboutBasedOn) {
          view.setData(BuildConfig.TGX_VERSION_NAME + " · " + Lang.getString(R.string.NggramAboutBasedOnInfo));
        } else if (id == R.id.btn_nggramAboutSupport) {
          view.setData(R.string.NggramAboutSupportInfo);
        } else if (id == R.id.btn_nggramBubblesChats) {
          view.getToggler().setRadioEnabled(tdlib.settings().chatStyle() == org.thunderdog.challegram.theme.ThemeManager.CHAT_STYLE_BUBBLES, isUpdate);
        } else if (id == R.id.btn_nggramBubblesChannels) {
          view.getToggler().setRadioEnabled(!tdlib.settings().forcePlainModeInChannels(), isUpdate);
        } else if (id == R.id.btn_nggramAvatarCorners) {
          view.setData(avatarCornersName(settings.avatarCorners()));
        } else if (id == R.id.btn_nggramChatFabsAvatarShape) {
          view.getToggler().setRadioEnabled(settings.chatFabsAvatarShape(), isUpdate);
        } else if (id == R.id.btn_nggramMatchIconPack) {
          view.getToggler().setRadioEnabled(settings.matchIconPack(), isUpdate);
        } else if (id == R.id.btn_nggramBotButtonIcons) {
          view.getToggler().setRadioEnabled(settings.botButtonIcons(), isUpdate);
        } else if (id == R.id.btn_nggramChatListView) {
          view.setData(com.dpkydv.nggram.chats.NggramChatListMode.name(org.thunderdog.challegram.unsorted.Settings.instance().getChatListMode()));
        } else if (id == R.id.btn_nggramChatListBigText) {
          // Only three lines have bigger text; otherwise the switch keeps the choice for when they are picked
          boolean bigText = com.dpkydv.nggram.chats.NggramChatListMode.isBigTextEnabled();
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.chats.NggramChatListMode.isBigTextChecked(), isUpdate);
          view.setData(bigText ? R.string.NggramChatListBigTextSub : R.string.NggramChatListBigTextOff);
          view.setEnabled(bigText);
        } else if (id == R.id.btn_useHoldToPreview) {
          view.getToggler().setRadioEnabled(Settings.instance().needPreviewChatOnHold(), isUpdate);
        } else if (id == R.id.btn_nggramChatLongPress) {
          view.setData(com.dpkydv.nggram.chats.NggramChatLongPress.modeName(settings.chatLongPress()));
          setReason(view, NggramSettingDeps.chatLongPressReason()); // needs Telegram X's Chat previews, the row above
        } else if (id == R.id.btn_nggramChatActionsOrder) {
          view.setData(NggramReorder.hasOrder(NggramReorder.CHAT_ACTIONS) ? R.string.NggramOrderCustom : R.string.NggramOrderDefault);
        } else if (id == R.id.btn_nggramMessageMenu) {
          int hidden = messageMenuHiddenCount();
          view.setData(hidden > 0 ? Lang.getString(R.string.NggramHiddenCount, hidden) : Lang.getString(NggramReorder.hasOrder(NggramReorder.MESSAGE_MENU) ? R.string.NggramOrderCustom : R.string.NggramOrderDefault));
        } else if (id == R.id.btn_nggramLiveCaptions) {
          view.getToggler().setRadioEnabled(settings.liveCaptions(), isUpdate);
        } else if (id == R.id.btn_nggramSpeechEngine || id == R.id.btn_nggramSpeech) { // the row that opens the page shows it too
          view.setData(com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechEngineName(settings.speechEngine()));
        } else if (id == R.id.btn_nggramSpeechGeminiKey) {
          String key = settings.geminiKey();
          view.setData(key.isEmpty() ? Lang.getString(R.string.NggramSpeechGeminiKeyNone) : com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechKeyMasked(key));
        } else if (id == R.id.btn_nggramSpeechGeminiModel) {
          view.setData(com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechModelName(settings.speechGeminiModel()));
        } else if (id == R.id.btn_nggramSpeechGeminiGetKey) {
          view.setData("aistudio.google.com/apikey");
        } else if (id == R.id.btn_nggramChatMenu) {
          int hidden = com.dpkydv.nggram.chats.NggramChatMenu.hiddenCount();
          view.setData(hidden > 0 ? Lang.getString(R.string.NggramHiddenCount, hidden) : Lang.getString(NggramReorder.hasOrder(NggramReorder.CHAT_MENU) ? R.string.NggramOrderCustom : R.string.NggramOrderDefault));
        } else if (id == R.id.btn_nggramRowMenu || id == R.id.btn_nggramProfileMenu || id == R.id.btn_nggramAttachTabs) {
          final com.dpkydv.nggram.chats.NggramListMenu menu = id == R.id.btn_nggramRowMenu ? com.dpkydv.nggram.chats.NggramListMenu.ROW : id == R.id.btn_nggramAttachTabs ? com.dpkydv.nggram.chats.NggramListMenu.ATTACH : com.dpkydv.nggram.chats.NggramListMenu.PROFILE;
          final int hidden = menu.hiddenCount();
          view.setData(hidden > 0 ? Lang.getString(R.string.NggramHiddenCount, hidden) : Lang.getString(menu.hasOrder() ? R.string.NggramOrderCustom : R.string.NggramOrderDefault));
        } else if (id == R.id.btn_nggramShareOptions) {
          view.setData(NggramReorder.hasOrder(NggramReorder.SHARE_OPTIONS) ? R.string.NggramOrderCustom : R.string.NggramOrderDefault);
        } else if (id == R.id.btn_nggramInputButtons) {
          int hidden = com.dpkydv.nggram.chats.NggramInputButtonsController.hiddenCount();
          view.setData(hidden > 0 ? Lang.getString(R.string.NggramHiddenCount, hidden) : Lang.getString(R.string.NggramAllShown));
        } else if (id == R.id.btn_nggramHeaderButtons) {
          int hidden = com.dpkydv.nggram.chats.NggramHeaderButtonsController.hiddenCount();
          view.setData(hidden > 0 ? Lang.getString(R.string.NggramHiddenCount, hidden) : Lang.getString(R.string.NggramAllShown));
        } else if (id == R.id.btn_nggramFilters) {
          int count = com.dpkydv.nggram.chats.NggramFilters.getFilters().size();
          view.setData(count == 0 ? Lang.getString(R.string.NggramNone) : count == 1 ? Lang.getString(R.string.NggramFilterCountOne) : Lang.getString(R.string.NggramFilterCount, count));
        } else if (id == R.id.btn_nggramHiddenPeople) {
          int count = com.dpkydv.nggram.chats.NggramFilters.shadowBannedCount(tdlib);
          view.setData(count == 0 ? Lang.getString(R.string.NggramNone) : count == 1 ? Lang.getString(R.string.NggramPeopleCountOne) : Lang.getString(R.string.NggramPeopleCount, count));
        } else if (id == R.id.btn_nggramChatSwipe) {
          view.setData(com.dpkydv.nggram.chats.NggramChatSwipe.name(settings.chatSwipe()));
        } else if (id == R.id.btn_nggramSwipeLeft || id == R.id.btn_nggramSwipeRight) {
          view.setData(com.dpkydv.nggram.chats.NggramSwipeActions.name(com.dpkydv.nggram.chats.NggramSwipeActions.current(tdlib, id == R.id.btn_nggramSwipeRight)));
        } else if (id == R.id.btn_chatSwipes) {
          view.setData(com.dpkydv.nggram.chats.NggramSwipeActions.builtInName(com.dpkydv.nggram.chats.NggramSwipeActions.builtIn()));
        } else if (id == R.id.btn_quick_reaction) {
          // Quick reactions in swipes: their names once loaded, as Double tap reaction below
          view.setData(com.dpkydv.nggram.chats.NggramDoubleTapReaction.quickValue(tdlib));
          com.dpkydv.nggram.chats.NggramDoubleTapReaction.loadQuick(tdlib, () -> {
            if (!isDestroyed() && adapter != null) {
              adapter.updateValuedSettingById(R.id.btn_quick_reaction);
            }
          });
        } else if (id == R.id.btn_nggramIconPack) {
          view.setData(com.dpkydv.nggram.appearance.NggramIconPack.name(com.dpkydv.nggram.appearance.NggramIconPack.current()));
        } else if (id == R.id.btn_nggramGhostMode) {
          view.getToggler().setRadioEnabled(settings.isGhostModeEnabled(), isUpdate);
        } else if (id == R.id.btn_nggramGhostAskStories) {
          view.getToggler().setRadioEnabled(settings.ghostAskStories(), isUpdate);
          setReason(view, NggramSettingDeps.ghostAskStoriesReason());
        } else if (id == R.id.btn_nggramGhostThisAccount) {
          view.getToggler().setRadioEnabled(NggramGhost.isOnFor(tdlib.id()), isUpdate);
        } else if (id == R.id.btn_nggramGhostDontRead) {
          view.getToggler().setRadioEnabled(settings.ghostDontRead(), isUpdate);
        } else if (id == R.id.btn_nggramGhostReadOnSend) {
          view.getToggler().setRadioEnabled(settings.ghostReadOnSend(), isUpdate);
          setReason(view, NggramSettingDeps.ghostReadReason());
        } else if (id == R.id.btn_nggramGhostLocalRead) {
          view.getToggler().setRadioEnabled(settings.ghostLocalRead(), isUpdate);
          setReason(view, NggramSettingDeps.ghostReadReason());
        } else if (id == R.id.btn_nggramGhostDontReadStories) {
          view.getToggler().setRadioEnabled(settings.ghostDontReadStories(), isUpdate);
        } else if (id == R.id.btn_nggramGhostTypingForStickers) {
          view.getToggler().setRadioEnabled(settings.ghostTypingForStickers(), isUpdate);
          setReason(view, NggramSettingDeps.ghostTypingForStickersReason());
        } else if (id == R.id.btn_nggramGhostSilent) {
          view.getToggler().setRadioEnabled(settings.ghostSilent(), isUpdate);
          setReason(view, NggramSettingDeps.ghostSilentReason());
        } else if (id == R.id.btn_nggramGhostScheduleSend) {
          view.getToggler().setRadioEnabled(settings.ghostScheduleSend(), isUpdate);
          setReason(view, NggramSettingDeps.ghostScheduleSendReason());
        } else if (id == R.id.btn_nggramGhostDontType) {
          view.getToggler().setRadioEnabled(settings.ghostDontType(), isUpdate);
        } else if (id == R.id.btn_nggramGhostOffline) {
          view.getToggler().setRadioEnabled(settings.ghostOffline(), isUpdate);
        } else if (id == R.id.btn_nggramHistorySaveDeleted) {
          view.getToggler().setRadioEnabled(settings.historySaveDeleted(), isUpdate);
        } else if (id == R.id.btn_nggramHistorySaveMedia) {
          view.getToggler().setRadioEnabled(settings.historySaveMedia(), isUpdate);
          setReason(view, NggramSettingDeps.historyRedDeletedReason()); // Needs Save deleted messages
        } else if (id == R.id.btn_nggramHistorySaveEdits) {
          view.getToggler().setRadioEnabled(settings.historySaveEdits(), isUpdate);
        } else if (id == R.id.btn_nggramKeepViewOnce) {
          view.getToggler().setRadioEnabled(settings.keepViewOnce(), isUpdate);
        } else if (id == R.id.btn_nggramHistoryRedDeleted) {
          view.getToggler().setRadioEnabled(settings.historyRedDeleted(), isUpdate);
          setReason(view, NggramSettingDeps.historyRedDeletedReason());
        } else if (id == R.id.btn_nggramHistoryFadeDeleted) {
          view.getToggler().setRadioEnabled(settings.historyFadeDeleted(), isUpdate);
          setReason(view, NggramSettingDeps.historyRedDeletedReason());
        } else if (id == R.id.btn_nggramHideSponsored) {
          view.getToggler().setRadioEnabled(settings.hideSponsored(), isUpdate);
        } else if (id == R.id.btn_nggramShowPeerIds) {
          view.getToggler().setRadioEnabled(settings.showPeerIds(), isUpdate);
        } else if (id == R.id.btn_nggramLimitMessageWidth) {
          view.getToggler().setRadioEnabled(settings.limitMessageWidth(), isUpdate);
        } else if (id == R.id.btn_nggramFoldHingeSplit) {
          view.getToggler().setRadioEnabled(settings.foldHingeSplit(), isUpdate);
          setReason(view, NggramSettingDeps.twoPaneOptionReason());
        } else if (id == R.id.btn_nggramFoldTabletop) {
          view.getToggler().setRadioEnabled(settings.foldTabletop(), isUpdate);
        } else if (id == R.id.btn_nggramPaneSplitEvenly) {
          view.getToggler().setRadioEnabled(settings.paneSplitEvenly(), isUpdate);
          setReason(view, NggramSettingDeps.twoPaneOptionReason());
        } else if (id == R.id.btn_nggramPaneResizable) {
          view.getToggler().setRadioEnabled(settings.paneResizable(), isUpdate);
          setReason(view, NggramSettingDeps.paneResizableReason());
        } else if (id == R.id.btn_nggramDragDrop) {
          view.getToggler().setRadioEnabled(settings.dragDrop(), isUpdate);
        } else if (id == R.id.btn_nggramOpenBeside) {
          view.getToggler().setRadioEnabled(settings.openBeside(), isUpdate);
        } else if (id == R.id.btn_nggramTwoPane) {
          view.getToggler().setRadioEnabled(settings.twoPaneLayout(), isUpdate);
        } else if (id == R.id.btn_nggramNavRail) {
          view.getToggler().setRadioEnabled(settings.navRail(), isUpdate);
          setReason(view, com.dpkydv.nggram.layout.NggramNavRail.settingReason());
        } else if (id == R.id.btn_nggramNavRailNames) {
          view.getToggler().setRadioEnabled(settings.navRailNames(), isUpdate);
          view.setEnabled(settings.navRail() && com.dpkydv.nggram.layout.NggramNavRail.settingReason() == 0);
        } else if (id == R.id.btn_nggramBottomNav) {
          if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
            view.setData(com.dpkydv.nggram.layout.NggramNavToolbar.summary());
          } else {
            view.setData(settings.bottomNav() ? R.string.NggramNavBarClassicOn : R.string.NggramBottomNavOptionSub);
          }
        } else if (id == R.id.btn_nggramHideFab) {
          view.setData(NggramSettingDeps.newChatButtonName(NggramSettingDeps.newChatButton()));
        } else if (id == R.id.btn_nggramConnectionStatusStart) {
          view.getToggler().setRadioEnabled(settings.connectionStatusAtStart(), isUpdate);
          setReason(view, NggramSettingDeps.connectionStatusPositionReason());
        } else if (id == R.id.btn_nggramProfileTab) {
          view.setData(NggramSettingDeps.profileTabName(settings.profileTab()));
        } else if (id == R.id.btn_nggramPullToNext) {
          view.getToggler().setRadioEnabled(settings.pullToNext(), isUpdate);
        } else if (id == R.id.btn_nggramChannelForwardButton) {
          view.getToggler().setRadioEnabled(settings.channelForwardButton(), isUpdate);
        } else if (id == R.id.btn_nggramProfileLocalTime) {
          view.getToggler().setRadioEnabled(settings.profileLocalTime(), isUpdate);
        } else if (id == R.id.btn_nggramXDrive) {
          view.getToggler().setRadioEnabled(settings.xdrive(), isUpdate);
        } else if (id == R.id.btn_nggramXDriveOpensChat) {
          view.getToggler().setRadioEnabled(settings.xdriveOpensChat(), isUpdate);
          setReason(view, NggramSettingDeps.xdriveReason());
        } else if (id == R.id.btn_nggramXDriveAutoSort) {
          view.getToggler().setRadioEnabled(settings.xdriveAutoSort(), isUpdate);
          setReason(view, NggramSettingDeps.xdriveReason());
        } else if (id == R.id.btn_nggramXDriveHideSecrets) {
          view.getToggler().setRadioEnabled(settings.xdriveHideSecrets(), isUpdate);
          setReason(view, NggramSettingDeps.xdriveReason());
        } else if (id == R.id.btn_nggramActivityShow) {
          view.getToggler().setRadioEnabled(settings.activityOn(), isUpdate);
        } else if (id == R.id.btn_nggramActivityReactions) {
          view.getToggler().setRadioEnabled(settings.activityReactions(), isUpdate);
          setReason(view, NggramSettingDeps.activityOptionsReason());
        } else if (id == R.id.btn_nggramActivityMuted) {
          view.getToggler().setRadioEnabled(settings.activityMuted(), isUpdate);
          setReason(view, NggramSettingDeps.activityOptionsReason());
        } else if (id == R.id.btn_nggramActivityDiscussion) {
          view.getToggler().setRadioEnabled(settings.activityDiscussion(), isUpdate);
          setReason(view, NggramSettingDeps.activityOptionsReason());
        } else if (id == R.id.btn_nggramActivityLookBack) {
          view.getToggler().setRadioEnabled(settings.activityLookBack(), isUpdate);
          setReason(view, NggramSettingDeps.activityOptionsReason());
        } else if (id == R.id.btn_nggramActivityBadge) {
          view.getToggler().setRadioEnabled(settings.activityBadge(), isUpdate);
          setReason(view, NggramSettingDeps.activityOptionsReason());
        } else if (id == R.id.btn_nggramActivityNavBar) {
          // The bar's Activity tab, chosen with the other tabs on the Navigation bar page
          boolean tab = settings.bottomNav() && (settings.navTabs() & (1 << com.dpkydv.nggram.layout.NggramNavToolbar.DEST_ACTIVITY)) != 0;
          view.setData(tab ? R.string.NggramActivityNavBarTab : R.string.NggramActivityBarOff);
          setReason(view, NggramSettingDeps.activityOptionsReason());
        } else if (id == R.id.btn_nggramActivityHidden) {
          int hidden = com.dpkydv.nggram.activity.NggramActivityStore.instance().summary(tdlib.id()).hiddenCount();
          view.setData(hidden == 0 ? Lang.getString(R.string.NggramNone) : hidden == 1 ? Lang.getString(R.string.NggramActivityHiddenCountOne) : Lang.getString(R.string.NggramActivityHiddenCountMany, hidden));
        } else if (id == R.id.btn_nggramLaterRow) {
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.later.NggramLater.showRow(), isUpdate);
        } else if (id == R.id.btn_nggramLaterRaise) {
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.later.NggramLater.raiseWoken(), isUpdate);
        } else if (id == R.id.btn_nggramLaterWakeEarly) {
          view.setData(com.dpkydv.nggram.later.NggramLater.wakeEarlyName(com.dpkydv.nggram.later.NggramLater.wakeEarlyMode()));
        } else if (id == R.id.btn_nggramLaterExact) {
          view.setData(com.dpkydv.nggram.later.NggramLater.exactRowValue(context()));
        } else if (id == R.id.btn_nggramR7ChannelReactions) {
          view.getToggler().setRadioEnabled(settings.channelReactions(), isUpdate);
        } else if (id == R.id.btn_nggramApproveAlways) {
          view.getToggler().setRadioEnabled(!settings.joinRequestApproveDirectly(), isUpdate);
        } else if (id == R.id.btn_separateMedia) {
          view.getToggler().setRadioEnabled(Settings.instance().needSeparateMediaTab(), isUpdate);
        } else if (id == R.id.btn_hideChatKeyboard) {
          view.getToggler().setRadioEnabled(Settings.instance().needHideChatKeyboardOnScroll(), isUpdate);
        } else if (id == R.id.btn_markdown) {
          view.getToggler().setRadioEnabled(Settings.instance().getNewSetting(Settings.SETTING_FLAG_EDIT_MARKDOWN), isUpdate);
        } else if (id == R.id.btn_mosaic) {
          view.getToggler().setRadioEnabled(Settings.instance().rememberAlbumSetting(), isUpdate);
        } else if (id == R.id.btn_nggramSaveLastSeen) {
          view.getToggler().setRadioEnabled(settings.saveLastSeen(), isUpdate);
        } else if (id == R.id.btn_nggramShowSeconds) {
          view.getToggler().setRadioEnabled(settings.showSeconds(), isUpdate);
        } else if (id == R.id.btn_nggramHideMediaTime) {
          view.getToggler().setRadioEnabled(settings.hideMediaTime(), isUpdate);
        } else if (id == R.id.btn_nggramPlainTimeBottom) {
          view.getToggler().setRadioEnabled(settings.plainTimeAtBottom(), isUpdate);
        } else if (id == R.id.btn_nggramTapTimeDetails) {
          view.getToggler().setRadioEnabled(settings.tapTimeForDetails(), isUpdate);
        } else if (id == R.id.btn_nggramTextSelectDrag) {
          view.getToggler().setRadioEnabled(settings.textSelectDrag(), isUpdate);
        } else if (id == R.id.btn_nggramDoubleTapReact || id == R.id.btn_nggramDoubleTapOwn) {
          view.setData(com.dpkydv.nggram.chats.NggramSwipeActions.name(settings.doubleTapAction(id == R.id.btn_nggramDoubleTapOwn)));
        } else if (id == R.id.btn_nggramDoubleTapReaction) {
          // Double tap reaction: this account's default reaction (its name once loaded), used while Double tap to react is on
          view.setData(com.dpkydv.nggram.chats.NggramDoubleTapReaction.rowValue(tdlib));
          setReason(view, NggramSettingDeps.doubleTapReactionReason());
          com.dpkydv.nggram.chats.NggramDoubleTapReaction.load(tdlib, () -> {
            if (!isDestroyed() && adapter != null) {
              adapter.updateValuedSettingById(R.id.btn_nggramDoubleTapReaction);
            }
          });
        } else if (id == R.id.btn_nggramEmojiCategorySwipe) {
          view.getToggler().setRadioEnabled(settings.emojiCategorySwipe(), isUpdate);
        } else if (id == R.id.btn_nggramNoLinkPreviews) {
          view.getToggler().setRadioEnabled(settings.noLinkPreviews(), isUpdate);
        } else if (id == R.id.btn_nggramForwardSender) {
          view.setData(com.dpkydv.nggram.chats.NggramForwardOptions.defaultName(settings.forwardSender()));
        } else if (id == R.id.btn_nggramArchiveMode) {
          view.setData(tdlib.settings().needHideArchive() ? R.string.NggramArchiveHiddenValue : R.string.NggramArchivePinned);
        } else if (id == R.id.btn_nggramMergeCommunities) {
          view.getToggler().setRadioEnabled(settings.mergeCommunities(), isUpdate);
        } else if (id == R.id.btn_nggramShowStories) {
          view.getToggler().setRadioEnabled(settings.showStories(), isUpdate);
        } else if (id == R.id.btn_nggramChatListThumbs) {
          view.getToggler().setRadioEnabled(settings.chatListThumbs(), isUpdate);
        } else if (id == R.id.btn_nggramHideListEmojiStatus) {
          view.getToggler().setRadioEnabled(settings.hideListEmojiStatus(), isUpdate);
        } else if (id == R.id.btn_nggramChatCallButtons) {
          view.getToggler().setRadioEnabled(settings.chatCallButtons(), isUpdate);
        } else if (id == R.id.btn_nggramHideBlocked) {
          view.getToggler().setRadioEnabled(settings.hideBlocked(), isUpdate);
        } else if (id == R.id.btn_nggramZalgoFilter) {
          view.getToggler().setRadioEnabled(settings.zalgoFilter(), isUpdate);
        } else if (id == R.id.btn_nggramDeleteForEveryone) {
          view.getToggler().setRadioEnabled(settings.deleteForEveryoneByDefault(), isUpdate);
        } else if (id == R.id.btn_nggramAiTools) {
          view.getToggler().setRadioEnabled(settings.aiTools(), isUpdate);
        } else if (id == R.id.btn_nggramTrAlways) {
          view.getToggler().setRadioEnabled(settings.translateAlways(), isUpdate);
        } else if (id == R.id.btn_nggramTrFallback) {
          view.getToggler().setRadioEnabled(settings.translateFallback(), isUpdate);
          // Only a third-party service can fail over to Telegram.
          setReason(view, NggramSettingDeps.translateFallbackReason());
        } else if (id == R.id.btn_nggramTrProvider) {
          view.setData(com.dpkydv.nggram.translate.NggramTranslator.name(settings.translateProvider()));
        } else if (id == R.id.btn_nggramTrKey) {
          String key = translateKey();
          view.setData(key.isEmpty() ? Lang.getString(R.string.NggramTrKeyNone) : com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechKeyMasked(key));
        } else if (id == R.id.btn_nggramTrModel) {
          view.setData(settings.translateProvider() == com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_GEMINI ?
            com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechModelName(settings.translateGeminiModel()) : settings.translateAiModel());
        } else if (id == R.id.btn_nggramTrAiUrl) {
          view.setData(settings.translateAiUrl());
        } else if (id == R.id.btn_nggramTrTarget) {
          view.setData(com.dpkydv.nggram.chats.NggramTranslateTargetController.currentName());
        } else if (id == R.id.btn_nggramTrAutoAll) {
          view.getToggler().setRadioEnabled(settings.translateAutoAll(), isUpdate);
        } else if (id == R.id.btn_nggramCloudBackup) {
          view.getToggler().setRadioEnabled(settings.cloudBackup(), isUpdate);
        } else if (id == R.id.btn_nggramCloudBackupNow) {
          view.setData(NggramCloudBackup.lastBackupText(tdlib));
        } else if (id == R.id.btn_nggramTrSuggest) {
          view.getToggler().setRadioEnabled(settings.translateSuggest(), isUpdate);
        } else if (id == R.id.btn_nggramTrStyle) {
          view.setData(translateStyleName());
        } else if (id == R.id.btn_nggramTrQuick) {
          view.getToggler().setRadioEnabled(Settings.instance().needUseQuickTranslation(), isUpdate);
        } else if (id == R.id.btn_nggramTrDoNotTranslate) {
          view.setData(doNotTranslateSummary());
        } else if (id == R.id.btn_nggramPhotosHd) {
          view.getToggler().setRadioEnabled(settings.photosHd(), isUpdate);
        } else if (id == R.id.btn_nggramMentionComma) {
          view.getToggler().setRadioEnabled(settings.mentionComma(), isUpdate);
        } else if (id == R.id.btn_nggramWordEmoji) {
          view.getToggler().setRadioEnabled(settings.wordEmoji(), isUpdate);
        } else if (id == R.id.btn_nggramSilentVideoGif) {
          view.getToggler().setRadioEnabled(settings.silentVideosAsGifs(), isUpdate);
        } else if (id == R.id.btn_nggramStayOnSend) {
          view.getToggler().setRadioEnabled(settings.stayOnSend(), isUpdate);
        } else if (id == R.id.btn_nggramTapToRecord) {
          view.getToggler().setRadioEnabled(settings.tapToRecord(), isUpdate);
          setReason(view, NggramSettingDeps.tapToRecordReason());
        } else if (id == R.id.btn_nggramCheckInTimer) {
          view.setData(com.dpkydv.nggram.checkin.NggramCheckInSheet.durationName(settings.checkInTimer()));
        } else if (id == R.id.btn_nggramCheckInGrace) {
          view.setData(com.dpkydv.nggram.checkin.NggramCheckInSheet.durationName(settings.checkInGrace()));
        } else if (id == R.id.btn_nggramCheckInRadius) {
          view.setData(com.dpkydv.nggram.checkin.NggramCheckInSheet.radiusName(settings.checkInRadius()));
        } else if (id == R.id.btn_nggramCheckInLocation) {
          view.getToggler().setRadioEnabled(settings.checkInLocation(), isUpdate);
        } else if (id == R.id.btn_nggramCheckInBattery) {
          view.getToggler().setRadioEnabled(settings.checkInBattery(), isUpdate);
        } else if (id == R.id.btn_nggramCheckInFollowUp) {
          view.getToggler().setRadioEnabled(settings.checkInFollowUp(), isUpdate);
          // Only applies while the alert carries a location.
          setReason(view, settings.checkInLocation() ? 0 : R.string.NggramCheckInFollowUpNeeds);
        } else if (id == R.id.btn_nggramEnterToSend) {
          view.setData(com.dpkydv.nggram.layout.NggramKeyboard.enterToSendName(com.dpkydv.nggram.layout.NggramKeyboard.enterToSend()));
        } else if (id == R.id.btn_nggramUndoSend) {
          view.setData(com.dpkydv.nggram.chats.NggramUndoSend.delayName(settings.undoSendSeconds()));
        } else if (id == R.id.btn_nggramUndoSendBubbles) {
          view.getToggler().setRadioEnabled(settings.undoSendBubbles(), isUpdate);
          setReason(view, NggramSettingDeps.undoSendOptionsReason());
        } else if (id == R.id.btn_nggramUndoSendNewest) {
          view.getToggler().setRadioEnabled(settings.undoSendNewestOnly(), isUpdate);
          setReason(view, NggramSettingDeps.undoSendOptionsReason());
        } else if (id == R.id.btn_nggramUndoSendVoice) {
          view.getToggler().setRadioEnabled(settings.undoSendVoice(), isUpdate);
          setReason(view, NggramSettingDeps.undoSendVoiceReason());
        }
        // Settings search: results show where they live; locked switches stay tappable. Keep this last.
        NggramSettingsSearch.bindResult(item, view, isUpdate);
      }

      @SuppressLint("ClickableViewAccessibility")
      @Override
      public void modifySettingView (int viewType, SettingView settingView) {
        if (viewType == ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER) {
          // Search results: a tap on the switch flips it, a tap elsewhere opens the row's page.
          settingView.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
              lastTouchView = v;
              lastTouchX = e.getX();
            }
            return false;
          });
        }
      }
    };

    adapter.setItems(buildSectionItems(section()), false);
    if (section() == SECTION_UPDATES || section() == SECTION_MAIN) { // the main page's About › Version follows it too
      context().appUpdater().addListener(this);
    }

    recyclerView.setItemAnimator(null); // search swaps the whole list on every keystroke
    recyclerView.setAdapter(adapter);
    if (highlightId != 0) {
      int index = adapter.indexOfViewById(highlightId);
      if (index != -1) {
        ((LinearLayoutManager) recyclerView.getLayoutManager()).scrollToPositionWithOffset(index, Screen.dp(72f));
      }
    }
  }

  // Pages

  /** Rows of one page. The settings search indexes these same lists, so every row a page shows is searchable. */
  List<ListItem> buildSectionItems (int section) {
    List<ListItem> items = new ArrayList<>();
    switch (section) {
      case SECTION_APPEARANCE: buildAppearance(items); break;
      case SECTION_LARGE_SCREENS: buildLargeScreens(items); break;
      case SECTION_TEXT_ICONS: buildTextIcons(items); break;
      case SECTION_MENUS_BARS: buildMenusBars(items); break;
      case SECTION_COLORS_NIGHT: buildColorsNight(items); break;
      case SECTION_CHAT_LIST: buildChatList(items); break;
      case SECTION_MESSAGES: buildMessages(items); break;
      case SECTION_GESTURES: buildGestures(items); break;
      case SECTION_CHAT_MENUS: buildChatMenus(items); break;
      case SECTION_GROUPS_PROFILES: buildGroupsProfiles(items); break;
      case SECTION_MESSAGE_BOX: buildMessageBox(items); break;
      case SECTION_VOICE_TO_TEXT: buildVoiceToText(items); break;
      case SECTION_XDRIVE: buildXDrive(items); break;
      case SECTION_ACTIVITY: buildActivity(items); break;
      case SECTION_CHECK_IN: buildCheckIn(items); break;
      case SECTION_KEYWORDS: buildKeywords(items); break;
      case SECTION_TRANSLATION: buildTranslation(items); break;
      case SECTION_GHOST:
      case SECTION_PRIVACY: buildPrivacy(items); break;
      case SECTION_FILTERS: buildFilters(items); break;
      case SECTION_HISTORY: buildHistory(items); break;
      case SECTION_BACKUP: buildBackup(items); break;
      case SECTION_UPDATES: buildUpdates(items); break;
      default: buildMain(items); break;
    }
    return items;
  }

  /** Holiday look's switches come with it and go with it, or with the last of them that is turned off; once the switch has moved. */
  private void foldHoliday (boolean always) {
    if (com.dpkydv.nggram.appearance.NggramFestive.isSeason() && (always || !com.dpkydv.nggram.appearance.NggramFestive.anyOn())) {
      runOnUiThreadOptional(() -> adapter.setItems(buildSectionItems(section()), false), null, 200L);
    }
  }

  private static void addRows (List<ListItem> items, ListItem... rows) {
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    for (int i = 0; i < rows.length; i++) {
      if (i > 0) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      }
      items.add(rows[i]);
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
  }

  private static ListItem header (@StringRes int title) {
    return new ListItem(ListItem.TYPE_HEADER, 0, 0, title);
  }

  private static ListItem description (@StringRes int text) {
    return new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, text);
  }

  /** A switch with a short line under its title: its scope or effect. */
  private static ListItem toggle (@IdRes int id, @StringRes int title, @StringRes int subtitle) {
    return toggle(id, 0, title, subtitle);
  }

  private static ListItem toggle (@IdRes int id, int icon, @StringRes int title, @StringRes int subtitle) {
    return new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, id, icon, title).setStringValue(Lang.getString(subtitle));
  }

  /** A switch without a line under its title. */
  private static ListItem toggle (@IdRes int id, @StringRes int title) {
    return new ListItem(ListItem.TYPE_RADIO_SETTING, id, 0, title);
  }

  /** A Telegram X switch on an NGgram page: its own string, in sentence case with Expressive design (the settings search). */
  private static ListItem tgxToggle (@IdRes int id, @StringRes int title) {
    return new ListItem(ListItem.TYPE_RADIO_SETTING, id, 0, com.dpkydv.nggram.appearance.NggramR5Lists.label(title), false);
  }

  /** A row that opens a page or a choice; setValuedSetting puts its current value under the title. */
  private static ListItem link (@IdRes int id, @StringRes int title) {
    return new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, id, 0, title);
  }

  /** A row that opens a page, with a fixed line under its title. */
  private static ListItem link (@IdRes int id, int icon, @StringRes int title, @StringRes int subtitle) {
    return new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, id, icon, title).setStringValue(Lang.getString(subtitle));
  }

  private static ListItem category (@IdRes int id, int icon, int title) {
    return new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, id, icon, title);
  }

  private void buildMain (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items, new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramGuide, R.drawable.baseline_explore_24, R.string.NggramGuide),
      new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramWhatsNew, R.drawable.baseline_whatshot_24, R.string.NggramWhatsNew));
    // The look and the everyday screens, then NGgram's own features, then the plumbing
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      category(R.id.btn_nggramSectionAppearance, R.drawable.baseline_palette_24, R.string.NggramAppearance),
      category(R.id.btn_nggramSectionChatList, R.drawable.baseline_forum_24, R.string.NggramChatList),
      category(R.id.btn_nggramSectionChats, R.drawable.baseline_chat_bubble_24, R.string.NggramMessages),
      category(R.id.btn_nggramSectionPrivacy, R.drawable.baseline_ghost_24, R.string.NggramGhostMode)
    );
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      category(R.id.btn_nggramSectionActivity, R.drawable.baseline_notifications_active_24, R.string.NggramActivitySection),
      category(R.id.btn_nggramSectionKeywords, R.drawable.baseline_search_24, R.string.NggramKeywords),
      category(R.id.btn_nggramSectionCheckIn, R.drawable.baseline_location_on_24, R.string.NggramCheckInHeader),
      category(R.id.btn_nggramSectionTranslation, R.drawable.baseline_translate_24, R.string.NggramTranslation),
      category(R.id.btn_nggramSectionFilters, R.drawable.baseline_filter_variant_remove_24, R.string.NggramFilters),
      category(R.id.btn_nggramSectionHistory, R.drawable.baseline_history_24, R.string.NggramHistory)
    );
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items, new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramPremium, R.drawable.baseline_premium_star_24, R.string.NggramMainPremium));
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      category(R.id.btn_nggramSectionBackup, R.drawable.baseline_import_export_24, R.string.NggramBackup)
    );
    items.add(header(R.string.NggramAbout));
    addRows(items,
      // A tap opens App updates (also on Telegram X's main Settings page), a long press copies the version
      new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramAboutVersion, R.drawable.baseline_info_24, R.string.NggramAboutVersion),
      new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramLogsShare, R.drawable.baseline_share_24, R.string.NggramLogsShare),
      new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramAboutBasedOn, R.drawable.baseline_code_24, R.string.NggramAboutBasedOn),
      new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramAboutSupport, R.drawable.baseline_favorite_24, R.string.NggramAboutSupport)
    );
    items.add(description(R.string.NggramAboutCredits));
    // Debug builds' test switches (the send menu's, Activity's) are in Telegram X's Testing Utilities.
  }

  /**
   * Appearance: Expressive design first (it decides what the rest offers), a page for each thing with a look of its own, then
   * the switches that belong to none of them: motion, touch and the holidays; in the classic look, messages and avatars
   * (Telegram X's Chats had the bubbles). Rows a look can't use are left out, not greyed.
   */
  private void buildAppearance (List<ListItem> items) {
    final boolean expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    if (com.dpkydv.nggram.appearance.NggramExpressive.isAvailable()) { // Android 13+
      items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
      // One switch: Telegram X's own pages follow Expressive design (NggramSettings.composeTgxPages)
      addRows(items, toggle(R.id.btn_nggramExpressive, R.string.NggramExpressive, R.string.NggramExpressiveSub));
      items.add(description(expressive ? R.string.NggramExpressiveNote : R.string.NggramExpressiveNoteClassic));
    }
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isAvailable()) {
      items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    }
    // With Expressive design these show what they change on a picture of the app at their top
    addRows(items,
      link(R.id.btn_nggramChatLook, R.drawable.baseline_image_24, R.string.NggramChatStyle, R.string.NggramChatStyleSub), // the wallpaper too
      link(R.id.btn_nggramColorsNight, R.drawable.baseline_palette_24, R.string.NggramColorsNight, NggramSettingDeps.colorsNightInfo()),
      link(R.id.btn_nggramTextIcons, R.drawable.baseline_format_text_24, R.string.NggramTextIcons, NggramSettingDeps.textIconsInfo()),
      link(R.id.btn_nggramMenusBars, R.drawable.baseline_layers_24, R.string.NggramMenusBars, NggramSettingDeps.menusBarsInfo()),
      // Two panes, the fold, drag and drop: mostly for tablets and unfolded phones, so a page of their own
      link(R.id.btn_nggramLargeScreens, R.drawable.baseline_devices_other_24, R.string.NggramLargeScreens, R.string.NggramLargeScreensSummary)
    );
    // Reduce motion: Telegram X's (it was in Advanced). Haptic feedback: every haptic of the app (NggramHaptics), on any
    // Android version, so outside Expressive's check. Holiday look (NggramFestive), from 1 December to 7 January: one switch
    // for snow, the hat and the colors (themes without Expressive design), which are listed only while any is on
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL)); // between two groups
    final boolean season = com.dpkydv.nggram.appearance.NggramFestive.isSeason();
    final boolean festive = season && com.dpkydv.nggram.appearance.NggramFestive.anyOn();
    final List<ListItem> feel = new ArrayList<>();
    feel.add(tgxToggle(R.id.btn_reduceMotion, R.string.ReduceMotion));
    feel.add(toggle(R.id.btn_nggramHaptics, R.string.NggramHaptics, R.string.NggramHapticsSub));
    if (season) {
      feel.add(toggle(R.id.btn_nggramHoliday, R.string.NggramHoliday, R.string.NggramHolidaySub));
    }
    if (festive) {
      feel.add(toggle(R.id.btn_nggramSnow, com.dpkydv.nggram.appearance.NggramFestive.showerName(), com.dpkydv.nggram.appearance.NggramFestive.showerInfo()));
      feel.add(toggle(R.id.btn_nggramSantaHat, com.dpkydv.nggram.appearance.NggramFestive.hatName(), com.dpkydv.nggram.appearance.NggramFestive.hatInfo()));
      feel.add(expressive ? toggle(R.id.btn_nggramChristmasColors, com.dpkydv.nggram.appearance.NggramFestive.colorsName(), com.dpkydv.nggram.appearance.NggramFestive.colorsInfo()) :
        link(R.id.btn_nggramChristmasThemes, com.dpkydv.nggram.appearance.NggramFestive.themesName()));
    }
    addRows(items, feel.toArray(new ListItem[0]));
    if (festive) {
      items.add(description(com.dpkydv.nggram.appearance.NggramFestive.showerNote()));
    }

    if (!expressive) { // with it, they are on Chat style, over a chat that shows them (NggramChatStylePanel)
      items.add(header(R.string.NggramHeaderMessagesAvatars));
      final List<ListItem> chats = new ArrayList<>();
      chats.add(toggle(R.id.btn_nggramBubblesChats, R.string.NggramBubblesChats));
      chats.add(toggle(R.id.btn_nggramBubblesChannels, R.string.NggramBubblesChannels));
      // How a message shows its time
      chats.add(toggle(R.id.btn_nggramShowSeconds, R.string.NggramShowSeconds, R.string.NggramShowSecondsSub));
      chats.add(toggle(R.id.btn_nggramHideMediaTime, R.string.NggramHideMediaTime, R.string.NggramHideMediaTimeSub));
      chats.add(toggle(R.id.btn_nggramPlainTimeBottom, R.string.NggramPlainTimeBottom, R.string.NggramPlainTimeBottomSub));
      chats.add(link(R.id.btn_nggramAvatarCorners, R.string.NggramAvatarCorners));
      chats.add(toggle(R.id.btn_nggramAvatarTint, R.string.NggramAvatarTint, R.string.NggramAvatarTintSub));
      addRows(items, chats.toArray(new ListItem[0]));
    }
  }

  /**
   * Appearance › Colors and night mode: where the colors come from, the themes, and what night mode looks like and when it
   * comes (compose.pages.ColorsNightPage).
   */
  private void buildColorsNight (List<ListItem> items) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // The Compose page is the one shown then; these rows are what the settings search finds (the custom color rows:
      // NggramSearchIndex.customColors). When it is dark, what dark looks like (Material, pure black, night blue), and
      // where the colors come from: the wallpaper or a picked one (NggramColorSource).
      addRows(items,
        link(R.id.btn_nggramAutoNightMode, R.string.NggramNightWhen),
        link(R.id.btn_nggramNightLook, R.string.NggramNightLook),
        link(R.id.btn_nggramColorSource, R.string.NggramColorsSource)
      );
    } else if (com.dpkydv.nggram.appearance.NggramMaterialYou.isAvailable()) {
      // Android 12+: Material You's note goes right under it. Night mode: Auto night mode, on Telegram X's Themes page (every
      // color theme and the theme editor too, also opened from Themes), which has no row on the main Settings page now.
      addRows(items,
        link(R.id.btn_nggramThemes, R.string.NggramThemes),
        link(R.id.btn_nggramAutoNightMode, R.string.NggramAutoNightMode),
        toggle(R.id.btn_nggramMaterialYou, R.string.NggramMaterialYou, R.string.NggramMaterialYouSub)
      );
      items.add(description(R.string.NggramMaterialYouInfo));
    } else {
      addRows(items, link(R.id.btn_nggramThemes, R.string.NggramThemes), link(R.id.btn_nggramAutoNightMode, R.string.NggramAutoNightMode));
    }
  }

  /** Your own fonts but the one in use. */
  private static List<com.dpkydv.nggram.appearance.NggramOwnFonts.Family> removableFonts () {
    final List<com.dpkydv.nggram.appearance.NggramOwnFonts.Family> fonts = com.dpkydv.nggram.appearance.NggramOwnFonts.all();
    for (int i = fonts.size() - 1; i >= 0; i--) {
      if (!com.dpkydv.nggram.appearance.NggramOwnFonts.canRemove(fonts.get(i))) {
        fonts.remove(i);
      }
    }
    return fonts;
  }

  /** Remove a font comes with the first one that was added, and goes with the last. */
  private void rebuildTextIcons () {
    if (adapter != null && !isDestroyed()) {
      final List<ListItem> items = new ArrayList<>();
      buildTextIcons(items);
      adapter.setItems(items, false);
    }
  }

  /** Appearance › Menus and bars: how menus open. Expressive design shows it on a small chat (compose.pages.MenusBarsPage). */
  private void buildMenusBars (List<ListItem> items) {
    // Telegram X's bottom sheets, or simple menus as a card next to what was tapped (NggramCompactMenu)
    addRows(items, link(R.id.btn_nggramMenuStyle, R.string.NggramMenuStyle));
    items.add(description(R.string.NggramMenuStyleInfo));
    addRows(items, toggle(R.id.btn_nggramShortMenus, R.string.NggramShortMenus, R.string.NggramShortMenusSub));
    items.add(description(R.string.NggramShortMenusInfo));
    if (com.dpkydv.nggram.appearance.NggramFrost.isAvailable()) { // Expressive design, Android 12+
      addRows(items, toggle(R.id.btn_nggramFrostedBars, R.string.NggramFrostedBars, R.string.NggramFrostedBarsSub));
      items.add(description(R.string.NggramFrostedBarsInfo));
    }
    if (NggramSettingDeps.settingsHomeShown()) {
      addRows(items, link(R.id.btn_nggramSettingsHome, R.string.NggramSettingsHome)); // the main Settings page as a list or as cards
      items.add(description(R.string.NggramSettingsHomeInfo));
    }
  }

  /**
   * Appearance › Text and icons: the font, the size of everything, the icon pack, the emoji and NGgram's own icons on the
   * phone. Expressive design shows them on a piece of the app (compose.pages.TextIconsPage).
   */
  private void buildTextIcons (List<ListItem> items) {
    List<ListItem> text = new ArrayList<>();
    if (com.dpkydv.nggram.appearance.NggramFonts.isAvailable()) {
      text.add(link(R.id.btn_nggramFont, R.string.NggramFont)); // the app font (Android 8+: font variations)
      if (com.dpkydv.nggram.appearance.NggramOwnFonts.isAvailable()) {
        if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) { // there, they are tiles in the row of fonts
          text.add(link(R.id.btn_nggramFontAdd, 0, R.string.NggramFontAdd, R.string.NggramFontAddSub)); // your own: it is in the list of fonts then
          final StringBuilder own = new StringBuilder();
          for (com.dpkydv.nggram.appearance.NggramOwnFonts.Family family : removableFonts()) {
            own.append(own.length() > 0 ? Lang.getConcatSeparator() : "").append(family.name);
          }
          if (own.length() > 0) {
            text.add(link(R.id.btn_nggramFontRemove, R.string.NggramFontRemoveOne).setStringValue(own.toString()));
          }
        }
      }
    }
    if (com.dpkydv.nggram.appearance.NggramFonts.systemFontsApply()) {
      text.add(tgxToggle(R.id.btn_systemFonts, R.string.UseSystemFonts)); // Telegram X's (it was in Advanced), for Font: System only
    }
    text.add(link(R.id.btn_nggramAppSize, R.string.NggramAppSize));
    text.add(link(R.id.btn_nggramIconPack, R.string.NggramIconPack));
    text.add(toggle(R.id.btn_nggramMatchIconPack, R.string.NggramMatchIconPack, R.string.NggramMatchIconPackSub));
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      text.add(link(R.id.btn_nggramLoadingShapes, R.string.NggramLoadingShapes)); // what loading and pull to refresh turn into
      // NGgram M3E: a bot button's leading emoji as a Material icon (only Expressive design draws M3 bot buttons)
      text.add(toggle(R.id.btn_nggramBotButtonIcons, R.string.NggramBotButtonIcons, R.string.NggramBotButtonIconsSub));
    }
    text.add(link(R.id.btn_nggramEmojiSet, R.string.NggramEmoji));
    text.add(link(R.id.btn_nggramAppIcon, R.string.NggramAppIcon));
    text.add(link(R.id.btn_nggramNotificationIcon, R.string.NggramNotificationIcon));
    addRows(items, text.toArray(new ListItem[0]));
  }

  /** Appearance › Large screens and foldables: two panes, the navigation rail, the fold's postures, drag and drop. */
  private void buildLargeScreens (List<ListItem> items) {
    items.add(header(R.string.NggramHeaderTwoPanes));
    addRows(items,
      toggle(R.id.btn_nggramTwoPane, R.string.NggramTwoPane, R.string.NggramTwoPaneSub),
      toggle(R.id.btn_nggramPaneSplitEvenly, R.string.NggramPaneSplitEvenly, R.string.NggramPaneSplitEvenlySub),
      toggle(R.id.btn_nggramPaneResizable, R.string.NggramPaneResizable, R.string.NggramPaneResizableSub)
    );
    // How to drag the handle, or why there is none while split evenly (updated with the switches).
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, R.id.btn_nggramPaneInfo, 0, NggramSettingDeps.paneInfo()));
    addRows(items, toggle(R.id.btn_nggramLimitMessageWidth, R.string.NggramLimitMessageWidth, R.string.NggramLimitMessageWidthSub));
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // The navigation rail is only in Expressive design
      items.add(header(R.string.NggramHeaderNavigation));
      addRows(items, toggle(R.id.btn_nggramNavRail, R.string.NggramNavRailOption, R.string.NggramNavRailOptionSub),
        toggle(R.id.btn_nggramNavRailNames, R.string.NggramNavRailNames, R.string.NggramNavRailNamesSub));
    }
    // Foldables: the posture rows only where a fold can be reported (androidx.window, minSdk 23 builds).
    if (com.dpkydv.nggram.layout.NggramWindow.isPostureSupported()) {
      items.add(header(R.string.NggramHeaderFoldables));
      addRows(items,
        toggle(R.id.btn_nggramFoldHingeSplit, R.string.NggramFoldHingeSplit, R.string.NggramFoldHingeSplitSub),
        toggle(R.id.btn_nggramFoldTabletop, R.string.NggramFoldTabletop, R.string.NggramFoldTabletopSub)
      );
      items.add(description(R.string.NggramFoldInfo));
    }
    items.add(header(R.string.NggramHeaderDragDrop));
    addRows(items,
      toggle(R.id.btn_nggramDragDrop, R.string.NggramDragDrop, R.string.NggramDragDropSub),
      toggle(R.id.btn_nggramOpenBeside, R.string.NggramOpenBeside, R.string.NggramOpenBesideSub)
    );
    items.add(description(R.string.NggramDragDropInfo));
  }

  private void buildChatList (List<ListItem> items) {
    final boolean expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    // View: how the list looks. One line, two lines or three lines: Telegram X's popup with One line added; then what the
    // rows show (the same rows as the Compose page).
    items.add(header(R.string.NggramHeaderView));
    if (expressive) {
      // Bigger text for three lines: the Compose page's switch under the card, here for the settings search
      addRows(items,
        link(R.id.btn_nggramChatListView, R.string.NggramChatListView),
        new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramChatListBigText, 0, R.string.NggramChatListBigText)
      );
    } else {
      addRows(items, link(R.id.btn_nggramChatListView, R.string.NggramChatListView));
    }
    items.add(description(R.string.NggramChatListViewInfo));
    addRows(items,
      toggle(R.id.btn_nggramShowStories, R.string.NggramShowStories, R.string.NggramShowStoriesSub),
      toggle(R.id.btn_nggramChatListThumbs, R.string.NggramChatListThumbs, R.string.NggramChatListThumbsSub),
      toggle(R.id.btn_nggramHideListEmojiStatus, R.string.NggramHideListEmojiStatus, R.string.NggramHideListEmojiStatusSub),
      toggle(R.id.btn_nggramMergeCommunities, R.string.NggramMergeCommunities, R.string.NggramMergeCommunitiesSub)
    );
    // Chat folders is a row of the main Settings page: every folder setting is there

    // Getting around: the bars, the side menu, the buttons above the list and the new chat button
    items.add(header(R.string.NggramHeaderNavigation));
    List<ListItem> navigation = new ArrayList<>();
    // The bar has a page of its own: its switch and its tabs (and Expressive design's colors, profile and side menu)
    navigation.add(link(R.id.btn_nggramBottomNav, R.string.NggramBottomNavOption));
    navigation.add(link(R.id.btn_nggramSideMenu, R.string.NggramSideMenu));
    navigation.add(link(R.id.btn_nggramHeaderButtons, R.string.NggramHeaderButtons)); // the chat list's top row: lock, ghost mode, Activity, Search
    navigation.add(link(R.id.btn_nggramHideFab, R.string.NggramNavBarFab)); // at the side, with the navigation bar or hidden
    if (NggramSettingDeps.connectionStatusPositionEnabled()) {
      // Only the status bar text reads it, and Expressive design shows the connection in the app instead.
      navigation.add(toggle(R.id.btn_nggramConnectionStatusStart, R.string.NggramConnectionStatusStart, R.string.NggramConnectionStatusStartSub));
    }
    addRows(items, navigation.toArray(new ListItem[0]));

    // Archive: where the archive sits and what stays in it (Telegram X's Archive settings, on Notifications before)
    items.add(header(R.string.NggramArchiveHeader));
    addRows(items,
      link(R.id.btn_nggramArchiveMode, R.string.NggramArchiveMode), // pinned at the top or hidden (pull down), per account
      link(R.id.btn_archiveSettings, 0, R.string.ArchiveSettings, R.string.ArchiveSettingsDesc)
    );

    items.add(header(R.string.NggramChats));
    addRows(items,
      // Telegram X's (it was on Media, links and camera): the next row starts from it
      toggle(R.id.btn_useHoldToPreview, R.string.HoldToPreview, R.string.NggramChatPreviewsSub),
      link(R.id.btn_nggramChatLongPress, R.string.NggramChatLongPress),
      link(R.id.btn_nggramChatSwipe, R.string.NggramChatSwipe),
      link(R.id.btn_nggramChatActionsOrder, R.string.NggramChatActionsOrder),
      link(R.id.btn_nggramRowMenu, R.string.NggramRowMenu)
    );
  }

  /**
   * Chats and messages: what happens inside a chat. Its own pages first (the message box and sending; Telegram X's media,
   * links and camera; its Stickers and emoji; Voice to text), then the menus, gestures, forwarding and deleting, groups
   * and channels, profiles and Telegram's AI tools. The same rows as the Compose page.
   */
  private void buildMessages (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    List<ListItem> pages = new ArrayList<>();
    pages.add(link(R.id.btn_nggramGestures, R.drawable.baseline_gesture_24, R.string.NggramHeaderGestures, R.string.NggramGesturesSub));
    pages.add(link(R.id.btn_nggramMessageBox, R.drawable.deproko_baseline_send_24, R.string.NggramMessageBoxPage, R.string.NggramMessageBoxPageSub));
    pages.add(link(R.id.btn_nggramChatMenus, R.drawable.baseline_more_horiz_24, R.string.NggramChatMenus, R.string.NggramChatMenusSub));
    pages.add(link(R.id.btn_nggramGroupsProfiles, R.drawable.baseline_group_24, R.string.NggramGroupsProfiles, R.string.NggramGroupsProfilesSub));
    pages.add(link(R.id.btn_nggramLinkChatOptions, R.drawable.baseline_image_24, R.string.NggramChatOptions, R.string.NggramChatOptionsSub));
    pages.add(link(R.id.btn_nggramLinkStickers, R.drawable.deproko_baseline_stickers_filled_24, R.string.StickersAndEmoji, R.string.NggramStickersEmojiSub));
    pages.add(category(R.id.btn_nggramSpeech, R.drawable.baseline_mic_24, R.string.NggramSpeechTitle)); // its value: the engine
    pages.add(link(R.id.btn_nggramXDrivePage, R.drawable.baseline_cloud_24, R.string.NggramXDrive, R.string.NggramXDrivePageSub));
    addRows(items, pages.toArray(new ListItem[0]));
  }

  /** Chats and messages › Chat menus: what the menus in a chat show, the call button next to one, and Telegram's AI tools in them. The same rows as compose/pages/ChatMenusPage.kt. */
  private void buildChatMenus (List<ListItem> items) {
    // No header: the rows say what they are. The call buttons sit next to ⋮, in private chats.
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      link(R.id.btn_nggramMessageMenu, R.string.NggramMessageMenu),
      link(R.id.btn_nggramChatMenu, R.string.NggramChatMenu),
      link(R.id.btn_nggramProfileMenu, R.string.NggramProfileMenu),
      toggle(R.id.btn_nggramChatCallButtons, R.string.NggramChatCallButtons, R.string.NggramChatCallButtonsSub)
    );

    items.add(header(R.string.NggramHeaderTelegramAi));
    addRows(items, toggle(R.id.btn_nggramAiTools, R.string.NggramAiTools, R.string.NggramAiToolsSub));
    items.add(description(R.string.NggramAiToolsInfo));
  }

  /** Chats and messages › Groups, channels and profiles. The same rows as compose/pages/GroupsProfilesPage.kt. */
  private void buildGroupsProfiles (List<ListItem> items) {
    items.add(header(R.string.NggramHeaderGroupsChannels));
    addRows(items, toggle(R.id.btn_nggramR7ChannelReactions, R.string.NggramR7ChReactTitle, R.string.NggramR7ChReactSub));
    items.add(description(R.string.NggramR7ChReactInfo));
    addRows(items,
      toggle(R.id.btn_nggramChannelForwardButton, R.string.NggramChannelForwardButton, R.string.NggramChannelForwardButtonSub),
      toggle(R.id.btn_nggramPullToNext, R.string.NggramPullToNext, R.string.NggramPullToNextSub),
      // The add button on a join request asks first, until "Approve, and don't ask again" is picked once
      toggle(R.id.btn_nggramApproveAlways, R.string.NggramJoinRequestConfirm, R.string.NggramJoinRequestConfirmInfo)
    );

    items.add(header(R.string.NggramHeaderProfiles));
    addRows(items,
      toggle(R.id.btn_nggramShowPeerIds, R.string.NggramShowPeerIds, R.string.NggramShowPeerIdsSub),
      toggle(R.id.btn_nggramProfileLocalTime, R.string.NggramProfileLocalTime, R.string.NggramProfileLocalTimeSub),
      link(R.id.btn_nggramProfileTab, R.string.NggramProfileTab),
      tgxToggle(R.id.btn_separateMedia, R.string.SeparateMediaTab) // Telegram X's: photos and videos as two shared media tabs
    );
  }

  /** Chats and messages › Gestures: swipes and double taps on a message. The same rows as the Compose page (compose/pages/GesturesPage.kt). */
  private void buildGestures (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      link(R.id.btn_nggramSwipeLeft, R.string.NggramSwipeLeft),
      link(R.id.btn_nggramSwipeRight, R.string.NggramSwipeRight),
      // Telegram X's Swipe actions and Quick Reaction: what else the two swipes offer
      link(R.id.btn_chatSwipes, R.string.NggramSwipeBuiltIn),
      link(R.id.btn_quick_reaction, R.string.NggramSwipeReactions)
    );
    items.add(description(R.string.NggramSwipeInfo));
    addRows(items,
      link(R.id.btn_nggramDoubleTapReact, R.string.NggramDoubleTapReceived), // Double tap on received messages
      link(R.id.btn_nggramDoubleTapOwn, R.string.NggramDoubleTapOwn), // and on your own
      link(R.id.btn_nggramDoubleTapReaction, R.string.NggramDoubleTapReaction), // the account's default reaction
      toggle(R.id.btn_nggramTextSelectDrag, R.string.NggramSelTextDrag, R.string.NggramSelTextDragSub), // Select text without the menu
      toggle(R.id.btn_nggramTapTimeDetails, R.string.NggramTapTimeDetails, R.string.NggramTapTimeDetailsSub)
    );
  }

  /**
   * Chats and messages › Message box and sending: the message box's buttons and what typing does, then how messages are
   * sent, then Undo send. The same rows as the Compose page (compose/pages/MessageBoxPage.kt).
   */
  private void buildMessageBox (List<ListItem> items) {
    items.add(header(R.string.NggramMessageBox));
    addRows(items,
      link(R.id.btn_nggramInputButtons, R.string.NggramInputButtons),
      link(R.id.btn_nggramAttachTabs, R.string.NggramAttachTabs),
      toggle(R.id.btn_nggramTapToRecord, R.string.NggramTapToRecord, R.string.NggramTapToRecordSub)
    );
    items.add(description(R.string.NggramTapToRecordInfo));
    // The only Enter control: Telegram X's Interface › Send with Enter is hidden (NggramKeyboard.enterToSend)
    addRows(items, link(R.id.btn_nggramEnterToSend, R.string.NggramEnterToSend));
    items.add(description(R.string.NggramEnterToSendInfo));
    addRows(items,
      toggle(R.id.btn_nggramWordEmoji, R.string.NggramWordEmoji, R.string.NggramWordEmojiSub),
      toggle(R.id.btn_nggramMentionComma, R.string.NggramMentionComma, R.string.NggramMentionCommaSub),
      toggle(R.id.btn_nggramEmojiCategorySwipe, R.string.NggramEmojiCategorySwipe, R.string.NggramEmojiCategorySwipeSub), // the emoji panel's grid
      // Telegram X's two switches for typing (they were on Media, links and camera)
      tgxToggle(R.id.btn_hideChatKeyboard, R.string.HideChatKeyboard),
      tgxToggle(R.id.btn_markdown, R.string.EditMarkdown)
    );
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, NggramUi.markdownHint(this), false));

    items.add(header(R.string.NggramHeaderSending));
    addRows(items,
      toggle(R.id.btn_nggramPhotosHd, R.string.NggramPhotosHd, R.string.NggramPhotosHdSub),
      toggle(R.id.btn_nggramSilentVideoGif, R.string.NggramSilentVideoGif, R.string.NggramSilentVideoGifSub),
      tgxToggle(R.id.btn_mosaic, R.string.RememberAlbumSetting), // Telegram X's (it was on Media, links and camera)
      toggle(R.id.btn_nggramNoLinkPreviews, R.string.NggramNoLinkPreviews, R.string.NggramNoLinkPreviewsSub),
      toggle(R.id.btn_nggramStayOnSend, R.string.NggramStayOnSend, R.string.NggramStayOnSendSub)
    );

    // No header: the first row is called Undo send
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      link(R.id.btn_nggramUndoSend, R.string.NggramUndoSend),
      toggle(R.id.btn_nggramUndoSendBubbles, R.string.NggramUndoSendBubbles, R.string.NggramUndoSendBubblesSub),
      toggle(R.id.btn_nggramUndoSendNewest, R.string.NggramUndoSendNewest, R.string.NggramUndoSendNewestSub),
      toggle(R.id.btn_nggramUndoSendVoice, R.string.NggramUndoSendVoice, R.string.NggramUndoSendVoiceSub)
    );
    items.add(description(R.string.NggramUndoSendInfo));

    items.add(header(R.string.NggramHeaderForwardDelete));
    addRows(items,
      link(R.id.btn_nggramForwardSender, R.string.NggramFwdSetting), // Show sender, Hide sender or the last choice
      link(R.id.btn_nggramShareOptions, R.string.NggramShareOptions), // what holding Send shows in the share sheet, in order
      toggle(R.id.btn_nggramDeleteForEveryone, R.string.NggramDeleteForEveryone, R.string.NggramCheckedByDefault)
    );
  }

  /** Chats and messages › Voice to text: the same choices as Expressive design's page (compose/pages/VoiceToTextPage.kt). */
  private void buildVoiceToText (List<ListItem> items) {
    items.add(header(R.string.NggramSpeechHeaderEngine));
    addRows(items,
      link(R.id.btn_nggramSpeechEngine, R.string.NggramSpeechEngine),
      toggle(R.id.btn_nggramLiveCaptions, R.string.NggramLiveCaptions, R.string.NggramLiveCaptionsSub)
    );
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, R.id.btn_nggramSpeechEngineInfo, 0, speechEngineInfo(), false));
    items.add(header(R.string.NggramSpeechGemini));
    addRows(items,
      link(R.id.btn_nggramSpeechGeminiKey, R.string.NggramSpeechGeminiKey),
      link(R.id.btn_nggramSpeechGeminiModel, R.string.NggramSpeechGeminiModel),
      link(R.id.btn_nggramSpeechGeminiGetKey, R.string.NggramSpeechGeminiGetKey)
    );
    items.add(description(R.string.NggramSpeechGeminiInfo));
  }

  /** Chats and messages › XDrive: Saved Messages as a drive (compose/pages/XDriveSettingsPage.kt has the same rows). */
  private void buildXDrive (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      toggle(R.id.btn_nggramXDrive, R.string.NggramXDriveUse, R.string.NggramXDriveUseSub),
      toggle(R.id.btn_nggramXDriveOpensChat, R.string.NggramXDriveOpensChat, R.string.NggramXDriveOpensChatInfo),
      toggle(R.id.btn_nggramXDriveAutoSort, R.string.NggramXDriveAutoSort, R.string.NggramXDriveAutoSortSub),
      toggle(R.id.btn_nggramXDriveHideSecrets, R.string.NggramXDriveHideSecrets, R.string.NggramXDriveHideSecretsSub)
    );
    items.add(description(R.string.NggramXDriveInfo));
  }

  /** What each option does, over the options of a sheet: an option is one line, so a sentence after its name was cut off. */
  private static CharSequence optionInfos (String[] names, String[] infos) {
    android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
    for (int i = 0; i < names.length; i++) {
      if (i > 0) {
        b.append("\n\n");
      }
      int start = b.length();
      b.append(names[i]);
      b.setSpan(Lang.newBoldSpan(org.thunderdog.challegram.util.text.Text.needFakeBold(names[i])), start, b.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      b.append(": ").append(infos[i]);
    }
    return b;
  }

  /** The note under the engine: what it does, and that Gemini still needs its key. */
  private static String speechEngineInfo () {
    final NggramSettings settings = NggramSettings.instance();
    final int engine = settings.speechEngine();
    String info = Lang.getString(com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechEngineInfo(engine));
    return engine == NggramSettings.SPEECH_GEMINI && settings.geminiKey().isEmpty() ? info + "\n\n" + Lang.getString(R.string.NggramSpeechGeminiKeyBelow) : info;
  }

  private void updateSpeechEngineInfo () {
    int index = adapter.indexOfViewById(R.id.btn_nggramSpeechEngineInfo);
    if (index != -1 && adapter.getItems().get(index).setStringIfChanged(speechEngineInfo())) {
      adapter.updateItem(index);
    }
  }

  /**
   * Activity and reminders: Activity (com.dpkydv.nggram.activity, every mention, reply and reaction in one place),
   * Later's snoozed chats (com.dpkydv.nggram.later) and Check In's timer (com.dpkydv.nggram.checkin, started from a
   * chat's ⋮ menu).
   */
  private void buildActivity (List<ListItem> items) {
    // No header: the switch says what it is.
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items, toggle(R.id.btn_nggramActivityShow, R.string.NggramActivityShow, R.string.NggramActivityShowInfo));
    items.add(header(R.string.NggramHeaderInclude));
    addRows(items,
      toggle(R.id.btn_nggramActivityReactions, R.string.NggramActivityIncludeReactions, R.string.NggramActivityIncludeReactionsInfo),
      toggle(R.id.btn_nggramActivityMuted, R.string.NggramActivityIncludeMuted, R.string.NggramActivityIncludeMutedInfo),
      toggle(R.id.btn_nggramActivityDiscussion, R.string.NggramActivityIncludeDiscussion, R.string.NggramActivityIncludeDiscussionInfo),
      toggle(R.id.btn_nggramActivityLookBack, R.string.NggramActivityLookBack, R.string.NggramActivityLookBackInfo)
    );
    items.add(header(R.string.NggramHeaderWhereItShows));
    final boolean expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    addRows(items,
      toggle(R.id.btn_nggramActivityBadge, R.string.NggramActivityBadge, R.string.NggramActivityBadgeInfo),
      link(R.id.btn_nggramActivityNavBar, R.string.NggramActivityNavBar) // a tab of the bar, chosen on the bar's page
    );
    // The bell above the chat list: its only switch is on Header buttons
    items.add(description(expressive ? R.string.NggramActivityNavBarInfo : R.string.NggramActivityWhereInfo));
    addRows(items,
      link(R.id.btn_nggramActivityHidden, R.string.NggramActivityHiddenChats),
      new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramActivityClearAll, 0, R.string.NggramActivityClearAll)
        .setStringValue(Lang.getString(R.string.NggramActivityClearAllInfo))
        .setTextColorId(org.thunderdog.challegram.theme.ColorId.textNegative)
    );
    items.add(description(R.string.NggramActivityLocalNote));

    // Later: snoozed chats and reminders
    items.add(header(R.string.NggramLaterHeader));
    addRows(items,
      toggle(R.id.btn_nggramLaterRow, R.string.NggramLaterRowSetting, R.string.NggramLaterRowSettingSub),
      toggle(R.id.btn_nggramLaterRaise, R.string.NggramLaterRaise, R.string.NggramLaterRaiseSub),
      link(R.id.btn_nggramLaterWakeEarly, R.string.NggramLaterWakeEarly),
      link(R.id.btn_nggramLaterExact, R.string.NggramLaterExact),
      link(R.id.btn_nggramLaterChannel, 0, R.string.NggramLaterChannelLink, R.string.NggramLaterChannelLinkSub)
    );
  }

  /** Notifications and sounds › Keyword alerts: words that notify in muted chats too (compose/pages/KeywordAlertsPage.kt). */
  private void buildKeywords (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items, toggle(R.id.btn_nggramKeywordAlerts, R.string.NggramKeywordsUse, R.string.NggramKeywordsUseSub));
    items.add(header(R.string.NggramKeywordsWords));
    final List<ListItem> rows = new ArrayList<>();
    rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramKeywordAdd, R.drawable.baseline_add_24, R.string.NggramKeywordsAdd));
    for (String word : NggramSettings.instance().keywords()) {
      rows.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramKeyword, 0, word, false).setData(word));
    }
    addRows(items, rows.toArray(new ListItem[0]));
    items.add(description(R.string.NggramKeywordsWordsInfo));
    addRows(items,
      toggle(R.id.btn_nggramKeywordChannels, R.string.NggramKeywordsChannels, R.string.NggramKeywordsChannelsSub),
      link(R.id.btn_nggramKeywordSound, 0, R.string.NggramKeywordsSound, R.string.NggramKeywordsSoundSub)
    );
    items.add(description(R.string.NggramKeywordsInfo));
  }

  /** Notifications and sounds › Check In: a safety timer, started from a chat's ⋮ menu (compose/pages/CheckInPage.kt). */
  private void buildCheckIn (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      link(R.id.btn_nggramCheckInTimer, R.string.NggramCheckInTimer),
      link(R.id.btn_nggramCheckInGrace, R.string.NggramCheckInGrace),
      link(R.id.btn_nggramCheckInRadius, R.string.NggramCheckInRadius),
      toggle(R.id.btn_nggramCheckInLocation, R.string.NggramCheckInIncludeLocation, R.string.NggramCheckInLocationSub),
      toggle(R.id.btn_nggramCheckInBattery, R.string.NggramCheckInIncludeBattery),
      toggle(R.id.btn_nggramCheckInFollowUp, R.string.NggramCheckInFollowUp, R.string.NggramCheckInFollowUpSub)
    );
    items.add(description(R.string.NggramCheckInInfo));
  }

  private void buildTranslation (List<ListItem> items) {
    items.add(header(R.string.NggramHeaderService));
    addRows(items,
      link(R.id.btn_nggramTrProvider, R.string.NggramTrProvider),
      toggle(R.id.btn_nggramTrFallback, R.string.NggramTrFallback, R.string.NggramTrFallbackSub)
    );
    // The chosen AI or keyed service's address, key and model (the same rows as the Expressive page)
    switch (NggramSettings.instance().translateProvider()) {
      case com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_GEMINI:
        addRows(items, link(R.id.btn_nggramTrKey, R.string.NggramTrKey), link(R.id.btn_nggramTrModel, R.string.NggramTrModel));
        break;
      case com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_AI:
        addRows(items, link(R.id.btn_nggramTrAiUrl, R.string.NggramTrAiUrl), link(R.id.btn_nggramTrKey, R.string.NggramTrKey), link(R.id.btn_nggramTrModel, R.string.NggramTrModel));
        break;
      case com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_DEEPL:
        addRows(items, link(R.id.btn_nggramTrKey, R.string.NggramTrKey));
        break;
    }
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, R.id.btn_nggramTrProviderInfo, 0, com.dpkydv.nggram.translate.NggramTranslator.info(NggramSettings.instance().translateProvider()), false));

    items.add(header(R.string.NggramHeaderAutoTranslate));
    addRows(items,
      link(R.id.btn_nggramTrTarget, R.string.NggramTrTarget),
      toggle(R.id.btn_nggramTrAutoAll, R.string.NggramTrAutoAll),
      toggle(R.id.btn_nggramTrSuggest, R.string.NggramTrSuggest, R.string.NggramTrSuggestSub)
    );
    items.add(description(R.string.NggramTrAutoAllInfo));

    // In the message menu: Telegram X's style (pop-up, inline or none), Translate always, and while there is a style,
    // Telegram X's Quick translate and Do not translate (its page lists the languages). One Translation page: Telegram X's
    // own page is only Do not translate now.
    items.add(header(R.string.NggramHeaderInMessageMenu));
    if (Settings.instance().getChatTranslateMode() == Settings.TRANSLATE_MODE_NONE) {
      addRows(items, link(R.id.btn_nggramTrStyle, R.string.NggramTrStyle));
    } else {
      addRows(items,
        link(R.id.btn_nggramTrStyle, R.string.NggramTrStyle),
        toggle(R.id.btn_nggramTrAlways, R.string.NggramTrAlways, R.string.NggramTrAlwaysSub)
      );
      items.add(description(R.string.NggramTrAlwaysInfo));
      addRows(items,
        toggle(R.id.btn_nggramTrQuick, R.string.QuickTranslate, R.string.QuickTranslateDesc),
        link(R.id.btn_nggramTrDoNotTranslate, R.string.DoNotTranslate)
      );
    }
  }

  /**
   * Ghost mode (SECTION_PRIVACY): the main screen's ghost button, the side menu switch and the Quick Settings tile open it.
   * Reading, typing, online status and sending only: screenshots, saving, the phone number and content capture are on
   * Privacy and Security › This device, hidden people on Filters.
   */
  private void buildPrivacy (List<ListItem> items) {
    // No header: the switch is called Ghost mode already.
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items, toggle(R.id.btn_nggramGhostMode, R.drawable.baseline_ghost_24, R.string.NggramGhostModeToggle, R.string.NggramGhostModeSub));
    items.add(description(R.string.NggramGhostModeInfo));
    if (NggramGhost.hasSeveralAccounts()) {
      // Per account (AyuGram): with several accounts, ghost mode can be off for this one
      addRows(items, new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramGhostThisAccount, 0, R.string.NggramGhostThisAccount)
        .setStringValue(Lang.getString(R.string.NggramGhostThisAccountSub, tdlib.accountName())));
    }
    items.add(header(R.string.NggramHeaderReading));
    addRows(items,
      toggle(R.id.btn_nggramGhostDontRead, R.string.NggramGhostDontRead, R.string.NggramGhostDontReadSub),
      toggle(R.id.btn_nggramGhostReadOnSend, R.string.NggramGhostReadOnSend, R.string.NggramGhostReadOnSendSub),
      toggle(R.id.btn_nggramGhostLocalRead, R.string.NggramGhostLocalRead, R.string.NggramGhostLocalReadSub),
      toggle(R.id.btn_nggramGhostDontReadStories, R.string.NggramGhostDontReadStories, R.string.NggramGhostDontReadStoriesSub),
      toggle(R.id.btn_nggramGhostAskStories, R.string.NggramGhostAskStories, R.string.NggramGhostAskStoriesSub)
    );
    items.add(header(R.string.NggramHeaderTyping));
    addRows(items,
      toggle(R.id.btn_nggramGhostDontType, R.string.NggramGhostDontType, R.string.NggramGhostDontTypeSub),
      toggle(R.id.btn_nggramGhostTypingForStickers, R.string.NggramGhostTypingForStickers, R.string.NggramGhostTypingForStickersSub)
    );
    items.add(header(R.string.NggramHeaderOnlineStatus));
    addRows(items,
      toggle(R.id.btn_nggramGhostOffline, R.string.NggramGhostOffline, R.string.NggramGhostOfflineSub),
      toggle(R.id.btn_nggramGhostScheduleSend, R.string.NggramGhostScheduleSend, R.string.NggramGhostScheduleSendSub)
    );
    items.add(header(R.string.NggramHeaderSending));
    addRows(items, toggle(R.id.btn_nggramGhostSilent, R.string.NggramGhostSilent, R.string.NggramGhostSilentSub));

    items.add(description(R.string.NggramPrivacyInfo));
  }

  private void buildFilters (List<ListItem> items) {
    items.add(header(R.string.NggramHeaderHide));
    addRows(items,
      toggle(R.id.btn_nggramHideSponsored, R.string.NggramHideSponsored, R.string.NggramHideSponsoredSub),
      toggle(R.id.btn_nggramHideBlocked, R.string.NggramHideBlocked, R.string.NggramHideBlockedSub),
      toggle(R.id.btn_nggramZalgoFilter, R.string.NggramZalgoFilter, R.string.NggramZalgoFilterSub)
    );
    items.add(header(R.string.NggramHeaderWords));
    addRows(items, link(R.id.btn_nggramFilters, R.string.NggramWordFilters));
    items.add(description(R.string.NggramFiltersInfo));
    items.add(header(R.string.NggramHeaderPeople));
    addRows(items, link(R.id.btn_nggramHiddenPeople, R.string.NggramShadowBanned));
    items.add(description(R.string.NggramShadowBanInfo));
  }

  private void buildHistory (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items, link(R.id.btn_nggramHistoryView, R.drawable.baseline_history_24, R.string.NggramHistoryView, R.string.NggramHistoryViewSub));
    items.add(header(R.string.NggramHeaderSaving));
    addRows(items,
      toggle(R.id.btn_nggramHistorySaveDeleted, R.string.NggramHistorySaveDeleted),
      toggle(R.id.btn_nggramHistorySaveMedia, R.string.NggramHistorySaveMedia, R.string.NggramHistorySaveMediaSub),
      toggle(R.id.btn_nggramHistorySaveEdits, R.string.NggramHistorySaveEdits),
      toggle(R.id.btn_nggramKeepViewOnce, R.string.NggramKeepViewOnce, R.string.NggramKeepViewOnceSub),
      link(R.id.btn_nggramHistoryRetention, R.string.NggramHistoryRetention)
    );
    items.add(description(R.string.NggramHistorySettingsInfo));
    items.add(header(R.string.NggramHeaderDisplay));
    addRows(items,
      toggle(R.id.btn_nggramHistoryRedDeleted, R.string.NggramHistoryRedDeleted, R.string.NggramHistoryRedDeletedSub),
      toggle(R.id.btn_nggramHistoryFadeDeleted, R.string.NggramHistoryFadeDeleted, R.string.NggramHistoryFadeDeletedSub)
    );
    items.add(header(R.string.NggramHeaderLastSeen));
    addRows(items, toggle(R.id.btn_nggramSaveLastSeen, R.string.NggramSaveLastSeen, R.string.NggramSaveLastSeenSub));
    items.add(description(R.string.NggramLastSeenInfo));
  }

  /**
   * The page's rows after a choice that brings some or takes some away: only those move, with Telegram X's own list
   * motion, and the others are filled again in place (the whole page was swapped, so they popped in and out).
   */
  private void showRows (List<ListItem> rows) {
    final List<ListItem> shown = adapter.getItems();
    final int oldCount = shown.size(), newCount = rows.size(), both = Math.min(oldCount, newCount);
    int top = 0;
    while (top < both && sameRow(shown.get(top), rows.get(top))) {
      top++;
    }
    int bottom = 0;
    while (bottom < both - top && sameRow(shown.get(oldCount - 1 - bottom), rows.get(newCount - 1 - bottom))) {
      bottom++;
    }
    final org.thunderdog.challegram.component.attach.CustomItemAnimator animator = new org.thunderdog.challegram.component.attach.CustomItemAnimator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
    animator.setSupportsChangeAnimations(false);
    getRecyclerView().setItemAnimator(animator);
    shown.clear();
    shown.addAll(rows);
    if (oldCount - top - bottom > 0) {
      adapter.notifyItemRangeRemoved(top, oldCount - top - bottom);
    }
    if (newCount - top - bottom > 0) {
      adapter.notifyItemRangeInserted(top, newCount - top - bottom);
    }
    if (top > 0) {
      adapter.notifyItemRangeChanged(0, top);
    }
    if (bottom > 0) {
      adapter.notifyItemRangeChanged(newCount - bottom, bottom);
    }
    removeItemAnimatorDelayed(); // the search swaps the whole list without one
  }

  private static boolean sameRow (ListItem a, ListItem b) {
    return a.getViewType() == b.getViewType() && a.getId() == b.getId() && a.getStringResource() == b.getStringResource();
  }

  /** Telegram, Google Translate or Yandex Translate; a third-party service asks once, saying the text goes to it. */
  private void showTranslateProviderOptions () {
    com.dpkydv.nggram.translate.NggramTranslateProviderPicker.show(this, this::setTranslateProvider);
  }

  private void setTranslateProvider (int provider) {
    final int before = NggramSettings.instance().translateProvider();
    NggramSettings.instance().setTranslateProvider(provider);
    if (adapter.indexOfViewById(R.id.btn_nggramTrProvider) != -1 && (com.dpkydv.nggram.translate.NggramTranslator.needsSetup(before) || com.dpkydv.nggram.translate.NggramTranslator.needsSetup(provider))) {
      showRows(buildSectionItems(section())); // the service's key, model and address rows come and go
      return;
    }
    adapter.updateValuedSettingById(R.id.btn_nggramTrProvider);
    adapter.updateValuedSettingById(R.id.btn_nggramTrFallback);
    updateTranslateProviderInfo();
  }

  /** The key the chosen translation service uses. */
  private String translateKey () {
    final NggramSettings settings = NggramSettings.instance();
    switch (settings.translateProvider()) {
      case com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_GEMINI: return settings.geminiKey();
      case com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_DEEPL: return settings.translateDeeplKey();
      default: return settings.translateAiKey();
    }
  }

  /** The note under Translation service says who translates. */
  private void updateTranslateProviderInfo () {
    int index = adapter.indexOfViewById(R.id.btn_nggramTrProviderInfo);
    if (index != -1) {
      CharSequence info = com.dpkydv.nggram.translate.NggramTranslator.info(NggramSettings.instance().translateProvider());
      if (adapter.getItems().get(index).setStringIfChanged(info)) {
        adapter.updateItem(index);
      }
    }
  }

  // Settings that depend on other settings (NggramSettingDeps)

  /** A row that only applies while another setting allows it: greyed, with the reason under its title (0: usable). */
  private static void setReason (SettingView view, @StringRes int reason) {
    if (reason != 0) {
      view.setData(reason);
    }
    view.setEnabled(reason == 0);
  }

  /** A note whose text follows other settings. */
  private void updateDescription (@IdRes int id, @StringRes int text) {
    int index = adapter.indexOfViewById(id);
    if (index != -1 && adapter.getItems().get(index).setStringIfChanged(text)) {
      adapter.updateItem(index);
    }
  }

  /** Activity locks its other rows while it is off. */
  private void updateActivityRows () {
    adapter.updateValuedSettingById(R.id.btn_nggramActivityReactions);
    adapter.updateValuedSettingById(R.id.btn_nggramActivityMuted);
    adapter.updateValuedSettingById(R.id.btn_nggramActivityDiscussion);
    adapter.updateValuedSettingById(R.id.btn_nggramActivityLookBack);
    adapter.updateValuedSettingById(R.id.btn_nggramActivityBadge);
    adapter.updateValuedSettingById(R.id.btn_nggramActivityNavBar);
  }

  /** Default profile tab: the shared media tab a profile opens on (First tab, Media, Files, Links, Music, Voice, GIFs). */
  private void showProfileTabOptions () {
    final int[] choices = NggramSettingDeps.PROFILE_TAB_CHOICES;
    final int current = NggramSettings.instance().profileTab();
    ListItem[] items = new ListItem[choices.length];
    for (int i = 0; i < choices.length; i++) {
      // Option ids: the index + 1; the group is the row's id
      items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, NggramSettingDeps.profileTabName(choices[i]), R.id.btn_nggramProfileTab, choices[i] == current);
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_nggramProfileTab)
      .addHeaderItem(Lang.getString(R.string.NggramProfileTabInfo))
      .setRawItems(items)
      .setIntDelegate((settingsId, result) -> {
        int picked = result.get(R.id.btn_nggramProfileTab);
        if (picked >= 1 && picked <= choices.length) {
          NggramSettings.instance().setProfileTab(choices[picked - 1]);
        }
        if (adapter != null && !isDestroyed()) {
          adapter.updateValuedSettingById(R.id.btn_nggramProfileTab);
        }
      }));
  }

  /** Use system fonts: confirmed (Telegram X's warning when turning it on), then the app restarts. */
  private void toggleSystemFonts () {
    if (com.dpkydv.nggram.appearance.NggramFonts.restoreSystemFonts()) {
      adapter.updateValuedSettingById(R.id.btn_systemFonts);
      return;
    }
    final boolean turnOn = !Settings.instance().useSystemFonts();
    showWarning(com.dpkydv.nggram.appearance.NggramFonts.systemFontsWarning(this, turnOn), success -> {
      if (success) {
        com.dpkydv.nggram.appearance.NggramFonts.applySystemFonts(context, turnOn);
        adapter.updateValuedSettingById(R.id.btn_systemFonts);
      }
    });
  }

  /** App size (NggramAppSize): all of NGgram smaller or bigger; OK with a new size restarts the app, as Font does. */
  private void showAppSizeOptions () {
    final int[] sizes = com.dpkydv.nggram.appearance.NggramAppSize.SIZES;
    final int saved = NggramSettings.instance().appSize();
    ListItem[] items = new ListItem[sizes.length];
    for (int i = 0; i < sizes.length; i++) {
      // Option ids: the index + 1; the group is the row's id
      items[i] = new ListItem(ListItem.TYPE_RADIO_OPTION, i + 1, 0, com.dpkydv.nggram.appearance.NggramAppSize.name(sizes[i]), R.id.btn_nggramAppSize, sizes[i] == saved);
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_nggramAppSize)
      .addHeaderItem(Lang.getString(R.string.NggramAppSizeInfo))
      .setRawItems(items)
      .setIntDelegate((settingsId, result) -> {
        int picked = result.get(R.id.btn_nggramAppSize);
        if (picked >= 1 && picked <= sizes.length && sizes[picked - 1] != saved && !isDestroyed()) {
          NggramSettings.instance().setAppSize(sizes[picked - 1]);
          adapter.updateValuedSettingById(R.id.btn_nggramAppSize);
          org.thunderdog.challegram.tool.UI.post(() -> NggramApp.restart(context), 300);
        }
      }));
  }

  /** Two-pane layout and Split evenly lock the pane rows below them. */
  private void updatePaneRows () {
    adapter.updateValuedSettingById(R.id.btn_nggramPaneSplitEvenly);
    adapter.updateValuedSettingById(R.id.btn_nggramPaneResizable);
    adapter.updateValuedSettingById(R.id.btn_nggramFoldHingeSplit);
    updateDescription(R.id.btn_nggramPaneInfo, NggramSettingDeps.paneInfo());
  }

  private void buildBackup (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      link(R.id.btn_nggramExportSettings, R.drawable.baseline_share_24, R.string.NggramExportSettings, R.string.NggramExportSettingsSub),
      link(R.id.btn_nggramImportSettings, R.drawable.baseline_file_download_24, R.string.NggramImportSettings, R.string.NggramImportSettingsSub)
    );
    items.add(description(R.string.NggramBackupInfo));
    items.add(header(R.string.NggramCloudBackupHeader));
    addRows(items,
      toggle(R.id.btn_nggramCloudBackup, R.string.NggramCloudBackup, R.string.NggramCloudBackupSub),
      category(R.id.btn_nggramCloudBackupNow, R.drawable.baseline_cloud_24, R.string.NggramCloudBackupNow),
      category(R.id.btn_nggramCloudRestore, R.drawable.baseline_cloud_download_24, R.string.NggramCloudRestoreRow)
    );
    items.add(description(R.string.NggramCloudBackupInfo));
    addRows(items, new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramResetSettings, R.drawable.baseline_delete_24, R.string.NggramResetSettings).setTextColorId(org.thunderdog.challegram.theme.ColorId.textNegative));
  }

  private void buildUpdates (List<ListItem> items) {
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    addRows(items,
      link(R.id.btn_nggramUpdateChannel, R.string.NggramUpdateChannel),
      link(R.id.btn_nggramUpdateMode, R.string.NggramUpdateMode)
    );
    items.add(description(NggramUpdates.testChatId() != 0 ? R.string.NggramUpdateChannelInfoTest : R.string.NggramUpdateChannelInfo));
    addRows(items,
      new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramUpdateCheck, R.drawable.baseline_system_update_24, R.string.CheckForUpdates),
      new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramUpdateInstalled, R.drawable.baseline_info_24, R.string.NggramUpdateInstalled)
    );
    items.add(description(NggramUpdates.channel() == NggramUpdates.CHANNEL_TEST ? R.string.NggramUpdateCheckInfoTest : R.string.NggramUpdateCheckInfo));
  }

  // Values

  /** The theme in use: a built-in one's name, or the name of an installed theme (NGgram's themes are installed ones). */
  static String currentThemeName () { // NGgram: package, for NggramComposeBridge
    try {
      int themeId = org.thunderdog.challegram.theme.ThemeManager.instance().currentThemeId();
      if (org.thunderdog.challegram.theme.ThemeManager.isCustomTheme(themeId)) {
        String name = Settings.instance().getCustomThemeName(org.thunderdog.challegram.theme.ThemeManager.resolveCustomThemeId(themeId));
        return name != null && !name.isEmpty() ? name : Lang.getString(R.string.ThemeCustom);
      }
      return Lang.getString(org.thunderdog.challegram.theme.ThemeManager.getBuiltinThemeName(themeId));
    } catch (RuntimeException e) { // a theme being edited has no name
      return Lang.getString(R.string.ThemeCustom);
    }
  }

  /** The emoji set, as Settings → Stickers and emoji shows it. */
  static CharSequence emojiSetName () { // NGgram: package, for NggramComposeBridge
    if (com.dpkydv.nggram.appearance.NggramSystemEmoji.isEnabled()) {
      return Lang.getString(R.string.NggramEmojiSystem);
    }
    Settings.EmojiPack emojiPack = Settings.instance().getEmojiPack();
    if (emojiPack == null || BuildConfig.EMOJI_BUILTIN_ID.equals(emojiPack.identifier)) {
      return Lang.getString(R.string.EmojiBuiltIn);
    }
    return emojiPack.displayName;
  }

  /** Telegram X's translation style, with the names its own page uses. */
  /** Telegram X's Do not translate, as its page shows it: the app language, or the languages picked. */
  public static String doNotTranslateSummary () {
    Settings tgx = Settings.instance();
    if (tgx.getChatDoNotTranslateMode() != Settings.DO_NOT_TRANSLATE_MODE_SELECTED) {
      return Lang.getLanguageName(tgx.getLanguage().packInfo.pluralCode, "");
    }
    String[] languages = tgx.getAllNotTranslatableLanguages();
    if (languages == null || languages.length == 0) {
      return Lang.getString(R.string.PickLanguages);
    }
    if (languages.length < 4) {
      StringBuilder builder = new StringBuilder();
      for (String lang : languages) {
        if (builder.length() > 0) {
          builder.append(", ");
        }
        builder.append(Lang.getLanguageName(lang, lang));
      }
      return builder.toString();
    }
    return Lang.plural(R.string.DoNotTranslateLanguages, languages.length).toString();
  }

  static @StringRes int translateStyleName () { // NGgram: package, for NggramComposeBridge
    switch (Settings.instance().getChatTranslateMode()) {
      case Settings.TRANSLATE_MODE_INLINE: return R.string.ChatTranslateStyle2;
      case Settings.TRANSLATE_MODE_NONE: return R.string.NggramMainOff;
      case Settings.TRANSLATE_MODE_POPUP:
      default: return R.string.ChatTranslateStyle1;
    }
  }

  private static @StringRes int notificationIconName (int icon) {
    return icon == NggramSettings.NOTIFICATION_ICON_TELEGRAM_X ? R.string.NggramNotificationIconTelegramX : R.string.NggramNotificationIconNggram;
  }

  /** NGgram's X or Telegram X's original glyph in the status bar, apart from the app icon. New notifications use it. */
  private void showNotificationIconOptions () {
    boolean telegramX = NggramSettings.instance().notificationIcon() == NggramSettings.NOTIFICATION_ICON_TELEGRAM_X;
    showSettings(new SettingsWrapBuilder(R.id.btn_nggramNotificationIcon)
      .addHeaderItem(Lang.getString(R.string.NggramNotificationIconInfo))
      .setRawItems(new ListItem[] {
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_nggramNotificationIconNggram, 0, R.string.NggramNotificationIconNggram, R.id.btn_nggramNotificationIcon, !telegramX),
        new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_nggramNotificationIconTelegramX, 0, R.string.NggramNotificationIconTelegramX, R.id.btn_nggramNotificationIcon, telegramX)
      })
      .setIntDelegate((settingsId, result) -> {
        int picked = result.get(R.id.btn_nggramNotificationIcon);
        NggramSettings.instance().setNotificationIcon(picked == R.id.btn_nggramNotificationIconTelegramX ? NggramSettings.NOTIFICATION_ICON_TELEGRAM_X : NggramSettings.NOTIFICATION_ICON_NGGRAM);
        if (adapter != null && !isDestroyed()) {
          adapter.updateValuedSettingById(R.id.btn_nggramNotificationIcon);
        }
      }));
  }

  static int messageMenuHiddenCount () { // NGgram: package, for NggramComposeBridge
    int count = 0;
    for (com.dpkydv.nggram.chats.NggramMessageMenu.Option option : com.dpkydv.nggram.chats.NggramMessageMenu.OPTIONS) {
      // Only options the Message menu page lists (XDrive's Add to folder: while XDrive is on), so the count
      // never names a hidden option the user can't see there to show again
      if (com.dpkydv.nggram.chats.NggramMessageMenu.isAvailable(option.key) && com.dpkydv.nggram.chats.NggramMessageMenu.isHidden(option.key)) {
        count++;
      }
    }
    return count;
  }

  /**
   * About › Version: this build's version and how updates stand, the states Telegram X's main Settings shows on its
   * App updates row (NGgram's own way in to App updates).
   */
  static String aboutVersionValue (AppUpdater updater) { // NGgram: package, for NggramComposeBridge
    @StringRes int status;
    if (NggramUpdates.channel() == NggramUpdates.CHANNEL_OFF) {
      status = R.string.NggramAboutUpdatesOff;
    } else {
      switch (updater.state()) {
        case AppUpdater.State.CHECKING:
          status = R.string.NggramAboutUpdateChecking;
          break;
        case AppUpdater.State.AVAILABLE:
        case AppUpdater.State.DOWNLOADING:
          status = R.string.NggramAboutUpdateAvailable;
          break;
        case AppUpdater.State.READY_TO_INSTALL:
        case AppUpdater.State.INSTALLING:
          status = R.string.NggramAboutUpdateReady;
          break;
        case AppUpdater.State.NONE:
        default:
          status = R.string.NggramAboutUpToDate;
          break;
      }
    }
    return Lang.getString(R.string.NggramAboutVersionValue, com.dpkydv.nggram.update.NggramVersion.name(), Lang.getString(status));
  }

  /** The "Check for updates" row follows the updater, as in Telegram X's own settings. */
  private void bindUpdateCheck (SettingView v, boolean isUpdate) {
    AppUpdater updater = context().appUpdater();
    if (NggramUpdates.channel() == NggramUpdates.CHANNEL_OFF) {
      v.setEnabledAnimated(false, isUpdate);
      v.setName(R.string.CheckForUpdates);
      return;
    }
    switch (updater.state()) {
      case AppUpdater.State.CHECKING:
        v.setEnabledAnimated(false, isUpdate);
        v.setName(R.string.CheckingForUpdates);
        break;
      case AppUpdater.State.AVAILABLE: {
        v.setEnabledAnimated(true, isUpdate);
        long bytesToDownload = updater.totalBytesToDownload() - updater.bytesDownloaded();
        if (bytesToDownload > 0) {
          v.setName(Lang.getStringBold(R.string.DownloadUpdateSize, Strings.buildSize(bytesToDownload)));
        } else {
          v.setName(R.string.DownloadUpdate);
        }
        break;
      }
      case AppUpdater.State.DOWNLOADING:
        v.setEnabledAnimated(false, isUpdate);
        v.setName(Lang.getDownloadProgress(updater.bytesDownloaded(), updater.totalBytesToDownload(), true));
        break;
      case AppUpdater.State.READY_TO_INSTALL:
        v.setEnabledAnimated(true, isUpdate);
        v.setName(R.string.InstallUpdate);
        break;
      case AppUpdater.State.NONE:
      case AppUpdater.State.INSTALLING:
      default:
        v.setEnabledAnimated(true, isUpdate);
        v.setName(R.string.CheckForUpdates);
        break;
    }
  }

  private void onUpdateCheckClick () {
    if (NggramUpdates.channel() == NggramUpdates.CHANNEL_OFF) {
      return;
    }
    AppUpdater updater = context().appUpdater();
    switch (updater.state()) {
      case AppUpdater.State.NONE:
        manualUpdateCheck = true;
        updater.checkForUpdatesNow();
        break;
      case AppUpdater.State.AVAILABLE:
        // NGgram's update screen: the notes, the download and the install in one card
        if (!NggramUpdateScreen.show(this)) {
          updater.downloadUpdate();
        }
        break;
      case AppUpdater.State.READY_TO_INSTALL:
        if (!NggramUpdateScreen.install(this)) {
          updater.installUpdate();
        }
        break;
      default:
        break;
    }
  }

  private void showUpdateChannelOptions () {
    int[] channels = NggramUpdates.channels(); // Test builds only where the test channel is known
    String[] titles = new String[channels.length];
    for (int i = 0; i < channels.length; i++) {
      titles[i] = Lang.getString(NggramUpdates.channelName(channels[i]));
    }
    NggramChoice.show(this, Lang.getString(NggramUpdates.testChatId() != 0 ? R.string.NggramUpdateChannelInfoTest : R.string.NggramUpdateChannelInfo), titles, NggramChoice.indexOf(channels, NggramUpdates.channel()), (itemView, optionId) -> {
      int channel = channels[optionId - 1];
      if (channel != NggramUpdates.channel()) {
        NggramUpdates.setChannel(channel);
        AppUpdater updater = context().appUpdater();
        updater.resetNggramUpdate();
        if (channel != NggramUpdates.CHANNEL_OFF && updater.state() == AppUpdater.State.NONE) {
          manualUpdateCheck = true;
          updater.checkForUpdatesNow();
        }
        updateUpdateRows();
      }
      return true;
    });
  }

  private void showUpdateModeOptions () {
    if (NggramUpdates.channel() == NggramUpdates.CHANNEL_OFF) {
      return;
    }
    int[] modes = {Settings.AUTO_UPDATE_MODE_PROMPT, Settings.AUTO_UPDATE_MODE_WIFI_ONLY, Settings.AUTO_UPDATE_MODE_ALWAYS, Settings.AUTO_UPDATE_MODE_NEVER};
    String[] titles = new String[modes.length];
    for (int i = 0; i < modes.length; i++) {
      titles[i] = Lang.getString(NggramUpdates.modeName(modes[i]));
    }
    NggramChoice.show(this, null, titles, NggramChoice.indexOf(modes, Settings.instance().getAutoUpdateMode()), (itemView, optionId) -> {
      Settings.instance().setAutoUpdateMode(modes[optionId - 1]);
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateMode);
      return true;
    });
  }

  private void updateUpdateRows () {
    if (adapter != null) {
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateChannel);
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateMode);
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateCheck);
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateInstalled);
    }
  }

  @Override
  public void onAppUpdateStateChanged (int state, int oldState, boolean isApk) {
    if (isDestroyed()) {
      return;
    }
    if (manualUpdateCheck && oldState == AppUpdater.State.CHECKING) {
      manualUpdateCheck = false;
      if (state == AppUpdater.State.NONE) {
        // Not a toast: the card says it's up to date (or why the check failed) and shows what's in this build
        com.dpkydv.nggram.update.NggramUpdateScreen.upToDate(this, NggramUpdates.lastError());
      }
    }
    if (adapter != null) {
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateCheck);
      adapter.updateValuedSettingById(R.id.btn_nggramAboutVersion);
    }
  }

  @Override
  public void onAppUpdateDownloadProgress (long bytesDownloaded, long totalBytesToDownload) {
    if (adapter != null && !isDestroyed()) {
      adapter.updateValuedSettingById(R.id.btn_nggramUpdateCheck);
    }
  }

  @Override
  public void destroy () {
    super.destroy();
    context().appUpdater().removeListener(this);
  }

  private void updateGhostToggles () {
    adapter.updateValuedSettingById(R.id.btn_nggramGhostMode);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostDontRead);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostReadOnSend);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostLocalRead);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostDontReadStories);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostAskStories);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostDontType);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostOffline);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostTypingForStickers);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostScheduleSend);
    adapter.updateValuedSettingById(R.id.btn_nggramGhostSilent);
  }

  private static boolean isValueRow (int viewType) {
    switch (viewType) {
      case ListItem.TYPE_SETTING:
      case ListItem.TYPE_RADIO_SETTING:
      case ListItem.TYPE_VALUED_SETTING_COMPACT:
      case ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER:
        return true;
    }
    return false;
  }

  /**
   * Every value and switch the page shows, again: a page further in, another screen (the side menu, Telegram X's own
   * pages, the Quick Settings tile) or the result of a search may have changed them. Covers search results too.
   */
  private void refreshValues () {
    List<ListItem> shown = adapter.getItems();
    for (int i = 0; i < shown.size(); i++) {
      ListItem item = shown.get(i);
      if (item.getId() != 0 && isValueRow(item.getViewType())) {
        adapter.updateValuedSettingByPosition(i);
      }
    }
    if (!showingResults) {
      updateTranslateProviderInfo();
      updateDescription(R.id.btn_nggramPaneInfo, NggramSettingDeps.paneInfo());
    }
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (adapter != null) {
      refreshValues();
      if (highlightId != 0) {
        int id = highlightId;
        highlightId = 0;
        NggramSettingsSearch.flash(getRecyclerView(), adapter.indexOfViewById(id));
      }
    }
  }

  // Search

  @Override
  protected int getMenuId () {
    return R.id.menu_search;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  protected int getSearchHint () {
    return R.string.NggramSettingsSearchHint;
  }

  @Override
  protected void onEnterSearchMode () {
    super.onEnterSearchMode();
    searchIndex = buildSearchIndex();
  }

  /** Every setting, Telegram X's too; NGgram's rows read from this controller's own page lists. */
  private com.dpkydv.nggram.search.SearchIndex buildSearchIndex () {
    return com.dpkydv.nggram.search.SettingsSearchEngine.build(this, com.dpkydv.nggram.search.SettingsSearch.ORIGIN_NGGRAM, NggramComposeBridge.searchHits(this));
  }

  @Override
  protected void onSearchInputChanged (String query) {
    super.onSearchInputChanged(query);
    if (adapter == null) {
      return;
    }
    if (query.trim().isEmpty()) {
      showPage();
      return;
    }
    if (searchIndex == null) {
      searchIndex = buildSearchIndex();
    }
    showingResults = true;
    adapter.setItems(NggramSettingsSearch.buildHitResults(com.dpkydv.nggram.search.SettingsSearchEngine.search(searchIndex, query)), false);
    scrollToTop();
  }

  @Override
  protected void onLeaveSearchMode () {
    super.onLeaveSearchMode();
    showPage();
    searchIndex = null;
  }

  private void showPage () {
    if (showingResults && adapter != null) {
      showingResults = false;
      adapter.setItems(buildSectionItems(section()), false);
      scrollToTop();
    }
  }

  private void scrollToTop () {
    ((LinearLayoutManager) getRecyclerView().getLayoutManager()).scrollToPositionWithOffset(0, 0);
  }

  /** A tap on a search result. Returns false to let onClick run the row's own action (the result's switch, or main-page rows). */
  private boolean onSearchResultClick (View v) {
    if (!showingResults || !(v.getTag() instanceof ListItem)) {
      return false;
    }
    ListItem item = (ListItem) v.getTag();
    if (item.getData() instanceof com.dpkydv.nggram.search.SearchEntry) {
      // A Telegram X setting: its page opens in this stack and points at the row (Night mode's switch flips here)
      com.dpkydv.nggram.search.SearchEntry result = (com.dpkydv.nggram.search.SearchEntry) item.getData();
      com.dpkydv.nggram.search.InlineToggle toggle = result.getToggle();
      if (toggle != null && isSwitchTouch(v)) {
        adapter.toggleView(v);
        toggle.getToggle().invoke();
        return true;
      }
      preventLeavingSearchMode();
      com.dpkydv.nggram.search.SettingsSearchOpen.open(this, result, true);
      return true;
    }
    if (!(item.getData() instanceof NggramSettingsSearch.Entry)) {
      return false;
    }
    NggramSettingsSearch.Entry entry = (NggramSettingsSearch.Entry) item.getData();
    if (entry.isToggle && !item.getBoolValue() && isSwitchTouch(v)) {
      return false; // flip it right here (getBoolValue = locked by another switch)
    }
    NggramSettings.instance().addSearchRecent(NggramSettingsSearch.recentKey(entry));
    if (entry.subPage != 0) {
      // A row of a page further in (Side Menu, Message menu, ...): open that page and point at the row.
      preventLeavingSearchMode();
      RecyclerViewController<?> c = openSubPage(entry.subPage);
      navigateTo(c);
      NggramSettingsSearch.flashWhenShown(c, entry);
      return true;
    }
    if (entry.section == SECTION_MAIN) {
      preventLeavingSearchMode(); // come back to the results
      return false; // sections, What's new, About: same action as on the main page
    }
    if (entry.section == section()) {
      closeSearchMode(() -> {
        if (!isDestroyed()) {
          NggramSettingsSearch.flash(getRecyclerView(), adapter.indexOfViewById(entry.id));
        }
      });
      return true;
    }
    preventLeavingSearchMode();
    navigateTo(section(context, tdlib, entry.section, entry.id));
    return true;
  }

  private boolean isSwitchTouch (View v) {
    if (v != lastTouchView || !(v instanceof SettingView)) {
      return false;
    }
    TogglerView toggler = ((SettingView) v).getToggler();
    if (toggler == null) {
      return false;
    }
    int slop = Screen.dp(12f);
    return lastTouchX >= toggler.getLeft() - slop && lastTouchX <= toggler.getRight() + slop;
  }

  @Override
  public void onClick (View v) {
    if (onSearchResultClick(v)) { // settings search: opened the row's page
      return;
    }
    NggramSettings settings = NggramSettings.instance();
    @IdRes int id = v.getId();
    boolean wasOffline = settings.ghostOffline();
    if (id == R.id.btn_nggramGhostAskStories) {
      if (!settings.ghostDontReadStories()) {
        settings.setGhostAskStories(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramGhostThisAccount) {
      NggramGhost.setOnFor(tdlib.id(), adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramGhostMode) {
      settings.setGhostModeEnabled(!settings.isGhostModeEnabled());
    } else if (id == R.id.btn_nggramGhostDontRead) {
      settings.setGhostDontRead(!settings.ghostDontRead());
    } else if (id == R.id.btn_nggramGhostReadOnSend) {
      if (!settings.ghostDontRead()) {
        return;
      }
      settings.setGhostReadOnSend(!settings.ghostReadOnSend());
    } else if (id == R.id.btn_nggramGhostLocalRead) {
      if (!settings.ghostDontRead()) {
        return;
      }
      settings.setGhostLocalRead(!settings.ghostLocalRead());
    } else if (id == R.id.btn_nggramGhostDontReadStories) {
      settings.setGhostDontReadStories(!settings.ghostDontReadStories());
    } else if (id == R.id.btn_nggramGhostTypingForStickers) {
      settings.setGhostTypingForStickers(!settings.ghostTypingForStickers());
    } else if (id == R.id.btn_nggramGhostDontType) {
      settings.setGhostDontType(!settings.ghostDontType());
    } else if (id == R.id.btn_nggramGhostOffline) {
      settings.setGhostOffline(!settings.ghostOffline());
    } else if (id == R.id.btn_nggramGhostSilent) {
      if (!NggramSettingDeps.ghostSilentEnabled()) {
        return;
      }
      settings.setGhostSilent(!settings.ghostSilent());
    } else if (id == R.id.btn_nggramGhostScheduleSend) {
      if (!settings.ghostOffline()) {
        return;
      }
      settings.setGhostScheduleSend(!settings.ghostScheduleSend());
    } else if (id == R.id.btn_nggramHistorySaveDeleted) {
      settings.setHistorySaveDeleted(adapter.toggleView(v));
      adapter.updateValuedSettingById(R.id.btn_nggramHistorySaveMedia);
      adapter.updateValuedSettingById(R.id.btn_nggramHistoryRedDeleted);
      adapter.updateValuedSettingById(R.id.btn_nggramHistoryFadeDeleted);
      return;
    } else if (id == R.id.btn_nggramHistorySaveMedia) {
      if (settings.historySaveDeleted()) {
        settings.setHistorySaveMedia(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramHistorySaveEdits) {
      settings.setHistorySaveEdits(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramKeepViewOnce) {
      settings.setKeepViewOnce(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramHistoryFadeDeleted) {
      if (NggramSettingDeps.historyRedDeletedEnabled()) {
        settings.setHistoryFadeDeleted(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramHistoryRedDeleted) {
      if (NggramSettingDeps.historyRedDeletedEnabled()) {
        settings.setHistoryRedDeleted(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramHideSponsored) {
      settings.setHideSponsored(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramShowPeerIds) {
      settings.setShowPeerIds(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramSaveLastSeen) {
      settings.setSaveLastSeen(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramShowSeconds) {
      settings.setShowSeconds(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramHideMediaTime) {
      settings.setHideMediaTime(adapter.toggleView(v));
      NggramUi.invalidateAll(context());
      return;
    } else if (id == R.id.btn_nggramPlainTimeBottom) {
      settings.setPlainTimeAtBottom(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramBubblesChats) {
      tdlib.settings().setChatStyle(adapter.toggleView(v) ? org.thunderdog.challegram.theme.ThemeManager.CHAT_STYLE_BUBBLES : org.thunderdog.challegram.theme.ThemeManager.CHAT_STYLE_MODERN);
      return;
    } else if (id == R.id.btn_nggramBubblesChannels) {
      tdlib.settings().setForcePlainModeInChannels(!adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramShortMenus) {
      settings.setShortMenus(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramAvatarTint) {
      settings.setAvatarTint(adapter.toggleView(v));
      NggramUi.invalidateAll(context);
      return;
    } else if (id == R.id.btn_nggramFrostedBars) {
      settings.setFrostedBars(adapter.toggleView(v));
      NggramUi.invalidateAll(context);
      return;
    } else if (id == R.id.btn_reduceMotion) {
      Settings.instance().setReduceMotion(adapter.toggleView(v));
      NggramUi.invalidateAll(context); // the chat list's snow next to this page starts or stops
      return;
    } else if (id == R.id.btn_systemFonts) {
      toggleSystemFonts();
      return;
    } else if (id == R.id.btn_nggramAppSize) {
      showAppSizeOptions();
      return;
    } else if (id == R.id.btn_nggramChatFabsAvatarShape) {
      settings.setChatFabsAvatarShape(adapter.toggleView(v));
      // Open chats (the other pane) redraw now; their buttons take the shape before they draw (CircleButton.draw)
      com.dpkydv.nggram.NggramUi.invalidateAll(context);
      return;
    } else if (id == R.id.btn_nggramMatchIconPack) {
      settings.setMatchIconPack(adapter.toggleView(v));
      com.dpkydv.nggram.NggramUi.invalidateAll(context); // every avatar on screen
      return;
    } else if (id == R.id.btn_nggramBotButtonIcons) {
      settings.setBotButtonIcons(adapter.toggleView(v));
      // The icon slot is the same either way (NggramBotButtonLabel): open chats only need a redraw
      com.dpkydv.nggram.NggramUi.invalidateAll(context);
      return;
    } else if (id == R.id.btn_nggramTapTimeDetails) {
      settings.setTapTimeForDetails(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTextSelectDrag) {
      settings.setTextSelectDrag(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramDoubleTapReact || id == R.id.btn_nggramDoubleTapOwn) {
      final boolean own = id == R.id.btn_nggramDoubleTapOwn;
      com.dpkydv.nggram.chats.NggramSwipeActions.showDoubleTapPicker(this, own, () -> {
        adapter.updateValuedSettingById(id);
        adapter.updateValuedSettingById(R.id.btn_nggramDoubleTapReaction); // used only while a double tap reacts
      });
      return;
    } else if (id == R.id.btn_nggramDoubleTapReaction) {
      // The account's default reaction, picked in Telegram X's reaction grid (one choice)
      if (settings.doubleTapReacts()) {
        navigateTo(com.dpkydv.nggram.chats.NggramDoubleTapReaction.newPicker(context, tdlib));
      }
      return;
    } else if (id == R.id.btn_nggramEmojiCategorySwipe) {
      settings.setEmojiCategorySwipe(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramNoLinkPreviews) {
      settings.setNoLinkPreviews(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramLimitMessageWidth) {
      settings.setLimitMessageWidth(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramFoldHingeSplit) {
      if (!NggramSettingDeps.twoPaneOptionsEnabled()) {
        return;
      }
      settings.setFoldHingeSplit(adapter.toggleView(v));
      if (context.nggramTwoPane() != null) {
        context.nggramTwoPane().update();
      }
      return;
    } else if (id == R.id.btn_nggramFoldTabletop) {
      settings.setFoldTabletop(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramPaneSplitEvenly) {
      if (!NggramSettingDeps.twoPaneOptionsEnabled()) {
        return;
      }
      settings.setPaneSplitEvenly(adapter.toggleView(v));
      if (context.nggramTwoPane() != null) {
        context.nggramTwoPane().update();
      }
      updatePaneRows();
      return;
    } else if (id == R.id.btn_nggramPaneResizable) {
      if (!NggramSettingDeps.paneResizableEnabled()) {
        return;
      }
      settings.setPaneResizable(adapter.toggleView(v));
      if (context.nggramTwoPane() != null) {
        context.nggramTwoPane().update();
      }
      return;
    } else if (id == R.id.btn_nggramDragDrop) {
      settings.setDragDrop(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramOpenBeside) {
      settings.setOpenBeside(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramDeleteForEveryone) {
      settings.setDeleteForEveryoneByDefault(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramAiTools) {
      settings.setAiTools(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTrAlways) {
      settings.setTranslateAlways(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTrFallback) {
      if (!com.dpkydv.nggram.translate.NggramTranslator.isThirdParty(settings.translateProvider())) {
        return; // Telegram itself has nothing to fall back to
      }
      settings.setTranslateFallback(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTrProvider) {
      showTranslateProviderOptions();
      return;
    } else if (id == R.id.btn_nggramTrKey) {
      final int provider = settings.translateProvider();
      final boolean gemini = provider == com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_GEMINI;
      final int hint = gemini ? R.string.NggramSpeechGeminiKeyHint : provider == com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_DEEPL ? R.string.NggramTrDeeplKeyHint : R.string.NggramTrAiKeyHint;
      openInputAlert(Lang.getString(R.string.NggramTrKey), Lang.getString(hint), R.string.Save, R.string.Cancel, translateKey(), (inputView, result) -> {
        if (gemini) {
          settings.setGeminiKey(result.trim()); // the app's one Gemini key (Voice to text, XDrive)
        } else if (provider == com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_DEEPL) {
          settings.setTranslateDeeplKey(result);
        } else {
          settings.setTranslateAiKey(result);
        }
        adapter.updateValuedSettingById(R.id.btn_nggramTrKey);
        return true;
      }, true);
      return;
    } else if (id == R.id.btn_nggramTrAiUrl) {
      openInputAlert(Lang.getString(R.string.NggramTrAiUrl), Lang.getString(R.string.NggramTrAiUrlHint), R.string.Save, R.string.Cancel, settings.translateAiUrl(), (inputView, result) -> {
        settings.setTranslateAiUrl(result);
        adapter.updateValuedSettingById(R.id.btn_nggramTrAiUrl);
        return true;
      }, true);
      return;
    } else if (id == R.id.btn_nggramTrModel) {
      if (settings.translateProvider() == com.dpkydv.nggram.translate.NggramTranslator.PROVIDER_GEMINI) {
        final java.util.List<String> models = com.dpkydv.nggram.compose.pages.TranslationPageKt.getTRANSLATE_GEMINI_MODELS();
        final String[] titles = new String[models.size()], infos = new String[models.size()];
        for (int i = 0; i < models.size(); i++) {
          titles[i] = com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechModelName(models.get(i));
          infos[i] = Lang.getString(com.dpkydv.nggram.compose.pages.TranslationPageKt.translateGeminiModelInfo(models.get(i)));
        }
        NggramChoice.show(this, optionInfos(titles, infos), titles, models.indexOf(settings.translateGeminiModel()), (itemView, optionId) -> {
          settings.setTranslateGeminiModel(models.get(optionId - 1));
          adapter.updateValuedSettingById(R.id.btn_nggramTrModel);
          return true;
        });
      } else {
        openInputAlert(Lang.getString(R.string.NggramTrModel), Lang.getString(R.string.NggramTrAiModelHint), R.string.Save, R.string.Cancel, settings.translateAiModel(), (inputView, result) -> {
          settings.setTranslateAiModel(result);
          adapter.updateValuedSettingById(R.id.btn_nggramTrModel);
          return true;
        }, true);
      }
      return;
    } else if (id == R.id.btn_nggramTrTarget) {
      navigateTo(new com.dpkydv.nggram.chats.NggramTranslateTargetController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramTrAutoAll) {
      settings.setTranslateAutoAll(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTrSuggest) {
      settings.setTranslateSuggest(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTrStyle) {
      // Telegram X's translation style; Quick translate and Do not translate come and go with it
      final int[] modes = {Settings.TRANSLATE_MODE_POPUP, Settings.TRANSLATE_MODE_INLINE, Settings.TRANSLATE_MODE_NONE};
      final String[] titles = {Lang.getString(R.string.ChatTranslateStyle1), Lang.getString(R.string.ChatTranslateStyle2), Lang.getString(R.string.NggramMainOff)};
      NggramChoice.show(this, Lang.getString(R.string.NggramTrStyleInfo), titles, NggramChoice.indexOf(modes, Settings.instance().getChatTranslateMode()), (itemView, optionId) -> {
        Settings.instance().setChatTranslateMode(modes[optionId - 1]);
        showRows(buildSectionItems(section()));
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramTrQuick) {
      Settings.instance().setUseQuickTranslation(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramTrDoNotTranslate) {
      navigateTo(new org.thunderdog.challegram.ui.SettingsLanguageTranslateController(context, tdlib)); // the languages
      return;
    } else if (id == R.id.btn_nggramPhotosHd) {
      settings.setPhotosHd(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramMentionComma) {
      settings.setMentionComma(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramWordEmoji) {
      settings.setWordEmoji(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramSilentVideoGif) {
      settings.setSilentVideosAsGifs(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramStayOnSend) {
      settings.setStayOnSend(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramTapToRecord) {
      if (NggramSettingDeps.tapToRecordEnabled()) {
        settings.setTapToRecord(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramCheckInTimer || id == R.id.btn_nggramCheckInGrace) {
      final boolean timer = id == R.id.btn_nggramCheckInTimer;
      final int[] choices = timer ? NggramSettings.CHECK_IN_TIMERS : NggramSettings.CHECK_IN_GRACES;
      String[] titles = new String[choices.length];
      for (int i = 0; i < choices.length; i++) {
        titles[i] = com.dpkydv.nggram.checkin.NggramCheckInSheet.durationName(choices[i]);
      }
      // The row's line shows the value, so the alert delay's subtitle heads its choices.
      NggramChoice.show(this, timer ? null : Lang.getString(R.string.NggramCheckInGraceSub), titles, NggramChoice.indexOf(choices, timer ? settings.checkInTimer() : settings.checkInGrace()), (itemView, optionId) -> {
        if (timer) {
          settings.setCheckInTimer(choices[optionId - 1]);
        } else {
          settings.setCheckInGrace(choices[optionId - 1]);
        }
        adapter.updateValuedSettingById(timer ? R.id.btn_nggramCheckInTimer : R.id.btn_nggramCheckInGrace);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramCheckInRadius) {
      final int[] radii = NggramSettings.CHECK_IN_RADII;
      String[] titles = new String[radii.length];
      for (int i = 0; i < radii.length; i++) {
        titles[i] = com.dpkydv.nggram.checkin.NggramCheckInSheet.radiusName(radii[i]);
      }
      NggramChoice.show(this, null, titles, NggramChoice.indexOf(radii, settings.checkInRadius()), (itemView, optionId) -> {
        settings.setCheckInRadius(radii[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramCheckInRadius);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramCheckInLocation) {
      settings.setCheckInLocation(adapter.toggleView(v));
      adapter.updateValuedSettingById(R.id.btn_nggramCheckInFollowUp); // follows the switch
      return;
    } else if (id == R.id.btn_nggramCheckInBattery) {
      settings.setCheckInBattery(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramCheckInFollowUp) {
      if (settings.checkInLocation()) {
        settings.setCheckInFollowUp(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramEnterToSend) {
      int[] modes = {NggramSettings.ENTER_TO_SEND_AUTO, NggramSettings.ENTER_TO_SEND_ON, NggramSettings.ENTER_TO_SEND_OFF};
      String[] titles = new String[modes.length];
      for (int i = 0; i < modes.length; i++) {
        titles[i] = com.dpkydv.nggram.layout.NggramKeyboard.enterToSendName(modes[i]);
      }
      NggramChoice.show(this, null, titles, NggramChoice.indexOf(modes, settings.enterToSend()), (itemView, optionId) -> {
        settings.setEnterToSend(modes[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramEnterToSend);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramUndoSend) {
      final int[] delays = NggramSettings.UNDO_SEND_SECONDS;
      String[] titles = new String[delays.length];
      for (int i = 0; i < delays.length; i++) {
        titles[i] = com.dpkydv.nggram.chats.NggramUndoSend.delayName(delays[i]);
      }
      NggramChoice.show(this, Lang.getString(R.string.NggramUndoSendChoiceInfo), titles, NggramChoice.indexOf(delays, settings.undoSendSeconds()), (itemView, optionId) -> {
        settings.setUndoSendSeconds(delays[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramUndoSend);
        adapter.updateValuedSettingById(R.id.btn_nggramUndoSendBubbles); // locked while Undo send is off
        adapter.updateValuedSettingById(R.id.btn_nggramUndoSendNewest);
        adapter.updateValuedSettingById(R.id.btn_nggramUndoSendVoice);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramUndoSendBubbles) {
      if (NggramSettingDeps.undoSendOptionsEnabled()) {
        settings.setUndoSendBubbles(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramUndoSendNewest) {
      if (NggramSettingDeps.undoSendOptionsEnabled()) {
        settings.setUndoSendNewestOnly(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramUndoSendVoice) {
      if (NggramSettingDeps.undoSendVoiceEnabled()) {
        settings.setUndoSendVoice(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramInputButtons) {
      navigateTo(new com.dpkydv.nggram.chats.NggramInputButtonsController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramHeaderButtons) {
      navigateTo(new com.dpkydv.nggram.chats.NggramHeaderButtonsController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramArchiveMode) {
      // Telegram X's Hide from Chat List, per account: the chat list follows at once (ChatsController.onPreferenceChanged)
      String[] titles = {Lang.getString(R.string.NggramArchivePinned), Lang.getString(R.string.NggramArchiveHiddenValue)};
      NggramChoice.show(this, Lang.getString(R.string.NggramArchiveModeInfo), titles, tdlib.settings().needHideArchive() ? 1 : 0, (itemView, optionId) -> {
        tdlib.settings().setUserPreference(org.thunderdog.challegram.telegram.TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE, optionId == 2);
        adapter.updateValuedSettingById(R.id.btn_nggramArchiveMode);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramMergeCommunities) {
      settings.setMergeCommunities(adapter.toggleView(v));
      com.dpkydv.nggram.chats.NggramCommunities.notifyAllAccounts(); // the setting is shared by every account
      return;
    } else if (id == R.id.btn_nggramShowStories) {
      settings.setShowStories(adapter.toggleView(v)); // the same as the Compose page's switch
      return;
    } else if (id == R.id.btn_nggramChatListThumbs) {
      settings.setChatListThumbs(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramHideListEmojiStatus) {
      settings.setHideListEmojiStatus(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramChatCallButtons) {
      settings.setChatCallButtons(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_archiveSettings) {
      // Telegram X's Archive settings (what stays archived, show as folder): on Chat list now, not Notifications
      navigateTo(new org.thunderdog.challegram.ui.SettingsArchiveChatListController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramLaterRow) {
      com.dpkydv.nggram.later.NggramLater.setShowRow(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramLaterRaise) {
      com.dpkydv.nggram.later.NggramLater.setRaiseWoken(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramLaterWakeEarly) {
      com.dpkydv.nggram.later.NggramLater.showWakeEarlyPicker(this, () -> adapter.updateValuedSettingById(R.id.btn_nggramLaterWakeEarly));
      return;
    } else if (id == R.id.btn_nggramLaterExact) {
      com.dpkydv.nggram.later.NggramLater.openExactRow(this);
      return;
    } else if (id == R.id.btn_nggramLaterChannel) {
      com.dpkydv.nggram.later.NggramLater.openReminderChannelSettings(context());
      return;
    } else if (id == R.id.btn_nggramHideBlocked) {
      settings.setHideBlocked(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramZalgoFilter) {
      settings.setZalgoFilter(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramForwardSender) {
      // Forwarding: how the forward sheet starts (com.dpkydv.nggram.chats.NggramForwardOptions)
      final int[] modes = com.dpkydv.nggram.chats.NggramForwardOptions.DEFAULTS;
      String[] titles = new String[modes.length];
      for (int i = 0; i < modes.length; i++) {
        titles[i] = com.dpkydv.nggram.chats.NggramForwardOptions.defaultName(modes[i]);
      }
      NggramChoice.show(this, Lang.getString(R.string.NggramFwdSettingInfo), titles, NggramChoice.indexOf(modes, settings.forwardSender()), (itemView, optionId) -> {
        settings.setForwardSender(modes[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramForwardSender);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramSideMenu) {
      navigateTo(new NggramDrawerItemsController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramHideFab) {
      // New chat button: at the side, with the navigation bar (Expressive design's, while it is on) or hidden
      final int[] modes = NggramSettingDeps.newChatButtonChoices();
      String[] titles = new String[modes.length];
      for (int i = 0; i < modes.length; i++) {
        titles[i] = Lang.getString(NggramSettingDeps.newChatButtonName(modes[i]));
      }
      NggramChoice.show(this, null, titles, NggramChoice.indexOf(modes, NggramSettingDeps.newChatButton()), (itemView, optionId) -> {
        NggramSettingDeps.setNewChatButton(modes[optionId - 1]);
        if (context.nggramTwoPane() != null) {
          context.nggramTwoPane().update(); // where the button goes; Hide reaches the chat list by itself
        }
        adapter.updateValuedSettingById(R.id.btn_nggramHideFab);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramConnectionStatusStart) {
      if (NggramSettingDeps.connectionStatusPositionEnabled()) {
        settings.setConnectionStatusAtStart(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramProfileTab) {
      showProfileTabOptions();
      return;
    } else if (id == R.id.btn_nggramChatLook) {
      org.thunderdog.challegram.ui.MessagesController c = new org.thunderdog.challegram.ui.MessagesController(context, tdlib);
      c.setArguments(new org.thunderdog.challegram.ui.MessagesController.Arguments(org.thunderdog.challegram.ui.MessagesController.PREVIEW_MODE_WALLPAPER, null, null));
      navigateTo(c);
      return;
    } else if (id == R.id.btn_nggramEmojiSet) {
      // Telegram X's emoji set picker (with NGgram's System set); its only row, no longer on Stickers and emoji too.
      navigateTo(new org.thunderdog.challegram.ui.SettingsCloudEmojiController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramPullToNext) {
      settings.setPullToNext(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramChannelForwardButton) {
      settings.setChannelForwardButton(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramProfileLocalTime) {
      settings.setProfileLocalTime(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramXDrive) {
      settings.setXdrive(adapter.toggleView(v));
      adapter.updateValuedSettingById(R.id.btn_nggramXDriveOpensChat);
      adapter.updateValuedSettingById(R.id.btn_nggramXDriveAutoSort);
      adapter.updateValuedSettingById(R.id.btn_nggramXDriveHideSecrets);
      return;
    } else if (id == R.id.btn_nggramXDriveOpensChat) {
      settings.setXdriveOpensChat(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramXDriveAutoSort) {
      settings.setXdriveAutoSort(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramXDriveHideSecrets) {
      settings.setXdriveHideSecrets(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramXDrivePage) {
      navigateTo(section(context, tdlib, SECTION_XDRIVE));
      return;
    } else if (id == R.id.btn_nggramActivityShow) {
      settings.setActivityOn(adapter.toggleView(v));
      updateActivityRows();
      return;
    } else if (id == R.id.btn_nggramActivityHidden) {
      navigateTo(new com.dpkydv.nggram.activity.NggramActivityHiddenController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramActivityClearAll) {
      showOptions(Lang.getString(R.string.NggramActivityClearAllConfirm) + "\n\n" + Lang.getString(R.string.NggramActivityClearAllInfo),
        new int[] {R.id.btn_nggramActivityClearAllConfirm, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.NggramActivityClearAllButton), Lang.getString(R.string.Cancel)},
        new int[] {OptionColor.RED, OptionColor.NORMAL},
        new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
          if (optionId == R.id.btn_nggramActivityClearAllConfirm) {
            com.dpkydv.nggram.activity.NggramActivityStore.instance().clearAll(tdlib.id());
            org.thunderdog.challegram.tool.UI.showToast(Lang.getString(R.string.NggramActivityAllCleared), android.widget.Toast.LENGTH_SHORT);
          }
          return true;
        });
      return;
    } else if (id == R.id.btn_nggramActivityNavBar) {
      // The bar's Activity tab is chosen with the other tabs, on the Navigation bar page
      if (NggramSettingDeps.activityOptionsEnabled()) {
        navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.NAV_BAR));
      }
      return;
    } else if (id == R.id.btn_nggramActivityReactions || id == R.id.btn_nggramActivityMuted || id == R.id.btn_nggramActivityDiscussion ||
      id == R.id.btn_nggramActivityLookBack || id == R.id.btn_nggramActivityBadge) {
      if (!NggramSettingDeps.activityOptionsEnabled()) {
        return; // the reason is under the title
      }
      boolean value = adapter.toggleView(v);
      if (id == R.id.btn_nggramActivityReactions) {
        settings.setActivityReactions(value);
      } else if (id == R.id.btn_nggramActivityMuted) {
        settings.setActivityMuted(value);
      } else if (id == R.id.btn_nggramActivityDiscussion) {
        settings.setActivityDiscussion(value);
      } else if (id == R.id.btn_nggramActivityLookBack) {
        settings.setActivityLookBack(value);
      } else {
        settings.setActivityBadge(value);
      }
      return;
    } else if (id == R.id.btn_nggramR7ChannelReactions) {
      settings.setChannelReactions(adapter.toggleView(v)); // open chats follow (MessagesController listens)
      return;
    } else if (id == R.id.btn_nggramApproveAlways) {
      settings.setJoinRequestApproveDirectly(!adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_separateMedia) {
      Settings.instance().setNeedSeparateMediaTab(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_hideChatKeyboard) {
      Settings.instance().setNeedHideChatKeyboardOnScroll(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_markdown) {
      Settings.instance().setNewSetting(Settings.SETTING_FLAG_EDIT_MARKDOWN, adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_mosaic) {
      Settings.instance().setRememberAlbumSetting(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramChatMenus) {
      navigateTo(section(context, tdlib, SECTION_CHAT_MENUS));
      return;
    } else if (id == R.id.btn_nggramGroupsProfiles) {
      navigateTo(section(context, tdlib, SECTION_GROUPS_PROFILES));
      return;
    } else if (id == R.id.btn_nggramGestures) {
      navigateTo(section(context, tdlib, SECTION_GESTURES));
      return;
    } else if (id == R.id.btn_nggramMessageBox) {
      navigateTo(section(context, tdlib, SECTION_MESSAGE_BOX));
      return;
    } else if (id == R.id.btn_nggramSpeech) {
      navigateTo(section(context, tdlib, SECTION_VOICE_TO_TEXT));
      return;
    } else if (id == R.id.btn_nggramLinkChatOptions || id == R.id.btn_nggramLinkStickers) {
      NggramSettingsLinks.open(this, id); // Telegram X's pages
      return;
    } else if (id == R.id.btn_nggramTwoPane) {
      settings.setTwoPaneLayout(adapter.toggleView(v));
      if (context.nggramTwoPane() != null) {
        context.nggramTwoPane().update();
      }
      updatePaneRows();
      return;
    } else if (id == R.id.btn_nggramNavRailNames) {
      settings.setNavRailNames(adapter.toggleView(v));
      if (context.nggramTwoPane() != null) {
        context.nggramTwoPane().update();
      }
      return;
    } else if (id == R.id.btn_nggramNavRail) {
      if (com.dpkydv.nggram.layout.NggramNavRail.settingReason() != 0) {
        return;
      }
      settings.setNavRail(adapter.toggleView(v));
      adapter.updateValuedSettingById(R.id.btn_nggramNavRailNames);
      if (context.nggramTwoPane() != null) {
        context.nggramTwoPane().update(); // the rail comes or goes at once, and the chat list's header with it
      }
      return;
    } else if (id == R.id.btn_nggramBottomNav) {
      // Its page, in both designs: the switch and the tabs, and with Expressive design the colors, profile and side menu
      navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.NAV_BAR));
      return;
    } else if (id == R.id.btn_nggramCloudBackup) {
      boolean on = adapter.toggleView(v);
      settings.setCloudBackup(on);
      if (on) {
        NggramCloudBackup.backUp(tdlib, true);
      }
      return;
    } else if (id == R.id.btn_nggramCloudBackupNow) {
      NggramCloudBackup.addListener(new Runnable() {
        @Override
        public void run () {
          NggramCloudBackup.removeListener(this);
          if (!isDestroyed()) {
            adapter.updateValuedSettingById(R.id.btn_nggramCloudBackupNow); // the last backup's time under the row
          }
        }
      });
      NggramCloudBackup.backUp(tdlib, true);
      return;
    } else if (id == R.id.btn_nggramCloudRestore) {
      NggramCloudBackup.restoreLatest(tdlib);
      return;
    } else if (id == R.id.btn_nggramExportSettings) {
      NggramBackupFile.export(); // a .nggram file: a copy in Downloads/NGgram, then the share sheet
      return;
    } else if (id == R.id.btn_nggramImportSettings) {
      NggramBackupFile.pickAndImport(context); // Android's file picker, then a confirmation
      return;
    } else if (id == R.id.btn_nggramAboutSupport) {
      navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.SUPPORT));
      return;
    } else if (id == R.id.btn_nggramAboutBasedOn) {
      tdlib.ui().openUrl(this, "https://github.com/TGX-Android/Telegram-X", new org.thunderdog.challegram.telegram.TdlibUi.UrlOpenParameters().disableInstantView());
      return;
    } else if (id == R.id.btn_nggramAboutVersion) {
      navigateTo(section(context, tdlib, SECTION_UPDATES)); // a long press copies the version (onLongClick)
      return;
    } else if (id == R.id.btn_nggramLogsShare) {
      NggramLogs.confirmAndShare(this);
      return;
    } else if (id == R.id.btn_nggramResetSettings) {
      showOptions(Lang.getString(R.string.NggramResetSettingsConfirm), new int[] {R.id.btn_nggramResetSettings, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.NggramResetSettings), Lang.getString(R.string.Cancel)},
        new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
          if (optionId == R.id.btn_nggramResetSettings) {
            NggramBackup.reset();
            org.thunderdog.challegram.tool.UI.post(() -> NggramApp.restart(context), 300);
          }
          return true;
        });
      return;
    } else if (id == R.id.btn_nggramHistoryRetention) {
      int[] days = {7, 30, 365, 0};
      String[] titles = new String[days.length];
      for (int i = 0; i < days.length; i++) {
        titles[i] = days[i] == 0 ? Lang.getString(R.string.NggramRetentionForever) : Lang.getString(R.string.NggramRetentionDays, days[i]);
      }
      NggramChoice.show(this, Lang.getString(R.string.NggramHistoryRetentionInfo), titles, NggramChoice.indexOf(days, settings.historyRetentionDays()), (itemView, optionId) -> {
        settings.setHistoryRetentionDays(days[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramHistoryRetention);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramMessageMenu) {
      navigateTo(new com.dpkydv.nggram.chats.NggramMessageMenuController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramChatMenu) {
      navigateTo(new com.dpkydv.nggram.chats.NggramChatMenuController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramRowMenu || id == R.id.btn_nggramProfileMenu || id == R.id.btn_nggramAttachTabs) {
      navigateTo(new com.dpkydv.nggram.chats.NggramListMenuController(context, tdlib, id == R.id.btn_nggramRowMenu ? com.dpkydv.nggram.chats.NggramListMenu.ROW : id == R.id.btn_nggramAttachTabs ? com.dpkydv.nggram.chats.NggramListMenu.ATTACH : com.dpkydv.nggram.chats.NggramListMenu.PROFILE));
      return;
    } else if (id == R.id.btn_nggramShareOptions) {
      navigateTo(new com.dpkydv.nggram.chats.NggramShareOptionsController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramLiveCaptions) {
      settings.setLiveCaptions(adapter.toggleView(v));
    } else if (id == R.id.btn_nggramSpeechEngine) {
      int[] engines = {NggramSettings.SPEECH_AUTO, NggramSettings.SPEECH_TELEGRAM, NggramSettings.SPEECH_PHONE, NggramSettings.SPEECH_GEMINI};
      String[] titles = new String[engines.length], infos = new String[engines.length];
      for (int i = 0; i < engines.length; i++) {
        titles[i] = com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechEngineName(engines[i]);
        infos[i] = Lang.getString(com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechEngineInfo(engines[i]));
      }
      NggramChoice.show(this, optionInfos(titles, infos), titles, NggramChoice.indexOf(engines, settings.speechEngine()), (itemView, optionId) -> {
        settings.setSpeechEngine(engines[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramSpeechEngine);
        updateSpeechEngineInfo();
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramSpeechGeminiKey) {
      // Saving it empty removes the key (shared with XDrive's Organize)
      openInputAlert(Lang.getString(R.string.NggramSpeechGeminiKey), Lang.getString(R.string.NggramSpeechGeminiKeyHint), R.string.Save, R.string.Cancel, settings.geminiKey(), (inputView, result) -> {
        settings.setGeminiKey(result.trim());
        adapter.updateValuedSettingById(R.id.btn_nggramSpeechGeminiKey);
        adapter.updateValuedSettingById(R.id.btn_nggramSpeechGeminiModel);
        updateSpeechEngineInfo();
        return true;
      }, true);
      return;
    } else if (id == R.id.btn_nggramSpeechGeminiModel) {
      String[] models = {NggramSettings.GEMINI_FLASH_LITE, NggramSettings.GEMINI_FLASH, NggramSettings.GEMINI_PRO};
      int[] modelInfo = {R.string.NggramSpeechModelLiteInfo, R.string.NggramSpeechModelFlashInfo, R.string.NggramSpeechModelProInfo};
      String[] titles = new String[models.length], infos = new String[models.length];
      for (int i = 0; i < models.length; i++) {
        titles[i] = com.dpkydv.nggram.compose.pages.VoiceToTextPageKt.speechModelName(models[i]);
        infos[i] = Lang.getString(modelInfo[i]);
      }
      NggramChoice.show(this, optionInfos(titles, infos), titles, java.util.Arrays.asList(models).indexOf(settings.speechGeminiModel()), (itemView, optionId) -> {
        settings.setSpeechGeminiModel(models[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramSpeechGeminiModel);
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramSpeechGeminiGetKey) {
      tdlib.ui().openUrl(this, "https://aistudio.google.com/apikey", new org.thunderdog.challegram.telegram.TdlibUi.UrlOpenParameters().disableInstantView());
      return;
    } else if (id == R.id.btn_nggramFilters) {
      navigateTo(com.dpkydv.nggram.chats.NggramFiltersController.words(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramHiddenPeople) {
      navigateTo(com.dpkydv.nggram.chats.NggramFiltersController.people(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramMaterialYou) {
      if (NggramSettingDeps.themesLocked()) {
        return; // Expressive design: always the Material You colors
      }
      adapter.toggleView(v);
      com.dpkydv.nggram.appearance.NggramMaterialYou.toggle(this, () -> {
        if (!isDestroyed()) {
          adapter.updateValuedSettingById(R.id.btn_nggramMaterialYou);
          adapter.updateValuedSettingById(R.id.btn_nggramThemes);
        }
      });
      return;
    } else if (id == R.id.btn_nggramExpressive) {
      adapter.toggleView(v);
      com.dpkydv.nggram.appearance.NggramExpressive.setEnabled(this, !com.dpkydv.nggram.appearance.NggramExpressive.isEnabled());
      return;
    } else if (id == R.id.btn_nggramLoadingShapes) {
      final String[] names = new String[com.dpkydv.nggram.appearance.NggramLoadingShapes.count()];
      for (int i = 0; i < names.length; i++) {
        names[i] = Lang.getString(com.dpkydv.nggram.appearance.NggramLoadingShapes.name(i));
      }
      NggramChoice.show(this, null, names, com.dpkydv.nggram.appearance.NggramLoadingShapes.current(), (itemView, optionId) -> {
        if (optionId >= 1 && optionId <= names.length) {
          settings.setLoadingShapes(optionId - 1);
          adapter.updateValuedSettingById(R.id.btn_nggramLoadingShapes);
        }
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramSettingsHome) {
      NggramChoice.show(this, null, new String[] {Lang.getString(R.string.NggramSettingsHomeList), Lang.getString(R.string.NggramSettingsHomeCards)}, settings.settingsHome(), (itemView, optionId) -> {
        if (optionId == 1 || optionId == 2) {
          settings.setSettingsHome(optionId - 1);
          adapter.updateValuedSettingById(R.id.btn_nggramSettingsHome);
        }
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramMenuStyle) {
      final int[] styles = {NggramSettings.MENU_STYLE_SHEETS, NggramSettings.MENU_STYLE_COMPACT};
      final String[] titles = new String[styles.length];
      for (int i = 0; i < styles.length; i++) {
        titles[i] = com.dpkydv.nggram.appearance.NggramCompactMenu.styleName(styles[i]);
      }
      NggramChoice.show(this, null, titles, NggramChoice.indexOf(styles, settings.menuStyle()), (itemView, optionId) -> {
        if (optionId >= 1 && optionId <= styles.length) {
          settings.setMenuStyle(styles[optionId - 1]);
          adapter.updateValuedSettingById(R.id.btn_nggramMenuStyle);
        }
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramHoliday) {
      com.dpkydv.nggram.appearance.NggramFestive.setAll(this, adapter.toggleView(v));
      foldHoliday(true);
      return;
    } else if (id == R.id.btn_nggramSnow) {
      settings.setSnow(adapter.toggleView(v));
      NggramUi.invalidateAll(context); // two panes: the chat list is next to this page
      foldHoliday(false);
      return;
    } else if (id == R.id.btn_nggramSantaHat) {
      settings.setSantaHat(adapter.toggleView(v));
      NggramUi.invalidateAll(context);
      foldHoliday(false);
      return;
    } else if (id == R.id.btn_nggramChristmasColors) {
      com.dpkydv.nggram.appearance.NggramFestive.setChristmasColors(this, adapter.toggleView(v));
      foldHoliday(false);
      return;
    } else if (id == R.id.btn_nggramChristmasThemes) {
      navigateTo(new com.dpkydv.nggram.appearance.NggramThemesController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramHaptics) {
      // Saved before the switch moves, so its own toggle haptic plays when turned on and not when turned off
      settings.setHapticFeedback(!settings.hapticFeedback());
      adapter.toggleView(v);
      return;
    } else if (id == R.id.btn_nggramComposeTgx) {
      settings.setComposeTgxPages(adapter.toggleView(v)); // applies to Telegram X pages opened next
      return;
    } else if (id == R.id.btn_nggramChatListBigText) {
      if (com.dpkydv.nggram.chats.NggramChatListMode.isBigTextEnabled()) {
        com.dpkydv.nggram.chats.NggramChatListMode.setBigText(adapter.toggleView(v));
      }
      return;
    } else if (id == R.id.btn_nggramColorSource) {
      // Only with Expressive design, whose settings are the Compose pages: Colors and night mode there, at this row
      if (com.dpkydv.nggram.appearance.NggramColorSource.isAvailable()) {
        navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.COLORS_NIGHT, R.id.btn_nggramColorSource));
      }
      return;
    } else if (id == R.id.btn_nggramThemes) {
      if (!NggramSettingDeps.themesLocked()) {
        navigateTo(new com.dpkydv.nggram.appearance.NggramThemesController(context, tdlib));
      }
      return;
    } else if (id == R.id.btn_nggramAutoNightMode) {
      // Telegram X's Themes page: the color theme and night mode settings (Auto night mode).
      navigateTo(new org.thunderdog.challegram.ui.SettingsThemeController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramSectionAppearance) {
      navigateTo(section(context, tdlib, SECTION_APPEARANCE));
      return;
    } else if (id == R.id.btn_nggramSectionChatList) {
      navigateTo(section(context, tdlib, SECTION_CHAT_LIST));
      return;
    } else if (id == R.id.btn_nggramSectionChats) {
      navigateTo(section(context, tdlib, SECTION_MESSAGES));
      return;
    } else if (id == R.id.btn_nggramSectionTranslation) {
      navigateTo(section(context, tdlib, SECTION_TRANSLATION));
      return;
    } else if (id == R.id.btn_nggramSectionActivity) {
      navigateTo(section(context, tdlib, SECTION_ACTIVITY));
      return;
    } else if (id == R.id.btn_nggramSectionCheckIn) {
      navigateTo(section(context, tdlib, SECTION_CHECK_IN));
      return;
    } else if (id == R.id.btn_nggramSectionKeywords) {
      navigateTo(section(context, tdlib, SECTION_KEYWORDS));
      return;
    } else if (id == R.id.btn_nggramKeywordAlerts) {
      settings.setKeywordAlerts(adapter.toggleView(v));
      adapter.updateValuedSettingById(R.id.btn_nggramKeywordChannels);
      return;
    } else if (id == R.id.btn_nggramKeywordChannels) {
      settings.setKeywordChannels(adapter.toggleView(v));
      return;
    } else if (id == R.id.btn_nggramKeywordSound) {
      com.dpkydv.nggram.alerts.NggramKeywordAlerts.openSoundSettings(context);
      return;
    } else if (id == R.id.btn_nggramKeywordAdd) {
      openInputAlert(Lang.getString(R.string.NggramKeywordsAdd), Lang.getString(R.string.NggramKeywordsHint), R.string.Save, R.string.Cancel, null, (inputView, result) -> {
        if (settings.addKeyword(result)) {
          adapter.setItems(buildSectionItems(section()), false);
        }
        return true;
      }, true);
      return;
    } else if (id == R.id.btn_nggramKeyword) {
      final Object word = v.getTag() instanceof ListItem ? ((ListItem) v.getTag()).getData() : null;
      if (word instanceof String) {
        showOptions((String) word, new int[] {R.id.btn_delete, R.id.btn_cancel},
          new String[] {Lang.getString(R.string.NggramKeywordsRemove), Lang.getString(R.string.Cancel)},
          new int[] {OptionColor.RED, OptionColor.NORMAL},
          new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
            if (optionId == R.id.btn_delete) {
              settings.removeKeyword((String) word);
              adapter.setItems(buildSectionItems(section()), false);
            }
            return true;
          });
      }
      return;
    } else if (id == R.id.btn_nggramLargeScreens) {
      navigateTo(section(context, tdlib, SECTION_LARGE_SCREENS));
      return;
    } else if (id == R.id.btn_nggramColorsNight) {
      navigateTo(section(context, tdlib, SECTION_COLORS_NIGHT));
      return;
    } else if (id == R.id.btn_nggramTextIcons) {
      navigateTo(section(context, tdlib, SECTION_TEXT_ICONS));
      return;
    } else if (id == R.id.btn_nggramMenusBars) {
      navigateTo(section(context, tdlib, SECTION_MENUS_BARS));
      return;
    } else if (id == R.id.btn_nggramFontAdd) {
      com.dpkydv.nggram.appearance.NggramOwnFonts.pick(context, added -> {
        if (!added.isEmpty() && !isDestroyed()) {
          org.thunderdog.challegram.tool.UI.showToast(com.dpkydv.nggram.appearance.NggramOwnFonts.addedText(added), android.widget.Toast.LENGTH_SHORT);
          rebuildTextIcons();
          com.dpkydv.nggram.appearance.NggramFonts.showPicker(this); // to pick it
        }
      });
      return;
    } else if (id == R.id.btn_nggramFontRemove) {
      final List<com.dpkydv.nggram.appearance.NggramOwnFonts.Family> fonts = removableFonts();
      final Options.Builder b = new Options.Builder().info(Lang.getString(R.string.NggramFontRemoveInfo));
      for (int i = 0; i < fonts.size(); i++) {
        b.item(new OptionItem(i, Lang.getString(R.string.NggramFontRemove, fonts.get(i).name), OptionColor.RED, R.drawable.baseline_delete_24));
      }
      showOptions(b.build(), (itemView, index) -> {
        if (index >= 0 && index < fonts.size()) {
          com.dpkydv.nggram.appearance.NggramOwnFonts.remove(fonts.get(index));
          rebuildTextIcons();
        }
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramSectionPrivacy) {
      navigateTo(section(context, tdlib, SECTION_PRIVACY));
      return;
    } else if (id == R.id.btn_nggramSectionFilters) {
      navigateTo(section(context, tdlib, SECTION_FILTERS));
      return;
    } else if (id == R.id.btn_nggramSectionHistory) {
      navigateTo(section(context, tdlib, SECTION_HISTORY));
      return;
    } else if (id == R.id.btn_nggramSectionBackup) {
      navigateTo(section(context, tdlib, SECTION_BACKUP));
      return;
    } else if (id == R.id.btn_nggramSectionUpdates) {
      navigateTo(section(context, tdlib, SECTION_UPDATES));
      return;
    } else if (id == R.id.btn_nggramUpdateChannel) {
      showUpdateChannelOptions();
      return;
    } else if (id == R.id.btn_nggramUpdateMode) {
      showUpdateModeOptions();
      return;
    } else if (id == R.id.btn_nggramUpdateCheck) {
      onUpdateCheckClick();
      return;
    } else if (id == R.id.btn_nggramUpdateInstalled) {
      org.thunderdog.challegram.tool.UI.copyText(com.dpkydv.nggram.update.NggramVersion.withBuild(), R.string.CopiedText);
      return;
    } else if (id == R.id.btn_nggramAppIcon) {
      navigateTo(new com.dpkydv.nggram.appicons.NggramAppIconsController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramNotificationIcon) {
      showNotificationIconOptions();
      return;
    } else if (id == R.id.btn_nggramFont) {
      com.dpkydv.nggram.appearance.NggramFonts.showPicker(this); // OK with a new font restarts the app
      return;
    } else if (id == R.id.btn_nggramGuide) {
      navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.GUIDE)); // the same page in both designs
      return;
    } else if (id == R.id.btn_nggramWhatsNew) {
      navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.WHATS_NEW)); // the same page in both designs
      return;
    } else if (id == R.id.btn_nggramPremium) {
      navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.PREMIUM));
      return;
    } else if (id == R.id.btn_nggramIconPack) {
      navigateTo(new com.dpkydv.nggram.appearance.NggramIconPacksController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramChatListView) {
      com.dpkydv.nggram.chats.NggramChatListMode.showModePicker(this, () -> adapter.updateValuedSettingById(R.id.btn_nggramChatListView));
      return;
    } else if (id == R.id.btn_useHoldToPreview) {
      Settings.instance().setNeedPreviewChatsOnHold(adapter.toggleView(v));
      adapter.updateValuedSettingById(R.id.btn_nggramChatLongPress); // needs it
      return;
    } else if (id == R.id.btn_nggramChatLongPress) {
      if (NggramSettingDeps.chatLongPressEnabled()) { // off: the reason is under the title
        com.dpkydv.nggram.chats.NggramChatLongPress.showModePicker(this, () -> adapter.updateValuedSettingById(R.id.btn_nggramChatLongPress));
      }
      return;
    } else if (id == R.id.btn_nggramChatActionsOrder) {
      navigateTo(new com.dpkydv.nggram.chats.NggramChatActionsController(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramChatSwipe) {
      com.dpkydv.nggram.chats.NggramChatSwipe.showPicker(this, () -> adapter.updateValuedSettingById(R.id.btn_nggramChatSwipe));
      return;
    } else if (id == R.id.btn_nggramSwipeLeft || id == R.id.btn_nggramSwipeRight) {
      com.dpkydv.nggram.chats.NggramSwipeActions.showPicker(this, id == R.id.btn_nggramSwipeRight, () -> {
        adapter.updateValuedSettingById(id);
        adapter.updateValuedSettingById(R.id.btn_chatSwipes); // Reply or Forward picked again brings it back there
      });
      return;
    } else if (id == R.id.btn_chatSwipes) {
      final int[] choices = com.dpkydv.nggram.chats.NggramSwipeActions.BUILT_IN_CHOICES;
      final String[] titles = new String[choices.length];
      for (int i = 0; i < choices.length; i++) {
        titles[i] = com.dpkydv.nggram.chats.NggramSwipeActions.builtInName(choices[i]);
      }
      NggramChoice.show(this, Lang.getString(R.string.NggramSwipeBuiltInInfo), titles, NggramChoice.indexOf(choices, com.dpkydv.nggram.chats.NggramSwipeActions.builtIn()), (itemView, optionId) -> {
        com.dpkydv.nggram.chats.NggramSwipeActions.setBuiltIn(choices[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_chatSwipes);
        adapter.updateValuedSettingById(R.id.btn_nggramSwipeLeft); // what they do depends on it
        adapter.updateValuedSettingById(R.id.btn_nggramSwipeRight);
        return true;
      });
      return;
    } else if (id == R.id.btn_quick_reaction) {
      navigateTo(com.dpkydv.nggram.chats.NggramDoubleTapReaction.newQuickPicker(context, tdlib));
      return;
    } else if (id == R.id.btn_nggramAvatarCorners) {
      int[] values = com.dpkydv.nggram.appearance.NggramAvatarShapes.withShapes(NggramSettings.AVATAR_CORNERS);
      String[] names = new String[values.length];
      for (int i = 0; i < values.length; i++) {
        names[i] = avatarCornersName(values[i]);
      }
      NggramChoice.show(this, null, names, NggramChoice.indexOf(values, settings.avatarCorners()), (itemView, optionId) -> {
        final int index = optionId - 1;
        if (index >= 0 && index < values.length) {
          settings.setAvatarCorners(values[index]);
          adapter.updateValuedSettingById(R.id.btn_nggramAvatarCorners);
          // Redraw every avatar on screen now (lists only redraw rows when scrolled otherwise).
          com.dpkydv.nggram.NggramUi.invalidateAll(context);
        }
        return true;
      });
      return;
    } else if (id == R.id.btn_nggramHistoryView) {
      navigateTo(new com.dpkydv.nggram.history.NggramHistoryController(context, tdlib));
      return;
    } else {
      return;
    }
    if (wasOffline != settings.ghostOffline()) {
      NggramGhost.applyOnlineState();
    }
    updateGhostToggles();
  }

  @Override
  public boolean onLongClick (View v) {
    if (v.getId() == R.id.btn_nggramAboutVersion && !showingResults) {
      org.thunderdog.challegram.tool.UI.copyText(Lang.getAppBuildAndVersion(tdlib), R.string.CopiedText);
      return true;
    }
    if (!(v.getTag() instanceof ListItem)) {
      return false;
    }
    // Any other row, or a result of the search: a link that opens it
    final ListItem item = (ListItem) v.getTag();
    if (item.getData() instanceof com.dpkydv.nggram.search.SearchEntry) {
      return com.dpkydv.nggram.search.SettingsLinks.copy(this, (com.dpkydv.nggram.search.SearchEntry) item.getData());
    }
    if (item.getData() instanceof NggramSettingsSearch.Entry) {
      final NggramSettingsSearch.Entry entry = (NggramSettingsSearch.Entry) item.getData();
      return com.dpkydv.nggram.search.SettingsLinks.copy(this, entry.id, entry.key);
    }
    return com.dpkydv.nggram.search.SettingsLinks.copy(this, item.getId(), NggramSettingsSearch.keyOf(item));
  }

  static String avatarCornersName (int percent) { // NGgram: package, for NggramComposeBridge
    if (com.dpkydv.nggram.appearance.NggramAvatarShapes.isShape(percent)) {
      return Lang.getString(com.dpkydv.nggram.appearance.NggramAvatarShapes.name(percent));
    } else if (percent < 0) {
      return Lang.getString(R.string.NggramAvatarCornersTheme);
    } else if (percent >= 100) {
      return Lang.getString(R.string.NggramAvatarCornersCircle);
    } else if (percent >= 50) {
      return Lang.getString(R.string.NggramAvatarCornersRounded);
    } else if (percent >= 30) {
      return Lang.getString(R.string.NggramAvatarCornersSquircle);
    } else {
      return Lang.getString(R.string.NggramAvatarCornersSquare);
    }
  }
}
