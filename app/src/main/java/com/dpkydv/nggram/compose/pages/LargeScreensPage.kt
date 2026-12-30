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
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.layout.NggramNavRail
import com.dpkydv.nggram.layout.NggramWindow
import org.thunderdog.challegram.R

/**
 * Appearance > Large screens and foldables: two panes and their widths, the navigation rail, the fold's postures, drag
 * and drop, under a drawing of an unfolded phone that shows them (LargeScreenPreview). Mostly for tablets and unfolded
 * phones, so off Appearance's own page. The same rows as the classic page.
 */
@Composable
fun LargeScreensPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramLargeScreens), pinnedHeight = LARGE_SCREEN_PREVIEW, pinned = { LargeScreenPreview() }) {
    val settings = NggramSettings.instance()

    // How wide the panes are: half each, or the width set with the handle on the line between them. Both only with
    // two panes; Split evenly leaves nothing to resize.
    val twoPaneReason = NggramSettingDeps.twoPaneOptionReason()
    val resizeReason = NggramSettingDeps.paneResizableReason()
    header(R.string.NggramHeaderTwoPanes)
    group {
      switch(R.id.btn_nggramTwoPane, s(R.string.NggramTwoPane), s(R.string.NggramTwoPaneSub), checked = settings.twoPaneLayout()) {
        settings.setTwoPaneLayout(it)
        host.activity.nggramTwoPane()?.update()
      }
      switch(
        R.id.btn_nggramPaneSplitEvenly, s(R.string.NggramPaneSplitEvenly),
        s(if (twoPaneReason != 0) twoPaneReason else R.string.NggramPaneSplitEvenlySub),
        checked = settings.paneSplitEvenly(), enabled = NggramSettingDeps.twoPaneOptionsEnabled()
      ) {
        settings.setPaneSplitEvenly(it)
        host.activity.nggramTwoPane()?.update()
      }
      switch(
        R.id.btn_nggramPaneResizable, s(R.string.NggramPaneResizable),
        s(if (resizeReason != 0) resizeReason else R.string.NggramPaneResizableSub),
        checked = settings.paneResizable() && !settings.paneSplitEvenly(), enabled = NggramSettingDeps.paneResizableEnabled() // it says that it is off then
      ) {
        settings.setPaneResizable(it)
        host.activity.nggramTwoPane()?.update()
      }
    }
    description(NggramSettingDeps.paneInfo())
    group {
      switch(R.id.btn_nggramLimitMessageWidth, s(R.string.NggramLimitMessageWidth), s(R.string.NggramLimitMessageWidthSub), checked = settings.limitMessageWidth()) {
        settings.setLimitMessageWidth(it)
      }
    }

    // Expressive design's navigation rail on wide windows (only there, so not shown in the classic look); off: the chat
    // list's own header (tabs, ☰) is back at once
    if (NggramExpressive.isEnabled()) {
      header(R.string.NggramHeaderNavigation)
      group {
        val railReason = NggramNavRail.settingReason()
        switch(
          R.id.btn_nggramNavRail, s(R.string.NggramNavRailOption),
          s(if (railReason != 0) railReason else R.string.NggramNavRailOptionSub),
          checked = settings.navRail(), enabled = railReason == 0
        ) {
          settings.setNavRail(it)
          host.activity.nggramTwoPane()?.update()
        }
        switch(
          R.id.btn_nggramNavRailNames, s(R.string.NggramNavRailNames), s(R.string.NggramNavRailNamesSub),
          checked = settings.navRailNames(), enabled = railReason == 0 && settings.navRail()
        ) {
          settings.setNavRailNames(it)
          host.activity.nggramTwoPane()?.update()
        }
      }
    }

    // Foldables: only where a fold can be reported (as the classic page).
    if (NggramWindow.isPostureSupported()) {
      header(R.string.NggramHeaderFoldables)
      group {
        switch(
          R.id.btn_nggramFoldHingeSplit, s(R.string.NggramFoldHingeSplit),
          s(if (twoPaneReason != 0) twoPaneReason else R.string.NggramFoldHingeSplitSub),
          checked = settings.foldHingeSplit(), enabled = NggramSettingDeps.twoPaneOptionsEnabled()
        ) {
          settings.setFoldHingeSplit(it)
          host.activity.nggramTwoPane()?.update()
        }
        switch(R.id.btn_nggramFoldTabletop, s(R.string.NggramFoldTabletop), s(R.string.NggramFoldTabletopSub), checked = settings.foldTabletop()) {
          settings.setFoldTabletop(it)
        }
      }
      description(R.string.NggramFoldInfo)
    }

    header(R.string.NggramHeaderDragDrop)
    group {
      switch(R.id.btn_nggramDragDrop, s(R.string.NggramDragDrop), s(R.string.NggramDragDropSub), checked = settings.dragDrop()) {
        settings.setDragDrop(it)
      }
      switch(R.id.btn_nggramOpenBeside, s(R.string.NggramOpenBeside), s(R.string.NggramOpenBesideSub), checked = settings.openBeside()) {
        settings.setOpenBeside(it)
      }
    }
    description(R.string.NggramDragDropInfo)
  }
}
