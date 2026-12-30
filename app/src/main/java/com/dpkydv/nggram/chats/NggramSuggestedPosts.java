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

import androidx.annotation.NonNull;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.UI;

/**
 * Suggested posts in a channel's direct messages, for its admins: Approve (published now, or at the time it was
 * suggested for) or Decline (with an optional reason for the person who suggested it).
 */
public final class NggramSuggestedPosts {
  private NggramSuggestedPosts () { }

  public static void act (@NonNull ViewController<?> c, @NonNull TdApi.Message message, boolean approve) {
    if (approve) {
      int sendDate = message.suggestedPostInfo != null ? message.suggestedPostInfo.sendDate : 0;
      c.showConfirm(Lang.getString(R.string.NggramSuggestedApproveConfirm), Lang.getString(R.string.NggramSuggestedApprove), () ->
        c.tdlib().send(new TdApi.ApproveSuggestedPost(message.chatId, message.id, sendDate), (ok, error) -> done(error, R.string.NggramSuggestedApproved)));
    } else {
      c.openInputAlert(Lang.getString(R.string.NggramSuggestedDecline), Lang.getString(R.string.NggramSuggestedDeclineHint), R.string.NggramSuggestedDecline, R.string.Cancel, null, (inputView, result) -> {
        c.tdlib().send(new TdApi.DeclineSuggestedPost(message.chatId, message.id, result.trim()), (ok, error) -> done(error, R.string.NggramSuggestedDeclined));
        return true;
      }, true);
    }
  }

  private static void done (TdApi.Error error, int okText) {
    UI.post(() -> {
      if (error != null) {
        UI.showError(error);
      } else {
        UI.showToast(okText, android.widget.Toast.LENGTH_SHORT);
      }
    });
  }
}
