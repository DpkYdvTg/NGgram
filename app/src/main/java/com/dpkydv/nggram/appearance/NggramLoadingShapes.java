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

import androidx.annotation.StringRes;
import androidx.graphics.shapes.Morph;
import androidx.graphics.shapes.RoundedPolygon;

import com.dpkydv.nggram.NggramSettings;

import org.thunderdog.challegram.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Appearance › Loading shapes: the shapes the loading indicator and pull to refresh turn into, one after another. The first
 * set is Material's own; the others are made of Material's shapes too ({@link NggramShapes}). Main thread only.
 */
public final class NggramLoadingShapes {
  private NggramLoadingShapes () { }

  /** The places of those the icon packs have (NggramPackLook). Stored by their place: only add at the end. */
  static final int MATERIAL = 0, SQUARES = 8, HEXAGONS = 9, BLOSSOMS = 10, PIXELS = 11, TWO_CIRCLES = 12, OUTLINES = 13;

  /** {@link NggramLoadingIndicator} draws it in a way of its own; its shapes here are for who only has shapes. */
  public static boolean isDrawn (int set) {
    return set >= PIXELS && set <= OUTLINES;
  }

  private static final RoundedPolygon[][] SETS = {
    NggramShapes.loadingSequence(),
    {NggramShapes.FLOWER, NggramShapes.CLOVER_4, NggramShapes.SUNNY, NggramShapes.CLOVER_8, NggramShapes.PUFFY},
    {NggramShapes.COOKIE_4, NggramShapes.COOKIE_6, NggramShapes.COOKIE_7, NggramShapes.COOKIE_9, NggramShapes.COOKIE_12},
    {NggramShapes.HEART, NggramShapes.PUFFY_DIAMOND, NggramShapes.HEART, NggramShapes.CLOVER_4},
    {NggramShapes.SOFT_BURST, NggramShapes.BURST, NggramShapes.VERY_SUNNY, NggramShapes.SOFT_BOOM},
    {NggramShapes.CIRCLE, NggramShapes.SQUARE, NggramShapes.PENTAGON, NggramShapes.DIAMOND, NggramShapes.TRIANGLE, NggramShapes.GEM},
    {NggramShapes.GHOSTISH, NggramShapes.CIRCLE, NggramShapes.BUN, NggramShapes.ARCH},
    surprise(),
    {NggramShapes.SOFT_SQUARE, NggramShapes.COOKIE_4, NggramShapes.CIRCLE, NggramShapes.SLANTED},
    {NggramShapes.HEXAGON, NggramShapes.TRIANGLE, NggramShapes.HEXAGON, NggramShapes.COOKIE_6},
    {NggramShapes.BLOSSOM, NggramShapes.HEART, NggramShapes.BLOSSOM, NggramShapes.BUN},
    {NggramShapes.PIXEL_CIRCLE, NggramShapes.PIXEL_TRIANGLE},
    {NggramShapes.CIRCLE, NggramShapes.OVAL},
    NggramShapes.loadingSequence()
  };
  private static final int[] NAMES = {
    R.string.NggramLoadingMaterial, R.string.NggramLoadingFlowers, R.string.NggramLoadingCookies, R.string.NggramLoadingHearts,
    R.string.NggramLoadingStars, R.string.NggramLoadingGeometry, R.string.NggramLoadingGhosts,
    R.string.NggramLoadingSurprise,
    R.string.NggramLoadingSquares, R.string.NggramLoadingHexagons, R.string.NggramLoadingBlossoms, R.string.NggramLoadingPixels,
    R.string.NggramLoadingTwoCircles, R.string.NggramLoadingOutlines
  };

  /** Ten of Material's shapes in any order, others each time NGgram starts. */
  private static RoundedPolygon[] surprise () {
    final List<RoundedPolygon> all = Arrays.asList(
      NggramShapes.CIRCLE, NggramShapes.SQUARE, NggramShapes.SLANTED, NggramShapes.ARCH, NggramShapes.FAN, NggramShapes.OVAL, NggramShapes.PILL,
      NggramShapes.TRIANGLE, NggramShapes.DIAMOND, NggramShapes.CLAM_SHELL, NggramShapes.PENTAGON, NggramShapes.GEM, NggramShapes.SUNNY,
      NggramShapes.VERY_SUNNY, NggramShapes.COOKIE_4, NggramShapes.COOKIE_6, NggramShapes.COOKIE_7, NggramShapes.COOKIE_9, NggramShapes.COOKIE_12,
      NggramShapes.GHOSTISH, NggramShapes.CLOVER_4, NggramShapes.CLOVER_8, NggramShapes.BURST, NggramShapes.SOFT_BURST, NggramShapes.SOFT_BOOM,
      NggramShapes.FLOWER, NggramShapes.PUFFY, NggramShapes.PUFFY_DIAMOND, NggramShapes.BUN, NggramShapes.HEART
    );
    Collections.shuffle(all);
    return all.subList(0, 10).toArray(new RoundedPolygon[0]);
  }

  private static final Morph[][] MORPHS = new Morph[SETS.length][];
  private static final float[] SCALES = new float[SETS.length];

  public static int count () {
    return SETS.length;
  }

  @StringRes
  public static int name (int set) {
    return NAMES[clamp(set)];
  }

  public static int current () {
    return clamp(NggramSettings.instance().loadingShapes());
  }

  private static int clamp (int set) {
    return set >= 0 && set < SETS.length ? set : 0;
  }

  /** For Compose's indicator. */
  public static RoundedPolygon[] polygons (int set) {
    return SETS[clamp(set)];
  }

  public static Morph[] morphs (int set) {
    set = clamp(set);
    if (set == 0) {
      return NggramShapes.loadingMorphs();
    }
    if (MORPHS[set] == null) {
      final RoundedPolygon[] shapes = SETS[set];
      final Morph[] morphs = new Morph[shapes.length];
      for (int i = 0; i < shapes.length; i++) {
        morphs[i] = new Morph(shapes[i], shapes[(i + 1) % shapes.length]);
      }
      MORPHS[set] = morphs;
    }
    return MORPHS[set];
  }

  /** How much they shrink so that none grows out of its box as it turns. */
  public static float scale (int set) {
    set = clamp(set);
    if (SCALES[set] == 0f) {
      SCALES[set] = NggramShapes.scaleFactor(SETS[set]);
    }
    return SCALES[set];
  }
}
