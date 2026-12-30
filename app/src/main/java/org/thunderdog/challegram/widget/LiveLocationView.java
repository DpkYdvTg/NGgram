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
 * File created on 20/03/2018
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.lambda.Destroyable;

public class LiveLocationView extends View implements Destroyable {
  private Drawable liveLocationBmp;

  public LiveLocationView (Context context) {
    super(context);
    liveLocationBmp = Drawables.get(getResources(), R.drawable.baseline_location_on_48);
    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(132f)));
  }

  @Override
  public void performDestroy () {
    if (liveLocationBmp != null) {
      liveLocationBmp = null;
    }
  }

  private long nextScheduleTime;

  @Override
  protected void onDraw (Canvas c) {
    if (liveLocationBmp == null) {
      return;
    }
    if (nggram) {
      nggramDraw(c);
      return;
    }
    int cx = getMeasuredWidth() / 2;
    int cy = getMeasuredHeight() / 2;
    Drawables.draw(c, liveLocationBmp, cx - liveLocationBmp.getMinimumWidth() / 2, cy - liveLocationBmp.getMinimumHeight() / 2, Paints.whitePorterDuffPaint());
    long delay = DrawAlgorithms.drawWaves(c, cx, cy - Screen.dp(4f), 0xffffffff, true, nextScheduleTime);
    if (delay != -1) {
      nextScheduleTime = SystemClock.uptimeMillis() + delay;
      postInvalidateDelayed(delay);
    }
  }

  // NGgram M3E: the header of the "Share live location" sheet (ViewController#openLiveLocationAlert). No blue band: on
  // the sheet colour, a 96dp nine-sided cookie in primaryContainer holds the location pin in onPrimaryContainer, with
  // Telegram X's broadcast waves in the same colour, and the headline "Share live location" (headlineSmall, onSurface)
  // under it; the explanation follows as the sheet's own supporting text. Laid out in Telegram X's 132dp.

  private final boolean nggram = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private static final float NGGRAM_HERO = 96f, NGGRAM_ICON = 40f;
  private final android.graphics.Path nggramShape = new android.graphics.Path();
  private final android.graphics.Matrix nggramMatrix = new android.graphics.Matrix();
  private final android.graphics.Paint nggramPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  private @androidx.annotation.Nullable android.text.TextPaint nggramTitlePaint;
  private @androidx.annotation.Nullable String nggramTitle;
  private @androidx.annotation.Nullable Drawable nggramIcon;
  private int nggramShapeWidth = -1;

  @Override
  public void setBackground (Drawable background) {
    // NGgram M3E: the header sits on the sheet colour (Telegram X gives it ColorId.file)
    super.setBackground(nggram ? null : background);
  }

  @Override
  @SuppressWarnings("deprecation")
  public void setBackgroundDrawable (Drawable background) {
    super.setBackgroundDrawable(nggram ? null : background);
  }

  private void nggramDraw (Canvas c) {
    final int width = getWidth();
    final float cx = width / 2f;
    final float cy = Screen.dpf(NGGRAM_HERO) / 2f;
    if (nggramIcon == null) {
      nggramIcon = Drawables.get(getResources(), com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_location_on_48));
    }
    if (nggramShapeWidth != width) {
      nggramShapeWidth = width;
      com.dpkydv.nggram.appearance.NggramShapes.toPath(com.dpkydv.nggram.appearance.NggramShapes.COOKIE_9, nggramShape);
      com.dpkydv.nggram.appearance.NggramShapes.fit(nggramShape, cx, cy, Screen.dpf(NGGRAM_HERO), 0f, nggramMatrix);
    }
    nggramPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY_CONTAINER));
    c.drawPath(nggramShape, nggramPaint);
    final int content = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY_CONTAINER);
    final float iconScale = Screen.dpf(NGGRAM_ICON) / Math.max(1, nggramIcon.getMinimumWidth());
    final int saveCount = c.save();
    c.scale(iconScale, iconScale, cx, cy);
    com.dpkydv.nggram.appearance.NggramR6B7Places.drawIcon(c, nggramIcon, cx, cy, content, 1f);
    c.restoreToCount(saveCount);
    if (!com.dpkydv.nggram.appearance.NggramMotion.reduce()) {
      // Telegram X's broadcast waves on both sides of the pin's head, inside the cookie
      long delay = DrawAlgorithms.drawWaves(c, cx, cy - Screen.dp(3f), content, true, nextScheduleTime);
      if (delay != -1) {
        nextScheduleTime = SystemClock.uptimeMillis() + delay;
        postInvalidateDelayed(delay);
      }
    }
    if (nggramTitlePaint == null) {
      nggramTitlePaint = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
      nggramTitlePaint.setTypeface(com.dpkydv.nggram.appearance.NggramExpressive.typeface(com.dpkydv.nggram.appearance.NggramExpressive.TS_HEADLINE_S, false));
      nggramTitlePaint.setTextSize(Screen.dpf(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_HEADLINE_S)));
      nggramTitlePaint.setTextAlign(android.graphics.Paint.Align.CENTER);
    }
    if (nggramTitle == null) {
      nggramTitle = com.dpkydv.nggram.appearance.NggramR5Lists.sentence(R.string.ShareLiveLocation, R.string.NggramR6B7ShareLiveLocation);
      final float maxWidth = width - Screen.dpf(48f);
      if (maxWidth > 0 && nggramTitlePaint.measureText(nggramTitle) > maxWidth) {
        nggramTitle = android.text.TextUtils.ellipsize(nggramTitle, nggramTitlePaint, maxWidth, android.text.TextUtils.TruncateAt.END).toString();
      }
    }
    nggramTitlePaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE));
    // The headline's 32dp line box starts 4dp under the hero and ends at the view's 132dp
    final float lineTop = Screen.dpf(NGGRAM_HERO + 4f), lineHeight = Screen.dpf(com.dpkydv.nggram.appearance.NggramExpressive.lineHeightSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_HEADLINE_S));
    final float baseline = lineTop + lineHeight / 2f - (nggramTitlePaint.ascent() + nggramTitlePaint.descent()) / 2f;
    c.drawText(nggramTitle, cx, baseline, nggramTitlePaint);
  }

  @Override
  protected void onSizeChanged (int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    nggramTitle = null; // ellipsized for the new width
  }
}
