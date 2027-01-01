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
package com.dpkydv.nggram.appearance;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

import androidx.annotation.NonNull;

import org.thunderdog.challegram.tool.Screen;

/**
 * The edge of a frosted bar: a thin light line that is bright along the top and fades out towards the bottom, the way
 * light catches the rim of a pane of glass. Drawn over the blur and the coat.
 */
final class NggramGlassRim {
  private NggramGlassRim () { }

  private static final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static LinearGradient gradient;
  private static float gradientTop = Float.NaN, gradientBottom = Float.NaN;
  private static int gradientTopColor;
  private static final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
  private static LinearGradient sheenGradient;
  private static float sheenTop = Float.NaN, sheenBottom = Float.NaN;
  private static int sheenColor;

  static {
    rim.setStyle(Paint.Style.STROKE);
  }

  /** {@code strength} 0..1: how much of the rim is there (the bar fading in, or turning solid). */
  static void draw (@NonNull Canvas c, @NonNull Path shape, @NonNull RectF bounds, boolean dark, float strength) {
    if (strength <= 0f || bounds.height() <= 0f) {
      return;
    }
    final int top = ((int) ((dark ? 0x52 : 0x99) * strength) << 24) | 0xffffff;
    // A much fainter catch of light on the lower edge, like the thickness of the pane
    final int bottomEdge = ((int) ((dark ? 0x1c : 0x38) * strength) << 24) | 0xffffff;
    if (gradient == null || gradientTop != bounds.top || gradientBottom != bounds.bottom || gradientTopColor != top + bottomEdge) {
      final float mid = bounds.top + Math.min(bounds.height() * .5f, Screen.dp(18f));
      gradient = new LinearGradient(0, bounds.top, 0, bounds.bottom,
        new int[] {top, top & 0x40ffffff, 0x00ffffff, 0x00ffffff, bottomEdge},
        new float[] {0f, (mid - bounds.top) / bounds.height(), .6f, .88f, 1f},
        Shader.TileMode.CLAMP);
      gradientTop = bounds.top;
      gradientBottom = bounds.bottom;
      gradientTopColor = top + bottomEdge;
    }
    // A faint glow just under the rim, so the pane looks lit from above and not only outlined
    final int glow = ((int) ((dark ? 0x14 : 0x30) * strength) << 24) | 0xffffff;
    if (sheenGradient == null || sheenTop != bounds.top || sheenBottom != bounds.bottom || sheenColor != glow) {
      final float end = Math.min(bounds.height(), Screen.dp(28f));
      sheenGradient = new LinearGradient(0, bounds.top, 0, bounds.top + end, glow, 0x00ffffff, Shader.TileMode.CLAMP);
      sheenTop = bounds.top;
      sheenBottom = bounds.bottom;
      sheenColor = glow;
    }
    sheen.setShader(sheenGradient);
    c.save();
    c.clipPath(shape);
    c.drawRect(bounds, sheen);
    c.restore();
    final float width = Math.max(1f, Screen.dp(1f));
    rim.setStrokeWidth(width * 2f); // half of it is cut away by the shape
    rim.setShader(gradient);
    final int save = c.save();
    c.clipPath(shape);
    c.drawPath(shape, rim);
    c.restoreToCount(save);
  }
}
