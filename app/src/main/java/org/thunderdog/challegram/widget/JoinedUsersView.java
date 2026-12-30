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
 * File created on 14/12/2017
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.AvatarInfo;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.ui.MainController;

import java.util.Arrays;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.ViewUtils;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.core.ColorUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.lambda.Destroyable;

public class JoinedUsersView extends View implements Destroyable, FactorAnimator.Target, ClickHelper.Delegate {
  private final Tdlib tdlib;

  private static final int ANIMATOR_BASE = 0;

  private final FactorAnimator animator;
  private final ImageReceiver[] receivers;

  private Drawable icon;

  private float factor;

  private CharSequence inviteText;
  private CharSequence joinedText;

  private StaticLayout inviteLayout, joinedLayout;

  private int lastAvailWidth;

  private final ClickHelper helper;

  public JoinedUsersView (Context context, Tdlib tdlib) {
    super(context);
    this.tdlib = tdlib;
    this.helper = new ClickHelper(this);
    this.helper.setNoSound(true);
    this.animator = new FactorAnimator(0, this, AnimatorUtils.DECELERATE_INTERPOLATOR, ICON_DURATION);
    this.icon = Drawables.get(getResources(), R.drawable.baseline_forum_96);
    this.receivers = new ImageReceiver[5];

    long[] userIds = tdlib.contacts().getRegisteredUserIds();
    int count = tdlib.contacts().getAvailableRegisteredCount();

    if (userIds != null) {
      setUserIdsImpl(userIds, count, false);
    }

    this.inviteText = Strings.replaceBoldTokens(Lang.getString(R.string.NoChatsText), ColorId.NONE);

    tdlib.contacts().addAvatarExpector(this);
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    int width = MeasureSpec.getSize(widthMeasureSpec);
    int availWidth = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ?
      Math.max(0, Math.min(width - Screen.dp(16f) * 2, Screen.dp(320f))) : // NGgram M3E: at most 320dp, 16dp gutters
      Math.max(0, width - Screen.dp(12f) * 2);
    if (this.lastAvailWidth != availWidth) {
      this.lastAvailWidth = availWidth;
      layoutTexts(availWidth);
    }
    int height = calculateHeight();
    super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
  }

  private int calculateHeight () {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: the burst (or the avatars) band, then the texts
      int texts = Math.max(nggramInviteHeight(), nggramJoinedLayout != null ? nggramJoinedLayout.getHeight() : 0);
      return Screen.dp(NGGRAM_BAND) + Screen.dp(16f) + texts + Screen.dp(8f);
    }
    return Screen.dp(92f) +Math.max(Screen.dp(84f), Math.max(inviteLayout != null ? inviteLayout.getHeight() + Screen.dp(26f) : 0, joinedLayout != null ? joinedLayout.getHeight() + Screen.dp(36f) : 0));
  }

  public void setJoinedText (CharSequence text) {
    if ((this.joinedText == null && text != null) || !(this.joinedText != null && !this.joinedText.equals(text))) {
      this.joinedText = text;
      if (lastAvailWidth > 0) {
        setJoinedTextImpl(lastAvailWidth);
        if (getMeasuredHeight() != calculateHeight()) {
          requestLayout();
        }
        invalidate();
      }
    }
  }

  private void setJoinedTextImpl (int availWidth) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramCheckPaints();
      this.nggramJoinedLayout = joinedText != null && availWidth > 0 ? new StaticLayout(joinedText, nggramBodyPaint, availWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, Screen.dp(4f), false) : null;
    }
    this.joinedLayout =joinedText != null ? (new StaticLayout(joinedText, Paints.getTextPaint15(), availWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, Screen.dp(2f), false)) : null;
  }

  private void layoutTexts (int availWidth) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramLayoutInvite(availWidth);
    }
    if (availWidth > 0) {
      this.inviteLayout = inviteText != null ? (new StaticLayout(inviteText, Paints.getTextPaint15(), availWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, Screen.dp(2f), false)) : null;
      setJoinedTextImpl(availWidth);
    } else {
      this.inviteLayout = this.joinedLayout = null;
    }
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_BASE: {
        this.factor = factor;
        invalidate();
        break;
      }
    }
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_BASE: {
        if (finalFactor == 0f) {
          for (ImageReceiver receiver : receivers) {
            if (receiver != null) {
              receiver.requestFile(null);
            }
          }
          userIds = null;
        }
        break;
      }
    }
  }

  private long[] userIds;
  private AvatarInfo[] avatarInfos;
  private String moreCounter;

  private static final float AVATAR_RADIUS = 18f;
  private static final float AVATAR_SPACING = 6f;

  private boolean isAttached = true;

  public void attach () {
    isAttached = true;
    for (ImageReceiver receiver : receivers) {
      if (receiver == null) {
        break;
      }
      receiver.attach();
    }
  }

  public void detach () {
    isAttached = false;
    for (ImageReceiver receiver : receivers) {
      if (receiver == null) {
        break;
      }
      receiver.detach();
    }
  }

  private ImageReceiver newReceiver () {
    ImageReceiver receiver = new ImageReceiver(this, Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? NGGRAM_AVATAR_RADIUS : AVATAR_RADIUS));
    if (!isAttached) {
      receiver.detach();
    }
    return receiver;
  }

  private void invalidateAvatars () {
    if (userIds == null) {
      return;
    }
    int maxIndex = userIds.length - (moreCounter != null ? 1 : 0);
    for (int i = 0; i < maxIndex; i++) {
      AvatarInfo info = avatarInfos[i];
      ImageReceiver receiver = receivers[i];
      if (info != null && info.imageFile != null) {
        if (receiver == null) {
          receiver = receivers[i] = newReceiver();
        }
        receiver.requestFile(info.imageFile);
      } else if (receiver != null) {
        receiver.requestFile(null);
      }
    }
  }

  private static final float COUNTER_MEDIUM_DP = 17f;

  private float counterWidth;

  private void setCounter (String counter) {
    this.moreCounter = counter;
    this.nggramCounterWidth = -1f;
    this.counterWidth = U.measureText(counter, Paints.whiteMediumPaint(COUNTER_MEDIUM_DP, false, true));
  }

  private boolean isVisible;

  public void setUserIds (long[] userIds, int totalCount, boolean animated) {
    setUserIdsImpl(userIds, totalCount, animated && getMeasuredWidth() > 0 && getMeasuredHeight() > 0 && parent != null && parent.isFocused());
  }

  private void setUserIdsImpl (long[] userIds, int totalCount, boolean animated) {
    String counter;
    if (totalCount > 5) {
      counter = "+" + (totalCount - userIds.length + 1);
    } else {
      counter = null;
    }
    if (userIds != null && userIds.length == 0) {
      userIds = null;
    }
    boolean isVisible = userIds != null;
    if (this.isVisible != isVisible || !Arrays.equals(this.userIds, userIds)) {
      if (userIds == null) {
        this.isVisible = false;
        animator.setDuration(calculateDuration(this.userIds, true));
        if (animated) {
          animator.animateTo(0f);
        } else {
          animator.forceFactor(0f);
          this.factor = 0f;
          invalidate();
        }
        return;
      }
      long duration = calculateDuration(userIds, true);
      this.userIds = userIds;
      if (this.avatarInfos == null || this.avatarInfos.length != userIds.length) {
        this.avatarInfos = new AvatarInfo[userIds.length];
      }
      int i = 0;
      for (long userId : userIds) {
        avatarInfos[i] = new AvatarInfo(tdlib, userId);
        i++;
      }
      setCounter(counter);
      invalidateAvatars();
      this.isVisible = true;
      animator.setDuration(duration);
      if (animated) {
        if (factor != 0f) {
          final float startFactor = (float) ((double) ICON_DURATION / (double) duration);
          animator.forceFactor(startFactor);
          this.factor = startFactor;
          invalidate();
        }
        animator.animateTo(1f);
      } else {
        animator.forceFactor(1f);
        this.factor = 1f;
        invalidate();
      }
    } else if (!StringUtils.equalsOrBothEmpty(this.moreCounter, counter)) {
      setCounter(counter);
      invalidate();
    }
  }

  private static long ICON_DURATION = 120l;
  private static long START_DELAY = 28l;
  private static long AVATAR_DURATION = 120l;

  private static long calculateDuration (long[] userIds, boolean includeIcon) {
    return (includeIcon ? ICON_DURATION : 0) + ((userIds.length - 1) * START_DELAY + AVATAR_DURATION);
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    /*if (e.getAction() == MotionEvent.ACTION_DOWN) {
      if (factor == 0f) {
        ContactManager.instance().startSyncIfNeeded(UI.getContext(getContext()), true, null);
        // animator.animateTo(1f);
      } else {
        ContactManager.instance().reset(true, null);
        // animator.animateTo(0f);
      }
    }*/
    return factor > 0f && helper.onTouchEvent(this, e);
  }

  @Override
  public boolean needClickAt (View view, float x, float y) {
    return avatarInfos != null && factor > 0f;
  }

  @Override
  public void onClickAt (View view, float x, float y) {
    int size = Screen.dp(AVATAR_RADIUS) * 2;
    if (avatarInfos == null || factor == 0f) {
      return;
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: the overlapping 40dp avatars (a later avatar is on top of the one before it)
      final int radius = Screen.dp(NGGRAM_AVATAR_RADIUS);
      final int count = avatarInfos.length;
      final int maxCount = count - (moreCounter != null ? 1 : 0);
      final int cy = Screen.dp(NGGRAM_BAND) / 2;
      for (int i = maxCount - 1; i >= 0; i--) {
        if (avatarInfos[i] == null) {
          continue;
        }
        final int cx = nggramAvatarCenterX(i, count);
        if (x >= cx - radius && x <= cx + radius && y >= cy - radius && y <= cy + radius) {
          tdlib.ui().openPrivateChat(ViewController.findRoot(this), avatarInfos[i].userId, null);
          ViewUtils.onClick(this);
          break;
        }
      }
      return;
    }

    int avatarRadius = Screen.dp(AVATAR_RADIUS);
    int avatarSpacing = Screen.dp(AVATAR_SPACING);
    int avatarCount = avatarInfos.length;
    int totalWidth = (avatarRadius * 2 * avatarCount) + (avatarSpacing * (avatarCount - 1));
    final int centerX = getMeasuredWidth() / 2;
    final int centerY = Screen.dp(92f) / 2 + Screen.dp(16f);
    int cx = centerX - totalWidth / 2 + avatarRadius;
    int maxAvatarCount = avatarCount - (moreCounter != null ? 1 : 0);

    for (int i = 0; i < maxAvatarCount; i++) {
      if (avatarInfos[i] == null) {
        continue;
      }
      long userId = avatarInfos[i].userId;
      if (x >= cx - avatarRadius && x <= cx + avatarRadius && y >= centerY - avatarRadius && y <= centerY + avatarRadius) {
        tdlib.ui().openPrivateChat(ViewController.findRoot(this), userId, null);
        ViewUtils.onClick(this);
        break;
      }
      cx += avatarRadius * 2 + avatarSpacing;
    }
  }

  // Drawing

  private void drawPlaceholder (Canvas c, AvatarInfo info, int cx, int cy, float factor) {
    c.drawCircle(cx, cy, Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? NGGRAM_AVATAR_RADIUS : AVATAR_RADIUS), Paints.fillingPaint(ColorUtils.alphaColor(factor, info.accentColor.getPrimaryColor())));
    Paint paint = Paints.whiteMediumPaint(15f, info.letters.needFakeBold, false);
    paint.setAlpha((int) (255f * factor));
    c.drawText(info.letters.text, cx - info.lettersWidth15dp / 2, cy + Screen.dp(5.5f), paint);
    paint.setAlpha(255);
  }

  @Override
  protected void onDraw (Canvas c) {
    if (icon == null) {
      return;
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramDraw(c);
      return;
    }

    final int viewWidth = getMeasuredWidth();
    final int viewHeight = Screen.dp(92f);

    final int centerX = viewWidth / 2;
    int centerY = viewHeight / 2;
    int offsetY = Screen.dp(16f);

    if (factor < .5f) {
      if (inviteLayout != null) {
        c.save();
        c.translate(Screen.dp(12f), viewHeight + Screen.dp(14f));
        Paints.getTextPaint15(ColorUtils.alphaColor(1f - factor / .5f, Theme.textDecent2Color()));
        inviteLayout.draw(c);
        c.restore();
      }
    } else {
      if (joinedLayout != null) {
        c.save();
        c.translate(Screen.dp(12f), viewHeight + Screen.dp(20f));
        Paints.getTextPaint15(ColorUtils.alphaColor((factor - .5f) / .5f, Theme.textDecent2Color()));
        joinedLayout.draw(c);
        c.restore();
      }
    }

    if (factor == 0f) {
      Drawables.draw(c, icon, centerX - icon.getMinimumWidth() / 2, centerY - icon.getMinimumHeight() / 2, Paints.getBackgroundIconPorterDuffPaint());
      return;
    }

    final long totalDuration = animator.getDuration();
    final long time = (long) (factor * (float) totalDuration);

    if (time < ICON_DURATION) {
      float factor = 1f - ((float) time / (float) ICON_DURATION);
      Paint paint = Paints.getBackgroundIconPorterDuffPaint();
      final boolean saved = factor != 1f;
      if (saved) {
        paint.setAlpha((int) (255f * factor));
        c.save();
        float scale = .6f + .4f * factor;
        c.scale(scale, scale, centerX, centerY + offsetY);
      }
      Drawables.draw(c, icon, centerX - icon.getMinimumWidth() / 2, centerY - icon.getMinimumHeight() / 2, paint);
      if (saved) {
        c.restore();
        paint.setAlpha(255);
      }
      return;
    }

    if (avatarInfos == null) {
      return;
    }

    centerY += offsetY;

    int avatarRadius = Screen.dp(AVATAR_RADIUS);
    int avatarSpacing = Screen.dp(AVATAR_SPACING);
    int avatarCount = avatarInfos.length;
    int totalWidth = (avatarRadius * 2 * avatarCount) + (avatarSpacing * (avatarCount - 1));
    int cx = centerX - totalWidth / 2 + avatarRadius;

    int i = 0;
    for (AvatarInfo info : avatarInfos) {
      long startTime = ICON_DURATION + (START_DELAY * i);
      if (time < startTime) {
        break;
      }
      float factor = time < (startTime + AVATAR_DURATION) ? (float) (time - startTime) / (float) AVATAR_DURATION : 1f;
      float scale = .6f + .4f * factor;
      if (factor < 1f) {
        c.save();
        c.scale(scale, scale, cx, centerY);
      }
      if (i == 4 && moreCounter != null) {
        c.drawCircle(cx, centerY, avatarRadius, Paints.fillingPaint(ColorUtils.alphaColor(factor, Theme.getColor(ColorId.avatarSavedMessages))));
        Paint paint = Paints.whiteMediumPaint(COUNTER_MEDIUM_DP, false, false);
        paint.setAlpha((int) (255f * factor));
        int padding = Screen.dp(3f);
        float textScale = counterWidth > avatarRadius * 2 - padding ? (float) (avatarRadius * 2 - padding) / counterWidth : 1f;
        if (textScale != 1f) {
          c.save();
          c.scale(textScale, textScale, cx, centerY);
        }
        c.drawText(moreCounter, cx - counterWidth / 2, centerY + Screen.dp(7f), paint);
        if (textScale != 1f) {
          c.restore();
        }
        paint.setAlpha(255);
      } else if (info.imageFile == null) {
        drawPlaceholder(c, info, cx, centerY, factor);
      } else {
        ImageReceiver receiver = receivers[i];
        receiver.setBounds(cx - avatarRadius, centerY - avatarRadius, cx + avatarRadius, centerY + avatarRadius);
        if (receiver.needPlaceholder()) {
          if (info.letters != null && !TD.isFileLoaded(info.imageFile.getFile())) {
            drawPlaceholder(c, info, cx, centerY, factor);
          } else {
            Paint paint = Paints.getPlaceholderPaint();
            int alpha = paint.getAlpha();
            if (factor < 1f) {
              paint.setAlpha((int) ((float) alpha * factor));
            }
            c.drawCircle(cx, centerY, avatarRadius, paint);
            if (factor < 1f) {
              paint.setAlpha(alpha);
            }
          }
        }

        if (factor < 1f) {
          receiver.setPaintAlpha(factor);
        }
        receiver.draw(c);
        if (factor < 1f) {
          receiver.restorePaintAlpha();
        }
      }
      if (factor < 1f) {
        c.restore();
      }
      cx += avatarRadius * 2 + avatarSpacing;
      i++;
    }

  }


  // NGgram M3E: the chat list's empty state. The forum icon (48dp, onPrimaryContainer) on a soft burst in
  // primaryContainer, "No chats to show" in titleLarge and the invite line in bodyMedium onSurfaceVariant; once contacts
  // are known, the burst gives way to overlapping 40dp avatars with a 2dp surface ring and a "+N" secondaryContainer
  // badge, and the line to who is using Telegram. Colors are roles read here, so the theme applies to the view as built.

  private static final float NGGRAM_BAND = 128f, NGGRAM_BURST = 112f, NGGRAM_AVATAR_RADIUS = 20f, NGGRAM_AVATAR_OVERLAP = 8f, NGGRAM_RING = 2f;

  private @Nullable StaticLayout nggramTitleLayout, nggramBodyLayout, nggramJoinedLayout;
  private @Nullable TextPaint nggramTitlePaint, nggramBodyPaint, nggramCounterPaint;
  private final Paint.FontMetrics nggramCounterMetrics = new Paint.FontMetrics(); // reused: no allocation per frame
  private final Paint nggramPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint nggramIconPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private final Path nggramShape = new Path();
  private final Matrix nggramMatrix = new Matrix();
  private boolean nggramShapeReady;
  private float nggramCounterWidth = -1f;

  private void nggramCheckPaints () {
    if (nggramTitlePaint == null) {
      nggramTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
      nggramTitlePaint.setTypeface(com.dpkydv.nggram.appearance.NggramExpressive.typeface(com.dpkydv.nggram.appearance.NggramExpressive.TS_TITLE_L, false));
      nggramTitlePaint.setTextSize(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_TITLE_L)));
      nggramBodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
      nggramBodyPaint.setTypeface(com.dpkydv.nggram.appearance.NggramExpressive.typeface(com.dpkydv.nggram.appearance.NggramExpressive.TS_BODY_M, false));
      nggramBodyPaint.setTextSize(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_BODY_M)));
      nggramCounterPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
      nggramCounterPaint.setTypeface(com.dpkydv.nggram.appearance.NggramExpressive.typeface(com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L, false));
      nggramCounterPaint.setTextSize(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.textSizeSp(com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L)));
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
        nggramCounterPaint.setFontFeatureSettings("tnum");
      }
    }
  }

  /** "No chats to show" and the invite line: Telegram X's text is "**Title**\n\nText". */
  private void nggramLayoutInvite (int availWidth) {
    nggramCheckPaints();
    nggramTitleLayout = nggramBodyLayout = null;
    if (availWidth <= 0) {
      nggramJoinedLayout = null;
      return;
    }
    if (inviteText == null) {
      return;
    }
    final String str = inviteText.toString();
    final int split = str.indexOf("\n\n");
    CharSequence title = split > 0 ? str.substring(0, split).trim() : null;
    CharSequence body = split > 0 ? inviteText.subSequence(split + 2, inviteText.length()) : inviteText;
    if (title != null) {
      nggramTitleLayout = new StaticLayout(title, nggramTitlePaint, availWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, Screen.dp(4f), false);
    }
    if (body.length() > 0) {
      nggramBodyLayout = new StaticLayout(body, nggramBodyPaint, availWidth, Layout.Alignment.ALIGN_CENTER, 1.0f, Screen.dp(4f), false);
    }
  }

  private int nggramInviteHeight () {
    int height = nggramTitleLayout != null ? nggramTitleLayout.getHeight() : 0;
    if (nggramBodyLayout != null) {
      height += (height > 0 ? Screen.dp(8f) : 0) + nggramBodyLayout.getHeight();
    }
    return height;
  }

  /** Centre x of avatar {@code i} of {@code count}, the row centred and mirrored for RTL (the first avatar at the start). */
  private int nggramAvatarCenterX (int i, int count) {
    final int radius = Screen.dp(NGGRAM_AVATAR_RADIUS);
    final int step = radius * 2 - Screen.dp(NGGRAM_AVATAR_OVERLAP);
    final int totalWidth = radius * 2 + step * Math.max(0, count - 1);
    final int start = getMeasuredWidth() / 2 - totalWidth / 2 + radius;
    final int cx = start + step * i;
    return Lang.rtl() ? getMeasuredWidth() - cx : cx;
  }

  private void nggramDrawBurst (Canvas c, float cx, float cy, float scale, float alpha) {
    if (!nggramShapeReady) {
      com.dpkydv.nggram.appearance.NggramShapes.toPath(com.dpkydv.nggram.appearance.NggramShapes.SOFT_BURST, nggramShape);
      com.dpkydv.nggram.appearance.NggramShapes.fit(nggramShape, 0f, 0f, Screen.dp(NGGRAM_BURST), 0f, nggramMatrix);
      nggramShapeReady = true;
    }
    c.save();
    c.translate(cx, cy);
    if (scale != 1f) {
      c.scale(scale, scale);
    }
    nggramPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY_CONTAINER), alpha));
    c.drawPath(nggramShape, nggramPaint);
    if (icon != null && icon.getMinimumWidth() > 0) {
      final float iconScale = Screen.dp(48f) / (float) icon.getMinimumWidth();
      c.scale(iconScale, iconScale);
      final android.graphics.ColorFilter filter = Paints.getColorFilter(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY_CONTAINER));
      if (nggramIconPaint.getColorFilter() != filter) {
        nggramIconPaint.setColorFilter(filter);
      }
      nggramIconPaint.setAlpha((int) (255f * Math.max(0f, Math.min(1f, alpha))));
      Drawables.draw(c, icon, -icon.getMinimumWidth() / 2f, -icon.getMinimumHeight() / 2f, nggramIconPaint);
    }
    c.restore();
  }

  private void nggramDraw (Canvas c) {
    final int viewWidth = getMeasuredWidth();
    final int bandHeight = Screen.dp(NGGRAM_BAND);
    final float centerX = viewWidth / 2f;
    final float centerY = bandHeight / 2f;
    final int textTop = bandHeight + Screen.dp(16f);
    final int onSurfaceVariant = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);

    // Texts: the invite fades out over the first half, who is using Telegram fades in over the second
    if (factor < .5f) {
      final float alpha = 1f - factor / .5f;
      float y = textTop;
      if (nggramTitleLayout != null && nggramTitlePaint != null) {
        c.save();
        c.translate((viewWidth - nggramTitleLayout.getWidth()) / 2f, y);
        nggramTitlePaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE), alpha));
        nggramTitleLayout.draw(c);
        c.restore();
        y += nggramTitleLayout.getHeight() + Screen.dp(8f);
      }
      if (nggramBodyLayout != null && nggramBodyPaint != null) {
        c.save();
        c.translate((viewWidth - nggramBodyLayout.getWidth()) / 2f, y);
        nggramBodyPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(onSurfaceVariant, alpha));
        nggramBodyLayout.draw(c);
        c.restore();
      }
    } else if (nggramJoinedLayout != null && nggramBodyPaint != null) {
      c.save();
      c.translate((viewWidth - nggramJoinedLayout.getWidth()) / 2f, textTop);
      nggramBodyPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(onSurfaceVariant, (factor - .5f) / .5f));
      nggramJoinedLayout.draw(c);
      c.restore();
    }

    if (factor == 0f) {
      nggramDrawBurst(c, centerX, centerY, 1f, 1f);
      return;
    }

    final long totalDuration = animator.getDuration();
    final long time = (long) (factor * (float) totalDuration);

    if (time < ICON_DURATION) {
      final float iconFactor = 1f - ((float) time / (float) ICON_DURATION);
      nggramDrawBurst(c, centerX, centerY, com.dpkydv.nggram.appearance.NggramMotion.reduce() ? 1f : .6f + .4f * iconFactor, iconFactor);
      return;
    }

    if (avatarInfos == null) {
      return;
    }

    final int avatarRadius = Screen.dp(NGGRAM_AVATAR_RADIUS);
    final int ring = Screen.dp(NGGRAM_RING);
    final int surface = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE);
    final int avatarCount = avatarInfos.length;
    final int cy = (int) centerY;

    int i = 0;
    for (AvatarInfo info : avatarInfos) {
      long startTime = ICON_DURATION + (START_DELAY * i);
      if (time < startTime) {
        break;
      }
      final float avatarFactor = time < (startTime + AVATAR_DURATION) ? (float) (time - startTime) / (float) AVATAR_DURATION : 1f;
      final float scale = com.dpkydv.nggram.appearance.NggramMotion.reduce() ? 1f : .6f + .4f * avatarFactor;
      final int cx = nggramAvatarCenterX(i, avatarCount);
      if (scale != 1f) {
        c.save();
        c.scale(scale, scale, cx, cy);
      }
      // the ring in the page color keeps each avatar apart from the one it overlaps
      c.drawCircle(cx, cy, avatarRadius + ring, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(surface, avatarFactor)));
      if (i == 4 && moreCounter != null) {
        c.drawCircle(cx, cy, avatarRadius, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER), avatarFactor)));
        if (nggramCounterPaint != null) {
          if (nggramCounterWidth < 0f) {
            nggramCounterWidth = nggramCounterPaint.measureText(moreCounter);
          }
          nggramCounterPaint.setColor(com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SECONDARY_CONTAINER), avatarFactor));
          final int padding = Screen.dp(4f);
          final float textScale = nggramCounterWidth > avatarRadius * 2 - padding ? (float) (avatarRadius * 2 - padding) / nggramCounterWidth : 1f;
          if (textScale != 1f) {
            c.save();
            c.scale(textScale, textScale, cx, cy);
          }
          nggramCounterPaint.getFontMetrics(nggramCounterMetrics);
          c.drawText(moreCounter, cx - nggramCounterWidth / 2f, cy - (nggramCounterMetrics.ascent + nggramCounterMetrics.descent) / 2f, nggramCounterPaint);
          if (textScale != 1f) {
            c.restore();
          }
        }
      } else if (info.imageFile == null) {
        drawPlaceholder(c, info, cx, cy, avatarFactor);
      } else {
        ImageReceiver receiver = receivers[i];
        receiver.setBounds(cx - avatarRadius, cy - avatarRadius, cx + avatarRadius, cy + avatarRadius);
        if (receiver.needPlaceholder()) {
          if (info.letters != null && !TD.isFileLoaded(info.imageFile.getFile())) {
            drawPlaceholder(c, info, cx, cy, avatarFactor);
          } else {
            Paint paint = Paints.getPlaceholderPaint();
            int alpha = paint.getAlpha();
            if (avatarFactor < 1f) {
              paint.setAlpha((int) ((float) alpha * avatarFactor));
            }
            c.drawCircle(cx, cy, avatarRadius, paint);
            if (avatarFactor < 1f) {
              paint.setAlpha(alpha);
            }
          }
        }
        if (avatarFactor < 1f) {
          receiver.setPaintAlpha(receiver.getAlpha() * avatarFactor);
        }
        receiver.draw(c);
        if (avatarFactor < 1f) {
          receiver.restorePaintAlpha();
        }
      }
      if (scale != 1f) {
        c.restore();
      }
      i++;
    }
  }

  // MainController access

  private MainController parent;

  public void setParent (MainController c) {
    this.parent = c;
  }

  // Destructor

  @Override
  public void performDestroy () {
    if (icon != null) {
      icon = null;
    }
    if (receivers != null) {
      int i = 0;
      for (ImageReceiver receiver : receivers) {
        if (receiver == null) {
          break;
        }
        receivers[i].destroy();
        i++;
      }
    }
    tdlib.contacts().removeAvatarExpector(this);
  }
}
