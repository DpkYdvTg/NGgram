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
@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.dpkydv.nggram.compose.pages

import androidx.annotation.DrawableRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.ui.IconStyle
import com.dpkydv.nggram.compose.ui.PageScope
import com.dpkydv.nggram.compose.ui.RowIcon
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.settingsRowColors
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.guide.NggramFeatureList
import com.dpkydv.nggram.guide.NggramWhatsNew
import org.thunderdog.challegram.R

/** What is new in this Stable and in the ones before it: each row opens the feature, or says where it is. */
@Composable
fun WhatsNewPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramWhatsNew)) {
    description(R.string.NggramWhatsNewIntro)
    header(R.string.NggramWnNow)
    entries(host, NggramWhatsNew.now())
    header(R.string.NggramWnBefore)
    entries(host, NggramWhatsNew.before())
    description(R.string.NggramWhatsNewOutro)
  }
}

private fun PageScope.entries(host: NggramComposeHost, entries: List<NggramWhatsNew.Entry>) = group {
  for (entry in entries) {
    val title = s(entry.title)
    val subtitle = s(entry.subtitle)
    val key = entry.title.toString()
    val target = entry.target
    if (target == null) {
      // Nothing to open: the group's list item without a click target.
      custom(key, R.id.btn_nggramWhatsNewItem) { shapes -> WhatsNewInfoRow(entry.icon, title, subtitle, shapes, key) }
    } else {
      link(R.id.btn_nggramWhatsNewItem, title, subtitle, icon = entry.icon, key = key) { NggramFeatureList.open(host.controller, target) }
    }
  }
}

/**
 * A row that only informs: the same SegmentedListItem as the rows that open something (icon, title, subtitle, the
 * card's color and the search highlight), without a click target, so the group is one list item style.
 */
@Composable
private fun WhatsNewInfoRow(@DrawableRes icon: Int, title: String, subtitle: String, shapes: ListItemShapes, key: String) {
  SegmentedListItem(
    shapes = shapes,
    modifier = Modifier.semantics(mergeDescendants = true) { },
    leadingContent = if (icon != 0) {
      { RowIcon(icon, IconStyle.CIRCLE) }
    } else {
      null
    },
    supportingContent = { Text(subtitle) },
    colors = settingsRowColors(R.id.btn_nggramWhatsNewItem, key),
    content = { Text(title) }
  )
}
