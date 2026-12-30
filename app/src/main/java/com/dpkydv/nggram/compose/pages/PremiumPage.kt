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

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.dpkydv.nggram.NggramSettingsController
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.PromptSpec
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.NggramSettingsPages
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.R
import org.thunderdog.challegram.component.popups.ModernActionedLayout
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.tool.Screen
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.ui.EmojiStatusSelectorEmojiPage
import org.thunderdog.challegram.ui.SettingsArchiveChatListController
import org.thunderdog.challegram.ui.SettingsFoldersController
import org.thunderdog.challegram.ui.SettingsPrivacyKeyController
import java.util.concurrent.TimeUnit

/**
 * NGgram: Telegram Premium in one place. The account's state and a gift code, then every Premium setting NGgram has
 * (each opens the screen it lives on, or is a switch here), the limits Premium raises, and what Premium includes with
 * where each part is in NGgram. Rows that need Premium are greyed out without it. Buying Premium stays in the official
 * app, as buying Stars does.
 */
@Composable
fun PremiumPage() {
  val host = LocalNggramHost.current
  val tdlib = host.tdlib
  var premiumState by remember { mutableStateOf<TdApi.PremiumState?>(null) }
  var features by remember { mutableStateOf<TdApi.PremiumFeatures?>(null) }
  var newChat by remember { mutableStateOf<TdApi.NewChatPrivacySettings?>(null) }
  var readDate by remember { mutableStateOf<TdApi.ReadDatePrivacySettings?>(null) }
  var archive by remember { mutableStateOf<TdApi.ArchiveChatListSettings?>(null) }
  var noAds by remember { mutableStateOf<Boolean?>(null) }
  var adsBusy by remember { mutableStateOf(false) }
  var tagsOn by remember { mutableStateOf<Boolean?>(null) }
  var tagsBusy by remember { mutableStateOf(false) }
  var giftSettings by remember { mutableStateOf<TdApi.GiftSettings?>(null) }
  var giftBusy by remember { mutableStateOf(false) }
  var boostSlots by remember { mutableStateOf<TdApi.ChatBoostSlots?>(null) }

  // Read again whenever the page gets focus: a screen opened from here (or another device) may have changed them
  DisposableEffect(tdlib, host.version) {
    var active = true
    tdlib.send(TdApi.GetPremiumState()) { result, _ -> if (result != null) UI.post { if (active) premiumState = result } }
    tdlib.send(TdApi.GetPremiumFeatures(null)) { result, _ -> if (result != null) UI.post { if (active) features = result } }
    tdlib.send(TdApi.GetNewChatPrivacySettings()) { result, _ -> if (result != null) UI.post { if (active) newChat = result } }
    tdlib.send(TdApi.GetReadDatePrivacySettings()) { result, _ -> if (result != null) UI.post { if (active) readDate = result } }
    tdlib.send(TdApi.GetArchiveChatListSettings()) { result, _ -> if (result != null) UI.post { if (active) archive = result } }
    tdlib.send(TdApi.GetUserFullInfo(tdlib.myUserId())) { result, _ ->
      if (result != null) UI.post {
        if (active) {
          noAds = !result.hasSponsoredMessagesEnabled
          giftSettings = result.giftSettings
        }
      }
    }
    tdlib.send(TdApi.GetAvailableChatBoostSlots()) { result, _ -> if (result != null) UI.post { if (active) boostSlots = result } }
    tagsOn = null // Telegram's value again (tdlib.areChatFolderTagsEnabled), now that the update has had time to come
    onDispose { active = false }
  }

  SettingsPage(title = str(R.string.NggramPremium)) {
    // Read at use, never kept: the page unlocks as soon as Telegram says the account has Premium
    val premium = tdlib.hasPremium()
    val needs = s(R.string.NggramPremiumNeeds)

    group {
      val state = premiumState?.state?.text?.trim()
      info(1, s(R.string.NggramPremium), if (!premium) s(R.string.NggramPremiumInactive) else if (!state.isNullOrEmpty()) state else s(R.string.NggramPremiumActive), icon = R.drawable.baseline_premium_star_24)
      action(2, s(R.string.NggramPremiumRedeem), s(R.string.NggramPremiumRedeemInfo), icon = R.drawable.baseline_gift_outline_24) {
        host.prompt(PromptSpec(title = s(R.string.NggramPremiumRedeem), hint = s(R.string.NggramPremiumRedeemHint), confirm = s(R.string.NggramPremiumRedeemCheck)) { text ->
          redeemGiftCode(host, text)
        })
      }
      // One Settings: Stars open from here (Premium, Stars and Business are one row on the main page)
      link(3, s(R.string.NggramStars), s(R.string.NggramStarsSummary), icon = R.drawable.baseline_star_24) {
        host.openPage(NggramPage.STARS)
      }
    }
    if (!premium) {
      description(R.string.NggramPremiumInactiveInfo)
    }

    header(R.string.NggramPremiumPrivacy)
    group {
      val canSetMessagePrivacy = premium || tdlib.canSetNewChatPrivacySettings()
      value(10, s(R.string.NggramPremiumWhoCanMessage), if (canSetMessagePrivacy) newChatText(newChat) else needs, icon = R.drawable.baseline_chat_bubble_24, enabled = canSetMessagePrivacy) {
        host.open(SettingsPrivacyKeyController(host.activity, tdlib).apply { setArguments(SettingsPrivacyKeyController.Args.newChatsPrivacy()) })
      }
      val read = readDate
      value(11, s(R.string.NggramPremiumReadTime), if (read == null) "…" else s(if (read.showReadDate) R.string.NggramPremiumReadTimeShown else R.string.NggramPremiumReadTimeHidden), icon = R.drawable.baseline_visibility_24) {
        host.open(SettingsPrivacyKeyController(host.activity, tdlib).apply { setArguments(SettingsPrivacyKeyController.Args(TdApi.UserPrivacySettingShowStatus())) })
      }
      link(12, s(R.string.NggramPremiumVoice), if (premium) s(R.string.NggramPremiumVoiceInfo) else needs, icon = R.drawable.baseline_mic_24, enabled = premium) {
        host.open(SettingsPrivacyKeyController(host.activity, tdlib).apply { setArguments(SettingsPrivacyKeyController.Args(TdApi.UserPrivacySettingAllowPrivateVoiceAndVideoNoteMessages())) })
      }
      val canArchive = premium || tdlib.autoArchiveAvailable()
      val archived = archive
      value(
        13, s(R.string.NggramPremiumArchive),
        if (!canArchive) needs else if (archived == null) "…" else s(if (archived.archiveAndMuteNewChatsFromUnknownUsers) R.string.NggramPremiumArchiveOn else R.string.NggramPremiumArchiveOff),
        icon = R.drawable.baseline_archive_24, enabled = canArchive
      ) {
        host.open(SettingsArchiveChatListController(host.activity, tdlib))
      }
      val adsOff = noAds
      switch(
        14, s(R.string.NggramPremiumNoAds), if (premium) s(R.string.NggramPremiumNoAdsInfo) else needs, icon = R.drawable.baseline_block_24,
        checked = premium && adsOff == true, enabled = premium && adsOff != null && !adsBusy, busy = adsBusy
      ) { on ->
        adsBusy = true
        tdlib.send(TdApi.ToggleHasSponsoredMessagesEnabled(!on)) { _, error ->
          UI.post {
            adsBusy = false
            if (error != null) {
              UI.showError(error)
            } else {
              noAds = on
            }
          }
        }
      }
      // Story stealth mode: a tap turns it on, then stories can be viewed anywhere without being seen
      val nowSeconds = tdlib.currentTime(TimeUnit.SECONDS)
      val stealthUntil = tdlib.storyStealthModeActiveUntilDate()
      val stealthRest = tdlib.storyStealthModeCooldownUntilDate()
      val stealthText = when {
        !premium -> needs
        stealthUntil > nowSeconds -> s(R.string.NggramStealthActiveUntil, Lang.time(stealthUntil.toLong(), TimeUnit.SECONDS))
        stealthRest > nowSeconds -> s(R.string.NggramStealthCooldown, Lang.time(stealthRest.toLong(), TimeUnit.SECONDS))
        else -> s(R.string.NggramStealthReady)
      }
      value(15, s(R.string.NggramStealthTitle), stealthText, icon = R.drawable.baseline_eye_off_24, enabled = premium) {
        com.dpkydv.nggram.chats.NggramStories.activateStealth(tdlib) { host.changed() }
      }
    }

    header(R.string.NggramPremiumProfile)
    group {
      val status = tdlib.myUser()?.emojiStatus
      val statusText = when {
        !premium -> needs
        status == null -> s(R.string.NggramPremiumEmojiStatusNone)
        status.expirationDate > 0 -> s(R.string.NggramPremiumEmojiStatusUntil, Lang.dateYearShortTime(status.expirationDate.toLong(), TimeUnit.SECONDS))
        else -> s(R.string.NggramPremiumEmojiStatusSet)
      }
      value(20, s(R.string.NggramPremiumEmojiStatus), statusText, icon = R.drawable.baseline_emoticon_outline_24, enabled = premium) {
        EmojiStatusSelectorEmojiPage.Wrapper(host.activity, tdlib, host.controller, object : EmojiStatusSelectorEmojiPage.AnimationsEmojiStatusSetDelegate {
          override fun onAnimationStart() = Unit
          override fun onAnimationEnd() = host.changed() // the row's value
          override fun getDestX(): Int = Screen.currentWidth() / 2 // the picked emoji flies to the page title
          override fun getDestY(): Int = Screen.dp(56f)
        }).show()
      }
      val myColor = tdlib.myUser()?.accentColorId ?: 0
      value(
        21, s(R.string.NggramNameColors),
        if (!premium) needs else if (myColor in 0..6) org.thunderdog.challegram.telegram.TdlibAccentColor.getTextRepresentation(myColor) else s(R.string.NggramColorNumber, myColor + 1),
        icon = R.drawable.baseline_palette_24, enabled = premium
      ) {
        host.openPage(NggramPage.NAME_COLORS)
      }
    }

    header(R.string.NggramPremiumChats)
    group {
      val tags = tagsOn ?: tdlib.areChatFolderTagsEnabled()
      switch(
        30, s(R.string.NggramPremiumFolderTags), if (premium) s(R.string.NggramPremiumFolderTagsInfo) else needs, icon = R.drawable.baseline_label_24,
        checked = premium && tags, enabled = premium && !tagsBusy, busy = tagsBusy
      ) { on ->
        tagsBusy = true
        tdlib.send(TdApi.ToggleChatFolderTags(on)) { _, error ->
          UI.post {
            tagsBusy = false
            if (error != null) {
              UI.showError(error)
            } else {
              tagsOn = on
            }
          }
        }
      }
      link(31, s(R.string.NggramPremiumFolders), s(R.string.NggramPremiumFoldersInfo), icon = R.drawable.baseline_folder_24) {
        host.open(SettingsFoldersController(host.activity, tdlib))
      }
      link(32, s(R.string.NggramPremiumSavedTags), if (premium) s(R.string.NggramPremiumSavedTagsInfo) else needs, icon = R.drawable.baseline_bookmark_24) {
        tdlib.ui().openChat(host.controller, tdlib.selfChatId(), null)
      }
      link(33, s(R.string.NggramPremiumTranslation), s(R.string.NggramPremiumTranslationInfo), icon = R.drawable.baseline_translate_24) {
        host.open(NggramSettingsPages.open(host.activity, tdlib, NggramSettingsController.SECTION_TRANSLATION)) // the page of the design in use
      }
    }

    // Telegram Business (included with Premium): each part as NGgram gets it
    header(R.string.NggramPremiumBusiness)
    group {
      link(50, s(R.string.NggramPremiumBusiness), if (premium) s(R.string.NggramPremiumBusinessInfo) else needs, icon = R.drawable.baseline_work_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS)
      }
    }

    // Gifts: the gift button everyone can show; which gifts people may send you is Premium's
    header(R.string.NggramPremiumGifts)
    group {
      val gifts = giftSettings
      fun saveGifts(updated: TdApi.GiftSettings) {
        giftBusy = true
        tdlib.send(TdApi.SetGiftSettings(updated)) { _, error ->
          UI.post {
            giftBusy = false
            if (error != null) {
              UI.showError(error)
            } else {
              giftSettings = updated
            }
          }
        }
      }
      switch(
        40, s(R.string.NggramPremiumGiftButton), s(R.string.NggramPremiumGiftButtonInfo), icon = R.drawable.baseline_gift_outline_24,
        checked = gifts?.showGiftButton == true, enabled = gifts != null && !giftBusy, busy = giftBusy
      ) { on ->
        if (gifts != null) saveGifts(TdApi.GiftSettings(on, gifts.acceptedGiftTypes))
      }
      val types = gifts?.acceptedGiftTypes
      fun accepted(id: Int, title: Int, value: Boolean?, change: (TdApi.AcceptedGiftTypes, Boolean) -> Unit) {
        switch(
          id, s(title), if (premium) null else needs, icon = R.drawable.baseline_gift_outline_24,
          checked = value == true, enabled = premium && gifts != null && !giftBusy, busy = false
        ) { on ->
          if (gifts != null && types != null) {
            val copy = TdApi.AcceptedGiftTypes(types.unlimitedGifts, types.limitedGifts, types.upgradedGifts, types.giftsFromChannels, types.premiumSubscription)
            change(copy, on)
            saveGifts(TdApi.GiftSettings(gifts.showGiftButton, copy))
          }
        }
      }
      accepted(41, R.string.NggramGiftsAcceptUnlimited, types?.unlimitedGifts) { t, on -> t.unlimitedGifts = on }
      accepted(42, R.string.NggramGiftsAcceptLimited, types?.limitedGifts) { t, on -> t.limitedGifts = on }
      accepted(43, R.string.NggramGiftsAcceptUpgraded, types?.upgradedGifts) { t, on -> t.upgradedGifts = on }
      accepted(44, R.string.NggramGiftsAcceptChannels, types?.giftsFromChannels) { t, on -> t.giftsFromChannels = on }
      accepted(45, R.string.NggramGiftsAcceptPremium, types?.premiumSubscription) { t, on -> t.premiumSubscription = on }
    }
    description(R.string.NggramPremiumGiftsInfo)

    // My boosts: the slots Premium gives, what each boosts, until when, and when it can move
    val slots = boostSlots?.slots
    if (premium && !slots.isNullOrEmpty()) {
      header(R.string.NggramPremiumBoosts)
      group {
        val now = tdlib.currentTime(TimeUnit.SECONDS)
        slots.forEachIndexed { index, slot ->
          val boosted = slot.currentlyBoostedChatId
          val title = if (boosted != 0L) tdlib.chatTitle(boosted) else s(R.string.NggramPremiumBoostFree)
          val until = if (slot.expirationDate > 0) s(R.string.NggramPremiumBoostUntil, Lang.dateYearShortTime(slot.expirationDate.toLong(), TimeUnit.SECONDS)) else ""
          val move = if (slot.cooldownUntilDate > now) s(R.string.NggramPremiumBoostMoveAt, Lang.time(slot.cooldownUntilDate.toLong(), TimeUnit.SECONDS)) else null
          val text = listOfNotNull(until.ifEmpty { null }, move).joinToString(" · ")
          if (boosted != 0L) {
            value(300 + index, title, text, icon = R.drawable.baseline_flash_on_24, key = "boost_" + slot.slotId) {
              tdlib.ui().openChat(host.controller, boosted, null)
            }
          } else {
            info(300 + index, title, text.ifEmpty { null }, icon = R.drawable.baseline_flash_on_24, key = "boost_" + slot.slotId)
          }
        }
      }
      description(R.string.NggramPremiumBoostsInfo)
    }

    val data = features
    val limits = data?.limits
    if (!limits.isNullOrEmpty()) {
      header(R.string.NggramPremiumLimits)
      group {
        limits.forEachIndexed { index, limit ->
          val yours = if (premium) limit.premiumValue else limit.defaultValue
          val other = if (premium) limit.defaultValue else limit.premiumValue
          info(
            100 + index, limitName(limit.type),
            s(if (premium) R.string.NggramPremiumLimitYours else R.string.NggramPremiumLimitFree, Lang.formatNumber(yours.toLong()), Lang.formatNumber(other.toLong())),
            key = "limit_" + limit.type.constructor
          )
        }
      }
      description(R.string.NggramPremiumLimitsInfo)
    }

    val list = data?.features
    if (!list.isNullOrEmpty()) {
      header(R.string.NggramPremiumIncluded)
      group {
        list.forEachIndexed { index, feature ->
          val (name, where) = describeFeature(feature)
          info(200 + index, name, where, key = "feature_" + feature.constructor)
        }
      }
      description(R.string.NggramPremiumIncludedInfo)
    }
  }
}

/** A gift code typed or pasted (a t.me/giftcode/ link too): its details with Apply, Telegram X's gift code sheet. */
private fun redeemGiftCode(host: NggramComposeHost, input: String) {
  val code = input.trim().trimEnd('/').substringAfterLast('/')
  if (code.isEmpty()) {
    return
  }
  host.tdlib.send(TdApi.CheckPremiumGiftCode(code)) { info, _ ->
    UI.post {
      if (info != null) {
        ModernActionedLayout.showGiftCode(host.controller, host.tdlib, code, null, info)
      } else {
        UI.showToast(R.string.NggramPremiumRedeemInvalid, Toast.LENGTH_SHORT)
      }
    }
  }
}

private fun newChatText(settings: TdApi.NewChatPrivacySettings?): String = when {
  settings == null -> "…"
  settings.incomingPaidMessageStarCount > 0 -> s(
    R.string.NggramPremiumMessagePaid,
    if (settings.incomingPaidMessageStarCount == 1L) s(R.string.NggramPaidStarsOne) else s(R.string.NggramPaidStarsMany, Lang.formatNumber(settings.incomingPaidMessageStarCount))
  )
  settings.allowNewChatsFromUnknownUsers -> s(R.string.NggramPremiumMessageEverybody)
  else -> s(R.string.NggramPremiumMessageContacts)
}

/** A TDLib type's name in words, for one this page doesn't know yet: "PremiumFeatureNewThing" to "New thing". */
private fun humanize(value: Any, prefix: String): String {
  val words = value.javaClass.simpleName.removePrefix(prefix).replace(Regex("([a-z])([A-Z])"), "$1 $2").lowercase()
  return words.replaceFirstChar { it.uppercase() }
}

private fun limitName(type: TdApi.PremiumLimitType): String = when (type) {
  is TdApi.PremiumLimitTypeSupergroupCount -> s(R.string.NggramPremiumLimitSupergroupCount)
  is TdApi.PremiumLimitTypePinnedChatCount -> s(R.string.NggramPremiumLimitPinnedChatCount)
  is TdApi.PremiumLimitTypeCreatedPublicChatCount -> s(R.string.NggramPremiumLimitCreatedPublicChatCount)
  is TdApi.PremiumLimitTypeSavedAnimationCount -> s(R.string.NggramPremiumLimitSavedAnimationCount)
  is TdApi.PremiumLimitTypeFavoriteStickerCount -> s(R.string.NggramPremiumLimitFavoriteStickerCount)
  is TdApi.PremiumLimitTypeChatFolderCount -> s(R.string.NggramPremiumLimitChatFolderCount)
  is TdApi.PremiumLimitTypeChatFolderChosenChatCount -> s(R.string.NggramPremiumLimitChatFolderChosenChatCount)
  is TdApi.PremiumLimitTypePinnedArchivedChatCount -> s(R.string.NggramPremiumLimitPinnedArchivedChatCount)
  is TdApi.PremiumLimitTypePinnedSavedMessagesTopicCount -> s(R.string.NggramPremiumLimitPinnedSavedMessagesTopicCount)
  is TdApi.PremiumLimitTypeMessageTextLength -> s(R.string.NggramPremiumLimitMessageTextLength)
  is TdApi.PremiumLimitTypeCaptionLength -> s(R.string.NggramPremiumLimitCaptionLength)
  is TdApi.PremiumLimitTypeBioLength -> s(R.string.NggramPremiumLimitBioLength)
  is TdApi.PremiumLimitTypeChatFolderInviteLinkCount -> s(R.string.NggramPremiumLimitChatFolderInviteLinkCount)
  is TdApi.PremiumLimitTypeShareableChatFolderCount -> s(R.string.NggramPremiumLimitShareableChatFolderCount)
  is TdApi.PremiumLimitTypeActiveStoryCount -> s(R.string.NggramPremiumLimitActiveStoryCount)
  is TdApi.PremiumLimitTypeWeeklyPostedStoryCount -> s(R.string.NggramPremiumLimitWeeklyPostedStoryCount)
  is TdApi.PremiumLimitTypeMonthlyPostedStoryCount -> s(R.string.NggramPremiumLimitMonthlyPostedStoryCount)
  is TdApi.PremiumLimitTypeStoryCaptionLength -> s(R.string.NggramPremiumLimitStoryCaptionLength)
  is TdApi.PremiumLimitTypeStorySuggestedReactionAreaCount -> s(R.string.NggramPremiumLimitStorySuggestedReactionAreaCount)
  is TdApi.PremiumLimitTypeSimilarChatCount -> s(R.string.NggramPremiumLimitSimilarChatCount)
  is TdApi.PremiumLimitTypeOwnedBotCount -> s(R.string.NggramPremiumLimitOwnedBotCount)
  is TdApi.PremiumLimitTypeCustomTextCompositionStyleCount -> s(R.string.NggramPremiumLimitCustomTextCompositionStyleCount)
  else -> humanize(type, "PremiumLimitType")
}

/** A feature's name and where it is in NGgram ("Official apps for now" when NGgram doesn't have it yet). */
private fun describeFeature(feature: TdApi.PremiumFeature): Pair<String, String> {
  val official = R.string.NggramPremiumOfficialOnly
  val (name, where) = when (feature) {
    is TdApi.PremiumFeatureIncreasedLimits -> R.string.NggramPremiumFeatureIncreasedLimits to R.string.NggramPremiumFeatureIncreasedLimitsWhere
    is TdApi.PremiumFeatureIncreasedUploadFileSize -> R.string.NggramPremiumFeatureIncreasedUploadFileSize to R.string.NggramPremiumFeatureIncreasedUploadFileSizeWhere
    is TdApi.PremiumFeatureImprovedDownloadSpeed -> R.string.NggramPremiumFeatureImprovedDownloadSpeed to R.string.NggramPremiumFeatureImprovedDownloadSpeedWhere
    is TdApi.PremiumFeatureVoiceRecognition -> R.string.NggramPremiumFeatureVoiceRecognition to R.string.NggramPremiumFeatureVoiceRecognitionWhere
    is TdApi.PremiumFeatureDisabledAds -> R.string.NggramPremiumFeatureDisabledAds to R.string.NggramPremiumFeatureDisabledAdsWhere
    is TdApi.PremiumFeatureUniqueReactions -> R.string.NggramPremiumFeatureUniqueReactions to R.string.NggramPremiumFeatureUniqueReactionsWhere
    is TdApi.PremiumFeatureUniqueStickers -> R.string.NggramPremiumFeatureUniqueStickers to R.string.NggramPremiumFeatureUniqueStickersWhere
    is TdApi.PremiumFeatureCustomEmoji -> R.string.NggramPremiumFeatureCustomEmoji to R.string.NggramPremiumFeatureCustomEmojiWhere
    is TdApi.PremiumFeatureAdvancedChatManagement -> R.string.NggramPremiumFeatureAdvancedChatManagement to R.string.NggramPremiumFeatureAdvancedChatManagementWhere
    is TdApi.PremiumFeatureProfileBadge -> R.string.NggramPremiumFeatureProfileBadge to R.string.NggramPremiumFeatureProfileBadgeWhere
    is TdApi.PremiumFeatureEmojiStatus -> R.string.NggramPremiumFeatureEmojiStatus to R.string.NggramPremiumFeatureEmojiStatusWhere
    is TdApi.PremiumFeatureAnimatedProfilePhoto -> R.string.NggramPremiumFeatureAnimatedProfilePhoto to R.string.NggramPremiumFeatureAnimatedProfilePhotoWhere
    is TdApi.PremiumFeatureForumTopicIcon -> R.string.NggramPremiumFeatureForumTopicIcon to R.string.NggramPremiumFeatureForumTopicIconWhere
    is TdApi.PremiumFeatureAppIcons -> R.string.NggramPremiumFeatureAppIcons to R.string.NggramPremiumFeatureAppIconsWhere
    is TdApi.PremiumFeatureRealTimeChatTranslation -> R.string.NggramPremiumFeatureRealTimeChatTranslation to R.string.NggramPremiumFeatureRealTimeChatTranslationWhere
    is TdApi.PremiumFeatureUpgradedStories -> R.string.NggramPremiumFeatureUpgradedStories to official
    is TdApi.PremiumFeatureChatBoost -> R.string.NggramPremiumFeatureChatBoost to R.string.NggramPremiumFeatureChatBoostWhere
    is TdApi.PremiumFeatureAccentColor -> R.string.NggramPremiumFeatureAccentColor to R.string.NggramPremiumFeatureAccentColorWhere
    is TdApi.PremiumFeatureBackgroundForBoth -> R.string.NggramPremiumFeatureBackgroundForBoth to R.string.NggramPremiumFeatureBackgroundForBothWhere
    is TdApi.PremiumFeatureSavedMessagesTags -> R.string.NggramPremiumFeatureSavedMessagesTags to R.string.NggramPremiumFeatureSavedMessagesTagsWhere
    is TdApi.PremiumFeatureMessagePrivacy -> R.string.NggramPremiumFeatureMessagePrivacy to R.string.NggramPremiumFeatureMessagePrivacyWhere
    is TdApi.PremiumFeatureLastSeenTimes -> R.string.NggramPremiumFeatureLastSeenTimes to R.string.NggramPremiumFeatureLastSeenTimesWhere
    is TdApi.PremiumFeatureBusiness -> R.string.NggramPremiumFeatureBusiness to R.string.NggramPremiumFeatureBusinessWhere
    is TdApi.PremiumFeatureMessageEffects -> R.string.NggramPremiumFeatureMessageEffects to R.string.NggramPremiumFeatureMessageEffectsWhere
    is TdApi.PremiumFeatureChecklists -> R.string.NggramPremiumFeatureChecklists to R.string.NggramPremiumFeatureChecklistsWhere
    is TdApi.PremiumFeaturePaidMessages -> R.string.NggramPremiumFeaturePaidMessages to R.string.NggramPremiumFeaturePaidMessagesWhere
    is TdApi.PremiumFeatureProtectPrivateChatContent -> R.string.NggramPremiumFeatureProtectPrivateChatContent to R.string.NggramPremiumFeatureProtectPrivateChatContentWhere
    is TdApi.PremiumFeatureTextComposition -> R.string.NggramPremiumFeatureTextComposition to R.string.NggramPremiumFeatureTextCompositionWhere
    is TdApi.PremiumFeatureRichMessages -> R.string.NggramPremiumFeatureRichMessages to official
    else -> return humanize(feature, "PremiumFeature") to s(official)
  }
  return s(name) to s(where)
}
