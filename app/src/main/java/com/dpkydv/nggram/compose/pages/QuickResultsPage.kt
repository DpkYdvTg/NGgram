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
package com.dpkydv.nggram.compose.pages

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import com.dpkydv.nggram.chats.NggramQuickResults
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Message box buttons › What you can type: everything Quick results answers, each with an example. The answers come from
 * NggramQuickResults itself, so the page can't promise what doesn't work; currencies have none here (they need the rates,
 * and looking at this page downloads nothing). The same page in both designs.
 */
@Composable
fun QuickResultsPage() {
  val is24Hour = DateFormat.is24HourFormat(LocalNggramHost.current.activity)
  fun answer(example: String): String? = NggramQuickResults.compute(example, is24Hour, null)?.display

  SettingsPage(title = str(R.string.NggramQuickHelp)) {
    description(R.string.NggramQuickHelpInfo)

    header(R.string.NggramQuickHelpSums)
    group {
      for (example in SUMS) {
        info(0, example, answer(example), key = example)
      }
      info(0, "=sqrt(16)", s(R.string.NggramQuickHelpFunctions, answer("=sqrt(16)") ?: ""), key = "functions")
    }
    description(R.string.NggramQuickHelpSumsInfo)

    header(R.string.NggramQuickHelpUnits)
    group {
      for ((example, units) in UNITS) {
        info(0, example, listOfNotNull(answer(example), s(units)).joinToString("\n"), key = example)
      }
    }
    description(R.string.NggramQuickHelpUnitsInfo)

    header(R.string.NggramQuickHelpCurrency)
    group {
      for ((example, about) in CURRENCIES) {
        info(0, example, s(about), key = example)
      }
    }
    description(R.string.NggramQuickHelpCurrencyInfo)

    header(R.string.NggramQuickHelpTime)
    group {
      for (example in TIMES) {
        info(0, example, answer(example), key = example)
      }
    }
    description(R.string.NggramQuickHelpTimeInfo)
  }
}

// What is typed is the same in every language, so these are not strings to translate

private val SUMS = listOf("=12*7+3", "12*7=", "=12x7", "=100/8", "=(2+3)*4", "=2^10", "=2³+1", "=15% of 80", "=200+10%", "=17 mod 5", "=5!", "=0xff+1")

private class Example(val text: String, @StringRes val about: Int) {
  operator fun component1() = text
  operator fun component2() = about
}

private val UNITS = listOf(
  Example("5 km in miles", R.string.NggramQuickHelpLength),
  Example("70 kg to lb", R.string.NggramQuickHelpWeight),
  Example("30 c to f", R.string.NggramQuickHelpTemperature),
  Example("2 cups in ml", R.string.NggramQuickHelpVolume),
  Example("5 gb in mb", R.string.NggramQuickHelpData),
  Example("100 km/h in mph", R.string.NggramQuickHelpSpeed),
  Example("90 min in hours", R.string.NggramQuickHelpDuration),
  Example("255 in hex", R.string.NggramQuickHelpBases)
)

private val CURRENCIES = listOf(
  Example("100 usd in eur", R.string.NggramQuickHelpCodes),
  Example("$20 in euro", R.string.NggramQuickHelpSigns),
  Example("50 riyals to rupees", R.string.NggramQuickHelpNames)
)

private val TIMES = listOf("time in Tokyo", "time in New York", "time in Pakistan", "time in UTC")
