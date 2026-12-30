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
import com.dpkydv.nggram.chats.NggramFilters
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/** Filters: sponsored messages and blocked users, then word filters and hidden people (pages further in). */
@Composable
fun FiltersPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramFilters), pinnedHeight = FILTERS_PREVIEW, pinned = { FiltersPreview() }) {
    val settings = NggramSettings.instance()

    header(R.string.NggramHeaderHide)
    group {
      switch(R.id.btn_nggramHideSponsored, s(R.string.NggramHideSponsored), s(R.string.NggramHideSponsoredSub), checked = settings.hideSponsored()) {
        settings.setHideSponsored(it)
      }
      switch(R.id.btn_nggramHideBlocked, s(R.string.NggramHideBlocked), s(R.string.NggramHideBlockedSub), checked = settings.hideBlocked()) {
        settings.setHideBlocked(it)
      }
      switch(R.id.btn_nggramZalgoFilter, s(R.string.NggramZalgoFilter), s(R.string.NggramZalgoFilterSub), checked = settings.zalgoFilter()) {
        settings.setZalgoFilter(it)
      }
    }

    header(R.string.NggramHeaderWords)
    group {
      val count = NggramFilters.getFilters().size
      val countText = when (count) {
        0 -> s(R.string.NggramNone)
        1 -> s(R.string.NggramFilterCountOne)
        else -> s(R.string.NggramFilterCount, count)
      }
      value(R.id.btn_nggramFilters, s(R.string.NggramWordFilters), countText) {
        host.openPage(NggramPage.WORD_FILTERS)
      }
    }
    description(R.string.NggramFiltersInfo)

    header(R.string.NggramHeaderPeople)
    group {
      val count = NggramFilters.shadowBannedCount(host.tdlib)
      val countText = when (count) {
        0 -> s(R.string.NggramNone)
        1 -> s(R.string.NggramPeopleCountOne)
        else -> s(R.string.NggramPeopleCount, count)
      }
      value(R.id.btn_nggramHiddenPeople, s(R.string.NggramShadowBanned), countText) {
        host.openPage(NggramPage.HIDDEN_PEOPLE)
      }
    }
    description(R.string.NggramShadowBanInfo)
  }
}
