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
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramListStateView;
import com.dpkydv.nggram.appearance.NggramM3Bars;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.ChatHeaderView;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.ui.RecyclerViewController;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.ProgressComponentView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import me.vkryl.core.collection.IntList;

/**
 * Topic list of a forum supergroup, shown when the forum is opened in "view as topics" mode.
 */
public final class ForumTopicsController extends RecyclerViewController<ForumTopicsController.Arguments> implements
  ForumTopicList.Listener, ChatHeaderView.Callback, MoreDelegate, View.OnClickListener, View.OnLongClickListener {

  public static class Arguments {
    public final TdApi.Chat chat;

    public Arguments (TdApi.Chat chat) {
      this.chat = chat;
    }
  }

  private TdApi.Chat chat;
  private ForumTopicList list;
  private ChatHeaderView headerCell;
  private TopicsAdapter adapter;
  private final Map<Integer, TGForumTopic> rows = new HashMap<>();

  public ForumTopicsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public int getId () {
    return R.id.controller_nggramForumTopics;
  }

  @Override
  public long getChatId () {
    return getArgumentsStrict().chat.id;
  }

  @Override
  public CharSequence getName () {
    return chat != null ? tdlib.chatTitle(chat) : Lang.getString(R.string.NggramTopics);
  }

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  @Override
  protected int getMenuId () {
    return R.id.menu_nggramTopics;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  public void fillMenuItems (int id, org.thunderdog.challegram.navigation.HeaderView header, android.widget.LinearLayout menu) {
    if (id == R.id.menu_nggramTopics) {
      if (NggramExpressive.isEnabled()) {
        // NGgram M3E: a filled "Done" leaves the reorder mode (shown only then, in the search button's place)
        nggramDoneButton = new com.dpkydv.nggram.appearance.NggramR5Lists.PillButton(context());
        nggramDoneButton.setPrimary(true);
        nggramDoneButton.setText(Lang.getString(R.string.NggramR6B2TopicsDone));
        nggramDoneButton.setOnClickListener(v -> {
          if (reorderMode) {
            onMoreItemPressed(R.id.btn_nggramReorderTopics);
          }
        });
        android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(48f));
        params.gravity = Gravity.CENTER_VERTICAL;
        params.leftMargin = params.rightMargin = Screen.dp(4f);
        nggramDoneButton.setLayoutParams(params);
        addThemeInvalidateListener(nggramDoneButton);
        menu.addView(nggramDoneButton);
      }
      header.addSearchButton(menu, this);
      header.addMoreButton(menu, this);
      nggramSearchButton = menu.findViewById(R.id.menu_btn_search);
      nggramUpdateReorderChrome(false);
    } else if (id == R.id.menu_nggramTopicsSelected) {
      final int color = getSelectHeaderIconColorId();
      header.addButton(menu, R.id.btn_nggramTopicRead, R.drawable.baseline_done_all_24, color, this, Screen.dp(52f));
      header.addButton(menu, R.id.btn_nggramTopicMute, R.drawable.baseline_notifications_off_24, color, this, Screen.dp(52f));
      header.addButton(menu, R.id.btn_nggramTopicClose, R.drawable.baseline_lock_24, color, this, Screen.dp(52f));
      header.addButton(menu, R.id.btn_nggramTopicDelete, R.drawable.baseline_delete_24, color, this, Screen.dp(52f));
      nggramUpdateSelectButtons();
    } else {
      super.fillMenuItems(id, header, menu);
    }
  }

  // Several topics at once, as in the chat list: hold a topic › Select, then tap more. The app bar has the actions.

  private final java.util.LinkedHashSet<Integer> selectedTopics = new java.util.LinkedHashSet<>();

  @Override
  protected int getSelectMenuId () {
    return R.id.menu_nggramTopicsSelected;
  }

  private void toggleSelected (TdApi.ForumTopic topic) {
    final int forumTopicId = topic.info.forumTopicId;
    final boolean selected = selectedTopics.add(forumTopicId);
    if (!selected) {
      selectedTopics.remove(forumTopicId);
    }
    ForumTopicView view = findTopicView(forumTopicId);
    if (view != null) {
      view.nggramSetSelected(selected, true);
    }
    onSelectionChanged();
  }

  private void onSelectionChanged () {
    if (selectedTopics.isEmpty()) {
      closeSelectMode();
    } else if (inSelectMode()) {
      setSelectedCount(selectedTopics.size());
      nggramUpdateSelectButtons();
    } else {
      openSelectMode(selectedTopics.size());
      nggramUpdateSelectButtons();
    }
  }

  /** The selected topics that are still in the list. */
  private List<TdApi.ForumTopic> selection () {
    final List<TdApi.ForumTopic> result = new ArrayList<>(selectedTopics.size());
    if (list != null) {
      for (int i = 0; i < list.size(); i++) {
        TdApi.ForumTopic topic = list.get(i);
        if (selectedTopics.contains(topic.info.forumTopicId)) {
          result.add(topic);
        }
      }
    }
    return result;
  }

  private boolean canClose (TdApi.ForumTopic topic) {
    return !topic.info.isHidden && !tdlib.nggramIsBotForum(chat.id) && (topic.info.isOutgoing || NggramForums.canManageTopics(tdlib, chat.id));
  }

  /** Each action shows while every selected topic can take it; mute and close turn to their opposites when all are. */
  private void nggramUpdateSelectButtons () {
    if (headerView == null || chat == null) {
      return;
    }
    boolean anyUnread = false, allMuted = true, canClose = true, allClosed = true, canDelete = true;
    for (TdApi.ForumTopic topic : selection()) {
      anyUnread |= topic.unreadCount > 0 || topic.unreadMentionCount > 0 || topic.unreadReactionCount > 0;
      allMuted &= NggramForums.isTopicMuted(tdlib, chat.id, topic);
      canClose &= canClose(topic);
      allClosed &= topic.info.isClosed;
      canDelete &= NggramForums.canDeleteTopic(tdlib, chat.id, topic);
    }
    final int menuId = R.id.menu_nggramTopicsSelected;
    headerView.updateButton(menuId, R.id.btn_nggramTopicRead, anyUnread ? View.VISIBLE : View.GONE, 0);
    headerView.updateButton(menuId, R.id.btn_nggramTopicMute, View.VISIBLE, allMuted ? R.drawable.baseline_notifications_24 : R.drawable.baseline_notifications_off_24);
    headerView.updateButton(menuId, R.id.btn_nggramTopicClose, canClose ? View.VISIBLE : View.GONE, allClosed ? R.drawable.baseline_lock_open_24 : R.drawable.baseline_lock_24);
    headerView.updateButton(menuId, R.id.btn_nggramTopicDelete, canDelete ? View.VISIBLE : View.GONE, 0);
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    final List<TdApi.ForumTopic> topics = inSelectMode() ? selection() : java.util.Collections.emptyList();
    if (topics.isEmpty()) {
      super.onMenuItemPressed(id, view);
      return;
    }
    if (id == R.id.btn_nggramTopicRead) {
      for (TdApi.ForumTopic topic : topics) {
        NggramForums.markTopicAsRead(tdlib, chat.id, topic);
      }
      closeSelectMode();
    } else if (id == R.id.btn_nggramTopicMute) {
      boolean allMuted = true;
      for (TdApi.ForumTopic topic : topics) {
        allMuted &= NggramForums.isTopicMuted(tdlib, chat.id, topic);
      }
      for (TdApi.ForumTopic topic : topics) {
        if (NggramForums.isTopicMuted(tdlib, chat.id, topic) == allMuted) {
          NggramForums.setTopicMuted(tdlib, chat.id, topic, !allMuted);
        }
      }
      closeSelectMode();
    } else if (id == R.id.btn_nggramTopicClose) {
      boolean allClosed = true;
      for (TdApi.ForumTopic topic : topics) {
        allClosed &= topic.info.isClosed;
      }
      for (TdApi.ForumTopic topic : topics) {
        if (topic.info.isClosed == allClosed && canClose(topic)) {
          tdlib.send(new TdApi.ToggleForumTopicIsClosed(chat.id, topic.info.forumTopicId, !allClosed), tdlib.typedOkHandler());
        }
      }
      closeSelectMode();
    } else if (id == R.id.btn_nggramTopicDelete) {
      if (topics.size() == 1) {
        NggramForums.confirmDeleteTopic(this, chat, topics.get(0));
        return;
      }
      showConfirm(Lang.getString(R.string.NggramDeleteTopicsConfirm, String.valueOf(topics.size())), Lang.getString(R.string.NggramDeleteTopics), R.drawable.baseline_delete_24, OptionColor.RED, () -> {
        for (TdApi.ForumTopic topic : topics) {
          if (NggramForums.canDeleteTopic(tdlib, chat.id, topic)) {
            NggramForums.deleteTopic(tdlib, chat.id, topic.info.forumTopicId);
          }
        }
        if (inSelectMode()) {
          closeSelectMode();
        }
      });
    } else {
      super.onMenuItemPressed(id, view);
    }
  }

  @Override
  protected void nggramOnSelectModeClosing () {
    super.nggramOnSelectModeClosing();
    clearSelection(); // the checks leave with the app bar's fade
  }

  @Override
  protected void onEnterSelectMode () {
    super.onEnterSelectMode();
    updateNewTopicButton(true);
  }

  @Override
  public void onLeaveSelectMode () {
    super.onLeaveSelectMode();
    clearSelection();
    updateNewTopicButton(true);
  }

  private void clearSelection () {
    selectedTopics.clear();
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView != null) {
      for (int i = 0; i < recyclerView.getChildCount(); i++) {
        View child = recyclerView.getChildAt(i);
        if (child instanceof ForumTopicView) {
          ((ForumTopicView) child).nggramSetSelected(false, true);
        }
      }
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (inSelectMode()) {
      if (commit) {
        closeSelectMode();
      }
      return true;
    }
    return super.performOnBackPressed(fromTop, commit);
  }

  // NGgram M3E: reorder mode. The app bar shows a filled "Done" (the search button steps aside), the pinned topics a
  // trailing drag handle; both spring in and out.

  private @androidx.annotation.Nullable com.dpkydv.nggram.appearance.NggramR5Lists.PillButton nggramDoneButton;
  private @androidx.annotation.Nullable View nggramSearchButton;

  private boolean nggramShowsHandle (@androidx.annotation.Nullable TdApi.ForumTopic topic) {
    return reorderMode && searchResults == null && topic != null && topic.isPinned && !topic.info.isHidden;
  }

  private void nggramUpdateReorderChrome (boolean animated) {
    updateNewTopicButton(animated);
    if (!NggramExpressive.isEnabled()) {
      return;
    }
    final boolean reduce = com.dpkydv.nggram.appearance.NggramMotion.reduce();
    if (nggramDoneButton != null) {
      final boolean show = reorderMode;
      nggramDoneButton.animate().cancel();
      if (show && nggramDoneButton.getVisibility() != View.VISIBLE) {
        nggramDoneButton.setVisibility(View.VISIBLE);
        if (animated && !reduce) {
          nggramDoneButton.setAlpha(0f);
          nggramDoneButton.setScaleX(.8f);
          nggramDoneButton.setScaleY(.8f);
          nggramDoneButton.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setInterpolator(com.dpkydv.nggram.appearance.NggramAppMotion.spring(NggramExpressive.SPATIAL_FAST))
            .setDuration(com.dpkydv.nggram.appearance.NggramAppMotion.springDuration(NggramExpressive.SPATIAL_FAST))
            .start();
        } else {
          nggramDoneButton.setAlpha(1f);
          nggramDoneButton.setScaleX(1f);
          nggramDoneButton.setScaleY(1f);
        }
      } else if (!show) {
        nggramDoneButton.setVisibility(View.GONE);
      }
    }
    if (nggramSearchButton != null) {
      final int visibility = reorderMode ? View.GONE : View.VISIBLE;
      if (nggramSearchButton.getVisibility() != visibility) {
        nggramSearchButton.setVisibility(visibility);
      }
    }
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView != null) {
      for (int i = 0; i < recyclerView.getChildCount(); i++) {
        View child = recyclerView.getChildAt(i);
        if (child instanceof ForumTopicView) {
          ((ForumTopicView) child).nggramSetReorderHandle(nggramShowsHandle(((ForumTopicView) child).getForumTopic()), animated);
        }
      }
    }
  }

  // Search: topics matching the query, from the server. List updates pause meanwhile.

  private @androidx.annotation.Nullable List<TdApi.ForumTopic> searchResults;
  private String searchQuery = "";

  @Override
  protected void onSearchInputChanged (String query) {
    super.onSearchInputChanged(query);
    String trimmed = query.trim();
    if (trimmed.equals(searchQuery)) {
      return;
    }
    searchQuery = trimmed;
    cancelPendingSearch();
    if (trimmed.isEmpty()) {
      setSearchResults(null);
      if (messageSearch != null) {
        messageSearch.setQuery(""); // with a "From" filter on: everything that person wrote
      }
      return;
    }
    // Only once typing pauses: a request per key ended in FLOOD_WAIT, and only the last query's results are shown.
    scheduleSearch(trimmed, SEARCH_DELAY_MS);
  }

  private static final long SEARCH_DELAY_MS = 350;
  private @androidx.annotation.Nullable Runnable pendingSearch;

  private void scheduleSearch (String query, long delay) {
    cancelPendingSearch();
    Runnable search = () -> {
      pendingSearch = null;
      searchTopics(query);
      if (query.equals(searchQuery) && inSearchMode()) {
        ensureMessageSearch().setQuery(query);
      }
    };
    pendingSearch = search;
    tdlib.ui().postDelayed(search, delay);
  }

  private void cancelPendingSearch () {
    if (pendingSearch != null) {
      tdlib.ui().removeCallbacks(pendingSearch);
      pendingSearch = null;
    }
  }

  private void searchTopics (String query) {
    if (isDestroyed() || !query.equals(searchQuery) || !inSearchMode()) {
      return;
    }
    long floodWait = NggramTopicFlood.waitMs(tdlib);
    if (floodWait > 0) {
      scheduleSearch(query, floodWait);
      return;
    }
    tdlib.send(new TdApi.GetForumTopics(chat.id, query, 0, false, false, 0, 0, 0, 100), (topics, error) -> runOnUiThreadOptional(() -> {
      if (!query.equals(searchQuery) || !inSearchMode()) {
        return;
      }
      if (topics == null) {
        long delay = NggramTopicFlood.onError(tdlib, error, 0);
        if (NggramTopicFlood.waitMs(tdlib) > 0) {
          // Asked to wait: the same query goes again then, the results shown so far stay meanwhile.
          scheduleSearch(query, delay);
          return;
        }
      }
      List<TdApi.ForumTopic> results = new ArrayList<>();
      if (topics != null) {
        for (TdApi.ForumTopic topic : topics.topics) {
          results.add(NggramForums.normalizeUnread(tdlib, topic));
        }
      }
      setSearchResults(results);
    }));
  }

  @Override
  protected void onEnterSearchMode () {
    super.onEnterSearchMode();
    updateNewTopicButton(true);
  }

  @Override
  protected void onAfterLeaveSearchMode () {
    super.onAfterLeaveSearchMode();
    newTopicScrolledAway = false; // it was the results that scrolled
    updateNewTopicButton(true);
  }

  @Override
  protected void onLeaveSearchMode () {
    super.onLeaveSearchMode();
    searchQuery = "";
    cancelPendingSearch();
    if (messageSearch != null) {
      messageSearch.clear();
    }
    setSearchResults(null);
  }

  private void setSearchResults (@androidx.annotation.Nullable List<TdApi.ForumTopic> results) {
    if (results == null && messageSearch != null && messageSearch.isActive()) {
      results = new ArrayList<>(); // messages from someone, with no text typed: still the search list
    }
    if (searchResults == null && results == null) {
      return;
    }
    searchResults = results;
    rebuildSearchItems();
  }

  // NGgram: search across the whole group: besides topics, its messages (from every topic, each opening in its topic)
  // and members whose name matches ("Messages from…", which then shows everything that person wrote)

  private @androidx.annotation.Nullable NggramTopicMessageSearch messageSearch;

  private static final int ITEM_TOPIC = 0, ITEM_HEADER = 1, ITEM_FILTER = 2, ITEM_MEMBER = 3, ITEM_MESSAGE = 4;

  private static final class SearchItem {
    final int type;
    final Object data;

    SearchItem (int type, Object data) {
      this.type = type;
      this.data = data;
    }
  }

  private final List<SearchItem> searchItems = new ArrayList<>();

  private NggramTopicMessageSearch ensureMessageSearch () {
    if (messageSearch == null) {
      messageSearch = new NggramTopicMessageSearch(tdlib, chat.id, () -> {
        if (isDestroyed()) {
          return;
        }
        if (searchResults == null && messageSearch.isActive()) {
          searchResults = new ArrayList<>();
        }
        rebuildSearchItems();
      });
    }
    return messageSearch;
  }

  private void rebuildSearchItems () {
    searchItems.clear();
    if (searchResults != null) {
      TdApi.MessageSender sender = messageSearch != null ? messageSearch.getSender() : null;
      if (sender != null) {
        searchItems.add(new SearchItem(ITEM_FILTER, sender));
      } else {
        if (!searchResults.isEmpty()) {
          searchItems.add(new SearchItem(ITEM_HEADER, Lang.getString(R.string.NggramTopicSearchTopics)));
          for (TdApi.ForumTopic topic : searchResults) {
            searchItems.add(new SearchItem(ITEM_TOPIC, topic));
          }
        }
        if (messageSearch != null) {
          for (TdApi.MessageSender member : messageSearch.members) {
            searchItems.add(new SearchItem(ITEM_MEMBER, member));
          }
        }
      }
      if (messageSearch != null && !messageSearch.messages.isEmpty()) {
        searchItems.add(new SearchItem(ITEM_HEADER, Lang.getString(R.string.NggramTopicSearchMessages)));
        for (TdApi.Message message : messageSearch.messages) {
          searchItems.add(new SearchItem(ITEM_MESSAGE, message));
        }
      }
    }
    if (adapter != null) {
      adapter.notifyDataSetChanged();
    }
  }

  private void setSearchSender (@androidx.annotation.Nullable TdApi.MessageSender sender) {
    NggramTopicMessageSearch search = ensureMessageSearch();
    search.setSender(sender);
    if (sender == null && searchQuery.isEmpty()) {
      setSearchResults(null);
    } else {
      search.setQuery(searchQuery);
    }
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView != null) {
      recyclerView.scrollToPosition(0);
    }
  }

  private int visibleCount () {
    return searchResults != null ? searchItems.size() : list != null ? list.size() : 0;
  }

  private int visibleType (int position) {
    return searchResults != null ? searchItems.get(position).type : ITEM_TOPIC;
  }

  private TdApi.ForumTopic visibleTopic (int position) {
    return searchResults != null ? (TdApi.ForumTopic) searchItems.get(position).data : list.get(position);
  }

  // Mentions: like the official app, an @ button jumps to the topic with the next unread mention.

  private org.thunderdog.challegram.widget.CircleButton mentionButton;
  private org.thunderdog.challegram.component.chat.CounterBadgeView mentionCountView;
  private FrameLayout mentionWrap;

  private final org.thunderdog.challegram.telegram.ChatListener mentionListener = new org.thunderdog.challegram.telegram.ChatListener() {
    @Override
    public void onChatUnreadMentionCount (long chatId, int unreadMentionCount, boolean availabilityChanged) {
      runOnUiThreadOptional(() -> updateMentionButton(true));
    }
  };

  // NGgram M3E: the topics are one surface container with 28dp top corners on the app bar's layer, as the chat list.
  @Override
  protected FrameLayout createFrameLayout (Context context) {
    if (NggramExpressive.isEnabled()) {
      return new NggramM3Bars.CornerFrameLayout(context);
    }
    return super.createFrameLayout(context);
  }

  @Override
  protected View onCreateView (Context context) {
    View view = super.onCreateView(context);
    if (view instanceof NggramM3Bars.CornerFrameLayout && getRecyclerView() != null) {
      ((NggramM3Bars.CornerFrameLayout) view).setCornerAnchor(getRecyclerView());
      addThemeInvalidateListener(view); // the notches take the new app bar color on a theme switch
      org.thunderdog.challegram.support.ViewSupport.setThemedBackground(getRecyclerView(), ColorId.filling, this);
    }
    if (view instanceof ViewGroup) {
      int padding = Screen.dp(4f);
      mentionWrap = new FrameLayout(context);
      FrameLayout.LayoutParams wrapParams = new FrameLayout.LayoutParams(Screen.dp(48f) + padding * 2 + Screen.dp(24f), Screen.dp(48f) + padding * 2 + Screen.dp(14f), Gravity.RIGHT | Gravity.BOTTOM);
      wrapParams.rightMargin = wrapParams.bottomMargin = Screen.dp(16f) - padding;
      mentionWrap.setLayoutParams(wrapParams);

      mentionButton = new org.thunderdog.challegram.widget.CircleButton(context);
      mentionButton.init(R.drawable.baseline_alternate_email_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
      // NGgram M3E: the chat's 48dp FAB (CircleButton.NGGRAM_CHAT_FAB_DP) in a 56dp view, with its own badge and shape
      // (the avatars' with "Chat buttons match avatar shape"), as in the chat; the wrap's 12dp margins and the 4dp
      // around the container put it 16dp from the edges
      int nggramFabSize = mentionButton.nggramIsChatFab() ? Screen.dp(org.thunderdog.challegram.widget.CircleButton.NGGRAM_CHAT_FAB_DP + 8f) : Screen.dp(48f) + padding * 2;
      mentionButton.setLayoutParams(new FrameLayout.LayoutParams(nggramFabSize, nggramFabSize, Gravity.RIGHT | Gravity.BOTTOM));
      mentionButton.setOnClickListener(v -> openNextMention());
      addThemeInvalidateListener(mentionButton);
      mentionWrap.addView(mentionButton);

      mentionCountView = new org.thunderdog.challegram.component.chat.CounterBadgeView(context);
      mentionCountView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
      addThemeInvalidateListener(mentionCountView);
      mentionWrap.addView(mentionCountView);
      if (mentionButton.nggramIsChatFab()) {
        mentionCountView.setVisibility(View.GONE); // NGgram M3E: the FAB draws the badge
        mentionButton.nggramMakeShadowRoom(); // the wrap's 12dp margins move inside it, so its bounds no longer cut the shadow
      }

      ((ViewGroup) view).addView(mentionWrap);
      tdlib.listeners().subscribeToChatUpdates(getArgumentsStrict().chat.id, mentionListener);
      updateMentionButton(false);

      createNewTopicButton(context, (ViewGroup) view);

      createRequestsBar(context, (ViewGroup) view);
    }
    return view;
  }

  // New topic: the button chats have for a new chat, in their place. It steps aside while the list scrolls down, and for
  // a search, a selection and reordering; the mention button sits over it.

  private static final float NEW_TOPIC_SIZE = 56f, FLOATING_MARGIN = 16f, FLOATING_SHADOW = 4f;

  private org.thunderdog.challegram.widget.CircleButton newTopicButton;
  private int mentionWrapMargin; // under the mention button, without the system's bar
  private boolean newTopicScrolledAway;

  private final me.vkryl.android.animator.BoolAnimator newTopicVisible = new me.vkryl.android.animator.BoolAnimator(0, (id, factor, fraction, callee) -> applyNewTopicFactor(factor),
    com.dpkydv.nggram.appearance.NggramMotion.interpClamped(NggramExpressive.SPATIAL_FAST, me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR),
    com.dpkydv.nggram.appearance.NggramMotion.duration(NggramExpressive.SPATIAL_FAST, 180l));

  private void createNewTopicButton (Context context, ViewGroup parent) {
    final int size = Screen.dp(NEW_TOPIC_SIZE) + Screen.dp(FLOATING_SHADOW) * 2;
    newTopicButton = new org.thunderdog.challegram.widget.CircleButton(context);
    newTopicButton.init(R.drawable.baseline_add_24, NEW_TOPIC_SIZE, FLOATING_SHADOW, ColorId.circleButtonRegular, ColorId.circleButtonRegularIcon);
    newTopicButton.setContentDescription(Lang.getString(R.string.NggramNewTopic));
    final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(size, size, (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT) | Gravity.BOTTOM); // as the chat list's
    params.leftMargin = params.rightMargin = params.bottomMargin = Screen.dp(FLOATING_MARGIN) - Screen.dp(FLOATING_SHADOW);
    newTopicButton.setLayoutParams(params);
    newTopicButton.setOnClickListener(v -> {
      if (newTopicVisible.getValue()) {
        NggramForums.openTopicEditor(this, chat, null);
      }
    });
    addThemeInvalidateListener(newTopicButton);
    parent.addView(newTopicButton);
    getRecyclerView().addOnScrollListener(new RecyclerView.OnScrollListener() {
      private int distance; // scrolled one way

      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (dy == 0) {
          // The rows changed: a list that fits the screen now never scrolls back to the top by itself
          if (newTopicScrolledAway && !recyclerView.canScrollVertically(-1)) {
            newTopicScrolledAway = false;
            recyclerView.post(() -> updateNewTopicButton(true));
          }
          return;
        }
        distance = distance > 0 == dy > 0 ? distance + dy : dy;
        final boolean isAway;
        if (!recyclerView.canScrollVertically(-1)) {
          isAway = false; // at the top
        } else if (Math.abs(distance) > Screen.getTouchSlop()) {
          isAway = distance > 0;
        } else {
          isAway = newTopicScrolledAway;
        }
        if (newTopicScrolledAway != isAway) {
          newTopicScrolledAway = isAway;
          updateNewTopicButton(true);
        }
      }
    });
    mentionWrapMargin = ((ViewGroup.MarginLayoutParams) mentionWrap.getLayoutParams()).bottomMargin;
    updateFloatingInsets();
    updateNewTopicButton(false);
  }

  private void updateNewTopicButton (boolean animated) {
    if (newTopicButton == null || chat == null) {
      return;
    }
    newTopicVisible.setValue(!newTopicScrolledAway && !reorderMode && !inSearchMode() && searchResults == null && !inSelectMode() && NggramForums.canCreateTopics(tdlib, chat), animated);
    applyNewTopicFactor(newTopicVisible.getFloatValue());
  }

  private void applyNewTopicFactor (float factor) {
    if (newTopicButton == null) {
      return;
    }
    newTopicButton.setVisibility(factor > 0f ? View.VISIBLE : View.GONE);
    newTopicButton.setAlpha(factor);
    newTopicButton.setScaleX(.6f + .4f * factor);
    newTopicButton.setScaleY(.6f + .4f * factor);
    if (!Lang.rtl()) { // (there they are on two sides)
      mentionWrap.setTranslationY(-Screen.dp(NEW_TOPIC_SIZE + FLOATING_MARGIN) * factor);
      mentionWrap.setTranslationX(-Screen.dp((NEW_TOPIC_SIZE - 48f) / 2f) * factor); // over its middle
    }
  }

  /** The buttons above the system's bar, and room under the last topic so they never cover it for good. */
  private void updateFloatingInsets () {
    if (newTopicButton == null) {
      return;
    }
    org.thunderdog.challegram.tool.Views.setBottomMargin(newTopicButton, Screen.dp(FLOATING_MARGIN) - Screen.dp(FLOATING_SHADOW) + extraBottomInset);
    org.thunderdog.challegram.tool.Views.setBottomMargin(mentionWrap, mentionWrapMargin + extraBottomInset);
    org.thunderdog.challegram.tool.Views.applyBottomInset(getRecyclerView(), extraBottomInset + (NggramForums.canCreateTopics(tdlib, chat) ? Screen.dp(NEW_TOPIC_SIZE + FLOATING_MARGIN * 2) : 0));
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    updateFloatingInsets();
  }

  // Join requests: the bar Telegram X shows over a group's messages, here over the topics, so admins of forums see them.

  private android.widget.LinearLayout requestsWrap;
  private org.thunderdog.challegram.component.chat.JoinRequestsView requestsView;

  private final org.thunderdog.challegram.telegram.ChatListener requestsListener = new org.thunderdog.challegram.telegram.ChatListener() {
    @Override
    public void onChatPendingJoinRequestsChanged (long chatId, TdApi.ChatJoinRequestsInfo pendingJoinRequests) {
      runOnUiThreadOptional(() -> checkJoinRequests(pendingJoinRequests, true));
    }
  };

  private final org.thunderdog.challegram.telegram.TdlibSettingsManager.DismissRequestsListener requestsDismissListener = new org.thunderdog.challegram.telegram.TdlibSettingsManager.DismissRequestsListener() {
    @Override
    public void onJoinRequestsDismissed (long chatId) {
      onRequestsDismissChanged(chatId);
    }

    @Override
    public void onJoinRequestsRestore (long chatId) {
      onRequestsDismissChanged(chatId);
    }
  };

  private void onRequestsDismissChanged (long chatId) {
    runOnUiThreadOptional(() -> {
      if (chat != null && chat.id == chatId) {
        checkJoinRequests(pendingJoinRequests(), true);
      }
    });
  }

  // NGgram M3E: the bar is the chat's join requests card (NggramM3Chat.applyCard: surfaceContainerHigh, 20dp corners,
  // 8dp side margins) on an 8dp band in the app bar color, as the card group over a group's messages, instead of a
  // full-width strip in the list color with a shadow. The topics' rounded container starts under the band.
  private static final float NGGRAM_REQUESTS_BAND = 8f;

  private static int requestsBarHeight () {
    return Screen.dp(48f) + (NggramExpressive.isEnabled() ? Screen.dp(NGGRAM_REQUESTS_BAND) * 2 : 0);
  }

  private void createRequestsBar (Context context, ViewGroup parent) {
    final boolean nggramCard = NggramExpressive.isEnabled();
    requestsView = new org.thunderdog.challegram.component.chat.JoinRequestsView(context, tdlib);
    requestsView.setLayoutParams(new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f)));
    requestsView.setOnClickListener(v -> org.thunderdog.challegram.component.popups.ModernActionedLayout.showJoinRequests(this, chat.id, requestsView.getInfo()));
    requestsView.setOnDismissRunnable(() -> tdlib.settings().dismissRequests(chat.id, requestsView.getInfo()));
    if (nggramCard) {
      com.dpkydv.nggram.appearance.NggramM3Chat.applyCard(requestsView);
      addThemeInvalidateListener(requestsView); // the card reads its color while drawing
    } else {
      org.thunderdog.challegram.support.RippleSupport.setSimpleWhiteBackground(requestsView, this);
    }
    org.thunderdog.challegram.tool.Views.setClickable(requestsView);

    requestsWrap = new android.widget.LinearLayout(context);
    requestsWrap.setOrientation(android.widget.LinearLayout.VERTICAL);
    requestsWrap.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));
    requestsWrap.addView(requestsView);
    if (nggramCard) {
      int band = Screen.dp(NGGRAM_REQUESTS_BAND);
      requestsWrap.setPadding(band, band, band, band);
      org.thunderdog.challegram.support.ViewSupport.setThemedBackground(requestsWrap, ColorId.headerBackground, this);
    } else {
      org.thunderdog.challegram.widget.ShadowView shadowView = new org.thunderdog.challegram.widget.ShadowView(context);
      shadowView.setSimpleBottomTransparentShadow(true);
      requestsWrap.addView(shadowView);
    }
    requestsWrap.setVisibility(View.GONE);
    parent.addView(requestsWrap);

    tdlib.listeners().subscribeToChatUpdates(chat.id, requestsListener);
    tdlib.settings().addJoinRequestsDismissListener(requestsDismissListener);
    checkJoinRequests(pendingJoinRequests(), false);
  }

  private TdApi.ChatJoinRequestsInfo pendingJoinRequests () {
    TdApi.Chat current = tdlib.chat(chat.id);
    return current != null ? current.pendingJoinRequests : chat.pendingJoinRequests;
  }

  /** As MessagesController.checkJoinRequests: shown while there are requests the admin hasn't dismissed. */
  private void checkJoinRequests (TdApi.ChatJoinRequestsInfo info, boolean animated) {
    if (requestsWrap == null || chat == null || isDestroyed()) {
      return;
    }
    boolean show = info != null && info.totalCount > 0 && tdlib.canInviteUsers(chat, false) && !tdlib.settings().isRequestsDismissed(chat.id, info);
    if (show) {
      tdlib.settings().restoreRequests(chat.id, true);
      requestsView.setInfo(info, animated);
    }
    if ((requestsWrap.getVisibility() == View.VISIBLE) != show) {
      requestsWrap.setVisibility(show ? View.VISIBLE : View.GONE);
      org.thunderdog.challegram.tool.Views.setTopMargin(getRecyclerView(), show ? requestsBarHeight() : 0);
    }
  }

  private void updateMentionButton (boolean animated) {
    if (mentionWrap == null || chat == null) {
      return;
    }
    TdApi.Chat current = tdlib.chat(chat.id);
    int count = current != null ? current.unreadMentionCount : 0;
    mentionCountView.setCounter(count, false, animated);
    mentionButton.nggramSetBadge(count, false, animated);
    mentionWrap.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
  }

  private void openNextMention () {
    long chatId = chat.id;
    tdlib.send(new TdApi.SearchChatMessages(chatId, null, "", null, 0, 0, 1, new TdApi.SearchMessagesFilterUnreadMention()), (found, error) -> runOnUiThreadOptional(() -> {
      if (found != null && found.messages.length > 0) {
        TdApi.Message message = found.messages[0];
        if (message.topicId instanceof TdApi.MessageTopicForum) {
          NggramForums.openTopicLink(this, chatId, (TdApi.MessageTopicForum) message.topicId, message, null);
        } else {
          NggramForums.openTopicLink(this, chatId, new TdApi.MessageTopicForum(NggramForums.GENERAL_TOPIC_ID), message, null);
        }
      } else if (!com.dpkydv.nggram.ghost.NggramGhost.dontReadMessages(tdlib, chatId)) {
        // The counter is stale (the mention was deleted): clear it, as the official app does.
        tdlib.send(new TdApi.ReadAllChatMentions(chatId), tdlib.typedOkHandler());
      }
    }));
  }

  @Override
  protected void onCreateView (Context context, CustomRecyclerView recyclerView) {
    chat = getArgumentsStrict().chat;
    nggramOpenedWithTabs = NggramForums.hasForumTabs(tdlib, chat);

    headerCell = new ChatHeaderView(context, tdlib, this);
    headerCell.setCallback(this);
    headerCell.initWithController(this, true);
    // Room for both header buttons (search and more): the chat header leaves room for one, so long titles ran under search.
    headerCell.setInnerMargins(Screen.dp(56f), Screen.dp(49f) * 2);
    headerCell.nggramHideChatActions(); // as in Telegram: who is typing shows in the topic rows, not over the whole list
    headerCell.setChat(tdlib, chat, null);

    adapter = new TopicsAdapter();
    adapter.setHasStableIds(true);
    recyclerView.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    // As Telegram X's chat list: rows change in place with no item animator, so counter and order updates never
    // animate on top of a slide in or out; the animator only runs while a pinned topic is dragged.
    // With Expressive design new topics, reorders and removals spring (plain changes redraw in place).
    recyclerView.setItemAnimator(nggramIdleAnimator());
    recyclerView.setAdapter(adapter);
    org.thunderdog.challegram.unsorted.Settings.instance().addChatListModeListener(chatListModeListener);
    if (com.dpkydv.nggram.chats.NggramChatListMode.isAnimating()) {
      listenToModeFrames(); // opened while the chat list view springs: the rows follow it to the end
    }
    new ItemTouchHelper(new ReorderCallback()).attachToRecyclerView(recyclerView);
    recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        checkLoadMore();
      }
    });

    ensureList();
    // Right before the slide starts: lay the rows out now, not on its first frames (that made the slide stutter).
    postOnAnimationReady(() -> {
      org.thunderdog.challegram.navigation.NavigationController navigation = context().navigation();
      if (navigation != null && !isDestroyed()) {
        navigation.nggramPrelayout(this);
      }
    });
  }

  private ForumTopicList ensureList () {
    if (list == null) {
      list = ForumTopicList.obtain(tdlib, getArgumentsStrict().chat.id);
      list.addListener(this);
      if (!list.isLoaded()) {
        list.loadMore();
      } else {
        // A cached list: it missed what happened while nothing showed it (e.g. the app was in the background).
        list.resyncFirstPage();
      }
    }
    return list;
  }

  private boolean nggramFocusedOnce;

  @Override
  public void onFocus () {
    super.onFocus();
    updateFloatingInsets(); // the right to make topics may have changed meanwhile
    updateNewTopicButton(true);
    // Counters may have changed while a topic was open (TDLib doesn't report every topic's unread count). The list
    // was just loaded on the first focus, so that refresh would only add work right after the slide in.
    if (nggramFocusedOnce && list != null && list.isLoaded()) {
      list.refreshOnReturn();
    }
    nggramFocusedOnce = true;
    // The user picked Tabs for this forum (its profile → Topics) while this list was covered: the forum opens in tabs
    // and that chat takes this list's place (MessagesController drops it from under itself once it has slid in)
    if (!nggramOpenedWithTabs) {
      nggramReplaceWithTabs();
    }
  }

  /** The forum shows as tabs for this user now: it opens in tabs and that chat takes this list's place. */
  private void nggramReplaceWithTabs () {
    if (nggramReplacingWithTabs || chat == null || !NggramForums.hasForumTabs(tdlib, chat)) {
      return;
    }
    nggramReplacingWithTabs = true;
    TdlibUi.ChatOpenParameters params = new TdlibUi.ChatOpenParameters().keepStack();
    NggramForums.prepareTabsOpen(tdlib, chat, params);
    tdlib.ui().openChat(this, chat, params);
  }

  /** NGgram: this list opened when the forum showed as a list; it is being replaced by the tabs view (see onFocus). */
  private boolean nggramOpenedWithTabs, nggramReplacingWithTabs;

  public boolean nggramReplacingWithTabs () {
    return nggramReplacingWithTabs;
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    // Back from the background with the topics on screen: they missed the same as while a topic was open. (With a
    // topic open, the list refreshes once it is back in front.)
    if (isFocused() && list != null && list.isLoaded()) {
      list.refreshOnReturn();
    }
  }

  private org.thunderdog.challegram.component.attach.CustomItemAnimator dragAnimator;
  /** A pinned topic is being dragged: the drag moves rows and scrolls, the list is left alone meanwhile. */
  private boolean dragging;

  /** Telegram X's chat list animator, only while a pinned topic is dragged. */
  private void setDragging (boolean dragging) {
    this.dragging = dragging;
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView == null) {
      return;
    }
    if (dragging && NggramExpressive.isEnabled()) {
      // NGgram M3E: the neighbours slide on the list's spring animator (SPATIAL_DEFAULT), not the 180ms one
      recyclerView.setItemAnimator(nggramIdleAnimator());
    } else if (dragging) {
      if (dragAnimator == null) {
        dragAnimator = new org.thunderdog.challegram.component.attach.CustomItemAnimator(me.vkryl.android.AnimatorUtils.DECELERATE_INTERPOLATOR, 180L);
      }
      recyclerView.setItemAnimator(dragAnimator);
    } else {
      recyclerView.setItemAnimator(nggramIdleAnimator());
    }
  }

  private RecyclerView.ItemAnimator idleAnimator;

  /** Null as in Telegram X's chat list; a permanent spring animator with Expressive design. */
  private RecyclerView.ItemAnimator nggramIdleAnimator () {
    if (idleAnimator == null) {
      idleAnimator = com.dpkydv.nggram.appearance.NggramAppMotion.listAnimator();
    }
    return idleAnimator;
  }

  // Slide in once the first page is there (like chats do), unless the forum is already cached.
  @Override
  public boolean needAsynchronousAnimation () {
    return !ensureList().isLoaded();
  }

  // NGgram M3E: a first page TDLib has at hand still opens complete; a slower one no longer leaves the tap without
  // feedback for up to half a second: the page slides in with the loading indicator.
  @Override
  public long getAsynchronousAnimationTimeout (boolean fastAnimation) {
    return NggramExpressive.isEnabled() ? NGGRAM_ASYNC_TIMEOUT_MS : super.getAsynchronousAnimationTimeout(fastAnimation);
  }

  private static final long NGGRAM_ASYNC_TIMEOUT_MS = 150;

  private void checkLoadMore () {
    if (searchResults != null) {
      if (messageSearch != null && !messageSearch.isEndReached() && findLastVisiblePosition() >= adapter.getItemCount() - 5) {
        messageSearch.loadMore();
      }
      return;
    }
    if (list != null && list.canLoadMore() && list.isLoaded()) {
      int lastVisible = findLastVisiblePosition();
      if (lastVisible >= adapter.getItemCount() - 5) {
        list.loadMore();
      }
    }
  }

  private TGForumTopic rowFor (TdApi.ForumTopic topic) {
    TGForumTopic row = rows.get(topic.info.forumTopicId);
    if (row == null) {
      row = new TGForumTopic(this, chat.id, topic);
      rows.put(topic.info.forumTopicId, row);
    } else if (row.getTopic() != topic) {
      row.setTopic(topic);
    }
    return row;
  }

  // The chat list view (One line, Two lines, Three lines): the topic rows change with it as the chat list's rows do,
  // springing to the new height on NggramChatListMode's frames (at once with Reduce motion), the old lines fading out.

  private final org.thunderdog.challegram.unsorted.Settings.ChatListModeChangeListener chatListModeListener = newMode -> onChatListModeChanged();
  private boolean modeListening;
  private final com.dpkydv.nggram.chats.NggramChatListMode.Listener modeFrameListener = new com.dpkydv.nggram.chats.NggramChatListMode.Listener() {
    @Override
    public void onChatListModeFrame () {
      CustomRecyclerView recyclerView = getRecyclerView();
      if (recyclerView != null && recyclerView.getWindowToken() != null) { // off screen: the rows take the final height
        relayoutRows();
      }
    }

    @Override
    public void onChatListModeEnd () {
      onModeEnd();
    }
  };

  private void onChatListModeChanged () {
    if (!org.thunderdog.challegram.tool.UI.inUiThread()) {
      runOnUiThreadOptional(this::onChatListModeChanged);
      return;
    }
    if (isDestroyed()) {
      return;
    }
    for (TGForumTopic row : rows.values()) {
      row.checkListMode(); // keeps the old lines to fade out while the rows spring
    }
    if (com.dpkydv.nggram.chats.NggramChatListMode.isAnimating()) {
      listenToModeFrames();
    } else {
      relayoutRows();
    }
  }

  private void listenToModeFrames () {
    if (!modeListening) {
      modeListening = true;
      com.dpkydv.nggram.chats.NggramChatListMode.addFrameListener(modeFrameListener);
    }
  }

  private void stopModeFrames () {
    if (modeListening) {
      modeListening = false;
      com.dpkydv.nggram.chats.NggramChatListMode.removeFrameListener(modeFrameListener);
    }
  }

  private void onModeEnd () {
    stopModeFrames();
    for (TGForumTopic row : rows.values()) {
      row.endModeTransition();
    }
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView != null) {
      for (int i = 0; i < recyclerView.getChildCount(); i++) {
        View child = recyclerView.getChildAt(i);
        if (child instanceof ForumTopicView) {
          ((ForumTopicView) child).onTopicChanged(); // the new text's custom emoji, asked for again
        }
      }
    }
    relayoutRows();
  }

  /** The rows on screen measure again (RecyclerView skips a child whose specs did not change, its height did). */
  private void relayoutRows () {
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView == null) {
      return;
    }
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View child = recyclerView.getChildAt(i);
      if (child instanceof ForumTopicView) {
        child.requestLayout();
        child.invalidate();
      }
    }
  }

  // ForumTopicList.Listener

  @Override
  public void onTopicsLoaded (ForumTopicList list) {
    if (adapter != null && searchResults == null) {
      adapter.notifyDataSetChanged();
      getRecyclerView().post(this::checkLoadMore);
    }
    executeScheduledAnimation();
  }

  @Override
  public void onLoadMoreAvailable (ForumTopicList list) {
    if (adapter != null && searchResults == null) {
      checkLoadMore();
    }
  }

  @Override
  public void onTopicInserted (ForumTopicList list, int index) {
    if (adapter == null || searchResults != null) {
      return;
    }
    if (list.size() == 1) {
      adapter.notifyDataSetChanged();
    } else {
      int[] scroll = captureScroll();
      adapter.notifyItemInserted(index);
      restoreScroll(scroll, -1);
    }
  }

  @Override
  public void onTopicRemoved (ForumTopicList list, int index) {
    if (!selectedTopics.isEmpty()) {
      // deleted meanwhile (here or elsewhere): out of the selection
      final java.util.Set<Integer> present = new java.util.HashSet<>();
      for (TdApi.ForumTopic topic : selection()) {
        present.add(topic.info.forumTopicId);
      }
      if (selectedTopics.retainAll(present)) {
        onSelectionChanged();
      }
    }
    if (adapter == null || searchResults != null) {
      return;
    }
    if (list.size() == 0) {
      adapter.notifyDataSetChanged();
    } else {
      adapter.notifyItemRemoved(index);
    }
  }

  @Override
  public void onTopicMoved (ForumTopicList list, int fromIndex, int toIndex) {
    if (adapter == null || searchResults != null) {
      return;
    }
    int[] scroll = captureScroll();
    adapter.notifyItemMoved(fromIndex, toIndex);
    restoreScroll(scroll, fromIndex);
  }

  /**
   * Where the list is scrolled to before a row moves or comes in: {first visible position, its offset}, or null to
   * leave it to RecyclerView. RecyclerView keeps the first row on screen in place, so a row moving or coming in at the
   * top stayed above the screen, hidden, and moving that first row away scrolled the list along with it.
   */
  @androidx.annotation.Nullable
  private int[] captureScroll () {
    CustomRecyclerView recyclerView = getRecyclerView();
    if (dragging || recyclerView == null || recyclerView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE ||
      !(recyclerView.getLayoutManager() instanceof LinearLayoutManager)) {
      return null;
    }
    if (!recyclerView.canScrollVertically(-1)) {
      return new int[] {0, 0}; // at the top: stays at the top
    }
    if (recyclerView.hasPendingAdapterUpdates()) {
      return null; // the positions on screen are from before the changes still pending
    }
    LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
    int first = manager.findFirstVisibleItemPosition();
    View view = first != RecyclerView.NO_POSITION ? manager.findViewByPosition(first) : null;
    return view != null ? new int[] {first, manager.getDecoratedTop(view) - manager.getPaddingTop()} : null;
  }

  /** After the change: at the top, stays there; moving the first row on screen away, keeps the place. */
  private void restoreScroll (@androidx.annotation.Nullable int[] scroll, int movedFrom) {
    if (scroll == null) {
      return;
    }
    boolean atTop = scroll[0] == 0 && scroll[1] == 0;
    if (atTop || movedFrom == scroll[0]) {
      ((LinearLayoutManager) getRecyclerView().getLayoutManager()).scrollToPositionWithOffset(scroll[0], scroll[1]);
    }
  }

  @Override
  public void onTopicChanged (ForumTopicList list, int index) {
    if (adapter == null || searchResults != null) {
      return;
    }
    TdApi.ForumTopic topic = list.get(index);
    TGForumTopic row = rows.get(topic.info.forumTopicId);
    if (row != null) {
      row.setTopic(topic);
    }
    // By topic, not by position: right after a move the view at a position is still the row that was there.
    ForumTopicView view = findTopicView(topic.info.forumTopicId);
    if (view != null) {
      view.onTopicChanged();
    } else {
      adapter.notifyItemChanged(index);
    }
  }

  @androidx.annotation.Nullable
  private ForumTopicView findTopicView (int forumTopicId) {
    CustomRecyclerView recyclerView = getRecyclerView();
    if (recyclerView == null) {
      return null;
    }
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View child = recyclerView.getChildAt(i);
      if (child instanceof ForumTopicView) {
        TdApi.ForumTopic shown = ((ForumTopicView) child).getForumTopic();
        if (shown != null && shown.info.forumTopicId == forumTopicId) {
          return (ForumTopicView) child;
        }
      }
    }
    return null;
  }

  // Header

  @Override
  public void onChatHeaderClick () {
    tdlib.ui().openChatProfile(this, chat, null, null);
  }

  @Override
  protected void openMoreMenu () {
    IntList ids = new IntList(2);
    StringList titles = new StringList(2);
    if (NggramForums.canCreateTopics(tdlib, chat)) {
      ids.append(R.id.btn_nggramCreateTopic);
      titles.append(R.string.NggramNewTopic);
    }
    if (reorderMode || (NggramForums.canManageTopics(tdlib, chat.id) && list != null && list.pinnedTopicIds().length > 1)) {
      ids.append(R.id.btn_nggramReorderTopics);
      titles.append(reorderMode ? R.string.NggramReorderTopicsDone : R.string.NggramReorderTopics);
    }
    TdApi.Chat current = tdlib.chat(chat.id);
    if (current != null && (current.unreadCount > 0 || current.unreadMentionCount > 0 || current.unreadReactionCount > 0)) {
      ids.append(R.id.btn_nggramMarkAllTopicsRead);
      titles.append(R.string.NggramMarkAllTopicsRead);
    }
    if (com.dpkydv.nggram.chats.NggramCommunityController.communityOf(tdlib, chat) != 0) {
      ids.append(R.id.btn_nggramOpenCommunity);
      titles.append(R.string.NggramOpenCommunity);
    }
    if (com.dpkydv.nggram.export.NggramExport.canOffer(tdlib, chat)) {
      ids.append(R.id.btn_nggramExportChat); // the whole forum, like Telegram Desktop's export (a topic's ⋮ offers it alone)
      titles.append(R.string.NggramExportChat);
    }
    ids.append(R.id.btn_nggramTopicsLayout); // NGgram: Tabs or List for this user (as the group profile's Topics row)
    titles.append(R.string.NggramTopicsLayoutMenu);
    ids.append(R.id.btn_nggramViewAsMessages);
    titles.append(R.string.NggramViewAsMessages);
    showMore(ids.get(), titles.get(), 0);
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_nggramCreateTopic) {
      NggramForums.openTopicEditor(this, chat, null);
    } else if (id == R.id.btn_nggramOpenCommunity) {
      com.dpkydv.nggram.chats.NggramCommunityController.open(this, com.dpkydv.nggram.chats.NggramCommunityController.communityOf(tdlib, chat));
    } else if (id == R.id.btn_nggramMarkAllTopicsRead) {
      NggramForums.markAllTopicsAsRead(tdlib, chat.id);
    } else if (id == R.id.btn_nggramReorderTopics) {
      reorderMode = !reorderMode;
      if (reorderMode && !com.dpkydv.nggram.appearance.NggramSnackbar.show(Lang.getString(R.string.NggramReorderTopicsHint), android.widget.Toast.LENGTH_LONG)) {
        org.thunderdog.challegram.tool.UI.showToast(R.string.NggramReorderTopicsHint, android.widget.Toast.LENGTH_LONG);
      }
      nggramUpdateReorderChrome(true); // NGgram M3E
    } else if (id == R.id.btn_nggramExportChat) {
      com.dpkydv.nggram.export.NggramExport.prompt(this, chat.id, null);
    } else if (id == R.id.btn_nggramTopicsLayout) {
      NggramForums.promptTopicsView(this, chat, this::nggramReplaceWithTabs); // Tabs: the tabs take this list's place now
    } else if (id == R.id.btn_nggramViewAsMessages) {
      if (context().isNavigationBusy()) {
        return;
      }
      tdlib.ui().openChat(this, chat, new TdlibUi.ChatOpenParameters().keepStack().nggramSkipForumRouting().after(chatId -> {
        // Runs once the chat is pushed, before the slide: drop this list only after the chat has focus.
        if (tdlib.nggramIsBotForum(chat.id) || NggramForums.isOwnList(tdlib, chat)) {
          return; // List is kept on this phone: back leads to it again
        }
        tdlib.send(new TdApi.ToggleChatViewAsTopics(chat.id, false), tdlib.typedOkHandler());
        if (!isDestroyed()) {
          org.thunderdog.challegram.navigation.NavigationController nav = context().navigation();
          NggramForums.destroyWhenCovered(this, nav != null ? nav.getCurrentStackItem() : null);
        }
      }));
    }
  }

  // Rows

  @Override
  public void onClick (View v) {
    if (!(v instanceof ForumTopicView)) {
      return;
    }
    TdApi.ForumTopic topic = ((ForumTopicView) v).getForumTopic();
    if (topic != null && inSelectMode()) {
      toggleSelected(topic);
    } else if (topic != null) {
      NggramForums.openTopic(this, chat, topic);
    }
  }

  @Override
  public boolean onLongClick (View v) {
    if (!(v instanceof ForumTopicView)) {
      return false;
    }
    TdApi.ForumTopic topic = ((ForumTopicView) v).getForumTopic();
    if (topic == null || (reorderMode && topic.isPinned)) {
      // In reorder mode a long press on a pinned topic starts dragging it.
      return false;
    }
    if (inSelectMode()) {
      toggleSelected(topic);
      return true;
    }
    showTopicOptions(topic);
    return true;
  }

  // Pinned topics reordering

  private boolean reorderMode, reorderChanged;

  private class ReorderCallback extends ItemTouchHelper.Callback {
    private boolean isPinnedRow (RecyclerView.ViewHolder holder) {
      int position = holder.getBindingAdapterPosition();
      if (list == null || position < 0 || position >= list.size()) {
        return false;
      }
      TdApi.ForumTopic topic = list.get(position);
      // The hidden General stays first whether it is pinned or not, so it can't be dragged or dragged onto.
      return topic.isPinned && !topic.info.isHidden;
    }

    @Override
    public boolean isLongPressDragEnabled () {
      return reorderMode;
    }

    @Override
    public boolean isItemViewSwipeEnabled () {
      return false;
    }

    @Override
    public int getMovementFlags (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
      return reorderMode && searchResults == null && isPinnedRow(viewHolder) ? makeMovementFlags(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) : 0;
    }

    @Override
    public boolean onMove (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
      if (!isPinnedRow(target)) {
        return false;
      }
      boolean moved = list.movePinnedLocally(viewHolder.getBindingAdapterPosition(), target.getBindingAdapterPosition());
      reorderChanged |= moved;
      if (moved) {
        com.dpkydv.nggram.NggramHaptics.segmentTick(recyclerView); // a tick on each swap (both looks)
      }
      return moved;
    }

    @Override
    public void onSwiped (@NonNull RecyclerView.ViewHolder viewHolder, int direction) { }

    @Override
    public void onSelectedChanged (@androidx.annotation.Nullable RecyclerView.ViewHolder viewHolder, int actionState) {
      super.onSelectedChanged(viewHolder, actionState);
      if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
        setDragging(true);
        if (viewHolder != null && viewHolder.itemView instanceof ForumTopicView) {
          ((ForumTopicView) viewHolder.itemView).nggramSetDragging(true);
        }
      }
    }

    @Override
    public void clearView (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
      super.clearView(recyclerView, viewHolder);
      if (viewHolder.itemView instanceof ForumTopicView) {
        ((ForumTopicView) viewHolder.itemView).nggramSetDragging(false);
      }
      recyclerView.post(() -> setDragging(false)); // after the dropped row settles
      if (reorderChanged && list != null) {
        reorderChanged = false;
        final ForumTopicList targetList = list;
        final int[] pinnedIds = targetList.pinnedTopicIds();
        final int reorderVersion = targetList.localReorderVersion();
        // Not tied to this screen: the list stays cached after leaving it, so it must take the answer either way.
        tdlib.send(new TdApi.SetPinnedForumTopics(chat.id, pinnedIds), (ok, error) -> tdlib.ui().post(() -> {
          if (error != null) {
            org.thunderdog.challegram.tool.UI.showError(error);
            // The server kept its order: fetch it to undo the move.
            targetList.resyncFirstPage(true);
          } else {
            // The order the server accepted is the one shown; it sticks until the server says otherwise. A newer
            // drag (still on its way to the server) is left alone.
            targetList.setPinnedOrder(pinnedIds, reorderVersion);
          }
        }));
      }
    }
  }

  private void showTopicOptions (TdApi.ForumTopic topic) {
    // Select: not while searching (another app bar mode) or reordering
    NggramForums.showTopicOptions(this, chat, topic, false, reorderMode || inSearchMode() || searchResults != null ? null : () -> {
      if (!isDestroyed() && !inSearchMode() && !selectedTopics.contains(topic.info.forumTopicId)) {
        toggleSelected(topic);
      }
    });
  }

  @Override
  public void destroy () {
    super.destroy();
    cancelPendingSearch();
    org.thunderdog.challegram.unsorted.Settings.instance().removeChatListModeListener(chatListModeListener);
    stopModeFrames();
    for (TGForumTopic row : rows.values()) {
      row.statusHelper().detachFromAnyChat();
    }
    tdlib.listeners().unsubscribeFromChatUpdates(getArgumentsStrict().chat.id, mentionListener);
    if (requestsView != null) {
      tdlib.listeners().unsubscribeFromChatUpdates(getArgumentsStrict().chat.id, requestsListener);
      tdlib.settings().removeJoinRequestsDismissListener(requestsDismissListener);
      requestsView.performDestroy();
    }
    if (list != null) {
      // The list stays cached for the next visit.
      list.removeListener(this);
      list = null;
    }
    if (headerCell != null) {
      headerCell.performDestroy();
    }
  }

  // Adapter

  private static final int VIEW_TYPE_TOPIC = 0;
  private static final int VIEW_TYPE_LOADING = 1;
  private static final int VIEW_TYPE_EMPTY = 2;
  private static final int VIEW_TYPE_HEADER = 3, VIEW_TYPE_MEMBER = 4, VIEW_TYPE_MESSAGE = 5;

  private static class Holder extends RecyclerView.ViewHolder {
    Holder (View itemView) {
      super(itemView);
    }
  }

  private class TopicsAdapter extends RecyclerView.Adapter<Holder> {
    private boolean showLoading () {
      if (searchResults != null) {
        return messageSearch != null && messageSearch.isLoading();
      }
      return list == null || !list.isLoaded() || !list.isEndReached();
    }

    @Override
    public int getItemCount () {
      if (list == null) {
        return 0;
      }
      int count = visibleCount();
      if (showLoading()) {
        count++;
      } else if (count == 0) {
        count = 1;
      }
      return count;
    }

    @Override
    public long getItemId (int position) {
      if (list != null && position < visibleCount()) {
        if (searchResults != null) {
          SearchItem item = searchItems.get(position);
          switch (item.type) {
            case ITEM_TOPIC: return ((TdApi.ForumTopic) item.data).info.forumTopicId;
            case ITEM_MESSAGE: return 0x4000000000000000L ^ ((TdApi.Message) item.data).id;
            case ITEM_MEMBER: return 0x2000000000000000L ^ tgx.td.Td.getSenderId((TdApi.MessageSender) item.data);
            default: return -100 - item.type - position;
          }
        }
        return visibleTopic(position).info.forumTopicId;
      }
      // Footer rows (loading or empty state) never collide with topic ids, which are positive.
      return -1 - getItemViewType(position);
    }

    @Override
    public int getItemViewType (int position) {
      if (list != null && position < visibleCount()) {
        switch (visibleType(position)) {
          case ITEM_HEADER: case ITEM_FILTER: return VIEW_TYPE_HEADER;
          case ITEM_MEMBER: return VIEW_TYPE_MEMBER;
          case ITEM_MESSAGE: return VIEW_TYPE_MESSAGE;
          default: return VIEW_TYPE_TOPIC;
        }
      }
      return showLoading() ? VIEW_TYPE_LOADING : VIEW_TYPE_EMPTY;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
      Context context = parent.getContext();
      switch (viewType) {
        case VIEW_TYPE_HEADER: {
          TextView view = NggramTopicMessageSearch.createHeader(context);
          view.setOnClickListener(v -> setSearchSender(null)); // only the "From" filter is clickable: clears it
          return new Holder(view);
        }
        case VIEW_TYPE_MEMBER: {
          NggramTopicMessageSearch.MemberRow view = new NggramTopicMessageSearch.MemberRow(context);
          view.setOnClickListener(v -> {
            TdApi.MessageSender sender = ((NggramTopicMessageSearch.MemberRow) v).sender;
            if (sender != null) {
              setSearchSender(sender);
            }
          });
          return new Holder(view);
        }
        case VIEW_TYPE_MESSAGE: {
          NggramTopicMessageSearch.MessageRow view = new NggramTopicMessageSearch.MessageRow(context);
          view.setOnClickListener(v -> {
            TdApi.Message message = ((NggramTopicMessageSearch.MessageRow) v).message;
            if (message != null && messageSearch != null) {
              messageSearch.open(ForumTopicsController.this, message);
            }
          });
          return new Holder(view);
        }
        case VIEW_TYPE_TOPIC: {
          ForumTopicView view = new ForumTopicView(context, tdlib);
          view.setOnClickListener(ForumTopicsController.this);
          view.setOnLongClickListener(ForumTopicsController.this);
          addThemeInvalidateListener(view);
          return new Holder(view);
        }
        case VIEW_TYPE_LOADING: {
          if (NggramExpressive.isEnabled()) {
            // NGgram M3E: the loading indicator, contained and centred while there are no topics yet, plain as the footer
            NggramListStateView view = new NggramListStateView(context);
            view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return new Holder(view);
          }
          FrameLayout frame = new FrameLayout(context);
          frame.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(56f)));
          ProgressComponentView progress = new ProgressComponentView(context);
          progress.initMedium(1f);
          frame.addView(progress, new FrameLayout.LayoutParams(Screen.dp(40f), Screen.dp(40f), Gravity.CENTER));
          return new Holder(frame);
        }
        case VIEW_TYPE_EMPTY:
        default: {
          if (NggramExpressive.isEnabled()) {
            // NGgram M3E: the empty state of shared media (icon on a soft burst, headline, supporting text), centred
            NggramListStateView view = new NggramListStateView(context);
            view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            return new Holder(view);
          }
          TextView text = new TextView(context);
          text.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(120f)));
          text.setGravity(Gravity.CENTER);
          text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
          text.setTextColor(Theme.textDecentColor());
          addThemeTextDecentColorListener(text);
          text.setText(Lang.getString(R.string.NggramNoTopics));
          return new Holder(text);
        }
      }
    }

    @Override
    public void onBindViewHolder (@NonNull Holder holder, int position) {
      if (holder.itemView instanceof NggramTopicMessageSearch.MessageRow) {
        TdApi.Message message = (TdApi.Message) searchItems.get(position).data;
        ((NggramTopicMessageSearch.MessageRow) holder.itemView).bind(tdlib, message, messageSearch != null ? messageSearch.topicOf(message) : null);
        return;
      }
      if (holder.itemView instanceof NggramTopicMessageSearch.MemberRow) {
        ((NggramTopicMessageSearch.MemberRow) holder.itemView).bind(tdlib, (TdApi.MessageSender) searchItems.get(position).data);
        return;
      }
      if (holder.getItemViewType() == VIEW_TYPE_HEADER) {
        SearchItem item = searchItems.get(position);
        if (item.type == ITEM_FILTER) {
          NggramTopicMessageSearch.bindHeader((TextView) holder.itemView, Lang.getString(R.string.NggramTopicSearchFilter, tdlib.senderName((TdApi.MessageSender) item.data)), true);
        } else {
          NggramTopicMessageSearch.bindHeader((TextView) holder.itemView, (String) item.data, false);
        }
        return;
      }
      if (holder.itemView instanceof ForumTopicView) {
        TdApi.ForumTopic topic = visibleTopic(position);
        ((ForumTopicView) holder.itemView).setTopic(rowFor(topic));
        ((ForumTopicView) holder.itemView).nggramSetReorderHandle(nggramShowsHandle(topic), false); // NGgram M3E
        ((ForumTopicView) holder.itemView).nggramSetSelected(selectedTopics.contains(topic.info.forumTopicId), false);
      } else if (holder.itemView instanceof NggramListStateView) {
        NggramListStateView view = (NggramListStateView) holder.itemView;
        boolean alone = visibleCount() == 0;
        if (holder.getItemViewType() == VIEW_TYPE_LOADING) {
          view.setLoading(alone, alone ? 38f : 32f);
        } else if (searchResults != null) {
          view.setEmpty(R.drawable.baseline_search_96, Lang.getString(R.string.NoResultsToShow), Lang.getString(R.string.NoResultsToShowDesc));
        } else {
          view.setEmpty(R.drawable.baseline_forum_96, Lang.getString(R.string.NggramNoTopics), Lang.getString(R.string.NggramNoTopicsHint));
        }
        int height = alone ? ViewGroup.LayoutParams.MATCH_PARENT : Screen.dp(56f);
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null && params.height != height) {
          params.height = height;
          view.setLayoutParams(params);
        }
      }
    }

    @Override
    public void onViewAttachedToWindow (@NonNull Holder holder) {
      if (holder.itemView instanceof ForumTopicView) {
        ((ForumTopicView) holder.itemView).attach();
      }
    }

    @Override
    public void onViewDetachedFromWindow (@NonNull Holder holder) {
      if (holder.itemView instanceof ForumTopicView) {
        ((ForumTopicView) holder.itemView).detach();
      }
    }

    @Override
    public void onViewRecycled (@NonNull Holder holder) {
      if (holder.itemView instanceof ForumTopicView) {
        ((ForumTopicView) holder.itemView).setTopic(null);
      }
    }
  }
}
