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

import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.chats.NggramDraftsController
import com.dpkydv.nggram.later.NggramLaterController
import com.dpkydv.nggram.topics.NggramChannelInboxController
import org.thunderdog.challegram.R
import org.thunderdog.challegram.component.base.SettingView
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.data.DoubleTextWrapper
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.ui.ListItem

/**
 * Later (NGgram): each item is a chat row: the chat's avatar, its title, what the item is about on up to two lines (a
 * shimmer while the message's text loads) and at the end its time or a badge chip: Due in tertiaryContainer, Replied in
 * secondaryContainer, Deleted and Unavailable in errorContainer. Headers, the status rows and the Done link keep the
 * generic mapping. A long press opens the M3 menu (the controller).
 */
internal object TgxPagesLater {
  val pages: Map<Class<*>, TgxPageHints> = mapOf(
    NggramLaterController::class.java to Later,
    NggramDraftsController::class.java to Drafts,
    NggramChannelInboxController::class.java to Inbox,
  )

  /** Messages to a channel you run: a chat row per person, with their photo, the last message, its time and what is unread. */
  private object Inbox : TgxPageHints {
    override fun largeSubtitle(c: ViewController<*>): CharSequence = Lang.getString(R.string.NggramInboxSubtitle)

    override fun kind(item: ListItem, view: View): TgxRowKind? = if (item.id == R.id.btn_nggramInboxItem) TgxRowKind.CHAT else null

    override fun leading(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val wrapper = item.data as? DoubleTextWrapper ?: return null
      return { TgxChatAvatar { avatar -> avatar.setWrapper(wrapper) } }
    }

    override fun text(c: ViewController<*>, item: ListItem, view: View): TgxRowText? {
      val page = c as? NggramChannelInboxController ?: return null
      val topic = page.nggramTopicOf(item) ?: return null
      return TgxRowText(page.nggramTitleOf(topic), page.nggramTextOf(topic), subtitleLines = 2)
    }

    override fun trailing(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val page = c as? NggramChannelInboxController ?: return null
      val topic = page.nggramTopicOf(item) ?: return null
      val time = page.nggramTimeOf(topic)
      val unread = page.nggramUnreadOf(topic)
      return {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if (time.isNotEmpty()) TgxTrailingLabel(time)
          if (unread.isNotEmpty()) TgxBadge(unread, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
        }
      }
    }
  }

  /** Drafts and scheduled: a chat row each, the text on up to two lines, when it goes out (or was written) at the end. */
  private object Drafts : TgxPageHints {
    override fun kind(item: ListItem, view: View): TgxRowKind? =
      if (item.id == R.id.btn_nggramDraftsItem && item.data is NggramDraftsController.Row && view is SettingView) TgxRowKind.CHAT else null

    override fun leading(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val row = item.data as? NggramDraftsController.Row ?: return null
      val tdlib = c.tdlib()
      val chatId = row.chatId
      return { TgxChatAvatar { avatar -> avatar.setChat(tdlib, chatId) } }
    }

    override fun text(c: ViewController<*>, item: ListItem, view: View): TgxRowText? {
      val page = c as? NggramDraftsController ?: return null
      val row = item.data as? NggramDraftsController.Row ?: return null
      return TgxRowText(page.nggramTitleOf(row), page.nggramSubtitleOf(row), subtitleLines = 2)
    }

    override fun trailing(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val page = c as? NggramDraftsController ?: return null
      val row = item.data as? NggramDraftsController.Row ?: return null
      val time = page.nggramTrailingOf(row)
      return if (time.isEmpty()) null else ({ TgxTrailingLabel(time) })
    }
  }

  private object Later : TgxPageHints {
    override fun kind(item: ListItem, view: View): TgxRowKind? =
      if (item.id == R.id.btn_nggramLaterItem && item.data is NggramLaterController.Row && view is SettingView) TgxRowKind.CHAT else null

    override fun leading(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val row = item.data as? NggramLaterController.Row ?: return null
      val tdlib = c.tdlib()
      val chatId = row.record.chatId
      return { TgxChatAvatar { avatar -> avatar.setChat(tdlib, chatId) } }
    }

    override fun text(c: ViewController<*>, item: ListItem, view: View): TgxRowText? {
      val page = c as? NggramLaterController ?: return null
      val row = item.data as? NggramLaterController.Row ?: return null
      val loading = page.nggramIsLoading(row)
      return TgxRowText(page.nggramTitleOf(row), page.nggramSubtitleOf(row), subtitleLines = 2, loading = loading)
    }

    override fun trailing(c: ViewController<*>, item: ListItem, view: View): (@Composable () -> Unit)? {
      val page = c as? NggramLaterController ?: return null
      val row = item.data as? NggramLaterController.Row ?: return null
      val badge = page.nggramBadgeOf(row)
      if (badge != NggramLaterController.BADGE_NONE) {
        val label = NggramLaterController.badgeText(badge)
        if (badge == NggramLaterController.BADGE_DUE) {
          return { TgxBadge(label, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) }
        }
        if (badge == NggramLaterController.BADGE_REPLIED) {
          return { TgxBadge(label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer) }
        }
        return { TgxBadge(label, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer) }
      }
      val time = page.nggramTrailingOf(row) ?: return null
      if (time.isEmpty()) {
        return null
      }
      return { TgxTrailingLabel(time) }
    }
  }
}
