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
package com.dpkydv.nggram.compose

import com.dpkydv.nggram.NggramSettingsController
import com.dpkydv.nggram.appearance.NggramExpressive
import org.thunderdog.challegram.BaseActivity
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.telegram.Tdlib

/**
 * Opens NGgram's settings: the Jetpack Compose pages when Expressive design is on, the classic pages
 * ([NggramSettingsController]) otherwise. Sections are NggramSettingsController.SECTION_* (SECTION_PRIVACY is Ghost mode).
 */
object NggramSettingsPages {
  @JvmStatic
  fun open(context: BaseActivity, tdlib: Tdlib, section: Int): ViewController<*> = open(context, tdlib, section, 0)

  /** [highlightId]: a row to scroll to and flash once shown (for example R.id.btn_nggramProxyOffVpn on Network). */
  @JvmStatic
  fun open(context: BaseActivity, tdlib: Tdlib, section: Int, highlightId: Int): ViewController<*> {
    return if (NggramExpressive.isEnabled()) {
      NggramComposeController.create(context, tdlib, NggramPage.fromSection(section), highlightId)
    } else if (highlightId != 0) {
      NggramSettingsController.section(context, tdlib, section, highlightId)
    } else {
      NggramSettingsController.section(context, tdlib, section)
    }
  }

  /** NGgram's settings: one Settings page with Telegram X's and NGgram's pages in groups (no separate NGgram page). */
  @JvmStatic
  fun main(context: BaseActivity, tdlib: Tdlib): ViewController<*> =
    if (com.dpkydv.nggram.NggramSettings.instance().classicSettingsLayout()) nggramMain(context, tdlib)
    else org.thunderdog.challegram.ui.SettingsController(context, tdlib)

  /** NGgram's own main settings page (Settings layout: Classic). */
  @JvmStatic
  fun nggramMain(context: BaseActivity, tdlib: Tdlib): ViewController<*> = open(context, tdlib, NggramSettingsController.SECTION_MAIN)

  /** Ghost mode settings. */
  @JvmStatic
  fun ghost(context: BaseActivity, tdlib: Tdlib): ViewController<*> = open(context, tdlib, NggramSettingsController.SECTION_PRIVACY)

  /**
   * The universal settings search (every Telegram X and NGgram setting), opened from [origin]
   * (com.dpkydv.nggram.search.SettingsSearch.ORIGIN_*): a Compose page with Expressive design, Telegram X's look
   * otherwise.
   */
  @JvmStatic
  fun search(context: BaseActivity, tdlib: Tdlib, origin: Int): ViewController<*> {
    return if (NggramExpressive.isEnabled()) {
      NggramComposeController.search(context, tdlib, origin)
    } else {
      com.dpkydv.nggram.search.NggramUniversalSearchController.create(context, tdlib, origin)
    }
  }
}
