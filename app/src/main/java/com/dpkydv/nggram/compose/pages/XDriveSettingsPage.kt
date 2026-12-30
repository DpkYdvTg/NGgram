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
import org.thunderdog.challegram.R

/**
 * Chats and messages › XDrive (and XDrive's ⋮ › Settings): Saved Messages as a drive or as the chat, and sorting what is
 * saved. The same rows as the classic page (NggramSettingsController.buildXDrive).
 */
@Composable
fun XDriveSettingsPage() {
  LocalNggramHost.current.version
  SettingsPage(title = str(R.string.NggramXDrive), pinnedHeight = XDRIVE_PREVIEW, pinned = { XDrivePreview() }) {
    val settings = NggramSettings.instance()
    val reason = NggramSettingDeps.xdriveReason()
    group {
      mainSwitch(R.id.btn_nggramXDrive, s(R.string.NggramXDriveUse), s(R.string.NggramXDriveUseSub), checked = settings.xdrive()) {
        settings.setXdrive(it)
      }
    }
    group {
      switch(
        R.id.btn_nggramXDriveOpensChat, s(R.string.NggramXDriveOpensChat), s(if (reason != 0) reason else R.string.NggramXDriveOpensChatInfo),
        checked = settings.xdriveOpensChat(), enabled = reason == 0
      ) {
        settings.setXdriveOpensChat(it)
      }
      switch(
        R.id.btn_nggramXDriveAutoSort, s(R.string.NggramXDriveAutoSort), s(if (reason != 0) reason else R.string.NggramXDriveAutoSortSub),
        checked = settings.xdriveAutoSort(), enabled = reason == 0
      ) {
        settings.setXdriveAutoSort(it)
      }
      switch(
        R.id.btn_nggramXDriveHideSecrets, s(R.string.NggramXDriveHideSecrets), s(if (reason != 0) reason else R.string.NggramXDriveHideSecretsSub),
        checked = settings.xdriveHideSecrets(), enabled = reason == 0
      ) {
        settings.setXdriveHideSecrets(it)
      }
    }
    description(R.string.NggramXDriveInfo)
  }
}
