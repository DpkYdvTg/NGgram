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

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.NggramSettings
import com.dpkydv.nggram.chats.NggramDoubleTapReaction
import com.dpkydv.nggram.chats.NggramSwipeActions
import com.dpkydv.nggram.compose.ChoiceSpec
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.ui.GroupScope
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import org.thunderdog.challegram.R

/**
 * Chats and messages > Gestures: what a swipe on a message and a double tap do, under a small chat to try them on. Every
 * choice plays there once as it is made.
 */
@Composable
fun GesturesPage() {
  val host = LocalNggramHost.current
  // Double tap reaction and Quick reactions in swipes: their rows name the reactions, read again once those are loaded
  // (checked after every change and focus, so a reaction picked in the grid or on another device is loaded too)
  DisposableEffect(host.tdlib, host.version) {
    var active = true
    val changed = Runnable {
      if (active) {
        host.changed()
      }
    }
    NggramDoubleTapReaction.load(host.tdlib, changed)
    NggramDoubleTapReaction.loadQuick(host.tdlib, changed)
    onDispose { active = false }
  }
  SettingsPage(title = str(R.string.NggramHeaderGestures), pinnedHeight = GESTURES_PREVIEW, pinned = { GesturesPreview() }) {
    val settings = NggramSettings.instance()
    group {
      swipe(host, R.id.btn_nggramSwipeLeft, R.string.NggramSwipeLeft, toRight = false)
      swipe(host, R.id.btn_nggramSwipeRight, R.string.NggramSwipeRight, toRight = true)
      // Telegram X's Swipe actions and Quick Reaction: what else the two swipes offer
      val builtIn = NggramSwipeActions.builtIn()
      value(R.id.btn_chatSwipes, s(R.string.NggramSwipeBuiltIn), NggramSwipeActions.builtInName(builtIn)) {
        host.choose(
          ChoiceSpec(
            title = s(R.string.NggramSwipeBuiltIn),
            info = s(R.string.NggramSwipeBuiltInInfo),
            options = NggramSwipeActions.BUILT_IN_CHOICES.map { NggramSwipeActions.builtInName(it) to it },
            selected = builtIn
          ) { picked ->
            NggramSwipeActions.setBuiltIn(picked)
          }
        )
      }
      value(R.id.btn_quick_reaction, s(R.string.NggramSwipeReactions), NggramDoubleTapReaction.quickValue(host.tdlib)) {
        host.open(NggramDoubleTapReaction.newQuickPicker(host.activity, host.tdlib))
      }
    }
    description(R.string.NggramSwipeInfo)
    group {
      // Double tap on a message: one action for received messages, one for your own (Edit only there); with one set,
      // a single tap opens the menu a moment later
      doubleTap(host, settings, R.id.btn_nggramDoubleTapReact, R.string.NggramDoubleTapReceived, own = false)
      doubleTap(host, settings, R.id.btn_nggramDoubleTapOwn, R.string.NggramDoubleTapOwn, own = true)
      // Double tap reaction: the account's default reaction (TdApi.SetDefaultReactionType), picked in Telegram X's
      // reaction grid (one choice); what a double tap sends first
      val reactionReason = NggramSettingDeps.doubleTapReactionReason()
      value(
        R.id.btn_nggramDoubleTapReaction, s(R.string.NggramDoubleTapReaction),
        if (reactionReason != 0) s(reactionReason) else NggramDoubleTapReaction.rowValue(host.tdlib), enabled = reactionReason == 0
      ) {
        host.open(NggramDoubleTapReaction.newPicker(host.activity, host.tdlib))
      }
      // Select text without the menu: a long press on text that moves selects (NggramTextSelection)
      switch(R.id.btn_nggramTextSelectDrag, s(R.string.NggramSelTextDrag), s(R.string.NggramSelTextDragSub), checked = settings.textSelectDrag()) {
        settings.setTextSelectDrag(it)
      }
      switch(R.id.btn_nggramTapTimeDetails, s(R.string.NggramTapTimeDetails), s(R.string.NggramTapTimeDetailsSub), checked = settings.tapTimeForDetails()) {
        settings.setTapTimeForDetails(it)
      }
    }
  }
}

/** Double tap on a received message or on your own: the action it takes, picked in a sheet. */
private fun GroupScope.doubleTap(host: NggramComposeHost, settings: NggramSettings, id: Int, @StringRes title: Int, own: Boolean) {
  val current = settings.doubleTapAction(own)
  val actions = if (own) NggramSwipeActions.DOUBLE_TAP_OWN else NggramSwipeActions.DOUBLE_TAP_RECEIVED
  value(id, s(title), NggramSwipeActions.name(current)) {
    host.choose(
      ChoiceSpec(
        title = s(title),
        options = actions.map { NggramSwipeActions.name(it) to it },
        selected = current
      ) { action ->
        settings.setDoubleTapAction(own, action)
      }
    )
  }
}

/** Swipe left or right: the action a swipe on a message takes, picked in a sheet. */
private fun GroupScope.swipe(host: NggramComposeHost, id: Int, @StringRes title: Int, toRight: Boolean) {
  val current = NggramSwipeActions.current(host.tdlib, toRight)
  value(id, s(title), NggramSwipeActions.name(current)) {
    host.choose(
      ChoiceSpec(
        title = s(title),
        options = NggramSwipeActions.ACTIONS.map { NggramSwipeActions.name(it) to it },
        selected = current
      ) { action ->
        NggramSwipeActions.set(toRight, action)
      }
    )
  }
}
