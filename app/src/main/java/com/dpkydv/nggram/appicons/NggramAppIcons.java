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
package com.dpkydv.nggram.appicons;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;

/**
 * Alternative launcher icons (like exteraGram and AyuGram). Each icon is an {@code activity-alias} of MainActivity in
 * the manifest; exactly one is enabled.
 */
public final class NggramAppIcons {
  private NggramAppIcons () { }

  public static final class Icon {
    public final String id;
    @DrawableRes public final int iconRes;
    @StringRes public final int nameRes;
    /** A style (Neon, Pixel…) rather than a color of the standard design. */
    public final boolean isStyle;

    Icon (String id, @DrawableRes int iconRes, @StringRes int nameRes) {
      this(id, iconRes, nameRes, false);
    }

    Icon (String id, @DrawableRes int iconRes, @StringRes int nameRes, boolean isStyle) {
      this.id = id;
      this.iconRes = iconRes;
      this.nameRes = nameRes;
      this.isStyle = isStyle;
    }
  }

  public static final Icon[] ICONS = {
    // The ids are the manifest aliases (kept so a chosen icon survives updates); the names are the designs.
    new Icon("Default", R.mipmap.nggram_icon_default, R.string.NggramIconDefault),
    new Icon("Aqua", R.mipmap.nggram_icon_aqua, R.string.NggramIconAqua),
    new Icon("Sunset", R.mipmap.nggram_icon_sunset, R.string.NggramIconSunset),
    new Icon("Mono", R.mipmap.nggram_icon_mono, R.string.NggramIconMono),
    new Icon("Emerald", R.mipmap.nggram_icon_emerald, R.string.NggramIconEmerald),
    new Icon("Gold", R.mipmap.nggram_icon_gold, R.string.NggramIconGold),
    new Icon("Violet", R.mipmap.nggram_icon_violet, R.string.NggramIconViolet),
    new Icon("Rose", R.mipmap.nggram_icon_rose, R.string.NggramIconRose),
    new Icon("Night", R.mipmap.nggram_icon_night, R.string.NggramIconNight),
    new Icon("Light", R.mipmap.nggram_icon_light, R.string.NggramIconLight),
    new Icon("Classic", R.mipmap.app_launcher, R.string.NggramIconClassic),
    new Icon("Neon", R.mipmap.nggram_icon_neon, R.string.NggramIconNeon, true),
    new Icon("Turbo", R.mipmap.nggram_icon_turbo, R.string.NggramIconTurbo, true),
    new Icon("Retro", R.mipmap.nggram_icon_retro, R.string.NggramIconRetro, true),
    new Icon("Pixel", R.mipmap.nggram_icon_pixel, R.string.NggramIconPixel, true),
    new Icon("Origami", R.mipmap.nggram_icon_origami, R.string.NggramIconOrigami, true),
    new Icon("Stardust", R.mipmap.nggram_icon_stardust, R.string.NggramIconStardust, true),
  };

  private static ComponentName componentOf (Context context, Icon icon) {
    // Aliases are declared relative to Telegram X's namespace, the app id is NGgram's.
    String namespace = MainActivity.class.getPackage().getName();
    return new ComponentName(context.getPackageName(), namespace + ".NggramIcon" + icon.id);
  }

  private static boolean isEnabled (Context context, Icon icon) {
    int state = context.getPackageManager().getComponentEnabledSetting(componentOf(context, icon));
    if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
      return icon == ICONS[0]; // as declared in the manifest
    }
    return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
  }

  public static Icon current (Context context) {
    for (Icon icon : ICONS) {
      try {
        if (isEnabled(context, icon)) {
          return icon;
        }
      } catch (Throwable ignored) { }
    }
    return ICONS[0];
  }

  /** Switches the launcher icon. Launchers may take a few seconds and remove home screen shortcuts of the old one. */
  public static void apply (Context context, Icon selected) {
    PackageManager pm = context.getPackageManager();
    // Enable the new one first, so there's never no launcher entry.
    pm.setComponentEnabledSetting(componentOf(context, selected), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
    for (Icon icon : ICONS) {
      if (icon != selected) {
        pm.setComponentEnabledSetting(componentOf(context, icon), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
      }
    }
  }
}
