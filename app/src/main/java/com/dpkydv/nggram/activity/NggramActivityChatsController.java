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
package com.dpkydv.nggram.activity;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;

import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramR5Chat;
import com.dpkydv.nggram.appearance.NggramR5People;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.data.DoubleTextWrapper;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.ui.SettingHolder;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.CheckBoxView;
import org.thunderdog.challegram.widget.SmallChatView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The chats the Activity page shows: All chats, then every chat with activity (its avatar, its name, how many items
 * and how many new), each with a checkbox, the most recently active first. A tap chooses or unchooses a chat, and the
 * page follows at once (on the left with two panes); All chats chooses none. Holding a chat offers Only this chat and
 * hiding its activity for good (Hidden chats, with Undo). Telegram X's selectable chat rows (the folder and member
 * pickers' TYPE_CHAT_SMALL_SELECTABLE), which are Material 3 list tiles with Expressive design.
 */
public final class NggramActivityChatsController extends RecyclerViewController<Void> implements View.OnClickListener,
  View.OnLongClickListener, NggramActivityChatFilter.Listener, NggramActivityStore.ChangeListener {

  private SettingsAdapter adapter;
  @NonNull private List<NggramActivityStore.ChatCount> counts = Collections.emptyList();
  private boolean loaded, loading, reloadQueued;
  private final Set<Long> requested = new HashSet<>();
  private final NggramActivityUndoBar classicUndo = new NggramActivityUndoBar(this);

  public NggramActivityChatsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramActivityChats;
  }

  @Override
  public CharSequence getName () {
    return Lang.getString(R.string.NggramActivityChatsTitle);
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    adapter = new SettingsAdapter(this) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent, int customViewType) {
        if (customViewType == NggramR5People.STATE_ROW || customViewType == NggramR5People.LOADING_ROW) {
          return new SettingHolder(NggramR5People.newStateView(parent.getContext()));
        }
        return super.initCustom(parent, customViewType);
      }

      @Override
      protected void modifyCustom (SettingHolder holder, int position, ListItem item, int customViewType, View view, boolean isUpdate) {
        if (customViewType == NggramR5People.STATE_ROW) {
          NggramR5People.bindState(view, true, R.drawable.baseline_forum_24, Lang.getString(R.string.NggramActivityChatsEmpty), null);
        } else if (customViewType == NggramR5People.LOADING_ROW) {
          NggramR5People.bindState(view, true, 0, null, null);
        } else {
          super.modifyCustom(holder, position, item, customViewType, view, isUpdate);
        }
      }

      @Override
      protected void modifyChatView (ListItem item, SmallChatView chatView, @Nullable CheckBoxView checkBox, boolean isUpdate) {
        if (checkBox != null) {
          checkBox.setChecked(isChecked(item), isUpdate);
        }
      }

      @Override
      public void onBindViewHolder (@NonNull SettingHolder holder, int position, @NonNull List<Object> payloads) {
        final CheckBoxView checkBox = holder.getItemViewType() == ListItem.TYPE_CHAT_SMALL_SELECTABLE ? checkBoxOf(holder.itemView) : null;
        // On screen, a checkbox bound again in place moves to its new state (bound anew, it just shows it)
        final boolean animate = checkBox != null && !payloads.isEmpty() && holder.itemView.getWindowToken() != null;
        if (checkBox != null && !payloads.isEmpty() && onlyCheckChanged(payloads) && position >= 0 && position < getItems().size()) {
          // Only the choice changed: the row stays as it is, its checkbox follows
          final ListItem item = getItems().get(position);
          holder.itemView.setId(item.getId());
          holder.itemView.setTag(item);
          checkBox.setChecked(isChecked(item), animate);
          return;
        }
        final boolean wasChecked = checkBox != null && checkBox.isChecked();
        super.onBindViewHolder(holder, position, payloads);
        if (animate && checkBox.isChecked() != wasChecked) {
          final boolean checked = checkBox.isChecked();
          checkBox.setChecked(wasChecked, false);
          checkBox.setChecked(checked, true);
        }
      }
    };
    build();
    recyclerView.setAdapter(adapter);
    NggramActivityChatFilter.addListener(this);
    NggramActivityStore.instance().addListener(this);
    load();
  }

  /**
   * The store changed (a chat hidden or rows cleared or read on the page, on the left with two panes, or new
   * activity): counted again. Only the rows that changed are bound again.
   */
  @Override
  public void onActivityChanged (int accountId) {
    if (accountId == tdlib.id() && !isDestroyed() && adapter != null) {
      load();
    }
  }

  // Loading

  /** Hidden chats when the chats were counted: back from Hidden chats with one shown again, they are counted again. */
  private int hiddenAtLoad = -1;

  @Override
  public void onFocus () {
    super.onFocus();
    if (loaded && NggramActivityStore.instance().summary(tdlib.id()).hiddenCount() != hiddenAtLoad) {
      load();
    }
  }

  /** Counts the chats hidden (or shown again) here, each after the store has it posted. */
  private int changeEpoch;

  private void load () {
    if (loading) {
      reloadQueued = true;
      return;
    }
    loading = true;
    final int epoch = changeEpoch;
    final NggramActivityStore.Summary summary = NggramActivityStore.instance().summary(tdlib.id());
    hiddenAtLoad = summary.hiddenCount();
    final long[][] muted = NggramActivityRows.mutedChats(tdlib, summary.knownChats());
    NggramActivityStore.instance().chatCounts(tdlib.id(), NggramActivity.reactions(), NggramActivity.discussion(),
      muted != null ? muted[0] : null, muted != null ? muted[1] : null, result -> {
      if (isDestroyed()) {
        return;
      }
      loading = false;
      // Counted before a chat was hidden here, they would list it again (and keep it): counted again instead, the
      // store applies every change posted before a count first
      final boolean stale = epoch != changeEpoch;
      if (!stale) {
        loaded = true;
        counts = result;
        build();
      }
      if (reloadQueued || stale) {
        reloadQueued = false;
        load();
      }
    });
  }

  /** The chats listed: the ones with activity, then chosen ones without any now (so they can still be unchosen). */
  @NonNull
  private List<NggramActivityStore.ChatCount> listed () {
    final long[] chosen = NggramActivityChatFilter.get(tdlib.id());
    if (chosen.length == 0) {
      return counts;
    }
    final Set<Long> seen = new HashSet<>();
    for (NggramActivityStore.ChatCount count : counts) {
      seen.add(count.chatId);
    }
    List<NggramActivityStore.ChatCount> list = null;
    for (long chatId : chosen) {
      if (!seen.contains(chatId)) {
        if (list == null) {
          list = new ArrayList<>(counts);
        }
        list.add(new NggramActivityStore.ChatCount(chatId, 0, 0, 0, null));
      }
    }
    return list != null ? list : counts;
  }

  /** The list's items with, for each, who it is across updates (its key), what it shows and whether it is checked. */
  private static final class Cells {
    final List<ListItem> items = new ArrayList<>();
    final List<String> keys = new ArrayList<>(), signatures = new ArrayList<>();
    final List<Boolean> checks = new ArrayList<>();

    void add (@NonNull ListItem item, @NonNull String key, @NonNull String signature, boolean checked) {
      items.add(item);
      keys.add(key);
      signatures.add(signature);
      checks.add(checked);
    }

    void add (@NonNull ListItem item, @NonNull String key) {
      add(item, key, "", false);
    }
  }

  /** The keys, signatures and checks of what the adapter holds now, in its order (empty before the first build). */
  private final List<String> cellKeys = new ArrayList<>(), cellSignatures = new ArrayList<>();
  private final List<Boolean> cellChecks = new ArrayList<>();
  /** A changed row is bound again in its own holder (no cross-fade with a new one); a choice alone moves its checkbox. */
  private static final Object PAYLOAD_REBIND = new Object(), PAYLOAD_CHECK = new Object();

  /** A selectable chat row's checkbox (Telegram X's wrap: the chat, then the checkbox). */
  @Nullable
  private static CheckBoxView checkBoxOf (@NonNull View rowView) {
    if (rowView instanceof ViewGroup && ((ViewGroup) rowView).getChildCount() > 1) {
      final View child = ((ViewGroup) rowView).getChildAt(1);
      return child instanceof CheckBoxView ? (CheckBoxView) child : null;
    }
    return null;
  }

  private static boolean onlyCheckChanged (@NonNull List<Object> payloads) {
    for (Object payload : payloads) {
      if (payload != PAYLOAD_CHECK) {
        return false;
      }
    }
    return true;
  }

  /**
   * The list as it is now. Only what changed is told to the list (DiffUtil, keyed by chat): a chat found later or a
   * count is bound again in place, a hidden chat's row leaves on its own, a choice moves the checkboxes; the rest stays.
   */
  private void build () {
    if (adapter == null || isDestroyed()) {
      return;
    }
    if (buildPosted) {
      buildPosted = false;
      UI.cancel(buildLater);
    }
    final boolean expressive = NggramExpressive.isEnabled();
    final Cells cells = new Cells();
    final List<NggramActivityStore.ChatCount> chats = loaded ? listed() : Collections.emptyList();
    if (!loaded) {
      cells.add(expressive ? new ListItem(ListItem.TYPE_CUSTOM - NggramR5People.LOADING_ROW) : new ListItem(ListItem.TYPE_PROGRESS), "loading");
    } else if (chats.isEmpty()) {
      if (expressive) {
        cells.add(new ListItem(ListItem.TYPE_CUSTOM - NggramR5People.STATE_ROW), "empty");
      } else {
        cells.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.NggramActivityChatsEmpty), "empty");
      }
    } else {
      final long[] chosen = NggramActivityChatFilter.get(tdlib.id());
      cells.add(new ListItem(ListItem.TYPE_EMPTY_OFFSET_SMALL), "offset");
      cells.add(new ListItem(ListItem.TYPE_SHADOW_TOP), "all:top");
      final String allSubtitle = Lang.plural(R.string.xChats, chats.size());
      final DoubleTextWrapper all = new DoubleTextWrapper(tdlib, Lang.getString(R.string.NggramActivityAllChats), allSubtitle,
        new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.SAVED_MESSAGES), R.drawable.baseline_forum_24));
      cells.add(new ListItem(ListItem.TYPE_CHAT_SMALL_SELECTABLE, R.id.btn_nggramActivityChatsAll).setData(all), "all", allSubtitle, chosen.length == 0);
      cells.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM), "all:bottom");
      cells.add(new ListItem(ListItem.TYPE_HEADER, 0, 0, R.string.NggramActivityChatsHeader), "header");
      cells.add(new ListItem(ListItem.TYPE_SHADOW_TOP), "chats:top");
      boolean first = true;
      for (NggramActivityStore.ChatCount count : chats) {
        if (!first) {
          cells.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL), "separator:" + count.chatId);
        }
        first = false;
        addChat(cells, count, NggramActivityChatFilter.contains(chosen, count.chatId));
      }
      cells.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM), "chats:bottom");
      cells.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.NggramActivityChatsHint), "hint");
      cells.add(new ListItem(ListItem.TYPE_SHADOW_TOP), "hidden:top");
      cells.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_nggramActivityChatsHidden, R.drawable.baseline_eye_off_24, R.string.NggramActivityHiddenChats), "hidden");
      cells.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM), "hidden:bottom");
    }
    applyCells(cells);
  }

  /** Gives the adapter the new items: all of them the first time, only the differences after that. */
  private void applyCells (@NonNull Cells cells) {
    final CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView != null && recyclerView.isComputingLayout()) {
      scheduleBuild(); // not during a layout pass
      return;
    }
    final List<ListItem> current = adapter.getItems();
    if (cellKeys.isEmpty() || current.size() != cellKeys.size() || recyclerView == null) {
      adapter.setItems(cells.items, false);
    } else {
      final List<String> oldKeys = new ArrayList<>(cellKeys), oldSignatures = new ArrayList<>(cellSignatures);
      final List<Boolean> oldChecks = new ArrayList<>(cellChecks);
      final List<ListItem> oldItems = new ArrayList<>(current);
      final DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
        @Override
        public int getOldListSize () {
          return oldKeys.size();
        }

        @Override
        public int getNewListSize () {
          return cells.keys.size();
        }

        @Override
        public boolean areItemsTheSame (int oldItemPosition, int newItemPosition) {
          return oldKeys.get(oldItemPosition).equals(cells.keys.get(newItemPosition)) &&
            oldItems.get(oldItemPosition).getViewType() == cells.items.get(newItemPosition).getViewType();
        }

        @Override
        public boolean areContentsTheSame (int oldItemPosition, int newItemPosition) {
          return oldSignatures.get(oldItemPosition).equals(cells.signatures.get(newItemPosition)) &&
            oldChecks.get(oldItemPosition).equals(cells.checks.get(newItemPosition));
        }

        @Nullable
        @Override
        public Object getChangePayload (int oldItemPosition, int newItemPosition) {
          return oldSignatures.get(oldItemPosition).equals(cells.signatures.get(newItemPosition)) ? PAYLOAD_CHECK : PAYLOAD_REBIND;
        }
      }, true);
      current.clear();
      current.addAll(cells.items);
      diff.dispatchUpdatesTo(adapter);
    }
    cellKeys.clear();
    cellKeys.addAll(cells.keys);
    cellSignatures.clear();
    cellSignatures.addAll(cells.signatures);
    cellChecks.clear();
    cellChecks.addAll(cells.checks);
  }

  /** Chats TDLib finds later come in close together: listed again once for all of them. */
  private static final long BUILD_MERGE_MS = 80L;
  private boolean buildPosted;
  private final Runnable buildLater = () -> {
    buildPosted = false;
    build();
  };

  private void scheduleBuild () {
    if (!buildPosted) {
      buildPosted = true;
      UI.post(buildLater, BUILD_MERGE_MS);
    }
  }

  private void addChat (@NonNull Cells cells, @NonNull NggramActivityStore.ChatCount count, boolean checked) {
    final long chatId = count.chatId;
    final TdApi.Chat chat = tdlib.chat(chatId);
    if (chat == null && requested.add(chatId)) {
      // Not loaded yet: listed again once it is (until then, and if TDLib can't find it, by its saved title); its row
      // is bound again in place. TDLib's callback comes on its own thread.
      tdlib.send(new TdApi.GetChat(chatId), (result, error) -> runOnUiThreadOptional(() -> {
        if (result != null) {
          scheduleBuild();
        }
      }));
    }
    final String subtitle = subtitleOf(count);
    final String title = titleOf(count);
    final DoubleTextWrapper wrapper;
    if (chat != null) {
      wrapper = new DoubleTextWrapper(tdlib, chat, true, false);
      wrapper.setForcedSubtitle(subtitle);
    } else {
      wrapper = new DoubleTextWrapper(tdlib, title, subtitle,
        new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.INACTIVE), R.drawable.baseline_forum_24));
    }
    cells.add(new ListItem(ListItem.TYPE_CHAT_SMALL_SELECTABLE, R.id.btn_nggramActivityChat).setData(wrapper).setLongId(chatId),
      "chat:" + chatId, (chat != null ? "chat:" : "saved:") + title + ":" + subtitle, checked);
  }

  /** "12 items · 3 new". */
  @NonNull
  private static String subtitleOf (@NonNull NggramActivityStore.ChatCount count) {
    if (count.count <= 0) {
      return Lang.getString(R.string.NggramActivityChatNoItems);
    }
    final String items = count.count == 1 ? Lang.getString(R.string.NggramActivityChatItemsOne) : Lang.getString(R.string.NggramActivityChatItemsMany, count.count);
    return count.newCount > 0 ? Lang.getString(R.string.NggramActivityChatItemsNew, items, count.newCount) : items;
  }

  /** The chat's title now, else the one its rows saved, else "Chat unavailable". */
  @NonNull
  private String titleOf (@NonNull NggramActivityStore.ChatCount count) {
    String title = tdlib.chat(count.chatId) != null ? tdlib.chatTitle(count.chatId) : null;
    if (title == null || title.isEmpty()) {
      title = count.savedTitle;
    }
    return title != null && !title.isEmpty() ? title : Lang.getString(R.string.NggramActivityChatUnavailable);
  }

  /** The All chats row: checked while no chat is chosen; a chat's row: while it is chosen. */
  private boolean isChecked (@NonNull ListItem item) {
    final long[] chosen = NggramActivityChatFilter.get(tdlib.id());
    if (item.getId() == R.id.btn_nggramActivityChatsAll) {
      return chosen.length == 0;
    }
    return NggramActivityChatFilter.contains(chosen, item.getLongId());
  }

  // Choosing

  @Override
  public void onClick (View v) {
    if (!(v.getTag() instanceof ListItem)) {
      return;
    }
    final ListItem item = (ListItem) v.getTag();
    final int id = item.getId();
    if (id == R.id.btn_nggramActivityChatsAll) {
      NggramActivityChatFilter.set(tdlib.id(), null);
    } else if (id == R.id.btn_nggramActivityChat && item.getLongId() != 0) {
      final long chatId = item.getLongId();
      NggramActivityChatFilter.toggle(tdlib.id(), chatId, !NggramActivityChatFilter.contains(NggramActivityChatFilter.get(tdlib.id()), chatId));
    } else if (id == R.id.btn_nggramActivityChatsHidden) {
      navigateTo(new NggramActivityHiddenController(context, tdlib));
    }
  }

  /** A change made here lists the chats itself. */
  private boolean holdChoiceUpdates;

  /** The choice changed (here, or with the Chats chip's clear on the page): the checkboxes follow. */
  @Override
  public void onActivityChatsChanged (int accountId) {
    if (accountId != tdlib.id() || isDestroyed() || adapter == null || holdChoiceUpdates) {
      return;
    }
    // The checkboxes that changed follow in place (PAYLOAD_CHECK); a chosen chat without activity comes or goes
    build();
  }

  // Holding a chat: only this chat, or hide its activity for good

  @Override
  public boolean onLongClick (View v) {
    if (!(v.getTag() instanceof ListItem)) {
      return false;
    }
    final ListItem item = (ListItem) v.getTag();
    if (item.getId() != R.id.btn_nggramActivityChat || item.getLongId() == 0) {
      return false;
    }
    final long chatId = item.getLongId();
    final String title = titleOf(countOf(chatId));
    if (NggramExpressive.isEnabled()) {
      List<NggramR5Chat.MenuEntry> entries = new ArrayList<>();
      entries.add(new NggramR5Chat.MenuEntry(R.id.btn_nggramActivityChatOnly, Lang.getString(R.string.NggramActivityOnlyThisChat), R.drawable.baseline_forum_24, () -> {
        if (!isDestroyed()) {
          NggramActivityChatFilter.set(tdlib.id(), new long[] {chatId});
        }
      }));
      entries.add(new NggramR5Chat.MenuEntry(R.id.btn_nggramActivityChatHide, Lang.getString(R.string.NggramActivityHideChat, title), R.drawable.baseline_eye_off_24, () -> {
        if (!isDestroyed()) {
          hideChat(chatId, title);
        }
      }).destructive().dividerAbove());
      NggramR5Chat.showMenu(v, getThemeListeners(), entries);
      return true;
    }
    showOptions(null, new int[] {R.id.btn_nggramActivityChatOnly, R.id.btn_nggramActivityChatHide},
      new String[] {Lang.getString(R.string.NggramActivityOnlyThisChat), Lang.getString(R.string.NggramActivityHideChat, title)},
      new int[] {OptionColor.NORMAL, OptionColor.RED},
      new int[] {R.drawable.baseline_forum_24, R.drawable.baseline_eye_off_24}, (itemView, id) -> {
        if (isDestroyed()) {
          return true;
        }
        if (id == R.id.btn_nggramActivityChatOnly) {
          NggramActivityChatFilter.set(tdlib.id(), new long[] {chatId});
        } else if (id == R.id.btn_nggramActivityChatHide) {
          hideChat(chatId, title);
        }
        return true;
      });
    return true;
  }

  @NonNull
  private NggramActivityStore.ChatCount countOf (long chatId) {
    for (NggramActivityStore.ChatCount count : counts) {
      if (count.chatId == chatId) {
        return count;
      }
    }
    return new NggramActivityStore.ChatCount(chatId, 0, 0, 0, null);
  }

  /**
   * The chat's activity hidden for good (Hidden chats lists it); no longer chosen. Undo shows it again, chosen again
   * if it was.
   */
  private void hideChat (long chatId, @NonNull String title) {
    final int accountId = tdlib.id();
    final NggramActivityStore store = NggramActivityStore.instance();
    final boolean wasChosen = NggramActivityChatFilter.contains(NggramActivityChatFilter.get(accountId), chatId);
    store.setChatHidden(accountId, chatId, true);
    changeEpoch++;
    final List<NggramActivityStore.ChatCount> left = new ArrayList<>(counts.size());
    for (NggramActivityStore.ChatCount count : counts) {
      if (count.chatId != chatId) {
        left.add(count);
      }
    }
    counts = left;
    // Listed once, after the choice changes too
    holdChoiceUpdates = true;
    try {
      NggramActivityChatFilter.toggle(accountId, chatId, false);
    } finally {
      holdChoiceUpdates = false;
    }
    build();
    final Runnable undo = () -> {
      store.setChatHidden(accountId, chatId, false);
      if (!isDestroyed()) {
        changeEpoch++;
        if (wasChosen) {
          // Chosen again (the page follows); listed once, when its counts come
          holdChoiceUpdates = true;
          try {
            NggramActivityChatFilter.toggle(accountId, chatId, true);
          } finally {
            holdChoiceUpdates = false;
          }
        }
        load();
      }
    };
    final String text = Lang.getString(R.string.NggramActivityChatHidden, title);
    if (NggramExpressive.isEnabled() ? !com.dpkydv.nggram.appearance.NggramSnackbar.showUndo(text, undo) : !classicUndo.show(text, undo, extraBottomInset)) {
      UI.showToast(text, Toast.LENGTH_SHORT);
    }
  }

  @Override
  public void destroy () {
    classicUndo.destroy();
    UI.cancel(buildLater);
    buildPosted = false;
    super.destroy();
    NggramActivityChatFilter.removeListener(this);
    NggramActivityStore.instance().removeListener(this);
  }
}
