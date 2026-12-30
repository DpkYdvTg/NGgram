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

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.checkin.NggramCheckInSheet
import com.dpkydv.nggram.compose.ui.Picture
import com.dpkydv.nggram.compose.ui.bubbleShape
import com.dpkydv.nggram.compose.ui.chatBrush
import com.dpkydv.nggram.compose.ui.from
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.settingsVersion
import com.dpkydv.nggram.compose.ui.tgxIcon
import org.thunderdog.challegram.R

internal val CHECK_IN_PREVIEW = 216.dp

/** A Check In that runs, and what the other person gets when you don't answer. */
@Composable
internal fun CheckInPreview() {
  settingsVersion()
  val scheme = MaterialTheme.colorScheme
  val settings = NggramSettings.instance()
  Picture(CHECK_IN_PREVIEW, s(R.string.NggramCheckInPreview)) {
    Column(Modifier.fillMaxSize().background(chatBrush()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
      Row(
        Modifier.fillMaxWidth().from(R.id.btn_nggramCheckInTimer, RoundedCornerShape(22.dp)).background(scheme.surface).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(progress = { .65f }, modifier = Modifier.fillMaxSize(), strokeWidth = 4.dp)
          Icon(tgxIcon(R.drawable.baseline_location_on_24), contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
          Text(NggramCheckInSheet.durationName(settings.checkInTimer()), style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1)
          Text(s(R.string.NggramPreviewGrace, s(R.string.NggramCheckInMinShort, settings.checkInGrace())), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(NggramCheckInSheet.radiusName(settings.checkInRadius()), style = MaterialTheme.typography.labelMedium, color = scheme.onSecondaryContainer, maxLines = 1, modifier = Modifier.from(R.id.btn_nggramCheckInRadius, CircleShape).background(scheme.secondaryContainer).padding(horizontal = 10.dp, vertical = 5.dp))
      }
      // The alert
      Column(Modifier.background(scheme.errorContainer, bubbleShape()).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(s(R.string.NggramCheckInAlertTitleMe), style = MaterialTheme.typography.bodyMedium, color = scheme.onErrorContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val hasLocation = settings.checkInLocation()
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Part(hasLocation, R.drawable.baseline_location_on_24, s(R.string.Location), R.id.btn_nggramCheckInLocation)
          Part(settings.checkInBattery(), R.drawable.baseline_flash_on_24, "64 %", R.id.btn_nggramCheckInBattery)
        }
        Part(hasLocation && settings.checkInFollowUp(), R.drawable.baseline_sync_24, s(R.string.NggramCheckInAlertUpdated, "21:40"), R.id.btn_nggramCheckInFollowUp)
      }
    }
  }
}

/** What goes with the alert; faded while it doesn't. */
@Composable
private fun Part(isOn: Boolean, @DrawableRes icon: Int, text: String, id: Int) {
  val scheme = MaterialTheme.colorScheme
  val shown by animateFloatAsState(if (isOn) 1f else .35f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "nggramPart")
  Row(
    Modifier.alpha(shown).from(id, CircleShape).background(scheme.surface).padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    Icon(tgxIcon(icon), contentDescription = null, tint = scheme.primary, modifier = Modifier.size(15.dp))
    Text(text, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}
