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
 * File created on 25/11/2016
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.viewpager.widget.PagerAdapter;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.chat.EmojiToneHelper;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGStickerSetInfo;
import org.thunderdog.challegram.emoji.Emoji;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.EmojiMediaType;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeId;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.EmojiListController;
import org.thunderdog.challegram.ui.EmojiMediaListController;
import org.thunderdog.challegram.ui.EmojiStatusListController;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.widget.emoji.EmojiLayoutRecyclerController;
import org.thunderdog.challegram.widget.emoji.header.EmojiHeaderView;
import org.thunderdog.challegram.widget.emoji.header.MediaHeaderView;
import org.thunderdog.challegram.widget.emoji.section.EmojiSection;
import org.thunderdog.challegram.widget.emoji.section.EmojiSectionView;
import org.thunderdog.challegram.widget.emoji.section.StickerSectionView;
import org.thunderdog.challegram.widget.rtl.RtlViewPager;

import java.util.ArrayList;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;

public class EmojiLayout extends FrameLayoutFix implements ViewPager.OnPageChangeListener, FactorAnimator.Target, View.OnClickListener, Lang.Listener, EmojiLayoutRecyclerController.Callback {
  public interface Listener {
    default void onEnterEmoji (String emoji) {}
    default void onEnterCustomEmoji (TGStickerObj sticker) {}

    default boolean onSendSticker (@Nullable View view, TGStickerObj sticker, TdApi.MessageSendOptions sendOptions) {
      return false;
    }
    default boolean onSendGIF (@Nullable View view, TdApi.Animation animation) {
      return false;
    }
    default boolean onSetEmojiStatus (@Nullable View view, TGStickerObj sticker, TdApi.EmojiStatus emojiStatus) {
      return false;
    }

    default boolean isEmojiInputEmpty () { return true; }

    default void onDeleteEmoji () {}

    default void onSearchRequested (EmojiLayout layout, boolean areStickers) {}
    /** NGgram: Telegram's emoji search on the emoji page; false where there is no message box to search in. */
    default boolean nggramCanSearchEmoji () { return false; }
    default void nggramOnEmojiSearch (EmojiLayout layout) {}
    /**
     * NGgram: the panel's tab row is dragged by {@code dy} px since it was taken (up: less than 0; the first call, with the
     * way the finger went, asks whether to take it): the panel follows. {@code finished}: the finger let go.
     */
    default boolean nggramOnPanelDrag (EmojiLayout layout, float dy, boolean finished) { return false; }

    default long getOutputChatId () { return 0; }

    default void onSectionSwitched (EmojiLayout layout, @EmojiMediaType int section, @EmojiMediaType int prevSection) { }
    default void onSectionInteracted (EmojiLayout layout, @EmojiMediaType int section, boolean interactionFinished) { }
  }

  private ViewController<?> parentController;

  /** NGgram: the account the panel belongs to (the pack strip saves a new order with it), or null before it is set up. */
  public @androidx.annotation.Nullable org.thunderdog.challegram.telegram.Tdlib tdlib () {
    return parentController != null ? parentController.tdlib() : null;
  }
  private @Nullable Listener listener;

  /** NGgram: the emoji page shows Telegram's "Search emoji" field (the message box searches, see the listener). */
  public boolean nggramCanSearchEmoji () {
    return listener != null && !animatedEmojiOnly && listener.nggramCanSearchEmoji();
  }

  public void nggramRequestEmojiSearch () {
    if (listener != null) {
      listener.nggramOnEmojiSearch(this);
    }
  }

  private RtlViewPager pager;
  private Adapter adapter;

  private FrameLayoutFix headerView;

  public static int getHeaderSize () {
    return Screen.dp(47f);
  }

  public static int getHeaderPadding () {
    return Screen.dp(6f);
  }

  public static int getHorizontalPadding () {
    return Screen.dp(2.5f);
  }

  private ShadowView shadowView;
  private @Nullable EmojiHeaderView emojiHeaderView;
  private @Nullable MediaHeaderView mediaSectionsView;

  private int emojiSectionsSize = 0;

  public void clearRecentStickers () {
    if (themeProvider != null && mediaSectionsView.hasRecents()) {
      // NGgram M3E: a headline and supporting text for the confirm sheet (Expressive design only)
      themeProvider.nggramShowConfirm(null,
        Lang.getString(animatedEmojiOnly ? R.string.NggramConfirmClearRecentStatuses : R.string.NggramConfirmClearRecentStickers),
        Lang.getString(R.string.NggramConfirmClearRecentText), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {
        Lang.getString(animatedEmojiOnly ? R.string.ClearRecentEmojiStatuses : R.string.ClearRecentStickers),
        Lang.getString(R.string.Cancel)
      }, new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[] {R.drawable.baseline_auto_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
        if (id == R.id.btn_done) {
          setShowRecents(false);
          if (animatedEmojiOnly) {
            ViewController<?> c = adapter.getCachedItem(0);
            if (c != null) {
              ((EmojiStatusListController) c).removeRecentStickers();
            }
            parentController.tdlib().send(new TdApi.ClearRecentEmojiStatuses(), parentController.tdlib().typedOkHandler());
            return true;
          }
          ViewController<?> c = adapter.getCachedItem(1);
          if (c != null) {
            ((EmojiMediaListController) c).removeRecentStickers();
          }
          parentController.tdlib().send(new TdApi.ClearRecentStickers(), parentController.tdlib().typedOkHandler());
        }
        return true;
      });
    }
  }

  private void clearRecentEmoji () {
    if (themeProvider != null) {
      // NGgram M3E: a headline and supporting text for the confirm sheet (Expressive design only)
      themeProvider.nggramShowConfirm(null, Lang.getString(R.string.NggramConfirmClearRecentEmoji), Lang.getString(R.string.NggramConfirmClearRecentText), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.ClearRecentEmojiAction), Lang.getString(R.string.Cancel)}, new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[] {R.drawable.baseline_auto_delete_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
        if (id == R.id.btn_delete) {
          Emoji.instance().clearRecents();
          ViewController<?> c = adapter.getCachedItem(0);
          if (c != null && !animatedEmojiOnly) {
            ((EmojiListController) c).resetRecentEmoji();
          }
        }
        return true;
      });
    }
  }

  public void openEmojiSetOptions (final TGStickerSetInfo info) {
    if (themeProvider == null) return;

    boolean isTrending = info.isTrendingEmoji();
    themeProvider.showOptions(null, new int[] {
      R.id.btn_copyLink,
      isTrending ? R.id.btn_addStickerSet : R.id.more_btn_delete
    }, new String[] {
      Lang.getString(R.string.CopyLink),
      Lang.getString(isTrending ? R.string.AddPack : R.string.DeletePack)
    }, new int[] {
      ViewController.OptionColor.NORMAL,
      isTrending ? ViewController.OptionColor.NORMAL : ViewController.OptionColor.RED
    }, new int[] {
      R.drawable.baseline_link_24,
      isTrending ? R.drawable.deproko_baseline_insert_sticker_24 : R.drawable.baseline_delete_24
    }, (itemView, id) -> {
      if (id == R.id.more_btn_delete) {
        if (themeProvider != null) {
          themeProvider.showOptions(Lang.getStringBold(R.string.RemoveEmojiSet, info.getTitle()), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.RemoveStickerSetAction), Lang.getString(R.string.Cancel)}, new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (resultItemView, resultId) -> {
            if (resultId == R.id.btn_delete) {
              ViewController<?> c = adapter.getCachedItem(0);
              if (c != null) {
                ((EmojiStatusListController) c).removeStickerSet(info);
              }
              parentController.tdlib().send(new TdApi.ChangeStickerSet(info.getId(), false, false), parentController.tdlib().typedOkHandler());
            }
            return true;
          });
        }
      } else if (id == R.id.btn_addStickerSet) {
        info.unsetIsTrendingEmoji();
        parentController.tdlib().send(new TdApi.ChangeStickerSet(info.getId(), true, false), parentController.tdlib().typedOkHandler());
      } else if (id == R.id.btn_copyLink) {
        TdApi.StickerSetInfo stickerSetInfo = info.getInfo();
        if (stickerSetInfo != null) {
          String url = parentController.tdlib().tMeStickerSetUrl(stickerSetInfo);
          UI.copyText(url, R.string.CopiedLink);
        }
      }
      return true;
    });
  }

  public void removeStickerSet (final TGStickerSetInfo info) {
    if (animatedEmojiOnly) return;

    if (themeProvider != null) {
      themeProvider.showOptions(null, new int[] {R.id.btn_copyLink, R.id.btn_archive, R.id.more_btn_delete}, new String[] {Lang.getString(R.string.CopyLink), Lang.getString(R.string.ArchivePack), Lang.getString(R.string.DeletePack)}, new int[] {ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL, ViewController.OptionColor.RED}, new int[] {R.drawable.baseline_link_24, R.drawable.baseline_archive_24, R.drawable.baseline_delete_24}, (itemView, id) -> {
        if (id == R.id.more_btn_delete) {
          if (themeProvider != null) {
            themeProvider.showOptions(Lang.getStringBold(R.string.RemoveStickerSet, info.getTitle()), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.RemoveStickerSetAction), Lang.getString(R.string.Cancel)}, new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[] {R.drawable.baseline_delete_24, R.drawable.baseline_cancel_24}, (resultItemView, resultId) -> {
              if (resultId == R.id.btn_delete) {
                parentController.tdlib().send(new TdApi.ChangeStickerSet(info.getId(), false, false), parentController.tdlib().typedOkHandler());
              }
              return true;
            });
          }
        } else if (id == R.id.btn_archive) {
          if (themeProvider != null) {
            themeProvider.showOptions(Lang.getStringBold(R.string.ArchiveStickerSet, info.getTitle()), new int[] {R.id.btn_delete, R.id.btn_cancel}, new String[] {Lang.getString(R.string.ArchiveStickerSetAction), Lang.getString(R.string.Cancel)}, new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL}, new int[] {R.drawable.baseline_archive_24, R.drawable.baseline_cancel_24}, (resultItemView, resultId) -> {
              if (resultId == R.id.btn_delete) {
                parentController.tdlib().send(new TdApi.ChangeStickerSet(info.getId(), false, true), parentController.tdlib().typedOkHandler());
              }
              return true;
            });
          }
        } else if (id == R.id.btn_copyLink) {
          TdApi.StickerSetInfo stickerSetInfo = info.getInfo();
          if (stickerSetInfo != null) {
            String url = parentController.tdlib().tMeStickerSetUrl(stickerSetInfo);
            UI.copyText(url, R.string.CopiedLink);
          }
        }
        return true;
      });
    }
  }

  public boolean isUseDarkMode () {
    return useDarkMode;
  }

  private CircleButton circleButton;

  public void onEnterEmoji (String emoji) {
    if (listener != null) {
      listener.onEnterEmoji(emoji);
    }
  }

  private @Nullable ViewController<?> themeProvider;
  private boolean allowMedia;
  private boolean animatedEmojiOnly;
  private boolean classicEmojiOnly;
  private boolean allowPremiumFeatures;
  private boolean useDarkMode;

  public EmojiToneHelper.Delegate getToneDelegate () {
    return parentController != null && parentController instanceof EmojiToneHelper.Delegate ? (EmojiToneHelper.Delegate) parentController : null;
  }

  public boolean isAnimatedEmojiOnly () {
    return animatedEmojiOnly;
  }

  public boolean useDarkMode () {
    return useDarkMode;
  }

  public EmojiLayout (Context context) {
    super(context);
  }

  public FrameLayoutFix getHeaderView () {
    return headerView;
  }

  public void initWithEmojiStatus (ViewController<?> context, @NonNull Listener listener, @Nullable ViewController<?> themeProvider) {
    initWithMediasEnabled(context, false, true, listener, themeProvider, false, false);
  }

  public void initWithMediasEnabled (ViewController<?> context, boolean allowMedia, @NonNull Listener listener, @Nullable ViewController<?> themeProvider, boolean useDarkMode) {
    initWithMediasEnabled(context, allowMedia, false, listener, themeProvider, useDarkMode, false);
  }

  public int getEmojiSectionsSize () {
    return emojiSectionsSize;
  }

  public void initWithMediasEnabled (ViewController<?> context, boolean allowMedia, boolean animatedEmojiOnly, @NonNull Listener listener, @Nullable ViewController<?> themeProvider, boolean useDarkMode, boolean classicEmojiOnly) {
    this.parentController = context;
    this.listener = listener;
    this.themeProvider = themeProvider;
    this.allowMedia = allowMedia && !animatedEmojiOnly;
    this.animatedEmojiOnly = animatedEmojiOnly;
    this.classicEmojiOnly = classicEmojiOnly;
    this.useDarkMode = useDarkMode;

    emojiSectionsSize = 7 + (allowMedia ? 1 : 0);

    adapter = new Adapter(context, this, allowMedia, themeProvider);
    pager = new RtlViewPager(getContext());
    pager.setOverScrollMode(Config.HAS_NICE_OVER_SCROLL_EFFECT ? View.OVER_SCROLL_IF_CONTENT_SCROLLS :View.OVER_SCROLL_NEVER);
    pager.addOnPageChangeListener(this);
    pager.nggramSetFixedSpring(com.dpkydv.nggram.appearance.NggramExpressive.stiffness(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT), com.dpkydv.nggram.appearance.NggramExpressive.damping(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT)); // NGgram: Emoji / Stickers move as Stickers / GIFs do
    pager.setAdapter(adapter);
    pager.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    int headerSize = getHeaderSize();
    headerView = new FrameLayoutFix(getContext()) {
      // NGgram, as Telegram: dragging the tab row up grows the panel to the whole chat, down shrinks it back
      // (on the screen: the row moves with the finger)
      private float nggramDownY, nggramDownX, nggramTakenY;
      private boolean nggramDragging;

      private void nggramOnDown (MotionEvent event) {
        nggramDownX = event.getRawX();
        nggramDownY = event.getRawY();
        nggramDragging = false;
      }

      private boolean nggramCheckDrag (MotionEvent event) {
        final float dy = event.getRawY() - nggramDownY, dx = event.getRawX() - nggramDownX;
        if (!nggramDragging && Math.abs(dy) > Screen.getTouchSlop() * 1.5f && Math.abs(dy) > Math.abs(dx) * 1.5f && listener != null && listener.nggramOnPanelDrag(EmojiLayout.this, dy, false)) {
          nggramDragging = true;
          nggramTakenY = event.getRawY(); // it starts from where it is, not by what the finger went before
          getParent().requestDisallowInterceptTouchEvent(true);
          return true;
        }
        return false;
      }

      @Override
      public boolean onInterceptTouchEvent (MotionEvent event) {
        switch (event.getActionMasked()) {
          case MotionEvent.ACTION_DOWN:
            nggramOnDown(event);
            break;
          case MotionEvent.ACTION_MOVE: {
            if (nggramCheckDrag(event)) {
              return true;
            }
            break;
          }
        }
        return super.onInterceptTouchEvent(event);
      }

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        if (!nggramDragging && event.getActionMasked() == MotionEvent.ACTION_MOVE && nggramCheckDrag(event)) {
          return true; // from between the tabs
        }
        if (nggramDragging) {
          final float dy = event.getRawY() - nggramTakenY;
          switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE:
              listener.nggramOnPanelDrag(EmojiLayout.this, dy, false);
              break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
              nggramDragging = false;
              listener.nggramOnPanelDrag(EmojiLayout.this, dy, true);
              break;
          }
          return true;
        }
        super.onTouchEvent(event);
        return true;
      }
    };
    // NGgram M3E wave 2: the Emoji / Stickers / GIFs switch is a connected button group at the panel's bottom start
    final boolean nggramGroup = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && this.allowMedia && !useDarkMode;
    if (useDarkMode) {
      headerView.setBackgroundColor(Theme.getColor(ColorId.filling, ThemeId.NIGHT_BLACK));
    } else if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: the tabs sit on the panel's own surfaceContainerLow, not on a lighter strip
      headerView.setBackground(new com.dpkydv.nggram.appearance.NggramM3Composer.RoleDrawable(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_LOW));
      if (themeProvider != null) {
        themeProvider.addThemeInvalidateListener(headerView);
      }
    } else {
      ViewSupport.setThemedBackground(headerView, ColorId.filling, themeProvider);
    }
    headerView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, headerSize));

    // Emoji sections

    if (!animatedEmojiOnly) {
      ArrayList<EmojiSection> emojiSections = new ArrayList<>(2);
      emojiSections.add(new EmojiSection(this, EmojiSection.SECTION_EMOJI_TRENDING, R.drawable.outline_whatshot_24, R.drawable.baseline_whatshot_24).setMakeFirstTransparent());
      emojiSections.add(new EmojiSection(this, EmojiSection.SECTION_EMOJI_RECENT, R.drawable.baseline_access_time_24, R.drawable.baseline_watch_later_24)/*.setFactor(1f, false)*/.setMakeFirstTransparent().setOffsetHalf(false));

      ArrayList<EmojiSection> expandableSections = new ArrayList<>(6);
      expandableSections.add(new EmojiSection(this, EmojiSection.SECTION_EMOJI_SMILEYS, R.drawable.baseline_emoticon_outline_24, R.drawable.baseline_emoticon_24).setMakeFirstTransparent());
      expandableSections.add(new EmojiSection(this,  EmojiSection.SECTION_EMOJI_ANIMALS, R.drawable.deproko_baseline_animals_outline_24, R.drawable.deproko_baseline_animals_24));/*.setIsPanda(!useDarkMode)*/
      expandableSections.add(new EmojiSection(this,  EmojiSection.SECTION_EMOJI_FOOD, R.drawable.baseline_restaurant_menu_24, R.drawable.baseline_restaurant_menu_24));
      expandableSections.add(new EmojiSection(this,  EmojiSection.SECTION_EMOJI_TRAVEL, R.drawable.baseline_directions_car_24, R.drawable.baseline_directions_car_24));
      expandableSections.add(new EmojiSection(this,  EmojiSection.SECTION_EMOJI_SYMBOLS, R.drawable.deproko_baseline_lamp_24, R.drawable.deproko_baseline_lamp_filled_24));
      expandableSections.add(new EmojiSection(this,  EmojiSection.SECTION_EMOJI_FLAGS, R.drawable.deproko_baseline_flag_outline_24, R.drawable.deproko_baseline_flag_filled_24).setMakeFirstTransparent());

      emojiHeaderView = new EmojiHeaderView(getContext(), this, themeProvider, emojiSections, expandableSections, allowMedia, nggramGroup);
      emojiHeaderView.setSectionsOnClickListener(this);
      emojiHeaderView.setSectionsOnLongClickListener(this::onEmojiHeaderLongClick);
      emojiHeaderView.nggramEnableReorder(this); // NGgram: hold and drag an emoji pack
      // NGgram M3E: the backspace is a key at the end of the category row, not a circle over the emoji grid
      nggramBackspaceInHeader = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !useDarkMode;
      if (nggramBackspaceInHeader) {
        emojiHeaderView.nggramEnableBackspace(() -> {
          if (listener != null) {
            listener.onDeleteEmoji();
          }
        }, themeProvider);
        emojiHeaderView.nggramSetBackspaceVisible(nggramInputHasText(), false);
      }
      checkAllowPremiumFeatures();
      headerView.addView(emojiHeaderView);
    }


    // Media sections

    if (allowMedia || animatedEmojiOnly) {
      mediaSectionsView = new MediaHeaderView(getContext());
      mediaSectionsView.init(this, themeProvider, this, nggramGroup); // NGgram: no emoji / GIF buttons next to the button group
      headerView.addView(mediaSectionsView);
    } else {
      mediaSectionsView = null;
    }

    // Shadow and etc

    shadowView = new ShadowView(getContext());
    if (themeProvider != null) {
      themeProvider.addThemeInvalidateListener(shadowView);
    }
    shadowView.setSimpleBottomTransparentShadow(true);
    FrameLayoutFix.LayoutParams params = FrameLayoutFix.newParams(shadowView.getLayoutParams().width, shadowView.getLayoutParams().height);
    params.topMargin = headerSize;
    shadowView.setLayoutParams(params);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !useDarkMode) {
      shadowView.setVisibility(View.GONE); // NGgram: Material 3 Expressive surfaces have no shadow line
    }

    int position;
    if (allowMedia) {
      position = Settings.instance().getEmojiPosition();
      if (pager.getCurrentItem() != position) {
        pager.setCurrentItem(position, false);
      }
    } else {
      position = 0;
    }

    final int padding = Screen.dp(4);
    // NGgram: with Expressive design the backspace / search button is an M3E FAB (56dp, 16dp corners, elevation
    // level 3) in the surface colors (surfaceContainerHigh, primary icon), 16dp from the edges. It is only the GIF
    // search there: the backspace is the category row's key (nggramBackspaceInHeader)
    final float circleSize = nggramCircleSize();
    final int circleBox = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !useDarkMode ? Screen.dp(circleSize) + padding * 2 : Screen.dp(23f) * 2 + padding * 2;
    params = FrameLayoutFix.newParams(circleBox, circleBox, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = Screen.dp(16f) - padding;
    params.bottomMargin = Screen.dp(16f) - padding + extraBottomInsetWithoutKeyboard;

    circleButton = new CircleButton(getContext());
    if (themeProvider != null) {
      themeProvider.addThemeInvalidateListener(circleButton);
    }
    circleButton.setId(R.id.btn_circle);
    if (position == 0) {
      circleButton.init(R.drawable.baseline_backspace_24, -Screen.dp(BACKSPACE_OFFSET), circleSize, 4f, ColorId.circleButtonOverlay, ColorId.circleButtonOverlayIcon);
      setCircleVisible(hasLeftButton(), false, 0, 0);
    } else {
      circleButton.init(R.drawable.baseline_search_24, circleSize, 4f, ColorId.circleButtonOverlay, ColorId.circleButtonOverlayIcon);
      setCircleVisible(hasRightButton(), false, 0, 0);
    }
    circleButton.setOnClickListener(this);
    circleButton.setLayoutParams(params);
    updateCircleStyles();

    if (nggramGroup) {
      nggramTypeGroup = new com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup(getContext());
      nggramTypeGroup.setCallback(new com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.Callback() {
        @Override
        public void onEmojiTypeSelected (int type) {
          nggramOnTypeSelected(type);
        }

        @Override
        public void onEmojiTypeLongPressed (int type, @NonNull android.graphics.Rect bounds) {
          nggramShowTypeTooltip(type, bounds); // icon-only segments (docked, or a very narrow row)
        }
      });
      // A full-width row right under the section tabs, over the top of the grids: tucked 1dp under them (they are
      // higher and opaque), so no seam opens between their edges
      FrameLayoutFix.LayoutParams groupParams = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.ROW_HEIGHT_DP) + Screen.dp(1f), Gravity.TOP);
      groupParams.topMargin = headerSize - Screen.dp(1f);
      nggramTypeGroup.setLayoutParams(groupParams);
      if (themeProvider != null) {
        themeProvider.addThemeInvalidateListener(nggramTypeGroup);
      }
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        // The tabs draw over the switch's row (raised, without a shadow of their own), so it hides by sliding up
        // behind them
        headerView.setOutlineProvider(null);
        headerView.setTranslationZ(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.ELEVATION_3) + Screen.dp(1f));
      }
      nggramTypeGroup.setSelectedType(nggramContentType(), false);
      nggramApplyGridInsets(); // pages made before the toolbar existed start clear of it too
    } else {
      nggramTypeGroup = null;
    }

    addView(pager);
    addView(headerView);
    addView(shadowView);
    addView(circleButton);
    if (nggramTypeGroup != null) {
      addView(nggramTypeGroup);
    }

    checkBackground();
    // NewEmoji.instance().loadAllEmoji();

    setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
  }

  /** NGgram: {@code px} of the panel's end are below the screen while it's pulled up over the chat: its button stays in sight. */
  void nggramSetHiddenBottom (float px) {
    if (circleButton != null && circleButton.getTranslationY() != -px) {
      circleButton.setTranslationY(-px);
    }
  }

  private int extraBottomInset, extraBottomInsetWithoutKeyboard;

  public void setExtraBottomInset (int extraBottomInset, int extraBottomInsetWithoutKeyboard) {
    if (this.extraBottomInset != extraBottomInset || this.extraBottomInsetWithoutKeyboard != extraBottomInsetWithoutKeyboard) {
      this.extraBottomInset = extraBottomInset;
      this.extraBottomInsetWithoutKeyboard = extraBottomInsetWithoutKeyboard;
      if (adapter != null) {
        for (int i = 0; i < adapter.cachedItems.size(); i++) {
          ViewController<?> controller = adapter.cachedItems.valueAt(i);
          controller.setBottomInset(extraBottomInset, extraBottomInsetWithoutKeyboard);
        }
      }
      if (circleButton != null) {
        Views.setBottomMargin(circleButton, Screen.dp(16f) - Screen.dp(4f) + extraBottomInsetWithoutKeyboard);
      }
    }
  }

  public void setAllowMedia (boolean allowMedia) {
    if (this.allowMedia != allowMedia) {
      this.allowMedia = allowMedia;

      if (pager.getCurrentItem() != 0) {
        this.pager.setCurrentItem(0, false);
      }
      this.mediaSectionsView.setVisibility(allowMedia ? VISIBLE : INVISIBLE);
      this.emojiHeaderView.setAllowMedia(allowMedia);
      this.adapter.allowMedia = allowMedia;
      this.adapter.notifyDataSetChanged();
      if (nggramTypeGroup != null) {
        nggramTypeGroup.setVisibility(allowMedia && !isOptimizedForDisplayMessageOptionsWindow ? VISIBLE : GONE); // NGgram
        nggramResetTypeGroup();
        nggramApplyGridInsets();
        requestLayout(); // the docked switch's room in the tab row
      }
    }
  }

  private boolean nggramThemeListener;

  // NGgram M3E: Emoji / Stickers / GIFs as a connected button group (com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup)
  // in a full-width row right under the section tabs, over the grids. It moves up with the tabs as they hide, and
  // hides itself on scroll down and comes back on scroll up or at the top of a grid (its own spring). The grids start
  // that much lower (their top spacer, MediaStickersAdapter.nggramSetTopClearance, and the GIF grid's first row).

  private @Nullable com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup nggramTypeGroup;

  private float nggramCircleSize () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !useDarkMode ? 56f : 46f;
  }

  /** NGgram M3E: how much further down the emoji, sticker and GIF grids start, clear of the floating toolbar. 0 without it. */
  public int nggramGridTopClearance () {
    if (nggramTypeGroup == null || !allowMedia || isOptimizedForDisplayMessageOptionsWindow || nggramDocked) {
      return 0;
    }
    return Screen.dp(com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.CONTENT_CLEARANCE_DP);
  }

  private void nggramApplyTopClearance (@Nullable ViewController<?> c) {
    final int clearance = nggramGridTopClearance();
    if (c instanceof EmojiListController) {
      ((EmojiListController) c).nggramSetTopClearance(clearance);
    } else if (c instanceof EmojiMediaListController) {
      ((EmojiMediaListController) c).nggramSetTopClearance(clearance);
    }
  }

  private void nggramApplyGridInsets () {
    if (adapter == null) {
      return;
    }
    for (int i = 0; i < adapter.cachedItems.size(); i++) {
      nggramApplyTopClearance(adapter.cachedItems.valueAt(i));
    }
  }

  // NGgram: the toolbar follows the scroll direction of the grid in view (past the touch slop), and shows at its top

  private int nggramScrollY = Integer.MIN_VALUE;
  private float nggramScrollTravel;
  private boolean nggramScrollingDown;

  private boolean nggramAtTop (int scrollY) {
    return scrollY <= Screen.dp(4f);
  }

  private void nggramShowTypeGroup () {
    nggramScrollTravel = 0;
    if (nggramTypeGroup != null) {
      nggramTypeGroup.setHidden(false, true);
    }
  }

  /** The grid in view is at {@code scrollY} now (the scroll positions EmojiLayout follows for the header). */
  private void nggramTrackScroll (int scrollY) {
    if (nggramTypeGroup == null) {
      return;
    }
    final int prevScrollY = nggramScrollY;
    nggramScrollY = scrollY;
    if (nggramAtTop(scrollY)) {
      nggramShowTypeGroup();
    } else if (prevScrollY != Integer.MIN_VALUE) {
      nggramApplyScrollDelta(scrollY - prevScrollY);
    }
  }

  /** NGgram: the GIF grid scrolled by {@code dy} (EmojiLayout only knows its scroll position near its top). */
  public void nggramOnScrolledBy (int dy) {
    if (ignoreMovement || scrollState != ViewPager.SCROLL_STATE_IDLE) {
      return;
    }
    nggramApplyScrollDelta(dy);
  }

  private void nggramApplyScrollDelta (int dy) {
    if (nggramTypeGroup == null || dy == 0) {
      return;
    }
    final boolean down = dy > 0;
    if (down != nggramScrollingDown) {
      nggramScrollingDown = down;
      nggramScrollTravel = 0;
    }
    nggramScrollTravel = Math.min(nggramScrollTravel + Math.abs(dy), Screen.getTouchSlop() * 4f);
    if (nggramScrollTravel >= Screen.getTouchSlop()) {
      nggramTypeGroup.setHidden(down, true);
    }
  }

  /** A new scroll position to follow from (another page or section, or after a jump): no direction yet. */
  private void nggramResetScrollTracking (int scrollY) {
    nggramScrollY = scrollY;
    nggramScrollTravel = 0;
    if (nggramAtTop(scrollY)) {
      nggramShowTypeGroup();
    }
  }

  // NGgram M3E: one owner for the switch's pill. A tap moves it once, at the tap, straight to the tapped segment, and
  // the tapped type stays the target (nggramPendingType) until the content rests there or the user takes over: until
  // then nothing the content reports (the page change, the media page's section slide and its end) can move it. A
  // tap writes Settings first, so a page built later opens on the target. Content-driven changes (Trending, a sticker
  // set, GIFs gone) move the pill once, at the start of their slide or cut. A finger dragging the pager owns it while
  // it drags (nggramDragFollow). Debug builds log every step under the tag NggramSwitch.

  private static final int NGGRAM_TYPE_EMOJI = com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.TYPE_EMOJI;
  private static final int NGGRAM_TYPE_STICKERS = com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.TYPE_STICKERS;
  private static final int NGGRAM_TYPE_GIFS = com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.TYPE_GIFS;

  private int nggramPendingType = -1;
  private boolean nggramDragFollow, nggramResetOnIdle, nggramDocked;

  private static void nggramLog (String s) {
    if (org.thunderdog.challegram.BuildConfig.DEBUG) {
      android.util.Log.d("NggramSwitch", s);
    }
  }

  private static @EmojiMediaType int nggramMediaTypeOf (int type) {
    return type == NGGRAM_TYPE_EMOJI ? EmojiMediaType.EMOJI : type == NGGRAM_TYPE_GIFS ? EmojiMediaType.GIF : EmojiMediaType.STICKER;
  }

  /** NGgram: the media page, once it has its view and a section (null while it is not built). */
  private @Nullable EmojiMediaListController nggramMedia () {
    ViewController<?> c = adapter != null ? adapter.getCachedItem(1) : null;
    return c instanceof EmojiMediaListController && ((EmojiMediaListController) c).nggramIsReady() ? (EmojiMediaListController) c : null;
  }

  /** NGgram: Stickers or GIFs: where the media page is or is going (Settings, which it opens on, before it exists). */
  private int nggramMediaPageType () {
    EmojiMediaListController m = nggramMedia();
    int section = m != null ? m.getMediaSection() : Settings.instance().getEmojiMediaSection();
    return section == EmojiMediaType.GIF ? NGGRAM_TYPE_GIFS : NGGRAM_TYPE_STICKERS;
  }

  /** NGgram: the type the content shows, from destinations only (the pager's target page, the section slide's end). */
  private int nggramContentType () {
    return pager.getCurrentItem() == 0 ? NGGRAM_TYPE_EMOJI : nggramMediaPageType();
  }

  /** NGgram: the pill follows the content, unless a tap or a finger owns it. */
  private void nggramUpdateTypeGroup (boolean animated) {
    if (nggramTypeGroup == null || pager == null || adapter == null) {
      return;
    }
    if (nggramPendingType != -1 || nggramDragFollow) {
      nggramLog("content ignored: pending " + nggramPendingType);
      return;
    }
    nggramTypeGroup.setSelectedType(nggramContentType(), animated);
  }

  private void nggramResetTypeGroup () {
    nggramPendingType = -1;
    nggramDragFollow = false;
    if (nggramTypeGroup != null && pager != null && adapter != null) {
      nggramTypeGroup.setSelectedType(nggramContentType(), false);
    }
  }

  private void nggramClearPending (String why) {
    if (nggramPendingType != -1) {
      nggramLog("pending " + nggramPendingType + " cleared: " + why);
      nggramPendingType = -1;
    }
  }

  public boolean nggramHasTypeGroup () {
    return nggramTypeGroup != null;
  }

  private static boolean nggramAnimationsOn () {
    return !Settings.instance().needReduceMotion() && (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O || android.animation.ValueAnimator.areAnimatorsEnabled());
  }

  /** NGgram: the media page is on screen and at rest, so a section change there can slide. */
  public boolean nggramMediaPageIdleOnScreen () {
    return pager != null && pager.getCurrentItem() == 1 && scrollState == ViewPager.SCROLL_STATE_IDLE && Math.abs(currentPageFactor - 1f) < .001f && nggramAnimationsOn();
  }

  /** NGgram: how much of the grids' top clearance the switch covers right now (less while it hides). */
  public int nggramVisibleClearance () {
    final int clearance = nggramGridTopClearance();
    return clearance == 0 ? 0 : Math.round(clearance * (1f - nggramTypeGroup.getHideFraction()));
  }

  /** NGgram: where the section tabs look for the grid's current section: below the tabs' middle and the switch. */
  public int nggramSectionProbe () {
    return getHeaderSize() / 2 + nggramVisibleClearance();
  }

  // NGgram: Swipe between emoji categories (Message box and sending, com.dpkydv.nggram.chats.NggramEmojiCategorySwipe on the
  // emoji page's grid). It acts only with the emoji page at rest on screen and its grid showing (not Trending).

  /** NGgram: the category tabs have icons for the custom emoji packs (Premium's row), so a swipe steps into them. */
  public boolean nggramPackTabsShown () {
    return emojiHeaderView != null && emojiHeaderView.nggramIsPremium();
  }

  public boolean nggramCanSwipeEmojiCategories () {
    if (animatedEmojiOnly || pager == null || adapter == null || !com.dpkydv.nggram.NggramSettings.instance().emojiCategorySwipe()) {
      return false;
    }
    if (pager.getCurrentItem() != 0 || scrollState != ViewPager.SCROLL_STATE_IDLE || currentPageFactor != 0f) {
      return false;
    }
    final ViewController<?> c = adapter.getCachedItem(0);
    return c instanceof EmojiListController && ((EmojiListController) c).nggramCanSwipeCategories();
  }

  /**
   * NGgram: a swipe toward the previous emoji category starting at ({@code x}, {@code y}), in this layout, is the grid's
   * and not the back swipe's: there is such a category, and it starts on the grid (below the tabs and the switch),
   * away from the screen's left edge, where the back swipe still starts. The chat asks before it lets a back swipe
   * start on the emoji panel.
   */
  public boolean nggramCategorySwipeTakesBackSwipe (float x, float y) {
    if (x <= Screen.dp(com.dpkydv.nggram.chats.NggramEmojiCategorySwipe.BACK_EDGE_DP) || y < getHeaderBottom() - Screen.dp(12f) || !nggramCanSwipeEmojiCategories()) {
      return false;
    }
    final ViewController<?> c = adapter.getCachedItem(0);
    return c instanceof EmojiListController && ((EmojiListController) c).nggramHasEmojiCategory(-1);
  }

  /** NGgram: a category swipe jumps: as a tap on the category's icon (the switch's row comes back, the chat's action). */
  public void nggramOnEmojiCategorySwiped () {
    final int prevSection = getCurrentEmojiSection();
    if (nggramTypeGroup != null) {
      nggramClearPending("category swipe");
      nggramShowTypeGroup();
    }
    if (headerHideFactor != 0f) {
      // NGgram: the tabs come back with the jump (it ignores the grid's movement), so the lit category shows and the
      // title lands under them, not under a gap where the hidden tabs were
      moveHeaderImpl(0f, true);
    }
    if (listener != null) {
      listener.onSectionSwitched(this, EmojiMediaType.EMOJI, prevSection);
    }
  }

  /**
   * NGgram: a swipe past the last emoji category that the pager sat out (NggramEmojiCategorySwipe): Stickers or GIFs,
   * as the row's switch opens them. False where there is no such page.
   */
  public boolean nggramSwipeToMediaPage () {
    if (!allowMedia || animatedEmojiOnly || pager == null || adapter == null || adapter.getCount() < 2 || pager.getCurrentItem() != 0 || scrollState != ViewPager.SCROLL_STATE_IDLE) {
      return false;
    }
    final int prevSection = getCurrentEmojiSection();
    if (nggramTypeGroup != null) {
      nggramClearPending("category swipe");
    }
    pager.setCurrentItem(1, true);
    if (listener != null) {
      listener.onSectionSwitched(this, getCurrentMediaEmojiSection(), prevSection);
    }
    return true;
  }

  /**
   * NGgram: Swipe between Stickers and GIFs, on the media page's grids (com.dpkydv.nggram.chats.NggramEmojiCategorySwipe
   * with GIFs as the stickers grid's next category and Stickers as the GIF grid's previous one). It switches as a tap on
   * the switch does. A swipe from Stickers toward Emoji stays the pager's. Only with the media page at rest on screen,
   * the switch shown, and the grid's own section showing (not Trending, not mid slide).
   */
  public com.dpkydv.nggram.chats.NggramEmojiCategorySwipe.Delegate nggramMediaSwipeDelegate (final boolean gifs) {
    return new com.dpkydv.nggram.chats.NggramEmojiCategorySwipe.Delegate() {
      @Override
      public boolean canSwipeCategories () {
        if (nggramTypeGroup == null || !allowMedia || animatedEmojiOnly || pager == null || adapter == null) {
          return false;
        }
        if (pager.getCurrentItem() != 1 || scrollState != ViewPager.SCROLL_STATE_IDLE || Math.abs(currentPageFactor - 1f) >= .001f) {
          return false;
        }
        final EmojiMediaListController media = nggramMedia();
        return media != null && media.nggramIsSectionSettled() && !media.nggramIsTrending() &&
          media.getMediaSection() == (gifs ? EmojiMediaType.GIF : EmojiMediaType.STICKER);
      }

      @Override
      public boolean hasCategory (int step) {
        return gifs ? step < 0 : step > 0;
      }

      @Override
      public void showCategory (int step) {
        nggramOnTypeSelected(gifs ? NGGRAM_TYPE_STICKERS : NGGRAM_TYPE_GIFS);
      }

      @Override
      public boolean showNextPage () {
        return false;
      }
    };
  }

  private void nggramOnTypeSelected (int type) {
    if (nggramTypeGroup == null || pager == null || adapter == null || !allowMedia) {
      return;
    }
    if (scrollState == ViewPager.SCROLL_STATE_DRAGGING) {
      return; // a finger owns the pager
    }
    final EmojiMediaListController media = nggramMedia();
    if (type == nggramTypeGroup.getSelectedType() && !nggramDragFollow) {
      if (type == NGGRAM_TYPE_STICKERS && nggramPendingType == -1 && pager.getCurrentItem() == 1 && scrollState == ViewPager.SCROLL_STATE_IDLE && media != null && media.nggramIsTrending()) {
        media.showStickers(); // back from Trending (content-driven: the pill is there already)
      }
      return;
    }
    if (type == NGGRAM_TYPE_GIFS && media != null && media.nggramGifAvailability() == 0) {
      // No saved GIFs: the GIF search, decided before anything moves
      if (listener != null) {
        listener.onSearchRequested(this, false);
      }
      return;
    }
    final int prevSection = getCurrentEmojiSection();
    final int page = type == NGGRAM_TYPE_EMOJI ? 0 : 1;
    final boolean wasSettling = scrollState == ViewPager.SCROLL_STATE_SETTLING;
    nggramDragFollow = false;
    nggramPendingType = type;
    nggramLog("tap " + type + ": page " + pager.getCurrentItem() + " -> " + page + ", section " + (media != null ? media.getMediaSection() : -1));
    Settings.instance().setEmojiPosition(page);
    if (page == 1) {
      Settings.instance().setEmojiMediaSection(nggramMediaTypeOf(type));
    }
    nggramTypeGroup.setSelectedType(type, true); // the only pill move of this tap
    if (page == 1 && media != null) {
      media.nggramShowSection(nggramMediaTypeOf(type), !nggramMediaPageIdleOnScreen());
    }
    if (pager.getCurrentItem() != page) {
      pager.setCurrentItem(page, true);
    }
    if (wasSettling) {
      nggramRearmAffectHeight(page);
    }
    if (listener != null) {
      listener.onSectionSwitched(this, nggramMediaTypeOf(type), prevSection);
    }
    nggramShowTypeGroup();
    nggramCheckPendingSettled(false);
  }

  /** NGgram: the tapped type stops being the target once the content rests on it (or the pager rests elsewhere). */
  private void nggramCheckPendingSettled (boolean pagerIdle) {
    if (nggramTypeGroup == null || nggramPendingType == -1 || scrollState != ViewPager.SCROLL_STATE_IDLE) {
      return;
    }
    final int page = nggramPendingType == NGGRAM_TYPE_EMOJI ? 0 : 1;
    if (pager.getCurrentItem() != page) {
      if (pagerIdle) {
        nggramClearPending("pager rests elsewhere");
        nggramUpdateTypeGroup(true);
      }
      return;
    }
    if (page == 1) {
      EmojiMediaListController m = nggramMedia();
      if (m == null || !m.nggramIsSectionSettled()) {
        return;
      }
    }
    nggramClearPending("settled");
    nggramUpdateTypeGroup(true); // moves the pill only if the content ended elsewhere (GIFs that arrived empty)
  }

  /** NGgram: the tabs follow the grid the pager now goes to, from where they are (a retarget mid-settle). */
  private void nggramRearmAffectHeight (int targetPage) {
    if (!affectHeight) {
      return;
    }
    final float remaining = Math.abs(targetPage - currentPageFactor);
    if (remaining < .01f) {
      return;
    }
    fromHeightHideFactor = headerHideFactor;
    fromPageFactor = currentPageFactor;
    heightFactorDiff = (getDesiredPageFactor(targetPage) - headerHideFactor) / remaining;
  }

  /**
   * NGgram: the media page starts showing {@code nextType} (a slide, or a cut). A content-driven change moves the
   * pill now, with the content; on screen the tabs come back with a slide to a grid at its top (no snap at its end),
   * and a cut resets the scroll state now or once the pager rests.
   */
  public void nggramOnMediaSectionMoving (@EmojiMediaType int nextType, int nextScrollY, boolean slide) {
    if (nggramTypeGroup == null || pager == null) {
      return;
    }
    nggramLog((slide ? "slide" : "cut") + " to " + nextType + (nggramPendingType != -1 ? " (tap pending)" : ""));
    if (nggramPendingType == -1) {
      nggramUpdateTypeGroup(true);
    }
    if (pager.getCurrentItem() != 1) {
      return; // off screen: onPageSelected does the button and the scroll state
    }
    if (slide) {
      if (scrollState == ViewPager.SCROLL_STATE_IDLE && headerHideFactor > 0f && nextScrollY - headerHideFactor * getHeaderSize() < 0) {
        if (hideAnimator == null) {
          hideAnimator = new FactorAnimator(HIDE_ANIMATOR, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 210L, headerHideFactor);
        } else {
          hideAnimator.forceFactor(headerHideFactor);
        }
        com.dpkydv.nggram.appearance.NggramAppMotion.use(hideAnimator, com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, true);
        hideAnimator.animateTo(0f);
      }
    } else if (scrollState == ViewPager.SCROLL_STATE_IDLE) {
      resetScrollState(false);
    } else {
      nggramResetOnIdle = true;
      nggramRearmAffectHeight(1);
    }
  }

  /** NGgram: the end of a media section slide reports the switch, unless a tap did (one report per tap). */
  public boolean nggramShouldReportSectionSwitch () {
    return nggramTypeGroup == null || nggramPendingType == -1;
  }

  /** NGgram: a media section slide is over (it ended or turned back). */
  public void nggramOnMediaSectionSettled () {
    if (nggramTypeGroup == null) {
      return;
    }
    if (nggramPendingType != -1) {
      nggramCheckPendingSettled(false);
    } else {
      nggramUpdateTypeGroup(true);
    }
  }

  /** NGgram: the saved GIFs loaded empty: a GIFs tap still waiting opens the GIF search instead. */
  public void nggramOnGifsUnavailable () {
    if (nggramTypeGroup != null && nggramPendingType == NGGRAM_TYPE_GIFS) {
      nggramClearPending("no GIFs");
      if (listener != null) {
        listener.onSearchRequested(this, false);
      }
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if (nggramTypeGroup != null) {
      nggramResetTypeGroup(); // NGgram: no tap outlives the panel
    }
  }

  // NGgram M3E: on a panel 600dp or wider (the inner screen without two panes, a landscape cover) the switch docks in
  // the tab row, at its end, where a short panel cannot spare a band: a 168dp zone over the tab row (raised past it,
  // filled with its surface, so the media strip slides in under it), the tab strips ending 168dp short of the edge, and
  // the grids at their usual top. Narrower panels have the row under the tabs. Laid out from onMeasure, before the
  // children measure: only the layout params' fields change (no setLayoutParams during a measure pass).

  private void nggramUpdatePlacement (int width) {
    if (nggramTypeGroup == null || width <= 0) {
      return;
    }
    final boolean docked = width >= Screen.dp(com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.DOCKED_MIN_PANEL_DP);
    final boolean rtl = Lang.rtl();
    final int headerSize = getHeaderSize();
    final int zoneWidth = Screen.dp(com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.DOCKED_ZONE_WIDTH_DP);
    final FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) nggramTypeGroup.getLayoutParams();
    if (docked) {
      params.width = zoneWidth;
      params.height = headerSize;
      params.gravity = Gravity.TOP | (rtl ? Gravity.LEFT : Gravity.RIGHT);
      params.topMargin = 0;
    } else {
      params.width = ViewGroup.LayoutParams.MATCH_PARENT;
      params.height = Screen.dp(com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.ROW_HEIGHT_DP) + Screen.dp(1f); // tucked 1dp under the tabs
      params.gravity = Gravity.TOP;
      params.topMargin = headerSize - Screen.dp(1f);
    }
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      // Docked: above the tab row (no outline, so no shadow); the row: under it, so it hides behind the tabs
      nggramTypeGroup.setTranslationZ(docked ? headerView.getTranslationZ() + Screen.dp(1f) : 0f);
    }
    final int inset = docked && nggramTypeGroup.getVisibility() == VISIBLE ? zoneWidth : 0;
    boolean insetChanged = nggramSetStripInset(emojiHeaderView, inset, rtl);
    insetChanged |= nggramSetStripInset(mediaSectionsView, inset, rtl);
    if (insetChanged) {
      headerView.forceLayout();
      nggramPositionsStale = true;
    }
    if (docked != nggramDocked) {
      nggramDocked = docked;
      nggramTypeGroup.setPlacement(docked ? com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.PLACEMENT_DOCKED : com.dpkydv.nggram.appearance.NggramW2EmojiTypeGroup.PLACEMENT_ROW);
      post(this::nggramApplyGridInsets); // the grids' top clearance (none docked), outside the measure pass
    }
  }

  /** The tab strips' slide offsets (their measured widths) are stale once their margins changed. */
  private boolean nggramPositionsStale;

  private static boolean nggramSetStripInset (@Nullable View strip, int inset, boolean rtl) {
    if (strip == null || !(strip.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) {
      return false;
    }
    final ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) strip.getLayoutParams();
    final int left = rtl ? inset : 0, right = rtl ? 0 : inset;
    if (params.leftMargin == left && params.rightMargin == right) {
      return false;
    }
    params.leftMargin = left;
    params.rightMargin = right;
    strip.forceLayout();
    return true;
  }

  private void nggramShowTypeTooltip (int type, @NonNull android.graphics.Rect bounds) {
    if (nggramTypeGroup == null || parentController == null) {
      return;
    }
    final int labelRes = type == NGGRAM_TYPE_EMOJI ? R.string.NggramW2EmojiTypeEmoji : type == NGGRAM_TYPE_GIFS ? R.string.GIFs : R.string.Stickers;
    final android.graphics.Rect target = new android.graphics.Rect(bounds);
    UI.getContext(getContext()).tooltipManager().builder(nggramTypeGroup).locate((v, outRect) -> outRect.set(target)).show(parentController.tdlib(), labelRes).hideDelayed();
  }

  private void checkBackground () {
    nggramDockedCorners = false;
    if (!useDarkMode && !isOptimizedForDisplayMessageOptionsWindow && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive panel: surfaceContainerLow with 28dp top corners, the header clipped to them
      com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable panel = new com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable(0, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_NONE, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_NONE);
      panel.setColorRole(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_LOW);
      panel.setCorners(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_XL, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_XL, 0f, 0f);
      setBackground(panel);
      // Docked under the composer, the corners are not cut out (the chat would show through them) but filled with
      // the composer's color on top of the children (nggramDrawDockedCorners), so the two read as one surface
      nggramDockedCorners = nggramDockedRole >= 0;
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        setClipToOutline(!nggramDockedCorners);
      }
      if (themeProvider != null && !nggramThemeListener) {
        nggramThemeListener = true;
        themeProvider.addThemeInvalidateListener(this);
      }
      return;
    } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP && getClipToOutline()) {
      setClipToOutline(false);
    }
    if (useDarkMode) {
      setBackgroundColor(Theme.getColor(ColorId.chatKeyboard, ThemeId.NIGHT_BLACK));
    } else {
      ViewSupport.setThemedBackground(this, isOptimizedForDisplayMessageOptionsWindow ? ColorId.filling : ColorId.chatKeyboard, themeProvider);
    }
  }

  // NGgram M3E: the panel docked right under the chat composer. Its 28dp top corners used to be cut out of the view,
  // so each one showed a wedge of the chat behind the panel under the full-width composer bar. Docked, the wedges
  // are filled with the composer's own color role instead (drawn over the children, which they clip like the
  // outline did), so the composer and the emoji / sticker / GIF panel read as one surface in light, dark and pure
  // black, also while the panel opens, closes or gives way to the keyboard (the wedges move with the panel).

  private int nggramDockedRole = -1;
  private boolean nggramDockedCorners;
  private @Nullable android.graphics.Path nggramCornerPath;
  private @Nullable android.graphics.Paint nggramCornerPaint;
  private @Nullable android.graphics.RectF nggramCornerOval;
  private int nggramCornerWidth = -1;
  private float nggramCornerRadius = -1f;

  /** The panel sits right under a bar filled with {@code colorRole} (an NggramExpressive role), or -1 for none. */
  public void nggramSetDockedUnder (int colorRole) {
    if (this.nggramDockedRole != colorRole) {
      this.nggramDockedRole = colorRole;
      if (headerView != null) {
        checkBackground();
      }
      invalidate();
    }
  }

  @Override
  protected void dispatchDraw (android.graphics.Canvas c) {
    super.dispatchDraw(c);
    if (nggramDockedCorners) {
      nggramDrawDockedCorners(c);
    }
  }

  private void nggramDrawDockedCorners (android.graphics.Canvas c) {
    final int width = getWidth();
    final float radius = Math.min(Screen.dpf(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_XL), width / 2f);
    if (width <= 0 || radius <= 0f) {
      return;
    }
    if (nggramCornerPath == null || nggramCornerPaint == null || nggramCornerOval == null) {
      nggramCornerPath = new android.graphics.Path();
      nggramCornerPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
      nggramCornerOval = new android.graphics.RectF();
      nggramCornerWidth = -1;
    }
    if (nggramCornerWidth != width || nggramCornerRadius != radius) {
      // Rebuilt on size changes only: the two corner wedges outside the 28dp arcs
      nggramCornerWidth = width;
      nggramCornerRadius = radius;
      final android.graphics.Path path = nggramCornerPath;
      final android.graphics.RectF oval = nggramCornerOval;
      path.rewind();
      path.moveTo(0f, 0f);
      path.lineTo(radius, 0f);
      oval.set(0f, 0f, radius * 2f, radius * 2f);
      path.arcTo(oval, 270f, -90f, false);
      path.close();
      path.moveTo(width, 0f);
      path.lineTo(width - radius, 0f);
      oval.set(width - radius * 2f, 0f, width, radius * 2f);
      path.arcTo(oval, 270f, 90f, false);
      path.close();
    }
    nggramCornerPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.color(nggramDockedRole));
    c.drawPath(nggramCornerPath, nggramCornerPaint);
  }

  public void setAllowPremiumFeatures (boolean allowPremiumFeatures) {
    this.allowPremiumFeatures = allowPremiumFeatures;
    checkAllowPremiumFeatures();
  }

  private void checkAllowPremiumFeatures () {
    if (emojiHeaderView != null && parentController != null) {
      emojiHeaderView.setIsPremium((allowPremiumFeatures || parentController.tdlib().hasPremium()) && !classicEmojiOnly, false);
    }
  }

  public void onTextChanged (CharSequence charSequence) {
    if (nggramBackspaceInHeader) {
      // NGgram: the category row's backspace key, whatever the page (it slides away with the emoji tabs)
      if (emojiHeaderView != null) {
        emojiHeaderView.nggramSetBackspaceVisible(charSequence.length() > 0, getVisibility() == View.VISIBLE);
      }
      return;
    }
    if (pager.getCurrentItem() == 0) {
      setCircleVisible(charSequence.length() > 0, true, R.drawable.baseline_backspace_24, -Screen.dp(BACKSPACE_OFFSET));
    }
  }

  private static final float BACKSPACE_OFFSET = 1.5f;

  private static final int CIRCLE_ANIMATOR = 1;
  private FactorAnimator circleAnimator;

  private boolean isCircleButtonVisible = true;
  private float circleFactor = 1f;

  private void setCircleVisible (boolean isVisible, boolean animated, @DrawableRes int resourceIfNotVisible, int offsetLeft) {
    if (this.isCircleButtonVisible != isVisible) {
      if (isVisible && resourceIfNotVisible != 0) {
        circleButton.setIcon(resourceIfNotVisible, offsetLeft);
      }
      this.isCircleButtonVisible = isVisible;
      setCircleFactor(isVisible ? 1f : 0f, animated);
    }
  }

  public void setCircleVisible (boolean isVisible, boolean isSearch) {
    if (!isSearch && isVisible && nggramBackspaceInHeader) {
      return; // NGgram: no backspace circle with Expressive design (the category row has the key)
    }
    if (!isSearch || !noInlineSearch) {
      setCircleVisible(isVisible, true, isSearch ? R.drawable.baseline_search_24 : R.drawable.baseline_backspace_24, isSearch ? 0 : -Screen.dp(BACKSPACE_OFFSET));
    }
  }

  private boolean isOptimizedForDisplayMessageOptionsWindow;

  public void optimizeForDisplayMessageOptionsWindow (boolean needOptimize) {
    isOptimizedForDisplayMessageOptionsWindow = needOptimize;
    optimizeForDisplayTextFormattingLayout(needOptimize);
    checkBackground();
    nggramClearPending("message options"); // NGgram
    nggramApplyGridInsets(); // NGgram: no floating toolbar there, so no top clearance
  }

  public void optimizeForDisplayTextFormattingLayout (boolean needOptimize) {
    int visibility = needOptimize ? GONE : VISIBLE;
    if (headerView != null) headerView.setVisibility(needOptimize ? INVISIBLE : VISIBLE);
    if (shadowView != null) shadowView.setVisibility(visibility);
    if (pager != null) pager.setVisibility(visibility);
    if (circleButton != null) circleButton.setVisibility(visibility);
    if (nggramTypeGroup != null) nggramTypeGroup.setVisibility(allowMedia ? visibility : GONE); // NGgram
  }

  public int getCurrentItem () {
    return pager.getCurrentItem();
  }

  private void setCircleFactor (float toFactor, boolean animated) {
    if (this.circleFactor != toFactor && animated && getVisibility() == View.VISIBLE) {
      if (circleAnimator == null) {
        circleAnimator = new FactorAnimator(CIRCLE_ANIMATOR, this, AnimatorUtils.OVERSHOOT_INTERPOLATOR, 210, circleFactor);
      }

      if (toFactor == 1f && circleFactor == 0f) {
        circleAnimator.setInterpolator(AnimatorUtils.OVERSHOOT_INTERPOLATOR);
        circleAnimator.setDuration(210L);
      } else {
        circleAnimator.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
        circleAnimator.setDuration(100L);
      }

      circleAnimator.animateTo(toFactor);
    } else {
      if (circleAnimator != null) {
        circleAnimator.forceFactor(toFactor);
      }
      setCircleFactor(toFactor);
    }
  }

  private static final float MIN_SCALE = .6f;

  private void setCircleFactor (float factor) {
    if (this.circleFactor != factor) {
      this.circleFactor = factor;
      updateCircleStyles();
    }
  }

  private void updateCircleStyles () {
    if (circleButton != null) {
      float factor = circleFactor;
      final float scale = MIN_SCALE + (1f - MIN_SCALE) * factor;
      final float alpha = Math.min(1f, Math.max(0f, factor));
      circleButton.setAlpha(alpha);
      circleButton.setScaleX(scale);
      circleButton.setScaleY(scale);
    }
  }

  public void setShowRecents (boolean showRecents) {
    mediaSectionsView.setShowRecents(showRecents);
  }

  public void setShowFavorite (boolean showFavorite) {
    mediaSectionsView.setShowFavorite(showFavorite);
  }

  public void setStickerSets (ArrayList<TGStickerSetInfo> stickers, boolean showFavorite, boolean showRecents) {
    setStickerSets(stickers, showFavorite, showRecents, false, false);
  }

  public void setStickerSets (ArrayList<TGStickerSetInfo> stickers, boolean showFavorite, boolean showRecents, boolean showTrending, boolean isFound) {
    mediaSectionsView.setStickerSets(stickers, showFavorite, showRecents, showTrending, isFound);
  }

  public void setEmojiPacks (ArrayList<TGStickerSetInfo> stickers) {
    if (emojiHeaderView != null) {
      emojiHeaderView.setStickerSets(stickers);
    }
  }

  public void invalidateStickerSets () {
    mediaSectionsView.invalidateStickerSets();
  }

  private void scrollToStickerSet (@NonNull TGStickerSetInfo stickerSet) {
    if (animatedEmojiOnly) {
      ViewController<?> c = adapter.getCachedItem(0);
      if (c != null) {
        ((EmojiStatusListController) c).showStickerSet(stickerSet);
      }
      return;
    }

    if (stickerSet.isEmoji()) {
      ViewController<?> c = adapter.getCachedItem(0);
      if (c != null) {
        ((EmojiListController) c).showStickerSet(stickerSet);
      }
      return;

    }

    ViewController<?> c = adapter.getCachedItem(1);
    if (c != null) {
      ((EmojiMediaListController) c).showStickerSet(stickerSet);
    }
  }

  private void scrollToEmojiSection (int sectionIndex) {
    ViewController<?> c = adapter.getCachedItem(0);
    if (c != null && !animatedEmojiOnly) {
      ((EmojiListController) c).showEmojiSection(sectionIndex);
    }
  }

  public boolean setEmojiStatus (View view, TGStickerObj sticker, long expirationDate) {
    return listener != null && listener.onSetEmojiStatus(view, sticker, new TdApi.EmojiStatus(new TdApi.EmojiStatusTypeCustomEmoji(sticker.getCustomEmojiId()), (int) expirationDate));
  }

  public boolean sendSticker (View view, TGStickerObj sticker, TdApi.MessageSendOptions sendOptions) {
    if (listener != null && listener.onSendSticker(view, sticker, sendOptions)) {
      final boolean nggramNoPack = sticker.getSticker() != null && com.dpkydv.nggram.chats.NggramStickerNoPack.applies(sticker.getSticker()); // NGgram: its pack doesn't move then
      if (!sticker.isCustomEmoji() && !nggramNoPack && sendOptions != null && sendOptions.updateOrderOfInstalledStickerSets) {
        ViewController<?> c = adapter.getCachedItem(1);
        if (c != null) {
          ((EmojiMediaListController) c).expectReorder(sticker);
        }
      }
      return true;
    }
    return false;
  }

  public void onEnterCustomEmoji (TGStickerObj sticker) {
    if (!sticker.isRecent()) {
      Emoji.instance().saveRecentCustomEmoji(sticker.getCustomEmojiId());
    }
    if (listener != null) {
      listener.onEnterCustomEmoji(sticker);
    }
  }

  public long findOutputChatId () {
    return listener != null ? listener.getOutputChatId() : 0;
  }

  public boolean sendGif (View view, TdApi.Animation animation) {
    return listener != null && listener.onSendGIF(view, animation);
  }

  public boolean onEmojiHeaderLongClick (View v) {
    int viewId = v.getId();

    if (v instanceof StickerSectionView) {
      if (emojiHeaderView != null && emojiHeaderView.nggramStartDrag(v)) {
        return true; // NGgram: picked up; letting go without moving removes it as before
      }
      StickerSectionView sectionView = (StickerSectionView) v;
      TGStickerSetInfo info = sectionView.getStickerSet();
      removeStickerSet(info);
      return true;
    } else if (viewId == R.id.btn_section) {
      EmojiSection section = ((EmojiSectionView) v).getSection();

      if (section.index == 0 && Emoji.instance().canClearRecents()) {
        clearRecentEmoji();
        return true;
      }
    }
    return false;
  }

  @Override
  public void onClick (View v) {
    if (scrollState != ViewPager.SCROLL_STATE_IDLE) {
      return;
    }

    final int viewId = v.getId();
    if (nggramTypeGroup != null && (viewId == R.id.btn_section || viewId == R.id.btn_stickerSet)) {
      nggramClearPending("header"); // NGgram: the user takes over from a switch tap
      nggramShowTypeGroup();
    }
    if (viewId == R.id.btn_stickerSet) {
      TGStickerSetInfo info = ((StickerSectionView) v).getStickerSet();

      if (info != null) {
        scrollToStickerSet(info);
      }
    } else if (viewId == R.id.btn_circle) {
      switch (pager.getCurrentItem()) {
        case 0: {
          if (listener != null) {
            listener.onDeleteEmoji();
          }
          break;
        }
        case 1: {
          if (listener != null) {
            // NGgram: the sticker page searches stickers (its own search), the GIF page GIFs
            listener.onSearchRequested(this, getCurrentEmojiSection() == org.thunderdog.challegram.telegram.EmojiMediaType.STICKER);
          }
          break;
        }
      }
    } else if (viewId == R.id.btn_section) {
      EmojiSection section = ((EmojiSectionView) v).getSection();

      int prevSection = getCurrentEmojiSection();
      int newSection = -1;

      if (animatedEmojiOnly) {
        ViewController<?> c = adapter.getCachedItem(0);
        if (c != null) {
          if (section.isTrending()) {
            ((EmojiStatusListController) c).scrollToTrendingStickers(true);
          } else {
            ((EmojiStatusListController) c).scrollToSystemStickers(true);
          }
        }
      } else if (section.index >= 0) {
        scrollToEmojiSection(section.index);
        newSection = EmojiMediaType.EMOJI;
      } else {
        if (section.index == EmojiSection.SECTION_EMOJI_TRENDING) {
          ViewController<?> c = adapter.getCachedItem(0);
          if (c instanceof EmojiListController) {
            ((EmojiListController) c).showTrending();
          }
        } else if (section.index == EmojiSection.SECTION_SWITCH_TO_MEDIA) {
          pager.setCurrentItem(1, true);
          newSection = getCurrentMediaEmojiSection();
        }
        int index = -(section.index) - 1;
        switch (index) {
          case 0: {
            pager.setCurrentItem(0, true);
            newSection = EmojiMediaType.EMOJI;
            break;
          }
          case 1: {
            ViewController<?> c = adapter.getCachedItem(1);
            if (c != null) {
              boolean shownGifs = ((EmojiMediaListController) c).showGIFs();
              if (!shownGifs && listener != null) {
                listener.onSearchRequested(this, false);
              }
            }
            break;
          }
          case 2: {
            ViewController<?> c = adapter.getCachedItem(1);
            if (c != null) {
              ((EmojiMediaListController) c).showHot();
            }
            break;
          }
          case 3: {
            ViewController<?> c = adapter.getCachedItem(1);
            if (c != null) {
              ((EmojiMediaListController) c).showSystemStickers();
            }
            break;
          }
        }
      }

      if (listener != null && newSection != -1) {
        listener.onSectionSwitched(this, newSection, prevSection);
      }
    }
  }

  private float headerHideFactor;
  private float headerOffset;

  public float getHeaderHideFactor () {
    return headerHideFactor;
  }

  public void setHeaderOffset (float offset) {
    setHeaderHideFactor (headerHideFactor, offset);
  }

  public void setHeaderHideFactor (float factor) {
    setHeaderHideFactor(factor, headerOffset);
  }

  public void setHeaderHideFactor (float factor, float offset) {
    if (animatedEmojiOnly) {
      factor = 0f;
    }

    if (this.headerHideFactor != factor || headerOffset != offset) {
      this.headerHideFactor = factor;
      this.headerOffset = offset;
      float y = ((float) -getHeaderSize()) * headerHideFactor;
      headerView.setTranslationY(y + offset);
      shadowView.setTranslationY(y + offset);
      float alpha = 1f - AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(Math.max(0f, Math.min(1f, factor / .5f)));
      if (emojiHeaderView != null) {
        emojiHeaderView.setAlpha(alpha);
      }
      if (mediaSectionsView != null) {
        mediaSectionsView.setAlpha(alpha);
      }
      if (nggramTypeGroup != null) {
        nggramTypeGroup.setFollowY(y + offset); // NGgram: stays under the section tabs as they slide up
        nggramTypeGroup.setFollowAlpha(alpha); // NGgram: docked in the tab row, it fades with the tabs
      }
    }
  }

  public int getHeaderBottom () {
    int bottom = (int) (getHeaderSize() * (1f - headerHideFactor)) + Screen.dp(12f);
    if (nggramTypeGroup != null && nggramTypeGroup.getVisibility() == VISIBLE) {
      bottom = Math.max(bottom, nggramTypeGroup.visibleBottom() + Screen.dp(12f)); // NGgram: under the switch too
    }
    return bottom;
  }

  private void showOrHideHeader () {
    if (headerHideFactor != 0f && headerHideFactor != 1f) {
      float hideFactor = headerHideFactor > .25f && lastY - getHeaderSize() > 0 ? 1f : 0f;
      moveHeaderImpl(hideFactor, true);
    }
  }

  private void moveHeaderImpl (float factor, boolean animated) {
    if (factor == 1f) {
      lastHeaderVisibleY = Math.max(0, lastY - getHeaderSize());
    } else  {
      lastHeaderVisibleY = lastDesiredHeaderVisibleY = lastY;
    }
    setHeaderHideFactor(factor, animated);
  }

  private static final int HIDE_ANIMATOR = 0;
  private FactorAnimator hideAnimator;

  public void setHeaderHideFactor (float factor, boolean animated) {
    if (animated) {
      if (hideAnimator == null) {
        hideAnimator = new FactorAnimator(HIDE_ANIMATOR, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 210L, headerHideFactor);
      }
      if (nggramTypeGroup != null) {
        // NGgram M3E: every slide of the tabs on the same curve (nggramOnMediaSectionMoving uses this animator too)
        com.dpkydv.nggram.appearance.NggramAppMotion.use(hideAnimator, com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, true);
      }
      hideAnimator.animateTo(factor);
    } else {
      if (hideAnimator != null) {
        hideAnimator.forceFactor(factor);
      }
      setHeaderHideFactor(factor);
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case HIDE_ANIMATOR: {
        setHeaderHideFactor(factor);
        break;
      }
      case CIRCLE_ANIMATOR: {
        setCircleFactor(factor);
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  private int lastY;
  private int lastHeaderVisibleY;
  private int lastDesiredHeaderVisibleY;
  private boolean ignoreMovement;

  private void resetScrollingCache (int scrollY, boolean silent) {
    nggramResetScrollTracking(scrollY); // NGgram
    lastY = scrollY;
    int headerOffset = (int) (headerHideFactor * (float) getHeaderSize());
    lastHeaderVisibleY = lastDesiredHeaderVisibleY = Math.max(0, scrollY - headerOffset);
    if (scrollY - headerOffset < 0) {
      setHeaderHideFactor(0f);
    }
  }

  private boolean ignoreFirstScrollEvent;

  public boolean isWatchingMovements () {
    return !ignoreMovement;
  }

  public void setIgnoreMovement (boolean ignoreMovement) {
    if (this.ignoreMovement != ignoreMovement) {
      this.ignoreMovement = ignoreMovement;

      if (ignoreMovement) {
        ignoreFirstScrollEvent = true;
      } else {
        resetScrollState(false);
      }
    }
  }

  public void moveHeaderFull (int y) {
    if (ignoreFirstScrollEvent) {
      resetScrollState(false);
      ignoreFirstScrollEvent = false;
      return;
    }
    if (ignoreMovement || scrollState != ViewPager.SCROLL_STATE_IDLE) {
      return;
    }
    if (nggramAtTop(y)) {
      nggramShowTypeGroup(); // NGgram: the GIF grid's direction comes from nggramOnScrolledBy
    }
    nggramScrollY = y;
    lastHeaderVisibleY = 0;
    lastY = y;
    setHeaderHideFactor(Math.min(1f, Math.max(0f, (float) y / (float) getHeaderSize())), false);
    setCircleVisible(headerHideFactor == 0f, true);
  }

  private void moveHeaderImpl (int y) {
    lastY = y;
    if (ignoreFirstScrollEvent) {
      resetScrollState(false);
      ignoreFirstScrollEvent = false;
      return;
    }
    if (ignoreMovement || scrollState != ViewPager.SCROLL_STATE_IDLE) {
      return;
    }
    nggramTrackScroll(y); // NGgram: the floating toolbar

    float hideFactor = Math.max(0f, Math.min(1f, (float) (y - lastHeaderVisibleY) / (float) getHeaderSize()));

    if (hideFactor == 1f) {
      lastDesiredHeaderVisibleY = Math.max(0, y - getHeaderSize());
    } else if (hideFactor == 0f) {
      lastHeaderVisibleY = lastDesiredHeaderVisibleY = y;
    }
    setHeaderHideFactor(hideFactor, false);
  }

  public void applyHeaderVisibleY () {
    lastHeaderVisibleY = lastDesiredHeaderVisibleY;
  }

  private boolean isScrolling;

  public void setIsScrolling (boolean isScrolling) {
    if (this.isScrolling != isScrolling) {
      this.isScrolling = isScrolling;

      if (!isScrolling) {
        applyHeaderVisibleY();
        showOrHideHeader();
      }
    }
  }

  public void putCachedItem (ViewController<?> c, int position) {
    adapter.cachedItems.put(position, c);
  }

  private static class Adapter extends PagerAdapter {
    private final ViewController<?> context;
    private final EmojiLayout parent;
    private final SparseArrayCompat<ViewController<?>> cachedItems;
    private boolean allowMedia;
    private final ViewController<?> themeProvider;

    public Adapter (ViewController<?> context, EmojiLayout parent, boolean allowMedia, @Nullable ViewController<?> themeProvider) {
      this.context = context;
      this.parent = parent;
      this.cachedItems = new SparseArrayCompat<>(2);
      this.themeProvider = themeProvider;
      this.allowMedia = allowMedia;
    }

    public @Nullable ViewController<?> getCachedItem (int position) {
      return cachedItems.get(position);
    }

    public void updateCachedItemsSpanCounts () {
      for (int i = 0; i < cachedItems.size(); i++) {
        ViewController<?> c = cachedItems.valueAt(i);
        final int controllerId = c.getId();
        if (controllerId == R.id.controller_emoji) {
          ((EmojiListController) c).checkSpanCount();
        } else if (controllerId == R.id.controller_emojiMedia) {
          ((EmojiMediaListController) c).checkSpanCount();
        } else if (controllerId == R.id.controller_emojiCustom) {
          ((EmojiStatusListController) c).checkSpanCount();
        }
      }
      parent.resetScrollState(false);
    }

    public void invalidateCachedItems () {
      for (int i = 0; i < cachedItems.size(); i++) {
        ViewController<?> c = cachedItems.valueAt(i);
        if (c.getId() == R.id.controller_emoji) {
          ((EmojiListController) c).invalidateItems();
        }
      }
    }

    public void destroyCachedItems () {
      final int count = cachedItems.size();
      for (int i = 0; i < count; i++) {
        cachedItems.valueAt(i).destroy();
      }
      cachedItems.clear();
    }

    @Override
    public int getCount () {
      return allowMedia ? 2 : 1;
    }

    @Override
    public void destroyItem (ViewGroup container, int position, @NonNull Object object) {
      container.removeView(((ViewController<?>) object).getValue());
    }

    @Override
    public Object instantiateItem (@NonNull ViewGroup container, int position) {
      ViewController<?> c = cachedItems.get(position);
      if (c == null) {
        if (position == 0) {
          if (parent.animatedEmojiOnly) {
            EmojiStatusListController mediaListController = new EmojiStatusListController(context.context(), context.tdlib());
            mediaListController.setArguments(parent);
            c = mediaListController;
          } else {
            EmojiListController emojiListController = new EmojiListController(context.context(), context.tdlib(), parent.classicEmojiOnly);
            emojiListController.setArguments(parent);
            c = emojiListController;
          }
        } else if (position == 1) {
          EmojiMediaListController mediaListController = new EmojiMediaListController(context.context(), context.tdlib());
          mediaListController.setArguments(parent);
          c = mediaListController;
        } else {
          throw new RuntimeException("position == " + position);
        }
        cachedItems.put(position, c);
        if (themeProvider != null) {
          c.bindThemeListeners(themeProvider);
        }
      }
      c.setBottomInset(parent.extraBottomInset, parent.extraBottomInsetWithoutKeyboard);
      parent.nggramApplyTopClearance(c); // NGgram: the grids start clear of the floating toolbar
      container.addView(c.getValue());
      if (position == 1 && parent.nggramTypeGroup != null) {
        parent.post(() -> parent.nggramCheckPendingSettled(false)); // NGgram: a switch tap made before the page existed
      }
      return c;
    }

    @Override
    public int getItemPosition(Object object) {
      if (object instanceof EmojiMediaListController && !allowMedia) {
        return PagerAdapter.POSITION_NONE;
      }
      return super.getItemPosition(object);
    };

    @Override
    public boolean isViewFromObject (@NonNull View view, @NonNull Object object) {
      return object instanceof ViewController && ((ViewController<?>) object).getValue() == view;
    }
  }

  private int scrollState;
  private float currentPageFactor;

  private void setCurrentPageFactor (float factor) {
    if (this.currentPageFactor != factor) {
      this.currentPageFactor = factor;
      updatePositions();
    }
  }

  private boolean hasLeftButton () {
    // NGgram: with Expressive design the backspace is the category row's key, never the circle
    return !nggramBackspaceInHeader && nggramInputHasText();
  }

  /** NGgram: the backspace key (in the circle or in the category row) has something to delete. */
  private boolean nggramInputHasText () {
    return listener != null && !listener.isEmojiInputEmpty();
  }

  /**
   * NGgram M3E: the emoji page's backspace is a key at the end of the category row (EmojiHeaderView), not this circle:
   * the circle at the grid's bottom end covered emoji (a tap on one deleted a character, a scroll that started there
   * died). Expressive design only; the classic look keeps Telegram X's circle.
   */
  private boolean nggramBackspaceInHeader;

  private boolean noInlineSearch;

  public void setNoInlineSearch () {
    noInlineSearch = true;
  }

  private boolean hasRightButton () {
    ViewController<?> c = adapter.getCachedItem(1);
    return c != null && !noInlineSearch && ((EmojiMediaListController) c).needSearchButton();
  }

  private void updatePositions () {
    float currentPageFactor = animatedEmojiOnly ? 1f : this.currentPageFactor;
    if (emojiHeaderView != null) {
      emojiHeaderView.setTranslationX((float) (emojiHeaderView.getMeasuredWidth()) * currentPageFactor * (Lang.rtl() ? 1f : -1f));
    }
    if (mediaSectionsView != null) {
      mediaSectionsView.setTranslationX(mediaSectionsView.getMeasuredWidth() * (1f - currentPageFactor) * (Lang.rtl() ? -1f : 1f));
    }
  }

  @Override
  public void onPageScrolled (int position, float positionOffset, int positionOffsetPixels) {
    positionOffset = ViewPager.clampPositionOffset(positionOffset);
    setCurrentPageFactor((float) position + positionOffset);
    if (nggramTypeGroup != null && nggramDragFollow) {
      nggramTypeGroup.followPages(currentPageFactor, nggramMediaPageType()); // NGgram: the pill follows the finger
    }

    if (affectHeight) {
      float factor = fromHeightHideFactor + Math.abs(fromPageFactor - currentPageFactor) * heightFactorDiff;
      moveHeaderImpl(factor, false);
    }
  }

  @Override
  public void onPageSelected (int position) {
    Settings.instance().setEmojiPosition(position);
    boolean hasLeft = hasLeftButton();
    boolean hasRight = hasRightButton();
    if (hasLeft && hasRight) {
      if (position == 0) {
        circleButton.replaceIcon(R.drawable.baseline_backspace_24, -Screen.dp(BACKSPACE_OFFSET));
      } else {
        circleButton.replaceIcon(R.drawable.baseline_search_24);
      }
    } else if (hasLeft || hasRight) {
      setCircleVisible((hasLeft && position == 0) || (hasRight && position == 1), true, position == 0 ? R.drawable.baseline_backspace_24 : R.drawable.baseline_search_24, position == 0 ? -Screen.dp(BACKSPACE_OFFSET) : 0);
    }
    resetScrollState(false);
    nggramUpdateTypeGroup(true); // NGgram: a no-op while a tap or a finger owns the pill
    nggramShowTypeGroup(); // NGgram: a new page brings the floating toolbar back
  }

  private boolean affectHeight;
  private float fromHeightHideFactor, heightFactorDiff, fromPageFactor;

  private float getDesiredPageFactor (int pageIndex) {
    if (pageIndex == 1) {
      ViewController<?> c = adapter.getCachedItem(1);
      if (c != null) {
        return ((EmojiMediaListController) c).getDesiredHeaderHideFactor();
      }
    }
    return 0f;
  }

  private void setAffectHeight (boolean affectHeight) {
    if (this.affectHeight != affectHeight) {
      this.affectHeight = affectHeight;
      if (affectHeight) {
        fromHeightHideFactor = headerHideFactor;
        fromPageFactor = currentPageFactor;
        float toFactor = getDesiredPageFactor(1 - Math.round(currentPageFactor));
        heightFactorDiff = toFactor - headerHideFactor;
      }
    }
  }

  @Override
  public void onPageScrollStateChanged (int state) {
    this.scrollState = state;
    setAffectHeight(state != ViewPager.SCROLL_STATE_IDLE);
    if (nggramTypeGroup != null) {
      // NGgram: a finger takes over from a switch tap; at rest, a tap's target settles or the pill follows the page
      if (state == ViewPager.SCROLL_STATE_DRAGGING) {
        nggramClearPending("drag");
        nggramDragFollow = true;
      } else if (state == ViewPager.SCROLL_STATE_IDLE) {
        if (nggramResetOnIdle) {
          nggramResetOnIdle = false;
          resetScrollState(false);
        }
        if (nggramDragFollow) {
          nggramDragFollow = false;
          nggramTypeGroup.endFollow(nggramContentType());
        } else if (nggramPendingType != -1) {
          nggramCheckPendingSettled(true);
        } else {
          nggramUpdateTypeGroup(true);
        }
      }
    }
  }

  public boolean canSlideBack () {
    return scrollState == ViewPager.SCROLL_STATE_IDLE && currentPageFactor == 0f;
  }

  // layout and callback

  public void setListener (@Nullable Listener listener) {
    this.listener = listener;
  }

  private int lastMeasuredWidth;
  private int forceHeight = -1;

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    nggramUpdatePlacement(MeasureSpec.getSize(widthMeasureSpec)); // NGgram: before the children measure
    if (forceHeight > 0) {
      super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(forceHeight, MeasureSpec.EXACTLY));
    } else {
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
    if (!checkWidth(getMeasuredWidth()) && nggramPositionsStale) {
      updatePositions(); // NGgram: the tab strips' widths changed (the docked switch)
    }
    nggramPositionsStale = false;
  }

  public boolean checkWidth (int width) {
    if (width != 0 && lastMeasuredWidth != width) {
      lastMeasuredWidth = width;
      updatePositions();
      adapter.updateCachedItemsSpanCounts();
      return true;
    }
    return false;
  }

  public void setForceHeight (int forceHeight) {
    this.forceHeight = forceHeight;
  }

  // Icon

  private int getCurrentMediaEmojiSection () {
    ViewController<?> c = adapter.getCachedItem(1);
    if (c instanceof EmojiMediaListController) {
      return ((EmojiMediaListController) c).getMediaSection();
    }
    return Settings.instance().getEmojiMediaSection();
  }

  public @EmojiMediaType int getCurrentEmojiSection () {
    if (allowMedia) {
      if (nggramTypeGroup != null && nggramPendingType != -1) {
        return nggramMediaTypeOf(nggramPendingType); // NGgram: where a switch tap goes
      }
      int currentItem = pager.getCurrentItem();
      if (currentItem == 1) {
        return getCurrentMediaEmojiSection();
      }
    }
    return EmojiMediaType.EMOJI;
  }

  public void setPreferredSection (@EmojiMediaType int section) {
    if (allowMedia) {
      Settings.instance().setEmojiMediaSection(section);
      setMediaSection(section == EmojiMediaType.GIF);
    }
  }

  public Listener getListener () {
    return listener;
  }

  public void setMediaSection (boolean isGif) {
    if (emojiHeaderView != null) {
      emojiHeaderView.setMediaSection(isGif);
    }
  }

  public static @EmojiMediaType int getTargetSection () {
    int position = Settings.instance().getEmojiPosition();
    if (position == 0) {
      return EmojiMediaType.EMOJI;
    }
    return Settings.instance().getEmojiMediaSection();
  }

  public static @DrawableRes int getTargetIcon (boolean isMessage) {
    int position = Settings.instance().getEmojiPosition();

    if (position == 0) {
      return isMessage ? R.drawable.deproko_baseline_insert_emoticon_26 : R.drawable.baseline_emoticon_outline_24;
    }

    int section = Settings.instance().getEmojiMediaSection();
    if (isMessage) {
      return section == EmojiMediaType.GIF ? R.drawable.deproko_baseline_gif_24 : R.drawable.deproko_baseline_insert_sticker_26;
    } else {
      return section == EmojiMediaType.GIF ? R.drawable.deproko_baseline_gif_24 : R.drawable.deproko_baseline_stickers_24;
    }
  }

  // Legacy

  public void reset () {
    ViewController<?> c = adapter.getCachedItem(1);
    if (c != null) {
      ((EmojiMediaListController) c).applyScheduledChanges();
    }
    ViewController<?> c2 = adapter.getCachedItem(0);
    if (c2 instanceof EmojiListController) {
      ((EmojiListController) c2).applyScheduledChanges();
    }
  }

  public void destroy () {
    adapter.destroyCachedItems();
    if (emojiHeaderView != null) {
      emojiHeaderView.destroy();
    }
    Views.destroyRecyclerView(mediaSectionsView);
  }

  public void invalidateAll () {
    if (adapter != null) {
      adapter.invalidateCachedItems();
    }
  }

  @Override
  public void onLanguagePackEvent (int event, int arg1) {
    if (Lang.hasDirectionChanged(event, arg1)) {
      if (mediaSectionsView != null) {
        ((LinearLayoutManager) mediaSectionsView.getLayoutManager()).setReverseLayout(Lang.rtl());
      }
      if (pager != null) {
        pager.checkRtl();
      }
      if (nggramTypeGroup != null) {
        requestLayout(); // NGgram: the switch's placement follows the direction
      }
      if (emojiHeaderView != null) {
        emojiHeaderView.nggramOnDirectionChanged(); // NGgram: the backspace key goes to the row's other end
      }
    }
    if (nggramTypeGroup != null) {
      nggramTypeGroup.onLanguageChanged(); // NGgram: its labels and their fit
    }
    if (emojiHeaderView != null) {
      emojiHeaderView.nggramOnLanguageChanged(); // NGgram: the backspace key's TalkBack label
    }
  }


  /* Interface */

  public static final @IdRes int STICKERS_INSTALLED_CONTROLLER_ID = R.id.controller_emojiLayoutStickers;
  public static final @IdRes int STICKERS_TRENDING_CONTROLLER_ID = R.id.controller_emojiLayoutStickersTrending;
  public static final @IdRes int EMOJI_INSTALLED_CONTROLLER_ID = R.id.controller_emojiLayoutEmoji;
  public static final @IdRes int EMOJI_TRENDING_CONTROLLER_ID = R.id.controller_emojiLayoutEmojiTrending;

  public static @EmojiMediaType int getEmojiMediaType (int controllerId) {
    return controllerId == R.id.controller_emojiLayoutEmojiTrending
      || controllerId == R.id.controller_emojiLayoutEmoji ? EmojiMediaType.EMOJI : EmojiMediaType.STICKER;
  }

  @Override
  public void onAddStickerSection (@IdRes int controllerId, int section, TGStickerSetInfo info) {
    if (controllerId == EmojiLayout.STICKERS_INSTALLED_CONTROLLER_ID && mediaSectionsView != null) {
      mediaSectionsView.addStickerSection(section, info);
    } else if (controllerId == EmojiLayout.EMOJI_INSTALLED_CONTROLLER_ID && emojiHeaderView != null) {
      emojiHeaderView.addStickerSection(section, info);
    }
  }

  @Override
  public void onMoveStickerSection (@IdRes int controllerId, int fromSection, int toSection) {
    if (controllerId == EmojiLayout.STICKERS_INSTALLED_CONTROLLER_ID && mediaSectionsView != null) {
      mediaSectionsView.moveStickerSection(fromSection, toSection);
    } else if (controllerId == EmojiLayout.EMOJI_INSTALLED_CONTROLLER_ID && emojiHeaderView != null) {
      emojiHeaderView.moveStickerSection(fromSection, toSection);
    }
  }

  @Override
  public void onRemoveStickerSection (@IdRes int controllerId, int section) {
    if (controllerId == EmojiLayout.STICKERS_INSTALLED_CONTROLLER_ID && mediaSectionsView != null) {
      mediaSectionsView.removeStickerSection(section);
    } else if (controllerId == EmojiLayout.EMOJI_INSTALLED_CONTROLLER_ID && emojiHeaderView != null) {
      emojiHeaderView.removeStickerSection(section);
    }
  }

  public void setCurrentStickerSectionByStickerSetIndex (int stickerSetIndex) {
    mediaSectionsView.scrollToStickerSectionBySetIndex(stickerSetIndex, true);
  }

  @Override
  public void setCurrentStickerSectionByPosition (@IdRes int controllerId, int i, boolean isStickerSection, boolean animated) {
    if (controllerId == R.id.controller_emojiLayoutStickers && mediaSectionsView != null) {
      mediaSectionsView.setCurrentStickerSectionByPosition(i, isStickerSection, animated);
    } else if (controllerId == EMOJI_INSTALLED_CONTROLLER_ID && emojiHeaderView != null) {
      emojiHeaderView.setCurrentStickerSectionByPosition(i + (isStickerSection ? 1: 0), animated);
    }
  }

  @Override
  public boolean onStickerClick (@IdRes int controllerId, StickerSmallView view, View clickView, TGStickerSetInfo stickerSet, TGStickerObj sticker, boolean isMenuClick, TdApi.MessageSendOptions sendOptions) {
    if (sticker.isTrending() && !isMenuClick) {
      if (stickerSet != null) {
        stickerSet.show(parentController);
        return true;
      }
      return false;
    } else if (sticker.isCustomEmoji()) {
      onEnterCustomEmoji(sticker);
      return true;
    } else {
      return sendSticker(clickView, sticker, sendOptions);
    }
  }

  @Override
  public boolean canFindChildViewUnder (int controllerId, StickerSmallView view, int recyclerX, int recyclerY) {
    return recyclerY > getHeaderBottom();
  }

  public void setHasNewHots (@IdRes int controllerId, boolean hasHots) {
    if (controllerId == STICKERS_TRENDING_CONTROLLER_ID && mediaSectionsView != null) {
      mediaSectionsView.setHasNewHots(hasHots);
    }
  }

  @Override
  public void onSectionInteracted (@EmojiMediaType int mediaType, boolean interactionFinished) {
    if (listener != null) {
      listener.onSectionInteracted(this, mediaType, interactionFinished);
    }
  }

  @Override
  public void onSectionInteractedScroll (@EmojiMediaType int mediaType, boolean moved) {
    if (moved) {
      onSectionInteracted(mediaType, false);
    }
  }

  @Override
  public void moveHeader (int totalDy) {
    moveHeaderImpl(totalDy);
  }

  @Override
  public void resetScrollState (boolean silent) {
    switch (pager.getCurrentItem()) {
      case 0: {
        ViewController<?> c = adapter.getCachedItem(0);
        if (c != null && !animatedEmojiOnly) {
          resetScrollingCache(((EmojiListController) c).getCurrentScrollY(), silent);
        }
        break;
      }
      case 1: {
        ViewController<?> c = adapter.getCachedItem(1);
        if (c != null) {
          resetScrollingCache(((EmojiMediaListController) c).getCurrentScrollY(), silent);
        }
        break;
      }
    }
  }

}
