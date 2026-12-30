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
 * File created on 30/05/2017
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.dialogs.ChatView;
import org.thunderdog.challegram.data.AvatarPlaceholder;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;

import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.lambda.Destroyable;

public class AvatarView extends View implements Destroyable, TdlibCache.UserDataChangeListener, ChatListener, AttachDelegate {
  private static final int FLAG_NO_PLACEHOLDERS = 0x01;
  private static final int FLAG_NEED_FULL = 0x02;
  private static final int FLAG_NO_ROUND = 0x04;
  private static final int FLAG_NEED_OVERLAY = 0x08;
  private static final int FLAG_CUSTOM_WINDOW_MANAGEMENT = 0x10;

  private int flags;

  private final ImageReceiver receiver;
  private ImageReceiver preview;
  private Drawable overlayIcon;

  public AvatarView (Context context) {
    super(context);
    this.receiver = new ImageReceiver(this, 1);
    this.receiver.setRadius(0);
  }

  public void setNeedOverlay () {
    flags |= FLAG_NEED_OVERLAY;
    if (overlayIcon == null) {
      overlayIcon = Drawables.get(getResources(), R.drawable.baseline_camera_alt_24);
    }
  }

  public void setUseCustomWindowManagement () {
    flags |= FLAG_CUSTOM_WINDOW_MANAGEMENT;
  }

  @Override
  public boolean onTouchEvent (MotionEvent e) {
    return !(e.getAction() == MotionEvent.ACTION_DOWN && getAlpha() == 0f) && super.onTouchEvent(e);
  }

  public void setNoPlaceholders (boolean noPlaceholders) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_NO_PLACEHOLDERS, noPlaceholders);
  }

  public void setNeedFull (boolean needFull) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_NEED_FULL, needFull);
    if (needFull && preview == null) {
      preview = new ImageReceiver(this, 1);
      preview.copyBounds(receiver);
    }
  }

  public void setNoRound (boolean noRound) {
    this.flags = BitwiseUtils.setFlag(flags, FLAG_NO_ROUND, noRound);
  }

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    if ((flags & FLAG_CUSTOM_WINDOW_MANAGEMENT) == 0) {
      receiver.attach();
      if (preview != null) {
        preview.attach();
      }
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if ((flags & FLAG_CUSTOM_WINDOW_MANAGEMENT) == 0) {
      receiver.detach();
      if (preview != null) {
        preview.detach();
      }
    }
  }

  @Override
  public void attach () {
    receiver.attach();
    if (preview != null) {
      preview.attach();
    }
  }

  @Override
  public void detach () {
    receiver.detach();
    if (preview != null) {
      preview.detach();
    }
  }

  @Override
  public void performDestroy () {
    receiver.destroy();
    if (preview != null) {
      preview.destroy();
    }
    if (this.tdlib != null) {
      if (getUserId() != 0) {
        this.tdlib.cache().removeUserDataListener(getUserId(), this);
      }
      if (getChatId() != 0) {
        this.tdlib.listeners().unsubscribeFromChatUpdates(getChatId(), this);
      }
    }
    this.tdlib = null;
    this.chat = null;
    this.user = null;
    this.userId = 0;
    this.chatId = 0;
  }

  @Override
  protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
    super.onMeasure(widthMeasureSpec, heightMeasureSpec);

    final int left = getPaddingLeft();
    final int top = getPaddingTop();
    final int right = getMeasuredWidth() - getPaddingRight();
    final int bottom = getMeasuredHeight() - getPaddingBottom();

    receiver.setBounds(left, top, right, bottom);
    if (needRounds()) {
      receiver.setRadius(Math.min(receiver.getWidth(), receiver.getHeight()) / 2);
    }
    if (nggramPicker) {
      receiver.setRadius(0); // NGgram M3E: the picker clips the photo to its own (morphing) shape
    }
    if (needFull()) {
      preview.copyBounds(receiver);
    }
  }

  // NGgram M3E: an M3 avatar picker (the photo of a group or channel being edited or created): a primaryContainer
  // circle holding the camera (icon pack) in onPrimaryContainer, or the photo in the same shape; pressed, its corners
  // spring from full to 16dp (SPATIAL_FAST, a snap with Reduce motion); a primary badge at its bottom end (an add mark,
  // or the edit glyph over a photo) ringed in the page color. Expressive design only.

  private boolean nggramPicker;
  private int nggramRingColorId = ColorId.background;
  private boolean nggramHasFile;
  private @Nullable com.dpkydv.nggram.appearance.NggramExpressive.Spring nggramPress;
  private final android.graphics.Path nggramShape = new android.graphics.Path();
  private final android.graphics.RectF nggramRect = new android.graphics.RectF();
  private @Nullable Drawable nggramCamera, nggramEdit;

  /** Draws this view as the M3 avatar picker; nothing with Expressive design off. */
  public void nggramSetPicker (boolean picker) {
    picker = picker && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    if (this.nggramPicker != picker) {
      this.nggramPicker = picker;
      if (picker && nggramCamera == null) {
        nggramCamera = Drawables.get(getResources(), R.drawable.baseline_camera_alt_24);
        nggramEdit = Drawables.get(getResources(), R.drawable.baseline_edit_24);
      }
      requestLayout();
      invalidate();
    }
  }

  /** The color behind the picker (the badge's ring), a theme color id; the page background by default. */
  public void nggramSetRingColorId (int colorId) {
    if (this.nggramRingColorId != colorId) {
      this.nggramRingColorId = colorId;
      invalidate();
    }
  }

  /** A photo that is not uploaded yet (a chat being created), or null for none. */
  public void nggramSetImageFile (@Nullable ImageFile file) {
    this.nggramHasFile = file != null;
    if (file != null) {
      file.setScaleType(ImageFile.CENTER_CROP);
      receiver.requestFile(file);
    } else if (account == null && getUserId() == 0 && getChatId() == 0) {
      receiver.clear();
    }
    invalidate();
  }

  @Override
  public void setPressed (boolean pressed) {
    super.setPressed(pressed);
    if (nggramPicker) {
      if (nggramPress == null) {
        nggramPress = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 0f, (s, value) -> invalidate());
        nggramPress.setThreshold(.005f);
      }
      nggramPress.animateTo(pressed ? 1f : 0f);
    }
  }

  private void nggramDrawPicker (Canvas c) {
    nggramRect.set(receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom());
    final float size = Math.min(nggramRect.width(), nggramRect.height());
    if (size <= 0f) {
      return;
    }
    final float press = nggramPress != null ? nggramPress.getValue() : 0f;
    final float radius = com.dpkydv.nggram.appearance.NggramExpressiveC.morphCorner(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_FULL, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_L, size, size, press);
    nggramShape.rewind();
    nggramShape.addRoundRect(nggramRect, radius, radius, android.graphics.Path.Direction.CW);
    final boolean photo = nggramHasFile || (hasPhoto && (account != null || getUserId() != 0 || getChatId() != 0));
    final float cx = nggramRect.centerX(), cy = nggramRect.centerY();
    if (photo) {
      final int saveCount = c.save();
      c.clipPath(nggramShape);
      if (receiver.needPlaceholder()) {
        c.drawRect(nggramRect, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_HIGHEST)));
      }
      receiver.draw(c);
      c.restoreToCount(saveCount);
    } else {
      c.drawPath(nggramShape, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY_CONTAINER)));
      if (nggramCamera != null && nggramCamera.getMinimumWidth() > 0) {
        final float scale = (size * .375f) / nggramCamera.getMinimumWidth(); // 36dp in a 96dp picker
        final int saveCount = c.save();
        c.scale(scale, scale, cx, cy);
        Drawables.drawCentered(c, nggramCamera, cx, cy, Paints.getPorterDuffPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY_CONTAINER)));
        c.restoreToCount(saveCount);
      }
    }
    // The badge at the bottom end
    final float badge = Math.max(Screen.dp(20f), size * .29f), ring = Screen.dp(3f);
    final boolean rtl = org.thunderdog.challegram.core.Lang.rtl();
    final float bx = rtl ? nggramRect.left + badge / 2f : nggramRect.right - badge / 2f;
    final float by = nggramRect.bottom - badge / 2f;
    c.drawCircle(bx, by, badge / 2f + ring, Paints.fillingPaint(Theme.getColor(nggramRingColorId)));
    c.drawCircle(bx, by, badge / 2f, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.PRIMARY)));
    final int onPrimary = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_PRIMARY);
    if (photo && nggramEdit != null && nggramEdit.getMinimumWidth() > 0) {
      final float scale = (badge * .6f) / nggramEdit.getMinimumWidth();
      final int saveCount = c.save();
      c.scale(scale, scale, bx, by);
      Drawables.drawCentered(c, nggramEdit, bx, by, Paints.getPorterDuffPaint(onPrimary));
      c.restoreToCount(saveCount);
    } else {
      final float arm = badge * .25f, stroke = Math.max(1f, Screen.dp(1f));
      final android.graphics.Paint plus = Paints.fillingPaint(onPrimary);
      c.drawRect(bx - arm, by - stroke, bx + arm, by + stroke, plus);
      c.drawRect(bx - stroke, by - arm, bx + stroke, by + arm, plus);
    }
  }

  public long getUserId () {
    return user != null ? user.id : userId;
  }

  public long getChatId () {
    return chat != null ? chat.id : chatId;
  }

  private TdlibAccount account;
  private TdApi.User user;
  private TdApi.Chat chat;
  private long userId;
  private long chatId;
  private Tdlib tdlib;
  private boolean hasPhoto, allowSavedMessages;
  private AvatarPlaceholder.Metadata avatarPlaceholderMetadata;
  private AvatarPlaceholder avatarPlaceholder;

  public void setUser (TdlibAccount account) {
    this.account = account;
    if (account != null) {
      ImageFile file = account.getAvatarFile(false);
      if (hasPhoto = (file != null)) {
        receiver.requestFile(file);
      } else {
        avatarPlaceholderMetadata = account.getAvatarPlaceholderMetadata();
        avatarPlaceholder = null;
        receiver.clear();
      }
    } else {
      receiver.clear();
      hasPhoto = false;
    }
    invalidate();
  }

  public void setUser (Tdlib tdlib, long userId, boolean allowSavedMessages) {
    setUser(tdlib, tdlib.cache().user(userId), allowSavedMessages);
  }

  public void setUser (Tdlib tdlib, @Nullable TdApi.User user, boolean allowSavedMessages) {
    long newUserId = user != null ? user.id : 0;
    setUser(tdlib, user, newUserId, allowSavedMessages, false);
  }

  private void setUser (Tdlib tdlib, @Nullable TdApi.User user, long newUserId, boolean allowSavedMessages, boolean ignoreChecks) {
    long oldUserId = getUserId();
    if (oldUserId != newUserId || ignoreChecks) {
      if (oldUserId != 0) {
        this.tdlib.cache().removeUserDataListener(oldUserId, this);
      }
      this.user = user;
      this.userId = newUserId;
      this.tdlib = tdlib;
      if (newUserId != 0) {
        tdlib.cache().addUserDataListener(newUserId, this);
      }
      if (user != null) {
        setPhoto(tdlib, user, allowSavedMessages);
      } else {
        receiver.clear();
      }
    }
  }

  public void setChat (Tdlib tdlib, @Nullable TdApi.Chat chat) {
    long newChatId = chat != null ? chat.id : 0;
    setChat(tdlib, chat, newChatId, false);
  }

  private void setChat (Tdlib tdlib, @Nullable TdApi.Chat chat, long newChatId, boolean ignoreChecks) {
    long oldChatId = getChatId();
    if (oldChatId != newChatId || ignoreChecks) {
      if (oldChatId != 0) {
        this.tdlib.listeners().unsubscribeFromChatUpdates(oldChatId, this);
      }
      this.chat = chat;
      this.tdlib = tdlib;
      if (newChatId != 0) {
        tdlib.listeners().subscribeToChatUpdates(newChatId, this);
      }
      if (chat != null) {
        setPhoto(tdlib, chat);
      } else {
        receiver.clear();
      }
    }
  }

  public void setMessageSender (Tdlib tdlib, @Nullable TdApi.MessageSender sender) {
    if (sender == null) {
      receiver.clear();
      return;
    };
    if (sender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR) {
      long userId = ((TdApi.MessageSenderUser) sender).userId;
      setUser(tdlib, tdlib.cache().user(userId), userId, false, true);
      return;
    }
    if (sender.getConstructor() == TdApi.MessageSenderChat.CONSTRUCTOR) {
      long chatId = ((TdApi.MessageSenderChat) sender).chatId;
      setChat(tdlib, tdlib.chat(chatId), chatId, true);
      return;
    }
    receiver.clear();
  }

  private static final int BLURRED_SIZE = 160;

  private boolean needFull () {
    return (flags & FLAG_NEED_FULL) != 0;
  }

  private float alpha;

  public void setMainAlpha (float alpha) {
    if (this.alpha != alpha) {
      if (this.alpha == receiver.getAlpha() && receiver.isLoaded()) {
        receiver.setAlpha(this.alpha = alpha);
      } else {
        this.alpha = alpha;
      }
    }
  }

  private float lettersSizeDp = 17f;

  public void setLettersSizeDp (float dp) {
    this.lettersSizeDp = dp;
  }

  private void setPhoto (Tdlib tdlib, TdApi.Chat chat) {
    if (hasPhoto = (chat.photo != null)) {
      setPhotoImpl(tdlib, chat.photo.small, chat.photo.big);
    } else {
      avatarPlaceholderMetadata = tdlib.chatPlaceholderMetadata(chat, true);
      avatarPlaceholder = null;
      receiver.clear();
    }
    invalidate();
  }

  private void setPhoto (Tdlib tdlib, TdApi.User user, boolean allowSavedMessages) {
    this.allowSavedMessages = allowSavedMessages;
    if (hasPhoto = (user.profilePhoto != null)) {
      setPhotoImpl(tdlib, user.profilePhoto.small, user.profilePhoto.big);
    } else {
      avatarPlaceholderMetadata = tdlib.cache().userPlaceholderMetadata(user, allowSavedMessages);
      avatarPlaceholder = null;
      receiver.clear();
    }
    invalidate();
  }

  private void setPhotoImpl (Tdlib tdlib, TdApi.File photoSmall, TdApi.File photoFull) {
    ImageFile imageFile = new ImageFile(tdlib, photoSmall);
    imageFile.setScaleType(ImageFile.CENTER_CROP);
    if (needFull()) {
      imageFile.setBlur(7);
      imageFile.setNeedFitSize();
      imageFile.setSize(ChatView.getDefaultAvatarCacheSize() == BLURRED_SIZE ? BLURRED_SIZE - 1 : BLURRED_SIZE);
      preview.requestFile(imageFile);
      imageFile = new ImageFile(tdlib, photoFull != null ? photoFull : photoSmall);
      imageFile.setScaleType(ImageFile.CENTER_CROP);
      receiver.requestFile(imageFile);
    } else {
      imageFile.setSize(ChatView.getDefaultAvatarCacheSize());
      receiver.requestFile(imageFile);
    }
  }

  @Override
  public void onUserUpdated (final TdApi.User user) {
    post(() -> {
      if (tdlib != null && getUserId() == user.id) {
        AvatarView.this.user = user;
        AvatarView.this.userId = user.id;
        setPhoto(tdlib, user, allowSavedMessages);
      }
    });
  }

  @Override
  public void onChatPhotoChanged (final long chatId, @Nullable final TdApi.ChatPhotoInfo photo) {
    post(() -> {
      if (tdlib != null && getChatId() == chatId) {
        setPhoto(tdlib, chat);
      }
    });
  }

  private boolean needPlaceholders () {
    return (flags & FLAG_NO_PLACEHOLDERS) == 0;
  }

  private boolean needRounds () {
    return (flags & FLAG_NO_ROUND) == 0;
  }

  // NGgram: Avatar shape, one of Material's instead of the circle

  private final android.graphics.Path nggramAvatarPath = new android.graphics.Path();
  private final android.graphics.RectF nggramAvatarRect = new android.graphics.RectF();
  private int nggramAvatarIndex;

  /** The photo's shape, {@code addSize} larger on every side. Null: it is a circle, or whole. */
  private @Nullable android.graphics.Path nggramAvatarShape (float addSize) {
    final int shape = com.dpkydv.nggram.NggramSettings.instance().avatarShape();
    if (shape == 0 || nggramPicker || !needRounds() || receiver.getWidth() <= 0 || receiver.getHeight() <= 0) {
      return null;
    }
    final long id = account != null ? account.getKnownUserId() : getUserId() != 0 ? getUserId() : getChatId();
    nggramAvatarRect.set(receiver.getLeft() - addSize, receiver.getTop() - addSize, receiver.getRight() + addSize, receiver.getBottom() + addSize);
    nggramAvatarIndex = com.dpkydv.nggram.appearance.NggramAvatarShapes.indexOf(shape, id);
    com.dpkydv.nggram.appearance.NggramAvatarShapes.build(nggramAvatarIndex, nggramAvatarRect, 1f, nggramAvatarPath);
    return nggramAvatarPath;
  }

  /** A ring around the photo in its own shape, in this view's coordinates. False: the photo is a circle. */
  public boolean nggramDrawRing (Canvas c, float addSize, android.graphics.Paint paint) {
    final android.graphics.Path shape = nggramAvatarShape(addSize);
    if (shape != null) {
      c.drawPath(shape, paint);
    }
    return shape != null;
  }

  private void drawPlaceholder (Canvas c, @ColorInt int color) {
    final android.graphics.Path nggramShape = nggramAvatarShape(0f);
    if (nggramShape != null) {
      c.drawPath(nggramShape, Paints.fillingPaint(color));
    } else if (needRounds()) {
      c.drawCircle(receiver.centerX(), receiver.centerY(), receiver.getRadius(), Paints.fillingPaint(
        color
      ));
    } else {
      c.drawRect(receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom(), Paints.fillingPaint(color));
    }
  }

  @Override
  protected void onDraw (Canvas c) {
    if (nggramPicker) {
      nggramDrawPicker(c); // NGgram M3E
      return;
    }
    // NGgram: a second circle behind the photo, or a ring around it
    final int nggramExtra = nggramAvatarShape(0f) != null && com.dpkydv.nggram.appearance.NggramAvatarShapes.hasExtra(nggramAvatarIndex) ?
      com.dpkydv.nggram.appearance.NggramAvatarShapes.beginExtra(c, nggramAvatarIndex, receiver.getLeft(), receiver.getTop(), receiver.getRight(), receiver.getBottom(), 1f,
        com.dpkydv.nggram.appearance.NggramAvatarShapes.extraColor(nggramAvatarIndex)) : -1;
    if (account != null || getUserId() != 0 || getChatId() != 0) {
      if (hasPhoto) {
        final android.graphics.Path nggramShape = nggramAvatarShape(0f);
        receiver.nggramSetShape(nggramShape);
        if (preview != null) {
          preview.nggramSetShape(nggramShape);
        }
        if (receiver.needPlaceholder() && (preview == null || preview.needPlaceholder())) {
          drawPlaceholder(c, Theme.placeholderColor());
        }
        if (preview != null && receiver.needPlaceholder()) {
          preview.draw(c);
        }
        receiver.draw(c);
      } else if (needPlaceholders()) {
        if ((flags & FLAG_NEED_OVERLAY) == 0) {
          if (avatarPlaceholderMetadata != null) {
            if (avatarPlaceholder == null)
              avatarPlaceholder = new AvatarPlaceholder(Screen.px(receiver.getWidth() / 2f), avatarPlaceholderMetadata, null);
            if (nggramDrawRing(c, 0f, Paints.fillingPaint(avatarPlaceholderMetadata.accentColor.getPrimaryColor()))) { // NGgram
              avatarPlaceholder.draw(c, receiver.centerX(), receiver.centerY(), 1f, receiver.getWidth() / 2f, false);
            } else {
              avatarPlaceholder.draw(c, receiver.centerX(), receiver.centerY());
            }
          }
        } else {
          drawPlaceholder(c, avatarPlaceholderMetadata != null ? avatarPlaceholderMetadata.accentColor.getPrimaryColor() : Theme.placeholderColor());
        }
      }
    }
    if ((flags & FLAG_NEED_OVERLAY) != 0) {
      if (hasPhoto) {
        drawPlaceholder(c, Theme.getColor(ColorId.statusBar));
      }
      if (overlayIcon != null)
        Drawables.draw(c, overlayIcon, receiver.centerX() - overlayIcon.getMinimumWidth() / 2f, receiver.centerY() - overlayIcon.getMinimumHeight() / 2f, Paints.whitePorterDuffPaint());
    }
    if (nggramExtra != -1) {
      c.restoreToCount(nggramExtra);
    }
  }
}
