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
package org.thunderdog.challegram.ui.camera.x;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.hardware.camera2.CameraCharacteristics;
import android.os.Build;
import android.os.SystemClock;
import android.util.Rational;
import android.util.SizeF;
import android.view.TextureView;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.camera.camera2.Camera2Config;
import androidx.camera.camera2.interop.Camera2CameraInfo;
import androidx.camera.core.AspectRatio;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraInfo;
import androidx.camera.core.CameraInfoUnavailableException;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExposureState;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.Preview;
import androidx.camera.core.ZoomState;
import androidx.camera.core.impl.UseCaseConfigFactory;
import androidx.camera.core.resolutionselector.AspectRatioStrategy;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.extensions.ExtensionMode;
import androidx.camera.extensions.ExtensionsManager;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FallbackStrategy;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.Observer;

import com.google.common.util.concurrent.ListenableFuture;

import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.camera.CameraDelegate;
import org.thunderdog.challegram.ui.camera.CameraFeatures;
import org.thunderdog.challegram.ui.camera.CameraManager;
import org.thunderdog.challegram.ui.camera.CameraQrBridge;
import org.thunderdog.challegram.unsorted.Settings;

import me.vkryl.android.AnimatorUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@RequiresApi(Build.VERSION_CODES.LOLLIPOP)
public class CameraManagerX extends CameraManager<PreviewView> {
  public CameraManagerX (Context context, CameraDelegate delegate) {
    super(context, delegate);
  }

  @Override
  protected PreviewView onCreateView () {
    PreviewView view = new PreviewView(context);
    view.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
      prepareBitmaps(v.getMeasuredWidth(), v.getMeasuredHeight())
    );
    view.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
    return view;
  }

  private boolean isOpen;
  private ProcessCameraProvider cameraProvider;
  private ImageCapture imageCapture;
  private VideoCapture<Recorder> videoCapture;
  private Recording videoRecording;
  private VideoRecordEvent videoRecordStatus;
  private Preview preview;
  private int previewRotation;
  private Camera camera;
  private int flashMode = ImageCapture.FLASH_MODE_OFF;
  private boolean originalFacing;
  private CameraQrBridge cameraQrBridge;

  @Override
  public void openCamera () {
    this.isOpen = true;
    this.originalFacing = preferFrontFacingCamera();
    ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(context);
    cameraProviderFuture.addListener(() -> {
      try {
        ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
        if (isOpen) {
          this.cameraProvider = cameraProvider;
          this.bindPreview();
        } else {
          cameraProvider.unbindAll();
        }
      } catch (ExecutionException | InterruptedException e) {
        // No errors need to be handled for this Future.
        // This should never be reached.
      }
    }, ContextCompat.getMainExecutor(context));
  }

  @Override
  protected void onParentSizeChanged (int width, int height) {
    if (Settings.instance().getCameraAspectRatioMode() == Settings.CAMERA_RATIO_FULL_SCREEN) {
      if (width == 0 || height == 0)
        return;
      Rational aspectRatioCustom = null;
      int aspectRatio = AspectRatio.RATIO_16_9;
      float ratio = (float) Math.max(width, height) / (float) Math.min(width, height);
      if (ratio == 16f / 9f) {
        aspectRatio = AspectRatio.RATIO_16_9;
      } else if (ratio == 4f / 3f) {
        aspectRatio = AspectRatio.RATIO_4_3;
      } else if (ratio == 1f) {
        aspectRatioCustom = new Rational(1, 1);
      } else {
        aspectRatioCustom = new Rational(Math.min(width, height), Math.max(width, height));
      }
      bindPreview();
    }
  }

  private static android.util.Size toSize (Rational rational, int surfaceRotation) {
    double maxSize = 1920;
    double minSize = maxSize * rational.doubleValue();
    return new android.util.Size((int) maxSize, (int) minSize - ((int) minSize) % 2);
  }

  @SuppressWarnings("RestrictedApi")
  private void bindPreview () {
    if (!isOpen || isPaused || cameraProvider == null)
      return;

    // Must unbind the use-cases before rebinding them
    cameraProvider.unbindAll();
    nggramVideoCaptureBound = false; // NGgram
    nggramLockedFocus = null; // NGgram: the lock goes with this binding (onCameraBound hides its mark)
    nggramStopZoom(); // NGgram: a new binding starts at 1×: a pinch starts from the camera's zoom again
    nggramZoomTarget = -1f;
    onZoomChanged(1f); // NGgram: a new binding starts at 1x (CameraX's default ratio): the shutter's drag goes on from there

    AspectRatioStrategy aspectRatioStrategy;
    int aspectRatioMode = Settings.instance().getCameraAspectRatioMode();
    switch (aspectRatioMode) {
      case Settings.CAMERA_RATIO_FULL_SCREEN:
      case Settings.CAMERA_RATIO_16_9:
        aspectRatioStrategy = AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY;
        break;
      case Settings.CAMERA_RATIO_1_1:
      case Settings.CAMERA_RATIO_4_3:
      default:
        aspectRatioStrategy = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY;
        break;
    }

    ResolutionSelector resolutionSelector = new ResolutionSelector.Builder()
      .setAspectRatioStrategy(aspectRatioStrategy)
      .build();

    final int lensFacing = preferFrontFacingCamera() ? CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;

    CameraSelector cameraSelector = new CameraSelector.Builder()
      .requireLensFacing(lensFacing)
      .build();
    try {
      if (!cameraProvider.hasCamera(cameraSelector)) {
        Log.w(Log.TAG_CAMERA, "Now camera with facing: %d", lensFacing);
        cameraSelector = new CameraSelector.Builder().build();
      }
    } catch (CameraInfoUnavailableException e) {
      Log.e(Log.TAG_CAMERA, "Unable to camera %d", lensFacing);
    }

    // NGgram: the phone's own camera mode (Night, Portrait, HDR) takes the photos (com.dpkydv.nggram.camera)
    nggramBaseSelector = cameraSelector;
    boolean nggramExtension = false;
    if (nggramListener != null && nggramMode != ExtensionMode.NONE && !delegate.useQrScanner()) {
      try {
        if (nggramExtensions != null && nggramExtensions.isExtensionAvailable(cameraSelector, nggramMode)) {
          cameraSelector = nggramExtensions.getExtensionEnabledCameraSelector(cameraSelector, nggramMode);
          nggramExtension = true;
        } else {
          nggramMode = ExtensionMode.NONE;
        }
      } catch (Throwable t) {
        Log.e(Log.TAG_CAMERA, "NGgram: camera mode %d unavailable", t, nggramMode);
        nggramMode = ExtensionMode.NONE;
      }
    }

    Preview.Builder previewBuilder = new Preview.Builder()
      .setTargetRotation(previewRotation = getSurfaceRotation())
      .setResolutionSelector(resolutionSelector);
    preview = previewBuilder.build();
    if (nggramListener != null) {
      // NGgram: the surface before binding, so CameraX configures the session once (after binding, it configured
      // without the preview and again when the surface came: twice as slow, worst with a camera mode)
      preview.setSurfaceProvider(cameraView.getSurfaceProvider());
    }

    ImageCapture.Builder imageCaptureBuilder = new ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
      .setFlashMode(flashMode)
      .setTargetRotation(getSurfaceRotation())
      .setResolutionSelector(resolutionSelector);
    imageCapture = imageCaptureBuilder.build();

    nggramVideoResolution = resolutionSelector; // NGgram: VideoCapture is bound (and made again) for each recording
    videoCapture = nggramNewVideoCapture(resolutionSelector, false);

    ImageAnalysis imageAnalyzer;

    boolean needQrScanner = delegate.useQrScanner();
    if (needQrScanner) {
      imageAnalyzer = new ImageAnalysis.Builder()
        .setTargetRotation(getSurfaceRotation())
        .setResolutionSelector(resolutionSelector)
        .build();
      if (cameraQrBridge == null) {
        cameraQrBridge = new CameraQrBridge(this);
      }
      imageAnalyzer.setAnalyzer(cameraQrBridge.getBackgroundExecutor(), proxy -> cameraQrBridge.processImage(proxy));
    } else {
      imageAnalyzer = null;
    }

    // NGgram: the front camera's flash is CameraX's screen flash (PreviewView: a white overlay at full brightness, and
    // the exposure waits for it), not TGX's white overlay with the photo taken at once. Not with a phone's mode.
    nggramScreenFlash = false;
    if (!needQrScanner && !nggramExtension) {
      try {
        cameraView.setScreenFlashWindow(UI.getContext(context).getWindow());
        imageCapture.setScreenFlash(cameraView.getScreenFlash());
      } catch (Throwable t) {
        Log.w(Log.TAG_CAMERA, "NGgram: no screen flash", t);
      }
    }

    try {
      configureCameraX();
      // A variable number of use-cases can be passed here -
      // camera provides access to CameraControl & CameraInfo
      if (needQrScanner) {
        // We probably don't want to take photos or videos while scanning QR codes. (Also, there are 3 use case limit in CameraX)
        this.camera = cameraProvider.bindToLifecycle((LifecycleOwner) context, cameraSelector, preview, imageAnalyzer);
      } else {
        // NGgram: photos bind no VideoCapture (it joins when the shutter is held: nggramBindVideoCapture). Bound all the
        // time, it made the camera's repeating request a recording one (TEMPLATE_RECORD), and CameraX then lights a
        // flash photo with the torch instead of the flash (dark, and taken late). The phone's modes take photos only.
        this.camera = cameraProvider.bindToLifecycle((LifecycleOwner) context, cameraSelector, preview, imageCapture);
      }
      nggramVideoAllowed = !needQrScanner && !nggramExtension;
      nggramBoundSelector = cameraSelector;
    } catch (Exception e) {
      Log.e(Log.TAG_CAMERA, "Use case binding failed", e);
      if (nggramExtension) {
        // NGgram: the mode could not be bound: the usual camera instead
        nggramMode = ExtensionMode.NONE;
        bindPreview();
      }
      return;
    }

    if (imageCapture.getScreenFlash() != null && !camera.getCameraInfo().hasFlashUnit() && camera.getCameraInfo().getLensFacing() == CameraSelector.LENS_FACING_FRONT) {
      nggramScreenFlash = true; // NGgram
      nggramApplyScreenFlashMode();
    }

    if (nggramListener != null) {
      nggramWaitFirstFrame(); // NGgram: the blur goes with the first frame, not after a fixed 800 ms
    } else {
      Preview.SurfaceProvider surfaceProvider = cameraView.getSurfaceProvider();
      preview.setSurfaceProvider(surfaceProvider);
      UI.post(delegate::onRenderedFirstFrame, 800);
    }

    reportFlashMode();
    nggramOnBound(); // NGgram
  }

  private static boolean cameraXConfigured;

  @SuppressWarnings("UnsafeOptInUsageError")
  private static synchronized void configureCameraX () {
    if (!cameraXConfigured) {
      ProcessCameraProvider.configureInstance(Camera2Config.defaultConfig());
      cameraXConfigured = true;
    }
  }

  @Override
  public void closeCamera () {
    if (this.isOpen) {
      nggramStopZoom(); // NGgram
      nggramZoomTarget = -1f; // NGgram
      nggramCancelFirstFrame(); // NGgram: no first frame lifts the blur over a closed camera
      if (cameraProvider != null) {
        cameraProvider.unbindAll();
        preview = null;
        videoRecordStatus = null;
        if (videoRecording != null) {
          videoRecording.close();
          videoRecording = null;
        }
        videoCapture = null;
        imageCapture = null;
        cameraProvider = null;
        camera = null;
        nggramVideoCaptureBound = false; // NGgram
        nggramScreenFlash = false;
        nggramVideoStarting = false;
        torchForceEnabled = false; // NGgram: the torch went with the camera
      }
      this.isOpen = false;
    }
  }

  @Override
  protected void onDisplayRotationChanged (int rotation) {
    if (cameraProvider != null) {
      bindPreview();
    }
  }

  private boolean switchingCamera;

  @Override
  public void switchCamera () {
    if (switchingCamera)
      return;
    if (cameraProvider != null) {
      int facing = !preferFrontFacingCamera() ? CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;
      try {
        long speed = SystemClock.uptimeMillis();
        if (!cameraProvider.hasCamera(new CameraSelector.Builder().requireLensFacing(facing).build())) {
          Log.w(Log.TAG_CAMERA, "Camera is not available, facing: %d", facing);
          return;
        }
        Log.w("checked camera availability in %dms", SystemClock.uptimeMillis() - speed);
      } catch (CameraInfoUnavailableException e) {
        Log.e(Log.TAG_CAMERA, "Camera info unavailable, facing: %d", e, facing);
        return;
      }
      switchingCamera = true;
      setPreferFrontFacingCamera(!preferFrontFacingCamera());
      delegate.onCameraSourceChange(false, originalFacing != preferFrontFacingCamera(), preferFrontFacingCamera());
      delegate.onResetRenderState(true, () -> {
        bindPreview();
        delegate.onCameraSourceChange(true, originalFacing != preferFrontFacingCamera(), preferFrontFacingCamera());
        switchingCamera = false;
      });
    }
  }

  @Override
  public void switchFlashMode () {
    if (camera != null) {
      if (camera.getCameraInfo().hasFlashUnit()) {
        switch (flashMode) {
          case ImageCapture.FLASH_MODE_AUTO:
            flashMode = ImageCapture.FLASH_MODE_ON;
            break;
          case ImageCapture.FLASH_MODE_ON:
            flashMode = ImageCapture.FLASH_MODE_OFF;
            break;
          case ImageCapture.FLASH_MODE_OFF:
            flashMode = isCapturingVideo() || nggramVideoStarting ? ImageCapture.FLASH_MODE_ON : ImageCapture.FLASH_MODE_AUTO; // NGgram: also while the recording starts
            break;
          default:
            return;
        }
        imageCapture.setFlashMode(flashMode);
        if (isCapturingVideo() || nggramVideoStarting) {
          // NGgram: during a recording the flash button turns the torch on and off (it only changed the photos' mode)
          if (flashMode == ImageCapture.FLASH_MODE_ON) {
            forceEnableTorch();
          } else {
            disableTorch();
          }
        }
        reportFlashMode();
      } else if (preferFrontFacingCamera()) {
        this.flashMode = this.flashMode == ImageCapture.FLASH_MODE_OFF ? ImageCapture.FLASH_MODE_ON : ImageCapture.FLASH_MODE_OFF;
        nggramApplyScreenFlashMode(); // NGgram
        reportFlashMode();
      }
    }
  }

  private void reportFlashMode () {
    if (camera != null) {
      int reportFlashMode;
      if (camera.getCameraInfo().hasFlashUnit()) {
        switch (flashMode) {
          case ImageCapture.FLASH_MODE_AUTO:
            reportFlashMode = CameraFeatures.FEATURE_FLASH_AUTO;
            break;
          case ImageCapture.FLASH_MODE_ON:
            reportFlashMode = CameraFeatures.FEATURE_FLASH_ON;
            break;
          case ImageCapture.FLASH_MODE_OFF:
            reportFlashMode = CameraFeatures.FEATURE_FLASH_OFF;
            break;
          default:
            return;
        }
      } else if (preferFrontFacingCamera()) {
        reportFlashMode = flashMode == ImageCapture.FLASH_MODE_OFF ? CameraFeatures.FEATURE_FLASH_OFF : CameraFeatures.FEATURE_FLASH_FAKE;
      } else {
        reportFlashMode = CameraFeatures.FEATURE_FLASH_OFF;
      }
      delegate.onFlashModeChanged(reportFlashMode);
    }
  }

  @Override
  protected boolean getBitmap (Bitmap bitmap) {
    for (int i = 0; i < cameraView.getChildCount(); i++) {
      View view = cameraView.getChildAt(i);
      if (view instanceof TextureView) {
        if (((TextureView) view).isAvailable()) {
          ((TextureView) view).getBitmap(bitmap);
          return true;
        }
        return false;
      }
    }
    return false;
  }

  @Override
  public boolean isCameraActive () {
    return isOpen && cameraProvider != null;
  }

  @Override
  public float getMaxZoom () {
    ZoomState zoomState = camera != null ? camera.getCameraInfo().getZoomState().getValue() : null;
    return zoomState != null ? zoomState.getMaxZoomRatio() : 0f;
  }

  @Override
  public float getMinZoom () {
    ZoomState zoomState = camera != null ? camera.getCameraInfo().getZoomState().getValue() : null;
    return zoomState != null ? zoomState.getMinZoomRatio() : 0f;
  }

  @Override
  public float getCurrentZoom () {
    ZoomState zoomState = camera != null ? camera.getCameraInfo().getZoomState().getValue() : null;
    return zoomState != null ? zoomState.getZoomRatio() : 0f;
  }

  @Override
  public float getMinZoomStep () {
    return .1f;
  }

  @Override
  protected void onRequestZoom (float zoom) {
    if (camera != null) {
      // NGgram: the volume keys and the shutter's drag: a pinch goes on from here, and a pinch's waiting request
      // doesn't undo it
      nggramStopZoom();
      nggramZoomTarget = zoom;
    }
    if (camera != null && getCurrentZoom() != zoom) {
      camera.getCameraControl().setZoomRatio(zoom);
      onZoomChanged(zoom);
    }
  }

  @Override
  protected void onResetPreferences () {
    this.flashMode = ImageCapture.FLASH_MODE_OFF;
  }

  @Override
  protected void onTakePhoto (int trimWidth, int trimHeight, int outRotation) {
    if (imageCapture != null) {
      final File outFile = getOutputFile(false);
      if (outFile == null) {
        onTakeMediaError(false);
        return;
      }

      try {
        ImageCapture.OutputFileOptions.Builder b = new ImageCapture.OutputFileOptions.Builder(outFile);
        if (preferFrontFacingCamera() && !Settings.instance().getNewSetting(Settings.SETTING_FLAG_CAMERA_NO_FLIP)) {
          ImageCapture.Metadata metadata = new ImageCapture.Metadata();
          metadata.setReversedHorizontal(true);
          b.setMetadata(metadata);
        }
        final boolean nggramHintOnSave = nggramMode != ExtensionMode.NONE; // NGgram: a phone's mode (Night) keeps capturing frames after its start
        imageCapture.takePicture(b.build(), ContextCompat.getMainExecutor(context), new ImageCapture.OnImageSavedCallback() {
          // NGgram: the "taken" blink when the camera starts exposing the photo, after the flash's precapture (it came
          // when the photo was asked for, a second or more early with the flash, and people lowered the phone)
          private boolean nggramHinted;

          private void nggramHint () {
            if (!nggramHinted) {
              nggramHinted = true;
              delegate.onPerformSuccessHint(false);
            }
          }

          @Override
          public void onCaptureStarted () {
            if (!nggramHintOnSave) {
              nggramHint();
            }
          }

          @Override
          public void onImageSaved (@NonNull ImageCapture.OutputFileResults ignored) {
            nggramHint(); // NGgram: a phone's mode, or a camera that never said it started
            U.toGalleryFile(outFile, false, file -> {
              if (file != null) {
                onTakeMediaResult(file, false);
              } else {
                Log.e(Log.TAG_CAMERA, "Output file still does not exist!");
                onTakeMediaError(false);
              }
            });
          }

          @Override
          public void onError (@NonNull ImageCaptureException e) {
            Log.e(Log.TAG_CAMERA, "Cannot take photo", e);
            onTakeMediaError(false);
          }
        });
      } catch (Throwable t) {
        Log.e(Log.TAG_CAMERA, "Unable to take photo", t);
        onTakeMediaError(false);
      }
    }
  }

  @Override
  protected boolean onStartVideoCapture (int outRotation) {
    if (nggramListener != null && !nggramVideoAllowed) {
      nggramListener.onVideoUnavailable(nggramMode); // NGgram: a camera mode for photos only
      return false;
    }
    if (videoCapture != null && camera != null && nggramVideoAllowed) {
      boolean success;
      File outFile = getOutputFile(true);
      boolean forceEnableTorch = flashMode == ImageCapture.FLASH_MODE_ON && camera.getCameraInfo().hasFlashUnit();
      try {
        if (!outFile.createNewFile()) {
          return false;
        }
      } catch (Throwable t) {
        Log.w(Log.TAG_CAMERA, "Unable to create output file for video", t);
        return false;
      }
      if (forceEnableTorch) {
        forceEnableTorch();
      }
      // NGgram: VideoCapture joins the camera now (photos bind none). The Recorder holds the recording until the
      // camera streams to it again (about half a second); the shutter shows the recording at once meanwhile.
      if (!nggramBindVideoCapture()) {
        disableTorch();
        if (outFile.exists() && !outFile.delete()) {
          Log.e(Log.TAG_CAMERA, "Unable to delete video output file");
        }
        return false;
      }
      final VideoCapture<Recorder> boundVideoCapture = videoCapture;
      final Recording[] recording = new Recording[1];
      final boolean[] started = {false};
      nggramVideoStarting = true;
      nggramVideoStopRequested = false;
      try {
        AtomicBoolean isFinished = new AtomicBoolean(false);
        videoRecording = recording[0] = videoCapture.getOutput()
          .prepareRecording(context, new FileOutputOptions.Builder(outFile).build())
          .withAudioEnabled()
          .start(ContextCompat.getMainExecutor(context), event -> {
            if (!(event instanceof VideoRecordEvent.Status)) {
              videoRecordStatus = event;
            }
            if (event instanceof VideoRecordEvent.Status && !started[0] && event.getRecordingStats().getRecordedDurationNanos() > 0) {
              // NGgram: started with its first frames, not at Start: the Recorder says Start before the camera, bound
              // again with the video, streams to it (half a second). Let go in between, it is still "starting" (no
              // error, see Finalize), and the timer matches the file.
              started[0] = true;
              if (videoRecording == recording[0]) {
                nggramVideoStarting = false;
                if (torchForceEnabled && camera != null) {
                  // NGgram: the torch again once the camera streams with the video (binding it may have reset it)
                  com.dpkydv.nggram.camera.NggramTorchStrength.setMax(camera);
                  camera.getCameraControl().enableTorch(true);
                }
              }
              setTakingVideo(true, SystemClock.uptimeMillis() - TimeUnit.NANOSECONDS.toMillis(event.getRecordingStats().getRecordedDurationNanos()));
            } else if (event instanceof VideoRecordEvent.Finalize) {
              if (isFinished.getAndSet(true)) {
                return;
              }
              VideoRecordEvent.Finalize finalize = (VideoRecordEvent.Finalize) event;
              // NGgram: this recording is over: modes can be chosen again, and the camera goes back to photos only
              final boolean current = videoRecording == recording[0];
              final boolean stopRequested = nggramVideoStopRequested;
              if (current) {
                videoRecording = null;
                nggramVideoStarting = false;
                nggramVideoStopRequested = false;
                disableTorch();
              }
              if (boundVideoCapture == videoCapture && videoRecording == null) { // not under a newer recording
                nggramUnbindVideoCapture();
              }

              if (finalize.hasError()) {
                if (outFile.exists()) {
                  if (!outFile.delete()) {
                    Log.e(Log.TAG_CAMERA, "Unable to delete video output file");
                  }
                }
                if (!started[0] || stopRequested) {
                  // NGgram: it never started, or it was let go before its first frames: the shutter shown recording
                  // goes back (no error when it was let go, or when the camera closed)
                  delegate.onVideoCaptureEnded();
                  if (stopRequested || !isOpen) {
                    setTakingVideo(false, -1); // a Status queued before the release may have counted it started
                    return;
                  }
                }
                setTakingVideo(false, -1);
                Log.e(Log.TAG_CAMERA, "Failed to capture video: %d", finalize.getCause(), finalize.getError());
                onTakeMediaError(true);
              } else {
                U.toGalleryFile(outFile, true, file -> {
                  setTakingVideo(false, -1);
                  onTakeMediaResult(file, true);
                });
              }
            }
          });
        success = true;
      } catch (Throwable t) {
        Log.e("Cannot start recording video", t);
        success = false;
      }
      if (!success) {
        nggramVideoStarting = false; // NGgram
        disableTorch();
        if (videoRecording == null) {
          nggramUnbindVideoCapture();
        }
      }
      return success;
    }
    return false;
  }

  @SuppressWarnings("RestrictedApi")
  @Override
  protected void onFinishOrCancelVideoCapture () {
    if (videoRecording != null) {
      nggramVideoStopRequested = nggramVideoStarting; // NGgram: let go before it started: no error for that
      videoRecording.stop();
      onVideoRecordingFinished();
    }
  }

  private boolean torchForceEnabled;

  private void forceEnableTorch () {
    if (!torchForceEnabled && camera != null) {
      torchForceEnabled = true;
      com.dpkydv.nggram.camera.NggramTorchStrength.setMax(camera); // NGgram: the brightest torch (Android 15)
      camera.getCameraControl().enableTorch(true);
    }
  }

  private void disableTorch () {
    if (torchForceEnabled) {
      torchForceEnabled = false;
      if (camera != null) { // NGgram: a recording may end after its camera closed
        camera.getCameraControl().enableTorch(false);
      }
    }
  }

  // NGgram: VideoCapture is bound only for a recording (see bindPreview)

  /**
   * A VideoCapture for the next recording. Telegram X's way (CameraX 1.7): the Recorder takes the aspect ratio of the
   * camera's ratio mode instead of a resolution selector. NGgram's video choices (Camera settings, with Camera X): 4K and
   * 60 fps where the camera can, and stabilisation where it has it. {@code plain}: none of those, the fallback when the
   * camera refuses the binding.
   */
  @SuppressWarnings("RestrictedApi")
  private VideoCapture<Recorder> nggramNewVideoCapture (ResolutionSelector resolutionSelector, boolean plain) {
    final com.dpkydv.nggram.NggramSettings xs = com.dpkydv.nggram.NggramSettings.instance();
    final boolean extras = !plain;
    final List<Quality> qualities = extras && xs.cameraVideo4k() ?
      Arrays.asList(Quality.UHD, Quality.FHD, Quality.HD, Quality.SD) :
      Arrays.asList(Quality.FHD, Quality.HD, Quality.SD);
    QualitySelector qualitySelector = QualitySelector.fromOrderedList(qualities, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD));
    Recorder.Builder recorder = new Recorder.Builder()
      .setQualitySelector(qualitySelector);
    if (!plain) {
      switch (Settings.instance().getCameraAspectRatioMode()) {
        case Settings.CAMERA_RATIO_FULL_SCREEN:
        case Settings.CAMERA_RATIO_16_9:
          recorder.setAspectRatio(AspectRatio.RATIO_16_9);
          break;
        default:
          recorder.setAspectRatio(AspectRatio.RATIO_4_3);
          break;
      }
    }
    VideoCapture.Builder<Recorder> builder = new VideoCapture.Builder<>(recorder.build())
      .setCaptureType(UseCaseConfigFactory.CaptureType.VIDEO_CAPTURE)
      .setTargetRotation(getSurfaceRotation());
    if (extras) {
      if (xs.cameraVideo60()) {
        builder.setTargetFrameRate(new android.util.Range<>(60, 60));
      }
      try {
        if (camera != null && Recorder.getVideoCapabilities(camera.getCameraInfo()).isStabilizationSupported()) {
          builder.setVideoStabilizationEnabled(true);
        }
      } catch (Throwable t) {
        Log.w(Log.TAG_CAMERA, "NGgram: no video stabilisation", t);
      }
    }
    nggramVideoPlain = plain;
    return builder.build();
  }

  private boolean nggramVideoPlain;

  private @Nullable ResolutionSelector nggramVideoResolution;
  private @Nullable CameraSelector nggramBoundSelector;
  private boolean nggramVideoCaptureBound, nggramVideoStarting, nggramVideoStopRequested, nggramScreenFlash;
  private @Nullable FocusMeteringAction nggramLockedFocus; // the long-press lock in effect (nggramFocusAt)

  /** Adds VideoCapture to the bound camera (preview and photos stay bound). False: it can't be. */
  private boolean nggramBindVideoCapture () {
    if (nggramVideoCaptureBound) {
      return true;
    }
    if (cameraProvider == null || nggramBoundSelector == null || videoCapture == null) {
      return false;
    }
    try {
      cameraProvider.bindToLifecycle((LifecycleOwner) context, nggramBoundSelector, videoCapture);
      nggramVideoCaptureBound = true;
      nggramRestoreFocusLock();
      return true;
    } catch (Throwable t) {
      Log.e(Log.TAG_CAMERA, "NGgram: cannot bind VideoCapture", t);
      if (!nggramVideoPlain && nggramVideoResolution != null) {
        // The ratio, 4K, 60 fps or stabilisation may be what the camera can't do together: the plain one records
        videoCapture = nggramNewVideoCapture(nggramVideoResolution, true);
        try {
          cameraProvider.bindToLifecycle((LifecycleOwner) context, nggramBoundSelector, videoCapture);
          nggramVideoCaptureBound = true;
          nggramRestoreFocusLock();
          return true;
        } catch (Throwable t2) {
          Log.e(Log.TAG_CAMERA, "NGgram: cannot bind the plain VideoCapture either", t2);
        }
      }
      return false;
    }
  }

  /** Back to preview and photos only, so a flash photo gets the flash again (not the torch of a recording camera). */
  private void nggramUnbindVideoCapture () {
    if (!nggramVideoCaptureBound) {
      return;
    }
    nggramVideoCaptureBound = false;
    if (cameraProvider != null && videoCapture != null && isOpen && !isPaused) {
      try {
        cameraProvider.unbind(videoCapture);
        nggramRestoreFocusLock();
        if (nggramVideoResolution != null) {
          videoCapture = nggramNewVideoCapture(nggramVideoResolution, false); // a fresh Recorder for the next recording
        }
      } catch (Throwable t) {
        Log.w(Log.TAG_CAMERA, "NGgram: cannot unbind VideoCapture", t);
      }
    }
  }

  /**
   * The long-press focus and exposure lock again after VideoCapture joined or left: CameraX builds the camera's session
   * again for it and starts the new one without the lock, while the lock's mark stays on screen.
   */
  private void nggramRestoreFocusLock () {
    if (nggramLockedFocus != null && camera != null) {
      try {
        camera.getCameraControl().startFocusAndMetering(nggramLockedFocus);
      } catch (Throwable t) {
        Log.w(Log.TAG_CAMERA, "NGgram: cannot restore the focus lock", t);
      }
    }
  }

  /** The front camera's flash mode for CameraX: its screen flash while the flash is on. */
  private void nggramApplyScreenFlashMode () {
    if (!nggramScreenFlash || imageCapture == null) {
      return;
    }
    try {
      imageCapture.setFlashMode(flashMode == ImageCapture.FLASH_MODE_OFF ? ImageCapture.FLASH_MODE_OFF : ImageCapture.FLASH_MODE_SCREEN);
    } catch (Throwable t) {
      Log.w(Log.TAG_CAMERA, "NGgram: no screen flash", t);
      nggramScreenFlash = false; // TGX's white overlay then
    }
  }

  @Override
  public boolean nggramUsesScreenFlash () {
    return nggramScreenFlash && flashMode != ImageCapture.FLASH_MODE_OFF;
  }

  @Override
  public boolean nggramIsVideoStarting () {
    return nggramVideoStarting && videoRecording != null;
  }

  private void onVideoRecordingFinished () {
    disableTorch();
    delegate.onVideoCaptureEnded();
  }

  @Override
  public void destroy () {
    if (cameraQrBridge != null) {
      cameraQrBridge.destroy();
      cameraQrBridge = null;
    }
  }

  private boolean isPaused;

  @Override
  public void pauseCamera () {
    isPaused = true;
    if (cameraProvider != null) {
      cameraProvider.unbindAll();
      nggramVideoCaptureBound = false; // NGgram
    }
  }

  @Override
  public void resumeCamera () {
    isPaused = false;
    if (isOpen) {
      bindPreview();
    }
  }

  // NGgram: lenses, zoom, focus and exposure, and the phone's own camera modes (Night, Portrait, HDR), for NGgram's
  // camera controls (com.dpkydv.nggram.camera.NggramCameraControls). Nothing here runs while no controls listen.

  public interface NggramListener {
    /** A camera was bound: its lenses, zoom range, exposure and modes may have changed. */
    void onCameraBound ();

    /** The zoom ratio now (pinch, a lens, the shutter's drag, the volume keys). */
    void onZoomRatio (float ratio);

    /** The shutter was held in a camera mode that takes photos only. */
    void onVideoUnavailable (int mode);
  }

  private @Nullable NggramListener nggramListener;
  private @Nullable ExtensionsManager nggramExtensions;
  private boolean nggramExtensionsRequested, nggramVideoAllowed = true; // NGgram: this binding can record (not a phone's mode, not QR)
  private @Nullable CameraSelector nggramBaseSelector;
  private int nggramMode = ExtensionMode.NONE;
  private int[] nggramModes = {ExtensionMode.NONE};
  private float[] nggramStops = {1f};
  private @Nullable ValueAnimator nggramZoomAnimator;
  private @Nullable Camera nggramObservedCamera;
  private final Observer<ZoomState> nggramZoomObserver = state -> {
    if (nggramListener == null || state == null) {
      return;
    }
    if (nggramStops.length == 1 && state.getMaxZoomRatio() > 1f && camera != null) {
      // The zoom range came after the camera was bound: its lenses now (only when there are some, or every pinch on a
      // camera with a single lens would count as a new binding and drop the focus lock's mark)
      final float[] stops = nggramLensStops(camera.getCameraInfo(), state.getMinZoomRatio(), state.getMaxZoomRatio());
      if (stops.length > 1) {
        nggramStops = stops;
        nggramListener.onCameraBound();
      }
    }
    nggramListener.onZoomRatio(state.getZoomRatio());
  };

  public void nggramSetListener (@Nullable NggramListener listener) {
    this.nggramListener = listener;
    if (listener == null) {
      nggramStopZoom();
      if (nggramObservedCamera != null) {
        nggramObservedCamera.getCameraInfo().getZoomState().removeObserver(nggramZoomObserver);
        nggramObservedCamera = null;
      }
      // The usual camera from the next binding on (never bound again from here: this manager may be on its way out)
      nggramMode = ExtensionMode.NONE;
    } else if (camera != null) {
      nggramOnBound();
    }
  }

  private void nggramOnBound () {
    if (camera == null || nggramListener == null) {
      return;
    }
    if (nggramObservedCamera != camera) {
      if (nggramObservedCamera != null) {
        nggramObservedCamera.getCameraInfo().getZoomState().removeObserver(nggramZoomObserver);
      }
      nggramObservedCamera = camera;
      camera.getCameraInfo().getZoomState().observe((LifecycleOwner) context, nggramZoomObserver);
    }
    nggramStops = nggramLensStops(camera.getCameraInfo(), getMinZoom(), getMaxZoom());
    if (!nggramExtensionsRequested && cameraProvider != null) {
      nggramExtensionsRequested = true;
      final ListenableFuture<ExtensionsManager> future = ExtensionsManager.getInstanceAsync(context, cameraProvider);
      future.addListener(() -> {
        try {
          nggramExtensions = future.get();
        } catch (Throwable t) {
          Log.w(Log.TAG_CAMERA, "NGgram: no camera extensions", t);
        }
        nggramUpdateModes();
        if (nggramListener != null) {
          nggramListener.onCameraBound();
        }
      }, ContextCompat.getMainExecutor(context));
    }
    nggramUpdateModes();
    nggramListener.onCameraBound();
  }

  private void nggramUpdateModes () {
    List<Integer> modes = new ArrayList<>();
    if (nggramExtensions != null && nggramBaseSelector != null && !delegate.useQrScanner()) {
      // In the order a camera app shows them: Night, Photo, Portrait, HDR
      for (int mode : new int[] {ExtensionMode.NIGHT, ExtensionMode.NONE, ExtensionMode.BOKEH, ExtensionMode.HDR}) {
        try {
          if (mode == ExtensionMode.NONE || nggramExtensions.isExtensionAvailable(nggramBaseSelector, mode)) {
            modes.add(mode);
          }
        } catch (Throwable ignored) { }
      }
    }
    if (modes.isEmpty()) {
      modes.add(ExtensionMode.NONE);
    }
    int[] result = new int[modes.size()];
    for (int i = 0; i < result.length; i++) {
      result[i] = modes.get(i);
    }
    nggramModes = result;
  }

  /** The modes this lens can take photos in (ExtensionMode; NONE is the usual camera). */
  public int[] nggramModes () {
    return nggramModes;
  }

  public int nggramMode () {
    return nggramMode;
  }

  /** The zoom ratios of the lenses ("0.6", "1", "3"), or a 2× crop without a telephoto camera; at least {1}. */
  public float[] nggramLensStops () {
    return nggramStops;
  }

  /**
   * A camera mode can't be chosen now: the camera is being bound again (until its first frame lifts the blur), a photo
   * is on its way (a mode's capture takes seconds, and binding again would throw it away) or a video records.
   */
  public boolean nggramIsBusy () {
    return nggramIsSwitching() || isTakingPhoto() || isCapturingVideo() || videoRecording != null; // a recording starting or ending too
  }

  /** The camera is being bound again, until its first frame: zoom and focus wait (they work while a video records). */
  public boolean nggramIsSwitching () {
    return switchingCamera || nggramAwaitingFrame;
  }

  /** Switches to a camera mode (ExtensionMode); the preview blurs while the camera is bound again. */
  public void nggramSetMode (int mode) {
    if (mode == nggramMode || nggramIsBusy()) {
      return;
    }
    nggramMode = mode;
    if (cameraProvider == null) {
      return;
    }
    switchingCamera = true;
    delegate.onResetRenderState(true, () -> {
      bindPreview();
      switchingCamera = false;
    });
  }

  private int nggramFrameGeneration;
  private @Nullable Observer<PreviewView.StreamState> nggramStreamObserver;
  /** Bound, and the blur still up until the first frame: a mode tapped now would bind again under the same blur. */
  private boolean nggramAwaitingFrame;

  /** Tells the screen its first frame came once the preview streams again (after it went idle), or after 1.5 s. */
  private void nggramWaitFirstFrame () {
    final int generation = ++nggramFrameGeneration;
    nggramAwaitingFrame = true;
    if (nggramStreamObserver != null) {
      cameraView.getPreviewStreamState().removeObserver(nggramStreamObserver);
    }
    final boolean[] sawIdle = {false};
    final Runnable fire = () -> {
      if (generation != nggramFrameGeneration) {
        return;
      }
      nggramFrameGeneration++;
      nggramAwaitingFrame = false;
      if (nggramStreamObserver != null) {
        cameraView.getPreviewStreamState().removeObserver(nggramStreamObserver);
        nggramStreamObserver = null;
      }
      delegate.onRenderedFirstFrame();
    };
    nggramStreamObserver = state -> {
      if (state == PreviewView.StreamState.IDLE) {
        sawIdle[0] = true;
      } else if (state == PreviewView.StreamState.STREAMING && sawIdle[0]) {
        UI.post(fire, 60); // a frame or two on screen first
      }
    };
    cameraView.getPreviewStreamState().observe((LifecycleOwner) context, nggramStreamObserver);
    UI.post(fire, 1500);
  }

  /** Forgets the first frame being waited for (the camera closes): its 1.5 s fallback does nothing then. */
  private void nggramCancelFirstFrame () {
    nggramFrameGeneration++;
    nggramAwaitingFrame = false;
    if (nggramStreamObserver != null) {
      cameraView.getPreviewStreamState().removeObserver(nggramStreamObserver);
      nggramStreamObserver = null;
    }
  }

  private void nggramStopZoom () {
    if (nggramZoomAnimator != null) {
      nggramZoomAnimator.cancel();
      nggramZoomAnimator = null;
    }
    nggramZoomPending = false;
  }

  private float nggramZoomTarget = -1f;
  private boolean nggramZoomPending;
  private long nggramZoomSentAt;
  private static final long NGGRAM_ZOOM_INTERVAL_MS = 50L;

  /**
   * Zooms to {@code ratio}. One request per lens tap: every zoom change rebuilds the camera's repeating request, and a
   * stepped ramp (16 of them) made the phone's lens switch and the camera modes (an extension session) fall far behind.
   * A pinch ({@code fromGesture}) sends at most one request every 50 ms, always the latest ratio.
   */
  public void nggramSetZoom (float ratio, boolean fromGesture) {
    if (camera == null) {
      return;
    }
    final float min = getMinZoom(), max = getMaxZoom();
    final float target = max > 0f ? Math.max(min, Math.min(max, ratio)) : ratio;
    nggramZoomTarget = target;
    if (!fromGesture) {
      nggramStopZoom();
      nggramSendZoom();
      return;
    }
    long now = SystemClock.uptimeMillis();
    if (now - nggramZoomSentAt >= NGGRAM_ZOOM_INTERVAL_MS) {
      nggramSendZoom();
    } else if (!nggramZoomPending) {
      nggramZoomPending = true;
      UI.post(() -> {
        if (nggramZoomPending) {
          nggramZoomPending = false;
          nggramSendZoom();
        }
      }, NGGRAM_ZOOM_INTERVAL_MS - (now - nggramZoomSentAt));
    }
  }

  private void nggramSendZoom () {
    if (camera == null || nggramZoomTarget <= 0f) {
      return;
    }
    nggramZoomSentAt = SystemClock.uptimeMillis();
    camera.getCameraControl().setZoomRatio(nggramZoomTarget);
    onZoomChanged(nggramZoomTarget);
  }

  /** The zoom the controls asked for last (a pinch builds on it, not on the camera's late state); 0 before any. */
  public float nggramZoomTarget () {
    return nggramZoomTarget > 0f ? nggramZoomTarget : getCurrentZoom();
  }

  // Pinch to zoom without NGgram's controls (CameraX (beta): CameraController.nggramPinch): the same requests as theirs

  @Override
  public float nggramZoomRatio () {
    return camera != null && !isPaused ? nggramZoomTarget() : 0f;
  }

  @Override
  public float nggramMinZoomRatio () {
    return getMinZoom();
  }

  @Override
  public float nggramMaxZoomRatio () {
    return getMaxZoom();
  }

  @Override
  public void nggramPinchZoom (float ratio) {
    if (!isPaused) {
      nggramSetZoom(ratio, true);
    }
  }

  /**
   * Focuses and meters at a point of the preview (its own coordinates); {@code lock}: until the next tap (AE/AF lock).
   * False: the camera can't.
   */
  public boolean nggramFocusAt (float x, float y, boolean lock) {
    if (camera == null || cameraView == null) {
      return false;
    }
    try {
      MeteringPoint point = cameraView.getMeteringPointFactory().createPoint(x, y);
      FocusMeteringAction action = nggramFocusAction(point, FocusMeteringAction.FLAG_AF | FocusMeteringAction.FLAG_AE | FocusMeteringAction.FLAG_AWB, lock);
      if (!camera.getCameraInfo().isFocusMeteringSupported(action)) {
        // A fixed-focus camera (most front cameras): exposure and white balance only
        action = nggramFocusAction(point, FocusMeteringAction.FLAG_AE | FocusMeteringAction.FLAG_AWB, lock);
        if (!camera.getCameraInfo().isFocusMeteringSupported(action)) {
          return false;
        }
      }
      camera.getCameraControl().startFocusAndMetering(action);
      nggramLockedFocus = lock ? action : null;
      return true;
    } catch (Throwable t) {
      Log.w(Log.TAG_CAMERA, "NGgram: cannot focus", t);
      return false;
    }
  }

  private static FocusMeteringAction nggramFocusAction (MeteringPoint point, int flags, boolean lock) {
    FocusMeteringAction.Builder builder = new FocusMeteringAction.Builder(point, flags);
    if (lock) {
      builder.disableAutoCancel();
    } else {
      builder.setAutoCancelDuration(5, TimeUnit.SECONDS);
    }
    return builder.build();
  }

  public void nggramCancelFocus () {
    nggramLockedFocus = null;
    if (camera != null) {
      camera.getCameraControl().cancelFocusAndMetering();
    }
  }

  /** The exposure compensation the camera supports (null before it is bound). */
  public @Nullable ExposureState nggramExposure () {
    return camera != null ? camera.getCameraInfo().getExposureState() : null;
  }

  public void nggramSetExposure (int index) {
    if (camera != null) {
      camera.getCameraControl().setExposureCompensationIndex(index);
    }
  }

  /** The lenses as zoom ratios: the ultra wide (the zoom's minimum below 1), 1, the telephoto cameras (35mm equivalents). */
  @SuppressWarnings("UnsafeOptInUsageError")
  public static float[] nggramLensStops (CameraInfo info, float minZoom, float maxZoom) {
    List<Float> stops = new ArrayList<>();
    stops.add(1f);
    if (maxZoom <= 0f) {
      return new float[] {1f};
    }
    if (minZoom > 0f && minZoom < .95f) {
      stops.add(Math.round(minZoom * 10f) / 10f);
    }
    float main = nggramEquivalentFocalLength(info);
    boolean hasTele = false;
    if (main > 0f) {
      try {
        for (CameraInfo physical : info.getPhysicalCameraInfos()) {
          float focal = nggramEquivalentFocalLength(physical);
          if (focal <= 0f) {
            continue;
          }
          float ratio = focal / main;
          if (ratio > 1.4f && ratio <= maxZoom + .05f) {
            stops.add(ratio >= 1.8f ? (float) Math.round(ratio) : Math.round(ratio * 10f) / 10f);
            hasTele = true;
          }
        }
      } catch (Throwable ignored) { }
    }
    if (!hasTele && maxZoom >= 2f) {
      stops.add(2f); // a 2× crop without a telephoto camera
    }
    Collections.sort(stops);
    List<Float> unique = new ArrayList<>();
    for (float stop : stops) {
      float clamped = Math.max(minZoom > 0f ? minZoom : stop, Math.min(maxZoom, stop));
      if (unique.isEmpty() || Math.abs(unique.get(unique.size() - 1) - clamped) >= .1f) {
        unique.add(clamped);
      }
    }
    float[] result = new float[unique.size()];
    for (int i = 0; i < result.length; i++) {
      result[i] = unique.get(i);
    }
    return result;
  }

  /** The lens's focal length as on a 35mm camera (0: unknown). */
  @SuppressWarnings("UnsafeOptInUsageError")
  private static float nggramEquivalentFocalLength (CameraInfo info) {
    try {
      Camera2CameraInfo camera2 = Camera2CameraInfo.from(info);
      float[] focalLengths = camera2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
      SizeF sensor = camera2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
      if (focalLengths == null || focalLengths.length == 0 || sensor == null) {
        return 0f;
      }
      double diagonal = Math.hypot(sensor.getWidth(), sensor.getHeight());
      return diagonal > 0 ? (float) (focalLengths[0] * 43.27 / diagonal) : 0f;
    } catch (Throwable t) {
      return 0f;
    }
  }
}
