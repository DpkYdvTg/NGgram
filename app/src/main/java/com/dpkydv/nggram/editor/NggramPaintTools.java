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
package com.dpkydv.nggram.editor;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.dpkydv.nggram.NggramSettings;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.mediaview.paint.PaintMode;

/**
 * The photo editor's drawing tools (the paint section of MediaViewController): Pen (Telegram X's doodle), Marker,
 * Neon, Arrow, Shapes (rectangle or ellipse, outlined or filled), Blur and Pixelate (paint over the photo to hide what
 * is under the stroke), Eraser (removes the drawings it touches) and Cut out (removes the photo's background:
 * {@link NggramCutoutEditor}). Each tool has its own size range and keeps its size and colour; the tool picked last
 * comes back the next time (NggramSettings).
 */
public final class NggramPaintTools {
  private NggramPaintTools () { }

  public static final int TOOL_PEN = 0, TOOL_MARKER = 1, TOOL_NEON = 2, TOOL_ARROW = 3, TOOL_SHAPES = 4,
    TOOL_BLUR = 5, TOOL_PIXELATE = 6, TOOL_ERASER = 7, TOOL_CUTOUT = 8;
  /** In the order of the tools row. */
  public static final int[] TOOLS = {TOOL_PEN, TOOL_MARKER, TOOL_NEON, TOOL_ARROW, TOOL_SHAPES, TOOL_BLUR, TOOL_PIXELATE, TOOL_ERASER, TOOL_CUTOUT};

  public static final int SHAPE_RECTANGLE = 0, SHAPE_ELLIPSE = 1, SHAPE_RECTANGLE_FILLED = 2, SHAPE_ELLIPSE_FILLED = 3;
  public static final int[] SHAPES = {SHAPE_RECTANGLE, SHAPE_ELLIPSE, SHAPE_RECTANGLE_FILLED, SHAPE_ELLIPSE_FILLED};

  /** The size range of each tool, in dp: the stroke width (the eraser: the width it erases; Cut out: its brushes'). */
  private static final float[] MIN_SIZE = {4f, 10f, 4f, 4f, 3f, 16f, 16f, 12f, 8f};
  private static final float[] MAX_SIZE = {20f, 44f, 20f, 20f, 16f, 64f, 64f, 48f, 88f};
  /** Where a tool's size starts, 0..1 of its range (the pen: Telegram X's .25). */
  private static final float[] DEFAULT_SIZE = {.25f, .35f, .3f, .25f, .25f, .4f, .4f, .35f, .35f};
  /** Telegram X's orange; a highlighter yellow for the marker and cyan for neon. */
  private static final int[] DEFAULT_COLOR = {0xffff3300, 0xffffeb3b, 0xff00e5ff, 0xffff3300, 0xffff3300, 0xffffffff, 0xffffffff, 0xffffffff, 0xffffffff};

  public static int clampTool (int tool) {
    return tool >= TOOL_PEN && tool <= TOOL_CUTOUT ? tool : TOOL_PEN;
  }

  public static int clampShape (int shape) {
    return shape >= SHAPE_RECTANGLE && shape <= SHAPE_ELLIPSE_FILLED ? shape : SHAPE_RECTANGLE;
  }

  /** The drawing mode (PaintMode) of a tool; Shapes draws {@code shape}. */
  public static int paintMode (int tool, int shape) {
    switch (tool) {
      case TOOL_MARKER: return PaintMode.MARKER;
      case TOOL_NEON: return PaintMode.NEON;
      case TOOL_ARROW: return PaintMode.ARROW;
      case TOOL_SHAPES: {
        switch (shape) {
          case SHAPE_ELLIPSE: return PaintMode.ELLIPSE;
          case SHAPE_RECTANGLE_FILLED: return PaintMode.RECTANGLE_FILLED;
          case SHAPE_ELLIPSE_FILLED: return PaintMode.ELLIPSE_FILLED;
          default: return PaintMode.RECTANGLE;
        }
      }
      case TOOL_BLUR: return PaintMode.BLUR;
      case TOOL_PIXELATE: return PaintMode.PIXELATE;
      case TOOL_ERASER: return PaintMode.ERASER;
      case TOOL_CUTOUT: return PaintMode.CUTOUT;
      default: return PaintMode.PATH;
    }
  }

  /** Blur, Pixelate, the eraser and Cut out have no colour: the colour row hides for them. */
  public static boolean usesColor (int tool) {
    return tool != TOOL_BLUR && tool != TOOL_PIXELATE && tool != TOOL_ERASER && tool != TOOL_CUTOUT;
  }

  /** The tool's size in dp at {@code factor} (0..1) of its range. */
  public static float size (int tool, float factor) {
    tool = clampTool(tool);
    return MIN_SIZE[tool] + (MAX_SIZE[tool] - MIN_SIZE[tool]) * Math.max(0f, Math.min(1f, factor));
  }

  public static @DrawableRes int icon (int tool, int shape) {
    switch (tool) {
      case TOOL_MARKER: return R.drawable.nggram_editor_marker;
      case TOOL_NEON: return R.drawable.nggram_editor_neon;
      case TOOL_ARROW: return R.drawable.nggram_editor_arrow;
      case TOOL_SHAPES: return shapeIcon(shape);
      case TOOL_BLUR: return R.drawable.nggram_editor_blur;
      case TOOL_PIXELATE: return R.drawable.nggram_editor_pixelate;
      case TOOL_ERASER: return R.drawable.nggram_editor_eraser;
      case TOOL_CUTOUT: return R.drawable.nggram_editor_cutout;
      default: return R.drawable.nggram_editor_pen;
    }
  }

  public static @DrawableRes int shapeIcon (int shape) {
    switch (shape) {
      case SHAPE_ELLIPSE: return R.drawable.nggram_editor_ellipse;
      case SHAPE_RECTANGLE_FILLED: return R.drawable.nggram_editor_rectangle_filled;
      case SHAPE_ELLIPSE_FILLED: return R.drawable.nggram_editor_ellipse_filled;
      default: return R.drawable.nggram_editor_rectangle;
    }
  }

  public static @StringRes int name (int tool) {
    switch (tool) {
      case TOOL_MARKER: return R.string.NggramEditorMarker;
      case TOOL_NEON: return R.string.NggramEditorNeon;
      case TOOL_ARROW: return R.string.NggramEditorArrow;
      case TOOL_SHAPES: return R.string.NggramEditorShapes;
      case TOOL_BLUR: return R.string.NggramEditorBlur;
      case TOOL_PIXELATE: return R.string.NggramEditorPixelate;
      case TOOL_ERASER: return R.string.NggramEditorEraser;
      case TOOL_CUTOUT: return R.string.NggramEditorCutout;
      default: return R.string.NggramEditorPen;
    }
  }

  public static @StringRes int shapeName (int shape) {
    switch (shape) {
      case SHAPE_ELLIPSE: return R.string.NggramEditorEllipse;
      case SHAPE_RECTANGLE_FILLED: return R.string.NggramEditorRectangleFilled;
      case SHAPE_ELLIPSE_FILLED: return R.string.NggramEditorEllipseFilled;
      default: return R.string.NggramEditorRectangle;
    }
  }

  /** What the colour row says while a tool without a colour is picked, or 0 (Cut out: its mode's, NggramCutoutEditor). */
  public static @StringRes int hint (int tool) {
    switch (tool) {
      case TOOL_BLUR: return R.string.NggramEditorBlurHint;
      case TOOL_PIXELATE: return R.string.NggramEditorPixelateHint;
      case TOOL_ERASER: return R.string.NggramEditorEraserHint;
    }
    return 0;
  }

  // Remembered

  public static int savedTool () {
    return clampTool(NggramSettings.instance().editorTool(TOOL_PEN));
  }

  public static int savedShape () {
    return clampShape(NggramSettings.instance().editorShape(SHAPE_RECTANGLE));
  }

  public static void saveTool (int tool, int shape) {
    NggramSettings.instance().setEditorTool(clampTool(tool), clampShape(shape));
  }

  /** The tool's size, 0..1 of its range. */
  public static float savedSize (int tool) {
    tool = clampTool(tool);
    return Math.max(0f, Math.min(1f, NggramSettings.instance().editorSize(tool, DEFAULT_SIZE[tool])));
  }

  public static int savedColor (int tool) {
    tool = clampTool(tool);
    return NggramSettings.instance().editorColor(tool, DEFAULT_COLOR[tool]) | 0xff000000;
  }

  /** The hue track position the tool's colour was picked at, or -1: found from the colour. */
  public static float savedHue (int tool) {
    float hue = NggramSettings.instance().editorHue(clampTool(tool));
    return hue >= 0f && hue <= 1f ? hue : -1f;
  }

  public static void saveBrush (int tool, float size, int color, float hue) {
    NggramSettings.instance().setEditorBrush(clampTool(tool), Math.max(0f, Math.min(1f, size)), color, hue);
  }
}
