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
package com.dpkydv.nggram.chats;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.theme.ThemeDelegate;

import java.util.function.IntConsumer;

/**
 * NGgram: repeating scheduled messages (Telegram Premium). A scheduled message can come back after a period; Telegram
 * accepts only these periods (MessageSchedulingStateSendAtDate.repeatPeriod, in seconds).
 */
public final class NggramRepeat {
  private NggramRepeat () { }

  private static final int DAY = 24 * 60 * 60;

  public static final int[] PERIODS = {DAY, 7 * DAY, 14 * DAY, 30 * DAY, 91 * DAY, 182 * DAY, 365 * DAY};

  private static final int[] IDS = {
    R.id.btn_nggramRepeatDaily, R.id.btn_nggramRepeatWeekly, R.id.btn_nggramRepeatBiweekly, R.id.btn_nggramRepeatMonthly,
    R.id.btn_nggramRepeat3Months, R.id.btn_nggramRepeat6Months, R.id.btn_nggramRepeatYearly
  };

  private static final int[] NAMES = {
    R.string.NggramRepeatDaily, R.string.NggramRepeatWeekly, R.string.NggramRepeatBiweekly, R.string.NggramRepeatMonthly,
    R.string.NggramRepeat3Months, R.string.NggramRepeat6Months, R.string.NggramRepeatYearly
  };

  /** "Every week" and the like for a repeat period, or null when the message doesn't repeat. */
  public static @Nullable String name (int repeatPeriod) {
    if (repeatPeriod <= 0) {
      return null;
    }
    for (int i = 0; i < PERIODS.length; i++) {
      if (PERIODS[i] == repeatPeriod) {
        return Lang.getString(NAMES[i]);
      }
    }
    // A period only a test server uses (1 or 5 minutes), or one Telegram adds later
    return Lang.getString(R.string.NggramRepeatEvery, Lang.getDuration(repeatPeriod));
  }

  /** The periods Telegram allows, as a sheet; the chosen one in seconds. */
  public static void pick (ViewController<?> context, @Nullable ThemeDelegate forcedTheme, IntConsumer onPicked) {
    final String[] titles = new String[NAMES.length];
    final int[] icons = new int[NAMES.length];
    for (int i = 0; i < NAMES.length; i++) {
      titles[i] = Lang.getString(NAMES[i]);
      icons[i] = R.drawable.baseline_repeat_24;
    }
    context.showOptions(Lang.getString(R.string.NggramRepeatTitle), IDS, titles, null, icons, (v, optionId) -> {
      for (int i = 0; i < IDS.length; i++) {
        if (IDS[i] == optionId) {
          onPicked.accept(PERIODS[i]);
          break;
        }
      }
      return true;
    }, forcedTheme);
  }
}
