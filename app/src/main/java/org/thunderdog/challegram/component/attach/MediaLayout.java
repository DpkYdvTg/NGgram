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
 * File created on 19/10/2016
 */
package org.thunderdog.challegram.component.attach;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.collection.LongSparseArray;


import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.TGUser;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.mediaview.AvatarPickerMode;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.BackListener;
import org.thunderdog.challegram.navigation.CounterHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeChangeListener;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.CreatePollController;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.ui.SetSenderController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.util.Permissions;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.SendButton;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.DeviceUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.lambda.Destroyable;
import tgx.td.Td;
import tgx.td.TdConstants;

public class MediaLayout extends FrameLayoutFix implements
  MediaBottomBar.Callback, BaseActivity.PopupAnimatorOverride,
  View.OnClickListener, BaseActivity.ActivityListener, ActivityResultHandler, /*ActivityResultCancelHandler,*/ BackListener,
  PopupLayout.AnimatedPopupProvider, PopupLayout.DismissListener, FactorAnimator.Target, ThemeChangeListener, Lang.Listener, Destroyable, PopupLayout.TouchDownInterceptor, RootFrameLayout.MarginModifier, com.dpkydv.nggram.appearance.NggramFrost.Backdrop {

  private interface MediaCallback { }

  public interface MediaGalleryCallback extends MediaCallback {
    void onSendVideo (ImageGalleryFile file, boolean isFirst);
    void onSendPhoto (ImageGalleryFile file, boolean isFirst);
  }

  public static final long REVEAL_DURATION = 220l;
  public static final long REVEAL_HIDE_DURATION = 285l;

  public static final int MODE_DEFAULT = 0;
  public static final int MODE_LOCATION = 1;
  public static final int MODE_GALLERY = 2;
  public static final int MODE_CUSTOM_POPUP = 3;
  public static final int MODE_AVATAR_PICKER = 4;
  public static final int MODE_CUSTOM_ADAPTER = 5;

  private int mode;
  private @AvatarPickerMode int avatarPickerMode = AvatarPickerMode.NONE;
  private @Nullable MediaCallback callback;

  // Data
  private boolean noMediaAccess;
  private @Nullable MessagesController target;

  // Children
  private MediaBottomBaseController<?>[] controllers;
  private @Nullable MediaBottomBar bottomBar;
  private @Nullable ShadowView shadowView;
  private MediaBottomBaseController<?> currentController;

  private View customBottomBar;

  private final ThemeListenerList themeListeners = new ThemeListenerList();

  private final ViewController<?> parent;

  /** NGgram Check In: set to pick a destination; a picked place goes here and nothing is sent. */
  public @Nullable com.dpkydv.nggram.checkin.NggramCheckInSheet.PickListener nggramPickListener;
  private boolean nggramPicked;

  public MediaLayout (ViewController<?> context) {
    super(context.context());
    this.parent = context;
  }

  private int extraBottomInset, extraBottomInsetWithoutIme;

  private void setExtraBottomInset (int extraBottomInset, int extraBottomInsetWithoutIme) {
    if (this.extraBottomInset != extraBottomInset || this.extraBottomInsetWithoutIme != extraBottomInsetWithoutIme) {
      final boolean nggramImeWasVisible = nggramImeVisible();
      this.extraBottomInset = extraBottomInset;
      this.extraBottomInsetWithoutIme = extraBottomInsetWithoutIme;
      if (bottomBar != null) {
        bottomBar.setBottomInset(extraBottomInsetWithoutIme);
      }
      nggramFitPhotoBar();
      for (MediaBottomBaseController<?> controller : controllers) {
        if (controller != null) {
          controller.setBottomInset(extraBottomInset, extraBottomInsetWithoutIme);
        }
      }
      nggramOnInsetsChanged(nggramImeWasVisible); // NGgram: the caption field's emoji panel gives way to the keyboard
      nggramLayoutPill(); // NGgram: the caption row stays above the bar and the keyboard
    }
  }

  @Override
  public void onApplyMarginInsets (View child, LayoutParams params, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
    int left = legacyInsets.left, right = legacyInsets.right;
    if (nggramFindPaneMargins()) {
      // NGgram: within its pane (see nggramPaneView)
      left = Math.max(left, nggramPaneLeft);
      right = Math.max(right, nggramPaneRight);
    }
    Views.setMargins(params, left, legacyInsets.top, right, 0);
    setExtraBottomInset(insets.bottom, insetsWithoutIme.bottom);
  }

  // NGgram: with two panes (or the navigation rail) the sheet covers only the pane it was opened from (the chat), not
  // the chat list beside it nor the rail: its corners, handle, lists and navigation bar are as wide as that pane, while
  // the popup's scrim still dims the whole window (a tap on it closes the sheet). Its margins are set on every measure
  // of the popup (onApplyMarginInsets) from where the pane was laid out; when the pane moves (fold, unfold, the rail
  // coming or going) the popup measures again. Telegram X's single pane and the cover screen keep the full width.

  private int nggramPaneLeft, nggramPaneRight;
  private @Nullable View nggramWatchedPane;
  private @Nullable View.OnLayoutChangeListener nggramPaneListener;
  private @Nullable Runnable nggramRelayout;

  /** The pane (a navigation's view) the sheet belongs to while it is kept within it, else null. */
  private @Nullable View nggramPaneView () {
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return null;
    }
    BaseActivity activity = UI.getContext(getContext());
    com.dpkydv.nggram.layout.NggramTwoPane twoPane = activity != null ? activity.nggramTwoPane() : null;
    if (twoPane == null || !(twoPane.isActive() || twoPane.isRailShown())) {
      return null;
    }
    NavigationController navigation = parent != null && !parent.isDestroyed() ? parent.getParentOrSelf().navigationController() : null;
    if (navigation == null || navigation.isDestroyed()) {
      navigation = activity.navigation();
    }
    View pane = navigation != null && !navigation.isDestroyed() ? navigation.getValue() : null;
    return pane != null && pane.getParent() != null && pane.getWidth() > 0 ? pane : null;
  }

  /**
   * Sets {@link #nggramPaneLeft} and {@link #nggramPaneRight}: the space between the popup's sides and the pane's, from
   * the pane's last layout (absolute, so a right-to-left layout with the chat on the left needs nothing more). False
   * when the sheet takes the popup's whole width.
   */
  private boolean nggramFindPaneMargins () {
    View pane = nggramPaneView();
    View host = getParent() instanceof View ? (View) getParent() : null;
    if (pane == null || host == null || !(host.getParent() instanceof View)) {
      return false;
    }
    View root = (View) host.getParent();
    int left = pane.getLeft();
    android.view.ViewParent p = pane.getParent();
    while (p instanceof View && p != root) {
      left += ((View) p).getLeft();
      p = p.getParent();
    }
    if (p != root) {
      return false; // the pane is not under the popup's parent
    }
    final boolean hostLaidOut = host.getWidth() > 0;
    final int hostWidth = hostLaidOut ? host.getWidth() : root.getWidth();
    left -= hostLaidOut ? host.getLeft() : 0;
    final int right = hostWidth - (left + pane.getWidth());
    if (left <= 0 && right <= 0) {
      return false;
    }
    nggramPaneLeft = Math.max(0, left);
    nggramPaneRight = Math.max(0, right);
    return true;
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    nggramWatchPane();
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    nggramUnwatchPane();
  }

  /** Measures the popup again whenever the pane moves sideways or changes width. */
  private void nggramWatchPane () {
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return;
    }
    BaseActivity activity = UI.getContext(getContext());
    NavigationController navigation = parent != null && !parent.isDestroyed() ? parent.getParentOrSelf().navigationController() : null;
    if (navigation == null && activity != null) {
      navigation = activity.navigation();
    }
    View pane = navigation != null && !navigation.isDestroyed() ? navigation.getValue() : null;
    if (pane == null || pane == nggramWatchedPane) {
      return;
    }
    nggramUnwatchPane();
    if (nggramPaneListener == null) {
      nggramRelayout = () -> {
        View host = getParent() instanceof View ? (View) getParent() : null;
        if (host != null) {
          host.requestLayout();
        }
      };
      nggramPaneListener = (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
        if (left != oldLeft || right != oldRight) {
          removeCallbacks(nggramRelayout);
          post(nggramRelayout); // not during the layout pass that moved the pane
        }
      };
    }
    pane.addOnLayoutChangeListener(nggramPaneListener);
    nggramWatchedPane = pane;
  }

  private void nggramUnwatchPane () {
    if (nggramWatchedPane != null && nggramPaneListener != null) {
      nggramWatchedPane.removeOnLayoutChangeListener(nggramPaneListener);
    }
    nggramWatchedPane = null;
    if (nggramRelayout != null) {
      removeCallbacks(nggramRelayout);
    }
  }

  public Tdlib tdlib () {
    return parent.tdlib();
  }

  /** NGgram: the tab the sheet opens with, by Telegram X's number: the one in the middle of the bar. */
  public int nggramStart = com.dpkydv.nggram.chats.NggramAttachTabs.start();

  public void initDefault (MessagesController target) {
    init(MODE_DEFAULT, target);
  }

  public int getMode () {
    return mode;
  }

  public int getAvatarPickerMode () {
    return avatarPickerMode;
  }

  private boolean singleMediaMode;

  public void setSingleMediaMode (boolean singleMediaMode) {
    this.singleMediaMode = singleMediaMode;
  }

  public boolean inSingleMediaMode () {
    return singleMediaMode || avatarPickerMode != AvatarPickerMode.NONE || mode == MODE_AVATAR_PICKER;
  }

  public void setAvatarPickerMode (@AvatarPickerMode int avatarPickerMode) {
    this.avatarPickerMode = avatarPickerMode;
  }

  private boolean rtl, needVote;

  private ItemsAdapter itemsAdapter;

  public void setItemsAdapter (ItemsAdapter itemsAdapter) {
    this.itemsAdapter = itemsAdapter;
  }

  public interface ItemsAdapter {
    MediaBottomBar.BarItem[] getBottomBarItems ();
    int getDefaultItemIndex ();
    MediaBottomBaseController<?> createControllerForIndex(int index);
    boolean needBottomBar ();
  }

  public void init (int mode, MessagesController target) {
    this.mode = mode;
    this.target = target;
    this.rtl = Lang.rtl();
    this.needVote = false;
    final MediaBottomBar.BarItem[] items;
    final int index;

    switch (mode) {
      case MODE_LOCATION: {
        items = new MediaBottomBar.BarItem[] {
          new MediaBottomBar.BarItem(R.drawable.baseline_location_on_24, R.string.Location, ColorId.attachLocation, Screen.dp(1f))
        };
        index = 0;
        break;
      }
      case MODE_AVATAR_PICKER:
      case MODE_GALLERY: {
        items = new MediaBottomBar.BarItem[] {
          new MediaBottomBar.BarItem(R.drawable.baseline_location_on_24, R.string.Gallery, ColorId.attachPhoto, Screen.dp(1f))
        };
        index = 0;
        break;
      }
      case MODE_CUSTOM_ADAPTER: {
        items = itemsAdapter.getBottomBarItems();
        index = itemsAdapter.getDefaultItemIndex();
        if (itemsAdapter.needBottomBar()) {
          mode = MODE_DEFAULT;
        }
        break;
      }
      default: {
        this.needVote = tdlib().canSendPolls(getTargetChatId());
        // NGgram: the tabs in the user's order (hold one in the bar and drag it, or Attach menu tabs in the settings), the
        // other way around in right-to-left languages
        nggramTabs = com.dpkydv.nggram.chats.NggramAttachTabs.order(rtl);
        items = new MediaBottomBar.BarItem[nggramTabs.length];
        for (int i = 0; i < items.length; i++) {
          items[i] = nggramNewTab(nggramTabs[i]);
        }
        index = nggramPlace(nggramStart); // the one in the middle, or the gallery for more pictures
        mode = MODE_DEFAULT;
        break;
      }
    }

    controllers = new MediaBottomBaseController<?>[items.length];

    if (mode == MODE_DEFAULT) {
      bottomBar = new MediaBottomBar(getContext());
      bottomBar.setBottomInset(extraBottomInsetWithoutIme);
      bottomBar.setItems(items, index);
      bottomBar.setCallback(this);
      shadowView = new ShadowView(getContext());
      shadowView.setSimpleTopShadow(true);
      themeListeners.addThemeInvalidateListener(bottomBar);
      FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(shadowView.getLayoutParams());
      params.bottomMargin = bottomBar.getLayoutParams().height;
      params.gravity = Gravity.BOTTOM;
      shadowView.setLayoutParams(params);
      themeListeners.addThemeInvalidateListener(shadowView);
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        shadowView.setVisibility(View.GONE); // NGgram: the Material 3 Expressive navigation bar has no shadow
      }
    }

    currentController = getControllerForIndex(index);
    View controllerView = currentController.getValue();
    if (currentController != null) {
      setAllowSpoiler(currentController.allowSpoiler());
    }

    addView(controllerView);
    nggramPrepareGlass();
    if (mode == MODE_DEFAULT) {
      addView(bottomBar);
      addView(shadowView);
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && false) { // FIXME
      setElevation(Screen.dp(10f));
      setTranslationZ(Screen.dp(1f));
      setOutlineProvider(new android.view.ViewOutlineProvider() {
        @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
        @Override
        public void getOutline (View view, android.graphics.Outline outline) {
          int top = currentController.getCurrentHeight() + (int) currentController.getValue().getTranslationY();
          int bottom = getMeasuredHeight();

          int left = 0;
          int right = getMeasuredWidth();

          outline.setRect(left, top, right, bottom);
        }
      });
    }

    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    ThemeManager.instance().addThemeListener(this);
    Lang.addLanguageListener(this);
  }

  public void initCustom () {
    mode = MODE_CUSTOM_POPUP;
    controllers = new MediaBottomBaseController<?>[1];
    currentController = getControllerForIndex(0);
    View controllerView = currentController.getValue();

    addView(controllerView);
    nggramPrepareGlass();

    if (mode == MODE_DEFAULT) {
      setCustomBottomBar(currentController.createCustomBottomBar());
    }

    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    ThemeManager.instance().addThemeListener(this);
    Lang.addLanguageListener(this);
  }

  public void setCustomBottomBar (View bottomBar) {
    addView(customBottomBar = bottomBar);
    themeListeners.addThemeInvalidateListener(customBottomBar);
    customBottomBar.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    customBottomBar.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.EXACTLY);
  }

  private int nggramPhotoBarHeight;

  /** NGgram: the photo picker's own bar (Remove photo) keeps clear of the system's navigation bar: its button lay under it. */
  private void nggramFitPhotoBar () {
    if (customBottomBar == null || mode != MODE_AVATAR_PICKER || customBottomBar.getLayoutParams() == null) {
      return;
    }
    final ViewGroup.LayoutParams params = customBottomBar.getLayoutParams();
    if (nggramPhotoBarHeight == 0 && params.height > 0) {
      nggramPhotoBarHeight = params.height;
    }
    if (nggramPhotoBarHeight > 0 && params.height != nggramPhotoBarHeight + extraBottomInsetWithoutIme) {
      params.height = nggramPhotoBarHeight + extraBottomInsetWithoutIme;
      customBottomBar.setPadding(customBottomBar.getPaddingLeft(), customBottomBar.getPaddingTop(), customBottomBar.getPaddingRight(), extraBottomInsetWithoutIme);
      customBottomBar.setLayoutParams(params);
    }
  }

  public View getCustomBottomBar () {
    return customBottomBar;
  }

  @Override
  public void onLanguagePackEvent (int event, int arg1) {
    if (Lang.hasDirectionChanged(event, arg1)) {
      // TODO checkRtl();
    }
  }

  @Override
  public boolean needsTempUpdates () {
    return true;
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    themeListeners.onThemeColorsChanged(areTemp);
    invalidate(); // NGgram: it draws the see-through sheet itself
    if (headerView != null) {
      MediaBottomBaseController<?> c = getCurrentController();
      if (c != null) {
        headerView.resetColors(c, null);
      }
    }
  }

  public void setCallback (@NonNull MediaCallback callback) {
    this.callback = callback;
  }

  public boolean inSpecificMode () {
    return mode != MODE_DEFAULT;
  }

  public void onConfirmExit (boolean isExitingSelection) {
    if (isExitingSelection) {
      cancelMultiSelection();
    } else {
      hide(false);
    }
  }

  @Override
  public boolean onBackPressed (boolean fromTop, boolean commit) {
    if (nggramEmojiShown) {
      // NGgram: Back closes the caption field's emoji panel first, as the keyboard
      if (commit) {
        nggramCloseEmoji(false);
      }
      return true;
    }
    MediaBottomBaseController<?> c = getCurrentController();
    if (c.isAnimating()) {
      return true;
    }
    if (c.performOnBackPressed(fromTop, commit)) {
      return true;
    }
    if (counterView != null && counterView.isEnabled()) {
      if (commit) {
        if (!c.showExitWarning(false, commit)) {
          cancelMultiSelection();
        }
      }
      return true;
    }
    if (c.isExpanded()) {
      if (commit) {
        c.collapseToStart();
      }
      return true;
    }
    return nggramAskBeforeClosing(c, commit);
  }

  /** NGgram: a poll that was started on its page and would go with the sheet, whichever page is open now. */
  @Nullable MediaBottomPollController nggramStartedPoll () {
    if (controllers != null) {
      for (MediaBottomBaseController<?> c : controllers) {
        if (c instanceof MediaBottomPollController && ((MediaBottomPollController) c).hasStartedPoll()) {
          return (MediaBottomPollController) c;
        }
      }
    }
    return null;
  }

  private boolean nggramAskBeforeClosing (@NonNull MediaBottomBaseController<?> c, boolean commit) {
    if (c.showExitWarning(false, commit)) {
      return true;
    }
    final MediaBottomPollController poll = nggramStartedPoll();
    return poll != null && poll.showExitWarning(false, commit);
  }

  /** NGgram: the page's name has changed (a poll became a quiz). */
  void nggramUpdateTitle (MediaBottomBaseController<?> c) {
    if (headerView != null && getCurrentController() == c) {
      headerView.setTitle(c);
    }
  }

  public long getTargetChatId () {
    return target != null ? target.getChatId() : 0;
  }

  @Nullable
  public TdApi.MessageTopic getTargetTopicId () {
    return target != null ? target.getMessageTopicId() : null;
  }

  public boolean areScheduledOnly () {
    return target != null && target.areScheduledOnly();
  }

  public MessagesController getTarget () {
    return target;
  }

  public int getCurrentContentWidth () {
    View pane = nggramPaneView();
    if (pane != null) {
      // NGgram: kept within its pane, the sheet is as wide as that pane, not the window
      return bottomBar != null ? bottomBar.getCurrentBarWidth(pane.getWidth()) : pane.getWidth();
    }
    return bottomBar != null ? bottomBar.getCurrentBarWidth() : Screen.currentWidth();
  }

  public HeaderView getHeaderView () {
    if (headerView == null) {
      prepareHeader();
    }
    return headerView;
  }

  private MediaBottomBaseController<?> getControllerForIndex (int index) {
    MediaBottomBaseController<?> c = controllers[index];
    if (c == null) {
      c = createControllerForIndex(index);
      c.attachToThemeListeners(themeListeners);
      c.setBottomInset(extraBottomInsetWithoutIme, extraBottomInsetWithoutIme);
      controllers[index] = c;
    }
    return c;
  }

  public MediaBottomBaseController<?> createControllerForIndex (int index) {
    switch (mode) {
      case MODE_LOCATION: {
        return new MediaBottomLocationController(this);
      }
      case MODE_AVATAR_PICKER:
      case MODE_GALLERY: {
        MediaBottomGalleryController c = new MediaBottomGalleryController(this);
        c.setArguments(new MediaBottomGalleryController.Arguments(mode == MODE_GALLERY || (mode == MODE_AVATAR_PICKER && avatarPickerMode == AvatarPickerMode.NONE)));
        return c;
      }
      case MODE_CUSTOM_ADAPTER: {
        return itemsAdapter.createControllerForIndex(index);
      }
    }
    switch (nggramSection(index)) { // NGgram: the user's order, and right to left
      case 0: return new MediaBottomContactsController(this);
      case 1: return new MediaBottomFilesController(this);
      case 2: return new MediaBottomGalleryController(this);
      case 3: return new MediaBottomLocationController(this);
      case 4: return needVote ? new MediaBottomPollController(this) : new MediaBottomInlineBotsController(this); // NGgram: a poll is made in the sheet
      default: throw new IllegalArgumentException("Unknown index passed: " + index);
    }
  }

  private MediaBottomBaseController<?> getCurrentController () {
    return bottomBar != null ? controllers[bottomBar.getCurrentIndex()] : controllers[0];
  }

  private boolean disallowGallerySystemPicker;

  public void setDisallowGallerySystemPicker (boolean disallowGallerySystemPicker) {
    this.disallowGallerySystemPicker = disallowGallerySystemPicker;
  }

  public boolean isDisallowGallerySystemPicker () {
    return disallowGallerySystemPicker;
  }

  // Setters

  public void setNoMediaAccess () {
    noMediaAccess = true;
  }

  // Interaction

  public void preload (Runnable after, long timeout) {
    getCurrentController().preload(after, timeout);
  }

  private PopupLayout popupLayout;

  public void show () {
    show(false);
  }

  public void show (boolean overlayStatusBar) {
    popupLayout = new PopupLayout(getContext());
    popupLayout.setTouchDownInterceptor(this);
    popupLayout.setActivityListener(this);
    popupLayout.setHideKeyboard();
    popupLayout.setDismissListener(this);
    popupLayout.setNeedRootInsets();
    popupLayout.setOverlayStatusBar(overlayStatusBar);
    popupLayout.init(true);
    popupLayout.showAnimatedPopupView(this, this);
  }

  @Override
  public boolean onBackgroundTouchDown (PopupLayout popupLayout, MotionEvent e) {
    MediaBottomBaseController<?> c = getCurrentController();
    return c != null && nggramAskBeforeClosing(c, true);
  }

  @Override
  public void prepareShowAnimation () {

  }

  private PopupLayout openingPopup;

  @Override
  public void launchShowAnimation (PopupLayout openingPopup) {
    this.openingPopup = openingPopup;
    nggramShowAnimator = createCustomShowAnimator();
    nggramShowAnimator.start();
  }

  /** NGgram: the sheet on its way in (kept after it ends). */
  private @Nullable Animator nggramShowAnimator;
  /** NGgram: how far the sheet has come in (0..1), its scrim with it. */
  private float nggramRevealed;

  /**
   * NGgram: closed while it opens, the sheet turns around where it is. The way in went on under the way out: the scrim
   * jumped to full, the sheet kept rising as it closed, and a closed sheet was told it had opened.
   */
  private void nggramStopShow () {
    if (nggramShowAnimator != null) {
      nggramShowAnimator.removeAllListeners();
      nggramShowAnimator.cancel();
      nggramShowAnimator = null;
    }
  }

  /** NGgram: the sheet shrinks under the finger during the back gesture, as the other sheets (it closes from there). */
  @Override
  public org.thunderdog.challegram.navigation.SystemBackEventListener nggramBackTarget (PopupLayout popup) {
    return com.dpkydv.nggram.appearance.NggramMotion.sheetBackTarget(this);
  }

  private PopupLayout pendingPopup;

  @Override
  public boolean launchHideAnimation (PopupLayout popup, FactorAnimator ignored) {
    nggramCloseEmoji(false); // NGgram: the caption field's emoji panel goes as the sheet starts to (a tap on the scrim too)
    nggramStopShow(); // NGgram
    pendingPopup = popup;
    Animator animator = createCustomHideAnimator();
    if (animator != null) {
      animator.start();
      return true;
    } else {
      pendingPopup = null;
    }
    return false;
  }

  /**
   * NGgram: a screen opened from a page (a poll's countries): the sheet waits behind it and is back when it closes. It is
   * no popup of the activity's meanwhile, or opening the screen would close it, and Back would go to it.
   */
  void nggramOpenOver (ViewController<?> c) {
    if (target == null || popupLayout == null || hidden || nggramWaiting) {
      return;
    }
    final BaseActivity activity = UI.getContext(getContext());
    final boolean coversScreen = !visible; // at full height the chat under the sheet isn't drawn
    nggramWaiting = true;
    c.addDestroyListener(() -> nggramComeBack(activity, coversScreen));
    activity.nggramSetAside(popupLayout);
    setContentVisible(true);
    if (!target.navigateTo(c)) {
      nggramComeBack(activity, coversScreen);
    }
  }

  private boolean nggramWaiting;

  private void nggramComeBack (BaseActivity activity, boolean coversScreen) {
    if (!nggramWaiting) {
      return;
    }
    nggramWaiting = false;
    if (hidden || isDestroyed) {
      return;
    }
    if (target.isDestroyed() || activity.isFinishing() || activity.isDestroyed()) {
      setForceHidden();
      popupLayout.hideWindow(false); // its chat is gone
      return;
    }
    activity.nggramPutBack(popupLayout);
    if (coversScreen) {
      setContentVisible(false);
    }
  }

  private boolean hideCircular;
  private boolean hidden;

  public void setForceHidden () {
    nggramPendingSection = -1; // NGgram M3E: no deferred tab switch on the way out
    nggramCloseEmoji(false); // NGgram: the caption field's emoji panel closes with the sheet
    if (!hidden) {
      hidden = true;
      onCurrentColorChanged();
    }
  }

  public boolean isHidden () {
    return hidden;
  }

  public void forceHide () {
    nggramPendingSection = -1;
    nggramCloseEmoji(false); // NGgram: the caption field's emoji panel closes with the sheet
    if (!hidden) {
      hidden = true;
      popupLayout.hideWindow(false);
    }
  }

  public void hide (boolean multi) {
    if (hidden) {
      return;
    }
    setForceHidden();
    hideCircular = multi;

    popupLayout.hideWindow(true);
  }

  public boolean isVisible () {
    return popupLayout != null && !popupLayout.isWindowHidden();
  }

  // Callbacks

  @Override
  public void onActivityResult (int requestCode, int resultCode, Intent data) {
    if (requestCode == Intents.ACTIVITY_RESULT_MANAGE_STORAGE) {
      onActivityPermissionResult(Intents.ACTIVITY_RESULT_MANAGE_STORAGE, UI.getContext(getContext()).permissions().canManageStorage());
      return;
    }

    ViewController<?> c = getCurrentController();
    if (c instanceof ActivityResultHandler) {
      ((ActivityResultHandler) c).onActivityResult(requestCode, resultCode, data);
    }
  }

  @Override
  public void onActivityPause () {
    getCurrentController().onActivityPause();
  }

  @Override
  public void onActivityResume () {
    getCurrentController().onActivityResume();
  }

  @Override
  public void onActivityDestroy () {
    for (MediaBottomBaseController<?> controller : controllers) {
      if (controller != null) {
        controller.onActivityDestroy();
      }
    }
  }

  private boolean ignorePermissions;

  @Override
  public void onActivityPermissionResult (int code, boolean granted) {
    switch (code) {
      case BaseActivity.REQUEST_FINE_LOCATION: {
        if (granted) {
          MediaBottomLocationController c = (MediaBottomLocationController) getControllerForIndex(inSpecificMode() ? 0 : nggramPlace(3)); // NGgram: wherever it is
          c.onLocationPermissionOk();
        } else {
          ViewController<?> c = UI.getCurrentStackItem(getContext());
          if (c != null) {
            c.openMissingLocationPermissionAlert(false);
          }
        }
        break;
      }
      case BaseActivity.REQUEST_USE_CAMERA: {
        if (granted) {
          openCamera();
        } else {
          ViewController<?> c = UI.getCurrentStackItem(getContext());
          if (c != null) {
            c.openMissingCameraPermissionAlert();
          }
        }
        break;
      }
      case Intents.ACTIVITY_RESULT_MANAGE_STORAGE:
      case BaseActivity.REQUEST_READ_STORAGE: {
        if (requestedPermissionIndex == 1) {
          if (granted) {
            if (bottomBar != null) {
              bottomBar.setSelectedIndex(nggramPlace(1)); // NGgram: wherever it is
            }
          } else {
            ViewController<?> c = UI.getCurrentStackItem(getContext());
            if (c != null) {
              c.openMissingStoragePermissionAlert();
            }
          }
        }
        break;
      }
    }
    requestedPermissionIndex = -1;
  }

  private MediaBottomBaseController<?> from;
  private View fromView, toView;
  private int fromHeight, toHeight;
  private float fromY;

  private int requestedPermissionIndex = -1;

  // NGgram M3E: a tab tapped while the sheet height settles (after a drag, expandFully, collapseToStart) switches once
  // the settle ends, instead of being dropped after its click feedback. A settle to full height drops it (the bar is
  // leaving); a new drag or the hide clears it.
  private int nggramPendingSection = -1;
  private boolean nggramPendingIgnorePermissions;

  void nggramClearPendingSection () {
    nggramPendingSection = -1;
  }

  void nggramOnHeightSettled (MediaBottomBaseController<?> c) {
    if (c == getCurrentController() && nggramPendingSection >= 0 && bottomBar != null && !hidden && popupLayout != null && !popupLayout.isWindowHidden()) {
      final int i = nggramPendingSection;
      nggramPendingSection = -1;
      bottomBar.setSelectedIndex(i, nggramPendingIgnorePermissions);
    }
  }

  /**
   * NGgram: which tab is at each place of the bar: 0 Contact, 1 File, 2 Gallery, 3 Location, 4 Poll, as Telegram X numbers
   * them. In the user's order, the other way around in right-to-left languages. Null: a sheet without these tabs.
   */
  private @Nullable int[] nggramTabs;

  /** NGgram: the number of the tab at a place. */
  private int nggramSection (int place) {
    return nggramTabs != null && place >= 0 && place < nggramTabs.length ? nggramTabs[place] : place;
  }

  /** NGgram: the place of a tab. */
  private int nggramPlace (int section) {
    if (nggramTabs != null) {
      for (int i = 0; i < nggramTabs.length; i++) {
        if (nggramTabs[i] == section) {
          return i;
        }
      }
    }
    return section;
  }

  private MediaBottomBar.BarItem nggramNewTab (int section) {
    switch (section) {
      case 0: return new MediaBottomBar.BarItem(R.drawable.baseline_person_24, R.string.AttachContact, ColorId.attachContact, Screen.dp(1f));
      case 1: return new MediaBottomBar.BarItem(R.drawable.baseline_insert_drive_file_24, R.string.File, ColorId.attachFile);
      case 2: return new MediaBottomBar.BarItem(R.drawable.baseline_image_24, R.string.Gallery, ColorId.attachPhoto);
      case 3: return new MediaBottomBar.BarItem(R.drawable.baseline_location_on_24, R.string.Location, ColorId.attachLocation, Screen.dp(1f));
      default: return needVote ?
        new MediaBottomBar.BarItem(R.drawable.baseline_poll_24, R.string.CreatePoll, ColorId.attachInlineBot) :
        new MediaBottomBar.BarItem(R.drawable.deproko_baseline_bots_24, R.string.InlineBot, ColorId.attachInlineBot);
    }
  }

  @Override
  public boolean nggramCanMoveTabs () {
    return nggramTabs != null && counterFactor == 0f && !getCurrentController().isAnimating();
  }

  @Override
  public void nggramOnTabMoved (int from, int to) {
    final int tab = nggramTabs[from];
    nggramTabs[from] = nggramTabs[to];
    nggramTabs[to] = tab;
    final MediaBottomBaseController<?> controller = controllers[from];
    controllers[from] = controllers[to];
    controllers[to] = controller;
    nggramPendingSection = -1; // a place, not a tab
  }

  @Override
  public void nggramOnTabsArranged () {
    com.dpkydv.nggram.chats.NggramAttachTabs.save(nggramTabs, rtl);
  }

  @Override
  public boolean onBottomPrepareSectionChange (int fromIndex, int toIndex, boolean ignorePermissionsRequest) {
    if (counterFactor != 0f || (counterAnimator != null && counterAnimator.isAnimating()) || getCurrentController().isAnimating()) {
      return false;
    }
    if (getCurrentController().nggramIsSettling()) {
      // NGgram: the sheet height still settles: the tap waits for it
      nggramPendingSection = getCurrentController().nggramSettlesToStart() ? toIndex : -1;
      nggramPendingIgnorePermissions = ignorePermissionsRequest;
      return false;
    }
    nggramPendingSection = -1;

    switch (nggramSection(toIndex)) {
      case 2: {
        // NGgram: the sheet may have opened with another tab: the gallery asks for access here then
        if (nggramTabs != null && !ignorePermissionsRequest && controllers[toIndex] == null && UI.getContext(getContext()).permissions().requestReadExternalStorage(Permissions.ReadType.IMAGES_AND_VIDEOS, grantType -> {
          if (grantType == Permissions.GrantResult.NONE) {
            setNoMediaAccess();
          }
          if (bottomBar != null) {
            bottomBar.setSelectedIndex(nggramPlace(2), true);
          }
        })) {
          return false;
        }
        break;
      }
      case 3: {
        // NGgram: the map is MapLibre (OpenStreetMap), it needs neither Google Maps nor its key (Android 6+)
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) {
          ViewController<?> c = UI.getCurrentStackItem(getContext());
          if (c != null) {
            c.openMissingGoogleMapsAlert();
          } else {
            UI.showToast(R.string.NoGoogleMaps, Toast.LENGTH_LONG);
          }
          return false;
        }
        break;
      }
      case 1: {
        if (!ignorePermissionsRequest && UI.getContext(getContext()).permissions().requestReadExternalStorage(Permissions.ReadType.ALL, grantType -> {
          // ignore grantType
          if (bottomBar != null) {
            bottomBar.setSelectedIndex(toIndex, true);
          }
        })) {
          return false;
        }
        break;
      }
      case 4: {
        if (needVote && target == null) {
          return false; // NGgram: a poll is a page of the sheet (MediaBottomPollController), for a chat
        }
        break;
      }
    }

    setNeedSpoiler(false);

    MediaBottomBaseController<?> to;

    from = controllers[fromIndex];
    fromHeight = from.getCurrentHeight();
    fromView = from.getValue();
    fromY = fromView.getTranslationY();

    to = getControllerForIndex(toIndex);
    toView = to.getValue();
    toHeight = to.getStartHeight();
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramBeginSwitch(to); // NGgram: Material 3 Expressive crossfade on one sheet
      return true;
    }
    toView.setTranslationY(toHeight);
    if (to.isPaused()) {
      to.onActivityResume();
    }

    addView(toView, 1);

    return true;
  }

  // NGgram: Material 3 Expressive tab switch. MediaBottomBar drives it with one spring (standard spatial default) that
  // also moves its indicator. The incoming page is added in place (translation 0, alpha 0) and laid out before its first
  // frame. One sheet, drawn here under both pages, goes from the outgoing page's height to the incoming one's; the
  // outgoing page fades out by .6 of the spring's travel, the incoming one fades in from .25 and grows from .92 about the
  // sheet top. The fades overlap: a strict fade through (out by .35, in from .35) left the sheet empty for a frame or two,
  // as the spring covers its first third within about three frames. The outgoing page pauses once it is invisible; the
  // location map resumes as the incoming page starts to show. Reduce motion: a 150ms crossfade at the incoming height.
  // Expressive design off keeps Telegram X's slide.

  /** NGgram: where (in the switch spring's travel) the outgoing page is gone and the incoming one starts to show. */
  private static final float NGGRAM_SWITCH_OUT_END = .6f, NGGRAM_SWITCH_IN_START = .25f;

  private static float nggramSwitchOutAlpha (float p) {
    return 1f - com.dpkydv.nggram.appearance.NggramMotion.clamp01(p / NGGRAM_SWITCH_OUT_END);
  }

  private static float nggramSwitchInAlpha (float p) {
    return com.dpkydv.nggram.appearance.NggramMotion.clamp01((p - NGGRAM_SWITCH_IN_START) / (1f - NGGRAM_SWITCH_IN_START));
  }

  private boolean nggramSwitching, nggramSwitchReduce, nggramFromPausedEarly, nggramResumePending;
  private @Nullable MediaBottomBaseController<?> nggramSwitchTo;
  private float nggramSwitchProgress;

  private void nggramBeginSwitch (MediaBottomBaseController<?> to) {
    nggramSwitching = true;
    nggramSwitchTo = to;
    nggramSwitchReduce = com.dpkydv.nggram.appearance.NggramMotion.reduce();
    nggramFromPausedEarly = false;
    nggramResumePending = false;
    nggramSwitchProgress = 0f;
    toView.setTranslationY(0f);
    toView.setAlpha(0f);
    toView.setScaleX(1f);
    toView.setScaleY(1f);
    if (to.isPaused()) {
      if (to instanceof MediaBottomLocationController) {
        nggramResumePending = true;
      } else {
        to.onActivityResume();
      }
    }
    from.nggramSetSwitching(true);
    to.nggramSetSwitching(true);
    addView(toView, 1);
    nggramLayoutNow(toView);
    nggramApplySwitch(0f);
    nggramUpdatePill(); // the caption field leaves with the gallery tab
  }

  /** Measures and lays out a page just added, so its first frame is complete. */
  private void nggramLayoutNow (View v) {
    final int width = getMeasuredWidth(), height = getMeasuredHeight();
    if (width <= 0 || height <= 0) {
      return;
    }
    ViewGroup.LayoutParams params = v.getLayoutParams();
    int marginLeft = 0, marginTop = 0, marginRight = 0, marginBottom = 0;
    if (params instanceof MarginLayoutParams) {
      MarginLayoutParams margins = (MarginLayoutParams) params;
      marginLeft = margins.leftMargin;
      marginTop = margins.topMargin;
      marginRight = margins.rightMargin;
      marginBottom = margins.bottomMargin;
    }
    final int childWidth = Math.max(0, width - getPaddingLeft() - getPaddingRight() - marginLeft - marginRight);
    final int childHeight = Math.max(0, height - getPaddingTop() - getPaddingBottom() - marginTop - marginBottom);
    v.measure(MeasureSpec.makeMeasureSpec(childWidth, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(childHeight, MeasureSpec.EXACTLY));
    final int left = getPaddingLeft() + marginLeft, top = getPaddingTop() + marginTop;
    v.layout(left, top, left + childWidth, top + childHeight);
  }

  private void nggramApplySwitch (float factor) {
    final MediaBottomBaseController<?> to = nggramSwitchTo;
    if (to == null || from == null || toView == null || fromView == null) {
      return;
    }
    final float p = com.dpkydv.nggram.appearance.NggramMotion.clamp01(factor);
    nggramSwitchProgress = p;
    final int targetHeight = to.getCurrentHeight();
    final int height = nggramSwitchReduce ? targetHeight : Math.round(fromHeight + (targetHeight - fromHeight) * factor);
    from.nggramSetTransitionHeight(height);
    to.nggramSetTransitionHeight(height);
    final boolean slide = nggramSwipeDirection != 0 && !nggramSwitchReduce;
    final float outAlpha = slide ? (p < 1f ? 1f : 0f) : nggramSwitchReduce ? 1f - p : nggramSwitchOutAlpha(p);
    final float inAlpha = slide ? 1f : nggramSwitchReduce ? p : nggramSwitchInAlpha(p);
    fromView.setAlpha(outAlpha);
    toView.setAlpha(inAlpha);
    if (slide) {
      nggramSlide(p); // side by side under the finger, as the main screen's pages
    }
    final float scale = slide || nggramSwitchReduce ? 1f : .92f + .08f * factor;
    toView.setPivotX(toView.getWidth() / 2f);
    toView.setPivotY(to.nggramListTop());
    toView.setScaleX(scale);
    toView.setScaleY(scale);
    if (!nggramFromPausedEarly && outAlpha <= 0f) {
      nggramFromPausedEarly = true;
      from.onActivityPause(); // the gallery camera, the map: nothing renders unseen
    }
    if (nggramResumePending && p >= NGGRAM_SWITCH_IN_START) {
      nggramResumePending = false;
      to.onActivityResume();
    }
    invalidate();
  }

  // NGgram: the pages of the tabs swiped sideways, as the main screen's: the next one comes in next to the finger and the
  // bar's pill goes along (MediaBottomBar.nggramBeginSwipe). In both designs. Not over the map, which the finger moves,
  // with items picked (the bar is theirs then) or once a tile was held (that drag selects).

  /** While swiping, and until it settles: 1 to the page on the right, -1 to the one on the left. */
  private int nggramSwipeDirection;
  private boolean nggramSwipeTracking, nggramSwiping, nggramSwipeNowhere;
  private float nggramSwipeX, nggramSwipeY;
  private long nggramSwipeDownTime;
  private @Nullable android.view.VelocityTracker nggramSwipeVelocity;

  private void nggramSlide (float factor) {
    final int width = getMeasuredWidth();
    fromView.setTranslationX(-nggramSwipeDirection * width * factor);
    toView.setTranslationX(nggramSwipeDirection * width * (1f - factor));
  }

  private void nggramEndSlide () {
    if (nggramSwipeDirection != 0) {
      nggramSwipeDirection = 0;
      if (fromView != null) {
        fromView.setTranslationX(0f);
      }
      if (toView != null) {
        toView.setTranslationX(0f);
      }
    }
  }

  private boolean nggramCanSwipeFrom (float x, float y) {
    if (bottomBar == null || nggramTabs == null || hidden || counterFactor != 0f || bottomBarFactor != 1f || bottomBar.getParent() != this || y >= bottomBar.getTop() + bottomBar.getTranslationY()) {
      return false;
    }
    final MediaBottomBaseController<?> c = getCurrentController();
    if (c == null || c.isAnimating() || c.nggramIsSettling() || c.inSearchMode() || c.contentView == null || !nggramFindOffset(c.contentView)) {
      return false;
    }
    return c.isInsideRecyclerView(x + nggramBarOffsetX, y + nggramBarOffsetY) && !nggramScrollsSideways(c.getValue(), x - c.getValue().getLeft(), y - c.getValue().getTop() - c.getValue().getTranslationY());
  }

  /** Whether something under the finger moves sideways itself. */
  private static boolean nggramScrollsSideways (View view, float x, float y) {
    if (view.getVisibility() != View.VISIBLE || x < 0f || y < 0f || x >= view.getWidth() || y >= view.getHeight()) {
      return false;
    }
    if (view instanceof MediaLocationMapView || view.canScrollHorizontally(1) || view.canScrollHorizontally(-1)) {
      return true;
    }
    if (view instanceof ViewGroup) {
      final ViewGroup group = (ViewGroup) view;
      for (int i = group.getChildCount() - 1; i >= 0; i--) {
        final View child = group.getChildAt(i);
        if (child != null && nggramScrollsSideways(child, x + group.getScrollX() - child.getLeft() - child.getTranslationX(), y + group.getScrollY() - child.getTop() - child.getTranslationY())) {
          return true;
        }
      }
    }
    return false;
  }

  private boolean nggramInterceptSwipe (MotionEvent e) {
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        nggramSwiping = nggramSwipeNowhere = false;
        nggramSwipeX = e.getX();
        nggramSwipeY = e.getY();
        nggramSwipeDownTime = e.getEventTime();
        nggramSwipeTracking = nggramCanSwipeFrom(e.getX(), e.getY());
        return false;
      }
      case MotionEvent.ACTION_POINTER_DOWN: { // two fingers resize the photo grid
        nggramSwipeTracking = false;
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        if (!nggramSwipeTracking) {
          return false;
        }
        final float dx = e.getX() - nggramSwipeX, dy = e.getY() - nggramSwipeY;
        final float slop = Screen.getTouchSlop();
        if (Math.abs(dy) > slop || Math.abs(dx) > slop) {
          nggramSwipeTracking = false;
          final boolean held = e.getEventTime() - nggramSwipeDownTime >= android.view.ViewConfiguration.getLongPressTimeout();
          // Not while the page swiped before still slides into place: the direction is that one's until then
          final boolean sideways = !held && Math.abs(dx) > Math.abs(dy) * 1.5f && bottomBar != null;
          if (sideways && nggramSwipeDirection == 0) {
            nggramSwipeDirection = dx < 0f ? 1 : -1;
            final int toIndex = bottomBar.getCurrentIndex() + nggramSwipeDirection;
            if (toIndex >= 0 && toIndex < nggramTabs.length && bottomBar.nggramBeginSwipe(toIndex)) {
              nggramSwiping = true;
              nggramSwipeX = e.getX(); // from here on: no jump of the slop
              nggramSwipeVelocity = android.view.VelocityTracker.obtain();
              nggramSwipeVelocity.addMovement(e);
              if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
                toView.setTranslationY(0f); // Telegram X's pages come up from below on a tap; swiped they are side by side
                nggramSlide(0f);
              }
              return true;
            }
            nggramSwipeDirection = 0;
          }
          if (sideways) {
            // Nowhere to go (past the first or the last tab), or a page still slides: nothing happens. Left to the page, it
            // was a tap on what was under the finger: a contact, Checklist
            nggramSwipeNowhere = true;
            return true;
          }
        }
        return false;
      }
      default:
        nggramSwipeTracking = false;
        return false;
    }
  }

  private void nggramOnSwipe (MotionEvent e) {
    if (nggramSwipeVelocity != null) {
      nggramSwipeVelocity.addMovement(e);
    }
    final float width = Math.max(1, getMeasuredWidth());
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_MOVE:
        bottomBar.nggramSwipeTo((nggramSwipeX - e.getX()) * nggramSwipeDirection / width);
        break;
      case MotionEvent.ACTION_POINTER_UP:
        if (e.getActionIndex() != 0) {
          break; // another finger's
        }
        // The finger that swiped is gone: the page goes back (the other finger is somewhere else, it would jump there)
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        nggramSwiping = false;
        float velocity = 0f;
        if (nggramSwipeVelocity != null) {
          nggramSwipeVelocity.computeCurrentVelocity(1000);
          velocity = -nggramSwipeVelocity.getXVelocity() * nggramSwipeDirection;
          nggramSwipeVelocity.recycle();
          nggramSwipeVelocity = null;
        }
        final float at = (nggramSwipeX - e.getX()) * nggramSwipeDirection / width;
        final boolean thrown = Math.abs(velocity) > Screen.dp(300f);
        final boolean commit = e.getActionMasked() == MotionEvent.ACTION_UP && at > 0f && (thrown ? velocity > 0f : at > .5f);
        bottomBar.nggramEndSwipe(commit, velocity / width);
        break;
      }
    }
  }

  @Override
  public void nggramOnSectionChangeCancelled (int toIndex) {
    final MediaBottomBaseController<?> to = controllers[toIndex];
    final boolean neverResumed = nggramResumePending, resumeFrom = nggramFromPausedEarly && nggramSwitching;
    if (nggramSwitching) {
      nggramResumePending = false;
      nggramEndSwitch();
    }
    nggramEndSlide();
    fromView.setTranslationY(fromY);
    removeView(toView);
    if (to != null) {
      to.resetState();
      if (!neverResumed) {
        to.onActivityPause();
      }
    }
    if (resumeFrom) {
      from.onActivityResume();
    }
    onCurrentColorChanged();
    nggramUpdatePill();
  }

  private void nggramEndSwitch () {
    final MediaBottomBaseController<?> to = nggramSwitchTo;
    nggramSwitching = false;
    nggramSwitchTo = null;
    if (fromView != null) {
      fromView.setAlpha(1f);
    }
    if (toView != null) {
      toView.setAlpha(1f);
      toView.setScaleX(1f);
      toView.setScaleY(1f);
    }
    if (from != null) {
      from.nggramSetSwitching(false);
    }
    if (to != null) {
      if (nggramResumePending) {
        to.onActivityResume();
      }
      to.nggramSetSwitching(false);
    }
    nggramResumePending = false;
    invalidate();
  }

  // NGgram: Frosted bars. The sheet, see-through, under the page (or the two of a tab switch)
  private @Nullable com.dpkydv.nggram.appearance.NggramFrost.Panel nggramGlass;
  private final android.graphics.RectF nggramGlassRect = new android.graphics.RectF();
  private final android.graphics.Path nggramGlassPath = new android.graphics.Path();
  private boolean nggramGlassDrawn;

  /** Behind a sheet that is still, the chat is looked at this often: its blur covers most of the screen. */
  private static final long NGGRAM_GLASS_CALM = 100L;

  private boolean nggramIsPageSwitch () {
    return nggramSwitching && nggramSwitchTo != null && from != null && toView != null && toView.getParent() == this;
  }

  private @Nullable MediaBottomBaseController<?> nggramSheetPage () {
    return nggramIsPageSwitch() ? nggramSwitchTo : currentController;
  }

  private boolean nggramPlaceGlass (android.graphics.RectF out) {
    final MediaBottomBaseController<?> page = nggramSheetPage();
    final View view = page != null ? page.nggramSheetView() : null;
    if (view == null || view.getParent() != this || page.nggramGlassShare() <= 0f || !page.nggramSheetRect(out)) {
      return false;
    }
    out.offset(view.getLeft() + view.getTranslationX(), view.getTop() + view.getTranslationY());
    if (nggramIsPageSwitch()) {
      out.offset(-view.getTranslationX(), 0f); // the pages slide over the one sheet
    }
    return true;
  }

  /** Before the first layout: what is behind the sheet is there in its first frame then. */
  private void nggramPrepareGlass () {
    if (nggramGlass == null && com.dpkydv.nggram.appearance.NggramFrost.isAvailable()) {
      nggramGlass = new com.dpkydv.nggram.appearance.NggramFrost.Panel(this).at(this::nggramPlaceGlass).calm(NGGRAM_GLASS_CALM);
    }
  }

  /** Draws the sheet; returns how see-through it is, 0 when it is a solid one: its page draws that. */
  private float nggramDrawGlass (android.graphics.Canvas c) {
    if (!com.dpkydv.nggram.appearance.NggramFrost.on(getContext()) || !nggramPlaceGlass(nggramGlassRect)) {
      return 0f;
    }
    final MediaBottomBaseController<?> page = nggramSheetPage();
    final float share = page.nggramGlassShare();
    nggramPrepareGlass();
    final float radius = page.nggramSheetRadius();
    nggramGlassPath.rewind();
    nggramGlassPath.addRoundRect(nggramGlassRect.left, nggramGlassRect.top, nggramGlassRect.right, nggramGlassRect.bottom + radius, radius, radius, android.graphics.Path.Direction.CW);
    nggramGlass.setSolid(1f - share);
    final int color = nggramIsPageSwitch() ? ColorUtils.fromToArgb(from.nggramSheetColor(), page.nggramSheetColor(), nggramSwitchProgress) : page.nggramSheetColor();
    if (!nggramGlass.draw(c, nggramGlassPath, nggramGlassRect, color)) {
      return 0f;
    }
    // Solid at its foot: the chat's round record button was a grey smudge beside the sheet's bar
    final float foot = Screen.dp(NGGRAM_GLASS_FOOT), bottom = nggramGlassRect.bottom;
    if (nggramFootPaint == null || nggramFootColor != color || nggramFootBottom != bottom) {
      nggramFootColor = color;
      nggramFootBottom = bottom;
      if (nggramFootPaint == null) {
        nggramFootPaint = new android.graphics.Paint();
      }
      nggramFootPaint.setShader(new android.graphics.LinearGradient(0f, bottom - foot, 0f, bottom, new int[] {color & 0x00ffffff, color, color}, new float[] {0f, .4f, 1f}, android.graphics.Shader.TileMode.CLAMP));
    }
    c.drawRect(nggramGlassRect.left, Math.max(nggramGlassRect.top + radius, bottom - foot), nggramGlassRect.right, bottom, nggramFootPaint);
    return share;
  }

  private static final float NGGRAM_GLASS_FOOT = 132f;
  private @Nullable android.graphics.Paint nggramFootPaint;
  private int nggramFootColor;
  private float nggramFootBottom;

  @Override
  public void drawBackdrop (android.graphics.Canvas c) {
    if (nggramGlassDrawn) {
      nggramDrawGlass(c); // behind the bar too, between the cards
    }
  }

  @Override
  protected void dispatchDraw (android.graphics.Canvas c) {
    final float nggramShare = nggramDrawGlass(c);
    nggramGlassDrawn = nggramShare > 0f;
    if (currentController != null) {
      currentController.nggramSetGlass(nggramShare);
    }
    if (nggramSwitchTo != null) {
      nggramSwitchTo.nggramSetGlass(nggramShare);
    }
    final MediaBottomBaseController<?> to = nggramSwitchTo;
    if (nggramSwitching && to != null && from != null && toView != null && toView.getParent() == this) {
      // NGgram: the one sheet of a tab switch, under both pages
      final float p = nggramSwitchProgress;
      final int color = ColorUtils.fromToArgb(from.nggramSheetColor(), to.nggramSheetColor(), p);
      final int saveCount = c.save();
      c.translate(toView.getLeft(), toView.getTop() + toView.getTranslationY());
      to.nggramDrawSwitchSheet(c, toView.getWidth(), toView.getHeight(), color);
      c.restoreToCount(saveCount);
    }
    super.dispatchDraw(c);
  }

  public interface MediaViewArgumentsEditor {
    MediaViewController.Args edit (MediaViewController.Args args);
  }

  private MediaViewArgumentsEditor mediaViewControllerArgumentsEditor;

  public void setMediaViewControllerArgumentsEditor (MediaViewArgumentsEditor mediaViewControllerArgumentsEditor) {
    this.mediaViewControllerArgumentsEditor = mediaViewControllerArgumentsEditor;
  }

  public MediaViewController.Args prepareMediaViewArguments (MediaViewController.Args args) {
    if (mediaViewControllerArgumentsEditor != null) {
      return mediaViewControllerArgumentsEditor.edit(args);
    }

    return args;
  }

  @Override
  public void onBottomSectionChanged (int index) {
    if (nggramSwitching) {
      nggramEndSwitch(); // NGgram
    }
    nggramEndSlide(); // NGgram: swiped there
    removeView(fromView);
    from.resetState();
    from.onActivityPause();
    currentController = controllers[index];
    controllers[index].onCompleteShow(false);
    onCurrentColorChanged();
    nggramUpdatePill(); // NGgram: the caption field belongs to the gallery tab
    if (mode == MODE_DEFAULT && target != null) {
      target.setBroadcastAction(controllers[index].getBroadcastingAction());
    }
  }

  @Override
  public void onBottomFactorChanged (float factor) {
    if (nggramSwitching) {
      nggramApplySwitch(factor); // NGgram
      onCurrentColorChanged();
      return;
    }
    if (nggramSwipeDirection != 0) {
      nggramSlide(factor); // NGgram: swiped
    } else {
    fromView.setTranslationY(fromY + Math.round((float) fromHeight * factor));
    toView.setTranslationY(toHeight - Math.round(toHeight * factor));
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      invalidateOutline();
    }
    onCurrentColorChanged();
  }

  // NGgram M3E: the navigation bar is part of the sheet, so a vertical drag on it drags the sheet (up to full height,
  // down to close) like one on the handle band or the list: MediaLayout takes the drag from the bar once it moves past
  // the slop vertically and hands it to the page (MediaContentView#nggramStartMove); sideways the bar keeps it (its
  // fling switches tabs). At full height the top app bar that replaces the handle does the same (the list at its top).
  // While items are selected the bar is the selection bar and keeps every touch (the send button's menu is a press and
  // drag).

  private final com.dpkydv.nggram.appearance.NggramSheetDrag.Tracker nggramBarTracker = new com.dpkydv.nggram.appearance.NggramSheetDrag.Tracker();
  private boolean nggramBarTracking, nggramBarDragging;
  private @Nullable MediaContentView nggramBarDragView;
  private float nggramBarOffsetX, nggramBarOffsetY;

  @Override
  public boolean onInterceptTouchEvent (MotionEvent e) {
    if (nggramInterceptBarDrag(e) || nggramInterceptSwipe(e)) {
      return true;
    }
    return super.onInterceptTouchEvent(e);
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (nggramBarDragging) {
      nggramOnBarDrag(e);
      return true;
    }
    if (nggramSwiping) {
      nggramOnSwipe(e);
      return true;
    }
    if (nggramSwipeNowhere) {
      return true;
    }
    return super.onTouchEvent(e);
  }

  private boolean nggramInterceptBarDrag (MotionEvent e) {
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        nggramBarDragging = false;
        nggramBarDragView = null;
        nggramBarTracking = false;
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !hidden && counterFactor == 0f) {
          final MediaBottomBar bar = bottomBar;
          final boolean onBar = bar != null && bar.getParent() == this && mode == MODE_DEFAULT && bottomBarFactor == 1f &&
            e.getY() >= bar.getTop() + bar.getTranslationY() && e.getX() >= bar.getLeft() && e.getX() < bar.getRight();
          // at full height the sheet's top app bar drags it down too, while the list is at its top (not in search)
          final HeaderView header = headerView;
          final MediaBottomBaseController<?> c = getCurrentController();
          final boolean onHeader = !onBar && header != null && header.getParent() == this && headerFactor == 1f && c != null && !c.inSearchMode() &&
            e.getY() >= header.getTop() + header.getTranslationY() && e.getY() < header.getBottom() + header.getTranslationY() && c.getRecyclerScrollY() == 0;
          nggramBarTracking = onBar || onHeader;
        }
        if (nggramBarTracking) {
          nggramBarTracker.down(e);
        }
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        if (nggramBarDragging) {
          return true;
        }
        if (!nggramBarTracking) {
          return false;
        }
        nggramBarTracker.add(e);
        final float dx = nggramBarTracker.dx(e), dy = nggramBarTracker.dy(e);
        final int slop = nggramBarTracker.slop(getContext());
        if (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx)) {
          nggramBarTracking = false;
          final MediaBottomBaseController<?> c = getCurrentController();
          final MediaContentView view = c != null ? c.contentView : null;
          if (view != null && nggramFindOffset(view) && view.nggramStartMove(e.getY() + nggramBarOffsetY)) {
            nggramBarDragView = view;
            nggramBarDragging = true;
            return true;
          }
        } else if (Math.abs(dx) > slop) {
          nggramBarTracking = false; // a sideways gesture: the bar's own (a fling switches tabs)
        }
        return false;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        nggramBarTracking = false;
        if (!nggramBarDragging) {
          nggramBarTracker.end();
        }
        return false;
      }
    }
    return false;
  }

  /** Sets the offset from this view's coordinates to {@code view}'s (a page's content view under it); false when it is not. */
  private boolean nggramFindOffset (View view) {
    float x = 0f, y = 0f;
    View v = view;
    while (v != this) {
      x -= v.getLeft() + v.getTranslationX();
      y -= v.getTop() + v.getTranslationY();
      if (!(v.getParent() instanceof View)) {
        return false;
      }
      final View parentView = (View) v.getParent();
      x += parentView.getScrollX();
      y += parentView.getScrollY();
      v = parentView;
    }
    nggramBarOffsetX = x;
    nggramBarOffsetY = y;
    return true;
  }

  private void nggramOnBarDrag (MotionEvent e) {
    final MediaContentView view = nggramBarDragView;
    nggramBarTracker.add(e);
    final int action = e.getActionMasked();
    if (action == MotionEvent.ACTION_MOVE) {
      if (view != null) {
        e.offsetLocation(nggramBarOffsetX, nggramBarOffsetY);
        view.nggramMove(e);
        e.offsetLocation(-nggramBarOffsetX, -nggramBarOffsetY);
      }
    } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
      final float velocity = nggramBarTracker.velocityY();
      nggramBarDragging = false;
      nggramBarDragView = null;
      nggramBarTracker.end();
      if (view != null) {
        view.nggramEndMove(velocity, action == MotionEvent.ACTION_UP);
      }
    }
  }

  @Override
  public void onBottomTopRequested (int currentIndex) {
    if (controllers[currentIndex] != null) {
      controllers[currentIndex].expandFully();
    }
  }

  private void onCurrentColorChanged () {
    if (Config.USE_CUSTOM_NAVIGATION_COLOR && bottomBar != null) {
      UI.getContext(getContext()).setCustomNavigationColor(bottomBar::getCurrentColor, isDestroyed ? 0f : bottomBarFactor * (1f - counterFactor), hidden || (popupLayout != null && popupLayout.isWindowHidden()) || isCounterVisible);
    }
  }

  // Animation

  private boolean bottomBarAnimating;
  private float bottomBarFactor = 1f;

  public void setBottomBarFactor (float factor) {
    if (bottomBarFactor != factor) {
      this.bottomBarFactor = factor;
      updateBarPosition();
    }
  }

  private int getBottomBarHeight () {
    return customBottomBar != null ? customBottomBar.getMeasuredHeight() : MediaBottomBar.getBarHeight() + extraBottomInsetWithoutIme;
  }

  public int getCurrentBottomBarHeight () {
    return (int) ((float) getBottomBarHeight() * Math.max(bottomBarFactor, counterFactor));
  }

  private void updateBarPosition () {
    int height = getBottomBarHeight();
    float factor = Math.max(bottomBarFactor, counterFactor);
    float y = height - (int) ((float) height * factor);
    if (!inSpecificMode() || mode == MODE_AVATAR_PICKER || mode == MODE_CUSTOM_ADAPTER) {
      if (bottomBar != null) {
        if (currentController != null) {
          currentController.onUpdateBottomBarFactor(bottomBarFactor, counterFactor, y);
        }
        bottomBar.setTranslationY(y);
        onCurrentColorChanged();
      }
      if (currentController != null && mode == MODE_AVATAR_PICKER) {
        currentController.onUpdateBottomBarFactor(bottomBarFactor, counterFactor, y);
      }
      if (customBottomBar != null) {
        customBottomBar.setTranslationY(y);
        onCurrentColorChanged();
      }
      if (shadowView != null) {
        shadowView.setTranslationY(y);
      }
    }
    nggramLayoutPill(); // NGgram: the caption row follows the bar
  }

  private ValueAnimator bottomBarAnimator;
  private boolean isCounterVisible;

  public void animateBottomFactor (float toFactor) {
    if (bottomBarAnimating) {
      bottomBarAnimating = false;
      if (bottomBarAnimator != null) {
        bottomBarAnimator.cancel();
        bottomBarAnimator = null;
      }
    }
    if (bottomBarFactor == toFactor) {
      getCurrentController().onBottomBarAnimationComplete();
      return;
    }
    bottomBarAnimating = true;
    final float fromFactor = bottomBarFactor;
    final float factorDiff = toFactor - fromFactor;
    bottomBarAnimator = AnimatorUtils.simpleValueAnimator();
    bottomBarAnimator.addUpdateListener(animation -> {
      if (bottomBarAnimating) {
        float factor = AnimatorUtils.getFraction(animation);
        setBottomBarFactor(fromFactor + factorDiff * factor);
        getCurrentController().onBottomBarAnimationFraction(factor);
      }
    });
    bottomBarAnimator.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        bottomBarAnimating = false;
        getCurrentController().onBottomBarAnimationComplete();
      }
    });
    bottomBarAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    bottomBarAnimator.setDuration(REVEAL_DURATION);
    bottomBarAnimator.start();
  }

  public void showBottomBar () {
    animateBottomFactor(1f);
  }

  public void hideBottomBar () {
    animateBottomFactor(0f);
  }

  private boolean hideCollapsed;

  public void hideBottomBarAndDismiss () {
    hideCollapsed = true;
    hide(false);
  }

  // NGgram M3E: the scrim follows the sheet dragged below its start height (MediaBottomBaseController#setCurrentHeight),
  // and a sheet released downwards leaves with the finger's velocity (createCustomHideAnimator)

  private float nggramDismissVelocity;

  /** NGgram M3E: how much of the popup's scrim shows while the sheet is dragged down (1 at its start height). */
  public void nggramSetSheetScrim (float scale) {
    if (popupLayout != null && !hidden) {
      popupLayout.nggramSetScrimScale(scale);
    }
  }

  /** NGgram M3E: the finger's velocity (px/s, positive downwards) the next hide starts with. */
  public void nggramSetDismissVelocity (float velocity) {
    this.nggramDismissVelocity = velocity;
  }

  /** NGgram M3E: puts the hide on the standard spatial fast spring starting at the release velocity (clamped to 0..1). */
  private void nggramApplyDismissVelocity (ValueAnimator animator) {
    final float velocity = nggramDismissVelocity;
    nggramDismissVelocity = 0f;
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() || velocity <= 0f || com.dpkydv.nggram.appearance.NggramMotion.reduce() || currentController == null) {
      return;
    }
    final float distance = Math.max(1, currentController.getCurrentHeight());
    final float v0 = com.dpkydv.nggram.appearance.NggramMotion.progressVelocity(velocity, distance, 1f);
    com.dpkydv.nggram.appearance.NggramMotion.applySpring(animator, com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, v0,
      com.dpkydv.nggram.appearance.NggramMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST));
    final android.animation.TimeInterpolator spring = animator.getInterpolator();
    animator.setInterpolator(f -> com.dpkydv.nggram.appearance.NggramMotion.clamp01(spring.getInterpolation(f)));
  }

  private int currentStartHeight;

  private void prepareRevealAnimation () {
    currentStartHeight = currentController.getStartHeight();
    currentController.getValue().setTranslationY(currentStartHeight);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      invalidateOutline();
    }
    setBottomBarFactor(0f);
    if (currentController.opensExpanded()) {
      prepareHeader();
      setHeaderFactor(0f);
    }
  }

  private boolean isRevealed;

  public boolean isRevealed () {
    return isRevealed;
  }

  private void setRevealFactor (float factor) {
    nggramRevealed = factor; // NGgram
    if (popupLayout != null) {
      popupLayout.setRevealFactor(factor);
    }
    setBottomBarFactor(factor);
    if (currentController.opensExpanded()) {
      setHeaderFactor(factor);
    }
    currentController.getValue().setTranslationY(currentStartHeight - (int) ((float) currentStartHeight * factor));
  }

  public void onContentHeightChanged () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      invalidateOutline();
    }
  }

  // Popup animation

  @Override
  public boolean shouldOverrideHideAnimation () {
    return true;
  }

  @Override
  public Animator createCustomHideAnimator () {
    Animator.AnimatorListener endListener = new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        getCurrentController().onBottomBarAnimationComplete();
        if (pendingPopup != null) {
          pendingPopup.onCustomHideAnimationComplete();
        }
      }
    };
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && hideCircular) {
      int cx = getMeasuredWidth() - (int) ((float) sendButton.getMeasuredWidth() * .5f);
      int cy = getMeasuredHeight() - (int) ((float) sendButton.getMeasuredHeight() * .5f);
      if (headerFactor != 0f) {
        setContentVisible(true);
      }
      float startRadius = (float) Math.hypot(getMeasuredWidth(), getMeasuredHeight());
      Animator animator = android.view.ViewAnimationUtils.createCircularReveal(this, cx, cy, startRadius, 0f);
      /*animator.setInterpolator(new Interpolator() {
        @Override
        public float getInterpolation (float input) {
          float interpolation = Anim.DECELERATE_INTERPOLATOR.getInterpolation(input);
          if (pendingPopup != null) {
            pendingPopup.setRevealFactor(Utils.floatRange(1f - interpolation));
          }
          return interpolation;
        }
      });*/
      animator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
      animator.setDuration(REVEAL_HIDE_DURATION);
      animator.addListener(endListener);
      if (pendingPopup != null) {
        pendingPopup.animateRevealFactor(0f);
      }
      return animator;
    }

    ValueAnimator animator = AnimatorUtils.simpleValueAnimator();
    animator.setDuration(com.dpkydv.nggram.appearance.NggramMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, REVEAL_DURATION));
    final float fromFactor = bottomBarFactor;
    final float factorDiff = -bottomBarFactor;

    final float fromCounterFactor = counterFactor;
    final float counterFactorDiff = -counterFactor;

    final float fromHeadFactor = headerFactor;
    final float headFactorDiff = -headerFactor;
    // NGgram: halfway in, the sheet is that much lower and its scrim that much lighter: both go from there (with the
    // height, below, the part of the sheet in sight shrinks evenly to nothing)
    final float nggramFromRevealed = nggramRevealed;
    final View nggramSheet = currentController.getValue();
    final float nggramFromY = nggramSheet.getTranslationY();
    animator.addUpdateListener(animation -> {
      float factor = AnimatorUtils.getFraction(animation);
      if (nggramFromY != 0f) {
        nggramSheet.setTranslationY(nggramFromY * (1f - factor));
      }
      bottomBarFactor = fromFactor + factorDiff * factor;
      if (fromCounterFactor != 0f) {
        __setCounterFactor(fromCounterFactor + counterFactorDiff * factor);
      }
      updateBarPosition();
      setHeaderFactor(fromHeadFactor + headFactorDiff * factor);
      getCurrentController().onBottomBarAnimationFraction(factor);
      pendingPopup.setRevealFactor(nggramFromRevealed * (1f - factor));
    });
    animator.addListener(endListener);
    animator.setInterpolator(com.dpkydv.nggram.appearance.NggramMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR));
    nggramApplyDismissVelocity(animator); // NGgram M3E: a sheet flung or dragged away keeps its speed
    getCurrentController().onBottomBarAnimationStart(true);
    return animator;
  }

  private boolean ignoreHeaderStyles;

  @Override
  public void modifyBaseHideAnimator (final ValueAnimator animator) {
    if (hideCollapsed || headerFactor != 0f) {
      animator.setInterpolator(com.dpkydv.nggram.appearance.NggramMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR));
      animator.setDuration(com.dpkydv.nggram.appearance.NggramMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, REVEAL_DURATION));
    } else {
      animator.setInterpolator(com.dpkydv.nggram.appearance.NggramMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR));
      animator.setDuration(com.dpkydv.nggram.appearance.NggramMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST, REVEAL_HIDE_DURATION));
      if (headerFactor != 0f && hideCircular) {
        ignoreHeaderStyles = true;
        animator.addUpdateListener(animation -> setHeaderFactor(AnimatorUtils.getFraction(animation)));
      }
    }
  }

  @Override
  public boolean shouldOverrideShowAnimation () {
    return true;
  }

  @Override
  public Animator createCustomShowAnimator () {
    ValueAnimator animator = AnimatorUtils.simpleValueAnimator();
    animator.setDuration(com.dpkydv.nggram.appearance.NggramMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, REVEAL_DURATION));
    animator.setInterpolator(com.dpkydv.nggram.appearance.NggramMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, AnimatorUtils.DECELERATE_INTERPOLATOR));
    animator.addUpdateListener(animation -> setRevealFactor(AnimatorUtils.getFraction(animation)));
    animator.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        if (openingPopup != null) {
          openingPopup.onCustomShowComplete();
        }
        isRevealed = true;
        final MediaBottomBaseController<?> controller = getCurrentController();
        if (controller.opensExpanded()) {
          setContentVisible(controller.getCurrentHeight() < controller.getMaxHeight());
        }
        controller.onCompleteShow(true);
        /*if (Views.HARDWARE_LAYER_ENABLED) {
          NavigationController c = UI.getNavigation();
          if (c != null) {
            Views.setLayerType(c.getWrap(), origLayerType1);
          }
          Views.setLayerType(this, origLayerType2);
        }*/
      }
    });
    prepareRevealAnimation();
    return animator;
  }

  @Override
  public void modifyBaseShowAnimator (ValueAnimator animator) {
    animator.setDuration(com.dpkydv.nggram.appearance.NggramMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, REVEAL_DURATION));
    animator.setInterpolator(com.dpkydv.nggram.appearance.NggramMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, AnimatorUtils.DECELERATE_INTERPOLATOR));
  }

  private ViewController.CameraOpenOptions cameraOpenOptions;

  public void hidePopupAndOpenCamera (ViewController.CameraOpenOptions params) {
    this.cameraOpenOptions = params;
    forceHide();
  }

  // Popup

  @Override
  public void onPopupDismiss (PopupLayout popup) {
    com.dpkydv.nggram.chats.NggramPhotoHd.sheetHd = null; // NGgram: the sheet's HD switch lasts while it's open
    if (nggramPickListener != null && !nggramPicked) {
      nggramPickListener.onCancel(); // NGgram Check In: closed without a place
    }
    nggramPickListener = null;
    if (cameraOpenOptions != null) {
      if (parent != null && (parent instanceof MessagesController || mode == MODE_AVATAR_PICKER) && !parent.isDestroyed()) {
        parent.openInAppCamera(cameraOpenOptions);
      }
    }
    performDestroy();
  }

  private boolean isDestroyed;

  @Override
  public void performDestroy () {
    setContentVisible(true);
    isDestroyed = true;
    nggramCloseEmoji(false); // NGgram: the caption field's emoji panel and input
    if (nggramEmojiLayout != null) {
      nggramEmojiLayout.destroy();
    }
    if (nggramPillInput != null) {
      nggramPillInput.performDestroy();
    }
    nggramBarTracker.recycle(); // NGgram M3E
    nggramBarDragging = nggramBarTracking = false;
    onCurrentColorChanged();
    for (ViewController<?> controller : controllers) {
      if (controller != null) {
        removeView(controller.getValue());
        if (!controller.isDestroyed())
          controller.destroy();
      }
    }
    if (showKeyboardOnHide && target != null) {
      target.showKeyboard();
    }
    if (sendButton != null) {
      sendButton.destroySlowModeCounterController();
    }
    if (nggramPillSend != null) {
      nggramPillSend.destroySlowModeCounterController(); // NGgram: the caption row's send button has one too
    }
    ThemeManager.instance().removeThemeListener(this);
    Lang.removeLanguageListener(this);
    if (target != null) {
      target.setBroadcastAction(TdApi.ChatActionCancel.CONSTRUCTOR);
    }
  }

  // Callbacks

  private boolean showKeyboardOnHide;

  public void chooseInlineBot (TGUser user) {
    if (user.getUser() != null && target != null) {
      target.onUsernamePick(Td.primaryUsername(user.getUser()));
    }
    showKeyboardOnHide = true;
    hide(false);
  }

  public void chooseInlineBot (String username) {
    if (target != null) {
      target.onUsernamePick(username);
    }
    showKeyboardOnHide = true;
    hide(false);
  }

  public void pickDateOrProceed (TdlibUi.SimpleSendCallback sendCallback) {
    if (target != null && target.areScheduledOnly()) {
      tdlib().ui().showScheduleOptions(target, getTargetChatId(), false, sendCallback, null, null);
    } else {
      if (showSlowModeRestriction(sendButton)) {
        return;
      }
      sendCallback.onSendRequested(Td.newSendOptions(), false);
    }
  }

  public void sendContact (TGUser user) {
    pickDateOrProceed((sendOptions, disableMarkdown) -> {
      if (target != null) {
        target.sendContact(user.getUser(), true, sendOptions);
      }
      hide(false);
    });
  }

  public void sendContacts (LongSparseArray<TGUser> users, TdApi.MessageSendOptions options) {
    if (users == null || users.size() == 0)
      return;
    if (target != null) {
      int size = users.size();
      if (size > 0) {
        for (int i = 0; i < size; i++) {
          TGUser user = users.valueAt(i);
          target.sendContact(user.getUser(), i == 0, options);
        }
      }
    }
    hide(true);
  }

  public void sendFilesMixed (View view, List<String> files, ArrayList<MediaBottomFilesController.MusicEntry> musicFiles, TdApi.MessageSendOptions options, boolean isMultiSend) {
    if ((files == null || files.isEmpty()) && (musicFiles == null || musicFiles.isEmpty()))
      return;
    if (files != null && !files.isEmpty()) {
      if (target != null && target.showRestriction(view, RightId.SEND_DOCS)) {
        return;
      }
    }
    if (musicFiles != null && !musicFiles.isEmpty()) {
      if (target != null && target.showRestriction(view, RightId.SEND_AUDIO)) {
        return;
      }
    }
    boolean needGroupMedia;
    if (isMultiSend) {
      needGroupMedia = this.needGroupMedia;
      Settings.instance().setNeedGroupMedia(needGroupMedia);
    } else {
      needGroupMedia = !Settings.instance().rememberAlbumSetting() || Settings.instance().needGroupMedia();
    }
    if (target != null) {
      if (files != null) {
        target.sendFiles(view, files, needGroupMedia, true, options);
      }
      if (musicFiles != null) {
        target.sendMusic(view, musicFiles, needGroupMedia, true, options);
      }
    }
    hide(isMultiSend);
  }

  public void sendFile (View v, String file) {
    if (target != null && target.showRestriction(v, RightId.SEND_DOCS)) {
      return;
    }
    pickDateOrProceed((sendOptions, disableMarkdown) -> {
      if (target != null) {
        if (target.showRestriction(v, RightId.SEND_DOCS)) {
          return;
        }
        target.sendFiles(v, Collections.singletonList(file), needGroupMedia, true, sendOptions);
      }
      hide(false);
    });
  }

  public void sendMusic (View view, MediaBottomFilesController.MusicEntry musicFile) {
    if (target != null && target.showRestriction(view, RightId.SEND_AUDIO)) {
      return;
    }
    pickDateOrProceed((sendOptions, disableMarkdown) -> {
      if (target != null) {
        target.sendMusic(view, Collections.singletonList(musicFile), needGroupMedia, true, sendOptions);
      }
      hide(false);
    });
  }

  public void sendImage (ImageFile image, boolean isRemote) {
    pickDateOrProceed((sendOptions, disableMarkdown) -> {
      if (isRemote) {
        long queryId;
        String id;
        if (image instanceof MediaImageFile) {
          queryId = ((MediaImageFile) image).getQueryId();
          id = ((MediaImageFile) image).getResultId();
        } else {
          throw new IllegalArgumentException("image.getType() == " + image.getType());
        }
        if (target != null) {
          target.sendInlineQueryResult(queryId, id, true, false, sendOptions);
        }
      } else {
      /*if (target != null) {
        target.onSendPaths(new String[]{image.getFilePath()}, false);
      }*/
      }
      hide(false);
    });
  }

  public boolean sendPhotosOrVideos (View view, ArrayList<ImageFile> images, boolean areRemote, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean disableAnimation) {
    if (mode == MODE_AVATAR_PICKER) {
      parent.context().forceCloseCamera();
    }

    if (images == null || images.isEmpty()) {
      return false;
    }
    // ArrayList<String> results = new ArrayList<>(images.size());
    if (areRemote) {
      if (target != null) {
        CharSequence text = target.tdlib().getInlineRestrictionText(target.getChat());
        if (target.showRestriction(view, text)) {
          return false;
        }
      }
      boolean first = true;
      for (ImageFile rawFile : images) {
        String resultId;
        long queryId;
        if (rawFile instanceof MediaImageFile) {
          MediaImageFile imageFile = (MediaImageFile) rawFile;
          queryId = imageFile.getQueryId();
          resultId = imageFile.getResultId();
        } else {
          continue;
        }
        if (target != null) {
          target.sendInlineQueryResult(queryId, resultId, first, false, options);
        }
        first = false;
      }
    } else {
      ArrayList<ImageGalleryFile> galleryFiles = new ArrayList<>(images.size());

      boolean first = true;

      if (target != null) {
        boolean havePhotos = false;
        boolean haveVideos = false;
        for (ImageFile rawFile : images) {
          if (!(rawFile instanceof ImageGalleryFile)) {
            throw new IllegalArgumentException("rawFile instanceof " + rawFile.getClass().getName());
          }
          ImageGalleryFile galleryFile = (ImageGalleryFile) rawFile;
          if (galleryFile.isVideo()) {
            haveVideos = true;
          } else {
            havePhotos = true;
          }
          if (havePhotos && haveVideos) {
            break;
          }
        }
        if (target.showPhotoVideoRestriction(view, havePhotos, haveVideos)) {
          return false;
        }
      }
      for (ImageFile rawFile : images) {
        ImageGalleryFile galleryFile = (ImageGalleryFile) rawFile;
        if (galleryFile.getFilePath() != null) {
          galleryFiles.add(galleryFile);
        }
        if (callback != null && callback instanceof MediaGalleryCallback) {
          if (galleryFile.isVideo()) {
            ((MediaGalleryCallback) callback).onSendVideo(galleryFile, first);
          } else {
            ((MediaGalleryCallback) callback).onSendPhoto(galleryFile, first);
          }
        }
        first = false;
      }

      if (target != null) {
        ImageGalleryFile[] result = new ImageGalleryFile[galleryFiles.size()];
        galleryFiles.toArray(result);
        Settings.instance().setNeedGroupMedia(needGroupMedia);
        boolean showCaptionAboveMedia = false;
        boolean hasSpoiler = allowSpoiler && needSpoiler;
        // NGgram: the message box's text goes with them when it is their caption (not when it was taken out of the field)
        target.nggramMoveCaption(nggramBoxText != null && result.length > 0 && result[0].hasCaption() ? nggramBoxText : null);
        target.sendPhotosAndVideosCompressed(result, needGroupMedia, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
      }
    }

    if (disableAnimation) {
      forceHide();
    } else {
      hide(true);
    }
    return true;
  }

  public void sendVenue (MediaLocationData place) {
    if (nggramPickListener != null) {
      // NGgram Check In: the destination, not a message
      nggramPicked = true;
      TdApi.Venue venue = place.convertToInputMessage().venue;
      nggramPickListener.onPick(venue.location, venue.title);
      hide(false);
      return;
    }
    pickDateOrProceed((sendOptions, disableMarkdown) -> {
      if (target != null) {
        target.send(place.convertToInputMessage(), true, sendOptions, null);
      }
      // TODO reveal hide animation
      hide(false);
    });
  }

  public void sendLocation (double latitude, double longitude, double accuracy, int heading, int livePeriod) {
    if (nggramPickListener != null) {
      // NGgram Check In: the destination, not a message
      nggramPicked = true;
      nggramPickListener.onPick(new TdApi.Location(latitude, longitude, accuracy), null);
      hide(false);
      return;
    }
    pickDateOrProceed((sendOptions, disableMarkdown) -> {
      if (target != null) {
        TdApi.Location location = new TdApi.Location(latitude, longitude, accuracy);
        if (inSpecificMode()) {
          target.sendPickedLocation(location, sendOptions);
        } else if (livePeriod != 0) {
          target.send(new TdApi.InputMessageLiveLocation(new TdApi.LiveLocation(location, livePeriod, heading, 0)), true, sendOptions, null);
        } else {
          target.send(new TdApi.InputMessageLocation(location), true, sendOptions, null);
        }
      }
      hide(false);
      // TODO reveal hide animation
    });
  }

  public void openCamera () {
    hide(false);
    UI.openCameraDelayed(UI.getContext(getContext()));
  }

  public void openGallery (boolean sendAsFile) {
    hide(false);
    UI.openGalleryDelayed(UI.getContext(getContext()), sendAsFile);
  }

  private TooltipOverlayView.TooltipInfo tooltipInfo;

  @Override
  public void onClick (View v) {
    int viewId = v.getId();
    if (viewId == R.id.btn_send) {
      if (nggramCaptionNeedsPremium(v)) {
        return;
      }
      if (nggramAddsToMessage() && getCurrentController() instanceof MediaBottomGalleryController) {
        nggramAddToMessage(v); // NGgram
        return;
      }
      pickDateOrProceed((sendOptions, disableMarkdown) ->
        getCurrentController().onMultiSendPress(v, sendOptions, false)
      );
    } else if (viewId == R.id.btn_spoiler) {
      if (allowSpoiler) {
        setNeedSpoiler(!needSpoiler);
        if (needSpoiler) {
          tooltipInfo = UI.getContext(getContext()).tooltipManager().builder(v)
            .icon(R.drawable.baseline_whatshot_24)
            .offset(rect -> rect.offset(0, Screen.dp(12f))).show(tdlib(), R.string.MediaSpoilerHint).hideDelayed();
        } else {
          if (tooltipInfo != null) {
            tooltipInfo.hideNow();
            tooltipInfo = null;
          }
        }
      }
    } else if (viewId == R.id.btn_mosaic) {
      setNeedGroupMedia(!needGroupMedia, true);
    } else if (viewId == R.id.btn_nggramSendHdToggle) {
      final ArrayList<ImageFile> selected = nggramSelectedFiles();
      final boolean hd = !com.dpkydv.nggram.chats.NggramPhotoHd.allHd(selected);
      com.dpkydv.nggram.chats.NggramPhotoHd.setSheetHd(hd, selected);
      nggramHdView.setContentDescription(Lang.getString(hd ? R.string.NggramHdAllOn : R.string.NggramHdAllOff));
      UI.hapticVibrate(nggramHdView, false);
      nggramUpdateHdView();
      nggramInvalidateTiles();
    } else if (viewId == R.id.btn_close) {
      if (!getCurrentController().showExitWarning(true, true)) {
        cancelMultiSelection();
      }
    }
  }

  public void cancelMultiSelection () {
    animateCounterFactor(0f);
    getCurrentController().onCancelMultiSelection();
  }

  // Counter

  private CounterHeaderView counterView;
  private SendButton sendButton;
  private HapticMenuHelper sendMenu;
  private BackHeaderButton closeButton;
  private TextView counterHintView;
  private ImageView groupMediaView, hotMediaView;
  private ImageView nggramHdView; // NGgram: the HD switch for the whole selection (NggramPhotoHd.sheetHd)

  // NGgram: Telegram X types a caption only in the media viewer (tap a selected photo). The attach sheet gets a caption
  // field too (nggramPill): the text goes on the first selected item, which Telegram shows under the album.

  private @Nullable ImageGalleryFile nggramCaptionTarget () {
    MediaBottomBaseController<?> c = getCurrentController();
    if (c instanceof MediaBottomGalleryController) {
      ArrayList<ImageFile> files = ((MediaBottomGalleryController) c).getSelectedMediaItems(false);
      if (files != null && !files.isEmpty() && files.get(0) instanceof ImageGalleryFile) {
        return (ImageGalleryFile) files.get(0);
      }
    }
    return null;
  }

  private boolean nggramAllowCaption () {
    return target != null && getCurrentController() instanceof MediaBottomGalleryController;
  }

  /**
   * NGgram: with the caption field up (the gallery tab), the selection count and its hint ("as one message") end before
   * the album and spoiler toggles, so a long hint ellipsizes instead of running under them; elsewhere Telegram X's
   * margin stays.
   */
  private void nggramUpdateCounterMargins () {
    int rightMargin = Screen.dp(56f);
    if (nggramPill != null && nggramAllowCaption()) {
      // NGgram: with the caption field the send button sits in its row; the album and spoiler toggles take its slot
      rightMargin = Screen.dp(55f) + (allowSpoiler ? Screen.dp(48f) : 0) + Screen.dp(48f) + Screen.dp(8f); // NGgram: and the HD switch
    }
    if (counterView != null) {
      Views.setRightMargin(counterView, rightMargin);
    }
    if (counterHintView != null) {
      Views.setRightMargin(counterHintView, rightMargin);
    }
  }

  // NGgram: the inline caption field, in both designs. While photos are selected on the gallery tab, a field rises above
  // the bar with a send button at its end (Expressive design: a pill, bodyLarge on surfaceContainerHighest, full corners,
  // on the spatial default spring; Telegram X: the chat composer's flat bar under its top shadow, on the standard
  // spring); the bar's own send button steps aside and the album and spoiler toggles take its slot. It edits the first
  // selected item's caption (Telegram shows it under the album) as formatted text, follows the first item when the
  // selection changes, and lifts above the keyboard and the emoji panel. It replaced the caption button with its dialog,
  // which had no way to add emoji.

  private @Nullable com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill nggramPill;
  private @Nullable org.thunderdog.challegram.component.chat.InputView nggramPillInput;
  private @Nullable SendButton nggramPillSend;
  private @Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramPillSpring;
  private float nggramPillFactor;
  private @Nullable ImageGalleryFile nggramPillTarget;
  private boolean nggramIgnoreCaption;

  /** NGgram: the height the caption field takes above the bar now (0 while it is hidden), for the lists' bottom padding. */
  public int nggramCaptionPillHeight () {
    if (nggramPill == null || nggramPillFactor <= 0f) {
      return 0;
    }
    final int height = (nggramPill.getHeight() > 0 ? nggramPill.getHeight() : nggramPill.getMinRowHeight()) - nggramPill.getShadowRoom();
    return Math.round(height * me.vkryl.core.MathUtils.clamp(nggramPillFactor));
  }

  private void nggramCreatePill () {
    if (nggramPill != null || bottomBar == null || mode != MODE_DEFAULT) {
      return;
    }
    final boolean expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();

    // Telegram X's own input, as the media viewer's caption: custom emoji, and formatting from the selection menu
    final org.thunderdog.challegram.component.chat.InputView input = new org.thunderdog.challegram.component.chat.InputView(getContext(), tdlib(), parent);
    input.setIgnoreCustomStuff(true); // Back hides the keyboard first, then reaches the sheet (onBackPressed)
    final TdApi.Chat chat = getTargetChat();
    if (chat != null) {
      input.setNoPersonalizedLearning(Settings.instance().needsIncognitoMode(chat));
    }
    input.setMaxCodePointCount(tdlib().maxCaptionLength());
    input.getInlineSearchContext().setIsCaption(true);
    if (expressive) {
      com.dpkydv.nggram.appearance.NggramM3Composer.tintInput(input, com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY));
    }
    input.addTextChangedListener(new android.text.TextWatcher() {
      @Override
      public void beforeTextChanged (CharSequence s, int start, int count, int after) { }

      @Override
      public void onTextChanged (CharSequence s, int start, int before, int count) { }

      @Override
      public void afterTextChanged (android.text.Editable s) {
        nggramOnCaptionEdited();
      }
    });
    input.setSpanChangeListener(v -> nggramOnCaptionEdited()); // formatting changes no text
    nggramPillInput = input;

    nggramPill = new com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill(getContext(), input);
    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
    params.bottomMargin = getBottomBarHeight() - nggramPill.getShadowRoom();
    nggramPill.setLayoutParams(params);
    nggramPill.setAlpha(0f);
    nggramPill.setVisibility(View.INVISIBLE);
    nggramPill.setEmojiButtonListener(v -> nggramToggleEmoji());

    final boolean addsToMessage = nggramAddsToMessage(); // the message has pictures: this button adds these to them
    nggramPillSend = new SendButton(getContext(), com.dpkydv.nggram.appearance.NggramIconPack.map(addsToMessage ? R.drawable.baseline_check_24 : R.drawable.deproko_baseline_send_24)) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        return isEnabled() && Views.isValid(this) && super.onTouchEvent(e);
      }
    };
    nggramPillSend.setId(R.id.btn_send);
    if (expressive) {
      nggramPillSend.setNggramFilled(true);
    } else {
      themeListeners.addThemeFilterListener(nggramPillSend, ColorId.chatSendButton); // the composer's send button
    }
    nggramPillSend.getSlowModeCounterController(tdlib()).setCurrentChat(getTargetChatId());
    nggramPillSend.setContentDescription(Lang.getString(R.string.NggramR6B7Send));
    Views.setClickable(nggramPillSend);
    nggramPillSend.setOnClickListener(this);
    nggramAttachSendMenu(nggramPillSend);
    nggramPill.setSendButton(nggramPillSend);
    if (addsToMessage) {
      nggramPillSend.setContentDescription(Lang.getString(R.string.NggramPicturesAdd));
    } else if (nggramCanAddToMessage()) {
      nggramCreateAddButton();
      nggramPill.setTopButton(nggramAddButton);
    }

    themeListeners.addThemeInvalidateListener(nggramPill); // it syncs its colours when drawn
    addView(nggramPill, indexOfChild(bottomBar)); // under the bar: it rises from behind it
    nggramPillSpring = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(expressive ? com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT : com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, 0f, (s, value) -> {
      nggramPillFactor = value;
      nggramLayoutPill();
    });
    nggramPillSpring.setThreshold(.002f);
    nggramPillSpring.setEndListener(() -> {
      // The list's bottom padding counts the field (nggramCaptionPillHeight): measured again once it settles
      if (currentController != null) {
        currentController.updateExtraSpacingDecoration();
      }
      nggramLayoutPill();
    });
  }

  /** The field's text with its entities (custom emoji, formatting), trimmed; empty when nothing is typed. */
  private TdApi.FormattedText nggramTypedCaption () {
    final TdApi.FormattedText text = nggramPillInput != null ? Td.trim(nggramPillInput.getOutputText(false)) : null;
    return text != null ? text : new TdApi.FormattedText("", new TdApi.TextEntity[0]);
  }

  private void nggramOnCaptionEdited () {
    if (nggramIgnoreCaption || nggramPillInput == null) {
      return;
    }
    final ImageGalleryFile file = nggramCaptionTarget();
    if (file != null) {
      file.setCaption(nggramTypedCaption());
    }
    if (nggramEmojiLayout != null) {
      nggramEmojiLayout.onTextChanged(nggramPillInput.getText()); // its backspace button
    }
  }

  /** Shows {@code caption} in the field without taking it as an edit. */
  private void nggramSetPillCaption (@Nullable TdApi.FormattedText caption) {
    if (nggramPillInput == null) {
      return;
    }
    nggramIgnoreCaption = true;
    nggramPillInput.setInput(Td.isEmpty(caption) ? "" : org.thunderdog.challegram.data.TD.toCharSequence(caption), true, false);
    nggramIgnoreCaption = false;
    if (nggramEmojiLayout != null) {
      nggramEmojiLayout.onTextChanged(nggramPillInput.getText());
    }
  }

  /**
   * NGgram: the media viewer opened from this sheet edits the same items' captions. When it gives a cell back (it
   * closed, or moved to another item), the field shows the first item's caption as it is now, so an edit made there is
   * neither hidden from the field nor overwritten by its old text on the next keystroke.
   */
  void nggramSyncPillCaption () {
    if (nggramPillInput == null || nggramPillTarget == null) {
      return;
    }
    final TdApi.FormattedText caption = nggramPillTarget.getCaption(false, false);
    final TdApi.FormattedText current = Td.isEmpty(caption) ? null : Td.trim(caption);
    final TdApi.FormattedText typed = nggramTypedCaption();
    if (Td.isEmpty(current) ? !Td.isEmpty(typed) : !Td.equalsTo(current, typed)) {
      nggramSetPillCaption(caption);
    }
  }

  /** NGgram: as the media viewer, a caption with custom emoji needs Telegram Premium (or Saved Messages) to be sent. */
  private boolean nggramCaptionNeedsPremium (View v) {
    if (nggramPillInput == null || !nggramPillWanted()) {
      return false;
    }
    final long chatId = getTargetChatId();
    if (tdlib().isSelfChat(chatId) || tdlib().hasPremium() || !nggramPillInput.hasOnlyPremiumFeatures()) {
      return false;
    }
    UI.getContext(getContext()).tooltipManager().builder(v).show(tdlib(), org.thunderdog.challegram.tool.Strings.buildMarkdown(parent, Lang.getString(R.string.MessageContainsPremiumFeatures), null)).hideDelayed();
    return true;
  }

  /** The haptic send menu of the bar's send button, for the caption row's one (same items and actions). */
  private void nggramAttachSendMenu (SendButton button) {
    new HapticMenuHelper(list -> {
      if (nggramAddsToMessage()) {
        return null; // it adds to the message, which has a menu of its own to send
      }
      final TdApi.Chat chat = getTargetChat();
      List<HapticMenuHelper.MenuItem> items = tdlib().ui().fillDefaultHapticMenu(getTargetChatId(), false, getCurrentController().canRemoveMarkdown(), true);
      if (items == null)
        items = new ArrayList<>();
      getCurrentController().addCustomItems(button, items);
      if (getCurrentController() instanceof MediaBottomGalleryController && com.dpkydv.nggram.chats.NggramPaidMedia.canSend(tdlib(), getTargetChatId())) {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramPaidMedia, Lang.getString(R.string.NggramPaidMediaItem), R.drawable.baseline_star_24)); // NGgram: paid media
      }
      if (chat != null && chat.messageSenderId != null) {
        items.add(0, MediaLayout.createHapticSenderItem(tdlib(), chat));
      }
      return !items.isEmpty() ? items : null;
    }, (menuItem, parentView, item) -> {
      final int menuItemId = menuItem.getId();
      if (menuItemId == R.id.btn_openSendersMenu) {
        openSetSenderPopup();
      } else if (menuItemId == R.id.btn_sendNoMarkdown) {
        pickDateOrProceed((sendOptions, disableMarkdown) ->
          getCurrentController().onMultiSendPress(button, sendOptions, true)
        );
      } else if (menuItemId == R.id.btn_sendNoSound) {
        pickDateOrProceed((sendOptions, disableMarkdown) ->
          getCurrentController().onMultiSendPress(button, Td.newSendOptions(sendOptions, null, true), false) // NGgram: it went with sound
        );
      } else if (menuItemId == R.id.btn_nggramPaidMedia) {
        if (target != null) {
          final MessagesController owner = target;
          com.dpkydv.nggram.chats.NggramPaidMedia.askPrice(owner, stars -> {
            owner.nggramPaidMediaStars = stars;
            getCurrentController().onMultiSendPress(button, Td.newSendOptions(), false);
          });
        }
      } else if (menuItemId == R.id.btn_sendOnceOnline) {
        getCurrentController().onMultiSendPress(button, Td.newSendOptions(new TdApi.MessageSchedulingStateSendWhenOnline()), false);
      } else if (menuItemId == R.id.btn_sendScheduled) {
        if (target != null) {
          tdlib().ui().pickSchedulingState(target,
            schedule ->
              getCurrentController().onMultiSendPress(button, Td.newSendOptions(schedule), false),
            getTargetChatId(), false, false, null, null
          );
        }
      }
      return true;
    }, themeListeners, null).attachToView(button);
  }

  /** NGgram: the message box's text that the caption field began with; it goes from the box when the pictures go. */
  private @Nullable TdApi.FormattedText nggramBoxText;

  /** NGgram: a caption that would be lost with the sheet: not the message box's own text, that stays in the box. */
  boolean nggramIsOwnCaption (ImageGalleryFile file) {
    final TdApi.FormattedText caption = file.getCaption(false, false);
    return !Td.isEmpty(caption) && (nggramBoxText == null || !Td.equalsTo(Td.trim(caption), nggramBoxText));
  }

  // NGgram: "Add to message" over the caption field: the pictures go into the message box with the text and the reply
  // (NggramPicturesBar), where the whole message shows before it is sent. When it has pictures already, the field's send
  // button adds these to them.

  private boolean nggramAddsToMessage () {
    return target != null && target.nggramHasPictures();
  }

  private boolean nggramCanAddToMessage () {
    return target != null && mode == MODE_DEFAULT && !inSingleMediaMode() && !target.isEditingMessage() && !target.hasAttachedFiles() && target.canWriteMessages();
  }

  private @Nullable TextView nggramAddButton;

  private void nggramCreateAddButton () {
    final boolean expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    final TextView button = new NoScrollTextView(getContext());
    button.setSingleLine(true);
    button.setGravity(Gravity.CENTER);
    button.setText(Lang.getString(R.string.NggramPicturesAdd));
    if (expressive) {
      // An extended tonal button, 40dp, over the photos
      com.dpkydv.nggram.appearance.NggramExpressive.applyText(button, com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L, false);
      final android.graphics.drawable.Drawable icon = org.thunderdog.challegram.tool.Drawables.get(getResources(), com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_add_24)).mutate();
      icon.setBounds(0, 0, Screen.dp(20f), Screen.dp(20f));
      icon.setColorFilter(org.thunderdog.challegram.tool.Paints.getColorFilter(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER)));
      button.setTextColor(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER));
      button.setCompoundDrawables(Lang.rtl() ? null : icon, null, Lang.rtl() ? icon : null, null);
      button.setCompoundDrawablePadding(Screen.dp(8f));
      button.setPadding(Screen.dp(Lang.rtl() ? 20f : 16f), 0, Screen.dp(Lang.rtl() ? 16f : 20f), 0);
      com.dpkydv.nggram.appearance.NggramExpressive.attachPressMorph(button, com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER), 20f, 12f)
        .setColorRole(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER);
      button.setElevation(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.ELEVATION_2)); // as the field under it
    } else {
      button.setTypeface(Fonts.getRobotoMedium());
      button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      button.setTextColor(Theme.getColor(ColorId.textNeutral));
      themeListeners.addThemeColorListener(button, ColorId.textNeutral);
      org.thunderdog.challegram.support.ViewSupport.setThemedBackground(button, ColorId.filling, null);
      themeListeners.addThemeInvalidateListener(button);
      button.setPadding(Screen.dp(16f), 0, Screen.dp(16f), 0);
    }
    Views.setClickable(button);
    button.setOnClickListener(v -> nggramAddToMessage(v));
    nggramAddButton = button;
  }

  /** The picked photos and videos go into the message box, with what the caption field holds. */
  private void nggramAddToMessage (View v) {
    if (!(getCurrentController() instanceof MediaBottomGalleryController) || !nggramCanAddToMessage() || hidden) {
      return;
    }
    final ArrayList<ImageFile> picked = ((MediaBottomGalleryController) getCurrentController()).getSelectedMediaItems(true);
    final ArrayList<ImageGalleryFile> files = new ArrayList<>();
    boolean photos = false, videos = false;
    if (picked != null) {
      for (ImageFile file : picked) {
        if (file instanceof ImageGalleryFile && ((ImageGalleryFile) file).getFilePath() != null) {
          files.add((ImageGalleryFile) file);
          if (((ImageGalleryFile) file).isVideo()) {
            videos = true;
          } else {
            photos = true;
          }
        }
      }
    }
    if (files.isEmpty() || target.showPhotoVideoRestriction(v, photos, videos)) {
      return;
    }
    final TdApi.FormattedText text = nggramPillWanted() ? nggramTypedCaption() : null;
    if (text != null) {
      files.get(0).setCaption(new TdApi.FormattedText("", new TdApi.TextEntity[0])); // the message box has it
    }
    final Boolean hd = com.dpkydv.nggram.chats.NggramPhotoHd.sheetHd;
    if (hd != null) {
      for (ImageGalleryFile file : files) {
        if (file.nggramHd == null) {
          file.nggramHd = hd; // the sheet's switch goes with the sheet
        }
      }
    }
    Settings.instance().setNeedGroupMedia(needGroupMedia);
    target.nggramAddPictures(files, needGroupMedia, allowSpoiler && needSpoiler, text, nggramBoxText != null);
    hide(false);
  }

  private boolean nggramPillWanted () {
    if (nggramSwitching && !(nggramSwitchTo instanceof MediaBottomGalleryController)) {
      return false; // leaving the gallery: the field goes as the switch starts
    }
    return nggramPill != null && target != null && !inSingleMediaMode() && isCounterVisible && nggramAllowCaption();
  }

  /** Shows or hides the caption field (on its spring) and binds it to the first selected item. */
  private void nggramUpdatePill () {
    if (nggramPill == null || nggramPillSpring == null || nggramPillInput == null) {
      return;
    }
    final boolean wanted = nggramPillWanted();
    if (wanted) {
      ImageGalleryFile file = nggramCaptionTarget();
      if (file != nggramPillTarget) {
        // The first item changed: a caption typed for the old one moves along, unless the new one has its own. The old
        // item's own caption is current whether the field or the media viewer (which edits it too) wrote it last.
        final ImageGalleryFile old = nggramPillTarget;
        final TdApi.FormattedText typed = old != null ? old.getCaption(false, false) : null;
        nggramPillTarget = file;
        if (file != null && old != null && !Td.isEmpty(typed) && !file.hasCaption()) {
          file.setCaption(typed);
          old.setCaption(new TdApi.FormattedText("", new TdApi.TextEntity[0]));
        } else if (file != null && old == null && !file.hasCaption()) {
          // As Telegram: what was written in the message box goes with the pictures, and shows here
          nggramBoxText = target != null ? target.nggramCaptionFromBox() : null;
          if (nggramBoxText != null) {
            file.setCaption(nggramBoxText);
          }
        }
        nggramSetPillCaption(file != null ? file.getCaption(false, false) : null);
      }
      nggramPill.setVisibility(View.VISIBLE);
    } else {
      nggramCloseEmoji(false); // the emoji panel goes with the field
      if (nggramPillInput.hasFocus()) {
        nggramPillInput.clearFocus();
        org.thunderdog.challegram.tool.Keyboard.hide(nggramPillInput);
      }
    }
    if (!wanted && nggramPillFactor <= 0f && !nggramPillSpring.isRunning()) {
      nggramPillTarget = null;
    }
    nggramPillSpring.animateTo(wanted ? 1f : 0f);
    nggramUpdateCounterMargins();
  }

  /**
   * Places the caption row above the bar (following it) and above the keyboard or the emoji panel, and the bar's send
   * button and toggles. With Telegram X's look the bar's shadow gives way to the row's own.
   */
  private void nggramLayoutPill () {
    if (nggramPill == null) {
      return;
    }
    final float f = nggramPillFactor;
    final float p = me.vkryl.core.MathUtils.clamp(f);
    final int barHeight = getBottomBarHeight();
    if (nggramPill.getLayoutParams() instanceof MarginLayoutParams && ((MarginLayoutParams) nggramPill.getLayoutParams()).bottomMargin != barHeight - nggramPill.getShadowRoom()) {
      Views.setBottomMargin(nggramPill, barHeight - nggramPill.getShadowRoom());
    }
    final float barY = bottomBar != null ? bottomBar.getTranslationY() : 0f;
    final int imeShift = Math.max(0, nggramKeyboardHeight() - barHeight);
    final int rowHeight = nggramPill.getHeight() > 0 ? nggramPill.getHeight() : nggramPill.getMinRowHeight();
    nggramPill.setTranslationY(barY - imeShift * p + rowHeight * .6f * (1f - f));
    nggramPill.setAlpha(me.vkryl.core.MathUtils.clamp(f * 1.5f));
    if (f <= 0f && nggramPillSpring != null && !nggramPillSpring.isRunning() && !nggramPillWanted()) {
      nggramPill.setVisibility(View.INVISIBLE);
    }
    if (sendButton != null) {
      sendButton.setAlpha(nggramSendBaseAlpha * (1f - p));
      sendButton.setEnabled(counterView != null && counterView.isEnabled() && p < .5f);
    }
    if (nggramPillSend != null) {
      nggramPillSend.setEnabled(p >= .5f);
    }
    final float shift = Screen.dp(55f) * p;
    if (groupMediaView != null) {
      groupMediaView.setTranslationX(shift);
    }
    if (hotMediaView != null) {
      hotMediaView.setTranslationX(shift);
    }
    if (nggramHdView != null) {
      nggramHdView.setTranslationX(shift + Screen.dp(48f) * (1f - nggramAlbumShown)); // NGgram: in the album toggle's place while it has none
    }
    if (shadowView != null) {
      shadowView.setAlpha(1f - p); // gone with Expressive design
    }
  }

  // NGgram: the caption field's emoji panel, as the media viewer's caption has: emoji only, custom emoji with Telegram
  // Premium or in Saved Messages. It opens where the keyboard was (its last height), over the bar, and the field lifts
  // above it. The emoji button swaps it with the keyboard as the chat composer's does (keyboard icon when it replaced the
  // keyboard, arrow down otherwise); a tap on the field brings the keyboard back over it. Back, the field going away
  // and the sheet closing close it. The gallery page lends it a controller and shows its skin tone picker on this sheet.

  private @Nullable org.thunderdog.challegram.widget.EmojiLayout nggramEmojiLayout;
  private boolean nggramEmojiShown, nggramEmojiFromKeyboard, nggramEmojiPanelVisible;
  // The panel gave way to the keyboard, which has not come yet; the emoji button was tapped in the meantime
  private boolean nggramKeyboardRequested, nggramEmojiAfterKeyboard;
  private int nggramEmojiPanelHeight;
  private @Nullable Runnable nggramEmojiHidePanel;

  /** NGgram: how long the emoji panel holds the field up while the keyboard it gave way to comes (if it never does). */
  private static final long NGGRAM_KEYBOARD_WAIT = 500L;

  private final org.thunderdog.challegram.widget.EmojiLayout.Listener nggramEmojiListener = new org.thunderdog.challegram.widget.EmojiLayout.Listener() {
    @Override
    public void onEnterEmoji (String emoji) {
      if (nggramPillInput != null) {
        nggramPillInput.onEmojiSelected(emoji);
      }
    }

    @Override
    public void onEnterCustomEmoji (org.thunderdog.challegram.component.sticker.TGStickerObj sticker) {
      if (nggramPillInput != null) {
        nggramPillInput.onCustomEmojiSelected(sticker);
      }
    }

    @Override
    public boolean isEmojiInputEmpty () {
      return nggramPillInput == null || nggramPillInput.getText().length() == 0;
    }

    @Override
    public void onDeleteEmoji () {
      if (nggramPillInput != null && nggramPillInput.getText().length() > 0) {
        nggramPillInput.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DEL));
      }
    }

    @Override
    public long getOutputChatId () {
      return getTargetChatId();
    }
  };

  private boolean nggramImeVisible () {
    return extraBottomInset > extraBottomInsetWithoutIme;
  }

  /** How far up from the sheet's bottom the keyboard or the emoji panel reaches now. */
  private int nggramKeyboardHeight () {
    return nggramEmojiPanelVisible ? Math.max(extraBottomInset, Math.round(nggramEmojiPanelHeight * nggramEmojiPanelFactor)) : extraBottomInset;
  }

  private void nggramOnInsetsChanged (boolean imeWasVisible) {
    if (nggramEmojiLayout != null) {
      nggramUpdateEmojiPanelHeight(); // the navigation bar, a rotation
    }
    if (nggramImeVisible() && !imeWasVisible) {
      // The keyboard came (a tap on the field, or the emoji button): it takes the panel's place
      if (nggramEmojiShown) {
        nggramEmojiShown = false;
        if (nggramPill != null) {
          nggramPill.setEmojiState(com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_EMOJI);
        }
      }
      nggramSetEmojiPanelVisible(false);
      nggramKeyboardRequested = false;
      if (nggramEmojiAfterKeyboard) {
        // The emoji button was tapped while this keyboard was on its way: now it swaps with the panel as usual
        nggramEmojiAfterKeyboard = false;
        nggramOpenEmoji();
        if (!nggramEmojiShown && nggramPill != null) {
          nggramPill.setEmojiState(com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_EMOJI);
        }
      }
    }
  }

  private void nggramUpdateEmojiPanelHeight () {
    nggramEmojiPanelHeight = org.thunderdog.challegram.tool.Keyboard.getSize() + extraBottomInsetWithoutIme;
    if (nggramEmojiLayout != null) {
      nggramEmojiLayout.setExtraBottomInset(extraBottomInsetWithoutIme, extraBottomInsetWithoutIme);
      Views.setLayoutHeight(nggramEmojiLayout, nggramEmojiPanelHeight);
    }
  }

  /** The panel, made the first time it opens (on the gallery page, which it needs as its controller). */
  private @Nullable org.thunderdog.challegram.widget.EmojiLayout nggramEmojiPanel () {
    if (nggramEmojiLayout != null) {
      return nggramEmojiLayout;
    }
    final MediaBottomBaseController<?> c = getCurrentController();
    if (isDestroyed || !(c instanceof MediaBottomGalleryController)) {
      return null;
    }
    final org.thunderdog.challegram.widget.EmojiLayout panel = new org.thunderdog.challegram.widget.EmojiLayout(getContext()) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        super.onTouchEvent(e);
        return true; // no touch goes through it to the sheet or the scrim (which closes the sheet)
      }
    };
    panel.initWithMediasEnabled(c, false, nggramEmojiListener, c, false);
    panel.setAllowPremiumFeatures(tdlib().isSelfChat(getTargetChatId()));
    nggramEmojiLayout = panel;
    nggramEmojiPanelHeight = org.thunderdog.challegram.tool.Keyboard.getSize() + extraBottomInsetWithoutIme;
    panel.setExtraBottomInset(extraBottomInsetWithoutIme, extraBottomInsetWithoutIme);
    panel.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, nggramEmojiPanelHeight, Gravity.BOTTOM));
    panel.setVisibility(View.GONE);
    if (nggramPillInput != null) {
      panel.onTextChanged(nggramPillInput.getText());
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      panel.setOutlineProvider(null); // no shadow
      panel.setElevation(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.ELEVATION_3) + 1f); // over the bar, which has one
    }
    addView(panel); // over the bar and the page, where the keyboard would be
    return panel;
  }

  // With no keyboard before or after it, the panel slides up from under the sheet with the field on top of it, and back
  // down there (both jumped by its height in one frame); with one, they take each other's place

  /** How much of the panel is up (0..1). */
  private float nggramEmojiPanelFactor;
  private @Nullable ValueAnimator nggramEmojiPanelAnimator;
  private boolean nggramEmojiPanelLeaving; // that animator takes it down

  private void nggramSetEmojiPanelFactor (float factor) {
    nggramEmojiPanelFactor = factor;
    if (nggramEmojiLayout != null) {
      nggramEmojiLayout.setTranslationY(nggramEmojiPanelHeight * (1f - factor));
    }
    nggramLayoutPill();
  }

  private void nggramStopEmojiPanel () {
    final ValueAnimator animator = nggramEmojiPanelAnimator;
    nggramEmojiPanelAnimator = null;
    if (animator != null) {
      animator.cancel();
    }
  }

  private void nggramSlideEmojiPanel (float from, boolean show) {
    if (nggramEmojiLayout == null || com.dpkydv.nggram.appearance.NggramMotion.reduce()) {
      nggramSetEmojiPanelVisible(show);
      return;
    }
    if (nggramEmojiHidePanel != null) {
      removeCallbacks(nggramEmojiHidePanel);
    }
    nggramStopEmojiPanel();
    nggramSetEmojiPanelFactor(from);
    final int token = show ? com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT : com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_FAST; // out as fast as the sheet
    final ValueAnimator animator = ValueAnimator.ofFloat(from, show ? 1f : 0f);
    animator.setInterpolator(com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(token, AnimatorUtils.DECELERATE_INTERPOLATOR));
    animator.setDuration(com.dpkydv.nggram.appearance.NggramAppMotion.duration(token, REVEAL_DURATION));
    animator.addUpdateListener(a -> {
      if (nggramEmojiPanelAnimator == a) {
        nggramSetEmojiPanelFactor((float) a.getAnimatedValue());
      }
    });
    animator.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        if (nggramEmojiPanelAnimator == animation) {
          nggramEmojiPanelAnimator = null;
          nggramSetEmojiPanelVisible(show);
          nggramLayoutPill();
        }
      }
    });
    nggramEmojiPanelAnimator = animator;
    nggramEmojiPanelLeaving = !show;
    // Once it's laid out (the first time it's made): its first steps aren't lost to that
    me.vkryl.android.ViewUtils.runJustBeforeBeingDrawn(this, () -> {
      if (nggramEmojiPanelAnimator == animator) {
        animator.start();
      }
    });
    invalidate();
  }

  private void nggramHideEmojiPanel () {
    if (nggramEmojiPanelVisible && !isDestroyed && !nggramImeVisible() && getWindowToken() != null) {
      if (nggramEmojiPanelAnimator == null || !nggramEmojiPanelLeaving) { // else it's on its way (the sheet closes too)
        nggramSlideEmojiPanel(nggramEmojiPanelFactor, false);
      }
    } else {
      nggramSetEmojiPanelVisible(false);
    }
  }

  /** The panel in its place, or gone, at once. */
  private void nggramSetEmojiPanelVisible (boolean visible) {
    if (nggramEmojiHidePanel != null) {
      removeCallbacks(nggramEmojiHidePanel);
    }
    nggramStopEmojiPanel();
    nggramEmojiPanelFactor = visible ? 1f : 0f;
    if (nggramEmojiLayout != null) {
      nggramEmojiLayout.setTranslationY(0f);
    }
    if (nggramEmojiPanelVisible != visible) {
      nggramEmojiPanelVisible = visible;
      if (nggramEmojiLayout != null) {
        nggramEmojiLayout.setVisibility(visible ? View.VISIBLE : View.GONE);
      }
    }
  }

  private void nggramToggleEmoji () {
    if (!nggramEmojiShown && nggramKeyboardRequested) {
      // The keyboard asked for by the last tap is not there yet: the panel opens once it is (nggramOnInsetsChanged), as
      // racing it here could leave neither. Another tap takes this back.
      nggramEmojiAfterKeyboard = !nggramEmojiAfterKeyboard;
      if (nggramPill != null) {
        nggramPill.setEmojiState(nggramEmojiAfterKeyboard ? com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_KEYBOARD : com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_EMOJI);
      }
      return;
    }
    if (nggramEmojiShown) {
      nggramCloseEmoji(nggramEmojiFromKeyboard);
    } else {
      nggramOpenEmoji();
    }
  }

  private void nggramOpenEmoji () {
    if (nggramEmojiShown || nggramPill == null || nggramPillInput == null || hidden || !nggramPillWanted()) {
      return;
    }
    final org.thunderdog.challegram.widget.EmojiLayout panel = nggramEmojiPanel();
    if (panel == null) {
      return;
    }
    nggramEmojiShown = true;
    nggramEmojiFromKeyboard = nggramImeVisible();
    nggramUpdateEmojiPanelHeight();
    final float from = nggramEmojiPanelVisible ? nggramEmojiPanelFactor : 0f; // it may still be on its way down
    nggramSetEmojiPanelVisible(true);
    if (!nggramEmojiFromKeyboard) {
      nggramSlideEmojiPanel(from, true);
    }
    if (nggramEmojiFromKeyboard) {
      org.thunderdog.challegram.tool.Keyboard.hide(nggramPillInput); // the field keeps its focus and cursor
    }
    nggramPill.setEmojiState(nggramEmojiFromKeyboard ? com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_KEYBOARD : com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_HIDE);
    nggramLayoutPill();
  }

  /**
   * Closes the emoji panel. With {@code showKeyboard} the keyboard takes its place: the panel holds the field up until
   * the keyboard is there (nggramOnInsetsChanged), so the field does not drop and jump back.
   */
  private void nggramCloseEmoji (boolean showKeyboard) {
    final boolean wasShown = nggramEmojiShown;
    nggramEmojiShown = false;
    if (wasShown && nggramPill != null) {
      nggramPill.setEmojiState(com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_EMOJI);
    }
    if (wasShown && showKeyboard && nggramPillInput != null && !hidden && !nggramImeVisible()) {
      org.thunderdog.challegram.tool.Keyboard.show(nggramPillInput);
      nggramKeyboardRequested = true;
      if (nggramEmojiHidePanel == null) {
        nggramEmojiHidePanel = () -> {
          nggramKeyboardRequested = false;
          if (nggramEmojiAfterKeyboard) {
            // The keyboard never came, and the emoji button was tapped meanwhile: the panel, still up, stays
            nggramEmojiAfterKeyboard = false;
            nggramOpenEmoji();
            if (!nggramEmojiShown && nggramPill != null) {
              nggramPill.setEmojiState(com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_EMOJI);
            }
          }
          if (!nggramEmojiShown) {
            nggramHideEmojiPanel();
            nggramLayoutPill();
          }
        };
      }
      removeCallbacks(nggramEmojiHidePanel);
      postDelayed(nggramEmojiHidePanel, NGGRAM_KEYBOARD_WAIT);
    } else {
      nggramHideEmojiPanel();
      nggramKeyboardRequested = false;
      if (nggramEmojiAfterKeyboard) {
        nggramEmojiAfterKeyboard = false;
        if (nggramPill != null) {
          nggramPill.setEmojiState(com.dpkydv.nggram.appearance.NggramR6B7Places.CaptionPill.EMOJI_STATE_EMOJI);
        }
      }
    }
    nggramLayoutPill();
  }

  /**
   * NGgram: shows the emoji panel's skin tone picker (or its "Apply to all" button) on this sheet, above the pressed
   * emoji, for the gallery page (EmojiToneHelper.Delegate). The anchor's place is summed up its parents. Returns where
   * the view went, from the anchor.
   */
  int[] nggramShowToneView (View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    int x = 0, y = 0;
    View v = anchorView;
    while (v != null && v != this) {
      x += v.getLeft() + Math.round(v.getTranslationX());
      y += v.getTop() + Math.round(v.getTranslationY());
      if (!(v.getParent() instanceof View)) {
        break;
      }
      final View parentView = (View) v.getParent();
      x -= parentView.getScrollX();
      y -= parentView.getScrollY();
      v = parentView;
    }
    final int left = Math.max(horizontalMargin, Math.min(getMeasuredWidth() - Math.max(0, viewWidth) - horizontalMargin, x + horizontalOffset));
    final int top = y - viewHeight + verticalOffset;
    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(viewWidth, viewHeight, Gravity.LEFT | Gravity.TOP);
    params.leftMargin = left;
    params.topMargin = top;
    viewToDisplay.setLayoutParams(params);
    addView(viewToDisplay);
    return new int[] {left - x, top - y};
  }

  void nggramRemoveToneView (View view) {
    removeView(view);
  }

  private float groupMediaFactor;
  private boolean needGroupMedia, needSpoiler;
  private FactorAnimator groupMediaAnimator;
  private static final int ANIMATOR_GROUP_MEDIA = 1;

  private void setGroupMediaFactor (float factor) {
    if (this.groupMediaFactor != factor) {
      this.groupMediaFactor = factor;
      com.dpkydv.nggram.appearance.NggramAppMotion.setToggled(groupMediaView, factor, false); // NGgram
      groupMediaView.setColorFilter(ColorUtils.fromToArgb(Theme.getColor(ColorId.icon), Theme.getColor(ColorId.iconActive), factor));
    }
  }

  public final void setNeedGroupMedia (boolean needGroupMedia, boolean animated) {
    if (this.needGroupMedia != needGroupMedia) {
      this.needGroupMedia = needGroupMedia;
      Settings.instance().setNeedGroupMedia(needGroupMedia);
      themeListeners.removeThemeListenerByTarget(groupMediaView);
      themeListeners.addThemeFilterListener(groupMediaView, needGroupMedia ? ColorId.iconActive : ColorId.icon);
      checkCounterHintText();
      if (animated) {
        if (groupMediaAnimator == null) {
          groupMediaAnimator = new FactorAnimator(ANIMATOR_GROUP_MEDIA, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l, this.groupMediaFactor);
        }
        groupMediaAnimator.animateTo(needGroupMedia ? 1f : 0f);
      } else {
        if (groupMediaAnimator != null) {
          groupMediaAnimator.forceFactor(0f);
        }
        setGroupMediaFactor(needGroupMedia ? 1f : 0f);
      }
    }
  }

  private void prepareCounter () {
    if (counterView == null && bottomBar != null) {
      FrameLayoutFix.LayoutParams params;
      params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(53f), Gravity.LEFT | Gravity.TOP);
      params.leftMargin = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 56f + 4f : 56f + 18f); // NGgram: next to the X, inside the pill
      params.rightMargin = Screen.dp(56f);
      final boolean nggramM3 = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
      if (nggramM3) {
        params.topMargin = MediaBottomBar.nggramContentOffset(); // NGgram: centred in the 64dp bar
      }
      counterView = new CounterHeaderView(getContext());
      counterView.setFactorChangeListener(v -> checkCounterHint());
      counterView.initDefault(ColorId.text);
      themeListeners.addThemeInvalidateListener(counterView);
      counterView.setSuffix(Lang.plural(R.string.SelectedSuffix, 1), false);
      counterView.setLayoutParams(params);
      bottomBar.addView(counterView);

      needGroupMedia = !Settings.instance().rememberAlbumSetting() || Settings.instance().needGroupMedia();

      params = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(53f), Gravity.LEFT | Gravity.TOP);
      params.leftMargin = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 56f + 4f : 56f + 18f); // NGgram: next to the X, inside the pill
      params.rightMargin = Screen.dp(56f);
      params.topMargin = Screen.dp(28f) + MediaBottomBar.nggramContentOffset();
      counterHintView = new NoScrollTextView(getContext());
      counterHintView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      counterHintView.setTextColor(Theme.textDecentColor());
      themeListeners.addThemeTextDecentColorListener(counterView);
      counterHintView.setTypeface(Fonts.getRobotoRegular());
      if (nggramM3) {
        // NGgram: supporting text in bodySmall (12sp), onSurfaceVariant, following theme changes
        com.dpkydv.nggram.appearance.NggramExpressive.applyText(counterHintView, com.dpkydv.nggram.appearance.NggramExpressive.TS_BODY_S, false);
        themeListeners.addThemeTextDecentColorListener(counterHintView);
      }
      counterHintView.setEllipsize(TextUtils.TruncateAt.END);
      counterHintView.setSingleLine(true);
      counterHintView.setLayoutParams(params);
      counterHintView.setText(Lang.getString(needGroupMedia ? R.string.AsOneMessage : R.string.AsSeparateMessages));
      groupMediaFactor = needGroupMedia ? 1f : 0f;
      bottomBar.addView(counterHintView);

      sendButton = new SendButton(getContext(), R.drawable.deproko_baseline_send_24) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          return isEnabled() && Views.isValid(this) && super.onTouchEvent(e);
        }
      };
      sendButton.setId(R.id.btn_send);
      sendButton.getSlowModeCounterController(tdlib()).setCurrentChat(getTargetChatId());
      themeListeners.addThemeFilterListener(sendButton, ColorId.chatSendButton);
      if (nggramM3) {
        sendButton.setNggramFilled(true); // NGgram: the composer's M3E filled icon button (40dp primary, onPrimary icon)
      }
      sendButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(55f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
      Views.setClickable(sendButton);
      sendButton.setOnClickListener(this);
      bottomBar.addView(sendButton);

      sendMenu = new HapticMenuHelper(list -> {
        final TdApi.Chat chat = getTargetChat();
        List<HapticMenuHelper.MenuItem> items = tdlib().ui().fillDefaultHapticMenu(getTargetChatId(), false, getCurrentController().canRemoveMarkdown(), true);
        if (items == null)
          items = new ArrayList<>();
        getCurrentController().addCustomItems(sendButton, items);
        if (getCurrentController() instanceof MediaBottomGalleryController && com.dpkydv.nggram.chats.NggramPaidMedia.canSend(tdlib(), getTargetChatId())) {
          items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramPaidMedia, Lang.getString(R.string.NggramPaidMediaItem), R.drawable.baseline_star_24)); // NGgram: paid media
        }
        if (chat != null && chat.messageSenderId != null) {
          items.add(0, MediaLayout.createHapticSenderItem(tdlib(), chat));
        }
        return !items.isEmpty() ? items : null;
      }, (menuItem, parentView, item) -> {
        final int menuItemId = menuItem.getId();
        if (menuItemId == R.id.btn_openSendersMenu) {
          openSetSenderPopup();
        } else if (menuItemId == R.id.btn_sendNoMarkdown) {
          pickDateOrProceed((sendOptions, disableMarkdown) ->
            getCurrentController().onMultiSendPress(sendButton, sendOptions, true)
          );
        } else if (menuItemId == R.id.btn_sendNoSound) {
          pickDateOrProceed((sendOptions, disableMarkdown) ->
            getCurrentController().onMultiSendPress(sendButton, Td.newSendOptions(sendOptions, null, true), false) // NGgram: it went with sound
          );
        } else if (menuItemId == R.id.btn_nggramPaidMedia) {
          if (target != null) {
            final MessagesController owner = target;
            com.dpkydv.nggram.chats.NggramPaidMedia.askPrice(owner, stars -> {
              owner.nggramPaidMediaStars = stars;
              getCurrentController().onMultiSendPress(sendButton, Td.newSendOptions(), false);
            });
          }
        } else if (menuItemId == R.id.btn_sendOnceOnline) {
          getCurrentController().onMultiSendPress(sendButton, Td.newSendOptions(new TdApi.MessageSchedulingStateSendWhenOnline()), false);
        } else if (menuItemId == R.id.btn_sendScheduled) {
          if (target != null) {
            tdlib().ui().pickSchedulingState(target,
              schedule ->
                getCurrentController().onMultiSendPress(sendButton, Td.newSendOptions(schedule), false),
              getTargetChatId(), false, false, null, null
            );
          }
        }
        return true;
      }, themeListeners, null).attachToView(sendButton);

      params = FrameLayoutFix.newParams(Screen.dp(55f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT);
      params.rightMargin = Screen.dp(55f);
      hotMediaView = new ImageView(getContext()) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          return isEnabled() && Views.isValid(this) && super.onTouchEvent(e);
        }
      };
      hotMediaView.setOnClickListener(this);
      hotMediaView.setId(R.id.btn_spoiler);
      hotMediaView.setScaleType(ImageView.ScaleType.CENTER);
      hotMediaView.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_whatshot_24));
      hotMediaView.setAlpha(allowSpoiler ? 1f : 0f);
      hotMediaView.setColorFilter(Theme.getColor(needSpoiler ? ColorId.iconActive : ColorId.icon));
      themeListeners.addThemeFilterListener(hotMediaView, needSpoiler ? ColorId.iconActive : ColorId.icon);
      hotMediaView.setLayoutParams(params);
      com.dpkydv.nggram.appearance.NggramAppMotion.toggleIconButton(hotMediaView); // NGgram: M3E icon toggle
      com.dpkydv.nggram.appearance.NggramAppMotion.setToggled(hotMediaView, needSpoiler ? 1f : 0f, false);
      bottomBar.addView(hotMediaView);

      params = FrameLayoutFix.newParams(Screen.dp(55f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT);
      params.rightMargin = allowSpoiler ? Screen.dp(55f) + Screen.dp(48f) : Screen.dp(55f);
      groupMediaView = new ImageView(getContext()) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          return isEnabled() && Views.isValid(this) && super.onTouchEvent(e);
        }
      };
      groupMediaView.setOnClickListener(this);
      groupMediaView.setId(R.id.btn_mosaic);
      groupMediaView.setScaleType(ImageView.ScaleType.CENTER);
      groupMediaView.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.deproko_baseline_mosaic_group_24));
      int colorId = needGroupMedia ? ColorId.iconActive : ColorId.icon;
      groupMediaView.setColorFilter(Theme.getColor(colorId));
      themeListeners.addThemeFilterListener(groupMediaView, colorId);
      groupMediaView.setLayoutParams(params);
      com.dpkydv.nggram.appearance.NggramAppMotion.toggleIconButton(groupMediaView); // NGgram
      com.dpkydv.nggram.appearance.NggramAppMotion.setToggled(groupMediaView, needGroupMedia ? 1f : 0f, false);
      bottomBar.addView(groupMediaView);

      // NGgram: HD for all selected photos, beside the album and spoiler toggles
      params = FrameLayoutFix.newParams(Screen.dp(55f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT); // as the toggles next to it
      params.rightMargin = nggramHdRightMargin();
      nggramHdView = new ImageView(getContext()) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          return isEnabled() && getAlpha() > 0f && Views.isValid(this) && super.onTouchEvent(e);
        }
      };
      nggramHdView.setOnClickListener(this);
      nggramHdView.setId(R.id.btn_nggramSendHdToggle);
      nggramHdView.setScaleType(ImageView.ScaleType.CENTER);
      nggramHdView.setImageResource(R.drawable.nggram_baseline_hd_24);
      nggramHdView.setLayoutParams(params);
      nggramHdView.setAlpha(0f);
      com.dpkydv.nggram.appearance.NggramAppMotion.toggleIconButton(nggramHdView);
      bottomBar.addView(nggramHdView);
      nggramUpdateHdView();

      closeButton = new BackHeaderButton(getContext()) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          return (e.getAction() != MotionEvent.ACTION_DOWN || isEnabled()) && super.onTouchEvent(e);
        }
      };
      closeButton.setId(R.id.btn_close);
      RippleSupport.setTransparentSelector(closeButton);
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(closeButton); // NGgram: M3E standard icon button
      closeButton.setButtonFactor(BackHeaderButton.TYPE_CLOSE);
      closeButton.setOnClickListener(this);
      closeButton.setColor(Theme.iconColor());
      themeListeners.addThemeColorListener(closeButton, ColorId.icon);
      closeButton.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
      bottomBar.addView(closeButton);

      counterView.setAlpha(0f);
      sendButton.setAlpha(0f);
      closeButton.setAlpha(0f);
      counterHintView.setAlpha(0f);
      groupMediaView.setAlpha(0f);
      hotMediaView.setAlpha(0f);

      setCounterEnabled(false);

      nggramCreatePill(); // NGgram: the caption field, in both designs
    }
    // No need to reset, right?
    // setNeedSpoiler(false);
    setAllowSpoiler(getCurrentController().allowSpoiler());
    hotMediaView.setAlpha(counterFactor * (allowSpoiler ? 1f : 0f));
    nggramUpdateCounterMargins();
    if (counterView != null) {
      counterView.setTranslationY(0f);
      checkSuffix(false);
      // setNeedGroupMedia(TGSettingsManager.instance().needGroupMedia(), false);
    }
  }

  private boolean allowSpoiler;

  public boolean allowSpoiler () {
    return allowSpoiler;
  }

  public boolean needSpoiler () {
    return needSpoiler;
  }

  private void setAllowSpoiler (boolean allowSpoiler) {
    if (this.allowSpoiler != allowSpoiler) {
      this.allowSpoiler = allowSpoiler;
      if (allowSpoiler) {
        setNeedSpoiler(false);
      }
      if (hotMediaView != null) {
        hotMediaView.setAlpha(allowSpoiler ? counterFactor : 0f);
      }
      if (groupMediaView != null) {
        Views.setRightMargin(groupMediaView, allowSpoiler ? Screen.dp(55f) + Screen.dp(48f) : Screen.dp(55f));
      }
      if (nggramHdView != null) {
        Views.setRightMargin(nggramHdView, nggramHdRightMargin()); // NGgram
      }
      nggramUpdateCounterMargins();
    }
  }

  public void setNeedSpoiler (boolean needSpoiler) {
    if (this.needSpoiler != needSpoiler) {
      this.needSpoiler = needSpoiler;
      if (hotMediaView != null) {
        com.dpkydv.nggram.appearance.NggramAppMotion.setToggled(hotMediaView, needSpoiler ? 1f : 0f, true); // NGgram
        hotMediaView.setColorFilter(Theme.getColor(needSpoiler ? ColorId.iconActive : ColorId.icon));
        themeListeners.removeThemeListenerByTarget(hotMediaView);
        themeListeners.addThemeFilterListener(hotMediaView, needSpoiler ? ColorId.iconActive : ColorId.icon);
      }
    }
  }

  public boolean showCaptionAboveMedia () {
    return false; // TODO
  }

  public void setShowCaptionAboveMedia (boolean showCaptionAboveMedia) {
    // TODO
  }

  private @Nullable TdApi.Chat getTargetChat () {
    MessagesController c = getTarget();
    TdApi.Chat chat = null;
    if (c != null) {
      chat = c.getChat();
    }
    return chat;
  }

  private void checkSuffix (boolean animate) {
    MediaBottomBaseController<?> c = getCurrentController();
    if (c instanceof MediaBottomGalleryController) {
      MediaBottomGalleryController gallery = (MediaBottomGalleryController) c;
      int photosCount = 0, videosCount = 0, otherCount = 0;
      ArrayList<ImageFile> imageFiles = gallery.getSelectedMediaItems(false);
      if (imageFiles != null && !imageFiles.isEmpty()) {
        for (ImageFile imageFile : imageFiles) {
          if (imageFile.isWebp() || !(imageFile instanceof ImageGalleryFile)) {
            otherCount++;
            break;
          }
          ImageGalleryFile galleryFile = (ImageGalleryFile) imageFile;
          if (galleryFile.isVideo()) {
            videosCount++;
            if (photosCount > 0) {
              break;
            }
          } else {
            photosCount++;
            if (videosCount > 0) {
              break;
            }
          }
        }
        if (otherCount > 0 || (photosCount > 0 && videosCount > 0)) {
          int count = (otherCount + photosCount + videosCount);
          counterView.setSuffix(Lang.plural(R.string.AttachMediasSuffix, count), animate);
        } else if (videosCount > 0) {
          counterView.setSuffix(Lang.plural(R.string.AttachVideosSuffix, videosCount), animate);
        } else {
          counterView.setSuffix(Lang.plural(R.string.AttachPhotosSuffix, photosCount), animate);
        }
        return;
      }
    }
    counterView.setSuffix(Lang.plural(R.string.SelectedSuffix, Math.max(1, counterView.getCounter())), animate);
  }

  private void setCounterEnabled (boolean enabled) {
    if (counterView != null && counterView.isEnabled() != enabled) {
      counterView.setEnabled(enabled);
      groupMediaView.setEnabled(enabled);
      sendButton.setEnabled(enabled);
      closeButton.setEnabled(enabled);
    }
  }

  private float counterFactor;
  private FactorAnimator counterAnimator;
  private boolean counterAnimateOnlyPosition;


  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_COUNTER: {
        setCounterFactor(factor);
        break;
      }
      case ANIMATOR_GROUP_MEDIA: {
        setGroupMediaFactor(factor);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_COUNTER: {
        if (finalFactor == 0f && counterAnimateOnlyPosition) {
          setCounterFactorInternal(0f);
        }
        break;
      }
    }
  }

  private void checkCounterHintText () {
    if (counterView == null || counterHintView == null) {
      return;
    }
    if (needGroupMedia) {
      int count = (int) Math.ceil((float) counterView.getCounter() / (float) TdConstants.MAX_MESSAGE_GROUP_SIZE);
      if (count > 1) {
        counterHintView.setText(Lang.plural(R.string.AsXMessages, count));
      } else {
        counterHintView.setText(Lang.getString(R.string.AsOneMessage));
      }
    } else {
      counterHintView.setText(Lang.getString(R.string.AsSeparateMessages));
    }
  }

  private void checkCounterHint () {
    if (counterView != null) {
      float translateFactor = counterView.getMultipleFactor();
      if (translateFactor > 0f && (counterFactor == 0f || !getCurrentController().supportsMediaGrouping())) {
        translateFactor = 0f;
      }
      hotMediaView.setAlpha(counterFactor * (allowSpoiler ? 1f : 0f));
      if (nggramHdView != null) {
        nggramHdView.setAlpha(counterFactor * nggramHdShown()); // NGgram
      }
      if (nggramAlbumShown != translateFactor) {
        nggramAlbumShown = translateFactor;
        nggramLayoutPill(); // NGgram: HD moves over
      }
      float alpha = counterFactor * translateFactor;
      groupMediaView.setAlpha(alpha);
      counterHintView.setAlpha(alpha);
      counterView.setTranslationY(-Screen.dp(9f) * translateFactor);
    }
  }

  private void setCounterFactorInternal (float factor) {
    if (bottomBar != null) {
      bottomBar.setOverlayFactor(factor);
    }
    if (counterView != null) {
      counterView.setAlpha(factor);
      sendButton.setAlpha(factor);
      closeButton.setAlpha(factor);
      checkCounterHint();
    }
    setCounterEnabled(factor != 0f);
    nggramSendBaseAlpha = factor;
    nggramLayoutPill(); // NGgram: the bar's send button steps aside for the caption row's
  }

  private float nggramSendBaseAlpha;

  public float getCounterFactor () {
    return counterFactor;
  }

  private void __setCounterFactor (float factor) {
    if (this.counterFactor != factor) {
      this.counterFactor = factor;
      hotMediaView.setAlpha(factor * (allowSpoiler ? 1f : 0f));
      setAddExtraSpacing(factor == 1f);
    }
  }

  private boolean addExtraSpacing;

  private void setAddExtraSpacing (boolean add) {
    if (this.addExtraSpacing != add) {
      this.addExtraSpacing = add;
      if (currentController != null) {
        currentController.updateExtraSpacingDecoration();
      }
    }
  }

  private void setCounterFactor (float factor) {
    if (counterFactor != factor) {
      __setCounterFactor(factor);
      if (!counterAnimateOnlyPosition || bottomBarFactor != 0f) {
        setCounterFactorInternal(factor);
      }
      updateBarPosition();
    }
  }

  private static final int ANIMATOR_COUNTER = 0;

  private void animateCounterFactor (final float toFactor) {
    isCounterVisible = toFactor == 1f;
    onCurrentColorChanged();
    if (counterAnimator == null) {
      counterAnimator = new FactorAnimator(ANIMATOR_COUNTER, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 200l, this.counterFactor);
    } else {
      counterAnimator.cancel();
    }
    counterAnimateOnlyPosition = bottomBarFactor == 0f;
    if (bottomBar != null) {
      bottomBar.prepareOverlayAnimation();
    }
    if (counterAnimateOnlyPosition && toFactor == 1f) {
      setCounterFactorInternal(1f);
    }
    counterAnimator.animateTo(toFactor);
    nggramUpdatePill(); // NGgram: the caption field comes and goes with the selection
  }

  // NGgram: the selection's HD switch

  private @Nullable ArrayList<ImageFile> nggramSelectedFiles () {
    MediaBottomBaseController<?> c = getCurrentController();
    return c instanceof MediaBottomGalleryController ? ((MediaBottomGalleryController) c).getSelectedMediaItems(false) : null;
  }

  /** How much of the album toggle is there: with one item picked it isn't. */
  private float nggramAlbumShown;

  private int nggramHdRightMargin () {
    return Screen.dp(55f) + (allowSpoiler ? Screen.dp(48f) : 0) + Screen.dp(48f);
  }

  private float nggramHdShown () {
    return com.dpkydv.nggram.chats.NggramPhotoHd.hasPhotos(nggramSelectedFiles()) ? 1f : 0f;
  }

  private void nggramUpdateHdView () {
    if (nggramHdView == null) {
      return;
    }
    final boolean on = com.dpkydv.nggram.chats.NggramPhotoHd.allHd(nggramSelectedFiles());
    com.dpkydv.nggram.appearance.NggramAppMotion.setToggled(nggramHdView, on ? 1f : 0f, true);
    nggramHdView.setColorFilter(Theme.getColor(on ? ColorId.iconActive : ColorId.icon));
    nggramHdView.setAlpha(counterFactor * nggramHdShown());
  }

  private void nggramInvalidateTiles () {
    MediaBottomBaseController<?> c = getCurrentController();
    if (c != null && c.recyclerView != null) {
      for (int i = 0; i < c.recyclerView.getChildCount(); i++) {
        c.recyclerView.getChildAt(i).invalidate();
      }
    }
  }

  public void setCounter (int count) {
    nggramUpdateHdView(); // NGgram
    if (inSingleMediaMode()) {
      return;
    }

    boolean init = counterFactor == 0f && count == 1;
    if (init) {
      prepareCounter();
    }
    animateCounterFactor(count > 0 ? 1f : 0f);
    if (counterView != null) {
      if (init) {
        counterView.initCounter(count, false);
        checkSuffix(false);
      } else if (count != 0) {
        counterView.setCounter(count);
      }
    }
    if (!init && count > 0) {
      checkSuffix(true);
      checkCounterHintText();
    }
    nggramUpdatePill(); // NGgram: follows the first selected item
  }

  public void clearCounter () {
    animateCounterFactor(0f);
    getCurrentController().onCancelMultiSelection();
  }

  // HeaderView

  private float headerFactor;
  private @Nullable HeaderView headerView;
  private int lastHeaderIndex = -1;

  public void prepareHeader () {
    int index = bottomBar != null ? bottomBar.getCurrentIndex() : 0;
    MediaBottomBaseController<?> c = getCurrentController();

    if (headerView == null) {
      headerView = new HeaderView(getContext()) {
        @Override
        public boolean onTouchEvent (MotionEvent e) {
          super.onTouchEvent(e);
          return true;
        }
      };
      headerView.initWithSingleController(getCurrentController(), true);
      headerView.setAlpha(0f);
      headerView.setTranslationY(-HeaderView.getSize(false) - headerView.getFilling().getExtraHeight());
      addView(headerView);
      lastHeaderIndex = index;
    }

    if (lastHeaderIndex != index) {
      headerView.setTitle(getCurrentController());
      lastHeaderIndex = index;
    }
  }

  public void setHeaderFactor (float factor) {
    if (this.headerFactor != factor) {
      this.headerFactor = factor;
      if (headerView != null && !ignoreHeaderStyles) {
        headerView.setAlpha(factor);
        int offsetY = HeaderView.getSize(false) + headerView.getFilling().getExtraHeight();
        headerView.setTranslationY(-offsetY + (int) ((float) offsetY * factor));
      }
    }
  }

  private boolean visible = true;

  public void setContentVisible (boolean visible) {
    if (this.visible != visible) {
      this.visible = visible;
      NavigationController c = UI.getNavigation();
      if (c != null) {
        // NGgram: a sheet kept within another pane (the chat list's) does not cover the chat: it stays on screen
        View pane = visible ? null : nggramPaneView();
        if (pane == null || pane == c.getValue()) {
          c.getValue().setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        }
      }
    }
  }

  public @Nullable MessagesController parentMessageController () {
    return (parent instanceof MessagesController) ? (MessagesController) parent : null;
  }

  public boolean needCameraButton () {
    return mode == MODE_AVATAR_PICKER || (parent instanceof MessagesController) && !((MessagesController) parent).isCameraButtonVisibleOnAttachPanel();
  }

  public int getCameraButtonOffset () {
    // NGgram: the camera FAB clears the 64dp Expressive bar by its 16dp margin (60dp was the 56dp bar + 4)
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? MediaBottomBar.getBarHeight() : Screen.dp(60);
  }

  public static HapticMenuHelper.MenuItem createHapticSenderItem (Tdlib tdlib, @NonNull TdApi.Chat chat) {
    final long senderId = Td.getSenderId(chat.messageSenderId);

    if (senderId == chat.id) {
      return new HapticMenuHelper.MenuItem(R.id.btn_openSendersMenu, Lang.getString(R.string.SendAs), tdlib.getMessageSenderTitle(chat.messageSenderId), R.drawable.dot_baseline_acc_anon_24);
    } else if (senderId == tdlib.myUserId()) {
      return new HapticMenuHelper.MenuItem(R.id.btn_openSendersMenu, Lang.getString(R.string.SendAs), tdlib.getMessageSenderTitle(chat.messageSenderId), R.drawable.dot_baseline_acc_personal_24);
    } else {
      return new HapticMenuHelper.MenuItem(R.id.btn_openSendersMenu, Lang.getString(R.string.SendAs), tdlib.getMessageSenderTitle(chat.messageSenderId), 0, tdlib, chat.messageSenderId, false);
    }
  }

  private void openSetSenderPopup () {
    TdApi.Chat chat = getTargetChat();
    if (chat == null) return;

    tdlib().send(new TdApi.GetChatAvailableMessageSenders(getTargetChatId()), (result, error) -> {
      UI.post(() -> {
        if (result != null) {
          final SetSenderController c = new SetSenderController(getContext(), tdlib());
          c.setArguments(new SetSenderController.Args(chat, result.senders, chat.messageSenderId));
          c.setDelegate(this::setNewMessageSender);
          c.show();
        }
      });
    });
  }

  private void setNewMessageSender (TdApi.ChatMessageSender sender) {
    tdlib().send(new TdApi.SetChatMessageSender(getTargetChatId(), sender.sender), tdlib().typedOkHandler());
  }

  public boolean showSlowModeRestriction (View v) {
    CharSequence restriction = tdlib().getSlowModeRestrictionText(getTargetChatId());
    if (restriction != null) {
      parent.context().tooltipManager()
        .builder(v)
        .controller(parent)
        .show(parent.tdlib(), restriction).hideDelayed();
      return true;
    }

    return false;
  }


  /* * */

  private MediaBottomFilesController.Delegate filesControllerDelegate;

  public void setFilesControllerDelegate (MediaBottomFilesController.Delegate filesControllerDelegate) {
    this.filesControllerDelegate = filesControllerDelegate;
  }

  @NonNull
  public MediaBottomFilesController.Delegate getFilesControllerDelegate () {
    if (filesControllerDelegate == null) {
      filesControllerDelegate = new MediaBottomFilesController.Delegate() {
        @Override
        public boolean showRestriction (View view, int rightId) {
          return (target != null && target.showRestriction(view, rightId));
        }

        @Override
        public void onFilesSelected (ArrayList<InlineResult<?>> results, boolean needShowKeyboard) {
          if (target != null && target.isFocused()) {
            target.setFilesToAttach(results, needShowKeyboard);
            hide(false);
          }
        }
      };
    }

    return filesControllerDelegate;
  }
}
