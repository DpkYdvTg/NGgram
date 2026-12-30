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
 * File created on 11/06/2017
 */
package org.thunderdog.challegram.mediaview.paint.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.mediaview.paint.PaintState;
import org.thunderdog.challegram.tool.Screen;

public class SimpleDrawingView extends View implements PaintState.SimpleDrawingChangeListener {
  private PaintState state;

  public SimpleDrawingView (Context context) {
    super(context);
  }

  public void setPaintState (PaintState state) {
    if (this.state != null) {
      this.state.removeSimpleDrawingChangeListener(this);
    }
    this.state = state;
    if (state != null) {
      state.addSimpleDrawingChangeListener(this);
    }
    invalidate();
    nggramUpdatePlayback(getWindowVisibility()); // NGgram
  }

  @Override
  public void onSimpleDrawingsChanged (PaintState state) {
    if (this.state == state) {
      invalidate();
      nggramUpdatePlayback(getWindowVisibility()); // NGgram: a GIF or an animated sticker added, or the last one gone
    }
  }

  // NGgram: the drawing's GIFs and animated stickers play while this view is on screen (attached, shown, its window
  // visible): a timer moves them on to each next frame (PaintState.tickAnimations). They stop, their decoders freed,
  // when the editor hides it, it leaves the screen or the app goes to the background.

  private boolean nggramAttached;
  private @Nullable PaintState nggramPlayingState;
  private final Runnable nggramFrameTick = this::nggramTickAnimations;

  private void nggramUpdatePlayback (int windowVisibility) {
    if (nggramFrameTick == null) {
      return; // called from View's constructor
    }
    final PaintState state = this.state;
    final boolean play = state != null && nggramAttached && windowVisibility == View.VISIBLE && isShown() && state.hasAnimatedLayers();
    final PaintState playingState = this.nggramPlayingState;
    if (play && playingState == state) {
      return;
    }
    if (playingState != null) {
      this.nggramPlayingState = null; // first: stopping may tell this view the drawing changed
      removeCallbacks(nggramFrameTick);
      playingState.setAnimationPlayer(this, false);
    }
    if (play) {
      this.nggramPlayingState = state;
      state.setAnimationPlayer(this, true);
      post(nggramFrameTick);
    }
  }

  private void nggramTickAnimations () {
    final PaintState state = this.nggramPlayingState;
    if (state == null) {
      return;
    }
    if (!isShown() || getWindowVisibility() != View.VISIBLE) { // in case a change wasn't told
      nggramUpdatePlayback(getWindowVisibility());
      return;
    }
    final long delay = state.tickAnimations();
    if (this.nggramPlayingState != state) {
      return; // it stopped meanwhile
    }
    if (delay < 0) {
      nggramUpdatePlayback(getWindowVisibility()); // nothing plays any more
      if (this.nggramPlayingState == state) {
        postDelayed(nggramFrameTick, 100); // an animated layer couldn't start yet: look again
      }
      return;
    }
    removeCallbacks(nggramFrameTick);
    postDelayed(nggramFrameTick, Math.max(1, delay));
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    nggramAttached = true;
    nggramUpdatePlayback(getWindowVisibility());
  }

  @Override
  protected void onDetachedFromWindow () {
    nggramAttached = false;
    nggramUpdatePlayback(getWindowVisibility());
    super.onDetachedFromWindow();
  }

  @Override
  protected void onVisibilityChanged (@NonNull View changedView, int visibility) {
    super.onVisibilityChanged(changedView, visibility);
    nggramUpdatePlayback(getWindowVisibility());
  }

  @Override
  protected void onWindowVisibilityChanged (int visibility) {
    super.onWindowVisibilityChanged(visibility);
    nggramUpdatePlayback(visibility);
  }

  // NGgram: the photo under the drawing, for the blur and pixelate brushes (mirrored as it is shown under this view)

  private @Nullable Bitmap baseBitmap;
  private boolean baseMirrorHorizontally, baseMirrorVertically;

  public void setBaseBitmap (@Nullable Bitmap bitmap, boolean mirrorHorizontally, boolean mirrorVertically) {
    if (this.baseBitmap != bitmap || this.baseMirrorHorizontally != mirrorHorizontally || this.baseMirrorVertically != mirrorVertically) {
      this.baseBitmap = bitmap;
      this.baseMirrorHorizontally = mirrorHorizontally;
      this.baseMirrorVertically = mirrorVertically;
      invalidate();
    }
  }

  // NGgram: the eraser's ring under the finger while it erases

  private float eraserX, eraserY, eraserRadius;
  private Paint eraserPaint;

  public void setEraser (float x, float y, float radius) {
    if (this.eraserX != x || this.eraserY != y || this.eraserRadius != radius) {
      this.eraserX = x;
      this.eraserY = y;
      this.eraserRadius = radius;
      invalidate();
    }
  }

  // NGgram: a + in the ring's middle (the cut-out's background eraser: the colour it removes is the one there)
  private boolean eraserCrosshair;

  public void setEraserCrosshair (boolean crosshair) {
    if (this.eraserCrosshair != crosshair) {
      this.eraserCrosshair = crosshair;
      invalidate();
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    if (state != null) {
      // a recycled base still finds its copies, made while it was there (NggramPaintBase)
      state.draw(c, 0, 0, getMeasuredWidth(), getMeasuredHeight(), baseBitmap, baseMirrorHorizontally, baseMirrorVertically);
    }
    if (eraserRadius > 0f) {
      if (eraserPaint == null) {
        eraserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        eraserPaint.setStyle(Paint.Style.STROKE);
      }
      // a white ring with a dark edge, its lines at their width on screen whatever the zoom
      final float scale = Math.max(.01f, screenScale);
      eraserPaint.setStrokeWidth(Screen.dp(3f) / scale);
      eraserPaint.setColor(0x40000000);
      c.drawCircle(eraserX, eraserY, eraserRadius, eraserPaint);
      eraserPaint.setStrokeWidth(Screen.dp(1.5f) / scale);
      eraserPaint.setColor(0xffffffff);
      c.drawCircle(eraserX, eraserY, eraserRadius, eraserPaint);
      if (eraserCrosshair) { // NGgram: the middle the background eraser reads its colour at
        final float arm = Screen.dp(5f) / scale;
        eraserPaint.setStrokeWidth(Screen.dp(3f) / scale);
        eraserPaint.setColor(0x40000000);
        c.drawLine(eraserX - arm, eraserY, eraserX + arm, eraserY, eraserPaint);
        c.drawLine(eraserX, eraserY - arm, eraserX, eraserY + arm, eraserPaint);
        eraserPaint.setStrokeWidth(Screen.dp(1.5f) / scale);
        eraserPaint.setColor(0xffffffff);
        c.drawLine(eraserX - arm, eraserY, eraserX + arm, eraserY, eraserPaint);
        c.drawLine(eraserX, eraserY - arm, eraserX, eraserY + arm, eraserPaint);
      }
    }
    if (heldLayer != null) {
      heldLayer.drawFrame(c, getMeasuredWidth(), getMeasuredHeight(), screenScale, com.dpkydv.nggram.appearance.NggramExpressive.isEnabled());
    }
  }

  // NGgram: the frame around the layer (text, emoji, sticker) a finger holds

  private @Nullable com.dpkydv.nggram.editor.NggramLayer heldLayer;

  public void setHeldLayer (@Nullable com.dpkydv.nggram.editor.NggramLayer layer) {
    if (this.heldLayer != layer) {
      this.heldLayer = layer;
      invalidate();
    }
  }

  private float screenScale = 1f;

  /** How much the view is scaled on screen (the crop and the zoom), for the eraser ring's line width. */
  public void setScreenScale (float scale) {
    this.screenScale = scale;
  }
}
