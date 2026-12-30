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

import android.content.Context;
import android.view.View;

import com.dpkydv.nggram.NggramReorder;
import com.dpkydv.nggram.appearance.NggramChoice;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Settings → NGgram → Messages → Message menu: which options a long press on a message shows, and in what order. */
public final class NggramMessageMenuController extends RecyclerViewController<Void> implements View.OnClickListener {
  private SettingsAdapter adapter;
  private NggramReorder.Ui reorder;

  public NggramMessageMenuController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramMessageMenu;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.NggramMessageMenu);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (reorder != null) {
          reorder.bind(item, view);
        }
        if (item.getId() == R.id.btn_nggramReactionBar) {
          // The popup menu always has the reactions above the message: there the bar is only on or off
          int mode = com.dpkydv.nggram.NggramSettings.instance().reactionBar();
          view.setData(com.dpkydv.nggram.NggramSettings.instance().messagePopup() ? NggramReactionBar.popupModeName(mode) : NggramReactionBar.modeName(mode));
          return;
        }
        if (item.getId() == R.id.btn_nggramMessageMenuIcons) {
          final int reason = com.dpkydv.nggram.NggramSettingDeps.shortMenusReason();
          view.getToggler().setRadioEnabled(NggramMessageMenu.iconsOn(), isUpdate);
          view.setEnabled(reason == 0);
          view.setData(reason != 0 ? reason : R.string.NggramMessageMenuIconsSub);
          return;
        }
        if (item.getId() == R.id.btn_nggramMessagePopup) {
          view.setEnabled(true); // its view may have been the greyed row's
          view.setData(item.getCharSequenceValue());
          view.getToggler().setRadioEnabled(com.dpkydv.nggram.NggramSettings.instance().messagePopup(), isUpdate);
          return;
        }
        Object data = item.getData();
        if (data instanceof NggramMessageMenu.Option) {
          NggramMessageMenu.Option option = (NggramMessageMenu.Option) data;
          String key = option.key;
          boolean hidden = NggramMessageMenu.isHidden(key);
          view.getToggler().setRadioEnabled(!hidden, isUpdate);
          // Under More: "Reply · under More" (Report and Restrict by default, as in Telegram X). A hidden More that
          // still shows while options wait under it (NggramMessageMenu.filter) says so; Report and Restrict under a
          // hidden More that the menu leaves out go with it, and say that instead.
          String name = Lang.getString(option.name);
          if (!hidden && NggramMessageMenu.isHiddenWithMore(key)) {
            name = Lang.getString(R.string.NggramMenuNameHiddenWithMore, name);
          } else if (!hidden && NggramMessageMenu.showsUnderMore(key)) {
            name = Lang.getString(R.string.NggramMenuNameUnderMore, name);
          } else if (hidden && NggramMessageMenu.KEY_MORE_OPTION.equals(key) && NggramMessageMenu.hasOptionsUnderMore()) {
            name = Lang.getString(R.string.NggramMenuNameMoreKept, name);
          }
          view.setName(name);
          // Summarize and Edit history are only added while their setting is on: greyed, but still touchable, as the
          // row's handle drags it (a disabled view gets no touches). onClick ignores the tap.
          boolean usable = com.dpkydv.nggram.NggramSettingDeps.messageMenuOptionEnabled(key);
          view.setIgnoreEnabled(true);
          view.setVisuallyEnabled(usable, isUpdate);
          view.getToggler().setDisabled(!usable, isUpdate);
        }
      }
    };
    adapter.setItems(buildItems(), false);
    recyclerView.setAdapter(adapter);
    reorder = new NggramReorder.Ui(recyclerView, adapter, NggramReorder.MESSAGE_MENU, item -> item.getData() instanceof NggramMessageMenu.Option ? ((NggramMessageMenu.Option) item.getData()).key : null, null, null);
  }

  /** Rows of this page. The settings search indexes these too. */
  public static List<ListItem> buildItems () {
    List<ListItem> items = new ArrayList<>();
    // Where the quick reactions go (top, under the options, or off): above the list, which can be long.
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    // The menu as a popup next to the message (Telegram) or as the sheet
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    // A bubble, not ⋯: on this page ⋯ is the More option, a few rows below
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramMessagePopup, R.drawable.baseline_chat_bubble_24, R.string.NggramMessagePopup)
      .setStringValue(Lang.getString(R.string.NggramMessagePopupInfo)));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramReactionBar, R.drawable.baseline_emoticon_outline_24, R.string.NggramReactionBar));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, reactionBarInfo()));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramMessageMenuIcons, 0, R.string.NggramMessageMenuIcons));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramMessageMenuInfo));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    // One list (Telegram X's options and NGgram's mixed, as in the menu); no separator rows, they would be dragged along.
    String[] keys = new String[NggramMessageMenu.OPTIONS.length];
    for (int i = 0; i < keys.length; i++) {
      keys[i] = NggramMessageMenu.OPTIONS[i].key;
    }
    for (String key : NggramReorder.ordered(NggramReorder.MESSAGE_MENU, keys)) {
      if (!NggramMessageMenu.isAvailable(key)) {
        continue;
      }
      for (NggramMessageMenu.Option option : NggramMessageMenu.OPTIONS) {
        if (option.key.equals(key)) {
          items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_nggramMenuItem, option.icon(), option.name).setData(option));
          break;
        }
      }
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramResetOrder, R.drawable.baseline_replay_24, R.string.NggramResetOrder));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    return items;
  }

  /** The reaction bar's description: the popup menu has its own, as there the bar is only on or off. */
  private static int reactionBarInfo () {
    return com.dpkydv.nggram.NggramSettings.instance().messagePopup() ? R.string.NggramReactionBarPopupInfo : R.string.NggramReactionBarInfo;
  }

  /** The reaction bar's row and description follow the Popup menu switch. */
  private void updateReactionBar () {
    adapter.updateValuedSettingById(R.id.btn_nggramReactionBar);
    int index = adapter.indexOfView(item -> item.getViewType() == ListItem.TYPE_DESCRIPTION &&
      (item.getStringResource() == R.string.NggramReactionBarInfo || item.getStringResource() == R.string.NggramReactionBarPopupInfo));
    if (index != -1 && adapter.getItems().get(index).setStringIfChanged(reactionBarInfo())) {
      adapter.updateItem(index);
    }
  }

  /**
   * The More row's name says when More shows though hidden, which the other rows' choices change; Report's and
   * Restrict's say whether they go with a hidden More, which follows More and those choices.
   */
  private void updateMoreRow () {
    for (NggramMessageMenu.Option option : NggramMessageMenu.OPTIONS) {
      if (NggramMessageMenu.KEY_MORE_OPTION.equals(option.key) || NggramMessageMenu.isTgxMoreOnly(option.key)) {
        adapter.updateValuedSettingByData(option);
      }
    }
  }

  @Override
  public void onClick (View v) {
    Object tag = v.getTag();
    if (v.getId() == R.id.btn_nggramMessagePopup) {
      com.dpkydv.nggram.NggramSettings.instance().setMessagePopup(adapter.toggleView(v));
      updateReactionBar();
      return;
    }
    if (v.getId() == R.id.btn_nggramMessageMenuIcons) {
      if (com.dpkydv.nggram.NggramSettingDeps.shortMenusReason() == 0) {
        NggramMessageMenu.setIconsOn(adapter.toggleView(v));
      }
      return;
    }
    if (v.getId() == R.id.btn_nggramReactionBar) {
      int stored = com.dpkydv.nggram.NggramSettings.instance().reactionBar();
      final boolean popup = com.dpkydv.nggram.NggramSettings.instance().messagePopup();
      // In the popup menu only On or Off: On keeps the stored Top or Bottom, which the sheet still follows
      int[] modes = popup ?
        new int[] {stored != com.dpkydv.nggram.NggramSettings.REACTION_BAR_OFF ? stored : com.dpkydv.nggram.NggramSettings.REACTION_BAR_TOP, com.dpkydv.nggram.NggramSettings.REACTION_BAR_OFF} :
        new int[] {com.dpkydv.nggram.NggramSettings.REACTION_BAR_TOP, com.dpkydv.nggram.NggramSettings.REACTION_BAR_BOTTOM, com.dpkydv.nggram.NggramSettings.REACTION_BAR_OFF};
      String[] titles = new String[modes.length];
      for (int i = 0; i < modes.length; i++) {
        titles[i] = popup ? NggramReactionBar.popupModeName(modes[i]) : NggramReactionBar.modeName(modes[i]);
      }
      NggramChoice.show(this, null, titles, NggramChoice.indexOf(modes, stored), (itemView, optionId) -> {
        com.dpkydv.nggram.NggramSettings.instance().setReactionBar(modes[optionId - 1]);
        adapter.updateValuedSettingById(R.id.btn_nggramReactionBar);
        return true;
      });
    } else if (v.getId() == R.id.btn_nggramResetOrder) {
      NggramReorder.reset(NggramReorder.MESSAGE_MENU);
      adapter.setItems(buildItems(), false);
    } else if (v.getId() == R.id.btn_nggramMenuItem && tag instanceof ListItem && ((ListItem) tag).getData() instanceof NggramMessageMenu.Option) {
      NggramMessageMenu.Option option = (NggramMessageMenu.Option) ((ListItem) tag).getData();
      if (!com.dpkydv.nggram.NggramSettingDeps.messageMenuOptionEnabled(option.key)) {
        return; // greyed: does nothing until its setting is on
      }
      if (!NggramMessageMenu.canGoInMore(option.key)) {
        boolean shown = adapter.toggleView(v);
        NggramMessageMenu.setHidden(option.key, !shown);
        adapter.updateValuedSetting((ListItem) tag); // More's name: whether it still shows while hidden
        updateMoreRow(); // Report and Restrict: whether they go with a hidden More
        return;
      }
      // In the menu, under the menu's More, or hidden. Restrict can only be under More or hidden, as Telegram X only
      // knows on More's page whether it applies.
      final ListItem item = (ListItem) tag;
      // Gone with a hidden More, Report and Restrict are neither under More nor hidden on their own: no choice is marked
      final int current = NggramMessageMenu.isHidden(option.key) ? 3 : NggramMessageMenu.isHiddenWithMore(option.key) ? 0 :
        NggramMessageMenu.showsUnderMore(option.key) ? 2 : 1;
      final boolean canBeInMenu = NggramMessageMenu.canChoosePlace(option.key);
      // Short menus off (Appearance): nothing is under More but Telegram X's own options there. What the user put under
      // it stays saved for when Short menus is on again
      final boolean onlyInMenu = com.dpkydv.nggram.NggramSettingDeps.shortMenusReason() != 0 && !NggramMessageMenu.isTgxMoreOnly(option.key);
      int[] optionIds = canBeInMenu ? new int[] {1, 2, 3} : onlyInMenu ? new int[] {1, 3} : new int[] {2, 3};
      String[] titles = new String[optionIds.length];
      for (int i = 0; i < optionIds.length; i++) {
        int optionId = optionIds[i];
        String title = Lang.getString(optionId == 1 ? R.string.NggramMenuInMenu : optionId == 2 ? R.string.NggramMenuUnderMore : R.string.NggramMenuHidden);
        titles[i] = optionId == current ? Lang.getString(R.string.NggramMenuChoiceCurrent, title) : title;
      }
      showOptions(Lang.getString(option.name), optionIds, titles, null, null, (itemView, optionId) -> {
        NggramMessageMenu.setHidden(option.key, optionId == 3);
        if (optionId != 3 && !onlyInMenu) {
          NggramMessageMenu.setUnderMore(option.key, optionId == 2);
        }
        adapter.updateValuedSetting(item);
        updateMoreRow(); // Under More turns More back on; More's name follows what waits under it
        return true;
      });
    }
  }
}
