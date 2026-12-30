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
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.PromptSpec
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R
import org.thunderdog.challegram.tool.Intents

/** Voice to text: the engine that turns voice messages into text, and Gemini's key and model. */
@Composable
fun VoiceToTextPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramSpeechTitle), pinnedHeight = VOICE_PREVIEW, pinned = { VoiceToTextPreview() }) {
    val settings = NggramSettings.instance()
    val engine = settings.speechEngine()
    val key = settings.geminiKey()
    val model = settings.speechGeminiModel()

    header(R.string.NggramSpeechHeaderEngine)
    group {
      value(R.id.btn_nggramSpeechEngine, s(R.string.NggramSpeechEngine), speechEngineName(engine)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramSpeechEngine),
            options = ENGINES.map { speechEngineName(it) to it },
            subtitles = ENGINES.map { s(speechEngineInfo(it)) },
            selected = engine
          ) { picked ->
            settings.setSpeechEngine(picked)
          }
        )
      }
      switch(R.id.btn_nggramLiveCaptions, s(R.string.NggramLiveCaptions), s(R.string.NggramLiveCaptionsSub), checked = settings.liveCaptions()) {
        settings.setLiveCaptions(it)
      }
    }
    description(s(speechEngineInfo(engine)) + if (engine == NggramSettings.SPEECH_GEMINI && key.isEmpty()) "\n\n" + s(R.string.NggramSpeechGeminiKeyBelow) else "", "engineInfo")

    header(R.string.NggramSpeechGemini)
    group {
      value(R.id.btn_nggramSpeechGeminiKey, s(R.string.NggramSpeechGeminiKey), if (key.isEmpty()) s(R.string.NggramSpeechGeminiKeyNone) else speechKeyMasked(key)) {
        host.prompt(PromptSpec(title = s(R.string.NggramSpeechGeminiKey), hint = s(R.string.NggramSpeechGeminiKeyHint), initial = key) { text ->
          settings.setGeminiKey(text)
        })
      }
      value(R.id.btn_nggramSpeechGeminiModel, s(R.string.NggramSpeechGeminiModel), speechModelName(model)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramSpeechGeminiModel),
            options = MODELS.map { speechModelName(it) to it },
            subtitles = MODELS.map { s(modelInfo(it)) },
            selected = model
          ) { picked ->
            settings.setSpeechGeminiModel(picked)
          }
        )
      }
      link(R.id.btn_nggramSpeechGeminiGetKey, s(R.string.NggramSpeechGeminiGetKey), "aistudio.google.com/apikey") {
        Intents.openLink("https://aistudio.google.com/apikey")
      }
      if (key.isNotEmpty()) {
        action(R.id.btn_nggramSpeechGeminiRemove, s(R.string.NggramSpeechGeminiRemove), destructive = true) {
          host.confirm(ConfirmSpec(text = s(R.string.NggramSpeechGeminiRemoveInfo), confirm = s(R.string.NggramSpeechGeminiRemove), destructive = true) {
            settings.setGeminiKey("")
          })
        }
      }
    }
    description(R.string.NggramSpeechGeminiInfo)
  }
}

private val ENGINES = listOf(NggramSettings.SPEECH_AUTO, NggramSettings.SPEECH_TELEGRAM, NggramSettings.SPEECH_PHONE, NggramSettings.SPEECH_GEMINI)
private val MODELS = listOf(NggramSettings.GEMINI_FLASH_LITE, NggramSettings.GEMINI_FLASH, NggramSettings.GEMINI_PRO)

fun speechEngineName(engine: Int): String = s(
  when (engine) {
    NggramSettings.SPEECH_TELEGRAM -> R.string.NggramSpeechTelegram
    NggramSettings.SPEECH_PHONE -> R.string.NggramSpeechPhone
    NggramSettings.SPEECH_GEMINI -> R.string.NggramSpeechGemini
    else -> R.string.NggramSpeechAuto
  }
)

fun speechEngineInfo(engine: Int): Int = when (engine) {
  NggramSettings.SPEECH_TELEGRAM -> R.string.NggramSpeechTelegramInfo
  NggramSettings.SPEECH_PHONE -> R.string.NggramSpeechPhoneInfo
  NggramSettings.SPEECH_GEMINI -> R.string.NggramSpeechGeminiEngineInfo
  else -> R.string.NggramSpeechAutoInfo
}

fun speechModelName(model: String): String = when (model) {
  NggramSettings.GEMINI_FLASH_LITE -> s(R.string.NggramSpeechModelLite)
  NggramSettings.GEMINI_FLASH -> s(R.string.NggramSpeechModelFlash)
  NggramSettings.GEMINI_PRO -> s(R.string.NggramSpeechModelPro)
  else -> model
}

private fun modelInfo(model: String): Int = when (model) {
  NggramSettings.GEMINI_FLASH_LITE -> R.string.NggramSpeechModelLiteInfo
  NggramSettings.GEMINI_PRO -> R.string.NggramSpeechModelProInfo
  else -> R.string.NggramSpeechModelFlashInfo
}

/** The key's start and end only, so it can be recognized without showing it. */
fun speechKeyMasked(key: String): String = if (key.length <= 10) "••••" else key.take(4) + "••••" + key.takeLast(4)
