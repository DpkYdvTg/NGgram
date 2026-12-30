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
package com.dpkydv.nggram.update

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dpkydv.nggram.NggramSettingsController
import com.dpkydv.nggram.activity.NggramActivity
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.compose.NggramSettingsPages
import com.dpkydv.nggram.guide.NggramFeatureList
import com.dpkydv.nggram.later.NggramLaterController
import org.thunderdog.challegram.BuildConfig
import org.thunderdog.challegram.R
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.unsorted.Settings

/**
 * NGgram's own big features, as the update screen's highlights show them ([NggramUpdateScreen]): an icon, a line on
 * what each does and where Try it takes you. A line of the notes' Highlights section that names one ("Undo send: …")
 * gets its icon and, in the welcome, its Try it. Settings → NGgram → What's new opens them the same way.
 */
enum class NggramFeature(@DrawableRes val icon: Int, @StringRes val title: Int, @StringRes val info: Int) {
  ACTIVITY(R.drawable.baseline_notifications_24, R.string.NggramActivity, R.string.NggramWelcomeActivityInfo),
  UNDO_SEND(R.drawable.baseline_undo_24, R.string.NggramUndoSend, R.string.NggramWelcomeUndoSendInfo),
  CHECK_IN(R.drawable.baseline_location_on_24, R.string.NggramCheckIn, R.string.NggramWelcomeCheckInInfo),
  LATER(R.drawable.baseline_watch_later_24, R.string.NggramLater, R.string.NggramWelcomeLaterInfo),
  SETTINGS(R.drawable.baseline_settings_24, R.string.NggramWnSettings, R.string.NggramWnSettingsText),
  CHAT_STYLE(R.drawable.baseline_palette_24, R.string.NggramWnChatStyle, R.string.NggramWnChatStyleText),
  AVATAR_SHAPE(R.drawable.baseline_person_24, R.string.NggramWnShapes, R.string.NggramWnShapesText),
  CHAT_SWIPE(R.drawable.baseline_archive_24, R.string.NggramWnSwipe, R.string.NggramWnSwipeText),
  GUIDE(R.drawable.baseline_explore_24, R.string.NggramWnGuide, R.string.NggramWnGuideText),
  LIVE(R.drawable.baseline_visibility_24, R.string.NggramWnLive, R.string.NggramWnLiveText),
  GESTURES(R.drawable.baseline_gesture_24, R.string.NggramWnGestures, R.string.NggramWnGesturesText),
  NIGHT(R.drawable.baseline_brightness_2_24, R.string.NggramWnNight, R.string.NggramWnNightText),
  FONTS(R.drawable.baseline_format_text_24, R.string.NggramWnFonts, R.string.NggramWnFontsText),
  HIDDEN_FINGER(R.drawable.baseline_eye_off_24, R.string.NggramWnFinger, R.string.NggramWnFingerText);

  /**
   * Try it, from [from]: Activity (its tab when the navigation bar has one; its switch in Activity and reminders while
   * it is off), Undo send's delay in Message box and sending (off until one is picked), Check In's part of Activity
   * and reminders (it starts from a chat's ⋮ menu), the Later page.
   */
  fun open(from: ViewController<*>) {
    val tdlib = from.tdlib()
    if (from.isDestroyed || tdlib == null) {
      return
    }
    val context = from.context()
    when (this) {
      ACTIVITY -> if (NggramActivity.isOn()) {
        NggramActivity.open(from)
      } else {
        from.navigateTo(NggramSettingsPages.open(context, tdlib, NggramSettingsController.SECTION_ACTIVITY, R.id.btn_nggramActivityShow))
      }
      UNDO_SEND -> from.navigateTo(NggramSettingsPages.open(context, tdlib, NggramSettingsController.SECTION_MESSAGE_BOX, R.id.btn_nggramUndoSend))
      CHECK_IN -> from.navigateTo(NggramSettingsPages.open(context, tdlib, NggramSettingsController.SECTION_CHECK_IN, R.id.btn_nggramCheckInTimer))
      LATER -> from.navigateTo(NggramLaterController(context, tdlib))
      SETTINGS -> NggramFeatureList.open(from, "SettingsHome")
      CHAT_STYLE -> NggramFeatureList.open(from, "x:look/wallpaper")
      AVATAR_SHAPE -> NggramFeatureList.open(from, "x:look/avatarShape,AvatarCorners")
      CHAT_SWIPE -> NggramFeatureList.open(from, "ChatSwipe")
      GUIDE -> NggramFeatureList.open(from, "@GUIDE")
      LIVE -> NggramFeatureList.open(from, "ChatListView")
      GESTURES -> NggramFeatureList.open(from, "SwipeLeft")
      NIGHT -> NggramFeatureList.open(from, "AutoNightMode")
      FONTS -> NggramFeatureList.open(from, "FontAdd,Font")
      HIDDEN_FINGER -> NggramFeatureList.open(from, "privacy/hiddenChatsFinger")
    }
  }

  companion object {
    private val CHECK_IN_NAME = Regex("\\bcheck[ -]?in\\b")

    /** The feature a highlight's name is about ("Undo Send", "Check-in", "Later (snooze and reminders)"), or null. */
    fun of(name: String): NggramFeature? {
      val words = name.lowercase()
      return when {
        words.contains("activity") -> ACTIVITY
        words.contains("undo") || words.contains("unsend") -> UNDO_SEND
        CHECK_IN_NAME.containsMatchIn(words) -> CHECK_IN
        words == "later" || words.startsWith("later ") -> LATER
        words == "chat style" -> CHAT_STYLE
        words == "know nggram" -> GUIDE
        else -> null
      }
    }
  }
}

/**
 * When the welcome after an update shows ([NggramUpdateScreen.welcomeIfNeeded]): once per version, never after a fresh
 * install. The highlights built into the app ([BUILT_IN]) show in the first welcome after they changed (with the
 * installed build's notes under them); later versions show no welcome until [HIGHLIGHTS_VERSION] is raised, so the
 * update card's notes are not repeated after every build. Local state, not in backups.
 */
internal object NggramWelcome {
  /** The version whose welcome was shown (or skipped: a version with no new [BUILT_IN] set). */
  private const val KEY_CODE = "nggram_welcome_code"

  /** The [BUILT_IN] set the user has seen. */
  private const val KEY_HIGHLIGHTS = "nggram_welcome_highlights"

  /** Raise when [BUILT_IN] changes, so the next update shows the new set once. */
  private const val HIGHLIGHTS_VERSION = 3

  /** 0.31.0's highlights, the welcome's carousel: the settings' live pictures and the night page are Expressive design's. */
  val BUILT_IN: List<NggramFeature>
    get() = if (NggramExpressive.isEnabled()) listOf(NggramFeature.LIVE, NggramFeature.GESTURES, NggramFeature.NIGHT, NggramFeature.FONTS) else listOf(NggramFeature.FONTS, NggramFeature.HIDDEN_FINGER, NggramFeature.GUIDE)

  private val pmc
    get() = Settings.instance().pmc()

  /**
   * Whether this version's welcome is still to come: for everyone, an update from any earlier build (Stable or CI, which
   * kept no record) and a fresh install alike (there it introduces NGgram's big features, once logged in).
   */
  fun isDue(): Boolean = pmc.getInt(KEY_CODE, 0) < BuildConfig.ORIGINAL_VERSION_CODE

  /** Whether this version's welcome shows [BUILT_IN] (with Try it); when false there is no welcome to show. */
  fun builtInDue(): Boolean = pmc.getInt(KEY_HIGHLIGHTS, 0) < HIGHLIGHTS_VERSION

  /** This version's welcome was shown ([builtIn]: with [BUILT_IN]), or there is none to show ([builtIn] false). */
  fun done(builtIn: Boolean) {
    pmc.putInt(KEY_CODE, BuildConfig.ORIGINAL_VERSION_CODE)
    if (builtIn) {
      pmc.putInt(KEY_HIGHLIGHTS, HIGHLIGHTS_VERSION)
    }
  }

}
