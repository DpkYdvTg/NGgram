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
package com.dpkydv.nggram.guide

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.graphics.shapes.RoundedPolygon
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.appearance.NggramFestive
import com.dpkydv.nggram.appearance.NggramShapes
import com.dpkydv.nggram.chats.NggramBookmarksController
import com.dpkydv.nggram.chats.NggramDraftsController
import com.dpkydv.nggram.chats.NggramFeedController
import com.dpkydv.nggram.chats.NggramSavedTopicsController
import com.dpkydv.nggram.compose.NggramComposeController
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.later.NggramLaterController
import com.dpkydv.nggram.search.SettingsLinks
import org.thunderdog.challegram.R
import org.thunderdog.challegram.navigation.ViewController

/**
 * Everything NGgram can do, by subject: Settings › Know NGgram shows it (GuidePage), and What's new opens its rows the same
 * way ([open]). A new feature gets its row here. The same in both designs.
 */
object NggramFeatureList {
  /** [target]: where a tap goes ([open]); null when the feature has no page, its text then says where it is. */
  class Feature(
    @DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val text: Int, val target: String? = null,
    /** Only there with Expressive design, or only with the classic one. */
    val expressiveOnly: Boolean = false, val classicOnly: Boolean = false,
    /** False: not now. */
    val isThere: () -> Boolean = { true }
  )

  class Group(val key: String, @DrawableRes val icon: Int, @StringRes val title: Int, val shape: RoundedPolygon, private val all: List<Feature>) {
    fun features(): List<Feature> {
      val expressive = NggramExpressive.isEnabled()
      return all.filter { (if (expressive) !it.classicOnly else !it.expressiveOnly) && it.isThere() }
    }
  }

  /**
   * [target]: the name a link to a setting has ([SettingsLinks]), whose row then lights up (more than one, with commas: the
   * first that is there now), or one of NGgram's pages that are no setting, with an @.
   */
  @JvmStatic
  fun open(from: ViewController<*>, target: String) {
    val tdlib = from.tdlib()
    if (from.isDestroyed || tdlib == null) {
      return
    }
    val context = from.context()
    when (target) {
      "@BOOKMARKS" -> from.navigateTo(NggramBookmarksController(context, tdlib))
      "@LATER" -> from.navigateTo(NggramLaterController(context, tdlib))
      "@DRAFTS" -> from.navigateTo(NggramDraftsController(context, tdlib))
      "@SAVED" -> from.navigateTo(NggramSavedTopicsController(context, tdlib))
      "@FEED" -> from.navigateTo(NggramFeedController(context, tdlib))
      "@XDRIVE" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.XDRIVE))
      "@NAME_COLORS" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.NAME_COLORS))
      "@GUIDE" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.GUIDE))
      "@QUICK_RESULTS" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.QUICK_RESULTS))
      "@STARS" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.STARS))
      "@SUPPORT" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.SUPPORT))
      "@PREMIUM" -> from.navigateTo(NggramComposeController.create(context, tdlib, NggramPage.PREMIUM))
      else -> SettingsLinks.openFirst(from, target.split(','))
    }
  }

  val GROUPS = listOf(
    Group("privacy", R.drawable.baseline_ghost_24, R.string.NggramAllPrivacy, NggramShapes.CLOVER_8, listOf(
      Feature(R.drawable.baseline_ghost_24, R.string.NggramAllPrivacy1, R.string.NggramAllPrivacy1Text, "GhostMode"),
      Feature(R.drawable.baseline_person_24, R.string.NggramAllPrivacy2, R.string.NggramAllPrivacy2Text, "GhostThisAccount,GhostMode"),
      Feature(R.drawable.baseline_watch_later_24, R.string.NggramAllPrivacy3, R.string.NggramAllPrivacy3Text, "GhostScheduleSend"),
      Feature(R.drawable.baseline_camera_alt_24, R.string.NggramAllPrivacy4, R.string.NggramAllPrivacy4Text, "GhostDontReadStories"),
      Feature(R.drawable.baseline_flash_on_24, R.string.NggramAllPrivacy5, R.string.NggramAllPrivacy5Text),
      Feature(R.drawable.baseline_eye_off_24, R.string.NggramAllPrivacy6, R.string.NggramAllPrivacy6Text, "privacy/hiddenChats"),
      Feature(R.drawable.baseline_eye_off_24, R.string.NggramWnFinger, R.string.NggramWnFingerText, "privacy/hiddenChatsFinger"),
      Feature(R.drawable.baseline_filter_variant_remove_24, R.string.NggramAllPrivacy7, R.string.NggramAllPrivacy7Text, "Filters"),
      Feature(R.drawable.baseline_block_24, R.string.NggramAllPrivacy8, R.string.NggramAllPrivacy8Text, "HiddenPeople"),
      Feature(R.drawable.baseline_block_24, R.string.NggramAllPrivacy9, R.string.NggramAllPrivacy9Text, "HideBlocked"),
      Feature(R.drawable.baseline_close_24, R.string.NggramAllPrivacy10, R.string.NggramAllPrivacy10Text, "HideSponsored"),
      Feature(R.drawable.baseline_eye_off_24, R.string.NggramAllPrivacy11, R.string.NggramAllPrivacy11Text, "privacy/hidePhone"),
      Feature(R.drawable.baseline_link_24, R.string.NggramAllPrivacy12, R.string.NggramAllPrivacy12Text, "ui/cleanLinks"),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllPrivacy13, R.string.NggramAllPrivacy13Text, "privacy/allowScreenshots"),
      Feature(R.drawable.baseline_file_download_24, R.string.NggramAllPrivacy14, R.string.NggramAllPrivacy14Text, "privacy/allowSaving"),
      Feature(R.drawable.baseline_security_24, R.string.NggramAllPrivacy15, R.string.NggramAllPrivacy15Text, "privacy/contentCapture")
    )),
    Group("lost", R.drawable.baseline_history_24, R.string.NggramAllLost, NggramShapes.FLOWER, listOf(
      Feature(R.drawable.baseline_delete_24, R.string.NggramAllLost1, R.string.NggramAllLost1Text, "HistorySaveDeleted"),
      Feature(R.drawable.baseline_edit_24, R.string.NggramAllLost2, R.string.NggramAllLost2Text, "HistorySaveEdits"),
      Feature(R.drawable.baseline_auto_delete_24, R.string.NggramAllLost3, R.string.NggramAllLost3Text, "KeepViewOnce"),
      Feature(R.drawable.baseline_access_time_24, R.string.NggramAllLost4, R.string.NggramAllLost4Text, "SaveLastSeen"),
      Feature(R.drawable.baseline_star_border_24, R.string.NggramAllLost5, R.string.NggramAllLost5Text, "@BOOKMARKS"),
      Feature(R.drawable.baseline_watch_later_24, R.string.NggramAllLost6, R.string.NggramAllLost6Text, "@LATER"),
      Feature(R.drawable.baseline_notifications_off_24, R.string.NggramAllLost7, R.string.NggramAllLost7Text, "LaterRow"),
      Feature(R.drawable.baseline_edit_24, R.string.NggramAllLost8, R.string.NggramAllLost8Text, "@DRAFTS"),
      Feature(R.drawable.baseline_bookmark_24, R.string.NggramAllLost9, R.string.NggramAllLost9Text, "@SAVED"),
      Feature(R.drawable.baseline_file_download_24, R.string.NggramAllLost10, R.string.NggramAllLost10Text)
    )),
    Group("write", R.drawable.baseline_edit_24, R.string.NggramAllWrite, NggramShapes.COOKIE_4, listOf(
      Feature(R.drawable.baseline_keyboard_24, R.string.NggramAllWrite1, R.string.NggramAllWrite1Text, "@QUICK_RESULTS"),
      Feature(R.drawable.baseline_undo_24, R.string.NggramAllWrite2, R.string.NggramAllWrite2Text, "UndoSend"),
      Feature(R.drawable.baseline_schedule_24, R.string.NggramAllWrite3, R.string.NggramAllWrite3Text),
      Feature(R.drawable.baseline_repeat_24, R.string.NggramAllWrite4, R.string.NggramAllWrite4Text),
      Feature(R.drawable.baseline_auto_awesome_24, R.string.NggramAllWrite5, R.string.NggramAllWrite5Text, "AiTools"),
      Feature(R.drawable.baseline_mic_24, R.string.NggramAllWrite6, R.string.NggramAllWrite6Text),
      Feature(R.drawable.baseline_mic_24, R.string.NggramAllWrite7, R.string.NggramAllWrite7Text, "TapToRecord"),
      Feature(R.drawable.baseline_music_note_24, R.string.NggramAllWrite8, R.string.NggramAllWrite8Text),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllWrite9, R.string.NggramAllWrite9Text),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllWrite10, R.string.NggramAllWrite10Text, "InputButtons"),
      Feature(R.drawable.baseline_code_24, R.string.NggramAllWrite11, R.string.NggramAllWrite11Text),
      Feature(R.drawable.baseline_emoticon_outline_24, R.string.NggramAllWrite12, R.string.NggramAllWrite12Text, "WordEmoji"),
      Feature(R.drawable.baseline_tune_24, R.string.NggramAllWrite13, R.string.NggramAllWrite13Text, "InputButtons"),
      Feature(R.drawable.baseline_link_24, R.string.NggramAllWrite14, R.string.NggramAllWrite14Text, "ui/fixLinkPreviews"),
      Feature(R.drawable.baseline_person_24, R.string.NggramAllWrite15, R.string.NggramAllWrite15Text),
      Feature(R.drawable.baseline_reply_24, R.string.NggramAllWrite16, R.string.NggramAllWrite16Text)
    )),
    Group("messages", R.drawable.baseline_chat_bubble_24, R.string.NggramAllMessages, NggramShapes.COOKIE_9, listOf(
      Feature(R.drawable.baseline_gesture_24, R.string.NggramAllMessages1, R.string.NggramAllMessages1Text),
      Feature(R.drawable.baseline_drag_handle_24, R.string.NggramAllMessages2, R.string.NggramAllMessages2Text, "MessageMenu"),
      Feature(R.drawable.baseline_more_horiz_24, R.string.NggramAllMessages3, R.string.NggramAllMessages3Text, "ShortMenus"),
      Feature(R.drawable.baseline_share_24, R.string.NggramAllMessages4, R.string.NggramAllMessages4Text),
      Feature(R.drawable.baseline_reply_24, R.string.NggramAllMessages5, R.string.NggramAllMessages5Text, "SwipeLeft"),
      Feature(R.drawable.baseline_favorite_24, R.string.NggramAllMessages6, R.string.NggramAllMessages6Text, "DoubleTapReaction"),
      Feature(R.drawable.baseline_format_text_24, R.string.NggramAllMessages7, R.string.NggramAllMessages7Text, "TextSelectDrag"),
      Feature(R.drawable.baseline_replay_24, R.string.NggramAllMessages8, R.string.NggramAllMessages8Text, "MessageMenu"),
      Feature(R.drawable.baseline_info_24, R.string.NggramAllMessages9, R.string.NggramAllMessages9Text, "TapTimeDetails"),
      Feature(R.drawable.baseline_access_time_24, R.string.NggramAllMessages10, R.string.NggramAllMessages10Text, "x:look/seconds,ShowSeconds"),
      Feature(R.drawable.baseline_forward_24, R.string.NggramAllMessages11, R.string.NggramAllMessages11Text, "ForwardSender"),
      Feature(R.drawable.baseline_auto_awesome_24, R.string.NggramAllMessages12, R.string.NggramAllMessages12Text, "AiTools"),
      Feature(R.drawable.baseline_delete_sweep_24, R.string.NggramAllMessages13, R.string.NggramAllMessages13Text),
      Feature(R.drawable.baseline_article_24, R.string.NggramAllMessages14, R.string.NggramAllMessages14Text)
    )),
    Group("chats", R.drawable.baseline_archive_24, R.string.NggramAllChats, NggramShapes.PENTAGON, listOf(
      Feature(R.drawable.baseline_image_24, R.string.NggramAllChats1, R.string.NggramAllChats1Text, "ChatListThumbs"),
      Feature(R.drawable.baseline_view_list_24, R.string.NggramAllChats2, R.string.NggramAllChats2Text, "ChatListView"),
      Feature(R.drawable.baseline_archive_24, R.string.NggramAllChats3, R.string.NggramAllChats3Text, "ChatSwipe"),
      Feature(R.drawable.baseline_visibility_24, R.string.NggramAllChats4, R.string.NggramAllChats4Text, "ChatLongPress"),
      Feature(R.drawable.baseline_folder_24, R.string.NggramAllChats5, R.string.NggramAllChats5Text, "folders/startFolder"),
      Feature(R.drawable.baseline_folder_24, R.string.NggramAllChats6, R.string.NggramAllChats6Text, "folders/hideAllChats"),
      Feature(R.drawable.baseline_label_24, R.string.NggramAllChats7, R.string.NggramAllChats7Text),
      Feature(R.drawable.baseline_tune_24, R.string.NggramAllChats8, R.string.NggramAllChats8Text, "HeaderButtons"),
      Feature(R.drawable.baseline_view_list_24, R.string.NggramAllChats9, R.string.NggramAllChats9Text, "BottomNav"),
      Feature(R.drawable.baseline_gesture_24, R.string.NggramAllChats10, R.string.NggramAllChats10Text, "x:navbar/glide", expressiveOnly = true),
      Feature(R.drawable.baseline_person_24, R.string.NggramAllChats11, R.string.NggramAllChats11Text, "x:navbar/accountSwipe", expressiveOnly = true),
      Feature(R.drawable.nggram_menu_24, R.string.NggramAllChats12, R.string.NggramAllChats12Text, "SideMenu"),
      Feature(R.drawable.baseline_person_24, R.string.NggramAllChats13, R.string.NggramAllChats13Text)
    )),
    Group("groups", R.drawable.baseline_forum_24, R.string.NggramAllGroups, NggramShapes.COOKIE_7, listOf(
      Feature(R.drawable.baseline_forum_24, R.string.NggramAllGroups1, R.string.NggramAllGroups1Text),
      Feature(R.drawable.baseline_identifier_24, R.string.NggramAllGroups2, R.string.NggramAllGroups2Text, "ShowPeerIds"),
      Feature(R.drawable.baseline_done_all_24, R.string.NggramAllGroups3, R.string.NggramAllGroups3Text),
      Feature(R.drawable.baseline_group_24, R.string.NggramAllGroups4, R.string.NggramAllGroups4Text),
      Feature(R.drawable.baseline_article_24, R.string.NggramAllGroups5, R.string.NggramAllGroups5Text, "@FEED"),
      Feature(R.drawable.baseline_keyboard_arrow_down_24, R.string.NggramAllGroups6, R.string.NggramAllGroups6Text, "PullToNext"),
      Feature(R.drawable.baseline_favorite_24, R.string.NggramAllGroups7, R.string.NggramAllGroups7Text, "R7ChannelReactions"),
      Feature(R.drawable.baseline_poll_24, R.string.NggramAllGroups8, R.string.NggramAllGroups8Text),
      Feature(R.drawable.baseline_person_add_24, R.string.NggramAllGroups9, R.string.NggramAllGroups9Text, "ApproveAlways"),
      Feature(R.drawable.baseline_alternate_email_24, R.string.NggramAllGroups10, R.string.NggramAllGroups10Text),
      Feature(R.drawable.baseline_chat_bubble_24, R.string.NggramAllGroups11, R.string.NggramAllGroups11Text)
    )),
    Group("media", R.drawable.baseline_camera_alt_24, R.string.NggramAllMedia, NggramShapes.VERY_SUNNY, listOf(
      Feature(R.drawable.baseline_edit_24, R.string.NggramAllMedia1, R.string.NggramAllMedia1Text),
      Feature(R.drawable.baseline_auto_awesome_24, R.string.NggramAllMedia2, R.string.NggramAllMedia2Text),
      Feature(R.drawable.nggram_editor_blur, R.string.NggramAllMedia3, R.string.NggramAllMedia3Text),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllMedia4, R.string.NggramAllMedia4Text, "PhotosHd"),
      Feature(R.drawable.baseline_camera_alt_24, R.string.NggramAllMedia5, R.string.NggramAllMedia5Text, "ui/cameraType"),
      Feature(R.drawable.baseline_videocam_24, R.string.NggramAllMedia6, R.string.NggramAllMedia6Text, "ui/cameraVideo4k"),
      Feature(R.drawable.baseline_camera_alt_24, R.string.NggramAllMedia7, R.string.NggramAllMedia7Text),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllMedia8, R.string.NggramAllMedia8Text),
      Feature(R.drawable.baseline_grid_view_24, R.string.NggramAllMedia9, R.string.NggramAllMedia9Text),
      Feature(R.drawable.baseline_search_24, R.string.NggramAllMedia10, R.string.NggramAllMedia10Text),
      Feature(R.drawable.baseline_videocam_24, R.string.NggramAllMedia11, R.string.NggramAllMedia11Text, "ui/inlineVideo"),
      Feature(R.drawable.baseline_insert_drive_file_24, R.string.NggramAllMedia12, R.string.NggramAllMedia12Text),
      Feature(R.drawable.baseline_drag_handle_24, R.string.NggramAllMedia13, R.string.NggramAllMedia13Text, "AttachTabs")
    )),
    Group("stickers", R.drawable.baseline_emoticon_outline_24, R.string.NggramAllStickers, NggramShapes.HEART, listOf(
      Feature(R.drawable.deproko_baseline_stickers_24, R.string.NggramAllStickers1, R.string.NggramAllStickers1Text, "stickers/myPacks"),
      Feature(R.drawable.baseline_emoticon_outline_24, R.string.NggramAllStickers2, R.string.NggramAllStickers2Text, "stickers/myPacks"),
      Feature(R.drawable.baseline_eye_off_24, R.string.NggramAllStickers3, R.string.NggramAllStickers3Text, "stickers/noPack"),
      Feature(R.drawable.deproko_baseline_gif_24, R.string.NggramAllStickers4, R.string.NggramAllStickers4Text),
      Feature(R.drawable.baseline_file_download_24, R.string.NggramAllStickers5, R.string.NggramAllStickers5Text),
      Feature(R.drawable.baseline_emoticon_outline_24, R.string.NggramAllStickers6, R.string.NggramAllStickers6Text, "EmojiSet"),
      Feature(R.drawable.baseline_gesture_24, R.string.NggramAllStickers7, R.string.NggramAllStickers7Text, "EmojiCategorySwipe"),
      Feature(R.drawable.baseline_access_time_24, R.string.NggramAllStickers8, R.string.NggramAllStickers8Text, "x:look/hideMediaTime,HideMediaTime")
    )),
    Group("sound", R.drawable.baseline_music_note_24, R.string.NggramAllSound, NggramShapes.SUNNY, listOf(
      Feature(R.drawable.baseline_music_note_24, R.string.NggramAllSound1, R.string.NggramAllSound1Text, "ui/playerLyrics"),
      Feature(R.drawable.baseline_translate_24, R.string.NggramAllSound2, R.string.NggramAllSound2Text),
      Feature(R.drawable.baseline_mic_24, R.string.NggramAllSound3, R.string.NggramAllSound3Text, "Speech"),
      Feature(R.drawable.baseline_format_text_24, R.string.NggramAllSound4, R.string.NggramAllSound4Text, "LiveCaptions"),
      Feature(R.drawable.baseline_music_note_24, R.string.NggramAllSound5, R.string.NggramAllSound5Text),
      Feature(R.drawable.baseline_file_download_24, R.string.NggramAllSound6, R.string.NggramAllSound6Text)
    )),
    Group("drive", R.drawable.baseline_cloud_24, R.string.NggramAllDrive, NggramShapes.PUFFY, listOf(
      Feature(R.drawable.baseline_cloud_24, R.string.NggramAllDrive1, R.string.NggramAllDrive1Text, "@XDRIVE"),
      Feature(R.drawable.baseline_auto_awesome_24, R.string.NggramAllDrive2, R.string.NggramAllDrive2Text, "@XDRIVE"),
      Feature(R.drawable.baseline_folder_24, R.string.NggramAllDrive3, R.string.NggramAllDrive3Text, "XDriveAutoSort"),
      Feature(R.drawable.baseline_eye_off_24, R.string.NggramAllDrive4, R.string.NggramAllDrive4Text, "XDriveHideSecrets"),
      Feature(R.drawable.baseline_music_note_24, R.string.NggramAllDrive5, R.string.NggramAllDrive5Text, "@XDRIVE")
    )),
    Group("language", R.drawable.baseline_translate_24, R.string.NggramAllLanguage, NggramShapes.GEM, listOf(
      Feature(R.drawable.baseline_translate_24, R.string.NggramAllLanguage1, R.string.NggramAllLanguage1Text, "TrAutoAll"),
      Feature(R.drawable.baseline_translate_24, R.string.NggramAllLanguage2, R.string.NggramAllLanguage2Text, "TrProvider"),
      Feature(R.drawable.baseline_block_24, R.string.NggramAllLanguage3, R.string.NggramAllLanguage3Text, "TrDoNotTranslate"),
      Feature(R.drawable.baseline_chat_bubble_24, R.string.NggramAllLanguage4, R.string.NggramAllLanguage4Text, "TrStyle")
    )),
    Group("look", R.drawable.baseline_palette_24, R.string.NggramAllLook, NggramShapes.SOFT_BURST, listOf(
      Feature(R.drawable.baseline_palette_24, R.string.NggramAllLook1, R.string.NggramAllLook1Text, "ColorSource", expressiveOnly = true),
      Feature(R.drawable.baseline_palette_24, R.string.NggramAllLook2, R.string.NggramAllLook2Text, "MaterialYou,ColorSource"),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllLook3, R.string.NggramAllLook3Text, "x:look/wallpaper"),
      Feature(R.drawable.baseline_layers_24, R.string.NggramAllLook4, R.string.NggramAllLook4Text, "FrostedBars", expressiveOnly = true),
      Feature(R.drawable.baseline_person_24, R.string.NggramAllLook5, R.string.NggramAllLook5Text, "x:look/avatarShape,AvatarCorners"),
      Feature(R.drawable.baseline_palette_24, R.string.NggramWnTint, R.string.NggramWnTintText, "x:look/avatarTint", expressiveOnly = true),
      Feature(R.drawable.baseline_settings_24, R.string.NggramAllLook6, R.string.NggramAllLook6Text, "SettingsHome", expressiveOnly = true),
      Feature(R.drawable.baseline_sync_24, R.string.NggramAllLook7, R.string.NggramAllLook7Text, "LoadingShapes", expressiveOnly = true),
      Feature(R.drawable.baseline_brightness_2_24, R.string.NggramAllLook8, R.string.NggramAllLook8Text, "NightLook", expressiveOnly = true),
      Feature(R.drawable.baseline_palette_24, R.string.NggramAllLook9, R.string.NggramAllLook9Text, "Themes", classicOnly = true),
      Feature(R.drawable.baseline_apps_24, R.string.NggramAllLook10, R.string.NggramAllLook10Text, "AppIcon"),
      Feature(R.drawable.baseline_apps_24, R.string.NggramAllLook11, R.string.NggramAllLook11Text, "IconPack"),
      Feature(R.drawable.baseline_apps_24, R.string.NggramWnMatch, R.string.NggramWnMatchText, "MatchIconPack"),
      Feature(R.drawable.baseline_format_text_24, R.string.NggramAllLook12, R.string.NggramAllLook12Text, "Font"),
      Feature(R.drawable.baseline_format_text_24, R.string.NggramWnFonts, R.string.NggramWnFontsText, "FontAdd,Font"),
      Feature(R.drawable.baseline_format_text_24, R.string.NggramAllLook13, R.string.NggramAllLook13Text, "AppSize"),
      Feature(R.drawable.baseline_person_24, R.string.NggramAllLook14, R.string.NggramAllLook14Text, "@NAME_COLORS"),
      Feature(R.drawable.baseline_flash_on_24, R.string.NggramAllLook15, R.string.NggramAllLook15Text, "Haptics"),
      Feature(R.drawable.baseline_star_24, R.string.NggramAllLook16, R.string.NggramAllLook16Text, "Holiday", isThere = { NggramFestive.isSeason() })
    )),
    Group("wide", R.drawable.baseline_devices_other_24, R.string.NggramAllWide, NggramShapes.ARCH, listOf(
      Feature(R.drawable.baseline_devices_other_24, R.string.NggramAllWide1, R.string.NggramAllWide1Text, "TwoPane"),
      Feature(R.drawable.baseline_drag_handle_24, R.string.NggramAllWide2, R.string.NggramAllWide2Text, "PaneResizable"),
      Feature(R.drawable.baseline_view_list_24, R.string.NggramAllWide3, R.string.NggramAllWide3Text, "NavRail", expressiveOnly = true),
      Feature(R.drawable.baseline_devices_other_24, R.string.NggramAllWide4, R.string.NggramAllWide4Text, "FoldTabletop,LargeScreens"),
      Feature(R.drawable.baseline_open_in_browser_24, R.string.NggramAllWide5, R.string.NggramAllWide5Text, "OpenBeside"),
      Feature(R.drawable.baseline_gesture_24, R.string.NggramAllWide6, R.string.NggramAllWide6Text, "DragDrop")
    )),
    Group("alerts", R.drawable.baseline_notifications_24, R.string.NggramAllAlerts, NggramShapes.COOKIE_12, listOf(
      Feature(R.drawable.baseline_notifications_24, R.string.NggramAllAlerts1, R.string.NggramAllAlerts1Text, "SectionActivity"),
      Feature(R.drawable.baseline_search_24, R.string.NggramAllAlerts2, R.string.NggramAllAlerts2Text, "SectionKeywords"),
      Feature(R.drawable.baseline_location_on_24, R.string.NggramAllAlerts3, R.string.NggramAllAlerts3Text, "SectionCheckIn"),
      Feature(R.drawable.baseline_notifications_active_24, R.string.NggramAllAlerts4, R.string.NggramAllAlerts4Text, "notif/unifiedPush"),
      Feature(R.drawable.baseline_apps_24, R.string.NggramAllAlerts5, R.string.NggramAllAlerts5Text, "NotificationIcon"),
      Feature(R.drawable.baseline_call_24, R.string.NggramAllAlerts6, R.string.NggramAllAlerts6Text, "settings/calls")
    )),
    Group("plus", R.drawable.baseline_star_24, R.string.NggramAllPlus, NggramShapes.PUFFY_DIAMOND, listOf(
      Feature(R.drawable.baseline_star_24, R.string.NggramAllPlus1, R.string.NggramAllPlus1Text, "@STARS"),
      Feature(R.drawable.baseline_premium_star_24, R.string.NggramAllPlus2, R.string.NggramAllPlus2Text, "@PREMIUM"),
      Feature(R.drawable.baseline_image_24, R.string.NggramAllPlus3, R.string.NggramAllPlus3Text),
      Feature(R.drawable.baseline_work_24, R.string.NggramAllPlus4, R.string.NggramAllPlus4Text, "@PREMIUM"),
      Feature(R.drawable.baseline_apps_24, R.string.NggramAllPlus5, R.string.NggramAllPlus5Text)
    )),
    Group("more", R.drawable.baseline_security_24, R.string.NggramAllMore, NggramShapes.BUN, listOf(
      Feature(R.drawable.baseline_file_download_24, R.string.NggramAllMore1, R.string.NggramAllMore1Text, "data/downloadBoost"),
      Feature(R.drawable.baseline_flash_on_24, R.string.NggramAllMore2, R.string.NggramAllMore2Text, "proxy/fastest"),
      Feature(R.drawable.baseline_link_24, R.string.NggramAllMore3, R.string.NggramAllMore3Text, "proxy/subAuto"),
      Feature(R.drawable.baseline_security_24, R.string.NggramAllMore4, R.string.NggramAllMore4Text, "proxy/offVpn"),
      Feature(R.drawable.baseline_cloud_24, R.string.NggramAllMore5, R.string.NggramAllMore5Text, "CloudBackup"),
      Feature(R.drawable.baseline_system_update_24, R.string.NggramAllMore6, R.string.NggramAllMore6Text, "settings/appUpdates"),
      Feature(R.drawable.baseline_search_24, R.string.NggramAllMore7, R.string.NggramAllMore7Text),
      Feature(R.drawable.baseline_link_24, R.string.NggramAllMore8, R.string.NggramAllMore8Text)
    ))
  )
}
