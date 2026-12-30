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
package com.dpkydv.nggram.compose.tgx

import com.dpkydv.nggram.compose.pages.CallsPreview
import com.dpkydv.nggram.compose.pages.CALLS_PREVIEW
import com.dpkydv.nggram.compose.pages.NotificationDeliveryPreview
import com.dpkydv.nggram.compose.pages.NOTIF_DELIVERY_PREVIEW
import com.dpkydv.nggram.compose.pages.NotificationBadgePreview
import com.dpkydv.nggram.compose.pages.NOTIF_BADGE_PREVIEW
import com.dpkydv.nggram.compose.pages.NotificationEventsPreview
import com.dpkydv.nggram.compose.pages.NOTIF_EVENTS_PREVIEW
import com.dpkydv.nggram.compose.pages.NotificationsPreview
import com.dpkydv.nggram.compose.pages.NOTIFICATIONS_PREVIEW
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramMessageDetailsController
import com.dpkydv.nggram.appearance.NggramR5SheetsInfo
import com.dpkydv.nggram.appearance.NggramR6B5Pages
import com.dpkydv.nggram.chats.NggramBookmarks
import com.dpkydv.nggram.chats.NggramBookmarksController
import com.dpkydv.nggram.chats.NggramSavedTopicsController
import com.dpkydv.nggram.compose.ui.tgxIcon
import com.dpkydv.nggram.history.NggramHistory
import com.dpkydv.nggram.history.NggramHistoryController
import org.thunderdog.challegram.R
import org.thunderdog.challegram.component.base.SettingView
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.theme.ColorId
import org.thunderdog.challegram.theme.Theme
import org.thunderdog.challegram.ui.FeatureToggles
import org.thunderdog.challegram.ui.ListItem
import org.thunderdog.challegram.ui.SettingsBugController
import org.thunderdog.challegram.ui.SettingsCacheController
import org.thunderdog.challegram.ui.SettingsLogFilesController
import org.thunderdog.challegram.ui.SettingsNetworkStatsController
import org.thunderdog.challegram.ui.SettingsNotificationController

/**
 * Batch 2 (notifications, storage, debug and NGgram lists): one line per controller, its hints after `to`
 * (TgxPageHints.DEFAULT, or an object overriding kind/trailing/largeTitle). Only this batch edits this file.
 *
 * SettingsBugController is drawn in Compose except as the crash recovery screen (MainActivity), which must not
 * depend on the Compose renderer: that instance declines through TgxPageHints.allow.
 */
internal object TgxPagesBatch2 {
  val pages: Map<Class<*>, TgxPageHints> = mapOf(
    // Overrides the core's DEFAULT line for Notifications.
    SettingsNotificationController::class.java to Notifications,
    SettingsCacheController::class.java to TgxPageHints.DEFAULT,
    // Its counters are inert rows in normal colors (setIgnoreEnabled, then setEnabled(false)): the core draws them so.
    SettingsNetworkStatsController::class.java to TgxPageHints.DEFAULT,
    SettingsLogFilesController::class.java to TgxPageHints.DEFAULT,
    FeatureToggles.Controller::class.java to TgxPageHints.DEFAULT,
    NggramMessageDetailsController::class.java to MessageDetails,
    NggramBookmarksController::class.java to Bookmarks,
    NggramHistoryController::class.java to History,
    NggramSavedTopicsController::class.java to TgxChatRowsHints.INSTANCE,
    SettingsBugController::class.java to Bug,
  )

  /**
   * Bookmarks: each bookmark is a chat row: the chat's avatar, its title, the message's text on up to two lines (a
   * shimmer bar while it loads) and its date at the end. A long press opens the M3 menu (the controller).
   */
  private object Bookmarks : TgxPageHints {
    override fun kind(item: ListItem, view: View): TgxRowKind? =
      if (item.id == R.id.btn_nggramBookmarkItem && item.data is NggramBookmarks.Bookmark && view is SettingView) TgxRowKind.CHAT else null

    override fun leading(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val bookmark = item.data as? NggramBookmarks.Bookmark ?: return null
      val tdlib = c.tdlib()
      return { TgxChatAvatar { avatar -> avatar.setChat(tdlib, bookmark.chatId) } }
    }

    override fun text(c: ViewController<*>, item: ListItem, view: View): TgxRowText? {
      val page = c as? NggramBookmarksController ?: return null
      val bookmark = item.data as? NggramBookmarks.Bookmark ?: return null
      val preview = page.nggramPreviewOf(bookmark)
      return TgxRowText(c.tdlib().chatTitle(bookmark.chatId), preview, subtitleLines = 2, loading = preview == null)
    }

    override fun trailing(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val page = c as? NggramBookmarksController ?: return null
      val bookmark = item.data as? NggramBookmarks.Bookmark ?: return null
      val date = NggramR6B5Pages.shortDate(page.nggramDateOf(bookmark))
      if (date.isEmpty()) {
        return null
      }
      return { TgxTrailingLabel(date) }
    }
  }

  /**
   * History: a chat row has the chat's avatar, its title, "N messages" and the last deletion's date; a message row has
   * its sender's avatar, the sender as the headline, the text on up to two lines and a badge chip at the end:
   * "Deleted" in errorContainer or "Edited 2×" in secondaryContainer. A tap opens the versions sheet (the controller).
   */
  private object History : TgxPageHints {
    override fun kind(item: ListItem, view: View): TgxRowKind? =
      if (item.id == R.id.btn_nggramHistoryMessage && item.data is NggramHistory.Entry && view is SettingView) TgxRowKind.CHAT else null

    override fun leading(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val tdlib = c.tdlib()
      val data = item.data
      if (data is NggramHistory.ChatEntry) {
        val chatId = data.chatId
        return { TgxChatAvatar { avatar -> avatar.setChat(tdlib, chatId) } }
      }
      if (data is NggramHistory.Entry && data.senderId != 0L) {
        val senderId = data.senderId
        return { TgxChatAvatar { avatar -> avatar.setSender(tdlib, senderId) } }
      }
      return null
    }

    override fun text(c: ViewController<*>, item: ListItem, view: View): TgxRowText? {
      val page = c as? NggramHistoryController ?: return null
      val data = item.data
      if (data is NggramHistory.ChatEntry) {
        return TgxRowText(c.tdlib().chatTitle(data.chatId), Lang.plural(R.string.xMessages, data.count.toLong()))
      }
      if (data is NggramHistory.Entry) {
        return TgxRowText(page.nggramHeadlineOf(data), NggramHistoryController.nggramPreviewOf(data), subtitleLines = 2)
      }
      return null
    }

    override fun trailing(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val data = item.data
      if (data is NggramHistory.Entry) {
        if (data.deletedDate != 0) {
          val label = Lang.getString(R.string.NggramR6B5HistoryDeleted)
          return { TgxBadge(label, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer) }
        }
        val label = Lang.getString(R.string.NggramR6B5HistoryEdited, data.edits.size)
        return { TgxBadge(label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) }
      }
      if (data is NggramHistory.ChatEntry && data.lastDeletedDate > 0) {
        val date = NggramR6B5Pages.shortDate(data.lastDeletedDate.toLong())
        return { TgxTrailingLabel(date) }
      }
      return null
    }
  }

  /**
   * Message details: a tap copies (the controller); a 40dp copy icon button at the end does the same. A value of two
   * parts (a title and its ID) is the headline and a supporting line with the row's label, in tabular figures.
   */
  private object MessageDetails : TgxPageHints {
    override fun text(c: ViewController<*>, item: ListItem, view: View): TgxRowText? {
      if (item.id != R.id.btn_nggramDetailsRow || view !is SettingView) {
        return null
      }
      val value = item.data as? String ?: return null
      val split = value.indexOf('\n')
      if (split <= 0) {
        return null // the value, its label under it, as read
      }
      val head = value.substring(0, split)
      val tail = value.substring(split + 1).replace('\n', ' ')
      val label = view.name?.toString().orEmpty()
      return TgxRowText(head, if (label.isEmpty()) tail else "$label · $tail", tabular = true)
    }

    override fun trailing(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      if (item.id != R.id.btn_nggramDetailsRow) {
        return null
      }
      val value = item.data as? String ?: return null
      return { TgxCopyButton(value) }
    }
  }

  /**
   * Notifications: the LED row stays a Compose row with its color as a swatch (the color dot alone would keep the
   * real view, and only from the bind on). It is read on every recomposition of the row, so it follows live changes.
   * Values Telegram X writes in red (notifications blocked by Android, importance "None") are red in the core.
   */
  private object Notifications : TgxPageHints {
    override fun picture(c: ViewController<*>): TgxPicture? = when ((c as? SettingsNotificationController)?.nggramSection()) {
      SettingsNotificationController.Section.DEFAULT -> TgxPicture(NOTIFICATIONS_PREVIEW) { NotificationsPreview() }
      SettingsNotificationController.Section.NGGRAM_EVENTS -> TgxPicture(NOTIF_EVENTS_PREVIEW) { NotificationEventsPreview() }
      SettingsNotificationController.Section.APP_BADGE -> TgxPicture(NOTIF_BADGE_PREVIEW) { NotificationBadgePreview() }
      SettingsNotificationController.Section.NGGRAM_DELIVERY -> TgxPicture(NOTIF_DELIVERY_PREVIEW) { NotificationDeliveryPreview() }
      SettingsNotificationController.Section.CALLS -> TgxPicture(CALLS_PREVIEW) { CallsPreview() }
      else -> null // one chat's, or a kind of chat's
    }

    override fun kind(item: ListItem, view: View): TgxRowKind? {
      val id = item.id
      if ((id == R.id.btn_notifications_led || id == R.id.btn_customChat_led) && view is SettingView &&
        view.toggler == null && view.childCount == 0 && view.iconResource == 0 && !view.hasIcon() &&
        view.drawModifiers.isNullOrEmpty() && !view.hasUnreadCounter()) {
        return TgxRowKind.VALUE
      }
      return null
    }

    override fun trailing(item: ListItem, view: View): (@Composable () -> Unit)? {
      if (view !is SettingView) {
        return null
      }
      val color = view.colorDataId
      if (color != ColorId.NONE) {
        return { TgxColorSwatch(color) }
      }
      return null
    }
  }

  /** Debug and test settings; not the crash recovery screen, which has its own header (the crash's name). */
  private object Bug : TgxPageHints {
    override fun allow(c: ViewController<*>): Boolean = c.customHeaderCell == null
  }
}

/** A row's 40dp copy icon button (48dp target) in the trailing color: copies [value] and confirms in a snackbar. */
@Composable
private fun TgxCopyButton(value: String) {
  IconButton(onClick = { NggramR5SheetsInfo.copy(value) }) {
    Icon(tgxIcon(R.drawable.baseline_content_copy_24), contentDescription = Lang.getString(R.string.NggramR5SheetsCopyValue))
  }
}

/** A Telegram X theme color (LED colors) as a round swatch with a hairline, visible on any tile color. */
@Composable
private fun TgxColorSwatch(colorId: Int) {
  val outline = MaterialTheme.colorScheme.outlineVariant
  Box(
    modifier = Modifier
      .size(20.dp)
      .background(Color(Theme.getColor(colorId)), CircleShape)
      .border(1.dp, outline, CircleShape)
  )
}
