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
package com.dpkydv.nggram.wastickers;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;
import androidx.annotation.WorkerThread;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibException;
import org.thunderdog.challegram.telegram.TdlibFilesManager;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.unsorted.AppContext;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import me.vkryl.core.StringUtils;

/**
 * NGgram: Add to WhatsApp, from the sticker pack sheet's ⋮ (StickersListController): still (WebP) and animated (Lottie
 * .tgs, video .webm) stickers.
 * <ol>
 *   <li>Checks first, while the sheet is open: at least 3 stickers, and WhatsApp or WhatsApp Business installed; with
 *   both, the user picks one.</li>
 *   <li>The sheet closes and a progress dialog (Cancel, or back) shows while a worker thread fetches the set, downloads
 *   each sticker with a synchronous DownloadFile and converts it: still ones with {@link NggramWaStickerImages}, animated
 *   ones into animated WebP with {@link NggramWaStickerAnimator}. Stickers that fail to download or convert, and
 *   animated ones that can't be made to fit 500 KB, are left out and counted.</li>
 *   <li>WhatsApp wants a pack all still or all animated. A set with 3 or more of each becomes a still pack ("Title")
 *   and an animated one ("Title (animated)"); otherwise all of it goes in one pack, animated as soon as one sticker is
 *   (its still stickers then become two-frame animations that look the same), so no sticker is left out for its kind.</li>
 *   <li>Each kind is split into packs of up to 30 ("Title (1/N)", ids {@code tg_<setId>_<part>}, animated
 *   {@code tg_<setId>_a<part>}), each with a tray icon, and put in place for {@link NggramWaStickerProvider}
 *   ({@link NggramWaStickerStore#commit}).</li>
 *   <li>For each pack in turn WhatsApp's own Add sheet opens (ENABLE_STICKER_PACK with startActivityForResult, which
 *   WhatsApp needs to know the caller); one WhatsApp already has is skipped (it re-reads the pack for the new
 *   image_data_version). A validation error from WhatsApp is shown, a cancel asks whether to go on to the next part.</li>
 * </ol>
 * One export runs at a time.
 */
public final class NggramWaStickerExport {
  public static final String WHATSAPP = "com.whatsapp";
  public static final String WHATSAPP_BUSINESS = "com.whatsapp.w4b";

  // WhatsApp's intent (github.com/WhatsApp/stickers, Android sample)
  private static final String ACTION_ENABLE_STICKER_PACK = "com.whatsapp.intent.action.ENABLE_STICKER_PACK";
  private static final String EXTRA_STICKER_PACK_ID = "sticker_pack_id";
  private static final String EXTRA_STICKER_PACK_AUTHORITY = "sticker_pack_authority";
  private static final String EXTRA_STICKER_PACK_NAME = "sticker_pack_name";
  private static final String EXTRA_VALIDATION_ERROR = "validation_error";
  // Whether WhatsApp already has a pack: its provider <package>.provider.sticker_whitelist_check
  private static final String WHITELIST_PROVIDER = ".provider.sticker_whitelist_check";
  private static final String WHITELIST_PATH = "is_whitelisted";
  private static final String WHITELIST_RESULT = "result";

  /** The startActivityForResult code, next to Intents.ACTIVITY_RESULT_NGGRAM_PARTIAL_TAB (10051). */
  private static final int REQUEST_ADD_PACK = 10052;

  private static final long WAIT_SLICE_MS = 250;
  /** Connected time without TDLib's reply before a request is given up. */
  private static final long STALL_MS = 60_000L;
  /** The pause before WhatsApp's sheet for the next part, so the previous one has closed. */
  private static final long NEXT_PART_DELAY_MS = 350;

  /** The running export, main thread only. */
  private static @Nullable NggramWaStickerExport current;

  // Entry

  /** Whether the sticker pack sheet's ⋮ offers Add to WhatsApp: regular sticker sets, not masks or custom emoji. */
  public static boolean canOffer (@Nullable TdApi.StickerSetInfo info) {
    return info != null && info.stickerType != null && info.stickerType.getConstructor() == TdApi.StickerTypeRegular.CONSTRUCTOR;
  }

  /**
   * Add to WhatsApp pressed. {@code loadedStickers}: the sheet's stickers when they've loaded (for the checks before
   * anything starts); {@code hideSheet} closes the sticker pack sheet, so the progress dialog under it shows.
   */
  @UiThread
  public static void start (@NonNull ViewController<?> c, @NonNull TdApi.StickerSetInfo info, @Nullable TdApi.Sticker[] loadedStickers, @NonNull Runnable hideSheet) {
    if (!canOffer(info)) {
      return;
    }
    endLostExport();
    if (current != null) {
      UI.showToast(R.string.NggramWaBusy, Toast.LENGTH_SHORT);
      return;
    }
    if (loadedStickers != null && loadedStickers.length < NggramWaStickerStore.MIN_STICKERS) {
      c.openAlert(R.string.NggramWaAddToWhatsApp, Lang.getString(R.string.NggramWaTooFew, loadedStickers.length));
      return;
    }
    final Context context = c.context();
    final boolean consumer = isInstalled(context, WHATSAPP);
    final boolean business = isInstalled(context, WHATSAPP_BUSINESS);
    if (!consumer && !business) {
      c.openAlert(R.string.NggramWaAddToWhatsApp, Lang.getString(R.string.NggramWaNotInstalled));
      return;
    }
    if (consumer && business) {
      c.showOptions(
        Lang.getString(R.string.NggramWaChooseApp),
        new int[] {R.id.btn_nggramWhatsApp, R.id.btn_nggramWhatsAppBusiness},
        new String[] {Lang.getString(R.string.NggramWaWhatsApp), Lang.getString(R.string.NggramWaWhatsAppBusiness)},
        new int[] {ViewController.OptionColor.NORMAL, ViewController.OptionColor.NORMAL},
        new int[] {R.drawable.baseline_chat_bubble_24, R.drawable.baseline_work_24},
        (itemView, id) -> {
          if (id == R.id.btn_nggramWhatsApp) {
            askName(c, info, WHATSAPP, hideSheet);
          } else if (id == R.id.btn_nggramWhatsAppBusiness) {
            askName(c, info, WHATSAPP_BUSINESS, hideSheet);
          }
          return true;
        }
      );
    } else {
      askName(c, info, consumer ? WHATSAPP : WHATSAPP_BUSINESS, hideSheet);
    }
  }

  /**
   * The pack's name and publisher as WhatsApp shows them, the user's to choose: the Telegram pack's title and its
   * t.me link to start with (both fields in one dialog). An empty name keeps the dialog; an empty publisher is the link.
   */
  @UiThread
  private static void askName (@NonNull ViewController<?> c, @NonNull TdApi.StickerSetInfo info, String targetPackage, @NonNull Runnable hideSheet) {
    final String defaultName = StringUtils.isEmpty(info.title) ? info.name : info.title;
    final String defaultPublisher = clip(c.tdlib().tMeStickerSetUrl(info.name).replaceFirst("^https?://", ""));
    final org.thunderdog.challegram.widget.MaterialEditTextGroup[] publisherField = new org.thunderdog.challegram.widget.MaterialEditTextGroup[1];
    c.openInputAlert(Lang.getString(R.string.NggramWaNameTitle), Lang.getString(R.string.NggramWaNameHint), R.string.NggramWaAddToWhatsApp, R.string.Cancel, defaultName, null, (inputView, result) -> {
      final String name = result != null ? result.trim() : "";
      if (name.isEmpty()) {
        return false; // a pack needs a name
      }
      final String publisher = publisherField[0] != null ? publisherField[0].getText().toString().trim() : "";
      begin(c.tdlib(), info, targetPackage, hideSheet, clip(name), publisher.isEmpty() ? defaultPublisher : clip(publisher));
      return true;
    }, true, layout -> {
      final org.thunderdog.challegram.widget.MaterialEditTextGroup field = new org.thunderdog.challegram.widget.MaterialEditTextGroup(c.context(), c.tdlib());
      field.setHint(Lang.getString(R.string.NggramWaPublisherHint));
      field.setText(defaultPublisher);
      final android.widget.LinearLayout.LayoutParams params = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
      params.topMargin = org.thunderdog.challegram.tool.Screen.dp(8f);
      layout.addView(field, params);
      publisherField[0] = field;
    }, null);
  }

  private static final int KIND_UNKNOWN = 0, KIND_STILL = 1, KIND_LOTTIE = 2, KIND_VIDEO = 3;

  private static int kindOf (@Nullable TdApi.Sticker sticker) {
    if (sticker == null || sticker.format == null) {
      return KIND_UNKNOWN;
    }
    switch (sticker.format.getConstructor()) {
      case TdApi.StickerFormatWebp.CONSTRUCTOR:
        return KIND_STILL;
      case TdApi.StickerFormatTgs.CONSTRUCTOR:
        return KIND_LOTTIE;
      case TdApi.StickerFormatWebm.CONSTRUCTOR:
        return KIND_VIDEO;
    }
    return KIND_UNKNOWN;
  }

  /**
   * How the stickers go into packs, by kind: a still group and an animated group when each has at least 3; otherwise
   * one group, animated when there is any animated sticker (still ones are made two-frame animations).
   */
  private static boolean splitByKind (int still, int animated) {
    return still >= NggramWaStickerStore.MIN_STICKERS && animated >= NggramWaStickerStore.MIN_STICKERS;
  }

  private static int partsFor (int count) {
    return (count + NggramWaStickerStore.MAX_STICKERS - 1) / NggramWaStickerStore.MAX_STICKERS;
  }

  /** The packs {@code still} still and {@code animated} animated stickers make. */
  private static int countPacks (int still, int animated) {
    return splitByKind(still, animated) ? partsFor(still) + partsFor(animated) : partsFor(still + animated);
  }

  private static boolean isInstalled (Context context, String packageName) {
    try {
      ApplicationInfo info = context.getPackageManager().getApplicationInfo(packageName, 0);
      return info.enabled;
    } catch (PackageManager.NameNotFoundException e) {
      return false;
    } catch (Throwable t) {
      Log.w("NGgram WhatsApp stickers: cannot check %s", t, packageName);
      return false;
    }
  }

  /** Whether WhatsApp ({@code packageName}) already has the pack, through its whitelist check provider. */
  @WorkerThread
  private static boolean isAddedTo (Context context, String packageName, String identifier) {
    try {
      final String authority = packageName + WHITELIST_PROVIDER;
      ProviderInfo provider = context.getPackageManager().resolveContentProvider(authority, PackageManager.GET_META_DATA);
      if (provider == null) {
        return false; // an older WhatsApp
      }
      Uri uri = new Uri.Builder()
        .scheme(ContentResolver.SCHEME_CONTENT)
        .authority(authority)
        .appendPath(WHITELIST_PATH)
        .appendQueryParameter("authority", NggramWaStickerStore.authority(context))
        .appendQueryParameter("identifier", identifier)
        .build();
      try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
        if (cursor != null && cursor.moveToFirst()) {
          int column = cursor.getColumnIndex(WHITELIST_RESULT);
          return column >= 0 && cursor.getInt(column) == 1;
        }
      }
    } catch (Throwable t) {
      Log.w("NGgram WhatsApp stickers: whitelist check failed", t);
    }
    return false;
  }

  /**
   * The user can tap Add to WhatsApp again while an export is at the WhatsApp step ({@code packs} set: the worker is
   * done) only when its WhatsApp result or next-part dialog was lost with a recreated activity (the result handler
   * belongs to the activity instance): that export is over, so it ends instead of blocking every later one. A late
   * result from it is ignored ({@code current != this}). Still preparing: busy, as before.
   */
  @UiThread
  private static void endLostExport () {
    if (current != null && current.packs != null) {
      current.end();
    }
  }

  @UiThread
  private static void begin (Tdlib tdlib, TdApi.StickerSetInfo info, String targetPackage, Runnable hideSheet, String customName, String customPublisher) {
    endLostExport();
    if (current != null) {
      UI.showToast(R.string.NggramWaBusy, Toast.LENGTH_SHORT);
      return;
    }
    NggramWaStickerExport export = new NggramWaStickerExport(tdlib, info, targetPackage, customName, customPublisher);
    current = export;
    hideSheet.run();
    export.showProgress(Lang.getString(R.string.NggramWaPreparing));
    new Thread(export::work, "NGgram WhatsApp stickers").start();
  }

  // The export

  private static final class Canceled extends RuntimeException { }

  private static final class Failure extends Exception {
    Failure (String message) {
      super(message);
    }
  }

  private static final class Converted {
    /** The sticker's place in the set, which the packs keep. */
    final int index;
    final String file;
    final String[] emojis;
    /** An animated WebP; else a still one. */
    final boolean animated;
    /** An animated sticker's tray icon (96x96 PNG of its fullest frame) in the staging folder, or null. */
    final @Nullable String trayFile;
    /** The still WebP a tray icon can be made from (a still sticker's own file, or what an animated copy was made of). */
    final @Nullable String stillFile;

    Converted (int index, String file, String[] emojis, boolean animated, @Nullable String trayFile, @Nullable String stillFile) {
      this.index = index;
      this.file = file;
      this.emojis = emojis;
      this.animated = animated;
      this.trayFile = trayFile;
      this.stillFile = stillFile;
    }
  }

  /** Stickers that go in packs of one kind. */
  private static final class Group {
    final List<Converted> stickers;
    final boolean animated;

    Group (List<Converted> stickers, boolean animated) {
      this.stickers = stickers;
      this.animated = animated;
    }
  }

  private final Tdlib tdlib;
  private final long setId;
  private final String targetPackage;
  private volatile boolean canceled;

  // Main thread
  private boolean preparing = true;
  private @Nullable BaseActivity progressActivity;
  private final BaseActivity.ProgressPopupListener progressListener = this::cancel;
  private List<NggramWaStickerStore.Pack> packs;
  private boolean[] alreadyAdded;
  private int index, added, skipped;
  private int failedStickers, tooBigStickers;
  private boolean waitingForResume;
  /** Held here: UI keeps its state listeners weakly. */
  private final UI.StateListener resumeListener = this::onUiStateChanged;

  /** The pack's name and publisher the user chose (askName); null: the Telegram pack's. */
  @Nullable private final String customName, customPublisher;

  private NggramWaStickerExport (Tdlib tdlib, TdApi.StickerSetInfo info, String targetPackage, @Nullable String customName, @Nullable String customPublisher) {
    this.tdlib = tdlib;
    this.setId = info.id;
    this.targetPackage = targetPackage;
    this.customName = customName;
    this.customPublisher = customPublisher;
  }

  /** NGgram came back while a pack waits for WhatsApp's sheet; the listener goes after UI's loop over listeners. */
  private void onUiStateChanged (int newState) {
    if (newState == UI.State.RESUMED && waitingForResume) {
      waitingForResume = false;
      UI.post(() -> {
        UI.removeStateListener(resumeListener);
        launchNext();
      });
    }
  }

  // Progress (main thread)

  @UiThread
  private void showProgress (String text) {
    if (canceled || !preparing) {
      return;
    }
    BaseActivity activity = progressActivity != null ? progressActivity : UI.getUiContext();
    if (activity == null || activity.isFinishing()) {
      return;
    }
    progressActivity = activity;
    activity.showProgress(text, progressListener); // shown already: only the text changes
  }

  @UiThread
  private void hideProgress () {
    preparing = false;
    if (progressActivity != null) {
      progressActivity.hideProgress(false);
      progressActivity = null;
    }
  }

  /** The progress dialog's Cancel or back: the worker stops at its next step and removes what it made. */
  @UiThread
  private void cancel () {
    canceled = true;
    preparing = false;
    progressActivity = null;
  }

  private void postProgress (int done, int total, int stillCount, int animatedCount) {
    // One short second line at most: Telegram X's progress dialog shows 2 lines, the M3E one 3
    StringBuilder b = new StringBuilder(Lang.getString(R.string.NggramWaPreparingCount, done, total));
    final int packs = countPacks(stillCount, animatedCount);
    if (splitByKind(stillCount, animatedCount)) {
      b.append('\n').append(Lang.getString(R.string.NggramWaPreparingKinds, packs));
    } else if (packs > 1) {
      b.append('\n').append(Lang.getString(R.string.NggramWaPreparingParts, packs));
    } else if (animatedCount > 0) {
      b.append('\n').append(Lang.getString(R.string.NggramWaPreparingAnimated));
    }
    final String text = b.toString();
    UI.post(() -> showProgress(text));
  }

  // Worker thread

  private void checkCanceled () {
    if (canceled) {
      throw new Canceled();
    }
  }

  /** A blocking TDLib request, waited for in slices that notice a cancel; offline time doesn't count. */
  @NonNull
  @WorkerThread
  @SuppressWarnings("unchecked")
  private <T extends TdApi.Object> T call (TdApi.Function<T> function) {
    final CountDownLatch latch = new CountDownLatch(1);
    final AtomicReference<TdApi.Object> response = new AtomicReference<>();
    tdlib.client().send(function, object -> {
      response.set(object);
      latch.countDown();
    });
    long connectedWaitMs = 0;
    try {
      while (!latch.await(WAIT_SLICE_MS, TimeUnit.MILLISECONDS)) {
        checkCanceled(); // a late reply goes to the handler above and is dropped
        if (tdlib.isConnected()) {
          connectedWaitMs += WAIT_SLICE_MS;
          if (connectedWaitMs >= STALL_MS) {
            throw new TdlibException(new TdApi.Error(408, "No reply to " + function.getClass().getSimpleName()));
          }
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new Canceled();
    }
    TdApi.Object result = response.get();
    if (result == null) {
      throw new TdlibException(new TdApi.Error(500, "No result"));
    }
    if (result.getConstructor() == TdApi.Error.CONSTRUCTOR) {
      throw new TdlibException((TdApi.Error) result);
    }
    return (T) result;
  }

  /** The file, downloaded (at once when it is already), or null when it can't be. */
  @Nullable
  @WorkerThread
  private File download (@Nullable TdApi.File file) {
    if (file == null) {
      return null;
    }
    try {
      TdApi.File result = call(new TdApi.DownloadFile(file.id, TdlibFilesManager.PRIORITY_USER_REQUEST_SHARE, 0, 0, true));
      if (result.local != null && result.local.isDownloadingCompleted && !StringUtils.isEmpty(result.local.path)) {
        File local = new File(result.local.path);
        if (local.isFile()) {
          return local;
        }
      }
    } catch (TdlibException e) {
      Log.w("NGgram WhatsApp stickers: download of file %d failed: %s", file.id, TD.toErrorString(e.getError()));
    }
    return null;
  }

  /** 1-3 emojis for sticker {@code i}: the set's list for it, else the sticker's own emoji. */
  private static String[] emojis (TdApi.StickerSet set, int i, TdApi.Sticker sticker) {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    if (set.emojis != null && i < set.emojis.length && set.emojis[i] != null && set.emojis[i].emojis != null) {
      for (String emoji : set.emojis[i].emojis) {
        if (!StringUtils.isEmpty(emoji)) {
          result.add(emoji);
          if (result.size() == NggramWaStickerStore.MAX_EMOJIS) {
            break;
          }
        }
      }
    }
    if (result.isEmpty() && !StringUtils.isEmpty(sticker.emoji)) {
      result.add(sticker.emoji);
    }
    if (result.isEmpty()) {
      result.add("🙂"); // WhatsApp needs one; Telegram stickers always have one, so this is a safety net
    }
    return result.toArray(new String[0]);
  }

  /** At most 128 characters (WhatsApp's limit for names and publishers), not splitting a surrogate pair. */
  private static String clip (String text) {
    if (text.length() <= NggramWaStickerStore.MAX_TEXT_LENGTH) {
      return text;
    }
    int end = NggramWaStickerStore.MAX_TEXT_LENGTH;
    if (Character.isHighSurrogate(text.charAt(end - 1))) {
      end--;
    }
    return text.substring(0, end);
  }

  /** The set's own thumbnail as the tray icon when it is a still image. */
  @Nullable
  @WorkerThread
  private byte[] trayFromThumbnail (TdApi.StickerSet set) {
    if (set.thumbnail == null || set.thumbnail.format == null) {
      return null;
    }
    switch (set.thumbnail.format.getConstructor()) {
      case TdApi.ThumbnailFormatWebp.CONSTRUCTOR:
      case TdApi.ThumbnailFormatPng.CONSTRUCTOR:
        break;
      default:
        return null;
    }
    File file = download(set.thumbnail.file);
    if (file == null) {
      return null;
    }
    try {
      return NggramWaStickerImages.toTray(NggramWaStickerStore.readFully(file));
    } catch (Throwable t) {
      Log.w("NGgram WhatsApp stickers: thumbnail unreadable", t);
      return null;
    }
  }

  /** The tray icon of a pack that starts with {@code c}: an animated sticker's fullest frame, or the still image. */
  @Nullable
  @WorkerThread
  private static byte[] trayOf (File staging, Converted c) {
    try {
      if (c.trayFile != null) {
        return NggramWaStickerStore.readFully(new File(staging, c.trayFile));
      }
      if (c.stillFile != null) {
        return NggramWaStickerImages.toTray(NggramWaStickerStore.readFully(new File(staging, c.stillFile)));
      }
    } catch (Throwable t) {
      Log.w("NGgram WhatsApp stickers: no tray icon from %s", t, c.file);
    }
    return null;
  }

  /** "Title", "Title (1/3)"; the animated packs of a set that has both kinds: "Title (animated)", "Title (animated 1/3)". */
  private static String packName (String title, boolean animatedOfBoth, int part, int parts) {
    if (animatedOfBoth) {
      return parts == 1 ? Lang.getString(R.string.NggramWaAnimatedName, title) : Lang.getString(R.string.NggramWaAnimatedPartName, title, part, parts);
    }
    return parts == 1 ? title : Lang.getString(R.string.NggramWaPartName, title, part, parts);
  }

  @WorkerThread
  private void work () {
    final Context context = AppContext.get();
    File staging = null;
    try {
      final TdApi.StickerSet set = call(new TdApi.GetStickerSet(setId));
      if (set.stickerType == null || set.stickerType.getConstructor() != TdApi.StickerTypeRegular.CONSTRUCTOR) {
        throw new Failure(Lang.getString(R.string.NggramWaNotStickers));
      }
      final int total = set.stickers.length;
      if (total < NggramWaStickerStore.MIN_STICKERS) {
        throw new Failure(Lang.getString(R.string.NggramWaTooFew, total));
      }
      int stillCount = 0, animatedCount = 0;
      for (TdApi.Sticker sticker : set.stickers) {
        final int kind = kindOf(sticker);
        if (kind == KIND_STILL) {
          stillCount++;
        } else if (kind != KIND_UNKNOWN) {
          animatedCount++;
        }
      }

      staging = NggramWaStickerStore.newStagingDir(context, setId);
      final List<Converted> still = new ArrayList<>(stillCount);
      final List<Converted> animated = new ArrayList<>(animatedCount);
      int failed = 0, tooBig = 0;
      int lastRung = 0;
      for (int i = 0; i < total; i++) {
        checkCanceled();
        postProgress(i, total, stillCount, animatedCount);
        final TdApi.Sticker sticker = set.stickers[i];
        final int kind = kindOf(sticker);
        if (kind == KIND_UNKNOWN) {
          failed++;
          continue;
        }
        final File file = download(sticker.sticker);
        checkCanceled();
        if (file == null) {
          failed++;
          continue;
        }
        final String name = String.format(Locale.US, "%03d.webp", i + 1);
        if (kind == KIND_STILL) {
          byte[] webp = null;
          try {
            webp = NggramWaStickerImages.toSticker(NggramWaStickerStore.readFully(file));
          } catch (Throwable e) { // any decode or compress failure leaves out only this sticker
            Log.w("NGgram WhatsApp stickers: sticker %d unreadable", e, sticker.id);
          }
          if (webp == null) {
            failed++;
            continue;
          }
          NggramWaStickerStore.writeFully(new File(staging, name), webp);
          still.add(new Converted(i, name, emojis(set, i, sticker), false, null, name));
        } else {
          // Animated: rendered frame by frame into an animated WebP of 500 KB at most (seconds, not milliseconds)
          NggramWaStickerAnimator.Result result = null;
          try {
            result = NggramWaStickerAnimator.convert(file,
              kind == KIND_LOTTIE ? NggramWaStickerAnimator.KIND_LOTTIE : NggramWaStickerAnimator.KIND_VIDEO,
              NggramWaStickerAnimator.startRung(lastRung),
              this::checkCanceled
            );
          } catch (Canceled e) {
            throw e;
          } catch (Throwable e) { // as above: only this sticker is left out
            Log.w("NGgram WhatsApp stickers: sticker %d can't be animated", e, sticker.id);
          }
          if (result == null) {
            failed++;
            continue;
          }
          if (result.webp == null) {
            tooBig++; // over 500 KB even at 5 frames a second
            continue;
          }
          lastRung = result.rung;
          NggramWaStickerStore.writeFully(new File(staging, name), result.webp);
          String trayName = null;
          if (result.tray != null) {
            trayName = String.format(Locale.US, "%03d_tray.png", i + 1);
            NggramWaStickerStore.writeFully(new File(staging, trayName), result.tray);
          }
          animated.add(new Converted(i, name, emojis(set, i, sticker), true, trayName, null));
        }
      }
      postProgress(total, total, stillCount, animatedCount);
      checkCanceled();

      // By kind: WhatsApp wants a pack all still or all animated
      final List<Group> groups = new ArrayList<>(2);
      if (splitByKind(still.size(), animated.size())) {
        groups.add(new Group(still, false));
        groups.add(new Group(animated, true));
      } else if (animated.isEmpty()) {
        groups.add(new Group(still, false));
      } else {
        // Too few of one kind for a pack of its own: one animated pack, the still stickers as two equal frames
        final List<Converted> all = new ArrayList<>(still.size() + animated.size());
        for (Converted c : still) {
          checkCanceled();
          final String name = String.format(Locale.US, "%03d_a.webp", c.index + 1);
          try {
            final byte[] webp = NggramWaAnimatedWebp.stillToAnimated(
              NggramWaStickerStore.readFully(new File(staging, c.file)),
              NggramWaStickerAnimator.SIZE, NggramWaStickerAnimator.SINGLE_FRAME_MS
            );
            NggramWaStickerStore.writeFully(new File(staging, name), webp);
          } catch (IOException e) {
            Log.w("NGgram WhatsApp stickers: still sticker %s can't be animated", e, c.file);
            failed++;
            continue;
          }
          all.add(new Converted(c.index, name, c.emojis, true, null, c.file));
        }
        all.addAll(animated);
        Collections.sort(all, (a, b) -> Integer.compare(a.index, b.index));
        groups.add(new Group(all, true));
      }
      for (Group group : groups) {
        if (group.stickers.size() < NggramWaStickerStore.MIN_STICKERS) {
          throw new Failure(tooBig > 0 ? Lang.getString(R.string.NggramWaNotEnoughTooBig, tooBig) : Lang.getString(R.string.NggramWaNotEnough));
        }
      }

      int packCount = 0;
      for (Group group : groups) {
        packCount += partsFor(group.stickers.size());
      }
      final byte[] setTray = trayFromThumbnail(set);
      final String title = !StringUtils.isEmpty(customName) ? customName : StringUtils.isEmpty(set.title) ? set.name : set.title; // NGgram: the user's name
      final String publisher = !StringUtils.isEmpty(customPublisher) ? customPublisher : clip(tdlib.tMeStickerSetUrl(set.name).replaceFirst("^https?://", ""));
      final List<NggramWaStickerStore.Pack> newPacks = new ArrayList<>(packCount);
      final List<File> dirs = new ArrayList<>(packCount);
      for (Group group : groups) {
        // Parts of up to 30, as even as they can be (31 stickers: 16 and 15, never 30 and 1)
        final List<Converted> list = group.stickers;
        final int parts = partsFor(list.size());
        for (int p = 0; p < parts; p++) {
          checkCanceled();
          final int from = p * list.size() / parts, to = (p + 1) * list.size() / parts;
          final String identifier = group.animated ? NggramWaStickerStore.animatedIdentifier(setId, p + 1) : NggramWaStickerStore.identifier(setId, p + 1);
          final File dir = new File(staging, identifier);
          if (!dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("Cannot create " + dir);
          }
          // One pack: the set's thumbnail. More: each its own first sticker, so they look different in WhatsApp's tray
          // (the next one when an animation has no frame with anything in it)
          byte[] tray = packCount == 1 ? setTray : null;
          for (int j = from; tray == null && j < to; j++) {
            tray = trayOf(staging, list.get(j));
          }
          if (tray == null) {
            tray = setTray;
          }
          if (tray == null) {
            throw new IOException("No tray icon");
          }
          final NggramWaStickerStore.Sticker[] stickers = new NggramWaStickerStore.Sticker[to - from];
          for (int j = from; j < to; j++) {
            Converted c = list.get(j);
            if (!new File(staging, c.file).renameTo(new File(dir, c.file))) {
              throw new IOException("Cannot move " + c.file);
            }
            stickers[j - from] = new NggramWaStickerStore.Sticker(c.file, c.emojis);
          }
          NggramWaStickerStore.writeFully(new File(dir, NggramWaStickerStore.TRAY_FILE), tray);
          final String name = packName(title, group.animated && groups.size() > 1, p + 1, parts);
          newPacks.add(new NggramWaStickerStore.Pack(identifier, setId, p + 1, parts, clip(name), publisher, NggramWaStickerStore.TRAY_FILE, 0, 0, stickers, group.animated));
          dirs.add(dir);
        }
      }
      checkCanceled();

      final List<NggramWaStickerStore.Pack> committed = NggramWaStickerStore.commit(context, setId, newPacks, dirs);
      try {
        context.getContentResolver().notifyChange(NggramWaStickerStore.metadataUri(context), null);
      } catch (Throwable ignored) { }
      final boolean[] alreadyAdded = new boolean[committed.size()];
      for (int i = 0; i < committed.size(); i++) {
        alreadyAdded[i] = isAddedTo(context, targetPackage, committed.get(i).identifier);
      }
      final int failedFinal = failed, tooBigFinal = tooBig;
      UI.post(() -> onPrepared(committed, alreadyAdded, failedFinal, tooBigFinal));
    } catch (Canceled e) {
      UI.post(this::end);
    } catch (Failure e) {
      final String message = e.getMessage();
      UI.post(() -> onFailed(message));
    } catch (TdlibException e) {
      final String message = Lang.getString(R.string.NggramWaFailed, TD.toErrorString(e.getError()));
      UI.post(() -> onFailed(message));
    } catch (Throwable t) {
      Log.e("NGgram WhatsApp stickers: export failed", t);
      final String message = Lang.getString(R.string.NggramWaFailed, t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : ""));
      UI.post(() -> onFailed(message));
    } finally {
      if (staging != null) {
        NggramWaStickerStore.deleteRecursively(staging);
      }
    }
  }

  // Adding (main thread)

  @UiThread
  private void onFailed (String message) {
    hideProgress();
    if (!canceled) {
      alert(message);
    }
    end();
  }

  @UiThread
  private void onPrepared (List<NggramWaStickerStore.Pack> packs, boolean[] alreadyAdded, int failedStickers, int tooBigStickers) {
    hideProgress();
    if (canceled) {
      end();
      return;
    }
    this.packs = packs;
    this.alreadyAdded = alreadyAdded;
    this.failedStickers = failedStickers;
    this.tooBigStickers = tooBigStickers;
    this.index = 0;
    launchNext();
  }

  /** WhatsApp's Add sheet for the next pack it doesn't have yet, or the summary after the last. */
  @UiThread
  private void launchNext () {
    if (current != this) {
      return;
    }
    while (index < packs.size() && alreadyAdded[index]) {
      skipped++;
      index++;
    }
    if (index >= packs.size()) {
      finish();
      return;
    }
    final BaseActivity activity = UI.getUiContext();
    if (activity == null || activity.isFinishing()) {
      end();
      return;
    }
    if (!UI.isResumed()) {
      // Ready while NGgram is in the background: Android blocks starting WhatsApp from there, so wait to come back
      if (!waitingForResume) {
        waitingForResume = true;
        UI.addStateListener(resumeListener);
      }
      return;
    }
    final NggramWaStickerStore.Pack pack = packs.get(index);
    Intent intent = new Intent(ACTION_ENABLE_STICKER_PACK);
    intent.putExtra(EXTRA_STICKER_PACK_ID, pack.identifier);
    intent.putExtra(EXTRA_STICKER_PACK_AUTHORITY, NggramWaStickerStore.authority(activity));
    intent.putExtra(EXTRA_STICKER_PACK_NAME, pack.name);
    intent.setPackage(targetPackage);
    activity.putActivityResultHandler(REQUEST_ADD_PACK, (requestCode, resultCode, data) -> onAddResult(resultCode, data));
    try {
      //noinspection deprecation
      activity.startActivityForResult(intent, REQUEST_ADD_PACK);
    } catch (ActivityNotFoundException | SecurityException e) {
      activity.putActivityResultHandler(REQUEST_ADD_PACK, null);
      alert(Lang.getString(R.string.NggramWaOpenFailed));
      end();
    }
  }

  @UiThread
  private void onAddResult (int resultCode, @Nullable Intent data) {
    if (current != this || packs == null || index >= packs.size()) {
      return;
    }
    final NggramWaStickerStore.Pack pack = packs.get(index);
    if (resultCode == Activity.RESULT_OK) {
      added++;
      index++;
      UI.post(this::launchNext, NEXT_PART_DELAY_MS);
      return;
    }
    final String validationError = data != null ? data.getStringExtra(EXTRA_VALIDATION_ERROR) : null;
    if (!StringUtils.isEmpty(validationError)) {
      Log.w("NGgram WhatsApp stickers: %s rejected: %s", pack.identifier, validationError);
      alert(Lang.getString(R.string.NggramWaRejected, pack.name, validationError));
      end();
      return;
    }
    // Canceled in WhatsApp's sheet, or WhatsApp said no without a reason: it may still have taken it
    final Context context = AppContext.get();
    new Thread(() -> {
      final boolean has = isAddedTo(context, targetPackage, pack.identifier);
      UI.post(() -> onCanceledInWhatsApp(has));
    }, "NGgram WhatsApp stickers check").start();
  }

  @UiThread
  private void onCanceledInWhatsApp (boolean addedAnyway) {
    if (current != this) {
      return;
    }
    if (addedAnyway) {
      added++;
      index++;
      UI.post(this::launchNext, NEXT_PART_DELAY_MS);
      return;
    }
    final NggramWaStickerStore.Pack pack = packs.get(index);
    // The next part WhatsApp doesn't have yet; none left: launchNext counts the rest as there already, then the summary
    int n = index + 1;
    while (n < packs.size() && alreadyAdded[n]) {
      n++;
    }
    if (n >= packs.size()) {
      index++;
      launchNext();
      return;
    }
    final NggramWaStickerStore.Pack next = packs.get(n);
    BaseActivity activity = UI.getUiContext();
    if (activity == null || activity.isFinishing()) {
      end();
      return;
    }
    AlertDialog.Builder b = new AlertDialog.Builder(activity, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.NggramWaAddToWhatsApp));
    b.setMessage(Lang.getString(R.string.NggramWaNextPart, pack.name, next.name));
    b.setPositiveButton(Lang.getString(R.string.NggramWaNextPartAdd), (dialog, which) -> {
      dialog.dismiss();
      index++;
      launchNext();
    });
    b.setNegativeButton(Lang.getString(R.string.NggramWaStop), (dialog, which) -> {
      dialog.dismiss();
      finish();
    });
    b.setCancelable(false);
    if (activity.showAlert(b) == null) {
      finish();
    }
  }

  @UiThread
  private void finish () {
    if (current != this) {
      return;
    }
    final int total = packs != null ? packs.size() : 0;
    final int inWhatsApp = added + skipped;
    StringBuilder b = new StringBuilder();
    if (inWhatsApp == 0) {
      b.append(Lang.getString(R.string.NggramWaNotAdded));
    } else if (added == 0 && skipped == total) {
      b.append(Lang.getString(R.string.NggramWaAlreadyAdded));
    } else if (total == 1) {
      b.append(Lang.getString(R.string.NggramWaAdded));
    } else {
      b.append(Lang.getString(R.string.NggramWaAddedParts, inWhatsApp, total));
    }
    // Two lines at most (Android 12+ toasts and the M3E snackbar): the result, then what was left out
    if (inWhatsApp > 0) {
      if (failedStickers > 0 && tooBigStickers > 0) {
        b.append('\n').append(Lang.getString(R.string.NggramWaLeftOutBoth, tooBigStickers, failedStickers));
      } else if (failedStickers > 0) {
        b.append('\n').append(Lang.getString(R.string.NggramWaLeftOutFailed, failedStickers));
      } else if (tooBigStickers > 0) {
        b.append('\n').append(Lang.getString(R.string.NggramWaLeftOutTooBig, tooBigStickers));
      }
    }
    UI.showToast(b.toString(), Toast.LENGTH_LONG);
    end();
  }

  @UiThread
  private void end () {
    if (waitingForResume) {
      waitingForResume = false;
      UI.removeStateListener(resumeListener);
    }
    if (current == this) {
      current = null;
    }
  }

  @UiThread
  private void alert (CharSequence message) {
    BaseActivity activity = UI.getUiContext();
    if (activity == null || activity.isFinishing()) {
      UI.showToast(message, Toast.LENGTH_LONG);
      return;
    }
    AlertDialog.Builder b = new AlertDialog.Builder(activity, Theme.dialogTheme());
    b.setTitle(Lang.getString(R.string.NggramWaAddToWhatsApp));
    b.setMessage(message);
    b.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
    activity.showAlert(b);
  }
}
