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
package com.dpkydv.nggram.export;

import android.Manifest;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.dpkydv.nggram.NggramSettings;
import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramR5SheetsInfo;
import com.dpkydv.nggram.appearance.NggramR6B3Shell;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.ui.MessagesController;
import org.thunderdog.challegram.unsorted.AppContext;
import org.thunderdog.challegram.util.Permissions;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import tgx.td.ChatId;

/**
 * Chat ⋮ → Export chat, like Telegram Desktop: the history as messages*.html and result.json in Desktop's format, in
 * one .zip in Download/NGgram, then the share sheet. This is the UI side: the menu gate, the confirm, the permissions
 * (storage below Android 10, notifications on 13+), starting the foreground service ({@link NggramChatExportService}),
 * the in-chat progress bar (Expressive) or a toast, the status sheet with Cancel while it runs, and the result (share
 * sheet and snackbar when NGgram is in front, a notification otherwise). The work itself is {@link ExportJob}; one
 * export runs at a time, in any account.
 */
public final class NggramExport {
  private NggramExport () { }

  /**
   * Whether to offer the export for {@code chat}. Protected chats are refused, as Desktop does, unless NGgram's
   * Privacy → Allow saving is on (then their media goes into the .zip too, {@link ExportOptions#saveProtected});
   * secret chats are local-only history. An empty or not yet loaded chat still passes (its last message can be
   * unknown): the export then writes Desktop's "No exported messages".
   */
  public static boolean canOffer (@Nullable Tdlib tdlib, @Nullable TdApi.Chat chat) {
    return chat != null && !ChatId.isSecret(chat.id) && (!chat.hasProtectedContent || NggramSettings.instance().saveProtected());
  }

  /**
   * The menu action. While an export runs (this chat's or another's: one at a time) it shows how far it is, with
   * Cancel export. Otherwise Desktop's options (media, size limit, dates), then the export. {@code topic}: the topic
   * the chat is open in (a forum, Saved Messages or direct messages topic), which the options offer to export alone.
   */
  @UiThread
  public static void prompt (ViewController<?> c, long chatId, @Nullable TdApi.MessageTopic topic) {
    final Tdlib tdlib = c.tdlib();
    final TdApi.Chat chat = tdlib.chat(chatId);
    if (chat == null || ChatId.isSecret(chatId)) {
      return;
    }
    if (chat.hasProtectedContent && !NggramSettings.instance().saveProtected()) {
      NggramR6B3Shell.snackbar(Lang.getString(R.string.NggramExportProtected), true);
      return;
    }
    final ExportJob running = ExportJob.current();
    if (running != null) {
      track(running); // the bar comes back here if it went with a recreated activity
      showStatus(c, running, running.accountId == tdlib.id() && running.chatId == chatId);
      return;
    }
    cleanupStale();
    final String title = tdlib.chatTitle(chatId);
    ExportOptionsSheet.show(c, chatId, topic, options -> start(c, options, title));
  }

  /**
   * Android 9 and older write to the public Download/NGgram only with the storage permission (else to the app's own
   * folder). Android 13+ asks for notifications first: progress and result are notifications, and the export runs
   * without them too. The helpers call back only when they ask: granted already (or not needed) goes on at once.
   */
  private static void start (ViewController<?> c, ExportOptions options, String title) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      if (!c.context().permissions().requestWriteExternalStorage(Permissions.WriteType.DOWNLOADS, granted -> begin(c, options, title, granted))) {
        begin(c, options, title, true);
      }
      return;
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationManagerCompat.from(c.context()).areNotificationsEnabled()) {
      if (c.context().permissions().requestPostNotifications(granted -> begin(c, options, title, true))) {
        return;
      }
    }
    begin(c, options, title, true);
  }

  private static void begin (ViewController<?> c, ExportOptions options, String title, boolean publicDownloads) {
    final Tdlib tdlib = c.tdlib();
    final ExportJob job = ExportJob.start(tdlib, options, publicDownloads, title, LISTENER);
    if (job == null) {
      NggramR6B3Shell.snackbar(Lang.getString(R.string.NggramExportBusy), false);
      return;
    }
    hiddenJobId = null;
    unseenResult = null; // an older result: the user is here and starts a new one
    if (!NggramChatExportService.start(AppContext.get(), job)) {
      job.onForegroundChanged(ExportJob.FOREGROUND_REFUSED); // the tick tells the user to keep NGgram open
    } else if (!NggramExpressive.isEnabled()) {
      UI.showToast(R.string.NggramExportStarted, Toast.LENGTH_SHORT); // no bar without Expressive design
    } else if (chatOnScreen(job) == null) {
      // Started from a profile, a topic's options or Saved Messages' topics: no bar here. Posted, so it shows once the
      // options sheet has closed (a snackbar shown now would go with the sheet)
      UI.post(() -> NggramR6B3Shell.snackbar(Lang.getString(R.string.NggramExportStarted), false));
    }
    track(job);
  }

  /**
   * Removes what an export killed with the app left behind (never the running one's), and its progress notification
   * when the service had been refused (a plain notification outlives the process). Off the main thread.
   */
  private static void cleanupStale () {
    final Context context = AppContext.get();
    Background.instance().post(() -> {
      ExportOutput.cleanupStale(context);
      if (ExportJob.current() == null) {
        ExportNotifications.cancelProgress(context);
      }
    });
  }

  private static boolean launchCleaned;

  /**
   * MainActivity's first onCreate in a process: what an export killed with the app left (the pending .zip, a temp
   * folder whose JSON spool can be hundreds of MB, a plain progress notification) goes now, not on the next ⋮ →
   * Export chat. Safe for the same reason as {@link #prompt}'s call: the key and the running job are read together.
   */
  @UiThread
  public static void onAppLaunch () {
    if (!launchCleaned) {
      launchCleaned = true;
      if (ExportJob.current() == null) {
        cleanupStale();
      }
      deleteOldExports();
    }
  }

  /**
   * The export this one replaced kept a copy of every exported chat in filesDir/nggram_exports and never deleted it
   * (critique #22). Nothing writes or shares from there any more, so the folder goes on the first launch after the
   * update; later launches only find it gone. Below Android 10 that copy was the only one (the old export saved to
   * Download on 10+ only), so its files move out first, where a new export's .zip goes: Download/NGgram with the
   * storage permission, else the app's own Download/NGgram. If one can't be moved the folder stays, for the next launch.
   */
  private static void deleteOldExports () {
    final Context context = AppContext.get();
    Background.instance().post(() -> {
      final File dir = new File(context.getFilesDir(), "nggram_exports");
      if (!dir.exists()) {
        return;
      }
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !moveOldExports(context, dir)) {
        return;
      }
      ExportJob.deleteRecursively(dir);
    });
  }

  /** Copies each old export out of {@code dir} (another volume: no rename) and deletes it once its copy is whole. */
  @SuppressWarnings("deprecation")
  private static boolean moveOldExports (Context context, File dir) {
    final File[] files = dir.listFiles();
    if (files == null || files.length == 0) {
      return true;
    }
    File target = null;
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
      final File downloads = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), ExportOutput.FOLDER);
      if (downloads.isDirectory() || downloads.mkdirs()) {
        target = downloads;
      }
    }
    if (target == null) {
      final File base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
      final File own = base != null ? new File(base, ExportOutput.FOLDER) : null;
      if (own == null || (!own.isDirectory() && !own.mkdirs())) {
        return false; // no external storage now: kept
      }
      target = own;
    }
    for (File file : files) {
      if (!file.isFile()) {
        continue; // the old export wrote only files
      }
      if (!copyFile(file, ExportOutput.uniqueFile(target, file.getName()))) {
        return false; // kept, with the rest
      }
      //noinspection ResultOfMethodCallIgnored
      file.delete();
    }
    return true;
  }

  private static boolean copyFile (File from, File to) {
    try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
      final byte[] buffer = new byte[64 * 1024];
      int read;
      while ((read = in.read(buffer)) != -1) {
        out.write(buffer, 0, read);
      }
    } catch (IOException e) {
      Log.w("NGgram export: cannot move an old export", e);
      //noinspection ResultOfMethodCallIgnored
      to.delete();
      return false;
    }
    if (to.length() != from.length()) {
      //noinspection ResultOfMethodCallIgnored
      to.delete();
      return false;
    }
    //noinspection ResultOfMethodCallIgnored
    to.setLastModified(from.lastModified());
    return true;
  }

  // The status sheet

  /**
   * ⋮ → Export chat while an export runs: how far it is, Cancel export (which asks), and for the exported chat Hide /
   * Show progress for its bar. Without Expressive design: Telegram X's options with the same text, as the confirm.
   */
  private static void showStatus (ViewController<?> c, ExportJob job, boolean thisChat) {
    final ExportProgress progress = job.progress();
    final String title = Lang.getString(R.string.NggramExportRunning, job.title());
    final String info = job.isBackgroundRefused() ? Lang.getString(R.string.NggramExportKeepOpen) :
      thisChat ? Lang.getString(R.string.NggramExportStatusInfo) :
      Lang.getString(R.string.NggramExportOneAtATime);
    if (!NggramExpressive.isEnabled()) {
      confirmCancel(c, job, title + "\n" + progress.text() + "\n\n" + info + "\n\n" + Lang.getString(R.string.NggramExportCancelConfirm, job.title()));
      return;
    }
    final List<NggramR5SheetsInfo.Row> rows = new ArrayList<>(1);
    rows.add(new NggramR5SheetsInfo.Row(progress.text(), info));
    final NggramR5SheetsInfo.Action cancel = new NggramR5SheetsInfo.Action(Lang.getString(R.string.NggramExportCancelExport), NggramR5SheetsInfo.ACTION_TEXT,
      () -> confirmCancel(c, job, null)).atStart();
    final NggramR5SheetsInfo.Action second;
    if (thisChat) {
      final boolean hidden = job.id.equals(hiddenJobId);
      second = new NggramR5SheetsInfo.Action(Lang.getString(hidden ? R.string.NggramExportShowProgress : R.string.NggramExportHideProgress), NggramR5SheetsInfo.ACTION_FILLED, () -> {
        hiddenJobId = hidden ? null : job.id; // sticky for this export: the bar stays away until it ends or is shown again
        tickNow();
      });
    } else {
      second = new NggramR5SheetsInfo.Action(Lang.getString(R.string.OK), NggramR5SheetsInfo.ACTION_FILLED, null);
    }
    NggramR5SheetsInfo.show(c, title, rows, cancel, second);
  }

  /** Cancelling throws away the work so far, so it asks first. {@code info} null: the usual question. */
  private static void confirmCancel (@Nullable ViewController<?> from, ExportJob job, @Nullable String info) {
    final ViewController<?> c = from != null && !from.isDestroyed() ? from : UI.getCurrentStackItem();
    if (c == null || c.isDestroyed() || job.phase() >= ExportJob.PHASE_DONE) {
      return;
    }
    c.nggramShowConfirm(info != null ? info : Lang.getString(R.string.NggramExportCancelConfirm, job.title()), Lang.getString(R.string.NggramExportCancelExport), null,
      new int[] {R.id.btn_done, R.id.btn_cancel},
      new String[] {Lang.getString(R.string.NggramExportCancelExport), Lang.getString(R.string.NggramExportKeepGoing)},
      new int[] {ViewController.OptionColor.RED, ViewController.OptionColor.NORMAL},
      new int[] {R.drawable.baseline_cancel_24, R.drawable.baseline_file_download_24},
      (itemView, id) -> {
        if (id == R.id.btn_done) {
          job.cancel();
        }
        return true;
      });
  }

  // The in-chat progress bar (main thread). A tick follows the running export: the bar shows while its chat is the
  // chat on screen (it comes back after the activity is recreated or the chat is opened again, a new controller),
  // floats above that chat's message box, and goes when the chat is left (the notification stays). Hide is sticky.

  private static final long TICK_MS = 250, TICK_BACKGROUND_MS = 1000;
  private static final Handler HANDLER = new Handler(Looper.getMainLooper());
  private static final Runnable TICK = NggramExport::tick;

  @Nullable
  private static ExportJob trackedJob;
  @Nullable
  private static String hiddenJobId, refusalShownJobId;
  @Nullable
  private static NggramR6B3Shell.ProgressBar bar;
  @Nullable
  private static WeakReference<MessagesController> barChat;

  private static void track (ExportJob job) {
    if (trackedJob != job) {
      trackedJob = job;
      tickNow();
    } else if (bar == null || !ViewCompat.isAttachedToWindow(bar)) {
      tickNow();
    }
  }

  private static void tickNow () {
    HANDLER.removeCallbacks(TICK);
    tick();
  }

  private static void tick () {
    final ExportJob job = trackedJob;
    if (job == null || job.phase() >= ExportJob.PHASE_DONE || job != ExportJob.current()) {
      dismissBar();
      return;
    }
    updateBar(job); // first: a snackbar takes its place when it shows, above the bar
    if (job.isBackgroundRefused() && !job.id.equals(refusalShownJobId)) {
      // No foreground service: in the background the process is frozen, so the export needs NGgram open
      refusalShownJobId = job.id;
      NggramR6B3Shell.snackbar(Lang.getString(R.string.NggramExportKeepOpen), true);
    }
    HANDLER.postDelayed(TICK, UI.isResumed() ? TICK_MS : TICK_BACKGROUND_MS);
  }

  /** The chat on screen when it is the exported one (a preview or a closing chat does not count), else null. */
  @Nullable
  private static MessagesController chatOnScreen (ExportJob job) {
    final ViewController<?> top = UI.getCurrentStackItem();
    if (!(top instanceof MessagesController)) {
      return null;
    }
    final MessagesController c = (MessagesController) top;
    if (c.isDestroyed() || !c.isFocused() || c.isInForceTouchMode() || c.tdlib() == null ||
      c.tdlib().id() != job.accountId || c.getChatId() != job.chatId) {
      return null;
    }
    if (c.context().areInlineResultsVisible()) {
      return null; // @mention, hashtag, command and inline bot suggestions open right above the box: the bar steps aside
    }
    return c;
  }

  private static void updateBar (ExportJob job) {
    final MessagesController chat = !NggramExpressive.isEnabled() || job.id.equals(hiddenJobId) ? null : chatOnScreen(job);
    if (chat == null) {
      dismissBar();
      return;
    }
    NggramR6B3Shell.ProgressBar shown = bar;
    final WeakReference<MessagesController> shownChat = barChat;
    if (shown != null && (!ViewCompat.isAttachedToWindow(shown) || shownChat == null || shownChat.get() != chat)) {
      dismissBar(); // its activity was recreated, or the chat was opened again
      shown = null;
    }
    final ExportProgress progress = job.progress();
    if (shown == null) {
      if (!UI.isResumed()) {
        return;
      }
      shown = NggramR6B3Shell.ProgressBar.show(progress.text(), Lang.getString(R.string.Cancel), () -> confirmCancel(null, job, null));
      if (shown == null) {
        return; // Expressive design is off: the notification only
      }
      final WeakReference<MessagesController> ref = new WeakReference<>(chat);
      shown.setBottomAnchor(() -> {
        final MessagesController c = ref.get();
        return c != null ? c.nggramBottomControlsTop() : -1;
      });
      shown.setHorizontalAnchor(chat.getValue()); // the chat's pane, not the whole window (two panes)
      bar = shown;
      barChat = ref;
      chat.nggramSetBottomOverlayRoom(NggramR6B3Shell.ProgressBar.anchoredRoom()); // its floating buttons go above the bar
    }
    shown.setText(progress.text());
    shown.setProgress(progress.fraction);
  }

  private static void dismissBar () {
    final NggramR6B3Shell.ProgressBar shown = bar;
    final MessagesController shownChat = barChat != null ? barChat.get() : null;
    bar = null;
    barChat = null;
    if (shownChat != null) {
      shownChat.nggramSetBottomOverlayRoom(0);
    }
    if (shown != null) {
      shown.dismiss();
    }
  }

  private static final ExportJob.Listener LISTENER = new ExportJob.Listener() {
    @Override
    public void onProgress (ExportJob job, ExportProgress progress) {
      final NggramR6B3Shell.ProgressBar shown = bar;
      if (shown != null && trackedJob == job && ViewCompat.isAttachedToWindow(shown)) {
        shown.setText(progress.text());
        shown.setProgress(progress.fraction);
      }
    }

    @Override
    public void onFinished (ExportJob job) {
      if (trackedJob == job) {
        trackedJob = null;
        HANDLER.removeCallbacks(TICK);
        dismissBar();
      }
      if (job.id.equals(hiddenJobId)) {
        hiddenJobId = null;
      }
      // The service leaves the foreground and takes the progress notification with it; a plain one (service refused
      // or stopped by the time limit) goes here. The worker posts none after it ended.
      NggramChatExportService.onJobFinished();
      final Context context = AppContext.get();
      ExportNotifications.cancelProgress(context);
      final boolean inFront = UI.isResumed();
      switch (job.phase()) {
        case ExportJob.PHASE_DONE:
          if (inFront) {
            onDone(job);
          } else {
            ExportNotifications.showResult(context, job);
            keepIfUnseen(context, job);
          }
          break;
        case ExportJob.PHASE_PARTIAL: {
          // Only after hours in the background: the notification says it is partial even if NGgram is in front now
          ExportNotifications.showResult(context, job);
          final Uri uri = job.resultUri();
          if (inFront && uri != null) {
            NggramR6B3Shell.snackbar(Lang.getString(R.string.NggramExportPartial), true, Lang.getString(R.string.Share), () -> share(uri, job.realTitle()));
          } else if (!inFront) {
            keepIfUnseen(context, job);
          }
          break;
        }
        case ExportJob.PHASE_CANCELED:
          if (inFront) {
            NggramR6B3Shell.snackbar(Lang.getString(R.string.NggramExportCanceled), false);
          } else {
            ExportNotifications.showResult(context, job);
          }
          break;
        default: {
          if (inFront) {
            final String error = job.errorText();
            NggramR6B3Shell.snackbar(error != null ? error : Lang.getString(R.string.NggramExportFailed), true);
          } else {
            ExportNotifications.showResult(context, job);
            keepIfUnseen(context, job);
          }
          break;
        }
      }
    }
  };

  // A result no one saw: NGgram was not in front when the export ended and its notification can't show (notifications
  // are off, which the export allows), or the share sheet covered NGgram when it ended. It shows as a snackbar when
  // NGgram comes back, so hours of work don't end in silence with the .zip sitting unnoticed in Download/NGgram.

  @Nullable
  private static ExportJob unseenResult;
  private static boolean resumeListenerAdded;
  private static final UI.StateListener RESULT_ON_RESUME = state -> {
    if (state == UI.State.RESUMED && unseenResult != null) {
      HANDLER.post(NggramExport::showUnseenResult); // once the activity's resume is done
    }
  };

  private static void keepIfUnseen (Context context, ExportJob job) {
    if (!ExportNotifications.canShowResult(context)) {
      showOnResume(job);
    }
  }

  /** {@code job}'s result as a snackbar the next time NGgram comes to the front. */
  private static void showOnResume (ExportJob job) {
    unseenResult = job;
    if (!resumeListenerAdded) {
      resumeListenerAdded = true;
      UI.addStateListener(RESULT_ON_RESUME);
    }
  }

  private static void showUnseenResult () {
    final ExportJob job = unseenResult;
    if (job == null || !UI.isResumed()) {
      return;
    }
    unseenResult = null;
    if (job.phase() == ExportJob.PHASE_FAILED) {
      final String error = job.errorText();
      NggramR6B3Shell.snackbar(error != null ? error : Lang.getString(R.string.NggramExportFailedNamed, job.title()), true);
      return;
    }
    final Uri uri = job.resultUri();
    final String text = job.phase() == ExportJob.PHASE_PARTIAL ? Lang.getString(R.string.NggramExportPartial) :
      withNote(Lang.getString(R.string.NggramExportDone) + " · " + savedText(job), job);
    NggramR6B3Shell.snackbar(text, true, uri != null ? Lang.getString(R.string.Share) : null, uri != null ? () -> share(uri, job.realTitle()) : null);
  }

  private static String savedText (ExportJob job) {
    final String location = job.resultLocation();
    return location == null || ExportOutput.PUBLIC_LABEL.equals(location) ?
      Lang.getString(R.string.NggramExportSavedDownloads) :
      Lang.getString(R.string.NggramExportSavedIn, location);
  }

  /**
   * The share sheet (NGgram is in front: an activity can't be started from the background), then where it was saved.
   * Without a share sheet (no uri, or no app to take it) where it was saved shows at once.
   */
  private static void onDone (ExportJob job) {
    final Uri uri = job.resultUri();
    if (uri != null && share(uri, job.realTitle())) {
      // The share sheet covers NGgram now and a snackbar's time runs out under it: where the .zip is (and what it
      // lacks) shows once NGgram is back, with Share again
      showOnResume(job);
      return;
    }
    NggramR6B3Shell.snackbar(withNote(Lang.getString(R.string.NggramExportDone) + " · " + savedText(job), job), true);
  }

  /** {@code text} and what the .zip lacks (media left out for space, Android 6's zip limits, failed downloads). */
  private static String withNote (String text, ExportJob job) {
    final String note = job.resultNote();
    return note != null ? text + " · " + note : text;
  }

  /** The share sheet for the .zip, with read access granted to the app that is picked; also the done notification's Share. */
  @NonNull
  static Intent shareChooser (@NonNull Uri uri, @NonNull String title) {
    final String subject = Lang.getString(R.string.NggramExportShareSubject, title);
    final Intent send = new Intent(Intent.ACTION_SEND)
      .setType(ExportOutput.MIME)
      .putExtra(Intent.EXTRA_STREAM, uri)
      .putExtra(Intent.EXTRA_SUBJECT, subject);
    send.setClipData(ClipData.newRawUri(null, uri));
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    final Intent chooser = Intent.createChooser(send, Lang.getString(R.string.Share));
    chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    return chooser;
  }

  static boolean share (@NonNull Uri uri, @NonNull String title) {
    try {
      UI.startActivity(shareChooser(uri, title));
      return true;
    } catch (Throwable t) {
      return false;
    }
  }
}
