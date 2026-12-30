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
import com.dpkydv.nggram.NggramReorder
import com.dpkydv.nggram.chats.NggramShareOptionsController
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Share sheet options: the order of the options holding Send shows in the share sheet. No switches: the sheet shows
 * the options the picked chats have.
 */
@Composable
fun ShareOptionsPage() {
  SettingsPage(title = str(R.string.NggramShareOptions), pinnedHeight = MENU_PREVIEW, pinned = { ShareOptionsPreview() }) {
    val keys = NggramShareOptionsController.KEYS

    description(R.string.NggramShareOptionsInfo)
    reorderGroup(
      key = "shareOptions",
      id = R.id.btn_nggramShareOption,
      rows = NggramReorder.ordered(NggramReorder.SHARE_OPTIONS, keys).mapNotNull { key ->
        val index = keys.indexOf(key)
        if (index < 0) {
          null
        } else {
          ReorderRow(key = key, title = s(NggramShareOptionsController.NAMES[index]), icon = NggramShareOptionsController.ICONS[index])
        }
      }
    ) { order ->
      NggramReorder.save(NggramReorder.SHARE_OPTIONS, order)
    }

    group {
      action(R.id.btn_nggramResetOrder, s(R.string.NggramResetOrder), icon = R.drawable.baseline_replay_24) {
        NggramReorder.reset(NggramReorder.SHARE_OPTIONS)
      }
    }
  }
}
