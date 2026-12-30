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
package com.dpkydv.nggram.topics;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramR5Chat;
import com.dpkydv.nggram.appearance.NggramR6B5Pages;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.DoubleTextWrapper;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tgx.td.Td;

/**
 * The people who wrote to a channel you run, a row each with their last message ({@link NggramChannelInbox}). A tap opens
 * that person's messages, a long press has what can be done with them. Drawn in Compose with Expressive design
 * (TgxPagesLater), as Telegram X rows otherwise.
 */
public final class NggramChannelInboxController extends RecyclerViewController<NggramChannelInboxController.Arguments> implements
  View.OnClickListener, View.OnLongClickListener, NggramChannelInbox.Listener, MoreDelegate {

  public static final class Arguments {
    public final TdApi.Chat chat;

    public Arguments (TdApi.Chat chat) {
      this.chat = chat;
    }
  }

  private static final long REFRESH_DELAY_MS = 100L;
  private static final int PAGE = 50, FIRST_ROWS = 30, FIRST_PAGES = 5;

  private SettingsAdapter adapter;
  private boolean refreshPosted, loading, loadedAll, failed;
  private int pages;
  private final Map<Long, DoubleTextWrapper> rows = new HashMap<>();

  public NggramChannelInboxController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramInbox;
  }

  @Override
  public long getChatId () {
    return getArgumentsStrict().chat.id;
  }

  @Override
  public CharSequence getName () {
    return tdlib.chatTitle(getArgumentsStrict().chat);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this);
    adapter.setOnLongClickListener(this);
    NggramChannelInbox.addListener(this);
    loadMore();
    refresh();
    recyclerView.setAdapter(adapter);
  }

  @Override
  public void destroy () {
    super.destroy();
    NggramChannelInbox.removeListener(this);
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (failed) {
      loadMore();
    }
  }

  // The list

  /** The first screen by itself, the rest with "Show more". */
  private void loadMore () {
    if (loading || loadedAll) {
      return;
    }
    loading = true;
    failed = false;
    tdlib.send(new TdApi.LoadDirectMessagesChatTopics(getChatId(), PAGE), (ok, error) -> UI.post(() -> {
      loading = false;
      if (isDestroyed()) {
        return;
      }
      pages++;
      if (error != null) {
        loadedAll = error.code == 404;
        if (loadedAll) {
          NggramChannelInbox.onAllLoaded(tdlib, getChatId());
        }
        failed = !loadedAll;
        if (failed) {
          UI.showError(error);
        }
      } else if (pages < FIRST_PAGES && NggramChannelInbox.topics(tdlib, getChatId()).size() < FIRST_ROWS) {
        loadMore();
      }
      postRefresh();
    }));
  }

  @Override
  public void onChannelTopicChanged (Tdlib tdlib, TdApi.DirectMessagesChatTopic topic) {
    if (tdlib == this.tdlib && topic.chatId == getChatId()) {
      postRefresh();
    }
  }

  private void postRefresh () {
    if (refreshPosted || isDestroyed()) {
      return;
    }
    refreshPosted = true;
    UI.post(() -> {
      refreshPosted = false;
      refresh();
    }, REFRESH_DELAY_MS);
  }

  private void refresh () {
    if (isDestroyed() || adapter == null) {
      return;
    }
    final List<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL));
    final List<TdApi.DirectMessagesChatTopic> topics = NggramChannelInbox.topics(tdlib, getChatId());
    if (!topics.isEmpty()) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      boolean first = true;
      for (TdApi.DirectMessagesChatTopic topic : topics) {
        if (!first) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        }
        first = false;
        items.add(new ListItem(ListItem.TYPE_CHAT_SMALL, R.id.btn_nggramInboxItem).setData(rowOf(topic)).setLongId(topic.id));
      }
      if (!loadedAll) {
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramInboxMore, R.drawable.baseline_keyboard_arrow_down_24, loading ? R.string.NggramInboxLoading : R.string.NggramInboxMore));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    } else if (loading) {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramInboxLoading));
    } else if (failed) {
      items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramInboxMore, R.drawable.baseline_keyboard_arrow_down_24, R.string.NggramInboxRetry));
    } else if (NggramExpressive.isEnabled()) {
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, 0, R.drawable.baseline_forum_24, R.string.NggramInboxEmpty));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION_CENTERED, 0, 0, R.string.NggramInboxEmptyHint));
    } else {
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getString(R.string.NggramInboxEmpty) + "\n" + Lang.getString(R.string.NggramInboxEmptyHint)));
    }
    adapter.setItems(items, false);
  }

  private DoubleTextWrapper rowOf (TdApi.DirectMessagesChatTopic topic) {
    DoubleTextWrapper row = rows.get(topic.id);
    if (row == null) {
      final TdApi.Chat chat = topic.senderId instanceof TdApi.MessageSenderChat ? tdlib.chat(((TdApi.MessageSenderChat) topic.senderId).chatId) : null;
      if (topic.senderId instanceof TdApi.MessageSenderUser) {
        row = new DoubleTextWrapper(tdlib, ((TdApi.MessageSenderUser) topic.senderId).userId, false);
      } else if (chat != null) {
        row = new DoubleTextWrapper(tdlib, chat, false, false);
      } else {
        row = new DoubleTextWrapper(tdlib, tdlib.senderName(topic.senderId), " ", tdlib.chatPlaceholderMetadata(((TdApi.MessageSenderChat) topic.senderId).chatId, false));
      }
      row.setIgnoreOnline(true);
      rows.put(topic.id, row);
    }
    final String time = nggramTimeOf(topic);
    row.setForcedSubtitle((topic.unreadCount > 0 ? Lang.getString(R.string.NggramInboxNew, nggramUnreadOf(topic)) + " · " : topic.isMarkedAsUnread ? "• " : "") + (time.isEmpty() ? "" : time + " · ") + nggramTextOf(topic));
    return row;
  }

  // Row texts (classic and Compose)

  @Nullable
  public TdApi.DirectMessagesChatTopic nggramTopicOf (ListItem item) {
    return NggramChannelInbox.find(tdlib, getChatId(), item.getLongId());
  }

  public String nggramTitleOf (TdApi.DirectMessagesChatTopic topic) {
    return tdlib.senderName(topic.senderId);
  }

  /** The draft, else the last message ("You: " before the channel's own). */
  public String nggramTextOf (TdApi.DirectMessagesChatTopic topic) {
    String text = "";
    if (topic.draftMessage != null && !Td.isEmpty(topic.draftMessage)) {
      final TdApi.DraftMessageContent content = topic.draftMessage.content;
      text = Lang.getString(R.string.Draft) + (content instanceof TdApi.DraftMessageContentText ? ": " + ((TdApi.DraftMessageContentText) content).text.text : "");
    } else if (topic.lastMessage != null) {
      try {
        text = ContentPreview.getChatListPreview(tdlib, topic.chatId, topic.lastMessage, true).buildText(false);
      } catch (Throwable ignored) { }
      if (topic.lastMessage.isOutgoing) {
        text = Lang.getString(R.string.FromYou) + ": " + text;
      }
    }
    return text.trim().replace('\n', ' ');
  }

  public String nggramTimeOf (TdApi.DirectMessagesChatTopic topic) {
    return topic.lastMessage != null ? NggramR6B5Pages.shortDate(topic.lastMessage.date) : "";
  }

  /** The number of unread messages, "•" when it is only marked as unread, or empty. */
  public String nggramUnreadOf (TdApi.DirectMessagesChatTopic topic) {
    return topic.unreadCount > 0 ? Strings.buildCounter(topic.unreadCount) : topic.isMarkedAsUnread ? "•" : "";
  }

  // Taps

  @Nullable
  private TdApi.DirectMessagesChatTopic topicOf (View v) {
    final Object tag = v.getTag();
    return tag instanceof ListItem && ((ListItem) tag).getId() == R.id.btn_nggramInboxItem ? nggramTopicOf((ListItem) tag) : null;
  }

  @Override
  public void onClick (View v) {
    if (v.getId() == R.id.btn_nggramInboxMore) {
      loadMore();
      refresh();
      return;
    }
    final TdApi.DirectMessagesChatTopic topic = topicOf(v);
    if (topic != null) {
      NggramChannelInbox.openTopic(this, getArgumentsStrict().chat, topic);
    }
  }

  @Override
  public boolean onLongClick (View v) {
    final TdApi.DirectMessagesChatTopic topic = topicOf(v);
    if (topic == null) {
      return false;
    }
    final List<NggramR5Chat.MenuEntry> entries = new ArrayList<>();
    final List<Integer> ids = new ArrayList<>(), colors = new ArrayList<>(), icons = new ArrayList<>();
    final List<String> titles = new ArrayList<>();
    final Map<Integer, Runnable> actions = new HashMap<>();
    final Adder add = (id, title, icon, destructive, run) -> {
      final NggramR5Chat.MenuEntry entry = new NggramR5Chat.MenuEntry(id, Lang.getString(title), icon, () -> {
        if (!isDestroyed()) {
          run.run();
        }
      });
      entries.add(destructive ? entry.destructive() : entry);
      ids.add(id);
      titles.add(Lang.getString(title));
      colors.add(destructive ? OptionColor.RED : OptionColor.NORMAL);
      icons.add(icon);
      actions.put(id, run);
    };
    add.add(R.id.btn_nggramInboxProfile, R.string.OpenProfile, R.drawable.baseline_person_24, false, () -> tdlib.ui().openSenderProfile(this, topic.senderId, null));
    final boolean unread = topic.unreadCount > 0 || topic.isMarkedAsUnread;
    add.add(R.id.btn_nggramInboxRead, unread ? R.string.MarkAsRead : R.string.MarkAsUnread, unread ? R.drawable.baseline_done_all_24 : R.drawable.baseline_mark_chat_unread_24, false, () -> setRead(topic, unread));
    final TdApi.Supergroup supergroup = tdlib.chatToSupergroup(topic.chatId);
    if (topic.canSendUnpaidMessages || (supergroup != null && supergroup.paidMessageStarCount > 0)) {
      add.add(R.id.btn_nggramInboxFree, topic.canSendUnpaidMessages ? R.string.NggramInboxCharge : R.string.NggramInboxFree, R.drawable.baseline_star_24, false,
        () -> tdlib.send(new TdApi.ToggleDirectMessagesChatTopicCanSendUnpaidMessages(topic.chatId, topic.id, !topic.canSendUnpaidMessages, false), tdlib.typedOkHandler()));
    }
    add.add(R.id.btn_nggramInboxDelete, R.string.NggramInboxDelete, R.drawable.baseline_delete_24, true, () -> NggramChannelInbox.confirmDelete(this, topic, null));
    if (NggramExpressive.isEnabled()) {
      NggramR5Chat.showMenu(v, getThemeListeners(), entries);
      return true;
    }
    ids.add(R.id.btn_cancel);
    titles.add(Lang.getString(R.string.Cancel));
    colors.add(OptionColor.NORMAL);
    icons.add(R.drawable.baseline_cancel_24);
    showOptions(nggramTitleOf(topic), toArray(ids), titles.toArray(new String[0]), toArray(colors), toArray(icons), (itemView, id) -> {
      final Runnable run = actions.get(id);
      if (run != null) {
        run.run();
      }
      return true;
    });
    return true;
  }

  private interface Adder {
    void add (int id, int title, int icon, boolean destructive, Runnable run);
  }

  private static int[] toArray (List<Integer> list) {
    final int[] array = new int[list.size()];
    for (int i = 0; i < array.length; i++) {
      array[i] = list.get(i);
    }
    return array;
  }

  private void setRead (TdApi.DirectMessagesChatTopic topic, boolean read) {
    if (read && topic.unreadCount > 0 && topic.lastMessage != null) {
      tdlib.send(new TdApi.ViewMessages(topic.chatId, new long[] {topic.lastMessage.id}, new TdApi.MessageSourceDirectMessagesChatTopicHistory(), true), tdlib.typedOkHandler());
    }
    if (!read || topic.isMarkedAsUnread) {
      tdlib.send(new TdApi.SetDirectMessagesChatTopicIsMarkedAsUnread(topic.chatId, topic.id, !read), tdlib.typedOkHandler());
    }
  }

  // Header menu

  @Override
  protected int getMenuId () {
    return isInForceTouchMode() ? 0 : R.id.menu_nggramInbox;
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_nggramInbox) {
      header.addMoreButton(menu, this);
    } else {
      super.fillMenuItems(id, header, menu);
    }
  }

  @Override
  protected void openMoreMenu () {
    showMore(new int[] {R.id.btn_nggramInboxMerged}, new String[] {Lang.getString(R.string.NggramInboxMerged)}, 0);
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_nggramInboxMerged) {
      if (context().isNavigationBusy()) {
        return; // the tap would be dropped after the choice was saved
      }
      NggramChannelInbox.setMerged(tdlib, getChatId(), true);
      tdlib.ui().openChat(this, getArgumentsStrict().chat, new TdlibUi.ChatOpenParameters());
    }
  }
}
