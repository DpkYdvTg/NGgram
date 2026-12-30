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
 * File created on 09/05/2015 at 11:18
 */
package org.thunderdog.challegram.navigation;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.BackEventCompat;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.base.TogglerView;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.GlobalAccountListener;
import org.thunderdog.challegram.telegram.GlobalCountersListener;
import org.thunderdog.challegram.telegram.GlobalResolvableProblemListener;
import org.thunderdog.challegram.telegram.GlobalTokenStateListener;
import org.thunderdog.challegram.telegram.SessionListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibBadgeCounter;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibOptionListener;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.CallListController;
import org.thunderdog.challegram.ui.ChatsController;
import org.thunderdog.challegram.ui.FeatureToggles;
import org.thunderdog.challegram.ui.ListItem;
import org.thunderdog.challegram.ui.PeopleController;
import org.thunderdog.challegram.ui.SettingsAdapter;
import org.thunderdog.challegram.ui.SettingsController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Test;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.widget.BaseView;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.TimerView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.CancellableRunnable;
import tgx.td.ChatId;

public class DrawerController extends ViewController<Void> implements
  View.OnClickListener, Settings.ProxyChangeListener, GlobalAccountListener, GlobalCountersListener,
  BaseView.CustomControllerProvider, BaseView.ActionListProvider, View.OnLongClickListener,
  TdlibSettingsManager.NotificationProblemListener, TdlibOptionListener, SessionListener,
  GlobalTokenStateListener, SystemBackEventListener, GlobalResolvableProblemListener {
  private int currentWidth, shadowWidth;

  private boolean isVisible;
  private boolean isAnimating;

  private DrawerContentView contentView; // NGgram: draws the menu's surface
  private DrawerHeaderView headerView;
  private SettingsAdapter adapter;

  public DrawerController (Context context) {
    super(context, null);
  }

  @Override
  public boolean needsTempUpdates () {
    return factor > 0f;
  }

  @Override
  public int getId () {
    return R.id.controller_drawer;
  }

  private RecyclerView recyclerView;
  private ItemTouchHelper touchHelper;

  private final ListItem proxyItem = new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_RADIO_SEPARATED, R.id.btn_proxy, R.drawable.baseline_security_24, R.string.Proxy);

  private boolean proxyAvailable;
  private BaseActivity.ClickBait settingsClickBait;
  private Tdlib.SessionsInfo sessionsInfo; // TODO move to BaseActivity

  private BaseActivity.ClickBait getSettingsClickBait () {
    BaseActivity.ClickBait clickBait = context.getSettingsClickBait();
    boolean haveIncompleteLoginAttempts = sessionsInfo != null && sessionsInfo.incompleteLoginAttempts.length > 0;
    if (clickBait != null && haveIncompleteLoginAttempts) {
      return new BaseActivity.ClickBait(clickBait.iconRes, true);
    } else if (clickBait != null) {
      return clickBait;
    } else if (haveIncompleteLoginAttempts) {
      return new BaseActivity.ClickBait(0, true);
    }
    return null;
  }

  private Tdlib lastTdlib;

  public void onCurrentTdlibChanged (Tdlib tdlib) {
    if (lastTdlib != null) {
      lastTdlib.settings().removeNotificationProblemAvailabilityChangeListener(this);
      lastTdlib.listeners().removeOptionListener(this);
      lastTdlib.listeners().unsubscribeFromSessionUpdates(this);
    }
    this.lastTdlib = tdlib;
    this.sessionsInfo = null;
    tdlib.settings().addNotificationProblemAvailabilityChangeListener(this);
    tdlib.listeners().addOptionsListener(this);
    tdlib.listeners().subscribeToSessionUpdates(this);
    checkSettingsClickBait();
    fetchSessions();
  }

  private void fetchSessions () {
    Tdlib tdlib = lastTdlib;
    if (tdlib != null) {
      tdlib.getSessions(true, sessionsInfo -> {
        if (sessionsInfo != null && this.sessionsInfo != sessionsInfo) {
          runOnUiThreadOptional(() -> {
            if (this.lastTdlib == tdlib) {
              this.sessionsInfo = sessionsInfo;
              checkSettingsClickBait();
            }
          });
        }
      });
    }
  }

  @Override
  public void onSessionListChanged (Tdlib tdlib, boolean isWeakGuess) {
    runOnUiThreadOptional(() -> {
      if (lastTdlib == tdlib) {
        fetchSessions();
      }
    });
  }

  @Override
  public void onTokenStateChanged (int newState, @Nullable String error, @Nullable Throwable fullError) {
    checkSettingsClickBait();
  }

  @Override
  public void onResolvableProblemAvailabilityMightHaveChanged () {
    checkSettingsClickBait();
  }

  @Override
  public void onNotificationProblemsAvailabilityChanged (Tdlib tdlib, boolean available) {
    checkSettingsClickBait();
  }

  @Override
  public void onSuggestedActionsChanged (TdApi.SuggestedAction[] addedActions, TdApi.SuggestedAction[] removedActions) {
    checkSettingsClickBait();
  }

  public void checkSettingsClickBait () {
    if (!UI.inUiThread()) {
      runOnUiThreadOptional(this::checkSettingsClickBait);
      return;
    }
    BaseActivity.ClickBait clickBait = getSettingsClickBait();
    if ((clickBait == null) == (this.settingsClickBait != null) || (clickBait != null && !clickBait.equals(this.settingsClickBait))) {
      this.settingsClickBait = clickBait;
      if (adapter != null) {
        int i = adapter.indexOfViewById(R.id.btn_settings);
        if (i != -1) {
          adapter.notifyItemChanged(i);
        }
      }
    }
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    checkSettingsClickBait();
    nggramUpdateFullScreenCallsRow(); // NGgram
  }

  @Override
  public boolean supportsBottomInset () {
    return true;
  }

  @Override
  public void dispatchSystemInsets (View parentView, ViewGroup.MarginLayoutParams originalParams, Rect legacyInsets, Rect insets, Rect insetsWithoutIme, Rect systemInsets, Rect systemInsetsWithoutIme, boolean fitsSystemWindows) {
    super.dispatchSystemInsets(parentView, originalParams, legacyInsets, insets, insetsWithoutIme, systemInsets, systemInsetsWithoutIme, fitsSystemWindows);
    setBottomInset(insets.bottom, insetsWithoutIme.bottom);
    originalParams.bottomMargin = 0;
    originalParams.leftMargin = 0;
    recyclerView.setPadding(systemInsets.left, 0, 0, systemInsets.bottom);
    recyclerView.setClipToPadding(systemInsets.left == 0 && systemInsets.bottom == 0);
    headerView.setPadding(systemInsets.left, 0, 0, 0);
  }

  private int currentWidth () {
    return currentWidth + systemInsets.left;
  }

  @Override
  protected View onCreateView (Context context) {
    shadowWidth = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 0 : Screen.dp(7f); // NGgram: no shadow, tone separates the drawer

    currentWidth = Math.min(Screen.smallestSide() - Screen.dp(56f), Screen.dp(300f)) + shadowWidth;

    int currentWidth = currentWidth();
    contentView = new DrawerContentView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        updateTranslation();
      }
    };
    contentView.setVisibility(View.GONE);
    contentView.setTranslationX(-currentWidth);
    contentView.setLayoutParams(FrameLayoutFix.newParams(currentWidth, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
    UI.setFullscreenIfNeeded(contentView);

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      contentView.nggramDrawSurface();
      addThemeInvalidateListener(contentView);
      com.dpkydv.nggram.appearance.NggramM3Profile.roundEndCorners(contentView, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_L); // NGgram: modal navigation drawer, 16dp end corners
    } else {
      ShadowView shadowView = new ShadowView(context);
      shadowView.setSimpleRightShadow(false);
      shadowView.setLayoutParams(FrameLayoutFix.newParams(shadowWidth, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
      addThemeInvalidateListener(shadowView);
      contentView.addView(shadowView);
    }

    headerView = new DrawerHeaderView(context, this);

    addThemeInvalidateListener(headerView);
    headerView.setLayoutParams(FrameLayoutFix.newParams(currentWidth - shadowWidth, Screen.dp(148f) + HeaderView.getTopOffset(), Gravity.TOP));
    contentView.addView(headerView);

    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(currentWidth - shadowWidth, ViewGroup.LayoutParams.MATCH_PARENT);
    params.setMargins(0, Screen.dp(148f) + HeaderView.getTopOffset(), 0, 0);

    ArrayList<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_DRAWER_EMPTY));

    if ((showingAccounts = Settings.instance().isAccountListOpened())) {
      fillAccountItems(items);
      headerView.getExpanderView().setExpanded(true, false);
    }

    addMenuItems(items); // NGgram: also rebuilt when side menu items are shown or hidden

    adapter = new SettingsAdapter(this) {
      @Override
      protected void setDrawerItem (ListItem item, DrawerItemView view, TimerView timerView, boolean isUpdate) {
        isUpdate = isUpdate && factor > 0f;
        final int itemId = item.getId();
        if (itemId == R.id.account) {
          TdlibAccount account = (TdlibAccount) item.getData();
          TdlibBadgeCounter badge = account.getUnreadBadge();
          view.setChecked(account.id == account.context().preferredAccountId(), isUpdate);
          view.setUnreadCount(badge.getCount(), badge.isMuted(), isUpdate);
          view.setAvatar(account);
          view.setEmojiStatus(account);
          view.setText(Lang.getDebugString(account.getName(), account.isDebug()));
          view.setCustomControllerProvider(DrawerController.this);
          view.setPreviewActionListProvider(DrawerController.this);
        } else if (itemId == R.id.btn_settings && settingsClickBait != null) {
          view.setClickBait(settingsClickBait.isError, settingsClickBait.iconRes, isUpdate);
        } else if (itemId == R.id.btn_nggramActivity) {
          view.setClickBait(false, 0, isUpdate);
          view.setUnreadCount(com.dpkydv.nggram.activity.NggramActivityBadge.badgeCount(DrawerController.this.context().currentTdlib()), false, isUpdate); // NGgram
        } else {
          view.setClickBait(false, 0, isUpdate);
        }
      }

      @NonNull
      @Override
      public org.thunderdog.challegram.ui.SettingHolder onCreateViewHolder (@NonNull ViewGroup parent, int viewType) {
        org.thunderdog.challegram.ui.SettingHolder holder = super.onCreateViewHolder(parent, viewType);
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          nggramStyleRow(holder.itemView, viewType);
        }
        return holder;
      }

      @Override
      public void onBindViewHolder (org.thunderdog.challegram.ui.SettingHolder holder, int position) {
        super.onBindViewHolder(holder, position);
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && position >= 0 && position < getItems().size()) {
          nggramBindRow(holder.itemView, getItems().get(position));
        }
      }

      @Override
      protected org.thunderdog.challegram.ui.SettingHolder initCustom (ViewGroup parent, int customViewType) {
        if (customViewType == com.dpkydv.nggram.call.NggramFullScreenCallsRow.VIEW_TYPE) {
          // NGgram: full-screen calls are off (Android 14+): the row opens Android's page and the menu closes
          com.dpkydv.nggram.call.NggramFullScreenCallsRow row = com.dpkydv.nggram.call.NggramFullScreenCallsRow.forDrawer(parent.getContext());
          row.setOnClickListener(v -> nggramOpenFullScreenCallsSettings());
          return new org.thunderdog.challegram.ui.SettingHolder(row);
        }
        return super.initCustom(parent, customViewType);
      }
    };
    adapter.setOnLongClickListener(this);
    adapter.setItems(items, true);

    recyclerView = new RecyclerView(context);
    Views.applyBottomInset(recyclerView, systemInsets.bottom);
    recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
      @Override
      public void getItemOffsets (@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        RecyclerView.ViewHolder holder = parent.getChildViewHolder(view);
        if (holder != null && holder.getItemViewType() == ListItem.TYPE_SEPARATOR_FULL) {
          outRect.top = outRect.bottom = Screen.dp(8f);
        } else {
          outRect.top = outRect.bottom = 0;
        }
      }

      // NGgram: Material 3 navigation drawer divider between the sections (accounts, destinations, switches):
      // 1dp outlineVariant, 28dp in from both sides, 8dp above and below. With Expressive design a separator row is
      // only an empty gap, so the line is drawn here. Nothing with Expressive design off.
      private final Paint nggramDividerPaint = new Paint();

      @Override
      public void onDraw (@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          return;
        }
        final int inset = Screen.dp(28f);
        final int left = parent.getPaddingLeft() + inset, right = parent.getWidth() - parent.getPaddingRight() - inset;
        if (right <= left) {
          return;
        }
        final int lineHeight = Math.max(1, Screen.dp(1f));
        final int color = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.OUTLINE_VARIANT);
        final int childCount = parent.getChildCount();
        for (int i = 0; i < childCount; i++) {
          View child = parent.getChildAt(i);
          RecyclerView.ViewHolder holder = child != null ? parent.getChildViewHolder(child) : null;
          if (holder == null || holder.getItemViewType() != ListItem.TYPE_SEPARATOR_FULL) {
            continue;
          }
          int top = Math.round(child.getTop() + child.getTranslationY()) + (child.getHeight() - lineHeight) / 2;
          nggramDividerPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(color, child.getAlpha()));
          c.drawRect(left, top, right, top + lineHeight, nggramDividerPaint);
        }
      }
    });
    recyclerView.setItemAnimator(null);
    recyclerView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) { // NGgram: with Expressive design the menu has one surface, under both (DrawerContentView)
      ViewSupport.setThemedBackground(recyclerView, ColorId.filling, this);
      addThemeFillingColorListener(recyclerView);
    }
    recyclerView.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    recyclerView.setAdapter(adapter);
    recyclerView.setLayoutParams(params);
    contentView.addView(recyclerView);

    touchHelper = new ItemTouchHelper(new ItemTouchHelper.Callback() {
      @Override
      public int getMovementFlags (RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
        if (!showingAccounts) {
          return 0;
        }
        int position = viewHolder.getBindingAdapterPosition();
        int accountsNum = TdlibManager.instance().getActiveAccounts().size();
        if (accountsNum <= 1) {
          return 0;
        }
        if (position != -1 && position >= 1 && position < 1 + accountsNum) {
          int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
          return makeMovementFlags(dragFlags, 0);
        }
        return 0;
      }

      @Override
      public boolean isLongPressDragEnabled () {
        return false;
      }

      private int dragFrom = -1;
      private int dragTo = -1;

      @Override
      public void onMoved (RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, int fromPos, RecyclerView.ViewHolder target, int toPos, int x, int y) {
        super.onMoved(recyclerView, viewHolder, fromPos, target, toPos, x, y);
        viewHolder.itemView.invalidate();
        target.itemView.invalidate();
        com.dpkydv.nggram.NggramHaptics.segmentTick(viewHolder.itemView); // NGgram: a tick on each new slot
      }

      @Override
      public boolean onMove (RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
        if (!showingAccounts) {
          return false;
        }

        int fromPosition = viewHolder.getBindingAdapterPosition();
        int toPosition = target.getBindingAdapterPosition();

        int accountsNum = TdlibManager.instance().getActiveAccounts().size();

        if (fromPosition >= 1 && fromPosition < 1 + accountsNum && toPosition >= 1 && toPosition < 1 + accountsNum) {
          TdlibManager.instance().moveAccount(fromPosition - 1, toPosition - 1);
          if (dragFrom == -1) {
            dragFrom = fromPosition;
          }
          dragTo = toPosition;
          return true;
        }

        return false;
      }

      @Override
      public void clearView(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        if (dragFrom != -1 && dragTo != -1 && dragFrom != dragTo) {
          TdlibManager.instance().saveAccountOrders();
        }
        ((DrawerItemView) viewHolder.itemView).setIsDragging(false);
        animator.setValue(false, true);
        dragFrom = dragTo = -1;
      }

      @Override
      public void onSwiped (RecyclerView.ViewHolder viewHolder, int direction) { }

      @Override
      public void onSelectedChanged (RecyclerView.ViewHolder viewHolder, int actionState) {
        super.onSelectedChanged(viewHolder, actionState);
        if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
          // NGgram: the account is picked up (a slide off the preview or a long press start it, neither had a haptic)
          com.dpkydv.nggram.NggramHaptics.dragStart(viewHolder.itemView);
          prepareShadows();
          ((DrawerItemView) viewHolder.itemView).setIsDragging(true);
          animator.setValue(true, true);
        }
      }

      private Paint topShadowPaint, bottomShadowPaint;
      private void prepareShadows () {
        if (topShadowPaint != null) {
          return;
        }

        this.topShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        int[] topShadowColors = ShadowView.topShadowColors();
        topShadowPaint.setShader(new LinearGradient(0, 0, 0, ShadowView.simpleTopShadowHeight(), topShadowColors, null, Shader.TileMode.CLAMP));

        this.bottomShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        int[] bottomShadowColors = ShadowView.bottomShadowColors();
        bottomShadowPaint.setShader(new LinearGradient(0, 0, 0, ShadowView.simpleBottomShadowHeight(), bottomShadowColors, null, Shader.TileMode.CLAMP));
      }

      private float dragFactor;

      private final BoolAnimator animator = new BoolAnimator(0, new FactorAnimator.Target() {
        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          dragFactor = factor;
          recyclerView.invalidate();
        }

        @Override
        public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {

        }
      }, AnimatorUtils.DECELERATE_INTERPOLATOR, 280l);

      @Override
      public void onChildDraw (Canvas c, RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);

        if (viewHolder == null || !(viewHolder.itemView instanceof DrawerItemView)) {
          return;
        }

        DrawerItemView itemView = (DrawerItemView) viewHolder.itemView;
        if (dragFactor == 0f) {
          return;
        }

        int top = itemView.getTop();
        int left = itemView.getLeft();
        int right = itemView.getRight();
        int bottom = itemView.getBottom();

        top += dY;
        bottom += dY;
        left += dX;
        right += dX;

        // c.drawRect(left, top, right, bottom, Paints.fillingPaint(U.alphaColor(dragFactor, 0xffff0000)));

        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          // NGgram: Material 3 dragged state instead of shadows and lines: the row's pill (12dp in, full corners) in the
          // drawer's surfaceContainerLow with the 16% onSurface dragged state layer.
          final int surface = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_LOW);
          final int layer = com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE), com.dpkydv.nggram.appearance.NggramExpressive.STATE_DRAGGED);
          final int pillColor = com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(ColorUtils.compositeColor(surface, layer), dragFactor);
          android.graphics.RectF pill = Paints.getRectF();
          pill.set(left + Screen.dp(12f), top, right - Screen.dp(12f), bottom);
          c.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, Paints.fillingPaint(pillColor));
          return;
        }

        final float maxAlpha = Theme.getShadowDepth();
        float lineFactor = Theme.getSeparatorReplacement();
        float shadowFactor = 1f - lineFactor;


        if (shadowFactor != 0f && !com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          final int alpha = (int) (255f * maxAlpha * shadowFactor * dragFactor);

          topShadowPaint.setAlpha(alpha);
          bottomShadowPaint.setAlpha(alpha);

          c.save();
          int y;
          c.translate(left, y = top - ShadowView.simpleTopShadowHeight());
          c.drawRect(0, 0, right - left, ShadowView.simpleTopShadowHeight(), topShadowPaint);
          c.translate(0, bottom - y);
          c.drawRect(0, 0, right - left, ShadowView.simpleBottomShadowHeight(), bottomShadowPaint);
          c.restore();
        }

        if (lineFactor != 0f) {
          final int separatorHeight = Math.max(1, Screen.dp(.5f, 3f));
          final int color = ColorUtils.alphaColor(lineFactor * dragFactor, Theme.separatorColor());
          c.drawRect(left, top, right, top + separatorHeight, Paints.fillingPaint(color));
          c.drawRect(left, bottom - separatorHeight, right, bottom, Paints.fillingPaint(color));
        }
      }
    });
    touchHelper.attachToRecyclerView(recyclerView);

    Settings.instance().addProxyListener(this);
    TdlibManager.instance().global().addAccountListener(this);
    TdlibManager.instance().global().addCountersListener(this);
    TdlibManager.instance().global().addTokenStateListener(this);
    TdlibManager.instance().global().addResolvableProblemAvailabilityListener(this);
    com.dpkydv.nggram.activity.NggramActivityBadge.instance().addListener(nggramActivityBadgeListener); // NGgram
    com.dpkydv.nggram.NggramSettings.instance().addListener(nggramActivitySettingsListener); // NGgram
    com.dpkydv.nggram.call.NggramFullScreenCalls.addListener(nggramFullScreenCallsListener); // NGgram

    return contentView;
  }

  /*private static SettingItem newWalletItem () {
    return new SettingItem(SettingItem.TYPE_DRAWER_ITEM, R.id.btn_wallet, R.drawable.baseline_account_balance_wallet_24, R.string.Wallet);
  }*/

  @Override
  public void destroy () {
    super.destroy();
    Settings.instance().removeProxyListener(this);
    TdlibManager.instance().global().removeAccountListener(this);
    TdlibManager.instance().global().removeCountersListener(this);
    TdlibManager.instance().global().removeTokenStateListener(this);
    TdlibManager.instance().global().removeResolvableProblemAvailabilityListener(this);
    com.dpkydv.nggram.activity.NggramActivityBadge.instance().removeListener(nggramActivityBadgeListener); // NGgram
    com.dpkydv.nggram.NggramSettings.instance().removeListener(nggramActivitySettingsListener); // NGgram
    com.dpkydv.nggram.call.NggramFullScreenCalls.removeListener(nggramFullScreenCallsListener); // NGgram
  }

  // NGgram: the warning row at the top of the menu while full-screen calls are off (Android 14+). It goes as soon as
  // they are allowed (NggramFullScreenCalls reads it again on every resume, so right after Android's page).

  private final com.dpkydv.nggram.call.NggramFullScreenCalls.Listener nggramFullScreenCallsListener = off -> nggramUpdateFullScreenCallsRow();

  private static ListItem nggramFullScreenCallsItem () {
    return new ListItem(ListItem.TYPE_CUSTOM - com.dpkydv.nggram.call.NggramFullScreenCallsRow.VIEW_TYPE, R.id.btn_nggramFullScreenCalls);
  }

  private void nggramUpdateFullScreenCallsRow () {
    if (adapter == null || isDestroyed()) {
      return;
    }
    final boolean off = com.dpkydv.nggram.call.NggramFullScreenCalls.nags(context);
    final int index = adapter.indexOfViewById(R.id.btn_nggramFullScreenCalls);
    if (off && index == -1) {
      final int start = nggramMenuStart(); // right before the menu's first item, under the accounts when they are open
      if (start != -1) {
        adapter.addItem(start, nggramFullScreenCallsItem());
      }
    } else if (!off && index != -1) {
      adapter.removeItem(index);
    }
  }

  private void nggramOpenFullScreenCallsSettings () {
    com.dpkydv.nggram.call.NggramFullScreenCalls.openSettings(context);
    close(0f, null);
  }

  // NGgram: Activity's row follows its count, and comes or goes with the Activity switch

  private final com.dpkydv.nggram.activity.NggramActivityBadge.Listener nggramActivityBadgeListener = () -> {
    if (adapter != null && !isDestroyed()) {
      adapter.updateValuedSettingById(R.id.btn_nggramActivity);
    }
  };

  private final com.dpkydv.nggram.NggramSettings.Listener nggramActivitySettingsListener = key -> {
    if (com.dpkydv.nggram.NggramSettings.KEY_ACTIVITY_ON.equals(key) || com.dpkydv.nggram.NggramSettings.KEY_XDRIVE.equals(key) ||
      com.dpkydv.nggram.NggramSettings.KEY_SHOW_STORIES.equals(key)) { // Post a story comes or goes
      UI.post(() -> {
        if (!isDestroyed()) {
          nggramUpdateMenuItems();
        }
      });
    } else if (com.dpkydv.nggram.NggramSettings.KEY_FROSTED_BARS.equals(key)) { // here, in Appearance or on the Settings page
      UI.post(() -> {
        if (!isDestroyed()) {
          nggramUpdateFrostedToggle();
        }
      });
    }
  };

  @Override
  public void onUnreadCountersChanged (Tdlib tdlib, @NonNull TdApi.ChatList chatList, int count, boolean isMuted) {
    if (showingAccounts) {
      int i = adapter.indexOfViewByData(tdlib.account());
      if (i != -1) {
        adapter.updateValuedSettingByPosition(i);
      }
    }
  }

  @Override
  public void onTotalUnreadCounterChanged (@NonNull TdApi.ChatList chatList, boolean isReset) {
    if (isReset && showingAccounts) {
      updateAllAccounts();
    }
  }

  private void updateAllAccounts () {
    List<ListItem> items = adapter.getItems();
    int i = 0;
    while (++i < items.size() && items.get(i).getId() == R.id.account) {
      adapter.updateValuedSettingByPosition(i);
    }
  }

  @Override
  public void onThemeChanged (ThemeDelegate oldTheme, ThemeDelegate newTheme) {
    int newItem = adapter.indexOfViewById(R.id.btn_night);
    if (newItem != -1) {
      ListItem item = adapter.getItems().get(newItem);
      adapter.setToggled(item, newTheme.isDark());
    }
    nggramRefreshRowRipples(); // NGgram
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    updateTranslation();
    if (headerView != null) {
      headerView.invalidate();
    }
  }

  private void updateTranslation () {
    float factor = this.factor;
    if (factor != 0f) {
      this.factor = 0f;
      setFactor(factor);
    }
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    switch (event) {
      case Lang.EVENT_PACK_CHANGED:
      case Lang.EVENT_DIRECTION_CHANGED:
        adapter.notifyAllStringsChanged();
        break;
      case Lang.EVENT_STRING_CHANGED:
        adapter.notifyStringChanged(arg1);
        break;
      case Lang.EVENT_DATE_FORMAT_CHANGED:
        // nothing to update
        break;
    }
  }

  @Override
  public ForceTouchView.ActionListener onCreateActions (View v, ForceTouchView.ForceTouchContext context, IntList ids, IntList icons, StringList strings, ViewController<?> target) {
    TdlibAccount account = (TdlibAccount) ((ListItem) v.getTag()).getData();

    ids.append(R.id.btn_removeAccount);
    // NGgram M3E: the log out glyph (the preview's toolbar maps it through the icon pack and draws it in error)
    icons.append(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? R.drawable.baseline_logout_24 : R.drawable.baseline_delete_forever_24);
    strings.append(R.string.LogOut);
    context.setStateListenerArgument(account);

    context.setExcludeHeader(true);

    context.setTdlib(account.tdlib());
    context.setBoundAccountId(account.id);

    return new ForceTouchView.ActionListener() {
      @Override
      public void onForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {

      }

      @Override
      public void onAfterForceTouchAction (ForceTouchView.ForceTouchContext context, int actionId, Object arg) {
        if (actionId == R.id.btn_removeAccount) {
          TdlibAccount tdlibAccount = (TdlibAccount) arg;
          TdlibUi.removeAccount(DrawerController.this, tdlibAccount);
        }
      }
    };
  }

  @Override
  public boolean needsForceTouch (BaseView v, float x, float y) {
    TdlibAccount account = (TdlibAccount) ((ListItem) v.getTag()).getData();
    return account.id != account.context().preferredAccountId();
  }

  @Override
  public boolean onSlideOff (BaseView v, float x, float y, @Nullable ViewController<?> openPreview) {
    if (y < 0 && (openPreview == null || !openPreview.hasInteractedWithContent())) {
      RecyclerView.ViewHolder holder = recyclerView.getChildViewHolder(v);
      if (holder != null) {
        v.dropPress(x, y);
        touchHelper.startDrag(holder);
        return true;
      }
    }
    return false;
  }

  @Override
  public ViewController<?> createForceTouchPreview (BaseView v, float x, float y) {
    TdlibAccount account = (TdlibAccount) ((ListItem) v.getTag()).getData();
    return new ChatsController(context, account.tdlib());
  }

  private boolean creatingStorageChat;

  private void openSavedMessages () {
    final Tdlib tdlib = context.currentTdlib();
    final long userId = tdlib.myUserId();
    if (userId == 0) {
      return;
    }
    TdApi.Chat chat = tdlib.chat(ChatId.fromUserId(userId));
    if (chat != null) {
      openChat(tdlib, chat.id);
      return;
    }
    if (!creatingStorageChat) {
      creatingStorageChat = true;
      tdlib.send(new TdApi.CreatePrivateChat(userId, true), (remoteChat, error) -> {
        if (error != null) {
          creatingStorageChat = false;
          UI.showError(error);
        } else {
          final long chatId = remoteChat.id;
          tdlib.ui().post(() -> {
            creatingStorageChat = false;
            if (factor == 1f) {
              openChat(tdlib, chatId);
            }
          });
        }
      });
    }
  }

  // Account list

  @Override
  public void onAccountSwitched (TdlibAccount newAccount, TdApi.User profile, int reason, TdlibAccount oldAccount) {
    if (oldAccount != null) {
      adapter.updateValuedSettingByData(oldAccount);
    }
    adapter.updateValuedSettingByData(newAccount);
    checkSettingsClickBait();
  }

  @Override
  public void onAccountProfileChanged (TdlibAccount account, TdApi.User profile, boolean isCurrent, boolean isLoaded) {
    if (showingAccounts) {
      int i = adapter.indexOfViewByData(account);
      if (i != -1)
        adapter.updateValuedSettingByPosition(i);
    }
  }

  @Override
  public void onAccountProfilePhotoChanged (TdlibAccount account, boolean big, boolean isCurrent) {
    if (!big && showingAccounts) {
      int i = adapter.indexOfViewByData(account);
      if (i != -1)
        adapter.updateValuedSettingByPosition(i);
    }
  }

  @Override
  public void onAccountProfileEmojiStatusChanged (TdlibAccount account, boolean isCurrent) {
    if (showingAccounts) {
      int i = adapter.indexOfViewByData(account);
      if (i != -1)
        adapter.updateValuedSettingByPosition(i);
    }
  }

  @Override
  public void onActiveAccountRemoved (TdlibAccount account, int position) {
    if (showingAccounts) {
      adapter.removeItem(1 + position);
    }
  }

  @Override
  public void onActiveAccountAdded (TdlibAccount account, int position) {
    if (showingAccounts) {
      adapter.addItem(1 + position, new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_AVATAR, R.id.account).setLongId(account.id).setData(account));
    }
  }

  @Override
  public void onActiveAccountMoved (TdlibAccount account, int fromPosition, int toPosition) {
    if (showingAccounts) {
      adapter.moveItem(1 + fromPosition, 1 + toPosition);
    }
  }

  private boolean showingAccounts;

  // Everything below the accounts. NGgram: built here so the side menu settings can rebuild it at once.
  private void addMenuItems (List<ListItem> items) {
    // NGgram: side menu items can be hidden and reordered (Settings → NGgram → Side menu).
    com.dpkydv.nggram.NggramSettings nggram = com.dpkydv.nggram.NggramSettings.instance();
    if (com.dpkydv.nggram.call.NggramFullScreenCalls.nags(context)) {
      // NGgram: calls can't ring full screen (Android 14+): a warning first, never sorted with the items below
      items.add(nggramFullScreenCallsItem());
    }
    final int nggramMainStart = items.size();
    if (com.dpkydv.nggram.activity.NggramActivity.isOn() && !nggram.drawerItemHidden("activity")) {
      // NGgram: Activity (every mention, reply and reaction), with its count
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramActivity, com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? R.drawable.outline_notifications_24 : R.drawable.baseline_notifications_24, R.string.NggramActivity));
    }
    if (!nggram.drawerItemHidden("story") && nggram.showStories()) { // Show stories off hides every way to stories
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramPostStory, R.drawable.baseline_camera_alt_24, R.string.NggramStoryPostItem)); // NGgram: post a story
    }
    if (!nggram.drawerItemHidden("contacts")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_contacts, R.drawable.baseline_perm_contact_calendar_24, R.string.Contacts));
    }
    if (!nggram.drawerItemHidden("hub")) {
      // NGgram: its settings, one tap from the chat list
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramHub, R.drawable.baseline_stars_24, R.string.NggramHub));
    }
    if (Settings.instance().chatFoldersEnabled() && !nggram.drawerItemHidden("calls")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_calls, R.drawable.baseline_call_24, R.string.Calls));
    }
    if (!nggram.drawerItemHidden("saved")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_savedMessages, com.dpkydv.nggram.xdrive.XDrive.icon(R.drawable.baseline_bookmark_24), R.string.SavedMessages)); // NGgram XDrive: a cloud
    }
    if (!nggram.drawerItemHidden("bookmarks")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramBookmarks, (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? R.drawable.baseline_star_border_24 : R.drawable.baseline_star_24), R.string.NggramBookmarks)); // NGgram
    }
    if (!nggram.drawerItemHidden("later")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramLater, R.drawable.baseline_watch_later_24, R.string.NggramLater)); // NGgram Later
    }
    if (!nggram.drawerItemHidden("drafts")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramDrafts, R.drawable.baseline_edit_24, R.string.NggramDrafts)); // NGgram: drafts and scheduled messages
    }
    if (!nggram.drawerItemHidden("feed")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramFeed, R.drawable.baseline_article_24, R.string.NggramFeed)); // NGgram Feed
    }
    if (!nggram.drawerItemHidden("saved_by_chat")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_nggramSavedByChat, R.drawable.baseline_forum_24, R.string.NggramSavedByChat)); // NGgram
    }
    this.settingsClickBait = getSettingsClickBait();
    items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_settings, R.drawable.baseline_settings_24, R.string.Settings));
    if (!nggram.drawerItemHidden("invite")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_invite, R.drawable.baseline_person_add_24, R.string.InviteFriends));
    }

    // NGgram: proxyAvailable means "the proxy row is shown", so it is false when the row is hidden in the side menu settings.
    this.proxyAvailable = Settings.instance().getAvailableProxyCount() > 0 && !nggram.drawerItemHidden("proxy");
    if (proxyAvailable) {
      proxyItem.setSelected(Settings.instance().getEffectiveProxyId() != Settings.PROXY_ID_NONE);
      items.add(proxyItem);
    }
    if (!nggram.drawerItemHidden("help")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_help, R.drawable.baseline_help_24, R.string.Help));
    }
    com.dpkydv.nggram.NggramReorder.sort(com.dpkydv.nggram.NggramReorder.DRAWER, items.subList(nggramMainStart, items.size()), com.dpkydv.nggram.NggramDrawerItemsController::keyOf); // NGgram
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
    final int nggramTogglesStart = items.size();
    if (!nggram.drawerItemHidden("night")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_RADIO, R.id.btn_night, R.drawable.baseline_brightness_2_24, R.string.NightMode, R.id.btn_night, Theme.isDark()));
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isAvailable() && !nggram.drawerItemHidden("expressive")) {
      // NGgram: the Appearance switch, in both looks (Android 13+); turning it on or off restarts the app.
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_RADIO, R.id.btn_nggramExpressive, R.drawable.baseline_palette_24, R.string.NggramExpressive, R.id.btn_nggramExpressive, com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()));
    }
    if (com.dpkydv.nggram.appearance.NggramFrost.isAvailable() && !nggram.drawerItemHidden(com.dpkydv.nggram.NggramDrawerItemsController.KEY_FROSTED)) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_RADIO, R.id.btn_nggramFrostedBars, R.drawable.baseline_layers_24, R.string.NggramFrostedBars, R.id.btn_nggramFrostedBars, nggram.frostedBars())); // NGgram: as in Appearance
    }
    if (!nggram.drawerItemHidden("ghost")) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_RADIO, R.id.btn_nggramGhostMode, R.drawable.baseline_ghost_24, R.string.NggramGhostMode, R.id.btn_nggramGhostMode, nggram.isAnyGhostEnabled())); // NGgram
    }
    if (nggramShowsHoliday()) {
      // NGgram: snow, the hat and the colors at once (Appearance › Holiday look), over the holidays only
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_RADIO, R.id.btn_nggramHoliday, R.drawable.baseline_party_popper_24, R.string.NggramHoliday, R.id.btn_nggramHoliday, com.dpkydv.nggram.appearance.NggramFestive.anyOn()));
    }
    com.dpkydv.nggram.NggramReorder.sort(com.dpkydv.nggram.NggramReorder.DRAWER, items.subList(nggramTogglesStart, items.size()), com.dpkydv.nggram.NggramDrawerItemsController::keyOf); // NGgram
    if (Test.NEED_CLICK) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_reportBug, R.drawable.baseline_bug_report_24, Test.CLICK_NAME, false));
    }
    if (BuildConfig.EXPERIMENTAL) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_featureToggles, R.drawable.outline_toggle_on_24, "Feature Toggles", false));
    }
    if (Settings.instance().inDeveloperMode()) {
      items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_tdlib_clearLogs, R.drawable.baseline_bug_report_24, "Clear TDLib logs", false));
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_tdlib_shareLogs, R.drawable.baseline_bug_report_24, "Send TDLib log", false));
      /*if (BuildConfig.DEBUG) {
        items.add(new SettingItem(SettingItem.TYPE_DRAWER_ITEM, R.id.btn_submitCrash, R.drawable.baseline_bug_report_24, "Crash app", false));
      }*/
    }
  }

  // NGgram: Material 3 Expressive side menu rows (the modal navigation drawer / expanded navigation rail item):
  // 56dp high, a full-corner pill 12dp in from both sides (secondaryContainer when active, onSurface 10% when
  // pressed), 24dp icon at 28dp centred in the row, labelLarge label at 64dp. The switch rows (Night mode, Expressive
  // design, Ghost mode, Proxy) press as the same pill instead of Telegram X's full-width gray highlight, with the
  // switch's end at 28dp, mirroring the icon. Only with Expressive design on.

  private static final float NGGRAM_ITEM_HEIGHT = 56f, NGGRAM_ICON_SIZE = 24f, NGGRAM_ITEM_INSET = 12f;

  private static boolean nggramIsSwitchRow (int viewType) {
    return viewType == ListItem.TYPE_DRAWER_ITEM_WITH_RADIO || viewType == ListItem.TYPE_DRAWER_ITEM_WITH_RADIO_SEPARATED;
  }

  private static void nggramSetHeight (View view, int height) {
    ViewGroup.LayoutParams params = view.getLayoutParams();
    if (params != null && params.height != height) {
      params.height = height;
      view.setLayoutParams(params);
    }
  }

  /** Once per row view, when it is created. */
  private static void nggramStyleRow (View row, int viewType) {
    final int height = Screen.dp(NGGRAM_ITEM_HEIGHT);
    if (viewType == ListItem.TYPE_DRAWER_ITEM || viewType == ListItem.TYPE_DRAWER_ITEM_WITH_AVATAR) {
      nggramSetHeight(row, height);
    } else if (nggramIsSwitchRow(viewType) && row instanceof ViewGroup) {
      nggramSetHeight(row, height);
      ViewGroup wrap = (ViewGroup) row;
      for (int i = 0; i < wrap.getChildCount(); i++) {
        View child = wrap.getChildAt(i);
        if (child instanceof DrawerItemView) {
          nggramSetHeight(child, height);
        } else if (child instanceof TogglerView && child.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
          // The switch keeps its own 16dp end padding inside the pill: 12 + 16 = 28dp from the edge.
          ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) child.getLayoutParams();
          params.leftMargin = params.rightMargin = Screen.dp(NGGRAM_ITEM_INSET);
          child.setLayoutParams(params);
        }
      }
      me.vkryl.android.ViewUtils.setBackground(row, com.dpkydv.nggram.appearance.NggramM3Profile.drawerItemBackground(0));
      // The pill is an InsetDrawable, and a view takes its background's padding: the 12dp insets would push the
      // DrawerItemView (icon and label) 12dp in from the other rows and the switch 12dp further from the edge.
      row.setPadding(0, 0, 0, 0);
    }
  }

  /** After every bind: Telegram X sets the icon for a 52dp row on each bind. */
  private static void nggramBindRow (View row, ListItem item) {
    final int iconTop = Screen.dp((NGGRAM_ITEM_HEIGHT - NGGRAM_ICON_SIZE) / 2f);
    final int viewType = item.getViewType();
    if (viewType == ListItem.TYPE_DRAWER_ITEM) {
      if (row instanceof DrawerItemView && !((DrawerItemView) row).hasAvatar()) {
        ((DrawerItemView) row).setIcon(Screen.dp(18f), iconTop, item.getIconResource());
      }
    } else if (nggramIsSwitchRow(viewType) && row instanceof ViewGroup && ((ViewGroup) row).getChildCount() > 0 && ((ViewGroup) row).getChildAt(0) instanceof DrawerItemView) {
      DrawerItemView view = (DrawerItemView) ((ViewGroup) row).getChildAt(0);
      view.setIcon(Screen.dp(18f), iconTop, item.getIconResource());
      // The row's own pill shows the press: the label's pill (set again by each setText) would press too.
      me.vkryl.android.ViewUtils.setBackground(view, null);
    }
  }

  /** The pressed state layer follows the theme (night mode is switched from this menu): onSurface at 10%. */
  private void nggramRefreshRowRipples () {
    if (recyclerView == null || !com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.LOLLIPOP) {
      return;
    }
    android.content.res.ColorStateList ripple = android.content.res.ColorStateList.valueOf(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(
      com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE),
      com.dpkydv.nggram.appearance.NggramExpressive.STATE_PRESSED));
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      View row = recyclerView.getChildAt(i);
      nggramSetRippleColor(row.getBackground(), ripple);
      if (row instanceof ViewGroup && ((ViewGroup) row).getChildCount() > 0) {
        nggramSetRippleColor(((ViewGroup) row).getChildAt(0).getBackground(), ripple);
      }
    }
    recyclerView.getRecycledViewPool().clear(); // rows made later take the new colors
  }

  private static void nggramSetRippleColor (@Nullable android.graphics.drawable.Drawable drawable, android.content.res.ColorStateList color) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.LOLLIPOP) {
      return;
    }
    if (drawable instanceof android.graphics.drawable.InsetDrawable) {
      drawable = ((android.graphics.drawable.InsetDrawable) drawable).getDrawable();
    }
    if (drawable instanceof android.graphics.drawable.RippleDrawable) {
      ((android.graphics.drawable.RippleDrawable) drawable).setColor(color);
    }
  }

  /** NGgram: the header again, after the phone number privacy option changed. */
  public void nggramRefreshHeader () {
    if (headerView != null) {
      headerView.nggramRefreshUser();
    }
  }

  /**
   * NGgram: the side menu's Expressive design switch, with Appearance's confirm (AppearancePage.expressive): the app
   * restarts in the other look. The switch moves only once it is confirmed.
   */
  private void nggramToggleExpressive () {
    // The screen the menu is open over: the drawer has no Tdlib, and rebuilding the Material You themes needs one.
    final ViewController<?> c = nggramOwner();
    if (c == null || !com.dpkydv.nggram.appearance.NggramExpressive.isAvailable()) {
      return;
    }
    final boolean on = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    c.openAlert(R.string.NggramExpressive, Lang.getString(R.string.NggramExpressiveInfo), Lang.getString(R.string.AppUpdateRestart), (dialog, which) -> {
      com.dpkydv.nggram.appearance.NggramExpressive.setEnabled(c, !on);
      nggramUpdateExpressiveToggle();
    }, 0);
  }

  private static boolean nggramShowsHoliday () {
    return com.dpkydv.nggram.appearance.NggramFestive.isSeason() && !com.dpkydv.nggram.NggramSettings.instance().drawerItemHidden(com.dpkydv.nggram.NggramDrawerItemsController.KEY_HOLIDAY);
  }

  /** NGgram: the Holiday look switch follows the setting, and comes and goes with the season. */
  private void nggramUpdateHolidayToggle () {
    if (adapter == null) {
      return;
    }
    final int index = adapter.indexOfViewById(R.id.btn_nggramHoliday);
    if ((index != -1) != nggramShowsHoliday()) {
      nggramUpdateMenuItems();
    } else if (index != -1) {
      ListItem item = adapter.getItems().get(index);
      final boolean on = com.dpkydv.nggram.appearance.NggramFestive.anyOn();
      item.setSelected(on); // what a rebind shows
      adapter.setToggled(item, on);
    }
  }

  /** NGgram: the Frosted bars switch follows the setting. */
  private void nggramUpdateFrostedToggle () {
    final int index = adapter != null ? adapter.indexOfViewById(R.id.btn_nggramFrostedBars) : -1;
    if (index != -1) {
      final ListItem item = adapter.getItems().get(index);
      final boolean on = com.dpkydv.nggram.NggramSettings.instance().frostedBars();
      item.setSelected(on); // what a rebind shows
      adapter.setToggled(item, on);
    }
  }

  /** NGgram: the Expressive design switch follows the setting (Appearance turns it on or off too). */
  private void nggramUpdateExpressiveToggle () {
    int index = adapter != null ? adapter.indexOfViewById(R.id.btn_nggramExpressive) : -1;
    if (index != -1) {
      ListItem item = adapter.getItems().get(index);
      boolean on = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
      item.setSelected(on); // what a rebind shows
      adapter.setToggled(item, on);
    }
  }

  /**
   * NGgram: where the menu starts, at its first item whatever it is (items can be hidden or moved; Settings is always
   * there). The full-screen calls warning before it is part of the menu: rebuilt with it, kept when the accounts close.
   */
  private int nggramMenuStart () {
    List<ListItem> items = adapter.getItems();
    for (int i = 0; i < items.size(); i++) {
      if (items.get(i).getId() == R.id.btn_nggramFullScreenCalls || com.dpkydv.nggram.NggramDrawerItemsController.keyOf(items.get(i)) != null) {
        return i;
      }
    }
    return -1;
  }

  /** NGgram: shows, hides or reorders side menu items right away (Settings → NGgram → Appearance → Side menu). */
  public void nggramUpdateMenuItems () {
    if (adapter == null) {
      return;
    }
    List<ListItem> items = adapter.getItems();
    int start = nggramMenuStart();
    if (start == -1) {
      return;
    }
    int oldCount = items.size() - start;
    items.subList(start, items.size()).clear();
    List<ListItem> fresh = new ArrayList<>();
    addMenuItems(fresh);
    items.addAll(fresh);
    adapter.notifyItemRangeRemoved(start, oldCount);
    adapter.notifyItemRangeInserted(start, fresh.size());
  }

  private void fillAccountItems (List<ListItem> items) {
    ArrayList<TdlibAccount> accounts = TdlibManager.instance().getActiveAccounts();
    for (TdlibAccount account : accounts) {
      items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM_WITH_AVATAR, R.id.account).setLongId(account.id).setData(account));
    }
    items.add(new ListItem(ListItem.TYPE_DRAWER_ITEM, R.id.btn_addAccount, R.drawable.baseline_add_24, R.string.AddAccount));
    items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
  }

  public void setShowAccounts (boolean showAccounts) {
    if (this.showingAccounts == showAccounts) {
      return;
    }
    this.showingAccounts = showAccounts;
    Settings.instance().setAccountListOpened(showAccounts);
    if (showAccounts) {
      List<ListItem> items = new ArrayList<>();
      fillAccountItems(items);
      adapter.getItems().addAll(1, items);
      adapter.notifyItemRangeInserted(1, items.size());
    } else {
      int count = nggramMenuStart() - 1; // NGgram: Contacts can be hidden or moved
      if (count > 0) {
        adapter.removeRange(1, count);
      }
    }
  }

  // Other

  private CancellableRunnable supportOpen;

  private boolean needAnimationDelay;

  private long lastPreferTime;

  @Override
  public boolean onLongClick (View v) {
    if (v.getId() == R.id.btn_nggramGhostMode) {
      // NGgram: a long press on the Ghost mode switch opens its settings.
      openController(com.dpkydv.nggram.compose.NggramSettingsPages.ghost(context, context.currentTdlib()));
      return true;
    }
    if (v.getId() == R.id.btn_nggramHoliday) {
      // NGgram: and one on Holiday look opens Appearance, with its single switches
      openController(com.dpkydv.nggram.compose.NggramSettingsPages.open(context, context.currentTdlib(), com.dpkydv.nggram.NggramSettingsController.SECTION_APPEARANCE));
      return true;
    }
    if (v.getTag() instanceof ListItem && com.dpkydv.nggram.NggramDrawerItemsController.keyOf((ListItem) v.getTag()) != null) {
      return nggramArrangeMenu(); // NGgram: holding an item arranges the menu where it is
    }
    if (!(v instanceof BaseView)) {
      return false;
    }
    RecyclerView.ViewHolder holder = recyclerView.getChildViewHolder(v);
    if (holder == null) {
      return false;
    }
    ListItem item = (ListItem) v.getTag();
    if (item == null) {
      return false;
    }
    final int itemId = item.getId();
    if (itemId != R.id.account) {
      if (itemId == R.id.btn_addAccount) {
        final int pressId = ++addAccountPressId;
        com.dpkydv.nggram.NggramLogs.testerLevel(context.currentTdlib(), level -> runOnUiThreadOptional(() -> {
          if (pressId == addAccountPressId &&
            (Config.ALLOW_DEBUG_DC || level >= Tdlib.TesterLevel.MIN_LEVEL_FOR_DEBUG_DC)) {
            addAccountOptions = showAddAccountOptions();
          }
        }));
      }
      return false;
    }
    if (needsForceTouch((BaseView) v, 0, 0)) {
      // TODO swipe-up from gesture
      return false;
    }
    touchHelper.startDrag(holder);
    return false;
  }

  /** NGgram: the menu's items become the editor, in their place (NggramMenuEditor). */
  private boolean nggramArrangeMenu () {
    final int start = nggramMenuStart();
    int top = -1, bottom = 0;
    for (int i = 0; i < recyclerView.getChildCount(); i++) {
      final View child = recyclerView.getChildAt(i);
      if (start != -1 && recyclerView.getChildAdapterPosition(child) >= start) {
        top = top == -1 ? child.getTop() : Math.min(top, child.getTop());
        bottom = Math.max(bottom, child.getBottom());
      }
    }
    if (top == -1) {
      return false;
    }
    recyclerView.stopScroll();
    if (!com.dpkydv.nggram.appearance.NggramMenuEditor.open(recyclerView, new Rect(0, Math.max(0, top), recyclerView.getWidth(), Math.min(bottom, recyclerView.getHeight())), false, com.dpkydv.nggram.appearance.NggramMenuEditor.DIM_NONE, com.dpkydv.nggram.NggramDrawerItemsController.editor(context, null))) {
      return false;
    }
    // The finger that held is still down over the menu, which stays: its moves would scroll it or slide it shut
    recyclerView.suppressLayout(true); // cancels this touch, up to the next one
    recyclerView.suppressLayout(false);
    if (context.getGestureController() != null) {
      context.getGestureController().onCancel();
    }
    return true;
  }

  private int addAccountPressId;
  private @Nullable SettingsWrap addAccountOptions;

  private @Nullable SettingsWrap showAddAccountOptions () {
    return showSettings(new SettingsWrapBuilder(R.id.btn_addAccount)
      .setRawItems(new ListItem[] {
        new ListItem(
          ListItem.TYPE_CHECKBOX_OPTION,
          R.id.btn_tdlib_newAuthKey,
          0,
          "New auth_key_id",
          false
        ),
        new ListItem(
          ListItem.TYPE_CHECKBOX_OPTION,
          R.id.btn_tdlib_debugDatacenter,
          0,
          "Debug",
          true
        )
      })
      .setIntDelegate((id, result) -> {
        boolean isDebug = result.get(R.id.btn_tdlib_debugDatacenter) != 0;
        boolean forceNew = result.get(R.id.btn_tdlib_newAuthKey) != 0;
        context.currentTdlib().ui().addAccount(context, true, isDebug, forceNew);
      })
      .setSaveStr(R.string.AddAccount));
  }

  @Override
  public void onClick (View v) {
    int viewId = v.getId();
    if (viewId == R.id.btn_tdlib_clearLogs) {
      TdlibUi.clearLogs(true, size -> TdlibUi.clearLogs(false, size2 -> UI.showToast("Logs Cleared", Toast.LENGTH_SHORT)));
    } else if (viewId == R.id.btn_tdlib_shareLogs) {
      TdlibUi.sendTdlibLogs(context.navigation().getCurrentStackItem(), false, false);
    } else if (viewId == R.id.btn_wallet) {/*context.currentTdlib().withTon(ton -> {
          // ton.send(new TonApi.WalletInit(new TonApi.InputKey(, )));
        });*/
    } else if (viewId == R.id.account) {
      TdlibAccount account = (TdlibAccount) ((ListItem) v.getTag()).getData();
      long now = SystemClock.uptimeMillis();
      if (account.context().preferredAccountId() != account.id && (lastPreferTime == 0 || now - lastPreferTime >= 720)) {
        lastPreferTime = now;
        needAnimationDelay = true;
        account.context().changePreferredAccountId(account.id, TdlibManager.SWITCH_REASON_USER_CLICK);
      }
    } else if (viewId == R.id.btn_nggramActivity) {
      // NGgram: Activity (in the chat list pane with two panes)
      com.dpkydv.nggram.activity.NggramActivity.open(context.navigation().getCurrentStackItem());
      close(0f, null);
    } else if (viewId == R.id.btn_contacts) {
      if (nggramOpenFromToolbar(com.dpkydv.nggram.layout.NggramNavToolbar.DEST_CONTACTS)) {
        return; // NGgram M3E: a tab of the floating navigation toolbar
      }
      openContacts();
      // openEmptyChat();
    } else if (viewId == R.id.btn_calls) {
      if (nggramOpenFromToolbar(com.dpkydv.nggram.layout.NggramNavToolbar.DEST_CALLS)) {
        return; // NGgram M3E: a tab of the floating navigation toolbar
      }
      openCallList();
    } else if (viewId == R.id.btn_reportBug) {
      if (Test.NEED_CLICK) {
        Test.onClick(context);
      }
    } else if (viewId == R.id.btn_nggramHub) {
      openController(com.dpkydv.nggram.compose.NggramSettingsPages.main(context, context.currentTdlib())); // NGgram
    } else if (viewId == R.id.btn_savedMessages) {
      openSavedMessages();
    } else if (viewId == R.id.btn_nggramBookmarks) {
      openController(new com.dpkydv.nggram.chats.NggramBookmarksController(context, context.currentTdlib())); // NGgram
    } else if (viewId == R.id.btn_nggramPostStory) {
      com.dpkydv.nggram.stories.NggramStoryPost.start(context, context.currentTdlib()); // NGgram: post a story
      close(0f, null);
    } else if (viewId == R.id.btn_nggramLater) {
      openController(new com.dpkydv.nggram.later.NggramLaterController(context, context.currentTdlib())); // NGgram Later
    } else if (viewId == R.id.btn_nggramDrafts) {
      openController(new com.dpkydv.nggram.chats.NggramDraftsController(context, context.currentTdlib())); // NGgram
    } else if (viewId == R.id.btn_nggramFeed) {
      openController(new com.dpkydv.nggram.chats.NggramFeedController(context, context.currentTdlib())); // NGgram Feed
    } else if (viewId == R.id.btn_nggramSavedByChat) {
      openController(new com.dpkydv.nggram.chats.NggramSavedTopicsController(context, context.currentTdlib())); // NGgram
    } else if (viewId == R.id.btn_addAccount) {
      SettingsWrap options = addAccountOptions;
      addAccountOptions = null;
      addAccountPressId++;
      // The release of the long press that opened the options
      if (options != null && !options.window.isWindowHidden() && !options.window.isDestroyed()) {
        return;
      }
      context.currentTdlib().ui().addAccount(context, true, false);
      /*case R.id.btn_logout: {
        logoutOnClose = true;
        close(0f);
        break;
      }*/
    } else if (viewId == R.id.btn_settings) {
      if (nggramOpenFromToolbar(com.dpkydv.nggram.layout.NggramNavToolbar.DEST_SETTINGS)) {
        return; // NGgram M3E: a tab of the floating navigation toolbar
      }
      openSettings();
    } else if (viewId == R.id.btn_proxy) {
      if (v instanceof TogglerView) {
        boolean value = Settings.instance().toggleProxySetting(Settings.PROXY_FLAG_ENABLED);
        com.dpkydv.nggram.NggramHaptics.toggle(v, value); // NGgram: the switch's haptic
        setProxyEnabled(value);
        ViewController<?> c = context.navigation().getCurrentStackItem();
        if (value && c != null) {
          context.currentTdlib().ui().requestLocalNetworkAccess(c);
        }
      } else {
        context.currentTdlib().ui().openProxySettings(context.navigation().getCurrentStackItem(), false);
      }
    } else if (viewId == R.id.btn_help) {
      cancelSupportOpen();
      supportOpen = context.currentTdlib().ui().openSupport(context.navigation().getCurrentStackItem());
    } else if (viewId == R.id.btn_invite) {
      context.currentTdlib().cache().getInviteText(text -> {
        if (isVisible() && !isDestroyed()) {
          shareText(text.text);
        }
      });
    } else if (viewId == R.id.btn_night) {
      com.dpkydv.nggram.NggramHaptics.toggle(v, !Theme.isDark()); // NGgram: the switch's haptic
      ThemeManager.instance().toggleNightMode();
    } else if (viewId == R.id.btn_nggramExpressive) {
      nggramToggleExpressive(); // NGgram
    } else if (viewId == R.id.btn_nggramGhostMode) {
      // NGgram: quick ghost mode switch, like AyuGram's drawer toggle. Off turns every ghost option off.
      com.dpkydv.nggram.NggramSettings settings = com.dpkydv.nggram.NggramSettings.instance();
      boolean enable = !settings.isAnyGhostEnabled();
      com.dpkydv.nggram.NggramHaptics.toggle(v, enable); // the switch's haptic
      settings.setGhostModeEnabled(enable);
      com.dpkydv.nggram.ghost.NggramGhost.applyOnlineState();
      int index = adapter.indexOfViewById(R.id.btn_nggramGhostMode);
      if (index != -1) {
        adapter.setToggled(adapter.getItems().get(index), enable);
      }
    } else if (viewId == R.id.btn_nggramFrostedBars) {
      // NGgram: this menu itself, and the bars of the page under it, change at once (the switch follows the setting)
      final boolean enable = !com.dpkydv.nggram.NggramSettings.instance().frostedBars();
      com.dpkydv.nggram.NggramHaptics.toggle(v, enable); // the switch's haptic
      com.dpkydv.nggram.NggramSettings.instance().setFrostedBars(enable);
      com.dpkydv.nggram.NggramUi.invalidateAll(context);
    } else if (viewId == R.id.btn_nggramHoliday) {
      final ViewController<?> c = nggramOwner(); // the screen the menu is open over: the colors repaint through it
      if (c != null) {
        final boolean enable = !com.dpkydv.nggram.appearance.NggramFestive.anyOn();
        com.dpkydv.nggram.NggramHaptics.toggle(v, enable); // the switch's haptic
        com.dpkydv.nggram.appearance.NggramFestive.setAll(c, enable);
        nggramUpdateHolidayToggle();
      }
    } else if (viewId == R.id.btn_bubble) {
      context().currentTdlib().settings().toggleChatStyle();
    } else if (viewId == R.id.btn_featureToggles) {
      UI.navigateTo(new FeatureToggles.Controller(context, context.currentTdlib()));
    }
  }

  private String shareTextOnClose;

  private void shareText (String text) {
    if (factor != 0f) {
      shareTextOnClose = text;
      close(0f, null);
      return;
    }

    shareTextOnClose = null;

    Intents.shareText(text);
  }

  private void cancelSupportOpen () {
    if (supportOpen != null) {
      supportOpen.cancel();
      supportOpen = null;
    }
  }

  private void openChat (final Tdlib tdlib, final long chatId) {
    if (chatId == 0)
      return;
    ignoreClose = true;
    tdlib.ui().openChat(context.navigation().getCurrentStackItem(), chatId, new TdlibUi.ChatOpenParameters().after(arg1 -> {
      ignoreClose = false;
      close(0f, null);
    }));
  }

  @Override
  public void onProxyConfigurationChanged (int proxyId, @Nullable TdApi.Proxy proxy, String description, boolean isCurrent, boolean isNewAdd) {
    if (!isCurrent) {
      return;
    }
    boolean newValue = proxyId != Settings.PROXY_ID_NONE;
    if (proxyItem.isSelected() != newValue) {
      setProxyEnabled(newValue);
    }
  }

  @Override
  public void onProxyAvailabilityChanged (boolean isAvailable) {
    boolean shown = isAvailable && !com.dpkydv.nggram.NggramSettings.instance().drawerItemHidden("proxy");
    if (this.proxyAvailable != shown) {
      // NGgram: rebuild instead of inserting before Help: Help (and the proxy row itself) can be hidden in the side menu settings.
      nggramUpdateMenuItems();
    }
  }

  @Override
  public void onProxyAdded (Settings.Proxy proxy, boolean isCurrent) { }

  private void setProxyEnabled (boolean value) {
    if (proxyItem.isSelected() == value) {
      return;
    }
    if (proxyAvailable) {
      if (factor > 0f) {
        adapter.setToggled(proxyItem, value);
      } else {
        proxyItem.setSelected(value);
        adapter.updateValuedSettingById(proxyItem.getId());
      }
    } else {
      proxyItem.setSelected(value);
    }
  }

  /*private void openProxy () {
    if (proxy != null) {
      EditProxyController c = new EditProxyController(context, context.currentTdlib());
      c.setArguments(proxy);
      UI.navigateTo(c);
      close(0f);
    }
  }*/

  /**
   * NGgram M3E: Contacts, Calls or Settings while they are tabs of the floating navigation toolbar open as its tab
   * screens (a tab change) and the side menu closes. False: they open as before.
   */
  private boolean nggramOpenFromToolbar (int dest) {
    com.dpkydv.nggram.layout.NggramNavToolbar toolbar = com.dpkydv.nggram.layout.NggramNavToolbar.of(context);
    if (toolbar != null && toolbar.openFromDrawer(dest)) {
      close(0f, null);
      return true;
    }
    return false;
  }

  /** NGgram: the photo at the top was tapped: your profile, as the photo in the bottom bar opens it. */
  public void nggramOpenMyProfile () {
    if (nggramOpenFromToolbar(com.dpkydv.nggram.layout.NggramNavToolbar.DEST_PROFILE)) {
      return;
    }
    final Tdlib tdlib = context.currentTdlib();
    final long userId = tdlib.myUserId();
    if (userId == 0) {
      return;
    }
    final TdApi.Chat chat = tdlib.chat(tgx.td.ChatId.fromUserId(userId));
    if (chat != null) {
      final org.thunderdog.challegram.ui.ProfileController profile = new org.thunderdog.challegram.ui.ProfileController(context, tdlib);
      profile.setArguments(new org.thunderdog.challegram.ui.ProfileController.Args(chat, null, false));
      openController(profile);
    } else { // Saved messages was never opened: its chat is made first
      final ViewController<?> c = nggramOwner();
      if (c != null) {
        tdlib.ui().openPrivateProfile(c, userId, null);
      }
      close(0f, null);
    }
  }

  private void openSettings () {
    openController(new SettingsController(context, context.currentTdlib()));
  }

  private void openContacts () {
    context.currentTdlib().contacts().startSyncIfNeeded(context, true, () -> {
      PeopleController c = new PeopleController(context, context.currentTdlib());
      c.setNeedSearch();
      openController(c);
    });
  }

  private void openCallList() {
    openController(new CallListController(context, context.currentTdlib()));
  }

  private boolean ignoreClose;

  private void openController (ViewController<?> c) {
    if (c.needAsynchronousAnimation()) {
      ignoreClose = true;
      c.postOnAnimationReady(() -> {
        ignoreClose = false;
        close(0f, null);
      });
    }
    UI.navigateTo(c);
  }

  public DrawerHeaderView getHeaderView () {
    return headerView;
  }

  public boolean isVisible () {
    return isVisible;
  }

  public float getShowFactor () {
    return factor;
  }

  public boolean isAnimating () {
    return isAnimating;
  }

  public int getWidth () {
    return currentWidth();
  }

  public int getShadowWidth () {
    return shadowWidth;
  }

  private void showView () {
    if (headerView != null) {
      headerView.onAppear();
    }
    if (navigationController != null) {
      navigationController.preventLayout();
    }
    if (Views.HARDWARE_LAYER_ENABLED) {
      Views.setLayerType(contentView, View.LAYER_TYPE_HARDWARE);
    }
    contentView.setVisibility(View.VISIBLE);
    context().showOverlayView(0xff000000, OverlayView.OVERLAY_MODE_DRAWER);
    if (navigationController != null) {
      navigationController.cancelLayout();
    }
  }

  private void hideView () {
    if (nggramBackScale != null) {
      nggramBackScale.reset();
    }
    if (Views.HARDWARE_LAYER_ENABLED) {
      Views.setLayerType(contentView, View.LAYER_TYPE_NONE);
    }
    contentView.setVisibility(View.GONE);
    context().removeOverlayView();
  }

  public void open () {
    com.dpkydv.nggram.layout.NggramTwoPane nggramPanes = context().nggramTwoPane();
    if (nggramPanes != null && nggramPanes.expandRail()) {
      return; // NGgram M3E: while the navigation rail shows, the side menu is its modal expanded rail
    }
    // NGgram: with two panes the menu button of the chat list pane opens the drawer whatever is open on the right.
    boolean twoPane = nggramTwoPane() != null;
    ViewController<?> c = twoPane ? nggramOwner() : UI.getCurrentStackItem(context());
    if (c != null && (c.useDrawer() || twoPane) && !c.isIntercepted()) {
      boolean prepared = prepare();
      // NGgram: never "open" a menu that is not shown (the next tap anywhere would only close it).
      if (prepared || !twoPane) {
        open(0f);
      }
    }
  }

  private void setIsAnimating (boolean isAnimating) {
    if (this.isAnimating != isAnimating) {
      this.isAnimating = isAnimating;
      context.notifyBackPressAvailabilityChanged();
    }
  }

  public void open (float velocity) {
    if (isAnimating) return;

    setIsAnimating(true);

    ValueAnimator animator = AnimatorUtils.simpleValueAnimator();
    final float startFactor = getFactor();
    final float diffFactor = 1f - startFactor;
    animator.addUpdateListener(animation -> setFactor(Math.min(1f, startFactor + diffFactor * AnimatorUtils.getFraction(animation))));
    animator.setDuration(NavigationController.calculateDropDuration(lastTranslation(), velocity, 300, 180));
    animator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: STD_SPATIAL_DEFAULT spring that starts with the finger's velocity.
      com.dpkydv.nggram.appearance.NggramMotion.applySpring(animator, com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, com.dpkydv.nggram.appearance.NggramMotion.progressVelocity(velocity, currentWidth(), diffFactor), 600);
    }
    animator.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        setFactor(1f);
        setIsAnimating(false);
        setIsVisible(true);
      }
    });

    ViewController<?> c = UI.getCurrentStackItem(context());
    View view = c != null ? c.getValue() : null;
    if (view != null && view instanceof ContentFrameLayout) {
      currentView = (ContentFrameLayout) view;
    } else {
      currentView = null;
    }

    animator.setStartDelay(10l);
    animator.start();
  }

  public void close (float velocity, Runnable after) {
    if (isAnimating || ignoreClose) return;
    setIsAnimating(true);

    if (factor == 0f) {
      forceClose();
    } else {
      ValueAnimator animator = AnimatorUtils.simpleValueAnimator();
      final float startFactor = getFactor();
      animator.addUpdateListener(animation -> setFactor(Math.max(0f, startFactor - startFactor * AnimatorUtils.getFraction(animation))));
      animator.setDuration(NavigationController.calculateDropDuration(currentWidth() + lastTranslation(), velocity, 300, 180));
      animator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        com.dpkydv.nggram.appearance.NggramMotion.applySpring(animator, com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, com.dpkydv.nggram.appearance.NggramMotion.progressVelocity(velocity, currentWidth(), startFactor), 600);
        if (nggramBackScale != null) {
          nggramBackScale.release();
        }
      }
      animator.addListener(new AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (Animator animation) {
          hideView();
          setFactor(0f);
          setIsAnimating(false);
          if (after != null) {
            after.run();
          }
          /*if (logoutOnClose) {
            logoutOnClose = false;
            tdlib.ui().logOut();
            LogoutHelper.instance().showLogoutConfirm();
          }*/
        }
      });

      setIsVisible(false);

      /*View view = UI.getContext(getContext()).getNavigation().getCurrentStackItem().getWrap();
      if (view instanceof ContentFrameLayout) {
        currentView = (ContentFrameLayout) view;
      } else {
        currentView = null;
      }*/

      if (needAnimationDelay) {
        needAnimationDelay = false;
        animator.setStartDelay(DrawerHeaderView.SWITCH_CLOSE_DURATION);
      } else {
        animator.setStartDelay(10l);
      }
      animator.start();
    }
  }

  private void setIsVisible (boolean isVisible) {
    if (this.isVisible != isVisible) {
      this.isVisible = isVisible;
      context.notifyBackPressAvailabilityChanged();
    }
  }

  private void forceOpen () {
    setIsVisible(true);
    setIsAnimating(false);
    setFactor(1f);
  }

  private void forceClose () {
    setIsVisible(false);
    setIsAnimating(false);
    setFactor(0f);
    hideView();
  }

  public void drop () {
    if (factor < .4f) {
      setIsVisible(true);
      close(0f, null);
    } else {
      setIsVisible(false);
      open(0f);
    }
  }

  public void forceDrop () {
    if (factor < .4f) {
      forceClose();
    } else {
      forceOpen();
    }
  }

  private ContentFrameLayout currentView;

  // NGgram: with Expressive design the open drawer keeps its place and shrinks (MDC side sheet back) during the gesture.
  private com.dpkydv.nggram.appearance.NggramMotion.BackScale nggramBackScale;

  @Override
  public boolean onSystemBackStarted (@NonNull BackEventCompat backEvent) {
    boolean prepared = prepare();
    if (prepared && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !com.dpkydv.nggram.appearance.NggramMotion.reduce() && contentView != null) {
      if (nggramBackScale == null) {
        nggramBackScale = new com.dpkydv.nggram.appearance.NggramMotion.BackScale(contentView, Lang.rtl() ? com.dpkydv.nggram.appearance.NggramMotion.BackScale.SIDE_RIGHT : com.dpkydv.nggram.appearance.NggramMotion.BackScale.SIDE_LEFT);
      }
      nggramBackScale.start(backEvent.getSwipeEdge() == BackEventCompat.EDGE_LEFT);
    }
    return prepared;
  }

  @Override
  public void onSystemBackProgressed (@NonNull BackEventCompat backEvent) {
    if (!isAnimating) {
      if (nggramBackScale != null && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !com.dpkydv.nggram.appearance.NggramMotion.reduce()) {
        nggramBackScale.progress(backEvent.getProgress());
        return;
      }
      setFactor(1f - backEvent.getProgress());
    }
  }

  @Override
  public void onSystemBackCancelled () {
    if (nggramBackScale != null) {
      nggramBackScale.release();
    }
    if (!isAnimating) {
      setIsVisible(false);
      open(0f);
    }
  }

  @Override
  public boolean onSystemBackPressed () {
    if (!isAnimating) {
      setIsVisible(true);
      close(0f, null);
      return true;
    }
    return false;
  }

  // private int currentScreenWidth;

  public boolean isNeeded () {
    ViewController<?> c = nggramOwner();
    return c != null && c.useDrawer();
  }

  // NGgram: two panes (NggramTwoPane). The side menu belongs to the chat list pane: it opens over it from the screen
  // edge whatever is open in the chat pane, by its menu button or by a swipe that starts in it
  // (NavigationGestureController). With one pane everything is as in Telegram X.

  @Nullable
  private com.dpkydv.nggram.layout.NggramTwoPane nggramTwoPane () {
    com.dpkydv.nggram.layout.NggramTwoPane twoPane = context.nggramTwoPane();
    return twoPane != null && twoPane.isActive() ? twoPane : null;
  }

  /** The screen the side menu opens for: the chat list pane's top screen with two panes, else the top screen. */
  @Nullable
  private ViewController<?> nggramOwner () {
    NavigationController list = com.dpkydv.nggram.layout.NggramTwoPaneGestures.listNavigation(context);
    if (list != null) {
      ViewController<?> c = list.getCurrentStackItem();
      if (c != null) {
        return c;
      }
    }
    return context.navigation().getCurrentStackItem();
  }

  private boolean nggramSwipeEnabled = true;

  /**
   * NGgram: whether a swipe from the screen edge opens the side menu. The navigation rail turns it off on wide windows,
   * where it stands in for the menu; the menu button still opens it, and an open menu can still be swiped closed.
   */
  public void nggramSetSwipeEnabled (boolean enabled) {
    this.nggramSwipeEnabled = enabled;
  }

  public boolean nggramSwipeEnabled () {
    return nggramSwipeEnabled;
  }

  public boolean prepare () {
    if (!isNeeded() && !isVisible) {
      return false;
    }

    if (isAnimating) {
      return false;
    }

    showView();

    /*View view = UI.getCurrentStackItem().getWrap();
    if (view instanceof ContentFrameLayout) {
      currentView = (ContentFrameLayout) view;
    } else {
      currentView = null;
    }*/

    if (!isVisible) {
      context().getOverlayView().setAlpha(0f);

      // NGgram: ghost mode may have been changed in Settings since the drawer was built.
      int ghostIndex = adapter != null ? adapter.indexOfViewById(R.id.btn_nggramGhostMode) : -1;
      if (ghostIndex != -1) {
        adapter.setToggled(adapter.getItems().get(ghostIndex), com.dpkydv.nggram.NggramSettings.instance().isAnyGhostEnabled());
      }
      nggramUpdateExpressiveToggle();
      nggramUpdateHolidayToggle();

      if (Lang.rtl()) {
        contentView.setTranslationX(getScreenWidth());
      } else {
        contentView.setTranslationX(-currentWidth());
      }
    }

    return true;
  }

  private float getScreenWidth () {
    View navigationView = context.navigation().getValue();
    if (nggramTwoPane() != null && navigationView.getParent() instanceof View) {
      // NGgram: the navigation is only the chat pane there; the menu slides in from the screen edge (right to left)
      return ((View) navigationView.getParent()).getMeasuredWidth();
    }
    return navigationView.getMeasuredWidth();
  }

  public void translate (int lastScrollX) {
    float translation;
    if (Lang.rtl()) {
      translation = isVisible ? currentWidth() - lastScrollX : -lastScrollX;
    } else {
      translation = isVisible ? currentWidth() + lastScrollX : lastScrollX;
    }
    setFactor(MathUtils.clamp(translation / (float) currentWidth()));
  }

  private float factor;

  private final RecyclerView.ItemAnimator recyclerAnimator = nggramDrawerAnimator();

  /** NGgram: with Expressive design accounts added or removed spring and plain row changes redraw in place. */
  private static RecyclerView.ItemAnimator nggramDrawerAnimator () {
    CustomItemAnimator animator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 160l);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      animator.setSupportsChangeAnimations(false);
    }
    return animator;
  }

  public void setFactor (float factor) {
    if (this.factor != factor) {
      if (factor == 0f && recyclerView.getItemAnimator() != null) {
        recyclerView.setItemAnimator(null);
      } else if (factor > 0f && recyclerView.getItemAnimator() == null) {
        recyclerView.setItemAnimator(recyclerAnimator);
        checkSettingsClickBait();
      }
      cancelSupportOpen();

      float translation, oldTranslation;

      if (Lang.rtl()) {
        float currentScreenWidth = getScreenWidth();
        translation = currentScreenWidth - (currentWidth() - shadowWidth) * factor;
        oldTranslation = currentScreenWidth - (currentWidth() - shadowWidth) * this.factor;
      } else {
        translation = -currentWidth() * (1f - factor);
        oldTranslation = -currentWidth() * (1f - this.factor);
      }

      if (factor != 0f && factor != 1f && Math.abs(oldTranslation - translation) < 1f) {
        return;
      }

      this.factor = factor;

      View overlay = context().getOverlayView();
      contentView.setTranslationX(translation);
      if (overlay != null) {
        overlay.setAlpha((com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? .32f : .6f) * factor); // NGgram: M3 scrim
      }

      /*float cx = currentWidth * factor;
      overlay.setTranslationX(cx <= 1f ? 0 : cx - 1f);*/
      if (currentView != null) {
        int clipLeft = (int) (currentWidth() * factor);
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !Lang.rtl()) {
          clipLeft = com.dpkydv.nggram.appearance.NggramFrost.on(context()) ? 0 : // NGgram: Frosted bars: the page shines through the menu
            Math.max(0, clipLeft - Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_L)); // NGgram: the page shows behind the rounded corners
        }
        currentView.setClipLeft(clipLeft);
      }

      if (factor == 0f && !StringUtils.isEmpty(shareTextOnClose)) {
        shareText(shareTextOnClose);
      }
    }
  }

  public float getFactor () {
    return factor;
  }

  public float lastTranslation () {
    return currentWidth() * (1f - factor);
  }

  /*private static class DrawerItem {
    private final int id;
    private final int icon;
    private final int string;
    private int viewType = DrawerHolder.TYPE_DRAWER_ITEM;

    public DrawerItem (int viewType) {
      this.id = 0;
      this.icon = 0;
      this.string = 0;
      this.viewType = viewType;
    }

    public DrawerItem (@IdRes int id, @DrawableRes int icon, @StringRes int string) {
      this.id = id;
      this.icon = icon;
      this.string = string;
    }

    public DrawerItem setViewType (int viewType) {
      this.viewType = viewType;
      return this;
    }

    public int getId () {
      return id;
    }

    public int getIcon () {
      return icon;
    }

    public int getString () {
      return string;
    }
  }

  private static class DrawerAdapter extends RecyclerView.Adapter<DrawerHolder> {
    private final ViewController context;
    private final ArrayList<SettingItem> settingItems;
    private final View.OnClickListener onClickListener;
    private final ViewController themeProvider;

    public DrawerAdapter (ViewController context, ArrayList<SettingItem> settingItems, View.OnClickListener onClickListener, ViewController themeProvider) {
      this.context = context;
      this.settingItems = settingItems;
      this.onClickListener = onClickListener;
      this.themeProvider = themeProvider;
    }

    public int indexOfSettingById (@IdRes int id) {
      int i = 1;
      for (SettingItem item : settingItems) {
        if (item.getId() == id) {
          return i;
        }
        i++;
      }
      return -1;
    }

    @Override
    public DrawerHolder onCreateViewHolder (ViewGroup parent, int viewType) {
      return DrawerHolder.create(context.context(), viewType, onClickListener, themeProvider);
    }

    @Override
    public void onBindViewHolder (DrawerHolder holder, int position) {
      final int viewType = holder.getItemViewType();
      switch (viewType) {
        case DrawerHolder.TYPE_DRAWER_ITEM:
        case DrawerHolder.TYPE_DRAWER_RADIO_ITEM: {
          SettingItem item = settingItems.get(position - 1);
          DrawerItemView view = viewType == DrawerHolder.TYPE_DRAWER_RADIO_ITEM ? (DrawerItemView) ((FrameLayoutFix) holder.itemView).getChildAt (0) : (DrawerItemView) holder.itemView;
          view.setId(item.getId());
          view.setIcon(Screen.dp(18f), Screen.dp(13.5f), item.getIcon());
          view.setText(item.getString());
          if (viewType == DrawerHolder.TYPE_DRAWER_RADIO_ITEM) {
            RadioButton radioButton =  (RadioButton) ((FrameLayoutFix) holder.itemView).getChildAt(1);
            switch (item.getId()) {
              case R.id.btn_night: {
                radioButton.setRadioEnabled(ThemeManager.isDarkTheme(ThemeManager.globalTheme()), false);
                break;
              }
              case R.id.btn_bubble: {
                radioButton.setRadioEnabled(context.context().currentTdlib().settings().chatStyle() == ThemeManager.CHAT_STYLE_BUBBLES, false);
                break;
              }
            }
          }
          break;
        }
      }
    }

    @Override
    public int getItemCount () {
      return settingItems.size() + 1; // TODO chats
    }

    @Override
    public int getItemViewType (int position) {
      if (position == 0) {
        return DrawerHolder.TYPE_EMPTY;
      } else if (--position < settingItems.size()) {
        return settingItems.get(position).viewType;
      }
      // TODO
      return DrawerHolder.TYPE_EMPTY;
    }
  }

  private static class DrawerHolder extends RecyclerView.ViewHolder {
    public static final int TYPE_EMPTY = 0;
    public static final int TYPE_SEPARATOR = 1;
    public static final int TYPE_CHAT = 3;
    public static final int TYPE_DRAWER_ITEM = 4;
    public static final int TYPE_DRAWER_RADIO_ITEM = 5;

    public DrawerHolder (View itemView) {
      super(itemView);
    }

    public static DrawerHolder create (Context context, int viewType, View.OnClickListener onClickListener, @Nullable ViewController themeProvider) {
      switch (viewType) {
        case TYPE_EMPTY: {
          View view = new View(context);
          view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(6f)));
          return new DrawerHolder(view);
        }
        case TYPE_SEPARATOR: {
          SeparatorView separatorView = new SeparatorView(context);
          separatorView.setSeparatorHeight(Math.max(1, Screen.dp(.5f)));
          if (themeProvider != null) {
            themeProvider.addThemeInvalidateListener(separatorView);
          }
          separatorView.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(18f)));
          return new DrawerHolder(separatorView);
        }
        case TYPE_DRAWER_ITEM:
        case TYPE_DRAWER_RADIO_ITEM: {
          DrawerItemView item = new DrawerItemView(context);
          if (themeProvider != null) {
            themeProvider.addThemeInvalidateListener(item);
          }
          item.setItemHeight(Screen.dp(52f));
          item.setIcon(Screen.dp(18f), Screen.dp(13.5f), R.drawable.ic_settings_gray);
          item.setOnClickListener(onClickListener);

          if (viewType == TYPE_DRAWER_RADIO_ITEM) {
            FrameLayoutFix wrap = new FrameLayoutFix(context);
            wrap.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(52f)));
            wrap.addView(item);
            RadioButton radioButton = new RadioButton(context);
            radioButton.init(false);
            radioButton.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
            wrap.addView(radioButton);
            if (themeProvider != null) {
              themeProvider.addThemeInvalidateListener(radioButton);
            }

            return new DrawerHolder(wrap);
          }
          return new DrawerHolder(item);
        }
        case TYPE_CHAT: {
          // TODO
          break;
        }
      }
      throw new IllegalArgumentException("viewType == " + viewType);
    }
  }*/
}
