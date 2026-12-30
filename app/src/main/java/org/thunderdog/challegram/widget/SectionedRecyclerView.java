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
 * File created on 04/02/2016 at 15:47
 */
package org.thunderdog.challegram.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.core.ColorUtils;

public class SectionedRecyclerView extends RecyclerView implements Runnable {
  private LinearLayoutManager manager;
  private SectionedAdapter adapter;

  private final Paint letterPaint, bubbleLetterPaint;
  private int textLeft;
  private int textOffset;

  public SectionedRecyclerView (Context context) {
    super(context);
    setLayoutManager(manager = new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    addOnScrollListener(new OnScrollListener() {
      @Override
      public void onScrolled (RecyclerView recyclerView, int dx, int dy) {
        scrollY += dy;
        layoutSectionStuff();
        if (nggram && dy != 0) {
          nggramShow();
        }
      }
    });
    letterPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    letterPaint.setTypeface(Fonts.getRobotoBold());
    letterPaint.setTextSize(Screen.dp(20f));

    bubbleLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    bubbleLetterPaint.setColor(Theme.headerTextColor());
    bubbleLetterPaint.setTypeface(Fonts.getRobotoMedium());
    bubbleLetterPaint.setTextSize(Screen.dp(32f));

    textLeft = Screen.dp(25f);
    textOffset = Screen.dp(7f);

    if (nggram) {
      Runnable invalidate = this::invalidate;
      nggramAlpha = new com.dpkydv.nggram.appearance.NggramScrollIndicator.Anim(0f, .002f, invalidate);
      nggramPress = new com.dpkydv.nggram.appearance.NggramScrollIndicator.Anim(0f, .002f, invalidate);
      nggramLabelAlpha = new com.dpkydv.nggram.appearance.NggramScrollIndicator.Anim(0f, .002f, invalidate);
      nggramLabelScale = new com.dpkydv.nggram.appearance.NggramScrollIndicator.Anim(1f, .002f, invalidate);
    }
  }

  private boolean nggramGroups;

  /**
   * NGgram M3E: letter sections as segmented groups (Contacts, the countries of a poll). Opt-in: the text and log viewers
   * keep Telegram X's layout and letter gutter.
   */
  public void nggramEnableSectionGroups () {
    if (nggram && !nggramGroups) {
      nggramGroups = true;
      addItemDecoration(new NggramSectionGroups());
    }
  }

  // NGgram M3E: each letter section is a segmented group (16dp inset, 20dp outer and 4dp inner corners, 2dp gaps; the
  // rows give their MorphDrawable tile, see NggramR5People.bindTile, and this sets its segment) under a subheader in
  // titleSmall and primary (8dp above the first one, 24dp above the others, 8dp under it, the text at the tiles'
  // content edge). The 72dp letter gutter goes; the fast scroller keeps its letter label.

  private static final float NGGRAM_SUBHEADER_TOP_FIRST = 8f, NGGRAM_SUBHEADER_TOP = 24f, NGGRAM_SUBHEADER_BOTTOM = 8f;

  private static int nggramSubheaderLine () {
    return Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.lineHeightSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_TITLE_S));
  }

  /** The space above the first row of section {@code section}: its subheader (or only the group's top gap without one). */
  private int nggramSectionTop (int section) {
    if (!showSections) {
      return Screen.dp(section == 0 ? NGGRAM_SUBHEADER_TOP_FIRST : NGGRAM_SUBHEADER_TOP);
    }
    return Screen.dp((section == 0 ? NGGRAM_SUBHEADER_TOP_FIRST : NGGRAM_SUBHEADER_TOP) + NGGRAM_SUBHEADER_BOTTOM) + nggramSubheaderLine();
  }

  /** The height the decoration adds to the list: every subheader and the 2dp gaps between the rows of a group. */
  private int nggramExtraHeight () {
    if (adapter == null || !adapter.isReady()) {
      return 0;
    }
    int total = 0;
    final int gap = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.LIST_GAP);
    for (int section = 0; section < adapter.getSectionCount(); section++) {
      final int rows = adapter.nggramSectionEnd(section) - adapter.nggramSectionStart(section) + 1;
      if (rows > 0) {
        total += nggramSectionTop(section) + (rows - 1) * gap;
      }
    }
    return total;
  }

  private final class NggramSectionGroups extends ItemDecoration {
    @Override
    public void getItemOffsets (@NonNull android.graphics.Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull State state) {
      outRect.set(0, 0, 0, 0);
      if (adapter == null || !adapter.isReady() || !com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        return;
      }
      final int position = parent.getChildAdapterPosition(view);
      if (position == NO_POSITION || adapter.isSeparator(position)) {
        return;
      }
      final int section = adapter.getSectionForPosition(position);
      if (section < 0) {
        return;
      }
      final int inset = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.LIST_INSET);
      outRect.left = inset;
      outRect.right = inset;
      outRect.top = position == adapter.nggramSectionStart(section) ? nggramSectionTop(section) : Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.LIST_GAP);
    }

    @Override
    public void onDraw (@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull State state) {
      if (adapter == null || !adapter.isReady() || !com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        return;
      }
      final boolean rtl = Lang.rtl();
      final int width = getMeasuredWidth();
      final int textInset = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.LIST_INSET + 16f);
      final android.text.TextPaint paint = com.dpkydv.nggram.appearance.NggramR5People.subheaderPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY));
      final int line = nggramSubheaderLine();
      final int childCount = parent.getChildCount();
      for (int i = 0; i < childCount; i++) {
        View child = parent.getChildAt(i);
        final int position = parent.getChildAdapterPosition(child);
        if (position == NO_POSITION || adapter.isSeparator(position)) {
          continue;
        }
        final int section = adapter.getSectionForPosition(position);
        if (section < 0) {
          continue;
        }
        final int start = adapter.nggramSectionStart(section), end = adapter.nggramSectionEnd(section);
        final int segment = start == end ? com.dpkydv.nggram.appearance.NggramExpressive.SEGMENT_SINGLE :
          position == start ? com.dpkydv.nggram.appearance.NggramExpressive.SEGMENT_FIRST :
          position == end ? com.dpkydv.nggram.appearance.NggramExpressive.SEGMENT_LAST :
          com.dpkydv.nggram.appearance.NggramExpressive.SEGMENT_MIDDLE;
        com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable morph = com.dpkydv.nggram.appearance.NggramExpressive.findMorph(child.getBackground());
        if (morph != null) {
          morph.setSegment(segment);
        }
        if (showSections && position == start) {
          final String name = adapter.getSectionName(section);
          if (name.isEmpty()) {
            continue;
          }
          final float lineTop = child.getTop() + child.getTranslationY() - Screen.dp(NGGRAM_SUBHEADER_BOTTOM) - line;
          final float baseline = lineTop + line / 2f - (paint.descent() + paint.ascent()) / 2f;
          final int alpha = Math.round(255 * Math.max(0f, Math.min(1f, child.getAlpha())));
          final int saved = paint.getAlpha();
          paint.setAlpha(alpha * saved / 255);
          c.drawText(name, rtl ? width - textInset - paint.measureText(name) : textInset, baseline, paint);
          paint.setAlpha(saved);
        }
      }
    }
  }

  // NGgram: with Expressive design the fast scroller looks and moves like NggramScrollIndicator: a thumb that fades in
  // while scrolling and out 1.2s after, widens and turns primary when grabbed, with the letter in a label pill.
  private final boolean nggram = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private com.dpkydv.nggram.appearance.NggramScrollIndicator.Anim nggramAlpha, nggramPress, nggramLabelAlpha, nggramLabelScale;
  private final com.dpkydv.nggram.appearance.NggramScrollIndicator.Exclusion nggramExclusion = new com.dpkydv.nggram.appearance.NggramScrollIndicator.Exclusion();
  private final RectF nggramThumb = new RectF();
  private String nggramLabel;
  private final Runnable nggramHide = () -> {
    if (!this.caughtScrollbar && this.nggramAlpha != null) {
      this.nggramAlpha.animateTo(0f, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_SLOW);
    }
  };

  private void nggramShow () {
    removeCallbacks(nggramHide);
    nggramAlpha.animateTo(1f, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST);
    if (getScrollState() == SCROLL_STATE_IDLE && !caughtScrollbar) {
      postDelayed(nggramHide, 1200L);
    }
  }

  @Override
  public void onScrollStateChanged (int state) {
    super.onScrollStateChanged(state);
    if (nggram && state == SCROLL_STATE_IDLE && !caughtScrollbar && nggramAlpha.getTarget() > 0f) {
      removeCallbacks(nggramHide);
      postDelayed(nggramHide, 1200L);
      invalidate(); // settles the back gesture exclusion on the resting thumb
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if (nggram) {
      // NGgram: no hide callback or spring outlives the window
      removeCallbacks(nggramHide);
      nggramAlpha.setValue(0f);
      nggramPress.setValue(0f);
      nggramLabelAlpha.setValue(0f);
      nggramLabelScale.setValue(1f);
      nggramExclusion.clear(this);
    }
  }

  private void nggramCheckLabel () {
    String key = visibleSections > 0 ? largeKeys[0] : null;
    if (key != null && !key.equals(nggramLabel)) {
      if (nggramLabel != null && caughtScrollbar) {
        com.dpkydv.nggram.appearance.NggramScrollIndicator.labelTick(this);
      }
      nggramLabel = key;
    }
  }

  private void nggramDrawScrollbar (Canvas c) {
    float alpha = nggramAlpha.getValue();
    if (!scrollbarEnabled || scrollbarSpace <= 0 || alpha <= 0f) {
      nggramExclusion.clear(this);
      return;
    }
    boolean rtl = Lang.rtl();
    int width = getMeasuredWidth();
    float press = nggramPress.getValue();
    com.dpkydv.nggram.appearance.NggramScrollIndicator.layoutThumb(nggramThumb, scrollbarRect.top, scrollbarRect.bottom, press, rtl, width);
    com.dpkydv.nggram.appearance.NggramScrollIndicator.drawThumb(c, nggramThumb, Math.max(0f, Math.min(1f, press)), Math.min(1f, alpha));
    float labelAlpha = nggramLabelAlpha.getValue();
    String key = visibleSections > 0 ? largeKeys[0] : null;
    if (labelAlpha > 0f && key != null && key.length() > 0) {
      float cy = com.dpkydv.nggram.appearance.NggramScrollIndicator.labelCenterY(nggramThumb, 0, getScrollBarViewportHeight());
      float scale = com.dpkydv.nggram.appearance.NggramMotion.reduce() ? 1f : nggramLabelScale.getValue();
      com.dpkydv.nggram.appearance.NggramScrollIndicator.drawLabel(c, com.dpkydv.nggram.appearance.NggramScrollIndicator.labelAnchorX(nggramThumb, rtl), cy, key, Math.min(1f, labelAlpha) * Math.min(1f, alpha), scale, com.dpkydv.nggram.appearance.NggramScrollIndicator.labelWidth(key), rtl);
    }
    if (nggramAlpha.getTarget() <= 0f) {
      nggramExclusion.clear(this);
    } else if (!caughtScrollbar) {
      nggramExclusion.update(this, nggramThumb, rtl, width, getScrollState() != SCROLL_STATE_IDLE);
    }
  }

  private boolean showSections = true;

  public void setHideSections () {
    showSections = false;
  }

  public void setSectionedAdapter (SectionedAdapter adapter) {
    this.adapter = adapter;
    this.itemHeight = adapter.getItemHeight();
    setAdapter(adapter);
  }

  @Override
  protected void onMeasure (int widthSpec, int heightSpec) {
    super.onMeasure(widthSpec, heightSpec);
    if (adapter != null && adapter.isReady()) {
      post(this);
    }
  }

  @Override
  public void run () {
    layoutSectionStuff();
    invalidate();
  }

  // Sections stuff

  public void layoutSectionStuff () {
    layoutSections();
    layoutScrollbar();
  }

  private int itemHeight;
  private int visibleSections;
  private char[] keys = new char[5];
  private int[] pos = new int[5];
  private String[] largeKeys = new String[5];
  private float[] widths = new float[5];
  private float topFactor;

  private void layoutSections () {
    if (adapter == null || adapter.getSectionCount() == 0) {
      visibleSections = 0;
      return;
    }

    int firstVisiblePosition = manager.findFirstVisibleItemPosition();
    int lastVisiblePosition = manager.findLastVisibleItemPosition();

    int i = firstVisiblePosition;
    int firstVisibleSection;
    while ((firstVisibleSection = adapter.getSectionForPosition(i)) == -1 && i <= lastVisiblePosition) {
      i++;
    }
    i = lastVisiblePosition;
    int lastVisibleSection;
    while ((lastVisibleSection = adapter.getSectionForPosition(i)) == -1 && i >= firstVisiblePosition) {
      i--;
    }

    if (firstVisibleSection == -1 || lastVisibleSection == -1) {
      visibleSections = 0;
      return;
    }

    visibleSections = lastVisibleSection - firstVisibleSection + 1;

    if (largeKeys.length < visibleSections) {
      largeKeys = new String[visibleSections];
      pos = new int[visibleSections];
      widths = new float[visibleSections];
    }

    for (i = 0; i < visibleSections; i++) {
      largeKeys[i] = adapter.getSectionName(firstVisibleSection + i);
      widths[i] = U.measureText(largeKeys[i], letterPaint);

      Section section = adapter.sections[firstVisibleSection + i];
      View v = manager.findViewByPosition(section.startIndex == 0 || !adapter.needSeparators ? section.startIndex : section.startIndex + 1);

      if (i == 0) {
        int y = (int) ((float) itemHeight * .5f);
        int minY = v == null ? 0 : v.getTop() + y;

        if (y < minY || (adapter.needSeparators && section.count == 2) || (!adapter.needSeparators && section.count == 1)) {
          pos[i] = minY;
          topFactor = 1f;
          continue;
        }

        v = manager.findViewByPosition(section.startIndex + section.count - 1);

        if (v == null) {
          pos[i] = y;
          topFactor = 1f;
          continue;
        }

        int maxY = v.getTop() + y;

        if (y < maxY) {
          pos[i] = y;
          topFactor = 1f;
        } else if ((adapter.needSeparators && section.count == 2) || (!adapter.needSeparators && section.count == 1)) {
          pos[i] = maxY;
          topFactor = 1f;
        } else {
          pos[i] = maxY;
          topFactor = 1f - ((float) Math.abs(maxY - y) / (float) itemHeight);
        }
      } else {
        pos[i] = v == null ? -1 : v.getTop() + (int) ((float) itemHeight * .5f);
      }
    }
  }

  // Scrollbar stuff

  private boolean scrollbarEnabled;
  private int scrollbarSpace, scrollbarHeight;

  private final RectF scrollbarRect = new RectF();
  private final int scrollbarRadius = Screen.dp(2f);
  private final int scrollbarWidth = scrollbarRadius + scrollbarRadius;
  private final int scrollbarPadding = Screen.dp(9f);
  private final int scrollbarMinHeight = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 48f : 32f);

  private int getScrollBarViewportHeight () {
    return getMeasuredHeight() - getPaddingBottom();
  }

  private void layoutScrollbar () {
    if (adapter == null || adapter.getSectionCount() == 0) {
      scrollbarEnabled = false;
      return;
    }

    final int totalHeight = getScrollBarViewportHeight();
    if (totalHeight <= 0) {
      scrollbarEnabled = false;
      return;
    }

    int topItem = manager.findFirstCompletelyVisibleItemPosition();
    int bottomItem = manager.findLastCompletelyVisibleItemPosition();

    if (topItem == 0 && bottomItem == adapter.getItemCount() - 1) {
      scrollbarEnabled = false;
      return;
    }

    scrollbarEnabled = true;

    final int totalWidth = getMeasuredWidth();
    final float factor = calculateScrollbarFactor();

    final int maxScrollbarHeight = totalHeight - scrollbarPadding - scrollbarPadding;
    scrollbarHeight = Math.max((int) ((float) maxScrollbarHeight * Math.min(1f, ((float) totalHeight / (float) totalScrollY))), scrollbarMinHeight);

    scrollbarSpace = maxScrollbarHeight - scrollbarHeight;
    scrollbarRect.top = scrollbarPadding + (int) ((float) scrollbarSpace * factor);
    scrollbarRect.bottom = scrollbarRect.top + scrollbarHeight;
    scrollbarRect.right = Lang.rtl() ? scrollbarPadding + scrollbarWidth : totalWidth - scrollbarPadding;
    scrollbarRect.left = scrollbarRect.right - scrollbarWidth;
  }

  private int scrollY;
  private int totalScrollY;
  private int scrollCount;

  private boolean scrollbarInvalidated;

  public void invalidateScrollbarFactor () {
    scrollbarInvalidated = true;
  }

  private float calculateScrollbarFactor () {
    if (manager.findFirstVisibleItemPosition() == 0) {
      View view = manager.findViewByPosition(0);
      if (view != null) {
        scrollY = nggram ? -manager.getDecoratedTop(view) : -view.getTop(); // NGgram M3E: the first subheader is a decoration offset
      } else {
        scrollY = 0;
      }
    }

    final int itemCount = adapter.getItemCount();
    if (itemCount != scrollCount || scrollbarInvalidated) {
      scrollbarInvalidated = false;
      final int separatorHeight = adapter.getSeparatorHeight();
      scrollCount = itemCount;
      totalScrollY = 0;
      for (int i = 0, j = 0; i < itemCount; i++) {
        if (adapter.isSeparator(i)) {
          totalScrollY += separatorHeight;
        } else {
          totalScrollY += adapter.getItemHeight(j);
          j++;
        }
      }
      if (nggramGroups) {
        totalScrollY += nggramExtraHeight(); // NGgram M3E: subheaders and gaps
      }
    }

    return (float) scrollY / (float) (totalScrollY - getScrollBarViewportHeight());
  }

  private final RectF bubbleRect = new RectF();
  private final int bubbleRadius = Screen.dp(44f);
  private final int bubbleTextOffset = Screen.dp(13f);
  private final int bubbleMinRadius = Screen.dp(3f);

  private float bubbleFactor;
  private char lastBubble;
  private String lastBigBubble;
  private int bubbleTextWidth;
  private boolean caughtScrollbar;

  @Override
  public boolean onInterceptTouchEvent (MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      return checkScrollbar(e.getX(), e.getY()) || super.onInterceptTouchEvent(e);
    }
    return caughtScrollbar || super.onInterceptTouchEvent(e);
  }

  private boolean checkScrollbar (float x, float y) {
    if (nggram) {
      return visibleSections > 0 && scrollbarEnabled && nggramAlpha.getValue() >= .5f && com.dpkydv.nggram.appearance.NggramScrollIndicator.hitTest(x, y, scrollbarRect.top, scrollbarRect.bottom, Lang.rtl(), getMeasuredWidth());
    }
    return visibleSections > 0 && scrollbarEnabled && x >= scrollbarRect.left - scrollbarPadding && x <= scrollbarRect.right + scrollbarPadding && y >= scrollbarRect.top - scrollbarPadding && y <= scrollbarRect.bottom + scrollbarPadding;
  }

  public void setFactor (float factor) {
    if (this.bubbleFactor != factor) {
      this.bubbleFactor = factor;
      // int color = bubbleChanger.getColor(factor);
      // scrollbarPaint.setColor(scrollbarChanger.getColor(factor));
      // bubblePaint.setColor(color);
      // bubbleLetterPaint.setAlpha((int) (255f * bubbleFactor));
      invalidate();
    }
  }

  public float getFactor () {
    return bubbleFactor;
  }

  private static final long DURATION = 150l;

  private void openScrollbar () {
    if (nggram) {
      removeCallbacks(nggramHide);
      nggramAlpha.animateTo(1f, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST);
      nggramPress.animateTo(1f, com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST);
      if (nggramLabelAlpha.getValue() <= 0f) {
        nggramLabelScale.setValue(.6f);
      }
      nggramLabelAlpha.animateTo(1f, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST);
      nggramLabelScale.animateTo(1f, com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST);
      nggramLabel = visibleSections > 0 ? largeKeys[0] : null;
      android.view.ViewParent parent = getParent();
      if (parent != null) {
        parent.requestDisallowInterceptTouchEvent(true);
      }
      com.dpkydv.nggram.NggramHaptics.tick(this); // NGgram: off with Haptic feedback
      stopScroll();
      return;
    }
    ValueAnimator obj;
    final float startFactor = getFactor();
    final float diffFactor = 1f - startFactor;
    obj = AnimatorUtils.simpleValueAnimator();
    obj.addUpdateListener(animation -> setFactor(startFactor + diffFactor * AnimatorUtils.getFraction(animation)));
    obj.setDuration(DURATION);
    obj.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
    obj.start();
    stopScroll();
  }

  private void closeScrollbar (boolean animated) {
    if (nggram) {
      if (animated) {
        nggramPress.animateTo(0f, com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST);
        nggramLabelAlpha.animateTo(0f, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST);
        nggramLabelScale.animateTo(.8f, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST);
      } else {
        nggramPress.setValue(0f);
        nggramLabelAlpha.setValue(0f);
        invalidate();
      }
      removeCallbacks(nggramHide);
      postDelayed(nggramHide, 1200L);
      return;
    }
    if (animated) {
      ValueAnimator obj;
      obj = AnimatorUtils.simpleValueAnimator();
      final float startFactor = getFactor();
      obj.addUpdateListener(animation -> setFactor(startFactor - startFactor * AnimatorUtils.getFraction(animation)));
      obj.setDuration(DURATION);
      obj.setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR);
      obj.start();
    } else {
      setFactor(0f);
    }
  }

  private float lastScrollY;
  private void moveScrollbar (float y) {
    float dy = y - lastScrollY;
    lastScrollY = y;
    float scale = (float) totalScrollY / (float) getScrollBarViewportHeight();
    int by = (int) (dy * scale);
    if (by != 0) {
      scrollBy(0, by);
      if (nggram) {
        nggramCheckLabel();
      }
    }
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        if (caughtScrollbar = checkScrollbar(e.getX(), lastScrollY = e.getY())) {
          openScrollbar();
        }
        break;
      }
      case MotionEvent.ACTION_MOVE: {
        if (caughtScrollbar) {
          moveScrollbar(e.getY());
        }
        break;
      }
      case MotionEvent.ACTION_UP: {
        if (caughtScrollbar) {
          closeScrollbar(true);
          caughtScrollbar = false;
          return true;
        }
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        if (caughtScrollbar) {
          closeScrollbar(false);
          caughtScrollbar = false;
          return true;
        }
        break;
      }
    }
    return caughtScrollbar || super.onTouchEvent(e);
  }

  @Override
  public void draw (Canvas c) {
    super.draw(c);

    // Sections drawing (NGgram M3E: the subheaders of NggramSectionGroups instead of the letter gutter)
    if (showSections && !nggramGroups) {
      letterPaint.setColor(Theme.textDecentColor());
      boolean rtl = Lang.rtl();
      int viewWidth = getMeasuredWidth();
      if (topFactor != 1f && visibleSections > 0) {
        letterPaint.setAlpha((int) (255f * topFactor));
        c.drawText(largeKeys[0], rtl ? viewWidth - textLeft - widths[0] : textLeft, pos[0] + textOffset, letterPaint);
        letterPaint.setAlpha(255);
        for (int i = 1; i < visibleSections; i++) {
          c.drawText(largeKeys[i], rtl ? viewWidth - textLeft - widths[i] : textLeft, pos[i] + textOffset, letterPaint);
        }
      } else {
        for (int i = 0; i < visibleSections; i++) {
          c.drawText(largeKeys[i], rtl ? viewWidth - textLeft - widths[i] : textLeft, pos[i] + textOffset, letterPaint);
        }
      }
    }

    // Scrollbar drawing
    if (nggram) {
      nggramDrawScrollbar(c);
      return;
    }
    if (scrollbarEnabled && scrollbarSpace > 0) {
      int inactiveColor = Theme.getColor(ColorId.sectionedScrollBar);
      int activeColor = ColorUtils.compositeColor(Theme.headerColor(), Theme.getColor(ColorId.sectionedScrollBarActive));
      int activeTextColor = ColorUtils.compositeColor(Theme.headerTextColor(), Theme.getColor(ColorId.sectionedScrollBarActiveContent));

      c.drawRoundRect(scrollbarRect, scrollbarRadius, scrollbarRadius, Paints.fillingPaint(ColorUtils.fromToArgb(inactiveColor, activeColor, bubbleFactor)));

      if (visibleSections <= 0 || bubbleFactor <= 0f || (largeKeys[0] == null || largeKeys[0].length() == 0)) {
        return;
      }

      if (lastBigBubble == null || !lastBigBubble.equals(largeKeys[0])) {
        lastBigBubble = largeKeys[0];
        bubbleTextWidth = (int) U.measureText(lastBigBubble, bubbleLetterPaint);
      }

      final int scrollbarAnchorHeight = scrollbarHeight < bubbleRadius ? scrollbarHeight : bubbleRadius;
      final int cx = (int) (Lang.rtl() ? scrollbarRect.right + scrollbarPadding + bubbleRadius : scrollbarRect.left - scrollbarPadding - bubbleRadius);
      final int cy = (int) Math.max(scrollbarRect.top + scrollbarAnchorHeight - bubbleRadius, bubbleRadius + scrollbarPadding);

      final int rectLeft = Lang.rtl() ? cx - bubbleRadius : cx;
      final int scrollbarCenter;

      float rectFactor;

      int rectTop, rectBottom;

      scrollbarCenter = (int) (scrollbarRect.top + (float) scrollbarAnchorHeight * .5f);
      if (scrollbarCenter < cy) {
        rectTop = (int) scrollbarRect.top;
        rectBottom = cy;
      } else {
        rectTop = cy;
        rectBottom = (int) scrollbarRect.top + scrollbarAnchorHeight;
      }

      int rectHeight = rectBottom - rectTop;
      if (rectHeight < bubbleRadius) {
        rectFactor = 1f - Math.min(1f, ((float) (bubbleRadius - rectHeight) / ((float) bubbleRadius * .5f)));
      } else {
        rectFactor = 1f;
      }

      final boolean saved = bubbleFactor != 1f;
      if (saved) {
        final float scale = bubbleFactor;
        final float scaleY = scrollbarRect.top + ((float) scrollbarAnchorHeight * .5f);
        c.save();
        c.translate((float) (Lang.rtl() ? -scrollbarPadding : scrollbarPadding) * (1f - bubbleFactor), 0);
        c.scale(scale, scale, Lang.rtl() ? rectLeft : rectLeft + bubbleRadius, scaleY);
        rectFactor *= bubbleFactor;
      }

      int bubbleColor = ColorUtils.fromToArgb(ColorUtils.compositeColor(Theme.fillingColor(), inactiveColor), activeColor, bubbleFactor);
      if (rectFactor != 0f) {
        bubbleRect.top = cy - bubbleRadius;
        bubbleRect.bottom = cy + bubbleRadius;
        bubbleRect.left = cx - bubbleRadius;
        bubbleRect.right = cx + bubbleRadius;

        c.save();
        if (scrollbarCenter < cy) {
          c.clipRect(rectLeft, cy - bubbleRadius, rectLeft + bubbleRadius, cy);
        } else {
          c.clipRect(rectLeft, cy, rectLeft + bubbleRadius, cy + bubbleRadius);
        }
        float rectRadius = Math.max(bubbleMinRadius, bubbleRadius * (1f - rectFactor));
        c.drawRoundRect(bubbleRect, rectRadius, rectRadius, Paints.fillingPaint(bubbleColor));
        c.restore();
      }

      c.drawCircle(cx, cy, bubbleRadius, Paints.fillingPaint(bubbleColor));

      bubbleLetterPaint.setColor(ColorUtils.alphaColor(bubbleFactor, activeTextColor));
      if (lastBigBubble.length() <= 2 || bubbleTextWidth <= bubbleRadius) {
        c.drawText(lastBigBubble, cx - (int) ((float) bubbleTextWidth * .5f), cy + bubbleTextOffset, bubbleLetterPaint);
      } else {
        float scale = (float) bubbleRadius / (float) bubbleTextWidth;
        c.save();
        c.scale(scale, scale, cx, cy);
        c.drawText(lastBigBubble, cx - (int) ((float) bubbleTextWidth * .5f), cy + bubbleTextOffset, bubbleLetterPaint);
        c.restore();
      }

      if (saved) {
        c.restore();
      }
    }
  }

  // Sectioned stuff

  public static class SectionViewHolder extends RecyclerView.ViewHolder {
    public SectionViewHolder (View itemView) {
      super(itemView);
    }
  }

  public static abstract class SectionedAdapter extends RecyclerView.Adapter<SectionViewHolder> {
    private Section[] sections;
    private int totalCount;

    protected SectionedRecyclerView parent;
    protected Context context;
    private boolean needSeparators;

    public SectionedAdapter (SectionedRecyclerView parentView) {
      this.parent = parentView;
      this.context = parentView.getContext();

      registerAdapterDataObserver(new AdapterDataObserver() {
        @Override
        public void onItemRangeRemoved (int positionStart, int itemCount) {
          postUpdate();
        }

        @Override
        public void onItemRangeInserted (int positionStart, int itemCount) {
          postUpdate();
        }

        @Override
        public void onChanged () {
          updateSections();
          postUpdate();
        }

        private void postUpdate () {
          parent.post(parent);
        }
      });
    }

    public void setNeedSeparators () {
      needSeparators = true;
    }

    public boolean needSeparators () {
      return needSeparators;
    }

    public boolean isReady () {
      return sections != null && sections.length == getSectionCount();
    }

    public void updateSections () {
      boolean updated = false;
      if (sections == null || sections.length != getSectionCount()) {
        sections = new Section[getSectionCount()];
        updated = true;
      }

      int i = 0, pos = 0, count; Section s;
      for (Section unused : sections) {
        if (updated) {
          s = new Section();
          sections[i] = s;
        } else {
          s = unused;
        }

        count = getRowsInSection(i);

        s.startIndex = pos;
        s.count = pos == 0 || !needSeparators ? count : count + 1;

        pos += s.count;
        i++;
      }
      totalCount = pos;
    }

    public int getDataPosition (int section, int sourcePosition) {
      return needSeparators ? (section == -1 || (sourcePosition != 0 && sections[section].startIndex == sourcePosition) ? -1 : sourcePosition - section) : sourcePosition;
    }

    public int getDataPosition (int sourcePosition) {
      return needSeparators ? getDataPosition(getSectionForPosition(sourcePosition), sourcePosition) : sourcePosition;
    }

    public int getSectionedPosition (int position) {
      int section = getSectionForPosition(position);
      if (section == -1)
        return -1;
      if (section == 0)
        return position;
      if (needSeparators)
        return position - sections[section].startIndex - 1;
      else
        return position - sections[section].startIndex;
    }

    /** NGgram M3E: the adapter position of the first row of {@code section} (after its separator, if any). */
    public int nggramSectionStart (int section) {
      if (sections == null || section < 0 || section >= sections.length) {
        return -1;
      }
      final Section s = sections[section];
      return needSeparators && section > 0 ? s.startIndex + 1 : s.startIndex;
    }

    /** NGgram M3E: the adapter position of the last row of {@code section}. */
    public int nggramSectionEnd (int section) {
      if (sections == null || section < 0 || section >= sections.length) {
        return -2;
      }
      final Section s = sections[section];
      return s.startIndex + s.count - 1;
    }

    public int getSectionForPosition (int pos) {
      int i = 0;
      for (Section s : sections) {
        if (pos == s.startIndex)
          return needSeparators ? (i == 0 ? 0 : -1) : i;
        if (pos > s.startIndex && pos < s.startIndex + s.count)
          return i;
        i++;
      }
      return -1;
    }

    public abstract int getSectionCount ();
    public abstract int getRowsInSection (int section);
    public abstract int getItemHeight ();
    public int getItemHeight (int adapterPosition) {
      return getItemHeight();
    }
    public abstract View createView (int viewType);
    public abstract void updateView (SectionViewHolder holder, int position, boolean isUpdate);
    public final int getSeparatorHeight () {
      return Screen.dp(22f);
    }

    public void attachViewToWindow (SectionViewHolder holder) { }
    public void detachViewFromWindow (SectionViewHolder holder) { }

    @Override
    public void onViewAttachedToWindow (SectionViewHolder holder) {
      if (holder.getItemViewType() == 0) {
        attachViewToWindow(holder);
      }
    }

    @Override
    public void onViewDetachedFromWindow (SectionViewHolder holder) {
      if (holder.getItemViewType() == 0) {
        detachViewFromWindow(holder);
      }
    }

    @NonNull
    public abstract String getSectionName (int section);

    public boolean isSeparator (int index) {
      return needSeparators && getSectionedPosition(index) == -1;
    }

    @Override
    public final int getItemCount () {
      return totalCount;
    }

    @Override
    public SectionViewHolder onCreateViewHolder (ViewGroup parent, int viewType) {
      if (viewType == 0) {
        SeparatorView view = new SeparatorView(context);
        view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, getSeparatorHeight()));
        view.setOffsets(Screen.dpf(72f), Screen.dpf(22f));
        return new SectionViewHolder(view);
      } else {
        return new SectionViewHolder(createView(viewType));
      }
    }

    public void updateViewByPosition (int position) {
      View view = parent.getLayoutManager().findViewByPosition(position);
      if (view != null) {
        SectionViewHolder holder = (SectionViewHolder) parent.getChildViewHolder(view);
        if (holder != null) {
          updateView(holder, position, true);
          return;
        }
      }
      notifyItemChanged(position);
    }

    @Override
    public void onBindViewHolder (@NonNull SectionViewHolder holder, int position) {
      if (!isSeparator(position)) {
        updateView(holder, position, false);
      }
    }

    @Override
    public int getItemViewType (int position) {
      return isSeparator(position) ? 0 : 1;
    }
  }

  private static class Section {
    public int startIndex, count;
  }
}
