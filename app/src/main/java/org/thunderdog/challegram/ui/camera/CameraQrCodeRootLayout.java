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
 */
package org.thunderdog.challegram.ui.camera;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSet;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.core.MathUtils;

class CameraQrCodeRootLayout extends CameraRootLayout implements FactorAnimator.Target {
  private final static long ANIMATION_DURATION = 350L;
  private final static long RESET_DURATION = 150L;
  private final static long RESET_DURATION_LEGACY = 250L;
  private final static long CONFIRMATION_DURATION = 750L;

  private final static int ANIMATOR_GENERAL = 0;
  private final static int ANIMATOR_STATUS = 1;
  private final static int ANIMATOR_RESET = 2;
  private final static int ANIMATOR_QR_TEXT = 3;

  private final Paint dimmerPaint = new Paint();
  private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint dbgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final QrBoxLocation initialLocation = new QrBoxLocation();
  private final QrBoxLocation initialCurrentLocation = new QrBoxLocation();
  private final QrBoxLocation currentLocation = new QrBoxLocation();
  private QrBoxLocation futureLocation;

  private final Path cornerTLPath = new Path();
  private final Path cornerTRPath = new Path();
  private final Path cornerBLPath = new Path();
  private final Path cornerBRPath = new Path();

  private Rect guideLinePart1, guideLinePart2, guideLinePart3;
  private RectF dbgBox, dbgBox2;

  private final int cornerSize = Screen.dp(20);
  private int cameraViewWidth;
  private int cameraViewHeight;
  private int cameraScaledWidth;

  private final BoolAnimator qrFoundAnimator = new BoolAnimator(ANIMATOR_STATUS, this, AnimatorUtils.LINEAR_INTERPOLATOR, CONFIRMATION_DURATION, false);
  private final BoolAnimator qrParamsAnimator = new BoolAnimator(ANIMATOR_GENERAL, this, AnimatorUtils.OVERSHOOT_INTERPOLATOR, ANIMATION_DURATION, false);
  private final BoolAnimator resetAnimator = new BoolAnimator(ANIMATOR_RESET, this, AnimatorUtils.LINEAR_INTERPOLATOR, RESET_DURATION, false);
  private final BoolAnimator qrTextAnimator = new BoolAnimator(ANIMATOR_QR_TEXT, this, AnimatorUtils.OVERSHOOT_INTERPOLATOR, CONFIRMATION_DURATION, true);

  private Text qrTextTitle;
  private Text qrTextSubtitle;
  private Text qrTextDebug;
  private float qrTextAlpha = 1f;
  private float qrRotation = 0;

  private boolean qrMode, qrModeClosing, qrModeInvertedOrientation, qrModePortrait;
  private boolean qrDebugRegions;
  private int qrSubtitle;

  // NGgram M3E (com.dpkydv.nggram.appearance): a 50% scrim with a 28dp rounded cut-out, 4dp rounded corner arcs in
  // the dark scheme's primary that spring to the detected code (SPATIAL_DEFAULT, a snap with Reduce motion), the title
  // in headlineSmall and the hint in bodyMedium (Google Sans Flex), and the loading indicator in the cut-out while the
  // code that was found is being confirmed. Telegram X's drawing with Expressive design off.
  private final boolean nggram = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private final Paint nggramScrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint nggramCornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint nggramFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path nggramScrimPath = new Path();
  private final Path nggramCornerPath = new Path();
  private final RectF nggramRect = new RectF(), nggramArc = new RectF();
  private @Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramMove, nggramTextShown;
  private @Nullable android.text.StaticLayout nggramTitle, nggramSubtitle;
  private int nggramTextWidth;
  private long nggramFoundSince;

  public CameraQrCodeRootLayout (@NonNull Context context) {
    super(context);
    if (nggram) {
      nggramScrimPaint.setColor(0x80000000);
      nggramScrimPath.setFillType(Path.FillType.EVEN_ODD);
      nggramCornerPaint.setStyle(Paint.Style.STROKE);
      nggramCornerPaint.setStrokeWidth(Screen.dp(4f));
      nggramCornerPaint.setStrokeCap(Paint.Cap.ROUND);
      nggramCornerPaint.setStrokeJoin(Paint.Join.ROUND);
      nggramMove = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, 1f, (s, value) -> {
        if (futureLocation != null) {
          currentLocation.x = MathUtils.fromTo(initialCurrentLocation.x, futureLocation.x, value);
          currentLocation.y = MathUtils.fromTo(initialCurrentLocation.y, futureLocation.y, value);
          currentLocation.size = MathUtils.fromTo(initialCurrentLocation.size, futureLocation.size, value);
          updateBoundingBoxPaths();
          invalidate();
        }
      });
      nggramTextShown = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_DEFAULT, 1f, (s, value) -> invalidate());
    }
    dimmerPaint.setColor(0x7f000000);
    cornerPaint.setColor(Theme.getColor(ColorId.white));
    cornerPaint.setStyle(Paint.Style.STROKE);
    cornerPaint.setStrokeWidth(Screen.dp(2));
    cornerPaint.setStrokeJoin(Paint.Join.ROUND);
    dbgPaint.setColor(Color.RED);
    dbgPaint.setStyle(Paint.Style.STROKE);
    dbgPaint.setStrokeWidth(Screen.dp(2));
    dbgPaint.setStrokeJoin(Paint.Join.ROUND);
  }

  private void updateTexts (int width) {
    if (nggram) {
      nggramUpdateTexts(width);
    }
    TextColorSet forceWhite = () -> Color.WHITE;
    qrTextTitle = new Text.Builder(Lang.getString(R.string.ScanQRFullTitle), width, Paints.robotoStyleProvider(31), forceWhite).allBold().addFlags(Text.FLAG_ALIGN_CENTER).singleLine().build();
    qrTextSubtitle = new Text.Builder(Lang.getString(qrSubtitle == 0 ? R.string.ScanQRFullSubtitle : qrSubtitle), width, Paints.robotoStyleProvider(16), forceWhite).addFlags(Text.FLAG_ALIGN_CENTER).maxLineCount(2).build();
  }

  @Override
  public void setQrCorner (RectF boundingBox, int height, int width, int rotation, boolean isLegacyZxing) {
    if (qrModeClosing) {
      return;
    }

    resetAnimator.setValue(false, false);
    resetAnimator.setDuration(isLegacyZxing ? RESET_DURATION_LEGACY : RESET_DURATION);

    if (boundingBox == null) {
      qrFoundAnimator.setValue(true, false);
      return;
    }

    float scaleX = (float) getWidth() / width;
    float scaleY = (float) getHeight() / height;
    //Log.e("sX %s sY %s max %s [view %s x %s, preview %s x %s] == src %s -> dst %s", scaleX, scaleY, scale, getHeight(), getWidth(), height, width, boundingBox, qrBounds);

    float nx = getWidth() / 2f + (boundingBox.left - width / 2f);
    float nx2 = getWidth() / 2f + (boundingBox.right - width / 2f);
    float ny = getHeight() / 2f + (boundingBox.top - height / 2f);
    float qrSize;
    if (Settings.instance().getCameraAspectRatioMode() == Settings.CAMERA_RATIO_FULL_SCREEN) {
      scaleX = (float) cameraScaledWidth / width;
      RectF bbx = new RectF(
              (boundingBox.left * scaleX),
              (boundingBox.top * scaleY),
              (boundingBox.right * scaleX),
              (boundingBox.bottom * scaleY)
      );
      ny = bbx.top;
      qrSize = Math.max(bbx.width(), bbx.height());
    } else {
      qrSize = (nx2 - nx);
    }

    if (qrDebugRegions) {
      qrTextDebug = new Text.Builder(Lang.formatString("camera = %s x %s, view = %s x %s, cameraView = %s x %s\naspect = %s, zxing = %s\nsx: %s, sy: %s\nX: %s, Y: %s, size: %s\nSource bounds: %s (width: %s)", null, height, width, getHeight(), getWidth(), cameraViewHeight, cameraViewWidth, Settings.instance().getCameraAspectRatioMode(), isLegacyZxing, scaleX, scaleY, nx, ny, qrSize, boundingBox, boundingBox.width()).toString(), getWidth(), Paints.robotoStyleProvider(14), () -> Color.RED).build();
      dbgBox = boundingBox;
      dbgBox2 = new RectF(
              (boundingBox.left * scaleX),
              (boundingBox.top * scaleY),
              (boundingBox.right * scaleX),
              (boundingBox.bottom * scaleY)
      );
    }

    animateQrLocation(nx, ny, qrSize);
    qrFoundAnimator.setValue(true, true);
    qrTextAnimator.setValue(false, true);
    nggramSetTextShown(false); // NGgram M3E
  }

  @Override
  public void setQrMode (boolean qrMode, boolean qrModeDebug) {
    this.qrMode = qrMode;
    qrDebugRegions = qrModeDebug || Settings.instance().needShowQrRegions();
    qrModeClosing = false;
    currentLocation.set(0, 0, 0);
    invalidate();
  }

  @Override
  public void setQrModeSubtitle (int subtitleRes) {
    this.qrSubtitle = subtitleRes;
    if (qrTextTitle != null) {
      updateTexts(qrTextTitle.getMaxWidth());
    }
  }

  @Override
  public void resetQrCorner () {
    resetAnimator.setValue(true, true);
  }

  private void animateQrLocation (float x, float y, float size) {
    initialCurrentLocation.copyFrom(currentLocation);
    futureLocation = new QrBoxLocation(x, y, size);
    if (nggramMove != null) {
      // NGgram M3E: the cut-out and its corners spring to the code (a snap with Reduce motion)
      nggramMove.setValue(0f);
      nggramMove.animateTo(1f);
      return;
    }
    qrParamsAnimator.setValue(false, false);
    qrParamsAnimator.setValue(true, true);
  }

  // NGgram M3E

  private void nggramSetTextShown (boolean shown) {
    if (nggramTextShown != null) {
      nggramTextShown.animateTo(shown ? 1f : 0f);
    }
  }

  @SuppressWarnings("deprecation")
  private void nggramUpdateTexts (int width) {
    if (width <= 0) {
      return;
    }
    nggramTextWidth = width;
    final int white = com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE);
    final int variant = com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
    android.text.TextPaint title = nggramPaint(com.dpkydv.nggram.appearance.NggramExpressive.TS_HEADLINE_S, white);
    android.text.TextPaint subtitle = nggramPaint(com.dpkydv.nggram.appearance.NggramExpressive.TS_BODY_M, variant);
    String titleText = com.dpkydv.nggram.appearance.NggramR5Lists.sentence(R.string.ScanQRFullTitle, R.string.NggramR6B2QrTitle);
    String subtitleText = Lang.getString(qrSubtitle == 0 ? R.string.ScanQRFullSubtitle : qrSubtitle);
    nggramTitle = new android.text.StaticLayout(titleText, title, width, android.text.Layout.Alignment.ALIGN_CENTER, 1f, 0f, false);
    nggramSubtitle = new android.text.StaticLayout(subtitleText, subtitle, width, android.text.Layout.Alignment.ALIGN_CENTER, 1f, Screen.dp(4f), false);
  }

  private static android.text.TextPaint nggramPaint (int ts, int color) {
    android.text.TextPaint paint = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    paint.setTypeface(com.dpkydv.nggram.appearance.NggramExpressive.typeface(ts, false));
    paint.setTextSize(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(ts)));
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
      paint.setLetterSpacing(com.dpkydv.nggram.appearance.NggramExpressive.trackingSp(ts) / com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(ts));
    }
    paint.setColor(color);
    return paint;
  }

  /**
   * The scrim with the rounded cut-out at {@code x, y} ({@code size} square), the four corner arcs along its rounded
   * corners, the texts (above the cut-out in portrait, in the free side in landscape, turned with the device) and,
   * while a found code is being confirmed, the contained loading indicator in the middle of the cut-out.
   */
  private void nggramDrawOverlay (Canvas canvas, float x, float y, float size, Rect textRegion) {
    final int width = getWidth(), height = getHeight();
    final float radius = Math.max(0f, Math.min(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_XL), size / 4f));
    nggramRect.set(x, y, x + size, y + size);

    // Scrim with the cut-out (only rebuilt here, while the cut-out moves; no allocation)
    nggramScrimPath.rewind();
    nggramScrimPath.addRect(0, 0, width, height, Path.Direction.CW);
    if (size > 0f) {
      nggramScrimPath.addRoundRect(nggramRect, radius, radius, Path.Direction.CW);
    }
    canvas.drawPath(nggramScrimPath, nggramScrimPaint);

    // Corner arcs: each runs along the edge, round the corner and along the other edge
    if (size > 0f) {
      final float arm = Math.min(Screen.dp(20f), Math.max(0f, size / 2f - radius - Screen.dp(4f)));
      final float d = radius * 2f;
      nggramCornerPath.rewind();
      // top start
      nggramCornerPath.moveTo(x, y + radius + arm);
      nggramCornerPath.lineTo(x, y + radius);
      nggramArc.set(x, y, x + d, y + d);
      nggramCornerPath.arcTo(nggramArc, 180f, 90f, false);
      nggramCornerPath.lineTo(x + radius + arm, y);
      // top end
      nggramCornerPath.moveTo(x + size - radius - arm, y);
      nggramCornerPath.lineTo(x + size - radius, y);
      nggramArc.set(x + size - d, y, x + size, y + d);
      nggramCornerPath.arcTo(nggramArc, 270f, 90f, false);
      nggramCornerPath.lineTo(x + size, y + radius + arm);
      // bottom end
      nggramCornerPath.moveTo(x + size, y + size - radius - arm);
      nggramCornerPath.lineTo(x + size, y + size - radius);
      nggramArc.set(x + size - d, y + size - d, x + size, y + size);
      nggramCornerPath.arcTo(nggramArc, 0f, 90f, false);
      nggramCornerPath.lineTo(x + size - radius - arm, y + size);
      // bottom start
      nggramCornerPath.moveTo(x + radius + arm, y + size);
      nggramCornerPath.lineTo(x + radius, y + size);
      nggramArc.set(x, y + size - d, x + d, y + size);
      nggramCornerPath.arcTo(nggramArc, 90f, 90f, false);
      nggramCornerPath.lineTo(x, y + size - radius - arm);
      nggramCornerPaint.setColor(com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY));
      canvas.drawPath(nggramCornerPath, nggramCornerPaint);
    }

    // Title and hint
    final float textAlpha = nggramTextShown != null ? MathUtils.clamp(nggramTextShown.getValue()) : 1f;
    if (nggramTitle != null && nggramSubtitle != null && textAlpha > 0f && textRegion != null) {
      final int gap = Screen.dp(8f);
      final int blockHeight = nggramTitle.getHeight() + gap + nggramSubtitle.getHeight();
      final float centerX, top;
      if (qrModePortrait) {
        centerX = width / 2f;
        final float minTop = Screen.getStatusBarHeight() + Screen.dp(8f + 48f + 8f); // under the close button
        top = Math.max(minTop, initialLocation.y - Screen.dp(32f) - blockHeight);
      } else {
        centerX = textRegion.centerX();
        top = textRegion.centerY() - blockHeight / 2f;
      }
      final int saveCount = canvas.save();
      canvas.rotate(qrRotation, centerX, top + blockHeight / 2f);
      canvas.translate(centerX - nggramTextWidth / 2f, top);
      final int titleColor = nggramTitle.getPaint().getColor(), subtitleColor = nggramSubtitle.getPaint().getColor();
      nggramTitle.getPaint().setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(titleColor, textAlpha));
      nggramTitle.draw(canvas);
      nggramTitle.getPaint().setColor(titleColor);
      canvas.translate(0, nggramTitle.getHeight() + gap);
      nggramSubtitle.getPaint().setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(subtitleColor, textAlpha));
      nggramSubtitle.draw(canvas);
      nggramSubtitle.getPaint().setColor(subtitleColor);
      canvas.restoreToCount(saveCount);
    }

    // The code was found: the contained loading indicator while it is confirmed
    if (qrFoundAnimator.getValue() && size > 0f) {
      final long now = android.os.SystemClock.uptimeMillis();
      if (nggramFoundSince == 0L) {
        nggramFoundSince = now;
      }
      final boolean reduce = com.dpkydv.nggram.appearance.NggramMotion.reduce();
      final float cx = nggramRect.centerX(), cy = nggramRect.centerY();
      nggramFillPaint.setColor(com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY_CONTAINER));
      canvas.drawCircle(cx, cy, Screen.dp(com.dpkydv.nggram.appearance.NggramM3MediaChrome.LOADING_CONTAINER_DP) / 2f, nggramFillPaint);
      com.dpkydv.nggram.appearance.NggramLoadingIndicator.draw(canvas, cx, cy, Screen.dp(com.dpkydv.nggram.appearance.NggramM3MediaChrome.LOADING_ACTIVE_DP),
        com.dpkydv.nggram.appearance.NggramM3MediaChrome.onMedia(com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY_CONTAINER), reduce ? 0L : now - nggramFoundSince);
      if (!reduce) {
        postInvalidateOnAnimation();
      }
    } else {
      nggramFoundSince = 0L;
    }
  }

  private void updateBoundingBoxPaths () {
    float x = currentLocation.x;
    float y = currentLocation.y;
    float size = currentLocation.size;

    cornerTLPath.reset();
    cornerTLPath.moveTo(x, y + cornerSize);
    cornerTLPath.lineTo(x, y);
    cornerTLPath.lineTo(x + cornerSize, y);

    cornerTRPath.reset();
    cornerTRPath.moveTo(x + size, y + cornerSize);
    cornerTRPath.lineTo(x + size, y);
    cornerTRPath.lineTo(x + size - cornerSize, y);

    cornerBLPath.reset();
    cornerBLPath.moveTo(x, y + size - cornerSize);
    cornerBLPath.lineTo(x, y + size);
    cornerBLPath.lineTo(x + cornerSize, y + size);

    cornerBRPath.reset();
    cornerBRPath.moveTo(x + size, y + size - cornerSize);
    cornerBRPath.lineTo(x + size, y + size);
    cornerBRPath.lineTo(x + size - cornerSize, y + size);
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    if (id == ANIMATOR_GENERAL) {
      currentLocation.x = MathUtils.fromTo(initialCurrentLocation.x, futureLocation.x, factor);
      currentLocation.y = MathUtils.fromTo(initialCurrentLocation.y, futureLocation.y, factor);
      currentLocation.size = MathUtils.fromTo(initialCurrentLocation.size, futureLocation.size, factor);
      updateBoundingBoxPaths();
      invalidate();
    } else if (id == ANIMATOR_QR_TEXT) {
      qrTextAlpha = MathUtils.clamp(factor);
      invalidate();
    } else if (id == ANIMATOR_STATUS && factor > 0.25f && !qrTextAnimator.isAnimating()) {
      //qrTextAnimator.setValue(false, true);
    }
  }

  @Override
  public void onCameraClosed () {
    qrModeClosing = true;
    qrFoundAnimator.setValue(false, false);
    qrParamsAnimator.setValue(false, false);
    qrTextAnimator.setValue(true, true);
    if (nggramMove != null) {
      nggramMove.setValue(1f); // NGgram M3E: stops the spring, the cut-out goes back to its place
      futureLocation = null;
    }
    nggramSetTextShown(true); // NGgram M3E
    currentLocation.set(initialLocation.x, initialLocation.y, initialLocation.size);
    updateBoundingBoxPaths();
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    if (id == ANIMATOR_STATUS && finalFactor == 1f) {
      if (!Settings.instance().needDisableQrProcessing()) {
        ((CameraController) controller).onQrCodeFoundAndWaited();
        qrFoundAnimator.setValue(false, false);
      }
    } else if (id == ANIMATOR_RESET && finalFactor == 1f) {
      qrFoundAnimator.setValue(false, false);
      qrTextAnimator.setValue(true, true);
      nggramSetTextShown(true); // NGgram M3E
      animateQrLocation(initialLocation.x, initialLocation.y, initialLocation.size);
    }
  }

  private int getDisplayRotation () {
    return controller.context().getWindowRotationDegrees();
  }

  @Override
  protected boolean drawChild (Canvas canvas, View child, long drawingTime) {
    boolean result = super.drawChild(canvas, child, drawingTime);

    if (child instanceof CameraLayout && qrMode) {
      // X, Y defines center point - where size defines distance between center point and corner
      Rect activeGuideLinePart1, activeGuideLinePart3;

      float size, x, y;
      if (guideLinePart1 == null || guideLinePart2 == null || guideLinePart3 == null || currentLocation.size == 0) {
        qrModeInvertedOrientation = getDisplayRotation() == 90;
        qrModePortrait = getDisplayRotation() == 0;

        int buttonRegion = Screen.dp(80f + 56f);

        switch (getDisplayRotation()) {
          case 90: {
            guideLinePart3 = new Rect(canvas.getWidth() - buttonRegion, 0, canvas.getWidth(), canvas.getHeight());
            guideLinePart1 = new Rect(0, 0, ((canvas.getWidth() - guideLinePart3.width()) / 2) - Screen.getStatusBarHeight(), canvas.getHeight());
            guideLinePart2 = new Rect(guideLinePart1.right, 0, guideLinePart3.left, canvas.getHeight());
            break;
          }

          case 270: {
            guideLinePart1 = new Rect(0, 0, buttonRegion, canvas.getHeight());
            guideLinePart2 = new Rect(guideLinePart1.right, 0, (int) (guideLinePart1.right + ((canvas.getWidth() - guideLinePart1.right) / 2f)) + Screen.getStatusBarHeight(), canvas.getHeight());
            guideLinePart3 = new Rect(guideLinePart2.right, 0, canvas.getWidth(), canvas.getHeight());
            break;
          }

          default: {
            guideLinePart1 = new Rect(0, canvas.getHeight() - buttonRegion, canvas.getWidth(), canvas.getHeight());
            guideLinePart3 = new Rect(0, 0, canvas.getWidth(), (canvas.getHeight() - guideLinePart1.height()) / 2);
            guideLinePart2 = new Rect(0, guideLinePart3.bottom, canvas.getWidth(), guideLinePart1.top);
            break;
          }
        }

        if (qrModePortrait) {
          initialLocation.size = size = (int) (Math.min(child.getWidth(), child.getHeight()) / 1.5f);
          initialLocation.x = x = (getWidth() - size) / 2;
          initialLocation.y = y = (getHeight() - size) / 2;
          updateTexts((int) (guideLinePart3.width() / 1.5f));
        } else {
          initialLocation.size = size = guideLinePart2.width() / 1.5f;
          initialLocation.x = x = guideLinePart2.left + (size / 4);
          initialLocation.y = y = guideLinePart2.top + (size / 4);
          updateTexts((qrModeInvertedOrientation ? guideLinePart1 : guideLinePart3).width());
        }

        currentLocation.copyFrom(initialLocation);
        View possibleCameraView = ((CameraLayout) child).getChildAt(0);
        if (possibleCameraView instanceof CameraTextureView) {
          cameraScaledWidth = ((CameraTextureView) possibleCameraView).scaledImageWidth;
        }
        updateBoundingBoxPaths();
      } else {
        size = currentLocation.size;
        x = currentLocation.x;
        y = currentLocation.y;
      }

      if (qrModeInvertedOrientation) {
        activeGuideLinePart1 = guideLinePart3;
        activeGuideLinePart3 = guideLinePart1;
      } else {
        activeGuideLinePart1 = guideLinePart1;
        activeGuideLinePart3 = guideLinePart3;
      }

      if (nggram) {
        // NGgram M3E: the scrim with a rounded cut-out, the corner arcs, the texts and the loading indicator
        nggramDrawOverlay(canvas, x, y, size, activeGuideLinePart3);
      } else {
      // draw surrounding boxes to create dimming around the box
      canvas.drawRect(0, 0, canvas.getWidth(), y, dimmerPaint);
      canvas.drawRect(0, y, x, getHeight(), dimmerPaint);
      canvas.drawRect(x, y + size, x + size, getHeight(), dimmerPaint);
      canvas.drawRect(x + size, y, canvas.getWidth(), getHeight(), dimmerPaint);

      // draw corners
      canvas.drawPath(cornerTLPath, cornerPaint);
      canvas.drawPath(cornerTRPath, cornerPaint);
      canvas.drawPath(cornerBLPath, cornerPaint);
      canvas.drawPath(cornerBRPath, cornerPaint);

      if (qrTextTitle != null && qrTextSubtitle != null) {
        int titleTextSize = Screen.dp(31);
        int vertPadding = Screen.dp(6);
        int yBaseline = (qrModePortrait) ? (int) (initialLocation.y - titleTextSize * 4) : activeGuideLinePart3.centerY();
        canvas.save();
        canvas.rotate(qrRotation, activeGuideLinePart3.centerX(), yBaseline);
        qrTextTitle.draw(canvas, activeGuideLinePart3.left, activeGuideLinePart3.right, 0, yBaseline - titleTextSize - vertPadding, null, qrTextAlpha);
        qrTextSubtitle.draw(canvas, activeGuideLinePart3.left, activeGuideLinePart3.right, 0, yBaseline + vertPadding, null, qrTextAlpha);
        //if (qrDebugRegions) {
        //  dbgPaint.setColor(Color.MAGENTA);
        //  canvas.drawRect(activeGuideLinePart3.left, yBaseline - titleTextSize - vertPadding, activeGuideLinePart3.right, yBaseline + qrTextSubtitle.getHeight() + vertPadding, dbgPaint);
        //  dbgPaint.setColor(Theme.getColor(ColorId.textNegative));
        //}
        canvas.restore();
      }
      } // NGgram M3E: end of Telegram X's overlay

      if (qrDebugRegions) {
        //canvas.drawRect(activeGuideLinePart1, dbgPaint);
        //canvas.drawRect(guideLinePart2, dbgPaint);
        //canvas.drawRect(activeGuideLinePart3, dbgPaint);
        if (qrTextDebug != null) {
          qrTextDebug.draw(canvas, 0, Screen.getStatusBarHeight());
        }

        if (dbgBox != null) {
          dbgPaint.setColor(Color.GREEN);
          canvas.drawRect(dbgBox, dbgPaint);
          dbgPaint.setColor(Color.BLUE);
          canvas.drawRect(dbgBox2, dbgPaint);
          dbgPaint.setColor(Color.RED);
        }
      }
    }

    return result;
  }

  @Override
  public void setComponentRotation (float rotation) {
    //Log.e("rotate %s", rotation);
    qrRotation = rotation;
    invalidate();
  }

  private final static class QrBoxLocation {
    public float x;
    public float y;
    public float size;

    public QrBoxLocation () {

    }

    public QrBoxLocation (float x, float y, float size) {
      this.x = x;
      this.y = y;
      this.size = size;
    }

    public void set (float x, float y, float size) {
      this.x = x;
      this.y = y;
      this.size = size;
    }

    public void copyFrom (QrBoxLocation other) {
      set(other.x, other.y, other.size);
    }
  }
}
