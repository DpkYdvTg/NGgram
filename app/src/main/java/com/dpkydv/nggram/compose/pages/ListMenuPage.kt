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
import com.dpkydv.nggram.chats.NggramListMenu
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/** The menu of a chat in the chat list, a profile's ⋮ menu or the attach sheet's tabs: what it shows and in what order. Holding an option in the menu itself does the same. */
@Composable
fun ListMenuPage(menu: NggramListMenu) {
  SettingsPage(title = str(menu.title), pinnedHeight = if (menu === NggramListMenu.ATTACH) ATTACH_TABS_PREVIEW else MENU_PREVIEW, pinned = { ListMenuPreview(menu) }) {
    // With Short menus off (Appearance) nothing is under More
    val canFold = menu.canFold && NggramSettingDeps.shortMenusReason() == 0

    description(menu.info)
    reorderGroup(
      key = menu.list,
      id = R.id.btn_nggramListMenuItem,
      rows = menu.ordered().map { option ->
        val underMore = canFold && menu.goesUnderMore(option)
        ReorderRow(
          key = option.key, title = s(option.name), icon = menu.iconOf(option), checked = if (menu.canHide) !menu.isHidden(option.key) else null,
          subtitle = if (underMore) s(R.string.NggramMenuUnderMore) else null,
          inMore = if (canFold) underMore else null
        )
      },
      onToggle = { key, shown ->
        menu.setHidden(key, !shown)
      },
      onMore = { key, inMore ->
        menu.setUnderMore(key, inMore)
        if (inMore) {
          menu.setHidden(key, false) // under More is shown: one tap away
        }
      }
    ) { order ->
      NggramReorder.save(menu.list, order)
    }

    group {
      action(R.id.btn_nggramResetOrder, s(R.string.NggramMenuEditReset), icon = R.drawable.baseline_replay_24) {
        menu.reset()
      }
    }
  }
}
