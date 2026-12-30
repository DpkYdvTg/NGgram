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

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.business.NggramQuickReplies
import com.dpkydv.nggram.business.NggramQuickReplyCommands
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.NggramPage
import com.dpkydv.nggram.compose.NggramR5ChatPickers
import com.dpkydv.nggram.compose.ui.PageScope
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.compose.ui.tgxIcon
import org.drinkless.tdlib.TdApi
import org.thunderdog.challegram.R
import org.thunderdog.challegram.component.user.BubbleView
import org.thunderdog.challegram.core.Lang
import org.thunderdog.challegram.telegram.Tdlib
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.ui.ContactsController
import org.thunderdog.challegram.component.dialogs.SearchManager
import org.thunderdog.challegram.util.UserPickerMultiDelegate
import java.util.concurrent.TimeUnit

private const val TAG = "NggramBusiness"

/** The quick reply Telegram's greeting message uses, as official Telegram names it. */
const val GREETING_SHORTCUT = "hello"

/** The quick reply Telegram's away message uses, as official Telegram names it. */
const val AWAY_SHORTCUT = "away"

/** The account's BusinessInfo, read again whenever the page gets focus; null until Telegram answers. */
@Composable
private fun rememberBusinessInfo(host: NggramComposeHost): Pair<Boolean, TdApi.BusinessInfo?> {
  val tdlib = host.tdlib
  var loaded by remember { mutableStateOf(false) }
  var info by remember { mutableStateOf<TdApi.BusinessInfo?>(null) }
  DisposableEffect(tdlib, host.version) {
    var active = true
    tdlib.send(TdApi.GetUserFullInfo(tdlib.myUserId())) { result, _ ->
      UI.post {
        if (active) {
          info = result?.businessInfo
          loaded = true
        }
      }
    }
    onDispose { active = false }
  }
  return loaded to info
}

/** Redraws while mounted whenever the quick replies change; returns the change count to read. */
@Composable
private fun rememberShortcuts(store: NggramQuickReplies): Int {
  var version by remember { mutableStateOf(0) }
  DisposableEffect(store) {
    val listener = NggramQuickReplies.Listener { version++ }
    store.addListener(listener)
    store.load()
    onDispose { store.removeListener(listener) }
  }
  return version
}

/**
 * NGgram: Telegram Business (included with Premium), like official Telegram's page: each part NGgram has, with its state.
 */
@Composable
fun BusinessPage() {
  val host = LocalNggramHost.current
  val tdlib = host.tdlib
  val store = tdlib.nggramQuickReplies()
  val shortcuts = rememberShortcuts(store)
  val (loaded, info) = rememberBusinessInfo(host)

  SettingsPage(title = str(R.string.NggramPremiumBusiness)) {
    shortcuts // read: the quick reply count follows Telegram's updates
    val premium = tdlib.hasPremium()
    val needs = s(R.string.NggramPremiumNeeds)
    val dots = "…"
    group {
      val count = store.list().size
      link(1, s(R.string.NggramQuickReplies), if (!premium) needs else if (count == 0) s(R.string.NggramBusinessNone) else store.list().take(3).joinToString(", ") { "/" + it.name } + if (count > 3) ", …" else "", icon = R.drawable.baseline_reply_24, enabled = premium) {
        host.openPage(NggramPage.QUICK_REPLIES)
      }
      link(2, s(R.string.NggramBusinessGreeting), if (!premium) needs else if (!loaded) dots else onOff(info?.greetingMessageSettings != null), icon = R.drawable.baseline_emoticon_outline_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_GREETING)
      }
      link(3, s(R.string.NggramBusinessAway), if (!premium) needs else if (!loaded) dots else onOff(info?.awayMessageSettings != null), icon = R.drawable.baseline_schedule_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_AWAY)
      }
      link(4, s(R.string.NggramBusinessHours), if (!premium) needs else if (!loaded) dots else onOff(info?.openingHours != null), icon = R.drawable.baseline_access_time_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_HOURS)
      }
      link(5, s(R.string.NggramBusinessLocation), if (!premium) needs else if (!loaded) dots else info?.location?.address?.takeIf { it.isNotBlank() } ?: s(R.string.NggramBusinessNotSet), icon = R.drawable.baseline_location_on_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_LOCATION)
      }
      link(6, s(R.string.NggramBusinessIntro), if (!premium) needs else if (!loaded) dots else info?.startPage?.title?.takeIf { it.isNotBlank() } ?: s(R.string.NggramBusinessNotSet), icon = R.drawable.baseline_format_text_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_INTRO)
      }
      link(7, s(R.string.NggramBusinessLinks), if (premium) s(R.string.NggramBusinessLinksShort) else needs, icon = R.drawable.baseline_link_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_LINKS)
      }
      link(8, s(R.string.NggramBusinessBot), if (premium) s(R.string.NggramBusinessBotShort) else needs, icon = R.drawable.deproko_baseline_bots_24, enabled = premium) {
        host.openPage(NggramPage.BUSINESS_BOT)
      }
    }
    description(R.string.NggramBusinessInfo)
  }
}

private fun onOff(on: Boolean): String = s(if (on) R.string.NggramBusinessOn else R.string.NggramBusinessOff)

/** A copy of [r] with [change] applied (TDLib's objects are mutable; the page keeps its own). */
private fun TdApi.BusinessRecipients.edit(change: TdApi.BusinessRecipients.() -> Unit): TdApi.BusinessRecipients =
  TdApi.BusinessRecipients(chatIds.clone(), excludedChatIds.clone(), selectExistingChats, selectNewChats, selectContacts, selectNonContacts, excludeSelected).apply(change)

internal fun defaultRecipients(): TdApi.BusinessRecipients =
  TdApi.BusinessRecipients(LongArray(0), LongArray(0), false, false, false, false, true)

private fun sameRecipients(a: TdApi.BusinessRecipients, b: TdApi.BusinessRecipients): Boolean =
  a.chatIds.contentEquals(b.chatIds) && a.selectExistingChats == b.selectExistingChats && a.selectNewChats == b.selectNewChats &&
    a.selectContacts == b.selectContacts && a.selectNonContacts == b.selectNonContacts && a.excludeSelected == b.excludeSelected

/**
 * Who gets an automatic message: all private chats except the picked ones, or only the picked ones; picked are chat
 * kinds (existing, new, contacts, non-contacts) and single chats (the people picker).
 */
internal fun PageScope.recipientRows(host: NggramComposeHost, r: TdApi.BusinessRecipients, enabled: Boolean, onChange: (TdApi.BusinessRecipients) -> Unit) {
  val tdlib = host.tdlib
  header(R.string.NggramBusinessRecipients)
  group("recipients") {
    radio(20, s(R.string.NggramBusinessAllChats), selected = r.excludeSelected, subtitle = s(R.string.NggramBusinessAllChatsInfo), enabled = enabled) {
      onChange(r.edit { excludeSelected = true })
    }
    radio(21, s(R.string.NggramBusinessOnlySelected), selected = !r.excludeSelected, subtitle = s(R.string.NggramBusinessOnlySelectedInfo), enabled = enabled) {
      onChange(r.edit { excludeSelected = false })
    }
  }
  header(if (r.excludeSelected) R.string.NggramBusinessExcluded else R.string.NggramBusinessIncluded)
  group("picked") {
    checkbox(22, s(R.string.NggramBusinessExistingChats), r.selectExistingChats, enabled = enabled) { on -> onChange(r.edit { selectExistingChats = on }) }
    checkbox(23, s(R.string.NggramBusinessNewChats), r.selectNewChats, enabled = enabled) { on -> onChange(r.edit { selectNewChats = on }) }
    checkbox(24, s(R.string.NggramBusinessContacts), r.selectContacts, enabled = enabled) { on -> onChange(r.edit { selectContacts = on }) }
    checkbox(25, s(R.string.NggramBusinessNonContacts), r.selectNonContacts, enabled = enabled) { on -> onChange(r.edit { selectNonContacts = on }) }
    action(26, s(if (r.excludeSelected) R.string.NggramBusinessExcludeChats else R.string.NggramBusinessIncludeChats), icon = R.drawable.baseline_person_add_24, enabled = enabled) {
      pickChats(host, r.chatIds, if (r.excludeSelected) R.string.NggramBusinessExcludeChats else R.string.NggramBusinessIncludeChats) { ids ->
        onChange(r.edit { chatIds = ids })
      }
    }
    r.chatIds.forEach { chatId ->
      info(
        0, tdlib.chatTitle(chatId), null, icon = R.drawable.baseline_person_24, enabled = enabled, key = "chat:$chatId",
        trailing = {
          IconButton(onClick = { onChange(r.edit { chatIds = chatIds.filter { it != chatId }.toLongArray() }) }, enabled = enabled) {
            Icon(tgxIcon(R.drawable.baseline_close_24), contentDescription = s(R.string.NggramBusinessRemoveChat))
          }
        }
      )
    }
  }
}

/** The people picker (private chats with users, no bots, not yourself); [onPicked] gets the chat ids as you go. */
private fun pickChats(host: NggramComposeHost, current: LongArray, hint: Int, onPicked: (LongArray) -> Unit) {
  var picked = current
  val picker = ContactsController(host.activity, host.tdlib)
  picker.setArguments(ContactsController.Args(object : UserPickerMultiDelegate {
    override fun getAlreadySelectedChatIds(): LongArray = picked

    override fun onAlreadyPickedChatsChanged(entries: List<BubbleView.Entry>) {
      picked = entries.mapNotNull { (it.senderId as? TdApi.MessageSenderUser)?.userId }.toLongArray() // a private chat's id is its user's
      onPicked(picked)
    }

    override fun provideMultiUserPickerHint(): Int = hint
  }).useGlobalSearch(SearchManager.FLAG_NEED_TOP_CHATS or SearchManager.FLAG_NEED_GLOBAL_SEARCH or SearchManager.FLAG_NO_BOTS or SearchManager.FLAG_NO_CHANNELS or SearchManager.FLAG_NO_SELF))
  host.open(picker)
}

/** The row for an automatic message's quick reply: its first message, or "Add a message"; a tap edits it. */
private fun PageScope.shortcutRow(host: NggramComposeHost, name: String, title: Int, enabled: Boolean) {
  val shortcut = host.tdlib.nggramQuickReplies().findByName(name)
  group {
    link(10, s(title), if (shortcut == null) s(R.string.NggramBusinessAddMessage) else NggramQuickReplyCommands.describe(shortcut), icon = R.drawable.baseline_chat_bubble_24, enabled = enabled) {
      host.openPage(NggramPage.QUICK_REPLY, 0, name)
    }
  }
}

/** A full-width Save button at the end of the page; [busy] shows a spinner in it. */
private fun PageScope.saveButton(enabled: Boolean, busy: Boolean, onSave: () -> Unit) {
  item("save") { SaveButton(enabled, busy, onSave) }
}

/** The Business pages' Save button: full width, [busy] shows a spinner in it. */
@Composable
internal fun SaveButton(enabled: Boolean, busy: Boolean, onSave: () -> Unit) {
  Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
    Button(onClick = onSave, enabled = enabled && !busy, modifier = Modifier.fillMaxWidth().height(56.dp)) {
      if (busy) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
      } else {
        Text(str(R.string.Save))
      }
    }
  }
}

/** Sends [function]; [done] runs on the UI thread, with a plain-words toast on an error. */
internal fun businessSave(tdlib: Tdlib, function: TdApi.Function<TdApi.Ok>, done: (Boolean) -> Unit) {
  tdlib.send(function) { _, error ->
    UI.post {
      if (error != null) {
        Log.w(TAG, "${function.javaClass.simpleName}: ${error.code} ${error.message}")
        UI.showToast(s(if (error.message == "PREMIUM_ACCOUNT_REQUIRED") R.string.NggramPremiumNeeds else R.string.NggramBusinessSaveFailed), Toast.LENGTH_LONG)
      } else {
        UI.showToast(R.string.NggramBusinessSaved, Toast.LENGTH_SHORT)
      }
      done(error == null)
    }
  }
}

/**
 * Greeting message (Telegram Business): the "hello" quick reply, sent by Telegram when someone messages you for the
 * first time or after [inactivityDays] without a message, to the recipients picked here.
 */
@Composable
fun BusinessGreetingPage() {
  val host = LocalNggramHost.current
  val tdlib = host.tdlib
  val store = tdlib.nggramQuickReplies()
  val shortcuts = rememberShortcuts(store)
  val (loaded, info) = rememberBusinessInfo(host)
  var edited by remember { mutableStateOf(false) }
  var on by remember { mutableStateOf(false) }
  var recipients by remember { mutableStateOf(defaultRecipients()) }
  var days by remember { mutableStateOf(7) }
  var busy by remember { mutableStateOf(false) }
  LaunchedEffect(loaded, info) {
    if (loaded && !edited) {
      // Telegram's settings, until the first change here
      val current = info?.greetingMessageSettings
      on = current != null
      recipients = current?.recipients ?: defaultRecipients()
      days = current?.inactivityDays?.takeIf { it in listOf(7, 14, 21, 28) } ?: 7
    }
  }

  SettingsPage(title = str(R.string.NggramBusinessGreeting)) {
    shortcuts // read: the message row follows the quick reply
    val premium = tdlib.hasPremium()
    val enabled = premium && loaded && !busy
    group {
      mainSwitch(1, s(R.string.NggramBusinessGreetingSwitch), checked = on) { value ->
        if (enabled) {
          edited = true
          on = value
        }
      }
    }
    description(R.string.NggramBusinessGreetingInfo)
    if (on) {
      shortcutRow(host, GREETING_SHORTCUT, R.string.NggramBusinessGreetingMessage, enabled)
      recipientRows(host, recipients, enabled) { edited = true; recipients = it }
      header(R.string.NggramBusinessInactivity)
      group {
        buttons(30, s(R.string.NggramBusinessInactivityTitle), listOf(7, 14, 21, 28).map { Lang.plural(R.string.xDays, it.toLong()) to it }, selected = days, enabled = enabled) {
          edited = true
          days = it
        }
      }
      description(R.string.NggramBusinessInactivityInfo)
    }
    if (!premium) {
      description(R.string.NggramPremiumNeeds)
    }
    saveButton(enabled && edited, busy) {
      val function = if (!on) {
        TdApi.SetBusinessGreetingMessageSettings(null)
      } else {
        val shortcut = store.findByName(GREETING_SHORTCUT)
        if (shortcut == null) {
          UI.showToast(R.string.NggramBusinessGreetingNoMessage, Toast.LENGTH_LONG)
          return@saveButton
        }
        TdApi.SetBusinessGreetingMessageSettings(TdApi.BusinessGreetingMessageSettings(shortcut.id, recipients, days))
      }
      busy = true
      businessSave(tdlib, function) { ok ->
        busy = false
        if (ok) {
          edited = false
          host.changed()
        }
      }
    }
  }
}

/**
 * Away message (Telegram Business): the "away" quick reply, sent by Telegram while you are away (always, outside your
 * opening hours or between two dates), optionally only while you are offline, to the recipients picked here.
 */
@Composable
fun BusinessAwayPage() {
  val host = LocalNggramHost.current
  val tdlib = host.tdlib
  val store = tdlib.nggramQuickReplies()
  val shortcuts = rememberShortcuts(store)
  val (loaded, info) = rememberBusinessInfo(host)
  var edited by remember { mutableStateOf(false) }
  var on by remember { mutableStateOf(false) }
  var recipients by remember { mutableStateOf(defaultRecipients()) }
  var schedule by remember { mutableStateOf<TdApi.BusinessAwayMessageSchedule>(TdApi.BusinessAwayMessageScheduleAlways()) }
  var offlineOnly by remember { mutableStateOf(true) }
  var busy by remember { mutableStateOf(false) }
  LaunchedEffect(loaded, info) {
    if (loaded && !edited) {
      // Telegram's settings, until the first change here
      val current = info?.awayMessageSettings
      on = current != null
      recipients = current?.recipients ?: defaultRecipients()
      schedule = current?.schedule ?: TdApi.BusinessAwayMessageScheduleAlways()
      offlineOnly = current?.offlineOnly ?: true
    }
  }

  SettingsPage(title = str(R.string.NggramBusinessAway)) {
    shortcuts // read: the message row follows the quick reply
    val premium = tdlib.hasPremium()
    val enabled = premium && loaded && !busy
    val hasHours = info?.openingHours != null
    group {
      mainSwitch(1, s(R.string.NggramBusinessAwaySwitch), checked = on) { value ->
        if (enabled) {
          edited = true
          on = value
        }
      }
    }
    description(R.string.NggramBusinessAwayInfo)
    if (on) {
      shortcutRow(host, AWAY_SHORTCUT, R.string.NggramBusinessAwayMessage, enabled)
      header(R.string.NggramBusinessSchedule)
      group("schedule") {
        radio(40, s(R.string.NggramBusinessScheduleAlways), selected = schedule is TdApi.BusinessAwayMessageScheduleAlways, enabled = enabled) {
          edited = true
          schedule = TdApi.BusinessAwayMessageScheduleAlways()
        }
        radio(
          41, s(R.string.NggramBusinessScheduleOutside), selected = schedule is TdApi.BusinessAwayMessageScheduleOutsideOfOpeningHours,
          subtitle = if (hasHours) null else s(R.string.NggramBusinessScheduleOutsideNoHours), enabled = enabled && hasHours
        ) {
          edited = true
          schedule = TdApi.BusinessAwayMessageScheduleOutsideOfOpeningHours()
        }
        radio(42, s(R.string.NggramBusinessScheduleCustom), selected = schedule is TdApi.BusinessAwayMessageScheduleCustom, enabled = enabled) {
          edited = true
          if (schedule !is TdApi.BusinessAwayMessageScheduleCustom) {
            val now = (tdlib.currentTimeMillis() / 1000L).toInt()
            schedule = TdApi.BusinessAwayMessageScheduleCustom(now, now + TimeUnit.DAYS.toSeconds(1).toInt())
          }
        }
      }
      val custom = schedule as? TdApi.BusinessAwayMessageScheduleCustom
      if (custom != null) {
        group("custom") {
          value(43, s(R.string.NggramBusinessScheduleStart), Lang.dateYearShortTime(custom.startDate.toLong(), TimeUnit.SECONDS), enabled = enabled) {
            pickMoment(host, s(R.string.NggramBusinessScheduleStart), custom.startDate) { date ->
              edited = true
              schedule = TdApi.BusinessAwayMessageScheduleCustom(date, maxOf(custom.endDate, date + 60))
            }
          }
          value(44, s(R.string.NggramBusinessScheduleEnd), Lang.dateYearShortTime(custom.endDate.toLong(), TimeUnit.SECONDS), enabled = enabled) {
            pickMoment(host, s(R.string.NggramBusinessScheduleEnd), custom.endDate) { date ->
              edited = true
              schedule = TdApi.BusinessAwayMessageScheduleCustom(minOf(custom.startDate, date - 60), date)
            }
          }
        }
      }
      group {
        switch(45, s(R.string.NggramBusinessOfflineOnly), s(R.string.NggramBusinessOfflineOnlyInfo), checked = offlineOnly, enabled = enabled) {
          edited = true
          offlineOnly = it
        }
      }
      recipientRows(host, recipients, enabled) { edited = true; recipients = it }
    }
    if (!premium) {
      description(R.string.NggramPremiumNeeds)
    }
    saveButton(enabled && edited, busy) {
      val function = if (!on) {
        TdApi.SetBusinessAwayMessageSettings(null)
      } else {
        val shortcut = store.findByName(AWAY_SHORTCUT)
        if (shortcut == null) {
          UI.showToast(R.string.NggramBusinessAwayNoMessage, Toast.LENGTH_LONG)
          return@saveButton
        }
        TdApi.SetBusinessAwayMessageSettings(TdApi.BusinessAwayMessageSettings(shortcut.id, recipients, schedule, offlineOnly))
      }
      busy = true
      businessSave(tdlib, function) { ok ->
        busy = false
        if (ok) {
          edited = false
          host.changed()
        }
      }
    }
  }
}

/** A date and time (seconds) with the M3 pickers, up to a year ahead; [onPick] gets the picked moment in seconds. */
private fun pickMoment(host: NggramComposeHost, title: String, initial: Int, onPick: (Int) -> Unit) {
  val tdlib = host.tdlib
  val now = tdlib.currentTimeMillis()
  val shown = NggramR5ChatPickers.showDateTimePicker(
    host.activity, title, maxOf(now, initial * 1000L), 365, android.text.format.DateFormat.is24HourFormat(host.activity), false,
    { millis -> Lang.dateYearShortTime(millis, TimeUnit.MILLISECONDS) }
  ) { millis -> onPick((millis / 1000L).toInt()) }
  if (!shown) {
    // Expressive design off: the platform's date and then time dialogs
    val calendar = java.util.Calendar.getInstance().apply { timeInMillis = maxOf(now, initial * 1000L) }
    android.app.DatePickerDialog(host.activity, { _, year, month, day ->
      android.app.TimePickerDialog(host.activity, { _, hour, minute ->
        calendar.set(year, month, day, hour, minute, 0)
        onPick((calendar.timeInMillis / 1000L).toInt())
      }, calendar.get(java.util.Calendar.HOUR_OF_DAY), calendar.get(java.util.Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(host.activity)).show()
    }, calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH), calendar.get(java.util.Calendar.DAY_OF_MONTH)).show()
  }
}
