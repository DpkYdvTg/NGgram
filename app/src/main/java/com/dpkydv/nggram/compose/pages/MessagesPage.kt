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
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.NggramSettingsLinks
import com.dpkydv.nggram.appearance.NggramR5Lists
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Chats and messages: what happens inside a chat, only as pages, on one screen: Gestures; Message box and sending; Chat
 * menus; Groups, channels and profiles; Telegram X's Media, links and camera and its Stickers and emoji; Voice to text;
 * XDrive. The same rows as the classic page.
 */
@Composable
fun MessagesPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramMessages)) {
    val settings = NggramSettings.instance()

    group {
      link(R.id.btn_nggramGestures, s(R.string.NggramHeaderGestures), s(R.string.NggramGesturesSub), icon = R.drawable.baseline_gesture_24) {
        host.openPage(NggramPage.GESTURES)
      }
      link(R.id.btn_nggramMessageBox, s(R.string.NggramMessageBoxPage), s(R.string.NggramMessageBoxPageSub), icon = R.drawable.deproko_baseline_send_24) {
        host.openPage(NggramPage.MESSAGE_BOX)
      }
      link(R.id.btn_nggramChatMenus, s(R.string.NggramChatMenus), s(R.string.NggramChatMenusSub), icon = R.drawable.baseline_more_horiz_24) {
        host.openPage(NggramPage.CHAT_MENUS)
      }
      link(R.id.btn_nggramGroupsProfiles, s(R.string.NggramGroupsProfiles), s(R.string.NggramGroupsProfilesSub), icon = R.drawable.baseline_group_24) {
        host.openPage(NggramPage.GROUPS_PROFILES)
      }
      link(R.id.btn_nggramLinkChatOptions, s(R.string.NggramChatOptions), s(R.string.NggramChatOptionsSub), icon = R.drawable.baseline_image_24) {
        NggramSettingsLinks.open(host.controller, R.id.btn_nggramLinkChatOptions)
      }
      link(
        R.id.btn_nggramLinkStickers, NggramR5Lists.label(R.string.StickersAndEmoji), s(R.string.NggramStickersEmojiSub),
        icon = R.drawable.deproko_baseline_stickers_filled_24
      ) {
        NggramSettingsLinks.open(host.controller, R.id.btn_nggramLinkStickers)
      }
      // Voice to text: which engine turns voice messages into text (Telegram, the phone, Gemini with your key)
      value(R.id.btn_nggramSpeech, s(R.string.NggramSpeechTitle), speechEngineName(settings.speechEngine()), icon = R.drawable.baseline_mic_24) {
        host.openPage(NggramPage.VOICE_TO_TEXT)
      }
      link(R.id.btn_nggramXDrivePage, s(R.string.NggramXDrive), s(R.string.NggramXDrivePageSub), icon = R.drawable.baseline_cloud_24) {
        host.openPage(NggramPage.XDRIVE_SETTINGS)
      }
    }
  }
}
