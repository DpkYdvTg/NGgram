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
import com.dpkydv.nggram.checkin.NggramCheckInSheet
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Notifications and sounds › Check In: the safety timer's defaults (com.dpkydv.nggram.checkin, started from a chat's ⋮
 * menu). The same rows as the classic page.
 */
@Composable
fun CheckInPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramCheckInHeader), pinnedHeight = CHECK_IN_PREVIEW, pinned = { CheckInPreview() }) {
    val settings = NggramSettings.instance()
    group {
      val timer = settings.checkInTimer()
      value(R.id.btn_nggramCheckInTimer, s(R.string.NggramCheckInTimer), NggramCheckInSheet.durationName(timer)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramCheckInTimer),
            options = NggramSettings.CHECK_IN_TIMERS.map { NggramCheckInSheet.durationName(it) to it },
            selected = timer
          ) { minutes ->
            settings.setCheckInTimer(minutes)
          }
        )
      }
      buttons(
        R.id.btn_nggramCheckInGrace, s(R.string.NggramCheckInGrace),
        // Short labels: four full plurals don't fit the connected row on the folded screen.
        NggramSettings.CHECK_IN_GRACES.map { s(R.string.NggramCheckInMinShort, it) to it },
        selected = settings.checkInGrace(),
        subtitle = s(R.string.NggramCheckInGraceSub)
      ) {
        settings.setCheckInGrace(it)
      }
      // How close counts as arrived, for "End when I arrive at a place…".
      buttons(
        R.id.btn_nggramCheckInRadius, s(R.string.NggramCheckInRadius),
        NggramSettings.CHECK_IN_RADII.map { NggramCheckInSheet.radiusName(it) to it },
        selected = settings.checkInRadius()
      ) {
        settings.setCheckInRadius(it)
      }
      val location = settings.checkInLocation()
      switch(R.id.btn_nggramCheckInLocation, s(R.string.NggramCheckInIncludeLocation), s(R.string.NggramCheckInLocationSub), checked = location) {
        settings.setCheckInLocation(it)
      }
      switch(R.id.btn_nggramCheckInBattery, s(R.string.NggramCheckInIncludeBattery), checked = settings.checkInBattery()) {
        settings.setCheckInBattery(it)
      }
      // Only applies while the alert carries a location.
      switch(
        R.id.btn_nggramCheckInFollowUp, s(R.string.NggramCheckInFollowUp),
        s(if (location) R.string.NggramCheckInFollowUpSub else R.string.NggramCheckInFollowUpNeeds),
        checked = settings.checkInFollowUp(), enabled = location
      ) {
        settings.setCheckInFollowUp(it)
      }
    }
    description(R.string.NggramCheckInInfo)
  }
}
