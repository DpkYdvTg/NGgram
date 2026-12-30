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
 * Settings → NGgram → Messages → Chat menu (Expressive design off; ChatMenuPage with it on): what a chat's ⋮ menu shows,
 * what waits under More…, and in what order.
 */
public final class NggramChatMenuController extends RecyclerViewController<Void> implements View.OnClickListener {
  private SettingsAdapter adapter;
  private NggramReorder.Ui reorder;

  public NggramChatMenuController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramChatMenu;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.NggramChatMenu);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        if (reorder != null) {
          reorder.bind(item, view);
        }
        if (item.getId() == R.id.btn_nggramChatMenuIcons) {
          final int reason = com.dpkydv.nggram.NggramSettingDeps.shortMenusReason();
          view.getToggler().setRadioEnabled(NggramChatMenu.iconsOn(), isUpdate);
          view.setEnabled(reason == 0);
          view.setData(reason != 0 ? reason : R.string.NggramChatMenuIconsSub);
          return;
        }
        if (item.getData() instanceof NggramChatMenu.Option) {
          NggramChatMenu.Option option = (NggramChatMenu.Option) item.getData();
          boolean hidden = NggramChatMenu.isHidden(option.key);
          view.getToggler().setRadioEnabled(!hidden, isUpdate);
          String name = Lang.getString(option.name);
          view.setName(NggramChatMenu.isUnderMore(option.key) ? Lang.getString(R.string.NggramMenuNameUnderMore, name) : name);
        }
      }
    };
    adapter.setItems(buildItems(), false);
    recyclerView.setAdapter(adapter);
    reorder = new NggramReorder.Ui(recyclerView, adapter, NggramReorder.CHAT_MENU, item -> item.getData() instanceof NggramChatMenu.Option ? ((NggramChatMenu.Option) item.getData()).key : null, null, null);
  }

  /** Rows of this page. The settings search indexes these too. */
  public static List<ListItem> buildItems () {
    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramChatMenuIcons, 0, R.string.NggramChatMenuIcons));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramChatMenuInfo));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    for (String key : NggramReorder.ordered(NggramReorder.CHAT_MENU, NggramChatMenu.defaultKeys())) {
      if (!NggramChatMenu.isAvailable(key)) {
        continue;
      }
      for (NggramChatMenu.Option option : NggramChatMenu.OPTIONS) {
        if (option.key.equals(key)) {
          items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_nggramChatMenuItem, option.icon, option.name).setData(option));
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

  @Override
  public void onClick (View v) {
    Object tag = v.getTag();
    if (v.getId() == R.id.btn_nggramResetOrder) {
      NggramReorder.reset(NggramReorder.CHAT_MENU);
      adapter.setItems(buildItems(), false);
    } else if (v.getId() == R.id.btn_nggramChatMenuIcons) {
      if (com.dpkydv.nggram.NggramSettingDeps.shortMenusReason() == 0) {
        NggramChatMenu.setIconsOn(adapter.toggleView(v));
      }
    } else if (v.getId() == R.id.btn_nggramChatMenuItem && tag instanceof ListItem && ((ListItem) tag).getData() instanceof NggramChatMenu.Option) {
      final ListItem item = (ListItem) tag;
      final NggramChatMenu.Option option = (NggramChatMenu.Option) item.getData();
      // In the menu, under More…, or hidden
      final int current = NggramChatMenu.isHidden(option.key) ? 3 : NggramChatMenu.isUnderMore(option.key) ? 2 : 1;
      // Short menus off (Appearance): nothing is under More, what was put there stays saved for when it is on again
      final boolean hasMore = com.dpkydv.nggram.NggramSettingDeps.shortMenusReason() == 0;
      int[] optionIds = hasMore ? new int[] {1, 2, 3} : new int[] {1, 3};
      String[] titles = new String[optionIds.length];
      for (int i = 0; i < optionIds.length; i++) {
        int optionId = optionIds[i];
        String title = Lang.getString(optionId == 1 ? R.string.NggramMenuInMenu : optionId == 2 ? R.string.NggramMenuUnderMore : R.string.NggramMenuHidden);
        titles[i] = optionId == current ? Lang.getString(R.string.NggramMenuChoiceCurrent, title) : title;
      }
      showOptions(Lang.getString(option.name), optionIds, titles, null, null, (itemView, optionId) -> {
        NggramChatMenu.setHidden(option.key, optionId == 3);
        if (optionId != 3 && hasMore) {
          NggramChatMenu.setUnderMore(option.key, optionId == 2);
        }
        adapter.updateValuedSetting(item);
        return true;
      });
    }
  }
}
