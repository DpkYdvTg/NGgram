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

import android.util.SparseIntArray;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.unsorted.Settings;

/**
 * In-app icon packs (exteraGram, AyuGram). Every Telegram X icon goes through {@code Drawables.load}, which asks
 * {@link #map} for the pack's replacement; icons a pack has no drawing for stay Telegram X's. Icons drawn once are
 * cached in many places, so a new pack applies after a restart. Packs come from tools/nggram/icon_packs/build.py.
 */
public final class NggramIconPack {
  private NggramIconPack () { }

  public static final String KEY = "nggram_icon_pack";

  public static final int PACK_TELEGRAM_X = 0;
  /** NGgram's own rounded line icons. */
  public static final int PACK_LINE = 1;
  /** Solar Icons by 480 Design (CC BY 4.0), bold duotone: the look of exteraGram and AyuGram. */
  public static final int PACK_SOLAR = 2;
  /** Phosphor Icons (MIT), bold. */
  public static final int PACK_PHOSPHOR = 3;
  /** MingCute (Apache 2.0), line. */
  public static final int PACK_MINGCUTE = 4;
  /** Pixelarticons by Gerrit Halfmann (MIT): pixel art. */
  public static final int PACK_PIXEL = 5;
  /** NGgram's own lines with a soft filled body. */
  public static final int PACK_DUOTONE = 6;

  public static final int[] PACKS = {PACK_TELEGRAM_X, PACK_DUOTONE, PACK_SOLAR, PACK_PHOSPHOR, PACK_MINGCUTE, PACK_PIXEL, PACK_LINE};
  /** Until the user picks one (Classic included, which is then stored): NGgram Line (the Stable after 0.29.1.1818.105). */
  public static final int PACK_DEFAULT = PACK_LINE;

  private static volatile SparseIntArray map;
  /** The Expressive switch the map was built for: the Classic table depends on it (NggramIconPackTable.classic). */
  private static volatile boolean mapExpressive;

  /**
   * The chat list's verified badge: Telegram X's glyph is about 14dp in its 24dp box (as are Line's and Duotone's);
   * the Solar, Phosphor, MingCute and Pixel badges fill 18-22dp of it and stood out next to a name.
   */
  public static float chatVerifyScale () {
    float scale = chatVerifyScale;
    if (scale == 0f) {
      // Read once: a pack change applies after the restart it asks for, as the drawables do
      switch (current()) {
        case PACK_SOLAR:
        case PACK_PHOSPHOR:
        case PACK_MINGCUTE:
        case PACK_PIXEL:
          scale = .7f;
          break;
        default:
          scale = 1f;
          break;
      }
      chatVerifyScale = scale;
    }
    return scale;
  }

  private static volatile float chatVerifyScale;

  public static int current () {
    int pack = Settings.instance().pmc().getInt(KEY, PACK_DEFAULT);
    return pack >= PACK_TELEGRAM_X && pack <= PACK_DUOTONE ? pack : PACK_DEFAULT;
  }

  public static void set (int pack) {
    Settings.instance().pmc().putInt(KEY, pack);
    // The running app keeps its map: drawables already made would not change anyway.
  }

  public static @StringRes int name (int pack) {
    switch (pack) {
      case PACK_LINE: return R.string.NggramIconPackLine;
      case PACK_DUOTONE: return R.string.NggramIconPackDuotone;
      case PACK_SOLAR: return R.string.NggramIconPackSolar;
      case PACK_PHOSPHOR: return R.string.NggramIconPackPhosphor;
      case PACK_MINGCUTE: return R.string.NggramIconPackMingCute;
      case PACK_PIXEL: return R.string.NggramIconPackPixel;
      default: return R.string.NggramIconPackClassic;
    }
  }

  public static @StringRes int description (int pack) {
    switch (pack) {
      case PACK_LINE: return R.string.NggramIconPackLineInfo;
      case PACK_DUOTONE: return R.string.NggramIconPackDuotoneInfo;
      case PACK_SOLAR: return R.string.NggramIconPackSolarInfo;
      case PACK_PHOSPHOR: return R.string.NggramIconPackPhosphorInfo;
      case PACK_MINGCUTE: return R.string.NggramIconPackMingCuteInfo;
      case PACK_PIXEL: return R.string.NggramIconPackPixelInfo;
      default:
        // Material 3 Expressive draws the Classic pack outlined (NggramIconPackTable.classic)
        return NggramExpressive.isEnabled() ? R.string.NggramM3eW2IconPackClassicInfo : R.string.NggramIconPackClassicInfo;
    }
  }

  @Nullable
  static int[] table (int pack) {
    switch (pack) {
      case PACK_LINE: return NggramIconPackTable.LINE;
      case PACK_DUOTONE: return NggramIconPackTable.DUOTONE;
      case PACK_SOLAR: return NggramIconPackTable.SOLAR;
      case PACK_PHOSPHOR: return NggramIconPackTable.PHOSPHOR;
      case PACK_MINGCUTE: return NggramIconPackTable.MINGCUTE;
      case PACK_PIXEL: return NggramIconPackTable.PIXEL;
      default: return NggramIconPackTable.classic();
    }
  }

  static int[] preview (int pack) {
    switch (pack) {
      case PACK_LINE: return NggramIconPackTable.PREVIEW_LINE;
      case PACK_DUOTONE: return NggramIconPackTable.PREVIEW_DUOTONE;
      case PACK_SOLAR: return NggramIconPackTable.PREVIEW_SOLAR;
      case PACK_PHOSPHOR: return NggramIconPackTable.PREVIEW_PHOSPHOR;
      case PACK_MINGCUTE: return NggramIconPackTable.PREVIEW_MINGCUTE;
      case PACK_PIXEL: return NggramIconPackTable.PREVIEW_PIXEL;
      default: return NggramIconPackTable.classicPreview();
    }
  }

  /** The drawable to load instead of {@code res}, or {@code res} itself. */
  public static int map (int res) {
    SparseIntArray map = NggramIconPack.map;
    if (map == null || mapExpressive != NggramExpressive.isEnabled()) {
      map = build();
    }
    return map.size() == 0 ? res : map.get(res, res);
  }

  /** {@code res} as {@code pack} draws it, whichever is in use: to show a pack before the app starts again with it. */
  public static int iconIn (int pack, int res) {
    final int[] table = table(pack);
    if (table != null) {
      for (int i = 0; i + 1 < table.length; i += 2) {
        if (table[i] == res) {
          return table[i + 1];
        }
      }
    }
    return res;
  }

  private static synchronized SparseIntArray build () {
    boolean expressive = NggramExpressive.isEnabled();
    if (map != null && mapExpressive == expressive) {
      return map;
    }
    SparseIntArray result = new SparseIntArray();
    int[] table = table(current());
    if (table != null) {
      for (int i = 0; i + 1 < table.length; i += 2) {
        result.put(table[i], table[i + 1]);
      }
    }
    mapExpressive = expressive;
    map = result;
    return result;
  }
}
