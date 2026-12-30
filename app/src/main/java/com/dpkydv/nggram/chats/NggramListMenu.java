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
package com.dpkydv.nggram.chats;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.dpkydv.nggram.NggramReorder;
import com.dpkydv.nggram.NggramSettings;
import com.dpkydv.nggram.appearance.NggramHeaderMenuIcons;
import com.dpkydv.nggram.appearance.NggramMenuEditor;
import com.dpkydv.nggram.appearance.NggramMenuParts;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.unsorted.Settings;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A menu the user arranges by holding one of its options (NggramMenuEditor) or on its settings page, both with the same
 * list: the menu of a chat in the chat list ({@link #ROW}) and a profile's ⋮ menu ({@link #PROFILE}). A chat's own ⋮ menu
 * and a message's menu have stores of their own (NggramChatMenu, NggramMessageMenu). The attach sheet's tabs ({@link #ATTACH})
 * are such a list too, dragged in their bar.
 * <p>
 * An option nobody touched stays where the menu puts it: in the profile's, the rarely used ones fold under More only when
 * the menu is long (NggramMenuParts.arrange).
 */
public final class NggramListMenu {
  public static final class Option {
    public final String key;
    public final @StringRes int name;
    public final @DrawableRes int icon;
    final @IdRes int[] ids;

    Option (String key, @StringRes int name, @DrawableRes int icon, @IdRes int... ids) {
      this.key = key;
      this.name = name;
      this.icon = icon;
      this.ids = ids;
    }
  }

  /** Whether the option of a chat in the list is a button at the top of its menu, for the picture on its page. */
  public boolean showsAsButton (@NonNull Option option) {
    if (this == ROW) {
      for (int id : option.ids) {
        if (NggramChatMenu.isListButton(id)) {
          return true;
        }
      }
    }
    return false;
  }

  /** Every key of this class's settings starts with it (NggramBackup). */
  public static final String KEY_PREFIX = "nggram_lmenu_";

  /** The menu of a chat in the chat list (TdlibUi.showChatOptions), in the order it is built in. */
  public static final NggramListMenu ROW = new NggramListMenu("row_menu", false, true, R.string.NggramRowMenu, R.string.NggramRowMenuInfo,
    new Option("select", R.string.Select, R.drawable.baseline_playlist_add_check_24, R.id.btn_selectChat),
    new Option("notifications", R.string.MuteNotifications, R.drawable.baseline_notifications_off_24, R.id.btn_notifications),
    new Option("pin", R.string.PinToTop, R.drawable.deproko_baseline_pin_24, R.id.btn_pinChat, R.id.btn_unpinChat),
    new Option("archive", R.string.ArchiveChat, R.drawable.baseline_archive_24, R.id.btn_archiveChat, R.id.btn_unarchiveChat),
    new Option("snooze", R.string.NggramLaterSnooze, R.drawable.baseline_notifications_paused_24, R.id.btn_nggramLaterSnoozeChat, R.id.btn_nggramLaterUnsnooze),
    new Option("folder", R.string.AddToFolder, R.drawable.templarian_baseline_folder_plus_24, R.id.btn_addChatToFolder),
    new Option("folder_remove", R.string.RemoveFromFolder, R.drawable.templarian_baseline_folder_remove_24, R.id.btn_removeChatFromFolder),
    new Option("read", R.string.MarkAsRead, Config.ICON_MARK_AS_READ, R.id.btn_markChatAsRead, R.id.btn_markChatAsUnread),
    new Option("hide", R.string.NggramHideChat, R.drawable.baseline_eye_off_24, R.id.btn_nggramHideChat, R.id.btn_nggramUnhideChat),
    new Option("export", R.string.NggramExportChat, R.drawable.baseline_file_download_24, R.id.btn_nggramExportChat),
    new Option("clear", R.string.ClearHistory, R.drawable.templarian_baseline_broom_24, R.id.btn_clearChatHistory),
    new Option("delete", R.string.DeleteChat, R.drawable.baseline_delete_24, R.id.btn_removeChatFromList)
  );

  /** The ⋮ menu of a person, a bot, a group or a channel (ProfileController), in the order they are built in; what deletes or blocks last. */
  public static final NggramListMenu PROFILE = new NggramListMenu("profile_menu", true, true, R.string.NggramProfileMenu, R.string.NggramProfileMenuInfo,
    new Option("add_to_group", R.string.NggramAddBotTitle, 0, R.id.more_btn_addToGroup),
    new Option("add_member", R.string.AddMember, 0, R.id.more_btn_addMember),
    new Option("search", R.string.Search, 0, R.id.btn_nggramProfileSearch),
    new Option("video_call", R.string.NggramVideoCall, 0, R.id.btn_nggramVideoCall),
    new Option("secret_chat", R.string.StartEncryptedChat, 0, R.id.btn_newSecretChat),
    new Option("share", R.string.Share, 0, R.id.more_btn_share),
    new Option("admins", R.string.ViewAdmins, 0, R.id.more_btn_viewAdmins),
    new Option("stats", R.string.Stats, 0, R.id.more_btn_viewStats),
    new Option("revenue", R.string.NggramRevenue, 0, R.id.btn_nggramRevenue),
    new Option("boost", R.string.NggramBoost, 0, R.id.btn_nggramBoost),
    new Option("stories", R.string.NggramStories, 0, R.id.btn_nggramStories),
    new Option("stealth", R.string.NggramStoriesStealth, 0, R.id.btn_nggramStoriesStealth),
    new Option("send_gift", R.string.NggramGiftsSend, 0, R.id.btn_nggramSendGift),
    new Option("show_gifts", R.string.NggramGiftsShow, 0, R.id.btn_nggramShowGifts),
    new Option("folder", R.string.AddToFolder, 0, R.id.btn_nggramAddToFolder),
    new Option("translate", R.string.NggramTranslateChat, 0, R.id.btn_nggramAutoTranslate),
    new Option("theme", R.string.NggramChatTheme, 0, R.id.btn_nggramChatTheme),
    new Option("wallpaper", R.string.NggramChatWallpaper, 0, R.id.btn_nggramChatWallpaper),
    new Option("wallpaper_reset", R.string.NggramChatWallpaperReset, 0, R.id.btn_nggramChatWallpaperReset),
    new Option("birthday", R.string.NggramBirthdaySuggest, 0, R.id.btn_nggramSuggestBirthday),
    new Option("local_time", R.string.NggramLocalTimeSet, 0, R.id.btn_nggramLocalTimeSet),
    new Option("sharing", R.string.NggramDisableSharing, 0, R.id.btn_nggramDisableSharing, R.id.btn_nggramEnableSharing),
    new Option("passcode", R.string.PasscodeTitle, 0, R.id.btn_setPasscode),
    new Option("privacy", R.string.EditPrivacy, 0, R.id.more_btn_privacy),
    new Option("edit", R.string.RenameContact, 0, R.id.more_btn_edit),
    new Option("add_contact", R.string.AddContact, 0, R.id.more_btn_addToContacts),
    new Option("cloud_chat", R.string.OpenCloudChat, 0, R.id.more_btn_cloudChat),
    new Option("export", R.string.NggramExportChat, 0, R.id.btn_nggramExportChat),
    new Option("home_screen", R.string.NggramHomeScreen, 0, R.id.btn_nggramAddToHomeScreen),
    new Option("block", R.string.BlockContact, 0, R.id.more_btn_block),
    new Option("delete_contact", R.string.DeleteContact, 0, R.id.more_btn_delete),
    new Option("return", R.string.returnToGroup, 0, R.id.btn_returnToChat),
    new Option("delete", R.string.DeleteChat, 0, R.id.btn_removeChatFromList, R.id.btn_removeChatFromListAndStop)
  );

  /** The attach sheet's tabs (NggramAttachTabs): only their order. */
  public static final NggramListMenu ATTACH = new NggramListMenu("attach_tabs", false, false, R.string.NggramAttachTabs, R.string.NggramAttachTabsInfo,
    new Option("contact", R.string.AttachContact, R.drawable.baseline_person_24),
    new Option("file", R.string.File, R.drawable.baseline_insert_drive_file_24),
    new Option("gallery", R.string.Gallery, R.drawable.baseline_image_24),
    new Option("location", R.string.Location, R.drawable.baseline_location_on_24),
    new Option("poll", R.string.CreatePoll, R.drawable.baseline_poll_24)
  );

  /** The NggramReorder list with the user's order. */
  public final String list;
  /** Whether the menu can fold options under More. */
  public final boolean canFold;
  /** Whether its options can be hidden. */
  public final boolean canHide;
  public final @StringRes int title, info;
  public final Option[] options;
  private final String[] keys;
  private final String keyHidden, keyMore, keyInMenu;
  private @Nullable Set<String> hidden, more, inMenu;

  private NggramListMenu (String list, boolean canFold, boolean canHide, @StringRes int title, @StringRes int info, Option... options) {
    this.list = list;
    this.canFold = canFold;
    this.canHide = canHide;
    this.title = title;
    this.info = info;
    this.options = options;
    this.keys = new String[options.length];
    for (int i = 0; i < options.length; i++) {
      keys[i] = options[i].key;
    }
    this.keyHidden = KEY_PREFIX + list + "_hidden";
    this.keyMore = KEY_PREFIX + list + "_more";
    this.keyInMenu = KEY_PREFIX + list + "_in";
  }

  /** After a backup was read or the settings were reset. */
  public static void reload () {
    for (NggramListMenu menu : new NggramListMenu[] {ROW, PROFILE}) {
      menu.hidden = menu.more = menu.inMenu = null;
    }
  }

  // What the user chose

  private static Set<String> readSet (String settingKey) {
    final Set<String> set = new HashSet<>();
    final String value = Settings.instance().getString(settingKey, "");
    if (value != null) {
      for (String key : value.split(",")) {
        if (!key.isEmpty()) {
          set.add(key);
        }
      }
    }
    return set;
  }

  private static Set<String> with (String settingKey, Set<String> old, String key, boolean value) {
    final Set<String> set = new HashSet<>(old);
    if (value ? set.add(key) : set.remove(key)) {
      if (set.isEmpty()) {
        Settings.instance().remove(settingKey);
      } else {
        Settings.instance().putString(settingKey, String.join(",", set));
      }
    }
    return set;
  }

  private Set<String> hidden () {
    if (hidden == null) {
      hidden = readSet(keyHidden);
    }
    return hidden;
  }

  private Set<String> more () {
    if (more == null) {
      more = readSet(keyMore);
    }
    return more;
  }

  private Set<String> inMenu () {
    if (inMenu == null) {
      inMenu = readSet(keyInMenu);
    }
    return inMenu;
  }

  public boolean isHidden (String key) {
    return hidden().contains(key);
  }

  public void setHidden (String key, boolean value) {
    hidden = with(keyHidden, hidden(), key, value);
  }

  public int hiddenCount () {
    int count = 0;
    for (String key : keys) {
      if (isHidden(key)) {
        count++;
      }
    }
    return count;
  }

  /** The user put it under More. */
  public boolean isUnderMore (String key) {
    return canFold && more().contains(key);
  }

  /** The user put it in the menu itself. */
  public boolean isInMenu (String key) {
    return canFold && inMenu().contains(key);
  }

  public void setUnderMore (String key, boolean value) {
    if (canFold) {
      more = with(keyMore, more(), key, value);
      inMenu = with(keyInMenu, inMenu(), key, !value);
    }
  }

  /** Whether it goes under More, as its settings page shows it: chosen, or by itself when the menu is long. */
  public boolean goesUnderMore (Option option) {
    return isUnderMore(option.key) || canFold && !isInMenu(option.key) && NggramMenuParts.isRare(option.ids[0]);
  }

  public boolean hasOrder () {
    return NggramReorder.hasOrder(list);
  }

  public void reset () {
    NggramReorder.reset(list);
    Settings.instance().remove(keyHidden);
    Settings.instance().remove(keyMore);
    Settings.instance().remove(keyInMenu);
    hidden = more = inMenu = null;
  }

  /** All of the menu's options in the user's order, for its settings page. */
  public List<Option> ordered () {
    final List<Option> result = new ArrayList<>(options.length);
    for (String key : NggramReorder.ordered(list, keys)) {
      for (Option option : options) {
        if (option.key.equals(key)) {
          result.add(option);
          break;
        }
      }
    }
    return result;
  }

  public @DrawableRes int iconOf (Option option) {
    return option.icon != 0 ? option.icon : NggramHeaderMenuIcons.icon(option.ids[0], org.thunderdog.challegram.core.Lang.getString(option.name));
  }

  /** The key of an option of the menu; null: it isn't the user's to arrange, and always shows. */
  public @Nullable String keyOf (int id) {
    for (Option option : options) {
      for (int optionId : option.ids) {
        if (optionId == id) {
          return option.key;
        }
      }
    }
    return null;
  }

  // The menu

  /** Which of a menu's options show, and in what order: indexes into {@code ids}. Never none. */
  public List<Integer> shown (@NonNull int[] ids) {
    final List<Integer> all = sorted(ids);
    final List<Integer> result = new ArrayList<>(all.size());
    for (int i : all) {
      final String key = keyOf(ids[i]);
      if (key == null || !isHidden(key)) {
        result.add(i);
      }
    }
    return result.isEmpty() ? all : result;
  }

  private List<Integer> sorted (int[] ids) {
    final List<Integer> all = new ArrayList<>(ids.length);
    for (int i = 0; i < ids.length; i++) {
      all.add(i);
    }
    if (hasOrder()) {
      // The whole of the user's list, as its settings page shows it: the menus are not all built in that order (Block)
      final List<String> order = NggramReorder.ordered(list, keys);
      final List<Integer> slots = new ArrayList<>(), known = new ArrayList<>();
      for (int i = 0; i < ids.length; i++) {
        if (keyOf(ids[i]) != null) {
          slots.add(i);
          known.add(i);
        }
      }
      java.util.Collections.sort(known, (a, b) -> Integer.compare(order.indexOf(keyOf(ids[a])), order.indexOf(keyOf(ids[b]))));
      for (int i = 0; i < slots.size(); i++) {
        all.set(slots.get(i), known.get(i));
      }
    }
    return all;
  }

  /** The options of a sheet as the user arranged them; holding one arranges them there. */
  public @NonNull ViewController.Options apply (@NonNull ViewController.Options options, @NonNull Runnable reopen) {
    final ViewController.OptionItem[] items = options.items;
    final int[] ids = new int[items.length];
    for (int i = 0; i < items.length; i++) {
      ids[i] = items[i].id;
    }
    final List<Integer> shown = shown(ids);
    final ViewController.OptionItem[] result = new ViewController.OptionItem[shown.size()];
    for (int i = 0; i < result.length; i++) {
      result[i] = items[shown.get(i)];
    }
    final ViewController.Options arranged = new ViewController.Options(options.info, options.title, options.subtitle, result, options.maxLineCount);
    arranged.nggramEditor = new Editor(reopen) {
      @NonNull
      @Override
      public List<NggramMenuEditor.Item> items () {
        final List<NggramMenuEditor.Item> list = new ArrayList<>(items.length);
        for (int i : sorted(ids)) {
          final String key = keyOf(ids[i]);
          if (key != null) {
            list.add(new NggramMenuEditor.Item(key, items[i].name, items[i].icon, NggramChatMenu.isListButton(ids[i]) ? NggramMenuEditor.BUTTONS : NggramMenuEditor.IN_MENU,
              isHidden(key) ? NggramMenuEditor.HIDDEN : NggramMenuEditor.IN_MENU, false, true).setRed(items[i].textColor == ViewController.OptionColor.RED));
          }
        }
        return list;
      }
    };
    return arranged;
  }

  /** A ⋮ menu as the user arranged it; holding an option arranges it there. */
  public @NonNull NggramMenuParts.Menu apply (@NonNull int[] ids, @NonNull String[] titles, @NonNull Runnable reopen) {
    final NggramMenuParts.Menu menu = NggramMenuParts.arrange(ids, titles, null, this);
    final NggramMenuParts parts = menu.parts != null ? menu.parts : new NggramMenuParts(NggramMenuParts.NO_IDS, NggramMenuParts.NO_TITLES, 0, NggramMenuParts.NO_IDS, NggramMenuParts.NO_TITLES);
    parts.editor = new Editor(reopen) {
      @NonNull
      @Override
      public List<NggramMenuEditor.Item> items () {
        final List<NggramMenuEditor.Item> list = new ArrayList<>(ids.length);
        final NggramMenuParts.Menu now = NggramMenuParts.arrange(ids, titles, null, NggramListMenu.this);
        add(list, now.ids, now.titles, NggramMenuEditor.IN_MENU);
        if (now.parts != null) {
          add(list, now.parts.foldIds, now.parts.foldTitles, NggramMenuEditor.UNDER_MORE);
        }
        for (int i : sorted(ids)) {
          final String key = keyOf(ids[i]);
          if (key != null && isHidden(key)) {
            boolean there = false; // everything is hidden: it shows all the same
            for (NggramMenuEditor.Item item : list) {
              if (item.key.equals(key)) {
                item.place = NggramMenuEditor.HIDDEN;
                there = true;
              }
            }
            if (!there) {
              list.add(item(key, ids[i], titles[i], NggramMenuEditor.HIDDEN));
            }
          }
        }
        return list;
      }

      private void add (List<NggramMenuEditor.Item> list, int[] ids, String[] titles, int place) {
        for (int i = 0; i < ids.length; i++) {
          final String key = keyOf(ids[i]);
          if (key != null) {
            list.add(item(key, ids[i], titles[i], place));
          }
        }
      }

      private NggramMenuEditor.Item item (String key, int id, String title, int place) {
        return new NggramMenuEditor.Item(key, title, NggramHeaderMenuIcons.icon(id, title), NggramMenuEditor.IN_MENU, place, true, true).setRed(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && NggramHeaderMenuIcons.isDestructive(id, title));
      }
    };
    return new NggramMenuParts.Menu(menu.ids, menu.titles, menu.icons, parts);
  }

  private abstract class Editor implements NggramMenuEditor.Model {
    private final Runnable reopen;

    Editor (Runnable reopen) {
      this.reopen = reopen;
    }

    @Override
    public boolean hasMore () {
      return canFold && NggramSettings.instance().shortMenus();
    }

    @Override
    public void save (@NonNull List<NggramMenuEditor.Item> items) {
      for (NggramMenuEditor.Item item : items) {
        setHidden(item.key, item.place == NggramMenuEditor.HIDDEN);
        if (item.place != NggramMenuEditor.HIDDEN && hasMore() && item.changedPart()) {
          setUnderMore(item.key, item.place == NggramMenuEditor.UNDER_MORE);
        }
      }
      NggramMenuEditor.saveOrder(list, NggramReorder.ordered(list, keys), keys, items);
      if (hasMore()) {
        // What nobody chose folds by how long the menu is: where that would now differ from what the user just arranged,
        // the option stays where it was seen. The others are left alone, for the menus of other chats.
        final java.util.Map<String, Integer> now = new java.util.HashMap<>();
        for (NggramMenuEditor.Item item : items()) {
          now.put(item.key, item.place);
        }
        for (NggramMenuEditor.Item item : items) {
          final Integer place = now.get(item.key);
          if (place != null && place != item.place && place != NggramMenuEditor.HIDDEN && item.place != NggramMenuEditor.HIDDEN) {
            setUnderMore(item.key, item.place == NggramMenuEditor.UNDER_MORE);
          }
        }
      }
    }

    @Override
    public void reset () {
      NggramListMenu.this.reset();
    }

    @Override
    public void reopen () {
      reopen.run();
    }
  }
}
