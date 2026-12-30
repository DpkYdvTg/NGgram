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
package com.dpkydv.nggram.chats;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.dpkydv.nggram.appearance.NggramIconPack;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;

import me.vkryl.android.widget.FrameLayoutFix;

/**
 * The bar under the chat header while the chat is auto-translated: "Translating from Russian". Tapping it offers
 * Stop translating and Translate to; the cross stops translating right away.
 */
public final class NggramAutoTranslateBar extends FrameLayoutFix {
  public static int height () {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return Screen.dp(48f); // NGgram: room for the 40dp icon button and its 48dp touch target
    }
    return Screen.dp(36f);
  }

  private final TextView label;
  /** NGgram: what fades and rises in on a spring when the bar appears (Expressive design only). */
  @Nullable private View[] nggramContent;
  @Nullable private com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramEnter;
  /** NGgram: the cross and what it runs, so a tap on its zone is never taken by the bar (Expressive design only). */
  @Nullable private View nggramClose;
  @Nullable private View.OnClickListener nggramOnClose;

  public NggramAutoTranslateBar (Context context, @Nullable ViewController<?> themeProvider, View.OnClickListener onClick, View.OnClickListener onClose) {
    super(context);
    setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height()));
    RippleSupport.setSimpleWhiteBackground(this, themeProvider);
    Views.setClickable(this);
    setOnClickListener(v -> {
      // NGgram: a tap that reached the bar inside the cross's zone (e.g. while the content still rises in) is the cross
      if (nggramClose != null && nggramOnClose != null && nggramInCloseZone(nggramDownX)) {
        nggramOnClose.onClick(nggramClose);
      } else {
        onClick.onClick(v);
      }
    });

    boolean rtl = Lang.rtl();
    int side = rtl ? Gravity.RIGHT : Gravity.LEFT, otherSide = rtl ? Gravity.LEFT : Gravity.RIGHT;

    ImageView icon = new ImageView(context);
    icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
    icon.setImageResource(NggramIconPack.map(R.drawable.baseline_translate_24));
    icon.setColorFilter(Theme.iconColor());
    int iconPadding = Screen.dp(8f);
    icon.setPadding(iconPadding, iconPadding, iconPadding, iconPadding);
    icon.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(36f), ViewGroup.LayoutParams.MATCH_PARENT, side | Gravity.TOP, rtl ? 0 : Screen.dp(6f), 0, rtl ? Screen.dp(6f) : 0, 0));
    addView(icon);

    label = Views.newTextView(context, 15f, Theme.getColor(ColorId.text), side | Gravity.CENTER_VERTICAL, 0);
    label.setSingleLine(true);
    label.setEllipsize(TextUtils.TruncateAt.END);
    label.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, side | Gravity.TOP, rtl ? Screen.dp(40f) : Screen.dp(46f), 0, rtl ? Screen.dp(46f) : Screen.dp(40f), 0));
    addView(label);

    ImageView close = new ImageView(context);
    close.setScaleType(ImageView.ScaleType.CENTER);
    close.setImageResource(NggramIconPack.map(R.drawable.baseline_close_18));
    close.setColorFilter(Theme.iconColor());
    close.setBackgroundResource(R.drawable.bg_btn_header);
    close.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(40f), ViewGroup.LayoutParams.MATCH_PARENT, otherSide | Gravity.TOP));
    close.setContentDescription(Lang.getString(R.string.NggramStopTranslating));
    Views.setClickable(close);
    close.setOnClickListener(onClose);
    addView(close);

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // Material 3 Expressive list item on a card of the group under the app bar (the bar stack gives it the
      // surfaceContainerHigh card): a 24dp onSurfaceVariant leading icon 16dp from the start, the label in labelLarge
      // onSurface 16dp after it (56dp), and the cross as the trailing standard icon button: a 24dp icon 16dp from the
      // end inside a 40dp state layer whose corners spring to 8dp on press. Its touch target is the whole trailing
      // 56dp x 48dp of the card (at least the M3 48dp minimum), so a tap anywhere on the cross closes the bar instead
      // of falling through to the bar (which opens the options) or past the card's edge. The content fades and
      // rises in on a spring when the bar appears.
      int iconSize = Screen.dp(24f);
      icon.setPadding(0, 0, 0, 0);
      icon.setLayoutParams(FrameLayoutFix.newParams(iconSize, iconSize, side | Gravity.CENTER_VERTICAL, rtl ? 0 : Screen.dp(16f), 0, rtl ? Screen.dp(16f) : 0, 0));
      com.dpkydv.nggram.appearance.NggramExpressive.applyText(label, com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L, false);
      label.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, side | Gravity.TOP, Screen.dp(56f), 0, Screen.dp(56f), 0));
      close.setImageResource(NggramIconPack.map(R.drawable.baseline_close_24));
      close.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(56f), ViewGroup.LayoutParams.MATCH_PARENT, otherSide | Gravity.TOP));
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(close); // the 40dp state layer, centred in the 56dp target
      nggramContent = new View[] {icon, label, close};
      nggramClose = close;
      nggramOnClose = onClose;
    }

    if (themeProvider != null) {
      themeProvider.addThemeFilterListener(icon, ColorId.icon);
      themeProvider.addThemeFilterListener(close, ColorId.icon);
      themeProvider.addThemeTextColorListener(label, ColorId.text);
      themeProvider.addThemeInvalidateListener(this);
    }
  }

  public void setText (CharSequence text) {
    if (!TextUtils.equals(label.getText(), text)) {
      label.setText(text);
    }
  }

  /** Where a tooltip about auto-translate points to. */
  public View anchor () {
    return label;
  }

  // NGgram: the trailing 56dp of the bar belongs to the cross

  private float nggramDownX = -1f;

  private boolean nggramInCloseZone (float x) {
    if (x < 0f || getWidth() == 0) {
      return false;
    }
    int zone = Screen.dp(56f);
    return Lang.rtl() ? x < zone : x > getWidth() - zone;
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent e) {
    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
      nggramDownX = e.getX();
    }
    return super.dispatchTouchEvent(e);
  }

  // NGgram: Material 3 Expressive enter. The bar stack slides the card in; its content fades in and rises 8dp on a
  // spring (spatial default) with it. Only alpha and translation change per frame. Reduce motion: no motion.

  private boolean nggramShown;

  @Override
  protected void onVisibilityChanged (@NonNull View changedView, int visibility) {
    super.onVisibilityChanged(changedView, visibility);
    if (changedView == this && nggramContent != null) {
      boolean shown = visibility == View.VISIBLE;
      if (shown != nggramShown) {
        nggramShown = shown; // not again when the chat comes back on screen with the bar already shown
        if (shown && isAttachedToWindow()) {
          nggramPlayEnter();
        } else {
          nggramSettle();
        }
      }
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    nggramSettle();
  }

  private void nggramPlayEnter () {
    if (nggramEnter == null) {
      nggramEnter = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, 1f, (s, value) -> nggramApplyEnter(value));
    }
    nggramEnter.setValue(0f);
    nggramApplyEnter(0f);
    nggramEnter.animateTo(1f);
  }

  private void nggramSettle () {
    if (nggramEnter != null) {
      nggramEnter.setValue(1f);
      nggramApplyEnter(1f);
    }
  }

  private void nggramApplyEnter (float value) {
    View[] content = nggramContent;
    if (content == null) {
      return;
    }
    float alpha = Math.max(0f, Math.min(1f, value));
    float dy = (1f - value) * Screen.dp(8f);
    for (View v : content) {
      v.setAlpha(alpha);
      v.setTranslationY(dy);
    }
  }
}
