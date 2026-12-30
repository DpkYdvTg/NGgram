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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dpkydv.nggram.compose.LocalNggramHost
import com.dpkydv.nggram.compose.ui.SettingsPage
import com.dpkydv.nggram.compose.ui.s
import com.dpkydv.nggram.compose.ui.str
import com.dpkydv.nggram.compose.ui.tgxIcon
import com.dpkydv.nggram.update.NggramUpdates
import org.thunderdog.challegram.R
import org.thunderdog.challegram.config.Device
import org.thunderdog.challegram.telegram.TdlibUi
import org.thunderdog.challegram.unsorted.Settings

private const val DEVELOPER = "https://github.com/DpkYdvTg/"
private const val GITHUB = DEVELOPER + "NGgram"
private const val PLAY = "https://play.google.com/store/apps/details?id="

/**
 * About > Support NGgram, the same in both looks: what helps it without money, and the developer's other apps, those for
 * Samsung phones only there. Nothing here asks for a donation.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SupportPage() {
  val host = LocalNggramHost.current
  fun open(url: String) = host.tdlib.ui().openUrl(host.controller, url, TdlibUi.UrlOpenParameters().disableInstantView())
  SettingsPage(title = str(R.string.NggramAboutSupport)) {
    item("hero") {
      Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        val scheme = MaterialTheme.colorScheme
        Box(Modifier.size(112.dp).background(scheme.primaryContainer, MaterialShapes.Cookie12Sided.toShape()), contentAlignment = Alignment.Center) {
          Icon(tgxIcon(R.drawable.baseline_favorite_24), contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(48.dp))
        }
        Text(s(R.string.NggramSupportInfo), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
      }
    }
    group("support") {
      link(R.id.btn_nggramSupportStar, s(R.string.NggramSupportStar), s(R.string.NggramSupportStarSub), icon = R.drawable.baseline_star_24) { open(GITHUB) }
      link(R.id.btn_nggramSupportShare, s(R.string.NggramSupportShare), s(R.string.NggramSupportShareSub), icon = R.drawable.baseline_share_arrow_24) {
        val text = s(R.string.NggramSupportShareText, "https://t.me/" + NggramUpdates.NEWS_CHANNEL)
        host.tdlib.ui().shareUrl(host.controller, "https://t.me/" + NggramUpdates.NEWS_CHANNEL, text, text, null)
      }
      link(R.id.btn_nggramSupportNews, s(R.string.NggramSupportNews), s(R.string.NggramSupportNewsSub), icon = R.drawable.baseline_bullhorn_24) { open("https://t.me/" + NggramUpdates.NEWS_CHANNEL) }
      link(R.id.btn_nggramSupportTranslate, s(R.string.NggramSupportTranslate), s(R.string.NggramSupportTranslateSub), icon = R.drawable.baseline_translate_24) { open("https://t.me/" + NggramUpdates.STABLE_GROUP) }
    }
    // The two on Google Play first, then those on GitHub (the owner's order)
    val isSamsung = Device.IS_SAMSUNG || Settings.instance().pmc().getBoolean("nggram_test_samsung", false) // the second: to see them on another phone, written there by hand
    header(R.string.NggramSupportApps)
    group("apps") {
      if (isSamsung) {
        link(R.id.btn_nggramSupportCsc, "SamCSC Changer", s(R.string.NggramSupportCscSub), icon = R.drawable.baseline_public_24) { open(PLAY + "com.dpkydv.samcsc") }
        link(R.id.btn_nggramSupportKey, "SamKey", s(R.string.NggramSupportKeySub), icon = R.drawable.baseline_vpn_key_24) { open(PLAY + "com.dpkydv.samsungdecrypter") }
        link(R.id.btn_nggramSupportOneOs, "OneOS", s(R.string.NggramSupportOneOsSub), icon = R.drawable.baseline_layers_24) { open(DEVELOPER + "OneOS") }
        link(R.id.btn_nggramSupportFonts, "SamFonts", s(R.string.NggramSupportFontsSub), icon = R.drawable.baseline_format_text_24) { open(DEVELOPER + "SamFonts") }
      }
      link(R.id.btn_nggramSupportLumora, "Lumora", s(R.string.NggramSupportLumoraSub), icon = R.drawable.baseline_movie_24) { open(DEVELOPER + "Lumora") }
    }
    description(if (isSamsung) R.string.NggramSupportAppsInfo else R.string.NggramSupportAppsInfoGitHub)
  }
}
