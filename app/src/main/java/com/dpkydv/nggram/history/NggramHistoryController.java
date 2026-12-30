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
package com.dpkydv.nggram.history;

import android.content.Context;
import android.view.View;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.StringUtils;

/**
 * Deleted and edited messages saved by {@link NggramHistory}: a list of chats, then the messages of one chat.
 */
public final class NggramHistoryController extends RecyclerViewController<NggramHistoryController.Args> implements View.OnClickListener {
  public static final class Args {
    /** 0 lists chats; otherwise the messages of this chat. */
    public final long chatId;

    public Args (long chatId) {
      this.chatId = chatId;
    }
  }

  private SettingsAdapter adapter;

  public NggramHistoryController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private long chatId () {
    Args args = getArguments();
    return args != null ? args.chatId : 0;
  }

  @Override
  public int getId () {
    return R.id.controller_nggramHistory;
  }

  @Override
  public CharSequence getName () {
    long chatId = chatId();
    return chatId != 0 ? tdlib.chatTitle(chatId) : Lang.getString(R.string.NggramHistoryView);
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return true;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        Object data = item.getData();
        if (data instanceof NggramHistory.ChatEntry) {
          view.setData(Lang.getString(R.string.NggramHistoryCount, ((NggramHistory.ChatEntry) data).count));
        } else if (data instanceof NggramHistory.Entry) {
          view.setData(previewOf((NggramHistory.Entry) data));
        }
      }
    };
    recyclerView.setAdapter(adapter);
    load();
  }

  private void load () {
    long chatId = chatId();
    if (chatId == 0) {
      NggramHistory.instance().getChats(tdlib.id(), chats -> {
        if (isDestroyed()) {
          return;
        }
        List<ListItem> items = new ArrayList<>();
        if (chats.isEmpty()) {
          items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.NggramHistoryEmpty));
        } else {
          items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          boolean first = true;
          for (NggramHistory.ChatEntry chat : chats) {
            if (!first) {
              items.add(new ListItem(ListItem.TYPE_SEPARATOR));
            }
            first = false;
            items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramHistoryChat, 0, tdlib.chatTitle(chat.chatId), false).setData(chat));
          }
          items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
          items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramHistoryInfo));
        }
        adapter.setItems(items, false);
        executeScheduledAnimation();
      });
    } else {
      NggramHistory.instance().getMessages(tdlib.id(), chatId, messages -> {
        if (isDestroyed()) {
          return;
        }
        List<ListItem> items = new ArrayList<>();
        if (messages.isEmpty()) {
          items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.NggramHistoryEmpty));
        } else {
          items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          boolean first = true;
          for (NggramHistory.Entry entry : messages) {
            if (!first) {
              items.add(new ListItem(ListItem.TYPE_SEPARATOR));
            }
            first = false;
            items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_nggramHistoryMessage, 0, titleOf(entry), false).setData(entry));
          }
          items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
          items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
          items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramHistoryClear, R.drawable.baseline_delete_24, R.string.NggramHistoryClear).setTextColorId(org.thunderdog.challegram.theme.ColorId.textNegative));
          items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
        }
        adapter.setItems(items, false);
        executeScheduledAnimation();
      });
    }
  }

  // Formatting

  private String senderName (long senderId) {
    if (senderId > 0) {
      return tdlib.senderName(new org.drinkless.tdlib.TdApi.MessageSenderUser(senderId));
    } else if (senderId < 0) {
      return tdlib.senderName(new org.drinkless.tdlib.TdApi.MessageSenderChat(senderId));
    }
    return "";
  }

  /** "Sender · Deleted 12:30" or "Sender · Edited 2×". */
  private CharSequence titleOf (NggramHistory.Entry entry) {
    String sender = senderName(entry.senderId);
    String state;
    if (entry.deletedDate != 0) {
      state = Lang.getString(R.string.NggramHistoryDeletedAt, Lang.timeOrDateShort(entry.deletedDate, TimeUnit.SECONDS));
    } else {
      state = Lang.getString(R.string.NggramHistoryEditedTimes, entry.edits.size());
    }
    return StringUtils.isEmpty(sender) ? state : sender + " · " + state;
  }

  private static String kindLabel (String kind) {
    switch (kind) {
      case NggramHistory.Kind.PHOTO: return Lang.getString(R.string.NggramKindPhoto);
      case NggramHistory.Kind.VIDEO: return Lang.getString(R.string.NggramKindVideo);
      case NggramHistory.Kind.GIF: return Lang.getString(R.string.NggramKindGif);
      case NggramHistory.Kind.FILE: return Lang.getString(R.string.NggramKindFile);
      case NggramHistory.Kind.MUSIC: return Lang.getString(R.string.NggramKindMusic);
      case NggramHistory.Kind.VOICE: return Lang.getString(R.string.NggramKindVoice);
      case NggramHistory.Kind.ROUND: return Lang.getString(R.string.NggramKindRound);
      case NggramHistory.Kind.STICKER: return Lang.getString(R.string.NggramKindSticker);
      default: return null;
    }
  }

  private static String previewOf (NggramHistory.Entry entry) {
    String label = kindLabel(entry.kind);
    String text = entry.text.replace('\n', ' ');
    if (label == null) {
      return text;
    }
    return StringUtils.isEmpty(text) ? label : label + ": " + text;
  }

  private static String fullTextOf (NggramHistory.Entry entry) {
    StringBuilder b = new StringBuilder();
    String label = kindLabel(entry.kind);
    if (label != null) {
      b.append('[').append(label).append("] ");
    }
    b.append(entry.text);
    if (!entry.edits.isEmpty()) {
      b.append("\n\n").append(Lang.getString(R.string.NggramHistoryPreviousVersions));
      for (int i = entry.edits.size() - 1; i >= 0; i--) {
        NggramHistory.Edit edit = entry.edits.get(i);
        b.append("\n\n").append(Lang.timeOrDateShort(edit.editDate, TimeUnit.SECONDS)).append(": ").append(edit.oldText);
      }
    }
    return b.toString();
  }

  // Clicks

  @Override
  public void onClick (View v) {
    int id = v.getId();
    Object tag = v.getTag();
    @Nullable Object data = tag instanceof ListItem ? ((ListItem) tag).getData() : null;
    if (id == R.id.btn_nggramHistoryChat && data instanceof NggramHistory.ChatEntry) {
      NggramHistoryController c = new NggramHistoryController(context, tdlib);
      c.setArguments(new Args(((NggramHistory.ChatEntry) data).chatId));
      navigateTo(c);
    } else if (id == R.id.btn_nggramHistoryMessage && data instanceof NggramHistory.Entry && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramShowEntry((NggramHistory.Entry) data);
    } else if (id == R.id.btn_nggramHistoryClear && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramConfirmClear();
    } else if (id == R.id.btn_nggramHistoryMessage && data instanceof NggramHistory.Entry) {
      NggramHistory.Entry entry = (NggramHistory.Entry) data;
      String fullText = fullTextOf(entry);
      if (entry.hasSavedMedia()) {
        showOptions(fullText, new int[] {R.id.btn_nggramHistoryOpenMedia, R.id.btn_copyText, R.id.btn_cancel},
          new String[] {Lang.getString(R.string.NggramHistoryOpenMedia), Lang.getString(R.string.Copy), Lang.getString(R.string.Cancel)},
          new int[] {OptionColor.NORMAL, OptionColor.NORMAL, OptionColor.NORMAL},
          new int[] {R.drawable.baseline_visibility_24, R.drawable.baseline_content_copy_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
            if (optionId == R.id.btn_nggramHistoryOpenMedia) {
              UI.openFile(this, StringUtils.isEmpty(entry.fileName) ? null : entry.fileName, new java.io.File(entry.mediaPath), entry.mimeType, 0);
            } else if (optionId == R.id.btn_copyText) {
              UI.copyText(entry.text, R.string.CopiedText);
            }
            return true;
          });
        return;
      }
      showOptions(fullText, new int[] {R.id.btn_copyText, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Copy), Lang.getString(R.string.Cancel)},
        new int[] {OptionColor.NORMAL, OptionColor.NORMAL}, new int[] {R.drawable.baseline_content_copy_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
          if (optionId == R.id.btn_copyText) {
            UI.copyText(entry.text, R.string.CopiedText);
          }
          return true;
        });
    } else if (id == R.id.btn_nggramHistoryClear) {
      long chatId = chatId();
      showOptions(Lang.getString(R.string.NggramHistoryClearConfirm), new int[] {R.id.btn_nggramHistoryClear, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.NggramHistoryClear), Lang.getString(R.string.Cancel)},
        new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
          if (optionId == R.id.btn_nggramHistoryClear) {
            NggramHistory.instance().clear(tdlib.id(), chatId, () -> {
              if (!isDestroyed()) {
                navigateBack();
              }
            });
          }
          return true;
        });
    }
  }

  // NGgram M3E (round 6): a message opens an M3 sheet with its text and every earlier version, each copyable (tonal
  // Copy, filled Open media); Clear asks in an M3 dialog with a destructive confirm, then confirms in a snackbar. The
  // Compose rows read the sender, the preview and the state here (TgxPagesBatch2).

  /** The headline of a message's row: its sender, or what happened to it when the sender is unknown. */
  public String nggramHeadlineOf (NggramHistory.Entry entry) {
    String sender = senderName(entry.senderId);
    if (!StringUtils.isEmpty(sender)) {
      return sender;
    }
    return entry.deletedDate != 0 ? Lang.getString(R.string.NggramR6B5HistoryDeleted) : Lang.getString(R.string.NggramR6B5HistoryEdited, entry.edits.size());
  }

  /** A message's text on one line, after its kind (Photo: text). */
  public static String nggramPreviewOf (NggramHistory.Entry entry) {
    return previewOf(entry);
  }

  private void nggramShowEntry (NggramHistory.Entry entry) {
    final String label = kindLabel(entry.kind);
    final String current = label != null ? (StringUtils.isEmpty(entry.text) ? label : label + ": " + entry.text) : entry.text;
    List<com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row> rows = new ArrayList<>();
    // The message as it is now (or was when it was deleted): its time, a "Deleted" or "Current" badge
    final int when = entry.deletedDate != 0 ? entry.deletedDate : entry.date;
    com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row currentRow = new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row(
      StringUtils.isEmpty(current) ? Lang.getString(R.string.NggramR6B5HistoryNoText) : current, when != 0 ? Lang.timeOrDateShort(when, TimeUnit.SECONDS) : null
    ).supportingFirst().maxLines(0).copy(StringUtils.isEmpty(entry.text) ? null : entry.text);
    if (entry.deletedDate != 0) {
      currentRow.badge(Lang.getString(R.string.NggramR6B5HistoryDeleted), com.dpkydv.nggram.appearance.NggramExpressive.ERROR_CONTAINER, com.dpkydv.nggram.appearance.NggramExpressive.ON_ERROR_CONTAINER);
    } else {
      currentRow.badge(Lang.getString(R.string.NggramR6B5HistoryCurrent));
    }
    rows.add(currentRow);
    // Earlier versions, newest first
    for (int i = entry.edits.size() - 1; i >= 0; i--) {
      NggramHistory.Edit edit = entry.edits.get(i);
      String old = StringUtils.isEmpty(edit.oldText) ? Lang.getString(R.string.NggramR6B5HistoryNoText) : edit.oldText;
      rows.add(new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row(old, Lang.timeOrDateShort(edit.editDate, TimeUnit.SECONDS))
        .supportingFirst().maxLines(0).copy(StringUtils.isEmpty(edit.oldText) ? null : edit.oldText));
    }
    List<com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Action> actions = new ArrayList<>();
    if (!StringUtils.isEmpty(entry.text)) {
      actions.add(new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Action(Lang.getString(R.string.Copy), com.dpkydv.nggram.appearance.NggramR5SheetsInfo.ACTION_TONAL,
        () -> com.dpkydv.nggram.appearance.NggramR5SheetsInfo.copy(entry.text)).keepOpen());
    }
    if (entry.hasSavedMedia()) {
      actions.add(new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Action(Lang.getString(R.string.NggramHistoryOpenMedia), com.dpkydv.nggram.appearance.NggramR5SheetsInfo.ACTION_FILLED,
        () -> UI.openFile(this, StringUtils.isEmpty(entry.fileName) ? null : entry.fileName, new java.io.File(entry.mediaPath), entry.mimeType, 0)));
    }
    com.dpkydv.nggram.appearance.NggramR5SheetsInfo.show(this, nggramHeadlineOf(entry), rows,
      actions.toArray(new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Action[0]));
  }

  private void nggramConfirmClear () {
    final long chatId = chatId();
    android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(context(), org.thunderdog.challegram.theme.Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.NggramR6B5HistoryClearTitle));
    b.setMessage(Lang.getString(R.string.NggramHistoryClearConfirm));
    b.setPositiveButton(Lang.getString(R.string.NggramR6B5Clear), (dialog, which) ->
      NggramHistory.instance().clear(tdlib.id(), chatId, () -> {
        com.dpkydv.nggram.appearance.NggramSnackbar.show(Lang.getString(R.string.NggramR6B5HistoryCleared), android.widget.Toast.LENGTH_SHORT);
        if (!isDestroyed()) {
          navigateBack();
        }
      }));
    b.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
    com.dpkydv.nggram.appearance.NggramR5Sheets.markPositiveDestructive(showAlert(b));
  }
}
