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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.compose.ui.Appear
import com.dpkydv.nggram.compose.ui.Picture
import com.dpkydv.nggram.compose.ui.bubbleShape
import com.dpkydv.nggram.compose.ui.chatBrush
import com.dpkydv.nggram.compose.ui.from
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.settingsVersion
import com.dpkydv.nggram.compose.ui.tgxIcon
import org.thunderdog.challegram.R

internal val XDRIVE_PREVIEW = 240.dp

/** What Saved Messages opens as: the drive with its folders, or the chat. */
@Composable
internal fun XDrivePreview() {
  settingsVersion()
  val settings = NggramSettings.instance()
  val motion = MaterialTheme.motionScheme
  Picture(XDRIVE_PREVIEW, s(R.string.NggramXDrivePreview)) {
    AnimatedContent(
      settings.xdrive() && !settings.xdriveOpensChat(), Modifier.fillMaxSize(), label = "nggramDrive",
      transitionSpec = { scaleIn(motion.defaultSpatialSpec(), initialScale = .92f) + fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) }
    ) { isDrive -> if (isDrive) Drive() else SavedChat() }
  }
}

@Composable
private fun Bar(title: String, @DrawableRes icon: Int, id: Int, hasCloud: Boolean) {
  val scheme = MaterialTheme.colorScheme
  Row(Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Icon(tgxIcon(icon), contentDescription = null, tint = scheme.primary, modifier = Modifier.size(23.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, modifier = Modifier.weight(1f).from(id, CircleShape))
    Appear(hasCloud) {
      Box(Modifier.from(R.id.btn_nggramXDriveOpensChat, CircleShape).size(36.dp), contentAlignment = Alignment.Center) {
        Icon(tgxIcon(R.drawable.baseline_cloud_24), contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(22.dp))
      }
    }
  }
}

@Composable
private fun Drive() {
  settingsVersion()
  val settings = NggramSettings.instance()
  Column(Modifier.fillMaxSize()) {
    Bar(s(R.string.NggramXDrive), R.drawable.baseline_cloud_24, R.id.btn_nggramXDrive, hasCloud = false)
    val isSorted = settings.xdriveAutoSort()
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Folder(R.drawable.baseline_receipt_long_24, s(R.string.NggramPreviewReceipts), if (isSorted) 4 else 0)
      Folder(R.drawable.baseline_location_on_24, s(R.string.NggramPreviewPlaces), if (isSorted) 7 else 0)
      Folder(R.drawable.baseline_link_24, s(R.string.NggramXDriveLinks), 9)
    }
    // Not sorted, a new save stays with everything else
    Appear(!isSorted) { Entry(R.drawable.baseline_receipt_long_24, s(R.string.NggramPreviewReceipt), "12 KB", R.id.btn_nggramXDriveAutoSort) }
    val isHidden = settings.xdriveHideSecrets()
    Entry(if (isHidden) R.drawable.baseline_lock_24 else R.drawable.baseline_edit_24, if (isHidden) "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022" else s(R.string.NggramPreviewPassword), "9:41", R.id.btn_nggramXDriveHideSecrets)
    Entry(R.drawable.baseline_image_24, s(R.string.ChatContentPhoto), "2.4 MB", R.id.btn_nggramXDrive)
  }
}

@Composable
private fun RowScope.Folder(@DrawableRes icon: Int, name: String, count: Int) {
  val scheme = MaterialTheme.colorScheme
  Column(Modifier.weight(1f).from(R.id.btn_nggramXDriveAutoSort, RoundedCornerShape(18.dp)).background(scheme.secondaryContainer).padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Icon(tgxIcon(icon), contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
    Text(name, style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text("$count", style = MaterialTheme.typography.bodySmall, color = scheme.onSecondaryContainer.copy(alpha = .75f), maxLines = 1)
  }
}

@Composable
private fun Entry(@DrawableRes icon: Int, name: String, info: String, id: Int) {
  val scheme = MaterialTheme.colorScheme
  Row(Modifier.fillMaxWidth().from(id).height(42.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Box(Modifier.size(30.dp).background(scheme.surfaceContainerHighest, CircleShape), contentAlignment = Alignment.Center) {
      Icon(tgxIcon(icon), contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
    }
    Text(name, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    Text(info, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
  }
}

@Composable
private fun SavedChat() {
  settingsVersion()
  val scheme = MaterialTheme.colorScheme
  Column(Modifier.fillMaxSize()) {
    Bar(s(R.string.SavedMessages), R.drawable.baseline_bookmark_24, R.id.btn_nggramXDrive, hasCloud = NggramSettings.instance().xdrive())
    Column(Modifier.weight(1f).fillMaxWidth().background(chatBrush()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.End) {
      for (text in listOf(s(R.string.NggramPreviewReceipt), s(R.string.NggramPreviewPassword), "example.com/lake")) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimary, maxLines = 1, modifier = Modifier.background(scheme.primary, bubbleShape()).padding(horizontal = 14.dp, vertical = 9.dp))
      }
    }
  }
}
