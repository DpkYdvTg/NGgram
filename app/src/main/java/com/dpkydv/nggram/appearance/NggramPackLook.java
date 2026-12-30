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

/**
 * Text and icons > Match the icon pack: the avatars' shape and the loading animation that go with each icon pack. While it
 * is on, {@link com.dpkydv.nggram.NggramSettings#avatarCorners()} and {@code loadingShapes()} answer with these; picking a
 * shape of one's own turns it off.
 */
public final class NggramPackLook {
  private NggramPackLook () { }

  /** As {@link com.dpkydv.nggram.NggramSettings#avatarCorners()} stores it. */
  public static int avatarOf (int pack) {
    switch (pack) {
      case NggramIconPack.PACK_LINE: return NggramAvatarShapes.EACH_ITS_OWN + 1 + NggramAvatarShapes.RING;
      case NggramIconPack.PACK_DUOTONE: return NggramAvatarShapes.EACH_ITS_OWN + 1 + NggramAvatarShapes.TWO_CIRCLES;
      case NggramIconPack.PACK_SOLAR: return NggramAvatarShapes.EACH_ITS_OWN + 1 + NggramAvatarShapes.SOFT_SQUARE;
      case NggramIconPack.PACK_PHOSPHOR: return NggramAvatarShapes.EACH_ITS_OWN + 1 + NggramAvatarShapes.HEXAGON;
      case NggramIconPack.PACK_MINGCUTE: return NggramAvatarShapes.EACH_ITS_OWN + 1 + NggramAvatarShapes.BLOSSOM;
      case NggramIconPack.PACK_PIXEL: return NggramAvatarShapes.EACH_ITS_OWN + 1 + NggramAvatarShapes.PIXELS;
      default: return 100; // Classic: Telegram's circle
    }
  }

  /** A set of {@link NggramLoadingShapes}. */
  public static int loadingOf (int pack) {
    switch (pack) {
      case NggramIconPack.PACK_LINE: return NggramLoadingShapes.OUTLINES;
      case NggramIconPack.PACK_DUOTONE: return NggramLoadingShapes.TWO_CIRCLES;
      case NggramIconPack.PACK_SOLAR: return NggramLoadingShapes.SQUARES;
      case NggramIconPack.PACK_PHOSPHOR: return NggramLoadingShapes.HEXAGONS;
      case NggramIconPack.PACK_MINGCUTE: return NggramLoadingShapes.BLOSSOMS;
      case NggramIconPack.PACK_PIXEL: return NggramLoadingShapes.PIXELS;
      default: return NggramLoadingShapes.MATERIAL;
    }
  }
}
