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
package com.dpkydv.nggram.guide;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.dpkydv.nggram.appearance.NggramExpressive;

import org.thunderdog.challegram.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Settings, About, What's new (WhatsNewPage, the same in both designs): what this Stable brings and what the ones before it
 * brought, most rows opening the feature. Everything NGgram can do is in Know NGgram ({@link NggramFeatureList}). After an update
 * the welcome card shows the highlights (com.dpkydv.nggram.update.NggramUpdateScreen.welcomeIfNeeded). With each Stable
 * {@link #NOW} moves down to {@link #BEFORE}, and the texts with it (nggram_whatsnew.xml).
 */
public final class NggramWhatsNew {
  private NggramWhatsNew () { }

  /** {@code target}: what a tap opens (NggramFeatureList.open), null when there is nothing to open. */
  public static final class Entry {
    public final int icon, title, subtitle;
    public final @Nullable String target;
    private final boolean expressiveOnly;

    Entry (@DrawableRes int icon, @StringRes int title, @StringRes int subtitle, @Nullable String target, boolean expressiveOnly) {
      this.icon = icon;
      this.title = title;
      this.subtitle = subtitle;
      this.target = target;
      this.expressiveOnly = expressiveOnly;
    }
  }

  private static final Entry[] NOW = {
    new Entry(R.drawable.baseline_visibility_24, R.string.NggramWnLive, R.string.NggramWnLiveText, "ChatListView", true),
    new Entry(R.drawable.baseline_gesture_24, R.string.NggramWnGestures, R.string.NggramWnGesturesText, "SwipeLeft", true),
    new Entry(R.drawable.baseline_ghost_24, R.string.NggramWnGhost, R.string.NggramWnGhostText, "GhostMode", true),
    new Entry(R.drawable.baseline_brightness_2_24, R.string.NggramWnNight, R.string.NggramWnNightText, "AutoNightMode", true),
    new Entry(R.drawable.baseline_format_text_24, R.string.NggramWnFonts, R.string.NggramWnFontsText, "FontAdd,Font", false),
    new Entry(R.drawable.baseline_apps_24, R.string.NggramWnMatch, R.string.NggramWnMatchText, "MatchIconPack", false),
    new Entry(R.drawable.baseline_palette_24, R.string.NggramWnTint, R.string.NggramWnTintText, "x:look/avatarTint", true),
    new Entry(R.drawable.baseline_person_24, R.string.NggramWnAccounts, R.string.NggramWnAccountsText, null, true),
    new Entry(R.drawable.baseline_eye_off_24, R.string.NggramWnFinger, R.string.NggramWnFingerText, "privacy/hiddenChatsFinger", false),
    new Entry(R.drawable.baseline_layers_24, R.string.NggramWnGlass, R.string.NggramWnGlassText, "FrostedBars", true),
    new Entry(R.drawable.baseline_translate_24, R.string.NggramWnLanguages, R.string.NggramWnLanguagesText, null, false),
    new Entry(R.drawable.baseline_favorite_24, R.string.NggramWnSupport, R.string.NggramWnSupportText, "@SUPPORT", false)
  };

  private static final Entry[] BEFORE = {
    new Entry(R.drawable.baseline_settings_24, R.string.NggramWnSettings, R.string.NggramWnSettingsText, "SettingsHome", true),
    new Entry(R.drawable.baseline_image_24, R.string.NggramWnChatStyle, R.string.NggramWnChatStyleText, "x:look/wallpaper", false),
    new Entry(R.drawable.baseline_edit_24, R.string.NggramWnEditor, R.string.NggramWnEditorText, null, true),
    new Entry(R.drawable.baseline_add_24, R.string.NggramWnPictures, R.string.NggramWnPicturesText, null, false),
    new Entry(R.drawable.baseline_layers_24, R.string.NggramWnFrosted, R.string.NggramWnFrostedText, "FrostedBars", true),
    new Entry(R.drawable.baseline_person_24, R.string.NggramWnShapes, R.string.NggramWnShapesText, "x:look/avatarShape,AvatarCorners", false),
    new Entry(R.drawable.baseline_drag_handle_24, R.string.NggramWnMenus, R.string.NggramWnMenusText, "MessageMenu", false),
    new Entry(R.drawable.baseline_gesture_24, R.string.NggramWnHold, R.string.NggramWnHoldText, null, false),
    new Entry(R.drawable.baseline_poll_24, R.string.NggramWnAttach, R.string.NggramWnAttachText, "AttachTabs", false),
    new Entry(R.drawable.baseline_article_24, R.string.NggramWnFeed, R.string.NggramWnFeedText, "@FEED", true),
    new Entry(R.drawable.baseline_forum_24, R.string.NggramWnTopics, R.string.NggramWnTopicsText, null, false),
    new Entry(R.drawable.baseline_archive_24, R.string.NggramWnSwipe, R.string.NggramWnSwipeText, "ChatSwipe", false),
    new Entry(R.drawable.baseline_sync_24, R.string.NggramWnLoading, R.string.NggramWnLoadingText, "LoadingShapes", true),
    new Entry(R.drawable.deproko_baseline_stickers_24, R.string.NggramWnStickers, R.string.NggramWnStickersText, "stickers/noPack", false),
    new Entry(R.drawable.baseline_explore_24, R.string.NggramWnGuide, R.string.NggramWnGuideText, "@GUIDE", false),
    new Entry(R.drawable.baseline_image_24, R.string.NggramWnPreviews, R.string.NggramWnPreviewsText, "ChatListThumbs", false),
    new Entry(R.drawable.baseline_emoticon_outline_24, R.string.NggramWnFace, R.string.NggramWnFaceText, "stickers/myPacks", false),
    new Entry(R.drawable.baseline_grid_view_24, R.string.NggramWnGrid, R.string.NggramWnGridText, null, false),
    new Entry(R.drawable.baseline_music_note_24, R.string.NggramWnSing, R.string.NggramWnSingText, null, false),
    new Entry(R.drawable.baseline_videocam_24, R.string.NggramWnFrame, R.string.NggramWnFrameText, null, false),
    new Entry(R.drawable.baseline_keyboard_24, R.string.NggramWnQuick, R.string.NggramWnQuickText, "@QUICK_RESULTS", false),
    new Entry(R.drawable.baseline_link_24, R.string.NggramWnLinks, R.string.NggramWnLinksText, null, false)
  };

  /** This Stable's news; what only Expressive design has is left out with the classic one. */
  public static List<Entry> now () {
    return shown(NOW);
  }

  public static List<Entry> before () {
    return shown(BEFORE);
  }

  private static List<Entry> shown (Entry[] entries) {
    final boolean expressive = NggramExpressive.isEnabled();
    final List<Entry> result = new ArrayList<>(entries.length);
    for (Entry entry : entries) {
      if (expressive || !entry.expressiveOnly) {
        result.add(entry);
      }
    }
    return result;
  }
}
