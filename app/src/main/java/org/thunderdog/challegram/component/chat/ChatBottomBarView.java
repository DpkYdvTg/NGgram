/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 21/12/2019
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.PorterDuffPaint;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.util.SimpleDrawable;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.widget.BaseView;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.MathUtils;

public class ChatBottomBarView extends BaseView {
  private Drawable drawable;

  // NGgram: Material 3 Expressive. The bar keeps the surface color and the action (Join, Mute, Unmute) is a full-width
  // filled tonal button: secondaryContainer, 40dp tall (the small button), 16dp side margins, labelLarge in
  // onSecondaryContainer, full corners that morph to 8dp (shape.corner.small, the small button's pressed shape) while
  // pressed, the onSecondaryContainer state layer at 10%. When the scroll button shows it collapses into one of the
  // chat's M3 FABs: CircleButton.NGGRAM_CHAT_FAB_DP (48dp, the bar's height), their corners (CircleButton
  // .nggramChatFabCornerDp: the 14dp rounded square or the avatars' shape, read while drawing, so the outline and the
  // ripple's mask follow a change), the same secondaryContainer, the icon in onSecondaryContainer, elevation level 3
  // (6dp) whose shadow only shows while it floats.
  private final boolean nggramM3 = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramPress;
  private boolean nggramPressed;
  private static Paint nggramIconPaint;

  /** The collapsed icon in onSecondaryContainer at {@code alpha}; one paint, rebuilt only when the color changes. */
  private static Paint nggramIconPaint (float alpha) {
    int color = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER);
    if (nggramIconPaint == null || (nggramIconPaint.getColor() | 0xff000000) != (color | 0xff000000)) {
      nggramIconPaint = Paints.createPorterDuffPaint(nggramIconPaint, color);
    }
    nggramIconPaint.setAlpha((int) (255f * MathUtils.clamp(alpha)));
    return nggramIconPaint;
  }

  private void nggramInit () {
    Drawable content = new SimpleDrawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        float barAlpha = 1f - collapseFactor;
        if (barAlpha > 0f) {
          // From the top padding: the room above the bar for the collapsed FAB (MessagesController.nggramBottomBarRoom)
          c.drawRect(0, getPaddingTop(), getMeasuredWidth(), getMeasuredHeight(), Paints.fillingPaint(ColorUtils.alphaColor(barAlpha, com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE))));
        }
        int color = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER);
        color = ColorUtils.alphaColor(1f - nggramHintFactor(), color); // NGgram: the button gives way to the pull hint
        RectF rectF = buildRectF();
        float radius = nggramRadius(rectF);
        c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(color));
      }
    };
    Drawable mask = new SimpleDrawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        RectF rectF = buildRectF();
        float radius = nggramRadius(rectF);
        c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(0xff000000));
      }
    };
    // The onSecondaryContainer state layer follows theme switches (a colour read once kept the old scheme's)
    ViewUtils.setBackground(this, this.drawable = com.dpkydv.nggram.appearance.NggramAppMotion.ThemedRipple.ofRole(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER, content, mask));
    nggramPress = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 0f, (s, value) -> update());
    setOutlineProvider(new android.view.ViewOutlineProvider() {
      @Override
      public void getOutline (View view, android.graphics.Outline outline) {
        RectF rectF = buildRectF();
        outline.setRoundRect((int) rectF.left, (int) rectF.top, (int) rectF.right, (int) rectF.bottom, nggramRadius(rectF));
        outline.setAlpha(collapseFactor);
      }
    });
    // Level 3 like the other chat FABs (no Telegram X press lift); the outline alpha keeps it flat while it is a bar
    setStateListAnimator(null);
    setElevation(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.ELEVATION_3));
  }

  private float nggramFabCornerDp = Float.NaN;

  private float nggramRadius (RectF rectF) {
    float full = Math.min(rectF.width(), rectF.height()) / 2f;
    // The button's full corners go to the chat FAB's as it collapses
    float fabSize = Screen.dp(org.thunderdog.challegram.widget.CircleButton.NGGRAM_CHAT_FAB_DP);
    float fabCorner = com.dpkydv.nggram.appearance.NggramExpressive.cornerPx(org.thunderdog.challegram.widget.CircleButton.nggramChatFabCornerDp(), fabSize, fabSize);
    float resting = full + (Math.min(full, fabCorner) - full) * collapseFactor;
    float pressed = Math.min(resting, Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_S));
    float press = nggramPress != null ? nggramPress.getValue() * (1f - collapseFactor) : 0f;
    return Math.max(0f, resting + (pressed - resting) * press);
  }

  @Override
  protected void drawableStateChanged () {
    super.drawableStateChanged();
    if (nggramM3 && nggramPress != null) {
      boolean pressed = isPressed() && isEnabled();
      if (nggramPressed != pressed) {
        nggramPressed = pressed;
        nggramPress.animateTo(pressed ? 1f : 0f);
      }
    }
  }

  public ChatBottomBarView (Context context, Tdlib tdlib) {
    super(context, tdlib);
    Views.setClickable(this);
    if (nggramM3) {
      nggramInit();
      return;
    }
    Drawable drawable = new SimpleDrawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        RectF rectF = buildRectF();
        int radius = calculateRadius();
        int color = ColorUtils.fromToArgb(Theme.fillingColor(), Theme.getColor(ColorId.circleButtonChat), collapseFactor);
        if (radius == 0) {
          c.drawRect(rectF.left, rectF.top, rectF.right, rectF.bottom, Paints.fillingPaint(color));
        } else {
          c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(color));
        }
      }
    };
    Drawable legacyPressedDrawable = new SimpleDrawable() {
      @Override
      public void draw (@NonNull Canvas c) {
        RectF rectF = buildRectF();
        int radius = calculateRadius();
        int color = Theme.getColor(ColorId.fillingPressed);
        if (radius == 0) {
          c.drawRect(rectF.left, rectF.top, rectF.right, rectF.bottom, Paints.fillingPaint(color));
        } else {
          c.drawRoundRect(rectF, radius, radius, Paints.fillingPaint(color));
        }
      }
    };
    ViewUtils.setBackground(this, this.drawable = Theme.customSelector(drawable, legacyPressedDrawable));
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      setOutlineProvider(new android.view.ViewOutlineProvider() {
        @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
        @Override
        public void getOutline (View view, android.graphics.Outline outline) {
          RectF rectF = buildRectF();
          int radius = calculateRadius();
          if (radius == 0) {
            outline.setRect((int) rectF.left, (int) rectF.top, (int) rectF.right, (int) rectF.bottom);
          } else {
            outline.setRoundRect((int) rectF.left, (int) rectF.top, (int) rectF.right, (int) rectF.bottom, radius);
          }
        }
      });
      Views.setSimpleStateListAnimator(this);
    }
  }

  private int calculateRadius () {
    return (int) (Screen.dp(48f) / 2f * collapseFactor);
  }

  private final RectF fromRect = new RectF(), toRect = new RectF();

  private RectF buildRectF () {
    int fromWidth = getMeasuredWidth();
    int fromHeight = getMeasuredHeight();
    int toSize = Screen.dp(nggramM3 ? org.thunderdog.challegram.widget.CircleButton.NGGRAM_CHAT_FAB_DP : 48f); // NGgram: the chat's M3 FAB

    RectF rectF = Paints.getRectF();

    float centerX = fromWidth / 2f;
    float centerY = getPaddingTop() + (getMeasuredHeight() - getPaddingTop() - getPaddingBottom()) / 2f;

    if (nggramM3) {
      float pillHalf = Screen.dp(40f) / 2f;
      fromRect.set(Screen.dp(16f), centerY - pillHalf, fromWidth - Screen.dp(16f), centerY + pillHalf);
    } else
    fromRect.set(0, 0, fromWidth, fromHeight);
    toRect.set(
      centerX - toSize / 2f,
      centerY - toSize / 2f,
      centerX + toSize / 2f,
      centerY + toSize / 2f
    );

    rectF.set(
      MathUtils.fromTo(fromRect.left, toRect.left, collapseFactor),
      MathUtils.fromTo(fromRect.top, toRect.top, collapseFactor),
      MathUtils.fromTo(fromRect.right, toRect.right, collapseFactor),
      MathUtils.fromTo(fromRect.bottom, toRect.bottom, collapseFactor)
    );
    return rectF;
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_DOWN) {
      RectF rectF = buildRectF();
      float x = e.getX();
      float y = e.getY();
      if (x < rectF.left || x > rectF.right || y < rectF.top || y > rectF.bottom) {
        // NGgram M3E: beside the button is the surface of the bar: a tap there went to the message hidden under it. Not
        // once it folds into the floating button, which has no bar.
        return nggramM3 && collapseFactor < .5f && y >= getPaddingTop();
      }
    }
    return super.onTouchEvent(e);
  }

  private static class State {
    private String text;
    private int iconRes;

    private float factor;
    private State prevState;

    private Drawable drawable;
    private Text drawingText;

    public State (String text, @DrawableRes int iconRes) {
      this.text = text;
      this.iconRes = iconRes;
      this.drawable = Drawables.get(iconRes);
    }

    private String nggramText; // NGgram: labelLarge in sentence case
    private float nggramTextWidth;

    public void layout (int width) {
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        int available = width - Screen.dp(16f) * 2 - Screen.dp(24f) * 2;
        android.text.TextPaint paint = com.dpkydv.nggram.appearance.NggramM3Chat.labelLargePaint(0xff000000);
        this.nggramText = available > 0 ? android.text.TextUtils.ellipsize(this.text, paint, available, android.text.TextUtils.TruncateAt.END).toString() : null;
        this.nggramTextWidth = nggramText != null ? paint.measureText(nggramText) : 0f;
        this.drawingText = null;
        return;
      }
      width -= Screen.dp(8f) * 2;
      this.drawingText = width > 0 ? new Text.Builder(Lang.uppercase(this.text), width - Screen.dp(8f), Paints.robotoStyleProvider(16), TextColorSets.Regular.NEUTRAL).allBold().singleLine().build() : null;
    }

    private static final float SCALE = .8f;

    public void draw (Canvas c, View view, float collapseFactor, float factor, float rectX, float rectY) {
      float fromCx = view.getPaddingLeft() + (view.getMeasuredWidth() - view.getPaddingRight() - view.getPaddingLeft()) / 2f;
      float fromCy = view.getPaddingTop() + (view.getMeasuredHeight() - view.getPaddingBottom() - view.getPaddingTop()) / 2f;

      float cx = fromCx + (rectX - fromCx) * collapseFactor;
      float cy = fromCy + (rectY - fromCy) * collapseFactor;

      if (prevState != null) {
        c.save();
        float displayFactor = 1f - this.factor;
        float scale = SCALE + (1f - SCALE) * displayFactor;
        c.scale(scale, scale, cx, cy);
        prevState.draw(c, view, collapseFactor, displayFactor * factor, cx, cy); // NGgram: * factor, the old label (Mute just toggled) also gives way to the pull hint
        c.restore();
      }
      factor *= this.factor;
      final int saveCount;
      final boolean needScale = factor != 1f;
      if (needScale) {
        saveCount = Views.save(c);
        float scale = SCALE + (1f - SCALE) * factor;
        c.scale(scale, scale, cx, cy);
      } else {
        saveCount = -1;
      }
      if (drawingText != null && collapseFactor < 1f) {
        drawingText.draw(c, (int) (cx - drawingText.getWidth() / 2f), (int) (cy - drawingText.getHeight() / 2f), null, factor * (1f - collapseFactor));
      }
      if (nggramText != null && collapseFactor < 1f) {
        int textColor = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER);
        android.text.TextPaint paint = com.dpkydv.nggram.appearance.NggramM3Chat.labelLargePaint(ColorUtils.alphaColor(factor * (1f - collapseFactor), textColor));
        c.drawText(nggramText, cx - nggramTextWidth / 2f, cy - (paint.ascent() + paint.descent()) / 2f, paint);
      }
      if (collapseFactor > 0f && drawable != null) {
        Paint paint = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? nggramIconPaint(factor * collapseFactor) : PorterDuffPaint.get(ColorId.circleButtonChatIcon, factor * collapseFactor);
        Drawables.drawCentered(c, drawable, cx, cy, paint);
      }
      if (needScale) {
        Views.restore(c, saveCount);
      }
    }
  }

  private State state;
  private final BoolAnimator replaceAnimator = new BoolAnimator(0, (id, factor, fraction, callee) -> {
    if (this.state != null) {
      this.state.factor = factor;
      if (factor == 1f) {
        this.state.prevState = null;
      }
      invalidate();
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

  public void setAction (int id, String text, @DrawableRes int iconRes, boolean animated) {
    if (this.state != null && this.state.text.equals(text) && this.state.iconRes == iconRes) {
      return;
    }
    setId(id);

    State newState = new State(text, iconRes);
    newState.layout(getMeasuredWidth());

    if (!animated || this.state == null) {
      replaceAnimator.setValue(false, false);
      this.state = newState;
      this.state.factor = 1f;
      invalidate();
      return;
    }

    State prevState = this.state;
    this.state = null;
    replaceAnimator.setValue(false, false);
    newState.prevState = prevState;
    this.state = newState;
    replaceAnimator.setValue(true, true);
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    if (state != null) {
      state.layout(getMeasuredWidth());
    }
    nggramLayoutHints(); // NGgram: the pull hint fits the new width
  }

  private float collapseFactor;

  public void setCollapseFactor (float collapseFactor) {
    if (this.collapseFactor != collapseFactor) {
      this.collapseFactor = collapseFactor;
      update();
    }
  }

  @Override
  public void setPadding (int left, int top, int right, int bottom) {
    boolean bottomUpdated = bottom != getPaddingBottom();
    super.setPadding(left, top, right, bottom);
    if (bottomUpdated) {
      update();
    }
  }

  public void update () {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      invalidateOutline();
    }
    drawable.invalidateSelf();
    invalidate();
  }

  @Override
  public void draw (@NonNull Canvas c) {
    if (nggramM3) {
      // NGgram: the chat FAB shape changed (Settings: the option, the avatar shape) since the last frame. The fill and
      // the mask read it while drawing; the outline (the FAB's shadow) and the ripple's cached mask are rebuilt here,
      // before the background draws. Nothing on the usual frame.
      final float corner = org.thunderdog.challegram.widget.CircleButton.nggramChatFabCornerDp();
      if (corner != nggramFabCornerDp) {
        final boolean changed = !Float.isNaN(nggramFabCornerDp);
        nggramFabCornerDp = corner;
        if (changed) {
          update();
        }
      }
    }
    super.draw(c);
  }

  @Override
  protected void onDraw (Canvas c) {
    final float nggramHintAmount = nggramHintFactor(); // NGgram: the pull hint takes the label's place
    if (state != null && nggramHintAmount < 1f) {
      RectF rectF = buildRectF();
      c.save();
      c.clipRect(rectF.left, rectF.top, rectF.right, rectF.bottom);
      state.draw(c, this, collapseFactor, 1f - nggramHintAmount, rectF.centerX(), rectF.centerY());
      c.restore();
    }
    if (nggramHintAmount > 0f) {
      nggramDrawHint(c, nggramHintAmount);
    }
  }

  // NGgram: pull to the next unread channel (com.dpkydv.nggram.chats.NggramPullToNext). While the messages are pulled
  // up the action's label (Mute, Unmute, Join) gives way to the hint, as in Telegram: "Swipe up to go to the next
  // unread channel" from the first pixel of the pull, "Release to go to the next unread channel" past the threshold.
  // The new line slides 8dp in from below as the old one leaves upwards (the other way when the pull goes back under the
  // threshold) on EFFECTS_FAST. With Expressive design the tonal button's container fades out with its label, so the
  // hint reads as supporting text on the bar's surface (bodyMedium, onSurfaceVariant); without it, Telegram X's grey
  // 15sp text on the flat bar. A hint wider than the bar shrinks to .85 of its size, then ellipsizes.

  @androidx.annotation.Nullable private String nggramHint, nggramHintPrev;
  @androidx.annotation.Nullable private String nggramHintText, nggramHintPrevText;
  private float nggramHintWidth, nggramHintPrevWidth, nggramHintSize, nggramHintPrevSize;
  private float nggramHintShown;
  private boolean nggramHintUp = true;
  @androidx.annotation.Nullable private com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramHintSwap;
  @androidx.annotation.Nullable private android.text.TextPaint nggramHintPaint;
  private float nggramFitWidth, nggramFitSize;

  /** 0..1: how much the pull hint replaces the label (none once the bar folds into its floating button). */
  private float nggramHintFactor () {
    return nggramHint != null ? nggramHintShown * (1f - MathUtils.clamp(collapseFactor)) : 0f;
  }

  /**
   * Shows {@code hint} in place of the label at {@code shown} (0..1); null or 0 clears it. {@code armed}: releasing
   * opens the next chat, the new line comes up from below (down from above when it turns false).
   */
  public void nggramSetPullHint (@androidx.annotation.Nullable String hint, float shown, boolean armed) {
    if (hint == null || shown <= 0f) {
      if (nggramHint != null || nggramHintShown != 0f) {
        nggramHint = nggramHintPrev = null;
        nggramHintText = nggramHintPrevText = null;
        nggramHintShown = 0f;
        if (nggramHintSwap != null) {
          nggramHintSwap.setValue(1f);
        }
        update();
      }
      return;
    }
    shown = MathUtils.clamp(shown);
    boolean changed = false;
    if (!hint.equals(nggramHint)) {
      if (nggramHint != null) {
        nggramHintPrev = nggramHint;
        nggramHintPrevText = nggramHintText;
        nggramHintPrevWidth = nggramHintWidth;
        nggramHintPrevSize = nggramHintSize;
        nggramHintUp = armed;
        if (nggramHintSwap == null) {
          nggramHintSwap = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_FAST, 1f, (s, value) -> invalidate());
        }
        nggramHintSwap.setValue(0f);
        nggramHintSwap.animateTo(1f);
      } else {
        nggramHintPrev = null;
        nggramHintPrevText = null;
        if (nggramHintSwap != null) {
          nggramHintSwap.setValue(1f);
        }
      }
      nggramHint = hint;
      nggramHintText = nggramFitHint(hint);
      nggramHintWidth = nggramFitWidth;
      nggramHintSize = nggramFitSize;
      changed = true;
    }
    if (nggramHintShown != shown) {
      nggramHintShown = shown;
      changed = true;
    }
    if (changed) {
      update(); // the Expressive container's alpha follows it
    }
  }

  private void nggramLayoutHints () {
    if (nggramHint != null) {
      nggramHintText = nggramFitHint(nggramHint);
      nggramHintWidth = nggramFitWidth;
      nggramHintSize = nggramFitSize;
    }
    if (nggramHintPrev != null) {
      nggramHintPrevText = nggramFitHint(nggramHintPrev);
      nggramHintPrevWidth = nggramFitWidth;
      nggramHintPrevSize = nggramFitSize;
    }
  }

  private android.text.TextPaint nggramHintPaint (float size) {
    if (nggramHintPaint == null) {
      nggramHintPaint = new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
      nggramHintPaint.setTypeface(nggramM3 ? com.dpkydv.nggram.appearance.NggramExpressive.typeface(com.dpkydv.nggram.appearance.NggramExpressive.TS_BODY_M, false) : org.thunderdog.challegram.tool.Fonts.getRobotoRegular());
    }
    nggramHintPaint.setTextSize(size);
    return nggramHintPaint;
  }

  /** Measures {@code hint} for this width; leaves its size and width in nggramFitSize and nggramFitWidth. */
  private String nggramFitHint (String hint) {
    final float max = Math.max(0, getMeasuredWidth() - Screen.dp(nggramM3 ? 64f : 32f));
    float size = nggramM3 ? Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_BODY_M)) : Screen.dp(15f);
    android.text.TextPaint paint = nggramHintPaint(size);
    final float width = paint.measureText(hint);
    if (max > 0f && width > max) {
      size *= Math.max(.85f, max / width);
      paint.setTextSize(size);
    }
    final String text = max > 0f ? android.text.TextUtils.ellipsize(hint, paint, max, android.text.TextUtils.TruncateAt.END).toString() : hint;
    nggramFitSize = size;
    nggramFitWidth = paint.measureText(text);
    return text;
  }

  private void nggramDrawHint (Canvas c, float factor) {
    final float cx = getMeasuredWidth() / 2f;
    final float cy = getPaddingTop() + (getMeasuredHeight() - getPaddingTop() - getPaddingBottom()) / 2f;
    final int color = nggramM3 ? com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT) : Theme.textDecentColor();
    final float swap = nggramHintSwap != null ? MathUtils.clamp(nggramHintSwap.getValue()) : 1f;
    final float slide = Screen.dp(8f) * (nggramHintUp ? 1f : -1f);
    if (nggramHintPrevText != null && swap < 1f) {
      nggramDrawHintLine(c, nggramHintPrevText, nggramHintPrevSize, nggramHintPrevWidth, cx, cy - slide * swap, ColorUtils.alphaColor(factor * (1f - swap), color));
    }
    if (nggramHintText != null) {
      nggramDrawHintLine(c, nggramHintText, nggramHintSize, nggramHintWidth, cx, cy + slide * (1f - swap), ColorUtils.alphaColor(factor * swap, color));
    }
  }

  private void nggramDrawHintLine (Canvas c, String text, float size, float width, float cx, float cy, int color) {
    if (android.graphics.Color.alpha(color) == 0) {
      return;
    }
    android.text.TextPaint paint = nggramHintPaint(size);
    paint.setColor(color);
    c.drawText(text, cx - width / 2f, cy - (paint.ascent() + paint.descent()) / 2f, paint);
  }
}
