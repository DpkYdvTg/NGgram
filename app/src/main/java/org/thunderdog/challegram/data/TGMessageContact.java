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
 * File created on 03/05/2015 at 11:21
 */
package org.thunderdog.challegram.data;

import android.graphics.Canvas;
import android.text.TextUtils;
import android.view.MotionEvent;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageReceiver;
import org.thunderdog.challegram.loader.Receiver;
import org.thunderdog.challegram.telegram.TdlibAccentColor;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.util.text.Letters;
import org.thunderdog.challegram.util.text.Text;

public class TGMessageContact extends TGMessage implements TdlibCache.UserDataChangeListener {
  private String name;
  private boolean nameFake;
  private String phone;

  private long userId;
  private TdApi.User user;

  private ImageFile avatar;
  private final TdlibAccentColor accentColor;
  private final Letters letters;

  private String tName;
  private String tPhone;

  private int nameWidth, phoneWidth;
  private int lettersWidth; // int pContactRight = maxTextWidth + getContentX() + Screen.dp(10f) + avatarSize + Screen.dp(6f);

  public TGMessageContact (MessagesManager context, TdApi.Message msg, TdApi.MessageContact rawContact) {
    super(context, msg);

    if (contactHeight == 0) {
      initSizes();
    }

    TdApi.Contact contact = rawContact.contact;
    this.nggramContact = contact; // NGgram: the Add button
    this.name = TD.getUserName(contact.firstName, contact.lastName);
    this.nameFake = Text.needFakeBold(name);
    this.letters = TD.getLetters(contact.firstName, contact.lastName);
    this.phone = Strings.formatPhone(contact.phoneNumber, contact.userId != 0, true);
    this.userId = contact.userId;

    if (contact.userId != 0) {
      this.user = tdlib.cache().user(contact.userId);
      this.accentColor = tdlib.cache().userAccentColor(contact.userId);
      tdlib.cache().addUserDataListener(contact.userId, this);
    } else {
      this.accentColor = tdlib.accentColorForString(phone);
    }
  }

  @Override
  protected void onMessageContainerDestroyed () {
    if (userId != 0) {
      tdlib.cache().removeUserDataListener(userId, this);
    }
  }

  @Override
  public void onUserUpdated (final TdApi.User user) {
    tdlib.ui().post(() -> {
      if (!isDestroyed()) {
        TGMessageContact.this.user = user;
        buildAvatar();
        // buildName();
        invalidateContent(this);
        invalidate();
      }
    });
  }

  private int lastMaxWidth;

  @Override
  protected void buildContent (int maxWidth) {
    buildAvatar();
    lettersWidth = Paints.measureLetters(letters, LETTERS_SIZE);
    lastMaxWidth = maxWidth - textLeft;
    buildName();
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on()) {
      nggramBuild(maxWidth);
    }
  }

  // NGgram M3E wave 2: the contact as an inner card (12dp corners): a 40dp avatar, the name in titleMedium and the
  // number in bodyMedium, then the actions as a connected button group (size S, tonal): Add and Message for a
  // Telegram user who is not a contact yet, Message alone once they are, Call for a number without an account.
  // The card body keeps Telegram X's tap (profile or dialer).

  private static final int NGGRAM_ACTIONS_NONE = 0, NGGRAM_ACTIONS_MESSAGE = 1, NGGRAM_ACTIONS_CALL = 2;

  private final TdApi.Contact nggramContact;
  private int nggramActions;
  private boolean nggramAddFits;
  private String nggramName, nggramPhone, nggramPrimaryLabel, nggramAddLabel;
  private int nggramCardWidth, nggramCardHeight;
  private android.graphics.RectF nggramCardRect;
  private android.graphics.RectF[] nggramButtonRects;
  private android.graphics.Path nggramPath;
  private float[] nggramCornersDp, nggramRadii;
  private final com.dpkydv.nggram.appearance.NggramExpressive.Spring[] nggramPress = new com.dpkydv.nggram.appearance.NggramExpressive.Spring[2];
  private int nggramTouchButton = -1;
  private boolean nggramTouchCard;

  private void nggramBuild (int maxWidth) {
    if (nggramCardRect == null) {
      nggramCardRect = new android.graphics.RectF();
      nggramButtonRects = new android.graphics.RectF[] {new android.graphics.RectF(), new android.graphics.RectF()};
      nggramPath = new android.graphics.Path();
      nggramCornersDp = new float[4];
      nggramRadii = new float[8];
    }
    if (userId != 0) {
      nggramActions = tdlib.isSelfUserId(userId) ? NGGRAM_ACTIONS_NONE : NGGRAM_ACTIONS_MESSAGE;
    } else {
      nggramActions = me.vkryl.core.StringUtils.isEmpty(phone) ? NGGRAM_ACTIONS_NONE : NGGRAM_ACTIONS_CALL;
    }
    final int pad = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.CARD_PADDING);
    final int textStart = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.AVATAR + com.dpkydv.nggram.appearance.NggramW2Cards.AVATAR_GAP);
    final int innerMax = Math.max(0, maxWidth - pad * 2);
    final int textMax = Math.max(0, innerMax - textStart);
    nggramName = com.dpkydv.nggram.appearance.NggramW2Cards.ellipsizeTitle(name != null ? name : "", nameFake, textMax);
    nggramPhone = com.dpkydv.nggram.appearance.NggramW2Cards.ellipsizeBody(phone != null ? phone : "", textMax);
    final int textWidth = (int) Math.ceil(Math.max(com.dpkydv.nggram.appearance.NggramW2Cards.measureTitle(nggramName, nameFake), com.dpkydv.nggram.appearance.NggramW2Cards.measureBody(nggramPhone)));
    final int buttonPadding = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.BUTTON_PADDING) * 2;
    int buttonsMin = 0;
    nggramAddFits = false;
    nggramPrimaryLabel = nggramAddLabel = null;
    if (nggramActions == NGGRAM_ACTIONS_MESSAGE) {
      nggramPrimaryLabel = Lang.getString(R.string.Message);
      nggramAddLabel = Lang.getString(R.string.NggramW2ContactAdd);
      final int primary = (int) Math.ceil(com.dpkydv.nggram.appearance.NggramW2Cards.measureLabel(nggramPrimaryLabel)) + buttonPadding;
      final int add = (int) Math.ceil(com.dpkydv.nggram.appearance.NggramW2Cards.measureLabel(nggramAddLabel)) + buttonPadding;
      // The two buttons share the card's width equally
      final int both = Math.max(primary, add) * 2 + Screen.dp(com.dpkydv.nggram.appearance.NggramM3Connected.GAP);
      if (both <= innerMax) {
        nggramAddFits = true;
        buttonsMin = both;
      } else {
        buttonsMin = primary;
      }
    } else if (nggramActions == NGGRAM_ACTIONS_CALL) {
      nggramPrimaryLabel = Lang.getString(R.string.Call);
      buttonsMin = (int) Math.ceil(com.dpkydv.nggram.appearance.NggramW2Cards.measureLabel(nggramPrimaryLabel)) + buttonPadding;
    }
    final int inner = Math.min(innerMax, Math.max(textStart + textWidth, buttonsMin));
    nggramCardWidth = inner + pad * 2;
    nggramCardHeight = pad * 2 + Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.TITLE_LINE + com.dpkydv.nggram.appearance.NggramW2Cards.BODY_LINE) +
      (nggramActions != NGGRAM_ACTIONS_NONE ? Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.BUTTONS_GAP + com.dpkydv.nggram.appearance.NggramW2Cards.BUTTON_HEIGHT) : 0);
  }

  private boolean nggramShowAdd () {
    return nggramActions == NGGRAM_ACTIONS_MESSAGE && nggramAddFits && user != null && !TD.isContact(user);
  }

  private int nggramButtonCount () {
    if (nggramActions == NGGRAM_ACTIONS_NONE) {
      return 0;
    }
    return nggramShowAdd() ? 2 : 1;
  }

  private void nggramSetPressed (int button, boolean pressed) {
    if (button < 0 || button >= nggramPress.length) {
      return;
    }
    if (nggramPress[button] == null) {
      if (!pressed) {
        return;
      }
      nggramPress[button] = new com.dpkydv.nggram.appearance.NggramExpressive.Spring(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 0f, (s, value) -> invalidate());
    }
    nggramPress[button].animateTo(pressed ? 1f : 0f);
  }

  private void nggramDraw (Canvas c, int startX, int startY, Receiver receiver) {
    final boolean outgoing = isOutgoingBubble();
    final float pad = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.CARD_PADDING);
    final float left = startX, top = startY, right = startX + nggramCardWidth, bottom = startY + nggramCardHeight;
    nggramCardRect.set(left, top, right, bottom);
    com.dpkydv.nggram.appearance.NggramW2Cards.drawCard(c, left, top, right, bottom, com.dpkydv.nggram.appearance.NggramW2Cards.cardColor(outgoing));

    // Leading avatar, centred on the two text lines
    final int avatarPx = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.AVATAR);
    final float rowTop = top + pad;
    final float titleLine = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.TITLE_LINE), bodyLine = Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.BODY_LINE);
    final int avatarLeft = (int) (left + pad);
    final int avatarTop = (int) (rowTop + (titleLine + bodyLine - avatarPx) / 2f);
    final float avatarRadiusPx = avatarPx / 2f;
    if (avatar == null) {
      c.drawCircle(avatarLeft + avatarRadiusPx, avatarTop + avatarRadiusPx, avatarRadiusPx, Paints.fillingPaint(accentColor.getPrimaryColor()));
      c.drawText(letters.text, avatarLeft + avatarRadiusPx - lettersWidth / 2f, avatarTop + avatarRadiusPx + Screen.dp(5.5f), Paints.getMediumTextPaint(LETTERS_SIZE, accentColor.getPrimaryContentColor(), letters.needFakeBold));
    } else {
      receiver.setBounds(avatarLeft, avatarTop, avatarLeft + avatarPx, avatarTop + avatarPx);
      if (receiver.needPlaceholder()) {
        c.drawCircle(avatarLeft + avatarRadiusPx, avatarTop + avatarRadiusPx, avatarRadiusPx, Paints.getPlaceholderPaint());
      }
      receiver.draw(c);
    }

    // Headline and supporting text
    final float textX = left + pad + Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.AVATAR + com.dpkydv.nggram.appearance.NggramW2Cards.AVATAR_GAP);
    if (nggramName != null) {
      android.text.TextPaint namePaint = com.dpkydv.nggram.appearance.NggramW2Cards.titlePaint(getTextColor(), nameFake);
      c.drawText(nggramName, textX, com.dpkydv.nggram.appearance.NggramW2Cards.baseline(namePaint, rowTop, titleLine), namePaint);
    }
    if (nggramPhone != null) {
      android.text.TextPaint phonePaint = com.dpkydv.nggram.appearance.NggramW2Cards.bodyPaint(getDecentColor());
      c.drawText(nggramPhone, textX, com.dpkydv.nggram.appearance.NggramW2Cards.baseline(phonePaint, rowTop + titleLine, bodyLine), phonePaint);
    }

    // Connected button group
    final int count = nggramButtonCount();
    if (count == 0) {
      nggramButtonRects[0].setEmpty();
      nggramButtonRects[1].setEmpty();
      return;
    }
    final float buttonsTop = rowTop + titleLine + bodyLine + Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.BUTTONS_GAP);
    final float buttonsBottom = buttonsTop + Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.BUTTON_HEIGHT);
    final float buttonsLeft = left + pad, buttonsRight = right - pad;
    if (count == 2) {
      final float gap = Screen.dpf(com.dpkydv.nggram.appearance.NggramM3Connected.GAP);
      final float width = (buttonsRight - buttonsLeft - gap) / 2f;
      nggramButtonRects[0].set(buttonsLeft, buttonsTop, buttonsLeft + width, buttonsBottom);
      nggramButtonRects[1].set(buttonsRight - width, buttonsTop, buttonsRight, buttonsBottom);
    } else {
      nggramButtonRects[0].set(buttonsLeft, buttonsTop, buttonsRight, buttonsBottom);
      nggramButtonRects[1].setEmpty();
    }
    final int container = com.dpkydv.nggram.appearance.NggramW2Cards.buttonColor();
    final int content = com.dpkydv.nggram.appearance.NggramW2Cards.buttonContentColor();
    for (int i = 0; i < count; i++) {
      android.graphics.RectF rect = nggramButtonRects[i];
      final float press = nggramPress[i] != null ? nggramPress[i].getValue() : 0f;
      com.dpkydv.nggram.appearance.NggramW2Cards.drawConnectedButton(c, rect, i, count, press, container, content, nggramPath, nggramCornersDp, nggramRadii);
      final String label = nggramIsAddButton(i) ? nggramAddLabel : nggramPrimaryLabel;
      if (label != null) {
        android.text.TextPaint labelPaint = com.dpkydv.nggram.appearance.NggramW2Cards.labelPaint(content);
        c.drawText(label, rect.centerX(), com.dpkydv.nggram.appearance.NggramW2Cards.baseline(labelPaint, rect.top, rect.height()), labelPaint);
      }
    }
  }

  /** With two buttons the group reads Add, then Message; a lone button is Message (or Call). */
  private boolean nggramIsAddButton (int button) {
    return button == 0 && nggramButtonCount() == 2;
  }

  private void nggramPerformAction (int button) {
    if (nggramActions == NGGRAM_ACTIONS_MESSAGE) {
      if (nggramIsAddButton(button)) {
        if (nggramContact != null) {
          tdlib.ui().addContact(controller(), nggramContact);
        }
      } else {
        tdlib.ui().openPrivateChat(controller(), userId, new TdlibUi.ChatOpenParameters().keepStack().removeDuplicates().urlOpenParameters(openParameters()));
      }
    } else if (nggramActions == NGGRAM_ACTIONS_CALL) {
      UI.openNumber(phone);
    }
  }

  @Override
  public boolean performLongPress (android.view.View view, float x, float y) {
    nggramReleaseTouch(); // the lift goes to the selection: the button under the finger would stay pressed
    return super.performLongPress(view, x, y);
  }

  private void nggramReleaseTouch () {
    if (nggramTouchButton != -1) {
      nggramSetPressed(nggramTouchButton, false);
      nggramTouchButton = -1;
    }
    nggramTouchCard = false;
  }

  private boolean nggramOnTouchEvent (MessageView view, MotionEvent e) {
    if (nggramCardRect == null) {
      return false;
    }
    final float x = e.getX(), y = e.getY();
    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        nggramReleaseTouch();
        currentTouchX = x;
        currentTouchY = y;
        final int count = nggramButtonCount();
        for (int i = 0; i < count; i++) {
          if (nggramButtonRects[i].contains(x, y)) {
            nggramTouchButton = i;
            nggramSetPressed(i, true);
            return true;
          }
        }
        if (nggramCardRect.contains(x, y)) {
          nggramTouchCard = true;
          return true;
        }
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        if (Math.abs(x - currentTouchX) >= Screen.getTouchSlop() || Math.abs(y - currentTouchY) >= Screen.getTouchSlop()) {
          if (nggramTouchButton != -1 && !nggramButtonRects[nggramTouchButton].contains(x, y)) {
            nggramSetPressed(nggramTouchButton, false);
            nggramTouchButton = -1;
          }
          nggramTouchCard = false;
        }
        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        nggramReleaseTouch();
        break;
      }
      case MotionEvent.ACTION_UP: {
        final int button = nggramTouchButton;
        final boolean card = nggramTouchCard;
        nggramReleaseTouch();
        if (button != -1 && button < nggramButtonCount() && nggramButtonRects[button].contains(x, y)) {
          me.vkryl.android.ViewUtils.onClick(view);
          nggramPerformAction(button);
          return true;
        }
        if (card && Math.abs(x - currentTouchX) < Screen.getTouchSlop() && Math.abs(y - currentTouchY) < Screen.getTouchSlop()) {
          if (userId != 0) {
            tdlib.ui().openPrivateProfile(controller(), userId, openParameters());
          } else {
            UI.openNumber(phone);
          }
          return true;
        }
        break;
      }
    }
    return false;
  }

  private void buildName () {
    if (lastMaxWidth > 0) {
      tName = TextUtils.ellipsize(name, Paints.getBoldPaint15(nameFake), lastMaxWidth, TextUtils.TruncateAt.END).toString();
      nameWidth = (int) U.measureText(tName, Paints.getBoldPaint15(nameFake));

      tPhone = TextUtils.ellipsize(phone, Paints.getTextPaint15(), lastMaxWidth, TextUtils.TruncateAt.END).toString();
      phoneWidth = (int) U.measureText(tPhone, Paints.getTextPaint15());
    }
  }

  private void buildAvatar () {
    if (user == null || TD.isPhotoEmpty(user.profilePhoto)) {
      avatar = null;
    } else {
      avatar = new ImageFile(tdlib, user.profilePhoto.small);
      avatar.setSize(avatarSize);
    }
  }

  @Override
  protected void drawContent (MessageView view, Canvas c, int startX, int startY, int maxWidth, Receiver preview, Receiver receiver) {
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on() && nggramCardRect != null) {
      nggramDraw(c, startX, startY, receiver);
      return;
    }
    if (!useBubbles()) {
      c.drawRect(startX, startY, startX + Screen.dp(3f), startY + contactHeight, Paints.fillingPaint(Theme.chatVerticalLineColor()));
      startX += Screen.dp(10f);
    }
    startY += Screen.dp(1f);
    if (avatar == null) {
      c.drawCircle(startX + avatarRadius, startY + avatarRadius, avatarRadius, Paints.fillingPaint(accentColor.getPrimaryColor()));
      c.drawText(letters.text, startX + avatarRadius - (int) (lettersWidth / 2f), startY + lettersTop, Paints.getMediumTextPaint(LETTERS_SIZE, accentColor.getPrimaryContentColor(), letters.needFakeBold));
    } else {
      receiver.setBounds(startX, startY, startX + avatarSize, startY + avatarSize);
      if (receiver.needPlaceholder()) {
        c.drawCircle(startX + avatarRadius, startY + avatarRadius, avatarRadius, Paints.getPlaceholderPaint());
      }
      receiver.draw(c);
    }

    startX += avatarSize + Screen.dp(6f);

    c.drawText(tName, startX, startY + nameTop, Paints.getBoldPaint15(nameFake, getChatAuthorColor())); // Paints.getAuthorPaint15(TGDataCache.instance().getMyUserId() == userId, userId)
    c.drawText(tPhone, startX, startY + phoneTop, Paints.getRegularTextPaint(15f, getDecentColor()));
  }

  @Override
  protected int getContentWidth () {
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on() && nggramCardRect != null) {
      return nggramCardWidth; // NGgram
    }
    return (useBubbles() ? 0 : Screen.dp(10f)) + avatarSize + Screen.dp(12f) + Math.max(nameWidth, phoneWidth);
  }

  @Override
  protected int getBottomLineContentWidth () {
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on()) {
      return BOTTOM_LINE_EXPAND_HEIGHT; // NGgram: the time goes under the card
    }
    return Screen.dp(1f) + avatarSize + Screen.dp(6f) + phoneWidth;
  }

  @Override
  protected int getContentHeight () {
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on() && nggramCardRect != null) {
      return nggramCardHeight; // NGgram
    }
    return contactHeight;
  }

  @Override
  public int getImageContentRadius (boolean isPreview) {
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on()) {
      return Screen.dp(com.dpkydv.nggram.appearance.NggramW2Cards.AVATAR) / 2; // NGgram: the 40dp avatar
    }
    return avatarRadius;
  }

  @Override
  public void requestImage (ImageReceiver receiver) {
    receiver.requestFile(avatar);
  }

  @Override
  public boolean needImageReceiver () {
    return true;
  }

  private float currentTouchX, currentTouchY;

  @Override
  public boolean onTouchEvent (MessageView view, MotionEvent e) {
    if (super.onTouchEvent(view, e)) return true;
    if (com.dpkydv.nggram.appearance.NggramW2Cards.on() && nggramCardRect != null) {
      return nggramOnTouchEvent(view, e); // NGgram
    }

    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: {
        float x = e.getX();
        float y = e.getY();

        int startX = getContentX() + Screen.dp(10f);
        if (x >= startX && x <= startX + avatarSize + Screen.dp(6f) + Math.max(nameWidth, phoneWidth) && y >= getContentY() + Screen.dp(1f) && y <= getContentY() + Screen.dp(1f) + avatarSize) {
          currentTouchX = x;
          currentTouchY = y;
          return true;
        }

        currentTouchX = 0f;
        currentTouchY = 0f;

        break;
      }
      case MotionEvent.ACTION_CANCEL: {
        currentTouchX = 0f;
        currentTouchY = 0f;

        break;
      }
      case MotionEvent.ACTION_UP: {
        if (currentTouchX != 0f && currentTouchY != 0f) {
          if (Math.abs(e.getX() - currentTouchX) < Screen.getTouchSlop() && Math.abs(e.getY()  - currentTouchY) < Screen.getTouchSlop()) {
            if (userId != 0) {
              tdlib.ui().openPrivateProfile(controller(), userId, openParameters());
            } else {
              UI.openNumber(phone);
            }
            return true;
          }
          currentTouchX = 0f;
          currentTouchY = 0f;
        }
        break;
      }
    }
    return false;
  }

  // Sizes

  private static int contactHeight, avatarRadius, avatarSize, textLeft, nameTop, phoneTop, lettersTop;

  private static void initSizes () {
    textLeft = Screen.dp(57f);
    contactHeight = Screen.dp(43f);
    avatarRadius = Screen.dp(20.5f);
    avatarSize = avatarRadius * 2;
    nameTop = Screen.dp(16f);
    phoneTop = Screen.dp(36f);
    lettersTop = Screen.dp(26f);
  }
}
