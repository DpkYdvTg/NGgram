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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.compose.ui.Appear
import com.dpkydv.nggram.compose.ui.Picture
import com.dpkydv.nggram.compose.ui.chatBrush
import com.dpkydv.nggram.compose.ui.from
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.settingsVersion
import com.dpkydv.nggram.compose.ui.tgxIcon
import org.thunderdog.challegram.R

internal val KEYWORDS_PREVIEW = 188.dp

/** The notifications that come through from muted chats, with one of the user's own words. */
@Composable
internal fun KeywordAlertsPreview() {
  Picture(KEYWORDS_PREVIEW, s(R.string.NggramKeywordsPreview)) {
    Column(Modifier.fillMaxSize().background(chatBrush()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
      settingsVersion()
      val settings = NggramSettings.instance()
      // Without a word of your own nothing comes: the example is faded and leads to Add a word
      val word = settings.keywords().firstOrNull()
      val example = word ?: s(R.string.NggramPreviewKeyword)
      val isOn = settings.keywordAlerts()
      Appear(isOn) { Alert(s(R.string.NggramTextIconsName2), s(R.string.NggramPreviewKeywordAsk), example, if (word != null) R.id.btn_nggramKeywordAlerts else R.id.btn_nggramKeywordAdd, word == null) }
      Appear(isOn && settings.keywordChannels()) { Alert(s(R.string.NggramPreviewChannel), s(R.string.NggramPreviewKeywordPost), example, if (word != null) R.id.btn_nggramKeywordChannels else R.id.btn_nggramKeywordAdd, word == null) }
      Appear(!isOn) {
        Row(Modifier.from(R.id.btn_nggramKeywordAlerts, CircleShape).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(tgxIcon(R.drawable.baseline_notifications_off_24), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
          Text(s(R.string.NggramPreviewKeywordOff), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
      }
    }
  }
}

/** A notification; [text] has a place for the word. */
@Composable
private fun Alert(chat: String, text: String, word: String, id: Int, isExample: Boolean) {
  val scheme = MaterialTheme.colorScheme
  Row(
    Modifier.fillMaxWidth().alpha(if (isExample) .45f else 1f).from(id, RoundedCornerShape(22.dp)).background(scheme.surface).padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Box(Modifier.size(38.dp).background(scheme.primary, CircleShape), contentAlignment = Alignment.Center) {
      Icon(tgxIcon(R.drawable.baseline_notifications_active_24), contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(21.dp))
    }
    Column(Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(chat, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, maxLines = 1)
        Icon(tgxIcon(R.drawable.baseline_notifications_off_16), contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
      }
      Text(
        buildAnnotatedString {
          val at = text.indexOf(PLACE)
          append(text.substring(0, at.coerceAtLeast(0)))
          withStyle(SpanStyle(color = scheme.onPrimaryContainer, background = scheme.primaryContainer, fontWeight = FontWeight.Medium)) { append(word) }
          append(text.substring(at + PLACE.length))
        },
        style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
      )
    }
  }
}

private const val PLACE = "##"
