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
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;

import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;

public class MediaBottomBar extends FrameLayoutFix implements GestureDetector.OnGestureListener {
  static class BarItem {
    private final int iconResource;
    private final String name;
    private final int backgroundColorId;
    private final int paddingTop;

    // internal
    private float measuredWidth;
    private Drawable icon;
    /** NGgram M3E: the active (filled) drawing, always its own instance (see NggramIconCrossfade). */
    private @androidx.annotation.Nullable Drawable activeIcon;
    private float factor;
    // NGgram: how far from its place it is drawn while the tabs are dragged into another order, px
    private float nggramShift;
    private @androidx.annotation.Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramShiftSpring;

    public BarItem (@DrawableRes int icon, int name, int backgroundColorId) {
      this.iconResource = icon;
      this.name = Lang.getString(name);
      this.backgroundColorId = backgroundColorId;
      this.paddingTop = 0;
    }

    public BarItem (@DrawableRes int icon, int name, int backgroundColorId, int paddingTop) {
      this.iconResource = icon;
      this.name = Lang.getString(name);
      this.backgroundColorId = backgroundColorId;
      this.paddingTop = paddingTop;
    }
  }

  interface Callback {
    boolean onBottomPrepareSectionChange (int fromIndex, int toIndex, boolean ignorePermissionsRequest);
    void onBottomFactorChanged (float factor);
    void onBottomSectionChanged (int index);

    void onBottomTopRequested (int currentIndex);

    /** NGgram: a page swiped aside came back: nothing changed. */
    default void nggramOnSectionChangeCancelled (int toIndex) { }

    /** NGgram: whether holding a tab can move it to another place. */
    default boolean nggramCanMoveTabs () {
      return false;
    }

    /** NGgram: the tab at {@code from} is dragged to {@code to} (the next one in either direction). */
    default void nggramOnTabMoved (int from, int to) { }

    /** NGgram: the dragged tab was let go: the order stays. */
    default void nggramOnTabsArranged () { }
  }

  // Data
  private BarItem[] items;
  private int index;
  private Callback callback;

  // Paints
  // private final TextPaint textPaint;

  // Metrics
  private final int barHeight;
  private final int textY;
  private final int iconActivePadding;

  private int lastBarWidth, lastScreenHeight;
  private float maxTextWidth;
  private int itemNormalWidth;
  private int itemActiveDiff;
  private int itemStartX;
  private float circleRadius;

  private final GestureDetector flingDetector;

  private static final float TEXT_SIZE = 14f;

  public MediaBottomBar (Context context) {
    super(context);

    flingDetector = new GestureDetector(context, this);

    barHeight = getBarHeight();
    iconActivePadding = Screen.dp(10f);
    textY = barHeight - Screen.dp(9f);

    setWillNotDraw(false);
    ViewUtils.setBackground(this, new MediaBottomBarBackground());
    if (nggramM3()) {
      // NGgram: what is in the toolbar of picked items stays inside the floating pill
      setPadding(Screen.dp(NGGRAM_PILL_SIDE), 0, Screen.dp(NGGRAM_PILL_SIDE), 0);
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        setOutlineProvider(new android.view.ViewOutlineProvider() {
          @Override
          public void getOutline (View view, android.graphics.Outline outline) {
            if (nggramPillRect.isEmpty()) {
              outline.setEmpty();
            } else {
              outline.setRoundRect(Math.round(nggramPillRect.left), Math.round(nggramPillRect.top), Math.round(nggramPillRect.right), Math.round(nggramPillRect.bottom), nggramPillRect.height() / 2f);
            }
          }
        });
        setElevation(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.ELEVATION_3));
      }
    }
    setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, barHeight, Gravity.BOTTOM));
  }

  public void setBottomInset (int inset) {
    Views.setPaddingBottom(this, inset);
    Views.setLayoutHeight(this, barHeight + inset);
  }

  // Getters

  public static int getBarHeight () {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return Screen.dp(NGGRAM_BAR_HEIGHT); // NGgram: the Material 3 Expressive floating toolbar and the space around it
    }
    return Screen.dp(56f);
  }

  /** NGgram: the floating toolbar (a 64dp pill, as the main screen's bar), its space above and under it, and at its sides. */
  private static final float NGGRAM_PILL_HEIGHT = 64f, NGGRAM_PILL_MARGIN = 8f, NGGRAM_PILL_SIDE = 12f;
  /** NGgram: the room the toolbar takes at the bottom of the sheet; the selection bar is laid out in the same. */
  public static final float NGGRAM_BAR_HEIGHT = NGGRAM_PILL_HEIGHT + NGGRAM_PILL_MARGIN * 2f;

  /** NGgram: how far the 56dp selection bar contents move down to stay centred in the taller bar. */
  public static int nggramContentOffset () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? (Screen.dp(NGGRAM_BAR_HEIGHT) - Screen.dp(56f)) / 2 : 0;
  }

  public int getCurrentBarWidth () {
    /*if (lastBarWidth != 0 && lastBarWidth == getMeasuredWidth() && false) {
      return lastBarWidth;
    }*/
    return getCurrentBarWidth(Screen.currentWidth());
  }

  /** NGgram: the same for a bar {@code barWidth} wide (the sheet kept within its pane, see MediaLayout#nggramPaneView). */
  public int getCurrentBarWidth (int barWidth) {
    int maxItemWidth = Screen.dp(168f);
    int itemWidth = barWidth / items.length;
    return itemWidth > maxItemWidth ? maxItemWidth * items.length : barWidth;
  }

  public int getCurrentIndex () {
    return index;
  }

  // Setters

  public void setItems (BarItem[] items, int currentIndex) {
    float maxTextWidth = 0;
    int index = 0;
    for (BarItem item : items) {
      if (item.name == null || item.name.isEmpty()) {
        throw new IllegalArgumentException("item.itemIconResource == 0 || item.itemName == null || item.itemName.isEmpty()");
      }
      item.measuredWidth = U.measureText(item.name, Paints.getRegularTextPaint(TEXT_SIZE));
      if (item.measuredWidth > maxTextWidth) {
        maxTextWidth = item.measuredWidth;
      }
      item.icon = item.iconResource == 0 ? null : Drawables.get(getResources(), item.iconResource);
      item.activeIcon = nggramM3() ? nggramActiveIcon(item.iconResource) : null;
      if (index == currentIndex) {
        item.factor = 1f;
      }
      index++;
    }
    this.index = currentIndex;
    this.maxTextWidth = maxTextWidth;
    this.items = items;
    this.lastBarWidth = 0; // Resetting all related metrics
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramLabels = null; // NGgram: re-ellipsize for the new items
      if (nggramIndicator == null) {
        nggramIndicator = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, currentIndex, (s, value) -> invalidate());
      } else {
        nggramIndicator.setValue(currentIndex);
      }
    }
  }

  // NGgram: a Material 3 Expressive floating toolbar, the main screen's bar in small (NggramNavToolbar): a 64dp pill in the
  // same container colour, floating over the photos. The tab shown is a 48dp secondaryContainer pill with its icon and,
  // next to it, its label; the others are icons in 48dp slots. As the page changes, one spring opens the new tab's slot
  // and closes the old one's, and the pill grows and shrinks with them. While items are picked the pill becomes the
  // toolbar for them: it opens to the sheet's width, the tabs fade out and MediaLayout fades the toolbar's buttons in.
  // Icons: each item keeps two drawables, the rest one (outlined) and the active one (filled with the Classic pack),
  // and only the two items of a switch crossfade, on the switch's spring, through NggramIconCrossfade: one drawable
  // drawn twice per frame at two alphas came out at the last alpha for both passes (a VectorDrawable's alpha is
  // synced once per frame), so the icons blinked out as a switch started and ended.
  private float nggramSlot; // how wide a closed tab is, px
  private static final float NGGRAM_PAD = 8f, NGGRAM_SLOT = 48f, NGGRAM_SLOT_MIN = 44f, NGGRAM_LEAD = 12f, NGGRAM_ICON = 24f, NGGRAM_GAP = 8f, NGGRAM_TRAIL = 16f;

  private @androidx.annotation.Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramIndicator;
  private @androidx.annotation.Nullable android.text.TextPaint nggramLabelPaint;
  private @androidx.annotation.Nullable Paint nggramIconPaint, nggramIconActivePaint;
  private int nggramIconColor, nggramIconActiveColor;
  private final android.graphics.RectF nggramRect = new android.graphics.RectF();
  private final Paint.FontMetrics nggramLabelMetrics = new Paint.FontMetrics();
  private @androidx.annotation.Nullable String[] nggramLabels;
  private int nggramLabelsWidth = -1;
  /** The pill, and the tabs' slots in it, as they are now. */
  private final android.graphics.RectF nggramPillRect = new android.graphics.RectF();
  private float[] nggramLeft = new float[0], nggramWidth = new float[0], nggramOpenWidth = new float[0];
  private @androidx.annotation.Nullable com.dpkydv.nggram.appearance.NggramFrost.Panel nggramFrost;

  private static boolean nggramM3 () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  }

  /**
   * The active item's icon, a drawable of its own: the filled Material icon with the Classic pack (whose rest icon is
   * the outlined Line drawing, as the navigation rail), the pack's own drawing with any other pack.
   */
  private @androidx.annotation.Nullable Drawable nggramActiveIcon (@DrawableRes int iconRes) {
    if (iconRes == 0) {
      return null;
    }
    if (com.dpkydv.nggram.appearance.NggramIconPack.current() == com.dpkydv.nggram.appearance.NggramIconPack.PACK_TELEGRAM_X) {
      Drawable filled = androidx.core.content.res.ResourcesCompat.getDrawable(getResources(), iconRes, null); // not through the icon pack table
      if (filled != null) {
        return filled.mutate();
      }
    }
    return Drawables.get(getResources(), iconRes);
  }

  /** How open the tab {@code i} is: 1 the one shown, in between while the page changes (a little past 1 as it springs). */
  private float nggramOpen (int i) {
    if (nggramSwitchTo != -1 && nggramSwitchTo != index) {
      return i == nggramSwitchTo ? factor : i == index ? 1f - factor : 0f;
    }
    return i == index ? 1f : 0f;
  }

  /** The labels as they fit next to the icon of an open tab, and how wide that tab is; again only for a new width or items. */
  private void nggramMeasureLabels (int barWidth) {
    if (nggramLabels != null && nggramLabels.length == items.length && nggramLabelsWidth == barWidth) {
      return;
    }
    if (nggramLabelPaint == null) {
      nggramLabelPaint = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
      nggramLabelPaint.setTypeface(com.dpkydv.nggram.appearance.NggramExpressive.typeface(com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L, false));
      nggramLabelPaint.setTextSize(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L)));
    }
    final int count = items.length;
    nggramLabels = new String[count];
    nggramOpenWidth = new float[count];
    nggramLeft = new float[count];
    nggramWidth = new float[count];
    nggramLabelsWidth = barWidth;
    final float around = Screen.dp(NGGRAM_LEAD + NGGRAM_ICON + NGGRAM_GAP + NGGRAM_TRAIL);
    float widest = 0f;
    for (BarItem item : items) {
      widest = Math.max(widest, nggramLabelPaint.measureText(item.name));
    }
    float room = barWidth - Screen.dp(NGGRAM_PILL_SIDE + NGGRAM_PAD) * 2f - Screen.dp(NGGRAM_SLOT) * (count - 1) - around;
    nggramSlot = Screen.dp(NGGRAM_SLOT);
    if (room < widest && count > 1) {
      // A narrow screen: the other tabs give up some of their width first, as in the main bar
      final float narrower = Math.max(Screen.dp(NGGRAM_SLOT_MIN), nggramSlot - (widest - room) / (count - 1));
      room += (nggramSlot - narrower) * (count - 1);
      nggramSlot = narrower;
    }
    for (int i = 0; i < count; i++) {
      String label = items[i].name;
      if (nggramLabelPaint.measureText(label) > room) {
        label = room > Screen.dp(24f) ? android.text.TextUtils.ellipsize(label, nggramLabelPaint, room, android.text.TextUtils.TruncateAt.END).toString() : "";
      }
      nggramLabels[i] = label;
      nggramOpenWidth[i] = label.isEmpty() ? nggramSlot : around + nggramLabelPaint.measureText(label);
    }
  }

  /** Places the tabs and the pill around them for this moment; the shadow follows. */
  private void nggramPlace () {
    final int barWidth = getMeasuredWidth();
    if (!nggramM3() || items == null || items.length == 0 || barWidth <= 0) {
      return;
    }
    nggramMeasureLabels(barWidth);
    final float slot = nggramSlot, pad = Screen.dp(NGGRAM_PAD);
    float total = pad * 2f;
    for (int i = 0; i < items.length; i++) {
      nggramWidth[i] = Math.max(slot, slot + (nggramOpenWidth[i] - slot) * nggramOpen(i));
      total += nggramWidth[i];
    }
    float x = (barWidth - total) / 2f;
    final float left = x, right = x + total;
    x += pad;
    for (int i = 0; i < items.length; i++) {
      nggramLeft[i] = x;
      x += nggramWidth[i];
    }
    final float picked = me.vkryl.core.MathUtils.clamp(overlayFactor), side = Screen.dp(NGGRAM_PILL_SIDE), top = Screen.dp(NGGRAM_PILL_MARGIN);
    nggramPillRect.set(left + (side - left) * picked, top, right + (barWidth - side - right) * picked, top + Screen.dp(NGGRAM_PILL_HEIGHT));
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      invalidateOutline();
    }
  }

  private void nggramDraw (Canvas c, float itemsAlpha) {
    if (nggramPillRect.isEmpty()) {
      return;
    }
    final int container = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramAmoled.floatingRole(Theme.isDark() ?
      com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_HIGH : com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_LOWEST)); // the main bar's (NggramNavToolbar)
    final float corner = nggramPillRect.height() / 2f;
    if (nggramFrost == null) {
      nggramFrost = new com.dpkydv.nggram.appearance.NggramFrost.Panel(this).insidePopup().asMenu(); // over photos of any brightness: more of its color, for the icons
    }
    if (!nggramFrost.draw(c, nggramPillRect, corner, container)) {
      c.drawRoundRect(nggramPillRect, corner, corner, Paints.fillingPaint(container));
    }
    if (itemsAlpha <= 0f) {
      return;
    }
    final float cy = nggramPillRect.centerY(), half = Screen.dp(NGGRAM_SLOT) / 2f;
    final int save = c.save();
    c.clipRect(nggramPillRect); // the pill opens and closes over the tabs
    // The tab shown, or in between the two of a switch
    final float indicatorLeft, indicatorRight;
    if (nggramSwitchTo != -1 && nggramSwitchTo != index) {
      indicatorLeft = nggramLeft[index] + (nggramLeft[nggramSwitchTo] - nggramLeft[index]) * factor;
      indicatorRight = nggramLeft[index] + nggramWidth[index] + (nggramLeft[nggramSwitchTo] + nggramWidth[nggramSwitchTo] - nggramLeft[index] - nggramWidth[index]) * factor;
    } else {
      indicatorLeft = nggramLeft[index] + items[index].nggramShift;
      indicatorRight = indicatorLeft + nggramWidth[index];
    }
    nggramRect.set(indicatorLeft, cy - half, indicatorRight, cy + half);
    c.drawRoundRect(nggramRect, half, half, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER), itemsAlpha)));
    if (nggramPressedIndex >= 0 && nggramPressedIndex < items.length) {
      // The pressed tab's state layer: its content color at 10%
      final int content = com.dpkydv.nggram.appearance.NggramExpressive.color(nggramPressedIndex == index ? com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER : com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE);
      nggramRect.set(nggramLeft[nggramPressedIndex], cy - half, nggramLeft[nggramPressedIndex] + nggramWidth[nggramPressedIndex], cy + half);
      c.drawRoundRect(nggramRect, half, half, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(content, com.dpkydv.nggram.appearance.NggramExpressive.STATE_PRESSED * itemsAlpha)));
    }

    nggramLabelPaint.getFontMetrics(nggramLabelMetrics);
    final float labelY = cy - (nggramLabelMetrics.ascent + nggramLabelMetrics.descent) / 2f;
    final int inactive = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
    final int active = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER);
    // Two icon paints (inactive, active), rebuilt only when the theme colors change; the fades are layers
    if (nggramIconPaint == null || nggramIconColor != inactive) {
      nggramIconPaint = Paints.createPorterDuffPaint(nggramIconPaint, nggramIconColor = inactive);
    }
    if (nggramIconActivePaint == null || nggramIconActiveColor != active) {
      nggramIconActivePaint = Paints.createPorterDuffPaint(nggramIconActivePaint, nggramIconActiveColor = active);
    }
    final boolean rtl = Lang.rtl();
    for (int n = 0; n < items.length; n++) {
      // The tab in the hand last, over the others
      final int i = nggramDragIndex == -1 ? n : n == items.length - 1 ? nggramDragIndex : n >= nggramDragIndex ? n + 1 : n;
      final BarItem item = items[i];
      final float open = me.vkryl.core.MathUtils.clamp(nggramOpen(i)); // the slot may spring a little too far, the colors do not
      final float left = nggramLeft[i] + item.nggramShift, right = left + nggramWidth[i];
      if (i == nggramDragIndex && i != index) {
        // In the hand: on a state layer of its own, as a dragged one has it
        nggramRect.set(left, cy - half, right, cy + half);
        c.drawRoundRect(nggramRect, half, half, Paints.fillingPaint(me.vkryl.core.ColorUtils.compositeColor(container, com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE), .16f))));
      }
      final float start = nggramSlot / 2f + (Screen.dp(NGGRAM_LEAD + NGGRAM_ICON / 2f) - nggramSlot / 2f) * open; // in the middle of a closed tab
      final float iconX = rtl ? right - start : left + start;
      if (item.icon != null) {
        com.dpkydv.nggram.appearance.NggramIconCrossfade.draw(c, item.icon, nggramIconPaint, item.activeIcon != null ? item.activeIcon : item.icon, nggramIconActivePaint, iconX, cy, open, itemsAlpha);
      }
      final float labelAlpha = me.vkryl.core.MathUtils.clamp((open - .4f) / .6f) * itemsAlpha;
      if (labelAlpha > 0f && !nggramLabels[i].isEmpty()) {
        final int saveLabel = c.save();
        c.clipRect(left, cy - half, right, cy + half);
        nggramLabelPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(active, labelAlpha));
        nggramLabelPaint.setTextAlign(rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);
        final float labelX = Screen.dp(NGGRAM_LEAD + NGGRAM_ICON + NGGRAM_GAP);
        c.drawText(nggramLabels[i], rtl ? right - labelX : left + labelX, labelY, nggramLabelPaint);
        c.restoreToCount(saveLabel);
      }
    }
    c.restoreToCount(save);
  }

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  // Metrics

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    updateBarMetrics();
  }

  private void updateBarMetrics () {
    int barWidth = getMeasuredWidth();
    if (barWidth <= 0) {
      return;
    }
    if (lastBarWidth == barWidth && lastScreenHeight == Screen.currentHeight()) {
      return;
    }

    lastBarWidth = barWidth;
    lastScreenHeight = Screen.currentHeight();

    int maxItemWidth = Screen.dp(168f);
    int itemWidth = barWidth / items.length;

    int totalWidth;
    if (itemWidth > maxItemWidth) {
      this.itemStartX = (barWidth - maxItemWidth * items.length) / 2;
      totalWidth = maxItemWidth * items.length;
      itemWidth = maxItemWidth;
    } else {
      this.itemStartX = 0;
      totalWidth = barWidth;
    }

    int itemActiveWidth = Math.max(itemWidth, (int) (maxTextWidth + Screen.dp(40f)));
    int itemNormalWidth = (totalWidth - itemActiveWidth) / (items.length - 1);

    this.itemNormalWidth = itemNormalWidth;
    this.itemActiveDiff = itemActiveWidth - itemNormalWidth;
    if (nggramM3()) {
      // NGgram: navigation bar items share the width equally (the active item does not grow)
      this.itemNormalWidth = totalWidth / items.length;
      this.itemActiveDiff = 0;
    }

    this.circleRadius = (float) Math.sqrt((barWidth * barWidth) + (barHeight * barHeight)) * .5f;
    nggramPlace(); // NGgram
  }

  // Event handler

  private float touchStartX, touchStartY;
  private int touchIndex = -1, touchCenterX = -1;

  private int findCenterX (int lookupIndex) {
    if (items == null || items.length == 0) {
      return -1;
    }
    if (nggramM3()) {
      return lookupIndex < 0 || lookupIndex >= items.length ? -1 : lookupIndex < nggramLeft.length ? Math.round(nggramLeft[lookupIndex] + nggramWidth[lookupIndex] / 2f) : 0;
    }
    int cx = itemStartX;
    int index = 0;
    for (BarItem item : items) {
      int itemWidth = itemNormalWidth + (int) ((float) itemActiveDiff * item.factor);
      if (index == lookupIndex) {
        return cx + itemWidth / 2;
      }
      index++;
      cx += itemWidth;
    }
    return -1;
  }

  private int findTouchIndex (float x) {
    if (items == null || items.length == 0) {
      return -1;
    }
    if (nggramM3()) {
      for (int i = 0; i < nggramLeft.length && i < items.length; i++) {
        // the pill's ends belong to the first and the last tab
        if ((x >= nggramLeft[i] || (i == 0 && x >= nggramPillRect.left)) && (x < nggramLeft[i] + nggramWidth[i] || (i == items.length - 1 && x < nggramPillRect.right))) {
          return i;
        }
      }
      return -1;
    }
    int cx = itemStartX;
    int index = 0;
    for (BarItem item : items) {
      int itemWidth = itemNormalWidth + (int) ((float) itemActiveDiff * item.factor);
      if (x >= cx && x < cx + itemWidth) {
        return index;
      }
      index++;
      cx +=  itemWidth;
    }
    return -1;
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (nggramM3() && e.getAction() == MotionEvent.ACTION_DOWN && !nggramPillRect.contains(e.getX(), e.getY())) {
      return false; // NGgram: beside the floating pill: what is under it
    }
    flingDetector.onTouchEvent(e);

    if (items == null || items.length == 0 || overlayFactor != 0f) {
      return true;
    }

    float x = e.getX();
    float y = e.getY();
    if (nggramDragIndex != -1) {
      // NGgram: a held tab follows the finger to another place
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_MOVE:
          nggramDragTo(x);
          break;
        case MotionEvent.ACTION_POINTER_DOWN:
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
          nggramDrop();
          break;
      }
      return true;
    }
    if (nggramM3()) {
      nggramTrackPress(e, x, y);
    }

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        touchIndex = -1;
        touchCenterX = -1;
        touchStartX = x;
        touchStartY = y;
        if (nggramM3()) {
          touchIndex = findTouchIndex(x); // NGgram: the tabs differ in width
          touchCenterX = findCenterX(touchIndex);
          return true;
        }

        int cx = itemStartX;
        int index = 0;
        for (BarItem item : items) {
          int itemWidth = itemNormalWidth + (int) ((float) itemActiveDiff * item.factor);
          if (x >= cx && x < cx + itemWidth) {
            touchIndex = index;
            touchCenterX = cx + (int) ((float) itemWidth * .5f);
            break;
          }
          index++;
          cx += itemWidth;
        }

        return true;
      }
      case MotionEvent.ACTION_MOVE: {
        if (touchIndex != -1) {
          float xDiff = Math.abs(touchStartX - x);
          float yDiff = Math.abs(touchStartY - y);
          if (Math.max(xDiff, yDiff) > Screen.getTouchSlopBig()) {
            touchIndex = -1;
          }
        }
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        touchIndex = -1;
        return true;
      }
      case MotionEvent.ACTION_UP: {
        if (touchIndex != -1 && findTouchIndex(x) == touchIndex) {
          performSelection(touchIndex, false);
          return true;
        }
        break;
      }
    }
    return true;
  }

  // NGgram: the pressed item, for its state layer

  private int nggramPressedIndex = -1;

  private void nggramTrackPress (MotionEvent e, float x, float y) {
    int pressed = nggramPressedIndex;
    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN:
        pressed = findTouchIndex(x);
        break;
      case MotionEvent.ACTION_MOVE:
        if (pressed != -1 && Math.max(Math.abs(touchStartX - x), Math.abs(touchStartY - y)) > Screen.getTouchSlopBig()) {
          pressed = -1;
        }
        break;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        pressed = -1;
        break;
    }
    if (pressed != nggramPressedIndex) {
      nggramPressedIndex = pressed;
      invalidate();
    }
  }

  // Animation

  public boolean setSelectedIndex (int index) {
   return setSelectedIndex(index, false);
  }

  public boolean setSelectedIndex (int index, boolean ignorePermissionsRequest) {
    int centerX = findCenterX(index);
    if (centerX == -1) {
      return false;
    }
    touchCenterX = centerX;
    touchIndex = index;
    return performSelection(index, ignorePermissionsRequest);
  }

  private boolean isAnimating;
  private BarItem fromItem, toItem;
  private float factor;

  private boolean performSelection (final int index, boolean ignorePermissionsRequest) {
    if (isAnimating) {
      return false;
    }
    ViewUtils.onClick(this);
    if (callback != null) {
      if (this.index == index) {
        callback.onBottomTopRequested(index);
      } else if (!callback.onBottomPrepareSectionChange(this.index, index, ignorePermissionsRequest)) {
        return false;
      }
    }
    if (this.index == index) {
      return false;
    }
    this.isAnimating = true;
    this.fromItem = items[this.index];
    this.toItem = items[index];

    if (nggramM3()) {
      nggramStartSwitch(index); // NGgram: one spring drives the page switch and the indicator
      return true;
    }

    ValueAnimator obj;
    obj = AnimatorUtils.simpleValueAnimator();
    obj.addUpdateListener(animation -> setFactor(AnimatorUtils.getFraction(animation)));
    obj.addListener(new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        factor = 0f;
        MediaBottomBar.this.index = index;
        if (callback != null) {
          callback.onBottomSectionChanged(index);
        }
        isAnimating = false;
      }
    });
    obj.setDuration(240l);
    obj.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    obj.start();
    if (nggramIndicator != null && nggramM3()) {
      nggramIndicator.animateTo(index); // NGgram: the indicator springs to the new item
    }

    return true;
  }

  // NGgram: Material 3 Expressive tab switch. One spring (standard spatial default) moves the page fraction and the
  // indicator together, so the indicator lands as the incoming page settles. Reduce motion: a 150ms linear crossfade.

  private @androidx.annotation.Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramSwitchSpring;
  private int nggramSwitchTo = -1;

  private void nggramStartSwitch (final int toIndex) {
    nggramSwitchTo = toIndex;
    if (com.dpkydv.nggram.appearance.NggramMotion.reduce()) {
      ValueAnimator obj = AnimatorUtils.simpleValueAnimator();
      obj.addUpdateListener(animation -> setFactor(AnimatorUtils.getFraction(animation)));
      obj.addListener(new AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd (Animator animation) {
          nggramFinishSwitch(toIndex);
        }
      });
      obj.setDuration(150L);
      obj.setInterpolator(AnimatorUtils.LINEAR_INTERPOLATOR);
      obj.start();
      return;
    }
    if (nggramSwitchSpring == null) {
      nggramSwitchSpring = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, 0f, (s, value) -> setFactor(value));
    }
    nggramSwitchSpring.setEndListener(() -> nggramFinishSwitch(toIndex));
    nggramSwitchSpring.setValue(0f);
    nggramSwitchSpring.animateTo(1f);
  }

  // NGgram: a page swiped sideways (MediaLayout): the finger moves the switch a tap springs through, the pill with it, and
  // letting go springs it on or back

  /** The page at {@code toIndex} starts coming in under the finger; false: it can't now. */
  public boolean nggramBeginSwipe (int toIndex) {
    if (isAnimating || items == null || overlayFactor != 0f || callback == null || nggramDragIndex != -1 || toIndex < 0 || toIndex >= items.length || toIndex == index) {
      return false;
    }
    touchCenterX = findCenterX(toIndex);
    if (!callback.onBottomPrepareSectionChange(index, toIndex, false)) {
      return false;
    }
    isAnimating = true;
    fromItem = items[index];
    toItem = items[toIndex];
    factor = 0f;
    nggramSwitchTo = toIndex;
    return true;
  }

  /** How far the page has come in, 0..1. */
  public void nggramSwipeTo (float factor) {
    if (nggramSwitchTo != -1) {
      setFactor(me.vkryl.core.MathUtils.clamp(factor));
    }
  }

  /** The finger let go, moving at {@code velocity} pages per second towards the new page. */
  public void nggramEndSwipe (boolean commit, float velocity) {
    final int toIndex = nggramSwitchTo;
    if (toIndex == -1) {
      return;
    }
    if (nggramSwitchSpring == null) {
      nggramSwitchSpring = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT, 0f, (s, value) -> setFactor(value));
    }
    final float target = commit ? 1f : 0f;
    final Runnable end = () -> {
      if (commit) {
        nggramFinishSwitch(toIndex);
      } else {
        nggramCancelSwitch(toIndex);
      }
    };
    nggramSwitchSpring.setEndListener(null);
    nggramSwitchSpring.setValue(factor);
    if (factor == target) {
      end.run();
      return;
    }
    nggramSwitchSpring.setEndListener(end);
    nggramSwitchSpring.animateTo(target, velocity);
  }

  private void nggramCancelSwitch (int toIndex) {
    if (!isAnimating || nggramSwitchTo != toIndex) {
      return;
    }
    fromItem.factor = 1f;
    toItem.factor = 0f;
    factor = 0f;
    nggramSwitchTo = -1;
    if (nggramIndicator != null) {
      nggramIndicator.setValue(index);
    }
    nggramPlace();
    invalidate();
    if (callback != null) {
      callback.nggramOnSectionChangeCancelled(toIndex);
    }
    isAnimating = false;
  }

  private void nggramFinishSwitch (int toIndex) {
    if (!isAnimating || nggramSwitchTo != toIndex) {
      return;
    }
    if (fromItem != null) {
      fromItem.factor = 0f;
    }
    if (toItem != null) {
      toItem.factor = 1f;
    }
    factor = 0f;
    MediaBottomBar.this.index = toIndex;
    nggramSwitchTo = -1;
    if (nggramIndicator != null) {
      nggramIndicator.setValue(toIndex);
    }
    nggramPlace();
    invalidate();
    if (callback != null) {
      callback.onBottomSectionChanged(toIndex);
    }
    isAnimating = false;
  }

  private void setFactor (float factor) {
    if (this.factor != factor) {
      this.factor = factor;
      this.fromItem.factor = 1f - factor;
      this.toItem.factor = factor;
      if (nggramSwitchTo != -1 && nggramIndicator != null) {
        nggramIndicator.setValue(index + (nggramSwitchTo - index) * factor); // NGgram: on the page switch's spring
      }
      nggramPlace(); // NGgram
      invalidate();
      if (callback != null) {
        callback.onBottomFactorChanged(factor);
      }
    }
  }

  private float overlayFactor, overlayRadius;
  private int overlayCenterX, overlayCenterY;

  public void prepareOverlayAnimation () {
    overlayCenterX = itemStartX;
    overlayCenterY = barHeight / 2 - (int) ((float) (iconActivePadding - items[index].paddingTop) * factor);
    overlayRadius = (float) Math.sqrt((getMeasuredWidth() * getMeasuredWidth()) + (barHeight * barHeight)) * .5f;
    int cx = itemStartX;
    int i = 0;
    for (BarItem item : items) {
      int itemWidth = itemNormalWidth + Math.round((float) itemActiveDiff * item.factor);
      if (i == index) {
        overlayCenterX = cx + itemWidth / 2;
        break;
      }
      cx += itemWidth;
      i++;
    }
  }

  public void setOverlayFactor (float factor) {
    if (this.overlayFactor != factor) {
      this.overlayFactor = factor;
      nggramPlace(); // NGgram
      invalidate();
    }
  }

  // Drawing

  private static final float TEXT_THRESHOLD = .55f;
  private static final float TEXT_SCALE = .2f;

  private class MediaBottomBarBackground extends Drawable {
    private Paint iconPaint;
    private int iconColor;

    @Override
    public void draw (@NonNull Canvas c) {
      updateBarMetrics();
      int barWidth = getMeasuredWidth();
      if (items == null || items.length == 0 || barWidth == 0) {
        return;
      }

      int centerX = barWidth / 2;
      int centerY = barHeight / 2;
      int barHeight = MediaBottomBar.this.barHeight + MediaBottomBar.this.getPaddingBottom();

      if (nggramM3()) {
        // NGgram: the selection toolbar shares the bar's surfaceContainer: the items fade out, no reveal circle
        nggramDraw(c, 1f - overlayFactor);
        return;
      }
      if (overlayFactor != 1f) {
        int backgroundColor = Theme.getColor(items[index].backgroundColorId);


        if (factor == 0f) {
          c.drawRect(0, 0, barWidth, barHeight, Paints.fillingPaint(backgroundColor));
        } else {
          int toColor = Theme.getColor(toItem.backgroundColorId);

          c.drawRect(0, 0, barWidth, barHeight, Paints.fillingPaint(ColorUtils.compositeColor(backgroundColor, ColorUtils.alphaColor(factor, toColor))));

          float cx = touchCenterX;
          float cy = centerY - (int) ((float) (iconActivePadding - fromItem.paddingTop) * factor);

          float x = cx + (centerX - cx) * factor;
          float y = cy + (centerY - cy) * factor;

          c.drawCircle(x, y, circleRadius * factor, Paints.fillingPaint(toColor));
        }

        int cx = itemStartX;
        for (BarItem item : items) {
          int itemWidth = itemNormalWidth + Math.round((float) itemActiveDiff * item.factor);
          int itemCenterX = cx + itemWidth / 2 + Math.round(item.nggramShift); // NGgram: dragged into another place

          int iconCenterY = item.factor == 0f ? centerY : centerY - (int) ((float) (iconActivePadding - item.paddingTop) * item.factor);
          int iconAlpha = item.factor == 1f ? 255 : 255 - (int) ((255f * .25f) * (1f - item.factor));
          int color = Theme.getColor(ColorId.attachText);
          Paint bitmapPaint = iconPaint != null && iconColor == color ? iconPaint : (iconPaint = Paints.createPorterDuffPaint(iconPaint, iconColor = color));
          bitmapPaint.setAlpha(iconAlpha);
          if (item.icon != null) {
            Drawables.draw(c, item.icon, itemCenterX - item.icon.getMinimumWidth() / 2, iconCenterY - (int) ((float) item.icon.getMinimumHeight() * .5f), bitmapPaint);
          } else {
            c.drawCircle(itemCenterX, iconCenterY, Screen.dp(12f), Paints.fillingPaint(0xffffffff));
          }

          if (item.factor == 1f) {
            int textX = itemCenterX - (int) (item.measuredWidth * .5f);
            c.drawText(item.name, textX, textY, Paints.getRegularTextPaint(TEXT_SIZE, color));
          } else if (item.factor >= TEXT_THRESHOLD) {
            c.save();
            c.translate(itemCenterX, textY);

            float scale = (1f - TEXT_SCALE) + TEXT_SCALE * item.factor;
            c.scale(scale, scale);

            int textX = -(int) (item.measuredWidth * .5f);
            float textFactor = (item.factor - TEXT_THRESHOLD) / (1f - TEXT_THRESHOLD);

            c.drawText(item.name, textX, 0, Paints.getRegularTextPaint(TEXT_SIZE, ColorUtils.alphaColor(textFactor, color)));
            c.restore();
          }

          cx += itemWidth;
        }
      }

      if (overlayFactor != 0f) {
        final int fillingColor = Theme.fillingColor();
        if (overlayFactor != 1f) {
          c.drawCircle(overlayCenterX + (centerX - overlayCenterX) * overlayFactor, overlayCenterY + (centerY - overlayCenterY) * overlayFactor, overlayRadius * overlayFactor, Paints.fillingPaint(fillingColor));
          c.drawRect(0, 0, barWidth, barHeight, Paints.fillingPaint(ColorUtils.color((int) (255f * overlayFactor), fillingColor)));
        } else {
          c.drawRect(0, 0, barWidth, barHeight, Paints.fillingPaint(fillingColor));
        }
      }
    }

    @Override
    public void setAlpha (int alpha) {

    }

    @Override
    public void setColorFilter (ColorFilter colorFilter) {

    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity () {
      return PixelFormat.UNKNOWN;
    }
  }

  public int getCurrentColor ()  {
    if (nggramM3()) {
      return com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_LOW); // NGgram: the sheet's own, which goes on under the floating pill
    }
    int backgroundColor = Theme.getColor(items[index].backgroundColorId);
    if (factor != 0f) {
      int toColor = Theme.getColor(toItem.backgroundColorId);
      backgroundColor = ColorUtils.compositeColor(backgroundColor, ColorUtils.alphaColor(factor, toColor));
    }
    return backgroundColor;
  }

  // Gestures


  @Override
  public boolean onDown (MotionEvent e) {
    return true;
  }

  @Override
  public void onShowPress (MotionEvent e) {

  }

  @Override
  public boolean onSingleTapUp (MotionEvent e) {
    return false;
  }

  @Override
  public boolean onScroll (MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
    return false;
  }

  @Override
  public void onLongPress (MotionEvent e) {
    if (overlayFactor != 0f || items == null || touchIndex == -1 || touchIndex >= items.length || isAnimating) {
      return;
    }
    final int held = touchIndex;
    final boolean canMove = callback != null && callback.nggramCanMoveTabs() && items.length > 1;
    if (canMove) {
      // NGgram: and it can be dragged to another place from here on
      touchIndex = -1; // letting go doesn't switch
      nggramDragIndex = held;
      nggramDragX = e.getX();
      nggramDragStarted = false;
      if (getParent() != null) {
        getParent().requestDisallowInterceptTouchEvent(true);
      }
      if (nggramPressedIndex != -1) {
        nggramPressedIndex = -1;
      }
      performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
      invalidate();
    }
    // NGgram: only the tab shown has its name on it: held, the others say theirs, as the main bar's
    if (!nggramM3() || held == index || held >= nggramLeft.length) {
      return;
    }
    if (!canMove) {
      touchIndex = -1; // letting go doesn't switch
      performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
    }
    nggramHeldTooltip = org.thunderdog.challegram.tool.UI.getContext(getContext()).tooltipManager().builder(this)
      .locate((view, outRect) -> {
        if (held < nggramLeft.length) {
          outRect.set(Math.round(nggramLeft[held]), Math.round(nggramPillRect.top), Math.round(nggramLeft[held] + nggramWidth[held]), Math.round(nggramPillRect.bottom));
        }
      }).show(null, items[held].name).hideDelayed();
  }

  // NGgram: a held tab, dragged to another place: the ones it passes spring to the place it left. The order is kept
  // (MediaLayout), and Settings › Message box and sending › Attach menu tabs shows the same one.

  private int nggramDragIndex = -1;
  private float nggramDragX;
  private boolean nggramDragStarted;
  private @androidx.annotation.Nullable org.thunderdog.challegram.navigation.TooltipOverlayView.TooltipInfo nggramHeldTooltip;

  /** Where the tab's place starts, and how wide it is. */
  private float nggramTabLeft (int i) {
    if (nggramM3()) {
      return i < nggramLeft.length ? nggramLeft[i] : 0f;
    }
    float x = itemStartX;
    for (int k = 0; k < i; k++) {
      x += nggramTabWidth(k);
    }
    return x;
  }

  private float nggramTabWidth (int i) {
    return nggramM3() ? (i < nggramWidth.length ? nggramWidth[i] : 0f) : itemNormalWidth + Math.round((float) itemActiveDiff * items[i].factor);
  }

  private void nggramDragTo (float x) {
    if (!nggramDragStarted && Math.abs(x - nggramDragX) <= Screen.getTouchSlop()) {
      return; // held to read its name
    }
    if (!nggramDragStarted) {
      nggramDragStarted = true;
      nggramDragX = x;
      if (nggramHeldTooltip != null) {
        nggramHeldTooltip.hideNow();
        nggramHeldTooltip = null;
      }
    }
    final BarItem held = items[nggramDragIndex];
    final int last = items.length - 1;
    held.nggramShift += x - nggramDragX;
    nggramDragX = x;
    while (true) {
      final float left = nggramTabLeft(nggramDragIndex) + held.nggramShift, right = left + nggramTabWidth(nggramDragIndex);
      if (nggramDragIndex < last && right > nggramTabLeft(nggramDragIndex + 1) + nggramTabWidth(nggramDragIndex + 1) / 2f + Screen.dp(4f)) {
        nggramSwap(nggramDragIndex, nggramDragIndex + 1);
      } else if (nggramDragIndex > 0 && left < nggramTabLeft(nggramDragIndex - 1) + nggramTabWidth(nggramDragIndex - 1) / 2f - Screen.dp(4f)) {
        nggramSwap(nggramDragIndex, nggramDragIndex - 1);
      } else {
        break;
      }
    }
    // Not out of the bar
    final float min = nggramTabLeft(0) - nggramTabLeft(nggramDragIndex), max = nggramTabLeft(last) + nggramTabWidth(last) - nggramTabWidth(nggramDragIndex) - nggramTabLeft(nggramDragIndex);
    held.nggramShift = Math.max(min, Math.min(max, held.nggramShift));
    invalidate();
  }

  /** The held tab at {@code from} and the one next to it, {@code to}, change places; both stay where they are drawn. */
  private void nggramSwap (int from, int to) {
    final BarItem held = items[from], other = items[to];
    final float heldAt = nggramTabLeft(from) + held.nggramShift, otherAt = nggramTabLeft(to) + other.nggramShift;
    items[from] = other;
    items[to] = held;
    index = index == from ? to : index == to ? from : index;
    nggramDragIndex = to;
    if (nggramIndicator != null) {
      nggramIndicator.setValue(index);
    }
    nggramLabels = null; // measured by place
    nggramPlace();
    held.nggramShift = heldAt - nggramTabLeft(to);
    nggramSettle(other, otherAt - nggramTabLeft(from));
    performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
    if (callback != null) {
      callback.nggramOnTabMoved(from, to);
    }
  }

  /** From {@code shift} away to its place. */
  private void nggramSettle (BarItem item, float shift) {
    if (item.nggramShiftSpring == null) {
      item.nggramShiftSpring = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, shift, (s, value) -> {
        item.nggramShift = value;
        invalidate();
      }).setThreshold(.5f);
    }
    item.nggramShift = shift;
    item.nggramShiftSpring.setValue(shift);
    item.nggramShiftSpring.animateTo(0f);
  }

  private void nggramDrop () {
    final BarItem held = items[nggramDragIndex];
    nggramDragIndex = -1;
    nggramHeldTooltip = null; // it goes by itself
    nggramSettle(held, held.nggramShift);
    invalidate();
    if (nggramDragStarted && callback != null) {
      callback.nggramOnTabsArranged();
    }
    nggramDragStarted = false;
  }

  private boolean handleFling (boolean left) {
    if (items == null || items.length == 0 || overlayFactor != 0f) {
      return false;
    }
    int toIndex = left ? Math.max(0, index - 1) : Math.min(index + 1, items.length - 1);
    return toIndex != index && setSelectedIndex(toIndex);
  }

  @Override
  public boolean onFling (MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
    return Math.abs(velocityX) > Screen.dp(250, 1f) && handleFling(velocityX >= 0);
  }
}
