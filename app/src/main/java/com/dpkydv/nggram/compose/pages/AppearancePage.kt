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
import com.dpkydv.nggram.NggramUi
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.appearance.NggramFestive
import com.dpkydv.nggram.appearance.NggramR5Lists
import com.dpkydv.nggram.appearance.NggramThemesController
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramChatStylePanel
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.chatStyle
import com.dpkydv.nggram.compose.ui.PageScope
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R
import org.thunderdog.challegram.unsorted.Settings

/**
 * Appearance, on one screen: Expressive design (and Telegram X's pages in Compose), a page for each thing with a look of its
 * own (chats, colors and night mode, text and icons, menus and bars, large screens), then the switches that belong to none of
 * them: motion, touch and the holidays. A new option goes on one of the pages.
 */
@Composable
fun AppearancePage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramAppearance)) {
    val settings = NggramSettings.instance()
    val expressiveOn = NggramExpressive.isEnabled()

    expressive(host)

    // Most show what they change on a picture of the app at their top; the last is for tablets and unfolded phones
    group("looks") {
      // The wallpaper and what messages look like, over a chat (NggramChatStylePanel)
      link(R.id.btn_nggramChatLook, s(R.string.NggramChatStyle), s(R.string.NggramChatStyleSub), icon = R.drawable.baseline_image_24) {
        host.open(chatStyle(host.activity, host.tdlib, NggramChatStylePanel.WALLPAPER))
      }
      link(R.id.btn_nggramColorsNight, s(R.string.NggramColorsNight), s(NggramSettingDeps.colorsNightInfo()), icon = R.drawable.baseline_palette_24) { host.openPage(NggramPage.COLORS_NIGHT) }
      link(R.id.btn_nggramTextIcons, s(R.string.NggramTextIcons), s(NggramSettingDeps.textIconsInfo()), icon = R.drawable.baseline_format_text_24) { host.openPage(NggramPage.TEXT_ICONS) }
      link(R.id.btn_nggramMenusBars, s(R.string.NggramMenusBars), s(NggramSettingDeps.menusBarsInfo()), icon = R.drawable.baseline_layers_24) { host.openPage(NggramPage.MENUS_BARS) }
      link(R.id.btn_nggramLargeScreens, s(R.string.NggramLargeScreens), s(R.string.NggramLargeScreensSummary), icon = R.drawable.baseline_devices_other_24) { host.openPage(NggramPage.LARGE_SCREENS) }
    }

    // Reduce motion: Telegram X's (it was in Advanced); the animations read it as they start.
    // Haptic feedback: every haptic of the app (NggramHaptics), on any Android version, so outside Expressive's check.
    // Saved before the row's own toggle haptic (SwitchRow), so turning it on is felt and turning it off isn't.
    // Holiday look (NggramFestive), from 1 December to 7 January: one switch for snow, the hat and the colors, which are
    // listed only while any is on; from 1 January the same switches are New Year's. The chat list and the bar next to this
    // page (two panes) change at once.
    val festive = NggramFestive.isSeason() && NggramFestive.anyOn()
    group("feel") {
      switch(R.id.btn_reduceMotion, NggramR5Lists.label(R.string.ReduceMotion), checked = Settings.instance().needReduceMotion()) {
        Settings.instance().setReduceMotion(it)
        NggramUi.invalidateAll(host.activity) // the chat list's snow next to this page starts or stops
      }
      switch(R.id.btn_nggramHaptics, s(R.string.NggramHaptics), s(R.string.NggramHapticsSub), checked = settings.hapticFeedback()) {
        settings.setHapticFeedback(it)
      }
      if (NggramFestive.isSeason()) {
        switch(R.id.btn_nggramHoliday, s(R.string.NggramHoliday), s(R.string.NggramHolidaySub), checked = festive) {
          NggramFestive.setAll(host.controller, it)
        }
        if (festive) {
          switch(R.id.btn_nggramSnow, s(NggramFestive.showerName()), s(NggramFestive.showerInfo()), checked = settings.snow()) {
            settings.setSnow(it)
            NggramUi.invalidateAll(host.activity)
          }
          switch(R.id.btn_nggramSantaHat, s(NggramFestive.hatName()), s(NggramFestive.hatInfo()), checked = settings.santaHat()) {
            settings.setSantaHat(it)
            NggramUi.invalidateAll(host.activity)
          }
          if (expressiveOn) {
            switch(R.id.btn_nggramChristmasColors, s(NggramFestive.colorsName()), s(NggramFestive.colorsInfo()), checked = NggramFestive.christmasColors()) {
              NggramFestive.setChristmasColors(host.controller, it)
            }
          } else {
            link(R.id.btn_nggramChristmasThemes, s(NggramFestive.themesName()), s(R.string.NggramChristmasThemesSub)) {
              host.open(NggramThemesController(host.activity, host.tdlib))
            }
          }
        }
      }
    }
    if (festive) {
      description(NggramFestive.showerNote())
    }

    if (!expressiveOn) { // with it, they are on Chat style, over a chat that shows them
      header(R.string.NggramHeaderMessagesAvatars)
      group {
        switch(
          R.id.btn_nggramBubblesChats, s(R.string.NggramBubblesChats),
          checked = host.tdlib.settings().chatStyle() == org.thunderdog.challegram.theme.ThemeManager.CHAT_STYLE_BUBBLES
        ) {
          host.tdlib.settings().setChatStyle(
            if (it) org.thunderdog.challegram.theme.ThemeManager.CHAT_STYLE_BUBBLES else org.thunderdog.challegram.theme.ThemeManager.CHAT_STYLE_MODERN
          )
        }
        switch(
          R.id.btn_nggramBubblesChannels, s(R.string.NggramBubblesChannels),
          checked = !host.tdlib.settings().forcePlainModeInChannels()
        ) {
          host.tdlib.settings().setForcePlainModeInChannels(!it)
        }
        // How a message shows its time (they were on Chats and messages › Details)
        switch(R.id.btn_nggramShowSeconds, s(R.string.NggramShowSeconds), s(R.string.NggramShowSecondsSub), checked = settings.showSeconds()) {
          settings.setShowSeconds(it)
        }
        switch(R.id.btn_nggramHideMediaTime, s(R.string.NggramHideMediaTime), s(R.string.NggramHideMediaTimeSub), checked = settings.hideMediaTime()) {
          settings.setHideMediaTime(it)
          NggramUi.invalidateAll(host.activity)
        }
        switch(R.id.btn_nggramPlainTimeBottom, s(R.string.NggramPlainTimeBottom), s(R.string.NggramPlainTimeBottomSub), checked = settings.plainTimeAtBottom()) {
          settings.setPlainTimeAtBottom(it)
        }
        custom("avatar_shape", R.id.btn_nggramAvatarCorners) { shapes ->
          com.dpkydv.nggram.compose.ui.AvatarShapeRow(shapes) {
            settings.setAvatarCorners(it)
            // Redraw every avatar on screen now (lists only redraw rows when scrolled otherwise).
            NggramUi.invalidateAll(host.activity)
          }
        }
      }
    }
  }
}

/**
 * Expressive design (Android 13+), the page's first group: turning it off restarts the app with the classic pages. With
 * it, Telegram X's own pages in Compose.
 */
private fun PageScope.expressive(host: NggramComposeHost) {
  if (!NggramExpressive.isAvailable()) {
    return
  }
  group {
    switch(R.id.btn_nggramExpressive, s(R.string.NggramExpressive), s(R.string.NggramExpressiveSub), checked = NggramExpressive.isEnabled()) {
      host.confirm(
        ConfirmSpec(
          title = s(R.string.NggramExpressive),
          text = s(R.string.NggramExpressiveInfo),
          confirm = s(R.string.AppUpdateRestart)
        ) {
          NggramExpressive.setEnabled(host.controller, !NggramExpressive.isEnabled())
        }
      )
    }
  }
  // Turning it off asks first, and says that the app restarts
  if (!NggramExpressive.isEnabled()) {
    description(R.string.NggramExpressiveNoteClassic)
  }
}
