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
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.history.NggramHistoryController
import org.thunderdog.challegram.R

/** Keeping days, 0 = forever (the classic page's choices). */
private val RETENTION_DAYS = listOf(7, 30, 365, 0)

private fun retentionName(days: Int): String =
  if (days == 0) s(R.string.NggramRetentionForever) else s(R.string.NggramRetentionDays, days)

/** History: the deleted and edited messages list, what NGgram keeps, how it shows deleted ones, last seen. */
@Composable
fun HistoryPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramHistory), pinnedHeight = HISTORY_PREVIEW, pinned = { HistoryPreview() }) {
    val settings = NggramSettings.instance()

    group {
      link(R.id.btn_nggramHistoryView, s(R.string.NggramHistoryView), s(R.string.NggramHistoryViewSub), icon = R.drawable.baseline_history_24) {
        host.open(NggramHistoryController(host.activity, host.tdlib))
      }
    }

    header(R.string.NggramHeaderSaving)
    group {
      switch(R.id.btn_nggramHistorySaveDeleted, s(R.string.NggramHistorySaveDeleted), checked = settings.historySaveDeleted()) {
        settings.setHistorySaveDeleted(it)
      }
      val savedReason = NggramSettingDeps.historyRedDeletedReason() // Needs Save deleted messages
      switch(
        R.id.btn_nggramHistorySaveMedia, s(R.string.NggramHistorySaveMedia), s(if (savedReason != 0) savedReason else R.string.NggramHistorySaveMediaSub),
        checked = settings.historySaveMedia(), enabled = savedReason == 0
      ) {
        if (settings.historySaveDeleted()) {
          settings.setHistorySaveMedia(it)
        }
      }
      switch(R.id.btn_nggramHistorySaveEdits, s(R.string.NggramHistorySaveEdits), checked = settings.historySaveEdits()) {
        settings.setHistorySaveEdits(it)
      }
      switch(R.id.btn_nggramKeepViewOnce, s(R.string.NggramKeepViewOnce), s(R.string.NggramKeepViewOnceSub), checked = settings.keepViewOnce()) {
        settings.setKeepViewOnce(it)
      }
      val days = settings.historyRetentionDays()
      value(R.id.btn_nggramHistoryRetention, s(R.string.NggramHistoryRetention), retentionName(days)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramHistoryRetention),
            info = s(R.string.NggramHistoryRetentionInfo),
            options = RETENTION_DAYS.map { retentionName(it) to it },
            selected = days
          ) { picked ->
            settings.setHistoryRetentionDays(picked)
          }
        )
      }
    }
    description(R.string.NggramHistorySettingsInfo)

    header(R.string.NggramHeaderDisplay)
    group {
      // Deleted messages only stay in chats while they are saved.
      val redReason = NggramSettingDeps.historyRedDeletedReason()
      switch(
        R.id.btn_nggramHistoryRedDeleted, s(R.string.NggramHistoryRedDeleted),
        s(if (redReason != 0) redReason else R.string.NggramHistoryRedDeletedSub),
        checked = settings.historyRedDeleted(), enabled = redReason == 0
      ) {
        settings.setHistoryRedDeleted(it)
      }
      switch(
        R.id.btn_nggramHistoryFadeDeleted, s(R.string.NggramHistoryFadeDeleted),
        s(if (redReason != 0) redReason else R.string.NggramHistoryFadeDeletedSub),
        checked = settings.historyFadeDeleted(), enabled = redReason == 0
      ) {
        settings.setHistoryFadeDeleted(it)
      }
    }

    header(R.string.NggramHeaderLastSeen)
    group {
      switch(R.id.btn_nggramSaveLastSeen, s(R.string.NggramSaveLastSeen), s(R.string.NggramSaveLastSeenSub), checked = settings.saveLastSeen()) {
        settings.setSaveLastSeen(it)
      }
    }
    description(R.string.NggramLastSeenInfo)
  }
}
