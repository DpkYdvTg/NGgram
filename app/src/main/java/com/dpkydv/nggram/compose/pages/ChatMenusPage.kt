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
import com.dpkydv.nggram.NggramComposeBridge
import com.dpkydv.nggram.NggramReorder
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Chats and messages > Chat menus: what the menus of a message, a chat and a profile show, the call button next to a chat's
 * menu, and Telegram's AI tools in them, under a chat with its menu open.
 */
@Composable
fun ChatMenusPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramChatMenus), pinnedHeight = CHAT_MENUS_PREVIEW, pinned = { ChatMenusPreview() }) {
    val settings = NggramSettings.instance()
    // Worked out once per build of the page, not while rows are drawn.
    val hidden = NggramComposeBridge.messageMenuHiddenCount()

    // No header over this group: the rows say what they are.
    group {
      value(
        R.id.btn_nggramMessageMenu, s(R.string.NggramMessageMenu),
        if (hidden > 0) {
          s(R.string.NggramHiddenCount, hidden)
        } else {
          s(if (NggramReorder.hasOrder(NggramReorder.MESSAGE_MENU)) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
        }
      ) {
        host.openPage(NggramPage.MESSAGE_MENU)
      }
      // The chat's ⋮ menu, trimmed the same way
      val chatMenuHidden = com.dpkydv.nggram.chats.NggramChatMenu.hiddenCount()
      value(
        R.id.btn_nggramChatMenu, s(R.string.NggramChatMenu),
        if (chatMenuHidden > 0) {
          s(R.string.NggramHiddenCount, chatMenuHidden)
        } else {
          s(if (NggramReorder.hasOrder(NggramReorder.CHAT_MENU)) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
        }
      ) {
        host.openPage(NggramPage.CHAT_MENU)
      }
      val profileMenuHidden = com.dpkydv.nggram.chats.NggramListMenu.PROFILE.hiddenCount()
      value(
        R.id.btn_nggramProfileMenu, s(com.dpkydv.nggram.chats.NggramListMenu.PROFILE.title),
        if (profileMenuHidden > 0) {
          s(R.string.NggramHiddenCount, profileMenuHidden)
        } else {
          s(if (com.dpkydv.nggram.chats.NggramListMenu.PROFILE.hasOrder()) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
        }
      ) {
        host.openPage(NggramPage.PROFILE_MENU)
      }
      // Next to ⋮, in private chats
      switch(R.id.btn_nggramChatCallButtons, s(R.string.NggramChatCallButtons), s(R.string.NggramChatCallButtonsSub), checked = settings.chatCallButtons()) {
        settings.setChatCallButtons(it)
      }
    }

    header(R.string.NggramHeaderTelegramAi)
    group {
      switch(R.id.btn_nggramAiTools, s(R.string.NggramAiTools), s(R.string.NggramAiToolsSub), checked = settings.aiTools()) {
        settings.setAiTools(it)
      }
    }
    description(R.string.NggramAiToolsInfo)
  }
}
