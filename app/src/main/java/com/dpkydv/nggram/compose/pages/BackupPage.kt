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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.dpkydv.nggram.NggramApp
import com.dpkydv.nggram.NggramBackup
import com.dpkydv.nggram.NggramBackupFile
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R
import org.thunderdog.challegram.tool.UI

/** Backup: export every NGgram setting as text, import it from the clipboard, or reset them all. */
@Composable
fun BackupPage() {
  val host = LocalNggramHost.current
  var lastBackup by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.dpkydv.nggram.NggramCloudBackup.lastBackupText(host.tdlib)) }
  androidx.compose.runtime.DisposableEffect(Unit) {
    val listener = Runnable { lastBackup = com.dpkydv.nggram.NggramCloudBackup.lastBackupText(host.tdlib) }
    com.dpkydv.nggram.NggramCloudBackup.addListener(listener)
    onDispose { com.dpkydv.nggram.NggramCloudBackup.removeListener(listener) }
  }
  SettingsPage(title = str(R.string.NggramBackup)) {
    group {
      link(R.id.btn_nggramExportSettings, s(R.string.NggramExportSettings), s(R.string.NggramExportSettingsSub), icon = R.drawable.baseline_share_24) {
        NggramBackupFile.export() // a .nggram file: a copy in Downloads/NGgram, then the share sheet
      }
      link(R.id.btn_nggramImportSettings, s(R.string.NggramImportSettings), s(R.string.NggramImportSettingsSub), icon = R.drawable.baseline_file_download_24) {
        NggramBackupFile.pickAndImport(host.activity) // Android's file picker, then a confirmation
      }
    }
    description(R.string.NggramBackupInfo)

    // NGgram: the settings in Saved Messages, kept up to date and offered after logging in on a new phone
    header(R.string.NggramCloudBackupHeader)
    group {
      switch(R.id.btn_nggramCloudBackup, s(R.string.NggramCloudBackup), s(R.string.NggramCloudBackupSub), checked = com.dpkydv.nggram.NggramSettings.instance().cloudBackup()) {
        com.dpkydv.nggram.NggramSettings.instance().setCloudBackup(it)
        if (it) {
          com.dpkydv.nggram.NggramCloudBackup.backUp(host.tdlib, true)
        }
      }
      link(R.id.btn_nggramCloudBackupNow, s(R.string.NggramCloudBackupNow), lastBackup, icon = R.drawable.baseline_cloud_24) {
        com.dpkydv.nggram.NggramCloudBackup.backUp(host.tdlib, true)
      }
      link(R.id.btn_nggramCloudRestore, s(R.string.NggramCloudRestoreRow), icon = R.drawable.baseline_cloud_download_24) {
        com.dpkydv.nggram.NggramCloudBackup.restoreLatest(host.tdlib)
      }
    }
    description(R.string.NggramCloudBackupInfo)

    group {
      action(R.id.btn_nggramResetSettings, s(R.string.NggramResetSettings), icon = R.drawable.baseline_delete_24, destructive = true) {
        host.confirm(
          ConfirmSpec(text = s(R.string.NggramResetSettingsConfirm), confirm = s(R.string.NggramResetSettings), destructive = true) {
            NggramBackup.reset()
            UI.post(Runnable { NggramApp.restart(host.activity) }, 300L)
          }
        )
      }
    }
  }
}
