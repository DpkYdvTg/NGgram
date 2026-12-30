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
import android.graphics.Matrix;
import android.graphics.Path;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.graphics.shapes.RoundedPolygon;

import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

/**
 * The icons of the main Settings page's rows with Expressive design: each section has one of Material's shapes, in the
 * theme's primary, secondary or tertiary container. And the big shape behind the page's header. Main thread only.
 */
public final class NggramSettingsHomeIcons {
  private NggramSettingsHomeIcons () { }

  private static final int[] CONTAINERS = {NggramExpressive.PRIMARY_CONTAINER, NggramExpressive.SECONDARY_CONTAINER, NggramExpressive.TERTIARY_CONTAINER};
  private static final int[] CONTENTS = {NggramExpressive.ON_PRIMARY_CONTAINER, NggramExpressive.ON_SECONDARY_CONTAINER, NggramExpressive.ON_TERTIARY_CONTAINER};
  private static final RoundedPolygon[] SHAPES = {NggramShapes.COOKIE_9, NggramShapes.COOKIE_6, NggramShapes.COOKIE_12, NggramShapes.CLOVER_4, NggramShapes.FLOWER, NggramShapes.SUNNY, NggramShapes.COOKIE_4, NggramShapes.PENTAGON, NggramShapes.SOFT_BURST};

  public static final int PRIMARY = 0, SECONDARY = 1, TERTIARY = 2, ERROR = 3;

  /** The look of each section, the same in the list and on the cards: its shape and its tone. */
  public static final int NOTIFICATIONS = style(3, SECONDARY), PRIVACY = style(1, PRIMARY), APPEARANCE = style(2, TERTIARY), CHAT_LIST = style(4, PRIMARY),
    FOLDERS = style(7, TERTIARY), CHATS = style(0, SECONDARY), DATA = style(5, TERTIARY), LANGUAGE = style(6, PRIMARY), ADVANCED = style(8, SECONDARY);

  public static int tone (int style) {
    return (style - 1) % 3;
  }

  public static RoundedPolygon shape (int style) {
    return SHAPES[(style - 1) / 3];
  }

  private static int style (int shape, int tone) {
    return 1 + shape * 3 + tone;
  }

  private static final Path[] PATHS = new Path[SHAPES.length];
  private static float pathSize;
  private static final Path hero = new Path();
  private static final Matrix matrix = new Matrix();

  /** The shape of {@code style} around {@code cx, cy}, in place of the 40dp circle. */
  public static void draw (@NonNull Canvas c, int style, float cx, float cy, float alpha) {
    final int shape = (style - 1) / 3, tone = (style - 1) % 3;
    final float size = Screen.dpf(44f);
    if (pathSize != size) {
      pathSize = size;
      java.util.Arrays.fill(PATHS, null);
    }
    if (PATHS[shape] == null) {
      PATHS[shape] = new Path();
      NggramShapes.toPath(SHAPES[shape], PATHS[shape]);
      NggramShapes.fit(PATHS[shape], 0f, 0f, size, 0f, matrix);
    }
    c.save();
    c.translate(cx, cy);
    c.drawPath(PATHS[shape], Paints.fillingPaint(NggramExpressive.withAlpha(NggramExpressive.color(CONTAINERS[tone]), alpha)));
    c.restore();
  }

  @ColorInt
  public static int contentColor (int style) {
    return NggramExpressive.color(CONTENTS[(style - 1) % 3]);
  }

  /**
   * The big shape in the header's upper corner: there while the header is open ({@code open} 1), turning away as it closes.
   * The secondary container: a wash that icons read on, and in the side menu clear of the dimmed screen beside it
   * (Monochrome's primary container is a dark gray, the same as that).
   */
  public static void drawHero (@NonNull Canvas c, int width, float open, boolean rtl) {
    if (open <= 0f) {
      return;
    }
    final float full = Math.min(Screen.dpf(248f), width * .6f); // clear of the photo in the middle, also in a narrow pane
    final float move = NggramMotion.reduce() ? 1f : open;
    final float size = full * (.82f + .18f * move), x = full * .075f, y = full * .23f;
    NggramShapes.toPath(NggramShapes.COOKIE_9, hero);
    NggramShapes.fit(hero, rtl ? x : width - x, y, size, 20f - 50f * (1f - move), matrix);
    c.drawPath(hero, Paints.fillingPaint(NggramExpressive.withAlpha(NggramExpressive.color(NggramExpressive.SECONDARY_CONTAINER), .7f * open)));
  }
}
