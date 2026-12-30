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

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.dpkydv.nggram.NggramReorder
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.activity.NggramActivity
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.layout.NggramNavToolbar
import org.thunderdog.challegram.R

/**
 * Chat list > Navigation > Navigation bar (Expressive design): the floating navigation toolbar of narrow windows. A live
 * preview of it (the real pill and photo, a tap moves the selection), the switch and the colors, what scrolling down
 * does (the bar slides away, shrinks to its icons or folds into the tab on screen, NggramSettings.navScroll), the tabs
 * (up to 6, Chats always, in the user's order), where the profile photo goes (and whether a swipe on it switches
 * accounts, NggramAccountSwipe), whether the side menu stays, and a reset to NGgram's layout (NggramSettings.resetNavBar).
 * Every change reaches the toolbar at once. Where the New chat button goes is Chat list > Navigation's New chat button
 * (NggramSettingDeps.newChatButton).
 */
@Composable
fun NavBarPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramBottomNavOption)) {
    val settings = NggramSettings.instance()
    // Without Expressive design the bar is Telegram X's flat bottom bar: its switch and its tabs only
    val expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()

    if (expressive) item("navPreview") {
      AndroidView(
        factory = { NggramNavToolbar.newPreview(host.activity) },
        update = { preview ->
          host.version // read: the preview follows every change on this page
          preview.sync()
        },
        modifier = Modifier.fillMaxWidth().height(96.dp)
      )
    }

    group {
      switch(R.id.btn_nggramBottomNav, s(R.string.NggramBottomNavOption), s(if (expressive) R.string.NggramNavBarSub else R.string.NggramBottomNavOptionSub), checked = settings.bottomNav()) {
        settings.setBottomNav(it)
        updateToolbar(host)
      }
      if (expressive) buttons(
        R.id.btn_nggramNavBarStyle, s(R.string.NggramNavBarStyle),
        listOf(
          s(R.string.NggramNavBarStyleStandard) to NggramSettings.NAV_STYLE_STANDARD,
          s(R.string.NggramNavBarStyleVibrant) to NggramSettings.NAV_STYLE_VIBRANT
        ),
        selected = settings.navStyle()
      ) {
        settings.setNavStyle(it)
        updateToolbar(host)
      }
      // The look and the motion together: names under the icons, the pages following a finger along the bar
      if (expressive) switch(R.id.btn_nggramNavGlide, s(R.string.NggramNavGlide), s(R.string.NggramNavGlideSub), checked = settings.navGlide()) {
        settings.setNavGlide(it)
        updateToolbar(host)
      }
    }

    // What scrolling down a list does to the bar: it slides away, shrinks to its icons, or folds into the tab on screen
    val scrollMode = settings.navScroll()
    if (expressive) group {
      buttons(
        R.id.btn_nggramNavBarScroll, s(R.string.NggramNavBarScroll),
        listOf(
          s(R.string.NggramNavBarScrollHide) to NggramSettings.NAV_SCROLL_HIDE,
          s(R.string.NggramNavBarScrollShrink) to NggramSettings.NAV_SCROLL_SHRINK,
          s(R.string.NggramNavBarScrollCollapse) to NggramSettings.NAV_SCROLL_COLLAPSE
        ),
        selected = scrollMode
      ) {
        settings.setNavScroll(it)
        updateToolbar(host)
      }
    }
    if (expressive) description(
      when (scrollMode) {
        NggramSettings.NAV_SCROLL_SHRINK -> R.string.NggramNavBarScrollShrinkInfo
        NggramSettings.NAV_SCROLL_COLLAPSE -> R.string.NggramNavBarScrollCollapseInfo
        else -> R.string.NggramNavBarScrollHideInfo
      }
    )

    header(R.string.NggramNavBarTabs)
    val profileMode = settings.navProfile()
    val allKeys = NggramNavToolbar.orderedKeys()
    // Activity's row only while Activity is on (Activity and reminders)
    val activityOn = NggramActivity.isOn()
    val shownKeys = allKeys.filter { (it != PROFILE || (expressive && profileMode == NggramSettings.NAV_PROFILE_TAB)) && (it != ACTIVITY || activityOn) }
    val count = NggramNavToolbar.enabledTabCount()
    reorderGroup(
      key = "navTabs",
      id = R.id.btn_nggramNavBarTab,
      rows = shownKeys.map { key -> tabRow(settings, key, count) },
      onToggle = { key, on -> setTabOn(host, settings, key, on) }
    ) { keys ->
      // The profile's and Activity's places are kept while their rows are not shown (photo beside the bar, or off;
      // Activity off), in the order they had
      val order = keys.toMutableList()
      for (hidden in allKeys.filter { it == PROFILE || it == ACTIVITY }) {
        if (!order.contains(hidden)) {
          val index = allKeys.indexOf(hidden).coerceIn(0, order.size)
          order.add(index, hidden)
        }
      }
      NggramReorder.save(NggramReorder.NAV_BAR, order)
      updateToolbar(host)
    }
    description(if (expressive) R.string.NggramNavBarInfo else R.string.NggramNavBarClassicInfo)

    if (expressive) group {
      buttons(
        R.id.btn_nggramNavBarProfile, s(R.string.NggramNavBarProfile),
        listOf(
          s(R.string.NggramNavBarProfileButton) to NggramSettings.NAV_PROFILE_BUTTON,
          s(R.string.NggramNavBarProfileTab) to NggramSettings.NAV_PROFILE_TAB,
          s(R.string.NggramNavBarProfileOff) to NggramSettings.NAV_PROFILE_OFF
        ),
        selected = profileMode
      ) { mode ->
        NggramNavToolbar.setProfilePlace(mode)
        updateToolbar(host)
      }
      // Up or down on the photo: the next or previous account, as in Google's apps (no photo with Your profile off)
      switch(
        R.id.btn_nggramNavAccountSwipe, s(R.string.NggramAccountSwipe),
        s(if (profileMode == NggramSettings.NAV_PROFILE_OFF) R.string.NggramAccountSwipeOff else R.string.NggramAccountSwipeSub),
        checked = settings.navAccountSwipe(), enabled = profileMode != NggramSettings.NAV_PROFILE_OFF
      ) {
        settings.setNavAccountSwipe(it)
        updateToolbar(host)
      }
    }
    if (expressive) description(if (settings.navAccountSwipe()) R.string.NggramNavBarProfileInfoSwipe else R.string.NggramNavBarProfileInfo)

    // No menu button and no edge swipe while the bar is shown: the side menu's items go to the chat list's overflow
    if (expressive) group {
      switch(
        R.id.btn_nggramNavBarHideDrawer, s(R.string.NggramNavBarHideDrawer), s(R.string.NggramNavBarHideDrawerSub),
        checked = settings.navHideDrawer()
      ) {
        settings.setNavHideDrawer(it)
        updateToolbar(host)
      }
    }
    // With Your profile off there is no photo to long press: the accounts are in the overflow menu too
    if (expressive) description(if (profileMode == NggramSettings.NAV_PROFILE_OFF) R.string.NggramNavBarHideDrawerInfoNoPhoto else R.string.NggramNavBarHideDrawerInfo)

    group {
      action(R.id.btn_nggramNavBarReset, s(R.string.NggramNavBarReset), icon = R.drawable.baseline_replay_24) {
        settings.resetNavBar()
        updateToolbar(host)
      }
    }
  }
}

private const val CHATS = "chats"
private const val PROFILE = "profile"
private const val ACTIVITY = "activity"

/**
 * One tab's row. Chats and the profile (shown only as a tab) have no switch: they only move. With 6 tabs on, the off
 * ones can't be turned on; with 2, the on ones (but Chats) can't be turned off.
 */
private fun tabRow(settings: NggramSettings, key: String, count: Int): ReorderRow {
  val dest = NggramNavToolbar.destOf(key)
  val title = NggramNavToolbar.tabTitle(key)
  val icon = NggramNavToolbar.tabIcon(key)
  if (key == CHATS || key == PROFILE) {
    return ReorderRow(key = key, title = title, icon = icon, checked = null)
  }
  val on = (settings.navTabs() and (1 shl dest)) != 0
  val atMax = !on && count >= NggramNavToolbar.MAX_TABS
  val atMin = on && count <= NggramNavToolbar.MIN_TABS
  val subtitle = when {
    atMax -> s(R.string.NggramNavBarMax)
    atMin -> s(R.string.NggramNavBarMin)
    dest == NggramNavToolbar.DEST_SAVED -> s(R.string.NggramNavBarSavedSub)
    else -> null
  }
  return ReorderRow(key = key, title = title, icon = icon, checked = on, enabled = !atMax && !atMin, subtitle = subtitle)
}

private fun setTabOn(host: NggramComposeHost, settings: NggramSettings, key: String, on: Boolean) {
  val dest = NggramNavToolbar.destOf(key)
  if (dest < 0 || key == CHATS || key == PROFILE) {
    return
  }
  val count = NggramNavToolbar.enabledTabCount()
  if ((on && count >= NggramNavToolbar.MAX_TABS) || (!on && count <= NggramNavToolbar.MIN_TABS)) {
    return
  }
  settings.setNavTabOn(dest, on)
  updateToolbar(host)
}

private fun updateToolbar(host: NggramComposeHost) {
  host.activity.nggramTwoPane()?.update()
}
