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
 * File created on 16/05/2015 at 16:02
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramM3Controls;
import com.dpkydv.nggram.appearance.NggramPopupBounds;
import com.dpkydv.nggram.appearance.NggramR5Composer;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.loader.ComplexReceiver;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.RootFrameLayout;
import org.thunderdog.challegram.widget.SimplestCheckBox;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.Animated;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

public class MenuMoreWrap extends MenuMoreWrapAbstract implements Animated {
  public static final int ITEM_HEIGHT = 48;
  public static final int PADDING = 8;

  // NGgram: a compact menu (the message popup, as official Telegram's): shorter rows, smaller labels without
  // bodyLarge's tracking, so it takes less of the screen. Set before the rows are added.
  public static final int NGGRAM_COMPACT_ITEM_HEIGHT = 44;
  private int nggramItemHeightDp = ITEM_HEIGHT;
  private boolean nggramCompact;

  public void nggramSetCompact () {
    nggramCompact = true;
    nggramItemHeightDp = NGGRAM_COMPACT_ITEM_HEIGHT;
  }

  /** A row's height, in px (compact or not). */
  public int nggramItemHeight () {
    return Screen.dp(nggramItemHeightDp);
  }

  /** A compact menu's label: 15dp, no extra tracking (official Telegram's popups are 16dp Roboto, untracked). */
  private void nggramApplyCompactText (TextView v) {
    if (nggramCompact) {
      v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        v.setLetterSpacing(0f);
      }
    }
  }

  public static final float START_SCALE = .56f;

  public static final long REVEAL_DURATION = 258l;
  public static final Interpolator REVEAL_INTERPOLATOR = AnimatorUtils.DECELERATE_INTERPOLATOR;

  public static final int ANCHOR_MODE_RIGHT = 0;
  public static final int ANCHOR_MODE_HEADER = 1;
  public static final int ANCHOR_MODE_CENTER = 2;

  // private int currentWidth;
  private int anchorMode;

  private @Nullable ThemeListenerList themeListeners;
  private @Nullable ThemeDelegate forcedTheme;
  private final ComplexReceiver complexAvatarReceiver;

  private final LinearLayout itemsLayout;
  private final @Nullable ScrollView scrollView; // NGgram: the scrollable mode's scroll view (itemsLayout is its column)

  public MenuMoreWrap (Context context) {
    this(context, false);
  }

  public MenuMoreWrap (Context context, boolean scrollable) {
    super(context);
    setWillNotDraw(false);
    complexAvatarReceiver = new ComplexReceiver(this);
    factorAnimator.forceFactor(-1);
    com.dpkydv.nggram.appearance.NggramAppMotion.use(factorAnimator, NggramExpressive.SPATIAL_FAST, false); // NGgram: the drag highlight slides on a spring
    if (scrollable) {
      itemsLayout = new LinearLayout(context) {
        @Override
        protected void dispatchDraw (Canvas canvas) {
          // NGgram: the drag highlight is drawn in the scrolling column, under its rows: it scrolls and clips with them
          nggramCutGroups(canvas, getWidth());
          nggramDrawSelection(canvas, 0, 0, getWidth());
          super.dispatchDraw(canvas);
        }
      };
      itemsLayout.setOrientation(LinearLayout.VERTICAL);
      scrollView = new ScrollView(context) {
        // NGgram: a menu that loads more rows near its end (the message popup's who reacted) hears of each scroll and
        // layout of its rows (nggramSetOnScroll)
        @Override
        protected void onScrollChanged (int l, int t, int oldl, int oldt) {
          super.onScrollChanged(l, t, oldl, oldt);
          if (nggramOnScroll != null) {
            nggramOnScroll.run();
          }
        }

        @Override
        protected void onLayout (boolean changed, int l, int t, int r, int b) {
          super.onLayout(changed, l, t, r, b);
          nggramFollowFold();
          if (nggramOnScroll != null) {
            nggramOnScroll.run();
          }
        }
      };
      scrollView.addView(itemsLayout, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      scrollView.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      // NGgram: rows cut off at a capped menu's edge fade out, so it shows that it scrolls
      scrollView.setVerticalFadingEdgeEnabled(true);
      scrollView.setFadingEdgeLength(Screen.dp(16f));
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        scrollView.setVerticalScrollBarEnabled(false); // NGgram: M3E menus have none: it lay over the end of the names
      }
      addView(scrollView);
    } else {
      itemsLayout = this;
      scrollView = null;
    }
  }

  public void updateDirection () {
    if (Views.setGravity(this, Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT)))
      Views.updateLayoutParams(this);
  }

  public void init (@Nullable ThemeListenerList themeProvider) {
    init(themeProvider, /* forceTheme */ null);
  }

  public void init (@Nullable ThemeListenerList themeProvider, @Nullable ThemeDelegate forcedTheme) {
    this.themeListeners = themeProvider;
    this.forcedTheme = forcedTheme;

    setMinimumWidth(Screen.dp(196f));
    nggramFlushCard = NggramExpressive.isEnabled();
    if (NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive menu container: surfaceContainer (the chip step with Pure black, as every
      // floating container), large (16dp) corners, elevation level 2, 8dp vertical padding inside the container. The
      // 8dp side insets keep the old position on screen. Over media (a forced theme) the same roles in that theme's
      // scheme, never its Telegram X overlay color.
      NggramExpressive.MorphDrawable container = new NggramExpressive.MorphDrawable(0, NggramExpressive.CORNER_L, NggramExpressive.CORNER_L);
      if (forcedTheme != null) {
        container.setColor(com.dpkydv.nggram.appearance.NggramR6B3Shell.floatingColor(NggramExpressive.SURFACE_CONTAINER, forcedTheme));
      } else {
        container.setFloatingColorRole(NggramExpressive.SURFACE_CONTAINER);
      }
      container.setFrosted(this);
      final int inset = Screen.dp(PADDING);
      ViewUtils.setBackground(this, new InsetDrawable(container, inset, 0, inset, 0));
      setPadding(inset, inset, inset, inset);
      setElevation(Screen.dp(NggramExpressive.ELEVATION_2));
      if (themeProvider != null && forcedTheme == null) {
        themeProvider.addThemeInvalidateListener(this);
      }
      setOrientation(VERTICAL);
      if (!com.dpkydv.nggram.appearance.NggramFrost.on(getContext())) { // see-through, it is drawn straight onto the screen (NggramFrost.Panel.isLayered)
        setLayerType(LAYER_TYPE_HARDWARE, Views.getLayerPaint());
      }
      setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT)));
      return;
    }
    Drawable drawable;
    if (forcedTheme != null) {
      drawable = ViewSupport.getDrawableFilter(getContext(), R.drawable.bg_popup_fixed, new PorterDuffColorFilter(forcedTheme.getColor(ColorId.overlayFilling), PorterDuff.Mode.MULTIPLY));
    } else {
      drawable = ViewSupport.getDrawableFilter(getContext(), R.drawable.bg_popup_fixed, new PorterDuffColorFilter(Theme.headerFloatBackgroundColor(), PorterDuff.Mode.MULTIPLY));
    }
    ViewUtils.setBackground(this, drawable);

    if (themeProvider != null && forcedTheme == null) {
      themeProvider.addThemeSpecialFilterListener(drawable, ColorId.overlayFilling);
      themeProvider.addThemeInvalidateListener(this);
    }

    setOrientation(VERTICAL);
    setLayerType(LAYER_TYPE_HARDWARE, Views.getLayerPaint());
    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT)));
  }

  public void setRightNumber (int number) {
    setTranslationX(-Screen.dp(49f) * number);
  }

  public void setAnchorMode (int anchorMode) {
    if (this.anchorMode != anchorMode) {
      this.anchorMode = anchorMode;
      FrameLayoutFix.LayoutParams params = (FrameLayoutFix.LayoutParams) getLayoutParams();
      switch (anchorMode) {
        case ANCHOR_MODE_RIGHT: {
          params.gravity = Gravity.TOP | (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT);
          break;
        }
        case ANCHOR_MODE_CENTER: {
          params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
          break;
        }
        case ANCHOR_MODE_HEADER: {
          params.gravity = Gravity.TOP | (Lang.rtl() ? Gravity.RIGHT : Gravity.LEFT);
          setTranslationX(Lang.rtl() ? -Screen.dp(46f) : Screen.dp(46f));
          break;
        }
      }
    }
  }

  @Override
  public int getAnchorMode () {
    return anchorMode;
  }

  public void updateItem (int index, int id, CharSequence title, int icon, OnClickListener listener, @Nullable ThemeListenerList themeProvider) {
    updateItem((TextView) itemsLayout.getChildAt(index), id, title, icon, listener, themeProvider); // NGgram: the scroll view's column when scrollable
  }

  private void updateItem (TextView menuItem, int id, CharSequence title, int icon, OnClickListener listener, @Nullable ThemeListenerList themeProvider) {
    menuItem.setId(id);
    menuItem.setOnClickListener(listener);
    menuItem.setText(title);
    Drawable drawable = icon != 0 ? Drawables.get(getResources(), icon) : null;
    menuItem.setGravity(Gravity.CENTER_VERTICAL | Lang.gravity());
    menuItem.setVisibility(View.VISIBLE);
    if (NggramExpressive.isEnabled() && nggramCheckable.remove(menuItem)) {
      // NGgram M3E r6: the row was a checkable one last time this menu was shown: a plain row again
      nggramSetItemBackground(menuItem);
    }
    if (NggramExpressive.isEnabled() && forcedTheme == null) {
      // NGgram: the label and the press state layer in the current theme's onSurface (the menu is reused for the header's
      // lifetime: the theme may have changed since this row was created)
      menuItem.setTextColor(NggramExpressive.color(NggramExpressive.ON_SURFACE));
      if (menuItem.getBackground() instanceof RippleDrawable) {
        ((RippleDrawable) menuItem.getBackground()).setColor(ColorStateList.valueOf(NggramExpressive.withAlpha(NggramExpressive.color(NggramExpressive.ON_SURFACE), NggramExpressive.STATE_PRESSED)));
      }
    }
    if (drawable != null) {
      drawable.setColorFilter(Paints.getColorFilter(Theme.getColor(ColorId.icon)));
      if (themeProvider != null) {
        themeProvider.addThemeFilterListener(drawable, ColorId.icon);
      }
      if (Drawables.needMirror(icon)) {
        // TODO
      }
      if (Lang.rtl()) {
        menuItem.setCompoundDrawablesWithIntrinsicBounds(null, null, drawable, null);
      } else {
        menuItem.setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null);
      }
    } else {
      menuItem.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null);
    }

    menuItem.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    menuItem.setTag(menuItem.getMeasuredWidth());
  }

  public View addItem (@Nullable Tdlib tdlib, HapticMenuHelper.MenuItem menuItem, OnClickListener listener) {
    if (!menuItem.isCheckbox && ((StringUtils.isEmpty(menuItem.subtitle) && menuItem.messageSenderId == null) || tdlib == null)) {
      return addItem(menuItem.id, menuItem.title, menuItem.iconResId, menuItem.icon, listener);
    }

    final int maxWidth = Screen.dp(250);
    // NGgram: Material 3 menu item spec with M3E on: 24dp icon 12dp from the start, label 12dp after it, 12dp trailing padding.
    final boolean nggramM3Layout = NggramExpressive.isEnabled();
    // NGgram M3E: a single choice (no checkbox): the label 12dp in (48dp with an icon), a trailing check 12dp from the end
    final boolean nggramChoice = nggramM3Layout && menuItem.isChoice;
    final boolean nggramChoiceNoIcon = nggramChoice && menuItem.iconResId == 0 && menuItem.icon == null;
    final int textRightOffset = nggramM3Layout ? Screen.dp(menuItem.isLocked ? 40 : nggramChoice ? 48 : 12) : Screen.dp(menuItem.isLocked ? 41 : 17);
    final int iconCenterX = Screen.dp(nggramM3Layout ? 24f : 29f);
    final int textStartX = Screen.dp(nggramChoiceNoIcon ? 12f : nggramM3Layout ? 48f : 59f);
    final Drawable nggramCheck = nggramChoice ? Drawables.get(getResources(), com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_check_24)) : null;
    final int lockEndOffset = Screen.dp(nggramM3Layout ? 12 + 16 : 17 + 16);
    final Drawable finalIcon = menuItem.iconResId != 0 ? Drawables.get(getResources(), menuItem.iconResId) : menuItem.icon;
    final Drawable lockIcon = menuItem.isLocked ? Drawables.get(getResources(), R.drawable.baseline_lock_16) : null; // NGgram: once per row, not per frame
    final AvatarReceiver receiver = (menuItem.messageSenderId != null && menuItem.iconResId == 0) ?
      complexAvatarReceiver.getAvatarReceiver(Td.getSenderId(menuItem.messageSenderId)) : null;
    if (receiver != null) {
      receiver.requestMessageSender(tdlib, menuItem.messageSenderId, AvatarReceiver.Options.NONE);
    }

    FrameLayout.LayoutParams lp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(nggramItemHeightDp), Gravity.LEFT);
    final TextView[] titleTextItemRef = new TextView[1];
    FrameLayout frameLayout = new FrameLayoutFix(getContext()) {
      @Override
      protected void onDraw (Canvas canvas) {
        super.onDraw(canvas);
        if (menuItem.isCheckbox && NggramExpressive.isEnabled()) {
          // NGgram: checked items sit on a secondaryContainer pill (the standard menu colors; medium corners, 4dp inset),
          // over media in the forced theme's scheme (M3E r6)
          float checkedFactor = menuItem.isCheckboxSelectedAnimated != null ? MathUtils.clamp(menuItem.isCheckboxSelectedAnimated.getFloatValue()) : menuItem.isCheckboxSelected ? 1f : 0f;
          int textColor = ColorUtils.fromToArgb(nggramRole(NggramExpressive.ON_SURFACE), nggramRole(NggramExpressive.ON_SECONDARY_CONTAINER), checkedFactor);
          if (titleTextItemRef[0] != null && titleTextItemRef[0].getCurrentTextColor() != textColor) {
            titleTextItemRef[0].setTextColor(textColor);
          }
          if (checkedFactor > 0f) {
            nggramDrawItemPill(canvas, getMeasuredWidth(), getMeasuredHeight(), ColorUtils.alphaColor(checkedFactor, nggramRole(NggramExpressive.SECONDARY_CONTAINER)));
          }
        }
        if (receiver != null) {
          receiver.draw(canvas);
        }

        if (lockIcon != null) {
          float x = getMeasuredWidth() - lockEndOffset;
          float y = (getMeasuredHeight() - lockIcon.getMinimumHeight()) / 2f;
          Drawables.draw(canvas, lockIcon, x, y, NggramExpressive.isEnabled() ? Paints.getPorterDuffPaint(nggramRole(NggramExpressive.ON_SURFACE_VARIANT)) : PorterDuffPaint.get(ColorId.text));
        }

        if (nggramChoice) {
          final boolean rtl = Lang.rtl();
          if (finalIcon != null) {
            final float iconX = rtl ? getMeasuredWidth() - iconCenterX : iconCenterX;
            Drawables.draw(canvas, finalIcon, iconX - finalIcon.getMinimumWidth() / 2f, (getMeasuredHeight() - finalIcon.getMinimumHeight()) / 2f,
              forcedTheme != null ? PorterDuffPaint.get(ColorId.icon) : Paints.getPorterDuffPaint(NggramExpressive.color(NggramExpressive.ON_SURFACE_VARIANT)));
          }
          final float chosen = menuItem.isCheckboxSelectedAnimated != null ? menuItem.isCheckboxSelectedAnimated.getFloatValue() : menuItem.isCheckboxSelected ? 1f : 0f;
          if (nggramCheck != null && chosen > 0f) {
            final int color = forcedTheme != null ? forcedTheme.getColor(ColorId.text) : NggramExpressive.color(NggramExpressive.ON_SECONDARY_CONTAINER);
            final float x = rtl ? Screen.dp(12f) : getMeasuredWidth() - Screen.dp(12f) - nggramCheck.getMinimumWidth();
            Drawables.draw(canvas, nggramCheck, x, (getMeasuredHeight() - nggramCheck.getMinimumHeight()) / 2f, Paints.getPorterDuffPaint(ColorUtils.alphaColor(chosen, color)));
          }
          return;
        }
        if (menuItem.isCheckbox) {
          int fillingColor, checkColor, outlineColor;
          if (forcedTheme != null) {
            fillingColor = forcedTheme.getColor(ColorId.checkActive);
            checkColor = forcedTheme.getColor(ColorId.checkContent);
            outlineColor = forcedTheme.getColor(ColorId.icon);
          } else {
            fillingColor = Theme.checkFillingColor();
            checkColor = Theme.checkCheckColor();
            outlineColor = Theme.getColor(ColorId.icon);
          }

          if (NggramExpressive.isEnabled()) {
            // NGgram M3E: Material 3 checkbox (primary / onPrimary), in the forced theme's scheme over media
            float boxSize = Screen.dp(18f);
            float checked = menuItem.isCheckboxSelectedAnimated != null ? MathUtils.clamp(menuItem.isCheckboxSelectedAnimated.getFloatValue()) : menuItem.isCheckboxSelected ? 1f : 0f;
            NggramM3Controls.drawCheckbox(canvas, iconCenterX - boxSize / 2f, getMeasuredHeight() / 2f - boxSize / 2f, boxSize, checked, 0f, 0f, 0f, 1f, forcedTheme);
            return;
          }

          // TODO move into SimplestCheckbox
          int checkBoxCenterX = iconCenterX;
          int progressCy = getMeasuredHeight() / 2;
          int progressRadius = Screen.dp(9f);
          RectF rectF = Paints.getRectF();
          progressRadius -= Screen.dp(1f);
          rectF.set(checkBoxCenterX - progressRadius, progressCy - progressRadius, checkBoxCenterX + progressRadius, progressCy + progressRadius);
          int outlineRadius = Screen.dp(3f);
          canvas.drawRoundRect(rectF, outlineRadius, outlineRadius, Paints.getProgressPaint(outlineColor, Screen.dp(1f)));

          float selectionFactor = menuItem.isCheckboxSelectedAnimated != null ?
            menuItem.isCheckboxSelectedAnimated.getFloatValue() :
            menuItem.isCheckboxSelected ? 1f :
            0f;

          SimplestCheckBox.draw(
            canvas,
            iconCenterX, getMeasuredHeight() / 2,
            selectionFactor, null, null,
            fillingColor, checkColor,
            SimplestCheckBox.MODE_NORMAL, 1f
          );
        } else if (finalIcon != null) {
          canvas.save();
          canvas.translate(iconCenterX - finalIcon.getMinimumWidth() / 2f, (getMeasuredHeight() - finalIcon.getMinimumHeight()) / 2f);
          if (menuItem.iconResId == 0) {
            finalIcon.draw(canvas);
          } else if (NggramExpressive.isEnabled()) {
            Drawables.draw(canvas, finalIcon, 0, 0, Paints.getPorterDuffPaint(nggramRole(NggramExpressive.ON_SURFACE_VARIANT))); // NGgram: onSurfaceVariant, forced theme included
          } else {
            Drawables.draw(canvas, finalIcon, 0, 0, PorterDuffPaint.get(ColorId.icon));
          }
          canvas.restore();
        }
      }
    };

    frameLayout.setLayoutParams(lp);
    frameLayout.setId(menuItem.id);
    if (menuItem.isCheckbox) {
      menuItem.isCheckboxSelectedAnimated = new BoolAnimator(frameLayout, AnimatorUtils.DECELERATE_INTERPOLATOR, 165l, menuItem.isCheckboxSelected);
      com.dpkydv.nggram.appearance.NggramAppMotion.use(menuItem.isCheckboxSelectedAnimated, NggramExpressive.EFFECTS_DEFAULT, true); // NGgram: the check and the pill on a spring
      if (nggramChoice) {
        frameLayout.setOnClickListener(listener); // a choice is not toggled: the menu closes on it
      } else {
        frameLayout.setOnClickListener(v -> {
          menuItem.isCheckboxSelected = menuItem.isCheckboxSelectedAnimated.toggleValue(true);
          listener.onClick(v);
        });
      }
    } else {
      frameLayout.setOnClickListener(listener);
    }
    frameLayout.setWillNotDraw(false);
    if (receiver != null) {
      receiver.setBounds(iconCenterX - Screen.dp(10), Screen.dp(nggramItemHeightDp / 2f - 10), iconCenterX + Screen.dp(10), Screen.dp(nggramItemHeightDp / 2f + 10));
      receiver.setUpdateListener(r -> frameLayout.invalidate());
    }

    TextView titleTextItem = new NoScrollTextView(getContext());
    titleTextItem.setTypeface(Fonts.getRobotoRegular());
    titleTextItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    titleTextItem.setText(menuItem.title);
    titleTextItem.setSingleLine(true);
    titleTextItem.setEllipsize(TextUtils.TruncateAt.END);
    titleTextItem.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(nggramItemHeightDp)));
    if (!StringUtils.isEmpty(menuItem.subtitle)) {
      titleTextItem.setGravity(Gravity.TOP | Lang.gravity());
      titleTextItem.setPadding(textStartX, Screen.dp(nggramCompact ? 4f : 5f), textRightOffset, 0); // NGgram: compact rows are 44dp
    } else {
      titleTextItem.setGravity(Gravity.CENTER_HORIZONTAL | Lang.gravity());
      titleTextItem.setPadding(textStartX, 0, textRightOffset, 0);
      titleTextItem.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL | Lang.gravity()));
    }
    titleTextItem.setMaxWidth(maxWidth);
    if (nggramChoice && Lang.rtl()) {
      // NGgram M3E: the trailing check is on the left in RTL
      titleTextItem.setPadding(textRightOffset, titleTextItem.getPaddingTop(), textStartX, titleTextItem.getPaddingBottom());
    }

    TextView subtitleTextItem;
    if (!StringUtils.isEmpty(menuItem.subtitle)) {
      subtitleTextItem = new NoScrollTextView(getContext());
      subtitleTextItem.setTypeface(Fonts.getRobotoRegular());
      subtitleTextItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
      subtitleTextItem.setText(menuItem.subtitle);
      subtitleTextItem.setGravity(Gravity.BOTTOM | Lang.gravity());
      subtitleTextItem.setSingleLine(true);
      subtitleTextItem.setEllipsize(TextUtils.TruncateAt.END);
      subtitleTextItem.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(nggramItemHeightDp)));
      subtitleTextItem.setPadding(textStartX, 0, textRightOffset, Screen.dp(nggramCompact ? 6f : 8f));
      subtitleTextItem.setMaxWidth(maxWidth);
      if (NggramExpressive.isEnabled()) {
        NggramExpressive.applyText(subtitleTextItem, NggramExpressive.TS_BODY_S, false); // NGgram: supporting text, bodySmall
      }

      if (forcedTheme != null && NggramExpressive.isEnabled()) {
        subtitleTextItem.setTextColor(nggramRole(NggramExpressive.ON_SURFACE_VARIANT));
      } else if (forcedTheme != null) {
        subtitleTextItem.setTextColor(forcedTheme.getColor(ColorId.textLight));
      } else {
        subtitleTextItem.setTextColor(Theme.getColor(ColorId.textLight));
        if (themeListeners != null) {
          themeListeners.addThemeTextDecentColorListener(subtitleTextItem);
        }
      }
    } else {
      subtitleTextItem = null;
    }

    final boolean nggramExpressive = NggramExpressive.isEnabled();
    titleTextItemRef[0] = titleTextItem;
    if (nggramExpressive) {
      NggramExpressive.applyText(titleTextItem, NggramExpressive.TS_BODY_L, false); // NGgram: menu item labels are bodyLarge
      nggramApplyCompactText(titleTextItem);
    }
    if (forcedTheme != null && nggramExpressive) {
      titleTextItem.setTextColor(nggramRole(NggramExpressive.ON_SURFACE)); // NGgram M3E r6: onSurface in the forced theme's scheme
    } else if (forcedTheme != null) {
      titleTextItem.setTextColor(forcedTheme.getColor(ColorId.text));
    } else if (nggramExpressive) {
      titleTextItem.setTextColor(NggramExpressive.color(NggramExpressive.ON_SURFACE));
      if (themeListeners != null && !menuItem.isCheckbox) {
        // NGgram: follows theme changes (ColorId.text is onSurface with Expressive design); a checkbox row sets its
        // label color while drawing (onSecondaryContainer when checked)
        themeListeners.addThemeColorListener(titleTextItem, ColorId.text);
      }
    } else {
      titleTextItem.setTextColor(Theme.textAccentColor());
      if (themeListeners != null) {
        themeListeners.addThemeTextAccentColorListener(titleTextItem);
      }
    }

    if (themeListeners != null) {
      themeListeners.addThemeInvalidateListener(frameLayout);
    }

    frameLayout.addView(titleTextItem);
    if (subtitleTextItem != null) {
      frameLayout.addView(subtitleTextItem);
    }

    Views.setClickable(frameLayout);
    if (nggramExpressive) {
      nggramSetItemBackground(frameLayout);
    } else
    RippleSupport.setTransparentSelector(frameLayout);
    itemsLayout.addView(frameLayout);
    frameLayout.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    frameLayout.setTag(frameLayout.getMeasuredWidth());
    return frameLayout;
  }

  public TextView addItem (int id, CharSequence title, int iconRes, Drawable icon, OnClickListener listener) {
    TextView menuItem = new NoScrollTextView(getContext());
    menuItem.setId(id);
    menuItem.setTypeface(Fonts.getRobotoRegular());
    menuItem.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    final boolean nggramExpressive = NggramExpressive.isEnabled();
    if (nggramExpressive) {
      NggramExpressive.applyText(menuItem, NggramExpressive.TS_BODY_L, false); // NGgram: menu item labels are bodyLarge
    }
    nggramApplyCompactText(menuItem);
    if (forcedTheme != null && nggramExpressive) {
      menuItem.setTextColor(nggramRole(NggramExpressive.ON_SURFACE)); // NGgram M3E r6: onSurface in the forced theme's scheme
    } else if (forcedTheme != null) {
      menuItem.setTextColor(forcedTheme.getColor(ColorId.text));
    } else if (nggramExpressive) {
      menuItem.setTextColor(NggramExpressive.color(NggramExpressive.ON_SURFACE));
      if (themeListeners != null) {
        // NGgram: the label follows theme changes (ColorId.text is onSurface with Expressive design), as the container
        // and the icons do: set once, the labels kept the old theme's tone (dark labels on the dark container)
        themeListeners.addThemeColorListener(menuItem, ColorId.text);
      }
    } else {
      menuItem.setTextColor(Theme.textAccentColor());
      if (themeListeners != null) {
        themeListeners.addThemeTextAccentColorListener(menuItem);
      }
    }
    menuItem.setText(title);
    menuItem.setGravity(Gravity.CENTER_VERTICAL | Lang.gravity());
    menuItem.setSingleLine(true);
    menuItem.setEllipsize(TextUtils.TruncateAt.END);
    menuItem.setOnClickListener(listener);
    menuItem.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(nggramItemHeightDp)));
    if (nggramExpressive) {
      // NGgram: Material 3 menu item spec: 12dp leading and trailing padding, 12dp between icon and label.
      menuItem.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
      menuItem.setCompoundDrawablePadding(Screen.dp(12f));
    } else {
    menuItem.setPadding(Screen.dp(17f), 0, Screen.dp(17f), 0);
    menuItem.setCompoundDrawablePadding(Screen.dp(18f));
    }
    icon = iconRes != 0 ? Drawables.get(getResources(), iconRes) : icon;
    if (icon != null) {
      if (forcedTheme != null && nggramExpressive) {
        icon.setColorFilter(Paints.getColorFilter(nggramRole(NggramExpressive.ON_SURFACE_VARIANT))); // NGgram M3E r6
      } else if (forcedTheme != null) {
        icon.setColorFilter(Paints.getColorFilter(forcedTheme.getColor(ColorId.icon)));
      } else {
        icon.setColorFilter(Paints.getColorFilter(Theme.getColor(ColorId.icon)));
        if (themeListeners != null) {
          themeListeners.addThemeFilterListener(icon, ColorId.icon);
        }
      }
      if (Drawables.needMirror(iconRes)) {
        // TODO
      }
      if (Lang.rtl()) {
        menuItem.setCompoundDrawablesWithIntrinsicBounds(null, null, icon, null);
      } else {
        menuItem.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
      }
    }
    Views.setClickable(menuItem);
    if (nggramExpressive) {
      nggramSetItemBackground(menuItem);
    } else
    RippleSupport.setTransparentSelector(menuItem);
    itemsLayout.addView(menuItem);
    menuItem.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    menuItem.setTag(menuItem.getMeasuredWidth());
    return menuItem;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int width = getItemsWidth();
    if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && MeasureSpec.getSize(widthMeasureSpec) > 0) {
      width = Math.min(width, MeasureSpec.getSize(widthMeasureSpec)); // NGgram: never wider than its popup (long labels end with an ellipsis)
    }
    // NGgram: the height cap (anchored, bound to the safe area or set by the owner): the rows that don't fit scroll
    final int maxHeight = nggramMeasureCap();
    if (nggramWidthCap != Integer.MAX_VALUE) {
      width = Math.min(width, Math.max(getMinimumWidth(), nggramWidthCap));
    }
    if (maxHeight != Integer.MAX_VALUE) {
      final int size = MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED ? maxHeight : Math.min(maxHeight, MeasureSpec.getSize(heightMeasureSpec));
      heightMeasureSpec = MeasureSpec.makeMeasureSpec(nggramFitFold(size), MeasureSpec.AT_MOST);
    } else {
      nggramFitFold(Integer.MAX_VALUE);
    }
    super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec);
  }

  @Override
  public int getItemsWidth () {
    int padding = Screen.dp(PADDING);
    int childCount = itemsLayout.getChildCount(); // NGgram: the rows (in the scroll view's column when scrollable)
    int maxWidth = 0;
    for (int i = 0; i < childCount; i++) {
      View v = itemsLayout.getChildAt(i);
      if (v != null && v.getVisibility() != View.GONE && v.getTag() instanceof Integer) {
        maxWidth = Math.max(maxWidth, (Integer) v.getTag());
      }
    }
    final int width = Math.max(getMinimumWidth(), maxWidth + padding + padding);
    return nggramMaxItemsWidth > 0 ? Math.min(width, Math.max(getMinimumWidth(), nggramMaxItemsWidth)) : width;
  }

  /** NGgram: the widest the menu may get (0: as wide as its widest item); longer titles end with an ellipsis. */
  private int nggramMaxItemsWidth;

  public void nggramSetMaxItemsWidth (int maxWidth) {
    this.nggramMaxItemsWidth = maxWidth;
  }

  private boolean shouldPivotBottom;

  public void setShouldPivotBottom (boolean shouldPivotBottom) {
    this.shouldPivotBottom = shouldPivotBottom;
  }

  @Override
  public boolean shouldPivotBottom () {
    return nggramPopupAnchor != null ? nggramOpensUp : shouldPivotBottom; // NGgram: anchored, the side facing the anchor
  }

  /** NGgram: the height of all the rows and the padding; the menu itself may be shorter (capped: the rest scrolls). */
  @Override
  public int getItemsHeight () {
    int itemHeight = Screen.dp(nggramItemHeightDp);
    int padding = Screen.dp(PADDING);
    int total = 0;
    int childCount = itemsLayout.getChildCount(); // NGgram: the rows (in the scroll view's column when scrollable)
    for (int i = 0; i < childCount; i++) {
      View v = itemsLayout.getChildAt(i);
      if (v != null && v.getVisibility() != View.GONE) {
        total += v instanceof com.dpkydv.nggram.appearance.NggramMenuFold ? ((com.dpkydv.nggram.appearance.NggramMenuFold) v).targetHeight() : v == nggramIconRow ? v.getLayoutParams().height : itemHeight;
      }
    }
    return total + padding + padding + nggramExtraItemsHeight + nggramGroupsHeight(); // NGgram: rows of another height (a compact menu's wrapped header)
  }

  /** NGgram: how much taller (negative: shorter) the rows are than 48dp each, in px; for a menu never filled again. */
  private int nggramExtraItemsHeight;

  public void nggramSetExtraItemsHeight (int px) {
    this.nggramExtraItemsHeight = px;
  }

  @Override
  public float getRevealRadius () {
    // NGgram: the menu as measured (its height may be capped, the rest scrolls)
    final int width = getMeasuredWidth() > 0 ? getMeasuredWidth() : getItemsWidth();
    final int height = getMeasuredHeight() > 0 ? getMeasuredHeight() : getItemsHeight();
    return (float) Math.hypot(width, height);
  }

  /** NGgram: whether the row {@code id} is among the rows. */
  public boolean nggramHasRow (int id) {
    final View row = itemsLayout.findViewById(id);
    return row != null && row.getParent() == itemsLayout;
  }

  /** NGgram: the row at {@code index}, hidden ones counted. */
  public @Nullable View nggramGetRow (int index) {
    return itemsLayout.getChildAt(index);
  }

  /** NGgram: the rows added to this menu, hidden ones included (in the scroll view's column when scrollable). */
  public int getItemCount () {
    return itemsLayout.getChildCount();
  }

  /**
   * NGgram: a view of the owner's own among the rows, at {@code index} (in the scroll view's column when scrollable):
   * as wide as the menu (it adds no width of its own) and as tall as it measures (the message popup's emoji packs line).
   */
  public void nggramAddView (View view, int index) {
    itemsLayout.addView(view, Math.max(0, Math.min(index, itemsLayout.getChildCount())));
    nggramSeparateIconRow();
  }

  private @Nullable Runnable nggramOnScroll;

  /** NGgram: {@code onScroll} runs after each scroll and layout of a scrollable menu's rows (a list that loads more). */
  public void nggramSetOnScroll (@Nullable Runnable onScroll) {
    this.nggramOnScroll = onScroll;
  }

  /**
   * NGgram: how far a scrollable menu's last row reaches below what it shows, in px (0: its end is in sight);
   * Integer.MAX_VALUE until it is laid out, and for a menu made without its scroll view.
   */
  public int nggramScrollRemaining () {
    if (scrollView == null || scrollView.getHeight() == 0) {
      return Integer.MAX_VALUE;
    }
    return Math.max(0, itemsLayout.getHeight() - scrollView.getScrollY() - scrollView.getHeight());
  }

  /** NGgram: removes the rows from {@code index} on (a reused menu with fewer rows this time). */
  public void removeItemsFrom (int index) {
    for (int i = itemsLayout.getChildCount() - 1; i >= Math.max(0, index); i--) {
      nggramCheckable.remove(itemsLayout.getChildAt(i));
      nggramGroupStarts.remove(itemsLayout.getChildAt(i));
      itemsLayout.removeViewAt(i);
    }
  }

  private @Nullable Runnable pendingAction;

  @Override
  public void runOnceViewBecomesReady (View view, Runnable action) {
    pendingAction = action;
  }

  @Override
  protected void onLayout (boolean changed, int l, int t, int r, int b) {
    super.onLayout(changed, l, t, r, b);
    nggramApplyAnchor(); // NGgram: before the first frame (the reveal starts below)
    nggramPlaceAtPopupAnchor(); // NGgram: likewise; it wins over nggramApplyAnchor
    if (pendingAction != null) {
      pendingAction.run();
      pendingAction = null;
    }
  }

  private final FactorAnimator factorAnimator = new FactorAnimator(0, (a, b, c, d) -> nggramInvalidateSelection(), AnimatorUtils.DECELERATE_INTERPOLATOR, 250L);
  private int lastSelectedIndex = -1;

  public void processMoveEvent (View v, float x, float y, float startX, float startY) {
    int[] location = Views.getLocationOnScreen(v);
    final int sourceX = location[0] + (int) x;
    final int sourceY = location[1] + (int) y;

    // NGgram: the finger in the menu's own coordinates, from its laid out place (its parent's, plus its left, top and
    // translation) with the opening scale around its pivot undone: getLocationOnScreen(this) counted the running scale,
    // so the highlight sat rows above the finger while the menu sprang open (and a release there sent another item)
    final float localX, localY;
    if (getParent() instanceof View) {
      location = Views.getLocationOnScreen((View) getParent());
      final float parentX = location[0], parentY = location[1];
      final float scaleX = getScaleX() > 0f ? getScaleX() : 1f, scaleY = getScaleY() > 0f ? getScaleY() : 1f;
      final float pivotX = getPivotX(), pivotY = getPivotY();
      localX = pivotX + (sourceX - (parentX + getLeft() + getTranslationX() + pivotX)) / scaleX;
      localY = pivotY + (sourceY - (parentY + getTop() + getTranslationY() + pivotY)) / scaleY;
    } else {
      location = Views.getLocationOnScreen(this);
      localX = sourceX - location[0];
      localY = sourceY - location[1];
    }

    // NGgram: the slot under the finger among the visible rows. Hidden rows (e.g. Send when online) take no room in the
    // menu (getItemsHeight), so counting them put the highlight one row off and released on the hidden item.
    int index;
    if (scrollView != null) {
      // Scrollable: the rows under the scroll view's viewport; held on its top or bottom 16dp, it scrolls on (not while
      // the finger is still outside the menu, e.g. on the button under it)
      final float viewportY = localY - scrollView.getTop();
      final int viewportHeight = scrollView.getHeight();
      final int edge = Screen.dp(16f);
      final boolean inside = localX >= 0f && localX < getWidth() && viewportY >= 0f && viewportY < viewportHeight;
      if (inside && viewportY < edge && scrollView.canScrollVertically(-1)) {
        scrollView.scrollBy(0, -Screen.dp(8f));
      } else if (inside && viewportY > viewportHeight - edge && scrollView.canScrollVertically(1)) {
        scrollView.scrollBy(0, Screen.dp(8f));
      }
      if (viewportY < 0f || viewportY >= viewportHeight) {
        index = -1;
      } else {
        index = nggramSlotAt(viewportY + scrollView.getScrollY() - itemsLayout.getTop());
      }
    } else {
      index = Math.floorDiv((int) Math.floor(localY - Screen.dp(PADDING)), Screen.dp(nggramItemHeightDp));
    }
    setSelectedIndex(index >= 0 && index < getVisibleItemCount() ? index : -1);

    // Log.i("HAPTIC INNER", String.format("INDEX %d", index));
  }

  /** NGgram: the slot (among the visible rows) at {@code y} in the scroll view's column, by where the rows are: some are taller, and a group's gap belongs to the row under it. -1: none. */
  private int nggramSlotAt (float y) {
    if (y < 0f) {
      return -1;
    }
    int slot = 0;
    final int childCount = itemsLayout.getChildCount();
    for (int i = 0; i < childCount; i++) {
      final View v = itemsLayout.getChildAt(i);
      if (v == null || v.getVisibility() == View.GONE) {
        continue;
      }
      if (y < v.getBottom()) {
        return slot;
      }
      slot++;
    }
    return -1;
  }

  /** NGgram: the visible row in {@code slot}. */
  private @Nullable View nggramRowAt (int slot) {
    final int childCount = itemsLayout.getChildCount();
    for (int i = 0; i < childCount; i++) {
      final View v = itemsLayout.getChildAt(i);
      if (v != null && v.getVisibility() != View.GONE && slot-- == 0) {
        return v;
      }
    }
    return null;
  }

  // NGgram: Material 3 Expressive's grouped menu (SegmentedMenuTokens, Material 3 1.5): related rows on a card of their
  // own, 2dp apart, with small (8dp) corners where two of them meet and the menu's large ones outside. The menu is one
  // card still (its layer): the gaps are cut out of it, so what is behind the menu shows there, and they scroll along.

  private static final float NGGRAM_GROUP_GAP = 2f, NGGRAM_GROUP_PADDING = 4f;
  private final java.util.ArrayList<View> nggramGroupStarts = new java.util.ArrayList<>();
  private @Nullable android.graphics.Path nggramGroupCut;
  private @Nullable android.graphics.Paint nggramGroupCutPaint;
  private int nggramGroupCutWidth;

  /** Whether {@link #nggramStartGroup} does anything here (Expressive design, a scrollable menu). */
  public boolean nggramCanGroup () {
    return scrollView != null && NggramExpressive.isEnabled();
  }

  private int nggramGroupSpace () {
    return Screen.dp(NGGRAM_GROUP_GAP) + 2 * Screen.dp(nggramIsCompact() ? NGGRAM_GROUP_PADDING / 2f : NGGRAM_GROUP_PADDING);
  }

  /** A message's popup menu ({@link #nggramSetCompact}): it shares the screen with the message and its reactions. */
  private boolean nggramIsCompact () {
    return nggramItemHeightDp == NGGRAM_COMPACT_ITEM_HEIGHT;
  }

  /** {@code row} (already in the menu, not its first one) begins a new group. */
  public void nggramStartGroup (View row) {
    if (nggramCanGroup() && !nggramGroupStarts.contains(row) && row.getLayoutParams() instanceof MarginLayoutParams) {
      nggramGroupStarts.add(row);
      ((MarginLayoutParams) row.getLayoutParams()).topMargin = nggramGroupSpace();
      row.requestLayout();
    }
  }

  public void nggramStartGroupAt (int index) {
    final View row = itemsLayout.getChildAt(index);
    if (row != null) {
      nggramStartGroup(row);
    }
  }

  /** One group again: before a reused menu is filled. */
  public void nggramClearGroups () {
    for (View row : nggramGroupStarts) {
      if (row.getLayoutParams() instanceof MarginLayoutParams) {
        ((MarginLayoutParams) row.getLayoutParams()).topMargin = 0;
        row.requestLayout();
      }
    }
    nggramGroupStarts.clear();
  }

  /** {@link #getItemsHeight}'s part of the groups' gaps. */
  private int nggramGroupsHeight () {
    int count = 0;
    for (View row : nggramGroupStarts) {
      if (row.getVisibility() != View.GONE && row.getParent() == itemsLayout) {
        count++;
      }
    }
    return count * nggramGroupSpace();
  }

  private void nggramCutGroups (Canvas canvas, int width) {
    if (nggramGroupStarts.isEmpty() || width <= 0) {
      return;
    }
    final float half = Screen.dp(NGGRAM_GROUP_GAP) / 2f, corner = Screen.dpf(NggramExpressive.CORNER_S);
    if (nggramGroupCut == null || nggramGroupCutWidth != width) {
      nggramGroupCutWidth = width;
      nggramGroupCut = new android.graphics.Path();
      nggramGroupCut.addRect(0f, -half - corner, width, half + corner, android.graphics.Path.Direction.CW);
      final android.graphics.Path group = new android.graphics.Path();
      group.addRoundRect(new RectF(0f, -half - corner * 3f, width, -half), corner, corner, android.graphics.Path.Direction.CW);
      group.addRoundRect(new RectF(0f, half, width, half + corner * 3f), corner, corner, android.graphics.Path.Direction.CW);
      nggramGroupCut.op(group, android.graphics.Path.Op.DIFFERENCE);
    }
    if (nggramGroupCutPaint == null) {
      nggramGroupCutPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    }
    // The page's own colour, not a hole: slivers of the messages or pictures under the menu looked like a drawing error
    // Half of it: the whole of it read as white lines on a light menu
    nggramGroupCutPaint.setColor(NggramExpressive.withAlpha(nggramRole(NggramExpressive.SURFACE), .5f));
    for (View row : nggramGroupStarts) {
      if (row.getVisibility() == View.GONE || row.getParent() != itemsLayout) {
        continue;
      }
      final float y = row.getTop() - nggramGroupSpace() / 2f;
      canvas.save();
      canvas.translate(0f, y);
      canvas.drawPath(nggramGroupCut, nggramGroupCutPaint);
      canvas.restore();
    }
  }

  // NGgram: a long menu made short (NggramMenuParts): icons at the top, and rows folded under More, which opens in place

  private @Nullable LinearLayout nggramIconRow;
  private @Nullable com.dpkydv.nggram.appearance.NggramMenuFold nggramFold;

  /** Takes the icons and the fold out again: before a reused menu's rows are filled, which are counted from the first. */
  public void nggramClearParts () {
    if (nggramIconRow != null) {
      itemsLayout.removeView(nggramIconRow);
    }
    if (nggramFold != null) {
      itemsLayout.removeView(nggramFold);
      nggramFold.setOpen(false, false);
    }
  }

  // NGgram: holding an option anywhere on the card arranges the menu where it is (NggramMenuEditor)
  private @Nullable com.dpkydv.nggram.appearance.NggramMenuEditor.Hold nggramHold;

  /** {@code dim}: NggramMenuEditor.DIM_*, whether this menu has a dim behind it. */
  public void nggramSetEditor (@Nullable com.dpkydv.nggram.appearance.NggramMenuEditor.Model model, int dim) {
    nggramHold = model == null ? null : new com.dpkydv.nggram.appearance.NggramMenuEditor.Hold(this, () -> {
      final MotionEvent cancel = com.dpkydv.nggram.appearance.NggramMenuEditor.Hold.newCancel();
      super.dispatchTouchEvent(cancel); // the row under the finger lets go
      cancel.recycle();
      com.dpkydv.nggram.appearance.NggramMenuEditor.open(this, NggramExpressive.isEnabled() ? Screen.dp(PADDING) : 0, false, dim, model);
    });
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    return nggramHold != null && nggramHold.onTouch(e) || super.dispatchTouchEvent(e);
  }

  /** After the menu's rows are in it (More's too): {@code onClick} gets the icons and the folded rows, with their ids. */
  public void nggramSetParts (com.dpkydv.nggram.appearance.NggramMenuParts parts, OnClickListener onClick) {
    nggramSetParts(parts, onClick, 0);
  }

  /** {@code iconsAt}: the row the icons go above (1: under the menu's title). */
  public void nggramSetParts (com.dpkydv.nggram.appearance.NggramMenuParts parts, OnClickListener onClick, int iconsAt) {
    if (scrollView == null) {
      return;
    }
    final View more = parts.moreRowId != 0 ? itemsLayout.findViewById(parts.moreRowId) : null;
    if (more instanceof TextView && more.getParent() == itemsLayout) {
      nggramSetFold((TextView) more, parts, onClick);
    }
    if (parts.quickIds.length > 0) {
      final View first = itemsLayout.getChildAt(iconsAt);
      nggramSetIconRow(parts, onClick, iconsAt);
      if (first != null) {
        nggramStartGroup(first);
      }
    }
  }

  private void nggramSetIconRow (com.dpkydv.nggram.appearance.NggramMenuParts parts, OnClickListener onClick, int at) {
    if (nggramIconRow != null) {
      itemsLayout.removeView(nggramIconRow);
    }
    final int count = parts.quickIds.length;
    final ViewController.OptionItem[] items = new ViewController.OptionItem[count];
    for (int i = 0; i < count; i++) {
      items[i] = new ViewController.OptionItem(parts.quickIds[i], parts.quickTitles[i], ViewController.OptionColor.NORMAL,
        parts.quickIcons != null ? parts.quickIcons[i] : com.dpkydv.nggram.appearance.NggramHeaderMenuIcons.icon(parts.quickIds[i], parts.quickTitles[i]));
    }
    final boolean expressive = NggramExpressive.isEnabled();
    final com.dpkydv.nggram.appearance.NggramQuickRow row = com.dpkydv.nggram.appearance.NggramQuickRow.forMenu(getContext(), onClick, nggramIsCompact() ? 52f : 56f,
      expressive ? nggramRole(NggramExpressive.ON_SURFACE_VARIANT) : forcedTheme != null ? forcedTheme.getColor(ColorId.icon) : Theme.getColor(ColorId.icon),
      expressive ? nggramRole(NggramExpressive.ON_SURFACE) : forcedTheme != null ? forcedTheme.getColor(ColorId.text) : Theme.getColor(ColorId.text));
    row.setItems(items);
    row.setTag(Math.max(count * Screen.dp(count > 4 ? 58f : 64f) + Screen.dp(8f), row.wantedWidth())); // room for the whole name under each icon
    nggramIconRow = row;
    itemsLayout.addView(row, at);
    nggramSeparateIconRow();
  }

  /** What is above the icons (who has seen the message, a read date, the menu's title) is a group of its own. */
  public void nggramSeparateIconRow () {
    if (nggramIconRow != null && itemsLayout.indexOfChild(nggramIconRow) > 0) {
      nggramStartGroup(nggramIconRow);
    }
  }

  private void nggramSetFold (TextView more, com.dpkydv.nggram.appearance.NggramMenuParts parts, OnClickListener onClick) {
    final boolean expressive = NggramExpressive.isEnabled();
    com.dpkydv.nggram.appearance.NggramMenuFold fold = nggramFold;
    if (fold == null) {
      fold = new com.dpkydv.nggram.appearance.NggramMenuFold(getContext(), Drawables.get(getResources(), R.drawable.baseline_keyboard_arrow_down_24));
      fold.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      nggramFold = fold;
    }
    final com.dpkydv.nggram.appearance.NggramMenuFold folded = fold;
    int width = 0;
    for (int i = 0; i < Math.max(parts.foldIds.length, fold.getChildCount()); i++) {
      if (i >= parts.foldIds.length) {
        fold.getChildAt(i).setVisibility(View.GONE);
        continue;
      }
      final int icon = parts.foldIcons != null ? parts.foldIcons[i] : com.dpkydv.nggram.appearance.NggramHeaderMenuIcons.icon(parts.foldIds[i], parts.foldTitles[i]);
      TextView row = (TextView) fold.getChildAt(i);
      if (row == null) {
        row = addItem(parts.foldIds[i], parts.foldTitles[i], icon, null, onClick);
        itemsLayout.removeView(row);
        fold.addView(row);
      } else {
        updateItem(row, parts.foldIds[i], parts.foldTitles[i], icon, onClick, null);
      }
      nggramStyleRow(row, parts.foldIds[i], parts.foldTitles[i], icon == 0);
      width = Math.max(width, (Integer) row.getTag());
    }
    fold.setTag(width); // the menu is as wide as its longest row from the start: it only grows down
    fold.setOpen(false, false);
    final Drawable arrow = fold.arrow();
    arrow.setColorFilter(Paints.getColorFilter(expressive ? nggramRole(NggramExpressive.ON_SURFACE_VARIANT) : forcedTheme != null ? forcedTheme.getColor(ColorId.icon) : Theme.getColor(ColorId.icon)));
    final Drawable[] drawables = more.getCompoundDrawables();
    if (Lang.rtl()) {
      more.setCompoundDrawablesWithIntrinsicBounds(arrow, null, drawables[2], null);
    } else {
      more.setCompoundDrawablesWithIntrinsicBounds(drawables[0], null, arrow, null);
    }
    more.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    more.setTag(more.getMeasuredWidth());
    nggramDescribeFold(more, false);
    more.setOnClickListener(v -> {
      final boolean open = !folded.isOpen();
      nggramFoldRow = open ? more : null;
      folded.setOpen(open, true);
      nggramDescribeFold(more, open);
      com.dpkydv.nggram.NggramHaptics.tick(more);
    });
    nggramFoldRow = null;
    fold.setOnOpened(() -> post(() -> nggramFoldRow = null)); // after its last layout: with Reduce motion that is the only one
    itemsLayout.addView(fold, itemsLayout.indexOfChild(more) + 1);
  }

  /** How much lower each row may get, in dp, so that all of them fit when More is open. */
  private static final float NGGRAM_FOLD_TIGHTEN = 4f;
  /** The rows' height now, px (0: as they were made). */
  private int nggramRowHeight;

  /**
   * More opens in a menu that hasn't room for all its rows ({@code cap} px at most): returns the height for this moment of
   * the motion. When a little is missing the rows get that much lower as it opens, and nothing scrolls. When more is, the
   * menu grows to its cap over the whole motion: it was there halfway before, and only then did the last rows drop out of
   * it, all at once.
   */
  private int nggramFitFold (int cap) {
    final int item = nggramItemHeight();
    final com.dpkydv.nggram.appearance.NggramMenuFold fold = nggramFold;
    if (scrollView == null || fold == null || fold.getParent() != itemsLayout) {
      nggramSetRowHeight(item);
      return cap;
    }
    int closed = getPaddingTop() + getPaddingBottom() + scrollView.getPaddingTop() + scrollView.getPaddingBottom() + itemsLayout.getPaddingTop() + itemsLayout.getPaddingBottom();
    int rows = 0;
    for (int i = 0; i < itemsLayout.getChildCount(); i++) {
      final View v = itemsLayout.getChildAt(i);
      if (v.getVisibility() == View.GONE) {
        continue;
      }
      final MarginLayoutParams params = (MarginLayoutParams) v.getLayoutParams();
      closed += params.topMargin + params.bottomMargin;
      if (v == fold) {
        continue;
      }
      if (nggramIsPlainRow(v)) {
        rows++;
        closed += item;
      } else {
        closed += params.height > 0 ? params.height : v.getMeasuredHeight();
      }
    }
    int folded = 0;
    for (int i = 0; i < fold.getChildCount(); i++) {
      if (fold.getChildAt(i).getVisibility() != View.GONE) {
        folded++;
      }
    }
    rows += folded;
    final int missing = cap == Integer.MAX_VALUE ? 0 : closed + folded * item - cap;
    if (missing <= 0 || closed >= cap) {
      nggramSetRowHeight(item);
      return cap;
    }
    final float factor = fold.openFactor();
    if (missing <= rows * Screen.dp(NGGRAM_FOLD_TIGHTEN)) {
      nggramSetRowHeight(item - Math.round((float) Math.ceil(missing / (float) rows) * factor));
      return cap;
    }
    nggramSetRowHeight(item);
    return closed + Math.round((cap - closed) * factor);
  }

  private boolean nggramIsPlainRow (View v) {
    final int height = v instanceof TextView ? v.getLayoutParams().height : 0;
    return height > 0 && (height == nggramItemHeight() || height == nggramRowHeight);
  }

  /** While the menu measures itself, before its rows do. */
  private void nggramSetRowHeight (int height) {
    if (height == (nggramRowHeight != 0 ? nggramRowHeight : nggramItemHeight())) {
      return;
    }
    for (ViewGroup rows : new ViewGroup[] {itemsLayout, nggramFold}) {
      for (int i = 0; rows != null && i < rows.getChildCount(); i++) {
        final View v = rows.getChildAt(i);
        if (nggramIsPlainRow(v)) {
          v.getLayoutParams().height = height;
          v.forceLayout();
        }
      }
      if (rows != null) {
        rows.forceLayout();
      }
    }
    if (scrollView != null) {
      scrollView.forceLayout();
    }
    nggramRowHeight = height;
  }

  /** More's row while its rows open. */
  private @Nullable View nggramFoldRow;
  /** This many rows under More come into sight by themselves; the others scroll. */
  private static final int NGGRAM_FOLD_ROWS_IN_SIGHT = 4;

  /**
   * The rows opening under More at the end of a menu that can't grow any more scroll into sight as they open, in the same
   * motion. Only a few of them: a menu with More near its top stays where it is. (All of them, once it had opened, pushed
   * the icons at the top out of the card.)
   */
  private void nggramFollowFold () {
    final View more = nggramFoldRow;
    if (more == null || nggramFold == null || scrollView == null || nggramFold.getParent() != itemsLayout) {
      return;
    }
    final int wanted = Math.min(nggramFold.getHeight(), nggramItemHeight() * NGGRAM_FOLD_ROWS_IN_SIGHT);
    final int hidden = nggramFold.getTop() + wanted - (scrollView.getScrollY() + scrollView.getHeight());
    final int by = Math.min(hidden, more.getTop() - scrollView.getScrollY());
    if (by > 0) {
      scrollView.scrollBy(0, by);
    }
  }

  /** The rows under More ({@link #nggramSetParts}). */
  public java.util.List<TextView> nggramFoldRows () {
    final java.util.ArrayList<TextView> rows = new java.util.ArrayList<>();
    if (nggramFold != null) {
      for (int i = 0; i < nggramFold.getChildCount(); i++) {
        rows.add((TextView) nggramFold.getChildAt(i));
      }
    }
    return rows;
  }

  private static void nggramDescribeFold (View more, boolean open) {
    androidx.core.view.ViewCompat.setStateDescription(more, Lang.getString(open ? R.string.NggramMenuFoldOpen : R.string.NggramMenuFoldClosed));
  }

  /** The row {@code id} as the menus have it: in line with the rows that have icons, a destructive one in the error color. */
  public void nggramStyleRow (TextView row, int id, CharSequence title, boolean blankIcon) {
    if (!NggramExpressive.isEnabled()) {
      return;
    }
    if (blankIcon) {
      com.dpkydv.nggram.appearance.NggramCompactMenu.addIconSpace(row);
    }
    if (com.dpkydv.nggram.appearance.NggramHeaderMenuIcons.isDestructive(id, title)) {
      final int error = nggramRole(NggramExpressive.ERROR);
      row.setTextColor(error);
      for (Drawable d : row.getCompoundDrawables()) {
        if (d != null) {
          d.setColorFilter(Paints.getColorFilter(error));
        }
      }
    }
  }

  /** NGgram: whether a finger at {@code x}, {@code y} in {@code v} is over the menu's card. */
  public boolean nggramIsInside (View v, float x, float y) {
    int[] at = Views.getLocationOnScreen(v); // one array for every call: read before the next
    final float screenX = at[0] + x, screenY = at[1] + y;
    at = Views.getLocationOnScreen(this);
    final float left = screenX - at[0], top = screenY - at[1];
    return left >= 0f && left < getWidth() * getScaleX() && top >= 0f && top < getHeight() * getScaleY() - Screen.dp(4f);
  }

  /** NGgram: no row is lit any more. */
  public void nggramClearSelection () {
    setSelectedIndex(-1);
  }

  /** NGgram: the rows that take room in the menu. */
  private int getVisibleItemCount () {
    int count = 0;
    final int childCount = itemsLayout.getChildCount();
    for (int i = 0; i < childCount; i++) {
      View v = itemsLayout.getChildAt(i);
      if (v != null && v.getVisibility() != View.GONE) {
        count++;
      }
    }
    return count;
  }

  public void onApply () {
    if (lastSelectedIndex != -1) {
      // NGgram: lastSelectedIndex is a slot among the visible rows
      int slot = 0;
      final int childCount = itemsLayout.getChildCount();
      for (int i = 0; i < childCount; i++) {
        View v = itemsLayout.getChildAt(i);
        if (v == null || v.getVisibility() == View.GONE) {
          continue;
        }
        if (slot == lastSelectedIndex) {
          v.callOnClick();
          break;
        }
        slot++;
      }
    }
  }

  // NGgram: the view that opened this menu (a header), so the menu opens at it and not at the window's edge: in two panes
  // or next to the navigation rail the header is narrower than the window the menu's popup covers

  private @Nullable View nggramAnchorView;
  private int nggramAnchorButtonIndex;

  /** Anchors the menu to {@code anchor}: its end (ANCHOR_MODE_RIGHT, less {@code buttonIndex} buttons) or start (ANCHOR_MODE_HEADER). */
  public void nggramSetAnchorView (@Nullable View anchor, int buttonIndex) {
    this.nggramAnchorView = anchor;
    this.nggramAnchorButtonIndex = buttonIndex;
  }

  /** Moves the laid out menu to its anchor view (screen positions: the menu's popup may be a window of its own). */
  private void nggramApplyAnchor () {
    final View anchor = nggramAnchorView;
    if (anchor == null || !(getParent() instanceof View) || anchor.getWindowToken() == null || anchor.getMeasuredWidth() <= 0) {
      return;
    }
    if (anchorMode != ANCHOR_MODE_RIGHT && anchorMode != ANCHOR_MODE_HEADER) {
      return;
    }
    // Views.getLocationOnScreen shares one array: each value is copied right away
    final int anchorLeft = Views.getLocationOnScreen(anchor)[0];
    final int anchorRight = anchorLeft + anchor.getMeasuredWidth();
    final int parentLeft = Views.getLocationOnScreen((View) getParent())[0];
    final int left = parentLeft + getLeft(), right = parentLeft + getRight(); // the menu's place without translation
    final boolean rtl = Lang.rtl();
    final float translationX;
    if (anchorMode == ANCHOR_MODE_RIGHT) {
      final int buttons = Screen.dp(49f) * nggramAnchorButtonIndex;
      translationX = rtl ? anchorLeft + buttons - left : anchorRight - buttons - right;
    } else {
      translationX = rtl ? anchorRight - Screen.dp(46f) - right : anchorLeft + Screen.dp(46f) - left;
    }
    if (getTranslationX() != translationX) {
      setTranslationX(translationX);
    }
  }

  // NGgram: anchored placement. A menu opened from a view (HapticMenuHelper: Send and the other send buttons, Send as;
  // NggramR5Chat.showMenu: list rows, the reply bar) measures and places itself: its visible card 8dp above the anchor
  // (or below it, see the placements), never above the status bar or the display cutout + 8dp, never under the
  // navigation bar, the keyboard or a chat's in-app emoji panel + 8dp, inside the window's sides (and the chat pane's)
  // + 8dp; the rows that don't fit scroll (a scrollable menu). The height is capped while measuring and checked again
  // before every frame (a measure in the pass that moves the anchor still sees its old place); the place is set in
  // onLayout from the menu's laid out (untransformed) place, before the reveal starts, so the opening scale can't move
  // it, and again on every frame its anchor moves (the composer while the keyboard or the emoji panel opens or closes).

  /** {@link #nggramSetPopupAnchor(View, Rect, int)}: above the anchor unless not even two rows fit there and below has more room. */
  public static final int NGGRAM_PLACE_PREFER_ABOVE = NggramPopupBounds.PLACE_PREFER_ABOVE;
  /** {@link #nggramSetPopupAnchor(View, Rect, int)}: above the anchor when the whole menu fits there, else below when it does there, else the side with more room. */
  public static final int NGGRAM_PLACE_FIT = NggramPopupBounds.PLACE_FIT;

  private @Nullable View nggramPopupAnchor;
  private @Nullable Rect nggramPopupAnchorBounds;
  private int nggramPlacement = NGGRAM_PLACE_PREFER_ABOVE;
  private boolean nggramOpensUp = true, nggramDirectionLatched;
  private int nggramLatchedWidth, nggramLatchedHeight;
  private boolean nggramBoundToSafeArea;
  private int nggramMaxHeight;
  private int nggramMeasuredCap = Integer.MAX_VALUE, nggramWidthCap = Integer.MAX_VALUE;
  private float nggramMeasuredTranslationY;
  /** The visible card is flush with the view's top and bottom (Expressive design); the legacy 9-patch has ~8dp of shadow there. */
  private boolean nggramFlushCard = NggramExpressive.isEnabled();
  private final Rect nggramAnchorRect = new Rect(), nggramSafeRect = new Rect();
  private final Rect nggramPlacedAnchorRect = new Rect(), nggramPlacedSafeRect = new Rect();
  private final int[] nggramPane = new int[2], nggramLocation = new int[2];
  /** The chat the anchor is in (its in-app emoji panel is no room for the menu), looked up once the anchor is measured. */
  private @Nullable MessagesController nggramAnchorChat;
  private boolean nggramAnchorChatResolved, nggramAnchorLost;

  /**
   * NGgram: {@link #nggramSetPopupAnchor(View, Rect, int)} at the whole {@code anchor} with
   * {@link #NGGRAM_PLACE_PREFER_ABOVE}: for buttons at the bottom of the screen (Send and the other send buttons).
   */
  public void nggramSetPopupAnchor (@Nullable View anchor) {
    nggramSetPopupAnchor(anchor, null, NGGRAM_PLACE_PREFER_ABOVE);
  }

  /**
   * NGgram: the menu measures and places itself at {@code anchor} (null: back to its gravity and translation). Use it
   * with a scrollable menu ({@code new MenuMoreWrap(context, true)}): the rows that don't fit scroll. Call before
   * {@code PopupLayout.showMoreView}; the menu's translation and pivots are its own from then on (PopupLayout keeps
   * them).
   * <p>
   * Vertically: the visible card's bottom {@link NggramPopupBounds#MARGIN} dp above the anchor's top, or its top that
   * far below the anchor's bottom, by {@code placement} ({@link #NGGRAM_PLACE_PREFER_ABOVE} or {@link #NGGRAM_PLACE_FIT});
   * never above the status bar or the display cutout + 8dp, nor under the navigation bar, the keyboard or (an anchor in
   * a chat) the in-app emoji panel + 8dp (the height is capped to the room on its side, at least one row). The
   * direction stays while the menu is open (chosen again when its popup's size changes: folding, rotation).
   * <p>
   * Horizontally by the anchor mode: ANCHOR_MODE_RIGHT puts the card's end edge on the anchor's end edge,
   * ANCHOR_MODE_HEADER the start edges, ANCHOR_MODE_CENTER centres it on the anchor (inside the anchor's span when the
   * menu is narrower than it, e.g. a row in its pane; with Expressive design off, a menu wider than its anchor shows
   * its tail under the anchor's centre when it opens above). Always inside the window's sides + 8dp, and inside the
   * chat pane's (two panes, the navigation rail) + 8dp when the anchor is in it and the menu fits there.
   * <p>
   * The pivots face the anchor. The menu follows the anchor while it moves (the composer while the keyboard or the
   * in-app emoji panel opens or closes); its popup hides when the anchor goes away while it shows (the chat list's
   * pane removed on folding).
   *
   * @param boundsInAnchor the part of the anchor to open at, in the anchor's own coordinates (e.g. one bubble in a full
   *                       width row), or null for the whole anchor
   */
  public void nggramSetPopupAnchor (@Nullable View anchor, @Nullable Rect boundsInAnchor, int placement) {
    this.nggramPopupAnchor = anchor;
    this.nggramPopupAnchorBounds = boundsInAnchor != null ? new Rect(boundsInAnchor) : null;
    this.nggramPlacement = placement;
    this.nggramDirectionLatched = false;
    this.nggramAnchorChat = null;
    this.nggramAnchorChatResolved = false;
    this.nggramAnchorLost = false;
    requestLayout();
  }

  /** NGgram: whether the menu places itself at a popup anchor ({@link #nggramSetPopupAnchor(View, Rect, int)}). */
  public boolean nggramHasPopupAnchor () {
    return nggramPopupAnchor != null;
  }

  /** NGgram: whether the anchored menu opens above its anchor (as last measured). */
  public boolean nggramOpensAbove () {
    return nggramOpensUp;
  }

  /** NGgram: the tallest the menu may get, in px (0: no cap of its own); the rows that don't fit scroll (scrollable menus). */
  public void nggramSetMaxHeight (int maxHeight) {
    if (this.nggramMaxHeight != maxHeight) {
      this.nggramMaxHeight = maxHeight;
      requestLayout();
    }
  }

  /**
   * NGgram: for a menu placed by its gravity and translation (the app bar's ⋮ menus): its height is capped so its visible
   * card ends 8dp above the navigation bar or the keyboard (and its width to the window less the side insets); the rows
   * that don't fit scroll (scrollable menus). Its translationY counts, also when it changes later.
   */
  public void nggramSetBoundToSafeArea (boolean bound) {
    if (this.nggramBoundToSafeArea != bound) {
      this.nggramBoundToSafeArea = bound;
      requestLayout();
    }
  }

  /**
   * NGgram: the visible card's inset from the view's sides: the Expressive container's InsetDrawable, the 9-patch's
   * shadow. Public for menus their owner places (the message popup lines the card up with the message).
   */
  public int nggramCardInsetX () {
    return Screen.dp(PADDING);
  }

  /** NGgram: the visible card's inset from the view's top and bottom. */
  public int nggramCardInsetY () {
    return nggramFlushCard ? 0 : Screen.dp(PADDING);
  }

  private static int nggramMinHeight () {
    return Screen.dp(ITEM_HEIGHT + PADDING * 2);
  }

  /** The anchor's and the safe area's rects in the parent's (popup's) coordinates; false when there is nothing to anchor to. */
  private boolean nggramMeasurePopupAnchor () {
    final View anchor = nggramPopupAnchor;
    if (anchor == null || !(getParent() instanceof View)) {
      return false;
    }
    final View parent = (View) getParent();
    if (!NggramPopupBounds.anchorRectIn(anchor, nggramPopupAnchorBounds, parent, nggramAnchorRect)) {
      return false;
    }
    NggramPopupBounds.safeRect(parent, 0, nggramSafeRect);
    nggramExcludeInAppPanel(anchor, parent);
    return true;
  }

  /**
   * An anchor in a chat: the safe area ends 8dp above Telegram X's in-app emoji / sticker / formatting panel, a view of
   * the chat and not an inset, so the panel is no room for the menu (it opens above Send, as with the system keyboard).
   */
  private void nggramExcludeInAppPanel (View anchor, View parent) {
    if (!nggramAnchorChatResolved) {
      final ViewController<?> c = ViewController.findAncestor(anchor);
      nggramAnchorChat = c instanceof MessagesController ? (MessagesController) c : null;
      nggramAnchorChatResolved = true;
    }
    final int panelTop = nggramAnchorChat != null ? nggramAnchorChat.nggramInAppKeyboardTop() : -1; // in the chat's window
    if (panelTop <= 0) {
      return;
    }
    // Into the popup's coordinates through the screen (the popup may be a window of its own)
    anchor.getLocationOnScreen(nggramLocation);
    final int anchorScreenY = nggramLocation[1];
    anchor.getLocationInWindow(nggramLocation);
    final int windowScreenY = anchorScreenY - nggramLocation[1];
    parent.getLocationOnScreen(nggramLocation);
    final int bottom = windowScreenY + panelTop - nggramLocation[1] - Screen.dp(NggramPopupBounds.MARGIN);
    nggramSafeRect.bottom = Math.max(nggramSafeRect.top, Math.min(nggramSafeRect.bottom, bottom));
  }

  /** The view height that fits above the anchor (its card 8dp above it, the card's top at the safe top). */
  private int nggramRoomAbove () {
    final int sy = nggramCardInsetY();
    return (nggramAnchorRect.top - Screen.dp(NggramPopupBounds.MARGIN) + sy) - (nggramSafeRect.top - sy);
  }

  /** The view height that fits below the anchor. */
  private int nggramRoomBelow () {
    final int sy = nggramCardInsetY();
    return (nggramSafeRect.bottom + sy) - (nggramAnchorRect.bottom + Screen.dp(NggramPopupBounds.MARGIN) - sy);
  }

  /** NGgram: the anchored menu may move over its anchor (inside the safe area) rather than scroll while the screen has room for it. */
  private boolean nggramMayCoverAnchor;

  /** NGgram: {@link #nggramMayCoverAnchor} (the compact menus, NggramCompactMenu, as official Telegram's popups). */
  public void nggramSetMayCoverAnchor (boolean mayCover) {
    if (this.nggramMayCoverAnchor != mayCover) {
      this.nggramMayCoverAnchor = mayCover;
      requestLayout();
    }
  }

  /** The view height the anchored menu may take on its side: the room there, or (may cover the anchor) all of it up to the safe area's height. */
  private int nggramSideRoom () {
    int room = nggramOpensUp ? nggramRoomAbove() : nggramRoomBelow();
    if (nggramMayCoverAnchor) {
      room = Math.max(room, Math.min(getItemsHeight(), nggramSafeRect.height() + 2 * nggramCardInsetY()));
    }
    return room;
  }

  /** The height cap of this measure (Integer.MAX_VALUE: none); also sets the width cap and, anchored, the direction. */
  private int nggramMeasureCap () {
    int cap = nggramMaxHeight > 0 ? nggramMaxHeight : Integer.MAX_VALUE;
    nggramWidthCap = Integer.MAX_VALUE;
    if (nggramMeasurePopupAnchor()) {
      // Folded, unfolded or rotated: the direction is chosen again in nggramPlaceAtPopupAnchor (here the popup and the
      // anchor still have their old size and place), and nggramTrack measures again for the new side's room
      final int roomAbove = nggramRoomAbove(), roomBelow = nggramRoomBelow();
      if (!nggramDirectionLatched) {
        nggramOpensUp = NggramPopupBounds.opensAbove(roomAbove, roomBelow, getItemsHeight(), nggramPlacement);
      }
      cap = Math.min(cap, Math.max(nggramMinHeight(), nggramSideRoom()));
      nggramWidthCap = nggramSafeRect.width() + 2 * nggramCardInsetX();
    } else if (nggramBoundToSafeArea && getParent() instanceof View) {
      final View parent = (View) getParent();
      NggramPopupBounds.safeRect(parent, 0, nggramSafeRect);
      // Gravity TOP: the menu's laid out top is its top margin; its translation moves it down from there
      final int layoutTop = parent.getPaddingTop() + (getLayoutParams() instanceof MarginLayoutParams ? ((MarginLayoutParams) getLayoutParams()).topMargin : 0);
      nggramMeasuredTranslationY = getTranslationY();
      cap = Math.min(cap, Math.max(nggramMinHeight(), nggramSafeRect.bottom + nggramCardInsetY() - layoutTop - Math.round(getTranslationY())));
      nggramWidthCap = nggramSafeRect.width() + 2 * nggramCardInsetX();
    }
    nggramMeasuredCap = cap;
    return cap;
  }

  /** Places the laid out menu at its popup anchor (translation from its laid out place: no scale error, safe to repeat). */
  private void nggramPlaceAtPopupAnchor () {
    if (!nggramMeasurePopupAnchor()) {
      if (nggramDirectionLatched) {
        nggramDismissForLostAnchor(); // placed before: the anchor went away while the menu shows
      }
      return;
    }
    final View parent = (View) getParent();
    if (nggramDirectionLatched && (parent.getWidth() != nggramLatchedWidth || parent.getHeight() != nggramLatchedHeight)) {
      // Folded, unfolded or rotated: the direction is chosen again from the new layout (the popup's and the anchor's);
      // nggramTrack then measures again for the room on that side
      nggramOpensUp = NggramPopupBounds.opensAbove(nggramRoomAbove(), nggramRoomBelow(), getItemsHeight(), nggramPlacement);
    }
    nggramDirectionLatched = true;
    nggramLatchedWidth = parent.getWidth();
    nggramLatchedHeight = parent.getHeight();
    nggramPlacedAnchorRect.set(nggramAnchorRect);
    nggramPlacedSafeRect.set(nggramSafeRect);
    final int width = getMeasuredWidth(), height = getMeasuredHeight();
    if (width <= 0 || height <= 0) {
      return;
    }
    final int sx = nggramCardInsetX(), sy = nggramCardInsetY();
    final int gap = Screen.dp(NggramPopupBounds.MARGIN);
    final boolean rtl = Lang.rtl();

    int top = nggramOpensUp ? nggramAnchorRect.top - gap + sy - height : nggramAnchorRect.bottom + gap - sy;
    top = Math.max(nggramSafeRect.top - sy, Math.min(top, nggramSafeRect.bottom + sy - height)); // the top edge wins

    int minLeft = nggramSafeRect.left - sx, maxLeft = nggramSafeRect.right + sx - width;
    if (nggramChatPaneRange(parent, width, sx) && Math.max(minLeft, nggramPane[0]) <= Math.min(maxLeft, nggramPane[1])) {
      // An anchor in the chat pane (two panes, the navigation rail): the card stays in that pane too (Send as)
      minLeft = Math.max(minLeft, nggramPane[0]);
      maxLeft = Math.min(maxLeft, nggramPane[1]);
    }
    int left;
    switch (anchorMode) {
      case ANCHOR_MODE_CENTER: {
        left = nggramAnchorRect.centerX() - width / 2;
        if (width <= nggramAnchorRect.width()) {
          // Inside the anchor's own span (a row in its pane with two panes open)
          minLeft = Math.max(minLeft, nggramAnchorRect.left);
          maxLeft = Math.min(maxLeft, nggramAnchorRect.right - width);
        }
        break;
      }
      case ANCHOR_MODE_HEADER: {
        left = rtl ? nggramAnchorRect.right + sx - width : nggramAnchorRect.left - sx; // the start edges
        break;
      }
      case ANCHOR_MODE_RIGHT:
      default: {
        left = rtl ? nggramAnchorRect.left - sx : nggramAnchorRect.right + sx - width; // the end edges
        break;
      }
    }
    left = Math.max(minLeft, Math.min(left, maxLeft));

    setTranslationX(left - getLeft());
    setTranslationY(top - getTop());
    setPivotX(Math.max(sx, Math.min(width - sx, nggramAnchorRect.centerX() - left)));
    // NGgram: moved over its anchor (nggramMayCoverAnchor), it still grows out of the anchor's edge, with no tail
    final boolean coversAnchor = nggramMayCoverAnchor && (nggramOpensUp ? top + height - sy > nggramAnchorRect.top : top + sy < nggramAnchorRect.bottom);
    if (coversAnchor) {
      setPivotY(Math.max(sy, Math.min(height - sy, (nggramOpensUp ? nggramAnchorRect.top : nggramAnchorRect.bottom) - top)));
    } else {
      setPivotY(nggramOpensUp ? height - sy : sy);
    }

    int tailX = -1;
    if (anchorMode == ANCHOR_MODE_CENTER && nggramOpensUp && !coversAnchor && !nggramFlushCard && nggramAnchorRect.width() < width) {
      tailX = Math.max(sx + Screen.dp(16f), Math.min(width - sx - Screen.dp(16f), nggramAnchorRect.centerX() - left));
    }
    if (bubbleTailX != tailX) {
      bubbleTailX = tailX;
      invalidate();
    }
  }

  /**
   * The menu's left edges ({@link #nggramPane}: [0] the least, [1] the most, in the popup's coordinates) that keep its
   * card ({@code width} wide, {@code sx} inside its sides) 8dp inside the chat pane; false when the anchor is not in
   * the chat pane, there is no pane (one pane, no navigation rail) or the menu is wider than the pane.
   */
  private boolean nggramChatPaneRange (View parent, int width, int sx) {
    final View anchor = nggramPopupAnchor;
    if (anchor == null) {
      return false;
    }
    NggramR5Composer.paneInsets(anchor, nggramPane);
    if (nggramPane[0] <= 0 && nggramPane[1] <= 0) {
      return false;
    }
    final RootFrameLayout root = Views.findAncestor(anchor, RootFrameLayout.class, true);
    if (root == null) {
      return false;
    }
    // paneInsets is from the root's sides: into the popup's coordinates through the screen
    final int insetLeft = nggramPane[0], insetRight = nggramPane[1];
    root.getLocationOnScreen(nggramLocation);
    final int rootX = nggramLocation[0];
    parent.getLocationOnScreen(nggramLocation);
    final int paneLeft = rootX + insetLeft - nggramLocation[0];
    final int paneRight = rootX + root.getMeasuredWidth() - insetRight - nggramLocation[0];
    final int anchorX = nggramAnchorRect.centerX();
    if (anchorX < paneLeft || anchorX > paneRight) {
      return false; // the anchor is in the other pane (the chat list)
    }
    final int margin = Screen.dp(NggramPopupBounds.MARGIN);
    nggramPane[0] = paneLeft + margin - sx;
    nggramPane[1] = paneRight - margin + sx - width;
    return nggramPane[0] <= nggramPane[1];
  }

  /** The anchor went away while the menu shows (the chat list's pane removed on folding): its popup hides, once. */
  private void nggramDismissForLostAnchor () {
    if (nggramPopupAnchor == null || nggramAnchorLost) {
      return;
    }
    final PopupLayout popup = PopupLayout.parentOf(this);
    if (popup != null) {
      nggramAnchorLost = true;
      post(() -> popup.hideWindow(true)); // not from inside a layout or a pre-draw pass
    }
  }

  private final ViewTreeObserver.OnPreDrawListener nggramTracker = () -> {
    nggramTrack();
    return true;
  };

  /** Before each frame: follows a moving anchor, measuring again when the room on the menu's side changes its height. */
  private void nggramTrack () {
    if (nggramPopupAnchor != null) {
      if (!nggramDirectionLatched || isLayoutRequested()) {
        return;
      }
      if (!nggramMeasurePopupAnchor()) {
        nggramDismissForLostAnchor();
        return;
      }
      if (!nggramAnchorRect.equals(nggramPlacedAnchorRect) || !nggramSafeRect.equals(nggramPlacedSafeRect)) {
        nggramPlaceAtPopupAnchor(); // now, at the current height (a new measure places it again)
      }
      // The cap from the current layout, also when the anchor is where the last layout put the menu: the measure in
      // the pass that moved it (the keyboard hiding, a fold or a rotation) still saw its old place and the old size
      final int cap = Math.min(nggramMaxHeight > 0 ? nggramMaxHeight : Integer.MAX_VALUE, Math.max(nggramMinHeight(), nggramSideRoom()));
      if (cap != nggramMeasuredCap && Math.min(cap, getItemsHeight()) != getMeasuredHeight()) {
        requestLayout();
      }
    } else if (nggramBoundToSafeArea && getTranslationY() != nggramMeasuredTranslationY && !isLayoutRequested()) {
      requestLayout();
    }
  }

  private void nggramInvalidateSelection () {
    invalidate();
    if (itemsLayout != null && itemsLayout != this) {
      itemsLayout.invalidate(); // the wrap is a hardware layer: the scroll view's column redraws its own highlight
    }
  }

  /** NGgram: the drag-to-select highlight on the visible rows' slots: the first at ({@code x}, {@code y}), each {@code width} wide. */
  private void nggramDrawSelection (Canvas canvas, int x, int y, int width) {
    if (lastSelectedIndex == -1) {
      return;
    }
    final int itemHeight = Screen.dp(nggramItemHeightDp);
    final int count = getVisibleItemCount(); // slots of the visible rows (see processMoveEvent)
    final float factor = factorAnimator.getFactor();
    if (NggramExpressive.isEnabled()) {
      // The same rounded state layer as a press
      final int baseColor = nggramRole(NggramExpressive.ON_SURFACE); // M3E r6: the forced theme's scheme over media
      for (int i = 0; i < count; i++) {
        final float alpha = MathUtils.clamp(1f - Math.abs(factor - i));
        if (alpha > 0f) {
          final View row = scrollView != null ? nggramRowAt(i) : null; // where the row is: groups and taller rows move it
          canvas.save();
          canvas.translate(x, row != null ? y + row.getTop() : y + itemHeight * i);
          nggramDrawItemPill(canvas, width, row != null ? row.getHeight() : itemHeight, NggramExpressive.withAlpha(baseColor, alpha * NggramExpressive.STATE_PRESSED));
          canvas.restore();
        }
      }
    } else {
      for (int i = 0; i < count; i++) {
        final float alpha = MathUtils.clamp(1f - Math.abs(factor - i));
        if (alpha > 0f) {
          canvas.drawRect(x, y + itemHeight * i, x + width, y + itemHeight * (i + 1), Paints.fillingPaint(ColorUtils.alphaColor(alpha * 0.05f, Theme.getColor(ColorId.text))));
        }
      }
    }
  }

  private void setSelectedIndex (int index) {
    if (index == lastSelectedIndex) return;
    if (index != -1) {
      com.dpkydv.nggram.NggramHaptics.tick(this); // NGgram: a tick per row under the finger (both looks)
    }
    if (lastSelectedIndex == -1 || index == -1) {
      factorAnimator.forceFactor(index);
    } else {
      factorAnimator.animateTo(index);
    }
    lastSelectedIndex = index;
    nggramInvalidateSelection(); // NGgram: the scroll view's column too
  }

  // NGgram: Material 3 Expressive menu item shapes: a 4dp inset with medium (12dp) corners,
  // used for the press ripple, the drag highlight and the checked pill.

  private static void nggramDrawItemPill (Canvas canvas, int width, int height, int color) {
    final int inset = Screen.dp(4f);
    final float radius = Screen.dp(NggramExpressive.CORNER_M);
    RectF rectF = Paints.getRectF();
    rectF.set(inset, inset, width - inset, height - inset);
    canvas.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(color));
  }

  /** NGgram M3E r6: {@code role} in the current theme, or in the forced theme's scheme (a menu over media). */
  private int nggramRole (int role) {
    return com.dpkydv.nggram.appearance.NggramR6B3Shell.color(role, forcedTheme);
  }

  /** NGgram M3E r6: rows made checkable since this menu was last filled (updateItem makes them plain again). */
  private final java.util.ArrayList<View> nggramCheckable = new java.util.ArrayList<>();

  /**
   * NGgram M3E r6: makes the row {@code id} a checkable menu item (a selection menu's "Show as one chat"): checked, it
   * sits on a secondaryContainer pill with a leading check, the label in onSecondaryContainer; unchecked, it is a
   * plain row. Call after the menu is filled (before it is laid out). Nothing with Expressive design off.
   */
  public void nggramSetCheckable (int id, boolean checked) {
    if (!NggramExpressive.isEnabled()) {
      return;
    }
    View view = null;
    for (int i = 0; i < itemsLayout.getChildCount(); i++) {
      if (itemsLayout.getChildAt(i).getId() == id) {
        view = itemsLayout.getChildAt(i);
        break;
      }
    }
    if (!(view instanceof TextView)) {
      return;
    }
    final TextView row = (TextView) view;
    if (!nggramCheckable.contains(row)) {
      nggramCheckable.add(row);
    }
    if (checked) {
      Drawable check = Drawables.get(getResources(), com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_check_24));
      if (check != null) {
        check.setColorFilter(Paints.getColorFilter(nggramRole(NggramExpressive.ON_SECONDARY_CONTAINER)));
      }
      if (Lang.rtl()) {
        row.setCompoundDrawablesWithIntrinsicBounds(null, null, check, null);
      } else {
        row.setCompoundDrawablesWithIntrinsicBounds(check, null, null, null);
      }
      row.setTextColor(nggramRole(NggramExpressive.ON_SECONDARY_CONTAINER));
      final int paddingLeft = row.getPaddingLeft(), paddingTop = row.getPaddingTop(), paddingRight = row.getPaddingRight(), paddingBottom = row.getPaddingBottom();
      final float radius = Screen.dp(NggramExpressive.CORNER_M);
      final int inset = Screen.dp(4f);
      GradientDrawable pill = new GradientDrawable();
      pill.setColor(nggramRole(NggramExpressive.SECONDARY_CONTAINER));
      pill.setCornerRadius(radius);
      GradientDrawable mask = new GradientDrawable();
      mask.setColor(0xffffffff);
      mask.setCornerRadius(radius);
      ViewUtils.setBackground(row, new RippleDrawable(ColorStateList.valueOf(NggramExpressive.withAlpha(nggramRole(NggramExpressive.ON_SECONDARY_CONTAINER), NggramExpressive.STATE_PRESSED)),
        new InsetDrawable(pill, inset), new InsetDrawable(mask, inset)));
      row.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
    } else {
      row.setTextColor(nggramRole(NggramExpressive.ON_SURFACE));
      nggramSetItemBackground(row);
    }
    row.setSelected(checked);
    row.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    row.setTag(row.getMeasuredWidth());
    requestLayout();
  }

  private void nggramSetItemBackground (View view) {
    final float radius = Screen.dp(NggramExpressive.CORNER_M);
    GradientDrawable mask = new GradientDrawable();
    mask.setColor(0xffffffff);
    mask.setCornerRadius(radius);
    final int baseColor = nggramRole(NggramExpressive.ON_SURFACE); // NGgram M3E r6: the forced theme's scheme over media
    final int inset = Screen.dp(4f);
    RippleDrawable ripple = new RippleDrawable(ColorStateList.valueOf(NggramExpressive.withAlpha(baseColor, NggramExpressive.STATE_PRESSED)), null, new InsetDrawable(mask, inset));
    // NGgram: setBackground copies the drawable's padding (the mask's 4dp inset) onto the view,
    // which pushed the labels to 4dp from the container edge. Keep the item's own padding.
    final int paddingLeft = view.getPaddingLeft(), paddingTop = view.getPaddingTop(), paddingRight = view.getPaddingRight(), paddingBottom = view.getPaddingBottom();
    ViewUtils.setBackground(view, ripple);
    view.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
  }

  private int bubbleTailX = -1;

  public void setBubbleTailX (int bubbleTailX) {
    this.bubbleTailX = bubbleTailX;
    invalidate();
  }

  @Override
  protected void onDraw (Canvas canvas) {
    if (bubbleTailX > 0 && !NggramExpressive.isEnabled()) { // NGgram: Material 3 menus have no tail
      float cx = bubbleTailX;
      float cy = getMeasuredHeight() - Screen.dp(PADDING);
      canvas.save();
      canvas.rotate(45f, cx, cy);
      canvas.drawRect(
        cx - Screen.dp(4.5f),
        cy - Screen.dp(4.5f),
        cx + Screen.dp(4.5f),
        cy + Screen.dp(4.5f),
        Paints.fillingPaint(forcedTheme != null ? forcedTheme.getColor(ColorId.overlayFilling) : Theme.headerFloatBackgroundColor()) // NGgram: the card's own color (bg_popup_fixed tinted with overlayFilling)
      );
      canvas.restore();
    }

    if (itemsLayout == this) {
      // NGgram: the drag-to-select highlight (a scrollable menu draws it in its scroll view's column)
      nggramDrawSelection(canvas, Screen.dp(PADDING), Screen.dp(PADDING), getMeasuredWidth() - Screen.dp(PADDING) * 2);
    }


    super.onDraw(canvas);
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    complexAvatarReceiver.attach();
    getViewTreeObserver().addOnPreDrawListener(nggramTracker); // NGgram: follows a moving anchor
    if (scrollView != null) {
      scrollView.scrollTo(0, 0); // NGgram: a reused menu shows its first rows again
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    getViewTreeObserver().removeOnPreDrawListener(nggramTracker); // NGgram: still the window's observer here
    super.onDetachedFromWindow();
    complexAvatarReceiver.detach();
  }
}