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
import com.dpkydv.nggram.alerts.NggramKeywordAlerts
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.PromptSpec
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Notifications and sounds › Keyword alerts: words that notify in muted chats too (com.dpkydv.nggram.alerts). The same
 * rows as the classic page.
 */
@Composable
fun KeywordAlertsPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramKeywords), pinnedHeight = KEYWORDS_PREVIEW, pinned = { KeywordAlertsPreview() }) {
    val settings = NggramSettings.instance()
    val reason = NggramSettingDeps.keywordReason()
    group {
      mainSwitch(R.id.btn_nggramKeywordAlerts, s(R.string.NggramKeywordsUse), s(R.string.NggramKeywordsUseSub), checked = settings.keywordAlerts()) {
        settings.setKeywordAlerts(it)
      }
    }

    header(R.string.NggramKeywordsWords)
    group {
      action(R.id.btn_nggramKeywordAdd, s(R.string.NggramKeywordsAdd), icon = R.drawable.baseline_add_24) {
        host.prompt(
          PromptSpec(title = s(R.string.NggramKeywordsAdd), hint = s(R.string.NggramKeywordsHint), confirm = s(R.string.Save)) { text ->
            settings.addKeyword(text)
          }
        )
      }
      for (word in settings.keywords()) {
        // The user's own words: one row each, tap to remove
        action(R.id.btn_nggramKeyword, word, key = word) {
          host.confirm(
            ConfirmSpec(text = word, confirm = s(R.string.NggramKeywordsRemove), destructive = true) {
              settings.removeKeyword(word)
            }
          )
        }
      }
    }
    description(R.string.NggramKeywordsWordsInfo)

    group {
      switch(
        R.id.btn_nggramKeywordChannels, s(R.string.NggramKeywordsChannels), s(if (reason != 0) reason else R.string.NggramKeywordsChannelsSub),
        checked = settings.keywordChannels(), enabled = reason == 0
      ) {
        settings.setKeywordChannels(it)
      }
      link(R.id.btn_nggramKeywordSound, s(R.string.NggramKeywordsSound), s(R.string.NggramKeywordsSoundSub)) {
        NggramKeywordAlerts.openSoundSettings(host.activity)
      }
    }
    description(R.string.NggramKeywordsInfo)
  }
}
