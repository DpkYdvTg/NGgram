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
import com.dpkydv.nggram.NggramSettingDeps;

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

/**
 * The settings page of a menu the user arranges (Expressive design off; ListMenuPage with it on): the menu of a chat in
 * the chat list, a profile's ⋮ menu or the attach sheet's tabs.
 */
public final class NggramListMenuController extends RecyclerViewController<Void> implements View.OnClickListener {
  private final NggramListMenu menu;
  private SettingsAdapter adapter;
  private NggramReorder.Ui reorder;

  public NggramListMenuController (Context context, Tdlib tdlib, NggramListMenu menu) {
    super(context, tdlib);
    this.menu = menu;
  }

  @Override
  public int getId () {
    return menu == NggramListMenu.PROFILE ? R.id.controller_nggramProfileMenu : menu == NggramListMenu.ATTACH ? R.id.controller_nggramAttachTabs : R.id.controller_nggramRowMenu;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(menu.title);
  }

  private boolean canFold () {
    // Short menus off (Appearance): nothing is under More, what was put there stays saved for when it is on again
    return menu.canFold && NggramSettingDeps.shortMenusReason() == 0;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (reorder != null) {
          reorder.bind(item, view);
        }
        if (menu.canHide && item.getData() instanceof NggramListMenu.Option) {
          final NggramListMenu.Option option = (NggramListMenu.Option) item.getData();
          view.getToggler().setRadioEnabled(!menu.isHidden(option.key), isUpdate);
          final String name = Lang.getString(option.name);
          view.setName(canFold() && menu.goesUnderMore(option) ? Lang.getString(R.string.NggramMenuNameUnderMore, name) : name);
        }
      }
    };
    adapter.setItems(buildItems(menu), false);
    recyclerView.setAdapter(adapter);
    reorder = new NggramReorder.Ui(recyclerView, adapter, menu.list, item -> item.getData() instanceof NggramListMenu.Option ? ((NggramListMenu.Option) item.getData()).key : null, null, null);
  }

  /** Rows of this page. The settings search indexes these too. */
  public static List<ListItem> buildItems (NggramListMenu menu) {
    final List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, menu.info));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    for (NggramListMenu.Option option : menu.ordered()) {
      items.add(new ListItem(menu.canHide ? ListItem.TYPE_RADIO_SETTING : ListItem.TYPE_SETTING, R.id.btn_nggramListMenuItem, menu.iconOf(option), option.name).setData(option));
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramResetOrder, R.drawable.baseline_replay_24, R.string.NggramMenuEditReset));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    return items;
  }

  @Override
  public void onClick (View v) {
    final Object tag = v.getTag();
    if (v.getId() == R.id.btn_nggramResetOrder) {
      menu.reset();
      adapter.setItems(buildItems(menu), false);
    } else if (menu.canHide && v.getId() == R.id.btn_nggramListMenuItem && tag instanceof ListItem && ((ListItem) tag).getData() instanceof NggramListMenu.Option) {
      final ListItem item = (ListItem) tag;
      final NggramListMenu.Option option = (NggramListMenu.Option) item.getData();
      if (!canFold()) {
        menu.setHidden(option.key, !adapter.toggleView(v));
        return;
      }
      // In the menu, under More, or hidden
      final int current = menu.isHidden(option.key) ? 3 : menu.goesUnderMore(option) ? 2 : 1;
      final String[] titles = new String[3];
      for (int i = 0; i < titles.length; i++) {
        final String title = Lang.getString(i == 0 ? R.string.NggramMenuInMenu : i == 1 ? R.string.NggramMenuUnderMore : R.string.NggramMenuHidden);
        titles[i] = i + 1 == current ? Lang.getString(R.string.NggramMenuChoiceCurrent, title) : title;
      }
      showOptions(Lang.getString(option.name), new int[] {1, 2, 3}, titles, null, null, (itemView, optionId) -> {
        menu.setHidden(option.key, optionId == 3);
        if (optionId != 3) {
          menu.setUnderMore(option.key, optionId == 2);
        }
        adapter.updateValuedSetting(item);
        return true;
      });
    }
  }
}
