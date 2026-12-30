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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.chats.NggramFilters
import com.dpkydv.nggram.chats.NggramZalgo
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.Picture
import com.dpkydv.nggram.compose.ui.bubbleShape
import com.dpkydv.nggram.compose.ui.chatBrush
import com.dpkydv.nggram.compose.ui.from
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.settingsVersion
import com.dpkydv.nggram.compose.ui.tgxIcon
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.R

internal val FILTERS_PREVIEW = 244.dp

/** A few messages as Settings > Filters lets them through. Where one is hidden an outline says why; in a chat nothing is left. */
@Composable
internal fun FiltersPreview() {
  Picture(FILTERS_PREVIEW, s(R.string.NggramFiltersPreview)) {
    Column(Modifier.fillMaxSize().background(chatBrush()).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
      settingsVersion()
      val settings = NggramSettings.instance()
      Message(settings.hideSponsored(), s(R.string.SponsoredSign), s(R.string.NggramPreviewAd), s(R.string.NggramPreviewHiddenAd), R.id.btn_nggramHideSponsored)
      Message(settings.hideBlocked(), s(R.string.NggramPreviewBlockedName), s(R.string.NggramPreviewBlocked), s(R.string.NggramPreviewHiddenBlocked), R.id.btn_nggramHideBlocked)
      Message(NggramFilters.getFilters().isNotEmpty(), s(R.string.NggramPreviewWordName), s(R.string.NggramPreviewWord), s(R.string.NggramPreviewHiddenWord), R.id.btn_nggramFilters)
      Message(NggramFilters.shadowBannedCount(LocalNggramHost.current.tdlib) > 0, s(R.string.NggramPreviewPersonName), s(R.string.NggramPreviewPerson), s(R.string.NggramPreviewHiddenPerson), R.id.btn_nggramHiddenPeople)
      val glitchy = glitchy(s(R.string.NggramPreviewGlitchy))
      Message(false, s(R.string.NggramPreviewOther), if (settings.zalgoFilter()) TdApi.FormattedText(glitchy, emptyArray()).also { NggramZalgo.clean(it) }.text else glitchy, "", R.id.btn_nggramZalgoFilter)
    }
  }
}

/** Letters with piles of marks above and below them. */
private fun glitchy(text: String): String = buildString {
  text.forEachIndexed { i, letter ->
    append(letter)
    if (letter.isLetter()) {
      for (n in 0 until 9) append((if (n % 3 == 0) 0x0316 + (i * 5 + n * 7) % 14 else 0x0300 + (i * 7 + n * 5) % 20).toChar())
    }
  }
}

@Composable
private fun Message(isHidden: Boolean, name: String, text: String, reason: String, id: Int) {
  val scheme = MaterialTheme.colorScheme
  val motion = MaterialTheme.motionScheme
  AnimatedContent(
    isHidden, contentAlignment = Alignment.CenterStart, label = "nggramFilter",
    transitionSpec = {
      scaleIn(motion.defaultSpatialSpec(), initialScale = .85f) + fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) using SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
    }
  ) { hidden ->
    if (hidden) {
      // The place of a message that isn't there: an outline
      Row(
        Modifier.from(id, bubbleShape()).border(1.dp, scheme.outlineVariant, bubbleShape()).height(32.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)
      ) {
        Icon(tgxIcon(R.drawable.baseline_eye_off_24), contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        Text(reason, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    } else {
      Row(Modifier.from(id, bubbleShape()).background(scheme.surface).height(36.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, style = MaterialTheme.typography.labelLarge, color = scheme.primary, maxLines = 1)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}
