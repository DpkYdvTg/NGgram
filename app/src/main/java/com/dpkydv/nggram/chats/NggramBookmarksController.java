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

import com.dpkydv.nggram.history.NggramMedia;
import com.dpkydv.nggram.topics.NggramForums;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tgx.td.MessageId;

/** Settings → NGgram → Bookmarks: messages bookmarked on this device. */
public final class NggramBookmarksController extends RecyclerViewController<Void> implements View.OnClickListener, View.OnLongClickListener {
  private SettingsAdapter adapter;
  private final Map<String, String> previews = new HashMap<>();
  private final Map<String, TdApi.Message> messages = new HashMap<>();
  private final java.util.Set<String> loadingPreviews = new java.util.HashSet<>();
  private boolean focusedOnce;

  public NggramBookmarksController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramBookmarks;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.NggramBookmarks);
  }

  private static String keyOf (NggramBookmarks.Bookmark bookmark) {
    return bookmark.chatId + "_" + bookmark.messageId;
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        Object data = item.getData();
        if (data instanceof NggramBookmarks.Bookmark) {
          NggramBookmarks.Bookmark bookmark = (NggramBookmarks.Bookmark) data;
          view.setName(tdlib.chatTitle(bookmark.chatId));
          String preview = previews.get(keyOf(bookmark));
          view.setData(preview != null ? preview : Lang.getString(R.string.LoadingInformation));
        }
      }
    };
    adapter.setOnLongClickListener(this);
    rebuild();
    recyclerView.setAdapter(adapter);
  }

  // Coming back (e.g. after removing a bookmark from a chat) shows the current list.
  @Override
  public void onFocus () {
    super.onFocus();
    if (!focusedOnce) {
      focusedOnce = true;
    } else if (adapter != null) {
      rebuild();
    }
  }

  private void rebuild () {
    List<NggramBookmarks.Bookmark> bookmarks = NggramBookmarks.list(tdlib);
    List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    if (bookmarks.isEmpty() && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: the empty state (an icon on a soft burst, the hint under it)
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, 0, R.drawable.baseline_bookmark_24, R.string.NggramBookmarksEmpty));
    } else if (bookmarks.isEmpty()) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramBookmarksEmpty));
    } else {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      boolean first = true;
      for (NggramBookmarks.Bookmark bookmark : bookmarks) {
        if (!first) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        }
        first = false;
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING, R.id.btn_nggramBookmarkItem, R.drawable.baseline_bookmark_24, "", false).setData(bookmark));
        loadPreview(bookmark);
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramBookmarksInfo));
    }
    adapter.setItems(items, false);
  }

  private void loadPreview (NggramBookmarks.Bookmark bookmark) {
    String key = keyOf(bookmark);
    if (previews.containsKey(key) || !loadingPreviews.add(key)) {
      return;
    }
    tdlib.send(new TdApi.GetMessage(bookmark.chatId, bookmark.messageId), (message, error) -> runOnUiThreadOptional(() -> {
      String preview;
      if (message != null) {
        messages.put(key, message);
        TdApi.FormattedText text = NggramMedia.formattedTextOf(message.content);
        preview = text != null && !text.text.isEmpty() ? text.text.replace('\n', ' ') : Lang.getString(R.string.NggramBookmarkMedia);
      } else {
        preview = Lang.getString(R.string.NggramBookmarkUnavailable);
      }
      previews.put(key, preview);
      loadingPreviews.remove(key);
      // The list may have been rebuilt meanwhile: update the row of this message, whichever object it holds.
      int index = adapter.indexOfView(item -> item.getData() instanceof NggramBookmarks.Bookmark && keyOf((NggramBookmarks.Bookmark) item.getData()).equals(key));
      if (index != -1) {
        adapter.updateValuedSettingByPosition(index);
      }
    }));
  }

  @Override
  public void onClick (View v) {
    Object tag = v.getTag();
    Object data = tag instanceof ListItem ? ((ListItem) tag).getData() : null;
    if (!(data instanceof NggramBookmarks.Bookmark)) {
      return;
    }
    NggramBookmarks.Bookmark bookmark = (NggramBookmarks.Bookmark) data;
    TdApi.Message message = messages.get(keyOf(bookmark));
    if (message != null && message.topicId instanceof TdApi.MessageTopicForum) {
      NggramForums.openTopicLink(this, bookmark.chatId, (TdApi.MessageTopicForum) message.topicId, message, null);
    } else {
      tdlib.ui().openChat(this, bookmark.chatId, new TdlibUi.ChatOpenParameters()
        .highlightMessage(new MessageId(bookmark.chatId, bookmark.messageId))
        .ensureHighlightAvailable());
    }
  }

  @Override
  public boolean onLongClick (View v) {
    Object tag = v.getTag();
    Object data = tag instanceof ListItem ? ((ListItem) tag).getData() : null;
    if (!(data instanceof NggramBookmarks.Bookmark)) {
      return false;
    }
    NggramBookmarks.Bookmark bookmark = (NggramBookmarks.Bookmark) data;
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramShowMenu(v, bookmark);
      return true;
    }
    showOptions(null, new int[] {R.id.btn_delete, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.NggramRemoveBookmark), Lang.getString(R.string.Cancel)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
        if (id == R.id.btn_delete) {
          NggramBookmarks.setBookmarked(tdlib, bookmark.chatId, bookmark.messageId, false);
          rebuild();
        }
        return true;
      });
    return true;
  }

  // NGgram M3E (round 6): a long press opens the M3 menu at the row (Remove bookmark in error), then a snackbar with
  // Undo; the Compose rows read the chat, the message's preview and date here (TgxPagesBatch2).

  private void nggramShowMenu (View anchor, NggramBookmarks.Bookmark bookmark) {
    List<com.dpkydv.nggram.appearance.NggramR5Chat.MenuEntry> entries = new ArrayList<>();
    entries.add(new com.dpkydv.nggram.appearance.NggramR5Chat.MenuEntry(R.id.btn_delete, Lang.getString(R.string.NggramRemoveBookmark), R.drawable.baseline_delete_24, () -> {
      if (isDestroyed()) {
        return;
      }
      NggramBookmarks.setBookmarked(tdlib, bookmark.chatId, bookmark.messageId, false);
      rebuild();
      com.dpkydv.nggram.appearance.NggramSnackbar.showUndo(Lang.getString(R.string.NggramR6B5BookmarkRemoved), () -> {
        // Back where it was in the list, with its own date while the message loads
        NggramBookmarks.setBookmarked(tdlib, bookmark.chatId, bookmark.messageId, bookmark.addedAt);
        if (!isDestroyed()) {
          rebuild();
        }
      });
    }).destructive());
    com.dpkydv.nggram.appearance.NggramR5Chat.showMenu(anchor, getThemeListeners(), entries);
  }

  /** The message's text (or "Media"), or null while it loads. */
  @androidx.annotation.Nullable
  public String nggramPreviewOf (NggramBookmarks.Bookmark bookmark) {
    return previews.get(keyOf(bookmark));
  }

  /** When the message was sent (unix seconds), or when it was bookmarked while the message loads. */
  public long nggramDateOf (NggramBookmarks.Bookmark bookmark) {
    TdApi.Message message = messages.get(keyOf(bookmark));
    return message != null ? message.date : bookmark.addedAt / 1000L;
  }
}
