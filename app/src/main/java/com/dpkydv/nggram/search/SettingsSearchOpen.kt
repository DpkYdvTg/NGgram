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
package com.dpkydv.nggram.search

import android.util.Log
import com.dpkydv.nggram.NggramComposeBridge
import com.dpkydv.nggram.NggramSearchHit
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.compose.NggramComposeController
import com.dpkydv.nggram.compose.NggramPage
import org.thunderdog.challegram.R
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.ui.SettingsController

/**
 * Opens a settings search result from the search page: the Telegram X page or NGgram page that holds it, in the search
 * page's own stack (the right pane with two panes), then points at the row. A result never changes a setting itself;
 * destructive and outbound rows are only pointed at.
 */
object SettingsSearchOpen {
  private const val TAG = "NGgram"

  /** How long a page may take to show (a slow page, a TDLib answer). */
  private const val SHOW_TIMEOUT_MS = 10_000L

  /** The passcode lock first: the user may take a while to unlock. */
  private const val GATE_TIMEOUT_MS = 60_000L

  /** [record]: keep it in the recent searches (not for the "Go to" pages). */
  @JvmStatic
  @JvmOverloads
  fun open(from: ViewController<*>, entry: SearchEntry, record: Boolean = true) {
    if (from.isDestroyed) {
      return
    }
    if (record) {
      NggramSettings.instance().addSearchRecent(entry.key)
    }
    try {
      when (val target = entry.target) {
        is SearchTarget.Tgx -> openTgx(from, target.row)
        is SearchTarget.Nggram -> openNggram(from, target.hit, entry.key)
      }
    } catch (t: Throwable) {
      NggramSearchHighlight.cancel()
      Log.e(TAG, "settings search: cannot open ${entry.key}", t)
    }
  }

  @JvmStatic
  fun open(from: ViewController<*>, hit: SearchHit) = open(from, hit.entry, true)

  // Telegram X

  private fun openTgx(from: ViewController<*>, row: TgxRow) {
    val ctx = OpenCtx(from)
    val custom = row.open
    if (custom != null) {
      handle(ctx, custom(ctx), row.page, row.row, row.key, row.soft)
      return
    }
    val target = row.target
    if (target != null) {
      openPage(ctx, target, null, row.key, false)
    } else {
      openPage(ctx, row.page, row.row, row.key, row.soft)
    }
  }

  private fun openPage(ctx: OpenCtx, page: TgxPage, pulse: RowRef?, key: String, soft: Boolean) {
    handle(ctx, page.open(ctx), page, pulse, key, soft)
  }

  private fun handle(ctx: OpenCtx, opened: Opened, page: TgxPage, pulse: RowRef?, key: String, soft: Boolean) {
    when (opened) {
      is Opened.Push -> {
        val c = opened.c
        if (pulse != null) {
          NggramSearchHighlight.expect({ it === c }, pulse, key, soft, SHOW_TIMEOUT_MS)
        }
        if (!ctx.from.navigateTo(c)) {
          NggramSearchHighlight.cancel()
        }
      }
      is Opened.Gated -> {
        if (pulse != null) {
          NggramSearchHighlight.expect(opened.match, pulse, key, soft, GATE_TIMEOUT_MS)
        }
        opened.start()
      }
      is Opened.Parent -> {
        // The page can't open from here: its parent, pointing at the row that opens it
        val parent = page.parent ?: return
        openPage(ctx, parent, page.parentRow, key, false)
      }
      is Opened.MainSettings -> openMainSettings(ctx, pulse, key, soft)
      is Opened.SettingsRow -> openMainSettings(ctx, opened.row, key, false)
      is Opened.Done -> Unit
    }
  }

  /** Back to the Settings screen right below the search page, or a new one. */
  private fun openMainSettings(ctx: OpenCtx, pulse: RowRef?, key: String, soft: Boolean) {
    val from = ctx.from
    val size = from.stackSize()
    val below = if (size >= 2 && from.stackItemAt(size - 1) === from) from.stackItemAt(size - 2) else null
    if (below is SettingsController && !below.isDestroyed) {
      if (pulse != null) {
        NggramSearchHighlight.expect({ it === below }, pulse, key, soft, SHOW_TIMEOUT_MS)
      }
      if (!from.navigateBack()) {
        NggramSearchHighlight.cancel()
      }
      return
    }
    val c = TgxSearchOpen.mainSettings(ctx.context, ctx.tdlib)
    if (pulse != null) {
      NggramSearchHighlight.expect({ it === c }, pulse, key, soft, SHOW_TIMEOUT_MS)
    }
    if (!from.navigateTo(c)) {
      NggramSearchHighlight.cancel()
    }
  }

  // NGgram

  private fun openNggram(from: ViewController<*>, hit: NggramSearchHit, key: String) {
    val open = hit.open
    if (open != null) {
      from.navigateTo(open(from)) // a page that isn't an NGgram settings page (Message style), the same in both looks
      return
    }
    if (hit.page == null && !NggramSettings.instance().classicSettingsLayout()) {
      // One Settings: Share logs is on Advanced and Support NGgram on the main Settings page: pointed at, never run
      if (hit.id == R.id.btn_nggramLogsShare) {
        val advanced = TgxSearchOpen.interfaceOptions(from.context(), from.tdlib())
        NggramSearchHighlight.expect({ it === advanced }, RowRef(hit.id), key, false, SHOW_TIMEOUT_MS)
        if (!from.navigateTo(advanced)) {
          NggramSearchHighlight.cancel()
        }
        return
      }
      if (hit.id == R.id.btn_nggramAboutSupport) {
        openMainSettings(OpenCtx(from), RowRef(hit.id), key, false)
        return
      }
    }
    if (!NggramExpressive.isEnabled()) {
      NggramComposeBridge.openClassic(from, hit)
      return
    }
    val context = from.context()
    val tdlib = from.tdlib()
    val page = hit.page
    val c = if (page != null) {
      NggramComposeController.create(context, tdlib, page, hit.id, hit.key)
    } else {
      // A row of NGgram's main page: its category or What's new; About rows are pointed at, never run
      val category = mainRowPage(hit.id)
      if (category != null) {
        NggramComposeController.create(context, tdlib, category)
      } else {
        NggramComposeController.create(context, tdlib, NggramPage.MAIN, hit.id)
      }
    }
    from.navigateTo(c)
  }

  private fun mainRowPage(id: Int): NggramPage? = when (id) {
    R.id.btn_nggramGuide -> NggramPage.GUIDE
    R.id.btn_nggramWhatsNew -> NggramPage.WHATS_NEW
    R.id.btn_nggramSectionAppearance -> NggramPage.APPEARANCE
    R.id.btn_nggramSectionChatList -> NggramPage.CHAT_LIST
    R.id.btn_nggramSectionChats -> NggramPage.MESSAGES
    R.id.btn_nggramSectionTranslation -> NggramPage.TRANSLATION
    R.id.btn_nggramSectionActivity -> NggramPage.ACTIVITY
    R.id.btn_nggramSectionCheckIn -> NggramPage.CHECK_IN
    R.id.btn_nggramSectionKeywords -> NggramPage.KEYWORDS
    R.id.btn_nggramSectionPrivacy -> NggramPage.PRIVACY
    R.id.btn_nggramSectionFilters -> NggramPage.FILTERS
    R.id.btn_nggramSectionHistory -> NggramPage.HISTORY
    R.id.btn_nggramSectionUpdates -> NggramPage.UPDATES
    R.id.btn_nggramSectionBackup -> NggramPage.BACKUP
    R.id.btn_nggramStarsBalance -> NggramPage.STARS
    R.id.btn_nggramPremium -> NggramPage.PREMIUM
    R.id.btn_nggramAboutVersion -> NggramPage.UPDATES
    else -> null
  }
}
