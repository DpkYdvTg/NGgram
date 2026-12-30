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
package com.dpkydv.nggram

import com.dpkydv.nggram.compose.NggramPage
import org.thunderdog.challegram.BaseActivity
import org.thunderdog.challegram.R
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.telegram.Tdlib

/**
 * A settings search result: the page that holds the row (null: a row of the main page itself) and the row. [entry]: the
 * classic search's own row data (NggramSettingsSearch.Entry), for the classic NGgram page's results. [pathParts]: the
 * crumbs of [path] one by one, so the universal search can set each in the app's direction. [open]: a page that isn't an
 * NGgram settings page opens it itself (Message style), in both looks.
 */
class NggramSearchHit(
  val page: NggramPage?,
  val section: Int,
  val subPage: Int,
  val id: Int,
  val key: String?,
  val isToggle: Boolean,
  val icon: Int,
  val title: String,
  val titleLower: String,
  val path: String,
  val entry: Any? = null,
  val pathParts: List<String> = listOf(path),
  val open: ((ViewController<*>) -> ViewController<*>)? = null
)

/**
 * Public doors for the Compose pages (package com.dpkydv.nggram.compose) to package-private parts of the classic
 * settings: value names and the settings search index. No behavior of its own.
 */
object NggramComposeBridge {
  @JvmStatic
  fun currentThemeName(): String = NggramSettingsController.currentThemeName()

  @JvmStatic
  fun emojiSetName(): String = NggramSettingsController.emojiSetName()?.toString() ?: ""

  @JvmStatic
  fun translateStyleName(): Int = NggramSettingsController.translateStyleName()

  @JvmStatic
  fun avatarCornersName(percent: Int): String = NggramSettingsController.avatarCornersName(percent)

  @JvmStatic
  fun messageMenuHiddenCount(): Int = NggramSettingsController.messageMenuHiddenCount()

  @JvmStatic
  fun drawerHiddenCount(): Int = NggramDrawerItemsController.hiddenCount()

  /** About › Version: the version and how updates stand. */
  @JvmStatic
  fun aboutVersionValue(activity: BaseActivity): String = NggramSettingsController.aboutVersionValue(activity.appUpdater())

  /**
   * The settings search index, read from the classic pages' own row lists (so every row is found, sub-pages too).
   * The section rows don't use controller state: a throwaway controller builds them, then stops listening.
   */
  @JvmStatic
  fun searchIndex(activity: BaseActivity, tdlib: Tdlib): List<NggramSearchHit> {
    val controller = NggramSettingsController(activity, tdlib)
    try {
      return searchHits(controller)
    } finally {
      controller.destroy()
    }
  }

  /** The index read from [controller]'s pages; each hit keeps its NggramSettingsSearch.Entry ([NggramSearchHit.entry]). */
  @JvmStatic
  fun searchHits(controller: NggramSettingsController): List<NggramSearchHit> =
    NggramSettingsSearch.buildIndex(controller).map { e ->
      val page: NggramPage? = when (e.subPage) {
        0 -> if (e.section == NggramSettingsController.SECTION_MAIN) null else NggramPage.fromSection(e.section)
        NggramSettingsController.SUB_SIDE_MENU -> NggramPage.SIDE_MENU
        NggramSettingsController.SUB_CHAT_ACTIONS -> NggramPage.CHAT_ACTIONS
        NggramSettingsController.SUB_MESSAGE_MENU -> NggramPage.MESSAGE_MENU
        NggramSettingsController.SUB_INPUT_BUTTONS -> NggramPage.INPUT_BUTTONS
        NggramSettingsController.SUB_WORD_FILTERS -> NggramPage.WORD_FILTERS
        NggramSettingsController.SUB_HIDDEN_PEOPLE -> NggramPage.HIDDEN_PEOPLE
        NggramSettingsController.SUB_HEADER_BUTTONS -> NggramPage.HEADER_BUTTONS
        NggramSettingsController.SUB_CHAT_MENU -> NggramPage.CHAT_MENU
        NggramSettingsController.SUB_ROW_MENU -> NggramPage.ROW_MENU
        NggramSettingsController.SUB_PROFILE_MENU -> NggramPage.PROFILE_MENU
        NggramSettingsController.SUB_ATTACH_TABS -> NggramPage.ATTACH_TABS
        NggramSettingsController.SUB_SHARE_OPTIONS -> NggramPage.SHARE_OPTIONS
        else -> NggramPage.fromSection(e.section)
      }
      NggramSearchHit(page, e.section, e.subPage, e.id, e.key, e.isToggle, e.iconRes, e.title, e.titleLower, e.path, e, e.pathParts)
    }

  /** The key a result is remembered by in the recent searches (the same since the first settings search). */
  @JvmStatic
  fun hitKey(hit: NggramSearchHit): String = "${hit.section}/${hit.subPage}/${hit.id}:${hit.key ?: ""}"

  /**
   * Opens a result's classic page (Expressive design off) from [from] and points at its row: a section page flashes
   * the row itself; a page further in flashes it once shown; a main page row opens its category, or the main page.
   */
  @JvmStatic
  fun openClassic(from: ViewController<*>, hit: NggramSearchHit) {
    val context = from.context()
    val tdlib = from.tdlib()
    if (hit.subPage != 0) {
      val c = NggramSettingsController.subPage(context, tdlib, hit.subPage)
      from.navigateTo(c)
      if (hit.id != 0) {
        NggramSettingsSearch.flashWhenShown(c, hit.id, hit.key)
      }
      return
    }
    if (hit.section != NggramSettingsController.SECTION_MAIN) {
      from.navigateTo(
        if (hit.id != 0) NggramSettingsController.section(context, tdlib, hit.section, hit.id) else NggramSettingsController.section(context, tdlib, hit.section)
      )
      return
    }
    val category = NggramSettingsController.sectionOfMainRow(hit.id)
    when {
      category != NggramSettingsController.SECTION_MAIN -> from.navigateTo(NggramSettingsController.section(context, tdlib, category))
      hit.id == R.id.btn_nggramGuide -> from.navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.GUIDE)) // the same in both designs
      hit.id == R.id.btn_nggramWhatsNew -> from.navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.WHATS_NEW))
      else -> from.navigateTo(NggramSettingsController.section(context, tdlib, NggramSettingsController.SECTION_MAIN, hit.id))
    }
  }

  /** The settings pages themselves, as search shortcuts (shown before anything is typed), in Main's order. */
  @JvmStatic
  fun searchShortcuts(): List<NggramSearchHit> = NggramSettingsController.SEARCH_SECTIONS
    // The categories and App updates; a category's own pages (Large screens and foldables) are found by their rows
    .filter { it != NggramSettingsController.SECTION_MAIN && NggramSettingsController.sectionParent(it) == NggramSettingsController.SECTION_MAIN }
    .map { section ->
      val title = Lang.getString(NggramSettingsController.sectionTitleRes(section))
      NggramSearchHit(
        NggramPage.fromSection(section), section, 0, 0, null, false,
        NggramSettingsController.sectionIcon(section), title, title.lowercase(), ""
      )
    }
}
