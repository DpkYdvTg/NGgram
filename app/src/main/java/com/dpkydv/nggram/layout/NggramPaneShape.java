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
package com.dpkydv.nggram.layout;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.graphics.shapes.Morph;

import com.dpkydv.nggram.NggramHaptics;
import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramLoadingShapes;
import com.dpkydv.nggram.appearance.NggramMotion;
import com.dpkydv.nggram.appearance.NggramShapes;

import org.thunderdog.challegram.tool.Screen;

/**
 * The icon of the empty pane (no chat open yet) on one of Material's shapes, as the empty lists have it. Only for the fun of
 * it, a tap turns it into the next shape, those of Appearance › Loading shapes.
 */
final class NggramPaneShape extends ImageView {
  static final float SIZE_DP = 144f, ICON_DP = 56f;

  private final Path path = new Path();
  private final Matrix matrix = new Matrix();
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  /** How many shapes it has gone through, on its way to the next one in between. */
  private final NggramExpressive.Spring shape = new NggramExpressive.Spring(NggramExpressive.SPATIAL_DEFAULT, 0f, (s, value) -> invalidate());
  private int taps;

  NggramPaneShape (Context context) {
    super(context);
    final int padding = Screen.dp((SIZE_DP - ICON_DP) / 2f);
    setPadding(padding, padding, padding, padding);
    setScaleType(ScaleType.FIT_CENTER);
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    shape.setThreshold(.002f);
    setOnClickListener(v -> {
      taps++;
      NggramHaptics.segmentTick(this);
      if (NggramMotion.reduce()) {
        shape.setValue(taps);
        invalidate();
      } else {
        shape.animateTo(taps);
      }
    });
    setSoundEffectsEnabled(false);
  }

  @Override
  protected void onDraw (@NonNull Canvas c) {
    final int set = NggramLoadingShapes.current();
    final Morph[] morphs = NggramLoadingShapes.morphs(set);
    if (morphs != null && morphs.length > 0) {
      final float at = Math.max(0f, shape.getValue());
      final int step = (int) at;
      NggramShapes.toPath(morphs[step % morphs.length], at - step, path);
      NggramShapes.fit(path, getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()) * NggramLoadingShapes.scale(set), 90f * at, matrix);
      paint.setColor(NggramExpressive.color(NggramExpressive.PRIMARY_CONTAINER));
      c.drawPath(path, paint);
    }
    super.onDraw(c);
  }
}
