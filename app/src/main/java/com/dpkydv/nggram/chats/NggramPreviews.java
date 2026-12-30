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

import androidx.annotation.Nullable;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.telegram.Tdlib;

import me.vkryl.core.StringUtils;

/**
 * Chat and topic list previews for service messages Telegram X draws in chats but shows as "Unsupported message" in
 * lists: topic changes, owner changes, sharing, wallpapers, suggestions, checklists, gifts… The sender comes first in
 * the list ("You: Created the topic Updates"), so these don't name who did it.
 */
public final class NggramPreviews {
  private NggramPreviews () { }

  @Nullable
  public static ContentPreview preview (Tdlib tdlib, TdApi.Message message) {
    TdApi.MessageContent content = message.content;
    switch (content.getConstructor()) {
      case TdApi.MessageForumTopicCreated.CONSTRUCTOR: {
        String name = ((TdApi.MessageForumTopicCreated) content).name;
        return text(ContentPreview.EMOJI_GROUP, Lang.getString(R.string.NggramPreviewTopicCreated, name));
      }
      case TdApi.MessageForumTopicEdited.CONSTRUCTOR: {
        TdApi.MessageForumTopicEdited edited = (TdApi.MessageForumTopicEdited) content;
        if (!StringUtils.isEmpty(edited.name)) {
          return text(ContentPreview.EMOJI_GROUP, Lang.getString(R.string.NggramPreviewTopicRenamed, edited.name));
        }
        return text(ContentPreview.EMOJI_GROUP, Lang.getString(R.string.NggramPreviewTopicIcon));
      }
      case TdApi.MessageForumTopicIsClosedToggled.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_LOCK, Lang.getString(((TdApi.MessageForumTopicIsClosedToggled) content).isClosed ? R.string.NggramPreviewTopicClosed : R.string.NggramPreviewTopicReopened));
      case TdApi.MessageForumTopicIsHiddenToggled.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_GROUP, Lang.getString(((TdApi.MessageForumTopicIsHiddenToggled) content).isHidden ? R.string.NggramPreviewGeneralHidden : R.string.NggramPreviewGeneralShown));
      case TdApi.MessageChatOwnerChanged.CONSTRUCTOR: {
        long userId = ((TdApi.MessageChatOwnerChanged) content).newOwnerUserId;
        return text(ContentPreview.EMOJI_GROUP, Lang.getString(R.string.NggramPreviewNewOwner, tdlib.cache().userName(userId)));
      }
      case TdApi.MessageChatOwnerLeft.CONSTRUCTOR: {
        long userId = ((TdApi.MessageChatOwnerLeft) content).newOwnerUserId;
        return text(ContentPreview.EMOJI_GROUP, userId != 0 ? Lang.getString(R.string.NggramPreviewNewOwner, tdlib.cache().userName(userId)) : Lang.getString(R.string.NggramPreviewOwnerLeft));
      }
      case TdApi.MessageChatHasProtectedContentToggled.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_LOCK, Lang.getString(((TdApi.MessageChatHasProtectedContentToggled) content).newHasProtectedContent ? R.string.NggramPreviewSharingOff : R.string.NggramPreviewSharingOn));
      case TdApi.MessageChatHasProtectedContentDisableRequested.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_LOCK, Lang.getString(R.string.NggramPreviewSharingRequested));
      case TdApi.MessageChatSetBackground.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_THEME, Lang.getString(R.string.NggramPreviewWallpaper));
      case TdApi.MessageSuggestProfilePhoto.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_INFO, Lang.getString(R.string.NggramPreviewSuggestPhoto));
      case TdApi.MessageSuggestBirthdate.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_INFO, Lang.getString(R.string.NggramPreviewSuggestBirthday));
      case TdApi.MessageUsersShared.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_CONTACT, Lang.getString(R.string.NggramPreviewUsersShared));
      case TdApi.MessageChatShared.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_GROUP, Lang.getString(R.string.NggramPreviewChatShared));
      case TdApi.MessagePollOptionAdded.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_POLL_OPTION, Lang.getString(R.string.NggramPreviewPollOptionAdded));
      case TdApi.MessagePollOptionDeleted.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_POLL_OPTION, Lang.getString(R.string.NggramPreviewPollOptionDeleted));
      case TdApi.MessageChecklistTasksDone.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_POLL, Lang.getString(R.string.NggramPreviewTasksDone));
      case TdApi.MessageChecklistTasksAdded.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_POLL, Lang.getString(R.string.NggramPreviewTasksAdded));
      case TdApi.MessagePaidMessagePriceChanged.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_STARS, Lang.getString(R.string.NggramPreviewMessagePrice));
      case TdApi.MessagePaidMessagesRefunded.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_STARS, Lang.getString(R.string.NggramPreviewStarsRefunded));
      case TdApi.MessageUnpaidMessagesAllowedByLink.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_LINK, Lang.getString(R.string.NggramPreviewFreeByLink));
      case TdApi.MessageBotInvite.CONSTRUCTOR:
        return text(ContentPreview.EMOJI_INFO, Lang.getString(R.string.NggramSvcBotInviteUnknown));
      case TdApi.MessageUpgradedGiftOnChainPurchaseOffer.CONSTRUCTOR: {
        TdApi.UpgradedGift gift = ((TdApi.MessageUpgradedGiftOnChainPurchaseOffer) content).gift;
        return text(ContentPreview.EMOJI_GIFT, Lang.getString(R.string.NggramTonOfferTitle, gift != null ? gift.title + (gift.number > 0 ? " #" + gift.number : "") : ""));
      }
      case TdApi.MessageWidget.CONSTRUCTOR:
        return null; // Telegram X has a preview for it (its caption, or Widget)
      default: {
        // Checklists, stories, gifts, paid media, invoices, group calls: the text NGgram shows for them in chats.
        if (NggramContentText.isDescribed(content)) {
          TdApi.FormattedText text = NggramContentText.describe(tdlib, content);
          if (text != null && !StringUtils.isEmpty(text.text)) {
            String line = text.text.split("\n", 2)[0];
            return text(content.getConstructor() == TdApi.MessageGift.CONSTRUCTOR || content.getConstructor() == TdApi.MessageUpgradedGift.CONSTRUCTOR ? ContentPreview.EMOJI_GIFT : ContentPreview.EMOJI_INFO, line);
          }
        }
        return null;
      }
    }
  }

  private static ContentPreview text (ContentPreview.Emoji emoji, String text) {
    return new ContentPreview(emoji, 0, text, false);
  }
}
