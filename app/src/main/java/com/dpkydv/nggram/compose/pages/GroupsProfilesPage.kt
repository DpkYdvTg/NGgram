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
import com.dpkydv.nggram.appearance.NggramR5Lists
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R
import org.thunderdog.challegram.unsorted.Settings

/** Chats and messages > Groups, channels and profiles, under a channel's post and a profile. */
@Composable
fun GroupsProfilesPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramGroupsProfiles), pinnedHeight = GROUPS_PROFILES_PREVIEW, pinned = { GroupsProfilesPreview() }) {
    val settings = NggramSettings.instance()

    header(R.string.NggramHeaderGroupsChannels)
    group {
      switch(
        R.id.btn_nggramR7ChannelReactions, s(R.string.NggramR7ChReactTitle), s(R.string.NggramR7ChReactSub),
        checked = settings.channelReactions()
      ) {
        // Open chats follow at once: MessagesController listens for the key.
        settings.setChannelReactions(it)
      }
    }
    description(R.string.NggramR7ChReactInfo)

    group {
      switch(R.id.btn_nggramChannelForwardButton, s(R.string.NggramChannelForwardButton), s(R.string.NggramChannelForwardButtonSub), checked = settings.channelForwardButton()) {
        settings.setChannelForwardButton(it)
      }
      switch(R.id.btn_nggramPullToNext, s(R.string.NggramPullToNext), s(R.string.NggramPullToNextSub), checked = settings.pullToNext()) {
        settings.setPullToNext(it)
      }
      // Join requests: the add button asks first, until "Approve, and don't ask again" is picked once
      switch(R.id.btn_nggramApproveAlways, s(R.string.NggramJoinRequestConfirm), s(R.string.NggramJoinRequestConfirmInfo), checked = !settings.joinRequestApproveDirectly()) {
        settings.setJoinRequestApproveDirectly(!it)
      }
    }

    header(R.string.NggramHeaderProfiles)
    group {
      switch(R.id.btn_nggramShowPeerIds, s(R.string.NggramShowPeerIds), s(R.string.NggramShowPeerIdsSub), checked = settings.showPeerIds()) {
        settings.setShowPeerIds(it)
      }
      switch(R.id.btn_nggramProfileLocalTime, s(R.string.NggramProfileLocalTime), s(R.string.NggramProfileLocalTimeSub), checked = settings.profileLocalTime()) {
        settings.setProfileLocalTime(it)
      }
      // The shared media tab a profile opens on; a profile without it opens its first tab
      val profileTab = settings.profileTab()
      value(R.id.btn_nggramProfileTab, s(R.string.NggramProfileTab), s(NggramSettingDeps.profileTabName(profileTab))) {
        val choices = NggramSettingDeps.PROFILE_TAB_CHOICES.toList()
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramProfileTab),
            info = s(R.string.NggramProfileTabInfo),
            options = choices.map { s(NggramSettingDeps.profileTabName(it)) to it },
            selected = profileTab
          ) { settings.setProfileTab(it) }
        )
      }
      // Telegram X's: photos and videos as two shared media tabs (it was on Media, links and camera)
      switch(R.id.btn_separateMedia, NggramR5Lists.label(R.string.SeparateMediaTab), checked = Settings.instance().needSeparateMediaTab()) {
        Settings.instance().setNeedSeparateMediaTab(it)
      }
    }
  }
}
