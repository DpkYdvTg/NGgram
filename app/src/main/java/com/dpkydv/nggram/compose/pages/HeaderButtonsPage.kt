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

import androidx.compose.runtime.Composable
import com.dpkydv.nggram.chats.NggramHeaderButtonsController
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Header buttons: which buttons the chat list's top row shows next to the folder tabs (the same rows as the classic
 * page). The only switches for the lock and Activity's bell; the ⋮ always stays. The chat list follows at once.
 */
@Composable
fun HeaderButtonsPage() {
  SettingsPage(title = str(R.string.NggramHeaderButtons), pinnedHeight = HEADER_BUTTONS_PREVIEW, pinned = { HeaderButtonsPreview() }) {
    description(R.string.NggramHeaderButtonsInfo)
    group {
      NggramHeaderButtonsController.KEYS.forEachIndexed { index, key ->
        // Activity's bell can't change while Activity is off: the reason replaces the line under the title
        val reason = NggramHeaderButtonsController.reason(key)
        switch(
          R.id.btn_nggramHeaderButton, s(NggramHeaderButtonsController.NAMES[index]),
          subtitle = s(if (reason != 0) reason else NggramHeaderButtonsController.INFOS[index]),
          icon = NggramHeaderButtonsController.ICONS[index],
          checked = NggramHeaderButtonsController.isShown(key), enabled = reason == 0, key = key
        ) {
          NggramHeaderButtonsController.setShown(key, it)
        }
      }
    }
    description(R.string.NggramHeaderMoreNote)
  }
}
