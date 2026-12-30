package com.dpkydv.nggram.appearance;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.UI;

/**
 * Telegram X theme files are made for the classic design. With Expressive design on, most of NGgram takes the M3E
 * scheme's colours, so a custom theme only shows here and there. Before such a theme is applied, NGgram offers to turn
 * Expressive design off (the app restarts), to apply it anyway, or to cancel. NGgram's own pack themes skip this.
 */
public final class NggramThemeGate {
  private NggramThemeGate () { }

  /** Runs {@code apply} now, or after asking when Expressive design is on. */
  public static void confirm (ViewController<?> c, Runnable apply) {
    if (!NggramExpressive.isEnabled()) {
      apply.run();
      return;
    }
    c.nggramShowConfirm(null,
      Lang.getString(R.string.NggramThemeGateTitle),
      Lang.getString(R.string.NggramThemeGateText),
      new int[] {R.id.btn_nggramThemeGateTurnOff, R.id.btn_nggramThemeGateApply, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.NggramThemeGateTurnOff), Lang.getString(R.string.NggramThemeGateApply), Lang.getString(R.string.Cancel)},
      new int[] {ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL},
      new int[] {R.drawable.baseline_palette_24, R.drawable.baseline_check_circle_24, R.drawable.baseline_cancel_24},
      (itemView, id) -> {
        if (id == R.id.btn_nggramThemeGateTurnOff) {
          apply.run();
          // After the theme switch is saved: Expressive design off restarts the app into the classic design
          UI.post(() -> {
            if (!c.isDestroyed()) {
              NggramExpressive.setEnabled(c, false);
            }
          }, 400);
        } else if (id == R.id.btn_nggramThemeGateApply) {
          apply.run();
        }
        return true;
      });
  }
}
