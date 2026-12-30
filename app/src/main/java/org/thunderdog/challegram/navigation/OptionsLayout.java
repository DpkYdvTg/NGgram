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
 * File created on 26/03/2016 at 23:51
 */
package org.thunderdog.challegram.navigation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.dpkydv.nggram.appearance.NggramExpressive;

import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeDelegate;
import org.thunderdog.challegram.theme.ThemeListenerList;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.text.TextEntity;
import org.thunderdog.challegram.widget.CustomTextView;
import org.thunderdog.challegram.widget.EmojiTextView;
import org.thunderdog.challegram.widget.RootFrameLayout;

import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.Animated;
import me.vkryl.core.StringUtils;

public class OptionsLayout extends LinearLayout implements Animated, RootFrameLayout.MarginModifier {
  private final CustomTextView textView;
  private final ScrollView textWrap;
  private final CustomTextView headerView;
  private final ViewController<?> parent;
  private final @Nullable ThemeDelegate forcedTheme;

  public OptionsLayout (Context context, ViewController<?> parent, @Nullable ThemeDelegate forcedTheme) {
    super(context);
    this.parent = parent;
    this.forcedTheme = forcedTheme;

    setOrientation(LinearLayout.VERTICAL);

    final boolean nggramExpressive = NggramExpressive.isEnabled();

    headerView = new CustomTextView(context, parent.tdlib());
    headerView.setTextSize(18f);
    if (nggramExpressive) {
      // NGgram: the sheet title in titleLarge (onSurface, regular weight), not Telegram X's bold 18sp; a shared style
      // (its size is never changed here)
      headerView.setTextStyleProvider(com.dpkydv.nggram.appearance.NggramM3Profile.flexProvider(NggramExpressive.TS_TITLE_L, false, NggramExpressive.textSizeSp(NggramExpressive.TS_TITLE_L)));
    }
    headerView.setPadding(Screen.dp(16f), Screen.dp(nggramExpressive ? 0f : 18f), Screen.dp(16f), Screen.dp(6f));
    headerView.setTextColorId(ColorId.text);
    headerView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    headerView.setMaxLineCount(1);
    headerView.setVisibility(View.GONE);
    addView(headerView);

    textView = new CustomTextView(context, parent.tdlib());
    textView.setPadding(Screen.dp(16f), Screen.dp(nggramExpressive ? 4f : 14f), Screen.dp(16f), Screen.dp(6f));
    textView.setTextColorId(ColorId.textLight);
    textWrap = new ScrollView(context);
    textWrap.addView(textView, new FrameLayout.LayoutParams(
      ViewGroup.LayoutParams.MATCH_PARENT,
      ViewGroup.LayoutParams.WRAP_CONTENT
    ));
    addView(textWrap, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

    if (nggramExpressive) {
      ViewUtils.setBackground(this, new NggramSheetBackground());
      // NGgram M3E r6: the drag handle's accessibility (BottomSheetDragHandleView): the sheet announces itself as the
      // handle, and its "Dismiss" action closes it as a drag down does (PopupLayout)
      setContentDescription(Lang.getString(org.thunderdog.challegram.R.string.NggramR6B3DragHandle));
      androidx.core.view.ViewCompat.addAccessibilityAction(this, Lang.getString(org.thunderdog.challegram.R.string.NggramR6B3Dismiss), (view, arguments) -> {
        org.thunderdog.challegram.widget.PopupLayout popup = org.thunderdog.challegram.widget.PopupLayout.parentOf(view);
        if (popup != null && !popup.isWindowHidden()) {
          popup.hideWindow(true);
          return true;
        }
        return false;
      });
    } else
    ViewUtils.setBackground(this, new Drawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        View view = getChildAt(0);
        int height = view != null ? view.getMeasuredHeight() : 0;
        if (height > 0)
          c.drawRect(0, height, getMeasuredWidth(), getMeasuredHeight(), Paints.fillingPaint(forcedTheme != null ? forcedTheme.getColor(ColorId.filling) : Theme.getColor(ColorId.filling)));
      }

      @Override
      public void setAlpha (int alpha) { }

      @Override
      public void setColorFilter (@Nullable ColorFilter colorFilter) { }

      @Override
      @SuppressWarnings("deprecation")
      public int getOpacity () {
        return PixelFormat.UNKNOWN;
      }
    });

    if (forcedTheme != null) {
      textView.setForcedTheme(forcedTheme);
      headerView.setForcedTheme(forcedTheme);
    } else {
      // parent.addThemeTextColorListener(textView, ColorId.textLight);
      parent.addThemeInvalidateListener(textView);
      parent.addThemeInvalidateListener(headerView);
      parent.addThemeInvalidateListener(this);
    }
  }

  // NGgram: Material 3 Expressive bottom sheet. The first child (the old top shadow slot) becomes
  // the 48dp drag handle band; the surface starts at its top with extra-large (28dp) top corners.

  public static int nggramHandleBandHeight () {
    return Screen.dp(48f);
  }

  private boolean nggramSolid;

  /** Time and date wheels fade into the sheet's own color at their ends: no Frosted bars there. */
  public void nggramSetSolid (boolean solid) {
    this.nggramSolid = solid;
  }

  private class NggramSheetBackground extends Drawable {
    private final com.dpkydv.nggram.appearance.NggramFrost.Sheet glass = new com.dpkydv.nggram.appearance.NggramFrost.Sheet(OptionsLayout.this, OptionsLayout.this);
    private final Path path = new Path();
    private final float[] radii = new float[8];
    private final RectF rect = new RectF();

    @Override
    public void draw (@NonNull Canvas c) {
      View view = getChildAt(0);
      if (view == null || view.getMeasuredHeight() <= 0) {
        return;
      }
      final float top = view.getTop() + view.getTranslationY();
      final float corner = Screen.dp(NggramExpressive.CORNER_XL);
      // Painted 24dp below the bottom, so the spring overshoot of the reveal never shows a gap.
      rect.set(0, top, getMeasuredWidth(), getMeasuredHeight() + Screen.dp(24f));
      radii[0] = radii[1] = radii[2] = radii[3] = corner;
      radii[4] = radii[5] = radii[6] = radii[7] = 0f;
      path.reset();
      path.addRoundRect(rect, radii, Path.Direction.CW);
      // NGgram M3E r5: a forced theme (camera, media viewer) draws the same sheet in that theme's scheme
      // (the wheel pickers fade their rows into this same colour: NggramM3Wheel.sheetColor)
      final int surfaceColor = com.dpkydv.nggram.appearance.NggramM3Wheel.sheetColor(forcedTheme);
      if (nggramSolid || forcedTheme != null || !glass.draw(c, path, rect, surfaceColor, 1f, rect.bottom, 0f)) {
        c.drawPath(path, Paints.fillingPaint(surfaceColor));
      }

      final int handleColor = NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramR5Sheets.role(NggramExpressive.ON_SURFACE_VARIANT, forcedTheme), .4f);
      final float handleWidth = Screen.dp(32f), handleHeight = Screen.dp(4f);
      final float handleTop = top + (nggramHandleBandHeight() - handleHeight) / 2f;
      final float cx = getMeasuredWidth() / 2f;
      RectF handle = Paints.getRectF();
      handle.set(cx - handleWidth / 2f, handleTop, cx + handleWidth / 2f, handleTop + handleHeight);
      c.drawRoundRect(handle, handleHeight / 2f, handleHeight / 2f, Paints.fillingPaint(handleColor));
    }

    @Override
    public void setAlpha (int alpha) { }

    @Override
    public void setColorFilter (@Nullable ColorFilter colorFilter) { }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity () {
      return PixelFormat.UNKNOWN;
    }
  }

  @Override
  public void setLayoutParams (ViewGroup.LayoutParams params) {
    if (params instanceof FrameLayout.LayoutParams && NggramExpressive.isEnabled()) {
      // Max width 640dp, centered (unfolded Fold, tablets).
      FrameLayout.LayoutParams frameParams = (FrameLayout.LayoutParams) params;
      frameParams.gravity = (frameParams.gravity & ~Gravity.HORIZONTAL_GRAVITY_MASK) | Gravity.CENTER_HORIZONTAL;
    }
    super.setLayoutParams(params);
  }

  @Override
  public void onApplyMarginInsets (View child, FrameLayout.LayoutParams params, Rect legacyInsets, Rect insets, Rect insetsWithoutIme) {
    Views.setMargins(params, insets.left, insets.top, insets.right, 0);
    Views.setPaddingBottom(this, insetsWithoutIme.bottom);
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    if (NggramExpressive.isEnabled()) {
      final int maxWidth = Screen.dp(640f);
      if (MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED && MeasureSpec.getSize(widthMeasureSpec) > maxWidth) {
        widthMeasureSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.EXACTLY);
      }
      // NGgram: never taller than the window less the status bar, so the rounded top and the handle band stay below it.
      // The option rows then scroll in their container (nggramAddRowsContainer) instead of every child moving up by the
      // overflow (below), which put the band, title and first rows above the window
      final int topOffset = HeaderView.getTopOffset();
      final int heightMode = MeasureSpec.getMode(heightMeasureSpec);
      if (heightMode != MeasureSpec.UNSPECIFIED && topOffset > 0) {
        heightMeasureSpec = MeasureSpec.makeMeasureSpec(Math.max(0, MeasureSpec.getSize(heightMeasureSpec) - topOffset), heightMode);
      }
    }
    // A text taller than the window scrolls, so that the title and the options stay on it
    ViewGroup.LayoutParams textParams = textWrap.getLayoutParams();
    textParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    if (textWrap.getVisibility() != View.GONE &&
      MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
      int height = getPaddingTop() + getChildrenHeight() + getPaddingBottom();
      int overflow = height - MeasureSpec.getSize(heightMeasureSpec);
      if (overflow > 0) {
        textParams.height = Math.max(0, textWrap.getMeasuredHeight() - overflow);
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      }
    }

    int currentHeight = getMeasuredHeight();
    int actualHeight = getChildrenHeight();
    int diff = Math.min(0, currentHeight - actualHeight);
    for (int i = 0; i < getChildCount(); i++) {
      View view = getChildAt(i);
      if (view != null) {
        view.setTranslationY(diff);
      }
    }
  }

  private int getChildrenHeight () {
    int height = 0;
    for (int i = 0; i < getChildCount(); i++) {
      View view = getChildAt(i);
      if (view != null && view.getVisibility() != View.GONE) {
        height += view.getMeasuredHeight();
      }
    }
    return height;
  }

  public static @ColorId int getOptionColorId (@ViewController.OptionColor int color) {
    switch (color) {
      case ViewController.OptionColor.NORMAL:
        return ColorId.text;
      case ViewController.OptionColor.LIGHT:
        return ColorId.textLight;
      case ViewController.OptionColor.INACTIVE:
        return ColorId.controlInactive;
      case ViewController.OptionColor.RED:
        return ColorId.textNegative;
      case ViewController.OptionColor.BLUE:
        return ColorId.textNeutral;
      case ViewController.OptionColor.GREEN:
        return ColorId.iconPositive;
    }
    throw new IllegalArgumentException("color == " + color);
  }

  public static TextView genOptionView (Context context, int id, CharSequence string, @ViewController.OptionColor int textColor, int icon, @ViewController.OptionColor int iconColor, OnClickListener onClickListener, @Nullable ThemeListenerList themeProvider, @Nullable ThemeDelegate forcedTheme) {
    EmojiTextView text = new EmojiTextView(context);
    text.setScrollDisabled(true);

    text.setId(id);
    text.setTypeface(Fonts.getRobotoRegular());
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
    final boolean nggramExpressive = NggramExpressive.isEnabled();
    if (nggramExpressive) {
      NggramExpressive.applyText(text, NggramExpressive.TS_BODY_L, false);
    }
    final int textColorId = getOptionColorId(textColor);
    if (forcedTheme != null && nggramExpressive) {
      // NGgram M3E r5: the M3 role of the color in the forced theme's scheme
      text.setTextColor(com.dpkydv.nggram.appearance.NggramR5Sheets.themeColor(forcedTheme, textColorId));
    } else if (forcedTheme != null) {
      text.setTextColor(forcedTheme.getColor(textColorId));
    } else if (nggramExpressive && textColor == ViewController.OptionColor.NORMAL) {
      text.setTextColor(NggramExpressive.color(NggramExpressive.ON_SURFACE));
    } else {
      text.setTextColor(Theme.getColor(textColorId));
      if (themeProvider != null)
        themeProvider.addThemeColorListener(text, textColorId);
    }
    if (forcedTheme == null && nggramExpressive && textColor == ViewController.OptionColor.NORMAL && themeProvider != null) {
      themeProvider.addThemeColorListener(text, ColorId.text); // NGgram: onSurface follows theme changes (ColorId.text maps to it)
    }
    text.setOnClickListener(onClickListener);
    text.setSingleLine(true);
    text.setEllipsize(TextUtils.TruncateAt.END);
    text.setGravity(Lang.rtl() ? Gravity.RIGHT | Gravity.CENTER_VERTICAL : Gravity.LEFT | Gravity.CENTER_VERTICAL);
    if (nggramExpressive) {
      // NGgram: the M3 list item spec of the message menu's tiles: 16dp padding and 16dp between icon and label
      text.setPadding(Screen.dp(16f), Screen.dp(1f), Screen.dp(16f), 0);
      text.setCompoundDrawablePadding(Screen.dp(16f));
    } else {
      text.setPadding(Screen.dp(17f), Screen.dp(1f), Screen.dp(17f), 0);
      text.setCompoundDrawablePadding(Screen.dp(18f));
    }
    if (icon != 0) {
      Drawable drawable = Drawables.get(context.getResources(), icon);
      if (drawable != null) {
        final int drawableColorId;
        if (iconColor == ViewController.OptionColor.NORMAL) {
          drawableColorId = ColorId.icon;
        } else if (iconColor == ViewController.OptionColor.INACTIVE) {
          drawableColorId = ColorId.controlInactive;
        } else {
          drawableColorId = getOptionColorId(iconColor);
        }
        if (forcedTheme == null && nggramExpressive && iconColor == ViewController.OptionColor.NORMAL) {
          drawable.setColorFilter(Paints.getColorFilter(NggramExpressive.color(NggramExpressive.ON_SURFACE_VARIANT)));
          if (themeProvider != null) {
            themeProvider.addThemeFilterListener(drawable, ColorId.icon); // NGgram: onSurfaceVariant follows theme changes (ColorId.icon maps to it)
          }
        } else if (forcedTheme != null && nggramExpressive) {
          drawable.setColorFilter(Paints.getColorFilter(com.dpkydv.nggram.appearance.NggramR5Sheets.themeColor(forcedTheme, drawableColorId)));
        } else {
          drawable.setColorFilter(Paints.getColorFilter(forcedTheme != null ? forcedTheme.getColor(drawableColorId) : Theme.getColor(drawableColorId)));
          if (themeProvider != null) {
            themeProvider.addThemeFilterListener(drawable, drawableColorId);
          }
        }
        if (Drawables.needMirror(icon)) {
          // TODO
        }
        if (Lang.rtl()) {
          text.setCompoundDrawablesWithIntrinsicBounds(null, null, drawable, null);
        } else {
          text.setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null);
        }
      }
    }
    Views.setClickable(text);
    if (!StringUtils.isEmpty(string)) {
      text.setText(string);
    }

    return text;
  }

  public void setHeader (CharSequence text) {
    if (!StringUtils.isEmpty(text)) {
      if (NggramExpressive.isEnabled()) {
        headerView.setText(text, null, false); // NGgram: titleLarge is regular weight
      } else {
        headerView.setBoldText(text, null, false);
      }
      headerView.setVisibility(View.VISIBLE);
    } else {
      headerView.setVisibility(View.GONE);
    }
  }

  // NGgram M3E r5: header styles of the sheets (titleLarge by default; headlineSmall for hero, confirm and wheel sheets)

  /** The sheet title set with {@link #setHeader} in the type scale style {@code ts} (e.g. headlineSmall). */
  public void nggramSetHeaderStyle (int ts) {
    if (!NggramExpressive.isEnabled()) {
      return;
    }
    headerView.setTextStyleProvider(com.dpkydv.nggram.appearance.NggramM3Profile.flexProvider(ts, false, NggramExpressive.textSizeSp(ts)));
    headerView.setMaxLineCount(2);
    if (ts == NggramExpressive.TS_HEADLINE_S) {
      // A confirm sheet's headline: 16dp down to its supporting text (12 here, the text's own 4dp top), as the M3
      // dialog and the settings confirm sheets (NggramConfirmSheets.bindSheetHeadline); a headline alone keeps 6dp
      headerView.setPadding(Screen.dp(16f), 0, Screen.dp(16f), Screen.dp(textWrap.getVisibility() == View.VISIBLE ? 12f : 6f));
    }
    if (headerView.getVisibility() == View.VISIBLE) {
      headerView.setText(headerView.getText(), null, false);
    }
  }

  /**
   * NGgram: the height of the title set with {@link #setHeader} (0 without one), for the sheet's height before its
   * layout (the reveal starts it fully below the window). Call after {@link #nggramSetHeaderStyle}.
   */
  public int nggramHeaderHeight () {
    if (headerView.getVisibility() != View.VISIBLE) {
      return 0;
    }
    int width = UI.getContext(getContext()).getControllerWidth(headerView);
    if (NggramExpressive.isEnabled()) {
      width = com.dpkydv.nggram.appearance.NggramM3Sheets.sheetWidth(width); // the sheet is at most 640dp wide
    }
    return headerView.getCurrentHeight(width);
  }

  private int nggramTitleTs = NggramExpressive.TS_TITLE_L;

  /**
   * The style of a title shown through {@link #setInfo} with {@code isTitle} (showPopup, the wheel pickers): titleLarge
   * by default, headlineSmall for a wheel or hero sheet. Call before setInfo.
   */
  public void nggramSetTitleStyle (int ts) {
    this.nggramTitleTs = ts;
  }

  // NGgram M3E: the option rows of showOptions

  /**
   * Whether two neighbouring options share a tile group: as in the message menu (NggramMessageMenu.sameMenuGroup, so the
   * message actions shown here group the same way there), and a destructive (red) option never joins a normal one.
   */
  public static boolean nggramSameGroup (@NonNull ViewController.OptionItem a, @NonNull ViewController.OptionItem b) {
    return com.dpkydv.nggram.chats.NggramMessageMenu.sameMenuGroup(a.id, b.id) &&
      (a.textColor == ViewController.OptionColor.RED) == (b.textColor == ViewController.OptionColor.RED);
  }

  /**
   * The container of the option rows, added after the band, title, subtitle and info: a ScrollView, so a sheet taller
   * than the window keeps those (and its rounded top) on screen and scrolls the rows (see onMeasure).
   */
  public LinearLayout nggramAddRowsContainer () {
    ScrollView scrollView = new ScrollView(getContext());
    scrollView.setVerticalScrollBarEnabled(false);
    scrollView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
    scrollView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    LinearLayout rows = new LinearLayout(getContext());
    rows.setOrientation(LinearLayout.VERTICAL);
    scrollView.addView(rows, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    addView(scrollView);
    return rows;
  }

  public static void updateSubtitle (EmojiTextView text, CharSequence name, @DrawableRes int icon, int color, @Nullable ThemeDelegate forcedTheme, @Nullable ViewController<?> themeProvider) {
    updateSubtitle(text, name, icon, color, color, forcedTheme, themeProvider);
  }

  public static void updateSubtitle (EmojiTextView text, CharSequence name, @DrawableRes int icon, int textColor, int iconColor, @Nullable ThemeDelegate forcedTheme, @Nullable ViewController<?> themeProvider) {
    final int textColorId = getOptionColorId(textColor);
    if (forcedTheme != null) {
      text.setTextColor(forcedTheme.getColor(textColorId));
    } else {
      text.setTextColor(Theme.getColor(textColorId));
      if (themeProvider != null) {
        themeProvider.addThemeTextColorListener(text, textColorId);
      }
    }
    final int iconColorId = getOptionColorId(iconColor);
    if (icon != 0) {
      Drawable drawable = Drawables.get(text.getContext().getResources(), icon);
      if (drawable != null) {
        final int drawableColorId = iconColor == ViewController.OptionColor.NORMAL ? ColorId.icon : iconColorId;
        drawable.setColorFilter(Paints.getColorFilter(forcedTheme != null ? forcedTheme.getColor(drawableColorId) : Theme.getColor(drawableColorId)));
        if (themeProvider != null) {
          themeProvider.addThemeFilterListener(drawable, drawableColorId);
        }
        if (Drawables.needMirror(icon)) {
          // TODO
        }
        if (Lang.rtl()) {
          text.setCompoundDrawablesWithIntrinsicBounds(null, null, drawable, null);
        } else {
          text.setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null);
        }
      }
    }
    if (!StringUtils.isEmpty(name)) {
      text.setText(name);
    }
  }

  public static EmojiTextView genSubtitle (Context context) {
    EmojiTextView text = new EmojiTextView(context);
    text.setScrollDisabled(true);
    text.setMinHeight(Screen.dp(40f));
    text.setTypeface(Fonts.getRobotoRegular());
    text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    text.setGravity(Lang.rtl() ? Gravity.RIGHT | Gravity.CENTER_VERTICAL : Gravity.LEFT | Gravity.CENTER_VERTICAL);
    if (NggramExpressive.isEnabled()) {
      // NGgram: bodyMedium with the sheet's 16dp side padding, as the info text under the title
      NggramExpressive.applyText(text, NggramExpressive.TS_BODY_M, false);
      text.setPadding(Screen.dp(16f), Screen.dp(6f), Screen.dp(16f), 0);
    } else
    text.setPadding(Screen.dp(17f), Screen.dp(6f), Screen.dp(17f), 0);
    text.setCompoundDrawablePadding(Screen.dp(8f));
    text.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    return text;
  }

  public void setSubtitle (ViewController.OptionItem item) {
    setSubtitle(item.name, item.icon, item.textColor, item.iconColor);
  }

  public void setSubtitle (CharSequence name, @DrawableRes int icon, int textColor, int iconColor) {
    EmojiTextView text = genSubtitle(getContext());
    updateSubtitle(text, name, icon, textColor, iconColor, forcedTheme, parent);
    addView(text, 1);
  }

  public void setInfo (ViewController<?> context, Tdlib tdlib, CharSequence info, boolean isTitle, int maxLineCount) {
    if (!StringUtils.isEmpty(info)) {
      String str = info.toString();
      TextEntity[] parsed = TD.collectAllEntities(context, tdlib, info, false, null);
      setInfo(str, parsed, isTitle, maxLineCount);
    } else {
      textWrap.setVisibility(View.GONE);
    }
  }

  public void setInfo (String text, TextEntity[] entities, boolean isTitle, int maxLineCount) {
    if (!StringUtils.isEmpty(text) && NggramExpressive.isEnabled()) {
      // NGgram: a title in titleLarge (onSurface), info in bodyMedium (onSurfaceVariant); shared styles, whose size is
      // never changed here
      textWrap.setVisibility(View.VISIBLE);
      textView.setMaxLineCount(maxLineCount);
      if (isTitle) {
        textView.setTextStyleProvider(com.dpkydv.nggram.appearance.NggramM3Profile.flexTextProvider(nggramTitleTs, NggramExpressive.textSizeSp(nggramTitleTs)));
        textView.setTextColorId(ColorId.text);
        if (nggramTitleTs == NggramExpressive.TS_HEADLINE_S) {
          textView.setPadding(Screen.dp(16f), 0, Screen.dp(16f), Screen.dp(12f)); // the headline sits right under the handle band
        }
      } else {
        textView.setTextStyleProvider(com.dpkydv.nggram.appearance.NggramM3Profile.flexTextProvider(NggramExpressive.TS_BODY_M, NggramExpressive.textSizeSp(NggramExpressive.TS_BODY_M)));
        textView.setTextColorId(ColorId.textLight);
      }
      textView.setText(text, entities, false);
      return;
    }
    if (!StringUtils.isEmpty(text)) {
      textWrap.setVisibility(View.VISIBLE);
      textView.setMaxLineCount(maxLineCount);
      if (isTitle) {
        textView.setBoldText(text, entities, false);
        textView.setTextSize(19f);
        textView.setTextColorId(ColorId.text);
      } else {
        textView.setText(text, entities, false);
        textView.setTextSize(15f);
        textView.setTextColorId(ColorId.textLight);
      }
    } else {
      textWrap.setVisibility(View.GONE);
    }
  }

  public int getTextHeight () {
    if (textWrap.getVisibility() == View.VISIBLE) {
      int width = UI.getContext(getContext()).getControllerWidth(textView);
      if (NggramExpressive.isEnabled()) {
        width = com.dpkydv.nggram.appearance.NggramM3Sheets.sheetWidth(width); // NGgram: the sheet is at most 640dp wide
      }
      return textView.getCurrentHeight(width);
    } else {
      return 0;
    }
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    return nggramHold != null && nggramHold.onTouch(e) || super.dispatchTouchEvent(e);
  }

  // NGgram: holding an option anywhere on the sheet arranges the menu where it is (NggramMenuEditor)
  private @Nullable com.dpkydv.nggram.appearance.NggramMenuEditor.Hold nggramHold;

  public void nggramSetEditor (com.dpkydv.nggram.appearance.NggramMenuEditor.Model model) {
    nggramHold = new com.dpkydv.nggram.appearance.NggramMenuEditor.Hold(this, () -> {
      final MotionEvent cancel = com.dpkydv.nggram.appearance.NggramMenuEditor.Hold.newCancel();
      super.dispatchTouchEvent(cancel); // the row under the finger lets go
      cancel.recycle();
      com.dpkydv.nggram.appearance.NggramMenuEditor.open(this, 0, true, com.dpkydv.nggram.appearance.NggramMenuEditor.DIM_KEEP, model);
    });
  }

  @Override
  public boolean onTouchEvent (MotionEvent event) {
    super.onTouchEvent(event);
    return true;
  }

  private Runnable pendingAction;

  @Override
  public void runOnceViewBecomesReady (View view, Runnable action) {
    pendingAction = action;
  }

  @Override
  protected void onLayout (boolean changed, int l, int t, int r, int b) {
    super.onLayout(changed, l, t, r, b);
    if (pendingAction != null) {
      pendingAction.run();
      pendingAction = null;
    }
  }
}
