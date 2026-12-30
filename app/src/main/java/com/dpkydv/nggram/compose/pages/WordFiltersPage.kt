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
import com.dpkydv.nggram.chats.NggramFilters
import com.dpkydv.nggram.compose.ConfirmSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.PromptSpec
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/** Filters → Word filters: add a word, phrase or pattern; tap one to remove it. Same rules as the classic page. */
@Composable
fun WordFiltersPage() {
  val host = LocalNggramHost.current
  SettingsPage(title = str(R.string.NggramWordFilters), pinnedHeight = FILTERS_PREVIEW, pinned = { FiltersPreview() }) {
    header(R.string.NggramFilterWords)
    group {
      action(R.id.btn_nggramAddFilter, s(R.string.NggramAddFilter), icon = R.drawable.baseline_add_24) {
        host.prompt(
          PromptSpec(title = s(R.string.NggramAddFilter), hint = s(R.string.NggramFilterHint), confirm = s(R.string.Save)) { result ->
            val text = result.trim()
            if (text.isNotEmpty()) {
              val filters = NggramFilters.getFilters()
              if (!filters.contains(text)) {
                filters.add(text)
                NggramFilters.setFilters(filters)
              }
            }
          }
        )
      }
      for (filter in NggramFilters.getFilters()) {
        // The words are the user's own text: one row each, tap to remove.
        action(R.id.btn_nggramFilter, filter, key = filter) {
          host.confirm(
            ConfirmSpec(text = filter, confirm = s(R.string.NggramRemoveFilter), destructive = true) {
              val filters = NggramFilters.getFilters()
              filters.remove(filter)
              NggramFilters.setFilters(filters)
            }
          )
        }
      }
    }
    description(R.string.NggramFiltersInfo)
  }
}
