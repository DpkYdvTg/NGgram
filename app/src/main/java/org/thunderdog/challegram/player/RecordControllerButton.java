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
 * File created on 30/06/2024
 */
package org.thunderdog.challegram.player;

import android.content.Context;
import android.graphics.Canvas;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ColorUtils;

public class RecordControllerButton extends FrameLayoutFix {
  public static final int BUTTON_SIZE = 40;
  public static final int PADDING = 5;

  private ViewController<?> themeProvider;

  public RecordControllerButton (Context context) {
    super(context);

    Views.setClickable(this);
  }

  /** NGgram M3E: the 48dp filled tonal container (secondaryContainer, primary while active); null with Expressive design off. */
  private @Nullable com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable nggramTonal;

  public void init (ViewController<?> themeProvider) {
    this.themeProvider = themeProvider;
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: a 48dp filled tonal button of the round video's vertical floating toolbar
      nggramTonal = com.dpkydv.nggram.appearance.NggramR5Composer.applyTonal(this);
      return;
    }
    RippleSupport.setCircleBackground(RecordControllerButton.this, BUTTON_SIZE, PADDING, ColorId.filling, true, themeProvider);
  }

  /** NGgram: true when the button is the Expressive tonal button. */
  protected final boolean isNggramTonal () {
    return nggramTonal != null;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    final int sizeMeasureSpec = MeasureSpec.makeMeasureSpec(nggramTonal != null ? Screen.dp(com.dpkydv.nggram.appearance.NggramR5Composer.TOOLBAR_BUTTON) : Screen.dp(BUTTON_SIZE + PADDING * 2), MeasureSpec.EXACTLY);
    super.onMeasure(sizeMeasureSpec, sizeMeasureSpec);
  }

  @Override
  public void draw (@NonNull Canvas canvas) {
    if (nggramTonal != null) {
      // NGgram M3E: the container follows the active state and the theme (set only when its colour changed)
      com.dpkydv.nggram.appearance.NggramR5Composer.syncTonal(nggramTonal, isActiveAnimator.getFloatValue());
    }
    super.draw(canvas);
  }

  @Override
  protected void dispatchDraw (@NonNull Canvas canvas) {
    if (nggramTonal != null) {
      super.dispatchDraw(canvas);
      return;
    }
    final float active = isActiveAnimator.getFloatValue();
    if (active > 0f) {
      final int color = ColorUtils.fromToArgb(Theme.getColor(ColorId.filling), Theme.getColor(ColorId.fillingPositive), active);
      canvas.drawCircle(getMeasuredWidth() / 2f, getMeasuredHeight() / 2f, Screen.dp(BUTTON_SIZE / 2f), Paints.fillingPaint(color));
    }

    super.dispatchDraw(canvas);
  }





  private final FactorAnimator.Target isActiveTarget = new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      invalidate();
      onActiveFactorChanged(factor);
    }

    @Override
    public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
      onActiveFactorChangeFinished(finalFactor);
    }
  };
  private final BoolAnimator isActiveAnimator = new BoolAnimator(0, isActiveTarget, AnimatorUtils.DECELERATE_INTERPOLATOR, 220L);

  public void setActive (boolean active, boolean animated) {
    com.dpkydv.nggram.appearance.NggramAppMotion.use(isActiveAnimator, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST, true); // NGgram
    isActiveAnimator.setValue(active, animated);
  }

  public void toggleActive (boolean animated) {
    com.dpkydv.nggram.appearance.NggramAppMotion.use(isActiveAnimator, com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST, true); // NGgram
    if (animated) {
      com.dpkydv.nggram.NggramHaptics.tick(this); // NGgram: a tick on toggles (both looks)
    }
    isActiveAnimator.setValue(!isActiveAnimator.getValue(), animated);
  }

  public boolean isActive () {
    return isActiveAnimator.getValue();
  }

  public float getActiveFactor () {
    return isActiveAnimator.getFloatValue();
  }

  protected void onActiveFactorChanged (float factor) {

  }

  protected void onActiveFactorChangeFinished (float factor) {

  }
}
