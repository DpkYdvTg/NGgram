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
package com.dpkydv.nggram.translate;

import com.dpkydv.nggram.NggramSettings;
import com.dpkydv.nggram.appearance.NggramChoice;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;

import me.vkryl.core.lambda.RunnableInt;

/**
 * The translation service picker, shared by NGgram's Translation settings and Telegram X's Translate messages page.
 */
public final class NggramTranslateProviderPicker {
  private NggramTranslateProviderPicker () { }

  /**
   * Telegram, Google Translate or Yandex Translate; a third-party service asks once, saying the text goes to it.
   * {@code onChosen} gets the new service (never the current one) and saves it.
   */
  public static void show (ViewController<?> c, RunnableInt onChosen) {
    int[] providers = NggramTranslator.PROVIDERS;
    String[] titles = new String[providers.length];
    for (int i = 0; i < providers.length; i++) {
      titles[i] = NggramTranslator.name(providers[i]);
    }
    final int current = NggramChoice.indexOf(providers, NggramSettings.instance().translateProvider());
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E r6: an M3 single-choice sheet with the current service checked; a tap picks it
      if (com.dpkydv.nggram.appearance.NggramR6B1Pickers.showChoiceSheet(c, Lang.getString(R.string.NggramR6B1TranslationService), null, titles, current, true, null,
        index -> choose(c, providers[index], onChosen))) {
        return;
      }
    }
    NggramChoice.show(c, Lang.getString(R.string.NggramTrProvider), titles, current, (itemView, optionId) -> {
      choose(c, providers[optionId - 1], onChosen);
      return true;
    });
  }

  /** Saves {@code provider} through {@code onChosen}; a third-party service asks once, saying the text goes to it. */
  private static void choose (ViewController<?> c, int provider, RunnableInt onChosen) {
    NggramSettings settings = NggramSettings.instance();
    if (provider == settings.translateProvider()) {
      return;
    }
    if (NggramTranslator.isThirdParty(provider) && !settings.translateNoticeShown(provider)) {
      String name = NggramTranslator.name(provider);
      c.showConfirm(NggramTranslator.info(provider), Lang.getString(R.string.NggramTrUse, name), () -> {
        settings.setTranslateNoticeShown(provider);
        onChosen.runWithInt(provider);
      });
    } else {
      onChosen.runWithInt(provider);
    }
  }
}
