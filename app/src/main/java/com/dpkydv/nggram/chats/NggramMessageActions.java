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

import android.widget.Toast;

import com.dpkydv.nggram.NggramSettings;
import com.dpkydv.nggram.history.NggramHistory;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.util.StringList;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import me.vkryl.core.collection.IntList;
import tgx.td.ChatId;

/**
 * Extra message menu items from AyuGram / NagramX / exteraGram: save to Saved Messages, repeat, messages by the
 * sender, edit history, clear from cache. And chat actions: delete all my messages.
 */
public final class NggramMessageActions {
  private NggramMessageActions () { }

  private static long[] idsOf (TGMessage msg) {
    TdApi.Message[] messages = msg.getAllMessages();
    long[] ids = new long[messages.length];
    for (int i = 0; i < messages.length; i++) {
      ids[i] = messages[i].id;
    }
    return ids;
  }

  /** The message's main file; Telegram X keeps its download state up to date. */
  @androidx.annotation.Nullable
  private static TdApi.File mainFile (TdApi.MessageContent content) {
    switch (content.getConstructor()) {
      case TdApi.MessagePhoto.CONSTRUCTOR: {
        TdApi.PhotoSize[] sizes = ((TdApi.MessagePhoto) content).photo.sizes;
        return sizes.length > 0 ? sizes[sizes.length - 1].photo : null;
      }
      case TdApi.MessageVideo.CONSTRUCTOR: return ((TdApi.MessageVideo) content).video.video;
      case TdApi.MessageAnimation.CONSTRUCTOR: return ((TdApi.MessageAnimation) content).animation.animation;
      case TdApi.MessageDocument.CONSTRUCTOR: return ((TdApi.MessageDocument) content).document.document;
      case TdApi.MessageAudio.CONSTRUCTOR: return ((TdApi.MessageAudio) content).audio.audio;
      case TdApi.MessageVoiceNote.CONSTRUCTOR: return ((TdApi.MessageVoiceNote) content).voiceNote.voice;
      case TdApi.MessageVideoNote.CONSTRUCTOR: return ((TdApi.MessageVideoNote) content).videoNote.video;
      default: return null;
    }
  }

  /** The downloaded full-size photo of a single photo message whose content may be saved. */
  private static TdApi.File downloadedPhoto (TGMessage msg) {
    TdApi.MessageContent content = msg.getMessage().content;
    // Albums: the menu doesn't say which photo was pressed.
    if (msg.getAllMessages().length != 1 || content.getConstructor() != TdApi.MessagePhoto.CONSTRUCTOR || !msg.canBeSaved()) {
      return null;
    }
    TdApi.File file = mainFile(content);
    return file != null && file.local.isDownloadingCompleted && !file.local.path.isEmpty() ? file : null;
  }

  /**
   * Copy photo (NagramX, exteraGram): the downloaded image goes to the clipboard as a content URI. Also in the photo
   * viewer's ⋮ (MediaViewController), for any photo: of an album, a link preview, a profile.
   */
  public static void copyPhoto (@androidx.annotation.Nullable TdApi.File file) {
    java.io.File image = file != null && !file.local.path.isEmpty() ? new java.io.File(file.local.path) : null;
    android.net.Uri uri = image != null && image.exists() ? org.thunderdog.challegram.U.contentUriFromFile(image) : null;
    if (uri == null) {
      UI.showToast(R.string.NggramPhotoCopyFailed, Toast.LENGTH_SHORT);
      return;
    }
    android.content.ClipboardManager clipboard = (android.content.ClipboardManager) UI.getContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
    if (clipboard != null) {
      clipboard.setPrimaryClip(android.content.ClipData.newUri(UI.getContext().getContentResolver(), "image", uri));
      if (android.os.Build.VERSION.SDK_INT < 33) {
        // Android 13+ shows its own confirmation.
        UI.showToast(R.string.NggramPhotoCopied, Toast.LENGTH_SHORT);
      }
    }
  }

  private static boolean hasDownloadedFile (TGMessage msg) {
    for (TdApi.Message message : msg.getAllMessages()) {
      TdApi.File file = mainFile(message.content);
      if (file != null && file.id > 0 && file.local.isDownloadingCompleted) {
        return true;
      }
    }
    return false;
  }

  /** Adds the items to a message's menu. */
  public static void fill (MessagesController m, TGMessage msg, IntList ids, IntList icons, StringList strings) {
    Tdlib tdlib = msg.tdlib();
    long chatId = msg.getChatId();
    boolean isSent = !msg.isNotSent() && msg.getMessage().id != 0 && !msg.isSponsoredMessage();
    if (!isSent) {
      return;
    }
    if (msg.canBeForwarded() && chatId != tdlib.selfChatId()) {
      ids.append(R.id.btn_nggramSaveToSaved);
      strings.append(R.string.NggramSaveToSaved);
      icons.append(com.dpkydv.nggram.xdrive.XDrive.icon(R.drawable.baseline_bookmark_24)); // NGgram XDrive: a cloud
    }
    if (m.getMessageTopicId() == null && msg.getMessage().topicId instanceof TdApi.MessageTopicForum && tdlib.nggramHasTopics(chatId)) {
      ids.append(R.id.btn_nggramViewInTopic);
      strings.append(R.string.NggramViewInTopic);
      icons.append(R.drawable.baseline_forum_24);
    }
    boolean bookmarked = NggramBookmarks.isBookmarked(tdlib, chatId, msg.getMessage().id);
    ids.append(R.id.btn_nggramBookmark);
    strings.append(bookmarked ? R.string.NggramRemoveBookmark : R.string.NggramBookmark);
    icons.append(bookmarked ? R.drawable.baseline_star_24 : R.drawable.baseline_star_border_24);
    if (!msg.isScheduled()) {
      // Later: a reminder on this device (or a follow-up on your own message), with its time once set
      ids.append(R.id.btn_nggramLaterRemind);
      strings.append(com.dpkydv.nggram.later.NggramLater.remindLabel(tdlib, chatId, msg.getMessage().id));
      icons.append(R.drawable.baseline_watch_later_24);
    }
    if (com.dpkydv.nggram.xdrive.XDrive.on() && chatId == tdlib.selfChatId()) {
      // NGgram XDrive: Saved Messages' folders
      ids.append(R.id.btn_nggramXDriveAddToFolder);
      strings.append(R.string.NggramXDriveAddToFolder);
      icons.append(R.drawable.baseline_create_new_folder_24);
    }
    // Repeat sends a copy; ForwardMessages doesn't support reply threads.
    if (msg.nggramCanBeCopied() && m.canWriteMessages() && !(m.getMessageTopicId() instanceof TdApi.MessageTopicThread)) {
      ids.append(R.id.btn_nggramRepeat);
      strings.append(R.string.NggramRepeat);
      icons.append(R.drawable.baseline_repeat_24);
    }
    int contentType = msg.getMessage().content.getConstructor();
    if (contentType == TdApi.MessageVoiceNote.CONSTRUCTOR || contentType == TdApi.MessageVideoNote.CONSTRUCTOR) {
      ids.append(R.id.btn_nggramTranscribe);
      strings.append(R.string.NggramTranscribe);
      icons.append(R.drawable.baseline_format_text_24);
    }
    if (NggramAiTools.summarizable(msg) != null) {
      ids.append(R.id.btn_nggramSummarize);
      strings.append(R.string.NggramSummarize);
      icons.append(R.drawable.baseline_format_list_bulleted_type_24);
    }
    if (msg.isEdited() && NggramSettings.instance().historySaveEdits()) {
      ids.append(R.id.btn_nggramEditHistory);
      strings.append(R.string.NggramEditHistory);
      icons.append(R.drawable.baseline_history_24);
    }
    TdApi.MessageSender sender = msg.getMessage().senderId;
    if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && sender != null && !m.inPreviewMode()) {
      ids.append(R.id.btn_nggramMessagesBySender);
      strings.append(R.string.NggramMessagesBySender);
      icons.append(R.drawable.baseline_person_24);
    }
    if (!ChatId.isSecret(chatId) && !msg.isScheduled() && !msg.isSending() && !m.inPreviewMode()) {
      ids.append(R.id.btn_nggramReplyElsewhere);
      strings.append(R.string.NggramReplyElsewhere);
      icons.append(R.drawable.baseline_reply_24);
    }
    if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && sender instanceof TdApi.MessageSenderUser && !tdlib.isSelfSender(sender)) {
      ids.append(R.id.btn_nggramReplyPrivately);
      strings.append(R.string.NggramReplyPrivately);
      icons.append(R.drawable.baseline_reply_24);
    }
    if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && !msg.isOutgoing() && sender != null && !tdlib.isSelfSender(sender)) {
      boolean banned = NggramFilters.isShadowBanned(tdlib, sender);
      ids.append(R.id.btn_nggramShadowBan);
      strings.append(banned ? R.string.NggramShadowUnban : R.string.NggramShadowBan);
      icons.append(R.drawable.baseline_block_24);
    }
    if (downloadedPhoto(msg) != null) {
      ids.append(R.id.btn_nggramCopyPhoto);
      strings.append(R.string.NggramCopyPhoto);
      icons.append(R.drawable.baseline_content_copy_24);
    }
    if (NggramMessagesImage.canUse(msg)) {
      // Messages as an image (exteraGram): this message as a picture; more of them from the selection
      ids.append(R.id.btn_nggramShareAsImage);
      strings.append(R.string.NggramShareAsImage);
      icons.append(R.drawable.baseline_image_24);
    }
    if (hasDownloadedFile(msg)) {
      ids.append(R.id.btn_nggramClearFromCache);
      strings.append(R.string.NggramClearFromCache);
      icons.append(R.drawable.baseline_delete_sweep_24);
    }
  }

  /** Handles a menu item added by {@link #fill}. Returns false for other items. */
  public static boolean handle (MessagesController m, TGMessage msg, int id) {
    Tdlib tdlib = msg.tdlib();
    long chatId = msg.getChatId();
    if (id == R.id.btn_nggramSaveToSaved) {
      if (com.dpkydv.nggram.xdrive.XDrive.on()) {
        // XDrive: the folder in the same step (or straight into the folder of its topic)
        com.dpkydv.nggram.xdrive.XDriveSave.save(m, msg.getMessage(), onCopies -> {
          NggramUndoSend.flushBefore(tdlib, tdlib.selfChatId());
          tdlib.send(new TdApi.ForwardMessages(tdlib.selfChatId(), null, chatId, idsOf(msg), new TdApi.MessageSendOptions(), false, false), (result, error) -> {
            if (error != null) {
              tdlib.ui().post(() -> UI.showError(error));
              onCopies.onCopies(null);
            } else {
              onCopies.onCopies(result);
            }
          });
        });
        return true;
      }
      NggramUndoSend.flushBefore(tdlib, tdlib.selfChatId()); // Undo send: what waits in Saved Messages goes first
      tdlib.send(new TdApi.ForwardMessages(tdlib.selfChatId(), null, chatId, idsOf(msg), new TdApi.MessageSendOptions(), false, false), (result, error) -> tdlib.ui().post(() -> {
        if (error != null) {
          UI.showError(error);
        } else {
          UI.showToast(R.string.NggramSavedToSaved, Toast.LENGTH_SHORT);
        }
      }));
      return true;
    }
    if (id == R.id.btn_nggramCopyPhoto) {
      copyPhoto(downloadedPhoto(msg));
      return true;
    }
    if (id == R.id.btn_nggramShareAsImage) {
      NggramMessagesImage.show(m, java.util.Collections.singletonList(msg));
      return true;
    }
    if (id == R.id.btn_nggramViewInTopic) {
      TdApi.Message message = msg.getMessage();
      if (message.topicId instanceof TdApi.MessageTopicForum) {
        com.dpkydv.nggram.topics.NggramForums.openTopicLink(m, chatId, (TdApi.MessageTopicForum) message.topicId, message, null);
      }
      return true;
    }
    if (id == R.id.btn_nggramBookmark) {
      long messageId = msg.getMessage().id;
      boolean bookmark = !NggramBookmarks.isBookmarked(tdlib, chatId, messageId);
      NggramBookmarks.setBookmarked(tdlib, chatId, messageId, bookmark);
      UI.showToast(bookmark ? R.string.NggramBookmarked : R.string.NggramBookmarkRemoved, Toast.LENGTH_SHORT);
      return true;
    }
    if (id == R.id.btn_nggramLaterRemind) {
      com.dpkydv.nggram.later.NggramLaterPicker.showForMessage(m, msg);
      return true;
    }
    if (id == R.id.btn_nggramXDriveAddToFolder) {
      com.dpkydv.nggram.xdrive.XDrive.pickFolder(m, idsOf(msg));
      return true;
    }
    if (id == R.id.btn_nggramRepeat) {
      // "+1": send the same content again as a copy (no "forwarded from" header).
      NggramUndoSend.flushBefore(tdlib, chatId); // Undo send: what waits in this chat goes first
      tdlib.send(new TdApi.ForwardMessages(chatId, m.getMessageTopicId(), chatId, idsOf(msg), new TdApi.MessageSendOptions(), true, false), (result, error) -> {
        if (error != null) {
          tdlib.ui().post(() -> UI.showError(error));
        }
      });
      return true;
    }
    if (id == R.id.btn_nggramMessagesBySender) {
      m.viewMessagesFromSender(msg.getMessage().senderId, true);
      return true;
    }
    if (id == R.id.btn_nggramClearFromCache) {
      for (TdApi.Message message : msg.getAllMessages()) {
        TdApi.File file = mainFile(message.content);
        if (file != null && file.id > 0) {
          tdlib.send(new TdApi.DeleteFile(file.id), tdlib.typedOkHandler());
        }
      }
      UI.showToast(R.string.NggramClearedFromCache, Toast.LENGTH_SHORT);
      return true;
    }
    if (id == R.id.btn_nggramTranscribe) {
      transcribe(m, msg.getMessage());
      return true;
    }
    if (id == R.id.btn_nggramSummarize) {
      TdApi.Message message = NggramAiTools.summarizable(msg);
      if (message != null) {
        NggramAiTools.summarize(m, message, "");
      }
      return true;
    }
    if (id == R.id.btn_nggramReplyElsewhere) {
      NggramReplyElsewhere.start(m, msg.getMessage());
      return true;
    }
    if (id == R.id.btn_nggramReplyPrivately) {
      replyPrivately(m, msg.getMessage());
      return true;
    }
    if (id == R.id.btn_nggramShadowBan) {
      TdApi.MessageSender sender = msg.getMessage().senderId;
      boolean ban = !NggramFilters.isShadowBanned(tdlib, sender);
      NggramFilters.setShadowBanned(tdlib, sender, ban);
      UI.showToast(ban ? R.string.NggramShadowBannedToast : R.string.NggramShadowUnbanned, Toast.LENGTH_SHORT);
      m.reloadData();
      return true;
    }
    if (id == R.id.btn_nggramEditHistory) {
      showEditHistory(m, msg);
      return true;
    }
    return false;
  }

  // Voice and video message transcription (TDLib recognizeSpeech: Premium, or the free trials Telegram gives)

  @androidx.annotation.Nullable
  private static TdApi.SpeechRecognitionResult speechResultOf (TdApi.MessageContent content) {
    switch (content.getConstructor()) {
      case TdApi.MessageVoiceNote.CONSTRUCTOR: return ((TdApi.MessageVoiceNote) content).voiceNote.speechRecognitionResult;
      case TdApi.MessageVideoNote.CONSTRUCTOR: return ((TdApi.MessageVideoNote) content).videoNote.speechRecognitionResult;
      default: return null;
    }
  }

  /** NGgram: the →A button of a round video: its transcript in the card, asking Telegram for it the first time. */
  public static void transcribeFromButton (ViewController<?> context, TdApi.Message message) {
    transcribe(context, message);
  }

  private static void transcribe (ViewController<?> context, TdApi.Message message) {
    Tdlib tdlib = context.tdlib();
    TdApi.SpeechRecognitionResult known = speechResultOf(message.content);
    if (known instanceof TdApi.SpeechRecognitionResultText) {
      showTranscription(context, ((TdApi.SpeechRecognitionResultText) known).text);
      return;
    }
    UI.showToast(R.string.NggramTranscribing, Toast.LENGTH_SHORT);
    // NGgram: without Premium, Telegram's free tries first; with none left (or when Telegram says no) the phone makes it
    final TdApi.File media = mediaFileOf(message.content);
    final boolean onPhone = !tdlib.hasPremium() && media != null && NggramLocalSpeech.isSupported();
    if (onPhone && !hasFreeTry(tdlib, message.content)) {
      transcribeOnPhone(context, media);
      return;
    }
    tdlib.send(new TdApi.RecognizeSpeech(message.chatId, message.id), (ok, error) -> {
      if (error != null) {
        tdlib.ui().post(() -> {
          if (onPhone) {
            transcribeOnPhone(context, media);
          } else {
            UI.showError(error);
          }
        });
      } else {
        pollTranscription(context, message.chatId, message.id, 0, onPhone ? media : null);
      }
    });
  }

  @androidx.annotation.Nullable
  private static TdApi.File mediaFileOf (TdApi.MessageContent content) {
    switch (content.getConstructor()) {
      case TdApi.MessageVoiceNote.CONSTRUCTOR: return ((TdApi.MessageVoiceNote) content).voiceNote.voice;
      case TdApi.MessageVideoNote.CONSTRUCTOR: return ((TdApi.MessageVideoNote) content).videoNote.video;
      default: return null;
    }
  }

  private static boolean hasFreeTry (Tdlib tdlib, TdApi.MessageContent content) {
    final TdApi.UpdateSpeechRecognitionTrial trial = tdlib.nggramSpeechTrial();
    final int duration = content instanceof TdApi.MessageVideoNote ? ((TdApi.MessageVideoNote) content).videoNote.duration :
      content instanceof TdApi.MessageVoiceNote ? ((TdApi.MessageVoiceNote) content).voiceNote.duration : 0;
    return trial == null || (trial.leftCount > 0 && (trial.maxMediaDuration <= 0 || duration <= trial.maxMediaDuration));
  }

  private static void transcribeOnPhone (ViewController<?> context, TdApi.File media) {
    final Runnable start = () -> NggramLocalSpeech.transcribe(context.tdlib(), media, new NggramLocalSpeech.Listener() {
      @Override
      public void onText (String text, boolean done) {
        if (done && !context.isDestroyed()) {
          showTranscription(context, text.isEmpty() ? Lang.getString(R.string.NggramTranscriptEmpty) : text);
        }
      }

      @Override
      public void onError (String message) {
        UI.showToast(message, Toast.LENGTH_LONG);
      }
    });
    if (context.context().checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      context.context().requestCustomPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, (code, permissions, grantResults, grantCount) -> {
        if (grantCount == permissions.length) {
          start.run();
        } else {
          UI.showToast(R.string.NggramLocalSpeechMic, Toast.LENGTH_LONG);
        }
      });
    } else {
      start.run();
    }
  }

  /** The result arrives as a message content update; asking for the message again is simpler than listening. */
  private static void pollTranscription (ViewController<?> context, long chatId, long messageId, int attempt, @androidx.annotation.Nullable TdApi.File phoneFallback) {
    Tdlib tdlib = context.tdlib();
    if (attempt > 40 || context.isDestroyed()) {
      return;
    }
    tdlib.ui().postDelayed(() -> tdlib.send(new TdApi.GetMessage(chatId, messageId), (message, error) -> {
      TdApi.SpeechRecognitionResult result = message != null ? speechResultOf(message.content) : null;
      if (result instanceof TdApi.SpeechRecognitionResultText) {
        String text = ((TdApi.SpeechRecognitionResultText) result).text;
        tdlib.ui().post(() -> {
          if (!context.isDestroyed()) {
            showTranscription(context, text);
          }
        });
      } else if (result instanceof TdApi.SpeechRecognitionResultError) {
        TdApi.Error resultError = ((TdApi.SpeechRecognitionResultError) result).error;
        tdlib.ui().post(() -> {
          if (phoneFallback != null) {
            transcribeOnPhone(context, phoneFallback);
          } else {
            UI.showError(resultError);
          }
        });
      } else {
        pollTranscription(context, chatId, messageId, attempt + 1, phoneFallback);
      }
    }), 750);
  }

  private static void showTranscription (ViewController<?> context, String text) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E r5: the transcription in a surfaceContainerHigh card (as the Quote and AI sheets) with a tonal
      // "Copy", no Cancel row
      com.dpkydv.nggram.appearance.NggramR5SheetsInfo.showText(context, Lang.getString(R.string.NggramTranscribe), text,
        new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Action(Lang.getString(R.string.Copy), com.dpkydv.nggram.appearance.NggramR5SheetsInfo.ACTION_TONAL,
          () -> com.dpkydv.nggram.appearance.NggramR5SheetsInfo.copy(text)));
      return;
    }
    context.showOptions(text,
      new int[] {R.id.btn_copyText, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.Copy), Lang.getString(R.string.Cancel)},
      new int[] {ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL},
      new int[] {R.drawable.baseline_content_copy_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
        if (optionId == R.id.btn_copyText) {
          UI.copyText(text, R.string.CopiedText);
        }
        return true;
      });
  }

  /** Opens a private chat with the sender with a reply to their group message (as official Telegram does). */
  private static void replyPrivately (ViewController<?> context, TdApi.Message message) {
    Tdlib tdlib = context.tdlib();
    long userId = ((TdApi.MessageSenderUser) message.senderId).userId;
    tdlib.send(new TdApi.CreatePrivateChat(userId, false), (chat, error) -> {
      if (chat == null) {
        tdlib.ui().post(() -> UI.showError(error));
        return;
      }
      // Keep what was already typed in that chat.
      TdApi.DraftMessageContent content = chat.draftMessage != null && chat.draftMessage.content != null ?
        chat.draftMessage.content :
        new TdApi.DraftMessageContentText(new TdApi.FormattedText("", new TdApi.TextEntity[0]), null);
      TdApi.DraftMessage draft = new TdApi.DraftMessage(
        new TdApi.InputMessageReplyToExternalMessage(message.chatId, message.id, null, 0, ""),
        (int) (System.currentTimeMillis() / 1000L),
        content,
        0, null
      );
      tdlib.send(new TdApi.SetChatDraftMessage(chat.id, null, draft), (ok, draftError) -> tdlib.ui().post(() -> {
        if (!context.isDestroyed()) {
          tdlib.ui().openChat(context, chat.id, null);
        }
      }));
    });
  }

  private static void showEditHistory (ViewController<?> context, TGMessage msg) {
    Tdlib tdlib = msg.tdlib();
    TdApi.Message message = msg.getMessage();
    NggramHistory.instance().getEdits(tdlib.id(), message.chatId, message.id, edits -> {
      if (context.isDestroyed()) {
        return;
      }
      if (edits.isEmpty()) {
        UI.showToast(R.string.NggramEditHistoryEmpty, Toast.LENGTH_SHORT);
        return;
      }
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        showEditHistoryM3(context, msg, message, edits);
        return;
      }
      StringBuilder b = new StringBuilder();
      for (int i = edits.size() - 1; i >= 0; i--) {
        NggramHistory.Edit edit = edits.get(i);
        if (b.length() > 0) {
          b.append("\n\n");
        }
        b.append(Lang.timeOrDateShort(edit.editDate, TimeUnit.SECONDS)).append(":\n").append(edit.oldText);
      }
      String text = b.toString();
      context.showOptions(Lang.getString(R.string.NggramEditHistory) + "\n\n" + text,
        new int[] {R.id.btn_copyText, R.id.btn_cancel},
        new String[] {Lang.getString(R.string.Copy), Lang.getString(R.string.Cancel)},
        new int[] {ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL},
        new int[] {R.drawable.baseline_content_copy_24, R.drawable.baseline_cancel_24}, (itemView, optionId) -> {
          if (optionId == R.id.btn_copyText) {
            UI.copyText(text, R.string.CopiedText);
          }
          return true;
        });
    });
  }

  /**
   * NGgram M3E r5: the edit history sheet, titled "Edit history": every version as a segmented tile, newest first, its
   * time in labelMedium over its text in bodyLarge, the current one marked "Current"; tapping a version copies it.
   * A tonal "Copy" copies the whole history.
   */
  private static void showEditHistoryM3 (ViewController<?> context, TGMessage msg, TdApi.Message message, List<NggramHistory.Edit> edits) {
    java.util.List<com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row> rows = new ArrayList<>(edits.size() + 1);
    StringBuilder all = new StringBuilder();
    TdApi.FormattedText current = tgx.td.Td.textOrCaption(message.content);
    final int lastEdit = edits.get(edits.size() - 1).editDate;
    if (current != null && !me.vkryl.core.StringUtils.isEmpty(current.text)) {
      int currentDate = msg.getEditDate() != 0 ? msg.getEditDate() : lastEdit;
      String time = Lang.timeOrDateShort(currentDate, TimeUnit.SECONDS);
      rows.add(new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row(current.text, time)
        .supportingFirst()
        .badge(Lang.getString(R.string.NggramR5SheetsCurrent))
        .maxLines(0)
        .copy(current.text));
      all.append(time).append(":\n").append(current.text);
    }
    // a version was written at the edit before it (the message's own date for the first one)
    for (int i = edits.size() - 1; i >= 0; i--) {
      NggramHistory.Edit edit = edits.get(i);
      int writtenAt = i > 0 ? edits.get(i - 1).editDate : message.date;
      String time = Lang.timeOrDateShort(writtenAt != 0 ? writtenAt : edit.editDate, TimeUnit.SECONDS);
      rows.add(new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Row(edit.oldText != null ? edit.oldText : "", time)
        .supportingFirst()
        .maxLines(0)
        .copy(edit.oldText));
      if (all.length() > 0) {
        all.append("\n\n");
      }
      all.append(time).append(":\n").append(edit.oldText);
    }
    final String allText = all.toString();
    com.dpkydv.nggram.appearance.NggramR5SheetsInfo.show(context, Lang.getString(R.string.NggramR5SheetsEditHistory), rows,
      new com.dpkydv.nggram.appearance.NggramR5SheetsInfo.Action(Lang.getString(R.string.Copy), com.dpkydv.nggram.appearance.NggramR5SheetsInfo.ACTION_TONAL,
        () -> com.dpkydv.nggram.appearance.NggramR5SheetsInfo.copy(allText)));
  }

  // Chat actions

  /** Channels: Telegram has no Clear history there; admins who may delete posts can delete them all. */
  public static boolean canDeleteAllPosts (Tdlib tdlib, long chatId) {
    return tdlib.isChannel(chatId) && tdlib.canDeleteMessages(chatId);
  }

  /** Deletes every post of the channel, for everyone, 100 at a time, after a warning. */
  public static void confirmDeleteAllPosts (ViewController<?> context, long chatId) {
    Tdlib tdlib = context.tdlib();
    context.showOptions(Lang.getString(R.string.NggramDeleteAllPostsConfirm, tdlib.chatTitle(chatId)),
      new int[] {R.id.btn_nggramDeleteAllPosts, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.NggramDeleteAllPosts), Lang.getString(R.string.Cancel)},
      new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL},
      new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
        if (id == R.id.btn_nggramDeleteAllPosts) {
          UI.showToast(R.string.NggramDeletingAllPosts, Toast.LENGTH_SHORT);
          deleteAllPosts(tdlib, chatId, 0, 0);
        }
        return true;
      });
  }

  private static void deleteAllPosts (Tdlib tdlib, long chatId, long fromMessageId, int deletedSoFar) {
    tdlib.send(new TdApi.GetChatHistory(chatId, fromMessageId, 0, 100, false), (history, error) -> {
      if (error != null || history == null || history.messages.length == 0) {
        tdlib.ui().post(() -> UI.showToast(Lang.getString(R.string.NggramDeletedAllPosts, deletedSoFar), Toast.LENGTH_SHORT));
        return;
      }
      long[] messageIds = new long[history.messages.length];
      long oldest = fromMessageId;
      for (int i = 0; i < messageIds.length; i++) {
        messageIds[i] = history.messages[i].id;
        oldest = history.messages[i].id;
      }
      tdlib.deleteMessages(chatId, messageIds, true);
      if (oldest == fromMessageId) {
        tdlib.ui().post(() -> UI.showToast(Lang.getString(R.string.NggramDeletedAllPosts, deletedSoFar + messageIds.length), Toast.LENGTH_SHORT));
        return;
      }
      final long next = oldest;
      // A moment between batches, so Telegram doesn't slow the account down
      tdlib.ui().postDelayed(() -> deleteAllPosts(tdlib, chatId, next, deletedSoFar + messageIds.length), 400);
    });
  }

  public static boolean canDeleteMyMessages (Tdlib tdlib, long chatId) {
    return ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId);
  }

  /** Deletes every message of yours in the chat, for everyone (AyuGram / NagramX "Delete my messages"). */
  public static void confirmDeleteMyMessages (ViewController<?> context, long chatId) {
    Tdlib tdlib = context.tdlib();
    context.showOptions(Lang.getString(R.string.NggramDeleteMyMessagesConfirm, tdlib.chatTitle(chatId)),
      new int[] {R.id.btn_nggramDeleteMyMessages, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.NggramDeleteMyMessages), Lang.getString(R.string.Cancel)},
      new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL},
      new int[] {R.drawable.baseline_delete_forever_24, R.drawable.baseline_cancel_24}, (itemView, id) -> {
        if (id == R.id.btn_nggramDeleteMyMessages) {
          UI.showToast(R.string.NggramDeletingMyMessages, Toast.LENGTH_SHORT);
          deleteMyMessages(tdlib, chatId, 0, 0);
        }
        return true;
      });
  }

  private static void deleteMyMessages (Tdlib tdlib, long chatId, long fromMessageId, int deletedSoFar) {
    tdlib.send(new TdApi.SearchChatMessages(chatId, null, "", tdlib.mySender(), fromMessageId, 0, 100, null), (found, error) -> {
      if (error != null || found == null || found.messages.length == 0) {
        tdlib.ui().post(() -> UI.showToast(Lang.getString(R.string.NggramDeletedMyMessages, deletedSoFar), Toast.LENGTH_SHORT));
        return;
      }
      List<Long> ids = new ArrayList<>(found.messages.length);
      long oldest = 0;
      for (TdApi.Message message : found.messages) {
        ids.add(message.id);
        oldest = message.id;
      }
      long[] messageIds = new long[ids.size()];
      for (int i = 0; i < messageIds.length; i++) {
        messageIds[i] = ids.get(i);
      }
      tdlib.deleteMessages(chatId, messageIds, true);
      long next = found.nextFromMessageId != 0 ? found.nextFromMessageId : oldest;
      if (next == fromMessageId) {
        tdlib.ui().post(() -> UI.showToast(Lang.getString(R.string.NggramDeletedMyMessages, deletedSoFar + messageIds.length), Toast.LENGTH_SHORT));
        return;
      }
      deleteMyMessages(tdlib, chatId, next, deletedSoFar + messageIds.length);
    });
  }
}
