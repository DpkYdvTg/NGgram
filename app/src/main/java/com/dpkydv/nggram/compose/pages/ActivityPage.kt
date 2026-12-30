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
import com.dpkydv.nggram.activity.NggramActivityHiddenController
import com.dpkydv.nggram.activity.NggramActivityStore
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.layout.NggramNavToolbar
import com.dpkydv.nggram.later.NggramLater
import com.dpkydv.nggram.later.NggramLaterRecord
import org.thunderdog.challegram.R

/**
 * Activity and reminders: Activity (com.dpkydv.nggram.activity, every mention, reply and reaction in one place) and
 * Later's snoozed chats (com.dpkydv.nggram.later). The same rows as the classic page.
 */
@Composable
fun ActivityPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramActivitySection), pinnedHeight = ACTIVITY_PREVIEW, pinned = { ActivityPreview() }) {
    val settings = NggramSettings.instance()
    val accountId = host.tdlib.accountId()

    // No header: the switch says what it is.
    group {
      switch(R.id.btn_nggramActivityShow, s(R.string.NggramActivityShow), s(R.string.NggramActivityShowInfo), checked = settings.activityOn()) {
        settings.setActivityOn(it)
      }
    }

    // The rest only does something while Activity is on: the reason instead of the line under the title.
    val activityReason = NggramSettingDeps.activityOptionsReason()
    val activityEnabled = activityReason == 0
    fun sub(info: Int): String = s(if (activityEnabled) info else activityReason)

    header(R.string.NggramHeaderInclude)
    group {
      switch(R.id.btn_nggramActivityReactions, s(R.string.NggramActivityIncludeReactions), sub(R.string.NggramActivityIncludeReactionsInfo),
        checked = settings.activityReactions(), enabled = activityEnabled) {
        settings.setActivityReactions(it)
      }
      switch(R.id.btn_nggramActivityMuted, s(R.string.NggramActivityIncludeMuted), sub(R.string.NggramActivityIncludeMutedInfo),
        checked = settings.activityMuted(), enabled = activityEnabled) {
        settings.setActivityMuted(it)
      }
      switch(R.id.btn_nggramActivityDiscussion, s(R.string.NggramActivityIncludeDiscussion), sub(R.string.NggramActivityIncludeDiscussionInfo),
        checked = settings.activityDiscussion(), enabled = activityEnabled) {
        settings.setActivityDiscussion(it)
      }
      switch(R.id.btn_nggramActivityLookBack, s(R.string.NggramActivityLookBack), sub(R.string.NggramActivityLookBackInfo),
        checked = settings.activityLookBack(), enabled = activityEnabled) {
        settings.setActivityLookBack(it)
      }
    }

    header(R.string.NggramHeaderWhereItShows)
    group {
      switch(R.id.btn_nggramActivityBadge, s(R.string.NggramActivityBadge), sub(R.string.NggramActivityBadgeInfo),
        checked = settings.activityBadge(), enabled = activityEnabled) {
        settings.setActivityBadge(it)
      }
      // The floating toolbar's Activity tab is chosen with the other tabs, on the Navigation bar page
      val activityTab = settings.bottomNav() && (settings.navTabs() and (1 shl NggramNavToolbar.DEST_ACTIVITY)) != 0
      value(R.id.btn_nggramActivityNavBar, s(R.string.NggramActivityNavBar),
        s(if (activityTab) R.string.NggramActivityNavBarTab else R.string.NggramActivityBarOff), enabled = activityEnabled) {
        host.openPage(NggramPage.NAV_BAR)
      }
    }
    // The bell above the chat list: its only switch is on Chat list > Header buttons
    description(R.string.NggramActivityNavBarInfo)
    group {
      val hidden = NggramActivityStore.instance().summary(accountId).hiddenCount()
      value(
        R.id.btn_nggramActivityHidden, s(R.string.NggramActivityHiddenChats),
        when (hidden) {
          0 -> s(R.string.NggramNone)
          1 -> s(R.string.NggramActivityHiddenCountOne)
          else -> s(R.string.NggramActivityHiddenCountMany, hidden)
        }
      ) {
        host.open(NggramActivityHiddenController(host.activity, host.tdlib))
      }
      action(R.id.btn_nggramActivityClearAll, s(R.string.NggramActivityClearAll), s(R.string.NggramActivityClearAllInfo), destructive = true) {
        host.confirm(ConfirmSpec(
          title = s(R.string.NggramActivityClearAllConfirm),
          text = s(R.string.NggramActivityClearAllInfo),
          confirm = s(R.string.NggramActivityClearAllButton),
          destructive = true
        ) {
          NggramActivityStore.instance().clearAll(accountId)
        })
      }
    }
    description(R.string.NggramActivityLocalNote)

    // Later: snoozed chats and reminders
    header(R.string.NggramLaterHeader)
    group {
      switch(R.id.btn_nggramLaterRow, s(R.string.NggramLaterRowSetting), s(R.string.NggramLaterRowSettingSub), checked = NggramLater.showRow()) {
        NggramLater.setShowRow(it)
      }
      switch(R.id.btn_nggramLaterRaise, s(R.string.NggramLaterRaise), s(R.string.NggramLaterRaiseSub), checked = NggramLater.raiseWoken()) {
        NggramLater.setRaiseWoken(it)
      }
      value(R.id.btn_nggramLaterWakeEarly, s(R.string.NggramLaterWakeEarly), NggramLater.wakeEarlyName(NggramLater.wakeEarlyMode())) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramLaterWakeEarly),
            options = listOf(
              s(R.string.NggramLaterWakeToMe) to NggramLaterRecord.WAKE_TO_ME,
              s(R.string.NggramLaterWakeAny) to NggramLaterRecord.WAKE_ANY,
              s(R.string.NggramLaterWakeTimeOnly) to NggramLaterRecord.WAKE_TIME_ONLY
            ),
            selected = NggramLater.wakeEarlyMode(),
            // NGgram Later: the sub-line belongs to "On messages to me" only
            subtitles = listOf(s(R.string.NggramLaterWakeToMeSub), null, null)
          ) { mode ->
            NggramLater.setWakeEarlyMode(mode)
          }
        )
      }
      value(
        R.id.btn_nggramLaterExact, s(R.string.NggramLaterExact),
        NggramLater.exactRowValue(host.activity)
      ) {
        NggramLater.openExactRow(host.controller)
      }
      link(R.id.btn_nggramLaterChannel, s(R.string.NggramLaterChannelLink), s(R.string.NggramLaterChannelLinkSub)) {
        NggramLater.openReminderChannelSettings(host.activity)
      }
    }
  }
}
