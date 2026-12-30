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
 * File created on 10/06/2017
 */
package org.thunderdog.challegram.voip.gui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

public class BetterRatingView extends View {
  private Drawable filledStar, hollowStar;
  private Paint paint=new Paint();
  private int numStars=5;
  private int selectedRating=0;
  private OnRatingChangeListener listener;

  public BetterRatingView(Context context){
    super(context);
    filledStar = Drawables.get(R.drawable.baseline_star_24);
    hollowStar = Drawables.get(R.drawable.baseline_star_border_24);
    if (nggram) {
      // NGgram M3E: one drawable per star, so each can be tinted and scaled on its own
      nggramFilled = new Drawable[numStars];
      nggramHollow = new Drawable[numStars];
      for (int i = 0; i < numStars; i++) {
        nggramFilled[i] = Drawables.get(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_star_24));
        nggramHollow[i] = Drawables.get(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_star_border_24));
      }
      nggramPop = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 1f, (s, value) -> invalidate());
      setContentDescription(Lang.getString(R.string.VoipRateCallAlert));
    }
  }

  // NGgram M3E: 48dp star toggles, filled in primary, outlined in onSurfaceVariant; the stars a tap fills pop in on a
  // SPATIAL_FAST spring (snapped with Reduce motion), with a tick

  private final boolean nggram = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private static final float NGGRAM_CELL = 48f, NGGRAM_STAR = 32f;
  private Drawable[] nggramFilled, nggramHollow;
  private int[] nggramTintFilled, nggramTintHollow;
  private com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramPop;
  private int nggramPopFrom, nggramPopTo;

  private void nggramDraw (Canvas c) {
    if (nggramTintFilled == null) {
      nggramTintFilled = new int[numStars];
      nggramTintHollow = new int[numStars];
    }
    final int cell = Screen.dp(NGGRAM_CELL), star = Screen.dp(NGGRAM_STAR);
    final int filledColor = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY);
    final int hollowColor = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
    final float pop = nggramPop.getValue();
    final boolean rtl = Lang.rtl();
    for (int i = 0; i < numStars; i++) {
      final boolean filled = i < selectedRating;
      final Drawable d = filled ? nggramFilled[i] : nggramHollow[i];
      if (d == null) {
        continue;
      }
      final int color = filled ? filledColor : hollowColor;
      final int[] tints = filled ? nggramTintFilled : nggramTintHollow;
      if (tints[i] != color) {
        tints[i] = color;
        d.setColorFilter(Paints.getColorFilter(color));
      }
      final int slot = rtl ? numStars - 1 - i : i;
      final float cx = slot * cell + cell / 2f, cy = getMeasuredHeight() / 2f;
      final boolean popping = i >= nggramPopFrom && i < nggramPopTo;
      final float scale = popping ? .6f + .4f * pop : 1f;
      final int saveCount = c.save();
      if (scale != 1f) {
        c.scale(scale, scale, cx, cy);
      }
      d.setBounds((int) (cx - star / 2f), (int) (cy - star / 2f), (int) (cx + star / 2f), (int) (cy + star / 2f));
      d.draw(c);
      c.restoreToCount(saveCount);
    }
  }

  private void nggramSetRating (int rating) {
    final int previous = selectedRating;
    selectedRating = rating;
    // the stars this tap filled pop; going down, only the tapped star does
    nggramPopFrom = rating > previous ? previous : rating - 1;
    nggramPopTo = rating;
    nggramPop.setValue(0f);
    nggramPop.animateTo(1f);
    com.dpkydv.nggram.NggramHaptics.tick(this); // NGgram: off with Haptic feedback
    setContentDescription(Lang.getString(R.string.NggramR5CallsStar, rating));
    if (listener != null) {
      listener.onRatingChanged(selectedRating);
    }
    invalidate();
  }

  @Override
  protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec){
    if (nggram) {
      setMeasuredDimension(numStars * Screen.dp(NGGRAM_CELL), Screen.dp(NGGRAM_CELL));
      return;
    }
    setMeasuredDimension(numStars * Screen.dp(32f)+(numStars-1) * Screen.dp(16), Screen.dp(32));
  }

  @Override
  protected void onDraw(Canvas c){
    if (nggram) {
      nggramDraw(c);
      return;
    }
    for(int i=0;i<numStars;i++){
      paint.setColor(Theme.iconColor());
      Drawables.draw(c, i<selectedRating ? filledStar : hollowStar, i*Screen.dp(32+16), 0, Paints.getIconGrayPorterDuffPaint());
    }
  }

  @Override
  public boolean onTouchEvent(MotionEvent event){
    if (nggram) {
      final int cell = Screen.dp(NGGRAM_CELL);
      int slot = (int) (event.getX() / cell);
      if (slot >= 0 && slot < numStars) {
        final int index = Lang.rtl() ? numStars - 1 - slot : slot;
        if (selectedRating != index + 1) {
          nggramSetRating(index + 1);
        }
      }
      return true;
    }
    float offset=Screen.dp(-8);
    for(int i=0;i<numStars;i++){
      if(event.getX()>offset && event.getX()<offset+Screen.dp(32+16)){
        if(selectedRating!=i+1){
          selectedRating=i+1;
          if(listener!=null)
            listener.onRatingChanged(selectedRating);
          invalidate();
          break;
        }
      }
      offset+=Screen.dp(32+16);
    }
    return true;
  }

  public int getRating(){
    return selectedRating;
  }

  public void setOnRatingChangeListener(OnRatingChangeListener l){
    listener=l;
  }

  public interface OnRatingChangeListener{
    void onRatingChanged(int newRating);
  }
}
