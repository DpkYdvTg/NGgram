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
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.dpkydv.nggram.compose.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.viewinterop.AndroidView
import com.dpkydv.nggram.NggramComposeBridge
import com.dpkydv.nggram.NggramReorder
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.appearance.NggramChatListViewCard
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.appearance.NggramR5Lists
import com.dpkydv.nggram.chats.NggramChatListMode
import com.dpkydv.nggram.chats.NggramChatLongPress
import com.dpkydv.nggram.chats.NggramChatSwipe
import com.dpkydv.nggram.chats.NggramCommunities
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.LocalNggramHighlight
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.layout.NggramNavToolbar
import org.thunderdog.challegram.R
import org.thunderdog.challegram.telegram.TdlibSettingsManager
import org.thunderdog.challegram.unsorted.Settings

/**
 * Chat list: the view (lines, bigger text, stories, Premium statuses, one row per community), getting around (the bars,
 * the side menu, the header's buttons, the new chat button), the archive and its settings, chat previews, what a long
 * press on a chat does and the order of its actions. Chat folders is a main Settings row of its own.
 */
@Composable
fun ChatListPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramChatList), pinnedHeight = CHAT_LIST_PREVIEW, pinned = { ChatListPreview() }) {
    val settings = NggramSettings.instance()
    val expressive = NggramExpressive.isEnabled()

    // View: how the list looks. One line, two lines or three lines: the tiles pick it at once, the chat list springs to
    // it (the card has no title of its own), then what the rows show.
    header(R.string.NggramHeaderView)
    group {
      custom(CHAT_LIST_VIEW_KEY, R.id.btn_nggramChatListView) { shapes ->
        ChatListViewCardRow(shapes)
      }
      val bigTextEnabled = NggramChatListMode.isBigTextEnabled()
      switch(
        R.id.btn_nggramChatListBigText, s(R.string.NggramChatListBigText),
        s(if (bigTextEnabled) R.string.NggramChatListBigTextSub else R.string.NggramChatListBigTextOff),
        checked = NggramChatListMode.isBigTextChecked(), enabled = bigTextEnabled
      ) {
        NggramChatListMode.setBigText(it)
      }
    }
    description(R.string.NggramChatListViewInfo)
    group {
      // Stories, like official Telegram: a ring around photos with new stories, a tap on the photo plays them
      switch(R.id.btn_nggramShowStories, s(R.string.NggramShowStories), s(R.string.NggramShowStoriesSub), checked = settings.showStories()) {
        settings.setShowStories(it)
      }
      switch(R.id.btn_nggramChatListThumbs, s(R.string.NggramChatListThumbs), s(R.string.NggramChatListThumbsSub), checked = settings.chatListThumbs()) {
        settings.setChatListThumbs(it)
      }
      switch(R.id.btn_nggramHideListEmojiStatus, s(R.string.NggramHideListEmojiStatus), s(R.string.NggramHideListEmojiStatusSub), checked = settings.hideListEmojiStatus()) {
        settings.setHideListEmojiStatus(it)
      }
      switch(R.id.btn_nggramMergeCommunities, s(R.string.NggramMergeCommunities), s(R.string.NggramMergeCommunitiesSub), checked = settings.mergeCommunities()) {
        settings.setMergeCommunities(it)
        NggramCommunities.notifyAllAccounts() // the setting is shared by every account
      }
    }
    // Chat folders is a row of the main Settings page: every folder setting is there

    // Getting around: the bars, the side menu, the buttons above the list and the new chat button
    header(R.string.NggramHeaderNavigation)
    group {
      // The floating navigation bar at the bottom of the chat list on narrow windows; with the rail on too (Appearance ›
      // Large screens and foldables), the rail shows on wide windows and the bar on narrow ones. Expressive design: the M3E
      // floating toolbar, whose page sets it up (its tabs, the photo, the colors); the same id, so settings search still
      // finds it
      if (expressive) {
        link(R.id.btn_nggramBottomNav, s(R.string.NggramBottomNavOption), subtitle = NggramNavToolbar.summary()) {
          host.openPage(NggramPage.NAV_BAR)
        }
      } else {
        // The classic look's bar: the same page, for its switch and its tabs
        link(R.id.btn_nggramBottomNav, s(R.string.NggramBottomNavOption), subtitle = s(if (settings.bottomNav()) R.string.NggramNavBarClassicOn else R.string.NggramBottomNavOptionSub)) {
          host.openPage(NggramPage.NAV_BAR)
        }
      }
      val hiddenItems = NggramComposeBridge.drawerHiddenCount()
      value(
        R.id.btn_nggramSideMenu, s(R.string.NggramSideMenu),
        if (hiddenItems > 0) s(R.string.NggramHiddenCount, hiddenItems) else s(R.string.NggramSideMenuSummary)
      ) {
        host.openPage(NggramPage.SIDE_MENU)
      }
      // The chat list's top row: the lock, ghost mode, Activity's bell and Search (the lock's and the bell's only switches)
      val hiddenButtons = com.dpkydv.nggram.chats.NggramHeaderButtonsController.hiddenCount()
      value(
        R.id.btn_nggramHeaderButtons, s(R.string.NggramHeaderButtons),
        if (hiddenButtons > 0) s(R.string.NggramHiddenCount, hiddenButtons) else s(R.string.NggramAllShown)
      ) {
        host.openPage(NggramPage.HEADER_BUTTONS)
      }
      // New chat button: at the side, with the navigation bar (only while the bar is on) or hidden
      val newChat = NggramSettingDeps.newChatButton()
      value(R.id.btn_nggramHideFab, s(R.string.NggramNavBarFab), s(NggramSettingDeps.newChatButtonName(newChat))) {
        val choices = NggramSettingDeps.newChatButtonChoices().toList()
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramNavBarFab),
            options = choices.map { s(NggramSettingDeps.newChatButtonName(it)) to it },
            selected = newChat,
            subtitles = choices.map { s(NggramSettingDeps.newChatButtonInfo(it)) }
          ) { mode ->
            NggramSettingDeps.setNewChatButton(mode)
            host.activity.nggramTwoPane()?.update() // where the button goes; Hide reaches the chat list by itself
          }
        )
      }
      // Only the status bar text reads it, and Expressive design shows the connection in the app instead: not shown then.
      if (NggramSettingDeps.connectionStatusPositionEnabled()) {
        switch(
          R.id.btn_nggramConnectionStatusStart, s(R.string.NggramConnectionStatusStart), s(R.string.NggramConnectionStatusStartSub),
          checked = settings.connectionStatusAtStart()
        ) {
          settings.setConnectionStatusAtStart(it)
        }
      }
    }

    // Archive: where the archive sits and what stays in it (Telegram X's Archive settings, on Notifications before)
    header(R.string.NggramArchiveHeader)
    group {
      // Telegram X's Hide from Chat List (the archive row's menu), per account: hidden, a pull down on the chat list shows
      // it (Telegram's "Swipe down for archive", NggramArchivePull)
      val hideArchive = host.tdlib.settings().needHideArchive()
      buttons(
        R.id.btn_nggramArchiveMode, s(R.string.NggramArchiveMode),
        listOf(s(R.string.NggramArchivePinned) to false, s(R.string.NggramArchiveHidden) to true),
        selected = hideArchive,
        subtitle = s(if (hideArchive) R.string.NggramArchiveHiddenSub else R.string.NggramArchivePinnedSub)
      ) {
        host.tdlib.settings().setUserPreference(TdlibSettingsManager.PREFERENCE_HIDE_ARCHIVE, it)
      }
      link(R.id.btn_archiveSettings, NggramR5Lists.label(R.string.ArchiveSettings), s(R.string.ArchiveSettingsDesc)) {
        host.open(org.thunderdog.challegram.ui.SettingsArchiveChatListController(host.activity, host.tdlib))
      }
    }

    header(R.string.NggramChats)
    group {
      // Telegram X's (it was on Media, links and camera): previews in every list, and what the next row starts from
      switch(R.id.btn_useHoldToPreview, NggramR5Lists.label(R.string.HoldToPreview), s(R.string.NggramChatPreviewsSub), checked = Settings.instance().needPreviewChatOnHold()) {
        Settings.instance().setNeedPreviewChatsOnHold(it)
      }
      // With Chat previews off, the reason instead
      val longPressReason = NggramSettingDeps.chatLongPressReason()
      buttons(
        R.id.btn_nggramChatLongPress, s(R.string.NggramChatLongPress),
        listOf(
          s(R.string.NggramChatLongPressSelect) to NggramChatLongPress.MODE_SELECT,
          s(R.string.NggramChatLongPressPreview) to NggramChatLongPress.MODE_PREVIEW,
          s(R.string.NggramChatLongPressQuick) to NggramChatLongPress.MODE_QUICK,
          s(R.string.NggramChatLongPressCompact) to NggramChatLongPress.MODE_COMPACT
        ),
        selected = settings.chatLongPress(),
        enabled = longPressReason == 0,
        subtitle = if (longPressReason != 0) s(longPressReason) else null
      ) {
        settings.setChatLongPress(it)
      }
      val swipe = settings.chatSwipe()
      value(R.id.btn_nggramChatSwipe, s(R.string.NggramChatSwipe), NggramChatSwipe.name(swipe)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramChatSwipe),
            info = s(R.string.NggramChatSwipeInfo),
            options = NggramChatSwipe.ACTIONS.map { NggramChatSwipe.name(it) to it },
            selected = swipe
          ) { settings.setChatSwipe(it) }
        )
      }
      value(
        R.id.btn_nggramChatActionsOrder, s(R.string.NggramChatActionsOrder),
        s(if (NggramReorder.hasOrder(NggramReorder.CHAT_ACTIONS)) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
      ) {
        host.openPage(NggramPage.CHAT_ACTIONS)
      }
      val rowMenuHidden = com.dpkydv.nggram.chats.NggramListMenu.ROW.hiddenCount()
      value(
        R.id.btn_nggramRowMenu, s(com.dpkydv.nggram.chats.NggramListMenu.ROW.title),
        if (rowMenuHidden > 0) {
          s(R.string.NggramHiddenCount, rowMenuHidden)
        } else {
          s(if (com.dpkydv.nggram.chats.NggramListMenu.ROW.hasOrder()) R.string.NggramOrderCustom else R.string.NggramOrderDefault)
        }
      ) {
        host.openPage(NggramPage.ROW_MENU)
      }
    }
  }
}

private const val CHAT_LIST_VIEW_KEY = "chatListView"

/**
 * The chat list view card (a native view, NggramChatListViewCard; Telegram X's Themes page has a row that opens this page)
 * in the group's shape, on the group's card color, pulsing to secondaryContainer when settings search points at it
 * (search knows the row by its id alone).
 */
@Composable
private fun ChatListViewCardRow(shapes: ListItemShapes) {
  val host = LocalNggramHost.current
  val cs = MaterialTheme.colorScheme
  val highlight = LocalNggramHighlight.current
  val p = if (highlight != null && highlight.matches(R.id.btn_nggramChatListView, null)) highlight.progress.value else 0f
  val container = if (p > 0f) lerp(cs.surfaceBright, cs.secondaryContainer, p) else cs.surfaceBright
  Box(Modifier.fillMaxWidth().clip(shapes.shape).background(container)) {
    AndroidView(
      factory = { context ->
        NggramChatListViewCard(context).also { card ->
          card.setListener { mode ->
            Settings.instance().setChatListMode(mode)
            host.changed() // the switch below follows
          }
        }
      },
      update = { card ->
        // Read: the card follows a change made elsewhere (the classic popup) and every theme or Pure black change
        host.version
        host.themeVersion
        host.isDark
        card.setMode(Settings.instance().chatListMode, true)
        card.invalidateTiles()
      },
      modifier = Modifier.fillMaxWidth()
    )
  }
}
