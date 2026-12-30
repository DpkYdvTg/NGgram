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
import com.dpkydv.nggram.chats.NggramFilters
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.PromptSpec
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.R
import org.thunderdog.challegram.tool.UI

/**
 * Hidden people: senders whose messages NGgram hides in every chat of this account, without blocking them (they are not
 * told). Add one by username here (or from a message's menu), see who is hidden and show someone again with a tap.
 */
@Composable
fun HiddenPeoplePage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramShadowBanned), pinnedHeight = FILTERS_PREVIEW, pinned = { FiltersPreview() }) {
    @Suppress("UNUSED_VARIABLE") val version = host.version // the list again after a change
    val tdlib = host.tdlib
    val ids = NggramFilters.shadowBannedIds(tdlib)
    group {
      action(R.id.btn_nggramShadowBanAdd, s(R.string.NggramShadowBanAdd), s(R.string.NggramShadowBanAddSub), icon = R.drawable.baseline_person_add_24) {
        host.prompt(PromptSpec(title = s(R.string.NggramShadowBanAdd), hint = s(R.string.NggramShadowBanAddHint), confirm = s(R.string.NggramShadowBanHide)) { text ->
          val username = text.trim().substringAfterLast("t.me/").removePrefix("@").trim()
          if (username.isNotEmpty()) {
            tdlib.send(TdApi.SearchPublicChat(username)) { chat, _ ->
              UI.post {
                if (chat == null) {
                  UI.showToast(s(R.string.NggramShadowBanNotFound, username), android.widget.Toast.LENGTH_SHORT)
                } else {
                  val userId = tdlib.chatUserId(chat)
                  val sender: TdApi.MessageSender = if (userId != 0L) TdApi.MessageSenderUser(userId) else TdApi.MessageSenderChat(chat.id)
                  NggramFilters.setShadowBanned(tdlib, sender, true)
                  UI.showToast(s(R.string.NggramShadowBanHidden, chat.title), android.widget.Toast.LENGTH_SHORT)
                  host.changed()
                }
              }
            }
          }
        })
      }
    }
    if (ids.isNotEmpty()) {
      header(R.string.NggramShadowBanList)
      group {
        ids.forEach { id ->
          val name = if (id > 0) tdlib.senderName(TdApi.MessageSenderUser(id), false) else tdlib.chatTitle(id)
          val shown = if (name.isNullOrEmpty()) id.toString() else name
          action(R.id.btn_nggramShadowBanEntry, shown, s(R.string.NggramShadowBanTapToShow), key = "hidden_$id") {
            host.confirm(
              ConfirmSpec(text = s(R.string.NggramShadowBanShowAgain, shown), confirm = s(R.string.NggramShadowBanShow)) {
                val sender: TdApi.MessageSender = if (id > 0) TdApi.MessageSenderUser(id) else TdApi.MessageSenderChat(id)
                NggramFilters.setShadowBanned(tdlib, sender, false)
                host.changed()
              }
            )
          }
        }
      }
      group {
        action(R.id.btn_nggramClearShadowBans, s(R.string.NggramClearShadowBans), destructive = true) {
          host.confirm(
            ConfirmSpec(text = s(R.string.NggramClearShadowBansConfirm), confirm = s(R.string.NggramClearShadowBans), destructive = true) {
              NggramFilters.clearShadowBans(tdlib)
              host.changed()
            }
          )
        }
      }
    }
    description(R.string.NggramShadowBanInfo)
  }
}
