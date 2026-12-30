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
 * File created on 13/07/2018
 */
package org.thunderdog.challegram.mediaview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.view.View;

import org.thunderdog.challegram.tool.DrawAlgorithms;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;

class PlayPauseButton extends View implements FactorAnimator.Target {
  private final Path playPausePath = new Path();
  private float playPauseDrawFactor = -1f;
  private final BoolAnimator playPauseAnimator = new BoolAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 160l);

  public PlayPauseButton (Context context) {
    super(context);
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    invalidate();
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) { }

  public void setIsPlaying (boolean isPlaying, boolean animated) {
    playPauseAnimator.setValue(isPlaying, animated);
  }

  // NGgram: Material 3 Expressive play/pause: a 40dp primaryContainer button whose shape springs from a circle
  // (paused) to a 12dp rounded square (playing), onPrimaryContainer icon. It sits on media, so both roles come from the
  // dark scheme whatever the app theme.
  private @androidx.annotation.Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramShape;
  private final android.graphics.RectF nggramRect = new android.graphics.RectF();

  private float nggramShapeFactor () {
    float target = playPauseAnimator.getValue() ? 1f : 0f;
    if (nggramShape == null) {
      nggramShape = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, target, (s, value) -> invalidate());
    } else if (nggramShape.getTarget() != target) {
      nggramShape.animateTo(target);
    }
    return nggramShape.getValue();
  }

  @Override
  protected void onDraw (Canvas c) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      float cx = getMeasuredWidth() / 2f, cy = getMeasuredHeight() / 2f;
      float half = Math.min(Screen.dp(20f), Math.min(getMeasuredWidth(), getMeasuredHeight()) / 2f);
      float shape = nggramShapeFactor();
      float radius = half + (Screen.dp(12f) - half) * Math.max(0f, Math.min(1.2f, shape));
      nggramRect.set(cx - half, cy - half, cx + half, cy + half);
      c.drawRoundRect(nggramRect, radius, radius, org.thunderdog.challegram.tool.Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY_CONTAINER)));
      DrawAlgorithms.drawPlayPause(c, (int) cx, (int) cy, Screen.dp(9f), playPausePath, playPauseDrawFactor, playPauseDrawFactor = playPauseAnimator.getFloatValue(), 1f, com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY_CONTAINER));
      return;
    }
    DrawAlgorithms.drawPlayPause(c, getMeasuredWidth() / 2, getMeasuredHeight() / 2, Screen.dp(12f), playPausePath, playPauseDrawFactor, playPauseDrawFactor = playPauseAnimator.getFloatValue(), 1f, 0xffffffff);
  }
}
