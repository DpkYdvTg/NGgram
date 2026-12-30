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
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.chats.NggramMessageMenu
import com.dpkydv.nggram.chats.NggramReactionBar
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/** Message menu: which options a long press on a message shows, and in what order (Telegram X's and NGgram's mixed). */
@Composable
fun MessageMenuPage() {
  SettingsPage(title = str(R.string.NggramMessageMenu), pinnedHeight = MESSAGE_MENU_PREVIEW, pinned = { MessageMenuPreview() }) {
    val settings = NggramSettings.instance()
    val options = NggramMessageMenu.OPTIONS.associateBy { it.key }
    val keys = NggramMessageMenu.OPTIONS.map { it.key }.toTypedArray()

    // The menu as a popup next to the message (Telegram) or as the sheet
    group {
      switch(
        R.id.btn_nggramMessagePopup, s(R.string.NggramMessagePopup), s(R.string.NggramMessagePopupInfo),
        checked = settings.messagePopup()
      ) {
        settings.setMessagePopup(it)
      }
    }

    // Where the quick reactions go: above the list of options, which can be long.
    // The popup menu always has them above the message, so there the bar is only on or off. On keeps the stored Top
    // or Bottom, which the sheet still follows when the popup is off.
    val popup = settings.messagePopup()
    val reactionBar = settings.reactionBar()
    group {
      buttons(
        R.id.btn_nggramReactionBar, s(R.string.NggramReactionBar),
        if (popup) {
          listOf(
            NggramReactionBar.popupModeName(NggramSettings.REACTION_BAR_TOP) to
              (if (reactionBar != NggramSettings.REACTION_BAR_OFF) reactionBar else NggramSettings.REACTION_BAR_TOP),
            NggramReactionBar.popupModeName(NggramSettings.REACTION_BAR_OFF) to NggramSettings.REACTION_BAR_OFF
          )
        } else {
          listOf(
            NggramSettings.REACTION_BAR_TOP,
            NggramSettings.REACTION_BAR_BOTTOM,
            NggramSettings.REACTION_BAR_OFF
          ).map { NggramReactionBar.modeName(it) to it }
        },
        selected = reactionBar
      ) {
        settings.setReactionBar(it)
      }
    }
    description(if (popup) R.string.NggramReactionBarPopupInfo else R.string.NggramReactionBarInfo)

    // Reply, Share, Pin, Edit and Copy side by side: part of Short menus (Appearance)
    val shortReason = NggramSettingDeps.shortMenusReason()
    group {
      switch(
        R.id.btn_nggramMessageMenuIcons, s(R.string.NggramMessageMenuIcons),
        s(if (shortReason != 0) shortReason else R.string.NggramMessageMenuIconsSub),
        checked = NggramMessageMenu.iconsOn(), enabled = shortReason == 0
      ) {
        NggramMessageMenu.setIconsOn(it)
      }
    }

    description(R.string.NggramMessageMenuInfo)
    reorderGroup(
      key = "messageMenu",
      id = R.id.btn_nggramMenuItem,
      rows = NggramReorder.ordered(NggramReorder.MESSAGE_MENU, keys).filter { NggramMessageMenu.isAvailable(it) }.mapNotNull { key ->
        options[key]?.let { option ->
          // Summarize and Edit history are only added while their setting is on.
          val reason = NggramSettingDeps.messageMenuOptionReason(key)
          val hidden = NggramMessageMenu.isHidden(key)
          // Under More: the option leaves the menu and waits under its More option (More itself can't go there).
          // Report and Restrict are there by default, as in Telegram X; Restrict can't leave it (no toggle).
          // Under a hidden More that the menu leaves out, Report and Restrict go with it: not under More (⋯ off), as
          // in the menu, and the subtitle says why.
          val hiddenWithMore = !hidden && NggramMessageMenu.isHiddenWithMore(key)
          val underMore = !hidden && !hiddenWithMore && NggramMessageMenu.showsUnderMore(key)
          val inMore = if (NggramMessageMenu.canChoosePlace(key)) underMore else null
          // A hidden More still shows while options wait under it (NggramMessageMenu.filter): say so, as the menu does
          val moreKept = key == NggramMessageMenu.KEY_MORE_OPTION && hidden && NggramMessageMenu.hasOptionsUnderMore()
          ReorderRow(
            key = key, title = s(option.name), icon = option.icon(), checked = !hidden,
            enabled = reason == 0,
            subtitle = if (reason != 0) s(reason) else if (underMore) s(R.string.NggramMenuUnderMore)
              else if (hiddenWithMore) s(R.string.NggramMenuHiddenWithMore)
              else if (moreKept) s(R.string.NggramMenuMoreKept) else null,
            inMore = inMore
          )
        }
      },
      onToggle = { key, shown ->
        NggramMessageMenu.setHidden(key, !shown)
        // Shown again where it is by default, under More (Report, Restrict), while More is hidden: More comes back on to
        // reach it, as choosing Under More does on the classic page
        if (shown && NggramMessageMenu.showsUnderMore(key) && NggramMessageMenu.isHidden(NggramMessageMenu.KEY_MORE_OPTION)) {
          NggramMessageMenu.setUnderMore(key, true)
        }
      },
      onMore = { key, inMore ->
        NggramMessageMenu.setUnderMore(key, inMore)
        if (inMore) {
          NggramMessageMenu.setHidden(key, false) // under More is shown: just one tap away
        }
      }
    ) { order ->
      NggramReorder.save(NggramReorder.MESSAGE_MENU, order)
    }

    group {
      action(R.id.btn_nggramResetOrder, s(R.string.NggramResetOrder), icon = R.drawable.baseline_replay_24) {
        NggramReorder.reset(NggramReorder.MESSAGE_MENU)
      }
    }
  }
}
