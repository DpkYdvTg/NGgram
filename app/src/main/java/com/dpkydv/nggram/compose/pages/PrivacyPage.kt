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
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.ghost.NggramGhost
import org.thunderdog.challegram.R

/**
 * Ghost mode (Privacy and Security's row, the main screen's ghost button, the side menu switch and the Quick Settings tile
 * open this page): the master switch, then its parts: reading, typing, online status and sending. Protected chats and this
 * device's own privacy are on Privacy and Security › This device (SettingsPrivacyController), hidden people on Filters.
 */
@Composable
fun PrivacyPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramGhostMode), pinnedHeight = GHOST_PREVIEW, pinned = { GhostPreview() }) {
    val settings = NggramSettings.instance()

    // No header: the switch is called Ghost mode already.
    group {
      mainSwitch(
        R.id.btn_nggramGhostMode, s(R.string.NggramGhostModeToggle), s(R.string.NggramGhostModeSub), R.drawable.baseline_ghost_24,
        checked = settings.isGhostModeEnabled()
      ) {
        ghost(settings) { settings.setGhostModeEnabled(it) }
      }
    }
    description(R.string.NggramGhostModeInfo)

    // Per account (AyuGram): with several accounts, ghost mode can be off for this one
    if (NggramGhost.hasSeveralAccounts()) {
      group {
        switch(
          R.id.btn_nggramGhostThisAccount, s(R.string.NggramGhostThisAccount),
          s(R.string.NggramGhostThisAccountSub, host.tdlib.accountName()),
          checked = NggramGhost.isOnFor(host.tdlib.id())
        ) {
          NggramGhost.setOnFor(host.tdlib.id(), it)
        }
      }
    }

    header(R.string.NggramHeaderReading)
    group {
      switch(R.id.btn_nggramGhostDontRead, s(R.string.NggramGhostDontRead), s(R.string.NggramGhostDontReadSub), checked = settings.ghostDontRead()) {
        ghost(settings) { settings.setGhostDontRead(it) }
      }
      val readReason = NggramSettingDeps.ghostReadReason()
      switch(
        R.id.btn_nggramGhostReadOnSend, s(R.string.NggramGhostReadOnSend), s(if (readReason != 0) readReason else R.string.NggramGhostReadOnSendSub),
        checked = settings.ghostReadOnSend(), enabled = readReason == 0
      ) {
        ghost(settings) { settings.setGhostReadOnSend(it) }
      }
      switch(
        R.id.btn_nggramGhostLocalRead, s(R.string.NggramGhostLocalRead), s(if (readReason != 0) readReason else R.string.NggramGhostLocalReadSub),
        checked = settings.ghostLocalRead(), enabled = readReason == 0
      ) {
        ghost(settings) { settings.setGhostLocalRead(it) }
      }
      switch(R.id.btn_nggramGhostDontReadStories, s(R.string.NggramGhostDontReadStories), s(R.string.NggramGhostDontReadStoriesSub), checked = settings.ghostDontReadStories()) {
        ghost(settings) { settings.setGhostDontReadStories(it) }
      }
      val askReason = NggramSettingDeps.ghostAskStoriesReason()
      switch(
        R.id.btn_nggramGhostAskStories, s(R.string.NggramGhostAskStories), s(if (askReason != 0) askReason else R.string.NggramGhostAskStoriesSub),
        checked = settings.ghostAskStories(), enabled = askReason == 0
      ) {
        settings.setGhostAskStories(it)
      }
    }

    header(R.string.NggramHeaderTyping)
    group {
      switch(R.id.btn_nggramGhostDontType, s(R.string.NggramGhostDontType), s(R.string.NggramGhostDontTypeSub), checked = settings.ghostDontType()) {
        ghost(settings) { settings.setGhostDontType(it) }
      }
      val stickersReason = NggramSettingDeps.ghostTypingForStickersReason()
      switch(
        R.id.btn_nggramGhostTypingForStickers, s(R.string.NggramGhostTypingForStickers), s(if (stickersReason != 0) stickersReason else R.string.NggramGhostTypingForStickersSub),
        checked = settings.ghostTypingForStickers(), enabled = stickersReason == 0
      ) {
        ghost(settings) { settings.setGhostTypingForStickers(it) }
      }
    }

    header(R.string.NggramHeaderOnlineStatus)
    group {
      switch(R.id.btn_nggramGhostOffline, s(R.string.NggramGhostOffline), s(R.string.NggramGhostOfflineSub), checked = settings.ghostOffline()) {
        ghost(settings) { settings.setGhostOffline(it) }
      }
      val scheduleReason = NggramSettingDeps.ghostScheduleSendReason()
      switch(
        R.id.btn_nggramGhostScheduleSend, s(R.string.NggramGhostScheduleSend), s(if (scheduleReason != 0) scheduleReason else R.string.NggramGhostScheduleSendSub),
        checked = settings.ghostScheduleSend(), enabled = scheduleReason == 0
      ) {
        ghost(settings) { settings.setGhostScheduleSend(it) }
      }
    }

    header(R.string.NggramHeaderSending)
    group {
      // Only while not reading, not typing or offline is on.
      val silentReason = NggramSettingDeps.ghostSilentReason()
      switch(
        R.id.btn_nggramGhostSilent, s(R.string.NggramGhostSilent),
        s(if (silentReason != 0) silentReason else R.string.NggramGhostSilentSub),
        checked = settings.ghostSilent(), enabled = silentReason == 0
      ) {
        ghost(settings) { settings.setGhostSilent(it) }
      }
    }

    description(R.string.NggramPrivacyInfo)
  }
}

/** A ghost mode setter: going offline or online is sent right away, as on the classic page. */
private inline fun ghost(settings: NggramSettings, change: () -> Unit) {
  val wasOffline = settings.ghostOffline()
  change()
  if (wasOffline != settings.ghostOffline()) {
    NggramGhost.applyOnlineState()
  }
}
