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

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.NggramComposeBridge
import com.dpkydv.nggram.NggramHaptics
import com.dpkydv.nggram.NggramSettingDeps
import com.dpkydv.nggram.appearance.NggramAmoled
import com.dpkydv.nggram.appearance.NggramExpressive
import com.dpkydv.nggram.appearance.NggramMaterialYou
import com.dpkydv.nggram.appearance.NggramThemesController
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.NggramComposeHost
import com.dpkydv.nggram.compose.NggramR5ChatPickers
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.Tile
import com.dpkydv.nggram.compose.ui.TileRow
import com.dpkydv.nggram.compose.ui.Tiles
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.settingsRowColors
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.compose.ui.tgxIcon
import com.dpkydv.nggram.compose.ui.tileColor
import com.dpkydv.nggram.compose.ui.nggramNoSwipeBack
import com.luckycatlabs.sunrisesunset.SunriseSunsetCalculator
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt
import me.vkryl.core.BitwiseUtils
import org.thunderdog.challegram.BaseActivity
import org.thunderdog.challegram.R
import org.thunderdog.challegram.U
import org.thunderdog.challegram.helper.LocationHelper
import org.thunderdog.challegram.theme.ThemeManager
import org.thunderdog.challegram.tool.UI
import org.thunderdog.challegram.ui.SettingsThemeController
import org.thunderdog.challegram.unsorted.Settings

/**
 * Appearance > Colors and night mode. With Expressive design: when it is dark, what dark looks like and where the colors
 * come from, under a chat by day and by night that shows them. Telegram X's color themes change nothing then (every theme
 * draws with the Material colors): they are the classic look's.
 */
@Composable
fun ColorsNightPage() {
  if (NggramExpressive.isEnabled()) Expressive() else Classic()
}

/** The classic look: its themes, night mode (on Telegram X's Themes page) and Material You. */
@Composable
private fun Classic() {
  val host = LocalNggramHost.current
  // Material You rebuilds the themes: a loading indicator stands in for its switch until that is done.
  var materialYouBusy by remember { mutableStateOf(false) }
  SettingsPage(title = str(R.string.NggramColorsNight)) {
    // Values from Telegram X, worked out once per build of the page, not while rows are drawn.
    val themeName = NggramComposeBridge.currentThemeName()
    group {
      value(R.id.btn_nggramThemes, s(R.string.NggramThemes), themeName) { host.open(NggramThemesController(host.activity, host.tdlib)) }
      value(R.id.btn_nggramAutoNightMode, s(R.string.NggramAutoNightMode), s(NggramSettingDeps.autoNightModeName())) { host.open(SettingsThemeController(host.activity, host.tdlib)) }
      if (NggramMaterialYou.isAvailable()) {
        switch(
          R.id.btn_nggramMaterialYou, s(R.string.NggramMaterialYou), s(R.string.NggramMaterialYouSub),
          checked = NggramMaterialYou.isEnabled(), busy = materialYouBusy
        ) {
          materialYouBusy = true
          NggramMaterialYou.toggle(host.controller) {
            materialYouBusy = false
            if (!host.controller.isDestroyed) {
              host.changed()
              host.themeChanged()
            }
          }
        }
      }
    }
    if (NggramMaterialYou.isAvailable()) {
      description(R.string.NggramMaterialYouInfo)
    }
  }
}

@Composable
private fun Expressive() {
  val host = LocalNggramHost.current
  // More colors: its dialog is open
  var moreColors by remember { mutableStateOf(false) }
  SettingsPage(title = str(R.string.NggramColorsNight), pinnedHeight = PREVIEW, pinned = { DayAndNight(host) }) {
    val dark = Dark.current()
    group("night") {
      custom("night", R.id.btn_nggramAutoNightMode) { DarkRow(it, host) }
      if (dark == Dark.SCHEDULE) {
        custom("schedule", R.id.btn_nggramNightSchedule) { ScheduleRow(it, host) }
      } else if (dark == Dark.SENSOR) {
        custom("sensor", R.id.btn_nggramNightLight) { SensorRow(it, host) }
      }
      custom("look", R.id.btn_nggramNightLook) { LookRow(it, host) }
    }
    colorSource(host) { moreColors = true }
    description(R.string.NggramColorsClassicThemes)
  }
  if (moreColors) {
    NggramMoreColorsDialog { moreColors = false }
  }
}

// When it is dark

/** Telegram X's auto night mode, and its night mode switch while that is off, as one choice. */
private enum class Dark(@param:DrawableRes val icon: Int, @param:StringRes val title: Int, val mode: Int) {
  LIGHT(R.drawable.nggram_light_mode_24, R.string.NggramNightLight, Settings.NIGHT_MODE_NONE),
  DARK(R.drawable.baseline_brightness_2_24, R.string.NggramNightDark, Settings.NIGHT_MODE_NONE),
  PHONE(R.drawable.nggram_m3e_r4pre_device_phone_24, R.string.NggramNightPhone, Settings.NIGHT_MODE_SYSTEM),
  SCHEDULE(R.drawable.baseline_schedule_24, R.string.NggramNightSchedule, Settings.NIGHT_MODE_SCHEDULED),
  SENSOR(R.drawable.nggram_light_sensor_24, R.string.NggramNightSensor, Settings.NIGHT_MODE_AUTO);

  fun pick(activity: BaseActivity) {
    Settings.instance().setAutoNightMode(mode) // the others look at once whether it is dark now
    when (this) {
      LIGHT, DARK -> ThemeManager.instance().setInNightMode(this == DARK, true)
      SENSOR -> activity.checkNightMode()
      else -> {}
    }
  }

  companion object {
    fun current(): Dark = when (Settings.instance().nightMode) {
      Settings.NIGHT_MODE_SYSTEM -> PHONE
      Settings.NIGHT_MODE_SCHEDULED -> SCHEDULE
      Settings.NIGHT_MODE_AUTO -> SENSOR
      else -> if (ThemeManager.instance().isCurrentThemeDark) DARK else LIGHT
    }

    fun all(activity: Context): List<Dark> = entries.filter { it != SENSOR || maxLight(activity) > 0f }
  }
}

@Composable
private fun DarkRow(shapes: ListItemShapes, host: NggramComposeHost) {
  host.version
  host.themeVersion
  val current = Dark.current()
  val all = remember { Dark.all(host.activity) }
  TileRow(R.id.btn_nggramAutoNightMode, shapes, s(R.string.NggramNightWhen), s(current.title)) {
    // The one picked comes into view, with the one before it
    val at = all.indexOf(current)
    val list = rememberLazyListState((at - 1).coerceAtLeast(0))
    LaunchedEffect(at) { list.animateScrollToItem((at - 1).coerceAtLeast(0)) }
    Tiles(at, list) {
      items(all.size, key = { all[it].name }) { i ->
        val dark = all[i]
        Tile(current == dark, s(dark.title), onPick = {
          dark.pick(host.activity)
          host.changed()
        }) { color -> Icon(painterResource(dark.icon), contentDescription = null, tint = color, modifier = Modifier.size(30.dp)) }
      }
    }
  }
}

/** From and To, each with the clock to set it, and the sun's own times where the phone is. */
@Composable
private fun ScheduleRow(shapes: ListItemShapes, host: NggramComposeHost) {
  host.version
  var isLocating by remember { mutableStateOf(false) }
  val settings = Settings.instance()
  Column(
    Modifier.fillMaxWidth().clip(shapes.shape).background(settingsRowColors(R.id.btn_nggramNightSchedule).containerColor).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      TimeBox(host, R.string.NggramNightFrom, settings.nightModeScheduleOn, true, RoundedCornerShape(20.dp, 8.dp, 8.dp, 20.dp), Modifier.weight(1f))
      TimeBox(host, R.string.NggramNightTo, settings.nightModeScheduleOff, false, RoundedCornerShape(8.dp, 20.dp, 20.dp, 8.dp), Modifier.weight(1f))
    }
    val scheme = MaterialTheme.colorScheme
    Row(
      Modifier.fillMaxWidth().clip(CircleShape).background(scheme.secondaryContainer).clickable(enabled = !isLocating, role = Role.Button) {
        isLocating = true
        sunTimes(host) { isLocating = false }
      }.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
    ) {
      Icon(tgxIcon(R.drawable.baseline_location_on_24), contentDescription = null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
      Text(s(if (isLocating) R.string.NggramNightSunBusy else R.string.NggramNightSun), style = MaterialTheme.typography.labelLarge, color = scheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun TimeBox(host: NggramComposeHost, @StringRes title: Int, time: Int, isStart: Boolean, shape: Shape, modifier: Modifier) {
  val scheme = MaterialTheme.colorScheme
  Column(
    modifier.clip(shape).background(tileColor()).clickable(role = Role.Button) {
      NggramR5ChatPickers.showTimePicker(
        host.activity, s(title), BitwiseUtils.splitIntToHour(time), BitwiseUtils.splitIntToMinute(time), !UI.needAmPm()
      ) { hour, minute ->
        Settings.instance().setNightModeSchedule(BitwiseUtils.mergeTimeToInt(hour, minute, 0), isStart)
        host.changed()
      }
    }.padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    Text(s(title), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
    Text(U.timeToString(time), style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface, maxLines = 1)
  }
}

/** Sunset and sunrise today where the phone is, into the schedule. */
private fun sunTimes(host: NggramComposeHost, onEnd: () -> Unit) {
  LocationHelper.requestLocation(host.activity, 10000L, true, true) { errorCode, location ->
    onEnd()
    if (host.controller.isDestroyed) return@requestLocation
    if (errorCode != LocationHelper.ERROR_CODE_NONE || location == null) {
      UI.showToast(R.string.DetectLocationError, Toast.LENGTH_SHORT)
      return@requestLocation
    }
    val zone = TimeZone.getDefault()
    val now = Calendar.getInstance()
    val sunset = SunriseSunsetCalculator.getSunset(location.latitude, location.longitude, zone, now, 0.0)
    val sunrise = SunriseSunsetCalculator.getSunrise(location.latitude, location.longitude, zone, now, 0.0)
    if (sunset == null || sunrise == null) {
      UI.showToast(R.string.AutoNightModeScheduledByLocationPolarNight, Toast.LENGTH_LONG)
      return@requestLocation
    }
    fun timeOf(c: Calendar) = BitwiseUtils.mergeTimeToInt(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), 0)
    Settings.instance().setNightModeSchedule(BitwiseUtils.mergeLong(timeOf(sunset), timeOf(sunrise)))
    host.changed()
  }
}

/** The end of the slider in lux, as on Telegram X's page; 0 without a light sensor. */
private fun maxLight(context: Context): Float = try {
  val range = (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager?)?.getDefaultSensor(Sensor.TYPE_LIGHT)?.maximumRange ?: 0f
  if (range > 0f) maxOf(minOf(SensorManager.LIGHT_CLOUDY / 5f, range), Settings.MAX_NIGHT_LUX_DEFAULT * 1.5f) else 0f
} catch (t: Throwable) {
  0f
}

/** How dark it has to be around the phone, and how light it is now. */
@Composable
private fun SensorRow(shapes: ListItemShapes, host: NggramComposeHost) {
  val view = LocalView.current
  val max = remember { maxLight(host.activity).coerceAtLeast(1f) }
  var limit by remember { mutableFloatStateOf((Settings.instance().maxNightLux / max).coerceIn(0f, 1f)) }
  var now by remember { mutableFloatStateOf(-1f) }
  DisposableEffect(Unit) {
    val listener = BaseActivity.LuxChangeListener { now = (it / max).coerceIn(0f, 1f) }
    host.activity.addLuxListener(listener)
    onDispose { host.activity.removeLuxListener(listener) }
  }
  fun percent(value: Float) = "${(value * 100f).roundToInt()}%"
  TileRow(R.id.btn_nggramNightLight, shapes, s(R.string.NggramNightLimit), percent(limit)) {
    Slider(
      value = limit,
      onValueChange = {
        if ((it * 20f).roundToInt() != (limit * 20f).roundToInt()) NggramHaptics.segmentTick(view)
        limit = it
        Settings.instance().setNightModeMaxLux(it * max, false)
        host.activity.checkNightMode()
      },
      onValueChangeFinished = { Settings.instance().setNightModeMaxLux(limit * max, true) },
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 4.dp).nggramNoSwipeBack()
        .semantics { contentDescription = s(R.string.NggramNightLimit); stateDescription = percent(limit) }
    )
    if (now >= 0f) {
      Text(s(R.string.NggramNightNow, percent(now)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp))
    }
  }
}

// What dark looks like

private val LOOKS = listOf(
  NggramAmoled.STYLE_DEFAULT to R.string.NggramNightLookMaterial, NggramAmoled.STYLE_PURE_BLACK to R.string.NggramPureBlack, NggramAmoled.STYLE_NIGHT_BLUE to R.string.NggramNightBlue
)

@Composable
private fun LookRow(shapes: ListItemShapes, host: NggramComposeHost) {
  host.version
  val style = NggramAmoled.savedStyle()
  TileRow(R.id.btn_nggramNightLook, shapes, s(R.string.NggramNightLook), s(LOOKS.first { it.first == style }.second)) {
    Tiles(0) {
      items(LOOKS.size, key = { LOOKS[it].first }) { i ->
        val (look, name) = LOOKS[i]
        Tile(style == look, s(name), onPick = {
          NggramAmoled.setStyle(look)
          host.themeChanged()
          host.changed()
        }) {
          // A page, a card on it, and the accent
          fun color(role: Int) = Color(NggramAmoled.sample(look, role))
          Column(
            Modifier.size(64.dp, 50.dp).clip(RoundedCornerShape(14.dp)).background(color(NggramExpressive.SURFACE))
              .border(1.dp, color(NggramExpressive.OUTLINE_VARIANT), RoundedCornerShape(14.dp)).padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            Row(
              Modifier.fillMaxWidth().weight(1f).background(color(NggramExpressive.SURFACE_CONTAINER_HIGH), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp),
              verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Box(Modifier.size(8.dp).background(color(NggramExpressive.PRIMARY), CircleShape))
              Box(Modifier.weight(1f).height(4.dp).background(color(NggramExpressive.ON_SURFACE_VARIANT), CircleShape))
            }
            Box(Modifier.align(Alignment.End).size(30.dp, 12.dp).background(color(NggramExpressive.PRIMARY), CircleShape))
          }
        }
      }
    }
  }
}

// The chat by day and by night

private val PREVIEW = 212.dp

/** Two halves of a chat, as Material's connected buttons: the one in use is the wider one. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DayAndNight(host: NggramComposeHost) {
  host.version
  host.themeVersion
  val isDark = host.isDark
  val night by animateFloatAsState(if (isDark) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "nggramNight")
  Row(
    Modifier.fillMaxWidth().height(PREVIEW).clearAndSetSemantics { contentDescription = s(R.string.NggramNightPreview) },
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    val wide = 1.2f
    val inner = 10f
    Half(false, RoundedCornerShape(28.dp, inner.dp, inner.dp, 28.dp), Modifier.weight((wide + (1f - wide) * 2f * night).coerceAtLeast(.4f)))
    Half(true, RoundedCornerShape(inner.dp, 28.dp, 28.dp, inner.dp), Modifier.weight((2f - wide + (wide - 1f) * 2f * night).coerceAtLeast(.4f)))
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Half(isNight: Boolean, shape: Shape, modifier: Modifier) {
  val style = NggramAmoled.savedStyle()
  @Composable
  fun color(role: Int): Color {
    val target = Color(if (isNight) NggramAmoled.sample(style, role) else NggramExpressive.colorFor(role, false))
    return animateColorAsState(target, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "nggramHalf").value
  }
  val page = color(NggramExpressive.SURFACE)
  val text = color(NggramExpressive.ON_SURFACE)
  val quiet = color(NggramExpressive.ON_SURFACE_VARIANT)
  val card = color(NggramExpressive.SURFACE_CONTAINER_HIGH)
  val primary = color(NggramExpressive.PRIMARY)
  Column(
    modifier.fillMaxHeight().clip(shape).background(page).border(1.dp, color(NggramExpressive.OUTLINE_VARIANT), shape).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Box(
        Modifier.size(38.dp).background(color(NggramExpressive.PRIMARY_CONTAINER), (if (isNight) MaterialShapes.Cookie9Sided else MaterialShapes.Sunny).toShape()),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          painterResource(if (isNight) R.drawable.baseline_brightness_2_24 else R.drawable.nggram_light_mode_24), contentDescription = null,
          tint = color(NggramExpressive.ON_PRIMARY_CONTAINER), modifier = Modifier.size(18.dp)
        )
      }
      Text(s(if (isNight) R.string.NggramNightHalfNight else R.string.NggramNightHalfDay), style = MaterialTheme.typography.titleMedium, color = text, maxLines = 1)
    }
    Spacer(Modifier.weight(1f))
    Bubble(R.string.NggramNightText1, card, text, Modifier)
    Bubble(R.string.NggramNightText2, primary, color(NggramExpressive.ON_PRIMARY), Modifier.align(Alignment.End))
    Row(
      Modifier.fillMaxWidth().padding(top = 4.dp).height(40.dp).background(color(NggramExpressive.SURFACE_CONTAINER_HIGHEST), CircleShape).padding(start = 12.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(s(R.string.Message), style = MaterialTheme.typography.bodyMedium, color = quiet, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
      Box(Modifier.size(28.dp).background(color(NggramExpressive.SECONDARY_CONTAINER), CircleShape), contentAlignment = Alignment.Center) {
        Icon(tgxIcon(R.drawable.baseline_mic_24), contentDescription = null, tint = color(NggramExpressive.ON_SECONDARY_CONTAINER), modifier = Modifier.size(17.dp))
      }
    }
  }
}

@Composable
private fun Bubble(@StringRes text: Int, color: Color, content: Color, modifier: Modifier) {
  Text(
    s(text), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis,
    modifier = modifier.background(color, RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 8.dp)
  )
}
