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
 * File created on 10/08/2015 at 19:56
 */
package org.thunderdog.challegram.component.chat;

import android.content.Context;
import android.view.MotionEvent;

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.loader.AvatarReceiver;
import org.thunderdog.challegram.navigation.ComplexHeaderView;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.theme.ThemeDeprecated;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.StringUtils;
import tgx.td.ChatId;

public class ChatHeaderView extends ComplexHeaderView {
  public interface Callback {
    void onChatHeaderClick ();
  }

  private Callback callback;

  public ChatHeaderView (Context context, Tdlib tdlib, @Nullable ViewController<?> parent) {
    super(context, tdlib, parent);
    setPhotoOpenDisabled(true);
    setOnClickListener(v -> {
      if (callback != null) {
        callback.onChatHeaderClick();
      }
    });
    setUseDefaultClickListener(true);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive: an onSurface state layer on the surface app bar instead of the white header ripple,
      // its colour following theme switches
      setBackground(com.dpkydv.nggram.appearance.NggramAppMotion.ThemedRipple.ofRole(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE, null, new android.graphics.drawable.ColorDrawable(0xffffffff)));
    } else
    setBackgroundResource(ThemeDeprecated.headerSelector());
    setInnerMargins(Screen.dp(56f), Screen.dp(49f));
  }

  private CharSequence forcedSubtitle;

  public void setForcedSubtitle (CharSequence subtitle) {
    if (!StringUtils.equalsOrBothEmpty(forcedSubtitle, subtitle)) {
      this.forcedSubtitle = subtitle;
      setNoStatus(!StringUtils.isEmpty(subtitle));
      if (hasSubtitle()) {
        setSubtitle(subtitle);
      }
    }
  }

  public void setCallback (Callback callback) {
    this.callback = callback;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    setMeasuredDimension(widthMeasureSpec, HeaderView.getSize(scaleFactor != 0f, true));
  }

  @Override
  public void setScaleFactor (float scaleFactor, float fromFactor, float toScaleFactor, boolean byScroll) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: a chat's app bar stays the bar. Telegram X stretches it with the header between a chat and a profile,
      // its avatar growing into a full-width photo, but the Expressive profile keeps a round avatar (not centred here).
      scaleFactor = fromFactor = toScaleFactor = 0f;
    }
    if (this.scaleFactor != scaleFactor) {
      boolean layout = this.scaleFactor == 0f || scaleFactor == 0f;
      super.setScaleFactor(scaleFactor, fromFactor, toScaleFactor, byScroll);
      if (layout) {
        setEnabled(scaleFactor == 0f);
        requestLayout();
      }
    }
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    return callback != null && super.onTouchEvent(e);
  }

  public void setChat (Tdlib tdlib, TdApi.Chat chat, @Nullable ThreadInfo messageThread) {
    this.tdlib = tdlib;

    if (chat == null) {
      setText("Debug controller", "nobody should find this view");
      return;
    }

    getAvatarReceiver().requestChat(tdlib, chat.id, AvatarReceiver.Options.FULL_SIZE);
    setShowVerify(tdlib.chatVerified(chat));
    setShowScam(tdlib.chatScam(chat));
    setShowFake(tdlib.chatFake(chat));
    setShowMute(tdlib.chatNeedsMuteIcon(chat));
    setShowLock(ChatId.isSecret(chat.id));
    if (messageThread != null) {
      setEmojiStatus(null);
      setText(messageThread.chatHeaderTitle(), !StringUtils.isEmpty(forcedSubtitle) ? forcedSubtitle : messageThread.chatHeaderSubtitle());
      setExpandedSubtitle(null);
      setUseRedHighlight(false);
      attachChatStatus(messageThread.getChatId(), messageThread.getMessageTopicId());
    } else {
      setEmojiStatus(tdlib.isSelfChat(chat) ? null : tdlib.chatUser(chat));
      setText(tdlib.chatTitle(chat), !StringUtils.isEmpty(forcedSubtitle) ? forcedSubtitle : tdlib.status().chatStatus(chat));
      setExpandedSubtitle(tdlib.status().chatStatusExpanded(chat));
      setUseRedHighlight(tdlib.isRedTeam(chat.id));
      if (nggramNoChatActions) {
        removeChatStatus(); // NGgram: the topic list's header (each topic row shows its own "typing…")
      } else {
        attachChatStatus(chat.id, nggramStatusTopic); // NGgram: inside a forum topic, only that topic's "typing…"
      }
    }
  }

  // NGgram: forum topic whose chat actions the header shows (null: the whole chat).
  private @Nullable TdApi.MessageTopic nggramStatusTopic;
  private boolean nggramNoChatActions;

  /** NGgram: no "typing…" in this header at all. */
  public void nggramHideChatActions () {
    this.nggramNoChatActions = true;
    removeChatStatus();
  }

  public void nggramSetStatusTopic (long chatId, @Nullable TdApi.MessageTopic topicId) {
    this.nggramStatusTopic = topicId;
    attachChatStatus(chatId, topicId);
  }

  // NGgram M3E: while the app connects (or is offline, or stuck) the subtitle line shows it, with a loading indicator
  // or an icon, instead of the status bar. Frames run only while the spring moves or the indicator is on screen.

  private final boolean nggramM3 = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private final com.dpkydv.nggram.appearance.NggramConnection.Listener nggramConnListener = this::nggramSetConnection;
  private final org.thunderdog.challegram.util.text.TextColorSet nggramConnColors = () ->
    com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
  private @Nullable com.dpkydv.nggram.appearance.NggramMotion.Value nggramConnF;
  private int nggramConnState = com.dpkydv.nggram.appearance.NggramConnection.HIDDEN;
  private String nggramConnString = "";
  private @Nullable org.thunderdog.challegram.util.text.Text nggramConnText;
  private int nggramConnTextMaxWidth;
  private long nggramConnStart;
  private @Nullable android.graphics.drawable.Drawable nggramConnIcon;
  private int nggramConnIconState, nggramConnIconColor;

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    if (nggramM3) {
      com.dpkydv.nggram.appearance.NggramConnection conn = com.dpkydv.nggram.appearance.NggramConnection.instance();
      conn.addListener(nggramConnListener);
      nggramSetConnection(conn.getState(), conn.getText(), false);
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if (nggramM3) {
      com.dpkydv.nggram.appearance.NggramConnection.instance().removeListener(nggramConnListener);
    }
  }

  private void nggramSetConnection (int state, CharSequence text, boolean animated) {
    final boolean show = com.dpkydv.nggram.appearance.NggramConnection.isProblem(state);
    if (show) {
      if (state == com.dpkydv.nggram.appearance.NggramConnection.PROGRESS && nggramConnState != state) {
        nggramConnStart = android.os.SystemClock.uptimeMillis();
      }
      nggramConnState = state;
      String string = text != null ? text.toString() : "";
      if (!string.equals(nggramConnString)) {
        nggramConnString = string;
        nggramReleaseConnText();
      }
    }
    if (nggramConnF == null) {
      if (!show) {
        return;
      }
      nggramConnF = new com.dpkydv.nggram.appearance.NggramMotion.Value(com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_DEFAULT, 0f, (v, value, velocity) -> invalidate());
    }
    float target = show ? 1f : 0f;
    if (animated && isAttachedToWindow() && getMeasuredWidth() > 0) {
      nggramConnF.animateTo(target);
    } else {
      nggramConnF.setValue(target);
    }
    invalidate();
  }

  private void nggramReleaseConnText () {
    if (nggramConnText != null) {
      nggramConnText.performDestroy();
      nggramConnText = null;
    }
  }

  @Override
  protected float nggramConnectionFactor () {
    return nggramConnF != null ? Math.max(0f, Math.min(1f, nggramConnF.getValue())) : 0f;
  }

  @Override
  protected void nggramDrawConnection (@androidx.annotation.NonNull android.graphics.Canvas c, float left, float subtitleTop, float avatarExpandFactor, int maxWidth) {
    final float f = nggramConnectionFactor();
    if (f <= 0f || nggramConnString.isEmpty()) {
      return;
    }
    final int textMaxWidth = Math.max(Screen.dp(48f), maxWidth - Screen.dp(16f));
    if (nggramConnText == null || nggramConnTextMaxWidth != textMaxWidth) {
      nggramReleaseConnText();
      nggramConnText = new org.thunderdog.challegram.util.text.Text.Builder(nggramConnString, textMaxWidth,
        com.dpkydv.nggram.appearance.NggramM3Profile.flexTextProvider(com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_M, 12f), nggramConnColors)
        .singleLine()
        .build();
      nggramConnTextMaxWidth = textMaxWidth;
    }
    final float alpha = f * (1f - avatarExpandFactor);
    final float cy = subtitleTop + nggramConnText.getLineHeight() / 2f;
    final float leadCx = left + Screen.dp(6f);
    final float scale = com.dpkydv.nggram.appearance.NggramMotion.reduce() ? 1f : .92f + .08f * f;
    final int color = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
    final int restore = c.save();
    if (scale != 1f) {
      c.scale(scale, scale, left, cy);
    }
    if (nggramConnState == com.dpkydv.nggram.appearance.NggramConnection.PROGRESS) {
      com.dpkydv.nggram.appearance.NggramLoadingIndicator.draw(c, leadCx, cy, Screen.dp(12f) * com.dpkydv.nggram.appearance.NggramLoadingIndicator.ACTIVE_INDICATOR_SCALE,
        com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(color, alpha), android.os.SystemClock.uptimeMillis() - nggramConnStart);
    } else {
      android.graphics.drawable.Drawable icon = nggramConnIcon(color);
      if (icon != null) {
        int size = Screen.dp(14f), x = Math.round(leadCx) - size / 2, y = Math.round(cy) - size / 2;
        icon.setBounds(x, y, x + size, y + size);
        icon.setAlpha(Math.round(255 * alpha));
        icon.draw(c);
      }
    }
    nggramConnText.draw(c, (int) (left + Screen.dp(16f)), (int) subtitleTop, null, alpha);
    c.restoreToCount(restore);
    if (nggramConnState == com.dpkydv.nggram.appearance.NggramConnection.PROGRESS) {
      postInvalidateOnAnimation();
    }
  }

  @Nullable
  private android.graphics.drawable.Drawable nggramConnIcon (int color) {
    if (nggramConnIcon == null || nggramConnIconState != nggramConnState) {
      int res = nggramConnState == com.dpkydv.nggram.appearance.NggramConnection.OFFLINE ? org.thunderdog.challegram.R.drawable.nggram_cloud_off_24 : org.thunderdog.challegram.R.drawable.baseline_sync_problem_24;
      nggramConnIcon = org.thunderdog.challegram.tool.Drawables.get(getResources(), com.dpkydv.nggram.appearance.NggramIconPack.map(res));
      nggramConnIconState = nggramConnState;
      nggramConnIconColor = 0;
    }
    if (nggramConnIcon != null && nggramConnIconColor != color) {
      nggramConnIconColor = color;
      nggramConnIcon.setColorFilter(new android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN));
    }
    return nggramConnIcon;
  }

  // Updates (new)

  private Tdlib tdlib;

  public void updateUserStatus (TdApi.Chat chat) {
    if (StringUtils.isEmpty(forcedSubtitle)) {
      setSubtitle(tdlib.status().chatStatus(chat));
      setExpandedSubtitle(tdlib.status().chatStatusExpanded(chat));
    }
  }
}
