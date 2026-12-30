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
import com.dpkydv.nggram.NggramDrawerItemsController
import com.dpkydv.nggram.NggramReorder
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.ui.ReorderRow
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.reorderGroup
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Chat list > Side menu: which items the drawer shows and in what order. Night mode, Expressive design (Android 13+)
 * and Ghost mode sit below the drawer's line, so they are a group of their own and move only among themselves. Hide
 * phone number, the header's line, is on the Privacy and ghost mode page only.
 */
@Composable
fun SideMenuPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramSideMenu), pinnedHeight = SIDE_MENU_PREVIEW, pinned = { SideMenuPreview() }) {
    val settings = NggramSettings.instance()
    val mainKeys = NggramReorder.ordered(NggramReorder.DRAWER, NggramDrawerItemsController.KEYS)
      .filter { NggramDrawerItemsController.isAvailable(it) }
    val toggleKeys = NggramReorder.ordered(NggramReorder.DRAWER, NggramDrawerItemsController.TOGGLE_KEYS)
      .filter { NggramDrawerItemsController.isAvailable(it) }

    header(R.string.NggramSideMenuItems)
    reorderGroup(
      key = "drawerMain",
      id = R.id.btn_nggramDrawerItem,
      rows = drawerRows(settings, mainKeys, NggramDrawerItemsController.KEYS, NggramDrawerItemsController.NAMES),
      onToggle = { key, shown -> setShown(host, settings, key, shown) }
    ) { keys ->
      NggramReorder.save(NggramReorder.DRAWER, keys + toggleKeys)
      updateDrawer(host)
    }
    reorderGroup(
      key = "drawerToggles",
      id = R.id.btn_nggramDrawerItem,
      rows = drawerRows(settings, toggleKeys, NggramDrawerItemsController.TOGGLE_KEYS, NggramDrawerItemsController.TOGGLE_NAMES),
      onToggle = { key, shown -> setShown(host, settings, key, shown) }
    ) { keys ->
      NggramReorder.save(NggramReorder.DRAWER, mainKeys + keys)
      updateDrawer(host)
    }
    description(R.string.NggramSideMenuInfo)

    group {
      action(R.id.btn_nggramResetOrder, s(R.string.NggramResetOrder), icon = R.drawable.baseline_replay_24) {
        NggramReorder.reset(NggramReorder.DRAWER)
        updateDrawer(host)
      }
    }
  }
}

/** Rows in the user's order; Settings has no switch (always shown, it can only move). */
private fun drawerRows(settings: NggramSettings, ordered: List<String>, keys: Array<String>, names: IntArray): List<ReorderRow> =
  ordered.map { key ->
    val index = keys.indexOf(key)
    ReorderRow(
      key = key,
      title = if (index >= 0) s(names[index]) else key,
      checked = if (key == NggramDrawerItemsController.KEY_SETTINGS) null else !settings.drawerItemHidden(key)
    )
  }

private fun setShown(host: NggramComposeHost, settings: NggramSettings, key: String, shown: Boolean) {
  if (key == NggramDrawerItemsController.KEY_SETTINGS) {
    return
  }
  settings.setDrawerItemHidden(key, !shown)
  updateDrawer(host)
}

private fun updateDrawer(host: NggramComposeHost) {
  host.activity.getDrawer()?.nggramUpdateMenuItems()
  host.activity.nggramTwoPane()?.update() // NGgram M3E: the navigation rail's destinations follow at once
}
