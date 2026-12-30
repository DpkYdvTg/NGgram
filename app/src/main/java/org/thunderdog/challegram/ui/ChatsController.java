/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 23/04/2015 at 18:34
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.Looper;
import android.os.SystemClock;
import android.text.SpannableStringBuilder;
import android.util.SparseIntArray;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.collection.LongSparseArray;
import androidx.core.os.CancellationSignal;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.component.dialogs.ChatView;
import org.thunderdog.challegram.component.dialogs.ChatsAdapter;
import org.thunderdog.challegram.component.dialogs.ChatsViewHolder;
import org.thunderdog.challegram.component.dialogs.SearchManager;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGChat;
import org.thunderdog.challegram.data.TGFoundChat;
import org.thunderdog.challegram.helper.LiveLocationHelper;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ContentFrameLayout;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.RecyclerViewProvider;
import org.thunderdog.challegram.navigation.SelectDelegate;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.TelegramViewController;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.navigation.ViewPagerController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ChatFilter;
import org.thunderdog.challegram.telegram.ChatFolderListener;
import org.thunderdog.challegram.telegram.ChatListListener;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.ConnectionListener;
import org.thunderdog.challegram.telegram.ConnectionState;
import org.thunderdog.challegram.telegram.CounterChangeListener;
import org.thunderdog.challegram.telegram.DateChangeListener;
import org.thunderdog.challegram.telegram.MessageEditListener;
import org.thunderdog.challegram.telegram.MessageListener;
import org.thunderdog.challegram.telegram.NotificationSettingsListener;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibChatList;
import org.thunderdog.challegram.telegram.TdlibChatListSlice;
import org.thunderdog.challegram.telegram.TdlibContactManager;
import org.thunderdog.challegram.telegram.TdlibCounter;
import org.thunderdog.challegram.telegram.TdlibMessageViewer;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibThread;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Test;
import org.thunderdog.challegram.util.Poller;
import org.thunderdog.challegram.util.RateLimiter;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.v.ChatsRecyclerView;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.JoinedUsersView;
import org.thunderdog.challegram.widget.ProgressComponentView;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Filter;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableInt;
import tgx.td.ChatId;
import tgx.td.ChatPosition;
import tgx.td.Td;

public class ChatsController extends TelegramViewController<ChatsController.Arguments> implements Menu,
  View.OnClickListener, View.OnLongClickListener, ChatsRecyclerView.LoadMoreCallback,
  ChatListener, ConnectionListener, MessageListener, MessageEditListener, NotificationSettingsListener,
  TdlibCache.SupergroupDataChangeListener, TdlibCache.BasicGroupDataChangeListener, TdlibCache.UserDataChangeListener, TdlibCache.SecretChatDataChangeListener,
  ChatListListener,
  RecyclerViewProvider,
  TGLegacyManager.EmojiLoadListener,
  ViewPagerController.ScrollToTopDelegate, BaseView.ActionListProvider,
  TdlibContactManager.Listener, FactorAnimator.Target,
  ForceTouchView.PreviewDelegate, LiveLocationHelper.Callback,
  BaseView.LongPressInterceptor, TdlibCache.UserStatusChangeListener,
  Settings.ChatListModeChangeListener, CounterChangeListener,
  TdlibSettingsManager.PreferenceChangeListener, SelectDelegate, MoreDelegate, DateChangeListener, ChatFolderListener,
  com.dpkydv.nggram.appearance.NggramTitleMorph.LeadingProvider {

  private static final int NO_CHAT_FOLDER_ID = 0;

  private boolean progressVisible, initialLoadFinished;
  @Nullable
  private ChatFilter filter;

  public TdApi.Chat filter (TdApi.Chat chat) {
    return chat != null && (filter == null || filter.accept(chat)) && ChatPosition.findPosition(chat, chatList()) != null ? chat : null;
  }

  public @Nullable ChatFilter getFilter () {
    return filter;
  }

  public boolean isFiltered () {
    return filter != null;
  }

  private FrameLayoutFix contentView;
  private @Nullable ProgressComponentView spinnerView;
  private @Nullable ChatsRecyclerView chatsView;
  private ChatsAdapter adapter;

  private @Nullable Poller<TdApi.Chats> chatFolderNewChatsPoller;

  private Intent shareIntent;

  public ChatsController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  private MainController parentController;

  public ChatsController setParent (MainController c) {
    this.parentController = c;
    return this;
  }

  public MainController getParentController () {
    return parentController;
  }

  public interface PickerDelegate {
    boolean onChatPicked (TdApi.Chat chat, Runnable onDone);
    default Object getShareItem () { return null; }
    default void modifyChatOpenParams (TdlibUi.ChatOpenParameters params) { }
    default int getTitleStringRes () {
      return R.string.SelectChat;
    }
  }

  private PickerDelegate pickerDelegate;

  public boolean isPicker () {
    return pickerDelegate != null;
  }

  private TdApi.ChatList chatList;

  public @NonNull TdApi.ChatList chatList () {
    if (chatList == null) {
      chatList = ChatPosition.CHAT_LIST_MAIN;
    }
    return chatList;
  }

  public int chatFolderId () {
    TdApi.ChatList chatList = chatList();
    if (TD.isChatListFolder(chatList)) {
      return ((TdApi.ChatListFolder) chatList).chatFolderId;
    }
    return NO_CHAT_FOLDER_ID;
  }

  private boolean needMessagesSearch;

  @Override
  public void setArguments (Arguments args) {
    super.setArguments(args);
    if (this.list != null)
      throw new IllegalStateException();
    if (args == null) {
      this.shareIntent = null;
      this.filter = null;
      this.pickerDelegate = null;
      this.chatList = ChatPosition.CHAT_LIST_MAIN;
      this.needMessagesSearch = false;
      this.nggramArchiveRow = false;
    } else {
      this.filter = args.filter;
      this.pickerDelegate = args.pickerDelegate;
      this.chatList = args.chatList != null ? args.chatList : ChatPosition.CHAT_LIST_MAIN;
      this.needMessagesSearch = args.needMessagesSearch;
      this.nggramArchiveRow = args.nggramArchiveRow && args.filter == null && args.pickerDelegate == null && TD.isChatListFolder(this.chatList);
    }
  }

  /** NGgram: a folder that shows the archive row at its top, as All chats does (see Arguments#nggramSetArchiveRow). */
  private boolean nggramArchiveRow;

  /** NGgram: this list was made with the archive row of All chats (MainController, while All chats has no tab). */
  public boolean nggramHasArchiveRow () {
    return nggramArchiveRow;
  }

  private static class ChatPinSeparatorDecoration extends RecyclerView.ItemDecoration {
    private final ChatsController context;
    private final Paint topShadowPaint, bottomShadowPaint;

    public ChatPinSeparatorDecoration (ChatsController context) {
      this.context = context;
      this.topShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
      int[] topShadowColors = ShadowView.topShadowColors();
      topShadowPaint.setShader(new LinearGradient(0, 0, 0, ShadowView.simpleTopShadowHeight(), topShadowColors, null, Shader.TileMode.CLAMP));

      this.bottomShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
      int[] bottomShadowColors = ShadowView.bottomShadowColors();
      bottomShadowPaint.setShader(new LinearGradient(0, 0, 0, ShadowView.simpleBottomShadowHeight(), bottomShadowColors, null, Shader.TileMode.CLAMP));
    }

    @Override
    public void onDraw (@NonNull Canvas c, RecyclerView parent, @NonNull RecyclerView.State state) {
      final int childCount = parent.getChildCount();
      final int separatorHeight = Math.max(1, Screen.dp(.5f, 3f));
      final int separatorColor = Theme.separatorColor();
      final float maxAlpha = Theme.getShadowDepth();
      // NGgram M3E: the groups (Archive, pinned, other chats) are separate containers on the app bar's layer, without
      // shadows or row dividers (Google Messages); their rounded corners are drawn over the rows, see onDrawOver
      final boolean nggramM3 = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
      final float lineFactor = nggramM3 ? 0f : Theme.getSeparatorReplacement();
      final float shadowFactor = nggramM3 ? 0f : 1f - lineFactor;

      boolean needLiveLocation = false;
      int liveLocationClipTop = 0, liveLocationRight = 0, liveLocationTop = 0, liveLocationBottom = 0;

      for (int i = 0; i < childCount; i++) {
        View view = parent.getChildAt(i);
        RecyclerView.ViewHolder viewHolder = parent.getChildViewHolder(view);
        int viewType = viewHolder.getItemViewType();
        final int offsetTop, right;
        if (view instanceof ChatView) {
          offsetTop = ((ChatView) view).isDragging() || (context.animatorFlags & ANIMATOR_FLAG_DRAGGING) != 0 ? 0 : (int) view.getTranslationY();
          TGChat chat = ((ChatView) view).getChat();
          right = view.getMeasuredWidth();
          boolean needSeparator = true;
          if (chat != null) {
            int adapterPosition = parent.getChildAdapterPosition(view);
            if (adapterPosition != RecyclerView.NO_POSITION) {
              TGChat nextChat = context.adapter.getChatByItemPosition(adapterPosition + 1);
              boolean needSplit = nextChat != null && (chat.isArchive() != nextChat.isArchive() || chat.isPinnedOrSpecial() != nextChat.isPinnedOrSpecial());
              boolean needShadowTop = adapterPosition > 0 && (context.adapter.getItemViewType(adapterPosition - 1) == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS || context.adapter.getItemViewType(adapterPosition - 1) == ChatsAdapter.VIEW_TYPE_NGGRAM_SNOOZED); // NGgram Later

              if (needShadowTop) {
                int top = view.getTop() + offsetTop;
                if (shadowFactor != 0f) {

                  final int alpha = (int) (255f * maxAlpha * shadowFactor);
                  topShadowPaint.setAlpha(alpha);
                  c.save();
                  c.translate(0, top - ShadowView.simpleTopShadowHeight());
                  c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
                  c.restore();
                }
                if (lineFactor != 0f) {
                  final int color = ColorUtils.alphaColor(lineFactor, Theme.separatorColor());
                  c.drawRect(0, top - separatorHeight, right, top, Paints.fillingPaint(color));
                }
              }

              if (needSplit) {
                final int top = view.getBottom() + offsetTop;
                View nextView = parent.getLayoutManager().findViewByPosition(adapterPosition + 1);
                final int bottom = (nextView != null ? nextView.getTop() : parent.getLayoutManager().getDecoratedBottom(view)) + offsetTop;

                c.drawRect(0, top, right, bottom, Paints.fillingPaint(nggramM3 ? Theme.getColor(ColorId.headerBackground) : Theme.backgroundColor()));

                if (shadowFactor != 0f) {
                  final int alpha = (int) (255f * maxAlpha * shadowFactor);

                  topShadowPaint.setAlpha(alpha);
                  bottomShadowPaint.setAlpha(alpha);

                  c.save();
                  int shadowTopTop = bottom - ShadowView.simpleTopShadowHeight();
                  c.translate(0, shadowTopTop);
                  c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
                  c.translate(0, top - shadowTopTop);
                  c.drawRect(0, 0, right, ShadowView.simpleBottomShadowHeight(), bottomShadowPaint);
                  c.restore();
                }

                if (lineFactor != 0f) {
                  final int color = ColorUtils.alphaColor(lineFactor, Theme.separatorColor());
                  c.drawRect(0, top, right, top + separatorHeight, Paints.fillingPaint(color));
                  c.drawRect(0, bottom - separatorHeight, right, bottom, Paints.fillingPaint(color));
                }

                needSeparator = false;
              }
            }
          }
          if (needSeparator && !nggramM3) {
            final int separatorLeft = ((ChatView) view).nggramSeparatorLeft(); // NGgram: from the text start in one line
            int separatorTop = view.getBottom() + offsetTop;
            if (Lang.rtl()) {
              c.drawRect(0, separatorTop, right - separatorLeft, separatorTop + separatorHeight, Paints.fillingPaint(separatorColor));
            } else {
              c.drawRect(separatorLeft, separatorTop, right, separatorTop + separatorHeight, Paints.fillingPaint(separatorColor));
            }
          }
        } else if (viewType == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS) {
          offsetTop = (int) view.getTranslationY();
          right = view.getWidth();
          // NGgram M3E: on the app bar's layer with the 12dp gap below it, where the chats' container opens (onDrawOver)
          float suggestedBottom = view.getY() + view.getHeight() + (nggramM3 ? Screen.dp(12f) : 0);
          c.drawRect(view.getX(), view.getY(), view.getX() + view.getWidth(), suggestedBottom, Paints.fillingPaint(nggramM3 ? Theme.getColor(ColorId.headerBackground) : Theme.backgroundColor()));
        } else if (viewType == ChatsAdapter.VIEW_TYPE_NGGRAM_SNOOZED) {
          // NGgram Later: the Snoozed row closes the archive's group: the split's gap below it, with its shadow
          offsetTop = (int) view.getTranslationY();
          right = view.getWidth();
          final int rowPosition = parent.getChildAdapterPosition(view);
          final int gapTop = view.getBottom() + offsetTop;
          final int gap = context.liveLocationHelper != null && context.liveLocationHelper.isVisible() && rowPosition == context.getLiveLocationPosition() - 1 ? Screen.dp(1f) : Screen.dp(12f);
          if (rowPosition > 0 && context.adapter.getItemViewType(rowPosition - 1) == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS) {
            // Under the folder's new chats card: the top shadow a chat there has, or its line with a separator theme
            if (shadowFactor != 0f) {
              topShadowPaint.setAlpha((int) (255f * maxAlpha * shadowFactor));
              c.save();
              c.translate(0, view.getTop() + offsetTop - ShadowView.simpleTopShadowHeight());
              c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
              c.restore();
            }
            if (lineFactor != 0f) {
              c.drawRect(0, view.getTop() + offsetTop - separatorHeight, right, view.getTop() + offsetTop, Paints.fillingPaint(ColorUtils.alphaColor(lineFactor, Theme.separatorColor())));
            }
          }
          if (rowPosition != RecyclerView.NO_POSITION && rowPosition + 1 < context.adapter.getItemCount()) {
            c.drawRect(0, gapTop, right, gapTop + gap, Paints.fillingPaint(nggramM3 ? Theme.getColor(ColorId.headerBackground) : Theme.backgroundColor()));
            if (shadowFactor != 0f) {
              bottomShadowPaint.setAlpha((int) (255f * maxAlpha * shadowFactor));
              c.save();
              c.translate(0, gapTop);
              c.drawRect(0, 0, right, ShadowView.simpleBottomShadowHeight(), bottomShadowPaint);
              c.restore();
            }
            if (lineFactor != 0f) {
              c.drawRect(0, gapTop, right, gapTop + separatorHeight, Paints.fillingPaint(ColorUtils.alphaColor(lineFactor, Theme.separatorColor())));
            }
          }
        } else {
          offsetTop = (int) view.getTranslationY();
          right = view.getWidth();
        }

        int adapterPosition = parent.getChildAdapterPosition(view);
        if (context.liveLocationHelper != null && (adapterPosition == context.getLiveLocationPosition())) {
          int decoratedTop = parent.getLayoutManager().getDecoratedTop(view) + offsetTop;
          int top = view.getTop() + offsetTop;
          int fillingTop = decoratedTop;
          if (adapterPosition > 0) {
            View prevView = parent.getLayoutManager().findViewByPosition(adapterPosition - 1);
            if (prevView != null) {
              fillingTop = Math.max(fillingTop, prevView.getBottom() + (int) prevView.getTranslationY());
            }
          }
          if (decoratedTop < top && top > 0) {
            c.drawRect(0, fillingTop, right, top, Paints.fillingPaint(Theme.backgroundColor()));
            needLiveLocation = true;
            liveLocationClipTop = fillingTop;
            liveLocationRight = right;
            liveLocationBottom = top;
            liveLocationTop = decoratedTop;

            if (adapterPosition == 0 && viewType == ChatsAdapter.VIEW_TYPE_CHAT) {
              if (shadowFactor != 0f) {
                final int alpha = (int) (255f * maxAlpha * shadowFactor);
                topShadowPaint.setAlpha(alpha);
                c.save();
                c.translate(0, top);
                c.drawRect(0, 0, right, ShadowView.simpleTopShadowHeight(), topShadowPaint);
                c.restore();
              }

              if (lineFactor != 0f) {
                final int color = ColorUtils.alphaColor(lineFactor, Theme.separatorColor());
                c.drawRect(0, top - separatorHeight, right, top, Paints.fillingPaint(color));
              }
            }
          }
        }
      }

      if (needLiveLocation) {
        c.save();
        c.clipRect(0, liveLocationClipTop, liveLocationRight, liveLocationBottom);
        context.liveLocationHelper.draw(c, liveLocationTop);
        c.restore();
      }
    }

    private final com.dpkydv.nggram.appearance.NggramM3Bars.ContainerCorners nggramCorners = new com.dpkydv.nggram.appearance.NggramM3Bars.ContainerCorners();

    // NGgram M3E: at each group split, rounded bottom corners close the group above and rounded top corners open the
    // group below, in the app bar color of the gap between them. Drawn over the rows, which may have a background.
    @Override
    public void onDrawOver (@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
      if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() || parent.getLayoutManager() == null) {
        return;
      }
      final int childCount = parent.getChildCount();
      final boolean dragging = (context.animatorFlags & ANIMATOR_FLAG_DRAGGING) != 0;
      // A pinned chat being dragged moves over the splits (laid out where it was): no corners over it
      int dragTop = 0, dragBottom = 0;
      if (dragging) {
        for (int i = 0; i < childCount; i++) {
          View view = parent.getChildAt(i);
          if (view instanceof ChatView && ((ChatView) view).isDragging()) {
            dragTop = Math.round(view.getTop() + view.getTranslationY());
            dragBottom = Math.round(view.getBottom() + view.getTranslationY());
            break;
          }
        }
      }
      final int cornerReach = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_XL);
      for (int i = 0; i < childCount; i++) {
        View view = parent.getChildAt(i);
        if (view instanceof com.dpkydv.nggram.later.NggramSnoozedRowView) {
          // NGgram Later: the Snoozed row ends its group (the archive's, or its own): bottom corners into the gap below it,
          // top corners when it opens the chats' container under the folder's new chats card
          final int rowPosition = parent.getChildAdapterPosition(view);
          if (rowPosition == RecyclerView.NO_POSITION) {
            continue;
          }
          final int rowOffset = dragging ? 0 : (int) view.getTranslationY();
          if (rowPosition > 0 && context.adapter.getItemViewType(rowPosition - 1) == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS) {
            nggramCorners.draw(c, 0, view.getTop() + rowOffset, view.getWidth());
          }
          if (rowPosition + 1 < context.adapter.getItemCount()) {
            final int splitTop = view.getBottom() + rowOffset;
            final View nextView = parent.getLayoutManager().findViewByPosition(rowPosition + 1);
            final int splitBottom = (nextView != null ? nextView.getTop() : parent.getLayoutManager().getDecoratedBottom(view)) + rowOffset;
            if (!(dragBottom > dragTop && splitTop - cornerReach < dragBottom && splitBottom + cornerReach > dragTop)) {
              nggramCorners.drawBottom(c, 0, splitTop, view.getWidth()); // not over a pinned chat dragged across the split
            }
          }
          continue;
        }
        if (!(view instanceof ChatView)) {
          continue;
        }
        TGChat chat = ((ChatView) view).getChat();
        int adapterPosition = parent.getChildAdapterPosition(view);
        if (chat == null || adapterPosition == RecyclerView.NO_POSITION) {
          continue;
        }
        final int offsetTop = ((ChatView) view).isDragging() || dragging ? 0 : (int) view.getTranslationY();
        final int right = view.getMeasuredWidth();
        if (adapterPosition > 0 && (context.adapter.getItemViewType(adapterPosition - 1) == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS || context.adapter.getItemViewType(adapterPosition - 1) == ChatsAdapter.VIEW_TYPE_NGGRAM_SNOOZED)) {
          // The chats' container opens below the suggested chats of a shared folder (or the Snoozed row), as at every other
          // split, and as there not over a pinned chat dragged across it (NGgram Later)
          final int splitBottom = view.getTop() + offsetTop;
          final View prevView = parent.getLayoutManager().findViewByPosition(adapterPosition - 1);
          final int splitTop = prevView != null ? prevView.getBottom() + offsetTop : parent.getLayoutManager().getDecoratedTop(view) + offsetTop;
          if (!(dragBottom > dragTop && splitTop - cornerReach < dragBottom && splitBottom + cornerReach > dragTop)) {
            nggramCorners.draw(c, 0, splitBottom, right);
          }
        }
        TGChat nextChat = context.adapter.getChatByItemPosition(adapterPosition + 1);
        if (nextChat == null || (chat.isArchive() == nextChat.isArchive() && chat.isPinnedOrSpecial() == nextChat.isPinnedOrSpecial())) {
          continue;
        }
        final int top = view.getBottom() + offsetTop;
        View nextView = parent.getLayoutManager().findViewByPosition(adapterPosition + 1);
        final int bottom = (nextView != null ? nextView.getTop() : parent.getLayoutManager().getDecoratedBottom(view)) + offsetTop;
        if (dragBottom > dragTop && top - cornerReach < dragBottom && bottom + cornerReach > dragTop) {
          continue;
        }
        nggramCorners.drawBottom(c, 0, top, right);
        nggramCorners.draw(c, 0, bottom, right);
      }
    }

    @Override
    public void getItemOffsets (@NonNull Rect outRect, @NonNull View view, RecyclerView parent, @NonNull RecyclerView.State state) {
      int position = parent.getChildAdapterPosition(view);
      if (position == RecyclerView.NO_POSITION) {
        outRect.bottom = outRect.top = 0;
        return;
      }

      TGChat current = context.adapter.getChatByItemPosition(position);
      if (current == null) {
        if (context.adapter.getItemViewType(position) == ChatsAdapter.VIEW_TYPE_NGGRAM_SNOOZED) {
          // NGgram Later: the Snoozed row closes the archive's group: the split's 12dp below it (1dp above the live location
          // bar, which is above it when there are no chats)
          final boolean liveLocation = context.liveLocationHelper != null && context.liveLocationHelper.isVisible();
          outRect.top = liveLocation && position == context.getLiveLocationPosition() ? LiveLocationHelper.height() : 0;
          outRect.bottom = liveLocation && position == context.getLiveLocationPosition() - 1 ? Screen.dp(1f) : Screen.dp(12f);
          return;
        }
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && context.adapter.getItemViewType(position) == ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS) {
          // NGgram M3E: the 12dp gap of a group split between the suggested chats and the chats' container
          outRect.top = context.liveLocationHelper != null && context.liveLocationHelper.isVisible() && position == context.getLiveLocationPosition() ? LiveLocationHelper.height() : 0;
          outRect.bottom = Screen.dp(12f);
          return;
        }
        if (context.adapter.getItemCount() > 0 && context.adapter.hasArchive() && context.hideArchive && position == context.adapter.getItemCount() - 1) {
          outRect.bottom = Math.max(0, parent.getMeasuredHeight() - context.calculateTotalScrollContentHeight());
        } else {
          outRect.bottom = 0;
        }
        if (context.liveLocationHelper != null && context.liveLocationHelper.isVisible() && position == context.getLiveLocationPosition()) {
          outRect.top = LiveLocationHelper.height();
        } else {
          outRect.top = 0;
        }
        return;
      }

      TGChat next = context.adapter.getChatByItemPosition(position + 1);
      if (next != null && (current.isArchive() != next.isArchive() || current.isPinnedOrSpecial() != next.isPinnedOrSpecial())) {
        outRect.bottom = Screen.dp(12f);
      } else {
        outRect.bottom = Screen.separatorSize();
      }

      outRect.top = 0;

      if (context.liveLocationHelper != null && context.liveLocationHelper.isVisible()) {
        int liveLocationPosition = context.getLiveLocationPosition();
        if (position == liveLocationPosition) {
          outRect.top = LiveLocationHelper.height();
        } else if (position == liveLocationPosition - 1) {
          outRect.bottom = Screen.dp(1f);
        }
      }

      if (context.archiveCollapsed && outRect.top == 0 && current.isArchive()) {
        outRect.top = -ChatView.nggramCurrentHeight(current); // NGgram: the row's height springs while the chat list view changes
        if (context.adapter.nggramShowsSnoozedRow()) {
          outRect.top -= outRect.bottom; // NGgram Later: the Snoozed row is under it, the gap is below that
        } else if (context.liveLocationHelper != null && context.liveLocationHelper.isVisible()) {
          outRect.top -= Screen.dp(1f);
        } else {
          outRect.top -= Screen.dp(12f);
        }
      }
    }
  }

  private long initializationTime;
  private boolean listInitialized, myUserLoaded;

  private ItemTouchHelper touchHelper;
  private LiveLocationHelper liveLocationHelper;
  private TdlibChatListSlice list;

  public TdlibChatListSlice list () {
    if (list == null) {
      this.list = tdlib.chatList(chatList()).slice(filter);
      if (filter == null && pickerDelegate == null) {
        // NGgram: one row per Telegram community in the user's own lists (not when picking a chat).
        list.nggramMergeCommunities();
        nggramMerge = true;
        com.dpkydv.nggram.chats.NggramCommunities.addListener(nggramCommunityListener);
        tdlib.cache().subscribeToCommunityGlobalUpdates(nggramCommunityLookListener);
        com.dpkydv.nggram.later.NggramLater.addListener(nggramLaterListener); // NGgram Later: the Snoozed row and the bells
      }
    }
    return list;
  }

  // NGgram Later: the Snoozed row under the archive, the bell on rows with something due

  private final com.dpkydv.nggram.later.NggramLater.Listener nggramLaterListener = (accountId, chatIds, events) -> {
    if (accountId == tdlib.id() && (events & (com.dpkydv.nggram.later.NggramLater.EVENT_BELL | com.dpkydv.nggram.later.NggramLater.EVENT_LIST | com.dpkydv.nggram.later.NggramLater.EVENT_HIDDEN)) != 0) {
      runOnUiThreadOptional(() -> {
        nggramUpdateSnoozedRow();
        if ((events & com.dpkydv.nggram.later.NggramLater.EVENT_BELL) != 0 && chatsView != null && adapter != null) {
          if (chatIds.length == 0) {
            for (TGChat chat : new ArrayList<>(adapter.getChats())) {
              if (!chat.isArchive()) {
                chatsView.nggramRefreshLaterRow(chat.getChatId());
              }
            }
          } else {
            for (long chatId : chatIds) {
              chatsView.nggramRefreshLaterRow(chatId);
              nggramRefreshCommunityRowFor(chatId); // a member's bell shows on its community's row
            }
          }
        }
      });
    }
  };

  /** Shows, updates or removes the Snoozed row once the list has loaded (not in a preview). */
  private void nggramUpdateSnoozedRow () {
    if (!nggramMerge || adapter == null || chatsView == null || !initialLoadFinished || isInForceTouchMode() || isDestroyed()) {
      return;
    }
    com.dpkydv.nggram.later.NggramLater.reconcileOnce(tdlib); // the chats are cached now: follow-ups answered while closed
    chatsView.nggramSetSnoozedRow(com.dpkydv.nggram.later.NggramLater.snoozedIn(tdlib, chatList()));
    checkDisplayNoChats();
  }

  private boolean nggramMerge;

  public boolean nggramMergesCommunities () {
    return nggramMerge;
  }

  private final com.dpkydv.nggram.chats.NggramCommunities.Listener nggramCommunityListener = (tdlib, communityId, chatId) -> {
    if (tdlib == this.tdlib) {
      runOnUiThreadOptional(() -> {
        nggramRefreshCommunityRows(communityId);
        if (chatId != 0 && chatsView != null) {
          chatsView.nggramRefreshCommunityRow(chatId); // a row that just left its community
        }
      });
    }
  };

  private final org.thunderdog.challegram.telegram.TdlibCache.CommunityDataChangeListener nggramCommunityLookListener = new org.thunderdog.challegram.telegram.TdlibCache.CommunityDataChangeListener() {
    @Override
    public void onCommunityUpdated (TdApi.Community community) {
      runOnUiThreadOptional(() -> {
        if (adapter != null && chatsView != null) {
          for (TGChat chat : new ArrayList<>(adapter.getChats())) {
            if (chat.nggramCommunityId() == community.id) {
              chatsView.nggramRefreshCommunityLook(chat.getChatId());
            }
          }
        }
      });
    }
  };

  private void nggramRefreshCommunityRows (long communityId) {
    if (adapter != null && chatsView != null && communityId != 0) {
      for (TGChat chat : new ArrayList<>(adapter.getChats())) {
        if (com.dpkydv.nggram.chats.NggramCommunities.communityOf(tdlib, chat.getChatId()) == communityId) {
          chatsView.nggramRefreshCommunityRow(chat.getChatId());
        }
      }
    }
  }

  /** A chat changed: if it's hidden in a merged community, the community's row shows the change. */
  private void nggramRefreshCommunityRowFor (long chatId) {
    if (!nggramMerge || chatsView == null) {
      return;
    }
    long communityId = com.dpkydv.nggram.chats.NggramCommunities.communityOf(tdlib, chatId);
    if (communityId != 0) {
      long front = com.dpkydv.nggram.chats.NggramCommunities.frontChat(tdlib, communityId, chatList());
      if (front != 0) { // the front too: its own update leaves the members line as it was
        chatsView.nggramRefreshCommunityRow(front);
      }
    }
  }

  private TdlibMessageViewer.Viewport chatsViewport;

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    Views.applyBottomInset(chatsView, extraBottomInset + com.dpkydv.nggram.layout.NggramTwoPane.fabSpace(this) + nggramPillRoom); // NGgram
    nggramUpdateToolbarMargin(); // NGgram M3E
  }

  // NGgram M3E: chat selection's floating toolbar (com.dpkydv.nggram.appearance.NggramR6B2Chat). It takes pin, mute,
  // archive and delete from the selection app bar, as MessagesController's toolbar does for messages.

  private @Nullable com.dpkydv.nggram.appearance.NggramM3Chat.FloatingToolbar nggramSelectionToolbar;

  private static final int[] NGGRAM_HEADER_ACTIONS = {R.id.menu_btn_pinUnpin, R.id.menu_btn_muteUnmute, R.id.menu_btn_delete};

  /** Above the navigation bar and, on a page of the main chat list, the bottom folder tabs and a snackbar that is up. */
  public void nggramUpdateToolbarMargin () {
    if (nggramSelectionToolbar == null || !(nggramSelectionToolbar.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) {
      return;
    }
    int inset = extraBottomInset;
    ViewController<?> parent = getParentOrSelf();
    if (parent instanceof MainController) {
      inset = Math.max(inset, ((MainController) parent).nggramFloatingBottomInset());
    }
    final int margin = com.dpkydv.nggram.appearance.NggramR6B2Chat.toolbarBottomMargin(inset);
    ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) nggramSelectionToolbar.getLayoutParams();
    if (params.bottomMargin != margin) {
      params.bottomMargin = margin;
      nggramSelectionToolbar.setLayoutParams(params);
    }
  }

  private void nggramOnToolbarAction (View v) {
    if (getSelectedChatCount() == 0) {
      return;
    }
    final int id = v.getId();
    if (id == R.id.more_btn_archive) {
      final int archiveId = nggramArchiveAction();
      if (archiveId != 0) {
        onMoreItemPressed(archiveId);
      }
    } else {
      onMenuItemPressed(id, v);
    }
  }

  /** R.id.more_btn_unarchive, R.id.more_btn_archive (as the overflow chose it), or 0 when neither applies. */
  private int nggramArchiveAction () {
    int canArchive = 0, canUnarchive = 0;
    for (int i = 0; i < getSelectedChatCount(); i++) {
      TdApi.Chat chat = selectedChats.valueAt(i);
      if (tdlib.canArchiveOrUnarchiveChat(chat) || com.dpkydv.nggram.chats.NggramLocalArchive.canArchiveLocally(tdlib, chat)) {
        if (ChatPosition.isArchived(chat) || com.dpkydv.nggram.chats.NggramLocalArchive.isArchived(tdlib, chat.id)) {
          canUnarchive++;
        } else {
          canArchive++;
        }
      }
    }
    return canArchive + canUnarchive > 0 ? (canUnarchive > 0 ? R.id.more_btn_unarchive : R.id.more_btn_archive) : 0;
  }

  /** The selection app bar keeps close, the count and the overflow: its pin, mute and delete buttons go. */
  private void nggramHideHeaderActions (@Nullable LinearLayout menu, @Nullable HeaderView header) {
    if (nggramSelectionToolbar == null) {
      return;
    }
    for (int id : NGGRAM_HEADER_ACTIONS) {
      if (menu != null) {
        View button = menu.findViewById(id);
        if (button != null && button.getVisibility() != View.GONE) {
          button.setVisibility(View.GONE);
        }
      }
      if (header != null) {
        header.updateButton(R.id.menu_chatBulkActions, id, View.GONE, 0);
      }
    }
  }

  private void nggramUpdateSelectionToolbar (boolean animated) {
    if (nggramSelectionToolbar == null) {
      return;
    }
    final boolean selecting = getSelectedChatCount() > 0;
    if (selecting) {
      int mode = canPinUnpinSelectedChats();
      nggramSelectionToolbar.setButton(R.id.menu_btn_pinUnpin, shouldShowPin(mode),
        mode == ACTION_MODE_ALL_ENABLED ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24,
        Lang.getString(mode == ACTION_MODE_ALL_ENABLED ? R.string.Unpin : R.string.Pin));
      mode = canMuteUnmuteSelectedChats();
      nggramSelectionToolbar.setButton(R.id.menu_btn_muteUnmute, mode != ACTION_MODE_NONE,
        mode == ACTION_MODE_ALL_ENABLED ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24,
        Lang.getString(mode == ACTION_MODE_ALL_ENABLED ? R.string.Mute : R.string.Unmute));
      final int archiveId = nggramArchiveAction();
      nggramSelectionToolbar.setButton(R.id.more_btn_archive, archiveId != 0,
        archiveId == R.id.more_btn_unarchive ? R.drawable.baseline_unarchive_24 : R.drawable.baseline_archive_24,
        Lang.getString(archiveId == R.id.more_btn_unarchive ? R.string.Unarchive : R.string.Archive));
      mode = canDeleteSelectedChats();
      nggramSelectionToolbar.setButton(R.id.menu_btn_delete, mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED, R.drawable.baseline_delete_24, Lang.getString(R.string.Delete));
      nggramUpdateToolbarMargin();
    }
    nggramSelectionToolbar.setShown(selecting && nggramSelectionToolbar.hasVisibleButtons(), animated && nggramSelectionToolbar.getParent() != null);
  }

  /**
   * NGgram M3E: MainController moves its pager down while the connection pill is in: the list scrolls that much more.
   * NGgram: also the room of the bottom navigation bar (NggramNavBar), so the last chat clears it.
   */
  private int nggramPillRoom;

  public void nggramSetPillRoom (int px) {
    if (nggramPillRoom != px) {
      nggramPillRoom = px;
      if (chatsView != null) {
        Views.applyBottomInset(chatsView, extraBottomInset + com.dpkydv.nggram.layout.NggramTwoPane.fabSpace(this) + px);
      }
    }
  }

  @Override
  protected int getSelectHeaderColorId () {
    // NGgram M3E: the selection app bar stays on the app bar's layer, as the container corners under it
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? ColorId.headerBackground : super.getSelectHeaderColorId();
  }

  @Override
  protected View onCreateView (Context context) {
    list();
    updateNetworkStatus(tdlib.connectionState());

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !isInForceTouchMode()) {
      // NGgram: Material 3 Expressive: a chat list on its own page (Archive, a folder, a picker) is the same container
      // with rounded top corners on the app bar's layer as the main list. Pages of MainController's pager are left out
      // (it rounds the pager itself); that is checked when drawing, the pager builds its pages before adopting them.
      contentView = new ContentFrameLayout(context) {
        private final com.dpkydv.nggram.appearance.NggramM3Bars.ContainerCorners nggramCorners = new com.dpkydv.nggram.appearance.NggramM3Bars.ContainerCorners();

        @Override
        protected void dispatchDraw (Canvas canvas) {
          super.dispatchDraw(canvas);
          if (getParentOrSelf() == ChatsController.this && chatsView != null && chatsView.getParent() == this && chatsView.getVisibility() == View.VISIBLE) {
            nggramCorners.draw(canvas, 0, chatsView.getTop() + Math.round(chatsView.getTranslationY()), getWidth());
          }
        }
      };
      addThemeInvalidateListener(contentView); // NGgram: the notches take the new app bar color on a theme switch
    } else {
      contentView = new ContentFrameLayout(context);
    }
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    chatsViewport = tdlib.messageViewer().createViewport(new TdApi.MessageSourceChatList(), this);
    chatsView = (ChatsRecyclerView) Views.inflate(context(), R.layout.recycler_chats, contentView);
    chatsView.setId(R.id.chats_list);
    chatsView.setMeasureListener((v, oldWidth, oldHeight, newWidth, newHeight) -> {
      if (newHeight != oldHeight && adapter.hasArchive() && hideArchive && adapter.getItemCount() > 0) {
        adapter.notifyLastItemChanged();
      }
    });
    // NGgram: in the narrow chat list pane the last rows scroll clear of the compose button
    Views.applyBottomInset(chatsView, extraBottomInset + com.dpkydv.nggram.layout.NggramTwoPane.fabSpace(this) + nggramPillRoom);
    chatsView.setItemAnimator(nggramIdleAnimator()); // NGgram: reorders, pins and archive changes spring with Expressive design
    if (pickerDelegate == null && filter == null && !isInForceTouchMode() && (TD.isChatListArchive(chatList()) || TD.isChatListMain(chatList()))) {
      // NGgram: Hidden chats by pulling down once more from the very top: in All chats once the Archive row shows, and in the Archive
      // (and once the stories row is out: a pull brings that back first)
      com.dpkydv.nggram.chats.NggramHiddenPull.attach(this, chatsView, () -> !(TD.isChatListMain(chatList()) && nggramArchiveHiddenNow()) &&
        !(getParentOrSelf() instanceof MainController && ((MainController) getParentOrSelf()).nggramStoriesRowWaits()));
    }
    if (isInForceTouchMode()) {
      chatsView.setVerticalScrollBarEnabled(false);
    }
    chatsView.setHasFixedSize(true);
    // First: the M3E scroll thumb (installed by ChatsRecyclerView) draws over the group corners, not under them
    chatsView.addItemDecoration(new ChatPinSeparatorDecoration(this), 0);
    ViewSupport.setThemedBackground(chatsView, ColorId.filling, this);
    com.dpkydv.nggram.layout.NggramDragDrop.attachChatList(this, chatsView); // NGgram: drop onto a chat row to send there

    touchHelper = new ItemTouchHelper(new ItemTouchHelper.Callback() {
      @Override
      public int getMovementFlags (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        if (viewHolder.getItemViewType() == ChatsAdapter.VIEW_TYPE_CHAT) {
          TGChat chat = ((ChatView) viewHolder.itemView).getChat();
          if (chat != null && chat.isPinned() && adapter.canDragPinnedChats() && filter == null) {
            int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
            return makeMovementFlags(dragFlags, 0);
          }
        }
        return 0;
      }

      @Override
      public boolean isLongPressDragEnabled () {
        return false;
      }

      @Override
      public void onMoved (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, int fromPos, @NonNull RecyclerView.ViewHolder target, int toPos, int x, int y) {
        super.onMoved(recyclerView, viewHolder, fromPos, target, toPos, x, y);
        viewHolder.itemView.invalidate();
        target.itemView.invalidate();
        if (dragTooltip != null) {
          dragTooltip.reposition();
        }
      }

      private int dragFrom = -1;
      private int dragTo = -1;

      @Override
      public boolean onMove (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
        int fromPosition = viewHolder.getBindingAdapterPosition();
        int toPosition = target.getBindingAdapterPosition();

        TGChat fromChat = adapter.getChatByItemPosition(fromPosition);
        TGChat toChat = adapter.getChatByItemPosition(toPosition);

        if (fromChat == null || toChat == null || !fromChat.isPinned() || !toChat.isPinned()) {
          return false;
        }

        if (dragFrom == -1) {
          dragFrom = fromPosition;
        }
        dragTo = toPosition;
        adapter.movePinnedChat(fromPosition, toPosition);
        // NGgram: a tick on each new slot (returning false, onMoved never runs)
        com.dpkydv.nggram.NggramHaptics.segmentTick(viewHolder.itemView);
        if (dragTooltip != null) {
          dragTooltip.hideNow();
        }

        return false;
      }

      @Override
      public void onSelectedChanged (RecyclerView.ViewHolder viewHolder, int actionState) {
        super.onSelectedChanged(viewHolder, actionState);
        if (viewHolder != null && viewHolder.getItemViewType() == ChatsAdapter.VIEW_TYPE_CHAT) {
          ((ChatView) viewHolder.itemView).setIsDragging(true);
          setAnimatorFlag(ANIMATOR_FLAG_DRAGGING, true);
        }
      }

      @Override
      public void clearView (@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        if (dragFrom != -1 && dragTo != -1 && dragFrom != dragTo) {
          adapter.savePinnedChats();
        }
        dragFrom = dragTo = -1;
        chatsView.setItemAnimator(nggramIdleAnimator());
        setAnimatorFlag(ANIMATOR_FLAG_DRAGGING, false);
        if (viewHolder.getItemViewType() == ChatsAdapter.VIEW_TYPE_CHAT) {
          ((ChatView) viewHolder.itemView).setIsDragging(false);
        }
        if (dragTooltip != null) {
          dragTooltip.hideDelayed();
        }
      }

      @Override
      public void onSwiped (@NonNull RecyclerView.ViewHolder viewHolder, int direction) { }
    });
    touchHelper.attachToRecyclerView(chatsView);
    if (pickerDelegate == null && !isInForceTouchMode()) {
      com.dpkydv.nggram.chats.NggramChatSwipe.attach(this, chatsView); // NGgram: Swipe a chat left (Settings › Chat list)
    }

    adapter = chatsView.initWithController(this, this);
    chatsView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    com.dpkydv.nggram.appearance.NggramMotion.stretch(chatsView, com.dpkydv.nggram.appearance.NggramMotion.EDGE_BOTH);
    com.dpkydv.nggram.appearance.NggramMotion.attachScrollLink(this, chatsView, 0);
    if (filter != null)
      chatsView.setTotalRes(filter.getTotalStringRes());
    tdlib.ui().attachViewportToRecyclerView(chatsViewport, chatsView);
    contentView.addView(chatsView);
    if (nggramBirthdaysAllowed()) {
      tdlib.listeners().addOptionsListener(nggramBirthdayListener); // NGgram: contacts' birthdays
      nggramUpdateBirthdays();
    }

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !isInForceTouchMode()) {
      // NGgram M3E: chat selection's actions (pin, mute, archive, delete) in a floating toolbar, centred above the
      // bottom inset (and the bottom folder tabs); the selection app bar keeps close, the count and the overflow
      nggramSelectionToolbar = com.dpkydv.nggram.appearance.NggramR6B2Chat.newChatSelectionToolbar(context, this::nggramOnToolbarAction);
      nggramSelectionToolbar.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(com.dpkydv.nggram.appearance.NggramR6B2Chat.TOOLBAR_HEIGHT), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
      nggramUpdateToolbarMargin();
      addThemeInvalidateListener(nggramSelectionToolbar);
      contentView.addView(nggramSelectionToolbar);
    }

    Views.setScrollBarPosition(chatsView);

    checkDisplayProgress();

    if (!isBaseController()) {
      generateChatSearchView(contentView);
      com.dpkydv.nggram.appearance.NggramM3ChatSearch.attach(this, getChatSearchView()); // NGgram M3E: People row as a tile, Clear button
    }

    updateNetworkStatus(tdlib.connectionState());

    tdlib.listeners().subscribeForGlobalUpdates(this);
    tdlib.cache().subscribeForGlobalUpdates(this);

    Settings.instance().addChatListModeListener(this);
    if (com.dpkydv.nggram.chats.NggramChatListMode.isAnimating() && !nggramModeListening) {
      // NGgram: made while the chat list view springs: its rows follow the spring to the end too
      nggramModeListening = true;
      com.dpkydv.nggram.chats.NggramChatListMode.addFrameListener(nggramModeListener);
    }
    TGLegacyManager.instance().addEmojiListener(this);
    tdlib.context().dateManager().addListener(this);
    tdlib.listeners().addChatFolderListener(chatFolderId(), this);
    tdlib.listeners().subscribeToChatFoldersUpdates(nggramFolderTagsListener); // NGgram

    tdlib.awaitMyUserOrUnauthorizedState(() -> {
      executeOnUiThreadOptional(() -> {
        myUserLoaded = true;
        if (!needAsynchronousAnimation()) {
          executeScheduledAnimation();
        }
      });
    });
    list.initializeList(this, this::displayChats, chatsView.getInitialLoadCount(), () ->
      runOnUiThreadOptional(() -> {
        this.listInitialized = true;
        checkListState();
        if (!needAsynchronousAnimation()) {
          executeScheduledAnimation();
        }
      })
    );

    if (isBaseController()) {
      tdlib.contacts().addListener(this);
      if (filter == null && (chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR || nggramArchiveRow)) { // NGgram: or the first tab while All chats has none
        chatsView.addOnScrollListener(new RecyclerView.OnScrollListener() {
          @Override
          public void onScrollStateChanged (@NonNull RecyclerView recyclerView, int newState) {
            if (hideArchive && archiveCollapsed && chatScrollState == RecyclerView.SCROLL_STATE_IDLE && newState != RecyclerView.SCROLL_STATE_IDLE) {
              LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
              int firstVisiblePosition = manager.findFirstVisibleItemPosition();
              if (firstVisiblePosition == 1) {
                View view = manager.findViewByPosition(1);
                if (view != null && manager.getDecoratedTop(view) == 0) {
                  setArchiveCollapsed(false);
                }
              }
            }
            chatScrollState = newState;
            if (hideArchive) {
              if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
                int firstVisiblePosition = manager.findFirstVisibleItemPosition();
                if (firstVisiblePosition == 0) {
                  setArchiveCollapsed(false);
                  View view = manager.findViewByPosition(firstVisiblePosition);
                  int top = view != null ? -manager.getDecoratedTop(view) : 0;
                  int itemHeight = ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_CHAT);
                  // NGgram: the archive pulled into sight stays only when let go past the threshold (Telegram's "Release
                  // for archive"); once it stays it is a row again, kept while at least half of it shows
                  final boolean nggramPulled = nggramArchivePull != null && nggramArchivePull.isActive() && !nggramArchivePull.isShown();
                  if (nggramPulled ? nggramArchivePull.isReady() : top < itemHeight / 2) {
                    if (nggramPulled) {
                      nggramArchivePull.show(true);
                      adapter.nggramRebindSnoozedRow(); // NGgram Later: kept as a row, the Snoozed row's divider comes back
                    }
                    com.dpkydv.nggram.appearance.NggramMotion.smoothScrollByOr(chatsView, 0, -top);
                  } else {
                    onScrollToTopRequested();
                  }
                } else if (firstVisiblePosition == 1) {
                  View view = manager.findViewByPosition(firstVisiblePosition);
                  setArchiveCollapsed(view == null || manager.getDecoratedTop(view) < 0);
                  nggramResetArchivePull(); // NGgram: out of sight, the next pull starts over
                } else {
                  setArchiveCollapsed(true);
                  nggramResetArchivePull();
                }
              }
            }
          }

          @Override
          public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
            if (hideArchive && !archiveCollapsed && chatScrollState == RecyclerView.SCROLL_STATE_SETTLING && dy > 0 && ((LinearLayoutManager) recyclerView.getLayoutManager()).findFirstVisibleItemPosition() > 0) {
              setArchiveCollapsed(true);
              nggramResetArchivePull();
            }
            if (hideArchive && nggramArchivePull != null) {
              final boolean dragging = recyclerView.getScrollState() == RecyclerView.SCROLL_STATE_DRAGGING;
              if (!dragging && dy < 0 && !nggramFlingStopPending && !nggramArchivePull.isShown() &&
                recyclerView.getScrollState() == RecyclerView.SCROLL_STATE_SETTLING && nggramArchivePullFraction() > 0f) {
                // NGgram: only a pull brings the hidden archive into sight, never a fling (as in Telegram): a fling let go
                // below the top stops as the archive comes in, and the idle state below hides it. Posted, not from
                // inside the fling's own step; the list's own scrolls never come here (they hide it, or it is shown).
                nggramFlingStopPending = true;
                recyclerView.post(() -> {
                  nggramFlingStopPending = false;
                  if (recyclerView.getScrollState() == RecyclerView.SCROLL_STATE_SETTLING) {
                    recyclerView.stopScroll();
                  }
                });
              }
              nggramOnArchivePullScrolled(dragging);
            }
          }
        });
        // NGgram: as in Telegram, letting go of the pulled archive decides at once, no fling carries it on: the fling is
        // eaten before its first step and the idle state (stopScroll sets it) keeps the archive past the threshold and
        // hides it otherwise. A fling up the list before the threshold goes on (Telegram X's rule hides it on the way).
        chatsView.setOnFlingListener(new RecyclerView.OnFlingListener() {
          @Override
          public boolean onFling (int velocityX, int velocityY) {
            if (hideArchive && nggramArchivePull != null && !nggramArchivePull.isShown() && (nggramArchivePull.isReady() || velocityY < 0) &&
              nggramArchivePullFraction() >= 0f) {
              chatsView.stopScroll();
              return true;
            }
            return false;
          }
        });
        hideArchive = archiveCollapsed = nggramNeedHideArchive();
        // NGgram: Telegram's pull for the hidden archive (its text, arrow and tick), drawn by the archive's row
        nggramArchivePull = new com.dpkydv.nggram.chats.NggramArchivePull(chatsView);
        nggramArchivePull.setActive(hideArchive);
        archiveList = tdlib.chatList(ChatPosition.CHAT_LIST_ARCHIVE);
        archiveListListener = new ChatListListener() {
          @Override
          public void onChatListChanged (TdlibChatList chatList, @ChangeFlags int changeFlags) {
            if (BitwiseUtils.hasFlag(changeFlags,
              ChangeFlags.ITEM_ADDED |
                ChangeFlags.ITEM_REMOVED |
                ChangeFlags.ITEM_MOVED
            )) {
              runOnUiThreadOptional(() -> {
                adapter.setNeedArchive(chatList.totalCount() > 0 || com.dpkydv.nggram.chats.NggramLocalArchive.hasAny(tdlib));
                scheduleArchiveUpdate(ChatsAdapter.ArchiveUpdate.ALL);
              });
            }
          }

          @Override
          public void onChatListItemChanged (TdlibChatList chatList, TdApi.Chat chat, @ItemChangeType int changeType) {
            int reason;
            switch (changeType) {
              case ItemChangeType.TITLE:
              case ItemChangeType.UNREAD_AVAILABILITY_CHANGED:
                reason = ChatsAdapter.ArchiveUpdate.ALL;
                break;
              case ItemChangeType.READ_INBOX:
                reason = ChatsAdapter.ArchiveUpdate.COUNTER;
                break;
              case ItemChangeType.LAST_MESSAGE:
              case ItemChangeType.DRAFT:
                reason = ChatsAdapter.ArchiveUpdate.MESSAGE;
                break;
              default:
                return;
            }
            runOnUiThreadOptional(() ->
              scheduleArchiveUpdate(reason)
            );
          }
        };
        adapter.setNeedArchive(archiveList.totalCount() > 0 || com.dpkydv.nggram.chats.NggramLocalArchive.hasAny(tdlib));
        archiveList.subscribeToUpdates(archiveListListener);
        com.dpkydv.nggram.chats.NggramLocalArchive.addListener(nggramLocalArchiveListener); // NGgram: the row for a chat archived on this phone
        archiveList.loadAtLeast(null, 3, null);
        tdlib.settings().addUserPreferenceChangeListener(this);
      }
    }

    if (filter == null) {
      liveLocationHelper = new LiveLocationHelper(this.context, tdlib, 0, null, chatsView, true, this);
      liveLocationHelper.init();
    }

    initializationTime = SystemClock.uptimeMillis();

    return contentView;
  }

  private int archiveUpdateReasons = ChatsAdapter.ArchiveUpdate.NONE;
  private final RateLimiter archiveUpdater = new RateLimiter(() -> {
    int reasons = this.archiveUpdateReasons;
    this.archiveUpdateReasons = ChatsAdapter.ArchiveUpdate.NONE;
    if (BitwiseUtils.hasFlag(reasons, ChatsAdapter.ArchiveUpdate.ALL)) {
      adapter.updateArchive(ChatsAdapter.ArchiveUpdate.ALL);
    } else {
      BitwiseUtils.iterateFlags(reasons, (reason) ->
        adapter.updateArchive(reason)
      );
    }
  }, 15L, Looper.getMainLooper()).setDelayFirstExecution(true);

  private void scheduleArchiveUpdate (int reason) {
    int newReasons = BitwiseUtils.setFlag(archiveUpdateReasons, reason, true);
    if (this.archiveUpdateReasons != newReasons) {
      this.archiveUpdateReasons = newReasons;
      archiveUpdater.run();
    }
  }

  @Override
  protected void onFocusStateChanged () {
    super.onFocusStateChanged();
    if (isFocused()) {
      nggramUpdateSnoozedRow(); // NGgram Later: its next time, after a while away
      int chatFolderId = chatFolderId();
      if (chatFolderId != NO_CHAT_FOLDER_ID && tdlib.isFolderShareable(chatFolderId) && !isFiltered()) {
        startChatFolderNewChatsPolling(chatFolderId);
      }
    } else {
      stopChatFolderNewChatsPolling();
      if (dragTooltip != null) {
        dragTooltip.hideNow(); // NGgram: "Drag chat to reorder" never stays over another screen
      }
    }
  }

  private void startChatFolderNewChatsPolling (int chatFolderId) {
    stopChatFolderNewChatsPolling();
    chatFolderNewChatsPoller = new Poller<>(tdlib, tdlib::chatFolderUpdatePeriodMillis, () -> new TdApi.GetChatFolderNewChats(chatFolderId), (result, error) -> {
      if (result != null) {
        adapter.setSuggestedChatIds(result.chatIds);
        if (nggramArchiveRow && archiveList != null) {
          // NGgram: the folder's new chats card came or went above the archive row (nggramNeedHideArchive)
          boolean hide = nggramNeedHideArchive();
          if (!hide) {
            setArchiveCollapsed(false);
          }
          setHideArchive(hide);
        }
      }
    });
    chatFolderNewChatsPoller.start();
  }

  private void stopChatFolderNewChatsPolling () {
    if (chatFolderNewChatsPoller != null) {
      chatFolderNewChatsPoller.stop();
      chatFolderNewChatsPoller = null;
    }
  }

  @TdlibThread
  private void displayChats (List<TdlibChatListSlice.Entry> entries) {
    int initialLoadCount = chatsView.getInitialLoadCount();
    List<TGChat> parsedChats = new ArrayList<>(entries.size());
    for (TdlibChatList.Entry entry : entries) {
      TGChat parsedChat = new TGChat(this, chatList(), entry.chat, initialLoadCount-- >= 0);
      parsedChat.nggramSetMergeCommunities(nggramMerge); // NGgram
      parsedChats.add(parsedChat);
    }
    runOnUiThreadOptional(() -> {
      initialLoadFinished = true;
      adapter.addMore(parsedChats.toArray(new TGChat[0]));
      nggramUpdateSnoozedRow(); // NGgram Later
    });
  }

  private boolean hideArchive, archiveCollapsed;
  private TdlibChatList archiveList;
  private ChatListListener archiveListListener;
  private final com.dpkydv.nggram.chats.NggramLocalArchive.Listener nggramLocalArchiveListener = (accountId, chatId, archived) -> {
    if (accountId == tdlib.id()) {
      runOnUiThreadOptional(() -> {
        if (adapter != null && archiveList != null) {
          adapter.setNeedArchive(archiveList.totalCount() > 0 || com.dpkydv.nggram.chats.NggramLocalArchive.hasAny(tdlib));
          scheduleArchiveUpdate(ChatsAdapter.ArchiveUpdate.ALL);
        }
      });
    }
  };

  /** NGgram Later: the archive row is pulled up out of sight (Hide archive). */
  public boolean nggramArchiveCollapsed () {
    return archiveCollapsed;
  }

  /**
   * NGgram: hide archive pulls the archive row up under the top of the list, which assumes it is the first item. On a
   * folder that has the archive row (Hide All chats) the folder's new chats card can come before it: the archive stays
   * shown while the card does, and hides again once it goes.
   */
  private boolean nggramNeedHideArchive () {
    return tdlib.settings().needHideArchive() && !(nggramArchiveRow && adapter != null && adapter.hasSuggestedChats()) && !(adapter != null && adapter.nggramShowsBirthdays());
  }

  // NGgram: contacts' birthdays today and in the next days (Telegram's close birthdays), as a card on top of the main
  // chat list. A tap lists them (each opens the chat); Hide hides them for a day (Telegram's HideContactCloseBirthdays).

  private final org.thunderdog.challegram.telegram.TdlibOptionListener nggramBirthdayListener = new org.thunderdog.challegram.telegram.TdlibOptionListener() {
    @Override
    public void onContactCloseBirthdayUsersChanged (TdApi.CloseBirthdayUser[] birthdayUsers) {
      runOnUiThreadOptional(() -> nggramUpdateBirthdays());
    }
  };
  private TdApi.CloseBirthdayUser[] nggramBirthdays;

  private boolean nggramBirthdaysAllowed () {
    return pickerDelegate == null && !isInForceTouchMode() && chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR;
  }

  private void nggramUpdateBirthdays () {
    if (adapter == null || isDestroyed()) {
      return;
    }
    TdApi.CloseBirthdayUser[] users = nggramBirthdaysAllowed() ? tdlib.closeBirthdayUsers() : null;
    nggramBirthdays = users != null && users.length > 0 ? users : null;
    boolean before = adapter.nggramShowsBirthdays();
    if (nggramBirthdays == null) {
      adapter.nggramSetBirthdays(null, null);
    } else {
      long[] chatIds = new long[nggramBirthdays.length];
      java.util.List<String> todayNames = new java.util.ArrayList<>(), names = new java.util.ArrayList<>();
      for (int i = 0; i < nggramBirthdays.length; i++) {
        chatIds[i] = ChatId.fromUserId(nggramBirthdays[i].userId);
        String name = tdlib.cache().userFirstName(nggramBirthdays[i].userId);
        names.add(name);
        if (nggramIsToday(nggramBirthdays[i].birthdate)) {
          todayNames.add(name);
        }
      }
      String text = !todayNames.isEmpty() ?
        Lang.getString(R.string.NggramBirthdaysToday, android.text.TextUtils.join(", ", todayNames)) :
        Lang.getString(R.string.NggramBirthdaysSoon, android.text.TextUtils.join(", ", names));
      adapter.nggramSetBirthdays(chatIds, text);
    }
    if (before != adapter.nggramShowsBirthdays() && archiveList != null) {
      // the card came or went above the archive (nggramNeedHideArchive)
      boolean hide = nggramNeedHideArchive();
      if (!hide) {
        setArchiveCollapsed(false);
      }
      setHideArchive(hide);
    }
  }

  private static boolean nggramIsToday (@Nullable TdApi.Birthdate birthdate) {
    if (birthdate == null) {
      return false;
    }
    java.util.Calendar today = java.util.Calendar.getInstance();
    return birthdate.day == today.get(java.util.Calendar.DAY_OF_MONTH) && birthdate.month == today.get(java.util.Calendar.MONTH) + 1;
  }

  private void nggramShowBirthdays () {
    TdApi.CloseBirthdayUser[] users = nggramBirthdays;
    if (users == null) {
      return;
    }
    int count = Math.min(users.length, 5);
    int[] ids = new int[count + 1];
    String[] titles = new String[count + 1];
    int[] colors = new int[count + 1];
    int[] icons = new int[count + 1];
    int[] userIds = {R.id.btn_nggramBirthday0, R.id.btn_nggramBirthday1, R.id.btn_nggramBirthday2, R.id.btn_nggramBirthday3, R.id.btn_nggramBirthday4};
    for (int i = 0; i < count; i++) {
      TdApi.CloseBirthdayUser user = users[i];
      ids[i] = userIds[i];
      String when = nggramIsToday(user.birthdate) ? Lang.getString(R.string.NggramBirthdayTodayShort) : Lang.getBirthdate(user.birthdate, false, false).toString();
      titles[i] = Lang.getString(R.string.NggramBirthdayLine, tdlib.cache().userDisplayName(user.userId, false, false), when);
      colors[i] = OptionColor.NORMAL;
      icons[i] = R.drawable.baseline_cake_variant_24;
    }
    ids[count] = R.id.btn_nggramBirthdaysHide;
    titles[count] = Lang.getString(R.string.NggramBirthdaysHide);
    colors[count] = OptionColor.NORMAL;
    icons[count] = R.drawable.baseline_close_24;
    showOptions(Lang.getString(R.string.NggramBirthdaysTitle), ids, titles, colors, icons, (itemView, id) -> {
      if (id == R.id.btn_nggramBirthdaysHide) {
        tdlib.send(new TdApi.HideContactCloseBirthdays(), (ok, error) -> { });
        adapter.nggramSetBirthdays(null, null);
        nggramBirthdays = null;
        nggramUpdateBirthdaysArchive();
      } else {
        for (int i = 0; i < count; i++) {
          if (id == userIds[i]) {
            tdlib.ui().openPrivateChat(this, users[i].userId, null);
            break;
          }
        }
      }
      return true;
    });
  }

  private void nggramUpdateBirthdaysArchive () {
    if (archiveList != null) {
      boolean hide = nggramNeedHideArchive();
      if (!hide) {
        setArchiveCollapsed(false);
      }
      setHideArchive(hide);
    }
  }

  private int chatScrollState = RecyclerView.SCROLL_STATE_IDLE;

  // NGgram: Telegram's pull for the hidden archive (com.dpkydv.nggram.chats.NggramArchivePull)

  @Nullable private com.dpkydv.nggram.chats.NggramArchivePull nggramArchivePull;
  /** The pull's resistance: the part of a pixel the list still owes the finger (nggramArchivePullDy). */
  private float nggramPullRemainder;
  /** A fling carrying the hidden archive into sight is being stopped (one post at a time). */
  private boolean nggramFlingStopPending;

  /** The hidden archive's pull, drawn by the archive's row; null on lists that never hide it. */
  @Nullable
  public com.dpkydv.nggram.chats.NggramArchivePull nggramArchivePull () {
    return nggramArchivePull;
  }

  private void nggramResetArchivePull () {
    if (nggramArchivePull != null && nggramArchivePull.reset() && adapter != null) {
      adapter.nggramRebindSnoozedRow(); // NGgram Later: no divider under an archive gone back to waiting
    }
  }

  /**
   * NGgram: the hidden archive is no row now (Hidden, not kept by a pull): pulled up out of sight, waiting right above
   * the top for a pull, or being pulled. The Snoozed row under it draws no divider then.
   */
  public boolean nggramArchiveHiddenNow () {
    return hideArchive && nggramArchivePull != null && nggramArchivePull.isActive() && !nggramArchivePull.isShown();
  }

  /**
   * NGgram: {@link #nggramArchiveHiddenNow()} with the row after the archive at the list's top: the list is at its top
   * (ChatsRecyclerView.canScrollVertically, for the lifted bars and the extended FAB), the hidden archive above it is
   * no scroll position.
   */
  public boolean nggramArchiveWaitsAbove () {
    return nggramArchiveHiddenNow() && chatsView != null && adapter != null && adapter.hasArchive() && nggramRowAfterArchiveAtTop();
  }

  /**
   * NGgram: how far the list is from its top, in px, for the stories row over it (NggramStoriesRow): 0 at the top (the
   * hidden archive above it is no scroll position), less while the archive is pulled into sight, Page.FAR once the first
   * row has left the screen.
   */
  public int nggramScrolledFromTop () {
    final LinearLayoutManager manager = chatsView != null && adapter != null ? (LinearLayoutManager) chatsView.getLayoutManager() : null;
    if (manager == null || chatsView.getChildCount() == 0) {
      return 0; // nothing laid out yet
    }
    final int top = nggramArchiveHiddenNow() && adapter.hasArchive() ? adapter.getArchiveItemPosition() + 1 : 0;
    final View view = manager.findViewByPosition(top);
    if (view != null) {
      return chatsView.getPaddingTop() - manager.getDecoratedTop(view);
    }
    final int first = manager.findFirstVisibleItemPosition();
    return first != RecyclerView.NO_POSITION && first < top ? -1 : com.dpkydv.nggram.stories.NggramStoriesRow.Page.FAR;
  }

  /** NGgram: the row after the archive's is laid out with its top at the list's top or below. */
  private boolean nggramRowAfterArchiveAtTop () {
    final int position = adapter.getArchiveItemPosition();
    final LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    final View next = position != -1 && manager != null ? manager.findViewByPosition(position + 1) : null;
    return next != null && manager.getDecoratedTop(next) >= chatsView.getPaddingTop();
  }

  /**
   * How much of the hidden archive's row is in sight (0..1) while it can be pulled down, 0 while it waits right above
   * the top (not laid out yet), or -1: not hidden, pulled up out of reach (collapsed) or away from the top.
   */
  private float nggramArchivePullFraction () {
    if (nggramArchivePull == null || !nggramArchivePull.isActive() || !hideArchive || archiveCollapsed || chatsView == null || adapter == null || !adapter.hasArchive()) {
      return -1f;
    }
    final int position = adapter.getArchiveItemPosition();
    if (position == -1) {
      return -1f;
    }
    final LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    if (manager == null) {
      return -1f;
    }
    final View view = manager.findViewByPosition(position);
    if (view == null) {
      final View next = manager.findViewByPosition(position + 1);
      return next != null && manager.getDecoratedTop(next) >= chatsView.getPaddingTop() ? 0f : -1f;
    }
    final int height = view.getHeight();
    if (height <= 0) {
      return -1f;
    }
    final float fraction = (view.getBottom() - chatsView.getPaddingTop()) / (float) height;
    return fraction < 0f ? 0f : fraction > 1f ? 1f : fraction;
  }

  /** The row that pulls, tick and redraw as the list moves; the finger's pull past the threshold arms it. */
  private void nggramOnArchivePullScrolled (boolean dragging) {
    final float fraction = nggramArchivePullFraction();
    if (fraction < 0f) {
      return;
    }
    final View row = chatsView.getLayoutManager() != null ? chatsView.getLayoutManager().findViewByPosition(adapter.getArchiveItemPosition()) : null;
    if (dragging) {
      nggramArchivePull.onPull(fraction, row);
    } else {
      nggramArchivePull.onMoved(row);
    }
  }

  /**
   * ChatsRecyclerView's layout manager: the distance the list moves for a finger's {@code dy}. Pulling the hidden
   * archive down (dy &lt; 0 while dragging, before it stays) is harder the more of it shows, as in Telegram.
   */
  public int nggramArchivePullDy (int dy) {
    if (dy >= 0 || nggramArchivePull == null || nggramArchivePull.isShown() || chatsView == null || chatsView.getScrollState() != RecyclerView.SCROLL_STATE_DRAGGING) {
      nggramPullRemainder = 0f;
      return dy;
    }
    final float fraction = nggramArchivePullFraction();
    if (fraction < 0f) {
      nggramPullRemainder = 0f;
      return dy;
    }
    // The part of a pixel left over goes into the next step: slow pulls (a pixel or two per event) resist as fast ones
    final float exact = dy * com.dpkydv.nggram.chats.NggramArchivePull.pullFactor(fraction) + nggramPullRemainder;
    final int step = (int) exact;
    nggramPullRemainder = exact - step;
    return step;
  }

  public boolean isPullingArchive () {
    if (!hideArchive || adapter == null || !adapter.hasArchive())
      return false;
    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    return manager.findFirstVisibleItemPosition() == adapter.getArchiveItemPosition();
  }

  private void setArchiveCollapsed (boolean collapsed) {
    if (this.archiveCollapsed != collapsed) {
      if (chatsView == null) {
        this.archiveCollapsed = collapsed;
      } else {
        this.archiveCollapsed = collapsed;
        UI.post(() -> {
          if (!isDestroyed()) {
            int archivePosition = adapter.getArchiveItemPosition();
            if (archivePosition != -1) {
              chatsView.saveScrollPosition();
              adapter.notifyItemChanged(archivePosition);
              adapter.nggramRebindSnoozedRow(); // NGgram Later: its divider shows only under an archive in sight
              chatsView.restoreScrollPosition();
            }
          }
        });
      }
    }
  }

  private void setHideArchive (boolean hide) {
    if (this.archiveList != null && this.hideArchive != hide) {
      this.hideArchive = hide;
      if (nggramArchivePull != null) {
        nggramArchivePull.setActive(hide); // NGgram: a pull only while it is hidden
      }
      // NGgram: pinned (Settings, a backup) while it was pulled up out of sight or waiting above the top: the row comes
      // back, into sight when the list was at its top (the restored scroll position keeps the next row at the top)
      final boolean nggramShowPinned = !hide && chatsView != null && adapter != null && adapter.hasArchive() && nggramRowAfterArchiveAtTop();
      if (!hide) {
        setArchiveCollapsed(false);
      }
      if (chatsView == null) {
        return;
      }
      if (!hide) {
        adapter.nggramRebindSnoozedRow(); // NGgram Later: its divider under the archive row again
        if (nggramShowPinned) {
          UI.post(() -> { // after setArchiveCollapsed's own post
            if (!isDestroyed() && chatsView != null && !hideArchive) {
              ((LinearLayoutManager) chatsView.getLayoutManager()).scrollToPositionWithOffset(0, 0);
            }
          });
        }
      }
      adapter.notifyLastItemChanged();
      if (hide) {
        if (nggramArchivePull != null && ((LinearLayoutManager) chatsView.getLayoutManager()).findFirstVisibleItemPosition() == 0) {
          nggramArchivePull.show(false); // NGgram: hidden while in sight: it scrolls away as a row, without the pull over it
        }
        onHideArchiveRequested();
        // TODO scroll by so it becomes invisible
        // if it is not visible, just invalidate decoration
      }
    }
  }

  private void onHideArchiveRequested () {
    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    int firstVisiblePosition = manager.findFirstVisibleItemPosition();
    if (firstVisiblePosition == 0) {
      View view = manager.findViewByPosition(0);
      if (view != null) {
        int top = Math.max(0, manager.getDecoratedTop(view));
        int bottom = Math.max(0, manager.getDecoratedBottom(view));
        com.dpkydv.nggram.appearance.NggramMotion.smoothScrollByOr(chatsView, 0, (bottom - top));
      }
      if (parentController != null) {
        parentController.showComposeWrap(this);
      }
    } else {
      setArchiveCollapsed(true);
    }
  }

  @Override
  public void onChatListModeChanged (int newChatListMode) {
    if (adapter != null) {
      nggramCaptureModeAnchor(); // NGgram: before the rows change, the first one on screen keeps its place
      adapter.checkChatListMode();
      if (chatsView != null) {
        chatsView.nggramUpdateLoadCounts();
      }
      if (com.dpkydv.nggram.chats.NggramChatListMode.isAnimating()) {
        if (!nggramModeListening) {
          nggramModeListening = true;
          com.dpkydv.nggram.chats.NggramChatListMode.addFrameListener(nggramModeListener);
        }
      } else {
        nggramModeAnchor = RecyclerView.NO_POSITION;
        nggramRelayoutRows();
      }
    }
  }

  // NGgram: the rows spring to the new chat list view (NggramChatListMode). Each frame they are measured again, the
  // first chat on screen stays where it was (in proportion to its height) and the collapsed archive's offset follows.
  // A list off screen (another page in front, a folder not shown) does nothing per frame and takes the final height.

  private boolean nggramModeListening;
  private int nggramModeAnchor = RecyclerView.NO_POSITION;
  private long nggramModeAnchorChatId;
  private float nggramModeAnchorRatio;

  private final com.dpkydv.nggram.chats.NggramChatListMode.Listener nggramModeListener = new com.dpkydv.nggram.chats.NggramChatListMode.Listener() {
    @Override
    public void onChatListModeFrame () {
      nggramOnModeFrame();
    }

    @Override
    public void onChatListModeEnd () {
      nggramOnModeEnd();
    }
  };

  private final Rect nggramTmpRect = new Rect();

  private boolean nggramListOnScreen () {
    // The folder pages next to the one shown are attached as well (the pager keeps one on each side): only a list with
    // some of it in the window counts
    return chatsView != null && chatsView.getParent() != null && chatsView.getWindowToken() != null &&
      chatsView.isShown() && chatsView.getGlobalVisibleRect(nggramTmpRect);
  }

  private void nggramCaptureModeAnchor () {
    nggramModeAnchor = RecyclerView.NO_POSITION;
    if (!com.dpkydv.nggram.chats.NggramChatListMode.isAnimating() || !nggramListOnScreen() ||
      chatsView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE || (animatorFlags & ANIMATOR_FLAG_DRAGGING) != 0 ||
      !(chatsView.getLayoutManager() instanceof LinearLayoutManager)) {
      return;
    }
    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    for (int i = 0; i < chatsView.getChildCount(); i++) {
      View view = chatsView.getChildAt(i);
      if (!(view instanceof ChatView) || view.getMeasuredHeight() <= 0) {
        continue;
      }
      TGChat chat = ((ChatView) view).getChat();
      int position = chatsView.getChildAdapterPosition(view);
      if (chat == null || position == RecyclerView.NO_POSITION || (chat.isArchive() && archiveCollapsed)) {
        continue; // the collapsed archive sits above the screen
      }
      // scrollToPositionWithOffset counts from the list's top padding
      int top = manager.getDecoratedTop(view) - chatsView.getPaddingTop();
      if (manager.getDecoratedBottom(view) <= chatsView.getPaddingTop()) {
        continue;
      }
      if (nggramModeAnchor == RecyclerView.NO_POSITION || position < nggramModeAnchor) {
        nggramModeAnchor = position;
        nggramModeAnchorChatId = chat.getChatId();
        nggramModeAnchorRatio = (float) top / (float) view.getMeasuredHeight();
      }
    }
  }

  private void nggramRelayoutRows () {
    if (chatsView == null) {
      return;
    }
    for (int i = 0; i < chatsView.getChildCount(); i++) {
      View view = chatsView.getChildAt(i);
      if (view instanceof ChatView) {
        // RecyclerView skips measuring a child whose specs did not change, this one's height did
        view.requestLayout();
        view.invalidate();
      }
    }
    if (hideArchive || archiveCollapsed) {
      chatsView.invalidateItemDecorations(); // the collapsed archive's offset and the bottom padding follow the height
    }
  }

  private void nggramOnModeFrame () {
    if (!nggramListOnScreen()) {
      return;
    }
    if (nggramModeAnchor != RecyclerView.NO_POSITION) {
      TGChat anchorChat = adapter != null ? adapter.getChatByItemPosition(nggramModeAnchor) : null;
      if (anchorChat == null || anchorChat.getChatId() != nggramModeAnchorChatId || chatsView.getScrollState() != RecyclerView.SCROLL_STATE_IDLE ||
        (animatorFlags & ANIMATOR_FLAG_DRAGGING) != 0) {
        nggramModeAnchor = RecyclerView.NO_POSITION; // the list changed or the finger took over
      } else {
        LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
        manager.scrollToPositionWithOffset(nggramModeAnchor, Math.round(nggramModeAnchorRatio * com.dpkydv.nggram.chats.NggramChatListMode.rowHeightPx()));
      }
    }
    nggramRelayoutRows();
  }

  private void nggramOnModeEnd () {
    nggramModeListening = false;
    com.dpkydv.nggram.chats.NggramChatListMode.removeFrameListener(nggramModeListener);
    nggramModeAnchor = RecyclerView.NO_POSITION;
    if (adapter != null) {
      adapter.nggramEndModeTransition();
    }
    if (chatsView != null) {
      chatsView.nggramUpdateLoadCounts();
      nggramRelayoutRows();
      // Shorter rows may have left the screen without chats to fill it
      chatsView.post(() -> {
        if (isDestroyed() || chatsView == null || adapter == null || !ableToLoadMore()) {
          return;
        }
        LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
        int lastVisiblePosition = manager != null ? manager.findLastVisibleItemPosition() : RecyclerView.NO_POSITION;
        if (lastVisiblePosition != RecyclerView.NO_POSITION && lastVisiblePosition + 15 >= adapter.getItemCount()) {
          requestLoadMore();
        }
      });
    }
  }

  public boolean isLaunching () {
    return initializationTime == 0 || SystemClock.uptimeMillis() - initializationTime <= 1000l;
  }

  public boolean needLiveLocationClick () {
    return chatsView != null && liveLocationHelper != null && liveLocationHelper.isVisible();
  }

  public void onLiveLocationClick (float x, float y) {
    if (needLiveLocationClick() && chatsView != null) {
      RecyclerView.LayoutManager manager = chatsView.getLayoutManager();
      View view = manager.findViewByPosition(getLiveLocationPosition());
      int top = view != null ? view.getTop() : 0;
      if (top > 0) {
        int decoratedTop = manager.getDecoratedTop(view);
        if (/*view instanceof ChatView && */decoratedTop < top && y < top && y >= decoratedTop) {
          y -= decoratedTop;
          chatsView.stopScroll();
          liveLocationHelper.onClickAt(x, y);
        }
      }
    }
  }

  @Override
  public boolean onBeforeVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {
    if (chatsView == null || !(parentController != null ? parentController.isFocused() : isFocused()) || !adapter.hasChats()) {
      return false;
    }

    LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
    int i = manager.findFirstVisibleItemPosition();
    if (i != 0) {
      return false;
    }

    if (willAnimate) {
      setAnimatorFlag(ANIMATOR_FLAG_LOCATION, true);
      return true;
    }

    return false;
  }

  @Override
  public void onAfterVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {
    if (chatsView != null && adapter.hasChats()) {
      int position = getLiveLocationPosition();
      adapter.notifyItemChanged(position);
      if (position > 0) {
        adapter.notifyItemChanged(position - 1);
      }
      if (adapter.hasArchive() && hideArchive) {
        adapter.notifyLastItemChanged();
      }
    }
  }

  public int getLiveLocationPosition () {
    if (adapter.hasSuggestedChats()) {
      return 0;
    }
    if (adapter.hasChats()) {
      return adapter.getItemPositionByChatIndex(adapter.hasArchive() ? 1 : 0); // NGgram Later: below the Snoozed row too
    }
    return 0;
  }

  @Override
  public void onApplyVisibility (LiveLocationHelper helper, boolean isVisible, float visibilityFactor, boolean finished) {
    if (finished) {
      setAnimatorFlag(ANIMATOR_FLAG_LOCATION, false);
    }
  }

  private static final int ANIMATOR_FLAG_DRAGGING = 1;
  private static final int ANIMATOR_FLAG_LOCATION = 1 << 1;

  private int animatorFlags;

  private CustomItemAnimator chatsAnimator;

  private void setAnimatorFlag (int flag, boolean isEnabled) {
    if (isDestroyed() || chatsView == null) {
      return;
    }
    int flags = BitwiseUtils.setFlag(animatorFlags, flag, isEnabled);
    if (this.animatorFlags != flags) {
      boolean hadAnimator = this.animatorFlags != 0;
      boolean hasAnimator = flags != 0;
      this.animatorFlags = flags;
      if (hadAnimator != hasAnimator) {
        if (hasAnimator) {
          chatsView.setItemAnimator(nggramChatsAnimator());
        } else {
          chatsView.setItemAnimator(nggramIdleAnimator());
        }
      }
    }
  }

  private CustomItemAnimator nggramChatsAnimator () {
    if (chatsAnimator == null) {
      chatsAnimator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 180l) {
        @Override
        protected void setAlpha (View view, float value) {
          if ((animatorFlags & ANIMATOR_FLAG_LOCATION) == 0) {
            super.setAlpha(view, value);
          }
        }
      };
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        // NGgram: a row that only changed (new message, read, typing) redraws in place, no crossfade
        chatsAnimator.setSupportsChangeAnimations(false);
      }
    }
    return chatsAnimator;
  }

  /** NGgram: the chat list keeps its spring animator with Expressive design; Telegram X runs without one. */
  @Nullable
  private CustomItemAnimator nggramIdleAnimator () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? nggramChatsAnimator() : null;
  }

  @Override
  public RecyclerView provideRecyclerView () {
    return chatsView;
  }

  @Override
  public boolean onKeyboardStateChanged (boolean visible) {
    return super.onKeyboardStateChanged(visible);/*if (composeWrap != null) {
      composeWrap.setVisibility(visible ? View.GONE : View.VISIBLE);
    }*/
  }

  private String getHeaderText () {
    return Lang.getString(getHeaderResource());
  }

  private int getHeaderResource () {
    if (pickerDelegate != null) {
      return pickerDelegate.getTitleStringRes();
    }
    if (filter instanceof com.dpkydv.nggram.chats.NggramHiddenChats.Filter) {
      return R.string.NggramHiddenChats; // NGgram
    }
    if (filter != null) {
      return R.string.Chats;
    }
    switch (chatList().getConstructor()) {
      case TdApi.ChatListArchive.CONSTRUCTOR:
        return R.string.ArchiveTitle;
      case TdApi.ChatListMain.CONSTRUCTOR:
      default:
        return R.string.general_Messages;
    }
  }

  @Override
  protected boolean useGraySearchHeader () {
    return true;
  }

  @Override
  public void onScrollToTopRequested () {
    if (adapter != null && adapter.hasChats() && chatsView != null) {
      chatsView.stopScroll();

      LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
      int pinnedItemCount = adapter.getHeaderChatCount(true, null);
      int chatItemHeight = ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_CHAT);

      int firstVisiblePosition = manager.findFirstVisibleItemPosition();
      if (firstVisiblePosition == RecyclerView.NO_POSITION) {
        return;
      }

      int totalScrollBy = chatItemHeight * firstVisiblePosition;
      int separatorItemCount = firstVisiblePosition;
      int chatsCount = adapter.getChatCount();
      final int nggramRowExtra = nggramSnoozedRowExtra(firstVisiblePosition > adapter.nggramSnoozedRowPosition() && adapter.nggramShowsSnoozedRow(), chatItemHeight);
      totalScrollBy += nggramRowExtra; // NGgram Later
      if (nggramRowExtra != 0 && !adapter.hasArchive()) {
        separatorItemCount--;
      }

      // NGgram Later: with the Snoozed row between the archive and the pinned chats, the archive's group gap is below the
      // row (only above the first visible item once the row is), and the pinned chats start one position later
      final boolean nggramRowAfterArchive = adapter.hasArchive() && adapter.nggramShowsSnoozedRow();
      if (adapter.hasArchive() && chatsCount > 1 && firstVisiblePosition > 0) {
        if (!nggramRowAfterArchive || firstVisiblePosition > adapter.nggramSnoozedRowPosition()) {
          separatorItemCount--;
          totalScrollBy += (liveLocationHelper != null && liveLocationHelper.isVisible() ? LiveLocationHelper.height() + Screen.dp(1f) : Screen.dp(12f));
        }
        pinnedItemCount--;
        chatsCount--;
      }

      if (!adapter.hasArchive() && !adapter.nggramShowsSnoozedRow() && liveLocationHelper != null && liveLocationHelper.isVisible() && firstVisiblePosition >= getLiveLocationPosition()) {
        totalScrollBy += LiveLocationHelper.height();
      }

      if (pinnedItemCount != 0 && chatsCount > pinnedItemCount && firstVisiblePosition > pinnedItemCount + (nggramRowAfterArchive ? 1 : 0)) {
        separatorItemCount--;
        totalScrollBy += Screen.dp(12f);
      }

      totalScrollBy += separatorItemCount * Screen.separatorSize();

      if (adapter.hasArchive() && hideArchive) {
        totalScrollBy -= chatItemHeight + (adapter.nggramShowsSnoozedRow() ? Screen.separatorSize() : liveLocationHelper != null && liveLocationHelper.isVisible() ? Screen.dp(1f) : Screen.dp(12f)); // NGgram Later
      }

      if (adapter.hasSuggestedChats()) {
        totalScrollBy += ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS);
      }

      View firstView = manager.findViewByPosition(firstVisiblePosition);
      if (firstView != null) {
        totalScrollBy -= manager.getDecoratedTop(firstView); // firstView.getTop();
      }
      com.dpkydv.nggram.appearance.NggramMotion.smoothScrollByOr(chatsView, 0, -totalScrollBy);
    }
  }

  protected int calculateTotalScrollContentHeight () {
    int pinnedItemCount = adapter.getHeaderChatCount(true, null);
    int chatHeight = ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_CHAT);

    int chatsCount = adapter.getChatCount();

    int totalScrollBy = chatHeight * chatsCount;
    int separatorItemCount = chatsCount;
    if (adapter.nggramShowsSnoozedRow()) {
      // NGgram Later: the Snoozed row and the archive's gap (now below it); the archive keeps a separator
      totalScrollBy += nggramSnoozedRowExtra(true, chatHeight) + chatHeight + (adapter.hasArchive() ? Screen.separatorSize() : 0);
    }

    if (adapter.hasArchive() && chatsCount > 1) {
      separatorItemCount--;
      totalScrollBy += (liveLocationHelper != null && liveLocationHelper.isVisible() ? LiveLocationHelper.height() + Screen.dp(1f) : Screen.dp(12f));
      pinnedItemCount--;
      chatsCount--;
    }

    if (!adapter.hasArchive() && !adapter.nggramShowsSnoozedRow() && liveLocationHelper != null && liveLocationHelper.isVisible()) {
      totalScrollBy += LiveLocationHelper.height();
    }

    if (pinnedItemCount != 0 && chatsCount > pinnedItemCount) {
      separatorItemCount--;
      totalScrollBy += Screen.dp(12f);
    }

    totalScrollBy += separatorItemCount * Screen.separatorSize();

    if (adapter.hasArchive() && hideArchive) {
      totalScrollBy -= chatHeight + (adapter.nggramShowsSnoozedRow() ? Screen.separatorSize() : liveLocationHelper != null && liveLocationHelper.isVisible() ? Screen.dp(1f) : Screen.dp(12f)); // NGgram Later
    }

    totalScrollBy += ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_INFO);

    if (adapter.hasSuggestedChats()) {
      totalScrollBy += ChatsViewHolder.measureHeightForType(ChatsAdapter.VIEW_TYPE_SUGGESTED_CHATS);
    }

    return totalScrollBy;
  }

  /**
   * NGgram Later: what the Snoozed row adds to the scroll sums when it is above ({@code above}): its height in place of a
   * chat row's (they count it as one), and without an archive the split's gap below it (the archive's otherwise).
   */
  private int nggramSnoozedRowExtra (boolean above, int chatItemHeight) {
    if (!above) {
      return 0;
    }
    int extra = Screen.dp(com.dpkydv.nggram.later.NggramSnoozedRowView.ROW_HEIGHT_DP) - chatItemHeight;
    if (!adapter.hasArchive()) {
      extra += liveLocationHelper != null && liveLocationHelper.isVisible() ? LiveLocationHelper.height() + Screen.dp(1f) : Screen.dp(12f);
    }
    return extra;
  }

  public void updateNetworkStatus (int state) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: NggramConnection decides what the title shows (debounced, with a fade-through)
      if (state == ConnectionState.CONNECTED) {
        shareIntentIfReady();
      }
      nggramUpdateConnectionTitle(false);
      return;
    }
    if (state == ConnectionState.CONNECTED) {
      shareIntentIfReady();
      setName(getHeaderText());
    } else {
      setName(tdlib.connectionStateText());
    }
  }

  @Override
  public int getId () {
    return R.id.controller_chats;
  }

  @Override
  public int getBackButton () {
    return isBaseController() ? BackHeaderButton.TYPE_MENU : BackHeaderButton.TYPE_BACK;
  }

  private boolean isBaseController () {
    return pickerDelegate == null && ((getArguments() != null && getArguments().isBaseController) || TD.isChatListMain(chatList())); // FIXME replace with indexInStack() == 0
  }

  @Override
  protected int getMenuId () {
    return isBaseController() ? R.id.menu_passcode : isArchiveChatList() ? R.id.menu_archive : R.id.menu_search;
  }

  private boolean isArchiveChatList () {
    return pickerDelegate == null && !isFiltered() && TD.isChatListArchive(chatList());
  }

  @Override
  public View getViewForApplyingOffsets () {
    return chatsView;
  }

  @Override
  public void onPrepareToShow () {
    super.onPrepareToShow();
    if (isBaseController()) {
      if (headerView != null) {
        headerView.updateLockButton(getMenuId());
      }
    }
    updateNetworkStatus(tdlib.connectionState());
    updateSelectButtons();
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_passcode) {
      if (isBaseController()) {
        header.addLockButton(menu);
      }
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_archive) {
      header.addButton(menu, R.id.menu_btn_settings, R.drawable.baseline_settings_24, 49f, this, getHeaderIconColorId());
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, getSearchHeaderIconColorId(), getSearchBackButtonResource());
    } else if (id == R.id.menu_chatBulkActions) {// Pin / unpin
      // Mute / unmute
      // Delete
      // More

      int totalButtonsCount = 0;
      boolean value;
      int mode;

      int iconColorId = getSelectHeaderIconColorId();

      mode = canPinUnpinSelectedChats();
      header.addButton(menu, R.id.menu_btn_pinUnpin, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = shouldShowPin(mode)) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      mode = canMuteUnmuteSelectedChats();
      header.addButton(menu, R.id.menu_btn_muteUnmute, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = mode != ACTION_MODE_NONE) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      mode = canDeleteSelectedChats();
      header.addDeleteButton(menu, this, iconColorId)
        .setVisibility((value = mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      header.addMoreButton(menu, this, getSelectHeaderIconColorId());
      nggramHideHeaderActions(menu, null); // NGgram M3E: they are on the floating toolbar
    }
  }

  public final void updateSelectButtons () {
    NavigationController navigation = getParentOrSelf().navigationController();
    HeaderView headerView = navigation != null ? navigation.getHeaderView() : null;
    if (headerView != null) {
      int totalButtonsCount = 0;
      boolean value;
      int mode;
      mode = canPinUnpinSelectedChats();
      headerView.updateButton(R.id.menu_chatBulkActions, R.id.menu_btn_pinUnpin, (value = shouldShowPin(mode)) ? View.VISIBLE : View.GONE, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24);
      if (value) totalButtonsCount++;
      mode = canMuteUnmuteSelectedChats();
      headerView.updateButton(R.id.menu_chatBulkActions, R.id.menu_btn_muteUnmute, (value = mode != ACTION_MODE_NONE) ? View.VISIBLE : View.GONE, mode == ACTION_MODE_ALL_ENABLED ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_24);
      if (value) totalButtonsCount++;
      mode = canDeleteSelectedChats();
      headerView.updateButton(R.id.menu_chatBulkActions, R.id.menu_btn_delete, (value = mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      nggramHideHeaderActions(null, headerView); // NGgram M3E: they are on the floating toolbar
    }
    nggramUpdateSelectionToolbar(true); // NGgram M3E
  }

  private static final int ACTION_MODE_NONE = 0;
  private static final int ACTION_MODE_ALL_ENABLED = 1;
  private static final int ACTION_MODE_ALL_DISABLED = 2;
  private static final int ACTION_MODE_MIXED = 3;

  private int getActionMode (Filter<TdApi.Chat> filter, @Nullable Filter<TdApi.Chat> ignoreFilter) {
    if (selectedChats == null || selectedChats.size() == 0)
      return ACTION_MODE_NONE;
    boolean baseValue = false;
    int count = 0;
    for (int i = 0; i < selectedChats.size(); i++) {
      TdApi.Chat chat = tdlib.chatStrict(selectedChats.keyAt(i));
      if (ignoreFilter != null && !ignoreFilter.accept(chat))
        continue;
      boolean value = filter.accept(chat);
      if (count == 0) {
        baseValue = value;
      } else if (value != baseValue) {
        return ACTION_MODE_MIXED;
      }
      count++;
    }
    return count == 0 ? ACTION_MODE_NONE : baseValue ? ACTION_MODE_ALL_ENABLED : ACTION_MODE_ALL_DISABLED;
  }

  private boolean shouldShowPin (int mode) {
    return mode != ACTION_MODE_NONE && mode != ACTION_MODE_MIXED;
  }

  private int canDeleteSelectedChats () {
    return getActionMode(chat -> tdlib.isSelfChat(chat.id), tdlib::chatAvailable);
  }

  private int canPinUnpinSelectedChats () {
    return getActionMode(chat -> ChatPosition.isPinned(chat, chatList), null);
  }

  private int canMuteUnmuteSelectedChats () {
    return getActionMode(tdlib::chatNotificationsEnabled, chat -> !tdlib.isSelfChat(chat.id));
  }

  @Override
  protected int getSelectMenuId () {
    return R.id.menu_chatBulkActions;
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.menu_btn_search) {
      openSearchMode();
    } else if (id == R.id.menu_btn_settings) {
      if (isArchiveChatList()) {
        SettingsArchiveChatListController c = new SettingsArchiveChatListController(context, tdlib);
        navigateTo(c);
      }
    } else if (id == R.id.menu_btn_clear) {
      clearSearchInput();
    } else if (id == R.id.menu_btn_more) {
      if (selectedChats == null || selectedChats.isEmpty()) {
        return;
      }
      // Archive / unarchive
      // Mark as Read / Unread
      // Report
      // Clear History
      // Block user
      // Clear from cache?

      int size = 2;
      IntList ids = new IntList(size);
      StringList strings = new StringList(size);
      IntList icons = new IntList(size);

      int canArchive = 0, canUnarchive = 0;
      int canMarkAsRead = 0, canMarkAsUnread = 0;
      int canReportSpam = 0;
      int canBlock = 0, canUnblock = 0;
      int canClearHistory = 0;
      for (int i = 0; i < selectedChats.size(); i++) {
        TdApi.Chat chat = selectedChats.valueAt(i);
        if (tdlib.canArchiveOrUnarchiveChat(chat) || com.dpkydv.nggram.chats.NggramLocalArchive.canArchiveLocally(tdlib, chat)) {
          if (ChatPosition.isArchived(chat) || com.dpkydv.nggram.chats.NggramLocalArchive.isArchived(tdlib, chat.id)) {
            canUnarchive++;
          } else {
            canArchive++;
          }
        }
        if (!tdlib.isSelfChat(chat.id) && tdlib.canClearHistory(chat)) {
          canClearHistory++;
        }
        if (tdlib.canMarkAsRead(chat)) {
          canMarkAsRead++;
        } else {
          canMarkAsUnread++;
        }
        if (tdlib.canReportChatSpam(chat))
          canReportSpam++;
        TdApi.BlockList blockList = tdlib.chatBlockList(chat);
        if (blockList != null && blockList.getConstructor() == TdApi.BlockListMain.CONSTRUCTOR) {
          canUnblock++;
        } else {
          canBlock++;
        }
      }

      if (nggramSelectionToolbar != null) {
        canArchive = canUnarchive = 0; // NGgram M3E: archive is on the floating toolbar
      }

      if (selectedChats.size() < tdlib.getCounter(chatList()).totalChatCount) {
        ids.append(R.id.more_btn_selectAll);
        strings.append(R.string.SelectMore);
        icons.append(R.drawable.baseline_playlist_add_check_24);
      }

      if (canArchive + canUnarchive > 0) {
        ids.append(canUnarchive > 0 ? R.id.more_btn_unarchive : R.id.more_btn_archive);
        strings.append(canUnarchive > 0 ? R.string.Unarchive : R.string.Archive);
        icons.append(canUnarchive > 0 ? R.drawable.baseline_unarchive_24 : R.drawable.baseline_archive_24);
      }

      if (Settings.instance().chatFoldersEnabled()) {
        if (TD.isChatListMain(chatList()) || TD.isChatListArchive(chatList())) {
          ids.append(R.id.more_btn_addToFolder);
          strings.append(R.string.AddToFolder);
          icons.append(R.drawable.templarian_baseline_folder_plus_24);
        } else if (TD.isChatListFolder(chatList())) {
          ids.append(R.id.more_btn_removeFromFolder);
          strings.append(R.string.RemoveFromFolder);
          icons.append(R.drawable.templarian_baseline_folder_remove_24);
        }
      }

      if (nggramMerge) {
        ids.append(R.id.more_btn_nggramLaterSnooze); // NGgram Later: every selected chat that can be snoozed
        strings.append(R.string.NggramLaterSnooze);
        icons.append(R.drawable.baseline_notifications_paused_24);
      }

      if (pickerDelegate == null) { // NGgram: Hidden chats
        final boolean inHidden = filter instanceof com.dpkydv.nggram.chats.NggramHiddenChats.Filter;
        ids.append(inHidden ? R.id.btn_nggramUnhideChat : R.id.btn_nggramHideChat);
        strings.append(inHidden ? R.string.NggramUnhideChat : R.string.NggramHideChat);
        icons.append(inHidden ? R.drawable.baseline_visibility_24 : R.drawable.baseline_eye_off_24);
      }

      if (canMarkAsRead > 0) {
        ids.append(R.id.more_btn_markAsRead);
        strings.append(R.string.MarkAsRead);
        icons.append(Config.ICON_MARK_AS_READ);
      } else if (canMarkAsUnread > 0) {
        ids.append(R.id.more_btn_markAsUnread);
        strings.append(R.string.MarkAsUnread);
        icons.append(Config.ICON_MARK_AS_UNREAD);
      }

      if (canReportSpam == selectedChats.size()) {
        ids.append(R.id.more_btn_report);
        strings.append(R.string.Report);
        icons.append(R.drawable.baseline_report_24);
      }

      if (canUnblock > 0) {
        ids.append(R.id.more_btn_unblock);
        strings.append(R.string.Unblock);
        icons.append(R.drawable.baseline_block_24);
      } else if (canBlock == selectedChats.size()) {
        ids.append(R.id.more_btn_block);
        strings.append(R.string.BlockContact);
        icons.append(R.drawable.baseline_block_24);
      }

      if (canClearHistory == selectedChats.size()) {
        ids.append(R.id.more_btn_clearHistory);
        strings.append(R.string.ClearHistory);
        icons.append(R.drawable.baseline_delete_24);
      }

      ids.append(R.id.more_btn_clearCache);
      strings.append(R.string.DeleteChatCache);
      icons.append(R.drawable.templarian_baseline_broom_24);

      getParentOrSelf().showMore(ids.get(), strings.get(), icons.get());
    } else if (id == R.id.menu_btn_pinUnpin) {
      int mode = canPinUnpinSelectedChats();
      int cloudPinCount = 0, secretPinCount = 0;
      long lastChatId = 0;
      if (mode != ACTION_MODE_NONE) {
        for (int i = 0; i < selectedChats.size(); i++) {
          if (mode == ACTION_MODE_MIXED && ChatPosition.isPinned(selectedChats.valueAt(i), chatList))
            continue;
          lastChatId = selectedChats.keyAt(i);
          if (ChatId.isSecret(lastChatId))
            secretPinCount++;
          else
            cloudPinCount++;
        }
      }
      if ((cloudPinCount + secretPinCount) == 1 && tdlib.chatPinned(chatList, lastChatId)) {
        tdlib.ui().processChatAction(this, chatList(), selectedChats.keyAt(0), null, new TdApi.MessageSourceChatList(), R.id.btn_pinUnpinChat,
          this::onSelectionActionComplete);
        return;
      }
      if (cloudPinCount > 0 || secretPinCount > 0) {
        boolean isUnpin = mode == ACTION_MODE_ALL_ENABLED;
        int maxPinnedCount = chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR ? tdlib.pinnedChatsMaxCount() : tdlib.pinnedArchivedChatsMaxCount();
        int pinnedCloudCount = adapter.getPinnedChatCount(false), pinnedSecretCount = adapter.getPinnedChatCount(true);
        if (!isUnpin && (pinnedCloudCount + cloudPinCount > maxPinnedCount || pinnedSecretCount + secretPinCount > maxPinnedCount)) {
          CharSequence message = chatList().getConstructor() == TdApi.ChatListMain.CONSTRUCTOR ? Lang.pluralBold(R.string.PinTooMuchWarn, maxPinnedCount) : Lang.plural(R.string.ErrorPinnedChatsLimit, maxPinnedCount);
          context.tooltipManager().builder(view).controller(getParentOrSelf()).icon(R.drawable.baseline_error_24).show(tdlib, message);
          return;
        }
        showOptions((secretPinCount + cloudPinCount) == 1 ? tdlib.chatTitle(lastChatId) : Lang.pluralBold(isUnpin ? R.string.UnpinXChats : R.string.PinXChats, secretPinCount + cloudPinCount), new int[] {
          R.id.btn_pinUnpinChat,
          R.id.btn_cancel
        }, new String[] {
          Lang.getString(isUnpin ? R.string.UnpinFromTop : R.string.PinToTop),
          Lang.getString(R.string.Cancel)
        }, null, new int[] {isUnpin ? R.drawable.deproko_baseline_pin_undo_24 : R.drawable.deproko_baseline_pin_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_pinUnpinChat) {
            if (isUnpin) {
              int remainingCount = selectedChats.size();
              for (int i = 0; i < selectedChats.size(); i++) {
                if (!ChatPosition.isPinned(selectedChats.valueAt(i), chatList)) {
                  remainingCount--;
                }
              }
              AtomicInteger remaining = new AtomicInteger(remainingCount);
              Client.ResultHandler handler = object -> {
                switch (object.getConstructor()) {
                  case TdApi.Ok.CONSTRUCTOR:
                    if (remaining.decrementAndGet() == 0) {
                      tdlib.ui().post(this::onSelectionActionComplete);
                    }
                    break;
                  case TdApi.Error.CONSTRUCTOR:
                    UI.showError(object);
                    break;
                }
              };
              for (int i = 0; i < selectedChats.size(); i++) {
                long chatId = selectedChats.keyAt(i);
                if (ChatPosition.isPinned(selectedChats.valueAt(i), chatList)) {
                  tdlib.client().send(new TdApi.ToggleChatIsPinned(chatList, chatId, false), handler);
                }
              }
            } else {
              List<Long> pinnedChats = tdlib.getPinnedChats(chatList);
              TdApi.Chat[] chats = ArrayUtils.asArray(selectedChats, new TdApi.Chat[selectedChats.size()]);
              Td.sort(chats, chatList);
              for (TdApi.Chat chat : chats) {
                if (!ChatPosition.isPinned(chat, chatList)) {
                  pinnedChats.add(chat.id);
                }
              }
              performSelectAction(new TdApi.SetPinnedChats(chatList, ArrayUtils.asArray(pinnedChats)));
            }
          }
          return true;
        });
      }
    } else if (id == R.id.menu_btn_muteUnmute) {/*if (getSelectedChatCount() == 1) {
          tdlib.ui().processChatAction(this, selectedChats.keyAt(0), R.id.btn_notifications, this::onSelectionActionComplete);
          return;
        }*/

      int mode = canMuteUnmuteSelectedChats();
      switch (mode) {
        case ACTION_MODE_ALL_ENABLED: {
          // Mute all

          int muteCount = 0;
          boolean hasBlocked = false;

          SparseIntArray scopeCounters = new SparseIntArray(3);
          for (int i = 0; i < selectedChats.size(); i++) {
            TdApi.Chat chat = selectedChats.valueAt(i);
            if (!tdlib.isSelfChat(chat.id)) {
              muteCount++;

              TdApi.ScopeNotificationSettings scopeNotificationSettings = tdlib.scopeNotificationSettings(chat);
              int count = scopeCounters.get(scopeNotificationSettings.getConstructor());
              scopeCounters.put(scopeNotificationSettings.getConstructor(), count + 1);
              if (!hasBlocked && tdlib.notifications().areNotificationsBlocked(chat.id, true))
                hasBlocked = true;
            }
          }
          TdApi.ScopeNotificationSettings defaultSettings = scopeCounters.size() == 3 ? tdlib.scopeNotificationSettings(Td.constructNotificationSettingsScope(scopeCounters.keyAt(0))) : null;

          RunnableInt act = muteFor -> {
            int mutedCount = 0;
            for (int i = 0; i < selectedChats.size(); i++) {
              TdApi.Chat chat = selectedChats.valueAt(i);
              if (tdlib.isSelfChat(chat.id))
                continue;
              if (muteFor == -1) {
                chat.notificationSettings.useDefaultMuteFor = true;
                tdlib.setChatNotificationSettings(chat.id, chat.notificationSettings);
              } else {
                tdlib.setMuteFor(chat.id, muteFor);
              }
              mutedCount++;
            }
            UI.showToast(Lang.plural(R.string.MutedXChats, mutedCount), Toast.LENGTH_SHORT);
            onSelectionActionComplete();
          };

          int size = 3;
          IntList ids = new IntList(size);
          IntList icons = new IntList(size);
          IntList colors = hasBlocked ? new IntList(size) : null;
          StringList strings = new StringList(size);
          TdlibUi.fillMuteOptions(ids, icons, strings, colors, false, defaultSettings == null || !TD.isMutedForever(defaultSettings.muteFor), true, false, false, defaultSettings != null ? TdlibUi.getValueForSettings(defaultSettings.muteFor, true) : null, hasBlocked);
          showOptions(Lang.pluralBold(R.string.MuteXChats, muteCount), ids.get(), strings.get(), colors != null ? colors.get() : null, icons.get(), (itemView, optionId) -> {
            act.runWithInt(optionId == R.id.btn_menu_resetToDefault ? -1 : TdlibUi.getMuteDurationForId(optionId));
            return true;
          });
          break;
        }
        case ACTION_MODE_ALL_DISABLED:
        case ACTION_MODE_MIXED: {
          // Unmute all

          int overrideCount = 0;
          int unmuteCount = 0;
          int minScopeMute = 0;

          for (int i = 0; i < selectedChats.size(); i++) {
            TdApi.Chat chat = selectedChats.valueAt(i);
            if (tdlib.isSelfChat(chat.id))
              continue;
            if (tdlib.chatMuteFor(chat) > 0) {
              unmuteCount++;
            }
            int scopeMute = tdlib.scopeNotificationSettings(chat).muteFor;
            if (scopeMute > 0) {
              minScopeMute = overrideCount == 0 ? scopeMute : Math.min(scopeMute, minScopeMute);
              overrideCount++;
            }
          }

          Runnable act = () -> {
            int unmutedCount = 0, overriddenCount = 0;
            for (int i = 0; i < selectedChats.size(); i++) {
              TdApi.Chat chat = selectedChats.valueAt(i);
              if (tdlib.isSelfChat(chat.id))
                continue;
              if (tdlib.chatMuteFor(chat) > 0)
                unmutedCount++;
              if (tdlib.scopeNotificationSettings(chat).muteFor > 0)
                overriddenCount++;
              tdlib.setMuteFor(chat.id, 0);
            }
            UI.showToast(Lang.plural(overriddenCount > 0 ? R.string.NotificationsOnXChats : R.string.UnmutedXChats, unmutedCount), Toast.LENGTH_SHORT);
            onSelectionActionComplete();
          };
          if (overrideCount > 0) {
            showOptions(Lang.getString(selectedChats.size() > overrideCount ? R.string.NotificationsEnableOverride3 : R.string.NotificationsEnableOverride2, Lang.lowercase(TdlibUi.getValueForSettings(minScopeMute))),
              new int[] {R.id.btn_unmute, R.id.btn_cancel},
              new String[] {Lang.plural(R.string.EnableNotifications2, unmuteCount), Lang.getString(R.string.Cancel)}, null,
              new int[] {R.drawable.baseline_notifications_24, R.drawable.baseline_cancel_24},
              (v, optionId) -> {
                if (optionId == R.id.btn_unmute) {
                  act.run();
                }
                return true;
              }
            );
          } else {
            act.run();
          }
        }
        break;
      }
    } else if (id == R.id.menu_btn_delete) {
      bulkDeleteChat(false);
    }
  }

  private void bulkDeleteChat (boolean clearHistory) {
    long lastChatId = 0;
    int count = 0;
    for (int i = 0; i < selectedChats.size(); i++) {
      if (tdlib.chatAvailable(selectedChats.valueAt(i))) {
        count++;
        lastChatId = selectedChats.keyAt(i);
      }
    }
    if (count == 1) {
      tdlib.ui().processChatAction(this, chatList(), lastChatId, null, new TdApi.MessageSourceChatList(), clearHistory ? R.id.btn_clearChatHistory : R.id.btn_removeChatFromList, this::onSelectionActionComplete);
      return;
    }

    int revokeCount = 0;
    int losingAdminRights = 0;
    int closingSecretChatCount = 0;
    int noReturnGroupCount = 0, noReturnChannelCount = 0;
    int totalCount = 0;

    for (int i = 0; i < selectedChats.size(); i++) {
      TdApi.Chat chat = selectedChats.valueAt(i);
      if (!tdlib.chatAvailable(chat))
        continue;
      totalCount++;
      if (tdlib.canRevokeChat(chat.id)) {
        revokeCount++;
      }
      if (!clearHistory && ChatId.isSecret(chat.id)) {
        TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chat.id);
        if (secretChat != null && secretChat.state.getConstructor() != TdApi.SecretChatStateClosed.CONSTRUCTOR) {
          closingSecretChatCount++;
        }
      }
      TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);
      if (status != null) {
        if (TD.isAdmin(status)) {
          losingAdminRights++;
        }
      }
      if (!tdlib.isUserChat(chat) && !tdlib.chatPublic(chat.id)) {
        if (tdlib.isChannelChat(chat))
          noReturnChannelCount++;
        else
          noReturnGroupCount++;
      }
    }

    SpannableStringBuilder info = new SpannableStringBuilder(Lang.pluralBold(clearHistory ? R.string.ClearXHistoriesConfirm : R.string.DeleteXChatsConfirm, totalCount));

    if (noReturnChannelCount + noReturnGroupCount + losingAdminRights > 0 || (!clearHistory && closingSecretChatCount > 0)) {
      info.append("\n");
      if (losingAdminRights > 0)
        info.append("\n").append(Lang.pluralBold(R.string.LosingXAdminRights, losingAdminRights));
      if (noReturnChannelCount + noReturnGroupCount > 0)
        info.append("\n").append(Lang.pluralBold(noReturnChannelCount == 0 ? R.string.LeaveXPrivateGroup : noReturnGroupCount == 0 ? R.string.LeaveXPrivateChannel : R.string.LeaveXChats, noReturnChannelCount + noReturnGroupCount));
      if (!clearHistory && closingSecretChatCount > 0)
        info.append("\n").append(Lang.pluralBold(R.string.ClosingXSecretChats, closingSecretChatCount));
    }

    String actionStr = Lang.plural(clearHistory ? R.string.ClearXHistories : R.string.DeleteXChats, selectedChats.size());

    // NGgram M3E: the headline of these confirm sheets (Expressive design only)
    final String nggramHeadline = clearHistory ?
      (totalCount == 1 ? Lang.getString(R.string.NggramConfirmClearHistory) : Lang.getString(R.string.NggramConfirmClearXHistories, totalCount)) :
      (totalCount == 1 ? Lang.getString(R.string.NggramConfirmDeleteChat) : Lang.getString(R.string.NggramConfirmDeleteXChats, totalCount));

    RunnableBool deleter = needRevoke -> {
      nggramShowConfirm(Lang.getString(R.string.NoUndoWarn), nggramHeadline, null, new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {actionStr, Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {clearHistory ? R.drawable.templarian_baseline_broom_24 : R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
        if (optionId == R.id.btn_delete) {
          final int size = selectedChats.size();
          AtomicInteger remaining = new AtomicInteger(size);
          Runnable after = () -> {
            if (remaining.decrementAndGet() == 0) {
              UI.showToast(Lang.plural(clearHistory ? R.string.ClearedXHistories : R.string.DeletedXChats, size), Toast.LENGTH_SHORT);
              onSelectionActionComplete();
            }
          };
          for (int i = 0; i < size; i++) {
            tdlib.deleteChat(selectedChats.keyAt(i), needRevoke, after);
          }
        }
        return true;
      });
    };

    if (revokeCount > 0) {
      showSettings(new SettingsWrapBuilder(R.id.btn_removeChatFromList)
        .setAllowResize(false)
        .nggramSetHeadline(0, nggramHeadline)
        .addHeaderItem(info)
        .setRawItems(new ListItem[]{
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_clearChatHistory, 0, Lang.pluralBold(R.string.RevokeForX, revokeCount), R.id.btn_clearChatHistory, false)
        })
        .setSaveColorId(ColorId.textNegative)
        .setSaveStr(clearHistory ? R.string.ClearHistoryBtn : R.string.Delete)
        .setIntDelegate((id, result) -> {
          boolean needRevoke = result.get(R.id.btn_clearChatHistory) == R.id.btn_clearChatHistory;
          deleter.runWithBool(needRevoke);
        })
      );
    } else {
      nggramShowConfirm(info, nggramHeadline, null,
        new int[]{R.id.btn_delete, R.id.btn_cancel},
        new String[]{actionStr, Lang.getString(R.string.Cancel)},
        new int[]{OptionColor.RED, OptionColor.NORMAL},
        new int[]{R.drawable.templarian_baseline_broom_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_delete) {
            deleter.runWithBool(false);
          }
          return true;
        });
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_nggramHideChat || id == R.id.btn_nggramUnhideChat) { // NGgram: Hidden chats
      if (selectedChats != null && selectedChats.size() > 0) {
        final long[] chatIds = ArrayUtils.keys(selectedChats);
        if (id == R.id.btn_nggramHideChat) {
          com.dpkydv.nggram.chats.NggramHiddenChats.hide(this, chatIds);
        } else {
          com.dpkydv.nggram.chats.NggramHiddenChats.unhide(this, chatIds);
        }
        onSelectionActionComplete();
      }
    } else if (id == R.id.more_btn_nggramLaterSnooze) {
      if (selectedChats != null && selectedChats.size() > 0) {
        com.dpkydv.nggram.later.NggramLaterPicker.showForChats(this, tdlib, ArrayUtils.keys(selectedChats), chatList(), this::onSelectionActionComplete); // NGgram Later
      }
    } else if (id == R.id.more_btn_addToFolder) {
      long[] selectedChatIds = ArrayUtils.keys(selectedChats);
      tdlib.ui().showAddChatsToFolderOptions(this, selectedChatIds, this::onSelectionActionComplete);
      // break;
    } else if (id == R.id.more_btn_removeFromFolder) {
      TdApi.ChatList chatList = chatList();
      if (TD.isChatListFolder(chatList)) {
        int chatFolderId = ((TdApi.ChatListFolder) chatList).chatFolderId;
        long[] selectedChatIds = ArrayUtils.keys(selectedChats);
        tdlib.ui().removeChatsFromChatFolder(chatFolderId, selectedChatIds);
      }
      onSelectionActionComplete();
      // break;
    } else if (
      id == R.id.more_btn_archive ||
      id == R.id.more_btn_unarchive ||
      id == R.id.more_btn_markAsRead ||
      id == R.id.more_btn_markAsUnread ||
      id == R.id.more_btn_report ||
      id == R.id.more_btn_block ||
      id == R.id.more_btn_unblock) {
      final int completeStr, count;
      int botCount = 0;
      if (id == R.id.more_btn_archive || id == R.id.more_btn_unarchive) {
        boolean isUnarchive = id == R.id.more_btn_unarchive;
        completeStr = isUnarchive ? R.string.UnarchivedXChats : R.string.ArchivedXChats;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_markAsRead) {
        completeStr = R.string.ReadAllChatsDone;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_markAsUnread) {
        completeStr = R.string.MarkedXChats;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_report) {
        completeStr = 0; // R.string.ReportedXChats;
        count = getSelectedChatCount();
      } else if (id == R.id.more_btn_block || id == R.id.more_btn_unblock) {
        Set<Long> userIds = new HashSet<>();
        for (int i = 0; i < selectedChats.size(); i++) {
          long userId = tdlib.chatUserId(selectedChats.valueAt(i));
          userIds.add(userId);
          if (tdlib.cache().userBot(userId)) {
            botCount++;
          }
        }
        count = userIds.size();
        completeStr = count == botCount ? (id == R.id.more_btn_unblock ? R.string.UnblockedXBots : R.string.BlockedXBots) : id == R.id.more_btn_unblock ? R.string.UnblockedXUsers : R.string.BlockedXUsers;
      } else {
        return;
      }
      Runnable onDone = () -> {
        if (completeStr != 0) {
          UI.showToast(Lang.plural(completeStr, count), Toast.LENGTH_SHORT);
        }
        onSelectionActionComplete();
      };
      if (count == 1) {
        int simpleActionId = 0;
        if (id == R.id.more_btn_markAsUnread) {
          simpleActionId = R.id.btn_markChatAsUnread;
        } else if (id == R.id.more_btn_markAsRead) {
          simpleActionId = R.id.btn_markChatAsRead;
        } else if (id == R.id.more_btn_archive || id == R.id.more_btn_unarchive) {
          simpleActionId = R.id.btn_archiveUnarchiveChat;
        } else if (id == R.id.more_btn_report) {
          TdlibUi.reportChat(getParentOrSelf(), selectedChats.keyAt(0), null, null, onDone, true);
          return;
        }
        if (simpleActionId != 0) {
          tdlib.ui().processChatAction(this, chatList(), selectedChats.keyAt(0), null, new TdApi.MessageSourceChatList(), simpleActionId, onDone);
          return;
        }
      }
      AtomicInteger remaining = new AtomicInteger(selectedChats.size());
      Runnable after = () -> {
        if (remaining.decrementAndGet() == 0) {
          tdlib.ui().post(onDone);
        }
      };
      if (id == R.id.more_btn_unarchive || id == R.id.more_btn_archive) {
        boolean isUnarchive = id == R.id.more_btn_unarchive;
        int chatsCount = selectedChats.size();
        tdlib.ui().checkNeedArchiveInFolderHint(chatList, isUnarchive, needHint -> {
          CharSequence hint;
          if (needHint) {
            hint = Lang.pluralBold(isUnarchive ? R.string.UnarchiveXChatsInFolder : R.string.ArchiveXChatsInFolder, chatsCount);
          } else {
            hint = Lang.pluralBold(isUnarchive ? R.string.UnarchiveXChats : R.string.ArchiveXChats, chatsCount);
          }
          showOptions(
            hint,
            new int[] {R.id.btn_archiveUnarchiveChat, R.id.btn_cancel},
            new String[] {Lang.getString(isUnarchive ? R.string.Unarchive : R.string.Archive), Lang.getString(R.string.Cancel)}, null,
            new int[] {isUnarchive ? R.drawable.baseline_unarchive_24 : R.drawable.baseline_archive_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
              if (optionId == R.id.btn_archiveUnarchiveChat) {
                TdApi.ChatList chatList = isUnarchive ? new TdApi.ChatListMain() : new TdApi.ChatListArchive();
                for (int i = 0; i < selectedChats.size(); i++) {
                  TdApi.Chat nggramChat = selectedChats.valueAt(i);
                  if (com.dpkydv.nggram.chats.NggramLocalArchive.canArchiveLocally(tdlib, nggramChat) && !tdlib.canArchiveOrUnarchiveChat(nggramChat)) {
                    // NGgram: Telegram won't archive this one, it is archived on this phone
                    com.dpkydv.nggram.chats.NggramLocalArchive.setArchived(tdlib, nggramChat.id, !isUnarchive);
                    after.run();
                    continue;
                  }
                  tdlib.client().send(new TdApi.AddChatToList(selectedChats.keyAt(i), chatList), result -> {
                    switch (result.getConstructor()) {
                      case TdApi.Ok.CONSTRUCTOR:
                        after.run();
                        break;
                      case TdApi.Error.CONSTRUCTOR:
                        UI.showError(result);
                        break;
                    }
                  });
                }
              }
              return true;
            }
          );
        });
      } else if (id == R.id.more_btn_report) {
        long[] chatIds = ArrayUtils.keys(selectedChats);
        TdlibUi.reportChats(getParentOrSelf(), chatIds, onDone, null);
      } else if (id == R.id.more_btn_block || id == R.id.more_btn_unblock) {
        boolean isUnblock = id == R.id.more_btn_unblock;
        if (isUnblock) {
          for (int i = selectedChats.size() - 1; i >= 0; i--) {
            long chatId = selectedChats.keyAt(i);
            tdlib.unblockSender(tdlib.sender(chatId), tdlib.okHandler());
          }
        } else {
          showOptions(
            Lang.pluralBold(botCount == count ? R.string.BlockXBots : R.string.BlockXUsers, count),
            new int[] {R.id.btn_blockSender, R.id.btn_cancel},
            new String[] {Lang.getString(R.string.BlockContact), Lang.getString(R.string.Cancel)},
            new int[] {OptionColor.RED, OptionColor.NORMAL},
            new int[] {R.drawable.baseline_block_24, R.drawable.baseline_cancel_24},
            (v, optionId) -> {
              if (optionId == R.id.btn_unblockSender || optionId == R.id.btn_blockSender) {
                for (int i = selectedChats.size() - 1; i >= 0; i--) {
                  long chatId = selectedChats.keyAt(i);
                  TdApi.MessageSender sender = tdlib.sender(chatId);
                  tdlib.blockSender(sender, optionId == R.id.btn_blockSender ? new TdApi.BlockListMain() : null, tdlib.okHandler(after));
                }
              }
              return true;
            }
          );
        }
      } else {
        for (int i = 0; i < selectedChats.size(); i++) {
          if (id == R.id.more_btn_markAsRead) {
            tdlib.markChatAsRead(selectedChats.keyAt(i), new TdApi.MessageSourceChatList(), true, after);
          } else if (id == R.id.more_btn_markAsUnread) {
            tdlib.markChatAsUnread(selectedChats.valueAt(i), after);
          }
        }
      }
    } else if (id == R.id.more_btn_selectAll) {
      int canMarkAsRead = 0;
      for (int i = 0; i < selectedChats.size(); i++) {
        TdApi.Chat chat = selectedChats.valueAt(i);
        if (tdlib.canMarkAsRead(chat)) {
          canMarkAsRead++;
        }
      }

      IntList ids = new IntList(3);
      StringList strings = new StringList(3);
      IntList icons = new IntList(3);

      ids.append(R.id.btn_selectAll);
      strings.append(R.string.SelectAll);
      icons.append(R.drawable.baseline_playlist_add_check_24);

      if (canMarkAsRead == selectedChats.size() && canMarkAsRead < tdlib.getCounter(chatList()).chatCount) {
        ids.append(R.id.btn_selectUnread);
        strings.append(R.string.SelectUnread);
        icons.append(Config.ICON_MARK_AS_UNREAD);
      }

      ids.append(R.id.btn_selectMuted);
      strings.append(R.string.SelectMuted);
      icons.append(R.drawable.baseline_notifications_off_24);

      showOptions(Lang.getString(R.string.SelectMore), ids.get(), strings.get(), null, icons.get(), (v, optionId) -> {
        if (optionId == R.id.btn_selectAll) {
          selectChats(chat -> true, tdlib.getCounter(chatList()).totalChatCount);
        } else if (optionId == R.id.btn_selectUnread) {
          selectChats(chat -> chat.unreadCount > 0 || chat.isMarkedAsUnread, tdlib.getCounter(chatList()).chatCount);
        } else if (optionId == R.id.btn_selectMuted) {
          selectChats(tdlib::chatNeedsMuteIcon, tdlib.getCounter(chatList()).totalChatCount);
        }
        return true;
      });

      // showOptions()
    } else if (id == R.id.more_btn_clearCache) {
      showOptions(Lang.pluralBold(R.string.ClearXChats, selectedChats.size()),
        new int[] {R.id.btn_clearCache, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.DeleteChatCache), Lang.getString(R.string.Cancel)}, null,
        new int[] {R.drawable.templarian_baseline_broom_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_clearCache) {
            long[] chatIds = ArrayUtils.keys(selectedChats);
            UI.showToast(Lang.plural(R.string.ClearingXChats, chatIds.length), Toast.LENGTH_SHORT);
            tdlib.client().send(new TdApi.OptimizeStorage(0, 0, 0, 0, null, chatIds, null, true, 0), result -> {
              switch (result.getConstructor()) {
                case TdApi.StorageStatistics.CONSTRUCTOR: {
                  long totalSize = ((TdApi.StorageStatistics) result).size;
                  if (totalSize > 0) {
                    UI.showToast(Lang.plural(R.string.ClearedSizeChats, chatIds.length, Strings.buildSize(totalSize)), Toast.LENGTH_SHORT);
                  } else {
                    UI.showToast(Lang.plural(R.string.ClearedNoneChats, chatIds.length), Toast.LENGTH_SHORT);
                  }
                  break;
                }
                case TdApi.Error.CONSTRUCTOR:
                  UI.showError(result);
                  break;
              }
            });
            onSelectionActionComplete();
          }
          return true;
        });
    } else if (id == R.id.more_btn_clearHistory) {
      bulkDeleteChat(true);
    }
  }

  @Override
  public void onLeaveSelectMode () {
    super.onLeaveSelectMode();
    cancelSelectionSignals();
    if (nggramSelectionToolbar != null) {
      nggramSelectionToolbar.setShown(false, true); // NGgram M3E
    }
  }

  @Override
  protected void nggramOnSelectModeClosing () {
    super.nggramOnSelectModeClosing();
    if (nggramSelectionToolbar != null) {
      nggramSelectionToolbar.setShown(false, true); // NGgram M3E: it makes room as the button and the navigation bar come back
    }
  }

  private List<CancellationSignal> pendingSelections;

  private void cancelSelectionSignals () {
    if (pendingSelections != null) {
      for (CancellationSignal signal : pendingSelections)
        signal.cancel();
      pendingSelections.clear();
    }
  }

  private void selectChats (Filter<TdApi.Chat> filter, int totalCount) {
    CancellationSignal selectionSignal = new CancellationSignal();
    for (TGChat parsedChat : adapter.getChats()) {
      if (!canSelectChat(parsedChat))
        continue;
      TdApi.Chat chat = filter(parsedChat.getChat());
      if (chat != null && filter.accept(chat)) {
        if (totalCount > 0) {
          totalCount--;
        }
        if (selectedChats.indexOfKey(chat.id) < 0) {
          selectUnselectChat(chat, false);
        }
      }
    }
    if (pendingSelections == null)
      pendingSelections = new ArrayList<>();
    pendingSelections.add(selectionSignal);
    RunnableBool after = isFinal -> {
      if (!isDestroyed() && !selectionSignal.isCanceled()) {
        getParentOrSelf().setSelectedCount(selectedChats.size());
        updateSelectButtons();
        if (isFinal) {
          pendingSelections.remove(selectionSignal);
        }
      }
    };
    if (totalCount > 0 || totalCount == -1) {
      tdlib.getAllChats(chatList, chat -> {
        if (filter(chat) != null && filter.accept(chat)) {
          tdlib.ui().post(() -> {
            if (!isDestroyed() && !selectionSignal.isCanceled()) {
              if (selectedChats.indexOfKey(chat.id) < 0) {
                selectUnselectChat(chat, false);
              }
            }
          });
        }
      }, isFinal -> tdlib.ui().post(() -> after.runWithBool(isFinal)), true);
    } else {
      after.runWithBool(true);
    }
  }

  private void onSelectionActionComplete () {
    getParentOrSelf().addOneShotFocusListener(() -> {
      if (!isDestroyed()) {
        getParentOrSelf().closeSelectMode();
        finishSelectMode(-1);
      }
    });
  }

  private void performSelectAction (TdApi.Function<?> function) {
    tdlib.client().send(function, result -> {
      switch (result.getConstructor()) {
        case TdApi.Ok.CONSTRUCTOR:
          runOnUiThreadOptional(this::onSelectionActionComplete);
          break;
        case TdApi.Error.CONSTRUCTOR:
          UI.showError(result);
          break;
      }
    });
  }

  @Override
  public boolean passNameToHeader () {
    return !nggramSilentName;
  }

  // NGgram M3E: the connection in the title of a chat list on its own page (Archive, a folder, a picker). Pages of
  // MainController's pager keep their title: the chat list's pill shows the connection there.

  private boolean nggramSilentName;
  private int nggramLeading;
  private com.dpkydv.nggram.appearance.NggramConnection.Listener nggramConnListener;

  @Override
  public int nggramTitleLeading () {
    return nggramLeading;
  }

  private void nggramUpdateConnectionTitle (boolean animated) {
    final boolean standalone = getParentOrSelf() == this;
    CharSequence text = null;
    int leading = com.dpkydv.nggram.appearance.NggramTitleMorph.LEADING_NONE;
    if (standalone) {
      com.dpkydv.nggram.appearance.NggramConnection conn = com.dpkydv.nggram.appearance.NggramConnection.instance();
      if (nggramConnListener == null) {
        nggramConnListener = (state, stateText, stateAnimated) -> nggramUpdateConnectionTitle(stateAnimated);
        conn.addListener(nggramConnListener);
      }
      if (com.dpkydv.nggram.appearance.NggramConnection.isProblem(conn.getState())) {
        text = conn.getText();
        leading = com.dpkydv.nggram.appearance.NggramTitleMorph.leadingFor(conn.getState());
      }
    }
    if (text == null) {
      text = getHeaderText();
    }
    if (leading == nggramLeading && android.text.TextUtils.equals(getName(), text)) {
      return;
    }
    nggramLeading = leading;
    nggramSilentName = true;
    try {
      setName(text);
    } finally {
      nggramSilentName = false;
    }
    if (headerView != null && standalone) {
      headerView.nggramMorphTitle(getId(), text, leading, animated);
    }
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (chatsView != null) {
      Views.setScrollBarPosition(chatsView);
      adapter.notifyAllChanged();
    }
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    updateNetworkStatus(tdlib.connectionState());
    if (chatsView != null) {
      chatsView.updateLocale(event == Lang.EVENT_PACK_CHANGED || Lang.hasDirectionChanged(event, arg1)); // NGgram: "Pinned message" and the like too
    }
  }

  @Override
  protected boolean useDrawer () {
    return true;
  }

  // load more

  @Override
  public boolean ableToLoadMore () {
    return list.canLoad();
  }

  public boolean isEndReached () {
    return list.isEndReached();
  }

  @Override
  public void requestLoadMore () {
    list.loadMore(chatsView != null ? chatsView.getLoadCount() : 40, null);
  }

  // Search mode

  @Override
  protected int getChatSearchFlags () {
    int flags = SearchManager.FLAG_NEED_TOP_CHATS | SearchManager.FLAG_ONLY_WRITABLE;
    if (needMessagesSearch) {
      flags |= SearchManager.FLAG_NEED_MESSAGES;
    }
    return flags;
  }

  @Override
  protected TdApi.ChatList getChatMessagesSearchChatList () {
    TdApi.ChatList chatList = chatList();
    return chatList instanceof TdApi.ChatListMain ? null : chatList;
  }

  @Override
  protected int getChatMessagesSearchTitle () {
    if (filter != null && filter.canFilterMessages()) {
      return filter.getMessagesStringRes(chatList().getConstructor() == TdApi.ChatListArchive.CONSTRUCTOR);
    }
    if (chatList().getConstructor() == TdApi.ChatListArchive.CONSTRUCTOR) {
      return R.string.MessagesArchive;
    }
    return super.getChatMessagesSearchTitle();
  }

  @Override
  protected boolean filterChatMessageSearchResult (TdApi.Chat chat) {
    return chat != null && (filter == null || !filter.canFilterMessages() || filter.accept(chat)) && ChatPosition.findPosition(chat, chatList()) != null;
  }

  @Override
  protected View getSearchAntagonistView () {
    return chatsView;
  }

  @Override
  protected int getSearchHeaderColorId () {
    return ColorId.filling;
  }

  @Override
  protected int getSearchHeaderIconColorId () {
    return ColorId.headerLightIcon;
  }

  // click listeners

  @Override
  public void onClick (View v) {
    if (v.getId() == R.id.chat) {
      final TGChat chat = ((ChatView) v).getChat();
      if (chat != null) {
        if (isChatSelected(chat) || getSelectedChatCount() > 0) {
          selectUnselectChat(chat, true);
          return;
        }
        if (chat.isArchive()) {
          ChatsController c = new ChatsController(context, tdlib);
          c.setArguments(new Arguments(new TdApi.ChatListArchive()).setNeedMessagesSearch(true));
          context.navigation().navigateTo(c);
        } else if (chat.nggramCommunityId() != 0) {
          com.dpkydv.nggram.chats.NggramCommunityController.open(this, chat.nggramCommunityId()); // NGgram
        } else if (((ChatView) v).nggramTouchedOpenButton() && chat.nggramHasOpenButton()) {
          com.dpkydv.nggram.miniapps.NggramMiniApps.openMainApp(this, TD.getUserId(chat.getChat())); // NGgram: the bot's Open button
        } else if (((ChatView) v).nggramTouchedAvatar() && com.dpkydv.nggram.chats.NggramStories.hasStories(tdlib, chat.getChatId())) {
          com.dpkydv.nggram.chats.NggramStories.open(this, chat.getChatId()); // NGgram: the photo with a story ring opens the stories
        } else {
          onClick(chat.getChat());
        }
      }
    } else if (v.getId() == R.id.btn_nggramLaterSnoozedRow) {
      com.dpkydv.nggram.later.NggramLaterController.open(this, com.dpkydv.nggram.later.NggramLaterController.SECTION_SNOOZED); // NGgram Later
    } else if (v.getId() == R.id.btn_chatsSuggestion && adapter.nggramShowsBirthdays()) {
      nggramShowBirthdays(); // NGgram: contacts' birthdays
    } else if (v.getId() == R.id.btn_chatsSuggestion) {
      long[] suggestedChatIds = adapter.getSuggestedChatIds();
      TdApi.ChatFolderInfo chatFolderInfo = tdlib.chatFolderInfo(chatFolderId());
      if (suggestedChatIds.length > 0 && chatFolderInfo != null) {
        ChatFolderInviteLinkController controller = new ChatFolderInviteLinkController(context, tdlib);
        controller.setArguments(ChatFolderInviteLinkController.Arguments.newChats(chatFolderInfo, suggestedChatIds));
        controller.show();
      }
    }
  }

  @Override
  protected boolean onFoundChatClick (View view, TGFoundChat chat) {
    onClick(tdlib.chat(chat.getAnyId()));
    return true;
  }

  private void openChat (TdApi.Chat chat) {
    int highlightMode;
    Object shareItem = pickerDelegate != null ? pickerDelegate.getShareItem() : null;
    TdlibUi.ChatOpenParameters params;
    if ((highlightMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, null)) != MessagesManager.HIGHLIGHT_MODE_NONE) {
      params = new TdlibUi.ChatOpenParameters().shareItem(shareItem).highlightMessage(highlightMode, MessagesManager.getAnchorMessageId(tdlib.id(), chat, null, highlightMode));
    } else {
      params = new TdlibUi.ChatOpenParameters().shareItem(shareItem);
    }
    if (pickerDelegate != null) {
      pickerDelegate.modifyChatOpenParams(params);
    }
    if (chatList().getConstructor() != TdApi.ChatListMain.CONSTRUCTOR) {
      params.keepStack();
    }
    tdlib.ui().openChat(this, chat, params);
  }

  private void onClick (final TdApi.Chat chat) {
    if (Test.NEED_CLICK) {
      if (Test.onChatClick(tdlib, chat)) {
        return;
      }
    }
    if (pickerDelegate == null) {
      openChat(chat);
      return;
    }

    final Runnable onDone = () -> {
      if (!isDestroyed() && isFocused()) {
        openChat(chat);
      }
    };
    if (pickerDelegate.onChatPicked(chat, onDone)) {
      onDone.run();
    }
  }

  @Override
  public ForceTouchView.ActionListener onCreateActions (View v, ForceTouchView.ForceTouchContext context, IntList ids, IntList icons, StringList strings, ViewController<?> target) {
    TGChat chat = v instanceof ChatView ? ((ChatView) v).getChat() : null;

    if (chat != null && chat.nggramCommunityId() != 0) {
      // NGgram: the community preview; tapping its header opens the community page.
      final long communityId = chat.nggramCommunityId();
      TdApi.Community community = tdlib.cache().community(communityId);
      String name = community != null && !me.vkryl.core.StringUtils.isEmpty(community.name) ? community.name : tdlib.chatTitle(chat.getChatId());
      int count = com.dpkydv.nggram.chats.NggramCommunityData.chatIds(tdlib, communityId, tdlib.cache().communityFull(communityId)).size(); // NGgram: the community's chats, not only those in this list
      context.setTdlib(tdlib);
      context.setHeaderAvatar(null, new AvatarPlaceholder.Metadata(tdlib.chatAccentColor(chat.getChatId()), TD.getLetters(name)));
      context.setHeader(name, Lang.plural(R.string.xChats, count));
      context.setMaximizeListener((target1, animateToWhenReady, arg) -> {
        com.dpkydv.nggram.chats.NggramCommunityController c = new com.dpkydv.nggram.chats.NggramCommunityController(context(), tdlib);
        c.setArguments(communityId);
        c.postOnAnimationReady(() -> target1.animateTo(animateToWhenReady));
        c.forceFastAnimationOnce();
        context().navigation().navigateTo(c);
        return true;
      });
      return com.dpkydv.nggram.chats.NggramCommunityActions.create(this, tdlib, communityId, ids, icons, strings); // NGgram: read all, mute all, add to folder
    }

    if (chat != null && chat.isArchive()) {
      if (tdlib.hasUnreadChats(ChatPosition.CHAT_LIST_ARCHIVE)) {
        ids.append(R.id.btn_markChatAsRead);
        strings.append(R.string.ArchiveRead);
        icons.append(Config.ICON_MARK_AS_READ);
      }

      final boolean needHide = tdlib.settings().needHideArchive();

      ids.append(R.id.btn_pinUnpinChat);
      if (needHide) {
        icons.append(R.drawable.deproko_baseline_pin_24);
        strings.append(R.string.ArchivePin);
      } else {
        icons.append(R.drawable.baseline_arrow_upward_24);
        strings.append(R.string.ArchiveHide);
      }

      context.setTdlib(tdlib);
      context.setHeaderAvatar(null, new AvatarPlaceholder.Metadata(tdlib.accentColor(TdlibAccentColor.InternalId.ARCHIVE), R.drawable.baseline_archive_24));
      context.setHeader(Lang.getString(R.string.ArchiveTitle), Lang.plural(R.string.xChats, tdlib.getTotalChatsCount(ChatPosition.CHAT_LIST_ARCHIVE)));

      context.setMaximizeListener((target1, animateToWhenReady, arg) -> {
        ChatsController c = new ChatsController(context(), tdlib);
        c.setArguments(new Arguments(ChatPosition.CHAT_LIST_ARCHIVE).setNeedMessagesSearch(true));
        c.postOnAnimationReady(() -> target1.animateTo(animateToWhenReady));
        c.forceFastAnimationOnce();
        context().navigation().navigateTo(c);
        return true;
      });

      return new ForceTouchView.ActionListener() {
        @Override
        public void onForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {

        }

        @Override
        public void onAfterForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {
          if (actionId == R.id.btn_markChatAsRead) {
            tdlib.readAllChats(new TdApi.ChatListArchive(), readCount -> UI.showToast(Lang.plural(R.string.ReadAllChatsDone, readCount), Toast.LENGTH_SHORT));
          } else if (actionId == R.id.btn_pinUnpinChat) {
            tdlib.settings().toggleUserPreference(TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE);
          }
        }
      };
    }

    return tdlib.ui().createSimpleChatActions(this, ((BaseView) v).getPreviewChatList(), ((BaseView) v).getPreviewChatId(), null, new TdApi.MessageSourceChatList(), ids, icons, strings, getSelectedChatCount() == 0, canSelectChat(chat), isChatSelected(chat), () -> selectUnselectChat(chat, true));
  }

  @Override
  public void finishSelectMode (int position) {
    cancelSelectionSignals();
    if (selectedChats != null) {
      while (selectedChats.size() > 0) {
        selectUnselectChat(selectedChats.valueAt(0), false);
      }
    }
    nggramUpdateSelectionToolbar(true); // NGgram M3E: nothing selected, the toolbar leaves
  }

  @Override
  public boolean onLongClick (View v) {
    if (v.getId() == R.id.btn_nggramLaterSnoozedRow) {
      com.dpkydv.nggram.later.NggramLaterPicker.showSnoozedRowMenu(this, v, chatList()); // NGgram Later
      return true;
    }
    if (v.getId() == R.id.chat) {
      TGChat chat = ((ChatView) v).getChat();
      if (chat != null) {
        if (chat.isArchive()) {
          if (getSelectedChatCount() == 0) {
            tdlib.ui().showArchiveOptions(this, tdlib.chatList(ChatPosition.CHAT_LIST_ARCHIVE));
          }
        } else if (chat.nggramCommunityId() != 0) {
          // NGgram: a merged community row offers its own actions, not the front chat's.
          TdApi.Community community = tdlib.cache().community(chat.nggramCommunityId());
          String name = community != null && !me.vkryl.core.StringUtils.isEmpty(community.name) ? community.name : tdlib.chatTitle(chat.getChatId());
          com.dpkydv.nggram.chats.NggramCommunityActions.showOptions(this, tdlib, chat.nggramCommunityId(), name);
        } else if (com.dpkydv.nggram.chats.NggramChatLongPress.mode() == com.dpkydv.nggram.chats.NggramChatLongPress.MODE_SELECT && pickerDelegate == null && canSelectChat(chat)) {
          // NGgram, as Telegram: a long press selects the chat (its photo previews it)
          v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
          selectUnselectChat(chat, true);
        } else {
          tdlib.ui().showChatOptions(this, chatList(), chat.getChatId(), null, new TdApi.MessageSourceChatList(), canSelectChat(chat), isChatSelected(chat), () -> selectUnselectChat(chat, true));
        }
        return true;
      }
    }
    return false;
  }

  private LongSparseArray<TdApi.Chat> selectedChats;

  private int getSelectedChatCount () {
    return selectedChats != null ? selectedChats.size() : 0;
  }

  public boolean canSelectChat (TGChat chat) {
    return chat != null && !chat.isArchive() && tdlib.chatAvailable(chat.getChat());
  }

  public boolean isChatSelected (TGChat chat) {
    return canSelectChat(chat) && selectedChats != null && selectedChats.indexOfKey(chat.getChatId()) >= 0;
  }

  private void selectUnselectChat (TGChat chat, boolean updateHeader) {
    if (canSelectChat(chat))
      selectUnselectChat(chat.getChat(), updateHeader);
  }

  private void checkChatSelected (long chatId) {
    if (getSelectedChatCount() > 0) {
      TdApi.Chat chat = selectedChats.get(chatId);
      if (chat != null && !tdlib.chatAvailable(chat)) {
        selectUnselectChat(chat, true);
      }
    }
  }

  private void selectUnselectChat (TdApi.Chat chat, boolean updateHeader) {
    int index = selectedChats != null ? selectedChats.indexOfKey(chat.id) : -1;
    boolean isSelected = index >= 0;
    if (!tdlib.chatAvailable(chat) && !isSelected)
      return;
    isSelected = !isSelected;
    if (isSelected) {
      if (selectedChats == null)
        selectedChats = new LongSparseArray<>();
      selectedChats.put(chat.id, tdlib.chatStrict(chat.id));
      if (updateHeader) {
        if (selectedChats.size() == 1)
          getParentOrSelf().openSelectMode(1);
        else
          getParentOrSelf().setSelectedCount(selectedChats.size());
        updateSelectButtons();
      }
    } else {
      selectedChats.removeAt(index);
      if (updateHeader) {
        if (selectedChats.size() == 0) {
          getParentOrSelf().closeSelectMode();
        } else {
          getParentOrSelf().setSelectedCount(selectedChats.size());
          updateSelectButtons();
        }
      }
    }
    if (chatsView != null) {
      chatsView.updateChatSelectionState(chat.id, isSelected);
    }
  }

  // other stuff

  private @Nullable com.dpkydv.nggram.appearance.NggramListStateView nggramSpinnerView;

  public void showProgressView () {
    if (!progressVisible && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: the first load shows the contained loading indicator (the 38dp indicator on a 48dp primaryContainer
      // circle) instead of Telegram X's arc; it only draws frames while it is on screen
      if (nggramSpinnerView == null) {
        nggramSpinnerView = new com.dpkydv.nggram.appearance.NggramListStateView(context());
        nggramSpinnerView.setLoading(true, 38f);
        nggramSpinnerView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(48f), Screen.dp(48f), Gravity.CENTER));
      }
      if (nggramSpinnerView.getParent() == null) {
        contentView.addView(nggramSpinnerView);
      }
      progressVisible = true;
      return;
    }
    if (!progressVisible) {
      if (spinnerView == null) {
        spinnerView = new ProgressComponentView(context());
        spinnerView.initLarge(1f);
        spinnerView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(48f), Screen.dp(48f), Gravity.CENTER));
      }
      if (spinnerView.getParent() == null) {
        contentView.addView(spinnerView);
      }
      progressVisible = true;
    }
  }

  public void hideProgressView () {
    if (nggramSpinnerView != null && progressVisible) { // NGgram M3E
      progressVisible = false;
      contentView.removeView(nggramSpinnerView);
      nggramSpinnerView = null;
    }
    if (spinnerView != null && progressVisible) {
      progressVisible = false;
      contentView.removeView(spinnerView);
      spinnerView.performDestroy();
      spinnerView = null;
    }
    shareIntentIfReady();
  }

  public @Nullable ChatsRecyclerView getChatsView () {
    return chatsView;
  }

  public ChatsAdapter getChatsAdapter () {
    return adapter;
  }

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    if (spinnerView != null) {
      spinnerView.detach();
    }
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    if (spinnerView != null) {
      spinnerView.attach();
    }
  }

  // Placeholder

  public final void checkDisplayProgress () {
    if (list.needProgressPlaceholder()) {
      showProgressView();
    } else {
      hideProgressView();
    }
  }

  public final void checkDisplayNoChats () {
    adapter.checkArchive();
    boolean noChats = list.isEndReached() && !adapter.hasChats() && !adapter.nggramShowsSnoozedRow() && // NGgram Later
      listInitialized; // NGgram: its chats are on their way here: a short list flashed "Start a chat" at every start
    setDisplayNoChats(noChats);
  }

  public void checkListState () {
    checkDisplayProgress();
    checkDisplayNoChats();
  }

  private static final int ANIMATOR_PLACEHOLDER = 0;

  private boolean displayNoChats;
  private RecyclerView noChatsView;
  private SettingsAdapter noChatsAdapter;
  private BoolAnimator noChatsAnimator;

  private void setDisplayNoChats (boolean displayNoChats) {
    if (this.displayNoChats != displayNoChats) {
      this.displayNoChats = displayNoChats;

      if (noChatsAnimator == null) {
        noChatsAnimator = new BoolAnimator(ANIMATOR_PLACEHOLDER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, !displayNoChats);
      }
      if (displayNoChats) {
        prepareNoChats();
        if (parentController != null) {
          parentController.showComposeWrap(this);
        }
      }
      boolean animated = chatsView != null && Math.max(chatsView.getMeasuredWidth(), chatsView.getMeasuredHeight()) > 0 && initializationTime != 0 && SystemClock.uptimeMillis() - initializationTime >= 600l && (parentController != null ? parentController.isFocused() : isFocused());
      noChatsAnimator.setValue(displayNoChats, animated);
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_PLACEHOLDER: {
        if (noChatsView != null) {
          noChatsView.setAlpha(factor);
        }
        /*if (parentController != null) {
          parentController.setComposeAlpha(1f - factor);
        }*/
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_PLACEHOLDER: {
        if (finalFactor == 0f) {
          destroyNoChats();
        }
        break;
      }
    }
  }

  private void prepareNoChats () {
    if (noChatsView != null) {
      return;
    }

    noChatsAdapter = new SettingsAdapter(this, v -> {
      final int viewId = v.getId();
      if (viewId == R.id.btn_invite) {
        tdlib.contacts().startSyncIfNeeded(context(), true, () -> {
          if (parentController != null) {
            parentController.navigateTo(new PeopleController(context, tdlib).setNeedSearch().setNeedTutorial());
          }
        });
      } else if (viewId == R.id.btn_archive) {
        ChatsController c = new ChatsController(context, tdlib);
        c.setArguments(new Arguments(ChatPosition.CHAT_LIST_ARCHIVE).setNeedMessagesSearch(true));
        if (parentController != null) {
          parentController.navigateTo(c);
        }
      } else if (viewId == R.id.btn_editFolder) {
        int chatFolderId = chatFolderId();
        tdlib.send(new TdApi.GetChatFolder(chatFolderId), (chatFolder, error) -> runOnUiThreadOptional(() -> {
          if (parentController == null)
            return;
          if (error != null) {
            UI.showError(error);
          } else {
            EditChatFolderController c = new EditChatFolderController(context, tdlib);
            c.setArguments(new EditChatFolderController.Arguments(chatFolderId, chatFolder));
            parentController.navigateTo(c);
          }
        }));
      }
    }, this);
    ArrayList<ListItem> items = new ArrayList<>(5);

    TdApi.ChatList chatList = chatList();
    if (filter != null) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, filter.getEmptyStringRes()));
    } else if (chatList instanceof TdApi.ChatListArchive) {
      items.add(new ListItem(ListItem.TYPE_EMPTY, 0, 0, R.string.NoArchive));
    } else if (chatList instanceof TdApi.ChatListFolder) {
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, R.id.changePhoneText, R.drawable.baseline_folder_open_96, Lang.getMarkdownString(this, R.string.FolderNoChatsToDisplay)));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_editFolder, 0, R.string.EditFolder));
      if (nggramArchiveRow && archiveList != null && archiveList.totalCount() > 0) {
        // NGgram: the archive row shows only above chats; an empty first tab (All chats hidden) still opens the archive
        items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
        items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_archive, 0, R.string.OpenArchive));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    } else if (archiveList != null && archiveList.totalCount() > 0) {
      items.add(new ListItem(ListItem.TYPE_ICONIZED_EMPTY, R.id.changePhoneText, R.drawable.baseline_archive_96, Lang.getMarkdownString(this, R.string.OpenArchiveHint), false));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_archive, 0, R.string.OpenArchive));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    } else {
      int count = tdlib.contacts().getRegisteredCount();
      items.add(new ListItem(ListItem.TYPE_CHATS_PLACEHOLDER, R.id.inviteFriendsText, R.drawable.baseline_forum_96, makeContactsDesc(), false));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_BUTTON, R.id.btn_invite, 0, count > 0 ? R.string.ShowContacts : R.string.InviteContacts));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    }

    /*if (ContactsManager.instance().getAvailableRegisteredCount() > 0) {
      items.add(newContactsDesc());
    }*/

    noChatsAdapter.setItems(items, false);

    noChatsView = new RecyclerView(context()) {
      @Override
      public boolean onInterceptTouchEvent (MotionEvent e) {
        return getAlpha() == 0f || super.onInterceptTouchEvent(e);
      }

      @Override
      public boolean onTouchEvent (MotionEvent e) {
        return getAlpha() > 0f && super.onTouchEvent(e);
      }
    };
    noChatsView.setHasFixedSize(true);
    noChatsView.setAlpha(0f);
    noChatsView.setLayoutManager(new LinearLayoutManager(context(), RecyclerView.VERTICAL, false));
    // noChatsView.setItemAnimator(null);
    noChatsView.setAdapter(noChatsAdapter);
    noChatsView.setBackgroundColor(Theme.backgroundColor());
    addThemeBackgroundColorListener(noChatsView, ColorId.background);
    noChatsView.setLayoutParams(new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(noChatsView, contentView.indexOfChild(chatsView) + 1);
  }

  private CharSequence makeContactsDesc () {
    long[] userIds = tdlib.contacts().getRegisteredUserIds();
    int count = tdlib.contacts().getAvailableRegisteredCount();
    switch (count) {
      case 1:
        // Paul Durov is using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSingle, tdlib.cache().userName(userIds[0]));
      case 2:
        // Mike and Olga are using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSeveral, tdlib.cache().userFirstName(userIds[0]),
                                                                    tdlib.cache().userFirstName(userIds[1]));
      case 3:
        // Mike, Paul and Olga are using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSeveral, Strings.join(Lang.getConcatSeparator(),
                                                                    tdlib.cache().userFirstName(userIds[0]), tdlib.cache().userFirstName(userIds[1])),
                                                                    tdlib.cache().userFirstName(userIds[2]));
      case 4:
        // Mike, Paul, Olga and Igor are using Telegram
        return Lang.getStringBold(R.string.ContactsOnTelegramSeveral, Strings.join(Lang.getConcatSeparator(),
                                                                      tdlib.cache().userFirstName(userIds[0]), tdlib.cache().userFirstName(userIds[1]), tdlib.cache().userFirstName(userIds[2])),
                                                                    tdlib.cache().userFirstName(userIds[3]));
    }
    if (count >= 5) {
      // Mike, Paul, Olga and X others are using Telegram
      return Lang.plural(R.string.ContactsOnTelegramMany, count - 3, Lang.boldCreator(), Strings.join(Lang.getConcatSeparator(),
        tdlib.cache().userFirstName(userIds[0]), tdlib.cache().userFirstName(userIds[1]), tdlib.cache().userFirstName(userIds[2])));
    }
    return null;
  }

  private void destroyNoChats () {
    if (noChatsView != null) {
      removeThemeListenerByTarget(noChatsView);
      Views.destroyRecyclerView(noChatsView);
      contentView.removeView(noChatsView);
      noChatsAdapter = null;
      noChatsView = null;
      if (scheduledUserIdsChange != null) {
        scheduledUserIdsChange.cancel();
        scheduledUserIdsChange = null;
      }
    }
  }

  private CancellableRunnable scheduledUserIdsChange;

  @Override
  public void onRegisteredContactsChanged (final long[] userIds, final int totalCount, boolean newArrival) {
    if (isDestroyed()) {
      return;
    }
    boolean animated = parentController != null && parentController.isFocused() && noChatsAnimator != null && noChatsAnimator.getFloatValue() > 0f;
    checkListState();
    if (noChatsAdapter != null) {
      if (scheduledUserIdsChange != null) {
        scheduledUserIdsChange.cancel();
        scheduledUserIdsChange = null;
      }
      if (animated && userIds != null && userIds.length > 0 && newArrival) {
        scheduledUserIdsChange = new CancellableRunnable() {
          @Override
          public void act () {
            if (scheduledUserIdsChange == this && noChatsAdapter != null) {
              setUserIds(userIds, totalCount, true);
            }
          }
        };
        scheduledUserIdsChange.removeOnCancel(UI.getAppHandler());
        UI.post(scheduledUserIdsChange, 1300);
      } else {
        setUserIds(userIds, totalCount, animated);
      }
    }
  }

  private void setUserIds (long[] userIds, int totalCount, boolean animated) {
    int i = noChatsAdapter.indexOfViewById(R.id.inviteFriendsText);
    if (i != -1) {
      ListItem item = noChatsAdapter.getItems().get(i);
      CharSequence newDesc = makeContactsDesc();
      View view = noChatsView.getLayoutManager().findViewByPosition(i);
      if (newDesc != null && !newDesc.equals(item.getString())) {
        item.setString(newDesc);
        noChatsAdapter.updateValuedSettingByPosition(i);
      }
      if (view != null) {
        ((JoinedUsersView) ((ViewGroup) ((ViewGroup) view).getChildAt(0)).getChildAt(0)).setUserIds(userIds, totalCount, animated);
      }
    }
    i = noChatsAdapter.indexOfViewById(R.id.btn_invite);
    if (i != -1) {
      ListItem item = noChatsAdapter.getItems().get(i);
      int res = totalCount > 0 ? R.string.ShowContacts : R.string.InviteContacts;
      if (item.getStringResource() != res) {
        item.setString(res);
        noChatsAdapter.updateValuedSettingByPosition(i);
      }
    }
  }

  @Override
  public void onUnregisteredContactsChanged (int oldTotalCount, ArrayList<TdlibContactManager.UnregisteredContact> contacts, int totalCount) { }

  // Data load

  public boolean isInitialLoadFinished () {
    return initialLoadFinished;
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return !listInitialized || !myUserLoaded;
  }

  @Override
  public void onChatListStateChanged (TdlibChatList chatList, @TdlibChatList.State int newState, int oldState) {
    runOnUiThreadOptional(() -> {
      if (newState == TdlibChatList.State.END_REACHED) {
        adapter.updateInfo();
      }
      checkListState();
      if (oldState == TdlibChatList.State.LOADING) {
        hideProgressView();
        if (!initialLoadFinished) {
          initialLoadFinished = true;
          adapter.checkArchive();
          nggramUpdateSnoozedRow(); // NGgram Later: every chat of the list may be snoozed
        }
      }
      if (chatsView != null && newState == TdlibChatList.State.END_NOT_REACHED) {
        LinearLayoutManager manager = (LinearLayoutManager) chatsView.getLayoutManager();
        int lastVisiblePosition = manager.findLastVisibleItemPosition();
        if (lastVisiblePosition == adapter.getItemCount() - 1) {
          requestLoadMore();
        }
      }
    });
  }

  @Override
  public void onChatListChanged (TdlibChatList chatList, @ChangeFlags int changeFlags) {
    runOnUiThreadOptional(() -> {
      if (BitwiseUtils.hasFlag(changeFlags, ChangeFlags.ITEM_MOVED | ChangeFlags.ITEM_ADDED)) {
        checkListState();
      }
    });
  }

  @Override
  public void onChatChanged (TdlibChatList chatList, TdApi.Chat chat, int index, Tdlib.ChatChange changeInfo) {
    runOnUiThreadOptional(() -> {
      chatsView.processChatUpdate(
        adapter.updateChat(chat, index, changeInfo)
      );
    });
  }

  @Override
  public void onChatAdded (TdlibChatList chatList, TdApi.Chat chat, int atIndex, Tdlib.ChatChange changeInfo) {
    runOnUiThreadOptional(() ->
      chatsView.processChatUpdate(
        adapter.addChat(chat, atIndex, changeInfo)
      )
    );
  }

  @Override
  public void onChatRemoved (TdlibChatList chatList, TdApi.Chat chat, int fromIndex, Tdlib.ChatChange changeInfo) {
    runOnUiThreadOptional(() ->
      chatsView.processChatUpdate(
        adapter.removeChatById(chat, fromIndex, changeInfo)
      )
    );
  }

  @Override
  public void onChatMoved (TdlibChatList chatList, TdApi.Chat chat, int fromIndex, int toIndex, Tdlib.ChatChange changeInfo) {
    runOnUiThreadOptional(() ->
      chatsView.processChatUpdate(
        adapter.moveChat(chat, fromIndex, toIndex, changeInfo)
      )
    );
  }

  // Destructor

  @Override
  public void destroy () {
    super.destroy();
    tdlib.listeners().removeOptionListener(nggramBirthdayListener); // NGgram
    if (nggramConnListener != null) {
      com.dpkydv.nggram.appearance.NggramConnection.instance().removeListener(nggramConnListener); // NGgram
    }
    if (liveLocationHelper != null) {
      liveLocationHelper.destroy();
    }
    if (chatsViewport != null) {
      chatsViewport.performDestroy();
    }
    if (archiveList != null) {
      archiveList.unsubscribeFromUpdates(archiveListListener);
      com.dpkydv.nggram.chats.NggramLocalArchive.removeListener(nggramLocalArchiveListener);
    }
    if (adapter != null) {
      List<TGChat> chats = adapter.getChats();
      for (TGChat chat : chats) {
        chat.performDestroy();
      }
    }
    if (chatsView != null) {
      chatsView.setAdapter(null);
    }
    Settings.instance().removeChatListModeListener(this);
    com.dpkydv.nggram.chats.NggramChatListMode.removeFrameListener(nggramModeListener); // NGgram
    tdlib.settings().removeUserPreferenceChangeListener(this);
    tdlib.listeners().unsubscribeFromGlobalUpdates(this);
    tdlib.cache().unsubscribeFromGlobalUpdates(this);
    list.performDestroy();
    if (nggramMerge) {
      com.dpkydv.nggram.chats.NggramCommunities.removeListener(nggramCommunityListener);
      tdlib.cache().unsubscribeFromCommunityGlobalUpdates(nggramCommunityLookListener);
      com.dpkydv.nggram.later.NggramLater.removeListener(nggramLaterListener); // NGgram Later
    }
    TGLegacyManager.instance().removeEmojiListener(this);
    tdlib.contacts().removeListener(this);
    tdlib.context().dateManager().removeListener(this);
    tdlib.listeners().removeChatFolderListener(chatFolderId(), this);
    tdlib.listeners().unsubscribeFromChatFoldersUpdates(nggramFolderTagsListener); // NGgram
  }

  // NGgram: a folder's tag color or name changed, or folder tags were turned on or off (Telegram's updateChatFolders):
  // the rows build their tags only with their text, so without this they kept the old ones until the app restarted
  private final org.thunderdog.challegram.telegram.ChatFoldersListener nggramFolderTagsListener = new org.thunderdog.challegram.telegram.ChatFoldersListener() {
    @Override
    public void onChatFoldersChanged (TdApi.ChatFolderInfo[] chatFolders, int mainChatListPosition) {
      runOnUiThreadOptional(() -> {
        if (adapter != null) {
          for (TGChat chat : adapter.getChats()) {
            chat.nggramUpdateFolderTags();
          }
        }
      });
    }
  };

  // Updates

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    if (chatsView != null) {
      chatsView.invalidateAll();
    }
  }

  @Override
  public void onChatTopMessageChanged (final long chatId, @Nullable final TdApi.Message topMessage) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatTopMessage(chatId, topMessage);
      }
    });
  }

  @Override
  public void onChatPositionChanged (final long chatId, final TdApi.ChatPosition position, boolean orderChanged, boolean sourceChanged, boolean pinStateChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatPosition(chatId, position, orderChanged, sourceChanged, pinStateChanged);
        if (position.order == 0) {
          checkChatSelected(chatId);
        }
        if (nggramMerge) {
          nggramRefreshCommunityRows(com.dpkydv.nggram.chats.NggramCommunities.communityOf(tdlib, chatId));
        }
      }
    });
  }

  @Override
  public void onChatTitleChanged (final long chatId, final String title) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatTitle(chatId, title);
        nggramRefreshCommunityRowFor(chatId);
      }
    });
  }

  @Override
  public void onChatPermissionsChanged (long chatId, TdApi.ChatPermissions permissions) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatPermissionsChanged(chatId, permissions);
      }
    });
  }

  @Override
  public void onChatClientDataChanged (long chatId, @Nullable String clientData) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatClientData(chatId, clientData);
      }
    });
  }

  @Override
  public void onChatMarkedAsUnread (long chatId, boolean isMarkedAsUnread) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatMarkedAsUnread(chatId, isMarkedAsUnread);
        nggramRefreshCommunityRowFor(chatId);
      }
    });
  }

  /** NGgram: the story ring around the chat's photo (it stayed as it was until something else redrew the row). */
  @Override
  public void onChatActiveStoriesChanged (@NonNull TdApi.ChatActiveStories activeStories) {
    final long chatId = activeStories.chatId;
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.nggramUpdateChatStories(chatId);
      }
    });
  }

  @Override
  public void onChatPhotoChanged (final long chatId, final @Nullable TdApi.ChatPhotoInfo photo) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatPhoto(chatId, photo);
      }
    });
  }

  @Override
  public void onChatReadInbox (final long chatId, final long lastReadInboxMessageId, final int unreadCount, boolean availabilityChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatReadInbox(chatId, lastReadInboxMessageId, unreadCount);
        nggramRefreshCommunityRowFor(chatId);
      }
    });
  }

  @Override
  public void onMessageUnreadReactionsChanged (long chatId, long messageId, @Nullable TdApi.UnreadReaction[] unreadReactions, int unreadReactionCount){
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatUnreadReactionCount(chatId, unreadReactionCount);
      }
    });
  }

  @Override
  public void onChatUnreadReactionCount (long chatId, int unreadReactionCount, boolean availabilityChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatUnreadReactionCount(chatId, unreadReactionCount);
        nggramRefreshCommunityRowFor(chatId);
      }
    });
  }

  @Override
  public void onChatUnreadMentionCount(final long chatId, final int unreadMentionCount, boolean availabilityChanged) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatUnreadMentionCount(chatId, unreadMentionCount);
        nggramRefreshCommunityRowFor(chatId);
      }
    });
  }

  @Override
  public void onChatHasScheduledMessagesChanged (long chatId, boolean hasScheduledMessages) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatHasScheduledMessages(chatId, hasScheduledMessages);
      }
    });
  }

  @Override
  public void onChatReadOutbox (final long chatId, final long lastReadOutboxMessageId) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatReadOutbox(chatId, lastReadOutboxMessageId);
      }
    });
  }

  @Override
  public void onChatDraftMessageChanged (final long chatId, final @Nullable TdApi.DraftMessage draftMessage) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateChatDraftMessage(chatId, draftMessage);
      }
    });
  }

  // Secret Chat updates

  @Override
  public void onSecretChatUpdated (final TdApi.SecretChat secretChat) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateSecretChat(secretChat);
      }
    });
  }


  // Connection updates

  @Override
  public void onConnectionStateChanged (int newState, int oldState) {
    runOnUiThreadOptional(() -> updateNetworkStatus(newState));
  }

  @Override
  public void onConnectionDisplayStatusChanged () {
    int connectionState = tdlib.connectionState();
    if (connectionState != ConnectionState.CONNECTED) {
      runOnUiThreadOptional(() -> {
        updateNetworkStatus(connectionState);
      });
    }
  }

  // Setting updates

  @Override
  public void onNotificationSettingsChanged (TdApi.NotificationSettingsScope scope, TdApi.ScopeNotificationSettings settings) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateNotificationSettings(scope, settings);
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (long chatId, TdApi.ChatNotificationSettings settings) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateNotificationSettings(chatId, settings);
        nggramRefreshCommunityRowFor(chatId);
      }
    });
  }

  @Override
  public void onPreferenceChanged(Tdlib tdlib, long key, boolean value) {
    if (this.tdlib.id() == tdlib.id() && key == TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE) {
      setHideArchive(nggramNeedHideArchive()); // NGgram: not while the folder's new chats card is above the archive row
    }
  }

  // Message updates (usually affect only data)

  @Override
  public void onMessageSendAcknowledged (final long chatId, final long messageId) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.refreshLastMessage(chatId, messageId, false);
      }
    });
  }

  @Override
  @UiThread
  public void onDateChanged () {
    if (!isDestroyed() && chatsView != null) {
      chatsView.updateRelativeDate();
      nggramUpdateSnoozedRow(); // NGgram Later: "Tomorrow, 9:00" reads "Today, 9:00" after midnight
    }
  }

  @Override
  public void onTimeFormatChanged () {
    onDateChanged();
  }

  @Override
  public void onMessageSendSucceeded (final TdApi.Message message, final long oldMessageId) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessageSendSucceeded(message, oldMessageId);
      }
    });
  }

  @Override
  public void onMessageContentChanged (final long chatId, final long messageId, final TdApi.MessageContent newContent) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessageContent(chatId, messageId, newContent);
      }
    });
  }

  @Override
  public void onMessagePendingContentChanged (long chatId, long messageId) {
    tdlib.uiExecute(() -> {
      if (chatsView != null) {
        chatsView.refreshLastMessage(chatId, messageId, true);
      }
    });
  }

  @Override
  public void onMessageInteractionInfoChanged (long chatId, long messageId, @Nullable TdApi.MessageInteractionInfo interactionInfo) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessageInteractionInfo(chatId, messageId, interactionInfo);
      }
    });
  }

  @Override
  public void onMessagesDeleted (long chatId, long[] messageIds) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateMessagesDeleted(chatId, messageIds);
      }
    });
  }

  // Counter updates

  @Override
  public void onChatCounterChanged (@NonNull TdApi.ChatList chatList, TdlibCounter counter, boolean availabilityChanged, int totalCount, int unreadCount, int unreadUnmutedCount) {
    if (totalCount == 0 && chatList.getConstructor() != TdApi.ChatListMain.CONSTRUCTOR && Td.equalsTo(this.chatList, chatList)) {
      runOnUiThreadOptional(() -> {
        if (!isDestroyed() && !isBaseController()) {
          navigateBack();
        }
      });
    }
  }

  // Data updates

  @Override
  public void onSupergroupUpdated (final TdApi.Supergroup supergroup) {
    if (!TD.isMember(supergroup.status)) {
      runOnUiThreadOptional(() -> {
        checkChatSelected(ChatId.fromSupergroupId(supergroup.id));
      });
    }
  }

  @Override
  public void onBasicGroupUpdated (final TdApi.BasicGroup basicGroup, boolean migratedToSupergroup) {
    if (!TD.isMember(basicGroup.status)) {
      runOnUiThreadOptional(() -> {
        checkChatSelected(ChatId.fromBasicGroupId(basicGroup.id));
      });
    }
  }

  @Override
  public void onUserUpdated (final TdApi.User user) {
    runOnUiThreadOptional(() -> {
      if (chatsView != null) {
        chatsView.updateUser(user);
      }
    });
  }

  @Override
  public void onUserStatusChanged (long userId, TdApi.UserStatus status, boolean uiOnly) {
    if (chatsView != null) {
      chatsView.updateUserStatus(userId);
    }
  }

  @Override
  public void onChatFolderNewChatsChanged (int chatFolderId) {
    runOnUiThreadOptional(() -> {
      if (chatFolderId == chatFolderId() && chatFolderNewChatsPoller != null && chatFolderNewChatsPoller.isStarted()) {
        chatFolderNewChatsPoller.restart();
      }
    });
  }

  // System sharing

  public void shareIntent (Intent intent) {
    shareIntent(intent, true);
  }

  private void shareIntent (Intent intent, boolean share) {
    shareIntent = intent;
    if (share) {
      shareIntentIfReady();
    }
  }

  private void shareIntentIfReady () {
    if (shareIntent == null || progressVisible) {
      return;
    }
    final Intent intent = shareIntent;
    shareIntent = null;
    final String type = intent.getType() == null ? "" : intent.getType();
    switch (type) {
      case "text/plain":
      case "message/rfc822": {
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (text == null) {
          CharSequence sequence = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
          if (sequence != null) {
            text = sequence.toString();
          }
        }
        if (text != null && (text = text.trim()).length() > 0) {
          ShareController c = new ShareController(context, tdlib);
          c.setArguments(new ShareController.Args(text));
          c.show();
        }
        break;
      }
    }
  }

  // Arguments that may be passed to ChatsController

  public static class Arguments {
    public ChatFilter filter;
    public PickerDelegate pickerDelegate;
    public TdApi.ChatList chatList;
    public boolean isBaseController;
    public boolean needMessagesSearch;
    public @Nullable Object tag;

    public Arguments (ChatFilter filter) {
      this.filter = filter;
    }

    public Arguments (TdApi.ChatList chatList) {
      this.chatList = chatList;
    }

    public Arguments (PickerDelegate delegate) {
      this.pickerDelegate = delegate;
    }

    public Arguments (ChatFilter filter, PickerDelegate pickerDelegate) {
      this.filter = filter;
      this.pickerDelegate = pickerDelegate;
    }

    public Arguments setNeedMessagesSearch (boolean needMessagesSearch) {
      this.needMessagesSearch = needMessagesSearch;
      return this;
    }

    public Arguments setChatList (TdApi.ChatList chatList) {
      this.chatList = chatList;
      return this;
    }

    public Arguments setIsBase (boolean isBase) {
      this.isBaseController = isBase;
      return this;
    }

    public Arguments setTag (@Nullable Object tag) {
      this.tag = tag;
      return this;
    }

    /** NGgram: Hide All chats: the archive row lives at the top of All chats; the first folder tab keeps it then. */
    public boolean nggramArchiveRow;

    public Arguments nggramSetArchiveRow (boolean archiveRow) {
      this.nggramArchiveRow = archiveRow;
      return this;
    }
  }

  // Force

  @Override
  public void onPrepareForceTouchContext (ForceTouchView.ForceTouchContext context) {
    context.setIsMatchParent(true);
  }

  private TooltipOverlayView.TooltipInfo dragTooltip;

  @Override
  public boolean onInterceptLongPress (BaseView v, float x, float y) {
    if (!(v instanceof ChatView) || !((ChatView) v).canStartDrag(x, y))
      return false;
    TGChat chat = ((ChatView) v).getChat();
    if (chatsView != null && chat.isPinned() && adapter.canDragPinnedChats()) {
      RecyclerView.ViewHolder viewHolder = chatsView.getChildViewHolder(v);
      if (viewHolder != null) {
        v.dropPress(x, y);
        context.hideContextualPopups(true);
        touchHelper.startDrag(viewHolder);
        if (dragTooltip != null)
          dragTooltip.hide(true);
        dragTooltip = context.tooltipManager().builder(v).controller(getParentOrSelf()).locate((targetView, outRect) -> ((ChatView) targetView).getAvatarReceiver().toRect(outRect)).show(tdlib, R.string.DragChatsHint);
        if (dragTooltip != null) {
          // NGgram: it goes by itself (a long press whose drag never started never reaches clearView, so it stayed)
          dragTooltip.hideDelayed(true, 3000, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
        return true;
      }
    }
    if (com.dpkydv.nggram.chats.NggramChatLongPress.mode() == com.dpkydv.nggram.chats.NggramChatLongPress.MODE_SELECT && Settings.instance().needPreviewChatOnHold()) {
      return false; // NGgram: Long press on a chat, Select: its photo opens the preview, the rest of the row selects it
    }
    // NGgram: long-pressing the avatar selects the chat (as in Telegram); the rest of the row keeps its long press.
    // Archive and community rows keep their own long-press menus.
    if (chat != null && chat.nggramCommunityId() == 0 && canSelectChat(chat)) {
      v.dropPress(x, y);
      // NGgram: no haptic here: returning true makes ClickHelper.onLongPress play the long press one (it played twice)
      selectUnselectChat(chat, true);
      return true;
    }
    return false;
  }
}
