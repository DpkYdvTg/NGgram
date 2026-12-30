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

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.dpkydv.nggram.NggramSettingsController
import com.dpkydv.nggram.compose.pages.ActivityPage
import com.dpkydv.nggram.compose.pages.AppearancePage
import com.dpkydv.nggram.compose.pages.BackupPage
import com.dpkydv.nggram.compose.pages.ChatActionsPage
import com.dpkydv.nggram.compose.pages.ChatListPage
import com.dpkydv.nggram.compose.pages.FiltersPage
import com.dpkydv.nggram.compose.pages.HiddenPeoplePage
import com.dpkydv.nggram.compose.pages.HistoryPage
import com.dpkydv.nggram.compose.pages.InputButtonsPage
import com.dpkydv.nggram.compose.pages.LargeScreensPage
import com.dpkydv.nggram.compose.pages.MainPage
import com.dpkydv.nggram.compose.pages.MessageBoxPage
import com.dpkydv.nggram.compose.pages.MessageMenuPage
import com.dpkydv.nggram.compose.pages.MessagesPage
import com.dpkydv.nggram.compose.pages.NavBarPage
import com.dpkydv.nggram.compose.pages.PrivacyPage
import com.dpkydv.nggram.compose.pages.SideMenuPage
import com.dpkydv.nggram.compose.pages.TranslateTargetPage
import com.dpkydv.nggram.compose.pages.TranslationPage
import com.dpkydv.nggram.compose.pages.UniversalSearchPage
import com.dpkydv.nggram.compose.pages.UpdatesPage
import com.dpkydv.nggram.compose.pages.WhatsNewPage
import com.dpkydv.nggram.compose.pages.WordFiltersPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R
import org.thunderdog.challegram.navigation.ViewController

/** NGgram's Compose settings pages. Never renumber: add new pages at the end. */
enum class NggramPage {
  MAIN, APPEARANCE, CHAT_LIST, MESSAGES, TRANSLATION, SIDE_MENU, PRIVACY, FILTERS, HISTORY, NETWORK, UPDATES, BACKUP,
  MESSAGE_MENU, CHAT_ACTIONS, INPUT_BUTTONS, TRANSLATE_TARGET, WORD_FILTERS, HIDDEN_PEOPLE, WHATS_NEW,
  NAV_BAR, SEARCH, XDRIVE, HEADER_BUTTONS, ACTIVITY, LARGE_SCREENS, CHAT_MENU, STARS, PREMIUM, NAME_COLORS, QUICK_REPLIES, QUICK_REPLY, BUSINESS, BUSINESS_GREETING, BUSINESS_AWAY, BUSINESS_HOURS, BUSINESS_LOCATION, BUSINESS_INTRO, BUSINESS_LINKS, BUSINESS_BOT, VOICE_TO_TEXT, STORY_POST, MY_STICKER_PACKS, CHANNEL_REVENUE, FEED_INTERESTS, MESSAGE_BOX,
  SHARE_OPTIONS, XDRIVE_FOLDER, XDRIVE_ORGANIZE, XDRIVE_SETTINGS, CHECK_IN, KEYWORDS, LOCAL_TIME, XDRIVE_NOTE, QUICK_RESULTS,
  ROW_MENU, PROFILE_MENU, ATTACH_TABS, GUIDE, GUIDE_TOUR, GUIDE_ALL, TEXT_ICONS, MENUS_BARS, COLORS_NIGHT, SUPPORT, GESTURES, CHAT_MENUS, GROUPS_PROFILES;

  companion object {
    /** The page of an NggramSettingsController.SECTION_* (PRIVACY is the Ghost mode page). */
    @JvmStatic
    fun fromSection(section: Int): NggramPage = when (section) {
      NggramSettingsController.SECTION_APPEARANCE -> APPEARANCE
      NggramSettingsController.SECTION_GHOST, NggramSettingsController.SECTION_PRIVACY -> PRIVACY
      NggramSettingsController.SECTION_HISTORY -> HISTORY
      NggramSettingsController.SECTION_MESSAGES -> MESSAGES
      NggramSettingsController.SECTION_BACKUP -> BACKUP
      NggramSettingsController.SECTION_UPDATES -> UPDATES
      NggramSettingsController.SECTION_CHAT_LIST -> CHAT_LIST
      NggramSettingsController.SECTION_TRANSLATION -> TRANSLATION
      NggramSettingsController.SECTION_FILTERS -> FILTERS
      NggramSettingsController.SECTION_ACTIVITY -> ACTIVITY
      NggramSettingsController.SECTION_LARGE_SCREENS -> LARGE_SCREENS
      NggramSettingsController.SECTION_MESSAGE_BOX -> MESSAGE_BOX
      NggramSettingsController.SECTION_VOICE_TO_TEXT -> VOICE_TO_TEXT
      NggramSettingsController.SECTION_XDRIVE -> XDRIVE_SETTINGS
      NggramSettingsController.SECTION_CHECK_IN -> CHECK_IN
      NggramSettingsController.SECTION_KEYWORDS -> KEYWORDS
      NggramSettingsController.SECTION_TEXT_ICONS -> TEXT_ICONS
      NggramSettingsController.SECTION_MENUS_BARS -> MENUS_BARS
      NggramSettingsController.SECTION_COLORS_NIGHT -> COLORS_NIGHT
      NggramSettingsController.SECTION_GESTURES -> GESTURES
      NggramSettingsController.SECTION_CHAT_MENUS -> CHAT_MENUS
      NggramSettingsController.SECTION_GROUPS_PROFILES -> GROUPS_PROFILES
      else -> MAIN
    }
  }
}

/** Shows a page. Each page lives in its own file in compose/pages and takes no parameters. */
@Composable
internal fun NggramPageContent(page: NggramPage) {
  when (page) {
    NggramPage.MAIN -> MainPage()
    NggramPage.APPEARANCE -> AppearancePage()
    NggramPage.CHAT_LIST -> ChatListPage()
    NggramPage.MESSAGES -> MessagesPage()
    NggramPage.TRANSLATION -> TranslationPage()
    NggramPage.SIDE_MENU -> SideMenuPage()
    NggramPage.PRIVACY -> PrivacyPage()
    NggramPage.FILTERS -> FiltersPage()
    NggramPage.HISTORY -> HistoryPage()
    // Retired: its rows are on Data and storage (Download boost, Prefer IPv6) and Proxy (Turn proxy off); nothing opens it
    NggramPage.NETWORK -> Unit
    NggramPage.UPDATES -> UpdatesPage()
    NggramPage.BACKUP -> BackupPage()
    NggramPage.MESSAGE_MENU -> MessageMenuPage()
    NggramPage.CHAT_ACTIONS -> ChatActionsPage()
    NggramPage.INPUT_BUTTONS -> InputButtonsPage()
    NggramPage.TRANSLATE_TARGET -> TranslateTargetPage()
    NggramPage.WORD_FILTERS -> WordFiltersPage()
    NggramPage.HIDDEN_PEOPLE -> HiddenPeoplePage()
    NggramPage.WHATS_NEW -> WhatsNewPage()
    NggramPage.NAV_BAR -> NavBarPage()
    NggramPage.SEARCH -> UniversalSearchPage()
    NggramPage.XDRIVE -> com.dpkydv.nggram.compose.pages.XDrivePage()
    NggramPage.HEADER_BUTTONS -> com.dpkydv.nggram.compose.pages.HeaderButtonsPage()
    NggramPage.ACTIVITY -> ActivityPage()
    NggramPage.LARGE_SCREENS -> LargeScreensPage()
    NggramPage.CHAT_MENU -> com.dpkydv.nggram.compose.pages.ChatMenuPage()
    NggramPage.STARS -> com.dpkydv.nggram.compose.pages.StarsPage()
    NggramPage.PREMIUM -> com.dpkydv.nggram.compose.pages.PremiumPage()
    NggramPage.NAME_COLORS -> com.dpkydv.nggram.compose.pages.NameColorsPage()
    NggramPage.QUICK_REPLIES -> com.dpkydv.nggram.compose.pages.QuickRepliesPage()
    NggramPage.QUICK_REPLY -> com.dpkydv.nggram.compose.pages.QuickReplyPage()
    NggramPage.BUSINESS -> com.dpkydv.nggram.compose.pages.BusinessPage()
    NggramPage.BUSINESS_GREETING -> com.dpkydv.nggram.compose.pages.BusinessGreetingPage()
    NggramPage.BUSINESS_AWAY -> com.dpkydv.nggram.compose.pages.BusinessAwayPage()
    NggramPage.BUSINESS_HOURS -> com.dpkydv.nggram.compose.pages.BusinessHoursPage()
    NggramPage.BUSINESS_LOCATION -> com.dpkydv.nggram.compose.pages.BusinessLocationPage()
    NggramPage.BUSINESS_INTRO -> com.dpkydv.nggram.compose.pages.BusinessIntroPage()
    NggramPage.BUSINESS_LINKS -> com.dpkydv.nggram.compose.pages.BusinessLinksPage()
    NggramPage.BUSINESS_BOT -> com.dpkydv.nggram.compose.pages.BusinessBotPage()
    NggramPage.VOICE_TO_TEXT -> com.dpkydv.nggram.compose.pages.VoiceToTextPage()
    NggramPage.STORY_POST -> com.dpkydv.nggram.compose.pages.StoryPostPage()
    NggramPage.MY_STICKER_PACKS -> com.dpkydv.nggram.compose.pages.MyStickerPacksPage()
    NggramPage.CHANNEL_REVENUE -> com.dpkydv.nggram.compose.pages.ChannelRevenuePage()
    NggramPage.FEED_INTERESTS -> com.dpkydv.nggram.compose.pages.FeedInterestsPage()
    NggramPage.MESSAGE_BOX -> MessageBoxPage()
    NggramPage.SHARE_OPTIONS -> com.dpkydv.nggram.compose.pages.ShareOptionsPage()
    NggramPage.XDRIVE_FOLDER -> com.dpkydv.nggram.compose.pages.XDriveFolderPage()
    NggramPage.XDRIVE_ORGANIZE -> com.dpkydv.nggram.compose.pages.XDriveOrganizePage()
    NggramPage.XDRIVE_SETTINGS -> com.dpkydv.nggram.compose.pages.XDriveSettingsPage()
    NggramPage.CHECK_IN -> com.dpkydv.nggram.compose.pages.CheckInPage()
    NggramPage.KEYWORDS -> com.dpkydv.nggram.compose.pages.KeywordAlertsPage()
    NggramPage.LOCAL_TIME -> com.dpkydv.nggram.compose.pages.LocalTimePage()
    NggramPage.XDRIVE_NOTE -> com.dpkydv.nggram.compose.pages.XDriveNotePage()
    NggramPage.QUICK_RESULTS -> com.dpkydv.nggram.compose.pages.QuickResultsPage()
    NggramPage.ROW_MENU -> com.dpkydv.nggram.compose.pages.ListMenuPage(com.dpkydv.nggram.chats.NggramListMenu.ROW)
    NggramPage.PROFILE_MENU -> com.dpkydv.nggram.compose.pages.ListMenuPage(com.dpkydv.nggram.chats.NggramListMenu.PROFILE)
    NggramPage.ATTACH_TABS -> com.dpkydv.nggram.compose.pages.ListMenuPage(com.dpkydv.nggram.chats.NggramListMenu.ATTACH)
    NggramPage.GUIDE -> com.dpkydv.nggram.compose.pages.GuidePage()
    NggramPage.GUIDE_TOUR -> com.dpkydv.nggram.compose.pages.GuideTourPage()
    NggramPage.GUIDE_ALL -> com.dpkydv.nggram.compose.pages.GuideAllPage()
    NggramPage.TEXT_ICONS -> com.dpkydv.nggram.compose.pages.TextIconsPage()
    NggramPage.MENUS_BARS -> com.dpkydv.nggram.compose.pages.MenusBarsPage()
    NggramPage.COLORS_NIGHT -> com.dpkydv.nggram.compose.pages.ColorsNightPage()
    NggramPage.SUPPORT -> com.dpkydv.nggram.compose.pages.SupportPage()
    NggramPage.GESTURES -> com.dpkydv.nggram.compose.pages.GesturesPage()
    NggramPage.CHAT_MENUS -> com.dpkydv.nggram.compose.pages.ChatMenusPage()
    NggramPage.GROUPS_PROFILES -> com.dpkydv.nggram.compose.pages.GroupsProfilesPage()
  }
}

/**
 * A page that is not rebuilt in Compose yet: a note and a row that opens the classic page ([open] gets the row to
 * point at, from search or a shortcut). Replaced by the page's own content.
 */
@Composable
fun ClassicStubPage(@StringRes title: Int, open: (highlightId: Int) -> ViewController<*>) {
  val host = LocalNggramHost.current
  val highlightId = remember { host.highlightId }
  SettingsPage(title = str(title)) {
    description(s(R.string.NggramComposeStubInfo), "stub")
    group {
      link(id = 0, title = s(R.string.NggramComposeOpenClassic)) {
        host.open(open(highlightId))
      }
    }
  }
}
