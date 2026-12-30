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
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.chats.NggramChatMenu
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/** Chat menu: what a chat's ⋮ menu shows, the icons at its top, what waits under More, and in what order. */
@Composable
fun ChatMenuPage() {
  SettingsPage(title = str(R.string.NggramChatMenu), pinnedHeight = MENU_PREVIEW, pinned = { ChatMenuPreview() }) {
    val options = NggramChatMenu.OPTIONS.associateBy { it.key }
    // With Short menus off (Appearance) there are no icons and nothing is under More
    val shortReason = NggramSettingDeps.shortMenusReason()

    group {
      switch(R.id.btn_nggramChatMenuIcons, s(R.string.NggramChatMenuIcons), s(if (shortReason != 0) shortReason else R.string.NggramChatMenuIconsSub), checked = NggramChatMenu.iconsOn(), enabled = shortReason == 0) {
        NggramChatMenu.setIconsOn(it)
      }
    }
    description(R.string.NggramChatMenuInfo)
    reorderGroup(
      key = "chatMenu",
      id = R.id.btn_nggramChatMenuItem,
      rows = NggramReorder.ordered(NggramReorder.CHAT_MENU, NggramChatMenu.defaultKeys()).filter { NggramChatMenu.isAvailable(it) }.mapNotNull { key ->
        options[key]?.let { option ->
          val hidden = NggramChatMenu.isHidden(key)
          val underMore = NggramChatMenu.isUnderMore(key)
          ReorderRow(
            key = key, title = s(option.name), icon = option.icon, checked = !hidden,
            subtitle = if (underMore) s(R.string.NggramMenuUnderMore) else null,
            inMore = if (shortReason == 0) underMore else null
          )
        }
      },
      onToggle = { key, shown ->
        NggramChatMenu.setHidden(key, !shown)
      },
      onMore = { key, inMore ->
        NggramChatMenu.setUnderMore(key, inMore)
        if (inMore) {
          NggramChatMenu.setHidden(key, false) // under More… is shown: one tap away
        }
      }
    ) { order ->
      NggramReorder.save(NggramReorder.CHAT_MENU, order)
    }

    group {
      action(R.id.btn_nggramResetOrder, s(R.string.NggramResetOrder), icon = R.drawable.baseline_replay_24) {
        NggramReorder.reset(NggramReorder.CHAT_MENU)
      }
    }
  }
}
