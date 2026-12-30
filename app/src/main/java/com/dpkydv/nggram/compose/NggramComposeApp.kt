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
package com.dpkydv.nggram.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.dpkydv.nggram.compose.theme.NggramM3Theme
import com.dpkydv.nggram.compose.ui.NggramDialogSlot
import org.thunderdog.challegram.core.Lang

/** Root of a Compose page: theme, host, Telegram X's layout direction, the page and its sheet or dialog. */
@Composable
internal fun NggramComposeApp(host: NggramComposeHost) {
  NggramM3Theme(dark = host.isDark, themeVersion = host.themeVersion) {
    val direction = if (host.langVersion >= 0 && Lang.rtl()) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalNggramHost provides host, LocalLayoutDirection provides direction) {
      NggramPageContent(host.page)
      NggramDialogSlot()
    }
  }
}
