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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramComposeBridge
import com.dpkydv.nggram.NggramLogs
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.NggramSettingsPages
import com.dpkydv.nggram.compose.ui.GroupScope
import com.dpkydv.nggram.compose.ui.IconStyle
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.SettingsSearchPill
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.search.SettingsSearch
import org.thunderdog.challegram.R
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.telegram.TdlibUi
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.util.AppUpdater

private const val URL_BASED_ON = "https://github.com/TGX-Android/Telegram-X"

/**
 * Settings → NGgram: search, What's new, the categories (the look and the everyday screens, NGgram's own features, the
 * plumbing) and About, whose Version opens App updates.
 */
@Composable
fun MainPage() {
  val host = LocalNggramHost.current
  // About › Version says how updates stand: it follows the updater (not the download's progress)
  val updater = host.activity.appUpdater()
  DisposableEffect(updater) {
    val listener = object : AppUpdater.Listener {
      override fun onAppUpdateStateChanged(state: Int, oldState: Int, isApk: Boolean) {
        host.changed()
      }

      override fun onAppUpdateDownloadProgress(bytesDownloaded: Long, totalBytesToDownload: Long) = Unit
    }
    updater.addListener(listener)
    onDispose { updater.removeListener(listener) }
  }
  SettingsPage(title = str(R.string.NggramSettings)) {
    // Values from Telegram X, worked out once per build of the page, not while rows are drawn.
    val version = NggramComposeBridge.aboutVersionValue(host.activity)

    // Every setting, Telegram X's too: the universal search page, NGgram's results first
    item("search") {
      SettingsSearchPill(
        onClick = { host.open(NggramSettingsPages.search(host.activity, host.tdlib, SettingsSearch.ORIGIN_NGGRAM)) },
        modifier = Modifier.padding(bottom = 8.dp)
      )
    }

    group {
      link(R.id.btn_nggramGuide, s(R.string.NggramGuide), icon = R.drawable.baseline_explore_24, iconStyle = IconStyle.CIRCLE) {
        mainPageAction(host, R.id.btn_nggramGuide)
      }
      link(R.id.btn_nggramWhatsNew, s(R.string.NggramWhatsNew), icon = R.drawable.baseline_whatshot_24, iconStyle = IconStyle.CIRCLE) {
        mainPageAction(host, R.id.btn_nggramWhatsNew)
      }
    }

    group {
      category(host, R.id.btn_nggramSectionAppearance, R.drawable.baseline_palette_24, R.string.NggramAppearance, s(R.string.NggramAppearanceSummary))
      category(host, R.id.btn_nggramSectionChatList, R.drawable.baseline_forum_24, R.string.NggramChatList, s(R.string.NggramChatListSummary))
      category(host, R.id.btn_nggramSectionChats, R.drawable.baseline_chat_bubble_24, R.string.NggramMessages, s(R.string.NggramMessagesSummary))
      category(
        host, R.id.btn_nggramSectionPrivacy, R.drawable.baseline_ghost_24, R.string.NggramGhostMode,
        NggramSettingDeps.ghostSummary()
      )
    }

    group {
      category(
        host, R.id.btn_nggramSectionActivity, R.drawable.baseline_notifications_active_24, R.string.NggramActivitySection,
        s(R.string.NggramActivitySectionSummary)
      )
      category(host, R.id.btn_nggramSectionKeywords, R.drawable.baseline_search_24, R.string.NggramKeywords, s(R.string.NggramKeywordsPageSub))
      category(host, R.id.btn_nggramSectionCheckIn, R.drawable.baseline_location_on_24, R.string.NggramCheckInHeader, s(R.string.NggramCheckInPageSub))
      category(host, R.id.btn_nggramSectionTranslation, R.drawable.baseline_translate_24, R.string.NggramTranslation, s(R.string.NggramTranslationSummary))
      category(host, R.id.btn_nggramSectionFilters, R.drawable.baseline_filter_variant_remove_24, R.string.NggramFilters, s(R.string.NggramFiltersSummary))
      category(host, R.id.btn_nggramSectionHistory, R.drawable.baseline_history_24, R.string.NggramHistory, s(R.string.NggramHistorySummary))
    }

    group {
      // NGgram: Telegram Stars (balance and transactions), like official Telegram's page
      link(R.id.btn_nggramStarsBalance, s(R.string.NggramStars), s(R.string.NggramStarsSummary), R.drawable.baseline_star_24, IconStyle.CIRCLE) {
        host.openPage(NggramPage.STARS)
      }
      // NGgram: Telegram Premium in one place (state, gift codes, every Premium setting NGgram has, limits)
      link(R.id.btn_nggramPremium, s(R.string.NggramPremium), s(if (host.tdlib.hasPremium()) R.string.NggramPremiumSummaryActive else R.string.NggramPremiumSummaryInactive), R.drawable.baseline_premium_star_24, IconStyle.CIRCLE) {
        host.openPage(NggramPage.PREMIUM)
      }
    }

    group {
      category(host, R.id.btn_nggramSectionBackup, R.drawable.baseline_import_export_24, R.string.NggramBackup, s(R.string.NggramBackupSummary))
    }

    header(R.string.NggramAbout)
    group {
      // A tap opens App updates (also on Telegram X's main Settings page), a long press copies the version
      value(
        R.id.btn_nggramAboutVersion, s(R.string.NggramAboutVersion), version, icon = R.drawable.baseline_info_24,
        longClickLabel = s(R.string.Copy), onLongClick = { UI.copyText(Lang.getAppBuildAndVersion(host.tdlib), R.string.CopiedText) }
      ) {
        mainPageAction(host, R.id.btn_nggramAboutVersion)
      }
      value(R.id.btn_nggramLogsShare, s(R.string.NggramLogsShare), s(R.string.NggramLogsShareInfo), icon = R.drawable.baseline_share_24) {
        mainPageAction(host, R.id.btn_nggramLogsShare)
      }
      value(R.id.btn_nggramAboutBasedOn, s(R.string.NggramAboutBasedOn), "${org.thunderdog.challegram.BuildConfig.TGX_VERSION_NAME} · ${s(R.string.NggramAboutBasedOnInfo)}", icon = R.drawable.baseline_code_24) {
        mainPageAction(host, R.id.btn_nggramAboutBasedOn)
      }
      value(R.id.btn_nggramAboutSupport, s(R.string.NggramAboutSupport), s(R.string.NggramAboutSupportInfo), icon = R.drawable.baseline_favorite_24) {
        mainPageAction(host, R.id.btn_nggramAboutSupport)
      }
    }
    description(R.string.NggramAboutCredits)
    // Debug builds' test switches (the send menu's, Activity's) are in Telegram X's Testing Utilities.
  }
}

/** A category: an icon in a primary container circle and a summary of what is inside. */
private fun GroupScope.category(host: NggramComposeHost, id: Int, @DrawableRes icon: Int, @StringRes title: Int, summary: String) {
  link(id, s(title), summary, icon, IconStyle.CIRCLE) {
    mainPageAction(host, id)
  }
}

/** What a row of the main page does; settings search runs it for main page results too. */
internal fun mainPageAction(host: NggramComposeHost, id: Int) {
  when (id) {
    R.id.btn_nggramGuide -> host.openPage(NggramPage.GUIDE)
    R.id.btn_nggramWhatsNew -> host.openPage(NggramPage.WHATS_NEW)
    R.id.btn_nggramSectionAppearance -> host.openPage(NggramPage.APPEARANCE)
    R.id.btn_nggramSectionChatList -> host.openPage(NggramPage.CHAT_LIST)
    R.id.btn_nggramSectionChats -> host.openPage(NggramPage.MESSAGES)
    R.id.btn_nggramSectionTranslation -> host.openPage(NggramPage.TRANSLATION)
    R.id.btn_nggramSectionActivity -> host.openPage(NggramPage.ACTIVITY)
    R.id.btn_nggramSectionCheckIn -> host.openPage(NggramPage.CHECK_IN)
    R.id.btn_nggramSectionKeywords -> host.openPage(NggramPage.KEYWORDS)
    R.id.btn_nggramSectionPrivacy -> host.openPage(NggramPage.PRIVACY)
    R.id.btn_nggramSectionFilters -> host.openPage(NggramPage.FILTERS)
    R.id.btn_nggramSectionHistory -> host.openPage(NggramPage.HISTORY)
    R.id.btn_nggramSectionUpdates -> host.openPage(NggramPage.UPDATES)
    R.id.btn_nggramSectionBackup -> host.openPage(NggramPage.BACKUP)
    R.id.btn_nggramAboutVersion -> host.openPage(NggramPage.UPDATES)
    // The privacy note as this page's dialog, then the file and the share sheet (nothing is uploaded by itself)
    R.id.btn_nggramLogsShare -> host.confirm(
      ConfirmSpec(title = s(R.string.NggramLogsShareConfirmTitle), text = s(R.string.NggramLogsShareConfirmText), confirm = s(R.string.NggramLogsShareAction)) {
        NggramLogs.share(host.controller)
      }
    )
    R.id.btn_nggramAboutBasedOn -> host.tdlib.ui().openUrl(host.controller, URL_BASED_ON, TdlibUi.UrlOpenParameters().disableInstantView())
    R.id.btn_nggramAboutSupport -> host.openPage(NggramPage.SUPPORT)
    else -> Unit
  }
}
