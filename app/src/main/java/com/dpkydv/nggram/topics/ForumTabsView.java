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
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.emoji.AnimatedEmojiDrawable;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.util.text.Counter;

import me.vkryl.core.ColorUtils;

/**
 * Strip of topic tabs in a forum that uses the tabs layout: a switch between top and side placement, "All", one tab
 * per topic and "+" to create one. Horizontal above the messages, or vertical along their side. Tapping a tab
 * switches the chat to that topic in place.
 */
public final class ForumTabsView extends RecyclerView implements ForumTopicList.Listener {
  public interface Callback {
    /** @param tab forum topic id, or {@link NggramForums#TAB_ALL} */
    void onTabSelected (int tab);
    void onTabLongPressed (TdApi.ForumTopic topic);
    void onCreateTopicRequested ();
    void onTogglePlacementRequested ();
  }

  private static final int TYPE_TOGGLE = 0, TYPE_ALL = 1, TYPE_TOPIC = 2, TYPE_ADD = 3;
  /** Items before the first topic: the placement switch and "All". */
  private static final int TOPICS_OFFSET = 2;

  public static int getBarHeight () {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return Screen.dp(NggramM3TopicTabs.BAR_HEIGHT_DP); // NGgram: Material 3 tabs, 48dp touch targets
    }
    return Screen.dp(44f);
  }

  public static int getSideWidth () {
    return Screen.dp(72f);
  }

  private final Tdlib tdlib;
  private final ViewController<?> parent;
  private final boolean vertical;
  private final Adapter adapter;
  private final LinearLayoutManager manager;
  @Nullable private Callback callback;
  @Nullable private ForumTopicList list;
  private long chatId;
  private int selectedTab = NggramForums.TAB_ALL;
  private boolean canCreate;
  /** NGgram: the Material 3 Expressive pill, fades and scroll spring; null with Expressive design off. */
  @Nullable private NggramM3TopicTabs nggramLook;
  private int nggramSelectedCache = -1;

  public ForumTabsView (Context context, Tdlib tdlib, ViewController<?> parent, boolean vertical) {
    super(context);
    this.tdlib = tdlib;
    this.parent = parent;
    this.vertical = vertical;
    setLayoutManager(manager = new LinearLayoutManager(context, vertical ? LinearLayoutManager.VERTICAL : LinearLayoutManager.HORIZONTAL, !vertical && Lang.rtl()));
    setItemAnimator(null);
    setHasFixedSize(true);
    setOverScrollMode(OVER_SCROLL_NEVER);
    setHorizontalScrollBarEnabled(false);
    setVerticalScrollBarEnabled(false);
    setClipToPadding(false);
    if (vertical) {
      setPadding(0, Screen.dp(4f), 0, Screen.dp(8f));
    } else if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      setPadding(Screen.dp(4f), 0, Screen.dp(4f), 0); // NGgram: the 48dp icon buttons put their icons 16dp from the edges
    } else {
      setPadding(Screen.dp(4f), 0, Screen.dp(6f), 0);
    }
    setAdapter(adapter = new Adapter());
    ViewSupport.setThemedBackground(this, com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? ColorId.background : ColorId.filling, parent); // NGgram: Expressive tabs sit on the page layer
    addOnScrollListener(new OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        checkLoadMore();
      }
    });
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive, as the chat list's folder tabs (see NggramM3TopicTabs)
      nggramLook = new NggramM3TopicTabs(this, manager, vertical, this::nggramSelectedPosition);
    }
  }

  /**
   * NGgram M3E: the strip is painted in the app bar's colour of the moment ({@code source}: MessagesController's, the
   * selection and search fades included) instead of its own surfaceContainer, so it never shows as a band between the
   * selection app bar and the card backing below it. On top, the strip has no fill of its own (the bar stack's backing,
   * drawn in that colour, shows through); along the side it fills itself from {@code source}. Its edge fades take the
   * same colour. Call {@link #nggramInvalidateAppBarColor()} when that colour changes. Nothing with Expressive design off.
   */
  public void nggramSetAppBarColor (@Nullable com.dpkydv.nggram.appearance.NggramM3Chat.ColorSource source) {
    if (nggramLook == null) {
      return;
    }
    nggramLook.setFadeColor(source);
    if (source == null) {
      ViewSupport.setThemedBackground(this, ColorId.background, null);
    } else if (vertical) {
      setBackground(new NggramAppBarFill(source));
    } else {
      setBackground(null);
    }
    invalidate();
  }

  // NGgram: the strip on top sits in a bar with round ends (the bar stack draws it): the edge fades and a tab scrolled
  // half out were cut square there, and the fades filled the bar's corners
  private @Nullable android.graphics.Path nggramBarShape;
  private int nggramBarShapeWidth, nggramBarShapeHeight;

  @Override
  public void draw (Canvas c) {
    final int width = getWidth(), height = getHeight();
    // Glass (Frosted bars): the tabs fade out at the ends, in a layer of their own. Asked first: as one of the cards the
    // strip has a background (its state layer), and is clipped by its outline
    final boolean inLayer = nggramLook != null && !vertical && width > 0 && height > 0 && nggramLook.fadesInLayer();
    if (nggramLook == null || vertical || getBackground() != null || width <= 0 || height <= 0) {
      final int layer = inLayer ? c.saveLayer(0f, 0f, width, height, null) : -1;
      super.draw(c);
      if (inLayer) {
        c.restoreToCount(layer);
      }
      return;
    }
    if (nggramBarShape == null || nggramBarShapeWidth != width || nggramBarShapeHeight != height) {
      nggramBarShapeWidth = width;
      nggramBarShapeHeight = height;
      if (nggramBarShape == null) {
        nggramBarShape = new android.graphics.Path();
      }
      nggramBarShape.rewind();
      nggramBarShape.addRoundRect(new RectF(0f, 0f, width, height), height / 2f, height / 2f, android.graphics.Path.Direction.CW);
    }
    final int saveCount = c.save();
    c.clipPath(nggramBarShape);
    if (inLayer) {
      c.saveLayer(0f, 0f, width, height, null);
    }
    super.draw(c);
    c.restoreToCount(saveCount);
  }

  private int nggramBottomInset;
  private boolean nggramFloating;

  /**
   * NGgram: the side strip as a floating card (narrow windows, MessagesController.nggramApplyRailLayout): rounded at every
   * corner, its tabs and fades clipped to that shape, on the chat's background. Off: the full-height column.
   */
  public void nggramSetFloating (boolean floating) {
    if (!vertical || nggramFloating == floating) {
      return;
    }
    nggramFloating = floating;
    if (floating) {
      final float radius = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_L_INC);
      setOutlineProvider(new android.view.ViewOutlineProvider() {
        @Override
        public void getOutline (View view, android.graphics.Outline outline) {
          outline.setRoundRect(0, 0, view.getWidth(), Math.max(0, view.getHeight() - nggramBottomCut), radius);
        }
      });
      setClipToOutline(true);
    } else {
      setClipToOutline(false);
      setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
    }
    invalidateOutline();
    invalidate();
  }

  /**
   * NGgram: the side strip is a full-height column down to the bottom of the chat (the composer sits beside it), so its
   * last tabs scroll clear of the navigation bar or the keyboard by this much.
   */
  public void nggramSetBottomInset (int inset) {
    if (vertical && nggramBottomInset != inset) {
      nggramBottomInset = inset;
      setPadding(getPaddingLeft(), getPaddingTop(), getPaddingRight(), Screen.dp(8f) + inset + nggramBottomCut);
    }
  }

  // NGgram: the floating card ends above what slides in over the composer's top (the reply or edit preview, attached
  // files, the Undo send bar), so their start (the reply's X) isn't covered. Each step of their slide only reshapes the
  // card (its outline) and lets touches there through; the tabs' scroll room follows once the slide rests.
  private int nggramBottomCut;
  private final Runnable nggramApplyCutPadding = () -> setPadding(getPaddingLeft(), getPaddingTop(), getPaddingRight(), Screen.dp(8f) + nggramBottomInset + nggramBottomCut);

  public void nggramSetBottomCut (int cut) {
    if (!vertical || nggramBottomCut == cut) {
      return;
    }
    nggramBottomCut = cut;
    invalidateOutline();
    invalidate();
    removeCallbacks(nggramApplyCutPadding);
    postDelayed(nggramApplyCutPadding, 48);
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    if (nggramBottomCut > 0 && e.getActionMasked() == MotionEvent.ACTION_DOWN && e.getY() >= getHeight() - nggramBottomCut) {
      return false; // under the cut: the bar there takes it
    }
    return super.dispatchTouchEvent(e);
  }

  /** NGgram M3E: redraws the fill and the fades in the app bar's current colour (see {@link #nggramSetAppBarColor}). */
  public void nggramInvalidateAppBarColor () {
    if (nggramLook != null) {
      invalidate();
    }
  }

  /** NGgram M3E: the side strip's fill, read from its colour source on every draw (no allocation). */
  private static final class NggramAppBarFill extends Drawable {
    private final com.dpkydv.nggram.appearance.NggramM3Chat.ColorSource source;
    private final Paint paint = new Paint();

    NggramAppBarFill (com.dpkydv.nggram.appearance.NggramM3Chat.ColorSource source) {
      this.source = source;
    }

    @Override
    public void draw (@NonNull Canvas c) {
      paint.setColor(source.color());
      c.drawRect(getBounds(), paint);
    }

    @Override
    public void setAlpha (int alpha) { }

    @Override
    public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity () {
      return android.graphics.PixelFormat.TRANSLUCENT;
    }
  }

  /** NGgram: {@link #positionOf} of the selected tab, checked in O(1) on every frame, searched only when topics moved. */
  private int nggramSelectedPosition () {
    if (selectedTab == NggramForums.TAB_ALL) {
      return 1;
    }
    int position = nggramSelectedCache;
    int index = position - TOPICS_OFFSET;
    if (list != null && index >= 0 && index < list.size() && list.get(index).info.forumTopicId == selectedTab) {
      return position;
    }
    return nggramSelectedCache = positionOf(selectedTab);
  }

  public void setCallback (@Nullable Callback callback) {
    this.callback = callback;
  }

  /** Binds the strip to a forum and selects a tab. */
  public void setChat (TdApi.Chat chat, int selectedTab) {
    boolean canCreate = NggramForums.canCreateTopics(tdlib, chat);
    if (this.chatId != chat.id || list == null) {
      if (list != null) {
        list.removeListener(this);
      }
      this.chatId = chat.id;
      this.canCreate = canCreate;
      this.selectedTab = selectedTab;
      if (nggramLook != null) {
        nggramLook.reset();
      }
      list = ForumTopicList.obtain(tdlib, chat.id);
      list.addListener(this);
      if (!list.isLoaded()) {
        list.loadMore();
      } else {
        // A cached list may be stale (updates don't carry order or last messages): fetch its first page again.
        resyncWhenFocused(list);
      }
      adapter.notifyDataSetChanged();
      scrollToSelected(false);
    } else {
      if (this.canCreate != canCreate) {
        this.canCreate = canCreate;
        adapter.notifyDataSetChanged();
      }
      setSelectedTab(selectedTab);
    }
  }

  /**
   * Frame drops: the first page of a cached list is fetched again once the chat screen has focus (at once when it has),
   * not while the chat slides in: the page would reorder and rebind the strip inside the sliding screen's layer, which
   * then re-renders on every frame. The strip shows the cached list meanwhile.
   */
  @Nullable private ForumTopicList resyncPending;

  private void resyncWhenFocused (ForumTopicList list) {
    if (parent.isFocused()) {
      resyncPending = null;
      list.resyncFirstPage();
      return;
    }
    final boolean listening = resyncPending != null;
    resyncPending = list;
    if (!listening) {
      parent.addOneShotFocusListener(() -> {
        ForumTopicList pending = resyncPending;
        resyncPending = null;
        if (pending != null && pending == this.list) {
          pending.resyncFirstPage();
        }
      });
    }
  }

  public void setSelectedTab (int tab) {
    if (this.selectedTab == tab) {
      return;
    }
    int oldPosition = positionOf(this.selectedTab);
    this.selectedTab = tab;
    if (nggramLook != null) {
      nggramLook.moveSelection(oldPosition, positionOf(tab)); // NGgram: the pill springs over from the old tab
    }
    if (oldPosition != -1) {
      adapter.notifyItemChanged(oldPosition);
    }
    int newPosition = positionOf(tab);
    if (newPosition != -1) {
      adapter.notifyItemChanged(newPosition);
    }
    scrollToSelected(true);
  }

  public int getSelectedTab () {
    return selectedTab;
  }

  @Nullable
  public TdApi.ForumTopic findTopic (int forumTopicId) {
    return list != null ? list.find(forumTopicId) : null;
  }

  private void scrollToSelected (boolean smooth) {
    int position = positionOf(selectedTab);
    if (position == -1) {
      return;
    }
    if (smooth && nggramLook != null && nggramLook.scrollToCenter(position)) {
      return; // NGgram: the picked tab springs to the middle
    }
    int first = manager.findFirstCompletelyVisibleItemPosition();
    int last = manager.findLastCompletelyVisibleItemPosition();
    if (first != NO_POSITION && position >= first && position <= last) {
      return;
    }
    if (smooth) {
      smoothScrollToPosition(position);
    } else {
      manager.scrollToPositionWithOffset(position, Screen.dp(24f));
    }
  }

  private int positionOf (int tab) {
    if (tab == NggramForums.TAB_ALL) {
      return 1;
    }
    int index = list != null ? list.indexOf(tab) : -1;
    return index != -1 ? index + TOPICS_OFFSET : -1;
  }

  private int topicCount () {
    return list != null ? list.size() : 0;
  }

  private void checkLoadMore () {
    if (list != null && list.canLoadMore()) {
      int last = manager.findLastVisibleItemPosition();
      if (last != NO_POSITION && last >= topicCount() - 5) {
        list.loadMore();
      }
    }
  }

  public void performDestroy () {
    resyncPending = null; // a resync that waited for focus belongs to the list that goes
    if (list != null) {
      // The list stays cached for the next visit.
      list.removeListener(this);
      list = null;
    }
    chatId = 0;
    if (nggramLook != null) {
      nggramLook.reset();
    }
    for (int i = 0; i < getChildCount(); i++) {
      View view = getChildAt(i);
      if (view instanceof TabView) {
        ((TabView) view).performDestroy();
      }
    }
  }

  // ForumTopicList.Listener

  @Override
  public void onTopicsLoaded (ForumTopicList list) {
    adapter.notifyDataSetChanged();
    scrollToSelected(false);
  }

  @Override
  public void onTopicInserted (ForumTopicList list, int index) {
    adapter.notifyItemInserted(index + TOPICS_OFFSET);
  }

  @Override
  public void onTopicRemoved (ForumTopicList list, int index) {
    adapter.notifyItemRemoved(index + TOPICS_OFFSET);
  }

  @Override
  public void onTopicMoved (ForumTopicList list, int fromIndex, int toIndex) {
    adapter.notifyItemMoved(fromIndex + TOPICS_OFFSET, toIndex + TOPICS_OFFSET);
    adapter.notifyItemChanged(toIndex + TOPICS_OFFSET);
  }

  @Override
  public void onTopicChanged (ForumTopicList list, int index) {
    adapter.notifyItemChanged(index + TOPICS_OFFSET);
  }

  @Override
  public void onLoadMoreAvailable (ForumTopicList list) {
    checkLoadMore(); // the next page failed or had to wait: try again without a scroll
  }

  // Adapter

  private static final class Holder extends ViewHolder {
    Holder (View itemView) {
      super(itemView);
    }
  }

  private final class Adapter extends RecyclerView.Adapter<Holder> {
    Adapter () {
      setHasStableIds(true);
    }

    @Override
    public int getItemCount () {
      return TOPICS_OFFSET + topicCount() + (canCreate ? 1 : 0);
    }

    @Override
    public int getItemViewType (int position) {
      if (position == 0) {
        return TYPE_TOGGLE;
      }
      if (position == 1) {
        return TYPE_ALL;
      }
      return position < TOPICS_OFFSET + topicCount() ? TYPE_TOPIC : TYPE_ADD;
    }

    @Override
    public long getItemId (int position) {
      switch (getItemViewType(position)) {
        case TYPE_TOGGLE:
          return -3;
        case TYPE_ALL:
          return -1;
        case TYPE_ADD:
          return -2;
        default:
          return list.get(position - TOPICS_OFFSET).info.forumTopicId;
      }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder (@NonNull ViewGroup parentView, int viewType) {
      TabView view = new TabView(getContext(), tdlib, vertical);
      view.setLayoutParams(vertical ?
        new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) :
        new RecyclerView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, getBarHeight()));
      if (nggramLook != null) {
        // NGgram: Material 3 Expressive: the placement switch and "+" are standard icon buttons (corners spring on
        // press), a tab presses in its pill
        if (viewType == TYPE_TOGGLE || viewType == TYPE_ADD) {
          com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(view);
          view.setContentDescription(Lang.getString(viewType == TYPE_ADD ? R.string.NggramNewTopic : vertical ? R.string.NggramM3TopicTabsOnTop : R.string.NggramM3TopicTabsOnSide));
        } else {
          view.setBackground(NggramM3TopicTabs.tabBackground(vertical));
        }
      } else {
        RippleSupport.setTransparentSelector(view);
      }
      parent.addThemeInvalidateListener(view);
      view.setOnClickListener(v -> {
        TabView tab = (TabView) v;
        if (callback == null) {
          return;
        }
        switch (tab.type) {
          case TYPE_TOGGLE:
            callback.onTogglePlacementRequested();
            break;
          case TYPE_ADD:
            callback.onCreateTopicRequested();
            break;
          default: {
            int id = tab.topic != null ? tab.topic.info.forumTopicId : NggramForums.TAB_ALL;
            setSelectedTab(id);
            callback.onTabSelected(id);
            break;
          }
        }
      });
      view.setOnLongClickListener(v -> {
        TabView tab = (TabView) v;
        if (callback != null && tab.topic != null) {
          callback.onTabLongPressed(tab.topic);
          return true;
        }
        return false;
      });
      return new Holder(view);
    }

    @Override
    public void onBindViewHolder (@NonNull Holder holder, int position) {
      TabView view = (TabView) holder.itemView;
      int type = getItemViewType(position);
      TdApi.ForumTopic topic = type == TYPE_TOPIC ? list.get(position - TOPICS_OFFSET) : null;
      boolean selected = type == TYPE_ALL ? selectedTab == NggramForums.TAB_ALL : topic != null && topic.info.forumTopicId == selectedTab;
      view.bind(type, topic, chatId, selected);
    }

    @Override
    public void onViewAttachedToWindow (@NonNull Holder holder) {
      ((TabView) holder.itemView).attach();
    }

    @Override
    public void onViewDetachedFromWindow (@NonNull Holder holder) {
      ((TabView) holder.itemView).detach();
    }
  }

  // Tab

  private static final class TabView extends View implements Counter.Callback {
    private static final float MAX_TITLE_WIDTH_DP = 150f;
    private static TextPaint sideTitlePaint;

    private final Tdlib tdlib;
    private final boolean vertical;
    private final Counter counter;
    private int type = -1;
    @Nullable private TdApi.ForumTopic topic;
    private boolean selected;

    private String title = "";
    private String displayTitle = "";
    /** Side tabs: the title in up to two centered lines. */
    private String line1 = "", line2 = "";
    private float titleWidth;
    @Nullable private ForumTopicIconDrawable bubble;
    @Nullable private AnimatedEmojiDrawable emoji;
    private long emojiId;
    private boolean isAttached;

    TabView (Context context, Tdlib tdlib, boolean vertical) {
      super(context);
      this.tdlib = tdlib;
      this.vertical = vertical;
      this.counter = new Counter.Builder().textSize(11f).callback((Counter.Callback) this).build();
    }

    // NGgram: Material 3 Expressive tab (see NggramM3TopicTabs): the label color springs (effects fast) between
    // onSurfaceVariant and onSecondaryContainer (rail: onSurface) as the pill moves, the unread count is an M3 badge.
    private final boolean nggram = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    @Nullable private com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramSelection;
    private long nggramBoundKey = Long.MIN_VALUE;
    private int nggramBadgeCount = -1;
    private boolean nggramBadgeMuted;
    private String nggramBadgeText = "";
    private float nggramBadgeTextWidth;

    /** NGgram: Expressive tab label: ON_SECONDARY_CONTAINER on the selected pill, ON_SURFACE_VARIANT otherwise. */
    private static int nggramLabelColor (boolean selected) {
      return com.dpkydv.nggram.appearance.NggramExpressive.color(selected ? com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER : com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
    }

    private static TextPaint titlePaint (boolean selected) {
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        TextPaint paint = NggramM3TopicTabs.labelPaint(); // labelLarge, as the folder tabs
        paint.setColor(nggramLabelColor(selected));
        return paint;
      }
      return Paints.getBoldPaint14(false, Theme.getColor(selected ? ColorId.textNeutral : ColorId.textLight));
    }

    private static TextPaint sideTitlePaint (boolean selected) {
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        TextPaint paint = NggramM3TopicTabs.railLabelPaint(); // labelMedium, as a navigation rail
        paint.setColor(nggramLabelColor(selected));
        return paint;
      }
      if (sideTitlePaint == null) {
        sideTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        sideTitlePaint.setTypeface(Fonts.getRobotoMedium());
      }
      sideTitlePaint.setTextSize(Screen.dp(11f));
      sideTitlePaint.setColor(Theme.getColor(selected ? ColorId.textNeutral : ColorId.textLight));
      return sideTitlePaint;
    }

    void bind (int type, @Nullable TdApi.ForumTopic topic, long chatId, boolean selected) {
      this.type = type;
      this.topic = topic;
      this.selected = selected;
      String title;
      switch (type) {
        case TYPE_ALL:
          title = Lang.getString(R.string.NggramTabAll);
          break;
        case TYPE_TOPIC:
          title = NggramForums.topicTitle(topic.info);
          break;
        default:
          title = "";
          break;
      }
      if (!title.equals(this.title)) {
        this.title = title;
        layoutTitle();
      }
      if (topic != null) {
        bubble = new ForumTopicIconDrawable(topic.info);
        setEmoji(topic.info.icon != null ? topic.info.icon.customEmojiId : 0);
        counter.setCount(topic.unreadCount, NggramForums.isTopicMuted(tdlib, chatId, topic), false);
      } else {
        bubble = null;
        setEmoji(0);
        counter.setCount(0, false, false);
      }
      if (nggram) {
        nggramBind(type, topic, chatId, selected);
      }
      requestLayout();
      invalidate();
    }

    /** NGgram: what the badge was last built from, so it can be built again once the topic's newest reaction is known. */
    private int nggramBadgeType;
    private @Nullable TdApi.ForumTopic nggramBadgeTopic;
    private long nggramBadgeChatId;
    private final Runnable nggramBadgeReload = () -> {
      if (nggramBadgeTopic != null) {
        nggramBind(nggramBadgeType, nggramBadgeTopic, nggramBadgeChatId, isSelected());
        requestLayout(); // the badge may be wider
        invalidate();
      }
    };

    /** NGgram: the selection spring (animated when the same tab is rebound) and the badge text. */
    private void nggramBind (int type, @Nullable TdApi.ForumTopic topic, long chatId, boolean selected) {
      long key = topic != null ? topic.info.forumTopicId : -1L - type;
      float target = selected ? 1f : 0f;
      if (nggramSelection == null) {
        nggramSelection = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST, target, (s, value) -> invalidate());
      } else if (key == nggramBoundKey) {
        nggramSelection.animateTo(target);
      } else {
        nggramSelection.setValue(target);
      }
      nggramBoundKey = key;
      setSelected(selected); // the pill state layer turns onSecondaryContainer (NggramM3TopicTabs.tabBackground)
      int count = topic != null ? Math.max(0, topic.unreadCount) : 0;
      // NGgram: the topic's unread mention (@) and unread reactions to the user's messages (♥) before the count, as the
      // chat list and the topic list show them ("♥ 3", "@", "@♥ 12")
      final boolean mention = topic != null && topic.unreadMentionCount > 0;
      final boolean reaction = topic != null && topic.unreadReactionCount > 0;
      nggramBadgeType = type;
      nggramBadgeTopic = topic;
      nggramBadgeChatId = chatId;
      // The newest unread reaction itself when known (NggramUnreadReaction), the heart until then
      // (asked at 0 too, so a read reaction is forgotten and the next one is looked up)
      final String reactionMark = topic != null ? com.dpkydv.nggram.chats.NggramUnreadReaction.emoji(tdlib, chatId, topic.info.forumTopicId, topic.unreadReactionCount, nggramBadgeReload) : null;
      String marks = (mention ? "@" : "") + (reaction ? (reactionMark != null ? reactionMark : "\u2665") : "");
      String text = count > 0 ? (marks.isEmpty() ? Strings.buildCounter(count) : marks + " " + Strings.buildCounter(count)) : marks;
      if (count != nggramBadgeCount || !text.equals(nggramBadgeText)) {
        nggramBadgeCount = count;
        nggramBadgeText = text;
        nggramBadgeTextWidth = NggramM3TopicTabs.badgeTextWidth(nggramBadgeText);
      }
      // A mention stands out even in a muted topic, as in the chat list
      nggramBadgeMuted = !mention && !text.isEmpty() && NggramForums.isTopicMuted(tdlib, chatId, topic);
      if (type == TYPE_ALL || type == TYPE_TOPIC) {
        setContentDescription(title);
      }
    }

    private float nggramSelectionFactor () {
      return nggramSelection != null ? Math.max(0f, Math.min(1f, nggramSelection.getValue())) : selected ? 1f : 0f;
    }

    private void layoutTitle () {
      if (vertical) {
        TextPaint paint = sideTitlePaint(false);
        int maxWidth = getSideWidth() - Screen.dp(8f);
        int fit = paint.breakText(title, true, maxWidth, null);
        if (fit >= title.length()) {
          line1 = title;
          line2 = "";
        } else {
          // NGgram: two lines break between words, or after a slash or dash ("Media/" "Music/Vi…"); a word too long
          // for the rail stays on one line with an ellipsis instead of being cut in the middle ("Suggestio" "ns")
          int cut = title.lastIndexOf(' ', fit);
          for (char c : new char[] {'/', '-', '_', '|', '&'}) {
            int i = title.lastIndexOf(c, fit - 1);
            if (i >= 0 && i + 1 > cut && i + 1 < title.length()) {
              cut = i + 1;
            }
          }
          if (cut > 0) {
            line1 = title.substring(0, cut).trim();
            line2 = TextUtils.ellipsize(title.substring(cut).trim(), paint, maxWidth, TextUtils.TruncateAt.END).toString();
          } else {
            line1 = TextUtils.ellipsize(title, paint, maxWidth, TextUtils.TruncateAt.END).toString();
            line2 = "";
          }
        }
      } else {
        displayTitle = TextUtils.ellipsize(title, titlePaint(false), Screen.dp(MAX_TITLE_WIDTH_DP), TextUtils.TruncateAt.END).toString();
        titleWidth = displayTitle.isEmpty() ? 0 : titlePaint(false).measureText(displayTitle);
      }
    }

    private void setEmoji (long customEmojiId) {
      if (emojiId == customEmojiId) {
        return;
      }
      emojiId = customEmojiId;
      if (emoji != null) {
        emoji.detach();
        emoji.performDestroy();
        emoji = null;
      }
      if (customEmojiId == 0) {
        return;
      }
      tdlib.emoji().findOrRequest(customEmojiId, (entry, inPlace) -> {
        Runnable act = () -> {
          if (emojiId != customEmojiId || emoji != null || entry.value == null) {
            return;
          }
          AnimatedEmojiDrawable drawable = new AnimatedEmojiDrawable(this);
          drawable.setSticker(new TGStickerObj(tdlib, entry.value, null, entry.value.fullType), false);
          if (isAttached) {
            drawable.attach();
          }
          emoji = drawable;
          invalidate();
        };
        if (inPlace) {
          act.run();
        } else {
          tdlib.ui().post(act);
        }
      });
    }

    void attach () {
      isAttached = true;
      if (emoji != null) {
        emoji.attach();
      }
    }

    void detach () {
      isAttached = false;
      if (emoji != null) {
        emoji.detach();
      }
    }

    void performDestroy () {
      if (emoji != null) {
        emoji.performDestroy();
        emoji = null;
      }
      emojiId = 0;
    }

    private static int horizontalPadding () {
      return Screen.dp(12f);
    }

    private static int gap () {
      return Screen.dp(6f);
    }

    private int counterWidth () {
      return (int) counter.getScaledWidth(0);
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      if (nggram) {
        nggramMeasure(widthMeasureSpec, heightMeasureSpec);
        return;
      }
      if (vertical) {
        int height;
        switch (type) {
          case TYPE_TOGGLE:
            height = Screen.dp(44f);
            break;
          case TYPE_ADD:
            height = Screen.dp(52f);
            break;
          default:
            height = Screen.dp(8f) + Screen.dp(30f) + Screen.dp(5f) + Screen.dp(13f) * (line2.isEmpty() ? 1 : 2) + Screen.dp(8f);
            break;
        }
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height);
        return;
      }
      int width = horizontalPadding() * 2;
      if (type == TYPE_ADD || type == TYPE_TOGGLE) {
        width = Screen.dp(type == TYPE_TOGGLE ? 40f : 48f);
      } else {
        if (topic != null) {
          width += Screen.dp(20f) + gap();
        }
        width += (int) Math.ceil(titleWidth);
        int counterWidth = counterWidth();
        if (counterWidth > 0) {
          width += gap() + counterWidth;
        }
      }
      setMeasuredDimension(width, MeasureSpec.getSize(heightMeasureSpec));
    }

    // The icon of a switch, "+" or All tab: loaded once per resource, not inflated again on every draw (a tab redraws on
    // every frame of the selection's spring)
    @Nullable private Drawable iconDrawable;
    private @DrawableRes int iconDrawableRes;

    private Drawable icon (@DrawableRes int res) {
      if (iconDrawable == null || iconDrawableRes != res) {
        iconDrawable = Drawables.get(getResources(), res);
        iconDrawableRes = res;
      }
      return iconDrawable;
    }

    private void drawIcon (Canvas c, @DrawableRes int res, float cx, float cy, boolean active) {
      Drawable icon = icon(res);
      Drawables.draw(c, icon, cx - icon.getMinimumWidth() / 2f, cy - icon.getMinimumHeight() / 2f,
        Paints.getPorterDuffPaint(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? nggramLabelColor(active) : Theme.getColor(active ? ColorId.textNeutral : ColorId.icon)));
    }

    @Override
    protected void onDraw (Canvas c) {
      if (nggram) {
        if (vertical) {
          nggramDrawVertical(c);
        } else {
          nggramDrawHorizontal(c);
        }
        return;
      }
      if (vertical) {
        drawVertical(c);
      } else {
        drawHorizontal(c);
      }
    }

    // NGgram: Material 3 Expressive tabs. The pill is drawn by NggramM3TopicTabs under the tabs.

    /**
     * Top: a tab is 16dp, [20dp icon, 8dp], label, [8dp, badge], 16dp wide in the 48dp bar, the pill around all of it;
     * the switch and "+" are 48dp wide icon buttons. Side: 48dp and 56dp icon buttons, and rail items of a 32dp
     * indicator, 4dp, one or two 16dp label lines and 8dp.
     */
    private void nggramMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      if (vertical) {
        int height;
        switch (type) {
          case TYPE_TOGGLE:
            height = Screen.dp(NggramM3TopicTabs.RAIL_TOGGLE_HEIGHT_DP);
            break;
          case TYPE_ADD:
            height = Screen.dp(NggramM3TopicTabs.RAIL_ADD_HEIGHT_DP);
            break;
          default:
            height = NggramM3TopicTabs.railItemHeight(line2.isEmpty() ? 1 : 2);
            break;
        }
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height);
        return;
      }
      int width;
      if (type == TYPE_ADD || type == TYPE_TOGGLE) {
        width = Screen.dp(NggramM3TopicTabs.ICON_BUTTON_WIDTH_DP);
      } else {
        width = Screen.dp(NggramM3TopicTabs.TAB_PADDING_DP) * 2 + (int) Math.ceil(titleWidth);
        if (topic != null) {
          width += Screen.dp(NggramM3TopicTabs.TAB_ICON_DP) + Screen.dp(NggramM3TopicTabs.TAB_GAP_DP);
        }
        if (!nggramBadgeText.isEmpty()) {
          width += Screen.dp(NggramM3TopicTabs.TAB_GAP_DP) + (int) Math.ceil(NggramM3TopicTabs.badgeWidth(nggramBadgeTextWidth));
        }
      }
      setMeasuredDimension(width, MeasureSpec.getSize(heightMeasureSpec));
    }

    /** One of the two colors, never a blend: Paints' color filters are cached for every color they get. */
    private void nggramDrawIcon (Canvas c, @DrawableRes int res, float cx, float cy, int color) {
      Drawable icon = icon(res);
      Drawables.draw(c, icon, cx - icon.getMinimumWidth() / 2f, cy - icon.getMinimumHeight() / 2f, Paints.getPorterDuffPaint(color));
    }

    // The rail's All icon follows the selection: the onSurfaceVariant drawing crossfades to the onSecondaryContainer one
    // (NggramIconCrossfade, a drawing of its own per state, two paints rebuilt only when the theme changes), instead of
    // its color jumping halfway through the pill's spring.
    @Nullable private Drawable nggramAllActiveIcon;
    private static @Nullable Paint nggramAllRestPaint, nggramAllActivePaint;
    private static int nggramAllRestColor, nggramAllActiveColor;

    private void nggramDrawAllIcon (Canvas c, float cx, float cy, float factor) {
      final int restColor = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
      final int activeColor = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER);
      if (nggramAllRestPaint == null || nggramAllRestColor != restColor) {
        nggramAllRestPaint = Paints.createPorterDuffPaint(nggramAllRestPaint, nggramAllRestColor = restColor);
      }
      if (nggramAllActivePaint == null || nggramAllActiveColor != activeColor) {
        nggramAllActivePaint = Paints.createPorterDuffPaint(nggramAllActivePaint, nggramAllActiveColor = activeColor);
      }
      if (nggramAllActiveIcon == null) {
        nggramAllActiveIcon = Drawables.get(getResources(), R.drawable.baseline_forum_24);
      }
      com.dpkydv.nggram.appearance.NggramIconCrossfade.draw(c, icon(R.drawable.baseline_forum_24), nggramAllRestPaint, nggramAllActiveIcon, nggramAllActivePaint, cx, cy, factor, 1f);
    }

    private void nggramDrawHorizontal (Canvas c) {
      int width = getMeasuredWidth(), height = getMeasuredHeight();
      float centerY = height / 2f;
      int inactive = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
      if (type == TYPE_TOGGLE || type == TYPE_ADD) {
        nggramDrawIcon(c, type == TYPE_TOGGLE ? R.drawable.nggram_tabs_side_24 : R.drawable.baseline_add_24, width / 2f, centerY, inactive);
        return;
      }
      float f = nggramSelectionFactor();
      boolean rtl = Lang.rtl();
      int gap = Screen.dp(NggramM3TopicTabs.TAB_GAP_DP);
      int padding = Screen.dp(NggramM3TopicTabs.TAB_PADDING_DP);
      int x = rtl ? width - padding : padding;
      if (topic != null) {
        int size = Screen.dp(NggramM3TopicTabs.TAB_ICON_DP);
        int left = rtl ? x - size : x;
        int top = (int) (centerY - size / 2f);
        Drawable icon = emoji != null ? emoji : bubble;
        if (icon != null) {
          icon.setBounds(left, top, left + size, top + size);
          icon.draw(c);
        }
        x = rtl ? x - size - gap : x + size + gap;
      }
      if (!displayTitle.isEmpty()) {
        TextPaint paint = NggramM3TopicTabs.labelPaint();
        paint.setColor(ColorUtils.fromToArgb(inactive, com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER), f));
        c.drawText(displayTitle, rtl ? x - titleWidth : x, NggramM3TopicTabs.baseline(paint, centerY), paint);
        x = rtl ? (int) (x - titleWidth - gap) : (int) (x + titleWidth + gap);
      }
      if (!nggramBadgeText.isEmpty()) {
        float badgeWidth = NggramM3TopicTabs.badgeWidth(nggramBadgeTextWidth);
        NggramM3TopicTabs.drawBadge(c, rtl ? x - badgeWidth : x, centerY, nggramBadgeText, nggramBadgeTextWidth, nggramBadgeMuted);
      }
    }

    private void nggramDrawVertical (Canvas c) {
      int width = getMeasuredWidth(), height = getMeasuredHeight();
      float centerX = width / 2f;
      int inactive = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
      if (type == TYPE_TOGGLE || type == TYPE_ADD) {
        nggramDrawIcon(c, type == TYPE_TOGGLE ? R.drawable.nggram_tabs_top_24 : R.drawable.baseline_add_24, centerX, height / 2f, inactive);
        return;
      }
      float f = nggramSelectionFactor();
      float iconCenterY = NggramM3TopicTabs.railIconCenterY();
      int iconSize = Screen.dp(NggramM3TopicTabs.RAIL_ICON_DP);
      if (type == TYPE_ALL) {
        nggramDrawAllIcon(c, centerX, iconCenterY, f);
      } else {
        Drawable icon = emoji != null ? emoji : bubble;
        if (icon != null) {
          int left = (int) (centerX - iconSize / 2f), top = (int) (iconCenterY - iconSize / 2f);
          icon.setBounds(left, top, left + iconSize, top + iconSize);
          icon.draw(c);
        }
      }
      TextPaint paint = NggramM3TopicTabs.railLabelPaint();
      paint.setColor(ColorUtils.fromToArgb(inactive, com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE), f));
      float lineHeight = NggramM3TopicTabs.railLineHeight();
      float lineCenter = NggramM3TopicTabs.railLabelTop() + lineHeight / 2f;
      if (!line1.isEmpty()) {
        c.drawText(line1, centerX - paint.measureText(line1) / 2f, NggramM3TopicTabs.baseline(paint, lineCenter), paint);
      }
      if (!line2.isEmpty()) {
        c.drawText(line2, centerX - paint.measureText(line2) / 2f, NggramM3TopicTabs.baseline(paint, lineCenter + lineHeight), paint);
      }
      if (!nggramBadgeText.isEmpty()) {
        // On the icon's top end corner, as on a navigation rail
        float badgeWidth = NggramM3TopicTabs.badgeWidth(nggramBadgeTextWidth);
        boolean rtl = Lang.rtl();
        float left = rtl ? centerX - iconSize / 2f + Screen.dp(6f) - badgeWidth : centerX + iconSize / 2f - Screen.dp(6f);
        left = Math.max(Screen.dp(2f), Math.min(left, width - Screen.dp(2f) - badgeWidth));
        NggramM3TopicTabs.drawBadge(c, left, iconCenterY - iconSize / 2f + Screen.dp(2f), nggramBadgeText, nggramBadgeTextWidth, nggramBadgeMuted);
      }
    }

    private void drawHorizontal (Canvas c) {
      int width = getMeasuredWidth(), height = getMeasuredHeight();
      float centerY = height / 2f;
      if (type == TYPE_TOGGLE) {
        drawIcon(c, R.drawable.nggram_tabs_side_24, width / 2f, centerY, false);
        return;
      }
      if (selected) {
        int pillHeight = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 32f : 30f);
        RectF rect = Paints.getRectF(Screen.dp(2f), centerY - pillHeight / 2f, width - Screen.dp(2f), centerY + pillHeight / 2f);
        int pillColor = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER) : ColorUtils.alphaColor(.14f, Theme.getColor(ColorId.textNeutral));
        c.drawRoundRect(rect, pillHeight / 2f, pillHeight / 2f, Paints.fillingPaint(pillColor));
      }
      if (type == TYPE_ADD) {
        drawIcon(c, R.drawable.baseline_add_24, width / 2f, centerY, false);
        return;
      }
      boolean rtl = Lang.rtl();
      int x = rtl ? width - horizontalPadding() : horizontalPadding();
      if (topic != null) {
        int size = Screen.dp(20f);
        int left = rtl ? x - size : x;
        int top = (int) (centerY - size / 2f);
        Drawable icon = emoji != null ? emoji : bubble;
        if (icon != null) {
          icon.setBounds(left, top, left + size, top + size);
          icon.draw(c);
        }
        x = rtl ? x - size - gap() : x + size + gap();
      }
      if (!displayTitle.isEmpty()) {
        TextPaint paint = titlePaint(selected);
        float baseline = centerY - (paint.descent() + paint.ascent()) / 2f;
        c.drawText(displayTitle, rtl ? x - titleWidth : x, baseline, paint);
        x = rtl ? (int) (x - titleWidth - gap()) : (int) (x + titleWidth + gap());
      }
      if (counterWidth() > 0) {
        counter.draw(c, rtl ? x - counterWidth() / 2f : x + counterWidth() / 2f, centerY, Gravity.CENTER, 1f);
      }
    }

    private void drawVertical (Canvas c) {
      int width = getMeasuredWidth(), height = getMeasuredHeight();
      float centerX = width / 2f;
      if (type == TYPE_TOGGLE) {
        drawIcon(c, R.drawable.nggram_tabs_top_24, centerX, height / 2f, false);
        return;
      }
      if (type == TYPE_ADD) {
        drawIcon(c, R.drawable.baseline_add_24, centerX, height / 2f, false);
        return;
      }
      if (selected && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        // NGgram: navigation rail style, a 56x32dp SECONDARY_CONTAINER pill behind the icon.
        float pillWidth = Math.min(Screen.dp(56f), width - Screen.dp(4f)), pillHeight = Screen.dp(32f);
        float pillCenterY = Screen.dp(8f) + Screen.dp(30f) / 2f;
        RectF pill = Paints.getRectF(centerX - pillWidth / 2f, pillCenterY - pillHeight / 2f, centerX + pillWidth / 2f, pillCenterY + pillHeight / 2f);
        c.drawRoundRect(pill, pillHeight / 2f, pillHeight / 2f, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER)));
      } else if (selected) {
        // Highlight behind the tab and an accent bar on the edge next to the messages' opposite side.
        RectF rect = Paints.getRectF(Screen.dp(4f), Screen.dp(2f), width - Screen.dp(4f), height - Screen.dp(2f));
        c.drawRoundRect(rect, Screen.dp(10f), Screen.dp(10f), Paints.fillingPaint(ColorUtils.alphaColor(.12f, Theme.getColor(ColorId.textNeutral))));
        float barLeft = Lang.rtl() ? width - Screen.dp(3f) : 0;
        RectF bar = Paints.getRectF(barLeft, Screen.dp(12f), barLeft + Screen.dp(3f), height - Screen.dp(12f));
        c.drawRoundRect(bar, Screen.dp(1.5f), Screen.dp(1.5f), Paints.fillingPaint(Theme.getColor(ColorId.textNeutral)));
      }
      int iconSize = Screen.dp(30f);
      int iconTop = Screen.dp(8f);
      float iconCenterY = iconTop + iconSize / 2f;
      if (type == TYPE_ALL) {
        drawIcon(c, R.drawable.baseline_forum_24, centerX, iconCenterY, selected);
      } else {
        Drawable icon = emoji != null ? emoji : bubble;
        if (icon != null) {
          int left = (int) (centerX - iconSize / 2f);
          icon.setBounds(left, iconTop, left + iconSize, iconTop + iconSize);
          icon.draw(c);
        }
      }
      TextPaint paint = sideTitlePaint(selected);
      float lineHeight = Screen.dp(13f);
      float baseline = iconTop + iconSize + Screen.dp(5f) + lineHeight - Screen.dp(2.5f);
      if (!line1.isEmpty()) {
        c.drawText(line1, centerX - paint.measureText(line1) / 2f, baseline, paint);
      }
      if (!line2.isEmpty()) {
        c.drawText(line2, centerX - paint.measureText(line2) / 2f, baseline + lineHeight, paint);
      }
      if (counterWidth() > 0) {
        float cx = Math.min(centerX + iconSize / 2f, width - counterWidth() / 2f - Screen.dp(2f));
        counter.draw(c, cx, iconTop + Screen.dp(2f), Gravity.CENTER, 1f);
      }
    }

    @Override
    public void onCounterAppearanceChanged (Counter counter, boolean sizeChanged) {
      if (sizeChanged) {
        requestLayout();
      }
      invalidate();
    }

    @Override
    public boolean needAnimateChanges (Counter counter) {
      return false;
    }
  }
}
