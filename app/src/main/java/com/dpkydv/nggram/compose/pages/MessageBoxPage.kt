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

import android.text.Spanned
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import com.dpkydv.nggram.NggramReorder
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.appearance.NggramR5Lists
import com.dpkydv.nggram.chats.NggramForwardOptions
import com.dpkydv.nggram.chats.NggramInputButtonsController
import com.dpkydv.nggram.chats.NggramUndoSend
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.tgx.TgxSpans
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.layout.NggramKeyboard
import org.thunderdog.challegram.R
import org.thunderdog.challegram.unsorted.Settings

/**
 * Chats and messages > Message box and sending: the message box's buttons and what typing does, then how messages are
 * sent, then Undo send. The same rows as the classic page (NggramSettingsController.buildMessageBox).
 */
@Composable
fun MessageBoxPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramMessageBoxPage), pinnedHeight = MESSAGE_BOX_PREVIEW, pinned = { MessageBoxPreview() }) {
    val settings = NggramSettings.instance()

    header(R.string.NggramMessageBox)
    group {
      val hiddenButtons = NggramInputButtonsController.hiddenCount()
      value(
        R.id.btn_nggramInputButtons, s(R.string.NggramInputButtons),
        if (hiddenButtons > 0) s(R.string.NggramHiddenCount, hiddenButtons) else s(R.string.NggramAllShown)
      ) {
        host.openPage(NggramPage.INPUT_BUTTONS)
      }
      value(
        R.id.btn_nggramAttachTabs, s(R.string.NggramAttachTabs),
        s(if (com.dpkydv.nggram.chats.NggramListMenu.ATTACH.hasOrder()) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
      ) {
        host.openPage(NggramPage.ATTACH_TABS)
      }
      // Changes the voice and video button, which the buttons above can hide.
      val recordReason = NggramSettingDeps.tapToRecordReason()
      switch(
        R.id.btn_nggramTapToRecord, s(R.string.NggramTapToRecord),
        s(if (recordReason != 0) recordReason else R.string.NggramTapToRecordSub),
        checked = settings.tapToRecord(), enabled = recordReason == 0
      ) {
        settings.setTapToRecord(it)
      }
    }
    description(R.string.NggramTapToRecordInfo)
    group {
      // Enter to send, the only Enter control: Telegram X's Send with Enter is hidden, its old value carried over once
      // (NggramKeyboard.enterToSend). Auto sends when a hardware keyboard is attached.
      val enterToSend = NggramKeyboard.enterToSend()
      value(R.id.btn_nggramEnterToSend, s(R.string.NggramEnterToSend), NggramKeyboard.enterToSendName(enterToSend)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramEnterToSend),
            options = listOf(NggramSettings.ENTER_TO_SEND_AUTO, NggramSettings.ENTER_TO_SEND_ON, NggramSettings.ENTER_TO_SEND_OFF)
              .map { NggramKeyboard.enterToSendName(it) to it },
            selected = enterToSend
          ) { picked ->
            settings.setEnterToSend(picked)
          }
        )
      }
    }
    description(R.string.NggramEnterToSendInfo)
    group {
      switch(R.id.btn_nggramWordEmoji, s(R.string.NggramWordEmoji), s(R.string.NggramWordEmojiSub), checked = settings.wordEmoji()) {
        settings.setWordEmoji(it)
      }
      switch(R.id.btn_nggramMentionComma, s(R.string.NggramMentionComma), s(R.string.NggramMentionCommaSub), checked = settings.mentionComma()) {
        settings.setMentionComma(it)
      }
      // Swipe between emoji categories: a sideways swipe on the emoji panel's grid jumps a category (NggramEmojiCategorySwipe)
      switch(R.id.btn_nggramEmojiCategorySwipe, s(R.string.NggramEmojiCategorySwipe), s(R.string.NggramEmojiCategorySwipeSub), checked = settings.emojiCategorySwipe()) {
        settings.setEmojiCategorySwipe(it)
      }
      // Telegram X's two switches for typing (they were on Media, links and camera)
      switch(R.id.btn_hideChatKeyboard, NggramR5Lists.label(R.string.HideChatKeyboard), checked = Settings.instance().needHideChatKeyboardOnScroll()) {
        Settings.instance().setNeedHideChatKeyboardOnScroll(it)
      }
      switch(R.id.btn_markdown, NggramR5Lists.label(R.string.EditMarkdown), checked = Settings.instance().getNewSetting(Settings.SETTING_FLAG_EDIT_MARKDOWN)) {
        Settings.instance().setNewSetting(Settings.SETTING_FLAG_EDIT_MARKDOWN, it)
      }
    }
    val markdownHint = com.dpkydv.nggram.NggramUi.markdownHint(host.controller)
    description(if (markdownHint is Spanned) TgxSpans.styled(markdownHint) else AnnotatedString(markdownHint.toString()), "editMarkdown")

    header(R.string.NggramHeaderSending)
    group {
      switch(R.id.btn_nggramPhotosHd, s(R.string.NggramPhotosHd), s(R.string.NggramPhotosHdSub), checked = settings.photosHd()) {
        settings.setPhotosHd(it)
      }
      // Off: a video without sound is sent as a video (official Telegram); on: as a GIF when short (Telegram X)
      switch(R.id.btn_nggramSilentVideoGif, s(R.string.NggramSilentVideoGif), s(R.string.NggramSilentVideoGifSub), checked = settings.silentVideosAsGifs()) {
        settings.setSilentVideosAsGifs(it)
      }
      // Telegram X's: send several photos and videos as an album, or not, as last time (it was on Media, links and camera)
      switch(R.id.btn_mosaic, NggramR5Lists.label(R.string.RememberAlbumSetting), checked = Settings.instance().rememberAlbumSetting()) {
        Settings.instance().setRememberAlbumSetting(it)
      }
      switch(R.id.btn_nggramNoLinkPreviews, s(R.string.NggramNoLinkPreviews), s(R.string.NggramNoLinkPreviewsSub), checked = settings.noLinkPreviews()) {
        settings.setNoLinkPreviews(it)
      }
      switch(R.id.btn_nggramStayOnSend, s(R.string.NggramStayOnSend), s(R.string.NggramStayOnSendSub), checked = settings.stayOnSend()) {
        settings.setStayOnSend(it)
      }
    }

    // No header: the first row is called Undo send
    group {
      // Undo send: how long a message waits; voice and video messages only wait while it is on.
      val delay = settings.undoSendSeconds()
      value(R.id.btn_nggramUndoSend, s(R.string.NggramUndoSend), NggramUndoSend.delayName(delay)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramUndoSend),
            info = s(R.string.NggramUndoSendChoiceInfo),
            options = NggramSettings.UNDO_SEND_SECONDS.map { NggramUndoSend.delayName(it) to it },
            selected = delay
          ) { picked ->
            settings.setUndoSendSeconds(picked)
          }
        )
      }
      // Faded bubbles in the chat, and only the newest waiting: only read while Undo send is on.
      val optionsReason = NggramSettingDeps.undoSendOptionsReason()
      switch(
        R.id.btn_nggramUndoSendBubbles, s(R.string.NggramUndoSendBubbles),
        s(if (optionsReason != 0) optionsReason else R.string.NggramUndoSendBubblesSub),
        checked = settings.undoSendBubbles(), enabled = optionsReason == 0
      ) {
        settings.setUndoSendBubbles(it)
      }
      switch(
        R.id.btn_nggramUndoSendNewest, s(R.string.NggramUndoSendNewest),
        s(if (optionsReason != 0) optionsReason else R.string.NggramUndoSendNewestSub),
        checked = settings.undoSendNewestOnly(), enabled = optionsReason == 0
      ) {
        settings.setUndoSendNewestOnly(it)
      }
      val voiceReason = NggramSettingDeps.undoSendVoiceReason()
      switch(
        R.id.btn_nggramUndoSendVoice, s(R.string.NggramUndoSendVoice),
        s(if (voiceReason != 0) voiceReason else R.string.NggramUndoSendVoiceSub),
        checked = settings.undoSendVoice(), enabled = voiceReason == 0
      ) {
        settings.setUndoSendVoice(it)
      }
    }
    description(R.string.NggramUndoSendInfo)

    header(R.string.NggramHeaderForwardDelete)
    group {
      // Sender in forwards: whether the forward sheet starts with Show sender or Hide sender, or as the last forward did
      val forwardSender = settings.forwardSender()
      value(R.id.btn_nggramForwardSender, s(R.string.NggramFwdSetting), NggramForwardOptions.defaultName(forwardSender)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramFwdSetting),
            info = s(R.string.NggramFwdSettingInfo),
            options = NggramForwardOptions.DEFAULTS.map { NggramForwardOptions.defaultName(it) to it },
            selected = forwardSender
          ) { picked ->
            settings.setForwardSender(picked)
          }
        )
      }
      // What holding Send shows in the share sheet, in the user's order
      value(
        R.id.btn_nggramShareOptions, s(R.string.NggramShareOptions),
        s(if (NggramReorder.hasOrder(NggramReorder.SHARE_OPTIONS)) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
      ) {
        host.openPage(NggramPage.SHARE_OPTIONS)
      }
      switch(
        R.id.btn_nggramDeleteForEveryone, s(R.string.NggramDeleteForEveryone), s(R.string.NggramCheckedByDefault),
        checked = settings.deleteForEveryoneByDefault()
      ) {
        settings.setDeleteForEveryoneByDefault(it)
      }
    }
  }
}
