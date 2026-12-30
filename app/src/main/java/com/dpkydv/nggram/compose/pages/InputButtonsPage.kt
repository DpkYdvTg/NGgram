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
import com.dpkydv.nggram.chats.NggramInputButtonsController
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/** Message box buttons: which buttons the message box shows. Open chats update at once. */
@Composable
fun InputButtonsPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramInputButtons), pinnedHeight = INPUT_BUTTONS_PREVIEW, pinned = { InputButtonsPreview() }) {
    val settings = NggramSettings.instance()

    description(R.string.NggramInputButtonsInfo)
    group {
      NggramInputButtonsController.KEYS.forEachIndexed { index, key ->
        switch(
          R.id.btn_nggramInputButton, s(NggramInputButtonsController.NAMES[index]),
          icon = NggramInputButtonsController.ICONS[index], checked = !settings.inputButtonHidden(key), key = key
        ) {
          settings.setInputButtonHidden(key, !it)
        }
      }
    }
    // The note is about the buttons above (commands, camera, scheduled), so it stays under them
    description(R.string.NggramInputButtonsNote)
    group {
      switch(
        R.id.btn_nggramInputAttachTyping, s(R.string.NggramInputAttachTyping), subtitle = s(R.string.NggramInputAttachTypingInfo),
        icon = R.drawable.deproko_baseline_attach_26, checked = settings.inputAttachWhileTyping()
      ) {
        settings.setInputAttachWhileTyping(it)
      }
      switch(
        R.id.btn_nggramQuickResults, s(R.string.NggramQuickResults), subtitle = s(R.string.NggramQuickResultsInfo),
        icon = R.drawable.baseline_auto_awesome_24, checked = settings.quickResults()
      ) {
        settings.setQuickResults(it)
      }
      link(R.id.btn_nggramQuickResultsHelp, s(R.string.NggramQuickHelp), s(R.string.NggramQuickHelpSub), icon = R.drawable.baseline_help_24) {
        host.openPage(NggramPage.QUICK_RESULTS)
      }
      switch(
        R.id.btn_nggramHoldQuickSend, s(R.string.NggramHoldQuickSend), subtitle = s(R.string.NggramHoldQuickSendInfo),
        icon = R.drawable.baseline_gesture_24, checked = settings.holdQuickSend()
      ) {
        settings.setHoldQuickSend(it)
      }
    }
    header(R.string.NggramComposerSize)
    group {
      val size = settings.composerSize()
      radio(R.id.btn_nggramComposerSizeCompact, s(R.string.NggramComposerSizeCompact), selected = size == NggramSettings.COMPOSER_COMPACT) {
        settings.setComposerSize(NggramSettings.COMPOSER_COMPACT)
      }
      radio(R.id.btn_nggramComposerSizeComfortable, s(R.string.NggramComposerSizeComfortable), selected = size == NggramSettings.COMPOSER_COMFORTABLE) {
        settings.setComposerSize(NggramSettings.COMPOSER_COMFORTABLE)
      }
      radio(R.id.btn_nggramComposerSizeLarge, s(R.string.NggramComposerSizeLarge), selected = size == NggramSettings.COMPOSER_LARGE) {
        settings.setComposerSize(NggramSettings.COMPOSER_LARGE)
      }
    }
    description(R.string.NggramComposerSizeInfo)
  }
}
