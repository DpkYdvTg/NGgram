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
import com.dpkydv.nggram.chats.NggramChatActionsController
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Chat actions: the order of the actions a long press on a chat shows, in the chat preview's bar and in the quick
 * actions pill. No switches: a chat shows the actions it has.
 */
@Composable
fun ChatActionsPage() {
  SettingsPage(title = str(R.string.NggramChatActionsOrder), pinnedHeight = MENU_PREVIEW, pinned = { ChatActionsPreview() }) {
    val keys = NggramChatActionsController.KEYS

    description(R.string.NggramChatActionsOrderInfo)
    reorderGroup(
      key = "chatActions",
      id = R.id.btn_nggramChatAction,
      rows = NggramReorder.ordered(NggramReorder.CHAT_ACTIONS, keys).mapNotNull { key ->
        val index = keys.indexOf(key)
        if (index < 0) {
          null
        } else {
          ReorderRow(key = key, title = s(NggramChatActionsController.NAMES[index]), icon = NggramChatActionsController.ICONS[index])
        }
      }
    ) { order ->
      NggramReorder.save(NggramReorder.CHAT_ACTIONS, order)
    }

    group {
      action(R.id.btn_nggramResetOrder, s(R.string.NggramResetOrder), icon = R.drawable.baseline_replay_24) {
        NggramReorder.reset(NggramReorder.CHAT_ACTIONS)
      }
    }
  }
}
