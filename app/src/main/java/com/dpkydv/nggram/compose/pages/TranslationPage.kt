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
import com.dpkydv.nggram.NggramSettingsController
import com.dpkydv.nggram.chats.NggramTranslateTargetController
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.PromptSpec
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.translate.NggramTranslator
import org.thunderdog.challegram.R
import org.thunderdog.challegram.ui.SettingsLanguageTranslateController
import org.thunderdog.challegram.unsorted.Settings

/**
 * Translation, the one page: the service, auto-translate and its language, and the message menu's Translate (Telegram
 * X's style, Translate always, Quick translate, and Do not translate, whose page lists the languages).
 */
@Composable
fun TranslationPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramTranslation), pinnedHeight = TRANSLATION_PREVIEW, pinned = { TranslationPreview() }) {
    val settings = NggramSettings.instance()
    val provider = settings.translateProvider()

    header(R.string.NggramHeaderService)
    group {
      value(R.id.btn_nggramTrProvider, s(R.string.NggramTrProvider), NggramTranslator.name(provider)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramTrProvider),
            options = NggramTranslator.PROVIDERS.map { NggramTranslator.name(it) to it },
            selected = provider
          ) { picked ->
            pickProvider(host, settings, picked)
          }
        )
      }
      // Only a third-party service can fail over to Telegram.
      val fallbackReason = NggramSettingDeps.translateFallbackReason()
      switch(
        R.id.btn_nggramTrFallback, s(R.string.NggramTrFallback),
        s(if (fallbackReason != 0) fallbackReason else R.string.NggramTrFallbackSub),
        checked = settings.translateFallback(), enabled = fallbackReason == 0
      ) {
        settings.setTranslateFallback(it)
      }
      // The chosen AI or keyed service's key, model and address (the same rows as the classic page)
      when (provider) {
        NggramTranslator.PROVIDER_GEMINI -> {
          val key = settings.geminiKey()
          value(R.id.btn_nggramTrKey, s(R.string.NggramTrKey), if (key.isEmpty()) s(R.string.NggramTrKeyNone) else speechKeyMasked(key)) {
            host.prompt(PromptSpec(title = s(R.string.NggramSpeechGeminiKey), hint = s(R.string.NggramSpeechGeminiKeyHint), initial = key) { text ->
              settings.setGeminiKey(text)
            })
          }
          value(R.id.btn_nggramTrModel, s(R.string.NggramTrModel), speechModelName(settings.translateGeminiModel())) {
            host.choose(
              ChoiceSpec(
                title = s(R.string.NggramTrModel),
                options = TRANSLATE_GEMINI_MODELS.map { speechModelName(it) to it },
                subtitles = TRANSLATE_GEMINI_MODELS.map { s(translateGeminiModelInfo(it)) },
                selected = settings.translateGeminiModel()
              ) { settings.setTranslateGeminiModel(it) }
            )
          }
        }
        NggramTranslator.PROVIDER_AI -> {
          val url = settings.translateAiUrl()
          val key = settings.translateAiKey()
          val model = settings.translateAiModel()
          value(R.id.btn_nggramTrAiUrl, s(R.string.NggramTrAiUrl), url) {
            host.prompt(PromptSpec(title = s(R.string.NggramTrAiUrl), hint = s(R.string.NggramTrAiUrlHint), initial = url) { text ->
              settings.setTranslateAiUrl(text)
            })
          }
          value(R.id.btn_nggramTrKey, s(R.string.NggramTrKey), if (key.isEmpty()) s(R.string.NggramTrKeyNone) else speechKeyMasked(key)) {
            host.prompt(PromptSpec(title = s(R.string.NggramTrKey), hint = s(R.string.NggramTrAiKeyHint), initial = key) { text ->
              settings.setTranslateAiKey(text)
            })
          }
          value(R.id.btn_nggramTrModel, s(R.string.NggramTrModel), model) {
            host.prompt(PromptSpec(title = s(R.string.NggramTrModel), hint = s(R.string.NggramTrAiModelHint), initial = model) { text ->
              settings.setTranslateAiModel(text)
            })
          }
        }
        NggramTranslator.PROVIDER_DEEPL -> {
          val key = settings.translateDeeplKey()
          value(R.id.btn_nggramTrKey, s(R.string.NggramTrKey), if (key.isEmpty()) s(R.string.NggramTrKeyNone) else speechKeyMasked(key)) {
            host.prompt(PromptSpec(title = s(R.string.NggramTrKey), hint = s(R.string.NggramTrDeeplKeyHint), initial = key) { text ->
              settings.setTranslateDeeplKey(text)
            })
          }
        }
      }
    }
    // Who translates: changes with the service.
    description(NggramTranslator.info(provider), "trProviderInfo")

    header(R.string.NggramHeaderAutoTranslate)
    group {
      value(R.id.btn_nggramTrTarget, s(R.string.NggramTrTarget), NggramTranslateTargetController.currentName()) {
        host.openPage(NggramPage.TRANSLATE_TARGET)
      }
      switch(R.id.btn_nggramTrAutoAll, s(R.string.NggramTrAutoAll), checked = settings.translateAutoAll()) {
        settings.setTranslateAutoAll(it)
      }
      switch(R.id.btn_nggramTrSuggest, s(R.string.NggramTrSuggest), s(R.string.NggramTrSuggestSub), checked = settings.translateSuggest()) {
        settings.setTranslateSuggest(it)
      }
    }
    description(R.string.NggramTrAutoAllInfo)

    // In the message menu: Telegram X's style (pop-up, inline or none), Translate always, and while there is a style,
    // Telegram X's Quick translate and Do not translate (its page lists the languages). One Translation page: Telegram X's
    // own page is only Do not translate now.
    header(R.string.NggramHeaderInMessageMenu)
    val chatTranslateMode = Settings.instance().chatTranslateMode
    group {
      buttons(
        R.id.btn_nggramTrStyle, s(R.string.NggramTrStyle),
        listOf(
          s(R.string.ChatTranslateStyle1) to Settings.TRANSLATE_MODE_POPUP,
          s(R.string.ChatTranslateStyle2) to Settings.TRANSLATE_MODE_INLINE,
          s(R.string.NggramMainOff) to Settings.TRANSLATE_MODE_NONE
        ),
        selected = chatTranslateMode,
        subtitle = s(R.string.NggramTrStyleInfo)
      ) {
        Settings.instance().setChatTranslateMode(it)
      }
      if (chatTranslateMode != Settings.TRANSLATE_MODE_NONE) {
        switch(R.id.btn_nggramTrAlways, s(R.string.NggramTrAlways), s(R.string.NggramTrAlwaysSub), checked = settings.translateAlways()) {
          settings.setTranslateAlways(it)
        }
      }
    }
    // Off leaves Translate out of the menu: nothing below applies then
    if (chatTranslateMode != Settings.TRANSLATE_MODE_NONE) {
      description(R.string.NggramTrAlwaysInfo)
      group {
        switch(R.id.btn_nggramTrQuick, s(R.string.QuickTranslate), s(R.string.QuickTranslateDesc), checked = Settings.instance().needUseQuickTranslation()) {
          Settings.instance().setUseQuickTranslation(it)
        }
        value(R.id.btn_nggramTrDoNotTranslate, s(R.string.DoNotTranslate), NggramSettingsController.doNotTranslateSummary()) {
          host.open(SettingsLanguageTranslateController(host.activity, host.tdlib))
        }
      }
    }
  }
}

/**
 * The same flow as NggramTranslateProviderPicker: a third-party service asks once, saying the text goes to it.
 * The sheet passes only a service other than the current one.
 */
private fun pickProvider(host: NggramComposeHost, settings: NggramSettings, provider: Int) {
  if (NggramTranslator.isThirdParty(provider) && !settings.translateNoticeShown(provider)) {
    host.confirm(
      ConfirmSpec(
        text = NggramTranslator.info(provider),
        confirm = s(R.string.NggramTrUse, NggramTranslator.name(provider))
      ) {
        settings.setTranslateNoticeShown(provider)
        settings.setTranslateProvider(provider)
      }
    )
  } else {
    settings.setTranslateProvider(provider)
  }
}

/** The Gemini models a translation can use: Flash Lite is quick and has the most free requests. */
val TRANSLATE_GEMINI_MODELS = listOf(NggramSettings.GEMINI_FLASH_LITE, NggramSettings.GEMINI_FLASH, NggramSettings.GEMINI_PRO)

fun translateGeminiModelInfo(model: String): Int = when (model) {
  NggramSettings.GEMINI_FLASH_LITE -> R.string.NggramSpeechModelLiteInfo
  NggramSettings.GEMINI_PRO -> R.string.NggramSpeechModelProInfo
  else -> R.string.NggramSpeechModelFlashInfo
}
