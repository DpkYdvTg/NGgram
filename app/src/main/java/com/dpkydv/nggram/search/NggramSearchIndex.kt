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

import com.dpkydv.nggram.NggramSearchHit
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.NggramSettingsController
import com.dpkydv.nggram.appearance.NggramColorSource
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.compose.NggramComposeController
import com.dpkydv.nggram.compose.chatStyle
import com.dpkydv.nggram.compose.NggramChatStylePanel
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.layout.NggramNavToolbar
import org.thunderdog.challegram.R
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.navigation.ViewController

/**
 * The NGgram part of the settings search. Its rows are read from NGgram's own page lists when the index is built
 * (NggramComposeBridge.searchIndex, every row a page shows); this adds the words they are also found by, and the rows
 * only Compose draws: the Navigation bar page and Appearance's custom colors (Expressive design), and Message style's
 * own rows (both looks: Telegram X's preview page with NGgram's rows, NggramChatLook).
 */
internal object NggramSearchIndex {
  val NONE = IntArray(0)

  /** Extra words of an NGgram row, by its id. */
  fun keywords(id: Int): IntArray = when (id) {
    R.id.btn_nggramMaterialYou -> intArrayOf(R.string.NggramSearchKwDark, R.string.NggramSearchKwMaterialYou)
    // Night mode opens Telegram X's Themes page (Themes and Chats before): the color theme and Auto night mode
    R.id.btn_nggramAutoNightMode -> intArrayOf(R.string.NggramSearchKwDark, R.string.NggramSearchKwAutoNight, R.string.ColorTheme)
    R.id.btn_nggramNightLook -> intArrayOf(R.string.NggramSearchKwDark, R.string.NggramPureBlack, R.string.NggramNightBlue, R.string.NggramSearchKwPower)
    R.id.btn_nggramThemes -> intArrayOf(R.string.NggramSearchKwDark)
    R.id.btn_nggramGhostMode, R.id.btn_nggramGhostOffline, R.id.btn_nggramGhostDontRead, R.id.btn_nggramGhostReadOnSend,
    R.id.btn_nggramSaveLastSeen -> intArrayOf(R.string.NggramSearchKwLastSeen)
    R.id.btn_nggramSectionPrivacy -> intArrayOf(R.string.NggramSearchKwLastSeen) // the Ghost mode page
    R.id.btn_nggramIconPack -> intArrayOf(R.string.NggramSearchKwIcons)
    R.id.btn_nggramMatchIconPack -> intArrayOf(R.string.NggramSearchKwIcons, R.string.NggramSearchKwAvatarShape, R.string.NggramSearchKwLoadingShapes)
    R.id.btn_nggramFontAdd -> intArrayOf(R.string.NggramSearchKwOwnFont)
    R.id.btn_nggramBubblesChats, R.id.btn_nggramBubblesChannels -> intArrayOf(R.string.NggramSearchKwBubbles)
    R.id.btn_nggramAppIcon -> intArrayOf(R.string.NggramSearchKwAppIcon, R.string.NggramSearchKwIcons)
    R.id.btn_nggramNotificationIcon -> intArrayOf(R.string.NggramSearchKwNotify, R.string.NggramSearchKwIcons)
    R.id.btn_nggramTwoPane, R.id.btn_nggramNavRail, R.id.btn_nggramNavRailNames, R.id.btn_nggramLargeScreens, R.id.btn_nggramPaneSplitEvenly, R.id.btn_nggramPaneResizable,
    R.id.btn_nggramFoldHingeSplit, R.id.btn_nggramFoldTabletop -> intArrayOf(R.string.NggramSearchKwTwoPane)
    R.id.btn_nggramBottomNav -> intArrayOf(R.string.NggramSearchKwNavBar)
    R.id.btn_nggramHistorySaveDeleted, R.id.btn_nggramHistorySaveEdits -> intArrayOf(R.string.NggramSearchKwDeleted)
    R.id.btn_nggramTrProvider -> intArrayOf(R.string.NggramSearchKwTranslate, R.string.NggramSearchKwTranslateProvider)
    R.id.btn_nggramTrTarget -> intArrayOf(R.string.NggramSearchKwTranslate, R.string.NggramSearchKwLanguage)
    R.id.btn_nggramTrStyle -> intArrayOf(R.string.NggramSearchKwTranslate, R.string.NggramSearchKwTranslateStyle)
    // Telegram X's Quick translate and Do not translate, on the one Translation page now
    R.id.btn_nggramTrQuick, R.id.btn_nggramTrDoNotTranslate -> intArrayOf(R.string.NggramSearchKwTranslate)
    R.id.btn_nggramHideSponsored -> intArrayOf(R.string.NggramSearchKwAds)
    R.id.btn_nggramExportSettings, R.id.btn_nggramImportSettings -> intArrayOf(R.string.NggramSearchKwBackup)
    R.id.btn_nggramUpdateChannel, R.id.btn_nggramUpdateCheck, R.id.btn_nggramAboutVersion -> intArrayOf(R.string.NggramSearchKwVersion, R.string.NggramSearchKwUpdateChannel)
    R.id.btn_nggramExpressive -> intArrayOf(R.string.NggramSearchKwExpressive)
    // Telegram X's Custom Vibrations row is gone (it did nothing on Android 13+): "vibration" finds this one
    R.id.btn_reduceMotion -> intArrayOf(R.string.NggramSearchKwPower, R.string.NggramSearchKwAccessibility)
    R.id.btn_nggramHaptics -> intArrayOf(R.string.NggramSearchKwHaptic, R.string.CustomVibrations)
    R.id.btn_nggramHoliday, R.id.btn_nggramSnow, R.id.btn_nggramSantaHat, R.id.btn_nggramChristmasColors, R.id.btn_nggramChristmasThemes -> intArrayOf(R.string.NggramSearchKwSnow)
    R.id.btn_nggramMenuStyle -> intArrayOf(R.string.NggramSearchKwMenuStyle)
    R.id.btn_nggramSettingsHome -> intArrayOf(R.string.NggramSearchKwSettingsHome)
    R.id.btn_nggramLoadingShapes -> intArrayOf(R.string.NggramSearchKwLoadingShapes)
    R.id.btn_nggramAvatarCorners -> intArrayOf(R.string.NggramSearchKwAvatarShape)
    R.id.btn_nggramAvatarTint -> intArrayOf(R.string.NggramSearchKwColors, R.string.NggramSearchKwProfile)
    R.id.btn_nggramShortMenus, R.id.btn_nggramMessageMenuIcons, R.id.btn_nggramChatMenuIcons -> intArrayOf(R.string.NggramSearchKwShortMenus)
    R.id.btn_nggramColorsNight -> intArrayOf(R.string.NggramSearchKwColors, R.string.NggramSearchKwDark, R.string.NggramSearchKwMaterialYou)
    R.id.btn_nggramColorSource -> intArrayOf(R.string.NggramSearchKwColors, R.string.NggramSearchKwMaterialYou, R.string.NggramSearchKwExpressive)
    R.id.btn_nggramChatListView -> intArrayOf(R.string.NggramSearchKwChatListView)
    R.id.btn_nggramChatListBigText -> intArrayOf(R.string.NggramSearchKwChatListView, R.string.NggramSearchKwFont)
    R.id.btn_nggramChatLook -> intArrayOf(R.string.NggramSearchKwWallpaper, R.string.NggramSearchKwFont, R.string.NggramSearchKwBubbles, R.string.NggramSearchKwStickers)
    R.id.btn_useHoldToPreview, R.id.btn_nggramChatLongPress -> intArrayOf(R.string.NggramSearchKwPeek)
    R.id.btn_nggramChatSwipe -> intArrayOf(R.string.NggramSearchKwChatSwipe)
    R.id.btn_nggramGuide -> intArrayOf(R.string.NggramSearchKwGuide)
    // Telegram X's Swipe actions and Quick Reaction, on NGgram's page next to the two swipes
    R.id.btn_nggramSwipeLeft, R.id.btn_nggramSwipeRight -> intArrayOf(R.string.NggramSearchKwSwipes)
    R.id.btn_chatSwipes -> intArrayOf(R.string.NggramSearchKwSwipes, R.string.ChatQuickActions)
    R.id.btn_quick_reaction -> intArrayOf(R.string.NggramSearchKwReactions, R.string.QuickReaction, R.string.NggramSearchKwSwipes)
    // Telegram X's Send with Enter: its row is NGgram's now
    R.id.btn_nggramEnterToSend -> intArrayOf(R.string.NggramSearchKwKeyboard, R.string.SendByEnter)
    R.id.btn_nggramEmojiSet -> intArrayOf(R.string.NggramSearchKwEmoji, R.string.NggramSearchKwEmojiSet)
    R.id.btn_nggramFont -> intArrayOf(R.string.NggramSearchKwFont, R.string.NggramSearchKwAppFont, R.string.NggramSearchKwOwnFont) // with Expressive design, Add a font is in its row
    R.id.btn_systemFonts, R.id.btn_nggramAppSize -> intArrayOf(R.string.NggramSearchKwFont)
    R.id.btn_nggramArchiveMode -> intArrayOf(R.string.NggramSearchKwArchive, R.string.NggramSearchKwArchivePull)
    // Telegram X's Archive settings, a row of Chat list › Archive now (its own rows: TgxSearchIndex)
    R.id.btn_archiveSettings -> intArrayOf(R.string.NggramSearchKwArchive)
    R.id.btn_nggramShowPeerIds, R.id.btn_nggramProfileTab -> intArrayOf(R.string.NggramSearchKwProfile)
    R.id.btn_nggramProfileLocalTime -> intArrayOf(R.string.NggramSearchKwLocalTime)
    R.id.btn_nggramUndoSend, R.id.btn_nggramUndoSendVoice, R.id.btn_nggramUndoSendBubbles, R.id.btn_nggramUndoSendNewest -> intArrayOf(R.string.NggramSearchKwUnsend, R.string.NggramSearchKwDelaySend)
    R.id.btn_nggramForwardSender -> intArrayOf(R.string.NggramSearchKwForward)
    R.id.btn_nggramQuickResults, R.id.btn_nggramQuickResultsHelp -> intArrayOf(R.string.NggramSearchKwQuickResults)
    R.id.btn_nggramShareOptions -> intArrayOf(R.string.NggramSearchKwShareOptions)
    R.id.btn_nggramMessageMenu, R.id.btn_nggramChatMenu, R.id.btn_nggramSideMenu, R.id.btn_nggramRowMenu, R.id.btn_nggramProfileMenu,
    R.id.btn_nggramAttachTabs -> intArrayOf(R.string.NggramSearchKwArrangeMenu)
    R.id.btn_nggramTextSelectDrag -> intArrayOf(R.string.NggramSearchKwSelectText)
    R.id.btn_nggramDoubleTapReact -> intArrayOf(R.string.NggramSearchKwDoubleTap)
    R.id.btn_nggramDoubleTapReaction -> intArrayOf(R.string.NggramSearchKwDoubleTap, R.string.NggramSearchKwDefaultReaction)
    R.id.btn_nggramEmojiCategorySwipe -> intArrayOf(R.string.NggramSearchKwEmojiSwipe, R.string.NggramSearchKwEmoji)
    // Telegram X's rows on Message box and sending and under Profiles
    R.id.btn_hideChatKeyboard -> intArrayOf(R.string.NggramSearchKwKeyboard)
    R.id.btn_markdown -> intArrayOf(R.string.NggramSearchKwMarkdown)
    R.id.btn_mosaic -> intArrayOf(R.string.NggramSearchKwAlbum)
    R.id.btn_separateMedia -> intArrayOf(R.string.NggramSearchKwSharedMedia, R.string.NggramSearchKwProfile)
    R.id.btn_nggramMessageBox -> intArrayOf(R.string.NggramSearchKwKeyboard)
    R.id.btn_nggramGestures -> intArrayOf(R.string.NggramSearchKwSwipes, R.string.NggramSearchKwDoubleTap)
    // Found by Telegram's name for it too
    R.id.btn_nggramXDrivePage, R.id.btn_nggramXDrive, R.id.btn_nggramXDriveOpensChat, R.id.btn_nggramXDriveAutoSort,
    R.id.btn_nggramXDriveHideSecrets -> intArrayOf(R.string.NggramSearchKwXDrive)
    R.id.btn_nggramChatCallButtons -> intArrayOf(R.string.NggramSearchKwCalls)
    R.id.btn_nggramBotButtonIcons -> intArrayOf(R.string.NggramSearchKwBotButtons, R.string.NggramSearchKwIcons)
    R.id.btn_nggramActivityShow, R.id.btn_nggramActivityReactions, R.id.btn_nggramActivityMuted, R.id.btn_nggramActivityDiscussion,
    R.id.btn_nggramActivityLookBack, R.id.btn_nggramActivityBadge,
    R.id.btn_nggramActivityHidden, R.id.btn_nggramActivityClearAll -> intArrayOf(R.string.NggramSearchKwActivity)
    R.id.btn_nggramSectionActivity -> intArrayOf(R.string.NggramSearchKwActivity, R.string.NggramSearchKwLater)
    R.id.btn_nggramSectionCheckIn -> intArrayOf(R.string.NggramSearchKwCheckIn)
    R.id.btn_nggramSectionKeywords, R.id.btn_nggramKeywordAlerts, R.id.btn_nggramKeywordAdd, R.id.btn_nggramKeywordChannels -> intArrayOf(R.string.NggramSearchKwKeywords)
    R.id.btn_nggramActivityNavBar -> intArrayOf(R.string.NggramSearchKwActivity, R.string.NggramSearchKwNavBar)
    R.id.btn_nggramLaterRow, R.id.btn_nggramLaterRaise, R.id.btn_nggramLaterWakeEarly, R.id.btn_nggramLaterExact,
    R.id.btn_nggramLaterChannel -> intArrayOf(R.string.NggramSearchKwLater)
    R.id.btn_nggramCheckInTimer, R.id.btn_nggramCheckInGrace, R.id.btn_nggramCheckInRadius, R.id.btn_nggramCheckInLocation,
    R.id.btn_nggramCheckInBattery, R.id.btn_nggramCheckInFollowUp -> intArrayOf(R.string.NggramSearchKwCheckIn)
    else -> NONE
  }

  /** A row of a Compose-only NGgram page: its key in the recent searches, the result, its words. */
  class Item(val key: String, val hit: NggramSearchHit, val kw: IntArray)

  /**
   * The Navigation bar page (Chat list > Navigation bar), titles in the app language. Compose in both looks, so a result
   * opens it itself; the classic look's bar has only its tabs there (the switch is the Chat list row's).
   */
  fun navBar(expressive: Boolean): List<Item> {
    val section = NggramSettingsController.SECTION_CHAT_LIST
    val pathParts = listOf(Lang.getString(R.string.NggramChatList), Lang.getString(R.string.NggramBottomNavOption))
    val path = Lang.getString(R.string.NggramSettingsSearchPath, pathParts[0], pathParts[1])
    val kw = intArrayOf(R.string.NggramSearchKwNavBar)
    val icon = R.drawable.baseline_forum_24
    val firstTab = try {
      NggramNavToolbar.orderedKeys().firstOrNull()
    } catch (t: Throwable) {
      null
    }
    fun item(name: String, id: Int, title: Int, key: String?, words: IntArray = kw): Item {
      val text = Lang.getString(title)
      val open: (ViewController<*>) -> ViewController<*> = { from ->
        NggramComposeController.create(from.context(), from.tdlib(), NggramPage.NAV_BAR, id, key)
      }
      return Item("x:navbar/$name", NggramSearchHit(NggramPage.NAV_BAR, section, 0, id, key, false, icon, text, text.lowercase(), path, pathParts = pathParts, open = open), words)
    }
    // Activity's tab row, while it is on (the page shows it only then)
    val activity = if (com.dpkydv.nggram.activity.NggramActivity.isOn()) {
      listOf(item("activity", R.id.btn_nggramNavBarTab, R.string.NggramActivity, "activity", intArrayOf(R.string.NggramSearchKwNavBar, R.string.NggramSearchKwActivity)))
    } else {
      emptyList()
    }
    if (!expressive) {
      return listOf(
        item("tabs", R.id.btn_nggramNavBarTab, R.string.NggramNavBarTabs, firstTab),
        item("reset", R.id.btn_nggramNavBarReset, R.string.NggramNavBarReset, null)
      ) + activity
    }
    return listOf(
      item("switch", R.id.btn_nggramBottomNav, R.string.NggramBottomNavOption, null),
      item("style", R.id.btn_nggramNavBarStyle, R.string.NggramNavBarStyle, null),
      item("glide", R.id.btn_nggramNavGlide, R.string.NggramNavGlide, null),
      item("scroll", R.id.btn_nggramNavBarScroll, R.string.NggramNavBarScroll, null, intArrayOf(R.string.NggramSearchKwNavBar, R.string.NggramSearchKwNavScroll)),
      item("tabs", R.id.btn_nggramNavBarTab, R.string.NggramNavBarTabs, firstTab),
      item("profile", R.id.btn_nggramNavBarProfile, R.string.NggramNavBarProfile, null),
      item("accountSwipe", R.id.btn_nggramNavAccountSwipe, R.string.NggramAccountSwipe, null, intArrayOf(R.string.NggramSearchKwNavBar, R.string.NggramSearchKwAccounts)),
      item("hideDrawer", R.id.btn_nggramNavBarHideDrawer, R.string.NggramNavBarHideDrawer, null),
      item("reset", R.id.btn_nggramNavBarReset, R.string.NggramNavBarReset, null)
    ) + activity
  }

  /**
   * Colors and night mode's custom rows (the swatches, the style, More colors), drawn only by the Compose page and only
   * while Custom is picked.
   */
  fun customColors(): List<Item> {
    if (!NggramColorSource.isAvailable() || NggramSettings.instance().colorSource() != NggramSettings.COLOR_SOURCE_CUSTOM) {
      return emptyList()
    }
    val section = NggramSettingsController.SECTION_COLORS_NIGHT
    val pathParts = listOf(Lang.getString(R.string.NggramAppearance), Lang.getString(R.string.NggramColorsNight))
    val path = Lang.getString(R.string.NggramSettingsSearchPath, pathParts[0], pathParts[1])
    val kw = intArrayOf(R.string.NggramSearchKwColors, R.string.NggramSearchKwMaterialYou)
    // [key]: the custom row's key on the page (AppearanceColors.colorSource), so the result points at it
    fun item(name: String, id: Int, title: Int, key: String?): Item {
      val text = Lang.getString(title)
      return Item("x:colors/$name", NggramSearchHit(NggramPage.COLORS_NIGHT, section, 0, id, key, false, R.drawable.baseline_palette_24, text, text.lowercase(), path, pathParts = pathParts), kw)
    }
    val hasHue = !NggramColorSource.isMonochrome() // Monochrome hides the colors (AppearanceColors.kt)
    return listOfNotNull(
      if (hasHue) item("seed", R.id.btn_nggramColorSeed, R.string.NggramColorsSeed, "colors_seed") else null,
      // Christmas colors have no styles (AppearanceColors.kt)
      if (NggramSettings.instance().colorSeed() != NggramColorSource.CHRISTMAS) item("style", R.id.btn_nggramColorStyle, R.string.NggramColorsStyle, "colors_style") else null,
      if (hasHue) item("more", R.id.btn_nggramColorMore, R.string.NggramColorsMore, null) else null
    )
  }

  /**
   * Chat style's own controls (Appearance > Chat style: NggramChatStylePanel, or NggramChatLook's rows in the classic look),
   * in both looks. Not an NGgram settings page: a result opens it itself ([NggramSearchHit.open]).
   */
  fun messageStyle(): List<Item> {
    val section = NggramSettingsController.SECTION_APPEARANCE
    val pathParts = listOf(Lang.getString(R.string.NggramAppearance), Lang.getString(R.string.NggramChatStyle))
    val path = Lang.getString(R.string.NggramSettingsSearchPath, pathParts[0], pathParts[1])
    fun item(name: String, title: Int, words: IntArray, tool: Int): Item {
      val open: (ViewController<*>) -> ViewController<*> = { from -> chatStyle(from.context(), from.tdlib(), tool) }
      val text = Lang.getString(title)
      // The page's row on Appearance stands for them: without a page to open, a result points at it
      return Item(
        "x:look/$name",
        NggramSearchHit(NggramPage.APPEARANCE, section, 0, R.id.btn_nggramChatLook, null, false, R.drawable.baseline_palette_24, text, text.lowercase(), path, pathParts = pathParts, open = open),
        words
      )
    }
    val bubbles = intArrayOf(R.string.NggramSearchKwBubbles)
    return listOf(
      item("wallpaper", R.string.NggramWallpaper, intArrayOf(R.string.NggramSearchKwWallpaper), NggramChatStylePanel.WALLPAPER),
      item("textSize", R.string.NggramTextSize, intArrayOf(R.string.NggramSearchKwFont), NggramChatStylePanel.SIZES),
      item("stickerSize", R.string.NggramStickerSize, intArrayOf(R.string.NggramSearchKwStickers), NggramChatStylePanel.SIZES),
      item("emojiSize", R.string.NggramEmojiSize, intArrayOf(R.string.NggramSearchKwEmoji), NggramChatStylePanel.SIZES),
      item("bubbleCorners", R.string.NggramBubbleCorners, bubbles, NggramChatStylePanel.BUBBLES),
      item("mergedCorners", R.string.NggramBubbleMergedCorners, bubbles, NggramChatStylePanel.BUBBLES),
      item("bubbleTail", R.string.NggramBubbleTail, bubbles, NggramChatStylePanel.BUBBLES),
      item("avatarAtLast", R.string.NggramAvatarAtLast, intArrayOf(R.string.NggramSearchKwProfile), NggramChatStylePanel.AVATARS),
      item("avatarInline", R.string.NggramAvatarInline, intArrayOf(R.string.NggramSearchKwProfile), NggramChatStylePanel.AVATARS)
    ) + if (!NggramExpressive.isEnabled()) emptyList() else listOf( // in the classic look they are rows of Appearance
      item("bubblesChats", R.string.NggramBubblesChats, bubbles, NggramChatStylePanel.BUBBLES),
      item("bubblesChannels", R.string.NggramBubblesChannels, bubbles, NggramChatStylePanel.BUBBLES),
      item("avatarShape", R.string.NggramAvatarCorners, intArrayOf(R.string.NggramSearchKwAvatarShape), NggramChatStylePanel.AVATARS),
      item("avatarTint", R.string.NggramAvatarTint, intArrayOf(R.string.NggramSearchKwColors, R.string.NggramSearchKwProfile), NggramChatStylePanel.AVATARS),
      item("buttonShape", R.string.NggramChatFabsAvatarShape, intArrayOf(R.string.NggramSearchKwAvatarShape), NggramChatStylePanel.AVATARS),
      item("seconds", R.string.NggramShowSeconds, intArrayOf(), NggramChatStylePanel.TIME),
      item("hideMediaTime", R.string.NggramHideMediaTime, intArrayOf(), NggramChatStylePanel.TIME),
      item("timeAtBottom", R.string.NggramPlainTimeBottom, intArrayOf(), NggramChatStylePanel.TIME)
    )
  }
}
