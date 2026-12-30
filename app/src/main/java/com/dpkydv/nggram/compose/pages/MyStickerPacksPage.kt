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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.dpkydv.nggram.chats.NggramStickerPacks
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.R
import org.thunderdog.challegram.navigation.ViewController
import org.thunderdog.challegram.tool.UI

/** My sticker and emoji packs: the packs you made (open, add pictures, copy the link) and a new one of either kind. */
@Composable
fun MyStickerPacksPage() {
  val host = LocalNggramHost.current
  val tdlib = host.tdlib
  var sets by remember { mutableStateOf<Array<TdApi.StickerSetInfo>?>(null) }
  var reload by remember { mutableIntStateOf(0) }
  LaunchedEffect(reload, host.version) {
    tdlib.send(TdApi.GetOwnedStickerSets(0, 100)) { result, _ ->
      UI.post { sets = result?.sets ?: emptyArray() }
    }
  }
  val changed = Runnable { reload++ }

  SettingsPage(title = str(R.string.NggramStickerPacksMine)) {
    group("create") {
      action(R.id.btn_nggramStickerPackCreate, s(R.string.NggramStickerPackNew), s(R.string.NggramStickerPackNewSub), icon = R.drawable.baseline_add_24) {
        NggramStickerPacks.create(host.controller, false, changed)
      }
      action(R.id.btn_nggramEmojiPackCreate, s(R.string.NggramEmojiPackNew), s(R.string.NggramEmojiPackNewSub), icon = R.drawable.baseline_emoticon_outline_24) {
        NggramStickerPacks.create(host.controller, true, changed)
      }
    }
    val list = sets
    when {
      list == null -> loading()
      list.isEmpty() -> description(R.string.NggramStickerPacksNone)
      else -> {
        header(R.string.NggramStickerPacksMine)
        group("packs") {
          list.forEach { set ->
            value(R.id.btn_nggramStickerPackOpen, set.title, s(if (NggramStickerPacks.isEmoji(set)) R.string.NggramEmojiPackCount else R.string.NggramStickerPackCount, set.size), key = set.id.toString()) {
              host.controller.showOptions(
                set.title,
                intArrayOf(R.id.btn_nggramStickerPackOpen, R.id.btn_nggramStickerPackAdd, R.id.btn_nggramStickerPackLink),
                arrayOf(s(R.string.NggramStickerPackOpen), s(R.string.NggramStickerPackAdd), s(R.string.CopyLink)),
                intArrayOf(ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL),
                intArrayOf(R.drawable.deproko_baseline_insert_sticker_24, R.drawable.baseline_add_24, R.drawable.baseline_link_24)
              ) { _, id ->
                when (id) {
                  R.id.btn_nggramStickerPackOpen -> tdlib.ui().showStickerSet(host.controller, set.id, null)
                  R.id.btn_nggramStickerPackAdd -> NggramStickerPacks.addTo(host.controller, set, changed)
                  R.id.btn_nggramStickerPackLink -> UI.copyText(NggramStickerPacks.link(set), R.string.CopiedLink)
                }
                true
              }
            }
          }
        }
      }
    }
    description(R.string.NggramStickerPacksInfo)
  }
}
