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

import com.dpkydv.nggram.NggramSettings;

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

/** Settings → NGgram → Chats and messages → Message box and sending → Message box buttons: which buttons the message box shows. Open chats update at once. */
public final class NggramInputButtonsController extends RecyclerViewController<Void> implements View.OnClickListener {
  // NGgram: public for the Compose Message box buttons page (nggram-m3e)
  public static final String[] KEYS = {NggramSettings.INPUT_BUTTON_COMMANDS, NggramSettings.INPUT_BUTTON_SCHEDULED, NggramSettings.INPUT_BUTTON_DICTATE, NggramSettings.INPUT_BUTTON_CAMERA, NggramSettings.INPUT_BUTTON_VOICE};
  public static final int[] NAMES = {R.string.NggramInputCommands, R.string.NggramInputScheduled, R.string.NggramDictateHold, R.string.NggramInputCamera, R.string.NggramInputVoice};
  public static final int[] ICONS = {R.drawable.deproko_baseline_bots_command_26, R.drawable.baseline_date_range_24, R.drawable.baseline_mic_24, R.drawable.deproko_baseline_camera_26, R.drawable.deproko_baseline_msg_voice_24};

  private SettingsAdapter adapter;

  public NggramInputButtonsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramInputButtons;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.NggramInputButtons);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        Object data = item.getData();
        if (item.getId() == R.id.btn_nggramInputAttachTyping) {
          view.setData(item.getCharSequenceValue());
          view.getToggler().setRadioEnabled(NggramSettings.instance().inputAttachWhileTyping(), isUpdate);
        } else if (item.getId() == R.id.btn_nggramQuickResults) {
          view.setData(item.getCharSequenceValue());
          view.getToggler().setRadioEnabled(NggramSettings.instance().quickResults(), isUpdate);
        } else if (item.getId() == R.id.btn_nggramQuickResultsHelp) {
          view.setData(item.getCharSequenceValue());
        } else if (item.getId() == R.id.btn_nggramHoldQuickSend) {
          view.setData(item.getCharSequenceValue());
          view.getToggler().setRadioEnabled(NggramSettings.instance().holdQuickSend(), isUpdate);
        } else if (data instanceof String) {
          view.getToggler().setRadioEnabled(!NggramSettings.instance().inputButtonHidden((String) data), isUpdate);
        }
      }
    };
    adapter.setItems(buildItems(), false);
    recyclerView.setAdapter(adapter);
  }

  /** Rows of this page. The settings search indexes these too. */
  public static List<ListItem> buildItems () {
    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramInputButtonsInfo));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    for (int i = 0; i < KEYS.length; i++) {
      if (i > 0) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR));
      }
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_nggramInputButton, ICONS[i], NAMES[i]).setData(KEYS[i]));
    }
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    // The note is about the buttons above (commands, camera, scheduled), so it stays under them
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramInputButtonsNote));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramInputAttachTyping, R.drawable.deproko_baseline_attach_26, R.string.NggramInputAttachTyping)
      .setStringValue(Lang.getString(R.string.NggramInputAttachTypingInfo)));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramQuickResults, R.drawable.baseline_auto_awesome_24, R.string.NggramQuickResults)
      .setStringValue(Lang.getString(R.string.NggramQuickResultsInfo)));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramQuickResultsHelp, R.drawable.baseline_help_24, R.string.NggramQuickHelp)
      .setStringValue(Lang.getString(R.string.NggramQuickHelpSub)));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR));
    items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_nggramHoldQuickSend, R.drawable.baseline_gesture_24, R.string.NggramHoldQuickSend)
      .setStringValue(Lang.getString(R.string.NggramHoldQuickSendInfo)));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    // Message box size
    final int size = NggramSettings.instance().composerSize();
    items.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.NggramComposerSize));
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_nggramComposerSizeCompact, 0, R.string.NggramComposerSizeCompact, R.id.btn_nggramComposerSize, size == NggramSettings.COMPOSER_COMPACT));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_nggramComposerSizeComfortable, 0, R.string.NggramComposerSizeComfortable, R.id.btn_nggramComposerSize, size == NggramSettings.COMPOSER_COMFORTABLE));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    items.add(new ListItem(ListItem.TYPE_RADIO_OPTION, R.id.btn_nggramComposerSizeLarge, 0, R.string.NggramComposerSizeLarge, R.id.btn_nggramComposerSize, size == NggramSettings.COMPOSER_LARGE));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramComposerSizeInfo));
    return items;
  }

  /** How many buttons are hidden (Settings → NGgram → Messages shows it). */
  public static int hiddenCount () {
    int count = 0;
    for (String key : KEYS) {
      if (NggramSettings.instance().inputButtonHidden(key)) {
        count++;
      }
    }
    return count;
  }

  @Override
  public void onClick (View v) {
    Object tag = v.getTag();
    final int id = v.getId();
    if (id == R.id.btn_nggramComposerSizeCompact || id == R.id.btn_nggramComposerSizeComfortable || id == R.id.btn_nggramComposerSizeLarge) {
      adapter.processToggle(v);
      NggramSettings.instance().setComposerSize(id == R.id.btn_nggramComposerSizeLarge ? NggramSettings.COMPOSER_LARGE : id == R.id.btn_nggramComposerSizeComfortable ? NggramSettings.COMPOSER_COMFORTABLE : NggramSettings.COMPOSER_COMPACT);
      return;
    }
    if (v.getId() == R.id.btn_nggramInputAttachTyping) {
      NggramSettings.instance().setInputAttachWhileTyping(adapter.toggleView(v));
      return;
    }
    if (v.getId() == R.id.btn_nggramQuickResults) {
      NggramSettings.instance().setQuickResults(adapter.toggleView(v));
      return;
    }
    if (v.getId() == R.id.btn_nggramQuickResultsHelp) {
      navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.QUICK_RESULTS));
      return;
    }
    if (v.getId() == R.id.btn_nggramHoldQuickSend) {
      NggramSettings.instance().setHoldQuickSend(adapter.toggleView(v));
      return;
    }
    if (v.getId() == R.id.btn_nggramInputButton && tag instanceof ListItem && ((ListItem) tag).getData() instanceof String) {
      String key = (String) ((ListItem) tag).getData();
      boolean shown = adapter.toggleView(v);
      NggramSettings.instance().setInputButtonHidden(key, !shown);
    }
  }
}
