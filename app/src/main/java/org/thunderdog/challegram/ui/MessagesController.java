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
 * File created on 27/04/2015 at 15:32
 */
package org.thunderdog.challegram.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.location.Location;
import android.location.LocationManager;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.style.ClickableSpan;
import android.util.SparseIntArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.UiThread;
import androidx.collection.LongSparseArray;
import androidx.collection.SparseArrayCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;

import com.google.android.gms.common.api.GoogleApiClient;
import com.google.android.gms.common.api.PendingResult;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.location.LocationListener;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResult;
import com.google.android.gms.location.LocationSettingsStatusCodes;

import org.drinkless.tdlib.Client;
import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.BuildConfig;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.MainActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.U;
import org.thunderdog.challegram.component.MediaCollectorDelegate;
import org.thunderdog.challegram.component.attach.CustomItemAnimator;
import org.thunderdog.challegram.component.attach.MediaBottomFilesController;
import org.thunderdog.challegram.component.attach.MediaLayout;
import org.thunderdog.challegram.component.attach.MediaToReplacePickerManager;
import org.thunderdog.challegram.component.attach.SponsoredMessagesInfoController;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.component.chat.AttachLinearLayout;
import org.thunderdog.challegram.component.chat.AudioFile;
import org.thunderdog.challegram.component.chat.ChatBottomBarView;
import org.thunderdog.challegram.component.chat.ChatHeaderView;
import org.thunderdog.challegram.component.chat.ChatSearchMembersView;
import org.thunderdog.challegram.component.chat.CircleCounterBadgeView;
import org.thunderdog.challegram.component.chat.CommandKeyboardLayout;
import org.thunderdog.challegram.component.chat.CounterBadgeView;
import org.thunderdog.challegram.component.chat.EmojiToneHelper;
import org.thunderdog.challegram.component.chat.InlineResultsWrap;
import org.thunderdog.challegram.component.chat.InputView;
import org.thunderdog.challegram.component.chat.InvisibleImageView;
import org.thunderdog.challegram.component.chat.JoinRequestsView;
import org.thunderdog.challegram.component.chat.MessageSenderButton;
import org.thunderdog.challegram.component.chat.MessageView;
import org.thunderdog.challegram.component.chat.MessageViewGroup;
import org.thunderdog.challegram.component.chat.MessagesAdapter;
import org.thunderdog.challegram.component.chat.MessagesHolder;
import org.thunderdog.challegram.component.chat.MessagesLayout;
import org.thunderdog.challegram.component.chat.MessagesManager;
import org.thunderdog.challegram.component.chat.MessagesSearchManagerMiddleware;
import org.thunderdog.challegram.component.chat.PinnedMessagesBar;
import org.thunderdog.challegram.component.chat.RaiseHelper;
import org.thunderdog.challegram.component.chat.ReplyBarView;
import org.thunderdog.challegram.component.chat.SilentButton;
import org.thunderdog.challegram.component.chat.StickerSuggestionAdapter;
import org.thunderdog.challegram.component.chat.TdlibSingleUnreadReactionsManager;
import org.thunderdog.challegram.component.chat.TopBarView;
import org.thunderdog.challegram.component.chat.VoiceVideoButtonView;
import org.thunderdog.challegram.component.chat.WallpaperAdapter;
import org.thunderdog.challegram.component.chat.WallpaperRecyclerView;
import org.thunderdog.challegram.component.chat.WallpaperView;
import org.thunderdog.challegram.component.popups.MessageSeenController;
import org.thunderdog.challegram.component.popups.ModernActionedLayout;
import org.thunderdog.challegram.component.sticker.StickerSmallView;
import org.thunderdog.challegram.component.sticker.TGStickerObj;
import org.thunderdog.challegram.config.Config;
import org.thunderdog.challegram.core.Background;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.core.Media;
import org.thunderdog.challegram.data.ContentPreview;
import org.thunderdog.challegram.data.InlineResult;
import org.thunderdog.challegram.data.InlineResultButton;
import org.thunderdog.challegram.data.InlineResultCommand;
import org.thunderdog.challegram.data.InlineResultCommon;
import org.thunderdog.challegram.data.InlineResultSticker;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.data.TGAudio;
import org.thunderdog.challegram.data.TGBotStart;
import org.thunderdog.challegram.data.TGMessage;
import org.thunderdog.challegram.data.TGMessageBotInfo;
import org.thunderdog.challegram.data.TGMessageLocation;
import org.thunderdog.challegram.data.TGMessageMedia;
import org.thunderdog.challegram.data.TGMessageSticker;
import org.thunderdog.challegram.data.TGSwitchInline;
import org.thunderdog.challegram.data.TGUser;
import org.thunderdog.challegram.data.ThreadInfo;
import org.thunderdog.challegram.filegen.PhotoGenerationInfo;
import org.thunderdog.challegram.filegen.VideoGenerationInfo;
import org.thunderdog.challegram.helper.BotHelper;
import org.thunderdog.challegram.helper.FoundUrls;
import org.thunderdog.challegram.helper.LinkPreview;
import org.thunderdog.challegram.helper.LiveLocationHelper;
import org.thunderdog.challegram.loader.ImageFile;
import org.thunderdog.challegram.loader.ImageGalleryFile;
import org.thunderdog.challegram.loader.ImageReader;
import org.thunderdog.challegram.loader.ImageStrictCache;
import org.thunderdog.challegram.mediaview.MediaSelectDelegate;
import org.thunderdog.challegram.mediaview.MediaSpoilerSendDelegate;
import org.thunderdog.challegram.mediaview.MediaViewController;
import org.thunderdog.challegram.mediaview.MediaViewDelegate;
import org.thunderdog.challegram.mediaview.MediaViewThumbLocation;
import org.thunderdog.challegram.mediaview.SliderView;
import org.thunderdog.challegram.mediaview.data.MediaItem;
import org.thunderdog.challegram.mediaview.data.MediaStack;
import org.thunderdog.challegram.navigation.ActivityResultHandler;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.ComplexHeaderView;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.HeaderButton;
import org.thunderdog.challegram.navigation.HeaderView;
import org.thunderdog.challegram.navigation.Menu;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.MoreDelegate;
import org.thunderdog.challegram.navigation.NavigationController;
import org.thunderdog.challegram.navigation.NavigationStack;
import org.thunderdog.challegram.navigation.OptionsLayout;
import org.thunderdog.challegram.navigation.SelectDelegate;
import org.thunderdog.challegram.navigation.SettingsWrapBuilder;
import org.thunderdog.challegram.navigation.StopwatchHeaderButton;
import org.thunderdog.challegram.navigation.TooltipOverlayView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.navigation.ViewPagerController;
import org.thunderdog.challegram.navigation.ViewPagerHeaderViewCompact;
import org.thunderdog.challegram.navigation.ViewPagerTopView;
import org.thunderdog.challegram.player.RecordAudioVideoController;
import org.thunderdog.challegram.player.RoundVideoController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ChatListener;
import org.thunderdog.challegram.telegram.DateChangeListener;
import org.thunderdog.challegram.telegram.EmojiMediaType;
import org.thunderdog.challegram.telegram.GlobalAccountListener;
import org.thunderdog.challegram.telegram.ListManager;
import org.thunderdog.challegram.telegram.MessageListManager;
import org.thunderdog.challegram.telegram.MessageThreadListener;
import org.thunderdog.challegram.telegram.NotificationSettingsListener;
import org.thunderdog.challegram.telegram.RightId;
import org.thunderdog.challegram.telegram.TGLegacyManager;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibAccount;
import org.thunderdog.challegram.telegram.TdlibCache;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.telegram.TdlibSettingsManager;
import org.thunderdog.challegram.telegram.TdlibUi;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.ColorState;
import org.thunderdog.challegram.theme.TGBackground;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.theme.ThemeManager;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Intents;
import org.thunderdog.challegram.tool.Keyboard;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Strings;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.ui.camera.CameraAccessImageView;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.unsorted.Settings;
import org.thunderdog.challegram.unsorted.Test;
import org.thunderdog.challegram.util.CancellableResultHandler;
import org.thunderdog.challegram.util.HapticMenuHelper;
import org.thunderdog.challegram.util.OptionDelegate;
import org.thunderdog.challegram.util.Permissions;
import org.thunderdog.challegram.util.SenderPickerDelegate;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.util.Unlockable;
import org.thunderdog.challegram.util.text.Text;
import org.thunderdog.challegram.util.text.TextColorSets;
import org.thunderdog.challegram.v.HeaderEditText;
import org.thunderdog.challegram.v.MessagesLayoutManager;
import org.thunderdog.challegram.v.MessagesRecyclerView;
import org.thunderdog.challegram.voip.VoIPLogs;
import org.thunderdog.challegram.widget.AvatarView;
import org.thunderdog.challegram.widget.CheckBoxView;
import org.thunderdog.challegram.widget.CircleButton;
import org.thunderdog.challegram.widget.CollapseListView;
import org.thunderdog.challegram.widget.CustomTextView;
import org.thunderdog.challegram.widget.EmojiLayout;
import org.thunderdog.challegram.widget.EmojiPacksInfoView;
import org.thunderdog.challegram.widget.FillingSpace;
import org.thunderdog.challegram.widget.ForceTouchView;
import org.thunderdog.challegram.widget.KeyboardFrameLayout;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ProgressComponentView;
import org.thunderdog.challegram.widget.RippleRevealView;
import org.thunderdog.challegram.widget.SendButton;
import org.thunderdog.challegram.widget.SeparatorView;
import org.thunderdog.challegram.widget.ShadowView;
import org.thunderdog.challegram.widget.TextFormattingLayout;
import org.thunderdog.challegram.widget.TripleAvatarView;
import org.thunderdog.challegram.widget.ViewPager;
import org.thunderdog.challegram.widget.WallpaperParametersView;
import org.thunderdog.challegram.widget.rtl.RtlViewPager;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.util.ClickHelper;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.ArrayUtils;
import me.vkryl.core.BitwiseUtils;
import me.vkryl.core.MathUtils;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.collection.LongList;
import me.vkryl.core.collection.LongSet;
import me.vkryl.core.lambda.CancellableRunnable;
import me.vkryl.core.lambda.Future;
import me.vkryl.core.lambda.RunnableBool;
import me.vkryl.core.lambda.RunnableData;
import tgx.td.ChatId;
import tgx.td.MessageId;
import tgx.td.Td;
import tgx.td.TdConstants;
import tgx.td.data.MessageWithProperties;
import tgx.td.ui.TdUi;

public class MessagesController extends ViewController<MessagesController.Arguments> implements
  Menu, Unlockable, View.OnClickListener,
  ActivityResultHandler, MoreDelegate, CommandKeyboardLayout.Callback, MediaCollectorDelegate, SelectDelegate,
  ReplyBarView.Callback, RaiseHelper.Listener,
  TGLegacyManager.EmojiLoadListener, ChatHeaderView.Callback, DateChangeListener,
  ChatListener, NotificationSettingsListener, EmojiLayout.Listener,
  MessageThreadListener, TdlibSingleUnreadReactionsManager.UnreadSingleReactionListener,
  TdlibCache.SupergroupDataChangeListener, TdlibCache.BasicGroupDataChangeListener, TdlibCache.SecretChatDataChangeListener,
  TdlibCache.UserDataChangeListener,
  TdlibCache.UserStatusChangeListener,
  FactorAnimator.Target,
  StickerSuggestionAdapter.Callback,
  MediaViewDelegate,
  ForceTouchView.PreviewDelegate,
  Settings.VideoModePreferenceListener,
  Settings.SettingsChangeListener,
  RecordAudioVideoController.RecordStateListeners,
  ViewPager.OnPageChangeListener, ViewPagerTopView.OnItemClickListener,
  TGMessage.SelectableDelegate, GlobalAccountListener, EmojiToneHelper.Delegate, ComplexHeaderView.Callback, LiveLocationHelper.Callback, CreatePollController.Callback,
  HapticMenuHelper.Provider, HapticMenuHelper.OnItemClickListener, TdlibSettingsManager.DismissRequestsListener, InputView.SelectionChangeListener {

  private boolean reuseEnabled;
  private boolean destroyInstance;

  public void setReuseEnabled (boolean enabled) {
    this.reuseEnabled = enabled;
  }

  public void setDestroyInstance () {
    destroyInstance = true;
  }

  private int flags;

  private @Nullable TdApi.Chat chat;
  private @Nullable TdApi.ChatList openedFromChatList;

  private ChatHeaderView headerCell;
  private DoubleHeaderView headerDoubleCell;

  private MessagesLayout contentView;
  private LinearLayout bottomWrap;
  private FillingSpace bottomSpace;
  private MessagesRecyclerView messagesView;

  private final MessagesManager manager;
  private BotHelper botHelper;

  private @Nullable InputView inputView;
  private final ClickHelper inputViewDisabledClickHelper = new ClickHelper(new ClickHelper.Delegate() {
    @Override
    public boolean needClickAt (View view, float x, float y) {
      return !hasSendBasicMessagePermission();
    }

    @Override
    public void onClickAt (View view, float x, float y) {
      context().tooltipManager().builder(view).show(tdlib, R.string.MessageInputTextDisabledHint).hideDelayed();
    }
  });
  private SeparatorView bottomShadowView;
  private boolean enableOnResume;

  private KeyboardFrameLayout emojiKeyboardFrameLayout;

  private EmojiLayout emojiLayout;
  private TextFormattingLayout textFormattingLayout;
  private AttachLinearLayout attachButtons;
  private ImageView emojiButton;
  private VoiceVideoButtonView recordButton;
  private SendButton sendButton;
  private HapticMenuHelper sendMenu;
  private CameraAccessImageView mediaButton;
  private InvisibleImageView cameraButton, scheduleButton;
  private InvisibleImageView commandButton;
  private @Nullable SilentButton silentButton;

  private HapticMenuHelper sendAsMenu;
  private MessageSenderButton messageSenderButton;

  private WallpaperView wallpaperViewBlurPreview;
  private WallpaperParametersView backgroundParamsView;

  private CircleCounterBadgeView goToNextFoundMessageButtonBadge, goToPrevFoundMessageButtonBadge;
  private FrameLayoutFix scrollToBottomButtonWrap, mentionButtonWrap, reactionsButtonWrap;
  private CircleButton scrollToBottomButton, mentionButton, reactionsButton;
  private CounterBadgeView unreadCountView, mentionCountView, reactionsCountView;

  public MessagesController (Context context, Tdlib tdlib) {
    super(context, tdlib);
    this.manager = new MessagesManager(this);
  }

  @Override
  public List<HapticMenuHelper.MenuItem> onCreateHapticMenu (View view) {
    TdApi.FormattedText currentText = null;
    boolean canSendWithoutMarkdown = inputView != null && !Td.equalsTo(inputView.getOutputText(true), currentText = inputView.getOutputText(false), true);
    List<HapticMenuHelper.MenuItem> items = tdlib.ui().fillDefaultHapticMenu(getChatId(), isEditingMessage(), canSendWithoutMarkdown, true);
    if (!canSendWithoutMarkdown && tdlib.shouldSendAsDice(currentText) && !isEditingMessage()) {
      if (items == null)
        items = new ArrayList<>();
      if (ContentPreview.EMOJI_DART.textRepresentation.equals(currentText.text)) {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoMarkdown, Lang.getString(R.string.SendDiceAsEmoji), R.drawable.baseline_gps_fixed_24));
      } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(currentText.text)) {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoMarkdown, Lang.getString(R.string.SendDiceAsEmoji), R.drawable.baseline_casino_24));
      } else {
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendNoMarkdown, Lang.getString(R.string.SendDiceAsEmoji), Drawables.emojiDrawable(currentText.text)));
      }
    }
    if (BuildConfig.DEBUG && com.dpkydv.nggram.NggramSettings.instance().sendMenuTests()) { // NGgram: only with Settings > NGgram > Developer > Test items in the send menu
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_sendToast, "Show toast", R.drawable.baseline_warning_24));
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_debugLtrEmoji, "Send LTR emoji", R.drawable.baseline_warning_24));
      if (com.dpkydv.nggram.NggramSettings.instance().undoSendSeconds() > 0) { // NGgram: Undo send journal tests
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramUndoSendDebugCrashHold, "Crash after hold", R.drawable.baseline_warning_24));
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramUndoSendDebugCrashSend, "Crash after send", R.drawable.baseline_warning_24));
        items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramUndoSendDebugFailRestore, "Fail draft restore", R.drawable.baseline_warning_24));
      }
    }
    if (canSelectSender()) {
      items.add(0, createHapticSenderItem(R.id.btn_openSendersMenu, chat.messageSenderId, false, false));
    }
    if (!isEditingMessage() && com.dpkydv.nggram.NggramSettings.instance().noLinkPreviews() && draftContext.nggramCanShowPreview()) {
      // NGgram: link previews off: bring this message's preview back
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramShowLinkPreview, Lang.getString(R.string.NggramShowLinkPreview), R.drawable.baseline_link_24));
    }
    com.dpkydv.nggram.chats.NggramAiTools.addSendMenuItem(this, items); // NGgram: Telegram's AI editor
    if (!isEditingMessage() && inputView != null && !isSecretChat() && inputView.getLineCount() > 2) {
      // NGgram: Telegram's article editor (a rich message) for a long text
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramArticle, Lang.getString(R.string.NggramArticleOpen), R.drawable.nggram_open_in_full_24));
    }
    if (!isEditingMessage() && chat != null && ChatId.isPrivate(chat.id) && !tdlib.isSelfChat(chat.id) && !tdlib.isBotChat(chat.id) && tdlib.availableMessageEffectIds().length > 0) {
      // NGgram: message effects (official Telegram's), private chats only
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramSendWithEffect, Lang.getString(R.string.NggramSendWithEffect), R.drawable.baseline_stars_24)); // not the AI editor's sparkle
    }
    if (com.dpkydv.nggram.chats.NggramUndoSend.wouldHold(this)) {
      // NGgram: Undo send: what waits goes first, then this message, without waiting
      items.add(new HapticMenuHelper.MenuItem(R.id.btn_nggramUndoSendNow, Lang.getString(R.string.NggramUndoSendNow), R.drawable.baseline_send_24));
    }
    hideCursorsForInputView();
    return items;
  }

  @Override
  public View nggramCreatePreview (View view, Runnable hide) {
    // NGgram, as Telegram: long-press Send shows the message as it will go, with the effects above it (private chats)
    if (view != sendButton || isEditingMessage() || inputView == null || chat == null || inPreviewMode) {
      return null;
    }
    final boolean effects = ChatId.isPrivate(chat.id) && !tdlib.isSelfChat(chat.id) && !tdlib.isBotChat(chat.id) && tdlib.availableMessageEffectIds().length > 0;
    return com.dpkydv.nggram.chats.NggramSendPreview.create(this, effects, new com.dpkydv.nggram.chats.NggramSendPreview.Actions() {
      @Override
      public void send () {
        hide.run();
        ReplyInfo replyInfo = getCurrentReplyId();
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(getInputSuggestedPostInfo(replyInfo), false);
        pickDateOrProceed(sendOptions, (modifiedSendOptions, disableMarkdown) -> MessagesController.this.send(modifiedSendOptions, true));
      }

      @Override
      public void sendWithEffect (long effectId) {
        hide.run();
        ReplyInfo replyInfo = getCurrentReplyId();
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(getInputSuggestedPostInfo(replyInfo), false);
        pickDateOrProceed(sendOptions, (modifiedSendOptions, disableMarkdown) -> {
          modifiedSendOptions.effectId = effectId;
          nggramUndoBypass = true;
          try {
            MessagesController.this.send(modifiedSendOptions, true);
          } finally {
            nggramUndoBypass = false;
          }
        });
      }

      @Override
      public void close () {
        hide.run();
      }
    });
  }

  /** NGgram: hold Send and slide to the side: a few times around the button, let go to schedule (NggramScheduleDial). */
  @Override
  public com.dpkydv.nggram.chats.NggramScheduleDial nggramCreateDial (View view) {
    if (view != sendButton || isEditingMessage() || chat == null || inPreviewMode || ChatId.isSecret(chat.id)) {
      return null;
    }
    return com.dpkydv.nggram.chats.NggramScheduleTimes.newDial(this, option -> {
      if (isDestroyed() || chat == null || isEditingMessage()) {
        return;
      }
      if (option.sendDate == 0) {
        tdlib.ui().nggramPickScheduleDate(this, chat.id, sendOptions -> {
          if (!isDestroyed()) {
            send(sendOptions, true);
          }
        });
        return;
      }
      send(Td.newSendOptions(new TdApi.MessageSchedulingStateSendAtDate(option.sendDate, 0)), true); // the scheduled messages open by themselves, as from the menu
    });
  }

  @Override
  public boolean onHapticMenuItemClick (View view, View parentView, HapticMenuHelper.MenuItem item) {
    final int viewId = view.getId();
    if (viewId == R.id.btn_setMsgSender) {
      if (item.isLocked) {
        context().tooltipManager().builder(messageSenderButton.getButtonView())
          .show(tdlib, Lang.getString(R.string.error_PREMIUM_ACCOUNT_REQUIRED))
          .hideDelayed(2000, TimeUnit.MILLISECONDS);
        return true;
      }
      TdApi.MessageSender sender = item.messageSenderId;
      if (sender != null) {
        setNewMessageSender(sender);
      } else {
        openSetSenderPopup();
      }
    } else if (viewId == R.id.btn_openSendersMenu) {
      openSetSenderPopup();
    } else if (viewId == R.id.btn_sendOnceOnline) {
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(new TdApi.MessageSchedulingStateSendWhenOnline());
      send(sendOptions, true);
    } else if (viewId == R.id.btn_sendScheduled) {
      tdlib.ui().pickSchedulingState(this, sendOptions -> {
        send(sendOptions, true);
      }, getChatId(), false, false, null, null);
    } else if (viewId == R.id.btn_sendNoMarkdown) {
      if (isEditingMessage()) {
        saveMessage(false);
      } else {
        pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> send(sendOptions, false));
      }
    } else if (viewId == R.id.btn_sendToast) {
      TdApi.FormattedText newText = inputView.getOutputText(true);
      CharSequence text = TD.toCharSequence(newText);
      showCallbackToast(text);
    } else if (viewId == R.id.btn_sendNoSound) {
      ReplyInfo replyInfo = getCurrentReplyId();
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        getInputSuggestedPostInfo(replyInfo),
        true
      );
      pickDateOrProceed(sendOptions, (modifiedSendOptions, disableMarkdown) -> {
        send(modifiedSendOptions, true);
      });
    } else if (viewId == R.id.btn_debugLtrEmoji) {
      pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> send(new TdApi.InputMessageText(new TdApi.FormattedText(Text.bidiGenerateTestMessage(), new TdApi.TextEntity[0]), null, false), false, sendOptions, null));
    } else if (viewId == R.id.btn_nggramSendWithEffect) { // NGgram: message effects
      com.dpkydv.nggram.chats.NggramMessageEffects.pick(this, effectId -> {
        ReplyInfo replyInfo = getCurrentReplyId();
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(getInputSuggestedPostInfo(replyInfo), false);
        pickDateOrProceed(sendOptions, (modifiedSendOptions, disableMarkdown) -> {
          modifiedSendOptions.effectId = effectId; // the send paths carry it over their own copies (nggramKeepEffect)
          nggramUndoBypass = true; // the effect plays as the message goes out: it doesn't wait (Undo send)
          try {
            send(modifiedSendOptions, true);
          } finally {
            nggramUndoBypass = false;
          }
        });
      });
    } else if (viewId == R.id.btn_nggramShowLinkPreview) { // NGgram: link previews off
      draftContext.nggramShowPreview();
      updateReplyBarVisibility(true);
      inputView.setTextChangedSinceChatOpened(true);
    } else if (viewId == R.id.btn_nggramArticle) { // NGgram: the article editor
      com.dpkydv.nggram.chats.NggramArticleEditor.open(this);
    } else if (viewId == R.id.btn_nggramAiEditor) { // NGgram: Telegram's AI editor
      com.dpkydv.nggram.chats.NggramAiTools.openEditor(this);
    } else if (viewId == R.id.btn_nggramUndoSendNow) { // NGgram: Undo send
      pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> {
        com.dpkydv.nggram.chats.NggramUndoSend.sendNow(this);
        nggramUndoBypass = true;
        try {
          send(sendOptions, true);
        } finally {
          nggramUndoBypass = false;
        }
      });
    } else if (viewId == R.id.btn_nggramUndoSendDebugCrashHold) {
      com.dpkydv.nggram.chats.NggramUndoSend.debugCrashAfterHold();
      UI.showToast("The next message that waits crashes the app", Toast.LENGTH_SHORT);
    } else if (viewId == R.id.btn_nggramUndoSendDebugCrashSend) {
      com.dpkydv.nggram.chats.NggramUndoSend.debugCrashAfterSend();
      UI.showToast("The app crashes once the next waiting message is sent", Toast.LENGTH_SHORT);
    } else if (viewId == R.id.btn_nggramUndoSendDebugFailRestore) {
      com.dpkydv.nggram.chats.NggramUndoSend.debugFailDraftRestore();
      UI.showToast("The next draft restore after a crash fails", Toast.LENGTH_SHORT);
    }
    return true;
  }

  public void pickDateOrProceed (@NonNull TdApi.MessageSendOptions initialSendOptions, TdlibUi.SimpleSendCallback sendCallback) {
    if (initialSendOptions.schedulingState == null && areScheduledOnly()) {
      tdlib().ui().showScheduleOptions(this, getChatId(), false, (modifiedSendOptions, disableMarkdown) -> {
        if (!isDestroyed()) {
          sendCallback.onSendRequested(modifiedSendOptions, disableMarkdown);
        }
      }, null, null);
    } else {
      sendCallback.onSendRequested(initialSendOptions, false);
    }
  }

  @Override
  public boolean allowThemeChanges () {
    return !inWallpaperMode();
  }

  @Override
  public View getViewForApplyingOffsets () {
    return /*pagerContentView != null ? null : */topBar;
  }

  @Override
  protected boolean shouldApplyPlayerMargin () {
    return false; // pagerContentView != null;
  }

  @Override
  protected boolean applyPlayerOffset (float factor, float top) {
    if (super.applyPlayerOffset(factor, top)) {
      if (messagesView != null) {
        messagesView.invalidateDate();
      }
      if (topBar != null) {
        // NGgram: the band slides in or out, and what sits below it moves with the bars: the corners, the side tabs, the
        // list of members in search and the media tabs of Saved Messages
        nggramOnBarsMoved();
        nggramApplyBandToSearchMembers();
        iterateMediaTabs(this::nggramApplyBandToMediaTab);
      }
      return true;
    }
    return false;
  }

  /** NGgram: the bottom of the call / audio band as applied to this chat (topBar moves with it, {@link #applyPlayerOffset}). */
  private int nggramAppliedBand () {
    return topBar != null ? Math.round(topBar.getTranslationY()) : 0;
  }

  /**
   * NGgram: a media tab of Saved Messages starts below the call / audio band (its first row was under it and could not be
   * scrolled out). It moves as a whole, so what goes past the bottom is added to the room under its last row, only once
   * the band rests: no layout while it slides.
   */
  private void nggramApplyBandToMediaTab (SharedBaseController<?> c) {
    final int band = nggramAppliedBand();
    final View view = c.getValue();
    if (view.getTranslationY() != band) {
      view.setTranslationY(band);
    }
    final int room = nggramBandRests() ? band : 0;
    c.setBottomInset(extraBottomInset + room, extraBottomInsetWithoutIme + room);
  }

  /** NGgram: the call / audio band is gone or fully out, not on its way. */
  private boolean nggramBandRests () {
    final int band = nggramAppliedBand();
    return band == 0 || band == org.thunderdog.challegram.navigation.HeaderFilling.playerBandSize();
  }

  /** NGgram: the members to search messages from: between the call / audio band and the keyboard or navigation bar. */
  private void nggramApplyBandToSearchMembers () {
    if (searchByUserViewWrapper != null && nggramBandRests()) { // a layout: once the band rests
      searchByUserViewWrapper.nggramSetInsets(nggramAppliedBand(), extraBottomInset);
    }
  }

  private WallpaperView wallpaperView;
  private RecyclerView wallpapersList;

  public WallpaperView wallpaper () {
    return wallpaperView;
  }

  @Override
  public void performComplexPhotoOpen () {
    long headerChatId = getHeaderChatId();
    TdApi.Chat chat = headerChatId == this.chat.id ? this.chat : tdlib.chat(headerChatId);
    if (chat != null && chat.photo != null && !TD.isFileEmpty(chat.photo.small)) {
      MediaViewController.openFromChat(this, chat, headerCell);
    }
  }

  public final boolean needTabs () {
    return isSelfChat() && !isInForceTouchMode() && !inPreviewMode() && !areScheduledOnly();
  }

  public float getPagerScrollOffsetInPixels () {
    return getValue().getMeasuredWidth() * pagerScrollOffset;
  }

  public float getPagerScrollOffset () {
    return pagerScrollOffset;
  }

  public void onKnownMessageCountChanged (long chatId, int knownMessageCount) {
    if (getChatId() == chatId) {
      if (previewMode == PREVIEW_MODE_SEARCH && (previewSearchSender != null || previewSearchFilter != null)) {
        updateSearchSubtitle();
      }
      // TODO other cases?
    }
  }

  private void updateSearchSubtitle () {
    int totalCount = manager != null ? manager.getKnownTotalMessageCount() : -1;

    if (previewSearchFilter != null) {
      if (Td.isPinnedFilter(previewSearchFilter)) {
        if (totalCount > 0) {
          headerCell.setForcedSubtitle(Lang.pluralBold(R.string.XPinnedMessages, totalCount));
        } else {
          headerCell.setForcedSubtitle(Lang.getString(R.string.PinnedMessages));
        }
      }
      return;
    }

    if (totalCount > 0) {
      if (tdlib.isSelfSender(previewSearchSender)) {
        headerCell.setForcedSubtitle(Lang.pluralBold(R.string.XFoundMessagesFromSelf, totalCount));
      } else {
        headerCell.setForcedSubtitle(Lang.pluralBold(previewSearchSender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR ? R.string.XFoundMessagesFromUser : R.string.XFoundMessagesFromChat, totalCount, tdlib.senderName(previewSearchSender, true)));
      }
    } else {
      if (tdlib.isSelfSender(previewSearchSender)) {
        headerCell.setForcedSubtitle(Lang.getString(R.string.FoundMessagesFromSelf));
      } else {
        headerCell.setForcedSubtitle(Lang.getStringBold(previewSearchSender.getConstructor() == TdApi.MessageSenderUser.CONSTRUCTOR ? R.string.FoundMessagesFromUser : R.string.FoundMessagesFromChat, tdlib.senderName(previewSearchSender, true)));
      }
    }
  }

  private void updateMessageThreadSubtitle () {
    if (messageThread == null)
      return;
    if (areScheduled) {
      headerCell.setForcedSubtitle(com.dpkydv.nggram.appearance.NggramR5Chat.on() ? com.dpkydv.nggram.appearance.NggramR5Chat.scheduledMessages() : Lang.lowercase(Lang.getString(R.string.ScheduledMessages))); // NGgram M3E: sentence case
    } else {
      headerCell.setForcedSubtitle(messageThread.chatHeaderSubtitle());
    }
  }

  private void updateForcedSubtitle () {
    if (messageThread != null) {
      updateMessageThreadSubtitle();
    } else if (areScheduled) {
      if (com.dpkydv.nggram.appearance.NggramR5Chat.on()) {
        headerCell.setForcedSubtitle(isSelfChat() ? Lang.getString(R.string.Reminders) : com.dpkydv.nggram.appearance.NggramR5Chat.scheduledMessages()); // NGgram M3E: sentence case
      } else
      headerCell.setForcedSubtitle(Lang.lowercase(Lang.getString(isSelfChat() ? R.string.Reminders : R.string.ScheduledMessages)));
    } else {
      headerCell.setForcedSubtitle(null);
    }
  }

  @Override
  public boolean supportsBottomInset () {
    return !isInForceTouchMode();
  }

  @Override
  protected void onBottomInsetChanged (int extraBottomInset, int extraBottomInsetWithoutIme, boolean isImeInset) {
    super.onBottomInsetChanged(extraBottomInset, extraBottomInsetWithoutIme, isImeInset);
    nggramUpdateBottomGap(); // NGgram M3E: the gap under the composer row follows the navigation bar
    if (emojiKeyboardFrameLayout != null) {
      emojiKeyboardFrameLayout.setExtraBottomInset(extraBottomInset, extraBottomInsetWithoutIme);
    }
    final int nggramRoomBefore = bottomWrap != null ? bottomWrap.getPaddingBottom() : 0;
    updateBottomWrapOffset();
    if (nggramImePreparing && bottomWrap != null && nggramCanSlideWithIme()) {
      nggramSetImeListRoom(Math.max(0, bottomWrap.getPaddingBottom() - nggramRoomBefore)); // NGgram: before this layout pass
    }
    iterateMediaTabs(this::nggramApplyBandToMediaTab); // NGgram: + the room of the call / audio band over the tab
    nggramApplyBandToSearchMembers(); // NGgram
    Views.setLayoutHeight(bottomBar, Screen.dp(48f) + nggramBarInsetWithoutIme() + nggramBottomBarRoom() * 2);
    Views.setPaddingBottom(bottomBar, nggramBarInsetWithoutIme() + nggramBottomBarRoom());
    checkScrollButtonOffsets();
    nggramLastBottomInset = nggramBarInset(); // NGgram: the full-height side tabs' last tabs clear the navigation bar or keyboard (and, in Expressive, the rounded corner like the composer)
    if (nggramSideTabs != null) {
      nggramSideTabs.nggramSetBottomInset(nggramRailFullHeight() ? nggramLastBottomInset : 0);
    }
    updateMessagesViewInset();
    onMessagesFrameChanged();
    if (searchControlsForChannel) {
      Views.setLayoutHeight(searchControlsLayout, Screen.dp(48f) + nggramBarInset());
    }
    Views.setPaddingBottom(searchControlsReveal, nggramBarInset());
    if (searchControlsLayout != null && needSearchControlsTranslate()) {
      searchControlsLayout.setTranslationY((Screen.dp(49f) + nggramBarInset()) * (1f - searchControlsFactor));
    }
    updateSearchControlsInset();
    updateCommandKeyboardHeight();
  }

  // NGgram M3E: the gap under the composer row and the bars that take its place (the Join / Mute bar, the search bar)
  // while the keyboard is down: 8dp above the navigation bar and clear of the display's rounded corners
  // (NggramM3Composer.bottomGap). -1 while unknown or with Expressive design off: the system inset then, as before.
  private int nggramBottomGap = -1;

  /** NGgram: the chats that keep the gap (as the M3E corners view): not the wallpaper and text size previews or a peek. */
  private boolean nggramBottomGapOn () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && !isInForceTouchMode() && (previewMode == PREVIEW_MODE_NONE || previewMode == PREVIEW_MODE_EVENT_LOG || previewMode == PREVIEW_MODE_SEARCH);
  }

  /** NGgram: the bottom inset of the composer row and the bars without the keyboard: the gap when it is larger. */
  private int nggramBarInsetWithoutIme () {
    return nggramBottomGapOn() && nggramBottomGap >= 0 ? Math.max(extraBottomInsetWithoutIme, nggramBottomGap) : extraBottomInsetWithoutIme;
  }

  /** NGgram: the bottom inset of the composer row and the bars: the keyboard's while it is up (it covers the corners). */
  private int nggramBarInset () {
    return !nggramBottomGapOn() || extraBottomInset > extraBottomInsetWithoutIme ? extraBottomInset : nggramBarInsetWithoutIme();
  }

  /** NGgram: measures the gap again (the navigation bar, the display and its corners); true when it changed. */
  private boolean nggramUpdateBottomGap () {
    final int gap = nggramBottomGapOn() ? com.dpkydv.nggram.appearance.NggramM3Composer.bottomGap(contentView, context().getWindow().getDecorView(), extraBottomInsetWithoutIme) : -1;
    if (nggramBottomGap != gap) {
      nggramBottomGap = gap;
      return true;
    }
    return false;
  }

  /**
   * NGgram: moves the composer row, the bars in its place, the buttons over the messages and the list's end to the
   * gap: the bars' part of onBottomInsetChanged. That one does not run while the inset stays 0 (the gesture hint
   * hidden), nor when only the display changes (the Fold's two screens have different corners).
   */
  private void nggramApplyBottomGap () {
    updateBottomWrapOffset();
    nggramLastBottomInset = nggramBarInset(); // the full-height side tabs end level with the lifted composer
    if (nggramSideTabs != null) {
      nggramSideTabs.nggramSetBottomInset(nggramRailFullHeight() ? nggramLastBottomInset : 0);
    }
    Views.setLayoutHeight(bottomBar, Screen.dp(48f) + nggramBarInsetWithoutIme() + nggramBottomBarRoom() * 2);
    Views.setPaddingBottom(bottomBar, nggramBarInsetWithoutIme() + nggramBottomBarRoom());
    checkScrollButtonOffsets();
    updateMessagesViewInset();
    onMessagesFrameChanged();
    if (searchControlsForChannel) {
      Views.setLayoutHeight(searchControlsLayout, Screen.dp(48f) + nggramBarInset());
    }
    Views.setPaddingBottom(searchControlsReveal, nggramBarInset());
    if (searchControlsLayout != null && needSearchControlsTranslate()) {
      searchControlsLayout.setTranslationY((Screen.dp(49f) + nggramBarInset()) * (1f - searchControlsFactor));
    }
    updateSearchControlsInset();
  }

  private void updateSearchControlsInset () {
    if (searchControlsLayout != null) {
      for (int i = 0; i < searchControlsLayout.getChildCount(); i++) {
        View view = searchControlsLayout.getChildAt(i);
        if (view != null && view != searchControlsReveal) {
          Views.setBottomMargin(view, nggramBarInset() / 2);
        }
      }
    }
  }

  private void updateMessagesViewInset () {
    final boolean box = bottomWrap != null && bottomWrap.getVisibility() == View.VISIBLE;
    final int under = box ? nggramUnderBoxRoom() : 0; // NGgram: Frosted bars
    int inset = box ? under : nggramBarInset();
    int appliedInset = Views.getAppliedBottomInset(messagesView);
    if (inset != appliedInset || under != nggramUnderBox) {
      manager.maintainScrollPositionAndOffset(() -> {
        final boolean moved = nggramSetUnderBox(under);
        return Views.applyBottomInset(messagesView, inset) || moved;
      });
    }
    nggramSyncBoxFrost();
  }

  // NGgram: Frosted bars: the message box is see-through too. The list goes on under it: it is laid out that much taller (a
  // negative margin under it) and keeps the same room free at its end (its padding), so messages rest, scroll and count as
  // read exactly where they do above a solid box. The box's row draws what is behind it, blurred, for all of its parts.

  /** How far the list reaches under the top of the message box, px; 0 while the box is solid. */
  private int nggramUnderBox;

  public int nggramUnderBox () {
    return nggramUnderBox;
  }

  /** The list lies under the message box's views in this chat (always then, see-through or not), so it can go on below it. */
  private boolean nggramListBelowBox () {
    return previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode() && com.dpkydv.nggram.appearance.NggramFrost.isAvailable();
  }

  private boolean nggramBoxFrosted () {
    return nggramListBelowBox() && com.dpkydv.nggram.NggramSettings.instance().frostedBars();
  }

  private int nggramUnderBoxRoom () {
    // The row, what is under it, and a few more lines of text: a taller box shows the chat's background further down
    return nggramBoxFrosted() ? Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()) + nggramBarInsetWithoutIme() + Screen.dp(72f) : 0;
  }

  private boolean nggramSetUnderBox (int px) {
    if (nggramUnderBox == px) {
      return false;
    }
    nggramUnderBox = px;
    Views.setBottomMargin(messagesView, -px);
    if (inputView != null) {
      inputView.invalidate(); // its field is see-through too
    }
    return true;
  }

  private void nggramSyncBoxFrost () {
    if (bottomSpace != null) {
      bottomSpace.setAlpha(nggramUnderBox > 0 ? 0f : 1f); // the row's background covers its place
    }
    nggramSyncReplyBarAlpha();
  }

  /** The reply bar waits behind the message box, which shows it when it is see-through. */
  private void nggramSyncReplyBarAlpha () {
    if (replyBarView != null) {
      final float alpha = nggramUnderBox > 0 && getReplyOffset() <= 0f ? 0f : 1f;
      if (replyBarView.getAlpha() != alpha) {
        replyBarView.setAlpha(alpha);
      }
    }
  }

  /** The message box's surface: solid, or with Frosted bars on what is behind it. */
  private static final class NggramBoxBackground extends android.graphics.drawable.Drawable {
    private final com.dpkydv.nggram.appearance.NggramFrost.Panel frost;
    private final android.graphics.RectF rect = new android.graphics.RectF();
    private final android.graphics.Path path = new android.graphics.Path();

    NggramBoxBackground (View view) {
      this.frost = new com.dpkydv.nggram.appearance.NggramFrost.Panel(view).insidePopup();
    }

    @Override
    public void draw (@NonNull Canvas c) {
      final int color = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE);
      rect.set(getBounds());
      path.rewind();
      path.addRect(rect, android.graphics.Path.Direction.CW);
      if (!frost.draw(c, path, rect, color)) {
        c.drawRect(rect, Paints.fillingPaint(color));
      }
    }

    @Override
    public void setAlpha (int alpha) { }

    @Override
    public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity () {
      return android.graphics.PixelFormat.TRANSLUCENT;
    }
  }

  @Override
  protected View onCreateView (final Context context) {
    if (!isInForceTouchMode()) {
      UI.setSoftInputMode(UI.getContext(context), Config.DEFAULT_WINDOW_PARAMS);
    }

    contentView = new MessagesLayout(context);
    contentView.setController(this);
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    RelativeLayout.LayoutParams params;

    headerCell = new ChatHeaderView(context, tdlib, this);
    headerCell.setPhotoOpenCallback(this);
    switch (previewMode) {
      case PREVIEW_MODE_EVENT_LOG: {
        headerCell.setForcedSubtitle(com.dpkydv.nggram.appearance.NggramR5Chat.on() ? Lang.getString(R.string.EventLogAllEvents) : Lang.lowercase(Lang.getString(R.string.EventLogAllEvents))); // NGgram M3E: sentence case
        break;
      }
      case PREVIEW_MODE_SEARCH: {
        if (messageTopicId instanceof TdApi.MessageTopicSavedMessages) {
          // NGgram: Saved Messages by chat
          headerCell.setForcedSubtitle(com.dpkydv.nggram.chats.NggramSavedTopics.title(tdlib, com.dpkydv.nggram.chats.NggramSavedTopics.find(tdlib, ((TdApi.MessageTopicSavedMessages) messageTopicId).savedMessagesTopicId)));
        } else if (previewSearchSender != null || previewSearchFilter != null) {
          updateSearchSubtitle();
        } else {
          headerCell.setForcedSubtitle(Lang.getString(R.string.FoundMessagesQuery, previewSearchQuery));
          headerCell.setCallback(this);
        }
        break;
      }
      case PREVIEW_MODE_WALLPAPER_OBJECT: {
        headerDoubleCell = new DoubleHeaderView(context);
        headerDoubleCell.setThemedTextColor(this);
        headerDoubleCell.initWithMargin(Screen.dp(12f), true);
        headerDoubleCell.setTitle(getName());
        if (getArguments().wallpaperObject.document != null) {
          headerDoubleCell.setSubtitle(Strings.buildSize(getArguments().wallpaperObject.document.document.size));
        } else if (getArguments().wallpaperObject.type.getConstructor() == TdApi.BackgroundTypePattern.CONSTRUCTOR) {
          headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypePattern));
        } else if (getArguments().wallpaperObject.type.getConstructor() == TdApi.BackgroundTypeFill.CONSTRUCTOR) {
          TdApi.BackgroundTypeFill filledWp = (TdApi.BackgroundTypeFill) getArguments().wallpaperObject.type;

          switch (filledWp.fill.getConstructor()) {
            case TdApi.BackgroundFillGradient.CONSTRUCTOR:
              headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypeGradient));
              break;
            case TdApi.BackgroundFillFreeformGradient.CONSTRUCTOR:
              headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypeMulticolor));
              break;
            case TdApi.BackgroundFillSolid.CONSTRUCTOR:
              headerDoubleCell.setSubtitle(Lang.getString(R.string.ChatBackgroundTypeSolid));
              break;
            default:
              throw new UnsupportedOperationException(filledWp.fill.toString());
          }
        }
        break;
      }
      default: {
        break;
      }
    }
    headerCell.initWithController(this, true);

    wallpaperView = new WallpaperView(context, manager, tdlib);
    if (previewMode == PREVIEW_MODE_WALLPAPER_OBJECT) {
      wallpaperView.initWithCustomWallpaper(new TGBackground(tdlib, getArguments().wallpaperObject));
    } else {
      wallpaperView.initWithSetupMode(previewMode == PREVIEW_MODE_WALLPAPER);
    }
    wallpaperView.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    addThemeInvalidateListener(wallpaperView);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    MessagesLayoutManager messagesManager;

    messagesManager = new MessagesLayoutManager(context, RecyclerView.VERTICAL, true);
    messagesManager.setManager(manager);

    messagesView = (MessagesRecyclerView) Views.inflate(context(), R.layout.recycler_messages, contentView);
    if (isInForceTouchMode()) {
      messagesView.setVerticalScrollBarEnabled(false);
    }
    addThemeInvalidateListener(messagesView);
    messagesView.setId(R.id.msg_list);
    messagesView.setManager(manager);
    messagesView.setController(this);
    if (!isInForceTouchMode()) {
      messagesView.nggramSetPullToNext(nggramPull = new com.dpkydv.nggram.chats.NggramPullToNext(nggramPullHost, messagesView)); // NGgram
    }
    messagesView.setHasFixedSize(true);
    messagesView.setLayoutManager(messagesManager);
    nggramSetupMessageDragSelect(); // NGgram: swipe to select
    messagesView.setLayoutParams(params);
    Views.setScrollBarPosition(messagesView);
    if (Config.HARDWARE_MESSAGES_LIST) {
      Views.setLayerType(messagesView, View.LAYER_TYPE_HARDWARE);
    }

    manager.modifyRecycler(messagesView, messagesManager);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);

    bottomSpace = new FillingSpace(context);
    bottomSpace.setLayoutParams(params);
    bottomSpace.setThemedBackground(ColorId.filling, this);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);

    bottomWrap = new LinearLayout(context) {
      int lastHeight;

      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        updateButtonsY();
      }

      @Override
      protected void onLayout (boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        updateButtonsY();
      }

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        return super.onTouchEvent(event) || nggramUnderBox > 0; // NGgram: not to the messages that go on under it
      }
    };
    if (nggramListBelowBox()) {
      bottomWrap.setBackground(new NggramBoxBackground(bottomWrap)); // NGgram: Frosted bars
      addThemeInvalidateListener(bottomWrap);
    }
    bottomWrap.setId(R.id.msg_bottom);
    bottomWrap.setOrientation(LinearLayout.VERTICAL);
    bottomWrap.setMinimumHeight(nggramComposerRowPx = Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    bottomWrap.setLayoutParams(params);

    if (previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode()) {
      inputView = new InputView(context, tdlib, this) {
        @Override
        protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
          super.onMeasure(widthMeasureSpec, heightMeasureSpec);
          updateButtonsY();
        }

        @Override
        protected void onLayout (boolean changed, int left, int top, int right, int bottom) {
          super.onLayout(changed, left, top, right, bottom);
          updateButtonsY();
        }

        @Override
        public boolean onTouchEvent (MotionEvent event) {
          boolean r = super.onTouchEvent(event);
          inputViewDisabledClickHelper.onTouchEvent(this, event);
          if (emojiKeyboardFrameLayout != null) {
            emojiKeyboardFrameLayout.contentView.textFormattingLayout.onInputViewTouchEvent(event);
          }
          return r;
        }
      };
      inputView.setNoPersonalizedLearning(Settings.instance().needsIncognitoMode(chat));
      inputView.setId(R.id.msg_input);
      com.dpkydv.nggram.layout.NggramDragDrop.attachChat(this, contentView, inputView); // NGgram: drop onto the chat, paste files
      inputView.setTextColor(Theme.textAccentColor());
      addThemePaintColorListener(inputView.getPlaceholderPaint(), ColorId.textPlaceholder);
      addThemeTextColorListener(inputView, ColorId.text);
      inputView.setHintTextColor(Theme.textPlaceholderColor());
      addThemeHintTextColorListener(inputView, ColorId.textPlaceholder);
      inputView.setLinkTextColor(Theme.textLinkColor());
      addThemeLinkTextColorListener(inputView, ColorId.textLink);
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        inputView.setBackground(new NggramInputFieldBackground()); // NGgram: Material 3 Expressive input field
        addThemeInvalidateListener(inputView);
        inputView.nggramSetM3Composer(); // bodyLarge, centred line, 16dp end gap, primary cursor
      } else
      ViewSupport.setThemedBackground(inputView, ColorId.filling, this);
      inputView.setHighlightColor(Theme.fillingTextSelectionColor());
      addThemeHighlightColorListener(inputView, ColorId.textSelectionHighlight);
      bindLocaleChanger(inputView.setController(this));
      if (inPreviewMode) {
        inputView.setEnabled(false);
        inputView.setInputPlaceholder(R.string.Message);
      }
      inputView.setSelectionChangeListener(this);
      inputView.setSpanChangeListener(this::onInputSpansChanged);
      nggramUpdateInputEndPadding(); // NGgram: room for the attach button kept while typing
    }

    if (!inPreviewMode) {
      params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f));
      params.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);

      replyBarView = new ReplyBarView(context(), tdlib);
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        // NGgram: Material 3 Expressive: the reply preview is a block joined to the composer field
        replyBarView.setBackground(new com.dpkydv.nggram.appearance.NggramM3Chat.ComposerBlockDrawable(replyBarView, new com.dpkydv.nggram.appearance.NggramM3Chat.TrailingSource() {
          @Override
          public boolean hasTrailingButton () {
            return nggramHasTrailingButton();
          }

          @Override
          public float fieldEndPx () {
            return nggramFieldEndPx();
          }
        }));
        int blockInset = com.dpkydv.nggram.appearance.NggramM3Chat.composerBlockEndInset();
        replyBarView.setPadding(Lang.rtl() ? blockInset : 0, 0, Lang.rtl() ? 0 : blockInset, 0);
        addThemeInvalidateListener(replyBarView);
      } else
      ViewSupport.setThemedBackground(replyBarView, ColorId.filling, this);
      replyBarView.setId(R.id.msg_bottomReply);
      replyBarView.setAnimationsDisabled(true);
      replyBarView.initWithCallback(this, this);
      replyBarView.setOnClickListener(this);
      replyBarView.setLayoutParams(params);
    }

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    params.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);

    topBar = new CollapseListView(context);
    topBar.setLayoutParams(params);
    topBar.setTotalHeightChangeListener(listView -> nggramOnBarsMoved()); // NGgram, frame drops: was onMessagesFrameChanged() on every step

    // NGgram: 48dp with Expressive design (LiveLocationHelper.height()), like the other cards of the group: a 36dp card
    // became a full stadium (its 20dp corners clamped to 17dp) and cut its buttons' state layers flat
    int liveLocationHeight = LiveLocationHelper.height();
    liveLocationView = new View(context) {
      @Override
      public boolean onTouchEvent (MotionEvent e) {
        return liveLocation != null && liveLocation.onTouchEvent(e);
      }

      @Override
      protected void onDraw (Canvas c) {
        if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) { // NGgram: the Material 3 Expressive card is the background
          c.drawRect(0, 0, getMeasuredWidth(), Screen.dp(36f), Paints.fillingPaint(Theme.fillingColor()));
        }
        if (liveLocation != null) {
          liveLocation.draw(c, 0);
        }
      }
    };
    liveLocationView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, liveLocationHeight));
    addThemeInvalidateListener(liveLocationView);

    int actionBarHeight = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 48f : 36f); // NGgram: 48dp cards, as above
    actionView = new TopBarView(context);
    actionView.setDismissListener(barView ->
      dismissActionBar()
    );
    actionView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, actionBarHeight));
    actionView.addThemeListeners(this);

    // NGgram: "Translating from …" while the chat is auto-translated
    nggramTranslateBar = new com.dpkydv.nggram.chats.NggramAutoTranslateBar(context, this, v -> nggramShowAutoTranslateOptions(), v -> nggramStopAutoTranslate());
    com.dpkydv.nggram.chats.NggramAutoTranslate.addListener(nggramTranslateListener);

    // NGgram: the bot connected to Telegram Business, in a chat it works in
    nggramBizBotBar = new com.dpkydv.nggram.business.NggramBusinessBotBar(context, this);

    int requestsViewHeight = Screen.dp(48f);
    requestsView = new JoinRequestsView(context, tdlib);
    requestsView.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, requestsViewHeight));
    requestsView.setOnClickListener(v -> ModernActionedLayout.showJoinRequests(this, chat.id, requestsView.getInfo()));
    requestsView.setOnDismissRunnable(() -> tdlib.settings().dismissRequests(chat.id, requestsView.getInfo()));
    tdlib.settings().addJoinRequestsDismissListener(this);
    RippleSupport.setSimpleWhiteBackground(requestsView, this);
    Views.setClickable(requestsView);

    toastAlertView = new CustomTextView(context, tdlib);
    toastAlertItem = new CollapseListView.Item() {
      @Override
      public int getVisualHeight () {
        return toastAlertView.getCurrentHeight(toastAlertView.getMeasuredWidth());
      }

      @Override
      public boolean allowCollapse () {
        return false;
      }

      @Override
      public View getValue () {
        return toastAlertView;
      }
    };
    toastAlertView.setTextSize(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 14f : 15f); // NGgram: bodyMedium on its Material 3 Expressive card
    addThemeTextAccentColorListener(toastAlertView);
    ViewSupport.setThemedBackground(toastAlertView, ColorId.filling, this);
    toastAlertView.setTextColorId(ColorId.text);
    toastAlertView.setPadding(Screen.dp(16f), Screen.dp(8f), Screen.dp(16f), Screen.dp(8f));
    toastAlertView.setHeightChangeListener((v, newHeight) -> topBar.notifyItemHeightChanged(toastAlertItem));

    pinnedMessagesBar = new PinnedMessagesBar(context, true) {
      @Override
      protected void onViewportChanged () {
        super.onViewportChanged();
        topBar.notifyItemHeightChanged(pinnedMessagesItem);
      }
    };
    pinnedMessagesBar.setAnimationsDisabled(true);
    pinnedMessagesBar.nggramSetHeld(true); // NGgram: list changes wait until this chat is focused (nggramOnFocusSettled)
    pinnedMessagesBar.initialize(this);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: on its Material 3 Expressive card the list starts 8dp in, so the line keeps 20dp from the card's start
      // and the text its 28dp (the chevron and the "Show pinned list" row stay on the card's edges)
      pinnedMessagesBar.setPadding(Screen.dp(8f), 0, 0, 0);
    }
    pinnedMessagesBar.setMessageListener(new PinnedMessagesBar.MessageListener() {
      @Override
      public void onMessageClick (PinnedMessagesBar view, TdApi.Message message, TdApi.InputTextQuote quote) {
        highlightMessage(new MessageId(message.chatId, message.id));
      }

      @Override
      public void onDismissRequest (PinnedMessagesBar view) {
        dismissPinnedMessage();
      }

      @Override
      public void onShowAllRequest (PinnedMessagesBar view) {
        MessagesController c = new MessagesController(context, tdlib);
        c.setArguments(nggramInChannelTopic() ? new Arguments(null, chat, messageTopicId, new TdApi.SearchMessagesFilterPinned()) : // NGgram: this person's
          new Arguments(null, chat, null, null, new TdApi.SearchMessagesFilterPinned()));
        navigateTo(c);
      }
    });
    pinnedMessagesItem = new CollapseListView.Item() {
      @Override
      public int getVisualHeight () {
        return pinnedMessagesBar.getTotalHeight();
      }

      @Override
      public View getValue () {
        return pinnedMessagesBar;
      }

      @Override
      public void onCompletelyHidden () {
        pinnedMessagesBar.collapse(false);
      }
    };

    // NGgram: topic tabs of forums that use the tabs layout, above the messages or along their side.
    com.dpkydv.nggram.topics.ForumTabsView.Callback tabsCallback = new com.dpkydv.nggram.topics.ForumTabsView.Callback() {
      @Override
      public void onTabSelected (int tab) {
        nggramSwitchTab(tab);
      }

      @Override
      public void onTabLongPressed (TdApi.ForumTopic topic) {
        com.dpkydv.nggram.topics.NggramForums.showTopicOptions(MessagesController.this, chat, topic);
      }

      @Override
      public void onCreateTopicRequested () {
        com.dpkydv.nggram.topics.NggramForums.openTopicEditor(MessagesController.this, chat, null);
      }

      @Override
      public void onTogglePlacementRequested () {
        if (chat != null) {
          com.dpkydv.nggram.NggramSettings settings = com.dpkydv.nggram.NggramSettings.instance();
          settings.setForumTabsOnSide(tdlib.id(), chat.id, !com.dpkydv.nggram.topics.NggramForums.tabsOnSide(tdlib, chat.id));
          nggramUpdateTabs();
        }
      }
    };
    nggramTabs = new com.dpkydv.nggram.topics.ForumTabsView(context, tdlib, this, false);
    nggramTabs.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, com.dpkydv.nggram.topics.ForumTabsView.getBarHeight()));
    nggramTabs.setCallback(tabsCallback);
    nggramSideTabs = new com.dpkydv.nggram.topics.ForumTabsView(context, tdlib, this, true);
    RelativeLayout.LayoutParams sideParams = new RelativeLayout.LayoutParams(com.dpkydv.nggram.topics.ForumTabsView.getSideWidth(), ViewGroup.LayoutParams.MATCH_PARENT);
    sideParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM); // nggramApplyRailLayout: a full-height column, or a floating card above the composer
    sideParams.addRule(Lang.rtl() ? RelativeLayout.ALIGN_PARENT_RIGHT : RelativeLayout.ALIGN_PARENT_LEFT);
    nggramSideTabs.setLayoutParams(sideParams);
    nggramSideTabs.setVisibility(View.GONE);
    nggramSideTabs.setCallback(tabsCallback);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: both strips follow the app bar colour (selection and search included), as the card backing and the corners do
      final com.dpkydv.nggram.appearance.NggramM3Chat.ColorSource appBarColor = this::nggramAppBarColor;
      // On top the tabs are a card of the bar stack (below): their edge fades take the card's colour
      nggramTabs.nggramSetAppBarColor(() -> topBar != null && topBar.nggramIsGlass() ? 0 : // see-through: nothing to fade into
        com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER_HIGH));
      nggramSideTabs.nggramSetAppBarColor(appBarColor);
    }

    nggramTabsItem = new CollapseListView.ViewItem(nggramTabs, com.dpkydv.nggram.topics.ForumTabsView.getBarHeight());
    // NGgram: Saved Messages tags (official Telegram's), a chip row in the same bar stack
    nggramSavedTags = new com.dpkydv.nggram.chats.NggramSavedTagsBar(context, tdlib);
    nggramSavedTags.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, com.dpkydv.nggram.chats.NggramSavedTagsBar.height())); // as the tabs: the bar stack takes the view's own height
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      ViewSupport.setThemedBackground(nggramSavedTags, ColorId.filling, this); // the bars' own surface: the chips lay straight on the messages (a card with Expressive design)
    }
    nggramSavedTags.setCallback(new com.dpkydv.nggram.chats.NggramSavedTagsBar.Callback() {
      @Override
      public void onTagClick (@NonNull TdApi.SavedMessagesTag tag) {
        nggramSelectSavedTag(tag.tag);
      }

      @Override
      public void onTagLongClick (@NonNull TdApi.SavedMessagesTag tag) {
        nggramRenameSavedTag(tag);
      }
    });
    nggramSavedTagsItem = new CollapseListView.ViewItem(nggramSavedTags, com.dpkydv.nggram.chats.NggramSavedTagsBar.height());
    // NGgram: the topic tabs on top are a card of the Material 3 Expressive group (with the pinned message and the other
    // bars), so they stand apart from the app bar instead of reading as part of it
    topBar.initWithList(new CollapseListView.Item[] {
      // TODO voice chat bar
      nggramTabsItem,
      nggramSavedTagsItem,
      pinnedMessagesItem,
      requestsItem = new CollapseListView.ViewItem(requestsView, requestsViewHeight),
      liveLocationItem = new CollapseListView.ViewItem(liveLocationView, liveLocationHeight),
      actionItem = new CollapseListView.ViewItem(actionView, actionBarHeight),
      nggramBizBotItem = new CollapseListView.ViewItem(nggramBizBotBar, com.dpkydv.nggram.business.NggramBusinessBotBar.height()),
      nggramTranslateItem = new CollapseListView.ViewItem(nggramTranslateBar, com.dpkydv.nggram.chats.NggramAutoTranslateBar.height()),
      toastAlertItem
    }, this);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive: the cards sit on an opaque band in the app bar color
      topBar.nggramSetBackingColor(this::nggramAppBarColor);
      addThemeInvalidateListener(topBar);
    }

    // Mention button

    params = new RelativeLayout.LayoutParams(Screen.dp(118f), Screen.dp(74f));
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    mentionButtonWrap = new FrameLayoutFix(context);
    mentionButtonWrap.setLayoutParams(params);
    setMentionButtonFactor(0f);

    final int padding = Screen.dp(4);
    FrameLayoutFix.LayoutParams fparams = FrameLayoutFix.newParams(Screen.dp(24f) * 2 + padding * 2, Screen.dp(24f) * 2 + padding * 2, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = params.bottomMargin = Screen.dp(16f) - padding;

    mentionButton = new CircleButton(context);
    mentionButton.setId(R.id.btn_mention);
    mentionButton.setOnClickListener(this);
    mentionButton.setOnLongClickListener(v -> {
      long chatId = getChatId();
      if (chatId != 0 && !isDestroyed()) {
        tdlib.send(new TdApi.ReadAllChatMentions(chatId), tdlib.typedOkHandler());
        return true;
      }
      return false;
    });
    addThemeInvalidateListener(mentionButton);
    mentionButton.init(R.drawable.baseline_alternate_email_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    mentionButton.setLayoutParams(fparams);
    mentionButtonWrap.addView(mentionButton);

    int buttonPadding = Screen.dp(24f);
    fparams = FrameLayoutFix.newParams(buttonPadding + fparams.width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.BOTTOM);
    fparams.bottomMargin = Screen.dp(24f) * 2 - Screen.dp(28f) / 2;

    mentionCountView = new CounterBadgeView(context);
    mentionCountView.setLayoutParams(fparams);
    mentionCountView.setPadding(buttonPadding, 0, 0, 0);
    addThemeInvalidateListener(mentionCountView);
    mentionButtonWrap.addView(mentionCountView);
    mentionButton.setTag(mentionCountView);

    // Scroll button

    params = new RelativeLayout.LayoutParams(Screen.dp(118f), Screen.dp(74f));
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    scrollToBottomButtonWrap = new FrameLayoutFix(context);
    scrollToBottomButtonWrap.setLayoutParams(params);
    scrollToBottomButtonWrap.setAlpha(0f);
    if (isInForceTouchMode()) {
      scrollToBottomButtonWrap.setTranslationY(-Screen.dp(16f) + Screen.dp(4f));
    }

    fparams = FrameLayoutFix.newParams(Screen.dp(24f) * 2 + padding * 2, Screen.dp(24f) * 2 + padding * 2, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = params.bottomMargin = Screen.dp(16f) - padding;

    scrollToBottomButton = new CircleButton(context());
    scrollToBottomButton.setId(R.id.btn_scroll);
    scrollToBottomButton.setOnClickListener(this);
    scrollToBottomButton.setOnLongClickListener(v -> {
      manager.scrollToStart(true);
      return true;
    });
    addThemeInvalidateListener(scrollToBottomButton);
    scrollToBottomButton.init(R.drawable.baseline_arrow_downward_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    scrollToBottomButton.setLayoutParams(fparams);
    scrollToBottomButtonWrap.addView(scrollToBottomButton);

    fparams = FrameLayoutFix.newParams(buttonPadding + fparams.width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.BOTTOM);
    fparams.bottomMargin = Screen.dp(24f) * 2 - Screen.dp(28f) / 2;

    unreadCountView = new CounterBadgeView(context);
    unreadCountView.setPadding(buttonPadding, 0, 0, 0);
    unreadCountView.setLayoutParams(fparams);
    addThemeInvalidateListener(unreadCountView);
    scrollToBottomButtonWrap.addView(unreadCountView);
    scrollToBottomButton.setTag(unreadCountView);

    // Reaction button

    params = new RelativeLayout.LayoutParams(Screen.dp(118f), Screen.dp(74f));
    params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);

    reactionsButtonWrap = new FrameLayoutFix(context);
    reactionsButtonWrap.setLayoutParams(params);

    fparams = FrameLayoutFix.newParams(Screen.dp(24f) * 2 + padding * 2, Screen.dp(24f) * 2 + padding * 2, Gravity.RIGHT | Gravity.BOTTOM);
    params.rightMargin = params.bottomMargin = Screen.dp(16f) - padding;

    reactionsButton = new CircleButton(context(), tdlib);
    reactionsButton.setId(R.id.btn_reaction);
    reactionsButton.setOnClickListener(this);
    addThemeInvalidateListener(reactionsButton);
    // NGgram: the M3 FAB's 24dp icon, as the scroll and mention FABs stacked with it
    reactionsButton.init(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? R.drawable.baseline_favorite_24 : R.drawable.baseline_favorite_20, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    reactionsButton.setLayoutParams(fparams);
    reactionsButton.setOnClickListener(this);
    reactionsButton.setOnLongClickListener(v -> {
      long chatId = getChatId();
      if (chatId != 0 && !isDestroyed()) {
        if (nggramInChannelTopic()) {
          tdlib.send(new TdApi.ReadAllDirectMessagesChatTopicReactions(chatId, ((TdApi.MessageTopicDirectMessages) messageTopicId).directMessagesChatTopicId), tdlib.typedOkHandler()); // NGgram: this person's
          return true;
        }
        tdlib.send(new TdApi.ReadAllChatReactions(chatId), tdlib.typedOkHandler());
        return true;
      }
      return false;
    });

    fparams = FrameLayoutFix.newParams(buttonPadding + fparams.width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.BOTTOM);
    fparams.bottomMargin = Screen.dp(24f) * 2 - Screen.dp(28f) / 2;

    reactionsCountView = new CounterBadgeView(context);
    reactionsCountView.setLayoutParams(fparams);
    reactionsCountView.setPadding(buttonPadding, 0, 0, 0);
    addThemeInvalidateListener(reactionsCountView);
    reactionsButton.setTag(reactionsCountView);
    reactionsButtonWrap.addView(reactionsButton);
    reactionsButtonWrap.addView(reactionsCountView);

    setReactionButtonFactor(0f);

    goToNextFoundMessageButtonBadge = new CircleCounterBadgeView(this, R.id.btn_search_next, this, null);
    goToNextFoundMessageButtonBadge.init(R.drawable.baseline_keyboard_arrow_up_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    goToNextFoundMessageButtonBadge.setTranslationX(CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH);
    goToNextFoundMessageButtonBadge.setTranslationY(Screen.dp(16 - 74));
    goToNextFoundMessageButtonBadge.setEnabled(false, false);

    goToPrevFoundMessageButtonBadge = new CircleCounterBadgeView(this, R.id.btn_search_prev, this, null);
    goToPrevFoundMessageButtonBadge.init(R.drawable.baseline_keyboard_arrow_down_24, 48f, 4f, ColorId.circleButtonChat, ColorId.circleButtonChatIcon);
    goToPrevFoundMessageButtonBadge.setTranslationX(CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH);
    goToPrevFoundMessageButtonBadge.setEnabled(false, false);
    searchNavigationButtonVisibleAnimator.setValue(false, false);
    nggramSetupChatFabs(); // NGgram

    searchByUserViewWrapper = new ChatSearchMembersView(context, this);
    searchByUserViewWrapper.setVisibility(View.GONE);
    searchByUserViewWrapper.setDelegate(new ChatSearchMembersView.Delegate() {
      @Override
      public void onSetMessageSender (@Nullable TdApi.MessageSender sender) {
        onSetSearchMessagesSenderId(sender);
        showSearchByUserView(false, true);
        searchChatMessages(getLastMessageSearchQuery());
      }

      @Override
      public void onClose () {
        showSearchByUserView(false, true);
      }
    });

    // Shadow & bottom controls

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(1f));
    params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
    bottomShadowView = SeparatorView.simpleSeparator(context, params, false);
    bottomShadowView.setAlignBottom();
    addThemeInvalidateListener(bottomShadowView);
    bottomShadowView.setId(R.id.msg_bottomShadow);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      bottomShadowView.setVisibility(View.GONE); // NGgram: no divider above the Material 3 Expressive input bar
    }

    params = new RelativeLayout.LayoutParams(Screen.dp(55f), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    } else {
      params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    }

    emojiButton = new ImageView(context);
    emojiButton.setId(R.id.msg_emoji);
    emojiButton.setScaleType(ImageView.ScaleType.CENTER);
    emojiButton.setImageResource(nggramEmojiIconRes = com.dpkydv.nggram.appearance.NggramIconPack.map(EmojiLayout.getTargetIcon(true)));
    emojiButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(emojiButton, ColorId.icon);
    emojiButton.setOnClickListener(this);
    emojiButton.setLayoutParams(params);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    } else {
      params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    }

    attachButtons = new AttachLinearLayout(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (inputView != null && getMeasuredWidth() > 0) {
          inputView.checkPlaceholderWidth();
        }
        if (messageSenderButton != null) {
          messageSenderButton.checkPosition();
        }
      }
    };
    attachButtons.setOrientation(LinearLayout.HORIZONTAL);
    attachButtons.setLayoutParams(params);

    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);

    messageSenderButton = new MessageSenderButton(context, this);
    messageSenderButton.setLayoutParams(params);
    messageSenderButton.setDelegate(new MessageSenderButton.Delegate() {
      @Override
      public void onClick () {
        openSetSenderPopup();
      }
    });
    messageSenderButton.setOnLongClickListener(v -> {
      if (canSelectSender()) {
        getChatAvailableMessagesSenders(() -> sendAsMenu.openMenu(messageSenderButton.getButtonView()));
      }
      return true;
    });

    final float ATTACH_BUTTONS_WIDTH = 47f;
    nggramAttachReversed = Lang.rtl(); // NGgram: before updateSilentButton, which uses it

    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));

    mediaButton = new CameraAccessImageView(context, this);
    mediaButton.setId(R.id.msg_attach);
    mediaButton.setScaleType(ImageView.ScaleType.CENTER);
    mediaButton.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.deproko_baseline_attach_26));
    mediaButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(mediaButton, ColorId.icon);
    mediaButton.setOnClickListener(this);
    mediaButton.setLayoutParams(lp);

    // NGgram: the attach button that stays next to the send button while typing (Message box buttons). Same id and
    // click as the row's attach button, which hides while this one shows; it slides in from the row's slot.
    RelativeLayout.LayoutParams typingAttachParams = new RelativeLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    typingAttachParams.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      typingAttachParams.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
      typingAttachParams.leftMargin = Screen.dp(NGGRAM_SEND_SLOT_WIDTH);
    } else {
      typingAttachParams.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
      typingAttachParams.rightMargin = Screen.dp(NGGRAM_SEND_SLOT_WIDTH);
    }
    nggramTypingAttach = new CameraAccessImageView(context, this);
    nggramTypingAttach.setId(R.id.msg_attach);
    nggramTypingAttach.setScaleType(ImageView.ScaleType.CENTER);
    nggramTypingAttach.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.deproko_baseline_attach_26));
    nggramTypingAttach.setColorFilter(Theme.iconColor());
    addThemeFilterListener(nggramTypingAttach, ColorId.icon);
    nggramTypingAttach.setOnClickListener(this);
    nggramTypingAttach.setLayoutParams(typingAttachParams);
    nggramTypingAttach.setVisibility(View.GONE);

    // NGgram: Hold to send recent: hold the attach button for recent photos, the emoji button for recent stickers, slide
    // onto one and let go to send it. A tap (and the camera swipe up from attach) works as before.
    com.dpkydv.nggram.chats.NggramHoldQuickSend.attach(this, mediaButton, com.dpkydv.nggram.chats.NggramHoldQuickSend.KIND_PHOTOS);
    com.dpkydv.nggram.chats.NggramHoldQuickSend.attach(this, nggramTypingAttach, com.dpkydv.nggram.chats.NggramHoldQuickSend.KIND_PHOTOS);
    com.dpkydv.nggram.chats.NggramHoldQuickSend.attach(this, emojiButton, com.dpkydv.nggram.chats.NggramHoldQuickSend.KIND_STICKERS);


    lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    cameraButton = new CameraAccessImageView(context, this);
    cameraButton.setId(R.id.btn_camera);
    cameraButton.setScaleType(ImageView.ScaleType.CENTER);
    cameraButton.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.deproko_baseline_camera_26));
    cameraButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(cameraButton, ColorId.icon);
    cameraButton.setOnClickListener(this);
    cameraButton.setLayoutParams(lp);

    if (!areScheduled /*&& isSelfChat()*/) {
      lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
      scheduleButton = new CameraAccessImageView(context, this);
      scheduleButton.setId(R.id.btn_viewScheduled);
      scheduleButton.setScaleType(ImageView.ScaleType.CENTER);
      scheduleButton.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_date_range_24));
      scheduleButton.setColorFilter(Theme.iconColor());
      addThemeFilterListener(scheduleButton, ColorId.icon);
      scheduleButton.setOnClickListener(this);
      scheduleButton.setLayoutParams(lp);
    }

    lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));

    commandButton = new InvisibleImageView(context);
    commandButton.setId(R.id.msg_command);
    commandButton.setColorFilter(Theme.iconColor());
    addThemeFilterListener(commandButton, ColorId.icon);
    commandButton.setScaleType(ImageView.ScaleType.CENTER);
    commandButton.setOnClickListener(this);
    commandButton.setVisibility(View.INVISIBLE);
    commandButton.setLayoutParams(lp);
    Views.setClickable(commandButton);
    updateCommandButton(0);

    if (Config.NEED_SILENT_BROADCAST) {
      lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));

      silentButton = new SilentButton(context);
      silentButton.setId(R.id.btn_silent);
      silentButton.setOnClickListener(this);
      silentButton.setLayoutParams(lp);
      addThemeInvalidateListener(silentButton);
      updateSilentButton(false);
    }

    lp = new LinearLayout.LayoutParams(Screen.dp(ATTACH_BUTTONS_WIDTH), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    // NGgram: the record button keeps 2dp from the screen edge on its own side (the left one in a reversed, RTL row)
    if (nggramAttachReversed) {
      lp.leftMargin = Screen.dp(2f);
    } else {
      lp.rightMargin = Screen.dp(2f);
    }

    recordButton = new VoiceVideoButtonView(context);
    if (nggramAttachReversed) {
      recordButton.setPadding(Screen.dp(2f), 0, 0, 0);
    } else {
      recordButton.setPadding(0, 0, Screen.dp(2f), 0);
    }
    recordButton.setHasTouchControls(true);
    recordButton.setNggramHoldHandler(new VoiceVideoButtonView.NggramHoldHandler() { // NGgram: voice typing
      @Override
      public boolean willHold () {
        return nggramCanDictate();
      }

      @Override
      public boolean onHold () {
        return nggramHoldToDictate();
      }
    });
    addThemeInvalidateListener(recordButton);
    recordButton.setLayoutParams(lp);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive: a little more room between the record button and the icon buttons, so these
      // sit inside the field. The record button's centre does not move (mirrored in RTL).
      final float gap = com.dpkydv.nggram.appearance.NggramM3Composer.RECORD_EXTRA_GAP;
      lp.width = Screen.dp(ATTACH_BUTTONS_WIDTH + gap);
      if (nggramAttachReversed) {
        recordButton.setPadding(Screen.dp(2f), 0, Screen.dp(gap), 0);
      } else {
        recordButton.setPadding(Screen.dp(gap), 0, Screen.dp(2f), 0);
      }
    }
    if (!nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_VOICE)) {
      recordButton.setVisibility(View.GONE); // NGgram: Message box buttons
    }
    com.dpkydv.nggram.NggramSettings.instance().addListener(nggramInputButtonsListener); // NGgram

    // NGgram: the row is laid out left to right (the root view is LTR), so in RTL it is built mirrored: the record
    // button at the left edge, in the send button's slot (the send button morphs out of it), the command button at
    // the far end. Telegram X added them in LTR order, which left the record button inside the field, ~120dp in.
    final View[] attachOrder = {commandButton, silentButton, scheduleButton, cameraButton, mediaButton, recordButton};
    for (int i = 0; i < attachOrder.length; i++) {
      View button = attachOrder[nggramAttachReversed ? attachOrder.length - 1 - i : i];
      if (button != null) {
        attachButtons.addView(button);
      }
    }
    attachButtons.setReversed(nggramAttachReversed);
    nggramUpdateAttachPadding();
    attachButtons.updatePivot();

    params = new RelativeLayout.LayoutParams(Screen.dp(55f), Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()));
    params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
    if (Lang.rtl()) {
      params.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
    } else {
      params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
    }

    sendButton = new SendButton(context, areScheduled ? R.drawable.dotvhs_baseline_send_schedule_24 : R.drawable.deproko_baseline_send_24);
    sendButton.setIgnoreDrawMessageSender();
    sendButton.setOnClickListener(this);
    addThemeInvalidateListener(sendButton);
    sendButton.setId(R.id.msg_send);
    sendButton.setVisibility(View.INVISIBLE);
    sendButton.setAlpha(0f);
    sendButton.setLayoutParams(params);

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive input bar: standard icon buttons inside the field, a filled send button.
      sendButton.setNggramFilled(true);
      nggramStyleInputIcon(emojiButton);
      nggramStyleInputIcon(commandButton);
      nggramStyleInputIcon(scheduleButton);
      nggramStyleInputIcon(cameraButton);
      nggramStyleInputIcon(mediaButton);
      nggramStyleInputIcon(nggramTypingAttach);
      com.dpkydv.nggram.appearance.NggramAppMotion.roundIconButton(silentButton);
    }

    sendMenu = new HapticMenuHelper(this, this, getThemeListeners(), null).attachToView(sendButton);
    sendAsMenu = new HapticMenuHelper(hapticSendAsMenuProvider, this, getThemeListeners(), null).selectableMode(messageSenderButton).hapticListener(messageSenderButton);
    messageSenderButton.setHapticMenuHelper(sendAsMenu);

    if (inPreviewMode) {
      switch (previewMode) {
        case PREVIEW_MODE_WALLPAPER: {
          if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
            nggramMakeStylePanel(context); // NGgram: Chat style, or the wallpaper of one chat
            break;
          }
          wallpapersList = new WallpaperRecyclerView(context);
          wallpapersList.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, Lang.rtl()));
          wallpapersList.setAdapter(new WallpaperAdapter(this, ThemeManager.instance().currentTheme(false).getId()));
          wallpapersList.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets (Rect outRect, View view, RecyclerView parent, RecyclerView.State state) {
              final int spacing = Screen.dp(3f);
              outRect.top = outRect.bottom = spacing;
              RecyclerView.ViewHolder holder = parent.getChildViewHolder(view);
              int position = holder != null ? holder.getBindingAdapterPosition() : RecyclerView.NO_POSITION;
              if (holder == null || holder.getItemViewType() != 0 || position == RecyclerView.NO_POSITION) {
                outRect.left = outRect.right = 0;
              } else {
                if (Lang.rtl()) {
                  outRect.right = spacing; // position == 0 ? spacing : spacing / 2 + spacing % 2
                  outRect.left = position == parent.getAdapter().getItemCount() - 1 ? spacing : 0;
                } else {
                  outRect.left = spacing;
                  outRect.right = position == parent.getAdapter().getItemCount() - 1 ? spacing : 0;
                }
              }
            }
          });
          wallpapersList.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(105f) + Screen.dp(3f) * 2));
          ViewSupport.setThemedBackground(wallpapersList, ColorId.filling, this);
          bottomWrap.addView(wallpapersList);
          if (nggramInChatStyle()) {
            nggramAddStyleSliders(context); // NGgram: one page for the wallpaper and what messages look like
          }
          break;
        }
        case PREVIEW_MODE_WALLPAPER_OBJECT: {
          ViewSupport.setThemedBackground(wallpapersList, ColorId.filling, this);
          break;
        }
        case PREVIEW_MODE_NONE: {
          bottomWrap.addView(inputView);
          break;
        }
      }
    } else if (inputView != null) {
      bottomWrap.addView(inputView);
    }

    if (inWallpaperMode()) {
      TdApi.Background currentBackgroundObj = getArgumentsStrict().wallpaperObject;
      TGBackground currentBackground = tdlib.settings().getWallpaper(Theme.getWallpaperIdentifier());
      boolean shouldUseParams = !inWallpaperPreviewMode() || currentBackgroundObj != null && currentBackgroundObj.type.getConstructor() == TdApi.BackgroundTypeWallpaper.CONSTRUCTOR;

      if (shouldUseParams) {
        int height = Screen.dp(49f);
        backgroundParamsView = new WallpaperParametersView(context);
        params = new RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.MATCH_PARENT, height);
        params.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
        backgroundParamsView.setLayoutParams(params);
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          addThemeInvalidateListener(backgroundParamsView); // NGgram M3E: the Blur filter chip reads its roles while drawing
        }

        wallpaperViewBlurPreview = new WallpaperView(context, manager, tdlib);
        wallpaperViewBlurPreview.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        wallpaperViewBlurPreview.setAlpha(0f);

        if (inWallpaperPreviewMode() && currentBackgroundObj != null) {
          backgroundParamsView.initWith(currentBackgroundObj, new WallpaperParametersView.WallpaperParametersListener() {
            @Override
            public void onBlurValueAnimated (float factor) {
              wallpaperViewBlurPreview.setAlpha(MathUtils.clamp(factor));
            }
          });

          wallpaperViewBlurPreview.initWithCustomWallpaper(new TGBackground(tdlib, currentBackgroundObj, !backgroundParamsView.isBlurred()));
          messagesView.setTranslationY(-height);
        } else {
          backgroundParamsView.initWith(currentBackground, new WallpaperParametersView.WallpaperParametersListener() {
            @Override
            public void onParametersViewScaleChanged (float factor) {
              if (nggramStylePanel != null) {
                nggramSyncBlur(); // NGgram: it is on the card
                return;
              }
              float clamped = MathUtils.clamp(factor);
              backgroundParamsView.setTranslationY(height * (1f - clamped));
              messagesView.setTranslationY(-(height * clamped));
            }

            @Override
            public void onBlurValueAnimated (float factor) {
              wallpaperViewBlurPreview.setAlpha(MathUtils.clamp(factor));
            }
          });

          boolean previewBlurValue = !backgroundParamsView.isBlurred();
          wallpaperViewBlurPreview.initWithCustomWallpaper(TGBackground.newBlurredWallpaper(tdlib, currentBackground, previewBlurValue));
          wallpaperViewBlurPreview.setSelfBlur(previewBlurValue);
          wallpaperView.setSelfBlur(!previewBlurValue);
          backgroundParamsView.setParametersAvailability(currentBackground != null && currentBackground.isWallpaper(), false);
          if (nggramStylePanel != null) {
            backgroundParamsView.setVisibility(View.GONE);
            nggramSyncBlur();
          } else
          if (currentBackground != null && currentBackground.isWallpaper()) {
            messagesView.setTranslationY(-height);
          }
        }
      }
    }

    // Bottom bar

    nggramUpdateBottomGap(); // NGgram M3E: the gap under the bars, from the window until this chat is laid out in it
    params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(48f) + nggramBarInsetWithoutIme() + nggramBottomBarRoom() * 2);
    params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
    params.bottomMargin = -nggramBottomBarRoom();

    bottomBar = new ChatBottomBarView(context, tdlib) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        updateBottomBarStyle();
      }
    };
    bottomBar.setPadding(0, nggramBottomBarRoom(), 0, nggramBarInsetWithoutIme() + nggramBottomBarRoom());
    bottomBar.setOnClickListener(this);
    bottomBar.setLayoutParams(params);
    addThemeInvalidateListener(bottomBar);
    checkScrollButtonOffsets();
    updateMessagesViewInset();

    if (previewMode == PREVIEW_MODE_WALLPAPER_OBJECT) {
      showBottomButton(BOTTOM_ACTION_APPLY_WALLPAPER, 0, false);
      bottomShadowView.setVisibility(View.GONE);
    }

    // Setup

    contentView.addView(wallpaperView);
    if (wallpaperViewBlurPreview != null) {
      contentView.addView(wallpaperViewBlurPreview);
    }
    final boolean nggramListBelowBox = nggramListBelowBox(); // NGgram: Frosted bars: the messages go on under the message box
    if (nggramListBelowBox) {
      contentView.addView(messagesView);
    }
    if (!inPreviewMode) {
      contentView.addView(replyBarView);
    }
    contentView.addView(bottomSpace);
    contentView.addView(bottomWrap);
    if (!nggramListBelowBox) {
      contentView.addView(messagesView);
    }
    if (previewMode == PREVIEW_MODE_NONE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) { // NGgram: below Android 11 the class can't even load
      nggramImeSlideAttached = com.dpkydv.nggram.chats.NggramImeSlide.attach(contentView, new com.dpkydv.nggram.chats.NggramImeSlide.Target() {
        @Override
        public View anchor () {
          // The text field: bottomWrap ends at the bottom of the chat with or without the keyboard (edge to edge, the
          // keyboard's height is padding inside it), so measured there the chat never had anywhere to slide from
          return inputView;
        }

        @Override
        public void setImeOffset (float px) {
          if (!nggramPanelSliding) { // a panel opened while the keyboard is still going down goes on from where the chat was
            nggramSetImeOffset(px);
          }
        }

        @Override
        public void onImePrepare () {
          nggramFinishPanelSlide();
          nggramFinishPanelHide();
          nggramFinishCommandsHide();
          nggramImePreparing = inputView != null && inputView.isShown(); // a panel it replaces is gone by the time the inset comes
        }

        @Override
        public boolean canSlide () {
          return nggramCanSlideWithIme();
        }

        @Override
        public void onImeEnd () {
          nggramImePreparing = false;
          if (!nggramPanelSliding) {
            nggramSetImeListRoom(0);
          }
        }
      });
    }
    contentView.addView(nggramSideTabs); // NGgram
    contentView.addView(bottomShadowView);

    contentView.addView(topBar);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && (previewMode == PREVIEW_MODE_NONE || previewMode == PREVIEW_MODE_EVENT_LOG || previewMode == PREVIEW_MODE_SEARCH || previewMode == PREVIEW_MODE_WALLPAPER) && !isInForceTouchMode()) {
      // NGgram: Material 3 Expressive: the messages sit in a container with 28dp top corners under the app bar (also
      // in recent actions and found messages)
      nggramCornersView = new com.dpkydv.nggram.appearance.NggramM3Chat.CornersView(context, this::nggramAppBarColor);
      nggramCornersView.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, com.dpkydv.nggram.appearance.NggramM3Chat.cornersHeight()));
      addThemeInvalidateListener(nggramCornersView);
      contentView.addView(nggramCornersView);
    }
    contentView.addView(bottomBar);
    contentView.addView(reactionsButtonWrap);
    contentView.addView(mentionButtonWrap);
    contentView.addView(scrollToBottomButtonWrap);
    if (previewMode == PREVIEW_MODE_NONE && !isInForceTouchMode()) {
      // NGgram: Quick results while typing, a chip above the message box at its start (the FABs are at its end)
      nggramQuickResult = new com.dpkydv.nggram.chats.NggramQuickResultView(context);
      RelativeLayout.LayoutParams quickParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, com.dpkydv.nggram.chats.NggramQuickResultView.height());
      quickParams.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      quickParams.addRule(RelativeLayout.ALIGN_PARENT_LEFT); // with right-to-left languages too: the buttons are on the right then as well
      quickParams.leftMargin = quickParams.rightMargin = Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? 16f : 12f);
      quickParams.bottomMargin = Screen.dp(8f);
      nggramQuickResult.setLayoutParams(quickParams);
      nggramQuickResult.setCallback(new com.dpkydv.nggram.chats.NggramQuickResultView.Callback() {
        @Override
        public void onUseQuickResult (@NonNull com.dpkydv.nggram.chats.NggramQuickResults.Result result) {
          nggramUseQuickResult(result);
        }

        @Override
        public void onDismissQuickResult (@NonNull com.dpkydv.nggram.chats.NggramQuickResults.Result result) {
          nggramQuickResultDismissed = result.query;
          nggramRefreshQuickResult();
        }
      });
      addThemeInvalidateListener(nggramQuickResult);
      contentView.addView(nggramQuickResult);
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && (previewMode == PREVIEW_MODE_NONE || previewMode == PREVIEW_MODE_SEARCH) && !isInForceTouchMode()) {
      // NGgram: Material 3 Expressive floating toolbar for selected messages (reply, copy, share, delete), also in
      // found messages (no composer: it then sits above the bottom inset). Compact, in the standard colors (a quiet
      // surface, not the vibrant primary), static: the messages never move for it
      nggramSelectionToolbar = new com.dpkydv.nggram.appearance.NggramM3Chat.FloatingToolbar(context);
      nggramSelectionToolbar.setStandardColors();
      nggramSelectionToolbar.setCompact(); // 48dp tall, 16dp corners: it takes little of the chat
      View.OnClickListener toolbarClick = v -> onMenuItemPressed(v.getId(), v);
      nggramSelectionToolbar.addButton(R.id.menu_btn_reply, R.drawable.baseline_reply_24, Lang.getString(R.string.Reply), toolbarClick);
      nggramSelectionToolbar.addButton(R.id.menu_btn_copy, R.drawable.baseline_content_copy_24, Lang.getString(R.string.Copy), toolbarClick);
      nggramSelectionToolbar.addButton(R.id.menu_btn_forward, R.drawable.baseline_forward_24, Lang.getString(R.string.Share), toolbarClick);
      nggramSelectionToolbar.addButton(R.id.menu_btn_delete, R.drawable.baseline_delete_24, Lang.getString(R.string.Delete), toolbarClick, true); // NGgram M3E r6: in error
      RelativeLayout.LayoutParams toolbarParams = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Screen.dp(NGGRAM_TOOLBAR_HEIGHT));
      toolbarParams.addRule(RelativeLayout.CENTER_HORIZONTAL);
      toolbarParams.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      // Without a composer (found messages, a channel without the right to post) the composer row is gone: the
      // toolbar then aligns to the bottom, and checkScrollButtonOffsets lifts it over the bottom inset and bar
      toolbarParams.alignWithParent = true;
      toolbarParams.bottomMargin = Screen.dp(NGGRAM_TOOLBAR_MARGIN);
      nggramSelectionToolbar.setLayoutParams(toolbarParams);
      // Its width follows the visible buttons and its centre the pane: it moves clear of the FAB again (a translation)
      nggramSelectionToolbar.addOnLayoutChangeListener((xtv, xtl, xtt, xtr, xtb, xtol, xtot, xtor, xtob) -> {
        if (xtl != xtol || xtr != xtor) {
          nggramUpdateSelectionToolbarX();
        }
      });
      addThemeInvalidateListener(nggramSelectionToolbar);
      contentView.addView(nggramSelectionToolbar);
    }
    contentView.addView(goToNextFoundMessageButtonBadge);
    contentView.addView(goToPrevFoundMessageButtonBadge);

    if (previewMode == PREVIEW_MODE_NONE) {
      contentView.addView(emojiButton);
      contentView.addView(attachButtons);
      contentView.addView(nggramTypingAttach); // NGgram: above the row, so it takes the touches in its slot
      contentView.addView(sendButton);
      contentView.addView(messageSenderButton);

      initSearchControls();
      contentView.addView(searchControlsLayout);

      addStaticListeners();
    }

    if (backgroundParamsView != null) {
      contentView.addView(backgroundParamsView, 2);
    }

    contentView.addView(searchByUserViewWrapper);
    nggramApplyBandToSearchMembers(); // NGgram: the insets this chat already has

    updateView();

    if (nggramBottomGapOn()) {
      // NGgram M3E: the gap under the composer row. While the inset stays 0 (the gesture hint hidden) onBottomInsetChanged
      // never runs, so it is applied here. The corners it clears differ per display, so it is measured again when the
      // chat's size changes (first layout, rotation, the Fold folded or unfolded, multi-window), not on every frame.
      nggramApplyBottomGap();
      contentView.addOnLayoutChangeListener((gv, gl, gt, gr, gb, gol, got, gor, gob) -> {
        if (gr - gl != gor - gol || gb - gt != gob - got) {
          gv.post(() -> {
            if (!isDestroyed() && nggramUpdateBottomGap()) {
              nggramApplyBottomGap();
            }
          });
        }
      });
    }

    TGLegacyManager.instance().addEmojiListener(this);
    tdlib.context().dateManager().addListener(this);

    if (needTabs()) {
      pagerHeaderView = new ViewPagerHeaderViewCompact(context);
      pagerHeaderView.getTopView().setShowLabelOnActiveOnly(!Settings.instance().needReduceMotion());
      addThemeInvalidateListener(pagerHeaderView.getTopView());
      fparams = (FrameLayoutFix.LayoutParams) pagerHeaderView.getRecyclerView().getLayoutParams();
      fparams.leftMargin = Screen.dp(56f);
      // NGgram: room for every button of the header (XDrive's next to search), so no tab ends up under one
      fparams.rightMargin = Screen.dp(getMenuId() == R.id.menu_nggramXDrive ? 56f + 52f : 56f);
      pagerHeaderView.getTopView().setOnItemClickListener(this);
      addThemeInvalidateListener(pagerHeaderView.getTopView());

      List<SharedBaseController<?>> mediaControllers = new ArrayList<>(8);
      ProfileController.fillMediaControllers(mediaControllers, context(), tdlib());
      List<ViewPagerTopView.Item> items = new ArrayList<ViewPagerTopView.Item>(mediaControllers.size() + 1);
      items.add(new ViewPagerTopView.Item(
        com.dpkydv.nggram.appearance.NggramR5Chat.on() ? Lang.getString(R.string.TabMessages) : Lang.uppercase(Lang.getString(R.string.TabMessages)), // NGgram M3E: sentence case
        R.drawable.baseline_chat_bubble_24,
        null
      ));
      for (SharedBaseController<?> c : mediaControllers) {
        items.add(new ViewPagerTopView.Item(
          com.dpkydv.nggram.appearance.NggramR5Chat.on() ? com.dpkydv.nggram.appearance.NggramR5Chat.tabCase(c.getName()) : Lang.uppercase(c.getName().toString()), // NGgram M3E: sentence case
          c.getIcon(),
          null
        ));
      }
      pagerHeaderView.getTopView().setItems(items);

      pagerContentAdapter = new MediaTabsAdapter(this, mediaControllers);

      pagerContentView = new RtlViewPager(context) {
        boolean blocked;

        @Override
        public boolean onInterceptTouchEvent (MotionEvent ev) {
          if (ev.getAction() == MotionEvent.ACTION_DOWN) {
            blocked = false;
          }
          if (!blocked) {
            blocked = getCurrentItem() == 0 && (UI.getContext(MessagesController.this.context()).getRecordAudioVideoController().isOpen() || (inputView != null && inputView.getInlineSearchContext().isVisibleOrActive()) || (attachedFiles != null && attachedFiles.isDisplayingItems()));
          }

          return !blocked && super.onInterceptTouchEvent(ev);
        }
      };
      pagerContentView.setOffscreenPageLimit(1);
      pagerContentView.setOverScrollMode(Config.HAS_NICE_OVER_SCROLL_EFFECT ? View.OVER_SCROLL_IF_CONTENT_SCROLLS : View.OVER_SCROLL_NEVER);
      pagerContentView.addOnPageChangeListener(this);
      pagerContentView.setAdapter(pagerContentAdapter);
      pagerContentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

      FrameLayoutFix contentView = new FrameLayoutFix(context);
      contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      contentView.addView(pagerContentView);

      return contentView;

    }

    return contentView;
  }

  private SliderView fontSliderView;
  private SliderView blurSliderView;

  private static void updateFontSliderValue (SliderView sliderView) {
    boolean found = false;
    int index = 0;
    for (float dp : Settings.CHAT_FONT_SIZES) {
      if (dp == Settings.instance().getChatFontSize()) {
        found = true;
        break;
      }
      index++;
    }
    if (found) {
      sliderView.setValue((float) index / (float) (Settings.CHAT_FONT_SIZES.length - 1));
    }
  }

  private static void updateWpBlurSliderValue (SliderView sliderView) {
    boolean found = false;
    int index = 0;
    for (float dp : Settings.CHAT_FONT_SIZES) {
      if (dp == Settings.instance().getChatFontSize()) {
        found = true;
        break;
      }
      index++;
    }
    if (found) {
      sliderView.setValue((float) index / (float) (Settings.CHAT_FONT_SIZES.length - 1));
    }
  }

  // SELF-CHAT

  private static class MediaTabsAdapter extends PagerAdapter {
    private final MessagesController context;

    boolean isLocked;
    private final List<SharedBaseController<?>> mediaControllers;

    public MediaTabsAdapter (MessagesController context, List<SharedBaseController<?>> mediaControllers) {
      this.context = context;
      this.mediaControllers = mediaControllers;
    }

    @Override
    public void destroyItem (ViewGroup container, int position, Object object) {
      if (object instanceof MessagesController) {
        container.removeView(((MessagesController) object).contentView);
      } else {
        container.removeView(((ViewController<?>) object).getValue());
      }
    }

    @Override
    public int getCount () {
      return isLocked ? 1 : 1 + mediaControllers.size();
    }

    private static final int POSITION_MESSAGES = 0;
    private static final int POSITION_MEDIA = 1;

    private final SparseArrayCompat<SharedBaseController<?>> cachedItems = new SparseArrayCompat<>();

    public void destroy () {
      final int size = cachedItems.size();
      for (int i = 0; i < size; i++) {
        if (!cachedItems.valueAt(i).isDestroyed())
          cachedItems.valueAt(i).destroy();
      }
      cachedItems.clear();
    }

    @Override
    public Object instantiateItem (ViewGroup container, int position) {
      if (position == 0) {
        container.addView(context.contentView);
        return context;
      }
      SharedBaseController<?> c = cachedItems.get(position);
      if (c == null) {
        c = mediaControllers.get(position - 1);
        c.setArguments(new SharedBaseController.Args(context.getChatId(), context.getMessageTopicId()));
        c.setParent(context);
        cachedItems.put(position, c);
        c.bindThemeListeners(context);
        String input = context.lastMediaSearchQuery;
        if (!StringUtils.isEmpty(input)) {
          c.getValue();
          c.search(input);
        }
      }
      container.addView(c.getValue());
      context.nggramApplyBandToMediaTab(c); // NGgram: below the call / audio band; and the bottom inset, as before
      return c;
    }

    @Override
    public boolean isViewFromObject (View view, Object o) {
      if (o instanceof MessagesController) {
        return ((MessagesController) o).contentView == view;
      } else {
        return o instanceof ViewController && ((ViewController<?>) o).getValue() == view;
      }
    }
  }

  private MediaTabsAdapter pagerContentAdapter;
  private RtlViewPager pagerContentView;
  private ViewPagerHeaderViewCompact pagerHeaderView;

  private float pagerScrollOffset;
  private int pagerScrollPosition;

  @Override
  public void onPageScrolled (int position, float positionOffset, int positionOffsetPixels) {
    positionOffset = ViewPager.clampPositionOffset(positionOffset);
    float offset = (float) position + positionOffset;
    pagerHeaderView.getTopView().setSelectionFactor(offset);
    if (this.pagerScrollOffset != offset) {
      this.pagerScrollOffset = offset;
      if (hideKeyboardOnPageScroll) {
        hideKeyboardOnPageScroll = false;
        hideSoftwareKeyboard();
      }
      checkPagerInputBlocked();
      checkRoundVideo();
      checkInlineResults();
      onMessagesFrameChanged();
    }
  }

  @Override
  public void onPageSelected (int position) {
    if (this.pagerScrollPosition != position) {
      this.pagerScrollPosition = position;
      checkPagerInputBlocked();
    }
  }

  private boolean pagerInputBlocked;

  private void checkPagerInputBlocked () {
    boolean blocked = pagerScrollOffset > 0f || pagerScrollPosition != 0;
    if (pagerInputBlocked != blocked) {
      pagerInputBlocked = blocked;
      if (blocked) {
        Keyboard.hide(inputView);
      }
      setInputBlockFlag(FLAG_INPUT_OFFSCREEN, blocked);
    }
  }

  private int pagerScrollState = ViewPager.SCROLL_STATE_IDLE;
  private boolean hideKeyboardOnPageScroll;

  @Override
  public void onPageScrollStateChanged (int scrollState) {
    if (pagerScrollState != scrollState) {
      boolean wasScrolling = pagerScrollState != ViewPager.SCROLL_STATE_IDLE;
      boolean nowScrolling = scrollState != ViewPager.SCROLL_STATE_IDLE;
      this.pagerScrollState = scrollState;
      if (wasScrolling != nowScrolling && nowScrolling) {
        hideKeyboardOnPageScroll = pagerScrollOffset % 1f == 0f;
        if (!hideKeyboardOnPageScroll) {
          hideSoftwareKeyboard();
        }
      }
      if (pagerHeaderView != null && scrollState != ViewPager.SCROLL_STATE_SETTLING) {
        pagerHeaderView.getTopView().resetFromTo();
      }
    }
  }

  /**
   * NGgram XDrive: Saved Messages on one of its media tabs (1 + the filter's place in ProfileController.getFiltersOrder();
   * photos and videos: the Photo tab when they are separate). Call after getValue(), before the screen shows.
   */
  /** NGgram: XDrive from its chat: back to it when it is right under this chat, a new one otherwise. */
  private void nggramOpenXDrive () {
    ViewController<?> previous = navigationController != null ? navigationController.getPreviousStackItem() : null;
    if (com.dpkydv.nggram.xdrive.XDrive.isScreen(previous)) {
      navigateBack();
    } else {
      com.dpkydv.nggram.xdrive.XDrive.open(this);
    }
  }

  public void nggramSelectMediaTab (int filterConstructor) {
    if (pagerContentView == null) {
      return;
    }
    TdApi.SearchMessagesFilter[] order = ProfileController.getFiltersOrder();
    int wanted = filterConstructor;
    boolean hasBoth = false;
    for (TdApi.SearchMessagesFilter filter : order) {
      hasBoth |= filter.getConstructor() == TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR;
    }
    if (wanted == TdApi.SearchMessagesFilterPhotoAndVideo.CONSTRUCTOR && !hasBoth) {
      wanted = TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR;
    }
    for (int i = 0; i < order.length; i++) {
      if (order[i].getConstructor() == wanted) {
        pagerContentView.setCurrentItem(1 + i, false);
        return;
      }
    }
  }

  @Override
  public void onPagerItemClick (int position) {
    if (pagerContentView.getCurrentItem() == 0 && UI.getContext(MessagesController.this.context()).getRecordAudioVideoController().isOpen()) {
      return;
    }
    if (pagerContentView.getCurrentItem() != position) {
      pagerHeaderView.getTopView().setFromTo(pagerContentView.getCurrentItem(), position);
      pagerContentView.setCurrentItem(position, true);
    }
  }

  private void showMessagesListIfNeeded () {
    if (pagerScrollPosition != 0 && pagerContentView != null) {
      pagerContentView.setCurrentItem(0, true);
    }
  }

  @Override
  protected void onEnterSelectMode () {
    com.dpkydv.nggram.chats.NggramTextSelection.dismiss(this); // NGgram: selecting messages ends the text selection
    if (pagerContentView != null) {
      pagerContentView.setPagingEnabled(false);
    }
    nggramPostQuickResultRefresh(); // NGgram: the quick result makes way for the selection toolbar
    nggramSetSelectionBack(isFocused()); // NGgram: Back closes the selection before the keyboard
    nggramInvalidateAppBarColor(); // NGgram: corners, card backing and top tabs in the selection app bar color (the fade itself: startHeaderTransformAnimator)
    nggramUpdateSelectionToolbar(true); // NGgram
    nggramUpdateSelectionReactions(); // NGgram
  }

  @Override
  public void onLeaveSelectMode () {
    if (pagerContentView != null) {
      pagerContentView.setPagingEnabled(true);
    }
    nggramInvalidateAppBarColor(); // NGgram
    nggramHideSelectionToolbar(); // NGgram
    nggramSetSelectionBack(false);
    nggramPostQuickResultRefresh(); // NGgram
    if (exitOnTransformFinish)
      tdlib.ui().post(this::navigateBack);
  }

  // SELF-CHAT END

  private void addStaticListeners () {
    Settings.instance().addVideoPreferenceChangeListener(this);
    Settings.instance().addNewSettingsListener(this);
    context().getRecordAudioVideoController().addRecordStateListener(this);
  }

  public void removeStaticListeners () {
    Settings.instance().removeVideoPreferenceChangeListener(this);
    Settings.instance().removeNewSettingsListener(this);
    context().getRecordAudioVideoController().removeRecordStateListener(this);
  }

  @Override
  public void onSettingsChanged (long newSettings, long oldSettings) {
    if (BitwiseUtils.hasFlag(newSettings ^ oldSettings, Settings.SETTING_FLAG_WRAP_CODE_BLOCKS)) {
      manager.rebuildLayouts();
    }
  }

  @Override
  public void onRecordStateChanged (boolean isRecording) {
    setInputBlockFlag(FLAG_INPUT_RECORDING, isRecording);
  }

  public MessagesManager getManager () {
    return manager;
  }

  public TdApi.Chat getChat () {
    return chat;
  }

  public long getActiveChatId () {
    return isFocused() && !isPaused() && manager.isFocused() ? getChatId() : 0l;
  }

  @Override
  public long getChatId () {
    return chat != null ? chat.id : 0l;
  }

  public final long getHeaderChatId () {
    return messageThread != null ? messageThread.getContextChatId() : getChatId();
  }

  @Nullable
  public final TdApi.MessageTopic getMessageTopicId () {
    return messageThread != null ? messageThread.getMessageTopicId() : messageTopicId;
  }

  @Nullable
  public final TdApi.MessageTopic getMessageTopicId (ReplyInfo replyInfo) {
    if (replyInfo != null && replyInfo.inTopicId != null) {
      return replyInfo.inTopicId;
    }
    return getMessageTopicId();
  }

  private boolean matchesTopic (@Nullable TdApi.MessageTopic topicId) {
    return Td.matchesTopic(topicId, messageTopicId);
  }

  @Nullable
  public final TdApi.InputSuggestedPostInfo getInputSuggestedPostInfo (ReplyInfo replyInfo) {
    return null;
  }

  @Nullable
  public ThreadInfo getMessageThread () {
    return messageThread;
  }

  @Nullable
  public TdApi.DraftMessage getDraftMessage () {
    if (messageThread == null && nggramInForumTopic()) {
      // NGgram: forum topics keep their own drafts.
      return nggramForumTopic != null ? nggramForumTopic.draftMessage : null;
    }
    if (nggramInChannelTopic()) {
      final TdApi.DirectMessagesChatTopic topic = com.dpkydv.nggram.topics.NggramChannelInbox.find(tdlib, chat.id, messageTopicId); // NGgram: this person's
      return topic != null ? topic.draftMessage : null;
    }
    return messageThread != null ? messageThread.getDraft() : chat != null ? chat.draftMessage : null;
  }

  public long getChatUserId () {
    return TD.getUserId(chat);
  }

  public boolean compareChat (long chatId, @Nullable ThreadInfo threadInfo) {
    return getChatId() == chatId && ((this.messageThread == null && threadInfo == null) || (this.messageThread != null && this.messageThread.equals(threadInfo)));
  }

  public boolean compareChat (long chatId, TdApi.MessageTopic topicId) {
    return getChatId() == chatId && matchesTopic(topicId);
  }

  public boolean compareChat (long chatId) {
    return getChatId() == chatId;
  }

  public boolean compareChat (long chatId, @Nullable ThreadInfo threadInfo, boolean areScheduledOnly) {
    return getChatId() == chatId && ((this.messageThread == null && threadInfo == null) || (this.messageThread != null && this.messageThread.equals(threadInfo))) && areScheduledOnly == areScheduledOnly();
  }

  public boolean isChannel () {
    return tdlib.isChannel(getChatId());
  }

  public boolean comparePrivateUserId (long userId) {
    return userId != 0 && ChatId.toUserId(getChatId()) == userId;
  }

  public MessagesRecyclerView getMessagesView () {
    return messagesView;
  }

  private boolean isInputLess () {
    return tdlib.isChannel(getChatId()) && !tdlib.canSendBasicMessage(chat);
  }

  @Override
  public void unlock () {
    if (enableOnResume) {
      enableOnResume = false;
    }
    if (inputView != null && !inputView.isEnabled() && !isInputLess()) {
      inputView.setEnabled(true);
      inputView.requestFocus();
    }
  }

  public @Nullable InlineResultsWrap.PickListener getInlineResultListener () {
    return canWriteMessages() ? inputView : null;
  }

  public void removeInlineBot (long userId) {
    if (inputView != null) {
      inputView.getInlineSearchContext().removeInlineBot(userId);
    }
  }

  @Override
  public void onChatHeaderClick () {
    if (chat != null) {
      if (Test.NEED_CLICK) {
        if (Test.onChatClick(tdlib, chat)) {
          return;
        }
      }
      if (inPreviewSearchMode()) {
        ViewController<?> parent = getParentOrSelf();
        if (parent instanceof ViewPagerController<?>) {
          int index = ((ViewPagerController<?>) parent).getCurrentPagerItemPosition() == 1 ? 0 : 1;
          ((ViewPagerController<?>) parent).onPagerItemClick(index);
        }
      } else {
        if (messageThread != null && messageThread.getChatId() != messageThread.getContextChatId()) {
          TdApi.Chat contextChat = tdlib.chatSync(messageThread.getContextChatId());
          if (contextChat != null) {
            openChatProfile(contextChat);
          } else {
            openChatProfile(messageThread.getContextChatId());
          }
        } else if (messageTopicId instanceof TdApi.MessageTopicForum && tdlib.isForum(chat.id)) {
          // NGgram: inside a topic, its own profile (as in Telegram), not the group's.
          ProfileController controller = new ProfileController(context, tdlib);
          controller.setShareCustomHeaderView(true);
          controller.setArguments(new ProfileController.Args(chat, null, false).nggramTopic(((TdApi.MessageTopicForum) messageTopicId).forumTopicId));
          navigateTo(controller);
        } else if (nggramInChannelTopic()) {
          final TdApi.DirectMessagesChatTopic topic = com.dpkydv.nggram.topics.NggramChannelInbox.find(tdlib, chat.id, messageTopicId);
          if (topic != null) {
            tdlib.ui().openSenderProfile(this, topic.senderId, null); // NGgram: the person, not the channel
          }
        } else {
          openChatProfile(chat);
        }
      }
    }
  }

  private void openChatProfile (TdApi.Chat chat) {
    ProfileController controller = new ProfileController(context, tdlib);
    controller.setShareCustomHeaderView(true);
    controller.setArguments(new ProfileController.Args(chat, /* threadInfo */ null, false));
    navigateTo(controller);
  }

  private void openChatProfile (long chatId) {
    tdlib.ui().openChatProfile(this, chatId, /* messageThread */ null, null);
  }

  @Override
  public boolean needAsynchronousAnimation () {
    return manager != null && !manager.isTotallyEmpty() && manager.getAdapter().getMessageCount() == 0;
  }

  private void openLinkedChat (boolean directMessages) {
    if (messageThread != null && messageThread.getChatId() != 0 && messageThread.getChatId() != messageThread.getContextChatId()) {
      tdlib.ui().openChat(this, messageThread.getChatId(), new TdlibUi.ChatOpenParameters().keepStack().removeDuplicates());
    } else {
      tdlib.ui().openLinkedChat(this, ChatId.toSupergroupId(getChatId()), directMessages, new TdlibUi.ChatOpenParameters().keepStack().removeDuplicates());
    }
  }

  private void manageGroup () {
    ProfileController controller = new ProfileController(context, tdlib);
    controller.setArguments(new ProfileController.Args(chat, /*messageThread*/ null, true));
    navigateTo(controller);
  }

  private void deleteThread () {
    if (messageThread == null)
      return;
    TdApi.Message message = messageThread.getOldestMessage();
    tdlib.getMessageProperties(message, properties -> {
      if (properties.canGetMessageThread && properties.canBeDeletedForAllUsers) {
        tdlib.deleteMessages(messageThread.getChatId(), new long[]{message.id}, true);
      }
    });
  }

  private void joinChat () {
    if (referrer != null) {
      tdlib.send(new TdApi.JoinChatByInviteLink(referrer.inviteLink), (chatJoinResult, error) -> {
        if (error != null || chatJoinResult.getConstructor() == TdApi.ChatJoinResultDeclined.CONSTRUCTOR) {
          tdlib.send(new TdApi.AddChatMember(chat.id, tdlib.myUserId(), 0), tdlib.errorHandler());
        }
      });
    } else if (tdlib.isChannel(chat.id) && contentView != null) {
      final long chatId = chat.id;
      tdlib.send(new TdApi.AddChatMember(chatId, tdlib.myUserId(), 0), (ok, error) -> {
        if (error != null) {
          UI.showError(error);
        } else {
          // NGgram: as Telegram, similar channels right after joining one
          runOnUiThreadOptional(() -> {
            if (getChatId() == chatId && contentView != null) {
              com.dpkydv.nggram.chats.NggramSimilarChannels.show(this, contentView, R.id.msg_bottom, Screen.dp(48f) + nggramBarInsetWithoutIme(), chatId); // above the Mute bar
            }
          });
        }
      });
    } else {
      tdlib.send(new TdApi.AddChatMember(chat.id, tdlib.myUserId(), 0), tdlib.errorHandler());
    }
  }

  private boolean preventHideKeyboard;

  public void viewScheduledMessages (boolean force) {
    MessagesController c = new MessagesController(context, tdlib);
    boolean keyboardVisible = getKeyboardState();
    c.setArguments(new Arguments(openedFromChatList, chat, /* messageThread */ null, null, null, MessagesManager.HIGHLIGHT_MODE_NONE, null).setScheduled(true).setOpenKeyboard(keyboardVisible));
    if (force) {
      c.forceFastAnimationOnce();
    }
    if (keyboardVisible) {
      preventHideKeyboardOnBlur();
      preventHideKeyboard = true;
    }
    navigateTo(c);
  }

  public void viewMessagesFromSender (TdApi.MessageSender sender, boolean animated) {
    if (headerView != null) {
      headerView.openSearchMode(animated, false);
      onSetSearchMessagesSenderId(sender);
      onSetSearchFilteredShowMode(true);
      searchChatMessages(getLastMessageSearchQuery());
    }
  }

  @Override
  @SuppressWarnings("deprecation")
  public void onClick (View v) {
    final int viewId = v.getId();
    if (inPreviewMode) {
      if (viewId == R.id.btn_help) {
        context()
          .tooltipManager()
          .builder(v)
          .icon(R.drawable.baseline_info_24)
          .controller(this)
          .needBlink(true)
          .chatTextSize()
          .show(tdlib, tdlib.isChannel(chat.id) ? R.string.EventLogInfoDetailChannel : R.string.EventLogInfoDetail);
      } else if (viewId == R.id.btn_chatAction) {
        if (previewMode == PREVIEW_MODE_EVENT_LOG) {
          processChatAction();
        }
      } else if (viewId == R.id.btn_scroll) {
        scrollToUnreadOrStartMessage();
      }
    }
    if (viewId == R.id.btn_camera) {
      if (!showPhotoVideoRestriction(v)) {
        openInAppCamera(new CameraOpenOptions().anchor(v).noTrace(isSecretChat()));
      }
    } else if (viewId == R.id.btn_viewScheduled) {
      viewScheduledMessages(false);
    } else if (viewId == R.id.msg_bottomReply) {
      if (reply != null) {
        highlightMessage(reply.toMessageId());
      }
    } else if (viewId == R.id.btn_mute) {
      if (chat != null) {
        tdlib.ui().toggleMute(this, chat.id, false, null);
      }
    } else if (viewId == R.id.btn_openLinkedChat) {
      openLinkedChat(false);
    } else if (viewId == R.id.btn_openDirectMessages) {
      openLinkedChat(true);
    } else if (viewId == R.id.btn_test) {
      bottomBar.setAction(R.id.btn_test_crash1, "try again", R.drawable.baseline_remove_circle_24, true);
    } else if (viewId == R.id.btn_test_crash1) {
      bottomBar.setAction(R.id.btn_test, "test", R.drawable.baseline_warning_24, true);
    } else if (viewId == R.id.btn_follow) {
      joinChat();
    } else if (viewId == R.id.btn_unpinAll) {
      dismissPinnedMessage();
    } else if (viewId == R.id.btn_applyWallpaper) {
      TdApi.BackgroundType newBackgroundType = getArgumentsStrict().wallpaperObject.type;

      if (newBackgroundType.getConstructor() == TdApi.BackgroundTypeWallpaper.CONSTRUCTOR && backgroundParamsView != null) {
        ((TdApi.BackgroundTypeWallpaper) newBackgroundType).isBlurred = backgroundParamsView.isBlurred();
      }

      tdlib().send(new TdApi.SetDefaultBackground(
        new TdApi.InputBackgroundRemote(getArgumentsStrict().wallpaperObject.id),
        newBackgroundType,
        Theme.isDark()
      ), (result, error) -> {
        if (result != null) {
          runOnUiThread(() -> {
            TGBackground bg = new TGBackground(tdlib(), result);
            tdlib.wallpaper().addBackground(bg, Theme.isDark());
            tdlib.settings().setWallpaper(bg, true, Theme.getWallpaperIdentifier());
            navigateBack();
          });
        }
      });
    } else if (viewId == R.id.btn_silent) {
      if (tdlib.isChannel(chat.id)) {
        boolean silent = silentButton.toggle();
        tdlib.send(new TdApi.ToggleChatDefaultDisableNotification(chat.id, silent), tdlib.typedOkHandler());
        int[] pos = new int[2];
        Views.getPosition(bottomWrap, pos);
        UI.showCustomToast(silentButton.getIsSilent() ? R.string.ChannelNotifyMembersInfoOff : R.string.ChannelNotifyMembersInfoOn, Toast.LENGTH_SHORT, pos[1] <= Screen.currentHeight() / 2 + Screen.dp(60f) ? -(contentView.getMeasuredHeight() - bottomWrap.getTop() + Screen.dp(14f)) : 0);
        if (inputView != null) {
          updateInputHint();
        }
      }
    } else if (viewId == R.id.btn_chatAction) {
      processChatAction();
    } else if (viewId == R.id.msg_emoji) {
      toggleEmojiKeyboard();
    } else if (viewId == R.id.msg_attach) {
      hideBottomHint();
      openMediaView(false, false);
    } else if (viewId == R.id.msg_send) {
      if (!leaveInlineMode()) {
        if (inputView != null && !isSelfChat() && !tdlib.hasPremium() && inputView.hasOnlyPremiumFeatures()) {
          showBottomHint(Strings.buildMarkdown(this, Lang.getString(R.string.MessageContainsPremiumFeatures), null), false);
        } else if (isEditingMessage()) {
          saveMessage(true);
        } else if (areScheduled) {
          tdlib.ui().showScheduleOptions(this, getChatId(), false, (modifiedSendOptions, disableMarkdown) -> send(modifiedSendOptions), null, null);
        } else if (com.dpkydv.nggram.chats.NggramAiTools.rewriteBeforeSend(this)) {
          // NGgram: this chat rewrites what is sent in its style first (it sends when the new text is in)
        } else {
          send(null);
        }
      }
    } else if (viewId == R.id.btn_scroll) {
      scrollToUnreadOrStartMessage();
    } else if (viewId == R.id.btn_mention) {
      manager.scrollToNextMention();
    } else if (viewId == R.id.btn_reaction) {
      manager.scrollToNextUnreadReaction();
    } else if (viewId == R.id.msg_command) {
      // FIXME: rely on some state, not on icon id
      if (lastCmdResource == R.drawable.deproko_baseline_bots_command_26) {
        onCommandClick();
      } else if (lastCmdResource == R.drawable.baseline_apps_24 && nggramBotMenuButton != null) {
        com.dpkydv.nggram.miniapps.NggramMiniApps.openFromMenuButton(this, nggramBotMenuUserId, nggramBotMenuButton.url);
      } else if (lastCmdResource == R.drawable.deproko_baseline_bots_keyboard_26 ||
        lastCmdResource == R.drawable.baseline_direction_arrow_down_24 ||
        lastCmdResource == R.drawable.baseline_keyboard_24) {
        toggleCommandsKeyboard();
      }
    } else if (viewId == R.id.btn_search_prev) {
      manager.moveToNextResult(false);
    } else if (viewId == R.id.btn_search_next) {
      manager.moveToNextResult(true);
    }
  }

  private boolean leaveInlineMode () {
    if (sendButton.inInlineMode()) {
      CharSequence currentUsername = inputView.getInlineSearchContext().getInlineUsername();
      if (currentUsername != null) {
        currentUsername = "@" + currentUsername + " ";
        if (inputView.getText().toString().equals(currentUsername.toString())) {
          inputView.setInput("", false, true);
        } else {
          inputView.setInput(currentUsername, true, true);
        }
      }
      return true;
    }
    return false;
  }

  private void send (TdApi.MessageSendOptions sendOptions) {
    send(sendOptions, true);
  }

  private void send (TdApi.MessageSendOptions sendOptions, boolean applyMarkdown) {
    if (isEditingMessage()) {
      saveMessage(applyMarkdown);
    } else if (nggramHasPictures()) {
      nggramSendPictures(sendOptions, applyMarkdown); // NGgram
    } else if (hasAttachedFiles()) {
      if (isSendingText) {
        return;
      }

      final TdApi.FormattedText caption = inputView != null ? inputView.getOutputText(applyMarkdown) : null;
      final ArrayList<InlineResult<?>> selectedItems = new ArrayList<>(attachedFiles.getCurrentItems());
      // NGgram: documents over Telegram's upload limit are left out here (a file path's size is cheap to read), so Undo
      // send and the caption only see what is sent; sendFiles checks content:// files it can only size on its thread
      for (int i = selectedItems.size() - 1; i >= 0; i--) {
        final InlineResult<?> item = selectedItems.get(i);
        final String itemPath = item.getType() == InlineResult.TYPE_DOCUMENT ? item.getId() : null;
        if (!StringUtils.isEmpty(itemPath) && !itemPath.startsWith("content://") && TD.nggramRefuseOversize(tdlib, U.getFileName(itemPath), TD.nggramFileSize(itemPath, false))) {
          selectedItems.remove(i);
        }
      }

      final ArrayList<MediaBottomFilesController.MusicEntry> musicEntries = new ArrayList<>();
      final ArrayList<String> files = new ArrayList<>();

      for (InlineResult<?> result : selectedItems) {
        switch (result.getType()) {
          case InlineResult.TYPE_AUDIO: {
            musicEntries.add((MediaBottomFilesController.MusicEntry) ((InlineResultCommon) result).getTag());
            break;
          }
          case InlineResult.TYPE_DOCUMENT: {
            files.add(result.getId());
            break;
          }
        }
      }

      if (musicEntries.isEmpty() && files.isEmpty()) {
        return;
      }

      if (!nggramUndoBypass && nggramHoldFiles(selectedItems, musicEntries, files, caption, sendOptions)) {
        return; // NGgram: Undo send, the documents and music wait
      }
      if (showSlowModeRestriction(sendButton != null ? sendButton : inputView, sendOptions)) {
        // NGgram: slow mode refuses them all (the hint says until when), before the message box is locked for a send
        // that wouldn't happen: the files and their caption stay.
        return;
      }

      final List<TdApi.Message> sentMessages = new ArrayList<>(selectedItems.size());
      final ReplyInfo replyTo = getCurrentReplyId();
      final ArrayList<TdApi.Function<?>> functions = new ArrayList<>();
      final boolean[] isTimeout = new boolean[1];
      final long chatId = getChatId();

      setIsSendingText(true);
      manager.setSentMessages(sentMessages);
      Runnable clearInputRunnable = () -> {
        if (getChatId() == chatId) {
          clearInputAfterSend(true, true, replyTo, true);
          UI.showToast(Lang.getString(R.string.SlowFileAccess), Toast.LENGTH_LONG);
          isTimeout[0] = true;
        }
      };

      UI.post(clearInputRunnable, MathUtils.clamp(50 * selectedItems.size(), 200, 500));

      final List<TdApi.Function<?>> musicFunctions = getSendMusicFunctions(sendButton, musicEntries, true, !musicEntries.isEmpty(), caption, sendOptions);
      sendFiles(sendButton, files, true, true, !musicEntries.isEmpty() && !files.isEmpty() ? null : caption, sendOptions, filesFunctions -> {
        if (filesFunctions != null) {
          functions.addAll(filesFunctions);
        }
        if (musicFunctions != null) {
          functions.addAll(musicFunctions);
        }
        if (functions.isEmpty()) {
          // NGgram: a restriction refused every file (it showed why): nothing to send, the message box unlocks as it was
          UI.cancel(clearInputRunnable);
          if (!isTimeout[0] && getChatId() == chatId) {
            clearInputAfterSend(false, true, replyTo, true);
          }
          return;
        }
        executeSendMessageFunctions(functions, sentMessages, sendOptions != null && sendOptions.schedulingState != null, success -> UI.post(() -> {
          if (!isTimeout[0] && getChatId() == chatId) {
            clearInputAfterSend(true, true, replyTo, true);
          }
          UI.cancel(clearInputRunnable);
        }));
      });
    } else {
      sendText(applyMarkdown, sendOptions);
    }
  }

  @Override
  public void onMoreItemPressed (int id) {
    if (id == R.id.btn_phone_call || id == R.id.btn_videoCall) {
      final long userId = chat != null ? tdlib.chatUserId(chat.id) : 0;
      if (userId != 0) {
        tdlib.context().calls().nggramCallPicked(this, userId, id == R.id.btn_videoCall); // NGgram: nggramShowCallMenu
      }
      return;
    }
    if (id == R.id.btn_nggramAddToHomeScreen) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramHomeShortcut.add(tdlib, chat.id); // NGgram
      }
      return;
    }
    if (tdlib.ui().processLeaveButton(this, null, getChatId(), id, null)) {
      return;
    }
    if (id == R.id.btn_copyLink || id == R.id.btn_share) {
      tdlib.client().send(new TdApi.GetBackgroundUrl(getArgumentsStrict().wallpaperObject.name, TGBackground.makeBlurredBackgroundType(getArgumentsStrict().wallpaperObject.type, backgroundParamsView != null && backgroundParamsView.isBlurred())), result -> {
        if (result.getConstructor() == TdApi.HttpUrl.CONSTRUCTOR) {
          TdApi.HttpUrl url = (TdApi.HttpUrl) result;
          runOnUiThreadOptional(() -> {
            if (id == R.id.btn_copyLink) {
              UI.copyText(url.url, R.string.CopiedLink);
            } else {
              ShareController c = new ShareController(context(), tdlib());
              c.setArguments(new ShareController.Args(url.url));
              c.show();
              hideCursorsForInputView();
            }
          });
        }
      });
    } else if (id == R.id.btn_openLinkedChat) {
      openLinkedChat(false);
    } else if (id == R.id.btn_openDirectMessages) {
      openLinkedChat(true);
    } else if (id == R.id.btn_manageGroup) {
      manageGroup();
    } else if (id == R.id.btn_deleteThread) {
      deleteThread();
    } else if (id == R.id.btn_viewScheduled) {
      viewScheduledMessages(false);
    } else if (id == R.id.btn_nggramChatHistory) {
      if (chat != null) {
        com.dpkydv.nggram.history.NggramHistoryController c = new com.dpkydv.nggram.history.NggramHistoryController(context, tdlib);
        c.setArguments(new com.dpkydv.nggram.history.NggramHistoryController.Args(chat.id));
        navigateTo(c);
      }
    } else if (id == R.id.btn_nggramOpenXDrive) {
      nggramOpenXDrive();
    } else if (id == R.id.btn_nggramSavedByChat) {
      navigateTo(new com.dpkydv.nggram.chats.NggramSavedTopicsController(context, tdlib)); // NGgram
    } else if (id == R.id.btn_nggramNotSpam) {
      if (chat != null) {
        final long chatId = chat.id;
        tdlib.send(new TdApi.MarkChatAsNotSpam(chatId), (ok, error) -> {
          if (error != null) {
            UI.showError(error);
          } else {
            UI.showToast(R.string.NggramNotSpamDone, Toast.LENGTH_SHORT);
          }
        });
      }
    } else if (id == R.id.btn_nggramOpenCommunity) {
      com.dpkydv.nggram.chats.NggramCommunityController.open(this, com.dpkydv.nggram.chats.NggramCommunityController.communityOf(tdlib, chat));
    } else if (id == R.id.btn_nggramTopicsLayout) {
      if (chat != null) {
        com.dpkydv.nggram.topics.NggramForums.promptTopicsView(this, chat, () -> {
          if (isDestroyed()) {
            return;
          }
          nggramUpdateTabs(); // Tabs picked here: the tabs show at once
          if (nggramTabsMode()) {
            nggramOpenedAsTabs = true;
          }
          nggramCheckForumLayout(); // List picked in the tabs: the topic list takes this chat's place
        });
      }
    } else if (id == R.id.btn_nggramViewAsTopics) {
      if (chat != null) {
        TdApi.Chat forum = chat;
        if (com.dpkydv.nggram.topics.NggramForums.openTopicList(this, forum, true) && tdlib.isForum(forum.id)) { // NGgram: this screen goes once the topics have slid in (only groups keep the choice on the server)
          tdlib.send(new TdApi.ToggleChatViewAsTopics(forum.id, true), tdlib.typedOkHandler());
        }
      }
    } else if (id == R.id.btn_nggramInboxDelete) {
      final TdApi.DirectMessagesChatTopic topic = chat != null ? com.dpkydv.nggram.topics.NggramChannelInbox.find(tdlib, chat.id, messageTopicId) : null;
      if (topic != null) {
        com.dpkydv.nggram.topics.NggramChannelInbox.confirmDelete(this, topic, this::navigateBack); // NGgram: only this person's
      }
    } else if (id == R.id.btn_nggramInboxByPerson) {
      if (chat != null) {
        com.dpkydv.nggram.topics.NggramChannelInbox.showByPerson(this, chat); // NGgram
      }
    } else if (id == R.id.btn_nggramAutoTranslate) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramAutoTranslate.setEnabled(tdlib, chat.id, !com.dpkydv.nggram.chats.NggramAutoTranslate.isEnabled(tdlib, chat.id)); // NGgram
      }
    } else if (id == R.id.btn_nggramExportChat) {
      if (chat != null) {
        com.dpkydv.nggram.export.NggramExport.prompt(this, chat.id, messageTopicId); // NGgram: Telegram Desktop's HTML + JSON export
      }
    } else if (id == R.id.btn_nggramRecentActions) {
      if (chat != null) {
        MessagesController c = new MessagesController(context, tdlib); // NGgram
        c.setArguments(new MessagesController.Arguments(MessagesController.PREVIEW_MODE_EVENT_LOG, null, chat));
        navigateTo(c);
      }
    } else if (id == R.id.btn_nggramRenameLocally) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramLocalNames.promptRename(this, chat.id); // NGgram
      }
    } else if (id == R.id.btn_nggramAddToFolder) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramFolderPicker.show(this, chat.id); // NGgram
      }
    } else if (id == R.id.btn_nggramLaterSnoozeChat) {
      if (chat != null) {
        com.dpkydv.nggram.later.NggramLaterPicker.showForChats(this, tdlib, new long[] {chat.id}, null, null); // NGgram Later
      }
    } else if (id == R.id.btn_nggramLaterUnsnooze) {
      if (chat != null) {
        com.dpkydv.nggram.later.NggramLaterPicker.unsnooze(this, tdlib, chat.id); // NGgram Later
      }
    } else if (id == R.id.btn_nggramGoToFirstMessage) {
      if (chat != null) {
        // NGgram: loads the history from its oldest message.
        highlightMessage(new MessageId(chat.id, MessageId.MIN_VALID_ID));
      }
    } else if (id == R.id.btn_nggramDeleteMyMessages) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramMessageActions.confirmDeleteMyMessages(this, chat.id); // NGgram
      }
    } else if (id == R.id.btn_nggramDeleteAllPosts) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramMessageActions.confirmDeleteAllPosts(this, chat.id); // NGgram
      }
    } else if (id == R.id.btn_nggramFindDelete) {
      if (chat != null) {
        com.dpkydv.nggram.chats.NggramFindDelete.show(this, chat.id); // NGgram: Find and delete
      }
    } else if (id == R.id.btn_nggramGhostExclude) {
      // NGgram: reading starts or stops right away, so reopen the history in place.
      if (chat != null) {
        boolean exclude = !com.dpkydv.nggram.ghost.NggramGhost.isExcluded(tdlib, chat.id);
        com.dpkydv.nggram.ghost.NggramGhost.setExcluded(tdlib, chat.id, exclude);
        UI.showToast(exclude ? R.string.NggramGhostExcludedHint : R.string.NggramGhostIncludedHint, Toast.LENGTH_SHORT);
        TdApi.Chat chat = this.chat;
        saveDraft();
        manager.destroy(this);
        setArguments(new Arguments(openedFromChatList, chat, messageThread, messageTopicId, null, MessagesManager.HIGHLIGHT_MODE_NONE, null));
      }
    } else if (id == R.id.btn_nggramCheckIn) {
      if (chat != null) {
        com.dpkydv.nggram.checkin.NggramCheckInSheet.open(this, chat.id, messageTopicId); // NGgram: Check In
      }
    } else if (id == R.id.btn_nggramUndoSendExclude) {
      // NGgram: Undo send, per chat. Sending right away also sends what waits here now.
      com.dpkydv.nggram.chats.NggramUndoSend.setExcluded(this, !com.dpkydv.nggram.chats.NggramUndoSend.isExcluded(this));
    } else if (id == R.id.btn_sendScreenshotNotification) {
      UI.showToast("Sent screenshot notification", Toast.LENGTH_SHORT);
      tdlib.onScreenshotTaken((int) (System.currentTimeMillis() / 1000l));
    } else if (id == R.id.btn_debugShowHideBottomBar) {
      if (bottomButtonAction == BOTTOM_ACTION_NONE) {
        showBottomButton(BOTTOM_ACTION_TEST, 0, true);
      } else {
        hideBottomBar(true);
      }
    } else if (id == R.id.btn_chatFontSizeScale) {
      Settings.instance().toggleChatFontSizeScaling();
      manager.rebuildLayouts();
    } else if (id == R.id.btn_chatFontSizeReset) {
      Settings.instance().resetChatFontSize();
      if (fontSliderView != null) {
        updateFontSliderValue(fontSliderView);
      }
      if (nggramStylePanel != null) {
        nggramStylePanel.refresh(); // NGgram
      }
      manager.rebuildLayouts();
    } else if (id == R.id.btn_botHelp || id == R.id.btn_botSettings) {
      if (chat != null) {
        if (tdlib.chatFullyBlocked(chat.id)) {
          tdlib.unblockSender(tdlib.sender(chat.id), tdlib.okHandler());
        }
        if (actionMode == ACTION_BOT_START) {
          hideActionButton();
        }
        sendText(id == R.id.btn_botHelp ? "/help" : "/settings", false, false, false, Td.newSendOptions());
      }
    } else if (id == R.id.btn_showPinnedMessage) {
      manager.restorePinnedMessage();
    } else if (id == R.id.btn_shareMyContact) {
      TdApi.User user = tdlib.myUser();
      if (user == null) {
        return;
      }
      showOptions(TD.getUserName(user) + ", " + Strings.formatPhone(user.phoneNumber), new int[] {R.id.btn_shareMyContact, R.id.btn_cancel}, new String[] {Lang.getString(R.string.ShareMyContactInfo), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_contact_phone_24, R.drawable.baseline_cancel_24}, (itemView, id1) -> {
        if (id1 == R.id.btn_shareMyContact) {
          sendContact(tdlib.myUser(), true, Td.newSendOptions());
        }
        return true;
      });
    } else if (id == R.id.btn_reportChat) {
      reportChat(null, null);
    } else if (id == R.id.btn_search) {
      if (manager.isReadyToSearch()) {
        openSearchMode();
      }
    } else if (id == R.id.btn_mute) {
      if (chat != null) {
        tdlib.ui().toggleMute(this, chat.id, false, null);
      }
    }
  }

  private void reportChat (@Nullable MessageWithProperties[] messages, final @Nullable Runnable after) {
    TdApi.Message[] array;
    if (messages != null) {
      array = new TdApi.Message[messages.length];
      for (int i = 0; i < array.length; i++) {
        array[i] = messages[i].message;
      }
    } else {
      array = null;
    }
    TdlibUi.reportChat(this, getChatId(), array, null, after, true);
  }

  public static final int PREVIEW_MODE_NONE = 0;
  public static final int PREVIEW_MODE_WALLPAPER = 1;
  public static final int PREVIEW_MODE_FONT_SIZE = 2;
  public static final int PREVIEW_MODE_EVENT_LOG = 3;
  public static final int PREVIEW_MODE_SEARCH = 4;
  public static final int PREVIEW_MODE_WALLPAPER_OBJECT = 5;

  @Override
  public boolean saveInstanceState (Bundle outState, String keyPrefix) {
    Arguments args = getArguments();
    if (args != null) {
      super.saveInstanceState(outState, keyPrefix);
      outState.putInt(keyPrefix + "type", args.constructor);
      outState.putLong(keyPrefix + "chat_id", args.chat != null ? args.chat.id : 0);
      outState.putString(keyPrefix + "chat_list", args.chatList != null ? TD.makeChatListKey(args.chatList) : "");
      if (args.messageThread != null) {
        args.messageThread.saveTo(outState, keyPrefix + "thread");
      }
      Td.put(outState, keyPrefix + "topicId", args.messageTopicId);
      Td.put(outState, keyPrefix + "filter_", args.searchFilter);
      if (args.constructor == 1 || args.constructor == 4) {
        outState.putInt(keyPrefix + "mode", args.highlightMode);
        if (args.highlightMessageId != null) {
          outState.putLong(keyPrefix + "message_id", args.highlightMessageId.getMessageId());
          outState.putLong(keyPrefix + "message_chat_id", args.highlightMessageId.getChatId());
        }
      }
      if (args.constructor == 2) {
        outState.putInt(keyPrefix + "mode", args.previewMode);
      }
      if (args.constructor == 3 || args.constructor == 4) {
        outState.putString(keyPrefix + "query", args.searchQuery);
        Td.put(outState, keyPrefix + "sender_", args.searchSender);
      }
      outState.putBoolean(keyPrefix + "scheduled", args.areScheduled);
      return true;
    }
    return false;
  }

  @Override
  public boolean restoreInstanceState (Bundle in, String keyPrefix) {
    int constructor = in.getInt(keyPrefix + "type", 0);
    long chatId = in.getLong(keyPrefix + "chat_id", 0);
    TdApi.Chat chat = tdlib.chatSync(chatId);
    if (chatId != 0 && chat == null)
      return false;
    TdApi.ChatList chatList = TD.chatListFromKey(in.getString(keyPrefix + "chat_list", null));
    ThreadInfo messageThread = ThreadInfo.restoreFrom(tdlib, in, keyPrefix + "thread");
    TdApi.MessageTopic topicId = Td.restoreMessageTopic(in, keyPrefix + "topicId");
    if (messageThread == ThreadInfo.INVALID)
      return false;
    TdApi.SearchMessagesFilter filter = Td.restoreSearchMessagesFilter(in, keyPrefix + "filter_");
    Arguments args = null;
    switch (constructor) {
      case 0: {
        args = new Arguments(tdlib, chatList, chat, messageThread, topicId, filter);
        break;
      }
      case 1: {
        int highlightMode = in.getInt(keyPrefix + "mode", 0);
        long highlightMessageId = in.getLong(keyPrefix + "message_id", 0);
        long highlightMessageChatId = in.getLong(keyPrefix + "message_chat_id", 0);
        args = new Arguments(chatList, chat, messageThread, topicId, highlightMessageId != 0 ? new MessageId(highlightMessageChatId, highlightMessageId) : null, highlightMode, filter);
        break;
      }
      case 2: {
        int previewMode = in.getInt(keyPrefix + "mode", 0);
        args = new Arguments(previewMode, chatList, chat);
        break;
      }
      case 3: {
        if (topicId instanceof TdApi.MessageTopicSavedMessages) {
          // NGgram: Saved Messages by chat
          args = new Arguments(chatList, chat, (TdApi.MessageTopicSavedMessages) topicId);
          break;
        }
        if (topicId instanceof TdApi.MessageTopicDirectMessages && filter != null) {
          args = new Arguments(chatList, chat, topicId, filter);
          break;
        }
        String query = in.getString(keyPrefix + "query", null);
        TdApi.MessageSender sender = Td.restoreMessageSender(in, keyPrefix + "sender_");
        args = new Arguments(chatList, chat, query, sender, filter);
        break;
      }
      case 4: {
        String query = in.getString(keyPrefix + "query", null);
        TdApi.MessageSender sender = Td.restoreMessageSender(in, keyPrefix + "sender_");
        int highlightMode = in.getInt(keyPrefix + "mode", 0);
        long highlightMessageId = in.getLong(keyPrefix + "message_id", 0);
        long highlightMessageChatId = in.getLong(keyPrefix + "message_chat_id", 0);
        args = new Arguments(chatList, chat, query, sender, filter, highlightMessageId != 0 ? new MessageId(highlightMessageChatId, highlightMessageId) : null, highlightMode);
        break;
      }
    }
    if (args != null) {
      super.restoreInstanceState(in, keyPrefix);
      args.areScheduled = in.getBoolean(keyPrefix + "scheduled", false);
      setArguments(args);
      return true;
    }
    return false;
  }

  public static class Arguments {
    private final int constructor;

    public final TdApi.Chat chat;
    public final TdApi.ChatList chatList;
    public final MessageId highlightMessageId;
    public final int highlightMode;

    public final boolean inPreviewMode;
    public final int previewMode;

    public MessageId foundMessageId;
    public @Nullable String searchQuery;
    public TdApi.MessageSender searchSender;
    public TdApi.SearchMessagesFilter searchFilter;

    public boolean areScheduled, openKeyboard;

    public final @Nullable ThreadInfo messageThread;
    public final @Nullable TdApi.MessageTopic messageTopicId;

    public Referrer referrer;
    public TdApi.InternalLinkTypeVideoChat videoChatOrLiveStreamInvitation;
    public TdApi.FormattedText fillDraft;
    public boolean startCall;

    public long eventLogUserId;

    public @Nullable TdApi.Background wallpaperObject;
    /** NGgram: what Chat style (PREVIEW_MODE_WALLPAPER) opens with, one of NggramChatStylePanel's. */
    public int nggramStyleTool;
    /** NGgram: the wallpaper screen (PREVIEW_MODE_WALLPAPER) sets the wallpaper of this chat instead of the app's. */
    public long nggramWallpaperChatId;

    public Arguments (Tdlib tdlib, TdApi.ChatList chatList, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic messageTopicId, TdApi.SearchMessagesFilter filter) {
      this.constructor = 0;
      this.chatList = chatList;
      this.chat = chat;
      this.messageThread = messageThread;
      this.messageTopicId = messageTopicId;
      this.highlightMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, messageThread);
      this.highlightMessageId = MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, highlightMode);
      this.searchFilter = filter;

      this.inPreviewMode = false;
      this.previewMode = 0;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic messageTopicId, MessageId highlightMessageId, int highlightMode, TdApi.SearchMessagesFilter filter) {
      this.constructor = 1;
      this.chatList = chatList;
      this.chat = chat;
      this.messageThread = messageThread;
      this.messageTopicId = messageTopicId;
      this.highlightMessageId = highlightMessageId;
      this.highlightMode = highlightMode;
      this.searchFilter = filter;

      this.inPreviewMode = false;
      this.previewMode = 0;
    }

    public Arguments (int previewMode, TdApi.ChatList chatList, TdApi.Chat chat) {
      this.constructor = 2;
      this.previewMode = previewMode;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = null;

      this.inPreviewMode = true;
      this.highlightMode = MessagesManager.HIGHLIGHT_MODE_NONE;
      this.highlightMessageId = null;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable String query, @Nullable TdApi.MessageSender sender, @Nullable TdApi.SearchMessagesFilter filter) {
      this.constructor = 3;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = null;
      this.searchQuery = query;
      this.searchSender = sender;
      this.searchFilter = filter;

      this.inPreviewMode = true;
      this.previewMode = PREVIEW_MODE_SEARCH;
      this.highlightMode = 0;
      this.highlightMessageId = null;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable String query, @Nullable TdApi.MessageSender sender, @Nullable TdApi.SearchMessagesFilter filter,  MessageId highlightMessageId, int highlightMode) {
      this.constructor = 4;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = null;
      this.searchQuery = query;
      this.searchSender = sender;
      this.searchFilter = filter;

      this.inPreviewMode = true;
      this.previewMode = PREVIEW_MODE_SEARCH;
      this.highlightMessageId = highlightMessageId;
      this.highlightMode = highlightMode;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable ThreadInfo messageThread, @Nullable TdApi.MessageTopic messageTopicId, MessageId highlightMessageId, int highlightMode, TdApi.SearchMessagesFilter filter, MessageId foundMessageId, String globalSearchQuery) {
      this.constructor = 5;
      this.chatList = chatList;
      this.chat = chat;
      this.messageThread = messageThread;
      this.messageTopicId = messageTopicId;
      this.highlightMessageId = highlightMessageId;
      this.highlightMode = highlightMode;
      this.searchFilter = filter;

      this.foundMessageId = foundMessageId;
      this.searchQuery = globalSearchQuery;

      this.inPreviewMode = false;
      this.previewMode = 0;
    }

    /** NGgram: what {@code filter} finds in one topic of a chat (the pinned messages of one person's messages to a channel). */
    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, TdApi.MessageTopic topicId, TdApi.SearchMessagesFilter filter) {
      this.constructor = 3;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = topicId;
      this.searchQuery = null;
      this.searchSender = null;
      this.searchFilter = filter;

      this.inPreviewMode = true;
      this.previewMode = PREVIEW_MODE_SEARCH;
      this.highlightMode = 0;
      this.highlightMessageId = null;
    }

    /** NGgram: one chat of Saved Messages, read-only (official "Saved Messages by chat"). */
    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, TdApi.MessageTopicSavedMessages savedMessagesTopic) {
      this.constructor = 3;
      this.chat = chat;
      this.chatList = chatList;
      this.messageThread = null;
      this.messageTopicId = savedMessagesTopic;
      this.searchQuery = "";
      this.searchSender = null;
      this.searchFilter = null;

      this.inPreviewMode = true;
      this.previewMode = PREVIEW_MODE_SEARCH;
      this.highlightMode = 0;
      this.highlightMessageId = null;
    }

    public Arguments (TdApi.ChatList chatList, TdApi.Chat chat, @Nullable TdApi.MessageSender sender) {
      this.constructor = 6;
      this.chatList = chatList;
      this.chat = chat;
      this.highlightMessageId = null;
      this.highlightMode = 0;
      this.searchSender = sender;
      this.inPreviewMode = false;
      this.previewMode = 0;
      this.messageThread = null;
      this.messageTopicId = null;
    }

    public Arguments referrer (Referrer referrer) {
      this.referrer = referrer;
      return this;
    }

    public Arguments setScheduled (boolean areScheduled) {
      if (areScheduled && messageThread != null) {
        throw new IllegalArgumentException();
      }
      this.areScheduled = areScheduled;
      return this;
    }

    public Arguments fillDraft (@Nullable TdApi.FormattedText fillDraft) {
      this.fillDraft = !Td.isEmpty(fillDraft) ? fillDraft : null;
      return this;
    }

    public Arguments startCall (boolean startCall) {
      this.startCall = startCall;
      return this;
    }

    public Arguments setOpenKeyboard (boolean openKeyboard) {
      this.openKeyboard = openKeyboard;
      return this;
    }

    public Arguments setWallpaperObject (TdApi.Background wallpaperObject) {
      this.wallpaperObject = wallpaperObject;
      return this;
    }

    public Arguments voiceChatInvitation (TdApi.InternalLinkTypeVideoChat voiceChatInvitation) {
      this.videoChatOrLiveStreamInvitation = voiceChatInvitation;
      return this;
    }

    public Arguments eventLogUserId (long eventLogUserId) {
      this.eventLogUserId = eventLogUserId;
      return this;
    }
  }

  public static class Referrer {
    public final String inviteLink;

    public Referrer (String inviteLink) {
      this.inviteLink = inviteLink;
    }
  }

  public boolean areScheduledOnly () {
    return areScheduled;
  }

  private boolean inPreviewMode;
  private int previewMode;
  private @Nullable MessageId foundMessageId;
  private @Nullable MessageId searchFromUserMessageId;
  private @Nullable String previewSearchQuery;
  private TdApi.MessageSender previewSearchSender;
  private TdApi.SearchMessagesFilter previewSearchFilter;
  private ThreadInfo messageThread;
  private TdApi.MessageTopic messageTopicId;
  private boolean areScheduled;
  private Referrer referrer;
  private TdApi.InternalLinkTypeVideoChat voiceChatInvitation;
  private boolean needStartCall;
  private TdApi.FormattedText fillDraft;
  private boolean openKeyboard;

  public boolean inWallpaperMode () {
    return inPreviewMode && (previewMode == PREVIEW_MODE_WALLPAPER || previewMode == PREVIEW_MODE_WALLPAPER_OBJECT);
  }

  public boolean inWallpaperPreviewMode () {
    return inPreviewMode && previewMode == PREVIEW_MODE_WALLPAPER_OBJECT;
  }

  public boolean inPreviewMode () {
    return inPreviewMode;
  }

  /** The chat shows what messages look like as that is changed. */
  public boolean inTextSizeMode () {
    return nggramInChatStyle();
  }

  // NGgram: Chat style (Appearance): one page for what were two, the wallpaper and what messages look like. The controls are
  // NggramChatStylePanel's with Expressive design; the classic look has the wallpapers and the sliders under each other

  private @Nullable com.dpkydv.nggram.compose.NggramChatStylePanel nggramStylePanel;
  private @Nullable WallpaperAdapter nggramStyleWallpapers;
  /** What the page starts with: the text size when it is opened for that (PREVIEW_MODE_FONT_SIZE). */
  private int nggramStyleTool;

  /** Not the wallpaper of one chat, nor the preview of a wallpaper somebody sent. */
  public boolean nggramInChatStyle () {
    return inPreviewMode && previewMode == PREVIEW_MODE_WALLPAPER && nggramWallpaperChatId() == 0;
  }

  private boolean nggramPreviewPlain;

  /** Chat style: its chat has bubbles now; plain messages while one of its controls is about those. */
  public boolean nggramShowsBubbles () {
    return !nggramPreviewPlain;
  }

  private void nggramShowBubbles (boolean bubbles) {
    if (nggramPreviewPlain == bubbles) {
      nggramPreviewPlain = !bubbles;
      manager.loadPreview(); // made again: a message is laid out for one or the other
      if (wallpaperView != null) {
        wallpaperView.invalidate();
      }
      messagesView.invalidate();
      updateShadowColor();
      nggramPreviewToBottom();
    }
  }

  private void nggramOnStyleChanged (boolean reload) {
    manager.onUpdateTextSize();
    manager.rebuildLayouts();
    if (reload) {
      manager.loadPreview();
    }
    nggramPreviewToBottom();
  }

  private void nggramMakeStylePanel (Context context) {
    nggramStyleWallpapers = new WallpaperAdapter(this, ThemeManager.instance().currentTheme(false).getId());
    nggramPreviewPlain = nggramInChatStyle() && nggramStyleTool != com.dpkydv.nggram.compose.NggramChatStylePanel.WALLPAPER && !tdlib.settings().useBubbles();
    nggramStylePanel = new com.dpkydv.nggram.compose.NggramChatStylePanel(context, tdlib, new com.dpkydv.nggram.compose.NggramChatStylePanel.Host() {
      @Override
      public void onStyleChanged (boolean reload) {
        nggramOnStyleChanged(reload);
      }

      @Override
      public void onPreviewBubbles (boolean bubbles) {
        nggramShowBubbles(bubbles);
      }

      @Override
      public void onBlur () {
        if (backgroundParamsView != null) {
          backgroundParamsView.nggramToggle();
        }
      }

      @Override
      public void onGallery () {
        nggramOpenWallpaperGallery();
      }
    }, nggramStyleWallpapers, nggramStyleTool, nggramWallpaperChatId() != 0);
    bottomWrap.addView(nggramStylePanel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    bottomSpace.setAlpha(0f); // the wallpaper goes on under the panel, to the edge of the screen
    nggramKeepPreviewAtBottom();
  }

  private void nggramKeepPreviewAtBottom () {
    messagesView.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> {
      if (b - t != oldB - oldT) {
        nggramPreviewToBottom();
      }
    });
  }

  private void nggramSyncBlur () {
    if (nggramStylePanel != null && backgroundParamsView != null) {
      nggramStylePanel.setBlur(backgroundParamsView.isBlurred(), backgroundParamsView.nggramIsAvailable());
    }
  }

  /** A photo of your own as the wallpaper: with access to the photos, or Telegram X can't read the one that is picked. */
  public void nggramOpenWallpaperGallery () {
    final Runnable open = () -> {
      if (!isDestroyed()) {
        Intents.openGallery(context, false);
      }
    };
    if (!context().permissions().requestReadExternalStorage(Permissions.ReadType.IMAGES, grantType -> open.run())) {
      open.run();
    }
  }

  /** NGgram: Chat style in the classic look: what messages look like, under the wallpapers. */
  private void nggramAddStyleSliders (Context context) {
    FrameLayoutFix textWrap = new FrameLayoutFix(context);
    textWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(49f)));
    ViewSupport.setThemedBackground(textWrap, ColorId.filling, this);

    TextView tv1 = new NoScrollTextView(context);
    tv1.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
    tv1.setText("T");
    tv1.setTypeface(Fonts.getRobotoBold());
    tv1.setTextColor(Theme.textDecentColor());
    addThemeTextDecentColorListener(tv1);
    tv1.setGravity(Gravity.CENTER);
    tv1.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(46f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
    textWrap.addView(tv1);

    TextView tv2 = new NoScrollTextView(context);
    tv2.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
    tv2.setText("T");
    tv2.setGravity(Gravity.CENTER);
    tv2.setPadding(0, 0, 0, Screen.dp(1f));
    tv2.setTypeface(Fonts.getRobotoBold());
    tv2.setTextColor(Theme.textDecentColor());
    addThemeTextDecentColorListener(tv2);
    tv2.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(46f), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
    textWrap.addView(tv2);

    fontSliderView = new SliderView(context);
    addThemeInvalidateListener(fontSliderView);
    fontSliderView.setSlideEnabled(true, false);
    fontSliderView.nggramSetTouchAnywhere(true); // NGgram: a tap or drag anywhere on the track
    fontSliderView.setValueCount(Settings.CHAT_FONT_SIZES.length);
    updateFontSliderValue(fontSliderView);
    fontSliderView.setListener(new SliderView.Listener() {
      @Override
      public void onSetStateChanged (SliderView view, boolean isSetting) {
        if (!isSetting) {
          int index = Math.round(view.getValue() * (float) (Settings.CHAT_FONT_SIZES.length - 1));
          view.animateValue((float) index / (float) (Settings.CHAT_FONT_SIZES.length - 1));
        }
      }

      @Override
      public void onValueChanged (SliderView view, float factor) {
        int index = Math.round(factor * (float) (Settings.CHAT_FONT_SIZES.length - 1));
        if (Settings.instance().setChatFontSize(Settings.CHAT_FONT_SIZES[index])) {
          manager.onUpdateTextSize();
          manager.rebuildLayouts();
          nggramPreviewToBottom(); // NGgram
        }
      }

      @Override
      public boolean allowSliderChanges (SliderView view) {
        return true;
      }
    });
    fontSliderView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    fontSliderView.setForceBackgroundColorId(ColorId.sliderInactive);
    fontSliderView.setPadding(tv2.getLayoutParams().width, 0, tv2.getLayoutParams().width, 0);
    fontSliderView.setColorId(ColorId.sliderActive, false);
    textWrap.addView(fontSliderView);

    // NGgram: the controls scroll in a panel of at most 42% of the window, so the preview above keeps most of the
    // chat in sight while they change it
    final LinearLayout nggramPanel = new LinearLayout(context);
    nggramPanel.setOrientation(LinearLayout.VERTICAL);
    final android.widget.ScrollView nggramPanelScroll = new android.widget.ScrollView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        final int max = Math.round(getResources().getDisplayMetrics().heightPixels * .42f);
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
      }
    };
    nggramPanelScroll.setVerticalScrollBarEnabled(false);
    nggramPanelScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
    nggramPanelScroll.addView(nggramPanel, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    bottomWrap.addView(nggramPanelScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    nggramPanel.addView(textWrap);
    com.dpkydv.nggram.appearance.NggramChatLook.addRows(this, nggramPanel, () -> nggramOnStyleChanged(false), () -> manager.loadPreview()); // stickers, emoji, bubbles
    nggramKeepPreviewAtBottom(); // the list gets shorter as the panel grows
  }

  // NGgram: the Chat look (and Message font size) preview rests at the bottom, so the newest
  // demo bubble is never cut by the panel below it
  private boolean nggramPreviewResetPending;

  public void nggramPreviewToBottom () {
    if (!inTextSizeMode() || messagesView == null || nggramPreviewResetPending) {
      return;
    }
    nggramPreviewResetPending = true;
    messagesView.post(() -> {
      nggramPreviewResetPending = false;
      manager.resetScroll();
    });
  }

  private long linkedChatId;

  public void setArguments (Arguments args) {
    com.dpkydv.nggram.chats.NggramUndoSend.onOwnerDestroyed(this); // NGgram: what waits goes before this screen shows another chat
    if (nggramUndoBar != null) {
      nggramUndoBar.reset();
    }
    if (nggramUndoBubbles != null) {
      nggramUndoBubbles.reset();
    }
    super.setArguments(args);

    this.chat = args.chat;
    this.customBotPlaceholder = null;
    this.customCaptionPlaceholder = null;
    this.messageThread = args.messageThread;
    this.messageTopicId = args.messageTopicId;
    this.openedFromChatList = args.chatList;
    this.linkedChatId = 0;
    this.areScheduled = args.areScheduled;
    this.referrer = args.referrer;
    this.voiceChatInvitation = args.videoChatOrLiveStreamInvitation;
    this.needStartCall = args.startCall;
    this.previewSearchQuery = args.searchQuery;
    this.previewSearchSender = args.searchSender;
    this.previewSearchFilter = args.searchFilter;
    this.manager.setHighlightMessageId(args.highlightMessageId, args.highlightMode);
    this.inPreviewMode = args.inPreviewMode;
    this.previewMode = args.previewMode;
    this.nggramStyleTool = args.nggramStyleTool;
    if (inPreviewMode && previewMode == PREVIEW_MODE_FONT_SIZE) { // NGgram: on the one page now
      this.previewMode = PREVIEW_MODE_WALLPAPER;
      this.nggramStyleTool = com.dpkydv.nggram.compose.NggramChatStylePanel.SIZES;
    }
    this.openKeyboard = args.openKeyboard;
    this.foundMessageId = args.foundMessageId;
    this.fillDraft = args.fillDraft;

    if (contentView != null) {
      updateView();
    }
  }

  private boolean isEventLog () {
    return inPreviewMode && previewMode == PREVIEW_MODE_EVENT_LOG;
  }

  private boolean ignoreDraftLoad;
  private Object itemToShare;

  public void setShareItem (Object shareItem) {
    this.itemToShare = shareItem;
    this.ignoreDraftLoad = shareItem != null && shouldIgnoreDraftLoad(shareItem);
  }

  private static boolean shouldIgnoreDraftLoad (Object object) {
    return object instanceof TGSwitchInline;
  }

  private void shareItem () {
    if (itemToShare != null) {
      shareItem(itemToShare);
      itemToShare = null;
    }
  }

  public void shareItem (Object item) {
    if (item instanceof InlineResultButton) {
      if (!hasSendBasicMessagePermission()) {
        return;
      }
      processSwitchPm((InlineResultButton) item);
      return;
    }

    if (item instanceof TGSwitchInline) {
      if (!hasSendBasicMessagePermission()) {
        return;
      }
      if (inputView != null) {
        inputView.setInput(item.toString(), true, false);
      }
      return;
    }

    if (item instanceof String) {
      sendText((String) item, false, false, false, Td.newSendOptions());
      return;
    }

    if (item instanceof TdApi.User) {
      sendContact((TdApi.User) item, true, Td.newSendOptions());
      return;
    }

    if (item instanceof TGBotStart) {
      TGBotStart start = (TGBotStart) item;

      if (start.isGame()) {
        ReplyInfo replyInfo = getCurrentReplyId();
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendMessage(chat.id, topicId, null, sendOptions, new TdApi.InputMessageGame(start.getUserId(), start.getArgument()));
        return;
      } else if (start.useDeepLinking()) {
        if (!ChatId.isUserChat(chat.id) || start.ignoreExplicitUserInteraction()) {
          tdlib.sendBotStartMessage(start.getUserId(), chat.id, start.getArgument());
        } else {
          showActionBotButton(start.getArgument());
        }
        return;
      } else if (ChatId.isPrivate(chat.id)) {
        return;
      }

      tdlib.client().send(new TdApi.AddChatMember(chat.id, ((TGBotStart) item).getUserId(), 0), object -> {
        if (object.getConstructor() != TdApi.Ok.CONSTRUCTOR) {
          UI.showToast("Bot is already in chat", Toast.LENGTH_SHORT);
        }
      });

      return;
    }

    if (item instanceof TdApi.Message) {
      forwardMessage((TdApi.Message) item);
      return;
    }

    if (item instanceof TdApi.Audio) {
      sendAudio((TdApi.Audio) item, false);
      return;
    }
  }

  public void reloadData () {
    manager.loadFromStart();
  }

  private CancellableResultHandler adminsHandler;

  private void updateView () {
    if (selectedMessageIds != null) {
      clearSelectedMessageIds();
    }

    if (sendButton != null) {
      sendButton.getSlowModeCounterController(tdlib).setCurrentChat(getChatId());
      sendButton.getSlowModeCounterController(tdlib).setSlowModeCounterUpdateListener(this::onSlowModeCounterUpdate);
    }
    if (messageSenderButton != null) {
      messageSenderButton.setInSlowMode(tdlib.inSlowMode(getChatId()));
    }
    clearSwitchPmButton();
    clearReply();
    canSendMessageToUser = null;

    resetEditState();
    forceHideToast();
    topBar.hideAll(false);

    resetSearchControls();
    updateSelectMessageSenderInterface(false);
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.dismiss();
    }

    tdlib.ui().updateTTLButton(R.id.menu_secretChat, headerView, chat, true);
    messagesView.setMessageAnimatorEnabled(false);
    // messagesView.showDateForcely();

    if (botHelper != null) {
      botHelper.destroy();
      botHelper = null;
    }
    if (liveLocation != null) {
      liveLocation.destroy();
      liveLocation = null;
    }

    if (previewMode == PREVIEW_MODE_NONE) {
      updateForcedSubtitle(); // must be called before calling headerCell.setChat
      headerCell.setCallback(areScheduled ? null : this);
    }
    TdApi.Chat headerChat = messageThread != null ? tdlib.chatSync(messageThread.getContextChatId()) : null;
    headerCell.setChat(tdlib, headerChat != null ? headerChat : chat, messageThread);
    nggramUpdateTitleMargin(); // NGgram: also when the header keeps the previous chat's buttons (fillMenuItems isn't called then)
    nggramBindTopicHeader();

    if (inPreviewMode) {
      switch (previewMode) {
        case PREVIEW_MODE_EVENT_LOG:
          showActionButton(R.string.Settings, ACTION_EVENT_LOG_SETTINGS);
          manager.openEventLog(chat);
          messagesView.setItemAnimator(new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 120l));
          if (getArgumentsStrict().eventLogUserId != 0 && headerCell != null) {
            manager.applyEventLogFilters(new TdApi.ChatEventLogFilters(true, true, true, true, true, true, true, true, true, true, true, true, true, true, true), new long[] { getArgumentsStrict().eventLogUserId });
          }
          break;
        case PREVIEW_MODE_SEARCH:
          manager.openSearch(chat, messageTopicId, previewSearchQuery, previewSearchSender, previewSearchFilter); // NGgram: topic for Saved Messages by chat
          updateBottomBar(false);
          break;
        default:
          manager.loadPreview();
          break;
      }
      return;
    }

    setLockFocusView(chat != null && tdlib.canSendBasicMessage(chat) ? inputView : null, false);

    if (chat == null) {
      return;
    }
    if (chat.messageSenderId != null) {
      getChatAvailableMessagesSenders(null);
    }
    if (inputView != null) {
      // inputView.setIgnoreAnyChanges(true);
      boolean enabled = !isInputLess();
      if (inputView.isEnabled() != enabled) {
        inputView.setEnabled(enabled);
      }
      if (enabled) {
        inputView.setNoPersonalizedLearning(Settings.instance().needsIncognitoMode(chat));
      }
    }

    TdApi.DraftMessage draftMessage = null;
    if (tdlib.canSendBasicMessage(chat)) {
      draftMessage = getDraftMessage();
      if (!Td.isEmpty(fillDraft)) {
        if (Td.isEmpty(draftMessage) /*allow dropping replyTo*/) {
          draftMessage = new TdApi.DraftMessage(
            null,
            0,
            new TdApi.DraftMessageContentText(fillDraft, null),
            0,
            null
          );
        } else if (!Td.equalsTo(Td.textContent(draftMessage), fillDraft)) {
          promptDraftPrefillOnFocus = true;
        }
      }
      TdApi.InputMessageReplyTo replyTo = draftMessage != null ? draftMessage.replyTo : null;
      if (replyTo != null && replyTo.getConstructor() != TdApi.InputMessageReplyToStory.CONSTRUCTOR) {
        if (!ignoreDraftLoad) {
          forceDraftReply(replyTo);
        }
      }
      updateSilentButton(tdlib.isChannel(chat.id));
    }
    if (!inPreviewMode && !isInForceTouchMode()) {
      checkActionBar();
      nggramCheckBusinessBotBar(); // NGgram
      checkJoinRequests(chat.pendingJoinRequests);
      checkCanSendMessagesToUser(true);
    }
    if (inputView != null) {
      inputView.setChat(chat, messageThread, draftMessage != null ? draftMessage.content : null, getCustomInputPlaceholder(), silentButton != null && silentButton.getIsSilent());
    }
    ignoreDraftLoad = false;
    discardAttachedFiles(false);
    nggramLoadPictures(); // NGgram
    updateBottomBar(false);

    closeCommandsKeyboard(false);

    if (previewSearchSender == null) {
      manager.openChat(chat, messageThread, messageTopicId, previewSearchFilter, this, areScheduled, !inPreviewMode && !isInForceTouchMode());
    }
    nggramTranslatedFrom.clear();
    nggramTranslateSuggest = false; // NGgram: a new chat, its own suggestion
    nggramSuggestChecked.clear();
    nggramSuggestForeign = 0;
    nggramUpdateTranslateBar(); // NGgram

    updateShadowColor();
    if (scheduleButton != null && scheduleButton.setVisible(messageThread == null && tdlib.chatHasScheduled(chat.id) && nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_SCHEDULED))) {
      commandButton.setTranslationX(nggramAttachShift(scheduleButton.isVisible() ? 0 : scheduleButton.getLayoutParams().width));
      attachButtons.updatePivot();
    }

    // Preloading data so profile will not jump when opening
    switch (chat.type.getConstructor()) {
      case TdApi.ChatTypePrivate.CONSTRUCTOR:
      case TdApi.ChatTypeSecret.CONSTRUCTOR: {
        tdlib.cache().userFull(TD.getUserId(chat));
        break;
      }
      case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
        tdlib.cache().basicGroupFull(ChatId.toBasicGroupId(chat.id));
        break;
      }
      case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
        tdlib.cache().supergroupFull(ChatId.toSupergroupId(chat.id));
        break;
      }
    }

    // Loading bot information after the messages to display them faster

    boolean isMultiChat = tdlib.isMultiChat(chat.id);

    if (isMultiChat || tdlib.isBotChat(chat)/* || (TGUtils.isChannel(chat) && TGUtils.hasWritePermission(chat))*/) {
      nggramBotMenuButton = null;
      updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
      updateCommandButton(false);
      botHelper = new BotHelper(this, chat);
      nggramLoadBotMenuButton(chat);
    } else {
      nggramBotMenuButton = null;
      updateCommandButton(0);
      botHelper = null;
    }

    liveLocation = new LiveLocationHelper(context, tdlib, chat.id, getMessageTopicId(), liveLocationView, false, this);
    liveLocation.init();

    if (inputView != null) {
      // NGgram: in a private chat with a person, "/" offers your quick replies (Telegram Business)
      inputView.setCommandListProvider(botHelper != null ? botHelper : com.dpkydv.nggram.business.NggramQuickReplyCommands.forChat(context, tdlib, chat));
      // inputView.setIgnoreAnyChanges(false);
    }

    final long chatId = getChatId();
    tdlib.client().send(new TdApi.GetChatAdministrators(chatId), adminsHandler = new CancellableResultHandler() {
      @Override
      public void processResult (TdApi.Object object) {
        if (object.getConstructor() == TdApi.ChatAdministrators.CONSTRUCTOR) {
          tdlib.ui().post(() -> {
            if (!isCancelled()) {
              if (getChatId() == chatId) {
                manager.setChatAdmins((TdApi.ChatAdministrators) object);
              }
            }
          });
        }
      }
    });

    if (emojiLayout != null) {
      emojiLayout.setAllowPremiumFeatures(isSelfChat());
    }

    updateCounters(false);
    checkRestriction();
    checkLinkedChat();
  }

  public void updateShadowColor () {
    if (bottomShadowView != null) {
      bottomShadowView.setColorId(manager.useBubbles() ? ColorId.bubble_chatSeparator : ColorId.chatSeparator);
    }
  }

  private void cancelAdminsRequest () {
    if (adminsHandler != null) {
      adminsHandler.cancel();
      adminsHandler = null;
    }
  }

  private void updateCounters (boolean animated) {
    if (chat != null) {
      if (messageThread != null) {
        int unreadCount;
        if (messageThread.hasUnreadMessages(chat) && !areScheduledOnly()) {
          unreadCount = messageThread.getUnreadMessageCount() != ThreadInfo.UNKNOWN_UNREAD_MESSAGE_COUNT ? messageThread.getUnreadMessageCount() : Tdlib.CHAT_MARKED_AS_UNREAD;
        } else {
          unreadCount = 0;
        }
        setUnreadCountBadge(unreadCount, animated);
        setMentionCountBadge(0);
        setReactionCountBadge(0);
      } else if (nggramInForumTopic()) {
        // NGgram: inside a forum topic show the topic's own counters, not the whole forum's.
        nggramApplyTopicCounters(animated);
        nggramScheduleTopicRefresh();
      } else if (nggramInChannelTopic()) {
        final TdApi.DirectMessagesChatTopic topic = com.dpkydv.nggram.topics.NggramChannelInbox.find(tdlib, chat.id, messageTopicId); // NGgram: this person's
        setUnreadCountBadge(topic != null && !areScheduledOnly() ? (int) topic.unreadCount : 0, animated);
        setMentionCountBadge(0);
        setReactionCountBadge(topic != null ? (int) topic.unreadReactionCount : 0);
      } else {
        setUnreadCountBadge(chat.unreadCount, true);
        setMentionCountBadge(chat.unreadMentionCount);
        setReactionCountBadge(chat.unreadReactionCount);
      }
      if (bottomButtonAction == BOTTOM_ACTION_TOGGLE_MUTE) {
        showBottomButton(bottomButtonAction, 0, animated);
      }
    }
  }

  private long nggramGhostUnreadChatId, nggramGhostUnreadMessageId;

  /**
   * NGgram: with ghost mode's "don't read" nothing gets marked read, so the chat's first unread message never
   * moves. Jump to it only once and only while it's still below the screen, then go to the bottom.
   */
  private boolean nggramGhostSkipUnread () {
    if (chat == null || !manager.readMessagesDisabled() || isInForceTouchMode()) {
      return false;
    }
    MessageId unread = MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, MessagesManager.HIGHLIGHT_MODE_UNREAD);
    if (unread == null) {
      return true;
    }
    if (nggramGhostUnreadChatId == unread.getChatId() && nggramGhostUnreadMessageId == unread.getMessageId()) {
      return true;
    }
    TGMessage bottom = manager.findBottomMessage();
    if (bottom != null && bottom.getChatId() == unread.getChatId() && bottom.getBiggestId() >= unread.getMessageId()) {
      return true;
    }
    nggramGhostUnreadChatId = unread.getChatId();
    nggramGhostUnreadMessageId = unread.getMessageId();
    return false;
  }

  private void scrollToUnreadOrStartMessage () {
    int anchorMode = MessagesManager.getAnchorHighlightMode(tdlib.id(), chat, messageThread);
    // NGgram: the chat's unread position belongs to other topics; inside a topic go to its latest message.
    if (!manager.hasReturnMessage() && !nggramInForumTopic() && !nggramInChannelTopic() && !nggramGhostSkipUnread()) {
      if (!inPreviewMode && !isInForceTouchMode() && anchorMode == MessagesManager.HIGHLIGHT_MODE_UNREAD) {
        MessageId messageId = MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, anchorMode);
        manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD_NEXT, null, true);
        return;
      }
      if (chat != null && MessagesManager.canGoUnread(chat, messageThread)) {
        MessageId messageId = MessagesManager.getAnchorMessageId(tdlib.id(), chat, messageThread, MessagesManager.HIGHLIGHT_MODE_UNREAD);
        int firstUnreadIndex = manager.indexOfFirstUnreadMessage();
        TGMessage bottom = manager.findBottomMessage();
        MessageId bottomMessageId = bottom != null ? bottom.toMessageId() : null;
        int messageIndex = manager.getAdapter().indexOfMessageContainer(messageId);
        if (bottomMessageId == null || bottomMessageId.getChatId() != messageId.getChatId()) {
          if (messageIndex != -1) {
            manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD_NEXT, null, true);
          } else {
            manager.resetByMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD);
          }
          return;
        } else if (bottomMessageId.getMessageId() < messageId.getMessageId()) {
          int bottomMessageIndex = manager.getAdapter().indexOfMessageContainer(bottomMessageId);
          if (firstUnreadIndex == -1 || bottomMessageIndex > firstUnreadIndex) {
            if (messageIndex != -1 && (bottomMessageIndex - messageIndex > 1 || (firstUnreadIndex != -1 && bottomMessageIndex > firstUnreadIndex))) {
              manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD_NEXT, null, true);
              return;
            }
            if (messageIndex == -1) {
              manager.resetByMessage(messageId, MessagesManager.HIGHLIGHT_MODE_UNREAD);
              return;
            }
          }
        }
      }
    }
    manager.scrollToStart(false);
  }

  public boolean centerMessage (long chatId, long messageId, boolean delayed, boolean centered) {
    if (getChatId() == chatId && chatId != 0) {
      return manager.centerMessage(chatId, messageId, delayed, centered);
    }
    return false;
  }

  public boolean calculateScrollDyForCenterVideoMessage (final long chatId, final long messageId, MessagesManager.VideoScrollParameters out) {
    if (getChatId() == chatId && chatId != 0) {
      return manager.calculateScrollDyForCenterVideoMessage(chatId, messageId, out);
    }
    return false;
  }

  @Override
  protected void onFocusStateChanged () {
    nggramSetSelectionBack(isFocused() && inSelectMode()); // NGgram: only while this chat is in front
    checkRoundVideo();
    com.dpkydv.nggram.chats.NggramInlineVideo.onChatFocusChanged(this, isFocused()); // NGgram: Play videos in chat
    checkInlineResults();
    checkBroadcastingSomeAction();
    if (pinnedMessagesBar != null) {
      pinnedMessagesBar.setAnimationsDisabled(!isFocused());
      if (!isFocused()) {
        // NGgram: list changes wait until this chat is focused. On focus the bar shows or hides if that waited and
        // catches up with its list in the frame after the slide's end (nggramOnFocusSettled, posted by onFocus)
        pinnedMessagesBar.nggramSetHeld(true);
      }
    }
  }

  private void checkInlineResults () {
    context().setInlineResultsHidden(this, !isFocused() || pagerScrollOffset >= 1f);
    context().setEmojiSuggestionsVisible(isFocused() && !(pagerScrollOffset >= 1f) && canShowEmojiSuggestions);
  }

  public void checkRoundVideo () {
    checkRoundVideo(-1, -1, false);
  }

  public void checkRoundVideo (int first, int last, boolean onScroll) {
    if (isInForceTouchMode()) {
      /*NavigationController navigation = UI.getContext(getContext()).getNavigation();
      if (navigation != null) {
        ViewController c = navigation.getCurrentStackItem();
        if (c instanceof MessagesController && ((MessagesController) c).getChatId() == getChatId()) {
          return;
        }
        c = navigation.getPreviousStackItem();
        if (c instanceof MessagesController && ((MessagesController) c).getChatId() == getChatId()) {
          return;
        }
      }*/
      return;
    }

    if (messagesView.isComputingLayout()) {
      UI.post(() -> {
        if (!isDestroyed()) {
          checkRoundVideo(-1, -1, onScroll);
        }
      });
      return;
    }

    final RoundVideoController roundVideoController = context().getRoundVideoController();
    MessageViewGroup targetView = null;
    boolean targetChat = false;
    targetChat = getChatId() == roundVideoController.getPlayingChatId();
    if (targetChat) {
      long playingMessageId = roundVideoController.getPlayingMessageId();
      LinearLayoutManager manager = this.manager.getLayoutManager();
      if (first == -1) {
        first = manager.findFirstVisibleItemPosition();
      }
      if (last == -1) {
        last = manager.findLastVisibleItemPosition();
      }
      if (first != -1 && last != -1 && !messagesView.isComputingLayout()) {
        MessagesAdapter adapter = this.manager.getAdapter();
        final int messageCount = adapter.getMessageCount();
        if (messageCount > 0) {
          for (int i = first; i <= last; i++) {
            if (i >= 0 && i < messageCount && MessagesHolder.isMessageType(adapter.getItemViewType(i)) && adapter.getItem(i).getId() == playingMessageId) {
              View view = manager.findViewByPosition(i);
              if (view instanceof MessageViewGroup) {
                TGMessage msg = ((MessageViewGroup) view).getMessageView().getMessage();
                if (msg != null && msg.getId() == playingMessageId) {
                  targetView = ((MessageViewGroup) view);
                  break;
                }
              }
            }
          }
        }
      }
    }
    roundVideoController.setAttachedToView(targetView, isInForceTouchMode() ? this : null);
    if (targetChat && onScroll) {
      roundVideoController.onMessagesScroll();
    }
  }

  @Override
  public void onChatDefaultMessageSenderIdChanged (long chatId, TdApi.MessageSender senderId) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        updateInputHint();
        updateSelectMessageSenderInterface(true);
      }
    });
  }

  public void updateInputHint () {
    if (inputView != null) {
      inputView.updateMessageHint(chat, messageThread, getCustomInputPlaceholder(), Config.NEED_SILENT_BROADCAST && silentButton != null ? silentButton.getIsSilent() : tdlib.chatDefaultDisableNotifications(getChatId()));
    }
  }

  private boolean isReplyRequired () {
    if (reply != null || nggramInChannelTopic()) { // NGgram: one person's messages: what is written goes to them
      return false;
    }
    TdApi.Supergroup supergroup = tdlib.chatToSupergroup(getChatId());
    if (supergroup != null && supergroup.isAdministeredDirectMessagesGroup) {
      return true;
    }

    return false;
  }

  private void updateBottomBar (boolean isUpdate) {
    setInputBlockFlag(FLAG_INPUT_TEXT_DISABLED, !tdlib.canSendBasicMessage(chat) || nggramTopicClosedForMe); // NGgram: closed topics
    if (sendButton != null) {
      sendButton.getSlowModeCounterController(tdlib).updateSlowModeTimer(isUpdate);
    }
    if (messageSenderButton != null) {
      messageSenderButton.setInSlowMode(tdlib.inSlowMode(getChatId()));
    }
    if (isUpdate) {
      updateInputHint();
    }
    if (isInForceTouchMode()) {
      setInputVisible(false, false);
      return;
    }
    if (inPreviewSearchMode()) {
      setInputVisible(false, false);
      if (arePinnedMessages()) {
        showBottomButton(BOTTOM_ACTION_UNPIN_ALL, 0, isUpdate);
      }
      return;
    }
    TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);
    if (tdlib.isChannel(chat.id) && status != null && !TD.isAdmin(status)) {
      setInputVisible(false, false);
      if (TD.isLeft(status)) {
        showBottomButton(BOTTOM_ACTION_FOLLOW, 0, isUpdate);
      } else {
        TdApi.SupergroupFullInfo info = tdlib.cache().supergroupFull(ChatId.toSupergroupId(chat.id));
        if (info != null && info.linkedChatId != 0) {
          showBottomButton(BOTTOM_ACTION_DISCUSS, info.linkedChatId, isUpdate);
        } else {
          showBottomButton(BOTTOM_ACTION_TOGGLE_MUTE, 0, isUpdate);
        }
      }
    } else if (tdlib.isRepliesChat(chat.id)) {
      setInputVisible(false, false);
      showBottomButton(BOTTOM_ACTION_TOGGLE_MUTE, 0, isUpdate);
    } else {
      hideBottomBar(isUpdate);

      TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chat.id);
      TdApi.Supergroup supergroup = tdlib.chatToSupergroup(chat.id);
      boolean joinSupergroupToSendMessages = messageThread == null || supergroup != null && supergroup.joinToSendMessages;
      if (canSendMessageToUser != null && canSendMessageToUser.getConstructor() != TdApi.CanSendMessageToUserResultOk.CONSTRUCTOR
        && canSendMessageToUser.getConstructor() != TdApi.CanSendMessageToUserResultUserHasPaidMessages.CONSTRUCTOR) { // NGgram: paying lets you write (NggramPaidMessages)
        switch (canSendMessageToUser.getConstructor()) {
          case TdApi.CanSendMessageToUserResultOk.CONSTRUCTOR:
            throw new IllegalStateException(); // unreachable
          case TdApi.CanSendMessageToUserResultUserIsDeleted.CONSTRUCTOR:
            showActionDeleteChatButton();
            break;
          case TdApi.CanSendMessageToUserResultUserRestrictsNewChats.CONSTRUCTOR: {
            showActionButton(Lang.getMarkdownString(this, R.string.UserNewChatRetricted, Lang.boldCreator(), tdlib.chatTitleShort(chat.id)), ACTION_EMPTY, false);
            break;
          }
          case TdApi.CanSendMessageToUserResultUserHasPaidMessages.CONSTRUCTOR: {
            TdApi.CanSendMessageToUserResultUserHasPaidMessages paidMessages = (TdApi.CanSendMessageToUserResultUserHasPaidMessages) canSendMessageToUser;
            showActionButton(Lang.getMarkdownPlural(this, R.string.UserMessagesPaid, paidMessages.outgoingPaidMessageStarCount, Lang.boldCreator(), tdlib.chatTitleShort(chat.id)), ACTION_EMPTY, false);
            break;
          }
          default:
            Td.assertCanSendMessageToUserResult_15fb1d0f();
            throw Td.unsupported(canSendMessageToUser);
        }
      } else if (secretChat != null && !TD.isSecretChatReady(secretChat)) {
        showSecretChatAction(secretChat);
      } else if (tdlib.chatFullyBlocked(chat.id) && tdlib.isUserChat(chat)) {
        showActionUnblockButton();
      } else if (tdlib.chatUserDeleted(chat) || (ChatId.isBasicGroup(chat.id) && (!tdlib.chatBasicGroupActive(chat.id) || TD.isNotInChat(status))) || (tdlib.isSupergroupChat(chat) && TD.isNotInChat(status) && joinSupergroupToSendMessages)) {
        if (tdlib.isSupergroupChat(chat) && status != null && TD.canReturnToChat(status)) {
          showActionJoinChatButton();
        } else if (messageThread != null) {
          CharSequence restrictionStatus = tdlib.getBasicMessageRestrictionText(chat);
          if (restrictionStatus != null && !hasSendSomeMediaPermission()) {
            showActionButton(restrictionStatus, ACTION_EMPTY, false);
          } else {
            hideActionButton();
          }
        } else {
          showActionDeleteChatButton();
        }
      } else if (tdlib.isBotChat(chat) && (chat.lastMessage == null || botStartArgument != null)) {
        showActionBotButton();
      } else {
        CharSequence restrictionStatus = tdlib.getBasicMessageRestrictionText(chat);
        if (restrictionStatus != null && !hasSendSomeMediaPermission()) {
          showActionButton(restrictionStatus, ACTION_EMPTY, false);
        } else if (isReplyRequired()) {
          showActionButton(Lang.getMarkdownString(this, R.string.ReplyRequiredHint), ACTION_AWAITING_REPLY, false);
        } else {
          hideActionButton();
        }
      }
    }
  }

  // video/audio btn

  private TooltipOverlayView.TooltipInfo tooltipInfo;

  private void showBottomHint (@StringRes int res) {
    showBottomHint(Lang.getString(res), false);
  }

  public void hideBottomHint () {
    if (tooltipInfo != null) {
      tooltipInfo.hide(true);
    }
  }

  private void showBottomHint (CharSequence text, boolean isError) {
    if (!isAttachedToNavigationController())
      return;
    if (tooltipInfo == null) {
      tooltipInfo = context().tooltipManager().builder(sendButton).locate((targetView, rect) -> sendButton.getTargetBounds(targetView, rect))
        .icon(isError ? R.drawable.baseline_warning_24 : 0)
        .ignoreViewScale(true)
        .controller(this)
        .show(tdlib, text);
      tooltipInfo.addOnCloseListener(this::onTooltipInfoClose);
    } else {
      tooltipInfo.reset(context().tooltipManager().newContent(tdlib, text, 0), isError ? R.drawable.baseline_warning_24 : 0);
      tooltipInfo.show();
    }
    isSlowModeRestrictionHintVisible = false;
    tooltipInfo.hideDelayed(false);
  }

  private boolean isSlowModeRestrictionHintVisible;

  private void onTooltipInfoClose (long duration) {
    isSlowModeRestrictionHintVisible = false;
  }

  private void onSlowModeCounterUpdate (int duration) {
    if (sendButton != null && tooltipInfo != null && tooltipInfo.isVisible() && isSlowModeRestrictionHintVisible) {
      CharSequence restriction = tdlib().getSlowModeRestrictionText(getChatId(), null);
      if (restriction != null) {
        tooltipInfo.reset(context().tooltipManager().newContent(tdlib, restriction, 0), R.drawable.baseline_warning_24);
      } else {
        tooltipInfo.hideNow();
      }
    }
  }

  @Override
  public void onPreferVideoModeChanged (boolean preferVideoMode) {
    if (!sendShown.getValue()) {
      showBottomHint(nggramRecordHint(preferVideoMode));
    }
  }

  @Override
  public void onRecordAudioVideoError (boolean preferVideoMode) {
    if (!sendShown.getValue()) {
      showBottomHint(nggramRecordHint(preferVideoMode));
    }
  }

  private static int nggramRecordHint (boolean preferVideoMode) {
    if (com.dpkydv.nggram.NggramSettings.instance().tapToRecord()) { // NGgram: Tap to record
      return preferVideoMode ? R.string.NggramTapToVideo : R.string.NggramTapToAudio;
    }
    return preferVideoMode ? R.string.HoldToVideo : R.string.HoldToAudio;
  }

  public void setInputVisible (boolean visible, boolean notEmpty) {
    RelativeLayout.LayoutParams params1 = (RelativeLayout.LayoutParams) scrollToBottomButtonWrap.getLayoutParams();
    RelativeLayout.LayoutParams params2 = (RelativeLayout.LayoutParams) mentionButtonWrap.getLayoutParams();
    RelativeLayout.LayoutParams params3 = (RelativeLayout.LayoutParams) reactionsButtonWrap.getLayoutParams();
    RelativeLayout.LayoutParams params4 = (RelativeLayout.LayoutParams) goToNextFoundMessageButtonBadge.getLayoutParams();
    RelativeLayout.LayoutParams params5 = (RelativeLayout.LayoutParams) goToPrevFoundMessageButtonBadge.getLayoutParams();
    if (visible) {
      params1.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params1.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params2.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params2.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params3.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params3.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params4.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params4.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
      params5.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
      params5.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
    } else {
      params1.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params1.addRule(RelativeLayout.ABOVE, 0);
      params2.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params2.addRule(RelativeLayout.ABOVE, 0);
      params3.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params3.addRule(RelativeLayout.ABOVE, 0);
      params4.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params4.addRule(RelativeLayout.ABOVE, 0);
      params5.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      params5.addRule(RelativeLayout.ABOVE, 0);
    }
    if (visible) {
      bottomWrap.setVisibility(View.VISIBLE);
      bottomSpace.setVisibility(View.VISIBLE);
      bottomShadowView.setVisibility(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? View.GONE : View.VISIBLE);
      if (replyBarView != null) {
        replyBarView.setVisibility(View.VISIBLE);
      }
      emojiButton.setVisibility(View.VISIBLE);
      if (notEmpty) {
        attachButtons.setVisibility(View.INVISIBLE);
        sendButton.setVisibility(View.VISIBLE);
        messageSenderButton.setVisibility(View.INVISIBLE);
      } else {
        attachButtons.setVisibility(View.VISIBLE);
        sendButton.setVisibility(View.INVISIBLE);
        if (canSelectSender()) {
          messageSenderButton.setVisibility(View.VISIBLE);
        }
      }
    } else {
      hideActionButton();
      bottomWrap.setVisibility(View.GONE);
      bottomSpace.setVisibility(View.GONE);
      if (replyBarView != null) {
        replyBarView.setVisibility(View.GONE);
      }
      bottomShadowView.setVisibility(View.GONE);
      emojiButton.setVisibility(View.GONE);
      attachButtons.setVisibility(View.GONE);
      sendButton.setVisibility(View.GONE);
      messageSenderButton.setVisibility(View.GONE);
    }
    nggramUpdateTypingAttach(); // NGgram
    updateBottomBarStyle();
    updateMessagesViewInset();
    if ((nggramUndoBar != null || nggramPictures != null) && messagesView != null && bottomShadowView != null) {
      updateReplyView(); // NGgram: the Undo send bar hides (or shows again) with the message box, the list follows
    }
    nggramRefreshQuickResult(); // NGgram: Quick results hide with the message box
  }

  @Override
  public void onEmojiUpdated (boolean isPackSwitch) {
    invalidateEmojiViews(false);
  }

  private boolean emojiScheduled;

  public void invalidateEmojiViews (boolean force) {
    if (isNavigationAnimating() && !force) {
      emojiScheduled = true;
      return;
    }
    if (replyBarView != null) {
      replyBarView.invalidate();
    }
    if (messagesView != null) {
      LinearLayoutManager manager = (LinearLayoutManager) messagesView.getLayoutManager();
      for (int i = 0; i < manager.getChildCount(); i++) {
        View v = manager.getChildAt(i);
        if (v != null) {
          v.invalidate();
        }
      }
    }
    if (emojiLayout != null) {
      emojiLayout.invalidateAll();
    }
    if (keyboardLayout != null) {
      for (int i = 0; i < keyboardLayout.getChildCount(); i++) {
        View v = keyboardLayout.getChildAt(i);
        if (v != null && v.getVisibility() == View.VISIBLE) {
          v.invalidate();
        }
      }
    }
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  @Override
  public int getId () {
    if (inPreviewMode) {
      switch (previewMode) {
        case PREVIEW_MODE_FONT_SIZE:
          return R.id.controller_fontSize;
        case PREVIEW_MODE_WALLPAPER:
          return R.id.controller_wallpaper;
        case PREVIEW_MODE_WALLPAPER_OBJECT:
          return R.id.controller_wallpaper_preview;
        case PREVIEW_MODE_EVENT_LOG:
          return R.id.controller_eventLog;
        case PREVIEW_MODE_SEARCH:
          return R.id.controller_searchPreview;
      }
      return 0;
    }
    return R.id.controller_messages;
  }

  public static int getSlideBackBound () {
    return TGMessage.getContentLeft();
  }

  @Override
  public boolean canSlideBackFrom (NavigationController navigationController, float x, float y) {
    if (context().getRecordAudioVideoController().isOpen()) {
      return false;
    }

    if (pagerScrollOffset > 0f) {
      return false;
    }

    if (hasAttachedFiles()) {
      return false;
    }

    if (nggramPictures != null && nggramPictures.isUnder(y + Views.getLocationInWindow(navigationController.getValue())[1])) {
      return false; // NGgram: the finger scrolls the pictures
    }

    if (hasEditedChanges()) {
      return false;
    }

    if (getChatId() == 0 || inPreviewMode) {
      /*switch (previewMode) {
          case PREVIEW_MODE_WALLPAPER:
            View view = wallpapersList.getLayoutManager().findViewByPosition(0);
            return view != null && view.getLeft() >= 0;
        }*/
      return previewMode == PREVIEW_MODE_NONE || !(y > contentView.getMeasuredHeight() - bottomWrap.getMeasuredHeight() + HeaderView.getSize(true));
    }

    int baseY = Views.getLocationInWindow(navigationController.getValue())[1];

    /*if (areInlineResultsVisible()) {
      return false;
    }*/

    int bound = (getSlideBackBound());

    if (emojiLayout != null && emojiLayout.getVisibility() == View.VISIBLE && y >= Views.getLocationInWindow(emojiLayout)[1] - baseY) {
      // NGgram: with Swipe between emoji categories a swipe right on the emoji grid goes to the previous category while
      // there is one (left with RTL, the back swipe's way there too): the back swipe starts there only from the
      // screen's edge then, as on the topic tabs (NggramEmojiCategorySwipe)
      final int[] nggramAt = Views.getLocationInWindow(emojiLayout); // a shared array: read before the next call
      final int nggramEmojiX = nggramAt[0], nggramEmojiY = nggramAt[1];
      final int nggramBaseX = Views.getLocationInWindow(navigationController.getValue())[0];
      if (emojiLayout.nggramCategorySwipeTakesBackSwipe(x - (nggramEmojiX - nggramBaseX), y - (nggramEmojiY - baseY))) {
        return false;
      }
      return emojiLayout.canSlideBack() && x <= bound;
    }

    if (inputView != null && inputView.getVisibility() == View.VISIBLE) {
      int inputY = Views.getLocationInWindow(inputView)[1] - baseY;
      if (y >= inputY && y < inputY + inputView.getMeasuredHeight()) {
        return x < emojiButton.getMeasuredWidth() || inputView.isEmpty();
      }
    }

    // NGgram: the topic tabs on top scroll sideways. A swipe on them scrolls them; the back swipe starts there only from
    // the screen's edge, or once they are scrolled back to their start (as with other sideways lists)
    if (nggramTabs != null && nggramTabs.isShown() && nggramTabs.getHeight() > 0) {
      final int tabsTop = Views.getLocationInWindow(nggramTabs)[1] - baseY;
      if (y >= tabsTop && y < tabsTop + nggramTabs.getHeight()) {
        final int width = contentView.getMeasuredWidth();
        final boolean fromEdge = Lang.rtl() ? x >= width - Screen.dp(12f) : x <= Screen.dp(12f);
        return fromEdge || !nggramTabs.canScrollHorizontally(Lang.rtl() ? 1 : -1);
      }
    }

    if (needTabs() && y < HeaderView.getSize(true))
      return false;

    if (Settings.instance().needChatQuickShare()) {
      if (Lang.rtl()) {
        int width = contentView.getMeasuredWidth();
        return width != 0 && x >= width - bound;
      } else {
        return x <= bound;
      }
    }

    return true;
  }

  @Override
  protected int getMenuId () {
    if (areScheduled)
      return 0;
    switch (previewMode) {
      case PREVIEW_MODE_EVENT_LOG:
        return R.id.menu_search;
      case PREVIEW_MODE_SEARCH:
        return 0;
      case PREVIEW_MODE_WALLPAPER_OBJECT:
      case PREVIEW_MODE_FONT_SIZE:
        return R.id.menu_more;
      case PREVIEW_MODE_WALLPAPER:
        return nggramInChatStyle() ? R.id.menu_nggramChatStyle : R.id.menu_gallery;
    }
    if (getChatId() != 0) {
      if (isSelfChat()) {
        // NGgram: with XDrive on, its button sits next to search (this header has no ⋮)
        return com.dpkydv.nggram.xdrive.XDrive.on() ? R.id.menu_nggramXDrive : R.id.menu_search;
      }
      if (isSecretChat()) {
        return R.id.menu_secretChat;
      }
      return nggramShowsCallButtons() ? R.id.menu_nggramChatCalls : R.id.menu_more; // NGgram: its own menu, with Call
    }
    return 0;
  }

  @Override
  protected int getSelectMenuId () {
    return R.id.menu_messageActions;
  }

  @Override
  public CharSequence getName () {
    switch (previewMode) {
      case PREVIEW_MODE_WALLPAPER:
        return Lang.getString(nggramInChatStyle() ? R.string.NggramChatStyle : R.string.Wallpaper);
      case PREVIEW_MODE_WALLPAPER_OBJECT:
        return Lang.getString(R.string.ChatBackgroundPreview);
      default:
        return Lang.getString(isSelfChat() ? R.string.SavedMessages : R.string.ChatPreview);
    }
  }

  @Override
  public View getCustomHeaderCell () {
    return inWallpaperPreviewMode() ? headerDoubleCell : needTabs() ? pagerHeaderView : getChatId() != 0 ? headerCell : null;
  }

  @Override
  public void onConfigurationChanged (Configuration newConfig) {
    super.onConfigurationChanged(newConfig);
    if (nggramTabsOnSide) {
      // NGgram: folding or unfolding switches the side tabs between the floating card and the full-height column
      nggramApplyRailLayout();
      nggramUpdateSideTabsOffset();
    }

    manager.rebuildLayouts();

    if (emojiKeyboardFrameLayout != null) {
      // NGgram: only close the emoji panel when the window changes size class or orientation (folding, unfolding,
      // rotating), not on a night mode, locale or keyboard change.
      com.dpkydv.nggram.layout.NggramWindow nggramWindow = context.nggramWindow();
      if (nggramWindow == null || nggramWindow.isConfigurationSizeChange()) {
        nggramFinishPanelSlide(); // NGgram: one on its way down has no place to go in the new size
        emojiState = false;
        if (emojiShown) {
          closeEmojiKeyboard();
        }
      }
      emojiKeyboardFrameLayout.rebuildLayout();
    }

    if (keyboardLayout != null) {
      nggramFinishPanelSlide(); // NGgram
      commandsState = false;
      if (commandsShown) {
        closeCommandsKeyboard(false);
      }
    }
  }

  public void checkEventLogSubtitle (boolean inSearch) {
    int res = inSearch ? R.string.EventLogSelectedEvents : R.string.EventLogAllEvents;
    String str = com.dpkydv.nggram.appearance.NggramR5Chat.on() ? Lang.getString(res) : Lang.lowercase(Lang.getString(res)); // NGgram M3E: sentence case
    headerCell.setForcedSubtitle(str);
    headerCell.setSubtitle(str);
  }

  @Override
  public void fillMenuItems (int id, HeaderView header, LinearLayout menu) {
    if (id == R.id.menu_more || id == R.id.menu_nggramChatCalls) {
      nggramAddCallButton(header, menu); // NGgram: a private chat's own header (menu_more) gets Call
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_nggramChatStyle) {
      if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) { // there it is on the card, with the wallpapers
        header.addButton(menu, R.id.menu_btn_gallery, R.drawable.baseline_image_24, getHeaderIconColorId(), this, Screen.dp(52f));
      }
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_gallery) {
      header.addButton(menu, R.id.menu_btn_gallery, R.drawable.baseline_image_24, getHeaderIconColorId(), this, Screen.dp(52f));
    } else if (id == R.id.menu_share) {
      header.addButton(menu, R.id.menu_btn_share, R.drawable.baseline_share_arrow_24, getHeaderIconColorId(), this, Screen.dp(52f));
    } else if (id == R.id.menu_clear) {
      header.addClearButton(menu, this).setColorId(ColorId.headerLightIcon);
    } else if (id == R.id.menu_search) {
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_nggramXDrive) {
      header.addButton(menu, R.id.btn_nggramOpenXDrive, R.drawable.baseline_cloud_24, getHeaderIconColorId(), this, Screen.dp(52f));
      header.addSearchButton(menu, this);
    } else if (id == R.id.menu_chat) {
      HeaderButton btn = header.addButton(menu, R.id.menu_btn_viewScheduled, R.drawable.baseline_date_range_24, getHeaderIconColorId(), this, Screen.dp(52f));
      btn.setVisibility(tdlib.chatHasScheduled(getChatId()) ? View.VISIBLE : View.GONE);
      nggramAddCallButton(header, menu);
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_secretChat) {
      nggramAddCallButton(header, menu);
      StopwatchHeaderButton headerButton = header.addStopwatchButton(menu, this);
      headerButton.forceValue(tdlib.ui().getTTLShort(getChatId()), isSecretChat() && tdlib.canChangeMessageAutoDeleteTime(chat.id));
      header.addMoreButton(menu, this);
    } else if (id == R.id.menu_messageActions) {
      int iconColorId = getSelectHeaderIconColorId();
      HeaderButton selectInBetweenBtn = header.addButton(menu, R.id.menu_btn_selectInBetween, R.drawable.baseline_toc_24, iconColorId, this, Screen.dp(49f));
      selectInBetweenBtn.setThemeColorId(getSelectHeaderIconColorId());
      selectInBetweenBtn.setTag(Lang.getString(R.string.SelectMessagesInBetween));
      selectInBetweenBtn.setVisibility(View.GONE);
      int totalButtonsCount = 0;
      boolean value;
      header.addButton(menu, R.id.menu_btn_send, R.drawable.baseline_send_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canSendSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addViewButton(menu, this, iconColorId)
        .setVisibility((value = canViewSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addReplyButton(menu, this, iconColorId)
        .setVisibility((value = canReplyToSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addEditButton(menu, this, iconColorId)
        .setVisibility((value = canEditSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addButton(menu, R.id.menu_btn_clearCache, R.drawable.templarian_baseline_broom_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canClearCacheSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addButton(menu, R.id.menu_btn_unpinAll, R.drawable.deproko_baseline_pin_undo_24, iconColorId, this, Screen.dp(52f))
        .setVisibility((value = canUnpinSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addRetryButton(menu, this, iconColorId)
        .setVisibility((value = canResendSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addDeleteButton(menu, this, iconColorId)
        .setVisibility((value = canDeleteSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      // NGgram: messages as an image (exteraGram), in both designs
      HeaderButton nggramAsImageBtn = header.addButton(menu, R.id.menu_btn_nggramShareAsImage, R.drawable.baseline_image_24, iconColorId, this, Screen.dp(52f));
      nggramAsImageBtn.setThemeColorId(iconColorId);
      nggramAsImageBtn.setTag(Lang.getString(R.string.NggramShareAsImage));
      nggramAsImageBtn.setVisibility(nggramCanShareSelectedAsImage() ? View.VISIBLE : View.GONE);

      HeaderButton reportButton = header.addButton(menu, R.id.menu_btn_report, R.drawable.baseline_report_24, iconColorId, this, Screen.dp(52f));

      header.addCopyButton(menu, this, iconColorId)
        .setVisibility((value = canCopySelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;
      header.addForwardButton(menu, this, iconColorId)
        .setVisibility((value = canShareSelectedMessages()) ? View.VISIBLE : View.GONE);
      if (value) totalButtonsCount++;

      reportButton.setVisibility(canReportSelectedMessages(totalButtonsCount) ? View.VISIBLE : View.GONE);
      if (nggramSelectionToolbar != null) {
        for (int actionId : NGGRAM_TOOLBAR_ACTIONS) { // NGgram: these live in the floating toolbar
          View button = menu.findViewById(actionId);
          if (button != null) {
            button.setVisibility(View.GONE);
          }
        }
      }
    }
  }

  private MessageWithProperties getSingleSelectedMessage () {
    if (selectedMessageIds != null && selectedMessageIds.size() == 1) {
      long messageId = selectedMessageIds.keyAt(0);
      TGMessage m = selectedMessageIds.valueAt(0);
      TdApi.Message message = m.getMessage(messageId);
      TdApi.MessageProperties properties = m.lastMessageProperties(messageId);
      return new MessageWithProperties(message, properties);
    }
    return null;
  }

  /** NGgram: Call next to ⋮. One button for both kinds (its menu asks which), so the name gets the room of the second one. */
  private void nggramAddCallButton (HeaderView header, LinearLayout menu) {
    if (nggramShowsCallButtons()) {
      header.addButton(menu, R.id.btn_nggramHeaderCall, R.drawable.baseline_phone_24, getHeaderIconColorId(), this, Screen.dp(48f));
    }
    nggramUpdateTitleMargin();
  }

  private void nggramUpdateTitleMargin () {
    if (headerCell != null && getMenuId() != 0 && !isSelfChat()) {
      // The title ends before the buttons: ⋮ (49dp, ChatHeaderView's default) and Call, left of a secret chat's timer
      final int callSpace = nggramShowsCallButtons() ? Screen.dp(48f) + (isSecretChat() ? Screen.dp(StopwatchHeaderButton.WIDTH) : 0) : 0;
      headerCell.setInnerRightMargin(Screen.dp(49f) + callSpace);
    }
  }

  /** NGgram: Voice call or Video call, in a menu like ⋮'s at the Call button. Only a voice call when the other side can't take video. */
  private void nggramShowCallMenu (View button) {
    final long userId = chat != null ? tdlib.chatUserId(chat.id) : 0;
    if (userId == 0 || headerView == null || isStackLocked() || context.isNavigationBusy()) {
      return;
    }
    final TdApi.UserFullInfo userFull = tdlib.cache().userFull(userId);
    final boolean video = com.dpkydv.nggram.call.NggramCallVideo.isAvailable() && (userFull == null || com.dpkydv.nggram.call.NggramCallVideo.canVideoCall(userFull));
    final IntList ids = new IntList(2), icons = new IntList(2);
    final StringList strings = new StringList(2);
    ids.append(R.id.btn_phone_call);
    strings.append(R.string.NggramVoiceCall);
    icons.append(R.drawable.baseline_phone_24);
    if (video) {
      ids.append(R.id.btn_videoCall);
      strings.append(R.string.NggramVideoCall);
      icons.append(R.drawable.baseline_videocam_24);
    }
    headerView.nggramShowMenuAt(button, ids.get(), strings.get(), icons.get(), this);
  }

  /** NGgram: a private chat with a person (not a bot, not yourself, not Telegram's own or a deleted account) shows Call in its bar. */
  private boolean nggramShowsCallButtons () {
    if (chat == null || previewMode != PREVIEW_MODE_NONE || isInForceTouchMode() || !com.dpkydv.nggram.NggramSettings.instance().chatCallButtons()) {
      return false;
    }
    final long userId = tdlib.chatUserId(chat.id);
    return userId != 0 && !tdlib.isSelfChat(chat.id) && !tdlib.isBotChat(chat.id) && !tdlib.isServiceNotificationsChat(chat.id) && !tdlib.chatUserDeleted(chat);
  }

  @Override
  public void onMenuItemPressed (int id, View view) {
    if (id == R.id.btn_nggramHeaderCall) {
      nggramShowCallMenu(view);
      return;
    }
    if (id == R.id.menu_btn_more) {
      if (inPreviewMode) {
        if (nggramInChatStyle()) {
          IntList ids = new IntList(2);
          StringList strings = new StringList(2);
          ids.append(R.id.btn_chatFontSizeScale);
          strings.append(Settings.instance().needChatFontSizeScaling() ? R.string.TextSizeScaleDisable : R.string.TextSizeScaleEnable);
          if (Settings.instance().canResetChatFontSize()) {
            ids.append(R.id.btn_chatFontSizeReset);
            strings.append(R.string.TextSizeReset);
          }
          showMore(ids.get(), strings.get(), 0);
        } else if (previewMode == PREVIEW_MODE_WALLPAPER_OBJECT) {
          IntList ids = new IntList(2);
          StringList strings = new StringList(2);
          ids.append(R.id.btn_share);
          strings.append(R.string.Share);
          ids.append(R.id.btn_copyLink);
          strings.append(R.string.CopyLink);
          showMore(ids.get(), strings.get(), 0);
        }
      } else {
        if (inputView != null && inputView.canFormatText()) {
          int count = 6;
          IntList ids = new IntList(count);
          StringList strings = new StringList(count);
          IntList icons = new IntList(count);

          if (inputView.canClearTextFormat()) {
            ids.append(R.id.btn_plain);
            strings.append(R.string.TextFormatClear);
            icons.append(R.drawable.baseline_format_clear_24);
          }

          ids.append(R.id.btn_bold);
          strings.append(R.string.TextFormatBold);
          icons.append(R.drawable.baseline_format_bold_24);

          ids.append(R.id.btn_italic);
          strings.append(R.string.TextFormatItalic);
          icons.append(R.drawable.baseline_format_italic_24);

          ids.append(R.id.btn_underline);
          strings.append(R.string.TextFormatUnderline);
          icons.append(R.drawable.baseline_format_underlined_24);

          ids.append(R.id.btn_strikethrough);
          strings.append(R.string.TextFormatStrikethrough);
          icons.append(R.drawable.baseline_strikethrough_s_24);

          ids.append(R.id.btn_monospace);
          strings.append(R.string.TextFormatCode);
          icons.append(R.drawable.baseline_code_24);

          ids.append(R.id.btn_nggramCodeBlock); // NGgram: code block with a language
          strings.append(R.string.NggramTextFormatCodeBlock);
          icons.append(R.drawable.baseline_code_24);

          ids.append(R.id.btn_spoiler);
          strings.append(R.string.TextFormatSpoiler);
          icons.append(R.drawable.baseline_eye_off_24);

          ids.append(R.id.btn_link);
          strings.append(R.string.TextFormatLink);
          icons.append(R.drawable.baseline_link_24);

          ids.append(R.id.btn_quote);
          strings.append(R.string.TextFormatQuote);
          icons.append(R.drawable.baseline_format_quote_close_24);

          showOptions(null, ids.get(), strings.get(), null, icons.get(), (itemView, id1) -> inputView.setSpan(id1));
        } else {
          showMore();
        }
      }
    } else if (id == R.id.menu_btn_gallery) {
      nggramOpenWallpaperGallery(); // NGgram
    } else if (id == R.id.menu_btn_clear) {
      if (isEventLog()) {
        clearSearchInput();
      } else {
        clearChatSearchInput();
      }
    } else if (id == R.id.btn_nggramOpenXDrive) {
      nggramOpenXDrive();
    } else if (id == R.id.menu_btn_search) {
      if (manager.isReadyToSearch()) {
        hideBottomHint();
        openSearchMode();
      }
    } else if (id == R.id.menu_btn_selectInBetween) {
      selectMessagesInBetween();
    } else if (id == R.id.menu_btn_stopwatch) {
      if (isSecretChat()) {
        tdlib.ui().showTTLPicker(context(), chat);
      }
    } else if (id == R.id.menu_btn_viewScheduled) {
      viewScheduledMessages(false);
    } else if (id == R.id.menu_btn_nggramShareAsImage) { // NGgram: messages as an image
      java.util.List<TGMessage> nggramSelected = nggramSelectedMessagesList();
      if (!nggramSelected.isEmpty()) {
        finishSelectMode(-1);
        com.dpkydv.nggram.chats.NggramMessagesImage.show(this, nggramSelected);
      }
    } else if (id == R.id.menu_btn_copy) {
      if (selectedMessageIds != null) {
        copySelectedMessages();
        finishSelectMode(-1);
      }
    } else if (id == R.id.menu_btn_report) {
      if (selectedMessageIds != null) {
        MessageWithProperties[] messages = selectedMessagesToArray();
        if (messages != null) {
          reportChat(messages, () -> finishSelectMode(-1));
        }
      }
    } else if (id == R.id.menu_btn_forward) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          c.shareMessages();
        }
        return;
      }
      if (selectedMessageIds != null) {
        int size = selectedMessageIds.size();
        if (size > 0) {
          TdApi.Message[] messages = new TdApi.Message[size];
          for (int i = 0; i < size; i++) {
            long messageId = selectedMessageIds.keyAt(i);
            TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(messageId);
            messages[i] = message;
          }
          shareMessages(messages, true);
        }
      }
    } else if (id == R.id.menu_btn_reply) {
      MessageWithProperties m = getSingleSelectedMessage();
      if (m != null) {
        showReply(m, null, 0, "", true, true);
        finishSelectMode(-1);
        if (inputView != null && inputView.isEmpty()) {
          Keyboard.show(inputView);
        }
      }
    } else if (id == R.id.menu_btn_edit) {
      MessageWithProperties m = getSingleSelectedMessage();
      if (m != null) {
        editMessage(m);
      }
    } else if (id == R.id.menu_btn_view) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          MessageId messageId = c.getSingularMessageId();
          if (messageId != null) {
            highlightMessage(messageId);
            c.setInMediaSelectMode(false);
          }
        }
      }
    } else if (id == R.id.menu_btn_send) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        showOptions(Lang.pluralBold(R.string.SendXMessagesNow, selectedMessageIds.size()), new int[] {R.id.btn_send, R.id.btn_cancel}, new String[] {Lang.getString(R.string.SendNow), Lang.getString(R.string.Cancel)}, null, new int[] {R.drawable.baseline_send_24, R.drawable.baseline_cancel_24}, (v, optionId) -> {
          if (optionId == R.id.btn_send && selectedMessageIds != null) {
            for (int i = selectedMessageIds.size() - 1; i >= 0; i--) {
              long messageId = selectedMessageIds.keyAt(i);
              tdlib.send(new TdApi.EditMessageSchedulingState(selectedMessageIds.valueAt(i).getChatId(), messageId, null), tdlib.typedOkHandler());
            }
            finishSelectMode(-1);
          }
          return true;
        });
      }
    } else if (id == R.id.menu_btn_clearCache) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          c.clearMessages();
        }
        return;
      }
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        final int size = selectedMessageIds.size();
        final SparseArrayCompat<TdApi.File> files = new SparseArrayCompat<>(size);
        for (int i = 0; i < size; i++) {
          TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(selectedMessageIds.keyAt(i));
          List<TdApi.File> filesList = TD.getFiles(message);
          if (filesList != null) {
            for (TdApi.File file : filesList) {
              if (TD.canDeleteFile(message, file)) {
                files.put(file.id, file);
              }
            }
          }
        }
        TD.deleteFiles(this, ArrayUtils.asArray(files, new TdApi.File[files.size()]), () -> finishSelectMode(-1));
      }
    } else if (id == R.id.menu_btn_unpinAll) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        showOptions(Lang.pluralBold(R.string.UnpinXMessages, selectedMessageIds.size()), new int[] {R.id.btn_unpinAll, R.id.btn_cancel}, new String[] {Lang.getString(R.string.Unpin), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.deproko_baseline_pin_undo_24, R.drawable.baseline_cancel_24}, (itemView, viewId) -> {
          if (viewId == R.id.btn_unpinAll) {
            final int size = selectedMessageIds.size();
            for (int i = 0; i < size; i++) {
              tdlib.send(new TdApi.UnpinChatMessage(chat.id, selectedMessageIds.keyAt(i)), tdlib.typedOkHandler());
            }
            exitOnTransformFinish = true;
            finishSelectMode(-1);
          }
          return true;
        });
      }
    } else if (id == R.id.menu_btn_delete) {
      if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
        if (c != null) {
          c.deleteMessages();
        }
        return;
      }
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        final int size = selectedMessageIds.size();
        final MessageWithProperties[] messages = new MessageWithProperties[size];
        for (int i = 0; i < size; i++) {
          long messageId = selectedMessageIds.keyAt(i);
          TGMessage m = selectedMessageIds.valueAt(i);
          TdApi.Message message = m.getMessage(messageId);
          TdApi.MessageProperties properties = m.lastMessageProperties(messageId);
          messages[i] = new MessageWithProperties(message, properties);
        }
        tdlib.ui().showDeleteOptions(this, messages, () -> finishSelectMode(-1));
      }
    } else if (id == R.id.menu_btn_retry) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        int count = 0;
        long lastMediaGroupId = 0;
        long lastChatId = 0;
        for (int i = 0; i < selectedMessageIds.size(); i++) {
          long messageId = selectedMessageIds.keyAt(i);
          TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(messageId);
          if (lastChatId != message.chatId || lastMediaGroupId != message.mediaAlbumId || lastMediaGroupId == 0) {
            lastChatId = message.chatId;
            lastMediaGroupId = message.mediaAlbumId;
            count++;
          }
        }
        if (count > 0) {
          // NGgram M3E: a headline and supporting text for the confirm sheet (Expressive design only)
          nggramShowConfirm(null,
            count == 1 ? Lang.getString(R.string.NggramConfirmResendMessage) : Lang.getString(R.string.NggramConfirmResendXMessages, count),
            Lang.getString(count == 1 ? R.string.NggramConfirmResendOne : R.string.NggramConfirmResendMany),
            new int[] {R.id.btn_messageResend, R.id.btn_cancel}, new String[] {Lang.plural(R.string.ResendXMessages, count), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, null, (v, optionId) -> {
            if (optionId == R.id.btn_messageResend) {
              resendSelectedMessages();
              finishSelectMode(-1);
            }
            return true;
          });
        }
      }
    } else if (id == R.id.menu_btn_up) {
      moveSearchSelection(true);
    } else if (id == R.id.menu_btn_down) {
      moveSearchSelection(false);
    }
  }

  private void resendSelectedMessages () {
    if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
      long[] messageIds = new long[selectedMessageIds.size()];
      for (int i = 0; i < messageIds.length; i++) {
        messageIds[i] = selectedMessageIds.keyAt(i);
      }
      com.dpkydv.nggram.chats.NggramQuote.resend(tdlib, getChatId(), messageIds); // NGgram: refused quotes
    }
  }

  public boolean isChatFocused () {
    return manager.isFocused();
  }

  private boolean resetOnFocus;

  public void setResetOnFocus () {
    if (!this.resetOnFocus) {
      this.resetOnFocus = true;
      tdlib.context().global().addAccountListener(this);
    }
  }

  private void clearResetOnFocus () {
    if (this.resetOnFocus) {
      this.resetOnFocus = false;
      tdlib.context().global().removeAccountListener(this);
    }
  }

  @Override
  public void onAccountSwitched (TdlibAccount newAccount, TdApi.User profile, int reason, TdlibAccount oldAccount) {
    if (tdlib.id() != newAccount.id) {
      clearResetOnFocus();
    }
  }

  private static HashSet<String> shownTutorials;

  private void showMessageMenuTutorial () {
    if (sendShown.getValue() && !areScheduledOnly() && !isInputLess() && canWriteMessages() && hasSendBasicMessagePermission() && !isEditingMessage() && !isSecretChat() && isFocused() && !sendButton.inInlineMode()) {
      long tutorialFlag;
      if (isSelfChat()) {
        tutorialFlag = Settings.TUTORIAL_SET_REMINDER;
      } else {
        tutorialFlag = Settings.TUTORIAL_SCHEDULE;
      }
      if (Settings.instance().needTutorial(tutorialFlag)) {
        long userId = tdlib.chatUserId(getChatId());
        boolean canSendOnceOnline = !isSelfChat() && tdlib.cache().userLastSeenAvailable(userId);
        String tutorialKey = tutorialFlag + (isSelfChat() ? "_self" : canSendOnceOnline ? "_online" : isChannel() ? "_channel" : "");
        if (shownTutorials == null || !shownTutorials.contains(tutorialKey)) {
          if (shownTutorials == null)
            shownTutorials = new HashSet<>();
          shownTutorials.add(tutorialKey);
          if (isSelfChat()) {
            showBottomHint(R.string.HoldToRemind);
          } else if (canSendOnceOnline) {
            showBottomHint(Lang.getStringBold(R.string.HoldToSchedule2, tdlib.cache().userFirstName(userId)), false);
          } else if (isChannel()) {
            showBottomHint(R.string.HoldToSilentBroadcast);
          } else {
            showBottomHint(R.string.HoldToSchedule);
          }
        }
      }
    }
  }

  public void openVoiceChatInvitation (TdApi.InternalLinkTypeVideoChat invitation) {
    tdlib.ui().openVoiceChatInvitation(this, invitation);
  }

  private boolean promptDraftPrefillOnFocus;

  public boolean fillDraft (TdApi.FormattedText fillDraft, boolean checkCurrentDraft) {
    if (Td.isEmpty(fillDraft)) {
      return false;
    }
    Runnable act = () -> {
      if (inputView != null) {
        inputView.setDraft(new TdApi.DraftMessageContentText(fillDraft, null));
      }
    };
    TdApi.DraftMessage currentDraft = getDraftMessage();
    if (checkCurrentDraft && !Td.isEmpty(currentDraft)) {
      TdApi.FormattedText currentText = Td.textContent(currentDraft);
      if (!Td.isEmpty(currentText) && !Td.equalsTo(currentText, fillDraft)) {
        PopupLayout popup = showWarning(Lang.getMarkdownString(this, R.string.DraftPreFillWarning), isConfirmed -> {
          if (isConfirmed) {
            act.run();
          }
        });
        if (popup != null) {
          // NGgram: Undo send, nothing goes back into the message box while the prompt may still replace what it holds
          nggramPrefillPromptOpen = true;
          popup.setDismissListener(p -> {
            nggramPrefillPromptOpen = false;
            com.dpkydv.nggram.chats.NggramUndoSend.retryPending(this);
          });
        }
        return true;
      }
    }
    act.run();
    return true;
  }

  @Override
  public void onFocus () {
    super.onFocus();
    if (context != null) {
      context.nggramSetChatInFront(true); // NGgram: Keep screen on, while a chat is open
    }
    if (chat != null) {
      nggramApplyChatTheme(); // NGgram: back to a themed chat from another one
    }
    if (nggramBottomGapOn() && nggramUpdateBottomGap()) {
      nggramApplyBottomGap(); // NGgram M3E: measured from where the chat is laid out now that it is in front
    }
    updateMessagesViewInset(); // NGgram: Frosted bars may have been switched while this chat was covered
    nggramCheckPictures(); // NGgram: sent or changed while this chat was covered
    nggramUpdateSnackbarRoom(); // NGgram: snackbars float above the message box (first: Later's in-chat snackbar below)
    nggramCheckForumLayout(); // NGgram: the user's own topics layout changed while this chat was covered
    nggramCheckAutoTranslate(); // NGgram: e.g. a chat preview opened in full
    com.dpkydv.nggram.later.NggramLater.onChatOpened(this); // NGgram: Later (the bell goes, a snoozed chat says so)
    if (promptDraftPrefillOnFocus) {
      promptDraftPrefillOnFocus = false;
      fillDraft(this.fillDraft, true);
    }
    // NGgram: Undo send, what waits to go back into this message box (after the prefill: while its prompt is open, a
    // message put back now would be replaced along with the draft)
    com.dpkydv.nggram.chats.NggramUndoSend.onComposerShown(this);
    if (chat != null && !isInForceTouchMode()) {
      TdApi.ChatSource source = tdlib.chatSource(openedFromChatList, chat.id);
      if (source != null && Settings.instance().needTutorial(source)) {
        context().tooltipManager().builder(headerCell)
          .controller(this)
          .preventHideOnTouch(true)
          .fillWidth(true)
          .noPivot(true)
          .needBlink(true)
          .icon(R.drawable.baseline_info_24)
          .chatTextSize()
          .show(tdlib, Lang.getTutorial(this, source))
          .addOnCloseListener(duration -> {
            if (duration >= TimeUnit.SECONDS.toMillis(5)) {
              Settings.instance().markTutorialAsComplete(source);
            }
          })
          .hideDelayed(10, TimeUnit.SECONDS);
      }
      if (voiceChatInvitation != null) {
        openVoiceChatInvitation(voiceChatInvitation);
        voiceChatInvitation = null;
      }
      if (needStartCall) {
        needStartCall = false;
        if (!Passcode.instance().isLockedAndVisible()) {
          tdlib.context().calls().makeCall(this, tdlib.chatUserId(getChatId()), null);
        }
      }
    }
    showMessageMenuTutorial();
    if (!resetOnFocus && !inPreviewMode && !isInForceTouchMode()) {
      TdlibManager.instance().changePreferredAccountId(tdlib.id(), TdlibManager.SWITCH_REASON_CHAT_FOCUS, success -> {
        if (success && isFocused()) {
          resetOnFocus = true;
          resetOnFocus();
        }
      });
    }
    UI.setSoftInputMode(context, Config.DEFAULT_WINDOW_PARAMS);
    if (!inPreviewMode() && tdlib != null) {
      ((MainActivity) context).destroyMessageControllers(tdlib.id());
    }
    if (pagerContentAdapter != null && pagerContentAdapter.isLocked) {
      pagerContentAdapter.isLocked = false;
      pagerContentAdapter.notifyDataSetChanged();
    }
    messagesView.setMessageAnimatorEnabled(true);
    registerRaiseListener();
    manager.setParentFocused(true);
    // NGgram, frame drops: what waited for the end of the slide is applied in the next frame (nggramOnFocusSettled).
    // onFocus runs inside the slide's end callback, before the frame that draws its last step: done here, all of it
    // would land in that frame (a late last step) and re-render the screen's layer, whose removal is only posted.
    messagesView.postOnAnimation(this::nggramOnFocusSettled);
    if (scheduledKeyboardMessageId != 0) {
      openCommandsKeyboard(scheduledKeyboardMessageId, scheduledKeyboard, false, false);
      scheduledKeyboardMessageId = 0;
      scheduledKeyboard = null;
    }
    if (InputView.USE_ANDROID_SELECTION_FIX) {
      if (bottomWrap.getVisibility() == View.VISIBLE && inputView != null && inputView.isEnabled() && !isInputLess()) {
        inputView.setEnabled(false);
        inputView.setEnabled(true);
      }
    }
    if (inputView != null && inputView.isEnabled()) {
      inputView.requestFocus();
    }
    if (emojiScheduled) {
      invalidateEmojiViews(true);
      emojiScheduled = false;
    }
    updateCounters(true);
    if (!inPreviewMode) {
      int stackSize = stackSize();
      if (stackSize == 4 && stackItemAt(2) instanceof CreateGroupController) {
        destroyStackItemAt(2);
        destroyStackItemAt(1);
      } else if (stackSize == 3 && stackItemAt(1) instanceof CreateGroupController) {
        destroyStackItemAt(1);
      }
      destroyStackItemById(R.id.controller_call);
      ViewController<?> c = previousStackItem();
      if (c instanceof ChatsController && ((ChatsController) c).isPicker()) {
        destroyStackItemAt(stackSize() - 2);
      } else if (c != null && c.getId() == R.id.controller_nggramTopicEdit) {
        // NGgram: a newly created topic replaces its editor, back goes to the topic list.
        destroyStackItemAt(stackSize() - 2);
      }
    }
    if (nggramReplaceTopicsBelow) {
      // NGgram: a topic pushed over topics of the same forum takes their place (after its editor above went): Back goes
      // to the topic list it came from or to the chat list, not through every topic visited.
      nggramReplaceTopicsBelow = false;
      com.dpkydv.nggram.topics.NggramForums.replaceTopicScreensBelow(this);
    }
    resetOnFocus();
    if (openKeyboard) {
      openKeyboard = false;
      Keyboard.show(inputView);
    }
    // showEmojiSuggestionsIfTemporarilyHidden();
    // tdlib.context().changePreferredAccountId(tdlib.id(), TdlibManager.SWITCH_REASON_CHAT_FOCUS);
  }

  /**
   * NGgram, frame drops: the frame after the one that drew the end of the slide (posted by onFocus, after the slide's
   * posted layer removal), in this order: the pinned bar shows or hides if that waited and catches up with its list,
   * then what changed the chat while it slid in, then the reload of a pinned list from the cache. A list change that
   * comes before this applies what waits first (MessagesManager#nggramDeferWhileSliding), so nothing is reordered.
   */
  private void nggramOnFocusSettled () {
    if (isDestroyed() || !isFocused()) {
      return; // blurred meanwhile: the next focus posts this again
    }
    if (pinnedMessagesBar != null) {
      nggramFlushPinned();
      pinnedMessagesBar.nggramSetHeld(false);
    }
    manager.nggramOnSlideEnd();
    manager.nggramOnFocusPinned();
  }

  private void resetOnFocus () {
    if (resetOnFocus && navigationController() != null) {
      clearResetOnFocus();
      NavigationStack stack = navigationController().getStack();
      stack.destroyAllButSaveLast(1);
      MainController c = new MainController(context, tdlib);
      c.getValue();
      stack.insert(c, 0);
    }
  }

  @Override
  public final boolean shouldDisallowScreenshots () {
    return !Config.ENABLE_TEST_HOOKS && ((chat != null && (isSecretChat() || chat.hasProtectedContent || manager.hasVisibleProtectedContent())) || super.shouldDisallowScreenshots());
  }

  @Override
  public void onPrepareToShow () {
    nggramApplyComposerSize();
    super.onPrepareToShow();
    triggerOneShot = false;
    if (headerCell != null) { // Fix for new profiles
      headerCell.setTranslationX(0f);
    }
    tdlib.ui().updateTTLButton(R.id.menu_secretChat, headerView, chat, true);
    shareItem();
    if (chat != null) {
      UI.post(() -> {
        if (!isDestroyed() && chat != null) {
          com.dpkydv.nggram.chats.NggramReplyElsewhere.apply(this); // NGgram: Reply in another chat
        }
      }, 250);
    }
    if (!StringUtils.isEmpty(previewSearchQuery) && headerView != null) {
      headerView.openSearchMode(false, false);
      setSearchInput(previewSearchQuery);
      lastMessageSearchQuery = previewSearchQuery;
      previewSearchQuery = null;
      return;
    }
    if (previewSearchSender != null && headerView != null) {
      viewMessagesFromSender(previewSearchSender, false);
    }
  }

  public boolean canSaveDraft () {
    return canWriteMessagesOrWaitingForReply() && getChatId() != 0 && !inPreviewMode() && !isInForceTouchMode();
  }

  private void saveDraft () {
    if (canSaveDraft()) {
      if (isEditingMessage()) {
        // TODO save local draft
      } else if (inputView != null && inputView.textChangedSinceChatOpened() && isFocused()) {
        final TdApi.FormattedText outputText = inputView.getOutputText(false);
        final @Nullable ReplyInfo replyTo = getCurrentReplyId();
        final long date = tdlib.currentTime(TimeUnit.SECONDS);
        final TdApi.DraftMessageContentText draftText = new TdApi.DraftMessageContentText(
          outputText,
          findTargetContext().linkPreviewOptions
        );
        final TdApi.DraftMessage draftMessage = new TdApi.DraftMessage(
          replyTo != null ? replyTo.toInputMessageReply() : null,
          (int) date,
          draftText,
          0,
          null
        );
        final long outputChatId = messageThread != null ? messageThread.getChatId() : getChatId();
        TdApi.MessageTopic topicId = messageThread != null ? messageThread.getMessageTopicId() : getMessageTopicId();
        if (messageThread != null) {
          messageThread.setDraft(draftMessage);
        }
        tdlib.send(new TdApi.SetChatDraftMessage(
          outputChatId,
          topicId,
          !Td.isEmpty(draftMessage) ? draftMessage : null
        ), tdlib.typedOkHandler());
        if (hasAttachedFiles()) {
          // TODO save local draft ?
        }
      }
    }
  }

  @Override
  public void onCleanAfterHide () {
    super.onCleanAfterHide();
    collapsePinnedMessagesBar(false);
    if (contentView != null) {
      com.dpkydv.nggram.chats.NggramSimilarChannels.remove(contentView); // NGgram: the card belongs to the chat it came up in
    }
    if (nggramPull != null) {
      nggramPull.clearHold(); // NGgram: the next unread chat covered this one; its messages held up until now
    }
  }

  public void collapsePinnedMessagesBar (boolean animated) {
    if (pinnedMessagesBar != null) {
      pinnedMessagesBar.collapse(animated);
    }
  }

  @Override
  public void onBlur () {
    if (context != null) {
      context.nggramSetChatInFront(false); // NGgram: Keep screen on
    }
    if (nggramDictationBase != null) {
      com.dpkydv.nggram.chats.NggramDictation.stop(); // NGgram: leaving the chat stops voice typing (what was said still comes in)
    }
    com.dpkydv.nggram.chats.NggramTextSelection.dismiss(this); // NGgram: leaving the chat ends the text selection
    nggramFinishPanelSlide(); // NGgram: an emoji panel on its way is in its place, or gone, at once
    nggramCloseEmojiSearch(false); // NGgram: leaving the chat ends the emoji search
    nggramCloseMediaSearch(false); // and the sticker / GIF search
    saveDraft();
    com.dpkydv.nggram.chats.NggramUndoSend.onComposerHidden(this); // NGgram: Undo send, what was in sight (ghost read on send)

    super.onBlur();
    com.dpkydv.nggram.appearance.NggramSnackbar.setBottomObstruction(bottomWrap, 0); // NGgram: the box is no longer in front

    messagesView.stopScroll();

    if (preventHideKeyboard) {
      preventHideKeyboard = false;
    } else {
      hideSoftwareKeyboard();
    }
    unregisterRaiseListener();
    manager.setParentFocused(false);

    if (translationPopup != null) {
      translationPopup.hidePopupWindow(true);
    }
    cancelSheduledKeyboardOpeningAndHideAllKeyboards();
    // hideEmojiSuggestionsTemporarily();
    // closeEmojiKeyboard();
    // Media.instance().stopVoice();
  }

  private boolean messagesHidden;

  private void setHideMessages (boolean hide) {
    if (this.messagesHidden != hide) {
      this.messagesHidden = hide;
      manager.setParentHidden(hide);
      // messagesView.setVisibility(hide ? View.GONE : View.VISIBLE);
      // TODO checkPinnedMessage();
      if (hide) {
        setScrollToBottomVisible(false, isFocused());
      }
    }
  }

  private void checkLinkedChat () {
    long supergroupId = ChatId.toSupergroupId(getChatId());
    TdApi.SupergroupFullInfo info = supergroupId != 0 ? tdlib.cache().supergroupFull(supergroupId) : null;
    long linkedChatId = info != null ? info.linkedChatId : 0;
    if (this.linkedChatId != linkedChatId) {
      this.linkedChatId = linkedChatId;
      updateBottomBar(true);
    }
  }

  private void checkRestriction () {
    if (!inPreviewMode() && !isEventLog()) {
      setHideMessages(tdlib.chatRestricted(chat));
    }
  }

  @Override
  public void onActivityPause () {
    super.onActivityPause();
    checkBroadcastingSomeAction();
    unregisterRaiseListener();
    manager.setParentPaused(true);
    saveDraft();
    if (!getKeyboardState() && !isInputLess()) {
      enableOnResume = true;
      if (inputView != null) {
        inputView.setEnabled(false);
      }
    }
    /* FIXME I hope it works fine

    emojiState = false;
    closeEmojiKeyboard();*/
  }

  @Override
  public void onActivityResume () {
    super.onActivityResume();
    checkBroadcastingSomeAction();
    registerRaiseListener();
    manager.setParentPaused(false);
    if (enableOnResume) {
      UI.unlock(this, 200l);
    }
    if (isFocused()) {
      com.dpkydv.nggram.chats.NggramUndoSend.retryPending(this); // NGgram: Undo send, a send refused while the app was away
    }
  }

  @Override
  public void destroy () {
    if (nggramDictationBase != null) {
      com.dpkydv.nggram.chats.NggramDictation.cancel(); // NGgram: voice typing stops with the chat
    }
    nggramSetSelectionBack(false); // NGgram
    nggramPullEntering = false; // NGgram: a scroll button held by the pull move never comes back on a reused screen
    nggramPullScrollPending = false;
    nggramPullScreen.nggramPullEnd(); // nor its lift or faded parts (a backstop: the move's end already put them back)
    com.dpkydv.nggram.chats.NggramTextSelection.dismiss(this); // NGgram: Select text
    com.dpkydv.nggram.chats.NggramChatTheme.clear(this, false); // NGgram: chat themes
    // NGgram: Undo send. First, while the chat and the message box are still this screen's: what waits goes now.
    com.dpkydv.nggram.chats.NggramUndoSend.onOwnerDestroyed(this);
    if (nggramUndoBar != null) {
      nggramUndoBar.reset();
    }
    if (nggramUndoBubbles != null) {
      nggramUndoBubbles.reset();
    }
    com.dpkydv.nggram.chats.NggramAutoTranslate.removeListener(nggramTranslateListener); // NGgram
    com.dpkydv.nggram.appearance.NggramSnackbar.setBottomObstruction(bottomWrap, 0); // NGgram: snackbars above the message box
    if (nggramTopicIcon != null) {
      nggramTopicIcon.performDestroy(); // NGgram
      nggramTopicIcon = null;
    }
    resetSelectableControl();

    discardAttachedFiles(false);
    if (nggramPictures != null) {
      nggramPictures.reset(); // NGgram: they wait for the next time this chat opens
    }
    setScrollToBottomVisible(false, false);
    applyPlayerOffset(0f, 0f);
    hideActionButton();
    setBroadcastAction(TdApi.ChatActionCancel.CONSTRUCTOR);

    cancelJumpToDate();
    cancelAdminsRequest();
    resetSearchControls();
    triggerOneShot = true;

    if (searchByAvatarView != null) {
      searchByAvatarView.performDestroy();
    }
    if (nggramTabs != null) {
      nggramTabs.performDestroy(); // NGgram
    }
    if (nggramSideTabs != null) {
      nggramSideTabs.performDestroy(); // NGgram
    }
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.dismiss();
    }
    canSendMessageToUser = null;

    if (manager != null) {
      manager.destroy(this);
    }
    if (messagesView != null) {
      messagesView.removeCallbacks(nggramBarsSettled); // NGgram, frame drops
    }
    if (attachedFiles != null) {
      context.removeFromRoot(attachedFiles);
    }

    if (tooltipInfo != null) {
      tooltipInfo.destroy();
      tooltipInfo = null;
    }

    if (emojiLayout != null) {
      emojiLayout.reset();
    }

    if (wallpaperViewBlurPreview != null) {
      wallpaperViewBlurPreview.performDestroy();
    }

    if (backgroundParamsView != null) {
      backgroundParamsView.performDestroy();

      if (inWallpaperMode() && !inWallpaperPreviewMode()) {
        TGBackground background = tdlib.settings().getWallpaper(Theme.getWallpaperIdentifier());
        if (background != null && background.isWallpaper()) {
          tdlib.settings().setWallpaper(TGBackground.newBlurredWallpaper(tdlib, background, backgroundParamsView.isBlurred()), true, Theme.getWallpaperIdentifier());
        }
      }
    }

    botStartArgument = null;

    // switch pm state
    clearSwitchPmButton();

    // edit message state

    resetEditState();

    setInputBlockFlags(0);

    if (inputView != null) {
      String inputText = inputView.getInput();
      if (inputText.isEmpty()) {
        updateSendButton("", false);
      } else {
        inputView.setText("");
      }
    }

    if (pagerContentAdapter != null) {
      pagerContentAdapter.destroy();
    }

    // toast shit

    forceHideToast();

    nggramPinnedPending = false; // NGgram: a bar change that waited for focus belongs to the chat that goes
    nggramPinnedPendingList = null;
    pinnedMessagesBar.performDestroy();

    if (requestsView != null) {
      requestsView.performDestroy();
    }

    if (reactionsButton != null) {
      reactionsButton.performDestroy();
    }

    if (sendButton != null) {
      sendButton.destroySlowModeCounterController();
    }

    // messagesView.clear();

    nggramFinishPanelSlide(); // NGgram
    closeEmojiKeyboard();
    clearScheduledKeyboard();

    setSearchTransformFactor(0f, false);

    if (headerCell != null) {
      headerCell.pause();
    }

    Views.destroyRecyclerView(messagesView);

    // TODO chat = null;

    if (destroyInstance || !reuseEnabled) {
      super.destroy();
      if (liveLocation != null) {
        liveLocation.destroy();
        liveLocation = null;
      }
      if (pinnedMessagesBar != null)
        pinnedMessagesBar.completeDestroy();
      if (replyBarView != null)
        replyBarView.completeDestroy();
      if (topBar != null)
        topBar.performDestroy();
      if (replyBarView != null)
        replyBarView.performDestroy();
      recordButton.performDestroy();
      com.dpkydv.nggram.NggramSettings.instance().removeListener(nggramInputButtonsListener); // NGgram
      if (inputView != null)
        inputView.performDestroy();
      if (wallpaperView != null)
        wallpaperView.performDestroy();
      if (googleClient != null) {
        closeGoogleClient();
      }
      if (botHelper != null) {
        botHelper.destroy();
      }
      removeStaticListeners();
      if (nggramStylePanel != null) { // NGgram
        nggramStylePanel.destroy();
        nggramStylePanel = null;
      }
      if (nggramStyleWallpapers != null) {
        nggramStyleWallpapers.destroy();
        nggramStyleWallpapers = null;
      }
      Views.destroyRecyclerView(wallpapersList);
      if (wallpapersList != null) {
        ((WallpaperAdapter) wallpapersList.getAdapter()).destroy();
      }
      tdlib.settings().removeJoinRequestsDismissListener(this);
      TGLegacyManager.instance().removeEmojiListener(this);
      tdlib.context().dateManager().removeListener(this);
      if (emojiLayout != null) {
        emojiLayout.destroy();
      }
      manager.release();
    }

    checkBroadcastingSomeAction();

    U.gc();
  }

  // Show more

  public void showMore () {
    if (chat == null) {
      return;
    }

    IntList ids = new IntList(4);
    StringList strings = new StringList(4);

    TdApi.ChatMemberStatus status = tdlib.chatStatus(chat.id);

    if (messageThread != null) {
      if (!manager.isTotallyEmpty() && !messagesHidden) {
        ids.append(R.id.btn_search);
        strings.append(R.string.Search);
      }
      if (status != null && TD.isAdmin(status) || tdlib.canChangeInfo(chat)) {
        ids.append(R.id.btn_manageGroup);
        strings.append(R.string.ManageGroup);
      }
      if (tdlib.canDeleteMessages(messageThread.getChatId())) {
        TdApi.Message message = messageThread.getOldestMessage();
        TdApi.MessageProperties properties = tdlib.getMessagePropertiesSync(message);
        if (properties.canGetMessageThread && properties.canBeDeletedForAllUsers) {
          ids.append(R.id.btn_deleteThread);
          strings.append(R.string.DeleteThread);
        }
      }
      if (messageThread.getChatId() != 0 && messageThread.getChatId() != messageThread.getContextChatId()) {
        ids.append(R.id.btn_openLinkedChat);
        strings.append(R.string.LinkedGroup);
      }
      if (tdlib.chatHasScheduled(messageThread.getChatId())) {
        ids.append(R.id.btn_viewScheduled);
        strings.append(R.string.ScheduledMessages);
      }
      showMore(ids.get(), strings.get());
      return;
    }

    if (!manager.isTotallyEmpty() && (Config.USE_SECRET_SEARCH || !isSecretChat()) && !messagesHidden) {
      ids.append(R.id.btn_search);
      strings.append(R.string.Search);
    }

    if (scheduleButton != null && messageThread == null && !nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_SCHEDULED) && tdlib.chatHasScheduled(chat.id)) {
      ids.append(R.id.btn_viewScheduled); // NGgram: the message box button is hidden
      strings.append(R.string.ScheduledMessages);
    }

    if (!inPreviewMode && messageThread == null && tdlib.nggramHasTopics(chat.id) && (messageTopicId == null || nggramTabsMode())) {
      // NGgram: Tabs or List for this user, as the group profile's Topics row (it switches at once)
      ids.append(R.id.btn_nggramTopicsLayout);
      strings.append(R.string.NggramTopicsLayoutMenu);
    }

    if (messageTopicId == null && !inPreviewMode && tdlib.nggramHasTopics(chat.id) && !com.dpkydv.nggram.topics.NggramForums.hasForumTabs(tdlib, chat)) {
      // NGgram: back to the topic list after "View as messages" (here or in another Telegram app, it's synced).
      ids.append(R.id.btn_nggramViewAsTopics);
      strings.append(R.string.NggramViewAsTopics);
    }

    if (messageTopicId == null && messageThread == null && !inPreviewMode && !areScheduled && com.dpkydv.nggram.topics.NggramChannelInbox.isInbox(tdlib, chat.id)) {
      ids.append(R.id.btn_nggramInboxByPerson); // NGgram: messages to your channel, back to a row per person
      strings.append(R.string.NggramInboxByPerson);
    }

    if (!inPreviewMode && chat.isMarkedAsSpam) {
      ids.append(R.id.btn_nggramNotSpam); // NGgram: Telegram flagged this chat as spam
      strings.append(R.string.NggramNotSpam);
    }

    if (!inPreviewMode && com.dpkydv.nggram.chats.NggramCommunityController.communityOf(tdlib, chat) != 0) {
      ids.append(R.id.btn_nggramOpenCommunity); // NGgram: the community this group or channel is in
      strings.append(R.string.NggramOpenCommunity);
    }

    if ((!tdlib.isChannel(chat.id) || (status != null && !TD.isLeft(status))) && !tdlib.isSelfChat(chat.id) && !nggramInChannelTopic()) { // NGgram: muting is for all of the channel's messages, not one person
      ids.append(R.id.btn_mute);
      strings.append(tdlib.chatNotificationsEnabled(chat.id) ? R.string.Mute : R.string.Unmute);
    }

    if (!inPreviewMode && !areScheduled && com.dpkydv.nggram.chats.NggramAutoTranslate.canUse(tdlib, chat.id)) {
      ids.append(R.id.btn_nggramAutoTranslate); // NGgram: auto-translate (AyuGram)
      strings.append(com.dpkydv.nggram.chats.NggramAutoTranslate.isEnabled(tdlib, chat.id) ? R.string.NggramStopTranslating : R.string.NggramTranslateChat);
    }

    if (com.dpkydv.nggram.NggramSettings.instance().historySaveDeleted() || com.dpkydv.nggram.NggramSettings.instance().historySaveEdits()) {
      ids.append(R.id.btn_nggramChatHistory); // NGgram: deleted and edited messages of this chat
      strings.append(R.string.NggramChatHistory);
    }

    if (tdlib.isSelfChat(chat.id) && !inPreviewMode && com.dpkydv.nggram.xdrive.XDrive.on()) {
      ids.append(R.id.btn_nggramOpenXDrive); // NGgram: XDrive, one tap from its chat
      strings.append(R.string.NggramXDriveOpenXDrive);
    }

    if (tdlib.isSelfChat(chat.id) && !inPreviewMode) {
      ids.append(R.id.btn_nggramSavedByChat); // NGgram: Saved Messages grouped by chat
      strings.append(R.string.NggramSavedByChat);
    }

    if (!inPreviewMode && com.dpkydv.nggram.chats.NggramFolderPicker.canOffer(tdlib, chat)) {
      ids.append(R.id.btn_nggramAddToFolder); // NGgram
      strings.append(R.string.AddToFolder);
    }

    if (!inPreviewMode && !isInForceTouchMode() && com.dpkydv.nggram.later.NggramLater.canSnooze(tdlib, chat, null)) {
      // NGgram Later: the chat stays open, only its row leaves the lists
      final boolean nggramSnoozed = com.dpkydv.nggram.later.NggramLater.isSnoozedPending(tdlib, chat.id);
      ids.append(nggramSnoozed ? R.id.btn_nggramLaterUnsnooze : R.id.btn_nggramLaterSnoozeChat);
      strings.append(nggramSnoozed ? R.string.NggramLaterUnsnooze : R.string.NggramLaterSnoozeChat);
    }

    if (com.dpkydv.nggram.chats.NggramLocalNames.canRename(tdlib, chat.id)) {
      ids.append(R.id.btn_nggramRenameLocally); // NGgram
      strings.append(R.string.NggramRenameLocally);
    }

    if (!manager.isTotallyEmpty() && !messagesHidden && !isSecretChat()) {
      ids.append(R.id.btn_nggramGoToFirstMessage); // NGgram
      strings.append(R.string.NggramGoToFirstMessage);
      if (com.dpkydv.nggram.export.NggramExport.canOffer(tdlib, chat)) { // NGgram: not for chats that forbid saving
        ids.append(R.id.btn_nggramExportChat); // NGgram: like Telegram Desktop's export
        strings.append(R.string.NggramExportChat);
      }
    }

    if (status != null && TD.isAdmin(status) && ChatId.isSupergroup(chat.id) && !isSecretChat()) {
      ids.append(R.id.btn_nggramRecentActions); // NGgram: admin shortcut (NagramX, exteraGram)
      strings.append(R.string.EventLog);
    }

    // NGgram: in one person's messages to a channel nothing that acts on everybody's
    final boolean nggramOnePerson = nggramInChannelTopic();
    if (!nggramOnePerson && com.dpkydv.nggram.chats.NggramMessageActions.canDeleteMyMessages(tdlib, chat.id)) {
      ids.append(R.id.btn_nggramDeleteMyMessages); // NGgram
      strings.append(R.string.NggramDeleteMyMessages);
    }
    if (com.dpkydv.nggram.chats.NggramMessageActions.canDeleteAllPosts(tdlib, chat.id)) {
      ids.append(R.id.btn_nggramDeleteAllPosts); // NGgram: channels have no Clear history
      strings.append(R.string.NggramDeleteAllPosts);
    }

    if (!nggramOnePerson && com.dpkydv.nggram.chats.NggramFindDelete.canUse(tdlib, chat.id)) {
      ids.append(R.id.btn_nggramFindDelete); // NGgram: Find and delete
      strings.append(R.string.NggramFindDelete);
    }

    if (com.dpkydv.nggram.ghost.NggramGhost.canExclude(tdlib, chat.id)) {
      // NGgram: per-chat ghost mode exclusion.
      ids.append(R.id.btn_nggramGhostExclude);
      strings.append(com.dpkydv.nggram.ghost.NggramGhost.isExcluded(tdlib, chat.id) ? R.string.NggramGhostIncludeChat : R.string.NggramGhostExcludeChat);
    }

    if (com.dpkydv.nggram.chats.NggramUndoSend.canOfferExclude(this)) {
      // NGgram: Undo send, per chat
      ids.append(R.id.btn_nggramUndoSendExclude);
      strings.append(com.dpkydv.nggram.chats.NggramUndoSend.isExcluded(this) ? R.string.NggramUndoSendInclude : R.string.NggramUndoSendExclude);
    }

    if (!inPreviewMode && !areScheduled && messageThread == null && com.dpkydv.nggram.checkin.NggramCheckIn.canStart(tdlib, chat)) {
      ids.append(R.id.btn_nggramCheckIn); // NGgram: Check In (start, or manage the one of this chat)
      strings.append(com.dpkydv.nggram.checkin.NggramCheckIn.isActiveIn(tdlib, chat.id) ? R.string.NggramCheckInManage : R.string.NggramCheckIn);
    }

    if (tdlib.canReportChatSpam(chat.id)) {
      ids.append(R.id.btn_reportChat);
      strings.append(R.string.Report);
    }

    if (tdlib.canSetPasscode(chat)) {
      ids.append(R.id.btn_setPasscode);
      strings.append(R.string.PasscodeTitle);
    }
    if (!inPreviewMode && com.dpkydv.nggram.chats.NggramHomeShortcut.isSupported(context)) {
      ids.append(R.id.btn_nggramAddToHomeScreen); // NGgram: a launcher shortcut to this chat (Telegram's)
      strings.append(R.string.NggramHomeScreen);
    }
    if (nggramOnePerson) {
      if (!inPreviewMode) {
        ids.append(R.id.btn_nggramInboxDelete);
        strings.append(R.string.NggramInboxDelete);
      }
    } else {
      tdlib.ui().addDeleteChatOptions(getChatId(), ids, strings, !tdlib.isChannel(chat.id), false);
    }

    if (!messagesHidden) {
      if (ChatId.isUserChat(chat.id)) {
        TdApi.User user = tdlib.chatUser(chat);
        if (TD.suggestSharingContact(user)) {
          ids.append(R.id.btn_shareMyContact);
          strings.append(R.string.ShareMyContactInfo);
        }
      }
      if (manager.canRestorePinnedMessage()) {
        ids.append(R.id.btn_showPinnedMessage);
        strings.append(R.string.PinnedMessage);
      }

      if (tdlib.isBotChat(chat) && botHelper != null) {
        if (botHelper.findHelpCommand() != null) {
          ids.append(R.id.btn_botHelp);
          strings.append(R.string.BotHelp);
        }
        if (botHelper.findSettingsCommand() != null) {
          ids.append(R.id.btn_botSettings);
          strings.append(R.string.BotSettings);
        }
      }
    }

    if (linkedChatId != 0 && bottomButtonAction != BOTTOM_ACTION_DISCUSS) {
      ids.append(R.id.btn_openLinkedChat);
      strings.append(tdlib.isChannel(getChatId()) ? R.string.LinkedGroup : R.string.LinkedChannel);
    }
    if (tdlib.hasDirectMessagesChat(getChatId())) {
      ids.append(R.id.btn_openDirectMessages);
      strings.append(R.string.DirectMessages);
    }

    if (BuildConfig.DEBUG) {
      if (TD.isSecretChat(chat.type)) {
        ids.append(R.id.btn_sendScreenshotNotification);
        strings.append("Send screenshot notification");
      }
      if (!hasSendBasicMessagePermission()) {
        ids.append(R.id.btn_debugShowHideBottomBar);
        strings.append("Show/hide bottom bar");
      }
    }

    // NGgram: Chat menu (Settings → NGgram → Messages): hidden options out, those under More… behind its item, in order
    com.dpkydv.nggram.chats.NggramChatMenu.Menu nggramMenu = com.dpkydv.nggram.chats.NggramChatMenu.apply(ids.get(), strings.get());
    nggramMenu.parts.editor = com.dpkydv.nggram.chats.NggramChatMenu.editor(ids.get(), strings.get(), () -> { // NGgram: hold an option to arrange the menu
      if (!isDestroyed() && isFocused()) {
        showMore();
      }
    });
    if (headerView != null) {
      headerView.nggramSetMenuParts(nggramMenu.parts); // its icons at the top, and what opens in place under More
    }
    showMore(nggramMenu.ids, nggramMenu.titles, 0);
  }

  // Clear history

  public void deleteAndLeave () {
    if (!isFocused() || chat == null) {
      return;
    }
    tdlib.deleteChat(getChatId(), false, null);
    tdlib.ui().exitToChatScreen(this, getChatId());
  }

  // Message options

  public static class MessageContext {
    public final TGMessage message;
    public final Object tag;
    public final TdApi.ChatMember messageSender;
    public final boolean disableMetadata;
    /** NGgram: the menu as built, before what the user chose for it (NggramMessageMenu.takeRaw). */
    public @Nullable com.dpkydv.nggram.chats.NggramMessageMenu.Raw nggramRaw;

    public MessageContext (TGMessage message) {
      this(message, null, null, false);
    }

    public MessageContext (TGMessage message, Object tag, TdApi.ChatMember messageSender, boolean disableMetadata) {
      this.message = message;
      this.tag = tag;
      this.messageSender = messageSender;
      this.disableMetadata = disableMetadata;
    }
  }

  public void showMessageOptions (TGMessage msg, int[] ids, String[] options, int[] icons, Object selectedMessageTag, TdApi.ChatMember selectedMessageSender, boolean disableMessageMetadata) {
    final MessageContext messageContext = new MessageContext(msg, selectedMessageTag, selectedMessageSender, disableMessageMetadata);
    if (!disableMessageMetadata) {
      messageContext.nggramRaw = com.dpkydv.nggram.chats.NggramMessageMenu.takeRaw(); // NGgram
    }
    showMessageOptions(messageContext, ids, options, icons);
  }

  private static OptionItem readItem (Tdlib tdlib, int readDate) {
    return new OptionItem.Builder()
      .name(Lang.getRelativeDate(readDate, TimeUnit.SECONDS, tdlib.currentTimeMillis(), TimeUnit.MILLISECONDS, false, 0, R.string.ReadDate, false))
      .icon(R.drawable.deproko_baseline_check_double_24)
      .color(OptionColor.LIGHT, OptionColor.BLUE)
      .build();
  }

  public void showMessageOptions (MessageContext messageContext, int[] ids, String[] options, int[] icons) {
    final TGMessage msg = messageContext.message;
    com.dpkydv.nggram.chats.NggramTextSelection.dismiss(this); // NGgram: a message's menu ends the text selection
    SpannableStringBuilder b = new SpannableStringBuilder();
    if (chat != null) {
      final boolean isChannel = tdlib.isChannel(chat.id);
      if (!isChannel && msg.getMessage().content != null) {
        switch (msg.getMessage().content.getConstructor()) {
          case TdApi.MessageSticker.CONSTRUCTOR: {
            String from = tdlib.messageAuthor(msg.getMessage(), true, true);
            if (!StringUtils.isEmpty(from)) {
              b.append(from);
              b.append(": ");
            }
            ContentPreview contentPreview = ContentPreview.getChatListPreview(tdlib, msg.getChatId(), msg.getMessage(), true);
            b.append(contentPreview.buildText(false));
            break;
          }
          case TdApi.MessageDice.CONSTRUCTOR: {
            String emoji = ((TdApi.MessageDice) msg.getMessage().content).emoji;
            b.append(Lang.getString(ContentPreview.EMOJI_DART.textRepresentation.equals(emoji) ? R.string.SendDartHint : ContentPreview.EMOJI_DICE.textRepresentation.equals(emoji) ? R.string.SendDiceHint : R.string.SendUnknownDiceHint, emoji));
            break;
          }
        }
      }
      if (isChannel && !msg.isScheduled()) {
        if (msg.getViewCount() > 0) {
          if (b.length() > 0) {
            b.append(", ");
          }
          b.append(Lang.pluralBold(R.string.xViews, msg.getViewCount()));
        }
        if (msg.getForwardCount() > 0) {
          if (b.length() > 0) {
            b.append(", ");
          }
          b.append(Lang.pluralBold(R.string.StatsXShared, msg.getForwardCount()));
        }
        if (msg.getMessageReactions().getTotalCount() > 0) {
          if (b.length() > 0) {
            b.append(", ");
          }
          b.append(Lang.pluralBold(R.string.xReacted, msg.getMessageReactions().getTotalCount()));
        }
      }
    }
    if (msg.isFailed()) {
      String[] errors = msg.getFailureMessages();
      if (errors != null) {
        if (b.length() > 0) {
          // b.append("\n");
          b.append(". ");
        }
        b.append(Lang.getString(R.string.SendFailureInfo, Strings.join(", ", (Object[]) errors)));
      }
    }
    if (msg.isSponsoredMessage()) {
      String additionalInfo = msg.getSponsoredMessage().additionalInfo;
      if (!StringUtils.isEmpty(additionalInfo)) {
        if (b.length() > 0) {
          b.append('\n');
        }
        b.append(additionalInfo);
      }
    }
    if (!msg.canBeSaved()) {
      if (b.length() > 0) {
        // b.append("\n\n");
        b.append(". ");
      }
      TdApi.MessageSender senderId = msg.getMessage().senderId;
      int resId;
      if (tdlib.cache().senderBot(senderId)) {
        resId = R.string.RestrictSavingBotInfo;
      } else if (tdlib.isChannel(senderId)) {
        resId = R.string.RestrictSavingChannelInfo;
      } else if (tdlib.isUser(senderId)) {
        resId = R.string.RestrictSavingUserInfo;
      } else {
        resId = R.string.RestrictSavingGroupInfo;
      }
      b.append(Lang.getString(resId));
    }

    CharSequence text = StringUtils.trim(b);

    msg.loadAllMessageProperties(() -> {
      msg.loadAvailableReactions(() -> {
        AtomicBoolean shown = new AtomicBoolean(false);
        AtomicReference<RunnableData<TdApi.MessageReadDate>> inject = new AtomicReference<>();
        msg.checkReadDate(expectAgain -> {
          TdApi.MessageReadDate readDate = msg.getReadDate();

          if (shown.getAndSet(true)) {
            if (!expectAgain && readDate != null && readDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
              RunnableData<TdApi.MessageReadDate> act = inject.get();
              if (act != null) {
                act.runWithData(readDate);
              }
            }
            return;
          }

          OptionDelegate messageHandler = newMessageOptionDelegate(messageContext);
          Options.Builder messageOptionsBuilder = new Options.Builder()
            .info(StringUtils.isEmpty(text) ? null : text)
            .items(ids, options, null, icons);
          if (readDate != null) {
            switch (readDate.getConstructor()) {
              case TdApi.MessageReadDateRead.CONSTRUCTOR: {
                int date = ((TdApi.MessageReadDateRead) readDate).readDate;
                messageOptionsBuilder.subtitle(readItem(tdlib, date));
                break;
              }
              // Nothing to show
              case TdApi.MessageReadDateUnread.CONSTRUCTOR:
              case TdApi.MessageReadDateTooOld.CONSTRUCTOR:
              case TdApi.MessageReadDateUserPrivacyRestricted.CONSTRUCTOR:
              // TODO?: "View read date by allowing X to see yours or by subscribing to Telegram Premium."
              case TdApi.MessageReadDateMyPrivacyRestricted.CONSTRUCTOR: {
                break;
              }
              default: {
                Td.assertMessageReadDate_5a6e5fbf();
                throw Td.unsupported(readDate);
              }
            }
          }
          Options messageOptions = messageOptionsBuilder.build();
          if (messageContext.nggramRaw != null && !messageContext.disableMetadata) {
            messageOptions.nggramEditor = com.dpkydv.nggram.chats.NggramMessageMenu.editor(messageContext.nggramRaw, () -> { // NGgram: hold an option to arrange the menu
              final View view = isDestroyed() || messageContext.message.isDestroyed() ? null : messageContext.message.findCurrentView();
              if (view instanceof MessageView) {
                ((MessageView) view).nggramReopenMenu();
              }
            });
          }
          if (com.dpkydv.nggram.chats.NggramMessagePopup.isEnabled() && !messageContext.disableMetadata && isMessageOptionsVisible) {
            // NGgram: a second tap while the first one's menu was still loading (the read date takes up to 200 ms): one
            // menu, as the sheet's own check does. More's page is the one that opens over its closing menu.
            return;
          }
          if (com.dpkydv.nggram.chats.NggramMessagePopup.isEnabled()) {
            // NGgram: Message menu → Popup menu: the menu next to the message, the reactions above it (Telegram). A read
            // date still loading (expectAgain) gets its row now, so the placed card doesn't grow when the date comes.
            com.dpkydv.nggram.chats.NggramMessagePopup.Handle nggramPopup = nggramShowMessagePopup(messageContext, messageOptions, messageHandler, expectAgain);
            if (nggramPopup != null) {
              if (expectAgain) {
                inject.set((loadedReadDate) -> {
                  if (loadedReadDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
                    nggramPopup.setReadDate(readItem(tdlib, ((TdApi.MessageReadDateRead) loadedReadDate).readDate));
                  }
                });
              }
              return;
            }
          }
          if (!messageContext.disableMetadata && msg.canBeReacted()) {
            messageOptions.nggramMore = receiver -> nggramLoadMoreOptions(msg, messageContext.messageSender, receiver); // NGgram: More opens in the sheet
            PopupLayout popupLayout = showMessageOptions(messageOptions, messageContext.message, null, messageHandler);
            if (expectAgain && popupLayout != null) {
              inject.set((loadedReadDate) -> {
                if (!popupLayout.isDestroyed() && loadedReadDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
                  OptionItem item = readItem(tdlib, ((TdApi.MessageReadDateRead) loadedReadDate).readDate);
                  messageOptionsBuilder.subtitle(item);
                  MessageOptionsController c = ((MessageOptionsPagerController) popupLayout.getBoundController()).findOptionsController();
                  if (c != null) {
                    c.updateSubtitle(messageOptionsBuilder.build());
                  }
                }
              });
            }
          } else {
            nggramSheetOnce(); // NGgram: stays a sheet with Compact popups (Appearance › Menus): the read receipts and emoji packs patch its OptionsLayout
            PopupLayout popupLayout = showOptions(messageContext.disableMetadata ? messageOptions : com.dpkydv.nggram.chats.NggramMessageQuick.applyPlain(messageOptions), messageHandler); // NGgram: Reply, Share, Pin, Edit and Copy side by side
            patchReadReceiptsOptions(popupLayout, messageContext);
            patchUsedEmojiPacks(popupLayout, messageContext);
            if (expectAgain && popupLayout != null) {
              inject.set((loadedReadDate) -> {
                if (!popupLayout.isDestroyed() && loadedReadDate.getConstructor() == TdApi.MessageReadDateRead.CONSTRUCTOR) {
                  OptionItem item = readItem(tdlib, ((TdApi.MessageReadDateRead) loadedReadDate).readDate);
                  ((OptionsLayout) popupLayout.getBoundView()).setSubtitle(item);
                }
              });
            }
          }
        }, 200L);
      });
    });
  }

  /**
   * NGgram: what the message menu's More has, as its own page would list it, with what they do. In a group you run, who
   * may be restricted comes from Telegram first (as when More is tapped), so later than this call.
   */
  private void nggramLoadMoreOptions (TGMessage msg, @Nullable TdApi.ChatMember sender, com.dpkydv.nggram.chats.NggramMessagePopup.MoreReceiver receiver) {
    final long chatId = msg.getChatId();
    final TdApi.MessageSender senderId = msg.getMessage().senderId;
    if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && TD.isAdmin(tdlib.chatStatus(chatId)) && Td.getSenderId(senderId) != chatId) {
      tdlib.send(new TdApi.GetChatMember(chatId, senderId), (member, error) -> runOnUiThreadOptional(() -> nggramFillMoreOptions(msg, member, receiver)));
    } else {
      nggramFillMoreOptions(msg, sender, receiver);
    }
  }

  private void nggramFillMoreOptions (TGMessage msg, @Nullable TdApi.ChatMember sender, com.dpkydv.nggram.chats.NggramMessagePopup.MoreReceiver receiver) {
    if (msg.isDestroyed()) {
      return;
    }
    final IntList ids = new IntList(10), icons = new IntList(10);
    final StringList strings = new StringList(10);
    final Object tag = MessageView.fillMessageOptions(this, msg, sender, ids, icons, strings, true);
    final String[] titles = strings.get();
    if (icons.size() == ids.size() && titles.length == ids.size()) {
      receiver.onMore(ids.get(), titles, icons.get(), newMessageOptionDelegate(msg, sender, tag));
    }
  }

  // NGgram: Message menu → Popup menu. Popups open one over another (More's page over the menu while it closes). The
  // keyboard stays open under them (the popup keeps above it), so nothing about it changes.
  private int nggramPopupCount;

  private @Nullable com.dpkydv.nggram.chats.NggramMessagePopup.Handle nggramShowMessagePopup (MessageContext messageContext, Options messageOptions, OptionDelegate messageHandler, boolean readDatePending) {
    final TGMessage msg = messageContext.message;
    final boolean metadata = !messageContext.disableMetadata;
    return com.dpkydv.nggram.chats.NggramMessagePopup.show(this, msg, messageOptions, messageHandler, metadata, readDatePending, new com.dpkydv.nggram.chats.NggramMessagePopup.Host() {
      @Override
      public void loadMore (com.dpkydv.nggram.chats.NggramMessagePopup.MoreReceiver receiver) {
        nggramLoadMoreOptions(msg, messageContext.messageSender, receiver);
      }

      @Override
      public void onPopupOpen () {
        if (nggramPopupCount++ == 0) {
          isMessageOptionsVisible = true;
        }
      }

      @Override
      public void onPopupClosed () {
        if (nggramPopupCount > 0 && --nggramPopupCount == 0) {
          isMessageOptionsVisible = false;
        }
      }

      @Override
      public void openReactionPicker () {
        if (msg.isDestroyed()) {
          return;
        }
        // The menu's sheet with its whole picker open (custom emoji, search); the sheet minds the keyboard itself
        PopupLayout sheet = showMessageOptions(messageOptions, msg, null, messageHandler);
        if (sheet != null && sheet.getBoundController() instanceof MessageOptionsPagerController) {
          ((MessageOptionsPagerController) sheet.getBoundController()).nggramExpandPickerOnShow();
        }
      }

      @Override
      public void openEmojiPacks (long[] emojiPackIds) {
        if (isDestroyed()) {
          return;
        }
        // As the sheets' emoji packs line: the keyboard goes (the popup kept it open), then the packs open
        hideAllKeyboards();
        tdlib.ui().showStickerSets(MessagesController.this, emojiPackIds, true, null);
      }
    });
  }

  /**
   * NGgram: another menu of a message (long press on its sender's avatar, a tap on its time) as Message menu → Popup menu
   * shows the message's own: a card beside the message, {@code info} on top of it. False when the popup menu is off, a
   * menu is already open or the message isn't on screen: the caller opens its sheet then.
   */
  public boolean nggramShowPopupOptions (TGMessage msg, @Nullable CharSequence info, int[] ids, String[] titles, @Nullable int[] icons, OptionDelegate delegate) {
    if (!com.dpkydv.nggram.chats.NggramMessagePopup.isEnabled() || isMessageOptionsVisible || msg == null || msg.isDestroyed()) {
      return false;
    }
    final Options options = getOptions(info, ids, titles, null, icons, 4);
    return com.dpkydv.nggram.chats.NggramMessagePopup.show(this, msg, options, delegate, false, false, new com.dpkydv.nggram.chats.NggramMessagePopup.Host() {
      @Override
      public void onPopupOpen () {
        if (nggramPopupCount++ == 0) {
          isMessageOptionsVisible = true;
        }
      }

      @Override
      public void onPopupClosed () {
        if (nggramPopupCount > 0 && --nggramPopupCount == 0) {
          isMessageOptionsVisible = false;
        }
      }

      @Override
      public void openReactionPicker () { } // no reactions in these menus

      @Override
      public void openEmojiPacks (long[] emojiPackIds) {
        if (isDestroyed()) {
          return;
        }
        hideAllKeyboards();
        tdlib.ui().showStickerSets(MessagesController.this, emojiPackIds, true, null);
      }
    }) != null;
  }

  public void showMessageAddedReactions (TGMessage message, TdApi.ReactionType reactionType) {
    showMessageOptions(null, message, reactionType, newMessageOptionDelegate(message, null, null));
  }

  private boolean isMessageOptionsVisible;

  private PopupLayout showMessageOptions (Options options, TGMessage message, @Nullable TdApi.ReactionType reactionType, OptionDelegate optionsDelegate) {
    if (isMessageOptionsVisible) {
      return null;
    }
    isMessageOptionsVisible = true;

    MessageOptionsPagerController r = new MessageOptionsPagerController(context, tdlib, options, message, reactionType, optionsDelegate) {
      @Override
      protected void onCustomShowComplete () {
        super.onCustomShowComplete();
        optimizeEmojiLayoutForOptionsWindow(true);
      }
    };
    PopupLayout result = r.show();
    r.setDismissListener(new PopupLayout.DismissListener() {
      @Override
      public void onPopupDismiss (PopupLayout popup) {
        optimizeEmojiLayoutForOptionsWindow(false);
        // NGgram: onHideMessageOptions has used these (on dismiss prepare), so they are spent. Left set, a later
        // cancelSheduledKeyboardOpeningAndHideAllKeyboards() (the popup menu's More, which keeps the keyboard) hid
        // the keyboard because of a sheet closed long before.
        needShowKeyboardAfterHideMessageOptions = false;
        needShowEmojiKeyboardAfterHideMessageOptions = false;
        isMessageOptionsVisible = false;
      }

      @Override
      public void onPopupDismissPrepare (PopupLayout popup) {
        onHideMessageOptions();
      }
    });
    prepareToShowMessageOptions();
    hideCursorsForInputView();
    return result;
  }

  private boolean needShowKeyboardAfterHideMessageOptions;
  private boolean needShowEmojiKeyboardAfterHideMessageOptions;

  private void prepareToShowMessageOptions () {
    needShowKeyboardAfterHideMessageOptions = getKeyboardState();
    needShowEmojiKeyboardAfterHideMessageOptions = emojiShown;
    if (needShowKeyboardAfterHideMessageOptions) {    // показываем emoji-клавиатуру, чтобы скрыть системную
      openEmojiKeyboard();                            // делаем emojiLayout невидимым для оптимизации
      emojiLayout.optimizeForDisplayMessageOptionsWindow(true);
    }                                                 // todo: если меню сообщения ниже EmojiLayout, то не скрывать?
  }

  private void optimizeEmojiLayoutForOptionsWindow (boolean needOptimize) {
    if (needShowKeyboardAfterHideMessageOptions || needShowEmojiKeyboardAfterHideMessageOptions) {
      emojiLayout.optimizeForDisplayMessageOptionsWindow(needOptimize);
    }
  }

  private void onHideMessageOptions () {
    if (needShowEmojiKeyboardAfterHideMessageOptions) {
      openEmojiKeyboard();
      emojiLayout.optimizeForDisplayMessageOptionsWindow(false);
    } else if (needShowKeyboardAfterHideMessageOptions) {
      showKeyboard();
    }
  }


  private void patchUsedEmojiPacks (PopupLayout layout, MessageContext messageContext) {
    TGMessage message = messageContext.message;
    long[] emojiPackIds = message.getUniqueEmojiPackIdList();
    if (emojiPackIds.length == 0) {
      return;
    }

    OptionsLayout optionsLayout = (OptionsLayout) layout.getChildAt(1);
    EmojiPacksInfoView emojiPacksInfoView = new EmojiPacksInfoView(layout.getContext(), this, tdlib);
    emojiPacksInfoView.update(message.getFirstEmojiId(), emojiPackIds, new ClickableSpan() {
      @Override
      public void onClick (@NonNull View widget) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showStickerSets(MessagesController.this, emojiPackIds, true, null);
        layout.hideWindow(true);
      }
    }, false);
    optionsLayout.addView(emojiPacksInfoView, 1);

  }

  private void patchReadReceiptsOptions (PopupLayout layout, MessageContext messageContext) {
    TGMessage message = messageContext.message;
    if (!message.canGetViewers() || messageContext.disableMetadata || (message.isUnread() && !message.noUnread()) || !(layout.getChildAt(1) instanceof OptionsLayout)) {
      return;
    }

    OptionsLayout optionsLayout = (OptionsLayout) layout.getChildAt(1);

    LinearLayout receiptWrap = new LinearLayout(layout.getContext());
    receiptWrap.setOrientation(LinearLayout.HORIZONTAL);

    FrameLayout frameLayout = new FrameLayoutFix(layout.getContext());
    frameLayout.setLayoutParams(new LinearLayout.LayoutParams(0, Screen.dp(54f), 1f));
    TextView receiptText = OptionsLayout.genOptionView(layout.getContext(), R.id.more_btn_openReadReceipts, Lang.getString(R.string.LoadingMessageSeen), OptionColor.NORMAL, 0, OptionColor.NORMAL, null, getThemeListeners(), null);

    TripleAvatarView tav = new TripleAvatarView(layout.getContext());

    receiptText.setLayoutParams(FrameLayoutFix.newParams(
      ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
      Gravity.CENTER_VERTICAL,
      Screen.dp(18f) + Screen.dp(24f), 0, 0, 0
    ));
    ImageView iconView = new ImageView(context);
    iconView.setScaleType(ImageView.ScaleType.CENTER);
    iconView.setLayoutParams(FrameLayoutFix.newParams(
      ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
      Gravity.CENTER_VERTICAL,
      Screen.dp(17f), 0, 0, 0
    ));
    iconView.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_visibility_24));
    iconView.setColorFilter(Theme.iconColor());
    addThemeFilterListener(iconView, ColorId.icon);
    frameLayout.addView(iconView);
    receiptText.setClickable(false);
    frameLayout.addView(receiptText);
    tav.setLayoutParams(new LinearLayout.LayoutParams(Screen.dp(TripleAvatarView.AVATAR_SIZE * 3 + Screen.dp(6)), Screen.dp(54f)));
    receiptWrap.addView(frameLayout);
    receiptWrap.addView(tav);

    Views.setClickable(receiptWrap);
    RippleSupport.setSimpleWhiteBackground(receiptWrap);

    optionsLayout.addView(receiptWrap, 2);

    TextView subtitleView = OptionsLayout.genOptionView(layout.getContext(), 0, null, OptionColor.NORMAL, 0, OptionColor.NORMAL, null, getThemeListeners(), null);

    BoolAnimator isSubtitleVisible = new BoolAnimator(0, (id, factor, fraction, callee) -> {
      receiptText.setTranslationY(-Screen.dp(10f) * factor);
      subtitleView.setTranslationY(Screen.dp(10f) + Screen.dp(10f) * (1f - factor));
      subtitleView.setAlpha(factor);
    }, AnimatorUtils.DECELERATE_INTERPOLATOR, 180l);

    RunnableData<CharSequence> viewSubtitle = subtitleText -> {
      subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
      subtitleView.setTextColor(Theme.textDecentColor());
      subtitleView.setLayoutParams(FrameLayoutFix.newParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        Gravity.CENTER_VERTICAL,
        Screen.dp(18f) + Screen.dp(24f), 0, 0, 0
      ));
      subtitleView.setClickable(false);
      subtitleView.setText(subtitleText);
      subtitleView.setAlpha(0f);
      frameLayout.addView(subtitleView);
      isSubtitleVisible.setValue(true, true);
    };

    tdlib.client().send(new TdApi.GetMessageViewers(message.getChatId(), message.getId()), (obj) -> {
      if (obj.getConstructor() != TdApi.MessageViewers.CONSTRUCTOR) return;
      runOnUiThreadOptional(() -> {
        TdApi.MessageViewers viewers = (TdApi.MessageViewers) obj;

        if (viewers.viewers.length > 1) {
          receiptText.setText(MessageSeenController.getViewString(message, viewers.viewers.length).toString());
        } else if (viewers.viewers.length == 1) {
          TdApi.MessageViewer viewer = viewers.viewers[0];
          receiptText.setText(tdlib.senderName(new TdApi.MessageSenderUser(viewer.userId)));
          if (viewer.viewDate != 0) {
            String viewedText = TGUser.getActionDateStatus(tdlib, viewer.viewDate, message.getMessage());
            viewSubtitle.runWithData(viewedText);
          }
        } else {
          receiptText.setText(MessageSeenController.getNobodyString(message));
        }

        tav.setUsers(tdlib, viewers);
        receiptWrap.setOnClickListener((v) -> {
          layout.hideWindow(true);
          if (viewers.viewers.length > 1) {
            ModernActionedLayout.showMessageSeen(this, message, viewers);
          } else if (viewers.viewers.length == 1) {
            tdlib.ui().openPrivateProfile(this, viewers.viewers[0].userId, new TdlibUi.UrlOpenParameters().tooltip(context().tooltipManager().builder(v)));
          }
        });
      });
    });
  }

  public boolean onCommandLongPressed (InlineResultCommand command) {
    if (!canWriteMessages() || actionShowing) {
      return false;
    }

    String str;
    if (ChatId.isPrivate(getChatId())) {
      str = command.getCommand() + " ";
    } else {
      str = command.getCommand() + "@" + command.getUsername() + " ";
    }
    inputView.setInput(str, true, true);
    Keyboard.show(inputView);

    return true;
  }

  public boolean onCommandLongPressed (TGMessage msg, String command) {
    if (!canWriteMessages()) {
      return false;
    }
    String str;
    if (tdlib.isMultiChat(getChatId()) && msg.getSender().isBot()) {
      str = command + '@' + msg.getSender().getUsername() + ' ';
    } else {
      str = command + ' ';
    }
    inputView.setInput(str, true, true);
    Keyboard.show(inputView);
    return true;
  }

  public void setInputInlineBot (long userId, String username) {
    if (canWriteMessages()) {
      // pressed via @NephoBot message
      inputView.setInput(username + " ", true, true);
      Keyboard.show(inputView);
    } else {
      tdlib.ui().openPrivateChat(this, userId, new TdlibUi.ChatOpenParameters().keepStack());
    }
  }

  // Message selection

  private @Nullable LongSparseArray<TGMessage> selectedMessageIds;

  private @Nullable MessageWithProperties[] selectedMessagesToArray () {
    if (selectedMessageIds == null) {
      return null;
    }
    final int size = selectedMessageIds.size();
    if (size == 0) {
      return null;
    }
    MessageWithProperties[] messages = new MessageWithProperties[size];
    for (int i = 0; i < size; i++) {
      long messageId = selectedMessageIds.keyAt(i);
      TGMessage msg = selectedMessageIds.valueAt(i);
      TdApi.Message message = msg.getMessage(messageId);
      TdApi.MessageProperties properties = msg.lastMessageProperties(messageId);
      messages[i] = new MessageWithProperties(message, properties);
    }
    return messages;
  }

  private boolean canSelectInBetween () {
    if (selectedMessageIds == null || selectedMessageIds.size() != 2) {
      return false;
    }

    long firstMessageId = selectedMessageIds.keyAt(0);
    long secondMessageId = selectedMessageIds.keyAt(1);

    int firstContainerIndex = manager.getAdapter().indexOfMessageContainer(firstMessageId);
    int secondContainerIndex = manager.getAdapter().indexOfMessageContainer(secondMessageId);
    if (firstContainerIndex == -1 || secondContainerIndex == -1) {
      return false;
    }

    if (firstContainerIndex - secondContainerIndex > 1) {
      return true;
    }

    TGMessage firstContainer = selectedMessageIds.valueAt(0);
    TGMessage secondContainer = selectedMessageIds.valueAt(1);

    return firstContainer.getMessageCountBetween(firstMessageId, secondMessageId) + secondContainer.getMessageCountBetween(firstMessageId, secondMessageId) > 0;
  }

  private void selectMessagesInBetween () {
    if (selectedMessageIds == null || selectedMessageIds.size() != 2) {
      return;
    }

    long firstMessageId = selectedMessageIds.keyAt(0);
    long secondMessageId = selectedMessageIds.keyAt(1);

    int firstContainerIndex = manager.getAdapter().indexOfMessageContainer(firstMessageId);
    int secondContainerIndex = manager.getAdapter().indexOfMessageContainer(secondMessageId);
    if (firstContainerIndex == -1 || secondContainerIndex == -1) {
      return;
    }

    int selectedCount = 0;
    LongSet ids = new LongSet(TdConstants.MAX_MESSAGE_GROUP_SIZE);
    for (int i = secondContainerIndex; i <= firstContainerIndex; i++) {
      TGMessage container = manager.getAdapter().getMessage(i);
      if (!container.canBeSelected()) {
        continue;
      }
      container.getIds(ids, firstMessageId, secondMessageId);
      for (long id : ids) {
        container.setSelected(id, true, true, -1, -1, null);
        putSelectedMessageId(id, container);
      }
      selectedCount += ids.size();
      ids.clear();
    }

    if (selectedCount > 0) {
      updateSelectButtons();
      setSelectedCount(selectedMessageIds.size());
    }
  }

  public final void updateSelectButtons () {
    if (headerView != null) {
      int totalButtonsCount = 0;
      boolean value;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_selectInBetween, (value = canSelectInBetween()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_reply, (value = canReplyToSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_forward, (value = canShareSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_edit, (value = canEditSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_copy, (value = canCopySelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_retry, (value = canResendSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_delete, (value = canDeleteSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_view, (value = canViewSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_send, (value = canSendSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_clearCache, (value = canClearCacheSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.btn_unpinAll, (value = canUnpinSelectedMessages()) ? View.VISIBLE : View.GONE, 0);
      if (value) totalButtonsCount++;
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_report, canReportSelectedMessages(totalButtonsCount) ? View.VISIBLE : View.GONE, 0);
      headerView.updateButton(R.id.menu_messageActions, R.id.menu_btn_nggramShareAsImage, nggramCanShareSelectedAsImage() ? View.VISIBLE : View.GONE, 0); // NGgram
    }
    nggramUpdateSelectionToolbar(true); // NGgram
    nggramUpdateSelectionReactions(); // NGgram
  }

  // NGgram: messages as an image

  private java.util.List<TGMessage> nggramSelectedMessagesList () {
    java.util.List<TGMessage> list = new java.util.ArrayList<>();
    if (selectedMessageIds != null) {
      for (int i = 0; i < selectedMessageIds.size(); i++) {
        TGMessage m = selectedMessageIds.valueAt(i);
        if (m != null && !list.contains(m)) {
          list.add(m);
        }
      }
    }
    return list;
  }

  private boolean nggramCanShareSelectedAsImage () {
    return !inPreviewMode && !areScheduled && com.dpkydv.nggram.chats.NggramMessagesImage.canUse(nggramSelectedMessagesList());
  }

  private void copySelectedMessages () {
    if (selectedMessageIds == null || selectedMessageIds.size() == 0) {
      return;
    }
    if (selectedMessageIds.size() == 1) {
      MessageWithProperties message = getSingleSelectedMessage();
      TdApi.FormattedText formattedText = message != null ? Td.textOrCaption(message.message.content) : null;
      if (formattedText != null) {
        UI.copyText(TD.toCopyText(formattedText), R.string.CopiedText);
      }
      return;
    }

    SpannableStringBuilder b = new SpannableStringBuilder();
    boolean first = true;
    final int size = selectedMessageIds.size();
    for (int i = 0; i < size; i++) {
      long messageId = selectedMessageIds.keyAt(i);
      TGMessage m = selectedMessageIds.valueAt(i);
      TdApi.Message msg = m.getMessage(messageId);

      if (msg == null) {
        continue;
      }

      if (first) {
        first = false;
      } else {
        b.append("\n\n");
      }

      String author = tdlib.messageAuthor(msg);
      if (msg.viaBotUserId != 0) {
        b.append(Lang.getString(R.string.message_nameViaBot, author, "@" + tdlib.cache().userUsername(msg.viaBotUserId)));
      } else {
        b.append(author);
      }
      b.append(", [");
      b.append(Lang.getTimestamp(msg.date, TimeUnit.SECONDS));
      b.append("]");
      if (msg.isChannelPost) {
        if (!StringUtils.isEmpty(msg.authorSignature)) {
          b.append("\n[");
          b.append(Lang.getString(R.string.PostedBy, msg.authorSignature));
          b.append("]");
        }
      }
      if (msg.replyTo != null) {
        String inReply = m.getInReplyTo();
        if (!StringUtils.isEmpty(inReply)) {
          b.append("\n[");
          b.append(Lang.getString(R.string.InReplyToX, inReply));
          b.append("]");
        }
      }
      if (msg.forwardInfo != null) {
        b.append("\n[ ");
        b.append(Lang.getString(R.string.ForwardedFromX, m.getSourceName()));
        b.append(" ]");
      }
      TdApi.FormattedText text = Td.textOrCaption(msg.content);
      if (msg.content.getConstructor() != TdApi.MessageText.CONSTRUCTOR && msg.content.getConstructor() != TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
        b.append("\n[");
        ContentPreview preview = ContentPreview.getChatListPreview(tdlib, msg.chatId, msg, true);
        b.append(preview.buildText(false));
        b.append("]");
      }
      //noinspection UnsafeOptInUsageError
      if (!Td.isEmpty(text)) {
        b.append('\n');
        b.append(TD.toCopyText(text));
      }
    }

    UI.copyText(b, R.string.CopiedMessages);
  }

  private boolean canCopySelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canCopyMessages();
    }
    if (selectedMessageIds == null || selectedMessageIds.size() == 0) {
      return false;
    }
    if (selectedMessageIds.size() == 1) {
      MessageWithProperties m = getSingleSelectedMessage();
      return m.message.canBeSaved && TD.canCopyText(m.message);
    }
    for (int i = 0; i < selectedMessageIds.size(); i++) {
      TdApi.Message message = selectedMessageIds.valueAt(i).getMessage(selectedMessageIds.keyAt(i));
      if (!message.canBeSaved) {
        return false;
      }
    }
    return !isSecretChat();
  }

  private boolean canDeleteSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canDeleteMessages();
    }
    if (selectedMessageIds != null) {
      final int size = selectedMessageIds.size();
      for (int i = 0; i < size; i++) {
        long messageId = selectedMessageIds.keyAt(i);
        TGMessage m = selectedMessageIds.valueAt(i);
        TdApi.Message msg = m.getMessage(messageId);
        TdApi.MessageProperties properties = m.lastMessageProperties(messageId);
        if (msg == null || (!properties.canBeDeletedForAllUsers && !properties.canBeDeletedOnlyForSelf)) {
          return false;
        }
      }
      return size > 0;
    }
    return false;
  }

  private boolean canResendSelectedMessages () {
    if (chat != null && chat.canBeReported && selectedMessageIds != null && !isEventLog()) {
      int size = selectedMessageIds.size();
      if (size > 1) {
        for (int i = 0; i < size; i++) {
          if (!selectedMessageIds.valueAt(i).canResend()) {
            return false;
          }
        }
        return true;
      }
    }
    return false;
  }

  private boolean canReportSelectedMessages (int otherButtonsCount) {
    if (chat != null && chat.canBeReported && selectedMessageIds != null && otherButtonsCount <= 3 && !isEventLog()) {
      int size = selectedMessageIds.size();
      if (size > 1) {
        for (int i = 0; i < size; i++) {
          if (!selectedMessageIds.valueAt(i).canBeReported()) {
            return false;
          }
        }
        return true;
      }
    }
    return false;
  }

  private boolean canViewSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.getSelectedMediaCount() == 1;
    }
    return false;
  }

  private boolean canSendSelectedMessages () {
    if (pagerScrollPosition == 0 && selectedMessageIds != null && selectedMessageIds.size() > 0) {
      for (int i = 0; i < selectedMessageIds.size(); i++) {
        TGMessage msg = selectedMessageIds.valueAt(i);
        TdApi.Message message = msg.getMessage(selectedMessageIds.keyAt(i));
        if (message == null || message.schedulingState == null)
          return false;
      }
      return true;
    }
    return false;
  }

  private boolean canClearCacheSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canClearMessages();
    }
    if (selectedMessageIds != null) {
      boolean hasMergedMessages = false;
      int canClearCache = 0;
      for (int i = 0; i < selectedMessageIds.size(); i++) {
        TGMessage msg = selectedMessageIds.valueAt(i);
        TdApi.Message message = msg.getMessage(selectedMessageIds.keyAt(i));
        if (TD.canDeleteFiles(tdlib(), message)) {
          canClearCache++;
          hasMergedMessages = hasMergedMessages || msg.getCombinedMessageCount() > 0;
        }
      }
      return canClearCache > 1 || hasMergedMessages;
    }
    return false;
  }

  private boolean canUnpinSelectedMessages () {
    return arePinnedMessages() && canPinAnyMessage(false);
  }

  private boolean canReplyToSelectedMessages () {
    MessageWithProperties msg = getSingleSelectedMessage();
    return pagerScrollPosition == 0 && msg != null && TD.canReplyTo(msg.message) && canWriteMessages();
  }

  private boolean canEditSelectedMessages () {
    MessageWithProperties msg = getSingleSelectedMessage();
    return !arePinnedMessages() && pagerScrollPosition == 0 && msg != null && msg.properties.canBeEdited && TD.canEditText(msg.message.content);
  }

  private boolean canShareSelectedMessages () {
    if (pagerScrollPosition != 0 && pagerContentAdapter != null) {
      SharedBaseController<?> c = pagerContentAdapter.cachedItems.get(pagerScrollPosition);
      return c != null && c.canShareMessages();
    }
    if (selectedMessageIds != null) {
      final int size = selectedMessageIds.size();
      for (int i = 0; i < size; i++) {
        long messageId = selectedMessageIds.keyAt(i);
        TGMessage m = selectedMessageIds.valueAt(i);
        TdApi.Message msg = m.getMessage(messageId);
        if (msg == null || !m.lastMessageProperties(messageId).canBeForwarded) {
          return false;
        }
      }
      return size > 0;
    }
    return false;
  }

  public boolean unselectMessage (long messageId, TGMessage msg) {
    if (selectedMessageIds != null && msg != null && selectedMessageIds.get(messageId) != null) {
      selectMessage(messageId, msg, -1, -1, false, 0);
      updateSelectButtons();
      return true;
    }
    return false;
  }

  public void selectAllMessages (TGMessage msg, float pivotX, float pivotY) {
    LongSet ids = new LongSet(msg.getMessageCount());
    msg.getIds(ids);
    final int size = ids.size();
    final boolean unselect = msg.isCompletelySelected();
    boolean counterSet = false;
    for (long messageId : ids) {
      boolean ok = false;
      if (unselect) {
        ok = selectedMessageIds != null && selectedMessageIds.get(messageId) != null;
      } else {
        ok = selectedMessageIds == null || selectedMessageIds.get(messageId) == null;
      }
      if (ok && selectMessage(messageId, msg, pivotX, pivotY, false, size)) {
        counterSet = true;
      }
    }
    if (!counterSet) {
      int messageCount = getSelectedMessageCount();
      if (messageCount == 0) {
        closeSelectMode();
        return;
      }
      setSelectedCount(messageCount);
    }
    updateSelectButtons();
  }

  public void selectMessage (final long messageId, TGMessage msg, float pivotX, float pivotY) {
    selectMessage(messageId, msg, pivotX, pivotY, true, -1);
  }

  public int getSelectedMessageCount () {
    return selectedMessageIds != null ? selectedMessageIds.size() : 0;
  }

  private boolean selectMessage (final long messageId, final TGMessage msg, final float pivotX, final float pivotY, final boolean needCounter, final int openCount) {
    if (inTransformMode() && !inSelectMode()) {
      if (inSearchMode()) {
        closeSearchMode(() -> selectMessage(messageId, msg, pivotX, pivotY, needCounter, openCount));
      }
      return false;
    }
    synchronized (this) {
      if (selectedMessageIds == null) {
        selectedMessageIds = new LongSparseArray<>(50);
      }
    }
    boolean counterSet = false;
    if (!inSelectMode()) {
      msg.setSelected(messageId, true, true, pivotX, pivotY, this);
      putSelectedMessageId(messageId, msg);
      openSelectMode(needCounter ? 1 : openCount);
      counterSet = true;
    } else {
      TGMessage selected = selectedMessageIds.get(messageId);
      if (selected != null) {
        deleteSelectedMessageId(messageId);
        boolean finished = selectedMessageIds.size() == 0;
        msg.setSelected(messageId, false, true, pivotX, pivotY, finished ? this : null);
        if (finished) {
          closeSelectMode();
          return false;
        }
      } else {
        if (selectedMessageIds.size() < tdlib.forwardMaxCount()) {
          msg.setSelected(messageId, true, true, pivotX, pivotY, null);
          putSelectedMessageId(messageId, msg);
        } else {
          UI.showToast(Lang.plural(R.string.YouCantForwardMoreMessages, tdlib.forwardMaxCount()), Toast.LENGTH_SHORT);
        }
      }
      if (needCounter) {
        setSelectedCount(selectedMessageIds.size());
        counterSet = true;
      }
    }
    if (needCounter) {
      updateSelectButtons();
    }
    return counterSet;
  }

  @Override
  public void finishSelectMode (int position) {
    if ((position == -2 || position == -1)) {
      if (selectedMessageIds != null) {
        int size = selectedMessageIds.size();
        for (int i = 0; i < size; i++) {
          long messageId = selectedMessageIds.keyAt(i);
          selectedMessageIds.valueAt(i).setSelected(messageId, false, position == -1, -1, -1, i == size - 1 ? this : null);
        }
        clearSelectedMessageIds();
      }
      // NGgram M3E: the selection toolbar leaves now (even when the app bar is still opening and skips its close), and
      // at once for a controller reused for another chat (-2: no app bar close, so no onLeaveSelectMode)
      nggramUpdateSelectionToolbar(position == -1);
      nggramUpdateSelectionReactions(); // NGgram
      if (pagerContentAdapter != null) {
        iterateMediaTabs(c ->
          c.setInMediaSelectMode(false)
        );
      }
      if (position == -1) {
        closeSelectMode();
      }
    }
    if (position == -2) {
      leaveTransformMode();
    }
  }

  private FactorAnimator selectableAnimator;
  private float selectableFactor;

  private void resetSelectableControl () {
    selectableAnimator = null;
    selectableFactor = 0f;
  }

  @Override
  public void onSelectableModeChanged (boolean isSelectable, FactorAnimator animator) {
    selectableAnimator = animator;
  }

  private void putSelectedMessageId (long messageId, TGMessage container) {
    synchronized (this) {
      if (selectedMessageIds == null) {
        selectedMessageIds = new LongSparseArray<>();
      }
      selectedMessageIds.put(messageId, container);
    }
  }

  private void deleteSelectedMessageId (long messageId) {
    synchronized (this) {
      if (selectedMessageIds != null) {
        selectedMessageIds.remove(messageId);
      }
    }
  }

  private void clearSelectedMessageIds () {
    synchronized (this) {
      if (selectedMessageIds != null) {
        selectedMessageIds.clear();
      }
    }
  }

  public boolean isMessageSelected (long chatId, long messageId, TGMessage container) {
    synchronized (this) {
      if (selectedMessageIds != null && selectedMessageIds.size() > 0) {
        int i = selectedMessageIds.indexOfKey(messageId);
        if (i >= 0) {
          TGMessage msg = selectedMessageIds.valueAt(i);
          if (msg != null && msg.getChatId() == chatId) {
            selectedMessageIds.setValueAt(i, container);
            return true;
          }
        }
      }
    }
    return false;
  }

  public float getSelectableFactor () {
    return selectableFactor;
  }

  @Override
  public void onSelectableFactorChanged (float factor, FactorAnimator callee) {
    if (selectableAnimator == callee && selectableFactor != factor) {
      selectableFactor = factor;
      MessagesAdapter adapter = manager.getAdapter();
      final int messageCount = adapter.getMessageCount();
      for (int i = 0; i < messageCount; i++) {
        TGMessage msg = adapter.getMessage(i);
        if (msg != null) {
          msg.onSelectableFactorChanged();
        }
      }
    }
  }

  public boolean canWriteMessages () {
    return inputView != null && bottomWrap.getVisibility() == View.VISIBLE && inputView.getVisibility() == View.VISIBLE;
  }

  public boolean canWriteMessagesOrWaitingForReply () {
    return canWriteMessages() || (actionShowing && actionMode == ACTION_AWAITING_REPLY);
  }

  public boolean canPinAnyMessage (boolean checkUi) {
    return (checkUi ? canWriteMessages() : hasWritePermission()) && chat != null && tdlib.canPinMessages(chat) && !areScheduled;
  }

  public boolean isSecretChat () {
    return chat != null && ChatId.isSecret(chat.id);
  }

  public @Nullable InputView nggramInputView () { // NGgram: the AI editor reads and replaces the typed text
    return inputView;
  }

  /**
   * NGgram: the window y of the top of Telegram X's own emoji, sticker or text formatting panel while it is open, or
   * -1. It is a view of the chat, not an inset, so dialogs in the content view (NggramDialogHost) stay above it this way.
   */
  public int nggramInAppKeyboardTop () {
    final KeyboardFrameLayout panel = emojiKeyboardFrameLayout;
    if (!emojiShown || panel == null) {
      return -1;
    }
    final int[] location = new int[2];
    int top = -1;
    if (panel.getWindowToken() != null && panel.getVisibility() == View.VISIBLE && panel.getHeight() > 0) { // attached (API 16+)
      panel.getLocationInWindow(location);
      top = location[1];
    }
    final View content = panel.contentView;
    if (content.getParent() != panel && content.getWindowToken() != null && content.getVisibility() == View.VISIBLE && content.getHeight() > 0) {
      // a taller panel (KeyboardFrameLayout.requestAdditionalHeight) moves its content into the chat's view
      content.getLocationInWindow(location);
      top = top == -1 ? location[1] : Math.min(top, location[1]);
    }
    return top;
  }

  public boolean inPreviewSearchMode () {
    return inPreviewMode && previewMode == PREVIEW_MODE_SEARCH;
  }

  public boolean isSelfChat () {
    return chat != null && tdlib.isSelfChat(chat.id);
  }

  /** NGgram M3E: the empty chat card offers "Say hi" in a chat the user can write to (not a preview, not scheduled). */
  public boolean nggramCanSayHi () {
    return chat != null && !inPreviewMode && !isInForceTouchMode() && !areScheduled && !isSelfChat() && canWriteMessages();
  }

  /** NGgram M3E: "Say hi" puts a waving hand in the empty composer and opens the keyboard; nothing is sent. */
  public void nggramSayHi () {
    if (inputView == null || !nggramCanSayHi()) {
      return;
    }
    if (StringUtils.isEmpty(inputView.getInput())) {
      inputView.setInput("👋", true, true);
    }
    inputView.requestFocus();
    Keyboard.show(inputView);
  }

  @Deprecated
  private boolean hasWritePermission () {
    // FIXME: this check is outdated and no longer correct
    return chat != null && tdlib.canSendBasicMessage(chat) && !isEventLog();
  }

  public boolean canSendPhotosAndVideos () { // FIXME separate photos and videos
    return
      tdlib.canSendMessage(chat, RightId.SEND_PHOTOS) &&
      tdlib.canSendMessage(chat, RightId.SEND_VIDEOS);
  }

  public boolean hasSendMessagePermission (@RightId int rightId) {
    return chat != null && tdlib.canSendMessage(chat, rightId) && !isEventLog();
  }

  public boolean hasSendBasicMessagePermission () {
    return chat != null && tdlib.canSendBasicMessage(chat) && !isEventLog();
  }

  public boolean hasSendSomeMediaPermission () {
    return chat != null && tdlib.canSendSendSomeMedia(chat) && !isEventLog();
  }

  // test

  private OptionDelegate newMessageOptionDelegate (final MessageContext context) {
    return newMessageOptionDelegate(context.message, context.messageSender, context.tag);
  }

  private void cancelSheduledKeyboardOpeningAndHideAllKeyboards () {
    if (needShowKeyboardAfterHideMessageOptions || needShowEmojiKeyboardAfterHideMessageOptions) {
      needShowEmojiKeyboardAfterHideMessageOptions = false;
      needShowKeyboardAfterHideMessageOptions = false;
      hideAllKeyboards();
    }
  }

  @SuppressWarnings("unchecked")
  private OptionDelegate newMessageOptionDelegate (final TGMessage selectedMessage, final TdApi.ChatMember selectedMessageSender, final Object selectedMessageTag) {
    return (itemView, id) -> {
      if (id == R.id.btn_cancel) {
        return true;
      }
      if (selectedMessage == null) {
        return false;
      }
      if (id == R.id.btn_emojiPackInfoButton) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showStickerSets(MessagesController.this, ((EmojiPacksInfoView) itemView).getEmojiPacksIds(), true, null);
        return true;
      } else if (id == R.id.btn_messageApplyLocalization) {
        if (selectedMessage.getMessage().content.getConstructor() == TdApi.MessageDocument.CONSTRUCTOR) {
          TdApi.Document document = ((TdApi.MessageDocument) selectedMessage.getMessage().content).document;
          tdlib.ui().readCustomLanguage(this, document, langPack -> tdlib.ui().showLanguageInstallPrompt(this, langPack, selectedMessage.getMessage()), null);
        }
        return true;
      } else if (id == R.id.btn_messageInstallTheme) {
        if (selectedMessage.getMessage().content.getConstructor() == TdApi.MessageDocument.CONSTRUCTOR) {
          TdApi.Document document = ((TdApi.MessageDocument) selectedMessage.getMessage().content).document;
          tdlib.ui().readCustomTheme(this, document, null, null);
        }
        return true;
      } else if (id == R.id.btn_messageSponsorInfo) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        ModernActionedLayout mal = new ModernActionedLayout(this);
        mal.setController(new SponsoredMessagesInfoController(mal, R.string.SponsoredInfoMenu));
        mal.initCustom();
        mal.show();
        return true;
      } else if (id == R.id.btn_messageCopyLink) {
        tdlib.getMessageLink(selectedMessage.getNewestMessage(), selectedMessage.getMessageCount() > 1, messageThread != null, link -> UI.copyText(link.url, link.isPublic ? R.string.CopiedLink : R.string.CopiedLinkPrivate));
        return true;
      } else if (com.dpkydv.nggram.chats.NggramMessageActions.handle(this, selectedMessage, id)) { // NGgram
        return true;
      } else if (id == R.id.btn_nggramSuggestedApprove || id == R.id.btn_nggramSuggestedDecline) { // NGgram: suggested posts
        com.dpkydv.nggram.chats.NggramSuggestedPosts.act(this, selectedMessage.getMessage(), id == R.id.btn_nggramSuggestedApprove);
        return true;
      } else if (id == R.id.btn_nggramReadUpToHere) { // NGgram: ghost mode
        com.dpkydv.nggram.ghost.NggramGhost.readUpTo(tdlib, selectedMessage.getMessage(), selectedMessage.getBiggestId());
        return true;
      } else if (id == R.id.btn_nggramMessageDetails) { // NGgram
        com.dpkydv.nggram.NggramMessageDetailsController c = new com.dpkydv.nggram.NggramMessageDetailsController(context, tdlib);
        c.setArguments(new com.dpkydv.nggram.NggramMessageDetailsController.Args(selectedMessage.getMessage()));
        navigateTo(c);
        return true;
      } else if (id == R.id.btn_nggramPlayEffect) { // NGgram: play the message effect again
        com.dpkydv.nggram.chats.NggramMessageEffects.play(selectedMessage, selectedMessage.findCurrentView());
        return true;
      } else if (id == R.id.btn_nggramPollAddOption) { // NGgram: add an option to a poll that allows it
        final TdApi.Message message = selectedMessage.getMessage();
        openInputAlert(Lang.getString(R.string.NggramPollAddOption), Lang.getString(R.string.NggramPollOptionHint), R.string.Done, R.string.Cancel, null, (inputView, result) -> {
          final String text = result != null ? result.trim() : "";
          if (text.isEmpty()) {
            return false;
          }
          tdlib.send(new TdApi.AddPollOption(message.chatId, message.id, new TdApi.InputPollOption(new TdApi.FormattedText(text, new TdApi.TextEntity[0]), null)), (ok, error) -> {
            if (error != null) {
              UI.showError(error);
            }
          });
          return true;
        }, true);
        return true;
      } else if (id == R.id.btn_messageRetractVote) {
        TdApi.Message message = selectedMessage.getMessage();
        tdlib.send(new TdApi.SetPollAnswer(message.chatId, message.id, null), tdlib.typedOkHandler());
        return true;
      } else if (id == R.id.btn_messagePollStop) {
        TdApi.Message message = selectedMessage.getMessage();
        TdApi.Poll poll = ((TdApi.MessagePoll) message.content).poll;
        boolean isQuiz = poll.type.getConstructor() == TdApi.PollTypeQuiz.CONSTRUCTOR;
        showOptions(Lang.getStringBold(isQuiz ? R.string.StopQuizWarn : R.string.StopPollWarn, poll.question), new int[] {R.id.btn_done, R.id.btn_cancel}, new String[] {Lang.getString(isQuiz ? R.string.StopQuiz : R.string.StopPoll), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.RED, OptionColor.NORMAL}, new int[] {R.drawable.baseline_poll_24, R.drawable.baseline_cancel_24}, (optionItemView, optionId) -> {
          if (optionId == R.id.btn_done) {
            tdlib.send(new TdApi.StopPoll(message.chatId, message.id, message.replyMarkup), tdlib.typedOkHandler());
          }
          return true;
        });
        return true;
      } else if (id == R.id.btn_messageLiveStop) {
        ((TGMessageLocation) selectedMessage).stopLiveLocation();
        return true;
      } else if (id == R.id.btn_messageAddContact) {
        TdApi.Contact contact = ((TdApi.MessageContact) selectedMessage.getMessage().content).contact;
        tdlib.ui().addContact(this, contact);
        return true;
      } else if (id == R.id.btn_messageCallContact) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.Contact contact = ((TdApi.MessageContact) selectedMessage.getMessage().content).contact;
        showCallOptions(contact.phoneNumber, contact.userId);
        return true;
      } else if (id == R.id.btn_messageResend) {
        com.dpkydv.nggram.chats.NggramQuote.resend(tdlib, selectedMessage.getChatId(), selectedMessage.getIds()); // NGgram: refused quotes
        return true;
      } else if (id == R.id.btn_messageSendNow) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (!showRestriction(null, tdlib.getSlowModeRestrictionText(getChatId()))) {
          tdlib.send(new TdApi.EditMessageSchedulingState(getChatId(), selectedMessage.getId(), null), tdlib.typedOkHandler());
        }
        return true;
      } else if (id == R.id.btn_messageReschedule) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        final TdApi.MessageSchedulingState nggramOldState = selectedMessage.getMessage().schedulingState;
        tdlib.ui().showScheduleOptions(this, getChatId(), false, (sendOptions, disableMarkdown) -> {
          if (sendOptions.schedulingState != null) {
            TdApi.MessageSchedulingState state = sendOptions.schedulingState;
            // NGgram: a repeating message keeps its period when only its time is changed
            if (state instanceof TdApi.MessageSchedulingStateSendAtDate && ((TdApi.MessageSchedulingStateSendAtDate) state).repeatPeriod == 0 &&
              nggramOldState instanceof TdApi.MessageSchedulingStateSendAtDate && ((TdApi.MessageSchedulingStateSendAtDate) nggramOldState).repeatPeriod > 0) {
              state = new TdApi.MessageSchedulingStateSendAtDate(((TdApi.MessageSchedulingStateSendAtDate) state).sendDate, ((TdApi.MessageSchedulingStateSendAtDate) nggramOldState).repeatPeriod);
            }
            tdlib.send(new TdApi.EditMessageSchedulingState(getChatId(), selectedMessage.getId(), state), tdlib.typedOkHandler());
          }
        }, null, null);
        return true;
      } else if (id == R.id.btn_messageShowSource) {
        selectedMessage.openSourceMessage();
        return true;
      } else if (id == R.id.btn_messageShowInChat) {
        long chatId = selectedMessage.getChatId();
        long messageId = selectedMessage.getSmallestId();
        long[] otherMessageIds = selectedMessage.getOtherMessageIds(messageId);
        tdlib.ui().openMessage(this, chatId, new MessageId(chatId, messageId, otherMessageIds), selectedMessage.openParameters());
        return true;
      } else if (id == R.id.btn_messageShowInChatSearch) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (inOnlyFoundMode()) {
          long chatId = selectedMessage.getChatId();
          long messageId = selectedMessage.getSmallestId();
          long[] otherMessageIds = selectedMessage.getOtherMessageIds(messageId);
          manager.setHighlightMessageId(new MessageId(chatId, messageId), MessagesManager.HIGHLIGHT_MODE_NORMAL);
          onSetSearchFilteredShowMode(false);
        }
        return true;
      } else if (id == R.id.btn_messageDirections) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.MessageContent content = selectedMessage.getMessage().content;
        switch (content.getConstructor()) {
          case TdApi.MessageVenue.CONSTRUCTOR: {
            TdApi.Venue venue = ((TdApi.MessageVenue) content).venue;
            Intents.openDirections(venue.location.latitude, venue.location.longitude, venue.title, venue.address);
            break;
          }
          case TdApi.MessageLocation.CONSTRUCTOR: {
            TdApi.Location location = ((TdApi.MessageLocation) content).location;
            Intents.openDirections(location.latitude, location.longitude, null, null);
            break;
          }
        }
        return true;
      } else if (id == R.id.btn_messageFoursquare) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        String venueId = ((TdApi.MessageVenue) selectedMessage.getMessage().content).venue.id;
        tdlib.ui().openUrl(this, "https://foursquare.com/v/" + venueId, selectedMessage.openParameters());
        return true;
      } else if (id == R.id.btn_messageCall) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        // NGgram: the kind of the selected call (a video call calls back with video)
        final TdApi.MessageContent callContent = selectedMessage.getMessage().content;
        final boolean isVideo = callContent.getConstructor() == TdApi.MessageCall.CONSTRUCTOR && ((TdApi.MessageCall) callContent).isVideo;
        tdlib.context().calls().makeVideoCall(this, tdlib.calleeUserId(selectedMessage.getMessage()), null, isVideo);
        return true;
      } else if (id == R.id.btn_messageShareCallLogs) {
        VoIPLogs.Pair logFiles = (VoIPLogs.Pair) selectedMessageTag;
        tdlib.ui().shareCallLogs(this, logFiles, true);
      } else if (id == R.id.btn_messageDelete) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        tdlib.ui().showDeleteOptions(this, selectedMessage.getAllMessagesAndProperties(), null);
        return true;
      } else if (id == R.id.btn_messageReport) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (selectedMessage.isSponsoredMessage()) {
          TdUi.reportChatSponsoredMessage(this, tdlib, getChatId(), selectedMessage.getSponsoredMessage());
        } else {
          reportChat(selectedMessage.getAllMessagesAndProperties(), null);
        }
        return true;
      } else if (id == R.id.btn_messageSelect) {
        selectAllMessages(selectedMessage, -1, -1);
        return true;
      } else if (id == R.id.btn_messageViewList) {//FIXME?
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        foundMessageId = new MessageId(selectedMessage.getMessage().chatId, selectedMessage.getMessage().id);
        searchFromUserMessageId = foundMessageId;
        manager.setHighlightMessageId(foundMessageId, MessagesManager.HIGHLIGHT_MODE_NORMAL);
        viewMessagesFromSender(selectedMessage.getMessage().senderId, true);
        return true;
      } else if (id == R.id.btn_messageRestrictMember) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        EditRightsController c = new EditRightsController(context, tdlib);
        c.setArguments(new EditRightsController.Args(selectedMessage.getChatId(), selectedMessage.getMessage().senderId, true, tdlib.chatStatus(selectedMessage.getChatId()), selectedMessageSender));
        navigateTo(c);
        return true;
      } else if (id == R.id.btn_messageBlockUser) {
        if (selectedMessageSender != null) {
          tdlib.ui().kickMember(this, selectedMessage.getChatId(), selectedMessage.getMessage().senderId, selectedMessageSender.status);
        }
      } else if (id == R.id.btn_messageUnblockMember) {
        if (selectedMessageSender != null) {
          tdlib.ui().unblockMember(this, selectedMessage.getChatId(), selectedMessage.getMessage().senderId, selectedMessageSender.status);
        }
        return true;
      } else if (id == R.id.btn_messageMore) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        IntList ids = new IntList(3);
        IntList icons = new IntList(3);
        StringList strings = new StringList(3);
        final long chatId = selectedMessage.getChatId();
        if (ChatId.isMultiChat(chatId) && !tdlib.isChannel(chatId) && TD.isAdmin(tdlib.chatStatus(chatId)) && Td.getSenderId(selectedMessage.getMessage().senderId) != chatId) {
          TdApi.MessageSender senderId = selectedMessage.getMessage().senderId;
          tdlib.send(new TdApi.GetChatMember(chatId, senderId), (otherMember, error) -> {
            runOnUiThreadOptional(() -> {
              if (!selectedMessage.isDestroyed()) {
                Object tag = MessageView.fillMessageOptions(this, selectedMessage, otherMember, ids, icons, strings, true);
                if (!ids.isEmpty()) {
                  showMessageOptions(selectedMessage, ids.get(), strings.get(), icons.get(), tag, otherMember, true);
                }
              }
            });
          });
        } else {
          Object tag = MessageView.fillMessageOptions(this, selectedMessage, selectedMessageSender, ids, icons, strings, true);
          if (!ids.isEmpty()) {
            showMessageOptions(selectedMessage, ids.get(), strings.get(), icons.get(), tag, selectedMessageSender, true);
          }
        }
        return true;
      } else if (id == R.id.btn_messageStickerSet) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        ((TGMessageSticker) selectedMessage).openStickerSet();
      } else if (id == R.id.btn_messageFavoriteContent || id == R.id.btn_messageUnfavoriteContent) {
        boolean isFavorite = id == R.id.btn_messageFavoriteContent;
        int fileId = ((TdApi.MessageSticker) selectedMessage.getMessage().content).sticker.sticker.id;
        TdApi.InputFile inputFile = new TdApi.InputFileId(fileId);
        tdlib.send(isFavorite ? new TdApi.AddFavoriteSticker(inputFile) : new TdApi.RemoveFavoriteSticker(inputFile), tdlib.typedOkHandler());
      } else if (id == R.id.btn_messageUnpin || id == R.id.btn_messagePin) {
        pinUnpinMessage(selectedMessage, id == R.id.btn_messagePin);
        return true;
      } else if (id == R.id.btn_messageReply) {
        TdApi.Message message = selectedMessage.getNewestMessage();
        selectedMessage.getMessageProperties(message.id, properties -> runOnUiThreadOptional(() -> {
          if (properties != null) {
            showReply(new MessageWithProperties(message, properties), null, 0, "", true, true);
            if (inputView.isEmpty()) {
              Keyboard.show(inputView);
            }
          }
        }));
        return true;
      } else if (id == R.id.btn_nggramQuote) { // NGgram: reply quoting part of the text
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        com.dpkydv.nggram.chats.NggramQuote.open(this, selectedMessage);
        return true;
      } else if (id == R.id.btn_nggramSelectText) { // NGgram: select part of the text right in the bubble
        com.dpkydv.nggram.chats.NggramTextSelection.startFromMenu(this, selectedMessage);
        return true;
      } else if (id == R.id.btn_messageReplies) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        selectedMessage.openMessageThread();
        return true;
      } else if (id == R.id.btn_messageReplyWithDice) {
        sendDice(itemView, ((TdApi.MessageDice) selectedMessage.getMessage().content).emoji);
        return true;
      } else if (id == R.id.btn_copyTranslation || id == R.id.btn_messageCopy) {
        if (!selectedMessage.canBeSaved()) {
          context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoCopy).hideDelayed();
          return false;
        }
        TdApi.Message message = null;
        if (selectedMessage instanceof TGMessageMedia) {
          long messageId = ((TGMessageMedia) selectedMessage).getCaptionMessageId();
          message = selectedMessage.getMessage(messageId);
        }
        if (message == null) {
          message = selectedMessage.getNewestMessage();
        }
        TdApi.FormattedText text = id == R.id.btn_copyTranslation ? selectedMessage.getTranslatedText() : Td.textOrCaption(message.content);
        if (text != null)
          UI.copyText(TD.toCopyText(text), R.string.CopiedText);
        return true;
      } else if (id == R.id.btn_messageEdit) {
        TdApi.Message message = null;
        if (selectedMessage instanceof TGMessageMedia) {
          long messageId = ((TGMessageMedia) selectedMessage).getCaptionMessageId();
          message = selectedMessage.getMessage(messageId);
        }
        if (message == null) {
          message = selectedMessage.getNewestMessage();
        }
        TdApi.Message editingMessage = message;
        TdApi.MessageProperties properties = selectedMessage.lastMessageProperties(editingMessage.id);
        editMessage(new MessageWithProperties(editingMessage, properties));
        return true;
      } else if (id == R.id.btn_messageShare) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (selectedMessage.canBeForwarded()) {
          shareMessages(selectedMessage.getAllMessages(), false);
        }
        return true;
      } else if (id == R.id.btn_nggramForwardNoSender) {
        // NGgram: Forward without sender, the forward sheet with Hide sender set
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        if (selectedMessage.canBeForwarded()) {
          nggramShareMessages(selectedMessage.getAllMessages(), false, true);
        }
        return true;
      } else if (id == R.id.btn_chatTranslate) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        com.dpkydv.nggram.chats.NggramTranslate.start(this, selectedMessage);
        return true;
      } else if (id == R.id.btn_chatTranslateOff) {
        stopTranslateMessages(selectedMessage);
        return true;
      } else if (id == R.id.btn_nggramGifSticker) {
        if (selectedMessageTag != null) {
          final List<TD.DownloadedFile> files = (List<TD.DownloadedFile>) com.dpkydv.nggram.chats.NggramMessageMenu.saveTag(selectedMessageTag);
          final String gifPath = files != null && !files.isEmpty() ? files.get(0).getFile().local.path : null;
          if (gifPath != null) {
            nggramSendGifAsSticker(gifPath);
          }
        }
        return true;
      } else if (id == R.id.btn_saveGif) {
        if (selectedMessageTag != null) {
          if (!selectedMessage.canBeSaved()) {
            context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
            return false;
          }
          tdlib.ui().saveGifs(((List<TD.DownloadedFile>) com.dpkydv.nggram.chats.NggramMessageMenu.saveTag(selectedMessageTag))); // NGgram: also under More
        }
        return true;
      } else if (id == R.id.btn_saveFile) {
        if (selectedMessageTag != null) {
          if (!selectedMessage.canBeSaved()) {
            context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
            return false;
          }
          TD.saveFiles(context, (List<TD.DownloadedFile>) com.dpkydv.nggram.chats.NggramMessageMenu.saveTag(selectedMessageTag)); // NGgram: also under More
        }
        return true;
      } else if (id == R.id.btn_nggramSaveTo) { // NGgram: Save to…, where Android's picker says
        final List<TD.DownloadedFile> files = (List<TD.DownloadedFile>) com.dpkydv.nggram.chats.NggramMessageMenu.saveTag(selectedMessageTag);
        if (files != null && !files.isEmpty()) {
          if (!selectedMessage.canBeSaved()) {
            context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
            return false;
          }
          com.dpkydv.nggram.files.NggramSaveTo.pick(context, selectedMessage.getAllMessages(), files.get(0));
        }
        return true;
      } else if (id == R.id.btn_openIn) {
        if (selectedMessageTag != null) {
          TdApi.Document document = ((TdApi.MessageDocument) selectedMessage.getMessage().content).document;
          U.openFile(this, U.getFileName(document.document.local.path), new File(document.document.local.path), document.mimeType, 0);
        }
        return true;
      } else if (id == R.id.btn_nggramProfileMusicAdd) {
        com.dpkydv.nggram.compose.NggramProfileMusic.add(tdlib, selectedMessage.getMessage()); // NGgram: profile music
        return true;
      } else if (id == R.id.btn_addToPlaylist) {
        TdlibManager.instance().player().addToPlayList(selectedMessage.getMessage());
        return true;
      } else if (id == R.id.btn_downloadFile) {
        if (!selectedMessage.canBeSaved()) {
          context().tooltipManager().builder(itemView).show(tdlib, R.string.ChannelNoSave).hideDelayed();
          return false;
        }
        TdApi.File file = TD.getFile(selectedMessage);
        if (file != null && !file.local.isDownloadingActive && !file.local.isDownloadingCompleted) {
          tdlib.files().downloadFile(file, com.dpkydv.nggram.NggramDownloadBoost.tappedPriority(), null); // NGgram: download boost
        }
        return true;
      } else if (id == R.id.btn_pauseFile) {
        TdApi.File file = TD.getFile(selectedMessage);
        if (file != null && file.local.isDownloadingActive && !tdlib.context().player().isPlayingFileId(file.id)) {
          tdlib.files().cancelDownloadOrUploadFile(file, false, true);
        }
        return true;
      } else if (id == R.id.btn_viewStatistics) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.Message[] messages = selectedMessage.getAllMessages();
        MessageStatisticsController statsController = new MessageStatisticsController(context, tdlib);
        if (messages.length == 1) {
          statsController.setArguments(new MessageStatisticsController.Args(messages[0].chatId, messages[0]));
        } else {
          statsController.setArguments(new MessageStatisticsController.Args(messages[0].chatId, Arrays.asList(messages)));
        }
        navigateTo(statsController);

        return true;
      } else if (id == R.id.btn_deleteFile) {
        // NGgram: on the page More opens, the menu's files are Save's alone (MoreTag): every file goes, as without them
        if (selectedMessageTag != null && !(selectedMessageTag instanceof com.dpkydv.nggram.chats.NggramMessageMenu.MoreTag)) {
          TD.deleteFiles(this, (List<TD.DownloadedFile>) selectedMessageTag, null);
        } else {
          TdApi.Message[] messages = selectedMessage.getAllMessages();
          final SparseArrayCompat<TdApi.File> files = new SparseArrayCompat<>(messages.length);
          for (TdApi.Message message : messages) {
            List<TdApi.File> filesList = TD.getFiles(message);
            if (filesList != null) {
              for (TdApi.File file : filesList) {
                if (TD.canDeleteFile(message, file)) {
                  files.put(file.id, file);
                }
              }
            }
          }
          if (!files.isEmpty()) {
            TD.deleteFiles(this, ArrayUtils.asArray(files, new TdApi.File[files.size()]), null);
          }
        }
        return true;
      } else if (id == R.id.btn_stickerSetInfo) {
        cancelSheduledKeyboardOpeningAndHideAllKeyboards();
        TdApi.MessageContent content = selectedMessage.getMessage().content;
        if (content.getConstructor() == TdApi.MessageSticker.CONSTRUCTOR) {
          TdApi.MessageSticker sticker = (TdApi.MessageSticker) content;
          tdlib.ui().showStickerSet(this, sticker.sticker.setId, null);
        }
        return true;
      }
      return true;
    };
  }

  // Action button

  private ChatBottomBarView bottomBar;

  private static final int BOTTOM_ACTION_NONE = 0;
  private static final int BOTTOM_ACTION_FOLLOW = 1;
  private static final int BOTTOM_ACTION_TOGGLE_MUTE = 2;
  private static final int BOTTOM_ACTION_UNPIN_ALL = 3;
  private static final int BOTTOM_ACTION_DISCUSS = 4;
  private static final int BOTTOM_ACTION_APPLY_WALLPAPER = 5;
  private static final int BOTTOM_ACTION_TEST = 100;

  private int bottomButtonAction;
  private boolean needBigPadding;

  private void checkExtraPadding () {
    boolean needBigPadding = bottomBarVisible.getValue(); //  && !scrollToBottomVisible;
    if (this.needBigPadding != needBigPadding) {
      this.needBigPadding = needBigPadding;
      manager.rebuildLastItem();
    }
  }

  public boolean needExtraBigPadding () {
    return needBigPadding && !inWallpaperPreviewMode();
  }

  private void showBottomButton (int bottomButtonAction, long bottomButtonData, boolean animated) {
    this.bottomButtonAction = bottomButtonAction;
    boolean animateButtonContent = animated && bottomBarVisible.getFloatValue() > 0f;
    switch (bottomButtonAction) {
      case BOTTOM_ACTION_FOLLOW:
        bottomBar.setAction(R.id.btn_follow, Lang.getString(R.string.Follow),  R.drawable.baseline_group_add_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      case BOTTOM_ACTION_DISCUSS:
        bottomBar.setAction(R.id.btn_openLinkedChat, Lang.getString(R.string.Discuss), R.drawable.baseline_chat_bubble_24, animateButtonContent);
        bottomBar.setPreviewChatId(null, bottomButtonData, null);
        break;
      case BOTTOM_ACTION_TOGGLE_MUTE: {
        boolean notificationsEnabled = tdlib.chatNotificationsEnabled(getChatId());
        bottomBar.setAction(R.id.btn_mute, Lang.getString(notificationsEnabled ? R.string.Mute : R.string.Unmute), notificationsEnabled ? R.drawable.baseline_notifications_off_24 : R.drawable.baseline_notifications_active_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      }
      case BOTTOM_ACTION_UNPIN_ALL: {
        bottomBar.setAction(R.id.btn_unpinAll, Lang.getString(canPinAnyMessage(false) ? R.string.UnpinAll : R.string.DismissAllPinned), R.drawable.deproko_baseline_pin_undo_24, animated);
        bottomBar.clearPreviewChat();
        break;
      }
      case BOTTOM_ACTION_TEST: {
        bottomBar.setAction(R.id.btn_test, "test", R.drawable.baseline_warning_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      }
      case BOTTOM_ACTION_APPLY_WALLPAPER: {
        bottomBar.setAction(R.id.btn_applyWallpaper, Lang.getString(R.string.ChatBackgroundApply), R.drawable.baseline_warning_24, animateButtonContent);
        bottomBar.clearPreviewChat();
        break;
      }
    }
    bottomBarVisible.setValue(true, animated);
    checkExtraPadding();
  }

  private void hideBottomBar (boolean animated) {
    bottomBarVisible.setValue(false, animated);
    checkExtraPadding();
  }

  private void updateBottomBarStyle () {
    if (bottomBar == null)
      return;
    float bottomButtonFactor = bottomBarVisible.getFloatValue();
    float detachFactor = scrollToBottomVisible.getFloatValue();
    // NGgram: the scroll button's spring overshoots past 1 with Expressive design: it moves the bar, but the collapse
    // (colors, outline and icon alpha) and the bar's alpha take the clamped factor. The same value with it off.
    float collapseFactor = MathUtils.clamp(detachFactor);
    float fromY = getBottomBarY();
    float alpha = (1f - 1f * collapseFactor * (1f - bottomButtonFactor)) * (1f - searchControlsFactor);
    // NGgram: with Expressive design the bar collapses into a chat FAB (CircleButton.NGGRAM_CHAT_FAB_DP, 48dp) one slot
    // above the scroll FAB: its centre 16dp + half the FAB from the end and above the input bar, plus one pitch
    // (nggramFabPitch); the bar's own centre is 24dp up, so 16dp + half the FAB - 24dp (16dp for the 48dp FAB) + pitch
    final boolean nggramFabs = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    int moveBy = nggramFabPitch();
    float toY = -getButtonsOffset() - Screen.dp(nggramFabs ? 16f + CircleButton.NGGRAM_CHAT_FAB_DP / 2f - 24f : 16f) - moveBy - moveBy * mentionButtonFactor + (bottomWrap.getVisibility() == View.VISIBLE ? 0 : nggramBarInsetWithoutIme()); //  -getReplyOffset() - (Screen.dp(74f) - Screen.dp(48f)) / 2f;
    bottomBar.setCollapseFactor(collapseFactor);
    bottomBar.setAlpha(alpha);
    int dx = (int) ((bottomBar.getMeasuredWidth() / 2f - Screen.dp(16f) - Screen.dp(nggramFabs ? CircleButton.NGGRAM_CHAT_FAB_DP : 48f) / 2f) * detachFactor);
    bottomBar.setTranslationY(bottomButtonFactor == 1f && detachFactor == 0f ? fromY : fromY + (toY - fromY) * detachFactor);
    bottomBar.setTranslationX(dx);
    int desiredVisibility = (bottomButtonFactor > 0f && searchControlsFactor != 1f) ? View.VISIBLE : View.GONE;
    if (bottomBar.getVisibility() != desiredVisibility) {
      bottomBar.setVisibility(desiredVisibility);
    }
    final int bottomCover = getBottomCover();
    if (this.bottomCover != bottomCover) {
      this.bottomCover = bottomCover;
      manager.invalidateStickyElements();
    }
  }

  private float getBottomBarY () {
    final float bottomButtonFactor = bottomBarVisible.getFloatValue();
    final int barHeight = Screen.dp(48f) + nggramBarInset(); // NGgram M3E: the bar is taller by the gap under it
    final int baseY = needSearchControlsTranslate() ?
      (int) ((float) barHeight * MathUtils.clamp(searchControlsFactor)) : 0;
    return bottomButtonFactor == 1f ? baseY :
      baseY + (int) ((float) barHeight * (1f - bottomButtonFactor));
  }

  private int bottomCover;

  public int getBottomCover () {
    // The list ends above the bottom inset
    if (bottomBar == null || bottomWrap == null || bottomWrap.getVisibility() == View.VISIBLE) {
      return 0;
    }
    final int height = Screen.dp(48f);
    final float detachFactor = scrollToBottomVisible.getFloatValue();
    final float barCover = (height - getBottomBarY()) * (1f - detachFactor);
    float searchCover = 0f;
    if (searchControlsFactor > 0f) {
      searchCover = needSearchControlsTranslate() ?
        height - (Screen.dp(49f) + nggramBarInset()) * (1f - searchControlsFactor) : // NGgram: as the bar itself moves
        height * searchControlsFactor;
    }
    return Math.round(Math.max(0f, Math.min(height, Math.max(barCover, searchCover))));
  }

  private static final int ANIMATOR_BOTTOM_BUTTON = 12;
  private final BoolAnimator bottomBarVisible = new BoolAnimator(ANIMATOR_BOTTOM_BUTTON, this, com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, 180l)); // NGgram: SPATIAL_DEFAULT with Expressive design

  private static final int ACTION_DELETE_CHAT = 1;
  private static final int ACTION_BOT_START = 2;
  private static final int ACTION_JOIN_CHAT = 3;
  private static final int ACTION_OPEN_SUPERGROUP = 4;
  private static final int ACTION_UNBAN_USER = 5;
  private static final int ACTION_EMPTY = 6;
  private static final int ACTION_EVENT_LOG_SETTINGS = 7;
  private static final int ACTION_AWAITING_REPLY = 8;

  private FrameLayoutFix actionButtonWrap;
  private TextView actionButton;
  private boolean actionShowing;
  private int actionMode;

  public void showActionButton (int resource, int mode) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      showActionButton(Lang.getString(resource), mode, true); // NGgram: Material 3 Expressive buttons are in sentence case
      return;
    }
    showActionButton(Lang.uppercase(Lang.getString(resource)), mode, true);
  }

  public void showActionButton (String string, int mode) {
    showActionButton(string, mode, true);
  }

  private String botStartArgument;

  public boolean showActionBotButton () {
    return showActionBotButton(botStartArgument);
  }

  public boolean showActionBotButton (String argument) {
    if (tdlib.isBotChat(chat)) {
      this.botStartArgument = argument;
      showActionButton(R.string.BotStart, ACTION_BOT_START);
      return true;
    }
    return false;
  }

  public void showActionDeleteChatButton () {
    if (ChatId.isBasicGroup(getChatId()) && chat.lastMessage != null && chat.lastMessage.content.getConstructor() == TdApi.MessageChatUpgradeTo.CONSTRUCTOR) {
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        showActionButton(Lang.getString(R.string.OpenSupergroup), ACTION_OPEN_SUPERGROUP); // NGgram: sentence case
      } else
      showActionButton(Lang.uppercase(Lang.getString(R.string.OpenSupergroup)), ACTION_OPEN_SUPERGROUP);
    } else {
      showActionButton(R.string.DeleteChat, ACTION_DELETE_CHAT);
    }
  }

  public void showActionJoinChatButton () {
    TdApi.Supergroup supergroup = tdlib.chatToSupergroup(getChatId());
    if (supergroup != null && supergroup.joinByRequest && !TD.isAdmin(supergroup.status)) {
      showActionButton(supergroup.isChannel ? R.string.RequestJoinChannel : R.string.RequestJoinGroup, ACTION_JOIN_CHAT);
    } else {
      showActionButton(R.string.JoinChat, ACTION_JOIN_CHAT);
    }
  }

  public void showActionUnblockButton () {
    long userId = tdlib.chatUserId(chat);
    if (!tdlib.isRepliesChat(chat.id) && tdlib.isBotChat(chat)) {
      showActionButton(R.string.RestartBot, ACTION_BOT_START);
    } else {
      showActionButton(R.string.Unblock, ACTION_UNBAN_USER);
    }
  }

  public void showSecretChatAction (TdApi.SecretChat secretChat) {
    switch (secretChat.state.getConstructor()) {
      case TdApi.SecretChatStatePending.CONSTRUCTOR: {
        showActionButton(Lang.getString(R.string.AwaitingEncryption, tdlib.cache().userFirstName(secretChat.userId)), ACTION_EMPTY, false);
        break;
      }
      case TdApi.SecretChatStateClosed.CONSTRUCTOR: {
        showActionButton(Lang.getString(R.string.SecretChatCancelled), ACTION_EMPTY, false);
        break;
      }
    }
  }

  // NGgram: Material 3 Expressive chat action button (Join, Start, Restart, Unblock…): a full-width filled tonal
  // button on the composer's surface; a status that cannot be tapped sits in a field-coloured pill.
  private @Nullable com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable nggramActionShape;

  private void updateActionButton (CharSequence text, int mode, boolean isActive) {
    if (nggramActionShape != null && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      actionMode = mode;
      actionButton.setEnabled(isActive);
      final int colorId = isActive ? ColorId.fillingActiveContent : ColorId.textLight;
      actionButton.setTextColor(Theme.getColor(colorId));
      removeThemeListenerByTarget(actionButton);
      addThemeTextColorListener(actionButton, colorId);
      com.dpkydv.nggram.appearance.NggramM3Composer.setActionButtonActive(nggramActionShape, isActive);
      Views.setMediumText(actionButton, text);
      return;
    }
    actionMode = mode;
    actionButton.setEnabled(isActive);
    actionButton.setTextColor(isActive ? Theme.textLinkColor() : Theme.textAccentColor());
    removeThemeListenerByTarget(actionButton);
    addThemeTextColorListener(actionButton, isActive ? ColorId.textLink : ColorId.text);
    Views.setMediumText(actionButton, text);
  }

  public void showActionButton (CharSequence text, int mode, boolean isActive) {
    if (actionShowing) {
      hideSoftwareKeyboard();
      updateActionButton(text, mode, isActive);
      return;
    }

    boolean initialized;

    if (actionButtonWrap == null) {
      actionButtonWrap = new FrameLayoutFix(context());
      actionButtonWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(49f)));

      actionButton = new NoScrollTextView(context());
      actionButton.setId(R.id.btn_chatAction);
      actionButton.setOnClickListener(this);
      actionButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
      actionButton.setTypeface(Fonts.getRobotoMedium());
      actionButton.setPadding(Screen.dp(12f), 0, Screen.dp(12f), 0);
      // actionButton.setSingleLine(false);
      RippleSupport.setSimpleWhiteBackground(actionButton, this);
      actionButton.setEllipsize(TextUtils.TruncateAt.END);
      actionButton.setGravity(Gravity.CENTER);
      actionButton.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
      if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        nggramActionShape = com.dpkydv.nggram.appearance.NggramM3Composer.styleActionButton(actionButtonWrap, actionButton);
        addThemeInvalidateListener(actionButtonWrap);
        if (mode == ACTION_EVENT_LOG_SETTINGS) {
          ((FrameLayout.LayoutParams) actionButton.getLayoutParams()).rightMargin = Screen.dp(16f + 49f); // room for the help button
        }
      }

      actionButtonWrap.addView(actionButton);

      if (mode == ACTION_EVENT_LOG_SETTINGS) {
        ImageView imageView = new ImageView(context());
        imageView.setOnClickListener(this);
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        imageView.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_help_outline_24));
        imageView.setColorFilter(Theme.getColor(ColorId.textNeutral));
        addThemeFilterListener(imageView, ColorId.textNeutral);
        imageView.setLayoutParams(FrameLayoutFix.newParams(Screen.dp(49f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          // NGgram M3E: a standard icon button: onSurfaceVariant icon, 40dp state layer in a 48dp target, 8dp from the end
          imageView.setColorFilter(Theme.getColor(ColorId.icon));
          addThemeFilterListener(imageView, ColorId.icon);
          FrameLayout.LayoutParams helpParams = FrameLayoutFix.newParams(Screen.dp(48f), Screen.dp(48f), (Lang.rtl() ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL);
          if (Lang.rtl()) {
            helpParams.leftMargin = Screen.dp(8f);
          } else {
            helpParams.rightMargin = Screen.dp(8f);
          }
          imageView.setLayoutParams(helpParams);
          com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(imageView);
          imageView.setContentDescription(Lang.getString(R.string.Help));
        }
        imageView.setId(R.id.btn_help);
        actionButtonWrap.addView(imageView);
      }

      initialized = true;
    } else {
      initialized = false;
    }

    actionShowing = true;

    updateActionButton(text, mode, isActive);

    closeCommandsKeyboard(false);
    closeEmojiKeyboard();

    if (inputView != null) {
      inputView.setVisibility(View.GONE);
      inputView.setInput("", false, false);
    }

    hideAttachButtons();
    hideSendButton();
    hideEmojiButton();

    if (initialized) {
      bottomWrap.addView(actionButtonWrap, Math.min(bottomWrap.getChildCount(), 1));
    } else {
      actionButtonWrap.setVisibility(View.VISIBLE);
    }

    hideSoftwareKeyboard();
  }

  public void hideActionButton () {
    if (!actionShowing) {
      return;
    }

    actionButtonWrap.setVisibility(View.GONE);
    if (inputView != null) {
      inputView.setVisibility(View.VISIBLE);
      checkSendButton(false);
    }

    displayEmojiButton();

    actionShowing = false;
  }

  private void processChatAction () {
    switch (actionMode) {
      case ACTION_OPEN_SUPERGROUP: {
        if (chat != null && chat.lastMessage != null && chat.lastMessage.content.getConstructor() == TdApi.MessageChatUpgradeTo.CONSTRUCTOR) {
          TdApi.MessageChatUpgradeTo to = (TdApi.MessageChatUpgradeTo) chat.lastMessage.content;
          tdlib.ui().openSupergroupChat(this, to.supergroupId, null);
        }
        break;
      }
      case ACTION_DELETE_CHAT: {
        hideSoftwareKeyboard();
        tdlib.ui().showDeleteChatConfirm(this, getChatId());
        break;
      }
      case ACTION_BOT_START: {
        long chatId = getChatId();
        Runnable after = () -> {
          if (!isDestroyed() && getChatId() == chatId) {
            tdlib.sendBotStartMessage(tdlib.chatUserId(chatId), chat.id, botStartArgument);
            botStartArgument = null;
            hideActionButton();
          }
        };
        if (tdlib.chatFullyBlocked(chat.id)) {
          tdlib.unblockSender(tdlib.sender(chat.id), result -> {
            if (TD.isOk(result)) {
              tdlib.ui().postDelayed(after, 200);
            } else {
              tdlib.okHandler().onResult(result);
            }
          });
        } else {
          after.run();
        }
        break;
      }
      case ACTION_JOIN_CHAT: {
        tdlib.client().send(new TdApi.AddChatMember(chat.id, tdlib.myUserId(), 0), result -> {
          if (result.getConstructor() == TdApi.Error.CONSTRUCTOR) {
            runOnUiThreadOptional(() -> {
              if (isFocused()) {
                context
                  .tooltipManager()
                  .builder(actionButton)
                  .show(this, tdlib, R.drawable.baseline_error_24, TD.toErrorString(result));
              }
            });
          }
        });
        break;
      }
      case ACTION_UNBAN_USER: {
        tdlib.unblockSender(tdlib.sender(chat.id), tdlib.okHandler());
        break;
      }
      case ACTION_EMPTY:
      case ACTION_AWAITING_REPLY: {
        // Nothing to do
        break;
      }
      case ACTION_EVENT_LOG_SETTINGS: {
        openEventLogSettings();
        break;
      }
    }
  }

  // Scroll button

  public void setScrollToBottomVisible (boolean isVisible, boolean isReverse) {
    setScrollToBottomVisible(isVisible, isReverse, isFocused() || getParentOrSelf().isFocused());
  }

  private static final int ANIMATOR_SCROLL_TO_BOTTOM = 6;
  // NGgram: the floating buttons pop in on SPATIAL_FAST with Expressive design
  private final BoolAnimator scrollToBottomVisible = new BoolAnimator(ANIMATOR_SCROLL_TO_BOTTOM, this, com.dpkydv.nggram.appearance.NggramAppMotion.interp(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 180l));
  private final BoolAnimator scrollToBottomReverse = new BoolAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      if (scrollToBottomButton.nggramIsChatFab()) {
        scrollToBottomButton.setIconRotation(180f * factor, false); // NGgram: the arrow turns, the FAB and its badge stay
      } else {
        scrollToBottomButton.setRotation(180f * factor);
      }
    }
  }, AnimatorUtils.DECELERATE_INTERPOLATOR, 120l);

  public void setScrollToBottomVisible (boolean isVisible, boolean isReverse, boolean animated) {
    if (messagesHidden || inTextSizeMode() || inWallpaperMode()) { // NGgram: demo previews (Chat look, Message font size, wallpapers) rest at the bottom with no scroll button
      isVisible = false;
    }
    if (nggramPullEntering) { // NGgram: coming in by the pull move: the bar stays whole, the button comes when it ends
      nggramPullScrollVisible = isVisible;
      nggramPullScrollReverse = isReverse;
      nggramPullScrollPending = true;
      return;
    }
    nggramPullScrollPending = false; // NGgram: newer than the state held during the pull move
    if (scrollToBottomVisible.getValue() != isVisible) {
      // NGgram: pops in on SPATIAL_FAST, leaves on EFFECTS_DEFAULT clamped (no dip below its slot or negative collapse)
      nggramPopMotion(scrollToBottomVisible, isVisible);
    }
    scrollToBottomVisible.setValue(isVisible, animated);
    scrollToBottomReverse.setValue(isReverse, animated && scrollToBottomVisible.getFloatValue() > 0f);
    checkExtraPadding();
  }

  public void onFirstChatScroll () {

  }

  private void setUnreadCountBadge (int unreadCount, boolean isUpdate) {
    if (unreadCount != 0 && (inPreviewMode || isInForceTouchMode())) {
      return;
    }
    boolean animated = isUpdate && scrollToBottomVisible.getFloatValue() > 0f && isFocused();
    boolean isMuted = messageThread == null && !tdlib.chatNotificationsEnabled(getChatId());
    unreadCountView.setCounter(unreadCount, isMuted, animated);
    scrollToBottomButton.nggramSetBadge(unreadCount, isMuted, animated); // NGgram: the M3 badge of the FAB
  }

  private static final int ANIMATOR_MENTION_BUTTON = 7;
  private FactorAnimator mentionButtonAnimator;
  private boolean mentionButtonVisible;
  private float mentionButtonFactor = 1f;
  private int mentionCountBadge;

  private void setMentionButtonVisible (boolean visible, boolean animated) {
    if (this.mentionButtonVisible != visible) {
      this.mentionButtonVisible = visible;
      final float toFactor = visible ? 1f : 0f;
      if (animated) {
        if (mentionButtonAnimator == null) {
          mentionButtonAnimator = new FactorAnimator(ANIMATOR_MENTION_BUTTON, this, com.dpkydv.nggram.appearance.NggramAppMotion.interp(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 180l), this.mentionButtonFactor);
        }
        nggramPopMotion(mentionButtonAnimator, visible);
        mentionButtonAnimator.animateTo(toFactor);
      } else {
        if (mentionButtonAnimator != null) {
          mentionButtonAnimator.forceFactor(toFactor);
        }
        setMentionButtonFactor(toFactor);
      }
    }
  }

  private void setMentionCountBadge (int mentionCount) {
    if (mentionCount > 0 && (inPreviewMode || isInForceTouchMode() || areScheduledOnly())) {
      return;
    }
    if (mentionCountBadge != mentionCount) {
      mentionCountBadge = mentionCount;
      boolean visible = mentionCount > 0;
      boolean animate = isFocused();
      mentionCountView.setCounter(mentionCount, false, animate && mentionButtonFactor > 0f);
      mentionButton.nggramSetBadge(mentionCount, false, animate && mentionButtonFactor > 0f); // NGgram
      setMentionButtonVisible(visible, animate);
    }
  }

  private void setMentionButtonFactor (float factor) {
    if (this.mentionButtonFactor != factor) {
      this.mentionButtonFactor = factor;
      float range = MathUtils.clamp(factor);
      nggramSetFabAlpha(mentionButtonWrap, mentionButton, range); // NGgram: the M3 FAB fades itself
      nggramPopScale(mentionButtonWrap, factor);
      updateBottomBarStyle();
    }
  }

  /**
   * NGgram M3E: the floating chat buttons are M3 FABs (CircleButton draws the 48dp secondaryContainer container, a
   * 14dp-corner rounded square or the avatars' shape). Each is laid out at 56dp (8dp over the FAB, the touch target
   * with it) so its M3 badge fits on the container's corner; the wrap's 12dp margins (moved inside it for the shadow's
   * room) and the 4dp around the container put it 16dp from the screen edge and 16dp above the input bar (the M3 FAB
   * margins).
   * The counts move from Telegram X's counter views into those badges, and the wraps pop in and out from the FAB's
   * own centre. The search arrows' 56dp views get the margins that put their containers there too
   * (CircleCounterBadgeView.nggramFabMargin). Nothing with Expressive design off.
   */
  private void nggramSetupChatFabs () {
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return;
    }
    final int size = Screen.dp(CircleButton.NGGRAM_CHAT_FAB_DP + 8f);
    final CircleButton[] buttons = {mentionButton, scrollToBottomButton, reactionsButton};
    final View[] wraps = {mentionButtonWrap, scrollToBottomButtonWrap, reactionsButtonWrap};
    final View[] counters = {mentionCountView, unreadCountView, reactionsCountView};
    for (int i = 0; i < buttons.length; i++) {
      if (buttons[i] == null || !buttons[i].nggramIsChatFab()) {
        continue;
      }
      nggramPanelFaded[i] = wraps[i];
      buttons[i].setLayoutParams(FrameLayoutFix.newParams(size, size, Gravity.RIGHT | Gravity.BOTTOM));
      if (counters[i] != null) {
        counters[i].setVisibility(View.GONE);
      }
      if (wraps[i] != null) {
        wraps[i].setPivotX(Screen.dp(118f) - size / 2f);
        wraps[i].setPivotY(Screen.dp(74f) - size / 2f);
        // The FAB fades itself from now on (nggramSetFabAlpha): it takes over the wrap's current alpha
        buttons[i].setAlpha(buttons[i].getAlpha() * wraps[i].getAlpha());
        wraps[i].setAlpha(1f);
      }
      // The wrap's 12dp margins move inside it (the wrap grows to the screen edge and the input bar, the FAB stays
      // put), so the shadow has 16dp of room in the wrap: the content view clips each wrap to its bounds. The
      // pivots above are from the wrap's left and top, which stay where they were.
      buttons[i].nggramMakeShadowRoom();
    }
    for (CircleCounterBadgeView badge : new CircleCounterBadgeView[] {goToNextFoundMessageButtonBadge, goToPrevFoundMessageButtonBadge}) {
      if (badge != null && badge.getLayoutParams() instanceof RelativeLayout.LayoutParams) {
        RelativeLayout.LayoutParams badgeParams = (RelativeLayout.LayoutParams) badge.getLayoutParams();
        badgeParams.rightMargin = badgeParams.bottomMargin = CircleCounterBadgeView.nggramFabMargin();
        badge.setLayoutParams(badgeParams);
        badge.nggramMakeShadowRoom(); // the margins move inside it, to 16dp of room past the container
      }
    }
  }

  /**
   * NGgram M3E: a chat FAB fades itself, not its wrap. A wrap faded with alpha is drawn through a layer the size of
   * its own bounds; the FAB's own alpha fades its shadow with it (the shadow's room is inside the wrap either way,
   * CircleButton.nggramMakeShadowRoom). The wrap's alpha otherwise (Expressive design off).
   */
  private static void nggramSetFabAlpha (@NonNull View wrap, @Nullable CircleButton button, float alpha) {
    if (button != null && button.nggramIsChatFab()) {
      button.setAlpha(alpha);
    } else {
      wrap.setAlpha(alpha);
    }
  }

  /**
   * NGgram M3E: a chat FAB taller than the 48dp bar (the 56dp one of before) would stick out of the bar it collapses
   * from, and the bar's view is clipped to its bounds, so the button lost its top and bottom (the bell above the scroll
   * button in channels). The view gets the overflow as room above and below the bar as padding, and a negative bottom
   * margin keeps the bar where it was: none for the 48dp FAB (CircleButton.NGGRAM_CHAT_FAB_DP), which fits the bar as
   * Telegram X's circle does (ChatBottomBarView collapses to that size). 0 with Expressive design off.
   */
  private static int nggramBottomBarRoom () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? Screen.dp(Math.max(0f, (CircleButton.NGGRAM_CHAT_FAB_DP - 48f) / 2f)) : 0;
  }

  /** NGgram: the step between stacked floating buttons: Telegram X's 58dp, the M3 FAB and 12dp (60dp for the 48dp FAB). */
  private static int nggramFabPitch () {
    return com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? Screen.dp(CircleButton.NGGRAM_CHAT_FAB_DP + 12f) : Screen.dp(74f) - Screen.dp(16f);
  }

  /** NGgram: a floating chat button grows from .6 with the spring's overshoot (Expressive design, not with Reduce motion). */
  private static void nggramPopScale (@Nullable View view, float factor) {
    if (view == null || !com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return;
    }
    // Reduce motion: full size, so a button hidden (at .6) before the switch does not come back small.
    float scale = com.dpkydv.nggram.appearance.NggramMotion.reduce() ? 1f : .6f + .4f * Math.max(0f, factor);
    view.setScaleX(scale);
    view.setScaleY(scale);
  }

  /**
   * NGgram: a floating chat button pops in on SPATIAL_FAST (overshooting) and leaves on EFFECTS_DEFAULT clamped, so
   * hiding never takes its factor below 0. On EFFECTS_FAST it was gone in 75 ms, with the buttons over it down in its
   * place and the Join or Mute bar back at its full width in as little: cuts. Nothing with Expressive design off.
   */
  private static void nggramPopMotion (@Nullable FactorAnimator animator, boolean visible) {
    com.dpkydv.nggram.appearance.NggramAppMotion.use(animator, visible ? com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST : com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_DEFAULT, !visible);
  }

  private static void nggramPopMotion (@Nullable BoolAnimator animator, boolean visible) {
    com.dpkydv.nggram.appearance.NggramAppMotion.use(animator, visible ? com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST : com.dpkydv.nggram.appearance.NggramExpressive.EFFECTS_DEFAULT, !visible);
  }



  private static final int ANIMATOR_REACTION_BUTTON = 15;
  private FactorAnimator reactionButtonAnimator;
  private boolean reactionButtonVisible;
  private float reactionButtonFactor = 1f;
  private int reactionCountBadge;

  private void setReactionButtonVisible (boolean visible, boolean animated) {
    if (this.reactionButtonVisible != visible) {
      this.reactionButtonVisible = visible;
      final float toFactor = visible ? 1f : 0f;
      if (animated) {
        if (reactionButtonAnimator == null) {
          reactionButtonAnimator = new FactorAnimator(ANIMATOR_REACTION_BUTTON, this, com.dpkydv.nggram.appearance.NggramAppMotion.interp(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 180l), this.reactionButtonFactor);
        }
        nggramPopMotion(reactionButtonAnimator, visible);
        reactionButtonAnimator.animateTo(toFactor);
      } else {
        if (reactionButtonAnimator != null) {
          reactionButtonAnimator.forceFactor(toFactor);
        }
        setReactionButtonFactor(toFactor);
      }
    }
  }

  private void setReactionCountBadge (int reactionCount) {
    if (reactionCount > 0 && (inPreviewMode || isInForceTouchMode() || areScheduledOnly())) {
      return;
    }
    if (reactionCountBadge != reactionCount) {
      reactionCountBadge = reactionCount;
      boolean visible = reactionCount > 0;
      boolean animate = isFocused();
      reactionsCountView.setCounter(reactionCount, true, animate && reactionButtonFactor > 0f);
      reactionsButton.nggramSetBadge(reactionCount, true, animate && reactionButtonFactor > 0f); // NGgram
      setReactionButtonVisible(visible, animate);
    }
    if (reactionCount > 0) {
      reactionsButton.setUnreadReaction(tdlib.getSingleUnreadReaction(getChatId()));
    }
  }

  private void setReactionButtonFactor (float factor) {
    if (this.reactionButtonFactor != factor) {
      this.reactionButtonFactor = factor;
      float range = MathUtils.clamp(factor);
      nggramSetFabAlpha(reactionsButtonWrap, reactionsButton, range); // NGgram: the M3 FAB fades itself
      nggramPopScale(reactionsButtonWrap, factor);
      updateBottomBarStyle();
    }
  }



  // Etc

  public void startSwipe (View view) {
    messagesView.startSwipe(view);
  }

  // Reply utils

  public boolean highlightMessage (MessageId messageId, boolean isScheduled) {
    if (areScheduledOnly() == isScheduled) {
      highlightMessage(messageId);
      return true;
    }
    return false;
  }

  public void highlightMessage (MessageId messageId, @Nullable TdlibUi.UrlOpenParameters parameters) {
    if (parameters != null && parameters.messageId != null && parameters.messageId.getChatId() == messageId.getChatId()) {
      highlightMessage(messageId, parameters.messageId);
    } else {
      highlightMessage(messageId);
    }
  }

  public void highlightMessage (MessageId messageId) {
    if (inPreviewSearchMode()) {
      tdlib.ui().openMessage(this, getChatId(), messageId, null);
      return;
    }
    manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL, null, pagerScrollPosition == 0);
    showMessagesListIfNeeded();
  }

  public void highlightMessage (MessageId messageId, MessageId fromMessageId) {
    if (inOnlyFoundMode()) {
      manager.setHighlightMessageId(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL);
      onSetSearchFilteredShowMode(false);
      return;
    }
    long[] returnToMessageIds = manager.extendReturnToMessageIdStack(fromMessageId);
    highlightMessage(messageId, returnToMessageIds);
  }

  public void highlightMessage (MessageId messageId, long[] returnToMessageIds) {
    if (inPreviewSearchMode()) {
      tdlib.ui().openMessage(this, getChatId(), messageId, null);
      return;
    }
    manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL, returnToMessageIds, pagerScrollPosition == 0);
    showMessagesListIfNeeded();
  }

  public static class ReplyInfo {
    public final Tdlib tdlib;
    public final MessageWithProperties message;
    public final @Nullable TdApi.InputTextQuote quote;
    public final int checklistTaskId;
    public final String pollOptionId;
    public final long inChatId;
    public final @Nullable TdApi.MessageTopic inTopicId;

    public ReplyInfo (Tdlib tdlib, MessageWithProperties message, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId) {
      this(tdlib, message, quote, checklistTaskId, pollOptionId, 0, null);
    }

    public ReplyInfo (Tdlib tdlib, MessageWithProperties message, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId, long inChatId, @Nullable TdApi.MessageTopic inTopicId) {
      this.tdlib = tdlib;
      this.message = message;
      this.quote = quote;
      this.checklistTaskId = checklistTaskId;
      this.pollOptionId = pollOptionId;
      this.inChatId = inChatId;
      this.inTopicId = inTopicId;
    }

    public MessageId toMessageId () {
      return new MessageId(message.message);
    }

    public ReplyInfo withTopic (long inChatId, @Nullable TdApi.MessageTopic inTopicId) {
      if (inTopicId == null && inChatId == message.message.chatId) {
        inTopicId = message.message.topicId;
      }
      if (inTopicId != null && inTopicId.getConstructor() == TdApi.MessageTopicSavedMessages.CONSTRUCTOR) {
        inTopicId = null;
      }
      return new ReplyInfo(tdlib, message, quote, checklistTaskId, pollOptionId, inChatId, inTopicId);
    }

    @Override
    public boolean equals (@Nullable Object obj) {
      if (this == obj) return true;
      if (obj instanceof ReplyInfo) {
        ReplyInfo other = (ReplyInfo) obj;
        return Td.equalsTo(toInputMessageReply(), other.toInputMessageReply());
      }
      return false;
    }

    public long getDirectMessagesTopicId () {
      if (inTopicId != null && inTopicId.getConstructor() == TdApi.MessageTopicDirectMessages.CONSTRUCTOR) {
        return ((TdApi.MessageTopicDirectMessages) inTopicId).directMessagesChatTopicId;
      }
      return 0L;
    }

    public TdApi.InputMessageReplyTo toInputMessageReply () {
      if (inChatId != message.message.chatId || (inTopicId != null && !Td.equalsTo(inTopicId, message.message.topicId))) {
        return new TdApi.InputMessageReplyToExternalMessage(
          message.message.chatId,
          message.message.id,
          quote,
          checklistTaskId,
          pollOptionId
        );
      } else {
        return new TdApi.InputMessageReplyToMessage(
          message.message.id,
          quote,
          checklistTaskId,
          pollOptionId
        );
      }
    }
  }

  private ReplyInfo reply;
  private @Nullable ReplyBarView replyBarView;

  private CollapseListView topBar;
  private TopBarView actionView;
  private CollapseListView.Item actionItem;

  // NGgram: auto-translate

  private com.dpkydv.nggram.chats.NggramAutoTranslateBar nggramTranslateBar;
  private CollapseListView.Item nggramTranslateItem;
  /** Languages auto-translate translated from since the chat opened, for the bar. */
  private final java.util.Set<String> nggramTranslatedFrom = new java.util.HashSet<>();
  private final com.dpkydv.nggram.chats.NggramAutoTranslate.Listener nggramTranslateListener = (changedTdlib, changedChatId) -> {
    if ((changedTdlib == null || changedTdlib == tdlib) && (changedChatId == 0 || changedChatId == getChatId())) {
      nggramCheckAutoTranslate();
    }
  };

  private void nggramCheckAutoTranslate () {
    if (manager != null && manager.nggramCheckAutoTranslate()) {
      nggramTranslatedFrom.clear();
    }
    nggramUpdateTranslateBar();
  }

  private void nggramUpdateTranslateBar () {
    if (nggramTranslateBar == null || nggramTranslateItem == null || topBar == null || manager == null) {
      return;
    }
    boolean auto = manager.nggramAutoTranslate();
    if (auto || (nggramTranslateSuggest && !com.dpkydv.nggram.chats.NggramAutoTranslate.canSuggest(this, chat))) {
      nggramTranslateSuggest = false; // translating now, or no longer suggested (turned off in Settings, hidden elsewhere)
    }
    boolean visible = auto || nggramTranslateSuggest;
    if (auto) {
      nggramTranslateBar.setText(com.dpkydv.nggram.chats.NggramAutoTranslate.barText(nggramTranslatedFrom));
    } else {
      nggramTranslatedFrom.clear();
      if (nggramTranslateSuggest) {
        nggramTranslateBar.setText(Lang.getString(R.string.NggramTranslateSuggest, com.dpkydv.nggram.chats.NggramAutoTranslate.languageName(com.dpkydv.nggram.chats.NggramAutoTranslate.targetLanguage())));
      }
    }
    topBar.setItemVisible(nggramTranslateItem, visible, isFocused());
  }

  // NGgram: Telegram's "Translate this chat?": the same bar, shown once two incoming messages on screen are in another
  // language. A tap turns on Translate chat; the cross hides the suggestion in this chat.

  private boolean nggramTranslateSuggest;
  private int nggramSuggestForeign;
  private final java.util.Set<Long> nggramSuggestChecked = new java.util.HashSet<>();

  /** A message came on screen while the chat isn't translated. */
  public void nggramCheckTranslateSuggestion (TGMessage m) {
    if (nggramTranslateSuggest || chat == null || manager == null || manager.nggramAutoTranslate() || m.getChatId() != chat.id
      || nggramSuggestChecked.size() > 200 || !nggramSuggestChecked.add(m.getId()) || !com.dpkydv.nggram.chats.NggramAutoTranslate.canSuggest(this, chat)) {
      return;
    }
    final long chatId = chat.id;
    com.dpkydv.nggram.chats.NggramAutoTranslate.checkForeign(m, () -> {
      if (isDestroyed() || chat == null || chat.id != chatId || nggramTranslateSuggest || manager.nggramAutoTranslate()) {
        return;
      }
      if (++nggramSuggestForeign >= 2) {
        nggramTranslateSuggest = true;
        nggramUpdateTranslateBar();
      }
    });
  }

  /** A message was auto-translated from {@code fromLanguage}. */
  public void nggramOnAutoTranslated (@Nullable String fromLanguage) {
    if (!StringUtils.isEmpty(fromLanguage) && nggramTranslatedFrom.add(com.dpkydv.nggram.chats.NggramAutoTranslate.base(fromLanguage)) && nggramTranslateBar != null && manager.nggramAutoTranslate()) {
      nggramTranslateBar.setText(com.dpkydv.nggram.chats.NggramAutoTranslate.barText(nggramTranslatedFrom));
    }
  }

  /** Points an auto-translate error at the bar; false when the bar isn't shown. */
  public boolean nggramShowAutoTranslateError (String text) {
    if (nggramTranslateBar == null || manager == null || !manager.nggramAutoTranslate() || !isFocused() || nggramTranslateBar.getParent() == null) {
      return false;
    }
    context().tooltipManager().builder(nggramTranslateBar.anchor()).show(tdlib, text).hideDelayed(3500, java.util.concurrent.TimeUnit.MILLISECONDS);
    return true;
  }

  private void nggramStopAutoTranslate () {
    if (chat != null && nggramTranslateSuggest && manager != null && !manager.nggramAutoTranslate()) {
      // NGgram: the suggestion's cross
      com.dpkydv.nggram.chats.NggramAutoTranslate.hideSuggestion(tdlib, chat.id);
      nggramTranslateSuggest = false;
      nggramUpdateTranslateBar();
      UI.showToast(R.string.NggramTranslateSuggestHidden, Toast.LENGTH_SHORT);
      return;
    }
    if (chat != null) {
      com.dpkydv.nggram.chats.NggramAutoTranslate.setEnabled(tdlib, chat.id, false);
      // NGgram: this chat stops translating and its bar leaves right away, not only once the posted change notice
      // comes back (the notice then finds nothing left to change).
      nggramCheckAutoTranslate();
    }
  }

  private void nggramShowAutoTranslateOptions () {
    if (chat == null) {
      return;
    }
    if (nggramTranslateSuggest && manager != null && !manager.nggramAutoTranslate()) {
      // NGgram: the suggestion: translate the chat
      nggramTranslateSuggest = false;
      com.dpkydv.nggram.chats.NggramAutoTranslate.setEnabled(tdlib, chat.id, true);
      nggramCheckAutoTranslate();
      return;
    }
    showOptions(nggramTranslateBar != null ? com.dpkydv.nggram.chats.NggramAutoTranslate.barText(nggramTranslatedFrom) : null,
      new int[] {R.id.btn_nggramAutoTranslate, R.id.btn_nggramTrTarget},
      new String[] {Lang.getString(R.string.NggramStopTranslating), Lang.getString(R.string.NggramTrTarget)},
      new int[] {OptionColor.RED, OptionColor.NORMAL},
      new int[] {R.drawable.baseline_translate_off_24, R.drawable.baseline_translate_24},
      (itemView, id) -> {
        if (id == R.id.btn_nggramAutoTranslate) {
          nggramStopAutoTranslate();
        } else if (id == R.id.btn_nggramTrTarget) {
          if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) { // NGgram: the Compose page; classic without Expressive design
            navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.TRANSLATE_TARGET));
          } else {
            navigateTo(new com.dpkydv.nggram.chats.NggramTranslateTargetController(context, tdlib));
          }
        }
        return true;
      });
  }

  private CustomTextView toastAlertView;
  private CollapseListView.Item toastAlertItem;

  private PinnedMessagesBar pinnedMessagesBar;
  private CollapseListView.Item pinnedMessagesItem;

  private JoinRequestsView requestsView;
  private CollapseListView.Item requestsItem;

  public @Nullable ReplyInfo getCurrentReplyId () {
    if (reply != null) {
      return reply.withTopic(getMessageThreadChatId(), getMessageTopicId());
    }
    return null;
  }

  public long getMessageThreadChatId () {
    return messageThread != null ? messageThread.getChatId() : getChatId();
  }

  public @Nullable ReplyInfo obtainReplyTo () {
    if (reply != null) {
      ReplyInfo replyTo = getCurrentReplyId();
      closeReply(true, false);
      return replyTo;
    }
    return null;
  }

  public void removeReply (long chatId, long[] messageIds) {
    if (reply != null) {
      for (long msgId : messageIds) {
        if (reply.message.message.chatId == chatId && msgId == reply.message.message.id) {
          setReplyInfo(null, true);
          break;
        }
      }
    }
  }

  public void showReply (MessageWithProperties msg, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId, boolean byUser, boolean showKeyboard) {
    if (inPreviewMode || isInForceTouchMode()) {
      return;
    }
    if (msg == null || msg.message.id == 0) {
      setReplyInfo(null, true);
      return;
    }
    if (inSearchMode()) {
      // TODO prevent keyboard close
      closeSearchMode(null);
    } else if (inSelectMode()) {
      finishSelectMode(-1);
    }
    collapsePinnedMessagesBar(true);
    // TODO show keyboard properly
    if (reply == null || reply.message.message.id != msg.message.id || reply.message.message.chatId != msg.message.chatId || !Td.equalsTo(reply.quote, quote) || reply.checklistTaskId != checklistTaskId || !StringUtils.equalsOrBothEmpty(reply.pollOptionId, pollOptionId)) {
      setReplyInfo(new ReplyInfo(tdlib, msg, quote, checklistTaskId, pollOptionId), true);

      if (byUser) {
        inputView.setTextChangedSinceChatOpened(true);
        saveDraft();
      }
    }
    if (showKeyboard) {
      Keyboard.show(inputView);
    }
  }

  private void updateReplyBarVisibility (boolean animated) {
    if (replyBarView == null) {
      return;
    }
    boolean shouldBeVisible = true;
    if (showingLinkPreview()) {
      replyBarView.showWebPage(findTargetContext(), findTargetContext().findSelectedUrlIndex());
    } else if (isEditingMessage()) {
      replyBarView.setEditingMessage(new MessageWithProperties(editContext.message, editContext.messageProperties), editContext.localPickedFile);
    } else if (reply != null) {
      replyBarView.setReplyTo(reply.message, reply.quote);
    } else {
      shouldBeVisible = false;
    }
    final float toFactor = shouldBeVisible ? 1f : 0f;
    if (animated && replyBarVisible.getFloatValue() != toFactor) {
      setForceHw(true); // Resets back in onFactorChangeFinished
    }
    replyBarVisible.setValue(shouldBeVisible, animated);
  }

  @Override
  public void onDismissReplyBar (ReplyBarView view) {
    if (showingLinkPreview()) {
      closeLinkPreview();
    } else if (isEditingMessage()) {
      closeEdit(false);
    } else {
      closeReply(true, true);
    }
  }

  /**
   * NGgram, as Telegram: the reply's options, from the reply bar's icon or a tap on it: show the message, quote a part of
   * it (the quote sheet, while the message is loaded here), reply in another chat, do not reply.
   */
  @Override
  public void nggramOnReplyOptions (ReplyBarView view, TdApi.Message message, View anchor) {
    final TGMessage loaded = message.chatId == getChatId() && manager != null && manager.getAdapter() != null ? manager.getAdapter().findMessageById(message.id) : null;
    final boolean canQuote = loaded != null && com.dpkydv.nggram.chats.NggramQuote.canQuote(loaded);
    final java.util.List<Runnable> actions = new ArrayList<>();
    final java.util.List<com.dpkydv.nggram.appearance.NggramR5Chat.MenuEntry> entries = new ArrayList<>();
    final IntList ids = new IntList(4), icons = new IntList(4), colors = new IntList(4);
    final StringList strings = new StringList(4);
    final Runnable show = () -> onMessageHighlightRequested(view, message, null);
    final Runnable quote = () -> {
      if (!loaded.isDestroyed()) {
        com.dpkydv.nggram.chats.NggramQuote.open(this, loaded);
      }
    };
    final Runnable elsewhere = () -> {
      closeReply(true, true); // it goes to the other chat
      com.dpkydv.nggram.chats.NggramReplyElsewhere.start(this, message);
    };
    final Runnable cancel = () -> closeReply(true, true);
    final int[][] rows = {
      {R.string.ShowInChat, R.drawable.baseline_visibility_24, 1},
      {R.string.NggramReplySelectQuote, com.dpkydv.nggram.chats.NggramTextSelection.ICON, canQuote ? 1 : 0},
      {R.string.NggramReplyElsewhere, R.drawable.baseline_reply_24, !isSecretChat() ? 1 : 0},
      {R.string.NggramReplyCancel, R.drawable.baseline_delete_24, 1}
    };
    final Runnable[] runs = {show, quote, elsewhere, cancel};
    for (int i = 0; i < rows.length; i++) {
      if (rows[i][2] == 0) {
        continue;
      }
      final Runnable run = runs[i];
      final boolean destructive = run == cancel;
      com.dpkydv.nggram.appearance.NggramR5Chat.MenuEntry entry = new com.dpkydv.nggram.appearance.NggramR5Chat.MenuEntry(0, Lang.getString(rows[i][0]), rows[i][1], run);
      if (destructive) {
        entry.destructive().dividerAbove();
      }
      entries.add(entry);
      actions.add(run);
      ids.append(actions.size()); // 1-based: an option id of 0 is no id
      strings.append(rows[i][0]);
      icons.append(rows[i][1]);
      colors.append(destructive ? OptionColor.RED : OptionColor.NORMAL);
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      com.dpkydv.nggram.appearance.NggramR5Chat.showMenu(anchor, getThemeListeners(), entries);
    } else {
      showOptions(Lang.getString(R.string.NggramReplyOptions), ids.get(), strings.get(), colors.get(), icons.get(), (itemView, id) -> {
        if (id >= 1 && id <= actions.size()) {
          actions.get(id - 1).run();
        }
        return true;
      });
    }
  }

  private MediaToReplacePickerManager mediaPickerManager;

  @Override
  public void onMessageMediaReplaceRequested (ReplyBarView view, TdApi.Message message) {
    if (mediaPickerManager == null) {
      mediaPickerManager = new MediaToReplacePickerManager(this);
    }
    mediaPickerManager.openMediaView(this::setMessageMediaEdited, getChatId(), null, false, this, message);
  }

  @Override
  public void onMessageMediaEditRequested (ReplyBarView view, TdApi.Message message) {
    if (editContext != null && editContext.localPickedFile != null && editContext.localPickedFile.imageGalleryFile != null) {
      onMessageMediaEditRequestedImpl(editContext.localPickedFile.imageGalleryFile);
    } else {
      U.toGalleryFile(message, this::onMessageMediaEditRequestedImpl);
    }
  }

  private void onMessageMediaEditRequestedImpl (ImageGalleryFile imageGalleryFile) {
    if (imageGalleryFile == null || isDestroyed()) {
      return;
    }
    if (inputView != null) {
      imageGalleryFile.setCaption(inputView.getOutputText(false));
    }

    final MediaStack stack = new MediaStack(context, tdlib);
    stack.set(new MediaItem(context, tdlib, imageGalleryFile));

    MediaViewController controller = new MediaViewController(context, tdlib);
    controller.setArguments(
      MediaViewController.Args.fromGallery(this, null, new MediaSelectDelegate() {
            @Override
            public boolean isMediaItemSelected (int index, MediaItem item) {
              return false;
            }

            @Override
            public void setMediaItemSelected (int index, MediaItem item, boolean isSelected) {

            }

            @Override
            public int getSelectedMediaCount () {
              return 0;
            }

            @Override
            public long getOutputChatId () {
              return MessagesController.this.getOutputChatId();
            }

            @Override
            public boolean canDisableMarkdown () {
              return false;
            }

            @Override
            public ArrayList<ImageFile> getSelectedMediaItems (boolean copy) {
              return null;
            }
          },
          new MediaSpoilerSendDelegate() {
            @Override
            public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCationAboveMedia, boolean hasSpoiler) {
              if (isDestroyed()) {
                return false;
              }
              // FIXME: hasSpoiler, showCationAboveMedia
              // NGgram: what the viewer sends (a photo editor's cut-out sends a file baked of it in its place)
              final ImageGalleryFile nggramFile = images != null && !images.isEmpty() && images.get(0) instanceof ImageGalleryFile ? (ImageGalleryFile) images.get(0) : imageGalleryFile;
              setMessageMediaEdited(new MediaToReplacePickerManager.LocalPickedFile(nggramFile));
              return true;
            }
          },
          stack, areScheduledOnly())
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_MULTI_SELECTION_MEDIA)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_SET_DESTRUCTION_TIMER)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_SEND_BUTTON_HAPTIC_MENU)
        .setSendButtonIcon(R.drawable.baseline_check_circle_24)
        .setReceiverChatId(getChatId()));
    controller.open();
  }

  private void setMessageMediaEdited (MediaToReplacePickerManager.LocalPickedFile file) {
    editContext.localPickedFile = file;
    if (inputView != null && file.imageGalleryFile != null) {
      TdApi.FormattedText formattedText = file.imageGalleryFile.getCaption(true, false);
      if (!Td.isEmpty(formattedText)) {
        CharSequence text = TD.toCharSequence(formattedText);
        inputView.setText(text);
        inputView.setSelection(text.length());
      }
    }

    updateReplyBarVisibility(true);
  }

  private TooltipOverlayView.TooltipInfo anotherChatHint;

  @Override
  public void onMessageHighlightRequested (ReplyBarView view, TdApi.Message message, @Nullable TdApi.InputTextQuote quote) {
    if (message.chatId == getChatId()) {
      highlightMessage(new MessageId(message.chatId, message.id));
    } else {
      if (anotherChatHint != null && anotherChatHint.isVisible()) {
        tdlib.ui().openMessage(this, message.chatId, new MessageId(message.chatId, message.id), new TdlibUi.UrlOpenParameters().controller(this));
        return;
      }
      anotherChatHint = context()
        .tooltipManager()
        .builder(view)
        .show(this, tdlib, R.drawable.baseline_info_24, Lang.getString(R.string.AnotherChatReplyHint))
        .hideDelayed();
    }
  }

  private void forceDraftReply (final TdApi.InputMessageReplyTo replyTo) {
    final long currentChatId = chat.id;
    final long replyToChatId, replyToMessageId;
    final TdApi.InputTextQuote replyToQuote;
    final int replyToChecklistTaskId;
    final String replyToPollOptionId;
    switch (replyTo.getConstructor()) {
      case TdApi.InputMessageReplyToMessage.CONSTRUCTOR: {
        TdApi.InputMessageReplyToMessage replyToMessage = (TdApi.InputMessageReplyToMessage) replyTo;
        replyToChatId = currentChatId;
        replyToMessageId = replyToMessage.messageId;
        replyToQuote = replyToMessage.quote;
        replyToChecklistTaskId = replyToMessage.checklistTaskId;
        replyToPollOptionId = replyToMessage.pollOptionId;
        break;
      }
      case TdApi.InputMessageReplyToExternalMessage.CONSTRUCTOR: {
        TdApi.InputMessageReplyToExternalMessage replyToExternalMessage = (TdApi.InputMessageReplyToExternalMessage) replyTo;
        replyToChatId = replyToExternalMessage.chatId;
        replyToMessageId = replyToExternalMessage.messageId;
        replyToQuote = replyToExternalMessage.quote;
        replyToChecklistTaskId = replyToExternalMessage.checklistTaskId;
        replyToPollOptionId = replyToExternalMessage.pollOptionId;
        break;
      }
      case TdApi.InputMessageReplyToStory.CONSTRUCTOR: // Unreachable.
      case TdApi.InputMessageReplyToEphemeralMessage.CONSTRUCTOR: // Unreachable
        return;
      default:
        Td.assertInputMessageReplyTo_a271ad89();
        throw Td.unsupported(replyTo);
    }
    if (replyToChatId == currentChatId) {
      TGMessage foundMessage = manager.getAdapter().findMessageById(replyToMessageId);
      if (foundMessage != null) {
        foundMessage.getMessageWithProperties(msg -> runOnUiThreadOptional(() -> {
          forceReply(msg, replyToQuote, replyToChecklistTaskId, replyToPollOptionId);
        }));
        return;
      }
    }
    tdlib.send(new TdApi.GetMessage(replyToChatId, replyToMessageId), (foundReplyMessage, error) -> {
      if (foundReplyMessage != null) {
        runOnUiThreadOptional(() -> {
          if (chat != null && chat.id == currentChatId) {
            TdApi.DraftMessage draftMessage = getDraftMessage();
            TdApi.InputMessageReplyTo currentReplyTo = draftMessage != null ? draftMessage.replyTo : null;
            if (Td.equalsTo(replyTo, currentReplyTo)) {
              tdlib.getMessageProperties(foundReplyMessage, properties -> runOnUiThreadOptional(() -> {
                if (properties != null) {
                  forceReply(
                    new MessageWithProperties(foundReplyMessage, properties),
                    replyToQuote,
                    replyToChecklistTaskId,
                    replyToPollOptionId
                  );
                }
              }));
            }
          }
        });
      }
    });
  }

  public void forceReply (MessageWithProperties message, @Nullable TdApi.InputTextQuote quote, int checklistTaskId, String pollOptionId) {
    if (message == null || chat == null || inPreviewMode || isInForceTouchMode()) {
      clearReply();
      return;
    }

    if (quote != null) {
      // NGgram: a draft's quote, for the message as it is now.
      quote = com.dpkydv.nggram.chats.NggramQuote.check(quote, message.message.content);
    }
    setReplyInfo(new ReplyInfo(tdlib, message, quote, checklistTaskId, pollOptionId), false);
  }

  /** NGgram: a quote the user picked, which bot keyboards don't replace. */
  public boolean nggramHasQuoteReply () {
    return reply != null && reply.quote != null;
  }

  private void setReplyInfo (ReplyInfo replyInfo, boolean animated) {
    boolean replyRequired = this.isReplyRequired();
    this.reply = replyInfo;
    updateReplyBarVisibility(animated);
    if (this.isReplyRequired() != replyRequired) {
      updateBottomBar(true);
    }
  }

  private void clearReply () {
    draftContext.reset();
    setReplyInfo(null, false);
    updateReplyBarVisibility(false);
  }

  public void closeReply (final boolean byUser, boolean animated) {
    tdlib.uiExecute(() -> {
      if (reply != null) {
        setReplyInfo(null, animated);
        if (byUser) {
          inputView.setTextChangedSinceChatOpened(true);
          saveDraft();
        }
      }
    });
  }

  private boolean forceHw;
  private int originalLayerType1, originalLayerType2, originalLayerType3;

  private void setForceHw (boolean forceHw) {
    if (!Views.HARDWARE_LAYER_ENABLED)
      return;
    if (this.forceHw != forceHw) {
      this.forceHw = forceHw;
      if (forceHw) {
        originalLayerType1 = messagesView.getLayerType();
        if (originalLayerType1 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(messagesView, View.LAYER_TYPE_HARDWARE);
        }
        if (replyBarView != null) {
          originalLayerType2 = replyBarView.getLayerType();
          if (originalLayerType2 != View.LAYER_TYPE_HARDWARE) {
            Views.setLayerType(replyBarView, View.LAYER_TYPE_HARDWARE);
          }
        }
        originalLayerType3 = bottomShadowView.getLayerType();
        if (originalLayerType3 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(bottomShadowView, View.LAYER_TYPE_HARDWARE);
        }
      } else {
        if (originalLayerType1 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(messagesView, originalLayerType1);
        }
        if (originalLayerType2 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(replyBarView, originalLayerType2);
        }
        if (originalLayerType3 != View.LAYER_TYPE_HARDWARE) {
          Views.setLayerType(bottomShadowView, originalLayerType3);
        }
      }
    }
  }

  private static final boolean ANIMATE_REPLY_BAR = false;

  private final BoolAnimator replyBarVisible = new BoolAnimator(0, new FactorAnimator.Target() {
    @Override
    public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
      if (ANIMATE_REPLY_BAR && replyBarView != null) {
        replyBarView.setAnimationsDisabled(factor == 0f);
      }
      updateReplyView();
    }

    @Override
    public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
      if (finalFactor == 1f || finalFactor == 0f) {
        setForceHw(false);
      }
      if (finalFactor == 0f) {
        replyBarView.reset();
      }
    }
  }, com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, 200L)); // NGgram: SPATIAL_DEFAULT with Expressive design

  private float getReplyOffset () {
    if (replyBarView == null) {
      return 0;
    }
    return replyBarVisible.getFloatValue() * (1f - getSearchTransformFactor()) * (float) (replyBarView.getLayoutParams().height);
  }

  private float getButtonsOffset () {
    return getReplyOffset() + getAttachedFilesOffset() + nggramUndoBarOffset() /* NGgram: the Undo send bar */ + nggramBottomOverlayRoom /* NGgram: the chat export's bar */ + getSearchControlsOffset() + getKeyboardOffset() + (bottomWrap.getVisibility() == View.VISIBLE ? 0 : nggramBarInsetWithoutIme() /* NGgram M3E: above the gap */) - nggramImeOffset /* NGgram: riding on the keyboard */ - nggramSearchRowSlide /* NGgram: the emoji search's row */;
  }

  // NGgram: Undo send. The bar of waiting messages sits right above the reply bar (and below the files to send and the
  // inline results, which take their place from getInputOffset); the message list and the buttons over it move up with
  // it, as they do for the reply bar.

  private @Nullable com.dpkydv.nggram.chats.NggramUndoSendBar nggramUndoBar;
  /** "Send now" from the long-press menu of Send: this one send skips the wait. */
  private boolean nggramUndoBypass;

  // NGgram: creating checklists (Telegram Premium): not in channels or secret chats, only with Premium

  public boolean nggramCanSendChecklist () {
    return chat != null && tdlib.hasPremium() && !ChatId.isSecret(chat.id) && !tdlib.isChannel(chat.id) && !isEditingMessage();
  }

  public void nggramComposeChecklist () {
    final tgx.td.client.TdlibOptions options = tdlib.options();
    final int maxTasks = Math.max(1, options.checklistTaskCountMax), titleMax = Math.max(1, options.checklistTitleLengthMax), taskMax = Math.max(1, options.checklistTaskTextLengthMax);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      com.dpkydv.nggram.compose.NggramR5ChatPickers.showChecklistComposer(context, maxTasks, titleMax, taskMax, (title, tasks, othersCanAdd, othersCanMark) -> {
        final TdApi.InputMessageChecklist content = com.dpkydv.nggram.chats.NggramChecklistController.newChecklist(title, tasks, othersCanAdd, othersCanMark);
        pickDateOrProceed(Td.newSendOptions(getInputSuggestedPostInfo(getCurrentReplyId()), false), (sendOptions, disableMarkdown) ->
          send(content, true, sendOptions, null)
        );
      });
      return;
    }
    final com.dpkydv.nggram.chats.NggramChecklistController c = new com.dpkydv.nggram.chats.NggramChecklistController(context, tdlib);
    c.setArguments(new com.dpkydv.nggram.chats.NggramChecklistController.Args(chat.id, getMessageTopicId(getCurrentReplyId()), getInputSuggestedPostInfo(getCurrentReplyId()), maxTasks, titleMax, taskMax, new com.dpkydv.nggram.chats.NggramChecklistController.Callback() {
      @Override
      public boolean areScheduledOnly () {
        return MessagesController.this.areScheduledOnly();
      }

      @Override
      public boolean onSendChecklist (long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.InputMessageChecklist checklist, TdApi.MessageSendOptions sendOptions, RunnableData<TdApi.Message> after) {
        if (getChatId() == chatId && matchesTopic(topicId)) { // as onSendPoll
          send(checklist, true, sendOptions, after);
          return true;
        }
        return false;
      }
    }));
    navigateTo(c);
  }

  /** The tray's documents and music wait and their requests are being made: slow mode was checked before they did. */
  private boolean nggramHoldingFiles;
  /** The prompt before a prefill replaces the draft is open: nothing goes back into the message box meanwhile. */
  private boolean nggramPrefillPromptOpen;

  /** The bar lifts what is above the message box only while that box shows (not under search or a Join button). */
  private float nggramUndoBarOffset () {
    if (bottomWrap == null || bottomWrap.getVisibility() != View.VISIBLE) {
      return 0f;
    }
    return ((nggramUndoBar != null ? nggramUndoBar.visibleHeight() : 0f) + (nggramPictures != null ? nggramPictures.visibleHeight() : 0f)) * (1f - getSearchTransformFactor());
  }

  // NGgram: the photos and videos of the message that is being written (com.dpkydv.nggram.chats.NggramPicturesBar): a strip
  // right above the reply bar, under the Undo send bar. They are sent as one message with the text and the reply.

  private @Nullable com.dpkydv.nggram.chats.NggramPicturesBar nggramPictures;
  /** The next pictures sent take what they were written with along: the text of the message box, the strip. */
  private @Nullable TdApi.FormattedText nggramMovedText;
  private boolean nggramMovesPictures;

  /** The message in the box has pictures. While another message is edited they wait. */
  public boolean nggramHasPictures () {
    return nggramPictures != null && !nggramPictures.isEmpty() && !isEditingMessage();
  }

  private com.dpkydv.nggram.chats.NggramPicturesBar nggramObtainPictures () {
    if (nggramPictures == null) {
      nggramPictures = new com.dpkydv.nggram.chats.NggramPicturesBar(context(), this);
      final RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, nggramPictures.barHeight());
      params.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
      final RelativeLayout.LayoutParams messagesParams = (RelativeLayout.LayoutParams) messagesView.getLayoutParams();
      params.leftMargin = messagesParams.leftMargin;
      params.rightMargin = messagesParams.rightMargin;
      nggramPictures.setLayoutParams(params);
      contentView.addView(nggramPictures, Math.max(0, contentView.indexOfChild(replyBarView))); // under the reply bar, over the Undo send bar
    }
    if (!nggramPictures.isOpen()) {
      nggramPictures.open(getMessageThreadChatId(), getMessageTopicId(), areScheduled);
    }
    return nggramPictures;
  }

  /** In front again: this chat, opened once more above itself, may have sent its pictures there, or got new ones. */
  private void nggramCheckPictures () {
    if (chat == null || inputView == null || contentView == null || replyBarView == null || messagesView == null || inPreviewMode || isInForceTouchMode()) {
      return;
    }
    if (nggramPictures != null && nggramPictures.isOpen() ? nggramPictures.sync() : com.dpkydv.nggram.chats.NggramPicturesBar.isWaiting(tdlib, getMessageThreadChatId(), getMessageTopicId(), areScheduled)) {
      nggramObtainPictures();
      checkAttachedFiles(false);
    }
  }

  /** Another chat: the pictures that wait in its message box are back, the old chat's stay with it. */
  private void nggramLoadPictures () {
    if (nggramPictures != null) {
      nggramPictures.reset();
    }
    nggramMovedText = null;
    nggramMovesPictures = false;
    if (chat == null || inputView == null || contentView == null || replyBarView == null || messagesView == null || inPreviewMode || isInForceTouchMode()) {
      return;
    }
    if (com.dpkydv.nggram.chats.NggramPicturesBar.isWaiting(tdlib, getMessageThreadChatId(), getMessageTopicId(), areScheduled)) {
      if (nggramPictures != null) {
        nggramPictures.open(getMessageThreadChatId(), getMessageTopicId(), areScheduled);
      } else {
        nggramObtainPictures();
      }
    }
    checkAttachedFiles(false);
  }

  /** The strip changed by itself (one was taken out). */
  public void nggramOnPicturesChanged () {
    checkAttachedFiles(true);
  }

  /** The text that would go along with pictures picked now; null: there is none, or it can't be a caption. */
  @Nullable
  public TdApi.FormattedText nggramCaptionFromBox () {
    if (inputView == null || isDestroyed() || isEditingMessage() || hasAttachedFiles() || nggramHasPictures() || inputView.getText().length() == 0 || (sendButton != null && sendButton.inInlineMode())) {
      return null;
    }
    final TdApi.FormattedText text = Td.trim(inputView.getOutputText(false));
    return Td.isEmpty(text) || text.text.codePointCount(0, text.text.length()) > tdlib.maxCaptionLength() ? null : text;
  }

  /**
   * Adds {@code files} to the message in the box (the attach menu's Add to message). {@code text}: what the caption field held;
   * {@code wasBox}: it began as the box's own text, so it takes its place, else it goes after it.
   */
  public void nggramAddPictures (java.util.List<ImageGalleryFile> files, boolean asAlbum, boolean spoiler, @Nullable TdApi.FormattedText text, boolean wasBox) {
    if (files.isEmpty() || isDestroyed() || chat == null || inputView == null || isEditingMessage()) {
      return;
    }
    nggramObtainPictures().add(files, asAlbum, spoiler);
    final TdApi.FormattedText now = Td.trim(inputView.getOutputText(false));
    final TdApi.FormattedText then;
    if (wasBox) {
      then = text;
    } else if (Td.isEmpty(text)) {
      then = now;
    } else {
      then = Td.isEmpty(now) ? text : Td.concat(now, new TdApi.FormattedText("\n", new TdApi.TextEntity[0]), text);
    }
    if (Td.isEmpty(then) ? !Td.isEmpty(now) : !Td.equalsTo(now, then)) {
      inputView.setInput(Td.isEmpty(then) ? "" : TD.toCharSequence(then), true, true);
    }
    checkAttachedFiles(true);
  }

  /** The strip's +. */
  public void nggramAddMorePictures () {
    openMediaView(false, false, true);
  }

  /** A tap on a picture of the strip: the photo editor. The first one shares its caption with the message box. */
  public void nggramOpenPicture (ImageGalleryFile file, boolean isFirst) {
    if (nggramPictures == null || inputView == null || isDestroyed()) {
      return;
    }
    final com.dpkydv.nggram.chats.NggramPicturesBar pictures = nggramPictures;
    nggramReturnCaption();
    final TdApi.FormattedText box = Td.trim(inputView.getOutputText(false));
    if (isFirst && Td.isEmpty(Td.trim(file.getCaption(false, false))) && (Td.isEmpty(box) || box.text.codePointCount(0, box.text.length()) <= tdlib.maxCaptionLength())) {
      pictures.lendCaption(file, box); // else it has a caption of its own, or the text is too long for the editor's field
    }
    final MediaStack stack = new MediaStack(context, tdlib);
    stack.set(new MediaItem(context, tdlib, file));
    final org.thunderdog.challegram.mediaview.MediaViewThumbLocation location = new org.thunderdog.challegram.mediaview.MediaViewThumbLocation();
    final MediaViewController controller = new MediaViewController(context, tdlib);
    controller.setArguments(
      MediaViewController.Args.fromGallery(this, new org.thunderdog.challegram.mediaview.MediaViewDelegate() {
            @Override
            public org.thunderdog.challegram.mediaview.MediaViewThumbLocation getTargetLocation (int indexInStack, MediaItem item) {
              final View tile = pictures.findTile(file);
              if (tile == null || !tile.isShown()) {
                return null;
              }
              final int[] at = Views.getLocationInWindow(tile);
              final int left = at[0], top = at[1];
              location.set(left, top, left + tile.getWidth(), top + tile.getHeight());
              final float corner = com.dpkydv.nggram.chats.NggramPicturesBar.tileCorner();
              location.setRoundings(corner, corner, corner, corner);
              return location;
            }

            @Override
            public void setMediaItemVisible (int index, MediaItem item, boolean isVisible) {
              final View tile = pictures.findTile(file);
              if (tile != null) {
                tile.setAlpha(isVisible ? 1f : 0f);
                tile.invalidate();
              }
            }
          }, new MediaSelectDelegate() {
            @Override
            public boolean isMediaItemSelected (int index, MediaItem item) {
              return false;
            }

            @Override
            public void setMediaItemSelected (int index, MediaItem item, boolean isSelected) { }

            @Override
            public int getSelectedMediaCount () {
              return 0;
            }

            @Override
            public long getOutputChatId () {
              return MessagesController.this.getOutputChatId();
            }

            @Override
            public boolean canDisableMarkdown () {
              return false;
            }

            @Override
            public ArrayList<ImageFile> getSelectedMediaItems (boolean copy) {
              return null;
            }
          },
          new MediaSpoilerSendDelegate() {
            {
              onHideMediaStateChanged(pictures.hasSpoiler());
            }

            @Override
            public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
              if (isDestroyed()) {
                return false;
              }
              final ImageGalleryFile edited = images != null && !images.isEmpty() && images.get(0) instanceof ImageGalleryFile ? (ImageGalleryFile) images.get(0) : file;
              pictures.setSpoiler(hasSpoiler);
              pictures.replace(file, edited);
              nggramReturnCaption();
              return true;
            }
          },
          stack, false)
        .setFlag(MediaViewController.Args.FLAG_NGGRAM_INTO_MESSAGE)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_MULTI_SELECTION_MEDIA)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_SET_DESTRUCTION_TIMER)
        .setFlag(MediaViewController.Args.FLAG_DISALLOW_SEND_BUTTON_HAPTIC_MENU)
        .setSendButtonIcon(R.drawable.baseline_check_circle_24)
        .setReceiverChatId(getChatId()));
    controller.addDestroyListener(this::nggramReturnCaption); // however it was left: what was written there is in the message box
    controller.open();
  }

  /** The text is the message box's alone again, as the photo editor left it. */
  private void nggramReturnCaption () {
    final TdApi.FormattedText text = nggramPictures != null ? nggramPictures.returnCaption() : null;
    if (text != null && inputView != null && !isDestroyed() && !isEditingMessage()) {
      inputView.setInput(Td.isEmpty(text) ? "" : TD.toCharSequence(text), true, true);
    }
  }

  /** Send with pictures in the strip: one message (an album) with the text under it. */
  private void nggramSendPictures (@Nullable TdApi.MessageSendOptions sendOptions, boolean applyMarkdown) {
    if (nggramPictures == null || nggramPictures.isEmpty() || inputView == null || isSendingText) {
      return;
    }
    nggramReturnCaption();
    final ImageGalleryFile[] files = nggramPictures.files();
    boolean photos = false, videos = false;
    for (ImageGalleryFile file : files) {
      if (file.isVideo()) {
        videos = true;
      } else {
        photos = true;
      }
    }
    final View anchor = sendButton != null ? sendButton : inputView;
    if (showPhotoVideoRestriction(anchor, photos, videos) || showSlowModeRestriction(anchor, sendOptions)) {
      return;
    }
    final TdApi.FormattedText text = Td.trim(inputView.getOutputText(false)); // its Markdown is read with the caption's
    final TdApi.FormattedText own = Td.trim(files[0].getCaption(false, false));
    final TdApi.FormattedText caption = Td.isEmpty(text) ? own : Td.isEmpty(own) || Td.equalsTo(own, text) ? text : Td.concat(text, new TdApi.FormattedText("\n", new TdApi.TextEntity[0]), own);
    if (!Td.isEmpty(caption)) {
      final int over = caption.text.codePointCount(0, caption.text.length()) - tdlib.maxCaptionLength();
      if (over > 0) {
        showBottomHint(Lang.pluralBold(R.string.EditMessageCaptionTooLong, over), true);
        return;
      }
      nggramPictures.lendCaption(files[0], caption); // only on its way out: a choice that comes now (a cut-out's) can be cancelled
    }
    nggramMovedText = text;
    nggramMovesPictures = true;
    sendPhotosAndVideosCompressed(files, nggramPictures.asAlbum(), sendOptions != null ? sendOptions : Td.newSendOptions(), !applyMarkdown, false, false, nggramPictures.hasSpoiler());
  }

  /** The attach menu's caption began as the box's text: it goes from the box when the pictures go. */
  public void nggramMoveCaption (@Nullable TdApi.FormattedText boxText) {
    nggramMovedText = boxText;
    nggramMovesPictures = false;
  }

  /** The pictures are on their way: what they took along leaves the message box. */
  private void nggramOnPicturesSent (@Nullable TdApi.FormattedText text, boolean pictures) {
    if (pictures && nggramPictures != null) {
      nggramPictures.clear();
    }
    if (inputView == null || isEditingMessage()) {
      return;
    }
    if (!Td.isEmpty(text) && Td.equalsTo(Td.trim(inputView.getOutputText(false)), text)) {
      obtainLinkPreviewOptions(true);
      inputView.setInput("", false, true);
      inputView.setTextChangedSinceChatOpened(true);
      saveDraft();
    }
    if (pictures) {
      checkAttachedFiles(true);
    }
  }

  /** The bar keeps the message list's side margins (the topic tabs along the side). */
  // NGgram: with a forum's tabs along the side, the tabs are a full-height column (Material 3 navigation rail) and the
  // composer, its reply block, the join or closed-topic bar and the search controls sit beside it, as the messages do.

  // In a narrow window (the cover screen) they float instead, as Telegram X's floating look does: a card rounded at every
  // corner on the chat's background, a gap from the edge, the app bar and the composer, and the composer keeps its full
  // width, so nothing runs under the composer or cuts the column off. Folding or unfolding switches (onConfigurationChanged).

  private static final float NGGRAM_RAIL_FLOAT_GAP_DP = 8f;
  /** Windows this wide or wider (an unfolded foldable, a tablet) get the full-height column. */
  private static final int NGGRAM_RAIL_FULL_HEIGHT_MIN_DP = 600;

  private boolean nggramRailFullHeight () {
    return nggramTabsOnSide && com.dpkydv.nggram.layout.NggramTwoPane.windowWidth(context) >= NGGRAM_RAIL_FULL_HEIGHT_MIN_DP;
  }

  private boolean nggramRailFloating () {
    return nggramTabsOnSide && !nggramRailFullHeight();
  }

  private int nggramRailInset () {
    return nggramRailFullHeight() ? com.dpkydv.nggram.topics.ForumTabsView.getSideWidth() : 0;
  }

  /** The bottom inset last given to this chat (navigation bar or keyboard): the full-height column's last tabs clear it. */
  private int nggramLastBottomInset;
  /** How the side tabs are laid out now: 0 not along the side, 1 the full-height column, 2 the floating card. */
  private int nggramRailMode;

  private void nggramApplyRailLayout () {
    if (messagesView == null || nggramSideTabs == null) {
      return;
    }
    final boolean rtl = Lang.rtl();
    final int side = com.dpkydv.nggram.topics.ForumTabsView.getSideWidth();
    final boolean full = nggramRailFullHeight(), floating = nggramRailFloating();
    final int mode = full ? 1 : floating ? 2 : 0;
    if (mode == nggramRailMode) {
      return; // laid out for this already (it's asked on every tabs update)
    }
    nggramRailMode = mode;
    final int gap = Screen.dp(NGGRAM_RAIL_FLOAT_GAP_DP);

    // The messages start past the column (or the card and its gap)
    final int messagesMargin = full ? side : floating ? side + gap : 0;
    RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) messagesView.getLayoutParams();
    if ((rtl ? params.rightMargin : params.leftMargin) != messagesMargin) {
      if (rtl) {
        params.rightMargin = messagesMargin;
      } else {
        params.leftMargin = messagesMargin;
      }
      messagesView.setLayoutParams(params);
    }

    // The container's corners: at the column's edge beside the full-height column, at the screen's edge under the card
    if (nggramCornersView != null) {
      final int cornersMargin = full ? side : 0;
      RelativeLayout.LayoutParams cornersParams = (RelativeLayout.LayoutParams) nggramCornersView.getLayoutParams();
      final int left = rtl ? 0 : cornersMargin, right = rtl ? cornersMargin : 0;
      if (cornersParams.leftMargin != left || cornersParams.rightMargin != right) {
        cornersParams.leftMargin = left;
        cornersParams.rightMargin = right;
        nggramCornersView.setLayoutParams(cornersParams);
      }
    }

    // The column: down to the bottom, or a card above the composer
    RelativeLayout.LayoutParams sideParams = (RelativeLayout.LayoutParams) nggramSideTabs.getLayoutParams();
    if (full) {
      sideParams.removeRule(RelativeLayout.ABOVE);
      sideParams.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
    } else {
      sideParams.removeRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
      sideParams.addRule(RelativeLayout.ABOVE, R.id.msg_bottom);
    }
    sideParams.bottomMargin = floating ? gap : 0;
    if (rtl) {
      sideParams.rightMargin = floating ? gap : 0;
    } else {
      sideParams.leftMargin = floating ? gap : 0;
    }
    nggramSideTabs.setLayoutParams(sideParams);
    nggramSideTabs.nggramSetFloating(floating);
    nggramSideTabs.nggramSetBottomInset(full ? nggramLastBottomInset : 0);
    nggramSideTabs.nggramSetBottomCut(floating ? Math.round(getReplyOffset() + getAttachedFilesOffset() + nggramUndoBarOffset()) : 0);

    // The composer and everything along the bottom sit beside the full-height column
    final int inset = nggramRailInset();
    for (View v : new View[] {bottomSpace, bottomWrap, replyBarView, bottomShadowView, bottomBar, searchControlsLayout, emojiButton, messageSenderButton}) {
      nggramSetStartInset(v, inset);
    }
    // The quick result sits above the composer, over the messages: beside the floating card too
    nggramSetStartInset(nggramQuickResult, messagesMargin);
  }

  /** Moves {@code view}'s start edge by the column's width (its own margin kept: the inset applied is kept in a tag). */
  private static void nggramSetStartInset (@Nullable View view, int inset) {
    if (view == null || !(view.getLayoutParams() instanceof ViewGroup.MarginLayoutParams)) {
      return;
    }
    final Object tag = view.getTag(R.id.nggram_tag_rail_inset);
    final int applied = tag instanceof Integer ? (Integer) tag : 0;
    if (applied == inset) {
      return;
    }
    final ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
    if (Lang.rtl()) {
      params.rightMargin += inset - applied;
    } else {
      params.leftMargin += inset - applied;
    }
    view.setTag(R.id.nggram_tag_rail_inset, inset);
    view.setLayoutParams(params);
  }

  private void nggramSyncUndoBarMargins () {
    if (messagesView == null) {
      return;
    }
    RelativeLayout.LayoutParams messagesParams = (RelativeLayout.LayoutParams) messagesView.getLayoutParams();
    for (View bar : new View[] {nggramUndoBar, nggramPictures}) {
      if (bar == null) {
        continue;
      }
      RelativeLayout.LayoutParams barParams = (RelativeLayout.LayoutParams) bar.getLayoutParams();
      if (barParams.leftMargin != messagesParams.leftMargin || barParams.rightMargin != messagesParams.rightMargin) {
        barParams.leftMargin = messagesParams.leftMargin;
        barParams.rightMargin = messagesParams.rightMargin;
        bar.setLayoutParams(barParams);
      }
    }
  }

  /** The bar moved (it animates in or out): everything placed above the message box follows. */
  public void nggramOnUndoBarMoved () {
    if (messagesView != null && bottomShadowView != null) {
      updateReplyView();
    }
  }

  /** The reply bar is on its way in or out: an Undo of a reply brings it back in the frame the Undo send bar leaves. */
  public boolean nggramReplyBarMoving () {
    return replyBarVisible.isAnimating();
  }

  /** An edit started or ended: Undo is dimmed while the message box edits another message. */
  private void nggramRefreshUndoBar () {
    if (nggramUndoBar != null) {
      nggramUndoBar.refresh();
    }
  }

  /** Rebinds the bar to what waits in this message box; {@code handoff}: the message was just sent and its bubble came in. */
  @UiThread
  public void nggramOnUndoSendChanged (boolean handoff) {
    if (isDestroyed() || contentView == null || replyBarView == null || messagesView == null) {
      return;
    }
    nggramSyncUndoBubbles(); // the faded bubbles in the chat follow too
    if (nggramUndoBar == null) {
      if (!com.dpkydv.nggram.chats.NggramUndoSend.hasShownItems(this)) {
        return;
      }
      nggramUndoBar = new com.dpkydv.nggram.chats.NggramUndoSendBar(context(), this);
      RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, nggramUndoBar.barHeight());
      params.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
      // Beside the topic tabs along the side, as the list is: they draw over it
      RelativeLayout.LayoutParams messagesParams = (RelativeLayout.LayoutParams) messagesView.getLayoutParams();
      params.leftMargin = messagesParams.leftMargin;
      params.rightMargin = messagesParams.rightMargin;
      nggramUndoBar.setLayoutParams(params);
      // Under the reply bar (and the message box and the list): while it slides, the reply bar covers its lower part.
      int index = contentView.indexOfChild(nggramPictures != null ? nggramPictures : replyBarView);
      contentView.addView(nggramUndoBar, Math.max(0, index));
      updateReplyView();
    }
    nggramUndoBar.update(handoff, isFocused());
  }

  // NGgram: Undo send. Waiting messages also show in the chat as faded bubbles under the newest message
  // (com.dpkydv.nggram.chats.NggramUndoSendBubbles): drawn by a layer under the list, in room an item decoration keeps,
  // never items of the list.

  private @Nullable com.dpkydv.nggram.chats.NggramUndoSendBubbles nggramUndoBubbles;

  /** What waits in this message box changed (or TDLib's preview of it came): its faded bubbles follow. */
  @UiThread
  public void nggramSyncUndoBubbles () {
    if (isDestroyed() || contentView == null || messagesView == null) {
      return;
    }
    if (messagesView.isComputingLayout()) {
      messagesView.post(this::nggramSyncUndoBubbles); // the list's decorations can't change in its own layout pass
      return;
    }
    if (nggramUndoBubbles == null) {
      if (!com.dpkydv.nggram.chats.NggramUndoSend.hasBubbles(this)) {
        return;
      }
      nggramUndoBubbles = new com.dpkydv.nggram.chats.NggramUndoSendBubbles(context(), this, manager, messagesView);
      // Right under the list: it draws the date and the scroll thumb over them, and takes every touch
      contentView.addView(nggramUndoBubbles.getLayer(), Math.max(0, contentView.indexOfChild(messagesView)));
    }
    nggramUndoBubbles.sync();
  }

  /** MessagesManager: a live message is about to join the bottom of the list (it may take a faded bubble's place). */
  public void nggramUndoBubblesBeforeNewMessage (TGMessage message) {
    if (nggramUndoBubbles != null) {
      nggramUndoBubbles.beforeNewMessage(message);
    }
  }

  /** MessagesManager: a live message joined the bottom of the list, or the list's newest messages were deleted or replaced. */
  public void nggramUndoBubblesAfterNewMessage () {
    if (nggramUndoBubbles != null) {
      nggramUndoBubbles.afterNewMessage();
    }
  }

  /**
   * Undo send for the documents and music of the tray (send's files branch): true when they wait, or when slow mode lets
   * nothing go now (a hint says why, the tray stays). The requests are made as always; the message box and the tray
   * clear as after a send.
   */
  private boolean nggramHoldFiles (ArrayList<InlineResult<?>> selectedItems, ArrayList<MediaBottomFilesController.MusicEntry> musicEntries,
                                  ArrayList<String> files, @Nullable TdApi.FormattedText caption, TdApi.MessageSendOptions sendOptions) {
    if (com.dpkydv.nggram.NggramSettings.instance().undoSendSeconds() <= 0 || !nggramUndoSendEligible() || (sendOptions != null && sendOptions.schedulingState != null)) {
      return false;
    }
    if (com.dpkydv.nggram.chats.NggramUndoSend.blockedBySlowMode(this)) {
      showBottomHint(Lang.getString(R.string.NggramUndoSendSlowMode), true);
      return true;
    }
    if (showSlowModeRestriction(sendButton != null ? sendButton : inputView, sendOptions)) {
      return true;
    }
    // In the order the requests carry them: the documents (sendFiles), then the music (getSendMusicFunctions).
    final ArrayList<InlineResult<?>> ordered = new ArrayList<>(selectedItems.size());
    final ArrayList<String> names = new ArrayList<>(selectedItems.size());
    for (InlineResult<?> result : selectedItems) {
      if (result.getType() == InlineResult.TYPE_DOCUMENT) {
        ordered.add(result);
        names.add(new java.io.File(StringUtils.isEmpty(result.getId()) ? "" : result.getId()).getName());
      }
    }
    for (InlineResult<?> result : selectedItems) {
      if (result.getType() == InlineResult.TYPE_AUDIO) {
        ordered.add(result);
        MediaBottomFilesController.MusicEntry entry = (MediaBottomFilesController.MusicEntry) ((InlineResultCommon) result).getTag();
        names.add(entry != null && !StringUtils.isEmpty(entry.getPath()) ? new java.io.File(entry.getPath()).getName() : "");
      }
    }
    final ReplyInfo replyTo = getCurrentReplyId();
    // The options as sendFiles completes them (the chat's silent mode), for the bar; the requests get their own.
    final TdApi.MessageSendOptions shownOptions = Td.newSendOptions(sendOptions, null, obtainSilentMode());
    final Object hold = com.dpkydv.nggram.chats.NggramUndoSend.beginFiles(this, shownOptions, caption, replyTo, ordered, names.toArray(new String[0]));
    if (hold == null) {
      return false;
    }
    // Slow mode was checked above: asked again now, it would see this item waiting and refuse them all.
    nggramHoldingFiles = true;
    try {
      final List<TdApi.Function<?>> musicFunctions = getSendMusicFunctions(sendButton, musicEntries, true, !musicEntries.isEmpty(), caption, sendOptions);
      final boolean musicRefused = musicFunctions == null && !musicEntries.isEmpty();
      sendFiles(sendButton, files, true, true, !musicEntries.isEmpty() && !files.isEmpty() ? null : caption, sendOptions, filesFunctions -> {
        ArrayList<TdApi.Function<?>> ready = new ArrayList<>();
        if (filesFunctions != null) {
          ready.addAll(filesFunctions);
        }
        if (musicFunctions != null) {
          ready.addAll(musicFunctions);
        }
        // A restriction Telegram X showed refused some of them: all go back to the tray (nothing is half sent).
        boolean refused = musicRefused || (filesFunctions == null && !files.isEmpty());
        com.dpkydv.nggram.chats.NggramUndoSend.filesReady(hold, refused ? null : ready);
      });
    } finally {
      nggramHoldingFiles = false;
    }
    // After the requests took the reply. Their answer is always posted, so files given back land in a cleared box.
    clearInputAfterSend(true, true, replyTo, true);
    return true;
  }

  /** What can wait: a chat's own message box, not a preview, the Recent actions log or the Scheduled messages. */
  public boolean nggramUndoSendEligible () {
    return chat != null && inputView != null && !inPreviewMode && !isInForceTouchMode() && !isEventLog() && !areScheduled && !isDestroyed();
  }

  /** The message box holds what Send would make wait: documents or music to send, or text (no edit, no dice). */
  public boolean nggramComposerWouldWait () {
    if (inputView == null || isEditingMessage()) {
      return false;
    }
    if (nggramHasPictures()) {
      return false; // pictures go at once, as from the attach menu
    }
    if (hasAttachedFiles()) {
      return true;
    }
    if (inputView.getText().length() == 0) {
      return false;
    }
    TdApi.FormattedText text = inputView.getOutputText(true);
    return !Td.isEmpty(text) && !tdlib.shouldSendAsDice(text);
  }

  /** A waiting message goes out: the draft is cleared, as after a send, unless the message box holds something new. */
  public boolean nggramComposerEmptyFor (long chatId, long draftChatId, @Nullable TdApi.MessageTopic topic) {
    return !isDestroyed() && inputView != null && !isEditingMessage() && getChatId() == chatId && getMessageThreadChatId() == draftChatId &&
      Td.equalsTo(getMessageTopicId(), topic) && inputView.getText().length() == 0;
  }

  /** This message box is open on that chat and topic (whether or not it can take anything back right now). */
  public boolean nggramShowsChat (long chatId, long draftChatId, @Nullable TdApi.MessageTopic draftTopic) {
    return !isDestroyed() && inputView != null && chat != null && !inPreviewMode && !isInForceTouchMode() && !areScheduled &&
      getChatId() == chatId && getMessageThreadChatId() == draftChatId && Td.equalsTo(getMessageTopicId(), draftTopic);
  }

  /**
   * Undo, or a send that failed: {@code text} goes back into this message box before what it holds (a new line between),
   * {@code files} before the files to send it has, with the reply when the message box has none. False (nothing changed)
   * unless this is the message box of that chat and topic and it can take it now: in sight with the app in front (text
   * put into a hidden box is lost when that box closes without a save), not editing, not in the middle of its own send
   * (which clears the box when it is done), and no prefill prompt open (which would replace it).
   */
  @UiThread
  public boolean nggramRestoreUnsent (long chatId, long draftChatId, @Nullable TdApi.MessageTopic draftTopic, @Nullable TdApi.FormattedText text,
                                     @Nullable ReplyInfo replyInfo, @Nullable TdApi.InputMessageReplyTo replyTo, boolean showKeyboard,
                                     @Nullable List<InlineResult<?>> files) {
    if (!nggramShowsChat(chatId, draftChatId, draftTopic) || isEditingMessage() || !canWriteMessages() || isSendingText) {
      return false;
    }
    if (!isFocused() || context().getActivityState() != UI.State.RESUMED || promptDraftPrefillOnFocus || nggramPrefillPromptOpen) {
      return false;
    }
    if (files != null && !files.isEmpty() && inSearchMode()) {
      return false; // the tray floats over the window: not while in-chat search hides the message box
    }
    if (files != null && !files.isEmpty()) {
      // The files to send come back into the tray, before the ones it holds; the text becomes their caption.
      ArrayList<InlineResult<?>> merged = new ArrayList<>(files);
      if (hasAttachedFiles()) {
        ArrayList<InlineResult<?>> current = attachedFiles.getCurrentItems();
        if (current != null) {
          for (InlineResult<?> result : current) {
            if (!merged.contains(result)) {
              merged.add(result);
            }
          }
        }
      }
      setFilesToAttach(merged, false);
    }
    if (!Td.isEmpty(text)) {
      TdApi.FormattedText current = inputView.getOutputText(false);
      TdApi.FormattedText merged = Td.isEmpty(current) ? text : Td.concat(text, new TdApi.FormattedText("\n", new TdApi.TextEntity[0]), current);
      if (merged == null) {
        merged = text;
      }
      // Not as typing: no "typing…" goes to the chat for text the user didn't type now. Marked as changed, so the
      // draft is saved when the chat closes.
      inputView.setInput(TD.toCharSequence(merged), true, false);
      inputView.setTextChangedSinceChatOpened(true);
    }
    if (getCurrentReplyId() == null) {
      if (replyInfo != null) {
        showReply(replyInfo.message, replyInfo.quote, replyInfo.checklistTaskId, replyInfo.pollOptionId, false, false);
      } else if (replyTo != null) {
        nggramRestoreReplyTo(replyTo);
      }
    }
    if (showKeyboard) {
      inputView.requestFocus();
      Keyboard.show(inputView);
    }
    return true;
  }

  /** The reply of a message that comes back after a restart: only its id is known. */
  private void nggramRestoreReplyTo (TdApi.InputMessageReplyTo replyTo) {
    final long currentChatId = getChatId();
    final long replyChatId, replyMessageId;
    final TdApi.InputTextQuote quote;
    final int checklistTaskId;
    final String pollOptionId;
    if (replyTo instanceof TdApi.InputMessageReplyToMessage) {
      TdApi.InputMessageReplyToMessage r = (TdApi.InputMessageReplyToMessage) replyTo;
      replyChatId = currentChatId;
      replyMessageId = r.messageId;
      quote = r.quote;
      checklistTaskId = r.checklistTaskId;
      pollOptionId = r.pollOptionId;
    } else if (replyTo instanceof TdApi.InputMessageReplyToExternalMessage) {
      TdApi.InputMessageReplyToExternalMessage r = (TdApi.InputMessageReplyToExternalMessage) replyTo;
      replyChatId = r.chatId;
      replyMessageId = r.messageId;
      quote = r.quote;
      checklistTaskId = r.checklistTaskId;
      pollOptionId = r.pollOptionId;
    } else {
      return;
    }
    tdlib.send(new TdApi.GetMessage(replyChatId, replyMessageId), (message, error) -> {
      if (message == null) {
        return;
      }
      tdlib.getMessageProperties(message, properties -> runOnUiThreadOptional(() -> {
        if (properties != null && getChatId() == currentChatId && getCurrentReplyId() == null && !isEditingMessage()) {
          showReply(new MessageWithProperties(message, properties), quote, checklistTaskId, pollOptionId, false, false);
        }
      }));
    });
  }

  /** A hint at the Send button while this chat is in front; false when it isn't (the caller shows a toast instead). */
  public boolean nggramShowUndoSendHint (CharSequence text, boolean isError) {
    if (isDestroyed() || !isFocused() || sendButton == null || context().getActivityState() != UI.State.RESUMED) {
      return false;
    }
    showBottomHint(text, isError);
    return true;
  }

  private float getMentionButtonY () {
    int moveY = nggramFabPitch(); // NGgram: Telegram X's Screen.dp(74f) - Screen.dp(16f) with Expressive design off
    float y = -getButtonsOffset() - moveY * scrollToBottomVisible.getFloatValue();
    if (isInForceTouchMode()) {
      y += -Screen.dp(16f) + Screen.dp(4f);
    }
    return y;
  }

  private float getReactionButtonY () {
    int scrollToBottomOffset = nggramFabPitch(); // NGgram: Screen.dp(74f) - Screen.dp(16f) with Expressive design off
    int mentionButtonOffset = nggramFabPitch();

    float y = -getButtonsOffset();
    y -= scrollToBottomOffset * scrollToBottomVisible.getFloatValue();
    y -= mentionButtonOffset * mentionButtonFactor;

    if (isInForceTouchMode()) {
      y += -Screen.dp(16f) + Screen.dp(4f);
    }

    return y;
  }

  /** NGgram: the wraps of the scroll, mention and reaction buttons that fade themselves (nggramSetupChatFabs). */
  private final View[] nggramPanelFaded = new View[3];

  private void checkScrollButtonOffsets () {
    if (isInForceTouchMode()) {
      return;
    }
    float offsetY = -getButtonsOffset();
    if (scrollToBottomButtonWrap != null) {
      scrollToBottomButtonWrap.setTranslationY(offsetY);
    }
    if (nggramQuickResult != null) {
      // NGgram: above the reply preview, the files to send and the Undo send bar, riding on the keyboard with the box
      nggramQuickResult.setTranslationY(offsetY);
    }
    if (mentionButtonWrap != null) {
      mentionButtonWrap.setTranslationY(getMentionButtonY());
    }
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: the panel pulled up over the chat leaves no messages above the message box: the buttons fade out with them
      // instead of ending up on the pinned message (each fades itself in and out, its wrap is free for this)
      final float panel = 1f - MathUtils.clamp(getKeyboardOffset() / Screen.dp(80f));
      for (View wrap : nggramPanelFaded) {
        if (wrap != null && wrap.getAlpha() != panel) {
          wrap.setAlpha(panel);
        }
      }
    }

    if (reactionsButtonWrap != null) {
      reactionsButtonWrap.setTranslationY(getReactionButtonY());
    }
    if (goToPrevFoundMessageButtonBadge != null) {
      goToPrevFoundMessageButtonBadge.setTranslationY(offsetY);
    }
    if (goToNextFoundMessageButtonBadge != null) {
      goToNextFoundMessageButtonBadge.setTranslationY(offsetY - (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? nggramFabPitch() : Screen.dp(74 - 16)));
    }
    if (nggramSelectionToolbar != null) {
      boolean overBottomBar = bottomBar != null && bottomBar.getVisibility() == View.VISIBLE && bottomWrap.getVisibility() != View.VISIBLE;
      nggramSelectionToolbar.setTranslationY(offsetY - (overBottomBar ? Screen.dp(48f) : 0));
      nggramUpdateSelectionToolbarX();
    }
    updateBottomBarStyle();
  }

  private float nggramFieldReplyY;

  private void updateReplyView () {
    float y = -getReplyOffset();
    float offset = -getAttachedFilesOffset();
    final float keyboardOffset = -getKeyboardOffset();
    final float nggramUndoOffset = -nggramUndoBarOffset() + nggramImeOffset + nggramSearchRowSlide; // NGgram: the Undo send bar; the chat riding on the keyboard; the emoji search's row coming or going
    messagesView.setTranslationY(y + offset + keyboardOffset + nggramUndoOffset);
    bottomShadowView.setTranslationY(y + offset + keyboardOffset + nggramUndoOffset);
    if (replyBarView != null) {
      replyBarView.setTranslationY(y + keyboardOffset + nggramImeOffset + nggramSearchRowSlide);
      nggramSyncReplyBarAlpha(); // NGgram: Frosted bars
    }
    if (nggramSideTabs != null) {
      // NGgram: the floating topic tabs end above the reply preview, attached files and the Undo send bar (the reply's X stays reachable)
      nggramSideTabs.nggramSetBottomCut(nggramRailFloating() ? Math.max(0, Math.round(-(y + offset + nggramUndoOffset))) : 0);
    }
    if (nggramUndoBar != null || nggramPictures != null) {
      // Hidden with the message box (in-chat search, a Join button instead of the box): out of sight and out of reach
      final float barVisibility = bottomWrap.getVisibility() == View.VISIBLE ? 1f - getSearchTransformFactor() : 0f;
      if (nggramUndoBar != null) {
        nggramUndoBar.applyPosition(y + keyboardOffset + nggramUndoOffset, barVisibility);
      }
      if (nggramPictures != null) {
        nggramPictures.applyPosition(y + keyboardOffset + nggramUndoOffset + (nggramUndoBar != null ? nggramUndoBar.visibleHeight() * barVisibility : 0f), barVisibility);
      }
    }
    if (inputView != null && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && (nggramImeOffset == 0f || nggramFieldReplyY != y)) {
      inputView.invalidate(); // NGgram: the field's top corners follow the reply block; a step of the keyboard only moves the field
    }
    nggramFieldReplyY = y;
    nggramUpdateSnackbarRoom(); // NGgram: the reply bar or the Undo send bar came or went
    checkScrollButtonOffsets();
    if (nggramImeOffset != 0f || nggramSearchRowAnimator != null || nggramIsPanelMoving()) {
      nggramOnBarsMoved(); // NGgram: a step of the keyboard only moves things: the visible messages are checked once it rests
    } else {
      onMessagesFrameChanged();
    }
  }

  // Edit utils

  public boolean isEditingMessage () {
    return editContext != null;
  }

  public boolean hasEditedChanges () {
    if (isEditingMessage()) {
      TdApi.FormattedText newText = inputView != null ? inputView.getOutputText(true) : null;
      TdApi.LinkPreviewOptions newOptions = inputView != null ? editContext.takeOutputLinkPreviewOptions(false) : null;

      //noinspection SwitchIntDef
      switch (editContext.message.content.getConstructor()) {
        case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
          TdApi.FormattedText oldText = Td.textOrCaption(editContext.message.content);
          if (!Td.equalsTo(oldText, newText) || !Td.equalsTo(null, newOptions)) {
            return true;
          }
          break;
        }
        case TdApi.MessageText.CONSTRUCTOR: {
          TdApi.MessageText oldMessageText = (TdApi.MessageText) editContext.message.content;
          TdApi.LinkPreviewOptions oldLinkPreviewOptions = oldMessageText.linkPreviewOptions;
          newOptions = com.dpkydv.nggram.chats.NggramLinkFixer.applyToEdit(editContext.message.chatId, oldMessageText, newText, newOptions, tdlib.maxMessageTextLength()); // NGgram: link preview fixer
          if (!Td.equalsTo(oldMessageText.text, newText) || !Td.equalsTo(oldLinkPreviewOptions, newOptions)) {
            return true;
          }
          break;
        }
        case TdApi.MessageRichMessage.CONSTRUCTOR: {
          TdApi.MessageRichMessage oldMessageRich = (TdApi.MessageRichMessage) editContext.message.content;
          // TODO rich message changes
          return true;
        }
        case TdApi.MessagePhoto.CONSTRUCTOR:
        case TdApi.MessageVideo.CONSTRUCTOR:
        case TdApi.MessageAudio.CONSTRUCTOR:
        case TdApi.MessageVoiceNote.CONSTRUCTOR:
        case TdApi.MessageDocument.CONSTRUCTOR:
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          TdApi.FormattedText oldText = Td.textOrCaption(editContext.message.content);
          return !Td.equalsTo(oldText, newText);
        }
        default: {
          Td.assertMessageContent_e4738066();
          break;
        }
      }
    }

    return false;
  }

  public boolean isEditingCaption () {
    return editContext != null && editContext.isMediaCaption();
  }

  public static class MessageInputContext {
    private final MessagesController context;
    private final Tdlib tdlib;
    private final TdApi.Message message;
    private final TdApi.MessageProperties messageProperties;
    private @NonNull FoundUrls foundUrls;
    private MediaToReplacePickerManager.LocalPickedFile localPickedFile;

    private FoundUrls dismissedFoundUrls;

    private final TdApi.LinkPreviewOptions linkPreviewOptions;

    MessageInputContext (MessagesController context, Tdlib tdlib, @Nullable TdApi.Message existingMessage, @Nullable TdApi.MessageProperties existingMessageProperties) {
      this.context = context;
      this.tdlib = tdlib;
      this.foundUrls = FoundUrls.emptyResult();
      this.message = existingMessage;
      this.messageProperties = existingMessageProperties;
      if (existingMessage != null && Td.isText(existingMessage.content)) {
        TdApi.MessageText messageText = (TdApi.MessageText) existingMessage.content;
        linkPreviewOptions = Td.copyOf(messageText.linkPreviewOptions);
        if (linkPreviewOptions.isDisabled) {
          dismissedFoundUrls = foundUrls = new FoundUrls(messageText);
        }
      } else {
        linkPreviewOptions = new TdApi.LinkPreviewOptions();
      }
    }

    public TdApi.Message getExistingMessage () {
      return message;
    }

    public boolean isMediaCaption () {
      return message != null && !Td.isText(message.content);
    }

    public @NonNull FoundUrls getFoundUrls () {
      return foundUrls;
    }

    public boolean setLinkPreviewUrl (@NonNull String url) {
      if (url.equals(this.linkPreviewOptions.url)) {
        return false;
      }
      if (StringUtils.isEmpty(this.linkPreviewOptions.url) && !foundUrls.isEmpty() && url.equals(foundUrls.urls[0])) {
        return false;
      }
      this.linkPreviewOptions.url = url;
      return true;
    }

    private final Map<String, LinkPreview> linkPreviews = new HashMap<>();

    public @Nullable LinkPreview getSelectedLinkPreview () {
      if (linkPreviewOptions.isDisabled) {
        return null;
      }
      int index = findSelectedUrlIndex();
      if (index == -1)
        return null;
      String url = foundUrls.urls[index];
      return getLinkPreview(url);
    }

    public @NonNull LinkPreview getLinkPreview (String url) {
      LinkPreview linkPreview = linkPreviews.get(url);
      if (linkPreview == null) {
        linkPreview = new LinkPreview(tdlib, url, message);
        linkPreview.nggramFetchUrl = com.dpkydv.nggram.chats.NggramLinkFixer.composerPreviewUrl(context.getChatId(), url); // NGgram: the composer previews the mirror that will be sent
        linkPreview.addLoadCallback(loadedLinkPreview -> {
          if (loadedLinkPreview.isNotFound()) {
            context.updateReplyBarVisibility(true);
          }
        });
        linkPreviews.put(url, linkPreview);
      }
      return linkPreview;
    }

    public int findSelectedUrlIndex () {
      if (foundUrls.isEmpty()) {
        return -1;
      } else if (StringUtils.isEmpty(linkPreviewOptions.url)) {
        return 0;
      } else {
        int index = foundUrls.indexOfUrl(linkPreviewOptions.url);
        if (index != -1) {
          return index;
        }
        return 0;
      }
    }

    public TdApi.LinkPreviewOptions takeOutputLinkPreviewOptions (boolean copy) {
      LinkPreview linkPreview = getSelectedLinkPreview();
      if (linkPreview != null) {
        boolean forceLargeMedia = linkPreview.forceLargeMedia();
        boolean forceSmallMedia = linkPreview.forceSmallMedia();
        if (linkPreviewOptions.forceLargeMedia != forceLargeMedia || linkPreviewOptions.forceSmallMedia != forceSmallMedia) {
          linkPreviewOptions.forceLargeMedia = forceLargeMedia;
          linkPreviewOptions.forceSmallMedia = forceSmallMedia;
        }
        if ((forceLargeMedia || forceSmallMedia) && StringUtils.isEmpty(linkPreviewOptions.url)) {
          linkPreviewOptions.url = linkPreview.url;
        }
      }
      return copy ? Td.copyOf(linkPreviewOptions) : linkPreviewOptions;
    }

    public boolean takeOutputShowCaptionAboveMedia () {
      // TODO
      return Td.showCaptionAboveMedia(message.content);
    }

    public TdApi.LinkPreview takePreloadedOutputLinkPreview () {
      LinkPreview preview = getSelectedLinkPreview();
      TdApi.LinkPreview linkPreview = preview != null ? preview.linkPreview : null;
      if (linkPreview != null && linkPreview.hasLargeMedia) {
        boolean showLargeMedia = preview.getOutputShowLargeMedia();
        if (linkPreview.showLargeMedia != showLargeMedia) {
          linkPreview = Td.copyOf(linkPreview);
          linkPreview.showLargeMedia = showLargeMedia;
        }
      }
      return linkPreview;
    }

    public boolean checkMessage (long chatId, long messageId) {
      return message != null && message.chatId == chatId && message.id == messageId;
    }

    boolean setFoundUrls (@Nullable FoundUrls foundUrls) {
      if (foundUrls == null) {
        foundUrls = FoundUrls.emptyResult();
      }

      FoundUrls previouslyFoundUrls = this.foundUrls;
      this.foundUrls = foundUrls;

      boolean wasEmpty = previouslyFoundUrls.isEmpty();
      boolean nowEmpty = foundUrls.isEmpty();

      boolean hasChanges = wasEmpty != nowEmpty || (!nowEmpty && !previouslyFoundUrls.equals(foundUrls));

      if (dismissedFoundUrls != null && !foundUrls.equals(dismissedFoundUrls)) {
        linkPreviewOptions.isDisabled = false;
        dismissedFoundUrls = null;
        hasChanges = true;
      }
      if (!StringUtils.isEmpty(linkPreviewOptions.url) && !foundUrls.hasUrl(linkPreviewOptions.url)) {
        linkPreviewOptions.url = null;
        hasChanges = true;
      }
      if (hasChanges && !foundUrls.isEmpty()) {
        linkPreviewOptions.isDisabled = false;
        if (message == null && com.dpkydv.nggram.NggramSettings.instance().noLinkPreviews()) {
          dismiss(); // NGgram: link previews off: new links start without one (send menu: Show link preview)
        }
      }
      if (hasChanges && foundUrls.size() > 1 && Settings.instance().needTutorial(Settings.TUTORIAL_MULTIPLE_LINK_PREVIEWS)) {
        Settings.instance().markTutorialAsShown(Settings.TUTORIAL_MULTIPLE_LINK_PREVIEWS);
        context.context()
          .tooltipManager()
          .builder(context.replyBarView)
          .icon(R.drawable.baseline_info_24)
          .show(tdlib, R.string.SwipeToSwapLinkPreview);
      }

      return hasChanges;
    }

    /** NGgram: link previews off: the send menu's Show link preview brings the dismissed preview back. */
    boolean nggramCanShowPreview () {
      return linkPreviewOptions.isDisabled && !foundUrls.isEmpty();
    }

    void nggramShowPreview () {
      dismissedFoundUrls = null;
      linkPreviewOptions.isDisabled = false;
    }

    void dismiss () {
      dismissedFoundUrls = foundUrls;
      Td.reset(linkPreviewOptions);
      linkPreviewOptions.isDisabled = true;
    }

    void reset () {
      dismissedFoundUrls = null;
      foundUrls = FoundUrls.emptyResult();
      Td.reset(linkPreviewOptions);
    }

    public boolean isVisible () {
      if (!linkPreviewOptions.isDisabled && !foundUrls.isEmpty()) {
        for (String url : foundUrls.urls) {
          LinkPreview linkPreview = linkPreviews.get(url);
          if (linkPreview == null || !linkPreview.isNotFound()) {
            return true;
          }
        }
      }
      return false;
    }
  }

  private void setInEditMode (boolean inEditMode, String futureText) {
    sendButton.setInEditMode(inEditMode);
    messageSenderButton.setAnimateVisible(!inEditMode);
    if (inputView != null) {
      inputView.setIsInEditMessageMode(inEditMode, futureText);
    }
  }

  public boolean inSimpleSendMode () {
    return sendButton.inSimpleSendMode();
  }

  // NGgram: hardware keyboard (com.dpkydv.nggram.layout.NggramKeyboard)

  /** Enter or Ctrl+Enter: the same as tapping Send (also saves an edit, sends attached files, asks for a date). */
  public boolean nggramSendFromKeyboard () {
    if (sendButton == null || !sendShown.getValue() || inSelectMode() || inSearchMode()) {
      return false;
    }
    onClick(sendButton);
    return true;
  }

  /** Up in an empty message box: edits the newest message that can be edited, like Telegram Desktop. */
  public boolean nggramEditLastMessage () {
    if (isEditingMessage() || inSelectMode() || inSearchMode() || hasAttachedFiles() || nggramHasPictures() || !canWriteMessages()) {
      return false;
    }
    if (manager == null || manager.nggramCanLoadBottom()) {
      // Only the loaded window is searched: while older history is shown (a search result, a reply jump,
      // go-to-date) the newest loaded message is not the chat's last one, so Up keeps its normal meaning.
      return false;
    }
    MessagesAdapter adapter = manager.getAdapter();
    TGMessage last = adapter.getMessage(adapter.indexOfMessage(m -> !m.isSponsoredMessage() && m.canEditText()));
    if (last == null) {
      return false;
    }
    TdApi.Message message = null;
    if (last instanceof TGMessageMedia) {
      message = last.getMessage(((TGMessageMedia) last).getCaptionMessageId());
    }
    if (message == null) {
      message = last.getNewestMessage();
    }
    editMessage(new MessageWithProperties(message, last.lastMessageProperties(message.id)));
    return true;
  }

  /** NGgram: Double tap on your messages set to Edit: edits {@code m} (its caption, for an album). */
  public boolean nggramEditMessage (TGMessage m) {
    if (isEditingMessage() || inSelectMode() || !m.canEditText()) {
      return false;
    }
    TdApi.Message message = null;
    if (m instanceof TGMessageMedia) {
      message = m.getMessage(((TGMessageMedia) m).getCaptionMessageId());
    }
    if (message == null) {
      message = m.getNewestMessage();
    }
    editMessage(new MessageWithProperties(message, m.lastMessageProperties(message.id)));
    return true;
  }

  /** Esc: drops the reply or ends editing, like the bar's close button, before Esc goes back. */
  public boolean nggramCloseReplyByKeyboard () {
    if (inSelectMode() || inSearchMode() || emojiShown) {
      return false;
    }
    if (isEditingMessage()) {
      closeEdit(false);
      return true;
    }
    if (reply != null) {
      closeReply(true, true);
      return true;
    }
    return false;
  }

  /** Ctrl+F: opens the search in this chat. */
  public boolean nggramSearchByKeyboard () {
    if (inSearchMode()) {
      return true;
    }
    if (inSelectMode() || !manager.isReadyToSearch()) {
      return false;
    }
    hideBottomHint();
    openSearchMode();
    return true;
  }

  private static final int FLAG_INPUT_EDITING = 1;
  private static final int FLAG_INPUT_OFFSCREEN = 1 << 1;
  private static final int FLAG_INPUT_RECORDING = 1 << 2;
  private static final int FLAG_INPUT_TEXT_DISABLED = 1 << 3;

  private int inputBlockFlags;

  private boolean setInputBlockFlags (int flags) {
    if (this.inputBlockFlags != flags) {
      boolean prevIsBlocked = this.inputBlockFlags != 0;
      this.inputBlockFlags = flags;
      if (inputView != null && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
        // NGgram: Material 3 Expressive disabled field (container and hint) while the chat does not let the user write.
        // It redraws the field only when that flag changes.
        inputView.nggramSetDisabledLook(BitwiseUtils.hasFlag(flags, FLAG_INPUT_TEXT_DISABLED));
      }
      boolean nowIsBlocked = flags != 0;
      if (prevIsBlocked != nowIsBlocked && inputView != null) {
        inputView.setInputBlocked(nowIsBlocked);
      }
      return true;
    }
    return false;
  }

  private void setInputBlockFlag (int flag, boolean active) {
    if (setInputBlockFlags(BitwiseUtils.setFlag(inputBlockFlags, flag, active))) {
      if ((flag == FLAG_INPUT_OFFSCREEN || flag == FLAG_INPUT_TEXT_DISABLED) && inputView != null) {
        inputView.setEnabled(
          !BitwiseUtils.hasFlag(inputBlockFlags, FLAG_INPUT_OFFSCREEN) &&
          !BitwiseUtils.hasFlag(inputBlockFlags, FLAG_INPUT_TEXT_DISABLED)
        );
      }
    }
  }

  public boolean arePinnedMessages () {
    return previewSearchFilter != null && Td.isPinnedFilter(previewSearchFilter);
  }

  public void openPreviewMessage (TGMessage msg) {
    if (arePinnedMessages()) {
      ViewController<?> c = previousStackItem();
      if (c instanceof MessagesController && c.getChatId() == getChatId()) {
        ((MessagesController) c).highlightMessage(msg.toMessageId());
        navigateBack();
        return;
      }
    }
    tdlib().ui().openMessage(this, msg.getChatId(), msg.toMessageId(), null);
  }

  private void resetEditState () {
    editContext = null;
    if (inputView != null) {
      inputView.resetState();
      setInputBlockFlag(FLAG_INPUT_EDITING, false);
    }
    sendButton.forceState(false, false);
    nggramUpdateInputEndPadding(); // NGgram: the edit is over, the attach button kept while typing gets its room back
  }

  private void editMessage (@NonNull MessageWithProperties m) {
    if (isEditingMessage()) {
      return;
    }

    TdApi.Message msg = m.message;
    TdApi.MessageProperties properties = m.properties;

    needShowEmojiKeyboardAfterHideMessageOptions = false;
    saveDraft();

    if (inSelectMode()) {
      finishSelectMode(-1);
    } else if (inSearchMode()) {
      closeSearchMode(null);
    }

    this.editContext = new MessageInputContext(this, tdlib, msg, properties);
    TdApi.FormattedText text = Td.textOrCaption(msg.content);
    setInEditMode(true, text.text);
    checkAttachedFiles(true);
    sendButton.setIsActive(!StringUtils.isEmpty(text.text) || isEditingCaption());
    updateReplyBarVisibility(true);
    nggramRefreshUndoBar(); // NGgram: Undo send, no Undo during the edit
    if (inputView != null) {
      TdApi.FormattedText pendingText = tdlib.getPendingFormattedText(msg.chatId, msg.id);
      if (pendingText != null) {
        text = pendingText;
      }
      inputView.setInput(Settings.instance().getNewSetting(Settings.SETTING_FLAG_EDIT_MARKDOWN) ? TD.toMarkdown(text) : TD.toCharSequence(text), true, false);
    }
    Keyboard.show(inputView);
  }

  private void closeEdit (boolean isSaved) {
    if (!isEditingMessage()) {
      return;
    }

    if (inputView != null) {
      TdApi.DraftMessage draftMessage = getDraftMessage();
      inputView.setDraft(draftMessage != null ? draftMessage.content : null);
      setInputBlockFlag(FLAG_INPUT_EDITING, false);
    }
    setInEditMode(false, "");
    editContext = null;
    checkAttachedFiles(true);
    if (inputView != null) {
      updateSendButton(inputView.getInput(), true);
    }

    // Intentionally doesn't match the send logic (where there's no animation after send).
    // For the exact match, !isSaved could be passed here instead.
    updateReplyBarVisibility(true);
    com.dpkydv.nggram.chats.NggramUndoSend.retryPending(this); // NGgram: Undo send, what couldn't go back during the edit
    nggramRefreshUndoBar(); // NGgram: Undo send, Undo is back
  }

  private void saveMessage (boolean applyMarkdown) {
    if (!isEditingMessage() || inputView == null) {
      return;
    }

    TdApi.FormattedText newText = inputView.getOutputText(applyMarkdown);
    TdApi.LinkPreviewOptions newOptions = editContext.takeOutputLinkPreviewOptions(true);
    boolean newShowCaptionAboveMedia = editContext.takeOutputShowCaptionAboveMedia();

    switch (editContext.message.content.getConstructor()) {
      case TdApi.MessageText.CONSTRUCTOR:
      case TdApi.MessageRichMessage.CONSTRUCTOR:
      case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
        if (Td.isEmpty(newText)) {
          return;
        }

        TdApi.InputMessageText newInputMessageText = new TdApi.InputMessageText(newText, newOptions, false);

        TdApi.MessageText oldMessageText;
        if (editContext.message.content.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
          oldMessageText = new TdApi.MessageText(Td.textOrCaption(editContext.message.content), null, null);
        } else {
          oldMessageText = (TdApi.MessageText) editContext.message.content;
        }
        TdApi.LinkPreviewOptions oldLinkPreviewOptions = oldMessageText.linkPreviewOptions;
        newInputMessageText.linkPreviewOptions = com.dpkydv.nggram.chats.NggramLinkFixer.applyToEdit(editContext.message.chatId, oldMessageText, newText, newInputMessageText.linkPreviewOptions, tdlib.maxMessageTextLength()); // NGgram: link preview fixer

        if (!Td.equalsTo(newInputMessageText.text, oldMessageText.text) || !Td.equalsTo(newInputMessageText.linkPreviewOptions, oldLinkPreviewOptions)) {
          final int maxLength = tdlib.maxMessageTextLength();
          final int newTextLength = newText != null ? newText.text.codePointCount(0, newText.text.length()) : 0;
          if (newTextLength > maxLength) {
            showBottomHint(Lang.pluralBold(R.string.EditMessageTextTooLong, newTextLength - maxLength), true);
            return;
          }
          TdApi.LinkPreview linkPreview = editContext.takePreloadedOutputLinkPreview();
          tdlib.editMessageText(editContext.message.chatId, editContext.message.id, newInputMessageText, linkPreview);
        }
        break;
      }
      case TdApi.MessagePhoto.CONSTRUCTOR:
      case TdApi.MessageVideo.CONSTRUCTOR:
      case TdApi.MessageAudio.CONSTRUCTOR:
      case TdApi.MessageVoiceNote.CONSTRUCTOR:
      case TdApi.MessageDocument.CONSTRUCTOR:
      case TdApi.MessageAnimation.CONSTRUCTOR: {
        final MessageInputContext editContext = this.editContext;
        final TdApi.FormattedText oldText = Td.textOrCaption(editContext.message.content);
        final boolean oldShowCaptionAboveMedia = Td.showCaptionAboveMedia(editContext.message.content);
        if (!Td.equalsTo(oldText, newText) || oldShowCaptionAboveMedia != newShowCaptionAboveMedia || editContext.localPickedFile != null) {
          String newString = newText.text.trim();
          final int maxLength = tdlib.maxCaptionLength();
          final int newCaptionLength = newString.codePointCount(0, newString.length());
          if (newCaptionLength > maxLength) {
            showBottomHint(Lang.pluralBold(R.string.EditMessageCaptionTooLong, newCaptionLength - maxLength), true);
            return;
          }
          if (editContext.localPickedFile != null && editContext.localPickedFile.inlineResult != null) {
            final boolean allowAudio = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_AUDIO) && tdlib.getRestrictionStatus(chat, RightId.SEND_AUDIO) == null;
            final boolean allowDocs = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_DOCS) && tdlib.getRestrictionStatus(chat, RightId.SEND_DOCS) == null;
            final boolean allowVideos = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_VIDEOS) && tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) == null;
            final boolean allowGifs = !tdlib.hasReplaceMediaRestriction(editContext.message, RightId.SEND_OTHER_MESSAGES) && tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null;

            Media.instance().post(() -> {
              // FIXME: hasSpoiler
              TdApi.InputMessageContent content = TD.toInputMessageContent(newText, editContext.localPickedFile.inlineResult, newShowCaptionAboveMedia, false, allowDocs, allowAudio, allowVideos, allowGifs);
              if (content != null) {
                content = tdlib.filegen().createThumbnail(content, isSecretChat());
                TdApi.InputMessageContent finalContent = content;
                UI.post(() -> tdlib.editMessageMedia(editContext.message.chatId, editContext.message.id, finalContent, editContext.localPickedFile));
              } else {
                UI.post(() -> showRestriction(sendButton, Lang.getString(R.string.EditMediaRestricted)));
              }
            });
          } else if (editContext.localPickedFile != null && editContext.localPickedFile.imageGalleryFile != null) {
            editContext.localPickedFile.imageGalleryFile.setCaption(newText);
            Media.instance().post(() -> {
              // FIXME: hasSpoiler
              TdApi.InputMessageContent content = TD.toContent(tdlib, editContext.localPickedFile.imageGalleryFile, false, false, newShowCaptionAboveMedia, false, isSecretChat());
              UI.post(() -> tdlib.editMessageMedia(editContext.message.chatId, editContext.message.id, content, editContext.localPickedFile));
            });
          } else {
            tdlib.editMessageCaption(editContext.message.chatId, editContext.message.id, newText, newShowCaptionAboveMedia);
          }
        }
        break;
      }
      default: {
        Td.assertMessageContent_e4738066();
        throw Td.unsupported(editContext.message.content);
      }
    }

    closeEdit(true);
  }

  // Share utils

  public void shareMessages (TdApi.Message[] messages, boolean isExplicitSelection) {
    nggramShareMessages(messages, isExplicitSelection, false);
  }

  /** NGgram: {@code hideSender} opens the forward sheet with Hide sender set (Forward without sender). */
  public void nggramShareMessages (TdApi.Message[] messages, boolean isExplicitSelection, boolean hideSender) {
    if (messages == null || messages.length == 0) {
      return;
    }
    hideAllKeyboards();
    final ShareController c = new ShareController(context, tdlib);
    c.setArguments(new ShareController.Args(messages).setDisallowReply(isExplicitSelection).setAfter(() -> finishSelectMode(-1)).nggramSetHideSender(hideSender));
    c.show();
    hideCursorsForInputView();
  }

  // Markup utils

  private int lastCmdResource;

  private boolean setCameraVisible (boolean isVisible) {
    int visibility = isVisible ? View.VISIBLE : View.INVISIBLE;
    // TODO
    return false;
  }

  public void updateCommandButton (boolean isVisible) {
    isVisible = isVisible || lastCmdResource == R.drawable.baseline_apps_24; // NGgram: the bot's mini app button shows without commands too
    boolean ok = setCameraVisible(!isVisible || !ChatId.isUserChat(getChatId()));
    if (nggramSetCommandVisible(isVisible, lastCmdResource) || ok) {
      attachButtons.updatePivot();
    }
  }

  private void updateCommandButton (int resource) {
    if (resource == R.drawable.deproko_baseline_bots_command_26 && nggramBotMenuButton != null) {
      resource = R.drawable.baseline_apps_24; // NGgram: a bot with a mini app button: it opens the app (commands: type /)
    }
    if (resource == 0) {
      if (nggramSetCommandVisible(false, 0)) {
        attachButtons.updatePivot();
      }
      return;
    }
    if (nggramSetCommandVisible(true, resource)) {
      attachButtons.updatePivot();
    }
    if (lastCmdResource != resource) {
      lastCmdResource = resource;
      commandButton.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(resource));
    }
  }

  // NGgram: a bot's menu button that opens its mini app ("Open app"), in the command button's place

  private @Nullable TdApi.BotMenuButton nggramBotMenuButton;
  private long nggramBotMenuUserId;

  private void nggramLoadBotMenuButton (TdApi.Chat chat) {
    final long userId = tdlib.isBotChat(chat) ? tdlib.chatUserId(chat.id) : 0;
    if (userId == 0) {
      return;
    }
    final long chatId = chat.id;
    tdlib.send(new TdApi.GetUserFullInfo(userId), (full, error) -> runOnUiThreadOptional(() -> {
      if (full == null || full.botInfo == null || full.botInfo.menuButton == null || getChatId() != chatId ||
        StringUtils.isEmpty(full.botInfo.menuButton.url)) {
        return;
      }
      nggramBotMenuButton = full.botInfo.menuButton;
      nggramBotMenuUserId = userId;
      if (lastCmdResource == R.drawable.deproko_baseline_bots_command_26) {
        updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
        updateCommandButton(true);
      }
    }));
  }

  // NGgram: Settings → NGgram → Chats → Message box buttons. Only hides: Telegram X still decides when a button shows.

  private boolean nggramCommandWanted;

  private static boolean nggramInputButtonShown (String button) {
    return !com.dpkydv.nggram.NggramSettings.instance().inputButtonHidden(button);
  }

  // NGgram: voice typing (Telegram Premium), as official Telegram: holding the record button listens instead of
  // recording a voice message (Message box buttons › Voice typing turns it off). Text before the dictation stays;
  // what is said follows it while it is said. The look over the message box is NggramDictationView.

  private String nggramDictationBase;
  private com.dpkydv.nggram.chats.NggramDictationView nggramDictationView;
  private boolean nggramDictationSend;
  private int nggramDictationDetectedLength;

  /** The record button was held: true when voice typing takes the hold. */
  private boolean nggramCanDictate () {
    return inputView != null && contentView != null && tdlib.hasPremium() && !isSecretChat() && !isEditingMessage()
      && nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_DICTATE) && !com.dpkydv.nggram.chats.NggramDictation.isActive();
  }

  private boolean nggramHoldToDictate () {
    if (!nggramCanDictate()) {
      return false;
    }
    if (context().checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
      context().requestCustomPermissions(new String[] {android.Manifest.permission.RECORD_AUDIO}, (code, permissions, grantResults, grantCount) -> {
        if (grantCount == permissions.length && !isDestroyed()) {
          nggramStartDictation();
        }
      });
      return true;
    }
    return nggramStartDictation();
  }

  private boolean nggramStartDictation () {
    if (inputView == null || contentView == null) {
      return false;
    }
    String current = inputView.getText() != null ? inputView.getText().toString() : "";
    final String base = current.isEmpty() || current.endsWith(" ") || current.endsWith("\n") ? current : current + " ";
    nggramDictationSend = false;
    nggramDictationDetectedLength = 0;
    boolean started = com.dpkydv.nggram.chats.NggramDictation.start(tdlib, new com.dpkydv.nggram.chats.NggramDictation.Listener() {
      @Override
      public void onText (String text, boolean isFinal) {
        if (isDestroyed() || inputView == null || nggramDictationBase == null) {
          return;
        }
        inputView.setInput(nggramDictationBase + text, true, true);
        if (nggramDictationView != null && text.length() >= 12 && text.length() >= nggramDictationDetectedLength + 40) {
          nggramDictationDetectedLength = text.length();
          org.thunderdog.challegram.util.LanguageDetector.detectLanguage(context(), text, code -> {
            if (nggramDictationView != null && code != null && !code.isEmpty() && !"und".equals(code)) {
              nggramDictationView.setLanguage(Lang.getLanguageName(code, code));
            }
          }, null);
        }
      }

      @Override
      public void onLevel (float level) {
        if (nggramDictationView != null) {
          nggramDictationView.setLevel(level);
        }
      }

      @Override
      public void onRecognizing () {
        if (nggramDictationView != null) {
          nggramDictationView.setRecognizing(true);
        }
      }

      @Override
      public void onDone (@Nullable String error) {
        final boolean send = nggramDictationSend;
        final String base = nggramDictationBase;
        nggramDictationBase = null;
        nggramDictationSend = false;
        nggramHideDictationView();
        if (isDestroyed()) {
          return;
        }
        if (error != null) {
          UI.showToast(Lang.getString(R.string.NggramDictateFailed, error), Toast.LENGTH_SHORT);
        }
        if (send && inputView != null && inputView.getText() != null && inputView.getText().toString().trim().length() > 0
          && base != null && !inputView.getText().toString().equals(base)) {
          nggramSendNow();
        }
      }
    });
    if (!started) {
      return false;
    }
    nggramDictationBase = base;
    nggramShowDictationView();
    return true;
  }

  private void nggramSendNow () {
    if (isEditingMessage()) {
      saveMessage(true);
    } else if (areScheduled) {
      tdlib.ui().showScheduleOptions(this, getChatId(), false, (modifiedSendOptions, disableMarkdown) -> send(modifiedSendOptions), null, null);
    } else {
      send(null);
    }
  }

  private void nggramShowDictationView () {
    nggramHideDictationView();
    nggramDictationView = new com.dpkydv.nggram.chats.NggramDictationView(context(), new com.dpkydv.nggram.chats.NggramDictationView.Callback() {
      private final int[] a = new int[2], b = new int[2];

      @Override
      public boolean getGeometry (android.graphics.RectF field, android.graphics.PointF send, android.graphics.PointF trash) {
        if (inputView == null || bottomWrap == null || contentView == null || nggramDictationView == null) {
          return false;
        }
        nggramDictationView.getLocationInWindow(b);
        bottomWrap.getLocationInWindow(a);
        final float wrapLeft = a[0] - b[0], wrapRight = wrapLeft + bottomWrap.getWidth();
        inputView.getLocationInWindow(a);
        final float inputTop = a[1] - b[1], inputBottom = inputTop + inputView.getHeight();
        final boolean expressive = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
        final float start = expressive ? Screen.dp(8f) : Screen.dp(4f), end = Screen.dp(55f), inset = Screen.dp(expressive ? 4.5f : 4f);
        final boolean rtl = Lang.rtl();
        field.set(wrapLeft + (rtl ? end : start), inputTop + inset, wrapRight - (rtl ? start : end), inputBottom - inset);
        // Exactly where the buttons they stand in for are, whatever the message box's size: 20dp above the field's bottom
        // was right for one size only, and the record button showed behind the send button
        final float cy = field.bottom + inset - nggramComposerRowPx / 2f;
        send.set(rtl ? wrapLeft + Screen.dp(27.5f) : wrapRight - Screen.dp(27.5f), cy);
        trash.set(rtl ? wrapRight - Screen.dp(28f) : wrapLeft + Screen.dp(28f), cy);
        if (emojiButton != null && emojiButton.getWidth() > 0 && emojiButton.getVisibility() != View.GONE) {
          trash.set(emojiButton.getLeft() + emojiButton.getTranslationX() + emojiButton.getWidth() / 2f, emojiButton.getTop() + emojiButton.getTranslationY() + emojiButton.getHeight() / 2f);
        }
        if (sendButton != null && sendButton.getWidth() > 0 && sendButton.getVisibility() == View.VISIBLE && sendButton.getAlpha() > .5f) {
          send.set(sendButton.getLeft() + sendButton.getTranslationX() + sendButton.getWidth() / 2f, sendButton.getTop() + sendButton.getTranslationY() + sendButton.getHeight() / 2f);
        } else if (recordButton != null && attachButtons != null && recordButton.getWidth() > 0 && recordButton.getParent() == attachButtons) {
          send.set(
            attachButtons.getLeft() + attachButtons.getTranslationX() + recordButton.getLeft() + (recordButton.getPaddingLeft() + recordButton.getWidth() - recordButton.getPaddingRight()) / 2f,
            attachButtons.getTop() + attachButtons.getTranslationY() + recordButton.getTop() + recordButton.getHeight() / 2f
          );
        }
        send.offset(-nggramDictationView.getLeft(), -nggramDictationView.getTop());
        trash.offset(-nggramDictationView.getLeft(), -nggramDictationView.getTop());
        return field.width() > 0 && field.height() > 0;
      }

      @Override
      public float getRoomAboveBox () {
        return getReplyOffset() + getAttachedFilesOffset() + nggramUndoBarOffset();
      }

      @Override
      public void onTrash () {
        final String base = nggramDictationBase;
        com.dpkydv.nggram.chats.NggramDictation.cancel();
        if (base != null && inputView != null) {
          inputView.setInput(base.trim().isEmpty() ? "" : base, true, true);
        }
      }

      @Override
      public void onSend () {
        nggramDictationSend = true;
        com.dpkydv.nggram.chats.NggramDictation.stop();
      }

      @Override
      public void onSettings () {
        com.dpkydv.nggram.chats.NggramDictation.stop();
        navigateTo(com.dpkydv.nggram.compose.NggramComposeController.create(context, tdlib, com.dpkydv.nggram.compose.NggramPage.INPUT_BUTTONS));
      }
    });
    nggramDictationView.setLayoutParams(new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    contentView.addView(nggramDictationView);
    nggramDictationView.start();
    if (emojiButton != null && emojiButton.getVisibility() == View.VISIBLE) {
      emojiButton.setVisibility(View.INVISIBLE); // the bin is in its place
      nggramDictationHidEmoji = true;
    }
    if (inputView != null) {
      inputView.setInputPlaceholder(Lang.getString(R.string.NggramDictateListeningShort), null, 0);
    }
  }

  private boolean nggramDictationHidEmoji;

  private void nggramHideDictationView () {
    if (nggramDictationHidEmoji) {
      nggramDictationHidEmoji = false;
      if (emojiButton != null && emojiButton.getVisibility() == View.INVISIBLE) {
        emojiButton.setVisibility(View.VISIBLE);
      }
    }
    if (nggramDictationView != null) {
      nggramDictationView.stopAnimations();
      if (nggramDictationView.getParent() instanceof ViewGroup) {
        ((ViewGroup) nggramDictationView.getParent()).removeView(nggramDictationView);
      }
      nggramDictationView = null;
      updateInputHint();
    }
  }

  private boolean nggramSetCommandVisible (boolean visible, int resource) {
    nggramCommandWanted = visible;
    // Only the "/" button hides: the bot keyboard toggle is the way back to a bot's keyboard.
    return commandButton.setVisible(visible && (resource != R.drawable.deproko_baseline_bots_command_26 || nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_COMMANDS)));
  }

  private final com.dpkydv.nggram.NggramSettings.Listener nggramInputButtonsListener = key -> {
    if (key.startsWith(com.dpkydv.nggram.NggramSettings.KEY_INPUT_BUTTON_HIDDEN) || key.equals(com.dpkydv.nggram.NggramSettings.KEY_INPUT_ATTACH_TYPING)) {
      UI.post(this::nggramUpdateInputButtons);
    } else if (key.equals(com.dpkydv.nggram.NggramSettings.KEY_HISTORY_RED_DELETED)) {
      UI.post(this::nggramRedrawMessages); // NGgram: deleted messages in red, redrawn at once (the chat can be open next to settings)
    } else if (key.equals(com.dpkydv.nggram.NggramSettings.KEY_CHANNEL_REACTIONS)) {
      UI.post(this::nggramRefreshChannelReactions); // NGgram: Reactions in channels, applied to the open chat at once
    }
  };

  private void nggramRedrawMessages () {
    if (!isDestroyed() && manager.getAdapter() != null) {
      manager.getAdapter().invalidateAllMessages();
    }
  }

  /** NGgram: Reactions in channels was switched: the posts on hand show or drop their reactions (only channel posts change). */
  private void nggramRefreshChannelReactions () {
    MessagesAdapter adapter = !isDestroyed() ? manager.getAdapter() : null;
    if (adapter == null) {
      return;
    }
    for (int i = 0; i < adapter.getMessageCount(); i++) {
      TGMessage message = adapter.getMessage(i);
      if (message != null) {
        message.nggramRefreshReactions();
      }
    }
    adapter.invalidateAllMessages();
  }

  private void nggramUpdateInputButtons () {
    if (isDestroyed() || attachButtons == null) {
      return;
    }
    nggramSetCommandVisible(nggramCommandWanted, lastCmdResource);
    if (scheduleButton != null && chat != null && scheduleButton.setVisible(nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_SCHEDULED) && messageThread == null && tdlib.chatHasScheduled(chat.id))) {
      commandButton.setTranslationX(nggramAttachShift(scheduleButton.isVisible() ? 0 : scheduleButton.getLayoutParams().width));
    }
    recordButton.setVisibility(nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_VOICE) ? View.VISIBLE : View.GONE);
    nggramUpdateAttachPadding();
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      nggramApplySendMorph(sendFactor, MathUtils.clamp(sendFactor)); // the field's end and the morph follow the new buttons
      if (inputView != null) {
        inputView.invalidate();
      }
    }
    updateSelectMessageSenderInterface(false); // camera
    attachButtons.updatePivot();
    nggramUpdateInputEndPadding();
    nggramUpdateTypingAttach();
  }

  private void onCommandClick () {
    inputView.setInput("/", true, true);
    Keyboard.show(inputView);
  }

  public void showKeyboard () {
    if (isFocused()) {
      Keyboard.show(inputView);
    }
  }

  public void hideAllKeyboards () {
    hideSoftwareKeyboard();
    closeCommandsKeyboard(false);
    closeEmojiKeyboard(true);
  }

  public void hideKeyboard (boolean personal) {
    if (personal && commandsShown) {
      commandsState = false;
    }
    closeCommandsKeyboardImpl(true, false, true);
  }

  private boolean commandsShown;
  private boolean commandsState;
  private long commandsMessageId;

  // NGgram: Mini Apps from a reply keyboard button (the bot is the keyboard message's sender, or the bot of this chat)
  @Override
  public void nggramOnWebAppPressed (String text, String url) {
    if (chat == null) {
      return;
    }
    final long chatUserId = tdlib.isBotChat(chat.id) ? TD.getUserId(chat) : 0;
    if (commandsMessageId == 0) {
      if (chatUserId != 0) {
        com.dpkydv.nggram.miniapps.NggramMiniApps.openFromKeyboardButton(this, chatUserId, text, url);
      }
      return;
    }
    tdlib.send(new TdApi.GetMessage(chat.id, commandsMessageId), (message, error) -> runOnUiThreadOptional(() -> {
      long botUserId = message != null && message.senderId instanceof TdApi.MessageSenderUser ? ((TdApi.MessageSenderUser) message.senderId).userId : chatUserId;
      if (botUserId != 0) {
        com.dpkydv.nggram.miniapps.NggramMiniApps.openFromKeyboardButton(this, botUserId, text, url);
      }
    }));
  }
  private TdApi.ReplyMarkupShowKeyboard commandsKeyboard;
  private ScrollView keyboardWrapper;
  private CommandKeyboardLayout keyboardLayout;

  private void setCommandsShown (boolean commandsShown) {
    if (this.commandsShown != commandsShown) {
      this.commandsShown = commandsShown;
      updateBottomWrapOffset();
    }
  }

  private void toggleCommandsKeyboard () {
    if (commandsShown) {
      closeCommandsKeyboardImpl(false, true, true);
    } else {
      openCommandsKeyboard(true);
    }
  }

  private void closeCommandsKeyboard (boolean byUserEvent) {
    closeCommandsKeyboardImpl(false, byUserEvent, false);
  }

  // NGgram: from the bot's buttons back to the keyboard, as from the emoji panel (closeEmojiKeyboard): the buttons stay until
  // the keyboard starts to come and go in that same layout pass. The old way froze drawing until the keyboard showed, while
  // its animation (Android 11+) waited for the app's frames: about half a second.
  private boolean nggramCommandsHidePending;
  private final Runnable nggramCommandsHideFallback = this::nggramFinishCommandsHide; // the keyboard never came

  private void nggramFinishCommandsHide () {
    if (!nggramCommandsHidePending) {
      return;
    }
    if (commandsShown) {
      commandsState = false; // the keyboard was asked for already
      closeCommandsKeyboardImpl(false, true, false);
    }
    nggramCancelCommandsHide();
  }

  private void nggramCancelCommandsHide () {
    if (nggramCommandsHidePending) {
      nggramCommandsHidePending = false;
      UI.cancel(nggramCommandsHideFallback);
    }
  }

  /** NGgram: {@code slideOut}: with no keyboard to take their place, the buttons go down out of sight (nggramSlidePanelOut). */
  private void closeCommandsKeyboardImpl (boolean destroy, boolean byUserEvent, boolean slideOut) {
    if (commandsShown) {
      final boolean toKeyboard = commandsState && isFocused();
      if (toKeyboard && byUserEvent && !destroy && nggramImeSlideAttached && !nggramCommandsHidePending) {
        nggramCommandsHidePending = true;
        Keyboard.show(inputView);
        UI.post(nggramCommandsHideFallback, 500);
        return;
      }
      nggramCancelCommandsHide();
      if (toKeyboard || !slideOut || !nggramSlidePanelOut()) {
        nggramFinishPanelSlide(); // NGgram
        if (keyboardWrapper != null) {
          keyboardWrapper.setVisibility(View.GONE);
        }
      }

      // updateButtonsY();

      if (toKeyboard) {
        if (nggramImeSlideAttached) {
          Keyboard.show(inputView);
        } else {
          keyboardLayout.showKeyboard(inputView);
        }
      }

      setCommandsShown(false);
      if (destroy) {
        updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
      } else {
        updateCommandButton(R.drawable.deproko_baseline_bots_keyboard_26);
        if (byUserEvent) {
          Settings.instance().onRequestKeyboardClose(tdlib.id(), chat.id, chat.replyMarkupMessageId, true);
        }
      }
    } else if (destroy) {
      updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
    }
  }

  private void forceCloseCommandsKeyboard () {
    nggramCancelCommandsHide();
    if (commandsShown) {
      if (keyboardWrapper != null) {
        keyboardWrapper.setVisibility(View.GONE);
      }
      setCommandsShown(false);
      updateCommandButton(R.drawable.deproko_baseline_bots_keyboard_26);
    }
  }

  private void openCommandsKeyboard (boolean byUserEvent) {
    openCommandsKeyboard(commandsMessageId, commandsKeyboard, true, byUserEvent);
  }

  private void updateCommandKeyboardHeight () {
    if (keyboardWrapper != null && keyboardLayout != null) {
      Views.setLayoutHeight(keyboardWrapper, Math.min(Keyboard.getSize(), keyboardLayout.getSize()) + extraBottomInsetWithoutIme);
      Views.applyBottomInset(keyboardWrapper, extraBottomInsetWithoutIme);
    }
  }

  private void openCommandsKeyboard (long messageId, TdApi.ReplyMarkupShowKeyboard keyboard, boolean force, boolean byUserEvent) {
    nggramCancelCommandsHide(); // NGgram: a new keyboard from the bot stays
    if (keyboardLayout == null) {
      keyboardWrapper = new ScrollView(context());
      ViewSupport.setThemedBackground(keyboardWrapper, ColorId.chatKeyboard, this);

      keyboardLayout = new CommandKeyboardLayout(context());
      keyboardLayout.setThemeProvider(this);
      keyboardLayout.setCallback(this);

      keyboardWrapper.addView(keyboardLayout);
      keyboardWrapper.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.min(Keyboard.getSize(), keyboardLayout.getSize()) + extraBottomInsetWithoutIme));
      Views.applyBottomInset(keyboardWrapper, extraBottomInsetWithoutIme);

      bottomWrap.addView(keyboardWrapper);
      contentView.getViewTreeObserver().addOnPreDrawListener(keyboardLayout);
      keyboardWrapper.setVisibility(View.GONE);
    }

    if (commandsMessageId != messageId) {
      commandsMessageId = messageId;
      commandsKeyboard = keyboard;
      keyboardLayout.setKeyboard(keyboard);
      updateCommandKeyboardHeight();
    }

    if (byUserEvent) {
      Settings.instance().onRequestKeyboardClose(tdlib.id(), getChatId(), messageId, false);
    }

    if (!force && (!keyboard.isPersonal || Settings.instance().shouldKeepKeyboardClosed(tdlib.id(), getChatId(), messageId))) {
      keyboardWrapper.setVisibility(View.GONE);
      updateCommandButton(R.drawable.deproko_baseline_bots_keyboard_26);
      // updateButtonsY();
      return;
    }

    final boolean nggramKeyboardUp = getKeyboardState();
    final int nggramSlideFrom = nggramPanelSlideFrom();
    if (emojiShown) {
      commandsState = emojiState;
      forceCloseEmojiKeyboard();
    } else {
      commandsState = getKeyboardState();
    }

    keyboardWrapper.setVisibility(View.VISIBLE);
    // updateButtonsY();
    setCommandsShown(true);

    if (commandsState) {
      updateCommandButton(R.drawable.baseline_keyboard_24);
      if (nggramKeyboardUp) { // NGgram: from the emoji panel there's no keyboard to wait for: that froze the screen for half a second
        keyboardLayout.hideKeyboard(inputView);
      }
    } else {
      updateCommandButton(R.drawable.baseline_direction_arrow_down_24);
    }
    nggramSlidePanelIn(nggramSlideFrom); // NGgram
  }

  private float prevButtonsY;

  // NGgram: Material 3 Expressive input bar. The bar keeps the surface color; the emoji button,
  // the text and the attach buttons sit on a surfaceContainerHigh field (40dp tall on one line,
  // 20dp corners that stay 20dp as it grows, 8dp side margins). The text is bodyLarge, one line
  // centred, and keeps 16dp from the field's end (NggramM3Composer). The trailing record or send
  // button is a 40dp filled circle outside the field; the record button morphs into the send one.

  private final class NggramInputFieldBackground extends android.graphics.drawable.Drawable {
    private final android.graphics.RectF rect = new android.graphics.RectF();

    @Override
    public void draw (@NonNull Canvas c) {
      Rect bounds = getBounds();
      final boolean frosted = nggramUnderBox > 0; // the row draws the surface (NggramBoxBackground)
      if (!frosted) {
        c.drawRect(bounds, Paints.fillingPaint(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE)));
      }
      final float verticalInset = (Screen.dp(49f) - Screen.dp(com.dpkydv.nggram.appearance.NggramExpressiveC.ICON_BUTTON_BOX)) / 2f;
      final float start = com.dpkydv.nggram.appearance.NggramM3Chat.fieldStart();
      // The end follows the send button in when there is no record button (the text keeps its 16dp from the send slot)
      final float end = nggramFieldEndPx();
      final boolean rtl = Lang.rtl();
      // The M3 disabled field while the chat does not let the user write
      int fieldColor = com.dpkydv.nggram.appearance.NggramM3Composer.fieldColor(BitwiseUtils.hasFlag(inputBlockFlags, FLAG_INPUT_TEXT_DISABLED));
      if (frosted) {
        fieldColor = com.dpkydv.nggram.appearance.NggramExpressive.withAlpha(fieldColor, .72f);
      }
      // While the reply, edit or link preview block shows above, the field joins it: 2dp gap, 4dp top corners.
      final float connect = replyBarView != null ? MathUtils.clamp(getReplyOffset() / (float) Screen.dp(48f)) : 0f;
      final float topInset = verticalInset + (Screen.dp(2f) - verticalInset) * connect;
      rect.set(bounds.left + (rtl ? end : start), bounds.top + topInset, bounds.right - (rtl ? start : end), bounds.bottom - verticalInset);
      if (rect.width() <= 0f || rect.height() <= 0f) {
        return;
      }
      // 20dp corners: a full pill on one line (40dp), the same 20dp corners as the field grows, not a stretched pill
      final float radius = Math.min(Screen.dp(com.dpkydv.nggram.appearance.NggramExpressive.CORNER_L_INC), rect.height() / 2f);
      if (connect <= 0f) {
        c.drawRoundRect(rect, radius, radius, Paints.fillingPaint(fieldColor));
      } else {
        final float topRadius = radius + (Math.min(Screen.dp(4f), radius) - radius) * connect;
        radii[0] = radii[1] = radii[2] = radii[3] = topRadius;
        radii[4] = radii[5] = radii[6] = radii[7] = radius;
        path.rewind();
        path.addRoundRect(rect, radii, android.graphics.Path.Direction.CW);
        c.drawPath(path, Paints.fillingPaint(fieldColor));
      }
    }

    private final float[] radii = new float[8];
    private final android.graphics.Path path = new android.graphics.Path();

    @Override
    public void setAlpha (int alpha) { }

    @Override
    public void setColorFilter (@Nullable android.graphics.ColorFilter colorFilter) { }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity () {
      return android.graphics.PixelFormat.OPAQUE;
    }
  }

  private static void nggramStyleInputIcon (@Nullable ImageView view) {
    if (view == null) {
      return;
    }
    final int contentColor = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE_VARIANT);
    // M3E standard icon button: a 40dp onSurfaceVariant state layer, a circle under the finger too (squarer, it stuck
    // out of the message box's round end). The themed helper re-reads the role on every press, so day / night switches
    // keep the right state layer.
    com.dpkydv.nggram.appearance.NggramAppMotion.roundIconButton(view);
    if (com.dpkydv.nggram.appearance.NggramExpressive.surfaceHeader()) {
      view.setColorFilter(contentColor);
    }
  }

  private void updateButtonsY () {
    final int nggramRow = nggramComposerRowPx != 0 ? nggramComposerRowPx : Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()); // NGgram: the size the views were laid out with, not the setting's newest value
    float y = bottomWrap.getTop() + (inputView != null ? inputView.getBottom() : nggramRow) - nggramRow - getKeyboardOffset();

    final float shown = y + nggramImeOffset; // NGgram: riding on the keyboard (not a new place for the frame callbacks below)
    sendButton.setTranslationY(shown);
    emojiButton.setTranslationY(shown);
    attachButtons.setTranslationY(shown);
    nggramTypingAttach.setTranslationY(shown);
    messageSenderButton.setTranslationY(shown);

    if (prevButtonsY != y) {
      prevButtonsY = y;
      if (nggramIsPanelMoving()) {
        nggramOnBarsMoved(); // NGgram: a step, as in updateReplyView
      } else {
        onMessagesFrameChanged();
      }
      updateRecordLayout();
    }
    nggramUpdateSnackbarRoom(); // NGgram: the message box grew or shrank (more lines, the keyboard)
  }

  private long scheduledKeyboardMessageId;
  private TdApi.ReplyMarkupShowKeyboard scheduledKeyboard;

  private void clearScheduledKeyboard () {
    scheduledKeyboardMessageId = 0;
    scheduledKeyboard = null;
  }

  public void showKeyboard (long messageId, TdApi.ReplyMarkupShowKeyboard markup) {
    if (false && !isFocused() && commandsMessageId != messageId) { // Смотрится как говно
      scheduledKeyboardMessageId = messageId;
      scheduledKeyboard = markup;
    } else {
      openCommandsKeyboard(messageId, markup, false, false);
    }
  }

  @Override
  public void onCommandPressed (String command) {
    pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) ->
      sendText(command, false, true, false, sendOptions)
    );
  }

  @Override
  public void onRequestPoll (boolean oneTime, boolean forceQuiz, boolean forceRegular) {
    if (chat != null && tdlib.canSendPolls(chat.id)) {
      CreatePollController c = new CreatePollController(context, tdlib);
      c.setArguments(new CreatePollController.Args(chat.id, getMessageTopicId(getCurrentReplyId()), getInputSuggestedPostInfo(null), this, forceQuiz, forceRegular));
      navigateTo(c);
    }
  }

  @Override
  public boolean onSendPoll (CreatePollController context, long chatId, @Nullable TdApi.MessageTopic topicId, TdApi.InputMessagePoll poll, TdApi.MessageSendOptions sendOptions, RunnableData<TdApi.Message> after) {
    if (getChatId() == chatId && matchesTopic(topicId)) {
      send(poll, true, sendOptions, after);
      return true;
    }
    return false;
  }

  @Override
  public boolean areScheduledOnly (CreatePollController context) {
    return areScheduledOnly();
  }

  @Override
  public TdApi.ChatList provideChatList (CreatePollController context) {
    return openedFromChatList;
  }

  @Nullable
  public TdApi.ChatList chatList () {
    return openedFromChatList;
  }

  @Override
  public void onRequestContact (final boolean oneTime) {
    if (chat != null && ChatId.isPrivate(getChatId())) {
      AlertDialog.Builder builder = new AlertDialog.Builder(context(), Theme.dialogTheme());
      builder.setTitle(Lang.getString(R.string.ShareYourPhoneNumberTitle));
      builder.setMessage(Lang.getString(R.string.ShareYourPhoneNumberDesc, tdlib.chatTitle(chat)));
      builder.setPositiveButton(Lang.getOK(), (dialog, which) -> {
        shareMyContact(true);
        if (oneTime) {
          onDestroyCommandKeyboard();
        }
      });
      builder.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
      showAlert(builder);
    }
  }

  @Override
  public void onRequestLocation (final boolean oneTime) {
    if (chat != null && ChatId.isPrivate(chat.id)) {
      AlertDialog.Builder builder = new AlertDialog.Builder(context(), Theme.dialogTheme());
      builder.setTitle(Lang.getString(R.string.ShareYourLocation));
      builder.setMessage(Lang.getString(R.string.ShareYouLocationInfo));
      builder.setPositiveButton(Lang.getOK(), (dialog, which) -> shareCurrentLocation(oneTime));
      builder.setNegativeButton(Lang.getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
      showAlert(builder);
    }
  }

  private GoogleApiClient googleClient;

  private void closeGoogleClient () {
    if (googleClient != null) {
      try {
        googleClient.disconnect();
      } catch (Throwable t) {
        Log.w("GoogleApiClient throws", t);
      }
      googleClient = null;
    }
  }

  private boolean currentShareLocationDestroyKeyboard;
  private long currentShareLocationChatId;

  @SuppressWarnings("deprecation")
  private void shareCurrentLocation (final boolean destroyKeyboard) {
    currentShareLocationDestroyKeyboard = destroyKeyboard;
    currentShareLocationChatId = getChatId();

    if (context().checkLocationPermissions(false) != PackageManager.PERMISSION_GRANTED) {
      context().requestLocationPermission(false, false, null);
      return;
    }

    try {
      if (googleClient == null) {
        GoogleApiClient.Builder b = new GoogleApiClient.Builder(context());
        b.addApi(LocationServices.API);
        googleClient = b.build();
        googleClient.connect();
      }

      final LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder()
        .addLocationRequest(LocationRequest.create())
        .setAlwaysShow(true);
      final LocationSettingsRequest request = builder.build();
      final PendingResult<LocationSettingsResult> result =
        LocationServices.SettingsApi.checkLocationSettings(googleClient, request);

      result.setResultCallback(result1 -> {
        final Status status = result1.getStatus();
        //final LocationSettingsStates state = result.getLocationSettingsStates();
        switch (status.getStatusCode()) {
          case LocationSettingsStatusCodes.RESOLUTION_REQUIRED: {
            try {
              status.startResolutionForResult(context(), Intents.ACTIVITY_RESULT_RESOLUTION_BOT);
            } catch (Throwable t) {
              getCustomCurrentLocation(destroyKeyboard, true, false);
            }
            break;
          }
          case LocationSettingsStatusCodes.SUCCESS: {
            getCurrentLocation(destroyKeyboard, googleClient);
            break;
          }
          case LocationSettingsStatusCodes.SETTINGS_CHANGE_UNAVAILABLE:
          default: {
            getCurrentLocation(destroyKeyboard, googleClient);
            break;
          }
        }
      });
    } catch (Throwable t) {
      shareCurrentLocation(destroyKeyboard, null);
    }
  }

  public void sendPickedLocation (TdApi.Location location, final TdApi.MessageSendOptions sendOptions) {
    if (getChatId() == currentShareLocationChatId) {
      send(new TdApi.InputMessageLocation(location), true, sendOptions, null);
      if (currentShareLocationDestroyKeyboard) {
        onDestroyCommandKeyboard();
      }
    }
  }

  private void shareCurrentLocation (final boolean destroyKeyboard, Location location) {
    if (getChatId() == currentShareLocationChatId) {
      send(new TdApi.InputMessageLocation(new TdApi.Location(location.getLatitude(), location.getLongitude(), location.getAccuracy())), true, Td.newSendOptions(), null);
      if (destroyKeyboard) {
        onDestroyCommandKeyboard();
      }
    }
  }

  private void getCustomCurrentLocation (final boolean destroyKeyboard, boolean byError, boolean byTimeout) {
    if (getChatId() == currentShareLocationChatId) {
      AlertDialog.Builder builder = new AlertDialog.Builder(context(), Theme.dialogTheme());
      builder.setTitle(Lang.getString(R.string.AppName));
      builder.setMessage(Lang.getString(R.string.DetectLocationError));
      builder.setPositiveButton(Lang.getOK(), (dialog, which) -> dialog.dismiss());
      builder.setNegativeButton(Lang.getString(R.string.ShareYouLocationUnableManually), (dialog, which) -> pickCustomCurrentLocation(destroyKeyboard));
      showAlert(builder);
    }
  }

  private void pickCustomCurrentLocation (final boolean destroyKeyboard) {
    MediaLayout mediaLayout = new MediaLayout(this);
    mediaLayout.init(MediaLayout.MODE_LOCATION, this);
    mediaLayout.show();
    // TODO run MediaLayout with only map available
  }

  private void getCurrentLocation (final boolean destroyKeyboard, @Nullable GoogleApiClient client) {
    if (client != null && USE_GOOGLE_LOCATION) {
      getCurrentLocationViaGoogleApiClient(destroyKeyboard);
    } else {
      shareCurrentLocationViaManager(destroyKeyboard);
    }
  }

  private static final long LOCATION_MAX_WAIT_TIME = 3000L;
  private static final boolean USE_GOOGLE_LOCATION = true;
  private static final boolean USE_LAST_KNOWN_LOCATION = false;

  @SuppressWarnings("deprecation")
  private void getCurrentLocationViaGoogleApiClient (final boolean destroyKeyboard) {
    final CancellableRunnable[] timeout = new CancellableRunnable[1];
    final boolean[] sent = new boolean[1];
    final LocationListener listener = location -> {
      timeout[0].cancel();
      if (!sent[0]) {
        sent[0] = true;
        shareCurrentLocation(destroyKeyboard, location);
      }
    };
    timeout[0] = new CancellableRunnable() {
      @Override
      public void act () {
        if (!sent[0]) {
          sent[0] = true;
          try {
            LocationServices.FusedLocationApi.removeLocationUpdates(googleClient, listener);
          } catch (Throwable t) {
            Log.w("Error removeLocationUpdates", t);
          }
          try {
            LocationServices.getFusedLocationProviderClient((Context) context())
              .getLastLocation()
              .addOnCompleteListener(task ->
                shareLastLocation(destroyKeyboard, task.isSuccessful() ? task.getResult() : null)
              );
          } catch (Throwable t) {
            Log.w("getLastLocation error", t);
            shareLastLocation(destroyKeyboard, null);
          }
        }
      }
    };
    UI.post(timeout[0], LOCATION_MAX_WAIT_TIME);
    try {
      LocationRequest request = LocationRequest.create().setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY).setExpirationDuration(LOCATION_MAX_WAIT_TIME).setNumUpdates(1).setMaxWaitTime(5000L);
      LocationServices.FusedLocationApi.requestLocationUpdates(googleClient, request, listener);
    } catch (SecurityException ignored) {
      sent[0] = true;
      shareCurrentLocationViaManager(destroyKeyboard);
    } catch (Throwable t) {
      Log.w("requestLocationUpdates error", t);
      sent[0] = true;
      shareCurrentLocationViaManager(destroyKeyboard);
    }
  }

  private void shareLastLocation (boolean destroyKeyboard, @Nullable Location location) {
    if (location == null && USE_LAST_KNOWN_LOCATION) {
      location = U.getLastKnownLocation(context(), false);
    }
    if (location != null) {
      shareCurrentLocation(destroyKeyboard, location);
    } else {
      getCustomCurrentLocation(destroyKeyboard, false, true);
    }
  }

  private void shareCurrentLocationViaManager (final boolean destroyKeyboard) {
    try {
      final LocationManager manager = (LocationManager) context().getSystemService(Context.LOCATION_SERVICE);

      final CancellableRunnable[] timeout = new CancellableRunnable[1];
      final boolean[] sent = new boolean[1];
      final android.location.LocationListener listener = new android.location.LocationListener() {
        @Override
        public void onLocationChanged (Location location) {
          timeout[0].cancel();
          try {
            manager.removeUpdates(this);
          } catch (SecurityException ignored) { }
            catch (Throwable t) {
            Log.w("removeUpdates failed. Probable resource leak", t);
          }
          if (!sent[0]) {
            sent[0] = true;
            shareCurrentLocation(destroyKeyboard, location);
          }
        }

        @Override
        public void onStatusChanged (String provider, int status, Bundle extras) { }

        @Override
        public void onProviderEnabled (String provider) { }

        @Override
        public void onProviderDisabled (String provider) { }
      };
      timeout[0] = new CancellableRunnable() {
        @Override
        public void act () {
          if (!sent[0]) {
            sent[0] = true;
            Location location = USE_LAST_KNOWN_LOCATION ? U.getLastKnownLocation(context(), true) : null;
            if (location != null) {
              shareCurrentLocation(destroyKeyboard, location);
            } else {
              getCustomCurrentLocation(destroyKeyboard, false, true);
            }
          }
        }
      };
      UI.post(timeout[0], LOCATION_MAX_WAIT_TIME);
      manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1, 0, listener);
      manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1, 0, listener);
    } catch (SecurityException ignored) {
      getCustomCurrentLocation(destroyKeyboard, true, false);
    } catch (Throwable t) {
      Log.w("Error occured", t);
      getCustomCurrentLocation(destroyKeyboard, true, false);
    }
  }

  @Override
  public void onDestroyCommandKeyboard () {
    clearScheduledKeyboard();
    closeCommandsKeyboardImpl(true, false, true);
    updateCommandButton(R.drawable.deproko_baseline_bots_command_26);
    if (commandsMessageId != 0) {
      botHelper.onDestroyKeyboard(commandsMessageId);
    }
    setCustomBotPlaceholder(null);
  }

  private String customBotPlaceholder;

  public void setCustomBotPlaceholder (@Nullable String customPlaceholder) {
    if (!StringUtils.equalsOrBothEmpty(this.customBotPlaceholder, customPlaceholder)) {
      this.customBotPlaceholder = customPlaceholder;
      updateInputHint();
    }
  }

  private String customCaptionPlaceholder;

  public void setCustomCaptionPlaceholder (@Nullable String customPlaceholder) {
    if (!StringUtils.equalsOrBothEmpty(this.customCaptionPlaceholder, customPlaceholder)) {
      this.customCaptionPlaceholder = customPlaceholder;
      updateInputHint();
    }
  }

  private String getCustomInputPlaceholder () {
    if (nggramTopicClosedForMe) { // NGgram
      return Lang.getString(R.string.NggramTopicClosed);
    }
    if (!StringUtils.isEmpty(customBotPlaceholder)) {
      return customBotPlaceholder;
    } else if (!StringUtils.isEmpty(customCaptionPlaceholder)) {
      return customCaptionPlaceholder;
    }
    if (nggramStartsBotTopic()) {
      return Lang.getString(R.string.NggramBotTopicPlaceholder); // NGgram
    }
    // NGgram: who charges Stars for each message
    long nggramStars = chat != null ? com.dpkydv.nggram.chats.NggramPaidMessages.starsPerMessage(tdlib, chat.id) : 0;
    if (canSendMessageToUser instanceof TdApi.CanSendMessageToUserResultUserHasPaidMessages) {
      nggramStars = ((TdApi.CanSendMessageToUserResultUserHasPaidMessages) canSendMessageToUser).outgoingPaidMessageStarCount;
    }
    if (nggramStars > 0) {
      return Lang.getString(R.string.NggramPaidPlaceholder, nggramStars);
    }
    return null;
  }

  @Override
  protected void onTranslationChanged (float newTranslationX) {
    context().reactionsOverlayManager().setControllerTranslationX((int) newTranslationX);
  }

  @Override
  public void onResizeCommandKeyboard (int size) {
    // updateButtonsY();
  }

  // Silent mode

  public int getHorizontalInputPadding () {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive: the icon buttons keep the field's end margin when there is no record button
      return attachButtons.getVisibleChildrenWidth() + attachButtons.getPaddingLeft() + attachButtons.getPaddingRight() + (canSelectSender() ? Screen.dp(47) : 0);
    }
    return attachButtons.getVisibleChildrenWidth() + (canSelectSender() ? Screen.dp(47) : 0);
  }

  private void updateSilentButton (boolean visible) {
    if (Config.NEED_SILENT_BROADCAST) {
      commandButton.setTranslationX(nggramAttachShift(visible ? 0 : silentButton.getLayoutParams().width));
      if (silentButton.setVisible(visible)) {
        attachButtons.updatePivot();
      }
      if (visible) {
        silentButton.forceState(tdlib.chatDefaultDisableNotifications(getChatId()));
      }
    }
  }

  public boolean obtainSilentMode () {
    return tdlib.chatDefaultDisableNotifications(getChatId());
  }

  // pinned messages

  private void pinUnpinMessage (TGMessage m, boolean pin) {
    long chatId = m.getMessage().chatId;
    if (chatId == 0) {
      return;
    }
    if (!pin) {
      m.iterate(message -> {
        if (message.isPinned != pin) {
          TdApi.Function<TdApi.Ok> function = pin ?
            new TdApi.PinChatMessage(getChatId(), message.id, false, false) :
            new TdApi.UnpinChatMessage(getChatId(), message.id);
          tdlib.send(function, tdlib.typedOkHandler());
        }
      }, false);
      return;
    }
    if (tdlib.isSelfChat(getChatId())) {
      tdlib.send(new TdApi.PinChatMessage(chatId, m.getSmallestId(), false, false), tdlib.typedOkHandler());
      return;
    }
    int hintRes;
    ListItem item;
    switch (ChatId.getType(chatId)) {
      case TdApi.ChatTypePrivate.CONSTRUCTOR:
      case TdApi.ChatTypeSecret.CONSTRUCTOR: {
        hintRes = R.string.PinMessageInChat;
        item = new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_notifyMembers, 0, Lang.getStringBold(R.string.PinMessageOther, tdlib.chatTitle(chatId, false, true)), true);
        break;
      }
      case TdApi.ChatTypeBasicGroup.CONSTRUCTOR:
      case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
        boolean isChannel = tdlib.isChannel(getChatId());
        hintRes = isChannel ? R.string.PinMessageInThisChannel : R.string.PinMessageInThisGroup;
        item = new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_notifyMembers, 0, isChannel ? R.string.PinNotify2 : R.string.PinNotify, true);
        break;
      }
      default:
        throw new RuntimeException();
    }
    showSettings(new SettingsWrapBuilder(R.id.btn_messagePin)
      .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, hintRes)
      ).setIntDelegate((id, result) -> {
        boolean checkbox = result.get(R.id.btn_notifyMembers) != 0;
        boolean isUserChat = ChatId.isUserChat(chatId);
        boolean disableNotification = !isUserChat && !checkbox;
        boolean onlyForSelf = isUserChat && !checkbox;
        tdlib.send(new TdApi.PinChatMessage(chatId, m.getSmallestId(), disableNotification, onlyForSelf), tdlib.typedOkHandler());
      })
    .setRawItems(new ListItem[] {item}).setSaveStr(R.string.Pin));
  }

  public void showHidePinnedMessage (boolean show, @Nullable TdApi.Message message) {
    if (show) {
      pinnedMessagesBar.setCollapseButtonVisible(false);
      pinnedMessagesBar.setContextChatId(getChatId() != getHeaderChatId() ? getHeaderChatId() : 0);
      pinnedMessagesBar.setMessage(tdlib, message);
    }
    topBar.setItemVisible(pinnedMessagesItem, show, isFocused());
  }

  public void showHidePinnedMessages (boolean show, MessageListManager messageList) {
    showHidePinnedMessages(show, messageList, false);
  }

  // NGgram: while this chat isn't focused (it slides in, or another screen covers it) the pinned bar doesn't show, hide
  // or change lists mid-slide: the last such change waits and is applied once the chat is focused (nggramOnFocusSettled),
  // animated as Telegram X does for a focused chat. {@code now}: the bar from the cache (MessagesManager), set while the
  // chat is set up, before it slides in: shown at once, without animation.
  private boolean nggramPinnedPending, nggramPinnedPendingShow;
  private @Nullable MessageListManager nggramPinnedPendingList;

  public void showHidePinnedMessages (boolean show, MessageListManager messageList, boolean now) {
    if (arePinnedMessages()) {
      if (!show)
        navigateBack();
      return;
    }
    if (!now && !isFocused()) {
      nggramPinnedPending = true;
      nggramPinnedPendingShow = show;
      nggramPinnedPendingList = messageList;
      return;
    }
    nggramPinnedPending = false;
    nggramPinnedPendingList = null;
    if (show) {
      pinnedMessagesBar.setCollapseButtonVisible(true);
      pinnedMessagesBar.setContextChatId(getChatId() != getHeaderChatId() ? getHeaderChatId() : 0);
      pinnedMessagesBar.setMessageList(messageList);
    }
    topBar.setItemVisible(pinnedMessagesItem, show, !now && isFocused());
  }

  private void nggramFlushPinned () {
    if (!nggramPinnedPending) {
      return;
    }
    final boolean show = nggramPinnedPendingShow;
    final MessageListManager list = nggramPinnedPendingList;
    nggramPinnedPending = false;
    nggramPinnedPendingList = null;
    if (show && (list == null || manager == null || list != manager.nggramPinnedList())) {
      return; // that list is gone meanwhile (the chat was set up again)
    }
    showHidePinnedMessages(show, list, false);
  }

  private void dismissPinnedMessage () {
    if (!canPinAnyMessage(false)) { // Just hide locally.
      manager.dismissPinnedMessage();
      return;
    }
    int pinnedCount = manager.getPinnedMessageCount();
    if (pinnedCount == ListManager.COUNT_UNKNOWN) {
      return;
    }
    // NGgram M3E: one pin in Saved Messages is the confirm sheet ([Cancel] [Unpin message]): a headline and supporting
    // text for it (Telegram X shows the tile alone); Expressive design off is unchanged
    final boolean nggramConfirm = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && pinnedCount == 1 && isSelfChat();
    // NGgram M3E: several pins in Saved Messages are the same confirm sheet: "Unpin N messages?" is its headline
    final boolean nggramConfirmMany = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() && pinnedCount > 1 && isSelfChat();
    showOptions(new Options.Builder()
      .title(nggramConfirm ? Lang.getString(R.string.NggramConfirmUnpinMessage) : nggramConfirmMany ? Lang.plural(R.string.UnpinXMessages, pinnedCount) : null)
      .info(nggramConfirmMany ? Lang.getString(R.string.NggramConfirmUnpinMessagesText) : pinnedCount > 1 ? Lang.pluralBold(R.string.UnpinXMessages, pinnedCount) : nggramConfirm ? Lang.getString(R.string.NggramConfirmUnpinMessageText) : null)
      .item(canPinAnyMessage(false) ? new OptionItem.Builder()
        .id(R.id.btn_unpinMessage)
        .name(Lang.getString(pinnedCount == 1 ? R.string.UnpinMessage : R.string.UnpinMessagesConfirm))
        .color(OptionColor.RED)
        .icon(R.drawable.deproko_baseline_pin_undo_24)
        .build() : null
      )
      .item(!isSelfChat() && !nggramInChannelTopic() ? new OptionItem.Builder() // NGgram: hiding is per chat: it would hide other people's pins too
        .id(R.id.btn_dismissForSelf)
        .name(R.string.HideForYourself)
        .icon(R.drawable.baseline_close_24)
        .build() : null)
      .cancelItem()
      .build(),
      (itemView, id) -> {
        if (id == R.id.btn_unpinMessage) {
          // NGgram: the bar has only this topic's or person's pins, so only those are unpinned
          tdlib.send(nggramInChannelTopic() ? new TdApi.UnpinAllDirectMessagesChatTopicMessages(getChatId(), ((TdApi.MessageTopicDirectMessages) messageTopicId).directMessagesChatTopicId) :
            nggramInForumTopic() ? new TdApi.UnpinAllForumTopicMessages(getChatId(), ((TdApi.MessageTopicForum) messageTopicId).forumTopicId) :
            new TdApi.UnpinAllChatMessages(getChatId()), tdlib.typedOkHandler());
        } else if (id == R.id.btn_dismissForSelf) {
          manager.dismissPinnedMessage();
        }
        return true;
      }
    );
  }

  public void onMessageChanged (long chatId, long messageId, TdApi.MessageContent content) {
    if (isEditingMessage() && editContext.checkMessage(chatId, messageId)) {
      if (!editContext.messageProperties.canBeEdited) {
        closeEdit(false);
      } else {
        TdApi.MessageContent oldContent = editContext.message.content;
        editContext.message.content = content;
        updateReplyBarVisibility(true);
        // This is required because we work with a reference from TGMessage, not a copy.
        editContext.message.content = oldContent;
      }
    }
    if (reply != null && reply.quote != null && reply.message.message.chatId == chatId && reply.message.message.id == messageId) {
      // NGgram: the replied message was edited, so the quote moves with its text, or goes if the text is gone.
      TdApi.InputTextQuote quote = com.dpkydv.nggram.chats.NggramQuote.check(reply.quote, content);
      if (!Td.equalsTo(quote, reply.quote)) {
        setReplyInfo(new ReplyInfo(tdlib, reply.message, quote, reply.checklistTaskId, reply.pollOptionId), true);
        saveDraft();
      }
    }
  }

  public void onInlineTranslationChanged (long chatId, long messageId, TdApi.FormattedText text) {

  }

  public void onMessagesDeleted (long chatId, long[] messageIds) {
    if (isEditingMessage() && editContext.getExistingMessage().chatId == chatId && ArrayUtils.indexOf(messageIds, editContext.getExistingMessage().id) != -1) {
      closeEdit(false);
    }
  }

  @Override
  public void onMessageThreadReplyCountChanged (long chatId, TdApi.MessageTopic topicId, int replyCount) {
    if (messageThread != null && messageThread.belongsTo(chatId, topicId)) {
      updateMessageThreadSubtitle();
    }
  }

  @Override
  public void onMessageThreadReadInbox (long chatId, TdApi.MessageTopic topicId, long lastReadInboxMessageId, int remainingUnreadCount) {
    if (messageThread != null && messageThread.belongsTo(chatId, topicId)) {
      updateCounters(true);
    }
  }

  @Override
  public void onMessageThreadDeleted (long chatId, TdApi.MessageTopic topicId) {
    if (messageThread != null && messageThread.belongsTo(chatId, topicId)) {
      forceFastAnimationOnce();
      navigateBack();
    }
  }

  // Live location

  private View liveLocationView;
  private CollapseListView.Item liveLocationItem;
  private LiveLocationHelper liveLocation;

  @Override
  public boolean onBeforeVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {
    return isFocused();
  }

  @Override
  public void onAfterVisibilityStateChanged (LiveLocationHelper helper, boolean isVisible, boolean willAnimate) {

  }

  @Override
  public void onApplyVisibility (LiveLocationHelper helper, boolean isVisible, float visibilityFactor, boolean finished) {
    topBar.forceItemVisibility(liveLocationItem, isVisible, visibilityFactor);
  }

  // Action bar

  private void dismissActionBar () {
    tdlib.send(new TdApi.RemoveChatActionBar(getChatId()), tdlib.typedOkHandler());
  }

  private boolean needActionBar () {
    return !(inPreviewMode || isInForceTouchMode() || areScheduledOnly() || messageThread != null);
  }

  private TopBarView.Item newAddContactItem (long chatId) {
    return new TopBarView.Item(R.id.btn_addContact, R.string.AddContact, v -> {
      tdlib.ui().addContact(this, tdlib.chatUser(chatId));
    });
  }

  private TopBarView.Item newUnarchiveItem (long chatId) {
    return new TopBarView.Item(R.id.btn_unarchiveChat, R.string.UnarchiveUnmute, v -> {
      tdlib.send(new TdApi.AddChatToList(chatId, new TdApi.ChatListMain()), tdlib.typedOkHandler());
      TdApi.ChatNotificationSettings settings = tdlib.chatSettings(chatId);
      if (settings != null) {
        TdApi.ChatNotificationSettings newSettings = new TdApi.ChatNotificationSettings(
          true, 0,
          settings.useDefaultSound, settings.soundId,
          settings.useDefaultShowPreview, settings.showPreview,
          settings.useDefaultMuteStories, settings.muteStories,
          settings.useDefaultStorySound, settings.storySoundId,
          settings.useDefaultShowStoryPoster, settings.showStoryPoster,
          settings.useDefaultDisablePinnedMessageNotifications, settings.disablePinnedMessageNotifications,
          settings.useDefaultDisableMentionNotifications, settings.disableMentionNotifications
        );
        tdlib.send(new TdApi.SetChatNotificationSettings(chatId, newSettings), tdlib.typedOkHandler());
      }
    });
  }

  private TopBarView.Item newReportItem (long chatId, boolean isBlock) {
    return new TopBarView.Item(R.id.btn_reportChat, isBlock ? R.string.BlockContact : R.string.ReportSpam, v -> {
      showSettings(new SettingsWrapBuilder(R.id.btn_reportSpam)
        .nggramSetHeadline(0, Lang.getString(R.string.NggramConfirmReportSpam)) // NGgram M3E (Expressive design only)
        .addHeaderItem(new ListItem(ListItem.TYPE_INFO, 0, 0, Lang.getStringBold(R.string.ReportChatSpam, chat.title), false))
        .setRawItems(getChatUserId() != 0 ? new ListItem[] {
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_reportSpam, 0, R.string.ReportSpam, true),
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_removeChatFromList, 0, R.string.DeleteChat, true),
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_blockSender, 0, R.string.BlockUser, true),
        } : new ListItem[] {
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_reportSpam, 0, R.string.ReportSpam, true),
          new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_removeChatFromList, 0, R.string.DeleteChat, true)
        })
        .setIntDelegate((id, result) -> {
          if (id != R.id.btn_reportSpam || chatId != getChatId() || !isFocused()) {
            return;
          }

          boolean reportSpam = result.get(R.id.btn_reportSpam) != 0;
          boolean deleteChat = result.get(R.id.btn_removeChatFromList) != 0;
          boolean blockSender = result.get(R.id.btn_blockSender) != 0;

          if (!reportSpam && !deleteChat && !blockSender) {
            return;
          }

          if (blockSender) {
            tdlib.blockSender(tdlib.sender(chat.id), new TdApi.BlockListMain(), tdlib.okHandler());
          }

          if (reportSpam) {
            tdlib.send(new TdApi.ReportChat(getChatId(), null, null, null), tdlib.errorHandler());
          }
          if (deleteChat) {
            deleteAndLeave();
          }
        })
        .setSaveStr(R.string.Done)
        .setSaveColorId(ColorId.textNegative));
    }).setIsNegative();
  }

  private void checkJoinRequests (TdApi.ChatJoinRequestsInfo info) {
    if (!needActionBar())
      return;

    if (info == null || info.totalCount == 0 || (chat != null && tdlib.settings().isRequestsDismissed(chat.id, info))) {
      topBar.setItemVisible(requestsItem, false, isFocused());
    } else {
      if (info.totalCount > 0) {
        tdlib.settings().restoreRequests(chat.id, true);
      }

      requestsView.setInfo(info, isFocused());
      topBar.setItemVisible(requestsItem, true, isFocused());
    }
  }

  // NGgram: Telegram's bar for the bot connected to Telegram Business: its name, Pause or Resume, and Remove

  private com.dpkydv.nggram.business.NggramBusinessBotBar nggramBizBotBar;
  private CollapseListView.Item nggramBizBotItem;

  private void nggramCheckBusinessBotBar () {
    if (!needActionBar() || nggramBizBotBar == null || nggramBizBotItem == null) {
      return;
    }
    final TdApi.Chat chat = tdlib.chat(getChatId());
    final TdApi.BusinessBotManageBar bar = chat != null ? chat.businessBotManageBar : null;
    if (bar != null) {
      nggramBizBotBar.setBot(tdlib, chat.id, bar);
    }
    topBar.setItemVisible(nggramBizBotItem, bar != null, isFocused());
  }

  @Override
  public void onChatBusinessBotManageBarChanged (long chatId, @Nullable TdApi.BusinessBotManageBar botManageBar) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        nggramCheckBusinessBotBar();
      }
    });
  }

  private void checkActionBar () {
    if (!needActionBar())
      return;

    List<TopBarView.Item> items = new ArrayList<>();

    final long chatId = getChatId();
    TdApi.Chat chat = tdlib.chat(chatId);
    TdApi.ChatActionBar actionBar = chat != null ? chat.actionBar : null;
    if (actionBar != null) {
      switch (actionBar.getConstructor()) {
        case TdApi.ChatActionBarAddContact.CONSTRUCTOR: {
          items.add(newAddContactItem(chatId));
          break;
        }

        case TdApi.ChatActionBarReportSpam.CONSTRUCTOR: {
          TdApi.ChatActionBarReportSpam reportSpam = (TdApi.ChatActionBarReportSpam) actionBar;
          items.add(newReportItem(chatId, false));
          if (reportSpam.canUnarchive) {
            items.add(newUnarchiveItem(chatId));
          }
          break;
        }

        case TdApi.ChatActionBarReportAddBlock.CONSTRUCTOR: {
          TdApi.ChatActionBarReportAddBlock reportAddBlock = (TdApi.ChatActionBarReportAddBlock) actionBar;
          items.add(newReportItem(chatId, true));
          items.add(newAddContactItem(chatId));
          if (reportAddBlock.canUnarchive) {
            items.add(newUnarchiveItem(chatId));
          }
          break;
        }

        case TdApi.ChatActionBarInviteMembers.CONSTRUCTOR: {
          items.add(new TopBarView.Item(R.id.btn_invite, R.string.AddMember, v -> {
            ContactsController c = new ContactsController(context, tdlib);
            c.initWithMode(ContactsController.MODE_ADD_MEMBER);
            c.setAllowBots(true);
            c.setArguments(new ContactsController.Args(new SenderPickerDelegate() {
              @Override
              public boolean onSenderPick (ContactsController context, View view, TdApi.MessageSender senderId) {
                if (tdlib.isSelfSender(senderId)) {
                  return false;
                }

                tdlib.setChatMemberStatus(chat.id, senderId, new TdApi.ChatMemberStatusMember(), null, (ok, error, failedToAddMember) -> {
                  runOnUiThreadOptional(() -> {
                    if (!ok && error != null) {
                      context.context()
                        .tooltipManager()
                        .builder(view)
                        .show(context, tdlib, R.drawable.baseline_error_24, TD.toErrorString(error));
                    } else {
                      context.navigateBack();
                    }
                  });
                });

                return true;
              }
            }));
            c.setChatTitle(R.string.AddMember, chat.title);
            navigateTo(c);
          }));
          break;
        }

        case TdApi.ChatActionBarSharePhoneNumber.CONSTRUCTOR: {
          items.add(new TopBarView.Item(R.id.btn_shareMyContact, R.string.SharePhoneNumber, v -> {
            TdApi.User user = tdlib.myUser();
            if (user != null) {
              showOptions(TD.getUserName(user) + ", " + Strings.formatPhone(user.phoneNumber), new int[] {R.id.btn_shareMyContact, R.id.btn_cancel}, new String[] {Lang.getString(R.string.SharePhoneNumberAction), Lang.getString(R.string.Cancel)}, new int[] {OptionColor.BLUE, OptionColor.NORMAL}, new int[] {R.drawable.baseline_contact_phone_24, R.drawable.baseline_cancel_24}, (itemView, id1) -> {
                if (id1 == R.id.btn_shareMyContact) {
                  tdlib.send(new TdApi.SharePhoneNumber(tdlib.chatUserId(chatId)), tdlib.typedOkHandler());
                }
                return true;
              });
            }
          }));
          break;
        }
        case TdApi.ChatActionBarJoinRequest.CONSTRUCTOR: {
          TdApi.ChatActionBarJoinRequest joinRequest = (TdApi.ChatActionBarJoinRequest) actionBar;
          // TODO
          break;
        }
        case TdApi.ChatActionBarBotInvite.CONSTRUCTOR: {
          TdApi.ChatActionBarBotInvite botInvite = (TdApi.ChatActionBarBotInvite) actionBar;
          items.add(newReportItem(chatId, false));
          if (botInvite.canUnarchive) {
            items.add(newUnarchiveItem(chatId));
          }
          break;
        }
        default: {
          Td.assertChatActionBar_8cc14ec5();
          throw Td.unsupported(actionBar);
        }
      }
    }
    if (ChatId.isSecret(chatId)) {
      TdApi.SecretChat secretChat = tdlib.chatToSecretChat(chatId);
      if (secretChat != null && secretChat.state.getConstructor() == TdApi.SecretChatStateClosed.CONSTRUCTOR) {
        items.add(new TopBarView.Item(R.id.btn_delete, R.string.DeleteAndLeave, v -> {
          if (manager.isTotallyEmpty()) {
            deleteAndLeave();
          } else {
            tdlib.ui().showDeleteChatConfirm(this, getChatId());
          }
        }).setNoDismiss().setIsNegative());
      }
    }
    if (!items.isEmpty()) {
      actionView.setItems(items.toArray(new TopBarView.Item[0]));
    }
    topBar.setItemVisible(actionItem, !items.isEmpty(), isFocused());
  }

  // Callback shit

  private InlineResultButton currentSwitchPmButton;

  private void processSwitchPm (InlineResultButton button) {
    currentSwitchPmButton = button;
    tdlib.sendBotStartMessage(button.getUserId(), getChatId(), button.botStartParameter());
  }

  public void switchBackToSourcePmIfNeeded (TdApi.InlineKeyboardButtonTypeSwitchInline button) {
    if (currentSwitchPmButton != null) {
      TdApi.Chat chat = tdlib.chat(currentSwitchPmButton.getSourceChatId());
      TdApi.User user = tdlib.cache().user(currentSwitchPmButton.getUserId());
      if (chat != null && user != null) {
        tdlib.ui().openChat(this, chat, new TdlibUi.ChatOpenParameters().shareItem(new TGSwitchInline(Td.primaryUsername(user), button.query)));
      }
    }
  }

  private void clearSwitchPmButton () {
    currentSwitchPmButton = null;
  }

  public void checkSwitchPm (TdApi.Message msg) {
    if (currentSwitchPmButton != null && msg.replyMarkup != null && msg.replyMarkup.getConstructor() == TdApi.ReplyMarkupInlineKeyboard.CONSTRUCTOR) {
      TdApi.ReplyMarkupInlineKeyboard keyboard = (TdApi.ReplyMarkupInlineKeyboard) msg.replyMarkup;
      for (TdApi.InlineKeyboardButton[] row : keyboard.rows) {
        for (TdApi.InlineKeyboardButton button : row) {
          if (button.type.getConstructor() == TdApi.InlineKeyboardButtonTypeSwitchInline.CONSTRUCTOR) {
            switchBackToSourcePmIfNeeded((TdApi.InlineKeyboardButtonTypeSwitchInline) button.type);
            break;
          }
        }
      }
    }
  }

  public void onSwitchPm (InlineResultButton button) {
    tdlib.sendBotStartMessage(button.getUserId(), getChatId(), button.botStartParameter());
    inputView.setText("");
  }

  public void openGame (long ownerUserId, TdApi.Game game, final String url, TdApi.Message message) {
    TdApi.User user = tdlib.cache().user(ownerUserId);
    GameController controller = new GameController(context, tdlib);
    controller.setArguments(new GameController.Args(user != null ? user.id : 0, game, user != null ? "@" + Td.primaryUsername(user) : "Game", url, message, this));
    /*PopupLayout popupLayout = new PopupLayout(getContext());
    popupLayout.init(true);
    popupLayout.showSimplePopupView(controller.getWrap(), Screen.currentHeight());*/
    navigateTo(controller);
  }

  public void switchInline (long viaBotUserId, final TdApi.InlineKeyboardButtonTypeSwitchInline switchInline) {
    if (chat == null) {
      return;
    }
    final TdApi.User user = viaBotUserId != 0 ? tdlib.cache().user(viaBotUserId) : tdlib.chatUser(chat);
    if (user == null || !Td.hasUsername(user)) {
      return;
    }

    final String username = Td.primaryUsername(user);

    if (switchInline.targetChat.getConstructor() == TdApi.TargetChatCurrent.CONSTRUCTOR && canWriteMessages() && hasSendMessagePermission(RightId.SEND_OTHER_MESSAGES)) {
      if (inputView != null) {
        inputView.setInput("@" + username + " " + switchInline.query, true, true);
      }
      return;
    }

    // TODO support TargetChatInternalLink

    tdlib.ui().switchInline(this, username, switchInline.query, false);
  }

  // Toast, Report Spam, Share my contact info

  public void showCallbackToast (CharSequence text) {
    toastAlertView.setText(text, null, topBar.isVisible(toastAlertItem));
    cancelScheduledToastHide();
    scheduledToastHide = new CancellableRunnable() {
      @Override
      public void act () {
        topBar.setItemVisible(toastAlertItem, false, true);
      }
    };
    topBar.setItemVisible(toastAlertItem, true, true);
    runOnUiThread(scheduledToastHide, 3000L);
  }

  @Override
  public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_SCROLL_TO_BOTTOM: {
        nggramSetFabAlpha(scrollToBottomButtonWrap, scrollToBottomButton, MathUtils.clamp(factor)); // NGgram: the M3 FAB fades itself
        nggramPopScale(scrollToBottomButtonWrap, factor);
        checkScrollButtonOffsets();
        break;
      }
      case ANIMATOR_MENTION_BUTTON: {
        setMentionButtonFactor(factor);
        checkScrollButtonOffsets();
        break;
      }
      /*case ANIMATOR_BOTTOM_HINT: {
        setBottomHintFactor(factor);
        break;
      }*/
      case ANIMATOR_SEND: {
        setSendFactor(factor);
        break;
      }
      case ANIMATOR_SEARCH_PROGRESS: {
        setSearchInProgress(factor);
        break;
      }
      case ANIMATOR_BOTTOM_BUTTON: {
        updateBottomBarStyle();
        break;
      }
      case ANIMATOR_REACTION_BUTTON: {
        setReactionButtonFactor(factor);
        checkScrollButtonOffsets();
        break;
      }
      case ANIMATOR_SEARCH_BY_USER: {
        setSearchByUserTransformFactor(factor);
        applySearchByUserTransformFactor(factor);
        break;
      }
      case ANIMATOR_SEARCH_NAVIGATION: {
        setBadgesButtonsTranslationX(searchControlsFactor, factor);
        break;
      }
    }
  }

  private CancellableRunnable scheduledToastHide;

  private void cancelScheduledToastHide () {
    if (scheduledToastHide != null) {
      scheduledToastHide.cancel();
      removeCallbacks(scheduledToastHide);
      scheduledToastHide = null;
    }
  }

  private void forceHideToast () {
    cancelScheduledToastHide();
    topBar.setItemVisible(toastAlertItem, false, false);
  }

  @Override
  public void onFactorChangeFinished (int id, float finalFactor, FactorAnimator callee) {
    switch (id) {
      case ANIMATOR_BOTTOM_BUTTON: {
        if (finalFactor == 0f) {
          bottomButtonAction = 0;
        }
        break;
      }
    }
  }

  // Emoji tones

  @Override
  public int[] displayBaseViewWithAnchor (EmojiToneHelper context, View anchorView, View viewToDisplay, int viewWidth, int viewHeight, int horizontalMargin, int horizontalOffset, int verticalOffset) {
    return EmojiToneHelper.defaultDisplay(context, anchorView, viewToDisplay, viewWidth, viewHeight, horizontalMargin, horizontalOffset, verticalOffset, contentView, bottomWrap, emojiKeyboardFrameLayout);
  }

  @Override
  public void removeView (EmojiToneHelper context, View displayedView) {
    contentView.removeView(displayedView);
  }

  public void onUsernamePick (String username) {
    inputView.setInput("@" + username + " ", true, true);
  }

  // Link preview

  private void closeLinkPreview () {
    findTargetContext().dismiss();
    updateReplyBarVisibility(!isEditingMessage());
    inputView.setTextChangedSinceChatOpened(true);
  }

  @Override
  public void onSelectLinkPreviewUrl (ReplyBarView view, MessageInputContext messageContext, String url) {
    if (messageContext.setLinkPreviewUrl(url)) {
      Settings.instance().markTutorialAsComplete(Settings.TUTORIAL_MULTIPLE_LINK_PREVIEWS);
      inputView.setTextChangedSinceChatOpened(true);
    }
  }

  @Override
  public boolean onRequestToggleLargeMedia (ReplyBarView view, View buttonView, MessageInputContext messageContext, LinkPreview linkPreview) {
    TdApi.LinkPreviewOptions options = messageContext.takeOutputLinkPreviewOptions(false);
    if (options.isDisabled) {
      return false;
    }
    if (linkPreview.toggleLargeMedia()) {
      options.forceSmallMedia = linkPreview.forceSmallMedia();
      options.forceLargeMedia = linkPreview.forceLargeMedia();
      if (StringUtils.isEmpty(options.url)) {
        options.url = linkPreview.url;
      }
      inputView.setTextChangedSinceChatOpened(true);
      showLinkPreviewHint(Lang.getString(linkPreview.getOutputShowLargeMedia() ? R.string.LinkPreviewEnlarged : R.string.LinkPreviewMinimized));
      return true;
    }
    return false;
  }

  @Override
  public boolean onRequestToggleShowAbove (ReplyBarView view, View buttonView, MessageInputContext messageContext) {
    TdApi.LinkPreviewOptions options = messageContext.takeOutputLinkPreviewOptions(false);
    if (!options.isDisabled) {
      options.showAboveText = !options.showAboveText;
      showLinkPreviewHint(Lang.getString(options.showAboveText ? R.string.LinkPreviewShowAbove : R.string.LinkPreviewShowBelow));
      return true;
    }
    return false;
  }

  private TooltipOverlayView.TooltipInfo linkPreviewHint;

  private void showLinkPreviewHint (CharSequence text) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return; // NGgram M3E: the link preview menu row says what it does and the preview shows the change: no tooltip
    }
    if (linkPreviewHint == null) {
      linkPreviewHint = context().tooltipManager().builder(replyBarView.getLinkPreviewToggleView()).locate((targetView, rect) -> replyBarView.getLinkPreviewToggleView().getTargetBounds(targetView, rect))
        .icon(R.drawable.baseline_info_24)
        .ignoreViewScale(true)
        .controller(this)
        .show(tdlib, text);
    } else {
      linkPreviewHint.reset(context().tooltipManager().newContent(tdlib, text, 0), R.drawable.baseline_info_24);
      linkPreviewHint.show();
    }
    linkPreviewHint.hideDelayed(false);
  }

  private @NonNull TdApi.LinkPreviewOptions obtainLinkPreviewOptions (boolean close) {
    TdApi.LinkPreviewOptions linkPreviewOptions = findTargetContext().takeOutputLinkPreviewOptions(true);
    if (close) {
      findTargetContext().reset();
      updateReplyBarVisibility(false);
    }
    return linkPreviewOptions;
  }

  private final MessageInputContext draftContext = new MessageInputContext(this, tdlib, null, null);
  private MessageInputContext editContext;

  private MessageInputContext findTargetContext () {
    return isEditingMessage() ? editContext : draftContext;
  }

  public void showLinkPreview (@Nullable FoundUrls foundUrls) {
    if (inPreviewMode || isInForceTouchMode()) {
      return;
    }
    MessageInputContext targetContext = findTargetContext();
    if (targetContext.setFoundUrls(foundUrls)) {
      updateReplyBarVisibility(true);
    }
  }

  private boolean showingLinkPreview () {
    return findTargetContext().isVisible();
  }

  // Guess about the future RecyclerView height

  public int makeGuessAboutWidth () {
    if (isInForceTouchMode()) {
      return Screen.currentWidth() - ForceTouchView.getMatchParentHorizontalMargin() * 2;
    } else {
      // NGgram: the chat pane in two panes or beside the navigation rail, not the whole window, less the room the list
      // leaves at its sides (topic tabs along the side). The history is laid out for this width before the chat is on
      // screen, and so are messages that arrive while it isn't focused. Any thread.
      int width = com.dpkydv.nggram.layout.NggramTwoPane.chatPaneWidth(context);
      if (width <= 0) {
        width = Screen.currentWidth();
      }
      MessagesRecyclerView messagesView = this.messagesView;
      ViewGroup.LayoutParams params = messagesView != null ? messagesView.getLayoutParams() : null;
      if (params instanceof ViewGroup.MarginLayoutParams) {
        ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
        width -= Math.max(0, margins.leftMargin) + Math.max(0, margins.rightMargin);
      }
      return Math.max(1, width);
    }
  }

  public static int getForcePreviewHeight (boolean hasHeader, boolean hasFooter) {
    int forcePreviewHeight = Screen.currentHeight()
      - ForceTouchView.getMatchParentTopMargin()
      - ForceTouchView.getMatchParentBottomMargin();
    if (hasHeader) {
      forcePreviewHeight -= Screen.dp(ForceTouchView.HEADER_HEIGHT);
    }
    if (hasFooter) {
      forcePreviewHeight -= Screen.dp(ForceTouchView.FOOTER_HEIGHT);
    }
    return forcePreviewHeight;
  }

  public int makeGuessAboutHeight () {
    if (isInForceTouchMode()) {
      return makeGuessAboutForcePreviewHeight();
    } else {
      int height;
      if (Settings.instance().useEdgeToEdge()) {
        height = context().getVisibleContentHeight() - context().getRootView().getTopInset() - HeaderView.getSize(false);
      } else {
        height = Screen.currentHeight() - HeaderView.getSize(true);
      }

      if (canWriteMessages() || actionShowing) {
        height -= Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp()); // NGgram: Message box size
      }
      height -= Math.max(0, nggramBarInsetWithoutIme() - extraBottomInsetWithoutIme); // NGgram M3E: the gap under the message box; without it a chat opened at its first unread message cut the label over it
      /*if (bottomWrap == null || bottomWrap.getVisibility() == View.VISIBLE) {
        height -= Screen.dp(49f);
      }*/
      return height;
    }
  }

  protected int makeGuessAboutForcePreviewHeight () {
    return getForcePreviewHeight(/* hasHeader */ true, /* hasFooter */ true);
  }

  // Commands

  public boolean getCommandsState () {
    return commandsState;
  }

  public CommandKeyboardLayout getKeyboardLayout () {
    return keyboardLayout;
  }

  // Emoji

  public boolean getEmojiState () {
    return emojiState;
  }

  public @Nullable
  KeyboardFrameLayout getEmojiKeyboardLayout () {
    return emojiKeyboardFrameLayout;
  }

  @Override
  public void hideSoftwareKeyboard () {
    super.hideSoftwareKeyboard();
    Keyboard.hide(inputView);
  }

  @Override
  public boolean onKeyboardStateChanged (boolean visible) {
    if (isEventLog()) {
      bottomWrap.setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
      bottomSpace.setVisibility(visible ? View.INVISIBLE : View.VISIBLE);
      bottomShadowView.setVisibility(com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() ? View.GONE : visible ? View.INVISIBLE : View.VISIBLE);
      RelativeLayout.LayoutParams params = ((RelativeLayout.LayoutParams) messagesView.getLayoutParams());
      params.addRule(RelativeLayout.ABOVE, visible ? 0 : R.id.msg_bottom);
      messagesView.setLayoutParams(params);

      params = ((RelativeLayout.LayoutParams) scrollToBottomButtonWrap.getLayoutParams());
      params.addRule(RelativeLayout.ABOVE, visible ? 0 : R.id.msg_bottom);
      params.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, visible ? RelativeLayout.TRUE : 0);
      scrollToBottomButtonWrap.setLayoutParams(params);

      updateBottomBarStyle();
      updateMessagesViewInset();
    }

    if (isFocused()) {
      //boolean emojiShown = this.emojiShown;
      // boolean commandsShown = this.commandsShown;
      if (visible && !getKeyboardState()) {
        nggramFinishPanelSlide(); // NGgram: below Android 11 (else NggramImeSlide did it as the keyboard started)
        if (emojiShown) {
          closeEmojiKeyboard(true);
        }
        if (commandsShown) {
          if (nggramImeSlideAttached) {
            commandsState = false; // NGgram: it is coming already (the message box was tapped): asking again froze drawing
          }
          closeCommandsKeyboard(true);
        }
      }
      boolean result = super.onKeyboardStateChanged(visible);
      if (emojiShown && emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.onKeyboardStateChanged(visible);
      }
      if (commandsShown && keyboardLayout != null) {
        keyboardLayout.onKeyboardStateChanged(visible);
      }
      return result;
    } else {
      return super.onKeyboardStateChanged(visible);
    }
  }

  @Override
  public boolean performOnBackPressed (boolean fromTop, boolean commit) {
    if (!fromTop && com.dpkydv.nggram.chats.NggramTextSelection.onBackPressed(this, commit)) {
      return true; // NGgram: Back ends the text selection first (no predictive back card while it shows)
    }
    if (nggramPull != null && nggramPull.isOpening() && isFocused()) {
      return true; // NGgram: released past pull-to-next's threshold, the next unread chat is opening: Back waits for it
    }
    BaseActivity context = context();
    if (context.getRecordAudioVideoController().isOpen()) {
      if (commit) {
        context.getRecordAudioVideoController().finishRecording(true);
      }
      return true;
    }
    if (hasEditedChanges()) {
      if (commit) {
        if (isEditingCaption()) {
          showUnsavedChangesPromptBeforeLeaving(Lang.getString(R.string.DiscardEditCaptionHint), Lang.getString(R.string.DiscardEditCaption), null);
        } else {
          showUnsavedChangesPromptBeforeLeaving(Lang.getString(R.string.DiscardEditMsgHint), Lang.getString(R.string.DiscardEditMsg), null);
        }
      }
      return true;
    }

    if (hasAttachedFiles()) {
      if (commit) {
        showUnsavedChangesPromptBeforeLeaving(Lang.getString(R.string.DiscardCaptionHint), Lang.getString(R.string.DiscardEditCaption), null);
      }
      return true;
    }

    if (!fromTop && nggramPanelExpanded) {
      if (commit) {
        nggramSetPanelExpanded(false); // NGgram: Back shrinks the grown panel first
      }
      return true;
    }
    if (!fromTop && nggramMediaSearch != null && nggramMediaSearch.getParent() != null) {
      if (commit) {
        nggramCloseMediaSearch(true); // NGgram: Back leaves the sticker / GIF search for the panel
      }
      return true;
    }
    if (!fromTop && nggramEmojiSearch != null && nggramEmojiSearch.getParent() != null) {
      if (commit) {
        nggramCloseEmojiSearch(true); // NGgram: Back leaves the emoji search for the emoji panel
      }
      return true;
    }
    if (!fromTop) {
      if (emojiShown) {
        if (commit) {
          emojiState = false;
          closeEmojiKeyboard(false, true);
        }
        return true;
      }
      if (commandsShown) {
        if (commit) {
          commandsState = false;
          closeCommandsKeyboardImpl(false, true, true);
        }
        return true;
      }
    }

    return super.performOnBackPressed(fromTop, commit);
  }

  private boolean emojiShown, emojiState;

  // NGgram, as Telegram: the emoji panel and a bot's buttons come up from under the screen with the message box and the
  // messages riding on them, and go back down there. They were there, or gone, in one frame, and the chat jumped by their
  // height. That's to and from nothing: the keyboard and a panel take each other's place (closeEmojiKeyboard).
  // As the keyboard's slide (NggramImeSlide), this one is an offset on top of the layout (nggramImeOffset): a panel coming
  // up is laid out in its place first, one going down keeps its place until it's out of sight.

  private static final int NGGRAM_NO_PANEL_SLIDE = Integer.MIN_VALUE;
  /** How much of a panel goes under the finger in the back gesture, as Android's keyboard does. */
  private static final float NGGRAM_PANEL_BACK_PEEK = .1f;

  /** The chat's offset is a panel's, not the keyboard's; {@code leaving}: closed, laid out until it's out of sight. */
  private boolean nggramPanelSliding, nggramPanelLeaving;
  private @Nullable android.animation.ValueAnimator nggramPanelAnimator;
  private int nggramPanelSlideSerial;
  private final int[] nggramPanelLocation = new int[2];

  private boolean nggramCanSlidePanel () {
    return previewMode == PREVIEW_MODE_NONE && inputView != null && inputView.getHeight() > 0 && inputView.isShown() && isFocused() &&
      !isNavigationAnimating() && !com.dpkydv.nggram.appearance.NggramMotion.reduce();
  }

  /** Where the bottom of the text field shows in the window. */
  private int nggramInputBottom () {
    inputView.getLocationInWindow(nggramPanelLocation);
    return nggramPanelLocation[1] + inputView.getHeight();
  }

  /** How much higher the message box is with the panel that's laid out now than without one. */
  private int nggramPanelRoom () {
    int height = 0;
    if (emojiKeyboardFrameLayout != null && emojiKeyboardFrameLayout.getVisibility() == View.VISIBLE) {
      height += emojiKeyboardFrameLayout.nggramPanelHeight();
    }
    if (keyboardWrapper != null && keyboardWrapper.getVisibility() == View.VISIBLE) {
      height += keyboardWrapper.getLayoutParams().height;
    }
    return Math.max(0, height - nggramBarInset());
  }

  /** Before a panel takes its place: where the message box shows now, for {@link #nggramSlidePanelIn}. */
  private int nggramPanelSlideFrom () {
    final int from = !getKeyboardState() && nggramCanSlidePanel() ? nggramInputBottom() : NGGRAM_NO_PANEL_SLIDE;
    nggramFinishPanelSlide(); // one still on its way: the next goes on from what shows
    return from;
  }

  /** The panel took its place: the message box goes from {@code from} to where the next layout puts it, the panel under it. */
  private void nggramSlidePanelIn (int from) {
    if (from == NGGRAM_NO_PANEL_SLIDE) {
      return;
    }
    nggramPanelSliding = true;
    nggramSetImeListRoom(nggramPanelRoom()); // in the same layout pass, as for the keyboard
    nggramRunPanelSlide(() -> {
      final int offset = from - nggramInputBottom() + Math.round(nggramImeOffset);
      if (offset < 2) {
        nggramFinishPanelSlide(); // it took the place of one as tall or taller
      } else {
        nggramSetImeOffset(offset);
        nggramAnimatePanel(0f);
      }
    });
  }

  /** The panel goes down out of sight from where it is, and leaves the layout there. False: nothing slides, it just goes. */
  private boolean nggramSlidePanelOut () {
    if (!nggramCanSlidePanel() || nggramPanelRoom() == 0) {
      return false;
    }
    nggramStopPanelAnimator();
    nggramPanelSliding = nggramPanelLeaving = true;
    nggramSetImeListRoom(nggramPanelRoom()); // the messages that come into sight at the top as the chat goes down
    nggramRunPanelSlide(() -> nggramAnimatePanel(nggramPanelRoom()));
    return true;
  }

  /** Once what changed is laid out, right before it's drawn: the first steps aren't lost to that pass. */
  private void nggramRunPanelSlide (Runnable start) {
    final int serial = ++nggramPanelSlideSerial;
    me.vkryl.android.ViewUtils.runJustBeforeBeingDrawn(contentView, () -> {
      if (serial == nggramPanelSlideSerial && nggramPanelSliding && !isDestroyed()) {
        start.run();
      }
    });
    contentView.invalidate();
  }

  private void nggramAnimatePanel (float to) {
    final android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(nggramImeOffset, to);
    final int token = com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT; // no bounce: there's nothing under the panel
    animator.setInterpolator(com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(token, AnimatorUtils.DECELERATE_INTERPOLATOR));
    animator.setDuration(com.dpkydv.nggram.appearance.NggramAppMotion.duration(token, 220L));
    animator.addUpdateListener(a -> {
      if (nggramPanelAnimator == a) {
        nggramSetImeOffset((float) a.getAnimatedValue());
      }
    });
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (nggramPanelAnimator == animation) {
          nggramFinishPanelSlide();
        }
      }
    });
    nggramPanelAnimator = animator;
    animator.start();
  }

  private void nggramStopPanelAnimator () {
    nggramPanelSlideSerial++;
    final android.animation.ValueAnimator animator = nggramPanelAnimator;
    nggramPanelAnimator = null;
    if (animator != null) {
      animator.cancel();
    }
  }

  /** The panel is where it goes, in its place or gone: at the end of its way, or at once when something else takes over. */
  private void nggramFinishPanelSlide () {
    if (!nggramPanelSliding) {
      return;
    }
    nggramStopPanelAnimator();
    final boolean left = nggramPanelLeaving;
    nggramPanelSliding = nggramPanelLeaving = false;
    if (left) {
      if (!emojiShown && emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.nggramEndAdditionalHeight();
        emojiKeyboardFrameLayout.setVisible(false);
        setTextFormattingLayoutVisible(textInputHasSelection);
      }
      if (!commandsShown && keyboardWrapper != null) {
        keyboardWrapper.setVisibility(View.GONE);
      }
      updateBottomWrapOffset();
    }
    nggramSetImeOffset(0f);
    nggramSetImeListRoom(0);
  }

  /** Back closes the panel now, not something of the chat before it (performOnBackPressed). */
  private boolean nggramBackClosesPanel () {
    return (emojiShown || commandsShown) && nggramCanSlidePanel() && !nggramPanelExpanded && !inSelectMode() && !inSearchMode() &&
      !com.dpkydv.nggram.chats.NggramTextSelection.onBackPressed(this, false) && (nggramPull == null || !nggramPull.isOpening()) &&
      !context().getRecordAudioVideoController().isOpen() && !hasEditedChanges() && !hasAttachedFiles() &&
      (nggramMediaSearch == null || nggramMediaSearch.getParent() == null) && (nggramEmojiSearch == null || nggramEmojiSearch.getParent() == null);
  }

  /** NGgram: in the back gesture the panel goes down a little under the finger, as the keyboard does, and Back takes it from there. */
  @Nullable
  @Override
  public org.thunderdog.challegram.navigation.SystemBackEventListener nggramInPageBack () {
    if (!nggramBackClosesPanel()) {
      return super.nggramInPageBack();
    }
    return new org.thunderdog.challegram.navigation.SystemBackEventListener() {
      private float from, distance;

      private void peek (androidx.activity.BackEventCompat backEvent) {
        if (nggramPanelSliding && !nggramPanelLeaving) {
          nggramSetImeOffset(from + distance * com.dpkydv.nggram.appearance.NggramMotion.BACK_GESTURE.getInterpolation(MathUtils.clamp(backEvent.getProgress())));
        }
      }

      @Override
      public boolean onSystemBackStarted (@NonNull androidx.activity.BackEventCompat backEvent) {
        if (!nggramBackClosesPanel()) {
          return false;
        }
        nggramStopPanelAnimator();
        nggramPanelSliding = true;
        final int room = nggramPanelRoom();
        nggramSetImeListRoom(room);
        from = nggramImeOffset;
        distance = Math.max(0f, room - from) * NGGRAM_PANEL_BACK_PEEK;
        peek(backEvent);
        return true;
      }

      @Override
      public void onSystemBackProgressed (@NonNull androidx.activity.BackEventCompat backEvent) {
        peek(backEvent);
      }

      @Override
      public void onSystemBackCancelled () {
        if (nggramPanelSliding && !nggramPanelLeaving) {
          nggramAnimatePanel(0f);
        }
      }

      @Override
      public boolean onSystemBackPressed () {
        return false; // performOnBackPressed closes it, from here (nggramSlidePanelOut)
      }
    };
  }

  private void toggleEmojiKeyboard () {
    if (emojiShown) {
      closeEmojiKeyboard(false, true);
    } else {
      openEmojiKeyboard();
    }
  }

  private float getKeyboardOffset () {
    return emojiKeyboardFrameLayout != null ? emojiKeyboardFrameLayout.getLayoutTranslationOffset() : 0f;
  }

  private void onKeyboardLayoutTranslation (float translationY) {
    updateButtonsY();
    updateReplyView();
    if (bottomWrap != null) {
      bottomWrap.setTranslationY(translationY + nggramImeOffset);
    }
  }

  // NGgram, as Telegram: the chat slides with the keyboard (NggramImeSlide), on top of its own offsets
  private float nggramImeOffset;

  private void nggramSetImeOffset (float px) {
    if (nggramImeOffset == px) {
      return;
    }
    nggramImeOffset = px;
    updateReplyView();
    updateButtonsY();
    if (bottomWrap != null) {
      bottomWrap.setTranslationY(-getKeyboardOffset() + px);
    }
    if (bottomSpace != null) {
      bottomSpace.setTranslationY(px); // the surface under the message box: no gap to the keyboard on its way down
    }
    if (emojiKeyboardFrameLayout != null) {
      emojiKeyboardFrameLayout.nggramSetSlide(px); // a panel pulled up over the chat
    }
    // The files to send and the suggestions sit over the message box in the window, not in the chat: laid out where it
    // ends up, they jumped there while the box slid
    if (attachedFiles != null) {
      attachedFiles.setTranslationY(px);
    }
    context().nggramSlideInlineResults(px);
    if (searchControlsLayout != null && !needSearchControlsTranslate()) {
      searchControlsLayout.setTranslationY(px); // in-chat search covers the message box
    }
  }

  /** The message box moves with the keyboard: not when the emoji panel or a bot's buttons take its place, nor in a screen change. */
  private boolean nggramCanSlideWithIme () {
    return !emojiShown && !commandsShown && isFocused() && !isNavigationAnimating();
  }

  // The keyboard coming up shortens the list, but it slides up from where it was: for that long it keeps the height it had
  // (what it loses is added above the chat's top, out of sight), or the messages at the top would vanish at once and the
  // wallpaper show there until the list arrives. Nothing of it stays once the keyboard rests.
  private boolean nggramImePreparing;
  private int nggramImeListRoom;

  private void nggramSetImeListRoom (int px) {
    if (nggramImeListRoom != px && messagesView != null) {
      nggramImeListRoom = px;
      Views.setTopMargin(messagesView, -nggramImeListRoom - nggramSearchRowRoom);
    }
  }

  // The emoji (sticker, GIF) search sits in a row of its own over the message box, and the messages over it: they jumped by
  // its height in one frame as it came and went. They're held where they were and slide to their new place; the row fades in
  // as they leave it. On top of the keyboard's slide, which goes on by itself.
  private int nggramSearchRowHeight; // what the layout has of it now
  private float nggramSearchRowSlide; // how far from their place the messages are, px
  private int nggramSearchRowRoom; // the height the list keeps meanwhile, above the chat's top (as nggramImeListRoom)
  private @Nullable android.animation.ValueAnimator nggramSearchRowAnimator;

  private void nggramSetSearchRowRoom (int px) {
    if (nggramSearchRowRoom != px && messagesView != null) {
      nggramSearchRowRoom = px;
      Views.setTopMargin(messagesView, -nggramImeListRoom - nggramSearchRowRoom);
    }
  }

  /** {@code row} goes over the message box with the next layout. */
  private void nggramAddSearchRow (View row) {
    final int index = bottomWrap.indexOfChild(inputView);
    if (nggramCanSlideSearchRow() && bottomWrap.getMeasuredWidth() > 0) {
      row.measure(View.MeasureSpec.makeMeasureSpec(bottomWrap.getMeasuredWidth(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
      nggramSetSearchRowRoom(row.getMeasuredHeight()); // in the same layout pass
    }
    row.removeOnLayoutChangeListener(nggramSearchRowListener);
    row.addOnLayoutChangeListener(nggramSearchRowListener);
    bottomWrap.addView(row, index >= 0 ? index : 0);
  }

  private void nggramRemoveSearchRow (View row) {
    row.removeOnLayoutChangeListener(nggramSearchRowListener);
    bottomWrap.removeView(row);
    row.setAlpha(1f);
    nggramOnSearchRowHeight(null, 0);
  }

  private final View.OnLayoutChangeListener nggramSearchRowListener = (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
    if (v.getParent() == bottomWrap) {
      nggramOnSearchRowHeight(v, bottom - top);
    }
  };

  private boolean nggramCanSlideSearchRow () {
    return messagesView != null && isFocused() && !isDestroyed() && !com.dpkydv.nggram.appearance.NggramMotion.reduce();
  }

  /** The layout has (or gets, before the next frame) {@code height} px of the row: the messages go on from where they show. */
  private void nggramOnSearchRowHeight (@Nullable View row, int height) {
    final int delta = height - nggramSearchRowHeight;
    if (delta == 0) {
      return;
    }
    final boolean coming = nggramSearchRowHeight == 0;
    nggramSearchRowHeight = height;
    final android.animation.ValueAnimator old = nggramSearchRowAnimator;
    nggramSearchRowAnimator = null;
    if (old != null) {
      old.cancel();
    }
    if (!nggramCanSlideSearchRow()) {
      nggramEndSearchRowSlide(row);
      return;
    }
    final float from = nggramSearchRowSlide + delta;
    final int token = com.dpkydv.nggram.appearance.NggramExpressive.STD_SPATIAL_DEFAULT; // no bounce, as the panel's
    final android.animation.ValueAnimator animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
    animator.setInterpolator(com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(token, AnimatorUtils.DECELERATE_INTERPOLATOR));
    animator.setDuration(com.dpkydv.nggram.appearance.NggramAppMotion.duration(token, 220L));
    animator.addUpdateListener(a -> {
      if (nggramSearchRowAnimator == a) {
        final float done = (float) a.getAnimatedValue();
        nggramSetSearchRowSlide(from * (1f - done));
        if (row != null && coming) {
          row.setAlpha(done);
        }
      }
    });
    animator.addListener(new android.animation.AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (android.animation.Animator animation) {
        if (nggramSearchRowAnimator == animation) {
          nggramSearchRowAnimator = null;
          nggramEndSearchRowSlide(row);
        }
      }
    });
    nggramSearchRowAnimator = animator;
    if (row != null && coming) {
      row.setAlpha(0f);
    }
    nggramSetSearchRowSlide(from);
    animator.start();
  }

  private void nggramEndSearchRowSlide (@Nullable View row) {
    if (row != null) {
      row.setAlpha(1f);
    }
    nggramSearchRowSlide = 0f;
    if (messagesView != null && !isDestroyed()) {
      updateReplyView();
      updateButtonsY();
    }
    nggramSetSearchRowRoom(0);
  }

  private void nggramSetSearchRowSlide (float px) {
    nggramSearchRowSlide = px;
    updateReplyView();
    updateButtonsY();
  }

  private void updateBottomWrapOffset () {
    if (bottomWrap != null) {
      int height = emojiShown || commandsShown || nggramPanelLeaving ? 0 : nggramBarInset(); // NGgram M3E: the gap under the row
      Views.setPaddingBottom(bottomWrap, height);
      if (bottomSpace.setLayoutHeight(height, false)) {
        onMessagesFrameChanged();
      }
    }
  }

  private void openEmojiKeyboard () {
    if (!emojiShown) {
      final boolean nggramKeyboardUp = getKeyboardState();
      final int nggramSlideFrom = nggramPanelSlideFrom();
      if (emojiKeyboardFrameLayout == null) {
        emojiKeyboardFrameLayout = new KeyboardFrameLayout(context());
        emojiKeyboardFrameLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        emojiKeyboardFrameLayout.setParentView(bottomWrap, contentView, contentView);
        emojiKeyboardFrameLayout.setUpdateTranslationListener(this::onKeyboardLayoutTranslation);
        emojiKeyboardFrameLayout.setExtraBottomInset(extraBottomInset, extraBottomInsetWithoutIme);

        textFormattingLayout = emojiKeyboardFrameLayout.contentView.textFormattingLayout;
        textFormattingLayout.init(this, inputView, new TextFormattingLayout.Delegate() {
          @Override
          public void onWantsCloseTextFormattingKeyboard () {
            closeTextFormattingKeyboard();
          }

          @Override
          public void onWantsOpenTextFormattingKeyboard () {
            openEmojiKeyboard();
          }

          @Override
          public boolean allowTranslation () {
            return !isSecretChat();
          }
        });

        emojiLayout = emojiKeyboardFrameLayout.contentView.emojiLayout;
        emojiLayout.initWithMediasEnabled(this, true, this, this, false);
        if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          emojiLayout.nggramSetDockedUnder(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE); // NGgram M3E: one surface with the composer bar (NggramInputFieldBackground)
        }
        emojiLayout.setAllowPremiumFeatures(isSelfChat());
        emojiLayout.setAllowMedia(!hasAttachedFiles());
        emojiLayout.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        bottomWrap.addView(emojiKeyboardFrameLayout);
      }
      emojiKeyboardFrameLayout.setVisible(true);

      // updateButtonsY();

      if (commandsShown) {
        emojiState = commandsState;
        forceCloseCommandsKeyboard();
      } else {
        emojiState = getKeyboardState();
      }

      setEmojiShown(true, true);
      if (emojiState) {
        nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_keyboard_24));
        if (nggramKeyboardUp) { // NGgram: from a bot's buttons there's no keyboard to wait for: that froze the screen for half a second
          emojiKeyboardFrameLayout.hideKeyboard(inputView);
        }
      } else {
        nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(R.drawable.baseline_direction_arrow_down_24));
      }
      nggramSlidePanelIn(nggramSlideFrom); // NGgram
    }
  }

  @Override
  public void onSectionSwitched (EmojiLayout layout, int section, int prevSection) {
    if (emojiShown) {
      if (section != prevSection) {
        notifyChoosingEmoji(prevSection, false);
      }
      updateEmojiStatus();
    }
  }

  private void updateEmojiStatus () {
    @EmojiMediaType int type = emojiLayout != null ? emojiLayout.getCurrentEmojiSection() : EmojiLayout.getTargetSection();
    notifyChoosingEmoji(type, emojiShown);
  }

  private void setEmojiShown (boolean emojiShown, boolean animated) {
    if (this.emojiShown != emojiShown) {
      this.emojiShown = emojiShown;
      if (emojiShown) {
        hideSoftwareKeyboard();
      }
      updateEmojiStatus();
      if (!nggramPanelLeaving) { // NGgram: else once it's out of sight (nggramFinishPanelSlide), not as it starts to go
        setTextFormattingLayoutVisible(textInputHasSelection);
      }
      updateBottomWrapOffset();
      nggramPostQuickResultRefresh(); // NGgram

      if (inputView != null) {
        inputView.setActionModeVisibility(!textInputHasSelection || !emojiShown);
      }
    }
  }

  // NGgram: as Telegram, the emoji/keyboard button morphs between its icons (out: shrink and turn, in: grow back)
  // instead of swapping them in one frame
  private int nggramEmojiIconRes;

  // NGgram: Message box size. The chat screen is built once and kept (prewarmed), so a change is applied here when a chat shows.
  private int nggramComposerRowPx;

  private void nggramApplyComposerSize () {
    if (inputView == null || bottomWrap == null) {
      return;
    }
    final int row = Screen.dp(com.dpkydv.nggram.NggramSettings.composerRowDp());
    if (nggramComposerRowPx == row) {
      return;
    }
    nggramComposerRowPx = row;
    bottomWrap.setMinimumHeight(row);
    inputView.setMinimumHeight(row);
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      inputView.nggramSetM3Composer(); // text size and the paddings that centre a line in the row
    }
    nggramSetRowHeight(emojiButton, row);
    nggramSetRowHeight(attachButtons, row);
    nggramSetRowHeight(messageSenderButton, row);
    nggramSetRowHeight(nggramTypingAttach, row);
    nggramSetRowHeight(sendButton, row);
    if (attachButtons != null) {
      for (int i = 0; i < attachButtons.getChildCount(); i++) {
        nggramSetRowHeight(attachButtons.getChildAt(i), row);
      }
    }
    inputView.requestLayout();
  }

  private static void nggramSetRowHeight (@Nullable View view, int height) {
    if (view != null && view.getLayoutParams() != null && view.getLayoutParams().height > 0 && view.getLayoutParams().height != height) {
      view.getLayoutParams().height = height;
      view.setLayoutParams(view.getLayoutParams());
    }
  }

  /** The emoji button, whose place the bin takes for a moment when a recording is cancelled (NggramRecordBin). */
  public @Nullable View nggramEmojiButton () {
    return emojiButton != null && emojiButton.getVisibility() == View.VISIBLE && emojiButton.isAttachedToWindow() ? emojiButton : null;
  }

  /** The round buttons over the messages (down, mentions, reactions) while a recording's own buttons come and go there. */
  public void nggramFadeRoundButtons (float alpha) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      // Next to their own alpha, which their showing and hiding animates
      for (View wrap : new View[] {scrollToBottomButtonWrap, mentionButtonWrap, reactionsButtonWrap}) {
        if (wrap != null) {
          wrap.setTransitionAlpha(alpha);
        }
      }
    }
  }

  private void nggramSwapEmojiIcon (int res) {
    nggramSwapEmojiIcon(res, true);
  }

  private void nggramSwapEmojiIcon (int res, boolean allowAnimation) {
    if (emojiButton == null) {
      return;
    }
    if (nggramEmojiIconRes == res) {
      return;
    }
    final boolean animate = allowAnimation && nggramEmojiIconRes != 0 && emojiButton.isAttachedToWindow() && emojiButton.isShown() && !Settings.instance().needReduceMotion();
    nggramEmojiIconRes = res;
    emojiButton.animate().cancel();
    if (!animate) {
      emojiButton.setImageResource(res);
      emojiButton.setScaleX(1f);
      emojiButton.setScaleY(1f);
      emojiButton.setRotation(0f);
      emojiButton.setAlpha(1f);
      return;
    }
    emojiButton.animate()
      .scaleX(.6f).scaleY(.6f).rotation(-30f).alpha(.35f) // NGgram: never gone: the new icon takes over from here (the button was empty for a moment)
      .setDuration(50L) // NGgram: the old icon goes at once, so the button answers the tap in the same frame as the panel
      .setInterpolator(AnimatorUtils.ACCELERATE_INTERPOLATOR)
      .withEndAction(() -> {
        emojiButton.setImageResource(nggramEmojiIconRes);
        emojiButton.setRotation(30f);
        emojiButton.animate()
          .scaleX(1f).scaleY(1f).rotation(0f).alpha(1f)
          .setDuration(140L)
          .setInterpolator(AnimatorUtils.DECELERATE_INTERPOLATOR)
          .withEndAction(null)
          .start();
      })
      .start();
  }

  private void forceCloseEmojiKeyboard () {
    nggramDropPanelDrag(); // NGgram
    if (nggramPanelExpanded && emojiKeyboardFrameLayout != null) {
      nggramPanelExpanded = false; // NGgram: the panel goes at its own height
      emojiKeyboardFrameLayout.requestAdditionalHeight(0, null);
      emojiKeyboardFrameLayout.nggramEndAdditionalHeight(); // at once: what's pulled up over the chat stayed on it for 300 ms
    }
    if (emojiShown) {
      nggramFinishPanelSlide(); // NGgram
      if (emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.setVisible(false);
      }
      setEmojiShown(false, false);
      nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(getTargetIcon(true)));
    }
  }

  private void closeEmojiKeyboard () {
    closeEmojiKeyboard(false);
  }

  private void closeEmojiKeyboard (boolean byKeyboardOpen) {
    closeEmojiKeyboard(byKeyboardOpen, false);
  }

  /** NGgram: {@code slideOut}: with no keyboard to take its place, the panel goes down out of sight (nggramSlidePanelOut). */
  private void closeEmojiKeyboard (boolean byKeyboardOpen, boolean slideOut) {
    if (nggramPanelHidePending && emojiShown && emojiState && isFocused() && !byKeyboardOpen) {
      return; // NGgram: tapped again while the keyboard is on its way: the panel goes when it comes (not the way that froze drawing)
    }
    nggramDropPanelDrag(); // NGgram
    if (nggramPanelExpanded && emojiKeyboardFrameLayout != null) {
      nggramPanelExpanded = false; // NGgram: the panel goes at its own height
      emojiKeyboardFrameLayout.requestAdditionalHeight(0, null);
    }
    if (emojiShown) {
      if (nggramImeSlideAttached && emojiState && isFocused() && !byKeyboardOpen && emojiKeyboardFrameLayout != null && !nggramPanelHidePending) {
        // NGgram: back to the keyboard (Android 11+). The old way froze drawing until the keyboard showed, but the keyboard's
        // animation waits for the app's frames, so both waited on each other for about half a second. Now the panel stays
        // until the keyboard starts to come (NggramImeSlide.onImePrepare) and goes in that same layout pass: no freeze, no jump.
        nggramPanelHidePending = true;
        Keyboard.show(inputView);
        UI.post(nggramPanelHideFallback, 500);
        nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(textInputHasSelection ? R.drawable.baseline_format_text_24 : EmojiLayout.getTargetIcon(true)), false);
        return;
      }
      nggramPanelHidePending = false;
      if (byKeyboardOpen || !slideOut || (emojiState && isFocused()) || !nggramSlidePanelOut()) {
        nggramFinishPanelSlide(); // NGgram
        if (emojiKeyboardFrameLayout != null) {
          emojiKeyboardFrameLayout.setVisible(false);
        }
      }
      if (emojiState && isFocused() && !byKeyboardOpen) {
        emojiKeyboardFrameLayout.showKeyboard(inputView);
      }
      setEmojiShown(false, true);
      // NGgram: back to the keyboard: the icon swaps in one frame, as before the morph; the keyboard's own animation starts in the same frames and made the morph stutter
      nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(getTargetIcon(true)), nggramPanelLeaving);
    }
  }

  // NGgram: see closeEmojiKeyboard
  private boolean nggramImeSlideAttached, nggramPanelHidePending;
  private final Runnable nggramPanelHideFallback = this::nggramFinishPanelHide; // the keyboard never came (hardware keyboard, IME refused)

  private void nggramFinishPanelHide () {
    if (!nggramPanelHidePending) {
      return;
    }
    nggramPanelHidePending = false;
    UI.cancel(nggramPanelHideFallback);
    nggramDropPanelDrag();
    if (emojiShown) {
      if (emojiKeyboardFrameLayout != null) {
        emojiKeyboardFrameLayout.setVisible(false);
      }
      setEmojiShown(false, true);
      nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(getTargetIcon(true)), false);
    }
  }

  private void updateRecordLayout () {
    context().getRecordAudioVideoController().updatePositions();
  }

  /*@Override
  public boolean onBackspace () {
    if (inputView.length() > 0) {
      inputView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
      return true;
    }
    return false;
  }

  @Override
  public void onEmojiSelected (String emoji) {
    inputView.onEmojiSelected(emoji);
  }*/

  @Override
  public void onEnterEmoji (String emoji) {
    inputView.onEmojiSelected(emoji);
  }

  @Override
  public void onEnterCustomEmoji (TGStickerObj sticker) {
    inputView.onCustomEmojiSelected(sticker);
  }

  @Override
  public long getStickerSuggestionsChatId () {
    return getChatId();
  }

  @Override
  public long getOutputChatId () {
    return getChatId();
  }

  @Override
  public boolean onSendSticker (View view, TGStickerObj sticker, TdApi.MessageSendOptions sendOptions) {
    if (lastJunkTime == 0l || SystemClock.uptimeMillis() - lastJunkTime >= JUNK_MINIMUM_DELAY) {
      if (sendSticker(view, sticker.getSticker(), sticker.getFoundByEmoji(), true, sendOptions)) {
        lastJunkTime = SystemClock.uptimeMillis();
        return true;
      }
    }
    return false;
  }

  @Override
  public boolean onSendGIF (View view, TdApi.Animation animation) {
    if (lastJunkTime == 0l || SystemClock.uptimeMillis() - lastJunkTime >= JUNK_MINIMUM_DELAY) {
      if (sendAnimation(view, animation, true)) {
        lastJunkTime = SystemClock.uptimeMillis();
        return true;
      }
    }
    return false;
  }

  @Override
  public void onDeleteEmoji () {
    if (inputView.length() > 0) {
      inputView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
    }
  }

  /** NGgram: sends what is in the message box, as the Send button does (the voice preview's "Send as text"). */
  public void nggramSendInput () {
    if (sendButton != null && inputView != null && inputView.getText().length() > 0) {
      onClick(sendButton);
    }
  }

  @Override
  public void onSearchRequested (EmojiLayout layout, boolean areStickers) {
    if (inputView == null || !canWriteMessages() || inPreviewMode) {
      setInputInlineBot(0, "@" + tdlib.getAnimationSearchBotUsername());
      return;
    }
    nggramOpenMediaSearch(!areStickers);
  }

  /**
   * NGgram, as Telegram: the sticker and GIF tabs search in a field of their own above the message box (with mood chips),
   * not by typing @gif into the message; ← or Back brings the panel back.
   */
  private @Nullable com.dpkydv.nggram.chats.NggramMediaSearch nggramMediaSearch;

  private void nggramOpenMediaSearch (boolean gifs) {
    if (nggramMediaSearch != null && nggramMediaSearch.getParent() != null) {
      nggramCloseMediaSearch(false);
    }
    nggramMediaSearch = new com.dpkydv.nggram.chats.NggramMediaSearch(context(), tdlib, gifs, new com.dpkydv.nggram.chats.NggramMediaSearch.Host() {
      @Override
      public void onStickerPicked (View view, TGStickerObj sticker) {
        if (onSendSticker(view, sticker, Td.newSendOptions())) {
          nggramCloseMediaSearch(false);
        }
      }

      @Override
      public void onGifPicked (View view, TdApi.Animation animation) {
        if (onSendGIF(view, animation)) {
          nggramCloseMediaSearch(false);
        }
      }

      @Override
      public void onSearchClose () {
        nggramCloseMediaSearch(true);
      }

      @Override
      public long chatId () {
        return getChatId();
      }
    });
    nggramMediaSearch.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    nggramAddSearchRow(nggramMediaSearch);
    nggramPanelToSearch();
    nggramMediaSearch.focus();
  }

  /**
   * NGgram: the emoji panel gives its place to the keyboard of the search field over the message box: it stays until that
   * keyboard starts to come and goes in the same layout pass, as when it goes back to the message box's own
   * (closeEmojiKeyboard). It went first: the message box fell to the bottom of the screen and came back up with the
   * keyboard.
   */
  private void nggramPanelToSearch () {
    emojiState = false; // it goes without bringing the message box's keyboard
    if (nggramImeSlideAttached && emojiShown && !nggramPanelExpanded && !getKeyboardState() && isFocused()) {
      nggramFinishPanelSlide();
      nggramPanelHidePending = true;
      UI.cancel(nggramPanelHideFallback);
      UI.post(nggramPanelHideFallback, 500);
    } else {
      forceCloseEmojiKeyboard();
    }
  }

  /** NGgram: the search closed before its keyboard came: the panel stays. */
  private void nggramKeepPanel () {
    if (nggramPanelHidePending && emojiShown && !emojiState) {
      nggramPanelHidePending = false;
      UI.cancel(nggramPanelHideFallback);
    }
  }

  private boolean nggramCloseMediaSearch (boolean reopenPanel) {
    if (nggramMediaSearch == null || nggramMediaSearch.getParent() == null) {
      return false;
    }
    nggramMediaSearch.hideKeyboard();
    nggramRemoveSearchRow(nggramMediaSearch);
    nggramMediaSearch = null;
    if (reopenPanel && !isDestroyed()) {
      nggramKeepPanel();
      openEmojiKeyboard();
    }
    return true;
  }

  // NGgram, as Telegram: the emoji / sticker / GIF panel grows to the whole chat when its tab row is dragged up
  private boolean nggramPanelExpanded;

  @Override
  public boolean nggramOnPanelDrag (EmojiLayout layout, float dy, boolean finished) {
    if (emojiKeyboardFrameLayout == null || !emojiShown || messagesView == null) {
      return false;
    }
    if (nggramPanelDragRoom == 0) {
      return !finished && nggramStartPanelDrag(dy > 0);
    }
    // It follows the finger (it stood still, and jumped up or down once the finger had gone 40dp and let go)
    final int room = nggramPanelDragRoom;
    final float offset = Math.max(0f, Math.min(room, nggramPanelDragFrom - dy));
    emojiKeyboardFrameLayout.nggramDragTo(offset);
    if (!finished) {
      return true;
    }
    nggramPanelDragRoom = 0;
    final float moved = offset - nggramPanelDragFrom;
    final boolean expand = moved >= Screen.dp(24f) || (moved > -Screen.dp(24f) && nggramPanelExpanded);
    if (nggramPanelExpanded != expand) {
      nggramPanelExpanded = expand;
      emojiKeyboardFrameLayout.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
    }
    if (expand) {
      nggramShrinkPanelRow(); // it goes on from here in the chat's view, at the same height (KeyboardFrameLayout)
      emojiKeyboardFrameLayout.requestAdditionalHeight(room, null);
    } else {
      emojiKeyboardFrameLayout.requestAdditionalHeight(0, this::nggramShrinkPanelRow);
    }
    nggramPostQuickResultRefresh();
    return true;
  }

  /** How far the panel goes under the finger that has it now (px, 0: none has), and how far over its place it was taken. */
  private int nggramPanelDragRoom;
  private float nggramPanelDragFrom;
  /** How much taller than its place the panel is laid out in it (px): the message box's row ends that much below the screen. */
  private int nggramPanelRowExtra;

  /** The panel is on its way up over the chat or back, by the finger or by itself. */
  private boolean nggramIsPanelMoving () {
    return nggramPanelDragRoom != 0 || (emojiKeyboardFrameLayout != null && emojiKeyboardFrameLayout.nggramIsResizing());
  }

  private boolean nggramStartPanelDrag (boolean down) {
    if (nggramPanelSliding) {
      return false; // on its way in or out
    }
    final int laidOut = Math.max(emojiKeyboardFrameLayout.contentView.getAdditionalHeight(), nggramPanelRowExtra);
    final int room = laidOut > 0 ? laidOut : nggramPanelGrowRoom();
    final float offset = getKeyboardOffset();
    if (room < Screen.dp(80f) || (down ? offset <= 0f : offset >= room)) {
      return false;
    }
    nggramPanelDragRoom = room;
    nggramPanelDragFrom = offset;
    if (laidOut == 0) {
      nggramPanelRowExtra = room;
      emojiKeyboardFrameLayout.nggramSetDragRoom(room);
      Views.setBottomMargin(bottomWrap, -room);
    }
    return true;
  }

  private void nggramShrinkPanelRow () {
    if (nggramPanelRowExtra != 0) {
      nggramPanelRowExtra = 0;
      emojiKeyboardFrameLayout.nggramSetDragRoom(0);
      Views.setBottomMargin(bottomWrap, 0);
    }
  }

  /** The panel goes, or something takes its place, while it's pulled or on its way back down: its own height at once. */
  private void nggramDropPanelDrag () {
    if (nggramPanelDragRoom != 0 || nggramPanelRowExtra != 0) {
      nggramPanelDragRoom = 0;
      nggramPanelExpanded = false;
      emojiKeyboardFrameLayout.requestAdditionalHeight(0, null);
      emojiKeyboardFrameLayout.nggramEndAdditionalHeight();
      nggramShrinkPanelRow();
    }
  }

  /**
   * How much the panel can grow. As Telegram, the message box stays in sight above the panel, so it grows until the box
   * (with the reply, files or Undo send over it) is right under the player band and the bars. Measured from the panel, the
   * box went under the app bar, and with a song playing the panel's own tabs were behind the player.
   */
  private int nggramPanelGrowRoom () {
    final int[] content = new int[2];
    contentView.getLocationInWindow(content);
    return Math.max(0, nggramBottomControlsTop() - content[1] - nggramTopCover() - Screen.dp(8f));
  }

  private void nggramSetPanelExpanded (boolean expanded) {
    if (emojiKeyboardFrameLayout == null || nggramPanelExpanded == expanded) {
      return;
    }
    final int extra = expanded ? nggramPanelGrowRoom() : 0;
    if (expanded && extra < Screen.dp(80f)) {
      return; // no room to grow
    }
    nggramPanelExpanded = expanded;
    emojiKeyboardFrameLayout.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
    emojiKeyboardFrameLayout.requestAdditionalHeight(extra, null);
    nggramPostQuickResultRefresh();
  }

  @Override
  public boolean nggramCanSearchEmoji () {
    return inputView != null && !inPreviewMode;
  }

  /**
   * NGgram: the emoji page's "Search emoji" (Telegram's): the emoji panel gives way to a search field above the message
   * box with the keyboard below it; the matching emoji show as they are typed, and a tap puts one in the message.
   * ← or Back brings the emoji panel back (NggramEmojiSearch).
   */
  private @Nullable com.dpkydv.nggram.chats.NggramEmojiSearch nggramEmojiSearch;

  @Override
  public void nggramOnEmojiSearch (EmojiLayout layout) {
    if (inputView == null || !canWriteMessages()) {
      return;
    }
    if (nggramEmojiSearch == null) {
      nggramEmojiSearch = new com.dpkydv.nggram.chats.NggramEmojiSearch(context(), tdlib, new com.dpkydv.nggram.chats.NggramEmojiSearch.Host() {
        @Override
        public void onEmojiPicked (String emoji) {
          if (inputView != null) {
            inputView.onEmojiSelected(emoji);
          }
        }

        @Override
        public void onSearchClose () {
          nggramCloseEmojiSearch(true);
        }
      });
      nggramEmojiSearch.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    if (nggramEmojiSearch.getParent() == null) {
      // Above the message box (the owner's choice): the search and its emoji, then the message box, then the keyboard
      nggramAddSearchRow(nggramEmojiSearch);
    }
    nggramPanelToSearch();
    nggramEmojiSearch.focus();
  }

  /** NGgram: closes the emoji search; {@code reopenPanel}: the emoji panel comes back (← or Back). */
  private boolean nggramCloseEmojiSearch (boolean reopenPanel) {
    return nggramCloseEmojiSearch(reopenPanel, false);
  }

  /**
   * {@code keepKeyboard}: the keyboard stays up and goes to the message box (after Send, to type on), instead of
   * closing with the search.
   */
  private boolean nggramCloseEmojiSearch (boolean reopenPanel, boolean keepKeyboard) {
    if (nggramEmojiSearch == null || nggramEmojiSearch.getParent() == null) {
      return false;
    }
    if (keepKeyboard && inputView != null) {
      inputView.requestFocus(); // the keyboard moves to the message box without closing
    } else {
      nggramEmojiSearch.hideKeyboard();
    }
    nggramRemoveSearchRow(nggramEmojiSearch);
    if (keepKeyboard && inputView != null) {
      Keyboard.show(inputView);
    }
    if (reopenPanel && !isDestroyed()) {
      nggramKeepPanel();
      openEmojiKeyboard();
    }
    return true;
  }

  public void onInputTextChange (CharSequence charSequence, boolean byUserAction) {
    if (sendMenu != null) {
      sendMenu.hideMenu();
    }
    if (emojiLayout != null) {
      emojiLayout.onTextChanged(charSequence);
    }
    updateSendButton(charSequence, true);
    if (byUserAction) {
      setTyping(charSequence.length() > 0);
      inputView.setTextChangedSinceChatOpened(true);
    }
    nggramRefreshQuickResult(); // NGgram: Quick results while typing
  }

  // NGgram: Quick results while typing (idea from exteraGram): a sum after "=", a unit or currency conversion or the time
  // in a city typed in the message box is answered on the device in a chip above it. A tap puts the answer in the box; the cross or a
  // long press hides it until the text is another query. It steps aside while mention, command, inline bot or emoji
  // suggestions show (they are above the box too), and with the box hidden (search, a Join button).

  private @Nullable com.dpkydv.nggram.chats.NggramQuickResultView nggramQuickResult;
  /** The query whose result was hidden with the cross or a long press. */
  private @Nullable String nggramQuickResultDismissed;
  private final Runnable nggramQuickResultRefresh = this::nggramRefreshQuickResult;

  /** Checks again on the next frame: the suggestions above the box have just been shown or hidden. */
  public void nggramPostQuickResultRefresh () {
    if (nggramQuickResult != null) {
      nggramQuickResult.removeCallbacks(nggramQuickResultRefresh);
      nggramQuickResult.post(nggramQuickResultRefresh);
    }
  }

  private void nggramRefreshQuickResult () {
    if (nggramQuickResult == null) {
      return;
    }
    nggramQuickResult.removeCallbacks(nggramQuickResultRefresh);
    com.dpkydv.nggram.chats.NggramQuickResults.Result result = null;
    boolean halfTyped = false;
    if (!isDestroyed() && inputView != null && bottomWrap != null
      && bottomWrap.getVisibility() == View.VISIBLE && inputView.getVisibility() == View.VISIBLE
      && com.dpkydv.nggram.NggramSettings.instance().quickResults()
      && !inSearchMode() && !inSelectMode() // the search bar covers the message box, the selection toolbar takes the chip's row
      && !nggramPanelExpanded // nor with the panel pulled up over the chat: above the message box is the pinned message then
      && !context.areInlineResultsVisible() && !context.isEmojiSuggestionsVisible()) {
      result = com.dpkydv.nggram.chats.NggramQuickResults.compute(inputView.getText(), android.text.format.DateFormat.is24HourFormat(context), this::nggramPostQuickResultRefresh);
      // A sum half typed ("=12*") keeps the last answer up for a moment: the next key usually makes it a sum again
      final String typed = inputView.getText().toString().trim();
      halfTyped = result == null && typed.startsWith("=") && !typed.equals(nggramQuickResultDismissed);
      if (result != null && result.query.equals(nggramQuickResultDismissed)) {
        result = null;
      }
    }
    if (result == null && inputView != null && inputView.getText().length() == 0) {
      nggramQuickResultDismissed = null; // a new message: a dismissed query may show again
    }
    nggramQuickResult.setResult(result, isFocused(), halfTyped);
    if (result != null && result.kind == com.dpkydv.nggram.chats.NggramQuickResults.KIND_TIME) {
      nggramQuickResult.postDelayed(nggramQuickResultRefresh, 60000L - System.currentTimeMillis() % 60000L); // a clock: right the next minute too
    }
  }

  private void nggramUseQuickResult (@NonNull com.dpkydv.nggram.chats.NggramQuickResults.Result result) {
    if (inputView == null || isDestroyed()) {
      return;
    }
    inputView.setInput(result.insert, true, true);
  }

  @Override
  public boolean isEmojiInputEmpty () {
    return inputView == null || inputView.getText().length() == 0;
  }

  /** The height of the bars over the top of the messages now (they already fold away with in-chat search). */
  public int getTopOffset () {
    return topBar.getTotalVisualHeight();
  }

  /** NGgram: how far the call / audio band under the app bar reaches over the top of this chat (px); a peek has none. */
  public int nggramBandOffset () {
    if (isInForceTouchMode()) {
      return 0;
    }
    final HeaderView headerView = UI.getHeaderView(context);
    return headerView != null ? headerView.getFilling().getPlayerOffset() : 0;
  }

  /**
   * NGgram: everything that covers the top of the messages (px, contentView): the call / audio band, then the bars
   * (topic tabs, pinned message, join requests…), which sit below it.
   */
  public int nggramTopCover () {
    return nggramBandOffset() + getTopOffset();
  }

  public final void onMessagesFrameChanged () {
    nggramUpdateSideTabsOffset(); // NGgram
    nggramUpdateCorners(); // NGgram
    context().updateHackyOverlaysPositions();
    manager.onViewportMeasure();
    nggramUpdateFilesPosition();
    if (messagesView != null) {
      messagesView.invalidate();
    }
  }

  // NGgram, frame drops: the bars above the messages (topic tabs, pinned message, join requests…) move a step on every
  // frame of their animation, and onMessagesFrameChanged laid the window out (the side tabs' margin) and checked the
  // visible messages on each of them. Now a step only moves what follows the bars: the side tabs (by translation), the
  // corners, the overlays and the date strip (an invalidate). The rest (the side tabs laid out at their place, the
  // visible messages checked: the full onMessagesFrameChanged) runs once the bars rest, NGGRAM_BARS_SETTLE_MS after their
  // last step (a single change too), or once the chat has focus when that is while it slides in.
  private static final long NGGRAM_BARS_SETTLE_MS = 48, NGGRAM_IME_SETTLE_MS = 600;
  private final Runnable nggramBarsSettled = this::nggramOnBarsSettled;

  private void nggramOnBarsMoved () {
    nggramUpdateSideTabsOffset(true);
    nggramUpdateCorners();
    context().updateHackyOverlaysPositions();
    nggramUpdateFilesPosition();
    if (messagesView != null) {
      messagesView.invalidate();
      messagesView.removeCallbacks(nggramBarsSettled);
      // Riding on the keyboard the end comes by itself (updateReplyView): never in between, however slow the frames are
      messagesView.postDelayed(nggramBarsSettled, nggramImeOffset != 0f && !nggramPanelSliding ? NGGRAM_IME_SETTLE_MS : NGGRAM_BARS_SETTLE_MS);
    }
  }

  /** The files to send, over the message box: they only move with an emoji panel that is on its way (they were laid out on every step). */
  private void nggramUpdateFilesPosition () {
    if (attachedFiles == null || attachedFiles.getParent() == null) {
      return;
    }
    if (nggramIsPanelMoving()) {
      attachedFiles.nggramFollow(getInputOffset(false));
    } else {
      attachedFiles.updatePosition(true);
      attachedFiles.setTranslationY(nggramImeOffset);
    }
  }

  private void nggramOnBarsSettled () {
    if (isDestroyed() || manager == null || messagesView == null) {
      return;
    }
    if (manager.isSlideRunning()) {
      manager.nggramRunAfterSlide(() -> {
        if (!isDestroyed()) {
          onMessagesFrameChanged();
        }
      });
      return;
    }
    onMessagesFrameChanged();
  }

  private final int[] cursorCoordinates = new int[2], symbolUnderCursorPosition = new int[2];

  public int[] getInputCursorOffset () {
    if (inputView == null) {
      cursorCoordinates[0] = cursorCoordinates[1] = 0;
      return cursorCoordinates;
    }
    inputView.getSymbolUnderCursorPosition(symbolUnderCursorPosition);
    cursorCoordinates[0] = symbolUnderCursorPosition[0] + inputView.getLeft() + inputView.getPaddingLeft();
    int y = context.getRootView().getMeasuredHeight() - getInputOffset(true) - extraBottomInset;
    // cursorCoordinates[1] = symbolUnderCursorPosition[1] - inputView.getLineHeight() + context.getRootView().getMeasuredHeight() - extraBottomInset - getInputOffset(true) - Screen.dp(40);
    cursorCoordinates[1] = y;
    return cursorCoordinates;
  }

  /** NGgram: from the bottom of the screen to the top of the message box: what a bar over it has to clear. */
  public int nggramMessageBoxHeight () {
    return getInputOffset(false) + extraBottomInset;
  }

  public int getInputOffset (boolean excludeTranslation) {
    if (bottomWrap.getVisibility() == View.GONE) {
      return 0;
    }
    float bottom = bottomWrap.getMeasuredHeight();
    if (nggramPanelRowExtra != 0) {
      bottom -= Math.max(0, bottomWrap.getBottom() - contentView.getHeight()); // NGgram: what a panel that's pulled up has below the screen
    }
    if (!excludeTranslation) {
      bottom += getReplyOffset();
      bottom += nggramUndoBarOffset(); // NGgram: inline results and the files to send sit above the Undo send bar
    }
    bottom += getKeyboardOffset();
    bottom -= extraBottomInset;
    return (int) bottom;
  }

  // NGgram: with Expressive design a snackbar (in place of a toast) floats 8dp above the message box, its reply bar and
  // the Undo send bar while this chat is in front, not over the box. Kept up to date as they change height; cleared on
  // blur and destroy.
  private void nggramUpdateSnackbarRoom () {
    if (bottomWrap == null) {
      return;
    }
    final int px = isFocused() && bottomWrap.getVisibility() == View.VISIBLE ? getInputOffset(false) + Screen.dp(8f) : 0;
    com.dpkydv.nggram.appearance.NggramSnackbar.setBottomObstruction(bottomWrap, px, true);
  }

  // NGgram: the top, in window coordinates, of what sits at the bottom of this chat: the message box with the reply,
  // Undo send and file bars over it, or the Join / Mute bar where it rests (not where it folds into a FAB); -1 when
  // neither shows. The chat export's progress bar floats above it, so it never covers the message box.
  private final int[] nggramBottomLocation = new int[2];

  // NGgram: the room the chat export's progress bar takes above the message box: the scroll, mention and reaction
  // buttons, the folded Join / Mute button and the selection toolbar go above it (its Cancel would sit on the scroll
  // button). No loop: the bar follows nggramBottomControlsTop, the resting places, which don't use getButtonsOffset.
  private int nggramBottomOverlayRoom;

  public void nggramSetBottomOverlayRoom (int px) {
    if (nggramBottomOverlayRoom != px) {
      nggramBottomOverlayRoom = px;
      if (!isDestroyed() && bottomWrap != null) {
        checkScrollButtonOffsets();
      }
    }
  }

  public int nggramBottomControlsTop () {
    if (isDestroyed() || bottomWrap == null) {
      return -1;
    }
    if (bottomWrap.getVisibility() == View.VISIBLE && bottomWrap.getWindowToken() != null) {
      bottomWrap.getLocationInWindow(nggramBottomLocation);
      return nggramBottomLocation[1] - (int) (getReplyOffset() + getAttachedFilesOffset() + nggramUndoBarOffset());
    }
    if (bottomBar != null && bottomBar.getVisibility() == View.VISIBLE && bottomBar.getWindowToken() != null) {
      bottomBar.getLocationInWindow(nggramBottomLocation);
      return nggramBottomLocation[1] - (int) bottomBar.getTranslationY();
    }
    return -1;
  }

  // Stickers

  private static final long JUNK_MINIMUM_DELAY = 200l;
  private long lastJunkTime;

  // Record

  public LinearLayout getBottomWrap () {
    return bottomWrap;
  }

  // Send sticker

  private boolean sendContent (View view, int rightId, int defaultRes, int specificRes, int specificUntilRes, boolean canReply, TdApi.MessageSendOptions sendOptions, Future<TdApi.InputMessageContent> content) {
    return sendContent(view, rightId, defaultRes, specificRes, specificUntilRes, canReply ? this::obtainReplyTo : null, sendOptions, content);
  }

  private boolean showGifRestriction (View view) {
    return showSlowModeRestriction(view, null) || showRestriction(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil);
  }

  public boolean showPhotoVideoRestriction (View view) { // TODO separate photos & videos
    return showPhotoVideoRestriction(view, true, true);
  }

  public boolean showPhotoVideoRestriction (View view, boolean checkPhotos, boolean checkVideos) { // TODO separate photos & videos
    Tdlib.RestrictionStatus photosStatus = checkPhotos ? tdlib.getRestrictionStatus(chat, RightId.SEND_PHOTOS) : null;
    Tdlib.RestrictionStatus videosStatus = checkVideos ? tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) : null;
    if (photosStatus == null && videosStatus == null) {
      return false;
    }

    if (showSlowModeRestriction(view, null)) {
      return true;
    }

    if (videosStatus == null || (videosStatus.isGlobal() && photosStatus != null && !photosStatus.isGlobal())) {
      // photo
      return showRestriction(view, RightId.SEND_PHOTOS, R.string.ChatDisabledPhoto, R.string.ChatRestrictedPhoto, R.string.ChatRestrictedPhotoUntil);
    }
    if (photosStatus == null || (photosStatus.isGlobal() && videosStatus != null && !videosStatus.isGlobal())) {
      // video
      return showRestriction(view, RightId.SEND_PHOTOS, R.string.ChatDisabledVideo, R.string.ChatRestrictedVideo, R.string.ChatRestrictedVideoUntil);
    }
    return showRestriction(view, RightId.SEND_PHOTOS, R.string.ChatDisabledMedia, R.string.ChatRestrictedMedia, R.string.ChatRestrictedMediaUntil);
  }

  public boolean showRestriction (View view, @RightId int rightId) {
    CharSequence text = tdlib.getDefaultRestrictionText(chat, rightId);
    return showRestriction(view, text);
  }

  public boolean showSlowModeRestriction (View v, @Nullable TdApi.MessageSendOptions sendOptions) {
    if (nggramHoldingFiles) {
      return false; // NGgram: Undo send, checked before the files began to wait (nggramHoldFiles)
    }
    CharSequence restriction = tdlib().getSlowModeRestrictionText(getChatId(), sendOptions != null ? sendOptions.schedulingState : null);
    if (restriction != null) {
      if (v == sendButton || v == recordButton) {
        showBottomHint(restriction, true);
        isSlowModeRestrictionHintVisible = true;
        return true;
      }
      showRestriction(v, restriction);
      return true;
    }

    return false;
  }

  public boolean showRestriction (View view, CharSequence restrictionText) {
    if (restrictionText != null) {
      if (view == sendButton || view == recordButton) {
        showBottomHint(restrictionText, true);
      } else if (view == null) {
        UI.showToast(restrictionText, Toast.LENGTH_SHORT);
      } else {
        context().tooltipManager().builder(view).icon(R.drawable.baseline_warning_24).controller(this).show(tdlib, restrictionText).hideDelayed();
      }
      return true;
    }
    return false;
  }

  public boolean showRestriction (View view, @RightId int rightId, int defaultRes, int specificRes, int specificUntilRes) {
    CharSequence restrictionText = tdlib.buildRestrictionText(chat, rightId, defaultRes, specificRes, specificUntilRes);
    return showRestriction(view, restrictionText);
  }

  private boolean sendContent (View view, @RightId int rightId, int defaultRes, int specificRes, int specificUntilRes, Future<ReplyInfo> replyToFuture, TdApi.MessageSendOptions initialSendOptions, Future<TdApi.InputMessageContent> content) {
    if (showSlowModeRestriction(view, initialSendOptions) || showRestriction(view, rightId, defaultRes, specificRes, specificUntilRes))
      return false;
    pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
      ReplyInfo replyInfo = replyToFuture != null ? replyToFuture.getValue() : null;
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        modifiedSendOptions,
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );

      TdApi.InputMessageContent inputMessageContent = content.getValue();
      tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, inputMessageContent, null);
    });
    return true;
  }

  private boolean sendSticker (View view, TdApi.Sticker sticker, String emoji, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    if (sticker == null) {
      return false;
    }
    if (Td.isPremium(sticker) && tdlib.ui().showPremiumAlert(this, view, TdlibUi.PremiumFeature.STICKER)) {
      return false;
    }
    if (Td.customEmojiId(sticker) != 0 && canWriteMessages() && inputView != null) {
      inputView.onCustomEmojiSelected(sticker);
      return false;
    }
    if (Td.customEmojiId(sticker) != 0 && canWriteMessages() && inputView != null) {
      inputView.onCustomEmojiSelected(sticker);
      return false;
    }
    if (com.dpkydv.nggram.chats.NggramStickerNoPack.applies(sticker)) {
      return nggramSendStickerWithoutPack(view, sticker, emoji, allowReply, initialSendOptions);
    }
    return sendContent(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil, allowReply, initialSendOptions, () -> new TdApi.InputMessageSticker(new TdApi.InputSticker(new TdApi.InputFileId(sticker.sticker.id), null, 0, 0), emoji));
  }

  /**
   * NGgram: as a new file, so the sticker doesn't lead to its pack (NggramStickerNoPack). As {@link #sendContent}, but where
   * it goes (topic, reply) is kept from the tap: a sticker that has to be downloaded first may be ready on another screen.
   */
  private boolean nggramSendStickerWithoutPack (View view, TdApi.Sticker sticker, String emoji, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    if (showSlowModeRestriction(view, initialSendOptions) || showRestriction(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil)) {
      return false;
    }
    pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
      final long chatId = chat.id;
      final ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
      final TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      final TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      final TdApi.MessageSendOptions sendOptions = Td.newSendOptions(modifiedSendOptions, getInputSuggestedPostInfo(replyInfo), obtainSilentMode());
      com.dpkydv.nggram.chats.NggramStickerNoPack.make(tdlib, sticker, emoji, content -> {
        if (content != null) {
          tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, content, null);
        } else {
          UI.showToast(R.string.NggramStickerNoPackFailed, Toast.LENGTH_SHORT);
        }
      });
    });
    return true;
  }

  private void sendSticker (String path, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    sendContent(null, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledStickers, R.string.ChatRestrictedStickers, R.string.ChatRestrictedStickersUntil, allowReply, initialSendOptions, () -> new TdApi.InputMessageSticker(new TdApi.InputSticker(TD.createInputFile(path), null, 0, 0), null));
  }

  private boolean sendAnimation (View view, TdApi.Animation animation, boolean allowReply) {
    return sendContent(view, RightId.SEND_OTHER_MESSAGES, R.string.ChatDisabledGifs, R.string.ChatRestrictedGifs, R.string.ChatRestrictedGifsUntil, allowReply, Td.newSendOptions(), () -> TD.toInputMessageContent(animation));
  }

  private void sendDice (View view, String emoji) {
    int disabledRes, restrictedRes, restrictedUntilRes;
    if (ContentPreview.EMOJI_DART.textRepresentation.equals(emoji)) {
      disabledRes = R.string.ChatDisabledDart;
      restrictedRes = R.string.ChatRestrictedDart;
      restrictedUntilRes = R.string.ChatRestrictedDartUntil;
    } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(emoji)) {
      disabledRes = R.string.ChatDisabledDice;
      restrictedRes = R.string.ChatRestrictedDice;
      restrictedUntilRes = R.string.ChatRestrictedDiceUntil;
    } else {
      disabledRes = R.string.ChatDisabledStickers;
      restrictedRes = R.string.ChatRestrictedStickers;
      restrictedUntilRes = R.string.ChatRestrictedStickersUntil;
    }
    sendContent(view, RightId.SEND_OTHER_MESSAGES, disabledRes, restrictedRes, restrictedUntilRes, null, Td.newSendOptions(), () -> new TdApi.InputMessageDice(emoji, false));
  }

  // Event log

  private TdApi.ChatAdministrators chatAdmins;
  private RunnableData<TdApi.ChatAdministrators> pendingChatAdminsCallback;

  private void loadChannelAdmins (RunnableData<TdApi.ChatAdministrators> after) {
    if (chatAdmins != null) {
      after.runWithData(chatAdmins);
      return;
    }
    if (pendingChatAdminsCallback != null) {
      pendingChatAdminsCallback = after;
      return;
    }
    pendingChatAdminsCallback = after;

    // TdApi.Function function = new TdApi.GetSupergroupMembers(TD.getChatSupergroupId(chat), new TdApi.ChannelMembersFilterAdministrators(), 0, 200);

    long chatId = chat.id;
    Client.ResultHandler handler = object -> {
      switch (object.getConstructor()) {
        case TdApi.ChatAdministrators.CONSTRUCTOR: {
          tdlib.ui().post(() -> {
            if (!isDestroyed()) {
              TdApi.ChatAdministrators members = (TdApi.ChatAdministrators) object;
              chatAdmins = members;
              pendingChatAdminsCallback.runWithData(members);
            }
          });
          break;
        }
        case TdApi.Error.CONSTRUCTOR: {
          UI.showError(object);
          break;
        }
      }
    };
    if (tdlib.isSupergroupChat(chat) && tdlib.telegramAntiSpamUserId() != 0) {
      tdlib.client().send(new TdApi.GetUser(tdlib.telegramAntiSpamUserId()), ignored -> {
        tdlib.client().send(new TdApi.GetChatAdministrators(chatId), handler);
      });
    } else {
      tdlib.client().send(new TdApi.GetChatAdministrators(chatId), handler);
    }
  }

  private static boolean checkFilter (@IdRes int filterId, TdApi.ChatEventLogFilters filters) {
    if (filters == null) {
      return true;
    }
    if (filterId == R.id.btn_filterAll) {
      return TD.isAll(filters);
    } else if (filterId == R.id.btn_filterRestrictions) {
      return filters.memberRestrictions;
    } else if (filterId == R.id.btn_filterAdmins) {
      return filters.memberPromotions;
    } else if (filterId == R.id.btn_filterMembers) {
      return filters.memberJoins || filters.memberInvites;
    } else if (filterId == R.id.btn_filterInviteLinks) {
      return filters.inviteLinkChanges;
    } else if (filterId == R.id.btn_filterInfo) {
      return filters.infoChanges;
    } else if (filterId == R.id.btn_filterSettings) {
      return filters.settingChanges;
    } else if (filterId == R.id.btn_filterDeletedMessages) {
      return filters.messageDeletions;
    } else if (filterId == R.id.btn_filterEditedMessages) {
      return filters.messageEdits;
    } else if (filterId == R.id.btn_filterPinnedMessages) {
      return filters.messagePins;
    } else if (filterId == R.id.btn_filterLeavingMembers) {
      return filters.memberLeaves;
    } else if (filterId == R.id.btn_filterVideoChats) {
      return filters.videoChatChanges;
    }
    return false;
  }

  private void openEventLogSettings () {
    loadChannelAdmins(result -> {
        if (!isFocused()) {
          return;
        }

        TdApi.ChatEventLogFilters filters = manager.getEventLogFilters();
        long[] userIds = manager.getEventLogUserIds();

        ArrayList<ListItem> items = new ArrayList<>();

        final int[] ids;
        final String[] strings;

        final boolean isChannel = tdlib.isChannel(chat.id);

        if (isChannel) {
          ids = new int[] {
            R.id.btn_filterAll,
            R.id.btn_filterAdmins,
            R.id.btn_filterMembers,
            R.id.btn_filterInviteLinks,
            R.id.btn_filterInfo,
            R.id.btn_filterSettings,
            R.id.btn_filterDeletedMessages,
            R.id.btn_filterEditedMessages,
            R.id.btn_filterPinnedMessages,
            R.id.btn_filterLeavingMembers,
            R.id.btn_filterVideoChats
          };
          strings = new String[] {
            Lang.getString(R.string.EventLogFilterAll),
            Lang.getString(R.string.EventLogFilterNewAdmins),
            Lang.getString(R.string.EventLogFilterNewMembers),
            Lang.getString(R.string.EventLogFilterInviteLinks),
            Lang.getString(R.string.EventLogFilterChannelInfo),
            Lang.getString(R.string.EventLogFilterChannelSettings),
            Lang.getString(R.string.EventLogFilterDeletedMessages),
            Lang.getString(R.string.EventLogFilterEditedMessages),
            Lang.getString(R.string.EventLogFilterPinnedMessages),
            Lang.getString(R.string.EventLogFilterLeavingMembers),
            Lang.getString(R.string.EventLogFilterLiveStreams)
          };
        } else {
          ids = new int[] {
            R.id.btn_filterAll,
            R.id.btn_filterRestrictions,
            R.id.btn_filterAdmins,
            R.id.btn_filterMembers,
            R.id.btn_filterInviteLinks,
            R.id.btn_filterInfo,
            R.id.btn_filterSettings,
            R.id.btn_filterDeletedMessages,
            R.id.btn_filterEditedMessages,
            R.id.btn_filterPinnedMessages,
            R.id.btn_filterLeavingMembers,
            R.id.btn_filterVideoChats
          };
          strings = new String[] {
            Lang.getString(R.string.EventLogFilterAll),
            Lang.getString(R.string.EventLogFilterNewRestrictions),
            Lang.getString(R.string.EventLogFilterNewAdmins),
            Lang.getString(R.string.EventLogFilterNewMembers),
            Lang.getString(R.string.EventLogFilterInviteLinks),
            Lang.getString(R.string.EventLogFilterGroupInfo),
            Lang.getString(R.string.EventLogFilterGroupSettings),
            Lang.getString(R.string.EventLogFilterDeletedMessages),
            Lang.getString(R.string.EventLogFilterEditedMessages),
            Lang.getString(R.string.EventLogFilterPinnedMessages),
            Lang.getString(R.string.EventLogFilterLeavingMembers),
            Lang.getString(R.string.EventLogFilterVoiceChats)
          };
        }

        boolean isFirst = true;
        int i = 0;

        for (int id : ids) {
          if (isFirst) {
            isFirst = false;
          } else {
            items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          }
          items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, id == R.id.btn_filterAll ? id : R.id.btn_filter, 0, strings[i], id, checkFilter(id, filters)).setData(filters));
          i++;
        }
        items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM).setTextColorId(ColorId.background));

        items.add(new ListItem(ListItem.TYPE_SHADOW_TOP).setTextColorId(ColorId.background));

        items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION, R.id.btn_members, 0, R.string.EventLogAllAdmins, userIds == null));

        if (tdlib.isSupergroupChat(chat)) {
          TdApi.SupergroupFullInfo fullInfo = tdlib.cache().supergroupFull(ChatId.toSupergroupId(chat.id));
          if (fullInfo != null && fullInfo.hasAggressiveAntiSpamEnabled) {
            long userId = tdlib.telegramAntiSpamUserId();
            if (userId != 0) {
              items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
              items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.user, 0, tdlib.cache().userName(userId), userIds == null || ArrayUtils.indexOf(userIds, userId) != -1).setLongId(userId).setLongValue(userId));
            }
          }
        }

        for (TdApi.ChatAdministrator admin : chatAdmins.administrators) {
          items.add(new ListItem(ListItem.TYPE_SEPARATOR_FULL));
          items.add(new ListItem(ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR, R.id.user, 0, tdlib.cache().userName(admin.userId), userIds == null || ArrayUtils.indexOf(userIds, admin.userId) != -1).setLongId(admin.userId).setLongValue(admin.userId));
        }


        ListItem[] array = new ListItem[items.size()];
        items.toArray(array);

        final SettingsWrapBuilder b = new SettingsWrapBuilder(R.id.btn_filter);
        showSettings(b
          .setNeedSeparators(false)
          .setNeedRootInsets(true)
          .setRawItems(array)
          .setSaveStr(R.string.Apply)
          .setAllowResize(true)
          .setDisableToggles(true)
          .setOnActionButtonClick((wrap, view, isCancel) -> {
            if (isCancel) {
              return false;
            }

            final TdApi.ChatEventLogFilters filter = new TdApi.ChatEventLogFilters(
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true,
              true
            );
            final LongList userIds1;


            int i12 = wrap.adapter.indexOfViewById(R.id.btn_members);
            if (i12 != -1 && wrap.adapter.getItems().get(i12).isSelected()) {
              userIds1 = null;
            } else {
              userIds1 = new LongList(chatAdmins != null ? chatAdmins.administrators.length : 10);
            }

            int filterCount = 0;

            final List<ListItem> listItems = wrap.adapter.getItems();
            final int totalCount = listItems.size();
            for (i12 = 0; i12 < totalCount; i12++) {
              ListItem item = listItems.get(i12);
              final int itemId = item.getId();

              if (itemId == R.id.btn_filter) {
                boolean isSelected = item.isSelected();
                if (isSelected) {
                  filterCount++;
                }
                final int checkId = item.getCheckId();
                if (checkId == R.id.btn_filterRestrictions) {
                  filter.memberRestrictions = isSelected;
                } else if (checkId == R.id.btn_filterAdmins) {
                  filter.memberPromotions = isSelected;
                } else if (checkId == R.id.btn_filterMembers) {
                  filter.memberJoins = filter.memberInvites = isSelected;
                } else if (checkId == R.id.btn_filterInviteLinks) {
                  filter.inviteLinkChanges = isSelected;
                } else if (checkId == R.id.btn_filterInfo) {
                  filter.infoChanges = isSelected;
                } else if (checkId == R.id.btn_filterDeletedMessages) {
                  filter.messageDeletions = isSelected;
                } else if (checkId == R.id.btn_filterSettings) {
                  filter.settingChanges = isSelected;
                } else if (checkId == R.id.btn_filterEditedMessages) {
                  filter.messageEdits = isSelected;
                } else if (checkId == R.id.btn_filterPinnedMessages) {
                  filter.messagePins = isSelected;
                } else if (checkId == R.id.btn_filterLeavingMembers) {
                  filter.memberLeaves = isSelected;
                } else if (checkId == R.id.btn_filterVideoChats) {
                  filter.videoChatChanges = isSelected;
                }
              } else if (itemId == R.id.user) {
                if (item.isSelected() && userIds1 != null) {
                  userIds1.append(item.getLongValue());
                }
              }
            }

            if (filterCount == 0 || (userIds1 != null && userIds1.size() == 0)) {
              context.tooltipManager().builder(view).show(null, tdlib, R.drawable.baseline_warning_24, Lang.getString(R.string.EventLogEmptyFilter));
              return true;
            }

            manager.applyEventLogFilters(filter, userIds1 != null ? userIds1.get() : null);

            return false;
          })
          .setSettingProcessor((item, view, isUpdate) -> {
            switch (item.getViewType()) {
              case ListItem.TYPE_CHECKBOX_OPTION:
              case ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR: {
                long userId = item.getLongValue();
                view.setEmojiStatus(userId != 0 ? tdlib.cache().user(userId) : null);
                ((CheckBoxView) view.getChildAt(0)).setChecked(item.isSelected(), isUpdate);
                break;
              }
            }
          })
          .setOnSettingItemClick((view, settingsId, item, doneButton, settingsAdapter, window) -> {
            switch (item.getViewType()) {
              case ListItem.TYPE_CHECKBOX_OPTION:
              case ListItem.TYPE_CHECKBOX_OPTION_WITH_AVATAR:
                break;
              default:
                return;
            }
            final boolean isSelect = ((CheckBoxView) ((SettingView) view).getChildAt(0)).toggle();
            item.setSelected(isSelect);

            final List<ListItem> allItems = settingsAdapter.getItems();
            final int size = allItems.size();

            final int itemId = item.getId();
            if (itemId == R.id.btn_members) {
              // Select/unselect all admins
              for (int i1 = 0; i1 < size; i1++) {
                ListItem userItem = allItems.get(i1);
                if (userItem.getId() == R.id.user && userItem.isSelected() != isSelect) {
                  userItem.setSelected(isSelect);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            } else if (itemId == R.id.user) {
              // Select/unselect user, unselect "All admins"
              int i1 = settingsAdapter.indexOfViewById(R.id.btn_members);
              if (i1 != -1) {
                ListItem allItem = allItems.get(i1);
                if (allItem.isSelected()) {
                  allItem.setSelected(false);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            } else if (itemId == R.id.btn_filterAll) {
              // Select/Unselect all filters
              for (int i1 = 0; i1 < size; i1++) {
                ListItem filterItem = allItems.get(i1);
                if (filterItem.getId() == R.id.btn_filter && filterItem.isSelected() != isSelect) {
                  filterItem.setSelected(isSelect);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            } else if (itemId == R.id.btn_filter) {
              int selectedFilters = 0;
              for (int i1 = 0; i1 < size; i1++) {
                ListItem filterItem = allItems.get(i1);
                if (filterItem.getId() == R.id.btn_filter && filterItem.isSelected()) {
                  selectedFilters++;
                }
              }

              boolean allSelected = selectedFilters == ids.length - 1;

              int i1 = settingsAdapter.indexOfViewById(R.id.btn_filterAll);
              if (i1 != -1) {
                ListItem allItem = allItems.get(i1);
                if (allItem.isSelected() != allSelected) {
                  allItem.setSelected(allSelected);
                  settingsAdapter.updateValuedSettingByPosition(i1);
                }
              }
            }
          })
        );
    });
  }

  // Send text

  public void updateSendButton (CharSequence message, boolean animated) {
    sendButton.setIsActive(message.length() > 0 || isEditingCaption());
    checkSendButton(animated);
  }

  private void checkSendButton (boolean animated) {
    setSendVisible(inputView.getText().length() > 0 || isEditingMessage() || hasAttachedFiles() || nggramHasPictures(), animated && getParentOrSelf().isAttachedToNavigationController());
    nggramUpdateTypingAttach(); // NGgram: editing a message hides it
    nggramUpdateInputEndPadding(); // NGgram: and the text keeps no room for it meanwhile
  }

  private void displaySendButton () {
    sendButton.setVisibility(View.VISIBLE);
  }

  private void hideSendButton () {
    sendButton.setVisibility(View.INVISIBLE);
  }

  private void displayAttachButtons () {
    attachButtons.setVisibility(View.VISIBLE);
    if (canSelectSender()) {
      messageSenderButton.setVisibility(View.VISIBLE);
    }
  }

  private void hideAttachButtons () {
    attachButtons.setVisibility(View.INVISIBLE);
    messageSenderButton.setVisibility(View.INVISIBLE);
    nggramUpdateTypingAttach();
  }

  private void displayEmojiButton () {
    emojiButton.setVisibility(View.VISIBLE);
    emojiButton.setOnClickListener(this);
  }

  private void hideEmojiButton () {
    emojiButton.setVisibility(View.INVISIBLE);
    emojiButton.setOnClickListener(null);
  }

  public SendButton getSendButton () {
    return sendButton;
  }

  public View getAttachButton () {
    return mediaButton;
  }

  private float sendFactor;

  private void setSendFactor (float factor) {
    if (this.sendFactor != factor) {
      this.sendFactor = factor;

      float scale = .5f * factor;

      float scale1 = .5f + scale;
      float alpha = MathUtils.clamp(factor); // NGgram: the spring overshoots the scale only
      sendButton.setAlpha(alpha);
      sendButton.setScaleX(scale1);
      sendButton.setScaleY(scale1);
      nggramApplySendMorph(factor, alpha); // NGgram: Material 3 Expressive icon morph from the record button

      float scale2 = Math.max(0f, 1f - scale);
      attachButtons.setAlpha(1f - alpha);
      attachButtons.setScaleX(scale2);
      attachButtons.setScaleY(scale2);
      messageSenderButton.setSendFactor(alpha);
      nggramUpdateTypingAttach();

      if (tooltipInfo != null && tooltipInfo.isVisible()) {
        tooltipInfo.reposition();
      }
    }
  }

  private static final int ANIMATOR_SEND = 9;

  private final BoolAnimator sendShown = new BoolAnimator(ANIMATOR_SEND, this, com.dpkydv.nggram.appearance.NggramAppMotion.interp(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_FAST, 150l)); // NGgram: the send icon pops in on SPATIAL_FAST

  private void setSendVisible (boolean isVisible, boolean animated) {
    if (isVisible && sendButton != null && sendButton.getVisibility() != View.VISIBLE) { // fix
      displaySendButton();
    }
    if (this.sendShown.getValue() != isVisible || !animated) {
      hideBottomHint();
      if (!sendShown.isAnimating()) {
        if (isVisible) {
          displaySendButton();
        } else {
          displayAttachButtons();
        }
      }
      sendShown.setValue(isVisible, animated && isFocused());
      showMessageMenuTutorial();
    }
  }

  public void sendText (boolean applyMarkdown, TdApi.MessageSendOptions sendOptions) {
    nggramCloseEmojiSearch(false, true); // NGgram: sending collapses the emoji search; the keyboard stays for the message box
    if (inputView != null) {
      // NGgram: only text from the message box (Send, Enter to send) may wait (Undo send); "Send now" skips it.
      sendText(inputView.getOutputText(applyMarkdown), true, applyMarkdown, true, true, sendOptions, !nggramUndoBypass);
    }
  }

  public void sendCommand (InlineResultCommand command) {
    if (command instanceof com.dpkydv.nggram.business.NggramQuickReplyCommands.Result) {
      // NGgram: a quick reply sends all of its messages; the typed "/name" goes
      com.dpkydv.nggram.business.NggramQuickReplyCommands.send(tdlib, getChatId(), ((com.dpkydv.nggram.business.NggramQuickReplyCommands.Result) command).getShortcutId(), () -> {
        if (inputView != null && !isDestroyed()) {
          inputView.setInput("", false, true);
        }
      });
      return;
    }
    pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> {
      if (ChatId.isUserChat(getChatId()) || command.getUsername() == null) {
        sendText(command.getCommand(), true, true, false, sendOptions);
      } else {
        sendText(command.getCommand() + '@' + command.getUsername(), true, true, false, sendOptions);
      }
    });
  }

  public void sendCommand (String command, String username) {
    pickDateOrProceed(Td.newSendOptions(), (sendOptions, disableMarkdown) -> {
      if (ChatId.isPrivate(getChatId()) || username == null || command.contains("@")) {
        if (actionShowing && actionMode == ACTION_BOT_START) {
          hideActionButton();
        }
        sendText(command, false, false, false, sendOptions);
      } else {
        sendText(command + '@' + username, false, false, false, sendOptions);
      }
    });
  }

  private void sendText (String msg, boolean clearInput, boolean allowReply, boolean allowLinkPreview, TdApi.MessageSendOptions sendOptions) {
    sendText(new TdApi.FormattedText(msg, null), clearInput, true, allowReply, allowLinkPreview, sendOptions);
  }

  private boolean isSendingText;

  private void setIsSendingText (boolean isSendingText) {
    if (this.isSendingText != isSendingText) {
      this.isSendingText = isSendingText;
      setStackLocked(isSendingText);
      inputView.setInputBlocked(isSendingText);

      if (!isSendingText && !isDestroyed()) {
        // NGgram: Undo send, what came back while this send was clearing the message box goes back in now
        com.dpkydv.nggram.chats.NggramUndoSend.retryPending(this);
      }
    }
  }

  private void sendText (TdApi.FormattedText msg, boolean clearInput, boolean allowDice, boolean allowReply, boolean allowLinkPreview, TdApi.MessageSendOptions initialSendOptions) {
    sendText(msg, clearInput, allowDice, allowReply, allowLinkPreview, initialSendOptions, false);
  }

  /** NGgram: a GIF made into a video sticker and sent here (a GIF message's menu, the GIF tab's long press). */
  public void nggramSendGifAsSticker (TdApi.File gif) {
    if (TD.isFileLoaded(gif)) {
      nggramSendGifAsSticker(gif.local.path);
      return;
    }
    UI.showToast(R.string.NggramGifStickerMaking, Toast.LENGTH_SHORT);
    tdlib.client().send(new TdApi.DownloadFile(gif.id, 32, 0, 0, true), result -> {
      if (result instanceof TdApi.File && TD.isFileLoaded((TdApi.File) result)) {
        final String path = ((TdApi.File) result).local.path;
        UI.post(() -> {
          if (!isDestroyed()) {
            nggramSendGifAsSticker(path);
          }
        });
      } else {
        UI.post(() -> UI.showToast(R.string.NggramGifStickerFailed, Toast.LENGTH_SHORT));
      }
    });
  }

  private void nggramSendGifAsSticker (String gifPath) {
    UI.showToast(R.string.NggramGifStickerMaking, Toast.LENGTH_SHORT);
    com.dpkydv.nggram.chats.NggramGifSticker.make(gifPath, stickerPath -> {
      if (isDestroyed()) {
        return;
      }
      if (stickerPath != null) {
        sendSticker(stickerPath, true, Td.newSendOptions());
      } else {
        UI.showToast(R.string.NggramGifStickerFailed, Toast.LENGTH_SHORT);
      }
    });
  }

  private boolean nggramAtAllReady; // NGgram: the @all of this send is handled (NggramAtAll)
  private int nggramLongTextMode; // NGgram: 0 ask, 1 in parts, 2 as a file (the next sendText only)
  private boolean nggramPaidConfirmed; // NGgram: the next sendText was paid for (NggramPaidMessages)

  /** NGgram: Stars per message here (who charges for messages), 0 when free. */
  private long nggramPaidStars () {
    if (chat == null) {
      return 0;
    }
    if (canSendMessageToUser instanceof TdApi.CanSendMessageToUserResultUserHasPaidMessages) {
      return ((TdApi.CanSendMessageToUserResultUserHasPaidMessages) canSendMessageToUser).outgoingPaidMessageStarCount;
    }
    return com.dpkydv.nggram.chats.NggramPaidMessages.starsPerMessage(tdlib, chat.id);
  }

  /** NGgram: a message came back unpaid (NggramPaidMessages). */
  public void nggramOnSendFailed (TdApi.Message message) {
    com.dpkydv.nggram.chats.NggramPaidMessages.onSendFailed(this, message);
  }
  private String nggramLongTextName; // NGgram: the file name picked for it

  @SuppressWarnings("unchecked")
  private void sendText (TdApi.FormattedText msg, boolean clearInput, boolean allowDice, boolean allowReply, boolean allowLinkPreview, TdApi.MessageSendOptions initialSendOptions, boolean nggramMayHold) {
    if ((Td.isEmpty(msg) && !(clearInput && inputView != null && inputView.getText().length() > 0)) || (isSendingText && clearInput)) {
      return;
    }
    if (!hasSendBasicMessagePermission()) {
      context().tooltipManager().builder(sendButton != null ? sendButton : inputView).show(tdlib, R.string.MessageInputTextDisabledHint).hideDelayed();
      return;
    }
    // NGgram: @all in a group: a loud pin when I can pin, else a hidden mention of every member
    if (!nggramAtAllReady && com.dpkydv.nggram.chats.NggramAtAll.wants(tdlib, chat, msg)) {
      com.dpkydv.nggram.chats.NggramAtAll.prepare(tdlib, chat, msg, prepared -> {
        if (isDestroyed()) {
          return;
        }
        nggramAtAllReady = true;
        try {
          sendText(prepared, clearInput, allowDice, allowReply, allowLinkPreview, initialSendOptions, nggramMayHold);
        } finally {
          nggramAtAllReady = false;
        }
      });
      return;
    }

    long chatId = getChatId();
    final @Nullable ReplyInfo replyInfo = allowReply ? (clearInput ? getCurrentReplyId() : obtainReplyTo()) : null;
    final TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
    final TdApi.LinkPreviewOptions linkPreviewOptions = allowLinkPreview ? obtainLinkPreviewOptions(false) : new TdApi.LinkPreviewOptions(
      true, "", false, false, false
    );
    final TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);

    TdApi.InputMessageContent content;
    if (allowDice && tdlib.shouldSendAsDice(msg)) {
      int disabledRes, restrictedRes, restrictedUntilRes;
      if (ContentPreview.EMOJI_DART.textRepresentation.equals(msg.text)) {
        disabledRes = R.string.ChatDisabledDart;
        restrictedRes = R.string.ChatRestrictedDart;
        restrictedUntilRes = R.string.ChatRestrictedDartUntil;
      } else if (ContentPreview.EMOJI_DICE.textRepresentation.equals(msg.text)) {
        disabledRes = R.string.ChatDisabledDice;
        restrictedRes = R.string.ChatRestrictedDice;
        restrictedUntilRes = R.string.ChatRestrictedDiceUntil;
      } else {
        disabledRes = R.string.ChatDisabledStickers;
        restrictedRes = R.string.ChatRestrictedStickers;
        restrictedUntilRes = R.string.ChatRestrictedStickersUntil;
      }
      if (showRestriction(sendButton, RightId.SEND_OTHER_MESSAGES, disabledRes, restrictedRes, restrictedUntilRes)) {
        return;
      }
      content = new TdApi.InputMessageDice(msg.text.trim(), clearInput);
    } else {
      content = new TdApi.InputMessageText(msg, com.dpkydv.nggram.chats.NggramLinkFixer.apply(chatId, msg, linkPreviewOptions, tdlib.maxMessageTextLength()), clearInput); // NGgram: link preview fixer
      if (clearInput && inputView != null && (initialSendOptions == null || initialSendOptions.schedulingState == null)) {
        com.dpkydv.nggram.chats.NggramTextFly.capture(inputView); // NGgram: as Telegram, the text flies into its bubble
      }
    }

    boolean forceUpdateOrderOfInstalledStickerSets = Settings.instance().getNewSetting(Settings.SETTING_FLAG_DYNAMIC_ORDER_EMOJI_PACKS);
    final TdApi.MessageSendOptions finalSendOptions = nggramKeepEffect(initialSendOptions, Td.newSendOptions(
      initialSendOptions,
      getInputSuggestedPostInfo(replyInfo),
      obtainSilentMode(),
      forceUpdateOrderOfInstalledStickerSets
    ));
    List<TdApi.Function<?>> functions = (List<TdApi.Function<?>>) (List<?>) TD.sendMessageText(chatId, topicId, replyTo, finalSendOptions, content, tdlib.maxMessageTextLength());
    // NGgram: who charges Stars: ask before paying (unless told not to), then each part carries its price. A long text
    // first gets its own question (parts or a file); the price is asked below, once the parts are known.
    final long nggramStars = nggramPaidStars();
    final boolean nggramLongText = functions.size() > 1 && clearInput && content.getConstructor() == TdApi.InputMessageText.CONSTRUCTOR;
    if (nggramStars > 0 && finalSendOptions.schedulingState == null && !nggramLongText && !nggramPaidConfirmed && com.dpkydv.nggram.chats.NggramPaidMessages.asksBeforeSending(chatId)) {
      long total = com.dpkydv.nggram.chats.NggramPaidMessages.totalFor(functions, nggramStars);
      com.dpkydv.nggram.chats.NggramPaidMessages.confirm(this, chatId, total, (int) (total / nggramStars), () -> {
        nggramPaidConfirmed = true;
        sendText(msg, clearInput, allowDice, allowReply, allowLinkPreview, initialSendOptions, nggramMayHold);
      });
      return;
    }
    // NGgram: too long for one message: ask whether to send it in parts or as one file
    final int nggramLongMode = nggramLongTextMode;
    nggramLongTextMode = 0;
    if (functions.size() > 1 && clearInput && content.getConstructor() == TdApi.InputMessageText.CONSTRUCTOR) {
      if (nggramLongMode == 0) {
        com.dpkydv.nggram.chats.NggramLongText.ask(this, msg, functions.size(), () -> {
          nggramLongTextMode = 1;
          sendText(msg, clearInput, allowDice, allowReply, allowLinkPreview, initialSendOptions, nggramMayHold);
        }, fileName -> {
          nggramLongTextMode = 2;
          nggramLongTextName = fileName;
          sendText(msg, clearInput, allowDice, allowReply, allowLinkPreview, initialSendOptions, nggramMayHold);
        });
        return;
      }
      if (nggramLongMode == 2) {
        // As typed: no Markdown in a file (|| would become a spoiler and vanish)
        TdApi.FormattedText typed = inputView != null && inputView.getText().length() > 0 ? inputView.getOutputText(false) : msg;
        TdApi.InputMessageContent file = com.dpkydv.nggram.chats.NggramLongText.asFile(typed, nggramLongTextName != null ? nggramLongTextName : com.dpkydv.nggram.chats.NggramLongText.fileName(msg));
        if (file != null) {
          functions = new ArrayList<>();
          functions.add(new TdApi.SendMessage(chatId, topicId, replyTo, finalSendOptions, null, file));
        }
      }
    }
    nggramEffectOnFirstOnly(functions); // NGgram: a long text split in parts plays its effect once
    if (nggramStars > 0 && finalSendOptions.schedulingState == null) {
      if (!nggramPaidConfirmed && com.dpkydv.nggram.chats.NggramPaidMessages.asksBeforeSending(chatId)) {
        // Came back from the long-text question: now the price
        final List<TdApi.Function<?>> nggramPending = functions;
        long total = com.dpkydv.nggram.chats.NggramPaidMessages.totalFor(nggramPending, nggramStars);
        final int nggramMode = nggramLongMode;
        final String nggramName = nggramLongTextName;
        com.dpkydv.nggram.chats.NggramPaidMessages.confirm(this, chatId, total, (int) (total / nggramStars), () -> {
          nggramPaidConfirmed = true;
          nggramLongTextMode = nggramMode;
          nggramLongTextName = nggramName;
          sendText(msg, clearInput, allowDice, allowReply, allowLinkPreview, initialSendOptions, nggramMayHold);
        });
        return;
      }
      nggramPaidConfirmed = false;
      com.dpkydv.nggram.chats.NggramPaidMessages.applyStars(functions, nggramStars);
    }

    if (showSlowModeRestriction(sendButton != null ? sendButton : inputView, finalSendOptions)) {
      return;
    }

    if (clearInput) {
      if (nggramMayHold) {
        // NGgram: Undo send. The message waits on this device; the message box clears as after a send.
        int held = com.dpkydv.nggram.chats.NggramUndoSend.tryHold(this, functions, msg, replyInfo, finalSendOptions, getMessageThreadChatId(), getMessageTopicId());
        if (held == com.dpkydv.nggram.chats.NggramUndoSend.HELD) {
          clearInputAfterSend(true, allowReply, replyInfo, allowLinkPreview);
          return;
        }
        if (held == com.dpkydv.nggram.chats.NggramUndoSend.BLOCKED_SLOW_MODE) {
          showBottomHint(Lang.getString(R.string.NggramUndoSendSlowMode), true);
          return;
        }
      }
      final List<TdApi.Message> sentMessages = new ArrayList<>(functions.size());
      setIsSendingText(true);
      manager.setSentMessages(sentMessages);
      executeSendMessageFunctions(functions, sentMessages, finalSendOptions.schedulingState != null, success -> {
        clearInputAfterSend(success, allowReply, replyInfo, allowLinkPreview);
      });
    } else {
      com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, chatId); // NGgram: what waits in this chat goes first
      for (TdApi.Function<?> function : functions) {
        tdlib.client().send(function, tdlib.messageHandler());
      }
    }
  }

  private void clearInputAfterSend (boolean success, boolean allowReply, ReplyInfo replyTo, boolean allowLinkPreview) {
    if (!isDestroyed()) {
      manager.setSentMessages(null);
      if (success) {
        if (allowReply && replyTo != null && replyTo.equals(getCurrentReplyId())) {
          obtainReplyTo();
        }
        if (allowLinkPreview) {
          obtainLinkPreviewOptions(true);
        }
        discardAttachedFiles(true);
        inputView.setInput("", false, true);
      }
      setIsSendingText(false);
      /*if (success) {
        inputView.setInput("", false);
      }*/
    }
  }

  // NGgram: message effects. Td.newSendOptions(options, ...) rebuilds the options without effectId, so the send paths
  // carry it over themselves; when one send becomes several messages, only the first plays the effect.

  private static TdApi.MessageSendOptions nggramKeepEffect (@Nullable TdApi.MessageSendOptions from, TdApi.MessageSendOptions to) {
    if (from != null && from.effectId != 0) {
      to.effectId = from.effectId;
    }
    return to;
  }

  private static void nggramEffectOnFirstOnly (@Nullable List<TdApi.Function<?>> functions) {
    if (functions == null || functions.size() < 2) {
      return;
    }
    for (int i = 1; i < functions.size(); i++) {
      final TdApi.Function<?> function = functions.get(i);
      if (function instanceof TdApi.SendMessage && ((TdApi.SendMessage) function).options != null && ((TdApi.SendMessage) function).options.effectId != 0) {
        ((TdApi.SendMessage) function).options = nggramWithoutEffect(((TdApi.SendMessage) function).options);
      } else if (function instanceof TdApi.SendMessageAlbum && ((TdApi.SendMessageAlbum) function).options != null && ((TdApi.SendMessageAlbum) function).options.effectId != 0) {
        ((TdApi.SendMessageAlbum) function).options = nggramWithoutEffect(((TdApi.SendMessageAlbum) function).options);
      }
    }
  }

  /** A copy without the effect: the parts share one options object, which the first keeps. */
  private static TdApi.MessageSendOptions nggramWithoutEffect (TdApi.MessageSendOptions o) {
    return new TdApi.MessageSendOptions(o.suggestedPostInfo, o.disableNotification, o.fromBackground, o.protectContent,
      o.allowPaidBroadcast, o.paidMessageStarCount, o.updateOrderOfInstalledStickerSets, o.schedulingState, 0, o.sendingId, o.onlyPreview);
  }

  private void executeSendMessageFunctions (List<TdApi.Function<?>> functions, List<TdApi.Message> sentMessages, final boolean isSchedule, RunnableBool onDone) {
    if (functions.isEmpty()) {
      tdlib.ui().post(() -> onDone.runWithBool(false)); // NGgram: nothing to send (functions.get(0) below would throw)
      return;
    }
    com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, functions.isEmpty() ? null : functions.get(0)); // NGgram: what waits in this chat goes first
    nggramEffectOnFirstOnly(functions); // NGgram: several files or an album and music play the effect once
    final int expectedCount = functions.size();
    final int[] sentFunctionsCount = new int[1];

    Client.ResultHandler handler = new Client.ResultHandler() {
      @Override
      public void onResult (TdApi.Object result) {
        boolean done = false;
        switch (result.getConstructor()) {
          case TdApi.Message.CONSTRUCTOR: {
            TdApi.Message message = (TdApi.Message) result;
            sentMessages.add(message);
            sentFunctionsCount[0] += 1;
            int sentCount = sentFunctionsCount[0];
            if (sentCount < expectedCount) {
              tdlib.listeners().subscribeToUpdates(message);
              tdlib.client().send(functions.get(sentCount), this);
            } else {
              done = true;
            }
            tdlib.messageHandler().onResult(result);
            break;
          }
          case TdApi.Messages.CONSTRUCTOR: {
            TdApi.Messages messages = (TdApi.Messages) result;
            for (TdApi.Message message: messages.messages) {
              if (message == null) continue;
              sentMessages.add(message);
            }
            sentFunctionsCount[0] += 1;
            int sentCount = sentFunctionsCount[0];
            if (sentCount < expectedCount) {
              for (TdApi.Message message: messages.messages) {
                if (message == null) continue;
                tdlib.listeners().subscribeToUpdates(message);
              }
              tdlib.client().send(functions.get(sentCount), this);
            } else {
              done = true;
            }
            tdlib.messageHandler().onResult(result);
            break;
          }
          case TdApi.Error.CONSTRUCTOR: {
            tdlib.ui().post(() -> {
              if (isFocused()) {
                showBottomHint(TD.toErrorString(result), true);
              } else {
                UI.showError(result);
              }
            });
            done = true;
            break;
          }
          default: {
            throw new UnsupportedOperationException(result.toString());
          }
        }
        if (done) {
          int sentMessagesCount = sentMessages.size();
          if (sentMessagesCount > 0) {
            for (int i = sentMessagesCount - 1; i >= 0; i--) {
              tdlib.listeners().unsubscribeFromUpdates(sentMessages.get(i));
            }
            final List<TdApi.Message> nggramParsed = new ArrayList<>(sentMessages); // NGgram: as the chat adds them
            List<TGMessage> parsedMessages = manager.parseMessages(nggramParsed);
            tdlib.ui().post(() -> {
              final List<TdApi.Message> nggramNow = manager.nggramTakeSent(sentMessages); // NGgram: sent meanwhile, or failed
              if (isSchedule == areScheduled) {
                // NGgram: ghost mode may have turned the send into a scheduled one; it shows up once sent.
                List<TGMessage> visibleMessages = new ArrayList<>(parsedMessages.size());
                boolean ghostScheduled = false;
                for (TGMessage parsedMessage : parsedMessages) {
                  if (parsedMessage == null) {
                    continue;
                  }
                  if (parsedMessage.isScheduled() == areScheduled) {
                    visibleMessages.add(parsedMessage);
                  } else {
                    ghostScheduled = true;
                  }
                }
                manager.addSentMessages(visibleMessages);
                manager.nggramCatchUpSent(nggramParsed, nggramNow); // NGgram
                if (ghostScheduled && isFocused()) {
                  showBottomHint(Lang.getString(R.string.NggramGhostScheduledHint), false);
                }
              }
              onDone.runWithBool(sentFunctionsCount[0] == expectedCount);
              if (!areScheduled && isSchedule && isFocused()) {
                viewScheduledMessages(true);
              }
            });
          } else {
            tdlib.ui().post(() -> onDone.runWithBool(false));
          }
        }
      }
    };
    tdlib.client().send(functions.get(0), handler);
  }

  public void sendContact (TdApi.User user, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    if (hasSendMessagePermission(RightId.SEND_BASIC_MESSAGES)) {
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );

        TdApi.InputMessageContact inputMessageContact = new TdApi.InputMessageContact(com.dpkydv.nggram.chats.NggramLocalNames.contactOf(tdlib, user, user.id)) /* NGgram: real name */;
        tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, inputMessageContact, null);
      });
    }
  }

  public void shareMyContact (boolean allowReply) {
    shareMyContact(allowReply ? obtainReplyTo() : null);
  }

  public void shareMyContact (@Nullable ReplyInfo forceReplyTo) {
    if (hasSendMessagePermission(RightId.SEND_BASIC_MESSAGES)) {
      TdApi.User user = tdlib.myUser();
      if (user != null) {
        pickDateOrProceed(Td.newSendOptions(), (modifiedSendOptions, disableMarkdown) -> {
          TdApi.InputMessageReplyTo replyTo = forceReplyTo != null ? forceReplyTo.toInputMessageReply() : null;
          TdApi.MessageTopic topicId = getMessageTopicId(forceReplyTo);
          TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
            modifiedSendOptions,
            getInputSuggestedPostInfo(forceReplyTo),
            obtainSilentMode()
          );

          TdApi.InputMessageContact inputMessageContact = new TdApi.InputMessageContact(com.dpkydv.nggram.chats.NggramLocalNames.contactOf(tdlib, user, user.id)) /* NGgram: real name */;
          tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, inputMessageContact, null);
        });
      }
    }
  }

  public void send (TdApi.InputMessageContent content, boolean allowReply, TdApi.MessageSendOptions initialSendOptions, RunnableData<TdApi.Message> after) {
    if (tdlib().getRestrictionText(chat, content) == null) {
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, content, after);
      });
    }
  }

  public void sendInlineQueryResult (long inlineQueryId, String id, boolean allowReply, boolean clearInput, TdApi.MessageSendOptions initialSendOptions) {
    if (hasSendMessagePermission(RightId.SEND_OTHER_MESSAGES)) {
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        if (sendOptions.schedulingState == null && com.dpkydv.nggram.chats.NggramUndoSend.blocksSlowMode(tdlib, chat.id)) {
          // NGgram: Undo send, a message waits in this slow mode chat: this one would only be refused
          showBottomHint(Lang.getString(R.string.NggramUndoSendSlowMode), true);
          return;
        }
        tdlib.sendInlineQueryResult(chat.id, topicId, replyTo, sendOptions, inlineQueryId, id);
        if (clearInput) {
          inputView.setInput("", false, true);
          inputView.getInlineSearchContext().resetInlineBotsCache();
        }
      });
    }
  }

  public void sendAudio (TdApi.Audio audio, boolean allowReply) {
    if (hasSendMessagePermission(RightId.SEND_AUDIO)) {
      pickDateOrProceed(Td.newSendOptions(), (modifiedSendOptions, disableMarkdown) -> {
        ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
        TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
        TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
        TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
          modifiedSendOptions,
          getInputSuggestedPostInfo(replyInfo),
          obtainSilentMode()
        );
        tdlib.sendMessage(chat.id, topicId, replyTo, sendOptions, TD.toInputMessageContent(audio), null);
      });
    }
  }

  public void sendMusic (View view, List<MediaBottomFilesController.MusicEntry> musicFiles, boolean needGroupMedia, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    sendMusic(view, musicFiles, needGroupMedia, allowReply, null, initialSendOptions);
  }

  public void sendMusic (View view, List<MediaBottomFilesController.MusicEntry> musicFiles, boolean needGroupMedia, boolean allowReply, @Nullable TdApi.FormattedText lastFileCaption, TdApi.MessageSendOptions initialSendOptions) {
    List<TdApi.Function<?>> functions = getSendMusicFunctions(view, musicFiles, needGroupMedia, allowReply, lastFileCaption, initialSendOptions);
    if (functions == null) {
      return;
    }
    com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, functions.isEmpty() ? null : functions.get(0)); // NGgram: what waits goes first
    for (TdApi.Function<?> function : functions) {
      tdlib.client().send(function, tdlib.messageHandler());
    }
  }

  private List<TdApi.Function<?>> getSendMusicFunctions (View view, List<MediaBottomFilesController.MusicEntry> musicFiles, boolean needGroupMedia, boolean allowReply, @Nullable TdApi.FormattedText lastFileCaption, TdApi.MessageSendOptions initialSendOptions) {
    if (!showSlowModeRestriction(view, initialSendOptions) && !showRestriction(view, RightId.SEND_AUDIO)) {
      TdApi.InputMessageContent[] content = new TdApi.InputMessageContent[musicFiles.size()];
      for (int i = 0; i < content.length; i++) {
        final TdApi.FormattedText caption = i == content.length - 1 ? lastFileCaption : null;
        MediaBottomFilesController.MusicEntry musicFile = musicFiles.get(i);
        content[i] = tdlib.filegen().createThumbnail(new TdApi.InputMessageAudio(new TdApi.InputAudio(TD.createInputFile(musicFile.getPath(), musicFile.getMimeType()), null, (int) (musicFile.getDuration() / 1000l), musicFile.getTitle(), musicFile.getArtist()), caption), isSecretChat());
      }
      ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions finalSendOptions = nggramKeepEffect(initialSendOptions, Td.newSendOptions(
        initialSendOptions,
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      ));
      return TD.toFunctions(chat.id, topicId, replyTo, finalSendOptions, content, needGroupMedia);
    }
    return null;
  }

  public void forwardMessage (TdApi.Message message) { // TODO remove all related to Forward stuff to replace with ShareLayout
    if (tdlib.getRestrictionText(chat, message) == null) {
      ReplyInfo replyInfo = getCurrentReplyId();
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );
      tdlib.forwardMessage(chat.id, topicId, message.chatId, message.id, sendOptions);
    }
  }

  // Attach

  private boolean openingMediaLayout;

  private void openMediaView (boolean ignorePermissionRequest, boolean noMedia) {
    openMediaView(ignorePermissionRequest, noMedia, nggramHasPictures());
  }

  /** {@code gallery}: NGgram: with the gallery, whichever tab is in the middle (more pictures for the message). */
  private void openMediaView (boolean ignorePermissionRequest, boolean noMedia, boolean gallery) {
    if (openingMediaLayout) {
      return;
    }

    // NGgram: the tab in the middle opens first: only the gallery and the files need access
    final int nggramStart = gallery ? com.dpkydv.nggram.chats.NggramAttachTabs.GALLERY : com.dpkydv.nggram.chats.NggramAttachTabs.start();
    final boolean nggramGallery = nggramStart == com.dpkydv.nggram.chats.NggramAttachTabs.GALLERY;
    if (!ignorePermissionRequest && (nggramGallery || nggramStart == com.dpkydv.nggram.chats.NggramAttachTabs.FILE) && context().permissions().requestReadExternalStorage(nggramGallery ? Permissions.ReadType.IMAGES_AND_VIDEOS : Permissions.ReadType.ALL, grantType -> {
      openMediaView(true, nggramGallery && grantType == Permissions.GrantResult.NONE, gallery);
    })) {
      return;
    }

    final MediaLayout mediaLayout;

    mediaLayout = new MediaLayout(this);
    mediaLayout.nggramStart = nggramStart;
    mediaLayout.initDefault(this);
    if (noMedia) {
      mediaLayout.setNoMediaAccess();
    }

    openingMediaLayout = true;
    mediaLayout.preload(() -> {
      if (isFocused() && !isDestroyed()) {
        mediaLayout.show();
      }
      openingMediaLayout = false;
    }, 300l);

    // mediaLayout.show();
  }

  /*@Override
  public void onSendPaths (String[] paths, boolean areFiles) {
    if (areFiles) {
      for (String path : paths) {
        sendFile(path, true);
      }
    } else {
      for (String path : paths) {
        sendPhotoCompressed(path, 0, true);
      }
    }
  }*/

  @Override
  public void onRequestPermissionResult (int requestCode, boolean success) {
    switch (requestCode) {
      case BaseActivity.REQUEST_FINE_LOCATION: {
        if (success) {
          // TODO
        } else {
          openMissingLocationPermissionAlert(false);
        }
        break;
      }
    }
  }

  /*@Override
  public void onActivityResultCancel (int requestCode, int resultCode) {
    switch (requestCode) {
      case Intents.ACTIVITY_RESULT_RESOLUTION: {
        // getCustomCurrentLocation(currentShareLocationDestroyKeyboard, false, false);
        break;
      }
    }
  }*/

  @Override
  public void onActivityResult (int requestCode, int resultCode, Intent data) {
    if (resultCode != Activity.RESULT_OK) {
      return;
    }
    switch (requestCode) {
      case Intents.ACTIVITY_RESULT_RESOLUTION_BOT: {
        getCurrentLocation(currentShareLocationDestroyKeyboard, googleClient);
        break;
      }
      case Intents.ACTIVITY_RESULT_IMAGE_CAPTURE:
      case Intents.ACTIVITY_RESULT_VIDEO_CAPTURE: {
        File file = Intents.takeLastOutputMedia();
        boolean isVideo = requestCode == Intents.ACTIVITY_RESULT_VIDEO_CAPTURE;
        if (showSlowModeRestriction(nggramAttachAnchor(), null) || showRestriction(nggramAttachAnchor(), isVideo ? RightId.SEND_VIDEOS : RightId.SEND_PHOTOS)) {
          return;
        }
        if (file != null) {
          if (!isSecretChat()) {
            U.addToGallery(file);
          }
          U.toGalleryFile(file, isVideo, galleryFile -> {
            if (isDestroyed()) {
              ImageStrictCache.instance().forget(galleryFile);
              return;
            }
            if (galleryFile == null) {
              UI.showToast(requestCode == Intents.ACTIVITY_RESULT_VIDEO_CAPTURE ? R.string.TakeVideoError : R.string.TakePhotoError, Toast.LENGTH_SHORT);
              return;
            }
            MediaStack stack = new MediaStack(context, tdlib);
            stack.set(new MediaItem(context, tdlib, galleryFile));
            MediaViewController controller = new MediaViewController(context, tdlib);
            AtomicBoolean hideMedia = new AtomicBoolean(false);
            controller.setArguments(
              MediaViewController.Args.fromGallery(this, null, null,
                new MediaSpoilerSendDelegate() {
                  @Override
                  public boolean sendSelectedItems (View view, ArrayList<ImageFile> images, TdApi.MessageSendOptions options, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
                    // NGgram: what the viewer sends (a photo editor's cut-out sends a file baked of it in its place)
                    final ImageGalleryFile nggramFile = images != null && !images.isEmpty() && images.get(0) instanceof ImageGalleryFile ? (ImageGalleryFile) images.get(0) : galleryFile;
                    sendPhotosAndVideosCompressed(new ImageGalleryFile[] {nggramFile}, false, options, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
                    return true;
                  }
                },
                stack, areScheduledOnly()
              ).setReceiverChatId(getChatId())
               .setFlag(MediaViewController.Args.FLAG_DELETE_FILE_ON_EXIT, isSecretChat() || !Settings.instance().getNewSetting(Settings.SETTING_FLAG_CAMERA_KEEP_DISCARDED_MEDIA)));
            controller.open();
          });
        }

        break;
      }
      case Intents.ACTIVITY_RESULT_GALLERY:
      case Intents.ACTIVITY_RESULT_GALLERY_FILE: {
        final Uri path = data != null ? data.getData() : null;
        if (path == null) break;
        String imagePath = U.resolveSharedFilePath(path);
        if (imagePath == null) {
          break;
        }

        if (inPreviewMode) {
          if (previewMode == PREVIEW_MODE_WALLPAPER) {
            tdlib.settings().setWallpaper(new TGBackground(tdlib, imagePath), true, Theme.getWallpaperIdentifier());
            return;
          }
          return;
        }

        if (imagePath != null && imagePath.endsWith(".webp") && tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null) {
          sendSticker(imagePath, true, Td.newSendOptions());
        } else if (requestCode == Intents.ACTIVITY_RESULT_GALLERY_FILE) {
          sendFiles(nggramAttachAnchor(), Collections.singletonList(imagePath), false, true, Td.newSendOptions());
        } else {
          sendPhotoCompressed(imagePath, null, true);
        }

        break;
      }
      case Intents.ACTIVITY_RESULT_AUDIO: {
        final Uri path = data.getData();
        if (path == null) break;
        if (showSlowModeRestriction(nggramAttachAnchor(), null) || showRestriction(nggramAttachAnchor(), RightId.SEND_AUDIO)) {
          return;
        }
        final String audioPath = U.resolveSharedFilePath(path);
        if (audioPath != null) {
          final long chatId = chat.id;
          final boolean disableNotification = obtainSilentMode();
          ReplyInfo replyInfo = obtainReplyTo();
          TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
          TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
          TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
            getInputSuggestedPostInfo(replyInfo),
            disableNotification
          );
          Background.instance().post(() -> {
            AudioFile file;

            file = new AudioFile(audioPath);
            file.loadId3Tags();

            TdApi.InputMessageAudio inputMessageAudio = new TdApi.InputMessageAudio(new TdApi.InputAudio(TD.createInputFile(audioPath), null, file.getDuration(), file.getTitle(), file.getPerformer()), null);

            tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, inputMessageAudio);
          });
        }
        break;
      }
    }
  }

  public void sendFiles (View view, final List<String> paths, boolean needGroupMedia, boolean allowReply, TdApi.MessageSendOptions initialSendOptions) {
    sendFiles(view, paths, needGroupMedia, allowReply, null, initialSendOptions);
  }

  public void sendFiles (View view, final List<String> paths, boolean needGroupMedia, boolean allowReply, @Nullable TdApi.FormattedText lastFileCaption, TdApi.MessageSendOptions initialSendOptions) {
    sendFiles(view, paths, needGroupMedia, allowReply, lastFileCaption, initialSendOptions, functions -> {
      if (functions == null) {
        return;
      }
      com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, functions.isEmpty() ? null : functions.get(0)); // NGgram: what waits goes first
      for (TdApi.Function<?> function : functions) {
        tdlib.client().send(function, tdlib.messageHandler());
      }
    });
  }

  private void sendFiles (View view, final List<String> paths, boolean needGroupMedia, boolean allowReply, @Nullable TdApi.FormattedText lastFileCaption, TdApi.MessageSendOptions initialSendOptions, RunnableData<List<TdApi.Function<?>>> onReadyToSend) {
    if (showSlowModeRestriction(view, initialSendOptions)) {
      onReadyToSend.runWithData(null);
      return;
    }

    final long chatId = chat.id;
    final boolean isSecretChat = isSecretChat();
    ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
    TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
    TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
    final TdApi.MessageSendOptions finalSendOptions = nggramKeepEffect(initialSendOptions, Td.newSendOptions(
      initialSendOptions,
      getInputSuggestedPostInfo(replyInfo),
      obtainSilentMode()
    ));
    boolean allowAudio = tdlib.getRestrictionStatus(chat, RightId.SEND_AUDIO) == null;
    boolean allowDocs = tdlib.getRestrictionStatus(chat, RightId.SEND_DOCS) == null;
    boolean allowVideos = tdlib.getRestrictionStatus(chat, RightId.SEND_VIDEOS) == null;
    boolean allowGifs = tdlib.getRestrictionStatus(chat, RightId.SEND_OTHER_MESSAGES) == null;
    Media.instance().post(() -> {
      boolean restrictionFailed = false;
      List<TdApi.InputMessageContent> content = new ArrayList<>();
      // NGgram: files over Telegram's upload limit (2000 MB, 4000 MB with Premium) are left out first, so the caption
      // goes to the last file that is sent, instead of being copied to the cache and uploaded only to fail at the end
      final ArrayList<String> keptPaths = new ArrayList<>(paths.size());
      final ArrayList<TD.FileInfo> keptInfos = new ArrayList<>(paths.size());
      final ArrayList<TdApi.InputFile> keptFiles = new ArrayList<>(paths.size());
      for (String path : paths) {
        TD.FileInfo info = new TD.FileInfo();
        TdApi.InputFile inputFile = TD.createInputFile(path, null, info);
        final long fileSize = info.knownSize > 0 ? info.knownSize : TD.nggramFileSize(path, true);
        if (TD.nggramRefuseOversize(tdlib, !StringUtils.isEmpty(info.title) ? info.title : U.getFileName(path), fileSize)) {
          continue;
        }
        keptPaths.add(path);
        keptInfos.add(info);
        keptFiles.add(inputFile);
      }
      if (keptPaths.isEmpty()) {
        runOnUiThreadOptional(() -> onReadyToSend.runWithData(null));
        return;
      }
      for (int a = 0; a < keptPaths.size(); a++) {
        final String path = keptPaths.get(a);
        final boolean isLast = a == keptPaths.size() - 1;
        final TdApi.FormattedText caption = isLast ? lastFileCaption : null;
        final boolean showCaptionAboveMedia = false; // FIXME: showCaptionAboveMedia
        TdApi.InputMessageContent inputMessageContent = TD.toInputMessageContent(path, keptFiles.get(a), keptInfos.get(a), caption, showCaptionAboveMedia, allowAudio, allowGifs, allowVideos, allowDocs, false);
        if (inputMessageContent == null) {
          restrictionFailed = true;
          break;
        }
        content.add(inputMessageContent);
      }
      if (restrictionFailed) {
        runOnUiThreadOptional(() -> {
          showRestriction(view, RightId.SEND_DOCS);
          onReadyToSend.runWithData(null);
        });
        return;
      }
      for (int i = 0; i < content.size(); i++) {
        TdApi.InputMessageContent inputMessageContent = content.get(i);
        content.set(i, tdlib.filegen().createThumbnail(inputMessageContent, isSecretChat));
      }

      List<TdApi.Function<?>> functions = TD.toFunctions(chatId, topicId, replyTo, finalSendOptions, content.toArray(new TdApi.InputMessageContent[0]), needGroupMedia);
      UI.post(() -> onReadyToSend.runWithData(functions));
    });
  }

  public void sendPhotoCompressed (final String path, final @Nullable TdApi.MessageSelfDestructType selfDestructType, final boolean allowReply) {
    if (showSlowModeRestriction(nggramAttachAnchor(), null) || showRestriction(nggramAttachAnchor(), RightId.SEND_PHOTOS)) {
      return;
    }
    if (StringUtils.isEmpty(path)) {
      return;
    }
    if (path != null) {
      final long chatId = chat.id;
      ReplyInfo replyInfo = allowReply ? obtainReplyTo() : null;
      TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
      TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
      TdApi.MessageSendOptions sendOptions = Td.newSendOptions(
        getInputSuggestedPostInfo(replyInfo),
        obtainSilentMode()
      );
      final boolean isSecret = isSecretChat();

      Media.instance().post(() -> {
        BitmapFactory.Options opts = ImageReader.getImageSize(path);
        int orientation = U.getExifOrientation(path);
        int inSampleSize = ImageReader.calculateInSampleSize(opts, 1280, 1280);
        int sampledWidth = opts.outWidth / inSampleSize;
        int sampledHeight = opts.outHeight / inSampleSize;
        int width, height;
        if (U.isExifRotated(orientation)) {
          width = sampledHeight;
          height = sampledWidth;
        } else {
          width = sampledWidth;
          height = sampledHeight;
        }
        TdApi.InputFileGenerated inputFile = PhotoGenerationInfo.nggramForMessage(PhotoGenerationInfo.newFile(path, U.getRotationForExifOrientation(orientation)), null); // NGgram: HD photos
        TdApi.InputMessagePhoto photo = tdlib.filegen().createThumbnail(new TdApi.InputMessagePhoto(new TdApi.InputPhoto(inputFile, null, null, null, width, height), null, false, selfDestructType, false), isSecret);
        tdlib.sendMessage(chatId, topicId, replyTo, sendOptions, photo);
      });
    }
  }

  public boolean sendPhotosAndVideosCompressed (final ImageGalleryFile[] files, final boolean needGroupMedia, final TdApi.MessageSendOptions modifiedSendOptions, boolean disableMarkdown, boolean asFiles, boolean showCaptionAboveMedia, boolean hasSpoiler) {
    if (files == null || files.length == 0) {
      return false;
    }
    final TdApi.FormattedText nggramText = nggramMovedText; // NGgram: what these pictures take along from the message box
    final boolean nggramStrip = nggramMovesPictures;
    nggramMovedText = null;
    nggramMovesPictures = false;

    // NGgram: a photo with a cut-out (the photo editor's Cut out tool) that comes here as it is (the gallery's own Send,
    // after the viewer closed): the viewer's choices show here, before the reply is taken, and the files baked of it
    // come back here in its place
    if (com.dpkydv.nggram.editor.NggramCutoutExport.hasCutout(Arrays.asList(files))) {
      nggramSendCutout(files, needGroupMedia, modifiedSendOptions, disableMarkdown, showCaptionAboveMedia, hasSpoiler, nggramText, nggramStrip);
      return true;
    }

    // TODO check RightId.SEND_PHOTOS / RightId.SEND_VIDEOS

    final long nggramPaidStars = asFiles ? 0 : nggramPaidMediaStars; // NGgram: "Set a price" from the attach sheet
    nggramPaidMediaStars = 0;
    final boolean nggramRound = nggramSendRound && !asFiles && files.length == 1 && files[0].isVideo(); // NGgram: "Send as round video"
    nggramSendRound = false;

    final long chatId = chat.id;
    ReplyInfo replyInfo = obtainReplyTo();
    if (nggramStrip || nggramText != null) {
      final boolean noCaption = nggramRound || (!asFiles && com.dpkydv.nggram.editor.NggramCutoutExport.isStickerFile(files[0])); // the text stays in the box
      nggramOnPicturesSent(noCaption ? null : nggramText, nggramStrip);
      if (nggramStrip && hasAttachedFiles()) {
        // Documents wait in the same message box: they go right after the pictures, which took the text
        UI.post(() -> {
          if (!isDestroyed() && chat != null && chat.id == chatId && hasAttachedFiles() && !nggramHasPictures()) {
            send(modifiedSendOptions, !disableMarkdown);
          }
        });
      }
    }
    TdApi.InputMessageReplyTo replyTo = replyInfo != null ? replyInfo.toInputMessageReply() : null;
    TdApi.MessageTopic topicId = getMessageTopicId(replyInfo);
    TdApi.MessageSendOptions finalSendOptions = nggramKeepEffect(modifiedSendOptions, Td.newSendOptions(
      modifiedSendOptions,
      getInputSuggestedPostInfo(replyInfo),
      obtainSilentMode()
    ));

    final boolean isSecretChat = isSecretChat();
    final boolean nggramCanSendGifs = hasSendMessagePermission(RightId.SEND_OTHER_MESSAGES); // NGgram: GIFs need this right

    Media.instance().post(() -> {
      final TdApi.InputMessageContent[] inputContent = new TdApi.InputMessageContent[files.length];
      boolean nggramSentAsStill = false; // NGgram: an edit with animated layers that stays a still photo
      int i = 0;
      for (ImageGalleryFile file : files) {
        if (file.getSelfDestructType() != null && asFiles)
          throw new IllegalArgumentException();
        TdApi.InputMessageContent content;
        if (file.isVideo()) {
          boolean sendAsAnimation = file.shouldMuteVideo();
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            MediaMetadataRetriever retriever = null;
            try {
              retriever = U.openRetriever(file.getFilePath());
              if (!sendAsAnimation && com.dpkydv.nggram.NggramSettings.instance().silentVideosAsGifs()) { // NGgram: a silent video stays a video unless asked
                String hasAudioStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO);
                if (StringUtils.isEmpty(hasAudioStr) || !StringUtils.equalsOrBothEmpty(hasAudioStr.toLowerCase(Locale.ROOT), "yes")) {
                  sendAsAnimation = true;
                }
              }
              String rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
              if (StringUtils.isNumeric(rotation)) {
                file.setRotation(StringUtils.parseInt(rotation));
              }
            } catch (Throwable ignored) {
              // Doing nothing
            }
            U.closeRetriever(retriever);
          }

          if (nggramRound) {
            nggramSquareCrop(file);
          }
          int[] size = new int[2];
          file.getOutputSize(size);

          final int width = size[0];
          final int height = size[1];

          final TD.FileInfo fileInfo = new TD.FileInfo();
          boolean forceVideo = Config.USE_VIDEO_COMPRESSION && !(asFiles && VideoGenerationInfo.isEmpty(file));
          final TdApi.InputFile inputVideo = forceVideo ? VideoGenerationInfo.newFile(file.getFilePath(), file, asFiles) : TD.createInputFile(file.getFilePath(), null, fileInfo);
          TdApi.FormattedText caption = file.getCaption(true, !disableMarkdown);
          if (nggramRound) {
            int length = Math.max(1, Math.min(640, Math.min(width, height)));
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageVideoNote(new TdApi.InputVideoNote(inputVideo, null, file.getVideoDuration(true), length), file.getSelfDestructType()), isSecretChat);
          } else if (asFiles && !forceVideo) {
            content = tdlib.filegen().createThumbnail(TD.toInputMessageContent(file.getFilePath(), inputVideo, fileInfo, caption, showCaptionAboveMedia, hasSpoiler), isSecretChat);
          } else if (sendAsAnimation && nggramCanSendGifs && file.getSelfDestructType() == null && (files.length == 1 || !needGroupMedia)) { // NGgram: never a GIF where GIFs aren't allowed (a video there)
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageAnimation(new TdApi.InputAnimation(inputVideo, null, null, file.getVideoDuration(true), width, height), caption, showCaptionAboveMedia, hasSpoiler), isSecretChat);
          } else {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageVideo(new TdApi.InputVideo(inputVideo, null, null, 0, null, file.getVideoDuration(true), width, height, U.canStreamVideo(inputVideo)), caption, showCaptionAboveMedia, file.getSelfDestructType(), hasSpoiler), isSecretChat);
          }
        } else if (!asFiles && com.dpkydv.nggram.editor.NggramCutoutExport.isStickerFile(file)) {
          // NGgram: a photo editor's cut-out the viewer baked to be sent as a sticker
          content = com.dpkydv.nggram.editor.NggramCutoutExport.newStickerContent(tdlib, file, isSecretChat);
        } else {
          int[] size = new int[2];
          file.getOutputSize(size);

          final int width = size[0];
          final int height = size[1];

          final TdApi.InputFile inputFile;
          if (asFiles && PhotoGenerationInfo.isEmpty(file)) {
            inputFile = TD.createInputFile(file.getFilePath());
          } else {
            inputFile = PhotoGenerationInfo.nggramForMessage(file); // NGgram: HD photos
          }

          TdApi.FormattedText caption = file.getCaption(true, !disableMarkdown);

          if (asFiles) {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessageDocument(new TdApi.InputDocument(inputFile, null, false), caption), isSecretChat);
          } else {
            content = tdlib.filegen().createThumbnail(new TdApi.InputMessagePhoto(new TdApi.InputPhoto(inputFile, null, null, null, width, height), caption, showCaptionAboveMedia, file.getSelfDestructType(), hasSpoiler), isSecretChat);
          }

          // NGgram: an edit with a GIF or an animated sticker on it goes as a GIF made of it (the photo above is sent
          // if that fails); as a file, with a timer (a GIF has none) or where GIFs can't be sent it stays the photo
          if (com.dpkydv.nggram.editor.NggramAnimatedEdit.hasAnimatedLayers(file)) {
            final boolean nggramAsGif = !asFiles && file.getSelfDestructType() == null && nggramCanSendGifs;
            TdApi.InputMessageAnimation animation = null;
            if (nggramAsGif && inputFile instanceof TdApi.InputFileGenerated) {
              animation = com.dpkydv.nggram.editor.NggramAnimatedEdit.newContent(tdlib, file, (TdApi.InputFileGenerated) inputFile, width, height, caption, showCaptionAboveMedia, hasSpoiler, isSecretChat);
            }
            if (animation != null) {
              com.dpkydv.nggram.editor.NggramAnimatedEdit.registerFallback(tdlib, animation, content);
              content = animation;
            } else if (!nggramAsGif) {
              nggramSentAsStill = true;
            }
          }
        }
        inputContent[i] = content;
        i++;
      }
      // NGgram: the GIFs made of edits go after an album, each its own message (an album has photos and videos only)
      final TdApi.InputMessageContent[] nggramContent = nggramPaidStars > 0 ? com.dpkydv.nggram.chats.NggramPaidMedia.wrap(inputContent, nggramPaidStars) : inputContent;
      List<TdApi.Function<?>> functions = com.dpkydv.nggram.editor.NggramAnimatedEdit.toFunctions(chatId, topicId, replyTo, finalSendOptions, nggramContent, needGroupMedia);
      nggramEffectOnFirstOnly(functions);
      com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, chatId); // NGgram: what waits goes first
      for (TdApi.Function<?> function : functions) {
        tdlib.client().send(function, com.dpkydv.nggram.editor.NggramAnimatedEdit.wrapHandler(tdlib, function, tdlib.messageHandler())); // NGgram: notes a GIF's message
      }
      if (nggramSentAsStill) {
        com.dpkydv.nggram.editor.NggramAnimatedEdit.showSentAsStillHint();
      }
    });

    return true;
  }

  /** NGgram: the Stars price for the next photos and videos sent from the attach sheet (0: free). */
  public long nggramPaidMediaStars;
  /** NGgram: the next gallery send goes out as a round video message (the video's middle square). */
  public boolean nggramSendRound;

  private static void nggramSquareCrop (ImageGalleryFile file) {
    org.thunderdog.challegram.mediaview.crop.CropState current = file.getCropState();
    org.thunderdog.challegram.mediaview.crop.CropState state = current != null ? new org.thunderdog.challegram.mediaview.crop.CropState(current) : new org.thunderdog.challegram.mediaview.crop.CropState();
    double l = state.getLeft(), t = state.getTop(), r = state.getRight(), b = state.getBottom();
    int w = file.getWidthCropRotated(), h = file.getHeightCropRotated();
    if (w <= 0 || h <= 0) {
      return;
    }
    double rw = (r - l) * w, rh = (b - t) * h;
    if (rw > rh) {
      double cut = (rw - rh) / w / 2.0;
      l += cut;
      r -= cut;
    } else if (rh > rw) {
      double cut = (rh - rw) / h / 2.0;
      t += cut;
      b -= cut;
    }
    state.setRect(l, t, r, b);
    file.setCropState(state);
  }

  /** NGgram: sendPhotosAndVideosCompressed with a cut-out among the photos (com.dpkydv.nggram.editor.NggramCutoutExport). */
  private void nggramSendCutout (final ImageGalleryFile[] files, final boolean needGroupMedia, final TdApi.MessageSendOptions sendOptions, final boolean disableMarkdown, final boolean showCaptionAboveMedia, final boolean hasSpoiler, final @Nullable TdApi.FormattedText movedText, final boolean movesPictures) {
    final ArrayList<ImageFile> list = new ArrayList<>(Arrays.asList(files));
    com.dpkydv.nggram.editor.NggramCutoutExport.showChoices(this, null, chat, true, list, new com.dpkydv.nggram.editor.NggramCutoutExport.Host() {
      @Override
      public boolean canSend () {
        return !isDestroyed() && chat != null;
      }

      @Override
      public void setBusy (boolean busy) { }

      @Override
      public void send (@NonNull ArrayList<ImageFile> baked, boolean asFiles) {
        final ImageGalleryFile[] result = new ImageGalleryFile[baked.size()];
        for (int i = 0; i < result.length; i++) {
          result[i] = (ImageGalleryFile) baked.get(i);
        }
        nggramMovedText = movedText;
        nggramMovesPictures = movesPictures;
        sendPhotosAndVideosCompressed(result, needGroupMedia, sendOptions, disableMarkdown, asFiles, showCaptionAboveMedia, hasSpoiler);
      }
    });
  }

  /*private void uploadFile (boolean isSecretChat, TdApi.InputMessageContent content) {
    if (true) {
      // FIXME TDLib uploadFile
      return;
    }
    TdApi.FileType fileType;
    TdApi.InputFile inputFile;
    switch (content.getConstructor()) {
      case TdApi.InputMessagePhoto.CONSTRUCTOR:
        fileType = new TdApi.FileTypePhoto();
        inputFile = isSecretChat ? null : ((TdApi.InputMessagePhoto) content).photo;
        break;
      case TdApi.InputMessageAnimation.CONSTRUCTOR:
        fileType = new TdApi.FileTypeAnimation();
        inputFile = isSecretChat ? null : ((TdApi.InputMessageAnimation) content).animation;
        break;
      case TdApi.InputMessageVideo.CONSTRUCTOR:
        fileType = new TdApi.FileTypeVideo();
        inputFile = isSecretChat ? null : ((TdApi.InputMessageVideo) content).video;
        break;
      default:
        return;
    }
    if (isSecretChat) {
      fileType = new TdApi.FileTypeSecret();
    }
    tdlib.client().send(new TdApi.UploadFile(inputFile, fileType, 2), tdlib.silentHandler());
  }*/

  // Typing utils

  private boolean broadcastingSomeAction;
  private CancellableRunnable broadcastActor;

  private void checkBroadcastingSomeAction () {
    boolean needBroadcast = broadcastingAction != 0 && context.getActivityState() == UI.State.RESUMED && !isDestroyed();
    if (this.broadcastingSomeAction != needBroadcast) {
      if (needBroadcast) {
        broadcastActor = new CancellableRunnable() {
          @Override
          public void act () {
            if (broadcastActor == this && broadcastingAction != 0) {
              setChatAction(broadcastingAction, true, false);
              tdlib.ui().postDelayed(this, 4500l);
            }
          }
        };
        tdlib.ui().postDelayed(broadcastActor, 4500l);
      } else {
        broadcastActor.cancel();
        broadcastActor = null;
      }
      this.broadcastingSomeAction = needBroadcast;
    }
  }

  private int broadcastingAction;

  @SuppressWarnings("WrongConstant")
  public void setBroadcastAction (@TdApi.ChatAction.Constructors int action) {
    if (action == TdApi.ChatActionCancel.CONSTRUCTOR) {
      action = 0;
    }
    boolean hadAction = this.broadcastingAction != 0;
    boolean hasAction = action != 0;
    if (hadAction != hasAction) {
      if (hasAction) {
        setChatAction(action, true, true);
      } else {
        setChatAction(broadcastingAction, false, false);
      }
      this.broadcastingAction = action;
      checkBroadcastingSomeAction();
    } else if (this.broadcastingAction != action) {
      if (actions != null) {
        actions.delete(broadcastingAction);
      }
      setChatAction(action, true, true);
      this.broadcastingAction = action;
    }
  }

  private SparseIntArray actions;
  private boolean lastActionCancelled;

  public void setChatAction (@TdApi.ChatAction.Constructors int action, boolean set, boolean force) {
    if (chat == null || com.dpkydv.nggram.ghost.NggramGhost.dontSendTyping(tdlib, chat.id)) { // NGgram: ghost mode
      return;
    }
    if (actions == null) {
      actions = new SparseIntArray(5);
    }
    Tdlib.ResultHandler<TdApi.Ok> handler = (ok, error) -> {
      if (error != null && (error.code != 400 || !"Have no rights to send a message".equals(error.message))) {
        tdlib.okHandler().onResult(error);
      }
    };
    TdApi.MessageTopic topicId;
    if (isEditingMessage()) {
      topicId = editContext.getExistingMessage().topicId;
    } else {
      topicId = getMessageTopicId(reply);
      TdApi.MessageTopic replyTopicId = reply != null && reply.message.message.chatId == chat.id ?
        reply.message.message.topicId :
        null;
      if (topicId == null && replyTopicId != null) {
        switch (replyTopicId.getConstructor()) {
          case TdApi.MessageTopicForum.CONSTRUCTOR:
          case TdApi.MessageTopicDirectMessages.CONSTRUCTOR:
            topicId = replyTopicId;
            break;
          // Other apps show typing of a thread only in the view of that thread
          case TdApi.MessageTopicThread.CONSTRUCTOR:
          case TdApi.MessageTopicSavedMessages.CONSTRUCTOR:
            break;
          default:
            Td.assertMessageTopic_98b4a9a3();
            throw Td.unsupported(replyTopicId);
        }
      }
    }
    if (set) {
      int time = (int) (SystemClock.uptimeMillis() / 1000L);
      if (time - actions.get(action) >= 4 || force || lastActionCancelled) {
        actions.put(action, time);
        tdlib.send(new TdApi.SendChatAction(chat.id, topicId, null, Td.constructChatAction(action)), handler);
        lastActionCancelled = false;
      }
    } else {
      if (actions.get(action, 0) != 0) {
        actions.delete(action);
        tdlib.send(new TdApi.SendChatAction(chat.id, topicId, null, new TdApi.ChatActionCancel()), handler);
        lastActionCancelled = true;
      }
    }
  }

  public void setTyping (boolean isTyping) {
    if (chat != null) {
      setChatAction(TdApi.ChatActionTyping.CONSTRUCTOR, isTyping, false);
    }
  }

  @Override
  public void onSectionInteracted (EmojiLayout layout, int emojiType, boolean interactionFinished) {
    notifyChoosingEmoji(emojiType, !interactionFinished);
  }

  public void notifyChoosingEmoji (int emojiType, boolean isChoosingEmoji) {
    if (chat != null) {
      @TdApi.ChatAction.Constructors int action;
      switch (emojiType) {
        case EmojiMediaType.STICKER:
          action = TdApi.ChatActionChoosingSticker.CONSTRUCTOR;
          if (suggestionYDiff > Screen.dp(50) || stickerPreviewIsVisible) {
            hideEmojiSuggestionsTemporarily();
          } else if (suggestionYDiff <= 0) {
            showEmojiSuggestionsIfTemporarilyHidden();
          }
          break;
        case EmojiMediaType.EMOJI:
          if (suggestionXDiff > Screen.dp(50)) {
            hideStickersSuggestionsTemporarily();
          } else if (suggestionXDiff <= 0) {
            showStickersSuggestionsIfTemporarilyHidden();
          }
          return;
        case EmojiMediaType.GIF:
        default:
          return;
      }
      if (action == TdApi.ChatActionChoosingSticker.CONSTRUCTOR && com.dpkydv.nggram.NggramSettings.instance().ghostTypingForStickers()) {
        action = TdApi.ChatActionTyping.CONSTRUCTOR; // NGgram: others see "typing", not "choosing a sticker"
      }
      setChatAction(action, isChoosingEmoji, false);
    }
  }

  // Audio utils

  @Override
  public MediaStack collectMedias (long fromMessageId, boolean isSponsored, @Nullable TdApi.SearchMessagesFilter filter) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      return manager.collectMedias(fromMessageId, isSponsored, filter);
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c != null) {
        return c.collectMedias(fromMessageId, isSponsored, filter);
      }
    }
    return null;
  }

  @Override
  public void modifyMediaArguments (Object cause, MediaViewController.Args args) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      args.delegate = this;
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c instanceof MediaCollectorDelegate) {
        ((MediaCollectorDelegate) c).modifyMediaArguments(cause, args);
      }
    }
  }

  @Override
  public MediaViewThumbLocation getTargetLocation (int indexInStack, MediaItem item) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      int i = manager.getAdapter().findMessageByMediaItem(item);
      if (i != -1) {
        View view = manager.getLayoutManager().findViewByPosition(i);
        if (view != null) {
          RecyclerView.ViewHolder holder = messagesView.getChildViewHolder(view);
          if (holder instanceof MessagesHolder && ((MessagesHolder.isMessageType(holder.getItemViewType())))) {
            TGMessage msg = manager.getAdapter().getMessage(i);
            // FIXME state with FOLLOW
            int offset = (int) messagesView.getTranslationY();
            return msg.getMediaThumbLocation(item.getSourceMessageId(), view, view.getTop() - manager.getVisibleTop(messagesView), messagesView.getBottom() - nggramUnderBox - view.getBottom(), view.getTop() + HeaderView.getSize(true) + offset); // NGgram: cut below the player band too
          }
        }
      }
    } else {
      SharedBaseController<?> c = pagerContentAdapter != null ? pagerContentAdapter.cachedItems.get(pagerScrollPosition) : null;
      if (c instanceof MediaViewDelegate) {
        return ((MediaViewDelegate) c).getTargetLocation(indexInStack, item);
      }
    }
    return null;
  }

  @Override
  public void setMediaItemVisible (int index, MediaItem item, boolean isVisible) {
    if (!needTabs() || pagerScrollPosition == MediaTabsAdapter.POSITION_MESSAGES) {
      int i = manager.getAdapter().findMessageByMediaItem(item);
      if (i != -1) {
        TGMessage msg = manager.getAdapter().getMessage(i);
        msg.setMediaVisible(item, isVisible);
      }
    }
  }

  // NGgram: a chat's own wallpaper

  /** The chat whose wallpaper this wallpaper screen sets, or 0 (the app's wallpaper). */
  public long nggramWallpaperChatId () {
    final Arguments args = getArguments();
    return args != null && inPreviewMode && previewMode == PREVIEW_MODE_WALLPAPER ? args.nggramWallpaperChatId : 0;
  }

  /** Telegram's background of the open chat (set by you, or by them for both of you) over the app's wallpaper. */
  private void nggramUpdateChatWallpaper (long chatId) {
    if (wallpaperView == null || inPreviewMode) {
      return;
    }
    final TdApi.Chat target = chatId != 0 ? tdlib.chat(chatId) : null;
    final TdApi.ChatBackground background = target != null ? target.background : null;
    final boolean usable = background != null && background.background != null && !(background.background.type instanceof TdApi.BackgroundTypeChatTheme);
    // NGgram: without a wallpaper of its own, the chat theme's background (Telegram chat themes)
    final TdApi.Background themeBackground = usable ? null : com.dpkydv.nggram.chats.NggramChatTheme.background(tdlib, target);
    wallpaperView.nggramSetChatWallpaper(usable ? new TGBackground(tdlib, background.background) : themeBackground != null ? new TGBackground(tdlib, themeBackground) : null);
  }

  /** NGgram: the open chat's theme colors over the app theme's outgoing bubbles (Telegram chat themes). */
  private void nggramApplyChatTheme () {
    if (inPreviewMode && previewMode == PREVIEW_MODE_WALLPAPER) {
      return;
    }
    final boolean changed = com.dpkydv.nggram.chats.NggramChatTheme.apply(this, tdlib, chat);
    if (changed && messagesView != null) {
      messagesView.invalidateAll();
    }
  }

  @Override
  public void onChatIsTranslatableChanged (long chatId, boolean isTranslatable) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && !isTranslatable && nggramTranslateSuggest) {
        nggramUpdateTranslateBar(); // NGgram: hidden on another device
      }
    });
  }

  @Override
  public void onChatThemeChanged (long chatId, TdApi.ChatTheme theme) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        nggramApplyChatTheme();
        nggramUpdateChatWallpaper(chatId);
      }
    });
  }

  @Override
  public void onChatBackgroundChanged (long chatId, @Nullable TdApi.ChatBackground background) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        nggramUpdateChatWallpaper(chatId);
      }
    });
  }

  /** A tile was picked in a chat's wallpaper screen: shown at once, then set for you, or for both of you (Premium). */
  public void nggramPickChatWallpaper (TGBackground wallpaper) {
    final long chatId = nggramWallpaperChatId();
    if (chatId == 0) {
      return;
    }
    if (wallpaperView != null) {
      wallpaperView.nggramSetChatWallpaper(wallpaper);
    }
    if (wallpaper.nggramRemoteId() == 0 && !wallpaper.isFill()) {
      UI.showToast(R.string.NggramChatWallpaperNoPhoto, Toast.LENGTH_SHORT);
      return;
    }
    final boolean both = tdlib.hasPremium() && !tdlib.isSelfChat(chatId) && ChatId.isPrivate(chatId);
    final String name = tdlib.chatTitle(chatId);
    final int[] ids = both ? new int[] {R.id.btn_nggramWallpaperForMe, R.id.btn_nggramWallpaperForBoth, R.id.btn_cancel} : new int[] {R.id.btn_nggramWallpaperForMe, R.id.btn_cancel};
    final String[] titles = both ?
      new String[] {Lang.getString(R.string.NggramChatWallpaperForMe), Lang.getString(R.string.NggramChatWallpaperForBoth, name), Lang.getString(R.string.Cancel)} :
      new String[] {Lang.getString(R.string.NggramChatWallpaperForMe), Lang.getString(R.string.Cancel)};
    final int[] icons = both ? new int[] {R.drawable.baseline_person_24, R.drawable.baseline_group_24, R.drawable.baseline_cancel_24} : new int[] {R.drawable.baseline_person_24, R.drawable.baseline_cancel_24};
    showOptions(Lang.getString(R.string.NggramChatWallpaperAsk, name), ids, titles, null, icons, (itemView, id) -> {
      if (id == R.id.btn_nggramWallpaperForMe || id == R.id.btn_nggramWallpaperForBoth) {
        final TdApi.InputBackground input = wallpaper.nggramRemoteId() != 0 ? new TdApi.InputBackgroundRemote(wallpaper.nggramRemoteId()) : null;
        tdlib.send(new TdApi.SetChatBackground(chatId, input, wallpaper.getType(), 0, id == R.id.btn_nggramWallpaperForMe), (ok, error) -> runOnUiThreadOptional(() -> {
          if (error != null) {
            android.util.Log.w("NggramChatWallpaper", "SetChatBackground: " + error.code + " " + error.message);
            UI.showToast(Lang.getString("PREMIUM_ACCOUNT_REQUIRED".equals(error.message) ? R.string.NggramPremiumNeeds : R.string.NggramChatWallpaperFailed), Toast.LENGTH_LONG);
          } else {
            UI.showToast(R.string.NggramChatWallpaperSet, Toast.LENGTH_SHORT);
            navigateBack();
          }
        }));
      }
      return true;
    });
  }

  // Updates (new)

  public void subscribeToUpdates (long chatId) {
    nggramApplyChatTheme(); // NGgram: Telegram chat themes
    nggramUpdateChatWallpaper(chatId);
    tdlib.listeners().subscribeToChatUpdates(chatId, this);
    tdlib.singleUnreadReactionsManager().subscribeToUnreadSingleReactionUpdates(chatId, this);
    if (chatId != getHeaderChatId()) {
      tdlib.listeners().subscribeToChatUpdates(getHeaderChatId(), this);
    }
    tdlib.listeners().subscribeToSettingsUpdates(this);
    if (messageThread != null) {
      messageThread.addListener(this);
    }
    if (getChatId() == chatId) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypePrivate.CONSTRUCTOR: {
          tdlib.cache().subscribeToUserUpdates(TD.getUserId(chat), this);
          break;
        }
        case TdApi.ChatTypeSecret.CONSTRUCTOR: {
          tdlib.cache().subscribeToUserUpdates(TD.getUserId(chat), this);
          tdlib.cache().subscribeToSecretChatUpdates(TD.getSecretChatId(chat), this);
          // tdlib.listeners().subscribeToChatUpdates(TD.userIdToChatId(TD.getUserId(chat)), privateChatListener);
          break;
        }
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          tdlib.cache().subscribeToSupergroupUpdates(((TdApi.ChatTypeSupergroup) chat.type).supergroupId, this);
          break;
        }
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
          tdlib.cache().subscribeToGroupUpdates(((TdApi.ChatTypeBasicGroup) chat.type).basicGroupId, this);
          break;
        }
      }
    }
  }

  public void unsubscribeFromUpdates (long chatId) {
    com.dpkydv.nggram.chats.NggramChatTheme.clear(this, false); // NGgram: this chat's theme colors go with it
    tdlib.listeners().unsubscribeFromChatUpdates(chatId, this);
    tdlib.singleUnreadReactionsManager().unsubscribeFromUnreadSingleReactionUpdates(chatId, this);
    if (chatId != getHeaderChatId()) {
      tdlib.listeners().unsubscribeFromChatUpdates(getHeaderChatId(), this);
    }
    tdlib.listeners().unsubscribeFromSettingsUpdates(this);
    // tdlib.status().unsubscribeFromChatUpdates(chatId, this);
    if (messageThread != null) {
      messageThread.removeListener(this);
    }
    if (getChatId() == chatId) {
      switch (chat.type.getConstructor()) {
        case TdApi.ChatTypePrivate.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromUserUpdates(TD.getUserId(chat), this);
          break;
        }
        case TdApi.ChatTypeSecret.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromUserUpdates(TD.getUserId(chat), this);
          tdlib.cache().unsubscribeFromSecretChatUpdates(TD.getSecretChatId(chat), this);
          // tdlib.listeners().unsubscribeFromChatUpdates(TD.userIdToChatId(TD.getUserId(chat)), privateChatListener);
          break;
        }
        case TdApi.ChatTypeSupergroup.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromSupergroupUpdates(((TdApi.ChatTypeSupergroup) chat.type).supergroupId, this);
          break;
        }
        case TdApi.ChatTypeBasicGroup.CONSTRUCTOR: {
          tdlib.cache().unsubscribeFromGroupUpdates(((TdApi.ChatTypeBasicGroup) chat.type).basicGroupId, this);
          break;
        }
      }
    }
  }

  @Override
  public void onJoinRequestsDismissed (long chatId) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && chat != null) {
        checkJoinRequests(chat.pendingJoinRequests);
      }
    });
  }

  @Override
  public void onJoinRequestsRestore (long chatId) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId && chat != null) {
        checkJoinRequests(chat.pendingJoinRequests);
      }
    });
  }

  @Override
  public void onChatPendingJoinRequestsChanged (long chatId, TdApi.ChatJoinRequestsInfo pendingJoinRequests) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        checkJoinRequests(pendingJoinRequests);
      }
    });
  }

  @Override
  public void onChatActionBarChanged (long chatId, TdApi.ChatActionBar actionBar) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        checkActionBar();
      }
    });
  }

  @Override
  public void onChatTopMessageChanged (final long chatId, @Nullable final TdApi.Message topMessage) {
    runOnUiThreadOptional(() -> {
      if (getChatId() == chatId) {
        if (topMessage == null) {
          manager.onMissedMessagesHintReceived();
        }
      }
    });
  }

  @Override
  public void onChatTitleChanged (final long chatId, final String title) {
    runOnUiThreadOptional(() -> {
      if (getHeaderChatId() == chatId) {
        headerCell.setTitle(title);
        nggramBindTopicHeader();
      }
    });
  }

  // NGgram: inside a forum topic the header shows the topic name and "in <group>".
  private void nggramBindTopicHeader () {
    // A new chat or tab starts open; the closed state of the previous topic must not linger when this topic's
    // info arrives late (or never, after an error). The input bar follows once this topic's info is known.
    if (nggramTopicClosedForMe) {
      nggramTopicClosedForMe = false;
      if (chat != null) {
        updateBottomBar(false);
      }
    }
    // The cached topic list already has the topic (draft, counters) when opened from the list or the tabs.
    if (nggramInChannelTopic()) {
      final TdApi.DirectMessagesChatTopic inboxTopic = com.dpkydv.nggram.topics.NggramChannelInbox.find(tdlib, chat.id, messageTopicId);
      nggramInboxDraft = inboxTopic != null ? inboxTopic.draftMessage : null;
      com.dpkydv.nggram.topics.NggramChannelInbox.addListener(nggramInboxListener);
    } else {
      com.dpkydv.nggram.topics.NggramChannelInbox.removeListener(nggramInboxListener);
    }
    nggramForumTopic = nggramInForumTopic() ? com.dpkydv.nggram.topics.ForumTopicList.peekTopic(tdlib, chat.id, nggramCurrentTab()) : null;
    nggramLoadTopic();
    if (headerCell != null && chat != null && messageThread == null && previewMode == PREVIEW_MODE_NONE) {
      // NGgram: inside a topic, its icon instead of the group's photo (as in Telegram; the topic profile matches).
      if (nggramInForumTopic()) {
        nggramTopicIcon().set(tdlib, nggramForumTopic != null ? nggramForumTopic.info : null);
      } else if (nggramTopicIcon != null) {
        nggramTopicIcon.clear();
      }
      com.dpkydv.nggram.topics.NggramForums.bindTopicHeader(this, headerCell, chat, messageTopicId, this::nggramCurrentTab, this::nggramSetTopicInfo);
      if (nggramInChannelTopic()) {
        nggramInboxHeaderBound = com.dpkydv.nggram.topics.NggramChannelInbox.bindHeader(tdlib, headerCell, chat, messageTopicId); // NGgram: the person
      }
    } else if (nggramTopicIcon != null) {
      nggramTopicIcon.clear();
    }
    nggramUpdateTabs();
    nggramLoadSavedTags();
  }

  @Nullable private com.dpkydv.nggram.topics.TopicHeaderIcon nggramTopicIcon;

  private com.dpkydv.nggram.topics.TopicHeaderIcon nggramTopicIcon () {
    if (nggramTopicIcon == null) {
      nggramTopicIcon = new com.dpkydv.nggram.topics.TopicHeaderIcon(headerCell);
    }
    return nggramTopicIcon;
  }

  /** The topic's chat header shows its icon (so profiles of the whole group don't share this header). */
  public boolean nggramShowsTopicIcon () {
    return nggramInForumTopic() && previewMode == PREVIEW_MODE_NONE;
  }

  /** NGgram: in a forum topic, how far others read it (TDLib doesn't move the chat's own read position there). */
  private void nggramApplyTopicReadOutbox () {
    if (manager != null && nggramInForumTopic()) {
      long lastReadOutboxMessageId = com.dpkydv.nggram.topics.NggramTopicReadOutbox.get(tdlib, chat.id, ((TdApi.MessageTopicForum) messageTopicId).forumTopicId);
      if (lastReadOutboxMessageId > 0) {
        manager.updateChatReadOutbox(lastReadOutboxMessageId);
      }
    }
  }

  // NGgram: topic tabs.
  private com.dpkydv.nggram.topics.ForumTabsView nggramTabs, nggramSideTabs;
  private CollapseListView.Item nggramTabsItem;

  // NGgram: Saved Messages tags

  private @Nullable com.dpkydv.nggram.chats.NggramSavedTagsBar nggramSavedTags;
  private @Nullable CollapseListView.Item nggramSavedTagsItem;
  private @Nullable TdApi.ReactionType nggramSavedTag;

  private boolean nggramSavedTagsMode () {
    return chat != null && isSelfChat() && messageThread == null && !areScheduled && !inPreviewMode && !isInForceTouchMode() && previewMode == PREVIEW_MODE_NONE;
  }

  /** The tag chips of Saved Messages (shown when there are tags). */
  private void nggramLoadSavedTags () {
    if (nggramSavedTags == null || nggramSavedTagsItem == null || topBar == null) {
      return;
    }
    if (!nggramSavedTagsMode()) {
      topBar.setItemVisible(nggramSavedTagsItem, false, false);
      return;
    }
    final long chatId = chat.id;
    tdlib.send(new TdApi.GetSavedMessagesTags(0), (tags, error) -> runOnUiThreadOptional(() -> {
      if (chat == null || chat.id != chatId || nggramSavedTags == null) {
        return;
      }
      nggramSavedTags.setTags(tags != null ? tags.tags : null);
      topBar.setItemVisible(nggramSavedTagsItem, !nggramSavedTags.isEmpty(), isFocused());
    }));
  }

  /** A tag tapped: only its messages (through the in-chat search); tapped again: all of them. */
  private void nggramSelectSavedTag (TdApi.ReactionType tag) {
    nggramSavedTag = nggramSavedTag != null && tgx.td.Td.equalsTo(nggramSavedTag, tag) ? null : tag;
    if (nggramSavedTags != null) {
      nggramSavedTags.setSelected(nggramSavedTag);
    }
    manager.nggramSetSavedTag(nggramSavedTag);
    if (nggramSavedTag != null && !inSearchMode()) {
      openSearchMode();
    }
    if (inSearchMode()) {
      final String input = getLastSearchInput();
      searchChatMessages(input != null ? input : "");
    }
  }

  private void nggramRenameSavedTag (TdApi.SavedMessagesTag tag) {
    openInputAlert(Lang.getString(R.string.NggramSavedTagName), Lang.getString(R.string.NggramSavedTagNameHint), R.string.Done, R.string.Cancel, tag.label, (inputView, result) -> {
      tdlib.send(new TdApi.SetSavedMessagesTagLabel(tag.tag, result != null ? result.trim() : ""), (ok, error) -> runOnUiThreadOptional(() -> {
        if (error != null) {
          UI.showError(error);
        } else {
          nggramLoadSavedTags();
        }
      }));
      return true;
    }, true);
  }
  private boolean nggramTabsOnSide;

  private int nggramCurrentTab () {
    return messageTopicId instanceof TdApi.MessageTopicForum ? ((TdApi.MessageTopicForum) messageTopicId).forumTopicId : com.dpkydv.nggram.topics.NggramForums.TAB_ALL;
  }

  /** NGgram: whether this chat opened as its forum's tabs view (decided on the first focus). */
  private boolean nggramForumLayoutChecked, nggramOpenedAsTabs;

  /**
   * NGgram: the user's own topics layout (group profile → Topics). On the first focus, a topic list that turned into this
   * tabs view (ForumTopicsController.onFocus) goes from under it. Later, a tabs view whose forum the user switched to
   * List becomes the topic list.
   */
  private void nggramCheckForumLayout () {
    if (chat == null || inPreviewMode || isInForceTouchMode()) {
      return;
    }
    if (!nggramForumLayoutChecked) {
      nggramForumLayoutChecked = true;
      nggramOpenedAsTabs = nggramTabsMode();
      if (nggramOpenedAsTabs) {
        final int below = stackSize() - 2;
        final ViewController<?> c = below >= 0 ? stackItemAt(below) : null;
        if (c instanceof com.dpkydv.nggram.topics.ForumTopicsController && c.getChatId() == chat.id && ((com.dpkydv.nggram.topics.ForumTopicsController) c).nggramReplacingWithTabs()) {
          destroyStackItemAt(below);
        }
      }
      return;
    }
    if (nggramOpenedAsTabs && !com.dpkydv.nggram.topics.NggramForums.hasForumTabs(tdlib, chat) && com.dpkydv.nggram.topics.NggramForums.shouldOpenTopicList(tdlib, chat)) {
      nggramOpenedAsTabs = false;
      com.dpkydv.nggram.topics.NggramForums.openTopicList(this, chat, true);
    }
  }

  private boolean nggramTabsMode () {
    return chat != null && messageThread == null && !areScheduled && !inPreviewMode && !isInForceTouchMode() &&
      previewSearchSender == null && previewSearchFilter == null && StringUtils.isEmpty(previewSearchQuery) &&
      (messageTopicId == null || messageTopicId instanceof TdApi.MessageTopicForum) &&
      com.dpkydv.nggram.topics.NggramForums.hasForumTabs(tdlib, chat);
  }

  private void nggramUpdateTabs () {
    if (nggramTabs == null || nggramSideTabs == null || topBar == null) {
      return;
    }
    boolean show = nggramTabsMode();
    boolean onSide = show && com.dpkydv.nggram.topics.NggramForums.tabsOnSide(tdlib, chat.id);
    if (show) {
      (onSide ? nggramSideTabs : nggramTabs).setChat(chat, nggramCurrentTab());
    }
    topBar.setItemVisible(nggramTabsItem, show && !onSide, false);
    nggramSideTabs.setVisibility(onSide ? View.VISIBLE : View.GONE);
    nggramTabsOnSide = onSide;
    nggramApplyRailLayout(); // the messages, the container's corners and the composer make room for the side tabs
    nggramSyncUndoBarMargins(); // the Undo send bar too: the side tabs draw over anything under them
    nggramUpdateSideTabsOffset();
  }

  // NGgram: Material 3 Expressive container corners, below the topic tabs when they are shown on top.
  private @Nullable com.dpkydv.nggram.appearance.NggramM3Chat.CornersView nggramCornersView;

  /**
   * NGgram M3E: the app bar's colour right now, for everything painted in it under the app bar (the container's corner
   * notches, the card group's backing, the top topic tabs and their edge fades). While the header fades into or out of
   * selection or search, its filling holds the blend of this frame; otherwise the selection app bar, the search bar
   * (the grey search header: surface) as far as search is open, or the normal app bar.
   */
  private @androidx.annotation.ColorInt int nggramAppBarColor () {
    if (headerView != null && headerView.isAnimating() && inTransformMode()) {
      return headerView.getFilling().getColor();
    }
    if (inSelectMode()) {
      return getSelectHeaderColor();
    }
    final float search = MathUtils.clamp(getSearchTransformFactor());
    final int color = Theme.getColor(getHeaderColorId());
    return search > 0f ? me.vkryl.core.ColorUtils.fromToArgb(color, Theme.getColor(getSearchHeaderColorId()), search) : color;
  }

  /** NGgram M3E: redraws what is painted in {@link #nggramAppBarColor()}; cheap enough for every frame of a header fade. */
  private void nggramInvalidateAppBarColor () {
    if (nggramCornersView != null) {
      nggramCornersView.invalidate();
    }
    if (topBar != null && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      topBar.invalidate();
    }
    if (nggramTabs != null && nggramTabs.getVisibility() == View.VISIBLE) {
      nggramTabs.nggramInvalidateAppBarColor();
    }
    if (nggramSideTabs != null && nggramSideTabs.getVisibility() == View.VISIBLE) {
      nggramSideTabs.nggramInvalidateAppBarColor();
    }
  }

  /** NGgram M3E: the header's selection and search fades redraw the app bar colour under it every frame. */
  private final android.animation.ValueAnimator.AnimatorUpdateListener nggramAppBarColorListener = animation -> nggramInvalidateAppBarColor();

  @Override
  protected void nggramOnHeaderPeek () {
    super.nggramOnHeaderPeek();
    nggramInvalidateAppBarColor(); // NGgram M3E: as in the fade itself, below
  }

  @Override
  protected void startHeaderTransformAnimator (android.animation.ValueAnimator animator, int mode, boolean open) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      animator.addUpdateListener(nggramAppBarColorListener);
    }
    if (!open && nggramSelectionToolbar != null && inSelectMode()) {
      // NGgram M3E: the selection toolbar leaves as the selection closes, not after the app bar's fade (onLeaveSelectMode)
      nggramHideSelectionToolbar();
    }
    super.startHeaderTransformAnimator(animator, mode, open);
  }

  // NGgram: Material 3 Expressive floating toolbar in message selection. It takes over reply, copy, share and delete
  // from the selection app bar, which keeps the count, close and the less common actions.
  private @Nullable com.dpkydv.nggram.appearance.NggramM3Chat.FloatingToolbar nggramSelectionToolbar;

  private static final int[] NGGRAM_TOOLBAR_ACTIONS = {R.id.menu_btn_reply, R.id.menu_btn_copy, R.id.menu_btn_forward, R.id.menu_btn_delete};

  private boolean nggramToolbarActionAvailable (int id) {
    if (id == R.id.menu_btn_reply) {
      return canReplyToSelectedMessages();
    } else if (id == R.id.menu_btn_copy) {
      return canCopySelectedMessages();
    } else if (id == R.id.menu_btn_forward) {
      return canShareSelectedMessages();
    } else if (id == R.id.menu_btn_delete) {
      return canDeleteSelectedMessages();
    }
    return false;
  }

  // NGgram, as Telegram: the reactions pill above the one selected message
  private @Nullable com.dpkydv.nggram.chats.NggramSelectionReactions nggramSelectionReactions;

  private void nggramUpdateSelectionReactions () {
    TGMessage one = null;
    if (inSelectMode() && selectedMessageIds != null && selectedMessageIds.size() == 1 && !isDestroyed() && !inPreviewMode && !areScheduled) {
      one = selectedMessageIds.valueAt(0);
    }
    if (one == null && nggramSelectionReactions == null) {
      return;
    }
    if (nggramSelectionReactions == null) {
      if (contentView == null) {
        return;
      }
      nggramSelectionReactions = new com.dpkydv.nggram.chats.NggramSelectionReactions(contentView, msg ->
        com.dpkydv.nggram.chats.NggramMessagePopup.newSelectionPill(this, msg, () -> finishSelectMode(-1), () -> {
          finishSelectMode(-1);
          if (!msg.isDestroyed()) {
            PopupLayout sheet = showMessageOptions(null, msg, null, newMessageOptionDelegate(msg, null, null));
            if (sheet != null && sheet.getBoundController() instanceof MessageOptionsPagerController) {
              ((MessageOptionsPagerController) sheet.getBoundController()).nggramExpandPickerOnShow();
            }
          }
        })
      );
    }
    nggramSelectionReactions.setMessage(one);
  }

  private void nggramUpdateSelectionToolbar (boolean animated) {
    if (nggramSelectionToolbar == null) {
      return;
    }
    boolean selecting = inSelectMode() && selectedMessageIds != null && selectedMessageIds.size() > 0;
    boolean show = false;
    if (selecting) {
      for (int id : NGGRAM_TOOLBAR_ACTIONS) {
        show |= nggramToolbarActionAvailable(id);
      }
    }
    for (int id : NGGRAM_TOOLBAR_ACTIONS) {
      // Hiding keeps the last buttons, so the toolbar fades out at its width instead of collapsing to its padding
      View button = show ? nggramSelectionToolbar.findViewById(id) : null;
      if (button != null) {
        int visibility = nggramToolbarActionAvailable(id) ? View.VISIBLE : View.GONE;
        if (button.getVisibility() != visibility) {
          button.setVisibility(visibility);
        }
      }
      if (headerView != null) {
        headerView.updateButton(R.id.menu_messageActions, id, View.GONE, 0);
      }
    }
    nggramSelectionToolbar.setShown(show, animated);
  }

  /** The compact selection toolbar and its gap above the composer (dp). */
  private static final float NGGRAM_TOOLBAR_HEIGHT = 48f, NGGRAM_TOOLBAR_MARGIN = 8f;

  /** The selection closes: the toolbar goes. */
  private void nggramHideSelectionToolbar () {
    if (nggramSelectionToolbar != null) {
      nggramSelectionToolbar.setShown(false, true);
    }
  }

  // NGgram: Back closes the selection first, also with the keyboard up, as the menu it is. The keyboard's own back is
  // an ordinary one (Android 13+'s default priority); this one, while messages are selected, is an overlay's and
  // comes before it. Below Android 13 the keyboard takes Back first.
  @Nullable private Object nggramSelectionBack;

  private void nggramSetSelectionBack (boolean on) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      return;
    }
    final android.window.OnBackInvokedDispatcher dispatcher = context().getOnBackInvokedDispatcher();
    if (on && nggramSelectionBack == null) {
      final android.window.OnBackInvokedCallback callback = () -> {
        if (inSelectMode()) {
          finishSelectMode(-1); // as Back and the close button: the messages are unselected, then the selection closes
        }
      };
      dispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback);
      nggramSelectionBack = callback;
    } else if (!on && nggramSelectionBack != null) {
      dispatcher.unregisterOnBackInvokedCallback((android.window.OnBackInvokedCallback) nggramSelectionBack);
      nggramSelectionBack = null;
    }
  }


  // NGgram: swipe to select, as official Telegram: the long press that selects a message (or toggles it while
  // selecting), then the same finger moved up or down gives every message it passes that message's new state
  // (NggramDragSelect: the list's ends scroll it, a light tick per message, a message the range leaves gets its state back)
  private @Nullable com.dpkydv.nggram.layout.NggramDragSelect nggramMessageDragSelect;

  private void nggramSetupMessageDragSelect () {
    if (messagesView == null || isInForceTouchMode() || nggramMessageDragSelect != null) {
      return;
    }
    nggramMessageDragSelect = new com.dpkydv.nggram.layout.NggramDragSelect(messagesView, new com.dpkydv.nggram.layout.NggramDragSelect.Host() {
      @Override
      public boolean isDragSelectable (int position) {
        final TGMessage msg = manager != null ? manager.getAdapter().getMessage(position) : null;
        return msg != null && msg.canBeSelected();
      }

      @Override
      public boolean isDragSelected (int position) {
        final TGMessage msg = manager != null ? manager.getAdapter().getMessage(position) : null;
        return msg != null && msg.isCompletelySelected();
      }

      @Override
      public boolean setDragSelected (int position, boolean isSelected) {
        final TGMessage msg = manager != null ? manager.getAdapter().getMessage(position) : null;
        return msg != null && nggramSetMessageSelected(msg, isSelected);
      }
    });
  }

  /** Every message of {@code msg} (an album's too) selected or not; false when the forward limit stops it. */
  private boolean nggramSetMessageSelected (TGMessage msg, boolean selected) {
    if (!inSelectMode()) {
      return false;
    }
    final LongSet ids = new LongSet(msg.getMessageCount());
    msg.getIds(ids);
    boolean changed = false, limited = false;
    for (long messageId : ids) {
      final boolean isSelected = selectedMessageIds != null && selectedMessageIds.get(messageId) != null;
      if (isSelected == selected) {
        continue;
      }
      if (selected && getSelectedMessageCount() >= tdlib.forwardMaxCount()) {
        limited = true;
        break;
      }
      selectMessage(messageId, msg, -1, -1, false, -1);
      changed = true;
      if (!inSelectMode()) {
        return true; // the last one went: the selection closed
      }
    }
    if (changed) {
      setSelectedCount(getSelectedMessageCount());
      updateSelectButtons();
    }
    return !limited;
  }

  /**
   * {@code view}'s message was just selected (or unselected) by a long press or a swipe on the check circles: the
   * same finger may drag on over others. The message keeps the gesture (the list doesn't see its moves), so it hands
   * them on (nggramForwardDragSelect). True when the drag-select is armed.
   */
  public boolean nggramStartMessageDragSelect (View view, TGMessage msg) {
    if (nggramMessageDragSelect == null || messagesView == null || !inSelectMode()) {
      return false;
    }
    // The list's own child: a media message (a video, an album) is inside a wrapper (MessageViewGroup), and the list
    // only knows the positions of its direct children
    View child = view;
    while (child != null && child.getParent() != messagesView) {
      child = child.getParent() instanceof View ? (View) child.getParent() : null;
    }
    if (child == null) {
      return false;
    }
    final int position = messagesView.getChildAdapterPosition(child);
    return position != RecyclerView.NO_POSITION && nggramMessageDragSelect.start(position, msg.isCompletelySelected());
  }

  /** A move or the end of the drag-select's gesture, from the message that keeps it. */
  public void nggramForwardDragSelect (MotionEvent e) {
    if (nggramMessageDragSelect != null) {
      nggramMessageDragSelect.onForwardedTouch(e);
    }
  }

  /**
   * NGgram M3E: the selection toolbar is centred, while the lowest chat FAB (scroll to bottom, or the mention or the
   * reaction FAB in its place) takes the end of the same row: a centred toolbar ran under it in a narrow chat pane. As
   * far as a FAB is there, the toolbar moves toward the start until it keeps 8dp from the FAB's container, but no
   * closer than 16dp to the start edge. A translation only (called from checkScrollButtonOffsets, which the FAB
   * animators drive, and when the toolbar's width or place changes), nothing is laid out.
   */
  private void nggramUpdateSelectionToolbarX () {
    if (nggramSelectionToolbar == null) {
      return;
    }
    final View parentView = (View) nggramSelectionToolbar.getParent();
    final int width = parentView != null ? parentView.getWidth() : 0;
    final int toolbarWidth = nggramSelectionToolbar.getWidth();
    float dx = 0f;
    if (width > 0 && toolbarWidth > 0) {
      final float fab = MathUtils.clamp(Math.max(scrollToBottomVisible.getFloatValue(), Math.max(mentionButtonFactor, reactionButtonFactor)));
      if (fab > 0f) {
        final float fabStart = width - Screen.dp(16f + CircleButton.NGGRAM_CHAT_FAB_DP + 8f);
        final float toolbarEnd = (width + toolbarWidth) / 2f;
        dx = Math.min(0f, fabStart - toolbarEnd) * fab;
        dx = Math.min(0f, Math.max(dx, Screen.dp(16f) - (width - toolbarWidth) / 2f));
      }
    }
    if (nggramSelectionToolbar.getTranslationX() != dx) {
      nggramSelectionToolbar.setTranslationX(dx);
    }
  }

  private void nggramUpdateCorners () {
    if (nggramCornersView == null) {
      return;
    }
    // The container starts below the bars: the topic tabs and the card group with its backing, which the music player's or
    // the call's band moves down (the corners are placed in contentView: without it they were cut out of the pinned card)
    // (Cards of glass have no backing: the container goes on under them, up to the app bar.)
    final boolean isGlass = topBar != null && topBar.nggramShowsGlass();
    float top = isGlass ? nggramPullBarsShift() : nggramPullBarsTopInLayout();
    if (nggramPullEdges && !isGlass) {
      // The pull to the next channel's move: the container's top follows the bars' shared edge, where this chat's
      // messages show from (nggramPullChildClip): the next chat's below both, the old chat's where its bars recede
      top = nggramPullEntering ? Math.max(top, nggramPullEdgeTop) : Math.min(top, nggramPullEdgeTop);
    }
    if (nggramCornersView.getTranslationY() != top) {
      nggramCornersView.setTranslationY(top);
    }
  }

  // NGgram: Message box buttons → Attach button while typing. A second attach button stays next to the send slot
  // while the send button shows (the row's attach button hides meanwhile); the text always ends before it.

  /** Width of the send button's slot at the composer's end (Telegram X's send button). */
  private static final float NGGRAM_SEND_SLOT_WIDTH = 55f;

  private CameraAccessImageView nggramTypingAttach;

  private boolean nggramTypingAttachAllowed () {
    return com.dpkydv.nggram.NggramSettings.instance().inputAttachWhileTyping() && inputView != null && inputView.getVisibility() == View.VISIBLE
      && !actionShowing && !isEditingMessage() && sendButton != null && sendButton.getVisibility() == View.VISIBLE
      && attachButtons.getVisibility() != View.GONE && bottomWrap.getVisibility() == View.VISIBLE;
  }

  /** Shows, slides (from the row's attach slot as the send button comes in) or hides the attach button kept while typing. */
  private void nggramUpdateTypingAttach () {
    if (nggramTypingAttach == null || mediaButton == null) {
      return;
    }
    final float factor = MathUtils.clamp(sendFactor);
    if (factor > 0f && nggramTypingAttachAllowed()) {
      if (nggramTypingAttach.getVisibility() != View.VISIBLE) {
        nggramTypingAttach.setVisibility(View.VISIBLE);
      }
      // Both are 47dp wide and laid out in contentView's coordinates (the row is its child), so the left edges match
      final int rowX = attachButtons.getLeft() + mediaButton.getLeft();
      final float fromX = mediaButton.getWidth() > 0 && nggramTypingAttach.getWidth() > 0 ? rowX - nggramTypingAttach.getLeft() : 0f;
      nggramTypingAttach.setTranslationX(fromX * (1f - factor));
      if (mediaButton.getAlpha() != 0f) {
        mediaButton.setAlpha(0f);
      }
    } else {
      if (nggramTypingAttach.getVisibility() != View.GONE) {
        nggramTypingAttach.setVisibility(View.GONE);
      }
      if (mediaButton.getAlpha() != 1f) {
        mediaButton.setAlpha(1f);
      }
    }
  }

  /** The anchor for attach tooltips (restrictions, slow mode): the attach button the user sees. */
  private View nggramAttachAnchor () {
    return nggramTypingAttach != null && nggramTypingAttach.getVisibility() == View.VISIBLE ? nggramTypingAttach : mediaButton;
  }

  /**
   * The typed text ends before the send slot, and also before the kept attach button when that option is on. Not while
   * editing a message, which hides that button (nggramTypingAttachAllowed): checkSendButton follows the edit's start and end.
   */
  public void nggramUpdateInputEndPadding () {
    if (inputView == null) {
      return;
    }
    final boolean m3 = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
    int end = m3 ? com.dpkydv.nggram.appearance.NggramM3Composer.textEndPadding() : Screen.dp(NGGRAM_SEND_SLOT_WIDTH);
    if (com.dpkydv.nggram.NggramSettings.instance().inputAttachWhileTyping() && !isEditingMessage()) {
      // The button's 47dp slot; with Expressive design the text also keeps 4dp from its 40dp state layer
      end = Screen.dp(NGGRAM_SEND_SLOT_WIDTH + 47f + (m3 ? 4f : 0f));
    } else if (inputView.nggramNeedsAiColumn()) {
      end += InputView.nggramAiColumnWidth(); // past two lines the AI button sits in a column of its own at the text's end
    }
    final boolean rtl = Lang.rtl();
    final int left = rtl ? end : inputView.getPaddingLeft();
    final int right = rtl ? inputView.getPaddingRight() : end;
    if (inputView.getPaddingLeft() != left || inputView.getPaddingRight() != right) {
      inputView.setPadding(left, inputView.getPaddingTop(), right, inputView.getPaddingBottom());
    }
  }

  private boolean nggramHasTrailingButton () {
    return (recordButton != null && recordButton.getVisibility() != View.GONE) || (sendButton != null && sendButton.getVisibility() == View.VISIBLE);
  }

  // NGgram: Material 3 Expressive composer geometry, computed at draw time (no layout pass while it animates).

  /** End margin of the composer field (px): the send slot with a record button, else it follows the send button in. */
  private float nggramFieldEndPx () {
    final boolean recordVisible = recordButton != null && recordButton.getVisibility() != View.GONE;
    final float factor = sendButton != null && sendButton.getVisibility() == View.VISIBLE ? sendFactor : 0f;
    return com.dpkydv.nggram.appearance.NggramM3Composer.fieldEndPx(recordVisible, factor);
  }

  /** NGgram: the composer's button row was built mirrored for RTL (the record button at the left edge), see onCreateView. */
  private boolean nggramAttachReversed;

  /**
   * NGgram: the command button's shift over an invisible slot next to it: toward the record button, which is to the
   * right in Telegram X's row and to the left in the mirrored RTL row.
   */
  private float nggramAttachShift (int shift) {
    return nggramAttachReversed ? -shift : shift;
  }

  private final int[] nggramAttachAt = new int[2], nggramAttachTargetAt = new int[2];

  /**
   * NGgram: the attach button's centre x in {@code target}'s coordinates (the AI button lines up over it): the one kept
   * while typing when it shows, else the row's own when it shows. NaN otherwise.
   */
  public float nggramAttachCenterXIn (View target) {
    final View button;
    if (nggramTypingAttach != null && nggramTypingAttach.getVisibility() == View.VISIBLE && nggramTypingAttach.getWidth() > 0) {
      button = nggramTypingAttach;
    } else if (mediaButton != null && mediaButton.getVisibility() == View.VISIBLE && mediaButton.getWidth() > 0 && attachButtons != null && attachButtons.getVisibility() == View.VISIBLE) {
      button = mediaButton;
    } else {
      return Float.NaN; // hidden while typing: the AI button takes its own column at the text's end
    }
    button.getLocationInWindow(nggramAttachAt);
    target.getLocationInWindow(nggramAttachTargetAt);
    return nggramAttachAt[0] - nggramAttachTargetAt[0] + button.getWidth() / 2f;
  }

  /** Without a record button the icon buttons keep the field's 8dp end margin, so they stay inside it. */
  private void nggramUpdateAttachPadding () {
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() || attachButtons == null || recordButton == null) {
      return;
    }
    final int padding = recordButton.getVisibility() == View.GONE ? Screen.dp(com.dpkydv.nggram.appearance.NggramM3Composer.ATTACH_END_PADDING) : 0;
    final boolean rtl = Lang.rtl();
    final int left = rtl ? padding : 0, right = rtl ? 0 : padding;
    if (attachButtons.getPaddingLeft() != left || attachButtons.getPaddingRight() != right) {
      attachButtons.setPadding(left, 0, right, 0);
    }
  }

  /** The record button's centre minus the send button's centre (px), so the morph starts exactly over the record button. */
  private float nggramRecordOffsetX () {
    if (recordButton.getWidth() == 0 || sendButton.getWidth() == 0) {
      return 0f;
    }
    final int recordCx = attachButtons.getLeft() + recordButton.getLeft() + recordButton.getPaddingLeft() + (recordButton.getWidth() - recordButton.getPaddingLeft() - recordButton.getPaddingRight()) / 2;
    final int sendCx = sendButton.getLeft() + sendButton.getWidth() / 2;
    return recordCx - sendCx;
  }

  /**
   * M3E icon morph between the record button and the send button: while the record button shows, the send button
   * stays opaque over it and draws the morph (one circle, mic or camera to send), and the record button hides; the
   * other icon buttons fade and shrink as before. Without a record button the send button scales in as before and
   * the field's end follows it. Only invalidates: nothing is laid out per frame.
   */
  private void nggramApplySendMorph (float factor, float alpha) {
    if (!com.dpkydv.nggram.appearance.NggramExpressive.isEnabled() || sendButton == null || recordButton == null || attachButtons == null) {
      return;
    }
    final boolean morph = recordButton.getVisibility() == View.VISIBLE && attachButtons.getVisibility() == View.VISIBLE;
    if (morph) {
      sendButton.setAlpha(alpha > 0f ? 1f : 0f);
      sendButton.setScaleX(1f);
      sendButton.setScaleY(1f);
      sendButton.nggramSetRecordMorph(factor, Settings.instance().preferVideoMode(), nggramRecordOffsetX());
      recordButton.setAlpha(alpha > 0f ? 0f : 1f);
    } else {
      sendButton.nggramClearRecordMorph();
      if (recordButton.getAlpha() != 1f) {
        recordButton.setAlpha(1f);
      }
    }
    if (recordButton.getVisibility() == View.GONE) {
      if (inputView != null) {
        inputView.invalidate();
      }
      if (replyBarView != null) {
        replyBarView.invalidate();
      }
    }
  }

  /** Side tabs start below the bars above the messages (pinned message, join requests…). */
  private void nggramUpdateSideTabsOffset () {
    nggramUpdateSideTabsOffset(false);
  }

  // NGgram, frame drops: while the bars move (nggramOnBarsMoved) the side tabs follow them by translation, so no step lays
  // the window out; once the bars rest (moving false) their top margin is laid out again, without translation or clip.
  // Bars that get shorter lay the tabs out from the top once (from there they only move down), so no gap opens above
  // the message box; what a translation pushes past their laid-out bottom (into the message box) is clipped.
  private final android.graphics.Rect nggramSideTabsClip = new android.graphics.Rect();
  private boolean nggramSideTabsClipped;

  private void nggramUpdateSideTabsOffset (boolean moving) {
    if (nggramSideTabs == null || topBar == null) {
      return;
    }
    RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) nggramSideTabs.getLayoutParams();
    final int top = nggramTabsOnSide ? nggramAppliedBand() + getTopOffset() + (nggramRailFloating() ? Screen.dp(NGGRAM_RAIL_FLOAT_GAP_DP) : 0) : params.topMargin; // NGgram: below the call / audio band and the bars; a floating card keeps its gap
    float dy = 0f;
    if (moving && nggramTabsOnSide) {
      if (top < params.topMargin) {
        params.topMargin = 0;
        nggramSideTabs.setLayoutParams(params); // once per shrink
      }
      dy = top - params.topMargin;
    } else if (nggramTabsOnSide && params.topMargin != top) {
      params.topMargin = top;
      nggramSideTabs.setLayoutParams(params);
    }
    if (nggramSideTabs.getTranslationY() != dy) {
      nggramSideTabs.setTranslationY(dy);
    }
    final int bottom = nggramSideTabs.getBottom(); // the laid-out bottom (above the message box) doesn't depend on the margin
    if (dy > 0f && bottom > 0 && nggramSideTabs.getWidth() > 0) {
      nggramSideTabsClip.set(0, 0, nggramSideTabs.getWidth(), Math.max(0, bottom - top)); // local y 0 is drawn at the bars' bottom (top)
      nggramSideTabs.setClipBounds(nggramSideTabsClip);
      nggramSideTabsClipped = true;
    } else if (nggramSideTabsClipped) {
      nggramSideTabsClipped = false;
      nggramSideTabs.setClipBounds(null);
    }
  }

  /** Switches the open forum to another tab in place, like Telegram X does when a group is upgraded. */
  private void nggramSwitchTab (int tab) {
    if (chat == null || isDestroyed()) {
      return;
    }
    if (tab == nggramCurrentTab()) {
      manager.scrollToStart(false);
      return;
    }
    saveDraft();
    com.dpkydv.nggram.topics.NggramForums.setLastTab(tdlib, chat.id, tab);
    TdApi.Chat chat = this.chat;
    manager.destroy(this);
    setArguments(com.dpkydv.nggram.topics.NggramForums.tabArguments(tdlib, openedFromChatList, chat, tab));
  }

  /** NGgram: every message of a bot with topics together (All, View as messages), where a new message starts a topic. */
  private boolean nggramStartsBotTopic () {
    return chat != null && messageTopicId == null && messageThread == null && !areScheduled && !inPreviewMode && !isInForceTouchMode() && tdlib.nggramIsBotForum(chat.id) &&
      com.dpkydv.nggram.topics.NggramForums.canCreateTopics(tdlib, chat);
  }

  /**
   * NGgram: a message written under All came back with the topic it started: the chat goes on in that topic, as in official
   * Telegram (the next message under All would start yet another one). Not while something is already being written.
   */
  public void nggramOnMessageSent (TdApi.Message message) {
    if (message.isOutgoing && message.replyTo == null && message.schedulingState == null && message.topicId instanceof TdApi.MessageTopicForum &&
      chat != null && message.chatId == chat.id && nggramStartsBotTopic() && !inSelectMode() && !inSearchMode() && !isEditingMessage() && !hasAttachedFiles() &&
      (inputView == null || StringUtils.isEmpty(inputView.getInput()))) {
      nggramSwitchTab(((TdApi.MessageTopicForum) message.topicId).forumTopicId);
    }
  }

  // NGgram: forum topic state (counters for the scroll and mention buttons).
  private volatile TdApi.ForumTopic nggramForumTopic; // read by the history loader off the UI thread
  private final Runnable nggramTopicRefresh = this::nggramLoadTopic;

  // NGgram: pull up at the bottom of a channel (or topic) for the next unread one, as in Telegram

  @Nullable private com.dpkydv.nggram.chats.NggramPullToNext nggramPull;

  /**
   * The Mute / Join bar is what covers the bottom of the list: the message box is hidden (a read-only channel) and the
   * bar shows whole, not folded into its floating button or hidden by the search controls. Read from where the bar is
   * going, not from its running animations: a pull that starts while the scroll button still unfolds back into the bar
   * (just scrolled to the bottom) keeps the indicator and the hint where they end up instead of jumping 48dp mid-pull.
   */
  private boolean nggramPullBarInFront () {
    return bottomBar != null && bottomBar.getVisibility() == View.VISIBLE && (bottomWrap == null || bottomWrap.getVisibility() != View.VISIBLE) &&
      bottomBarVisible.getValue() && !scrollToBottomVisible.getValue() && searchControlsFactor <= 0f;
  }

  private final com.dpkydv.nggram.chats.NggramPullToNext.Host nggramPullHost = new com.dpkydv.nggram.chats.NggramPullToNext.Host() {
    @Override
    public boolean nggramCanPullToNext () {
      return com.dpkydv.nggram.NggramSettings.instance().pullToNext() && chat != null && previewMode == PREVIEW_MODE_NONE &&
        !isInForceTouchMode() && messageThread == null && !areScheduledOnly() && !inSelectMode() && !inSearchMode() &&
        !isEditingMessage() && !hasAttachedFiles() && // the pull replaces this chat: never with an edit or picked files Back would ask about
        !manager.nggramCanLoadBottom() && (nggramInForumTopic() || tdlib.isChannel(chat.id));
    }

    @Override
    public Tdlib tdlib () {
      return tdlib;
    }

    @Override
    public long nggramPullChatId () {
      return chat != null ? chat.id : 0;
    }

    @Override
    public int nggramPullTopicId () {
      return nggramInForumTopic() ? ((TdApi.MessageTopicForum) messageTopicId).forumTopicId : 0;
    }

    @Override
    public TdApi.ChatList nggramPullChatList () {
      return openedFromChatList;
    }

    @Override
    public boolean nggramOpenNext (com.dpkydv.nggram.chats.NggramPullToNext.Target target) {
      return nggramOpenNextUnread(target);
    }

    @Override
    public int nggramPullBottomCover () {
      if (messagesView == null) {
        return 0;
      }
      final int inset = Views.getAppliedBottomInset(messagesView); // the navigation bar, when the message box is hidden
      if (nggramPullBarInFront()) {
        // Both are children of contentView: the bar's surface starts below its top padding (the room for its FAB). Its
        // resting place, without the slide of its fold into the FAB (see nggramPullBarInFront)
        final float listBottom = messagesView.getBottom() + messagesView.getTranslationY();
        final float barTop = bottomBar.getTop() + bottomBar.getPaddingTop();
        return Math.max(inset, Math.round(listBottom - barTop));
      }
      return inset;
    }

    @Override
    public boolean nggramPullHint (@Nullable String hint, float shown, boolean armed) {
      if (bottomBar == null) {
        return false;
      }
      final boolean inBar = hint != null && shown > 0f && nggramPullBarInFront();
      bottomBar.nggramSetPullHint(inBar ? hint : null, inBar ? shown : 0f, armed);
      return inBar;
    }

    @Override
    public boolean nggramPullInFront () {
      return !isDestroyed() && isFocused();
    }

    @Override
    public int nggramPullBackgroundColor () {
      return manager.useBubbles() ? manager.getOverlayColor(ColorId.NONE, ColorId.bubble_date, ColorId.bubble_date_noWallpaper, org.thunderdog.challegram.theme.PropertyId.WALLPAPER_OVERRIDE_DATE) : Theme.fillingColor();
    }

    @Override
    public int nggramPullTextColor () {
      return manager.useBubbles() ? manager.getColor(ColorId.NONE, ColorId.bubble_dateText, ColorId.bubble_dateText_noWallpaper, org.thunderdog.challegram.theme.PropertyId.WALLPAPER_OVERRIDE_DATE) : Theme.textAccentColor();
    }

    @Override
    public boolean nggramPullOverPhoto () {
      // NGgram M3E r6: over a photo or pattern wallpaper the label pill takes surfaceContainerHigh
      return wallpaperView != null && wallpaperView.nggramShowsPhotoOrPattern();
    }
  };

  // NGgram: the move to the next chat (NggramNavMotion.MODE_PULL_NEXT), with both chat screens attached. The old one's
  // messages lift and fade, the next one's rise in from behind its own bottom bar. Each part fades through
  // View#setTransitionAlpha, which multiplies with the view's own alpha, so the bar and button animators keep theirs.

  private final ArrayList<View> nggramPullFaded = new ArrayList<>();
  /** The screen coming in: its scroll button waits until the move ends, so its bar stays whole meanwhile. */
  private boolean nggramPullEntering;
  private boolean nggramPullScrollPending, nggramPullScrollVisible, nggramPullScrollReverse;

  private static void nggramTransitionAlpha (View view, float alpha) {
    // Public since Android 10 (hidden before, as NggramTitleMorph knows); the move needs Expressive, Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && view.getTransitionAlpha() != alpha) {
      view.setTransitionAlpha(alpha);
    }
  }

  // The bars' shared edges of the move's frame (px, contentView), set while it runs: a pinned bar or a taller message box
  // only the old chat has recedes to the next chat's, and the next chat's messages show only between the edges, so none is
  // ever drawn over the old chat's bars (which stay opaque until the second half of the move).
  private boolean nggramPullEdges;
  private float nggramPullEdgeTop, nggramPullEdgeBottom, nggramPullChrome;

  /** Where the bars over the top of the messages end (px, topBar): the card group's backing, the topic tabs. */
  private float nggramPullBarsTop () {
    float top = topBar != null ? Math.max(0, topBar.nggramBackingBottom()) : 0f;
    if (nggramTabs != null && nggramTabs.getVisibility() == View.VISIBLE) {
      top = Math.max(top, nggramTabs.getTranslationY() + nggramTabs.getMeasuredHeight());
    }
    return top;
  }

  /** Where topBar starts in contentView: lower by the call / audio band's offset (applyPlayerOffset moves topBar). */
  private float nggramPullBarsShift () {
    return topBar != null ? topBar.getTop() + topBar.getTranslationY() : 0f;
  }

  /** {@link #nggramPullBarsTop()} in contentView, where the move's edges and the clips (drawChild) are. */
  private float nggramPullBarsTopInLayout () {
    return nggramPullBarsShift() + nggramPullBarsTop();
  }

  /**
   * Where the bars over the bottom of the messages start (px, contentView): the list ends where the message box with the
   * reply, Undo send and file bars over it starts, and the Mute / Join bar covers the bottom of a list that runs under it.
   */
  private float nggramPullBarsBottom () {
    if (messagesView == null) {
      return contentView != null ? contentView.getHeight() : 0f;
    }
    return messagesView.getBottom() + messagesView.getTranslationY() - nggramPullHost.nggramPullBottomCover();
  }

  private final int[] nggramAreaLocation = new int[2];

  /**
   * NGgram: where this chat's messages are in sight, in screen coordinates: under the bars over their top (pinned message,
   * topic tabs, the call or music band's offset) and above the message box with its reply, file and Undo send bars, or the
   * Join / Mute bar. {@code aboveToolbar}: above the selection toolbar too. False while the chat isn't laid out.
   */
  public boolean nggramVisibleMessagesArea (@NonNull Rect out, boolean aboveToolbar) {
    if (contentView == null || messagesView == null || topBar == null || contentView.getWindowToken() == null || contentView.getHeight() == 0) {
      return false;
    }
    contentView.getLocationOnScreen(nggramAreaLocation);
    final float top = Math.max(0f, nggramPullBarsShift() + getTopOffset());
    float bottom = Math.min(contentView.getHeight(), nggramPullBarsBottom());
    if (aboveToolbar && nggramSelectionToolbar != null && nggramSelectionToolbar.getVisibility() == View.VISIBLE) {
      bottom = Math.min(bottom, nggramSelectionToolbar.getTop() + nggramSelectionToolbar.getTranslationY());
    }
    final int x = nggramAreaLocation[0], y = nggramAreaLocation[1];
    out.set(x, y + Math.round(top), x + contentView.getWidth(), y + Math.round(Math.max(top, bottom)));
    return true;
  }

  /** The old chat's bars at the bottom, which recede below the edge (their buttons go with the message box). */
  private boolean nggramIsPullBottomBar (View child) {
    return child == bottomWrap || child == bottomSpace || child == replyBarView || child == bottomBar ||
      child == emojiButton || child == attachButtons || child == nggramTypingAttach || child == sendButton ||
      child == messageSenderButton || (child != null && (child == nggramUndoBar || child == nggramPictures));
  }

  private final MessagesLayout.NggramChildClip nggramPullChildClip = new MessagesLayout.NggramChildClip() {
    @Override
    public boolean nggramClipChild (View child, android.graphics.RectF out) {
      if (!nggramPullEdges || contentView == null) {
        return false;
      }
      final float w = contentView.getWidth(), h = contentView.getHeight();
      if (nggramPullEntering) {
        // The next chat's messages: below both chats' top bars, above both chats' bottom bars
        if (child == messagesView || (nggramUndoBubbles != null && child == nggramUndoBubbles.getLayer())) {
          // Under bars of glass they come into sight as this chat's own bars do, when the old ones are on their way out
          final float top = Math.max(nggramPullEdgeTop, nggramPullBarsTopInLayout());
          out.set(-w, topBar != null && topBar.nggramShowsGlass() ? top + (nggramPullBarsShift() - top) * nggramPullChrome : top, 2f * w, Math.min(nggramPullEdgeBottom, nggramPullBarsBottom()));
          return true;
        }
        return false;
      }
      // The old chat's bars: cut where the edge has passed into them
      if (child == topBar) {
        if (nggramPullEdgeTop < nggramPullBarsTopInLayout()) {
          out.set(-w, -h, 2f * w, nggramPullEdgeTop);
          return true;
        }
        return false;
      }
      if (nggramIsPullBottomBar(child) && nggramPullEdgeBottom > nggramPullBarsBottom()) {
        out.set(-w, nggramPullEdgeBottom, 2f * w, 2f * h);
        return true;
      }
      return false;
    }
  };

  private final com.dpkydv.nggram.appearance.NggramNavMotion.PullScreen nggramPullScreen = new com.dpkydv.nggram.appearance.NggramNavMotion.PullScreen() {
    @Override
    public void nggramPullBegin (boolean entering) {
      if (entering) {
        if (scrollToBottomVisible.getValue()) {
          // Opened at its first unread: the bar would fold into the scroll button mid-move. It unfolds now, folds after.
          final boolean reverse = scrollToBottomReverse.getValue();
          setScrollToBottomVisible(false, reverse, false);
          nggramPullScrollVisible = true;
          nggramPullScrollReverse = reverse;
          nggramPullScrollPending = true;
        }
        nggramPullEntering = true;
      } else if (nggramPull != null) {
        nggramPull.keepHoldUntilHidden(); // the old messages stay held up until this screen is hidden
      }
    }

    @Override
    public void nggramPullFrame (float lift, float listAlpha, float chromeAlpha, float wallpaperAlpha, float edgeTop, float edgeBottom) {
      if (contentView == null || messagesView == null) {
        return;
      }
      messagesView.nggramSetLift(lift);
      nggramPullEdgeTop = edgeTop;
      nggramPullEdgeBottom = edgeBottom;
      nggramPullChrome = MathUtils.clamp(chromeAlpha);
      nggramPullEdges = true;
      contentView.nggramSetChildClip(nggramPullChildClip);
      contentView.invalidate(); // contentView draws the clips itself (drawChild): its own drawing is redone every frame
      nggramUpdateCorners();
      final View undoLayer = nggramUndoBubbles != null ? nggramUndoBubbles.getLayer() : null;
      for (int i = 0; i < contentView.getChildCount(); i++) {
        final View child = contentView.getChildAt(i);
        final float alpha;
        if (child == wallpaperView || child == wallpaperViewBlurPreview) {
          alpha = wallpaperAlpha;
        } else if (child == messagesView || child == undoLayer) {
          alpha = listAlpha;
        } else {
          alpha = chromeAlpha; // the bars, the message box, the buttons, the pinned bar, the corners
        }
        if (alpha < 1f && !nggramPullFaded.contains(child)) {
          nggramPullFaded.add(child);
        }
        nggramTransitionAlpha(child, alpha);
      }
    }

    @Override
    public void nggramPullEnd () {
      if (messagesView != null) {
        messagesView.nggramSetLift(0f);
      }
      if (nggramPullEdges) {
        nggramPullEdges = false;
        if (contentView != null) {
          contentView.nggramSetChildClip(null);
        }
        nggramUpdateCorners(); // back below its own bars
      }
      for (View view : nggramPullFaded) { // also the views removed during the move
        nggramTransitionAlpha(view, 1f);
      }
      nggramPullFaded.clear();
      if (nggramPullEntering) {
        nggramPullEntering = false;
        if (nggramPullScrollPending && messagesView != null) {
          final boolean visible = nggramPullScrollVisible, reverse = nggramPullScrollReverse;
          // A frame later, after onFocus, so the bar folds into the button with its animation. A newer state set
          // meanwhile clears the pending one (setScrollToBottomVisible).
          messagesView.postOnAnimation(() -> {
            if (nggramPullScrollPending && !isDestroyed()) {
              nggramPullScrollPending = false;
              setScrollToBottomVisible(visible, reverse, isFocused());
            }
          });
        } else {
          nggramPullScrollPending = false;
        }
      }
    }

    @Override
    public float nggramPullCoverTop () {
      return nggramPullBarsTopInLayout();
    }

    @Override
    public float nggramPullCoverBottom () {
      return nggramPullBarsBottom();
    }

    @Override
    public boolean nggramPullCanReplace () {
      // As NggramForums.replaceTopicScreensBelow: Back would have asked first, so the chat stays under the next one
      return !hasEditedChanges() && !hasAttachedFiles();
    }
  };

  @Override
  public @Nullable com.dpkydv.nggram.appearance.NggramNavMotion.PullScreen nggramPullNextScreen () {
    // Not the tabbed Saved Messages screen (its view is a pager around the list), a preview or a closed chat
    return contentView != null && messagesView != null && getValue() == contentView && !isDestroyed() &&
      !isInForceTouchMode() && previewMode == PREVIEW_MODE_NONE ? nggramPullScreen : null;
  }

  private boolean nggramOpenNextUnread (com.dpkydv.nggram.chats.NggramPullToNext.Target target) {
    if (isDestroyed() || !isFocused() || chat == null || context().isNavigationBusy()) {
      return false; // TdlibUi.openChat drops an open while the navigation is busy: the held messages go back at once
    }
    if (isEditingMessage() || hasAttachedFiles()) {
      return false; // NGgram: this chat leaves the stack once covered: an edit or picked files would go without Back's prompt
    }
    TdApi.Chat next = tdlib.chat(target.chatId);
    if (next == null) {
      return false;
    }
    // NGgram: the next chat takes this screen's place when its push ends (NavigationController#nggramReplaceCovered); a
    // next topic already does on its focus (NggramForums.replaceTopicScreensBelow).
    if (target.topic != null) {
      com.dpkydv.nggram.topics.NggramForums.openTopicPulled(this, next, target.topic);
    } else {
      tdlib.ui().openChat(this, next, new TdlibUi.ChatOpenParameters().keepStack().chatList(openedFromChatList).nggramPullNext());
    }
    return true;
  }

  /** NGgram: one person's messages to a channel you run (NggramChannelInbox), not everybody's in one chat. */
  private boolean nggramInChannelTopic () {
    return chat != null && messageThread == null && messageTopicId instanceof TdApi.MessageTopicDirectMessages;
  }

  private boolean nggramInboxHeaderBound;

  /** NGgram: this person's counters, read ticks and draft as they change. In a field: NggramChannelInbox keeps it weakly. */
  private final com.dpkydv.nggram.topics.NggramChannelInbox.Listener nggramInboxListener = this::nggramOnInboxTopic;
  /** The draft of this person's the message box was last given: the same one again changes nothing there. */
  private @Nullable TdApi.DraftMessage nggramInboxDraft;

  private void nggramOnInboxTopic (Tdlib tdlib, TdApi.DirectMessagesChatTopic topic) {
    if (isDestroyed() || tdlib != this.tdlib || !nggramInChannelTopic() || topic.chatId != chat.id || topic.id != ((TdApi.MessageTopicDirectMessages) messageTopicId).directMessagesChatTopicId) {
      return;
    }
    nggramAfterSlide(() -> {
      if (!isDestroyed() && nggramInChannelTopic() && topic.chatId == chat.id && topic.id == ((TdApi.MessageTopicDirectMessages) messageTopicId).directMessagesChatTopicId) {
        if (!nggramInboxHeaderBound && headerCell != null && previewMode == PREVIEW_MODE_NONE) {
          nggramInboxHeaderBound = com.dpkydv.nggram.topics.NggramChannelInbox.bindHeader(tdlib, headerCell, chat, messageTopicId);
        }
        updateCounters(true);
        if (manager != null && topic.lastReadOutboxMessageId > 0) {
          manager.updateChatReadOutbox(topic.lastReadOutboxMessageId);
        }
        if (!nggramSameDraft(nggramInboxDraft, topic.draftMessage)) {
          nggramInboxDraft = topic.draftMessage;
          if (inputView != null && !inputView.textChangedSinceChatOpened() && Td.isEmpty(fillDraft)) {
            updateDraftMessage(chat.id, topic.draftMessage);
          }
        }
      }
    });
  }

  private boolean nggramInForumTopic () {
    return chat != null && messageThread == null && messageTopicId instanceof TdApi.MessageTopicForum;
  }

  /**
   * NGgram: a forum topic, or the forum's tabs view (any tab, All included), on its own screen: another topic of this
   * forum opened over it takes its place (NggramForums#replaceTopicScreensBelow). Not the merged history of a forum
   * shown as a list ("View as messages"), a thread or scheduled messages.
   */
  public boolean nggramIsForumTopicScreen () {
    return chat != null && !inPreviewMode && !isInForceTouchMode() && messageThread == null && !areScheduled &&
      (nggramInForumTopic() || nggramTabsMode());
  }

  /** NGgram: set by TdlibUi.openChat when it pushes this screen over others (see onFocus). */
  private boolean nggramReplaceTopicsBelow;

  public void nggramReplaceTopicsBelowOnFocus (boolean replace) {
    nggramReplaceTopicsBelow = replace;
  }

  /**
   * NGgram: the open forum topic's read state (read positions, unread count) for the history loader and the
   * "Unread messages" separator: the loaded topic, else TDLib's topic cache; null outside a topic or when unknown.
   * Safe off the UI thread (never touches the topic list cache).
   */
  @Nullable
  public TdApi.ForumTopic nggramTopicReadState () {
    TdApi.Chat chat = this.chat;
    TdApi.MessageTopic topicId = this.messageTopicId;
    if (chat == null || messageThread != null || !(topicId instanceof TdApi.MessageTopicForum)) {
      return null;
    }
    TdApi.ForumTopic topic = nggramForumTopic;
    if (topic != null) {
      return topic;
    }
    org.thunderdog.challegram.telegram.TdlibForumTopicManager.Entry entry = tdlib.topics().find(
      new org.thunderdog.challegram.telegram.TdlibForumTopicManager.Key(chat.id, ((TdApi.MessageTopicForum) topicId).forumTopicId)
    );
    // NGgram: ghost mode's local reads applied to a copy, TDLib's cached topic stays as it is.
    return entry != null && !entry.isNotFound() && entry.value != null ? com.dpkydv.nggram.topics.NggramForums.normalizedCopy(tdlib, entry.value) : null;
  }

  private void nggramApplyTopicCounters (boolean animated) {
    TdApi.ForumTopic topic = nggramForumTopic;
    boolean known = topic != null && !areScheduledOnly();
    setUnreadCountBadge(known ? topic.unreadCount : 0, animated);
    setMentionCountBadge(known ? topic.unreadMentionCount : 0);
    setReactionCountBadge(known ? topic.unreadReactionCount : 0);
  }

  private void nggramScheduleTopicRefresh () {
    tdlib.ui().removeCallbacks(nggramTopicRefresh);
    tdlib.ui().postDelayed(nggramTopicRefresh, 1500); // every incoming message in the forum lands here: one fetch per burst
  }

  private void nggramLoadTopic () {
    if (!nggramInForumTopic()) {
      nggramForumTopic = null;
      return;
    }
    final long chatId = chat.id;
    final int forumTopicId = ((TdApi.MessageTopicForum) messageTopicId).forumTopicId;
    tdlib.send(new TdApi.GetForumTopic(chatId, forumTopicId), (topic, error) -> runOnUiThreadOptional(() -> {
      if (topic != null && nggramInForumTopic() && chat.id == chatId && ((TdApi.MessageTopicForum) messageTopicId).forumTopicId == forumTopicId) {
        boolean firstLoad = nggramForumTopic == null;
        nggramForumTopic = com.dpkydv.nggram.topics.NggramForums.normalizeUnread(tdlib, topic);
        com.dpkydv.nggram.topics.NggramTopicReadOutbox.set(tdlib, chatId, topic);
        com.dpkydv.nggram.topics.NggramTopicMute.onSettings(tdlib, chatId, topic); // NGgram: topic mute for notifications
        // NGgram, frame drops: the topic's state is known at once (the history loader reads it); what it changes on
        // screen (counters, read ticks, the draft in the message box) waits while the topic slides in
        final Runnable apply = () -> {
          if (nggramInForumTopic() && chat.id == chatId && ((TdApi.MessageTopicForum) messageTopicId).forumTopicId == forumTopicId) {
            nggramApplyTopicCounters(true);
            nggramApplyTopicReadOutbox();
            if (firstLoad && !Td.isEmpty(topic.draftMessage)) {
              // NGgram: opened without a cached topic (notification, link, tabs): the topic's draft was unknown when the input was filled.
              nggramApplyTopicDraft(topic.draftMessage);
            }
          }
        };
        if (manager != null) {
          manager.nggramRunAfterSlide(apply);
        } else {
          apply.run();
        }
      }
    }));
  }

  // NGgram: the topic's draft goes into the input only while the user hasn't typed and nothing was prefilled.
  private void nggramApplyTopicDraft (@Nullable TdApi.DraftMessage draftMessage) {
    if (nggramInForumTopic() && inputView != null && !inputView.textChangedSinceChatOpened() && Td.isEmpty(fillDraft)) {
      updateDraftMessage(chat.id, draftMessage);
    }
  }

  private static boolean nggramSameDraft (@Nullable TdApi.DraftMessage a, @Nullable TdApi.DraftMessage b) {
    if (Td.isEmpty(a) || Td.isEmpty(b)) {
      return Td.isEmpty(a) == Td.isEmpty(b);
    }
    return a.date == b.date;
  }

  @Override
  public void onForumTopicUpdated (TdApi.UpdateForumTopic update) {
    tdlib.ui().post(() -> {
      if (nggramInForumTopic() && update.chatId == chat.id && ((TdApi.MessageTopicForum) messageTopicId).forumTopicId == update.forumTopicId) {
        nggramApplyTopicReadOutbox(); // someone read the topic: two ticks
        TdApi.ForumTopic topic = nggramForumTopic;
        if (topic == null) {
          nggramScheduleTopicRefresh();
          return;
        }
        // NGgram: apply the update to the topic first; only a partial read needs the exact unread count from the server
        // (fetching the topic can emit this update again, and fetching after every read caused request storms).
        int mentions = com.dpkydv.nggram.ghost.NggramLocalRead.lowerMentions(tdlib, chat.id, update.forumTopicId, update.unreadMentionCount);
        boolean readChanged = topic.lastReadInboxMessageId != update.lastReadInboxMessageId;
        boolean countersChanged = topic.unreadMentionCount != mentions || topic.unreadReactionCount != update.unreadReactionCount;
        topic.isPinned = update.isPinned;
        topic.lastReadInboxMessageId = update.lastReadInboxMessageId;
        topic.lastReadOutboxMessageId = update.lastReadOutboxMessageId;
        topic.unreadMentionCount = mentions;
        topic.unreadReactionCount = update.unreadReactionCount;
        topic.notificationSettings = update.notificationSettings;
        // NGgram: the topic's draft changed elsewhere (another device, the topic list): show it while the input is untouched.
        boolean draftChanged = !nggramSameDraft(topic.draftMessage, update.draftMessage);
        topic.draftMessage = update.draftMessage;
        if (draftChanged) {
          nggramApplyTopicDraft(update.draftMessage);
        }
        boolean readFully = topic.lastMessage != null && topic.lastReadInboxMessageId >= topic.lastMessage.id;
        if (readFully && topic.unreadCount != 0) {
          topic.unreadCount = 0;
          countersChanged = true;
        }
        if (readChanged && !readFully) {
          nggramScheduleTopicRefresh();
        } else if (readChanged || countersChanged) {
          nggramApplyTopicCounters(true);
        }
      }
    });
  }

  // NGgram: members can't write in closed topics (admins with "Manage topics" and the topic creator can).
  private boolean nggramTopicClosedForMe;

  /**
   * NGgram, frame drops: runs {@code act} now, or once this chat has focus when it is sliding in right now (its screen is
   * a hardware layer then, see MessagesManager#isSlideRunning), in order with the chat's other held changes.
   */
  public void nggramAfterSlide (Runnable act) {
    if (manager != null) {
      manager.nggramRunAfterSlide(act);
    } else {
      act.run();
    }
  }

  private void nggramSetTopicInfo (TdApi.ForumTopicInfo info) {
    if (!nggramInForumTopic() || info.chatId != chat.id || info.forumTopicId != nggramCurrentTab()) {
      return; // info for a topic this screen no longer shows (it arrived after a tab switch, or for a reused screen)
    }
    if (previewMode == PREVIEW_MODE_NONE && headerCell != null) {
      nggramTopicIcon().set(tdlib, info); // also after the topic's icon was edited (the header isn't in the sliding layer: at once)
    }
    // NGgram, frame drops: the message box of a closed topic is in the screen's layer: it changes after the slide, in
    // order with the chat's other held changes
    nggramAfterSlide(() -> {
      if (!nggramInForumTopic() || info.chatId != chat.id || info.forumTopicId != nggramCurrentTab()) {
        return; // the screen moved on to another chat or topic meanwhile
      }
      boolean closedForMe = com.dpkydv.nggram.topics.NggramForums.isTopicClosedForMe(tdlib, chat, info);
      if (nggramTopicClosedForMe != closedForMe) {
        nggramTopicClosedForMe = closedForMe;
        updateBottomBar(true);
      }
    });
  }

  @Override
  public void onForumTopicInfoChanged (TdApi.ForumTopicInfo info) {
    runOnUiThreadOptional(() -> {
      if (chat != null && info.chatId == chat.id && messageThread == null &&
        messageTopicId instanceof TdApi.MessageTopicForum && ((TdApi.MessageTopicForum) messageTopicId).forumTopicId == info.forumTopicId) {
        if (headerCell != null && previewMode == PREVIEW_MODE_NONE) {
          headerCell.setTitle(com.dpkydv.nggram.topics.NggramForums.topicTitle(info));
        }
        nggramSetTopicInfo(info);
      }
    });
  }

  private boolean exitOnTransformFinish;

  @Override
  public void onChatHasScheduledMessagesChanged (long chatId, boolean hasScheduledMessages) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        if (scheduleButton != null && scheduleButton.setVisible(messageThread == null && tdlib.chatHasScheduled(chatId) && nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_SCHEDULED))) {
          commandButton.setTranslationX(nggramAttachShift(scheduleButton.isVisible() ? 0 : scheduleButton.getLayoutParams().width));
          attachButtons.updatePivot();
        }
        if (areScheduled && !hasScheduledMessages) {
          forceFastAnimationOnce();
          if (inTransformMode()) {
            exitOnTransformFinish = true;
          } else {
            navigateBack();
          }
        }
      }
    });
  }

  @Override
  public void onChatPermissionsChanged (long chatId, TdApi.ChatPermissions permissions) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateBottomBar(true);
      }
    });
  }

  @Override
  public void onChatReadInbox(final long chatId, final long lastReadInboxMessageId, final int unreadCount, boolean availabilityChanged) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
        if (unreadCount == 0 && messageThread == null && com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
          manager.nggramOnChatRead(); // NGgram: the "New messages" divider fades out
        }
      }
    });
  }

  @Override
  public void onChatUnreadMentionCount(final long chatId, final int unreadMentionCount, boolean availabilityChanged) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onChatUnreadReactionCount (long chatId, int unreadReactionCount, boolean availabilityChanged) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onUnreadSingleReactionUpdate (long chatId, @Nullable TdApi.UnreadReaction unreadReaction) {
    UI.execute(() -> {
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onChatReadOutbox (final long chatId, final long lastReadOutboxMessageId) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId && messageThread == null) {
        manager.updateChatReadOutbox(lastReadOutboxMessageId);
      }
    });
  }

  @Override
  public void onChatReplyMarkupChanged (final long chatId, final @Nullable TdApi.Message replyMarkupMessage) {
    tdlib.ui().post(() -> {
      if (getChatId() == chatId && botHelper != null) {
        botHelper.updateReplyMarkup(chatId, replyMarkupMessage);
      }
    });
  }

  @Override
  public void onChatDefaultDisableNotifications (long chatId, boolean defaultDisableNotifications) {
    tdlib.ui().post(() -> {
      if (Config.NEED_SILENT_BROADCAST && silentButton != null && getChatId() == chatId) {
        silentButton.setValue(defaultDisableNotifications);
        updateInputHint();
      }
    });
  }

  @Override
  public void onChatDraftMessageChanged (final long chatId, final @Nullable TdApi.DraftMessage draftMessage) {
    runOnUiThreadOptional(() -> {
      if (nggramInForumTopic() || nggramInChannelTopic()) {
        return; // NGgram: a chat-level draft ("All", another device) must not replace the open topic's input; topic drafts come with updateForumTopic.
      }
      if (getChatId() == chatId && inputView != null && !inputView.textChangedSinceChatOpened() && !isSecretChat() && messageThread == null) {
        // Applying server chat draft changes only if text wasn't changed while chat was open
        updateDraftMessage(chatId, draftMessage);
      }
    });
  }

  private void updateDraftMessage (long chatId, @Nullable TdApi.DraftMessage draftMessage) {
    if (isEditingMessage()) {
      return;
    }
    TdApi.InputMessageReplyTo replyTo = draftMessage != null ? draftMessage.replyTo : null;
    if (replyTo == null || replyTo.getConstructor() == TdApi.InputMessageReplyToStory.CONSTRUCTOR) {
      closeReply(false, true);
    } else {
      long replyChatId, replyMessageId;
      TdApi.InputTextQuote replyQuote;
      int replyChecklistTaskId;
      String replyPollOptionId;
      switch (replyTo.getConstructor()) {
        case TdApi.InputMessageReplyToMessage.CONSTRUCTOR: {
          TdApi.InputMessageReplyToMessage replyToMessage = (TdApi.InputMessageReplyToMessage) replyTo;
          replyChatId = getChatId();
          replyMessageId = replyToMessage.messageId;
          replyQuote = replyToMessage.quote;
          replyChecklistTaskId = replyToMessage.checklistTaskId;
          replyPollOptionId = replyToMessage.pollOptionId;
          break;
        }
        case TdApi.InputMessageReplyToExternalMessage.CONSTRUCTOR: {
          TdApi.InputMessageReplyToExternalMessage replyToExternalMessage = (TdApi.InputMessageReplyToExternalMessage) replyTo;
          replyChatId = replyToExternalMessage.chatId;
          replyMessageId = replyToExternalMessage.messageId;
          replyQuote = replyToExternalMessage.quote;
          replyChecklistTaskId = replyToExternalMessage.checklistTaskId;
          replyPollOptionId = replyToExternalMessage.pollOptionId;
          break;
        }
        case TdApi.InputMessageReplyToStory.CONSTRUCTOR: // Unreachable
        case TdApi.InputMessageReplyToEphemeralMessage.CONSTRUCTOR: // Unreachable
        default:
          Td.assertInputMessageReplyTo_a271ad89();
          throw Td.unsupported(replyTo);
      }
      tdlib.send(new TdApi.GetMessage(replyChatId, replyMessageId), (remoteMessage, error) -> tdlib.send(new TdApi.GetMessageProperties(replyChatId, replyMessageId), (properties, error1) -> {
        runOnUiThreadOptional(() -> {
          if (getChatId() == chatId && Td.equalsTo(getDraftMessage(), draftMessage) && remoteMessage != null && properties != null) {
            showReply(new MessageWithProperties(remoteMessage, properties), replyQuote, replyChecklistTaskId, replyPollOptionId, false, false);
          } else {
            closeReply(false, true);
          }
        });
      }));
    }
    inputView.setDraft(draftMessage != null ? draftMessage.content : null);
  }

  private TdApi.CanSendMessageToUserResult canSendMessageToUser;

  @UiThread
  private void checkCanSendMessagesToUser (boolean allowRemote) {
    if (chat != null && TD.isPrivateChat(chat.type) && !inPreviewMode && !isInForceTouchMode()) {
      TdApi.User user = tdlib.chatUser(chat);
      if (user != null && (user.restrictsNewChats || user.paidMessageStarCount > 0)) { // NGgram: also who charges Stars
        long userId = user.id;
        tdlib.send(new TdApi.CanSendMessageToUser(userId, true), (localCanSendMessageToUser, error) -> {
          if (localCanSendMessageToUser != null) {
            processCanSendMessagesToUser(userId, localCanSendMessageToUser);
          }
          if (allowRemote || error != null) {
            tdlib.send(new TdApi.CanSendMessageToUser(userId, false), (remoteCanSendMessageToUser, error1) -> {
              if (remoteCanSendMessageToUser != null) {
                processCanSendMessagesToUser(userId, remoteCanSendMessageToUser);
              }
            });
          }
        });
        return;
      }
    }
    processCanSendMessagesToUser(tdlib.chatUserId(chat), null);
  }

  private void processCanSendMessagesToUser (long userId, TdApi.CanSendMessageToUserResult result) {
    executeOnUiThreadOptional(() -> {
      if (getChatId() == ChatId.fromUserId(userId) && !Td.equalsTo(this.canSendMessageToUser, result)) {
        this.canSendMessageToUser = result;
        updateBottomBar(true);
        updateInputHint(); // NGgram: "Message for ⭐ N"
      }
    });
  }

  @Override
  public void onUserUpdated (TdApi.User user) {
    if (chat != null && user != null && headerCell != null && TD.getUserId(chat) == user.id) {
      runOnUiThreadOptional(() -> {
        headerCell.setEmojiStatus(user);
        checkCanSendMessagesToUser(false);
      });
    }
  }

  @Override
  public void onUserFullUpdated (final long userId, final TdApi.UserFullInfo userFull) {
    tdlib.ui().post(() -> {
      if (chat != null && TD.getUserId(chat) == userId) {
        updateBottomBar(true);
      }
    });
  }

  @Override
  public boolean needUserStatusUiUpdates () {
    return true;
  }

  @UiThread
  @Override
  public void onUserStatusChanged (long userId, TdApi.UserStatus status, boolean uiOnly) {
    if (chat != null && headerCell != null && TD.getUserId(chat) == userId) {
      headerCell.updateUserStatus(chat);
    }
  }

  /*@UiThread
  @Override
  public void onChatActionsChanged (long chatId, @Nullable ArrayList<int[]> actions) {
    if (chat != null && chat.id == chatId && headerCell != null) {
      headerCell.updateChatAction(chat, actions);
    }
  }*/

  @Override
  public void onSupergroupUpdated (final TdApi.Supergroup supergroup) {
    tdlib.ui().post(() -> {
      if (ChatId.toSupergroupId(getChatId()) == supergroup.id) {
        updateBottomBar(true);
      }
    });
  }

  @Override
  public void onSupergroupFullUpdated (final long supergroupId, final TdApi.SupergroupFullInfo newSupergroupFull) {
    tdlib.ui().post(() -> {
      if (ChatId.toSupergroupId(getHeaderChatId()) == supergroupId) {
        headerCell.updateUserStatus(chat);
      }
      if (ChatId.toSupergroupId(getChatId()) == supergroupId) {
        checkLinkedChat();
        if (messageSenderButton != null) {
          messageSenderButton.setInSlowMode(tdlib.inSlowMode(getChatId()));
        }
      }
    });
  }

  @Override
  public void onBasicGroupUpdated (final TdApi.BasicGroup basicGroup, boolean migratedToSupergroup) {
    tdlib.ui().post(() -> {
      if (ChatId.toBasicGroupId(getChatId()) == basicGroup.id) {
        if (migratedToSupergroup) {
          long newChatId = ChatId.fromSupergroupId(basicGroup.upgradedToSupergroupId);
          tdlib.chat(newChatId, newChat -> tdlib.uiExecute(() -> {
            if (newChat != null) {
              if (manager != null) {
                manager.destroy(this);
              }
              setArguments(new Arguments(tdlib, openedFromChatList, newChat, null, null, null));
            } else if (ChatId.toBasicGroupId(getChatId()) == basicGroup.id) {
              updateBottomBar(true);
            }
          }));
        } else {
          updateBottomBar(true);
        }
      }
    });
  }

  @Override
  public void onBasicGroupFullUpdated (final long basicGroupId, TdApi.BasicGroupFullInfo basicGroupFull) {
    tdlib.ui().post(() -> {
      if (chat != null && ChatId.toBasicGroupId(getHeaderChatId()) == basicGroupId) {
        headerCell.updateUserStatus(chat);
      }
    });
  }

  @Override
  public void onChatOnlineMemberCountChanged (long chatId, int onlineMemberCount) {
    tdlib.ui().post(() -> {
      if (chat != null && getHeaderChatId() == chatId) {
        headerCell.updateUserStatus(chat);
      }
    });
  }

  @Override
  public void onChatMessageTtlSettingChanged (long chatId, int messageAutoDeleteTime) {
    tdlib.ui().post(() -> {
      if (chat != null && chat.id == chatId) {
        tdlib.ui().updateTTLButton(R.id.menu_secretChat, headerView, chat, false);
      }
    });
  }

  @Override
  public void onSecretChatUpdated (final TdApi.SecretChat secretChat) {
    tdlib.ui().post(() -> {
      if (chat != null && TD.getSecretChatId(chat) == secretChat.id) {
        updateBottomBar(true);
        if (secretChat.state.getConstructor() == TdApi.SecretChatStateClosed.CONSTRUCTOR) {
          checkActionBar();
        }
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (TdApi.NotificationSettingsScope scope, TdApi.ScopeNotificationSettings settings) {
    tdlib.ui().post(() -> {
      if (Td.matchesScope(tdlib.chatType(getChatId()), scope)) {
        updateCounters(true);
      }
    });
  }

  @Override
  public void onNotificationSettingsChanged (long chatId, TdApi.ChatNotificationSettings settings) {
    tdlib.ui().post(() -> {
      if (getHeaderChatId() == chatId) {
        headerCell.setShowMute(TD.needMuteIcon(settings, tdlib.scopeNotificationSettings(chatId)));
      }
      if (getChatId() == chatId) {
        updateCounters(true);
      }
    });
  }

  // Raise to speak / listen utils

  private void registerRaiseListener () {
    if (canWriteMessages()) {
      // FIXME RaiseHelper.instance().register(this);
    }
  }

  private void unregisterRaiseListener () {
    // FIXME RaiseHelper.instance().unregister(this);
  }

  @Override
  public boolean enterRaiseMode () {
    final BaseActivity context = context();
    if (context.isPasscodeShowing()) {
      return false;
    }
    /*if (Player.instance().currentIsVoice()) {
      Player.instance().playIfRequested();
      return true;
    }*/
    ArrayList<TGAudio> audio = null; // collectAudios(true, true);
    if (audio != null && audio.size() != 0) {
      // Player.instance().playPause(audio.get(0), true);
      return true;
    }
    return context.getRecordAudioVideoController().enterRaiseRecordMode();
  }

  @Override
  public boolean leaveRaiseMode () {
    /*if (Player.instance().currentIsVoice()) {
      Player.instance().pauseIfPlaying();
    }*/
    context().getRecordAudioVideoController().leaveRaiseRecordMode();
    return true;
  }

  // Messages search

  private FrameLayoutFix searchControlsLayout;
  private @Nullable com.dpkydv.nggram.appearance.NggramM3Composer.RoleDrawable nggramSearchBackground; // NGgram
  private @Nullable com.dpkydv.nggram.appearance.NggramM3Composer.ContainedLoadingView nggramSearchLoading; // NGgram
  private RippleRevealView searchControlsReveal;
  private ImageView searchByButton;
  private ImageView searchJumpToDateButton;
  private TextView searchCounterView;
  private ProgressComponentView searchProgressView;
  private ImageView searchSetTypeFilterButton;
  private ImageView searchShowOnlyFoundButton;
  private AvatarView searchByAvatarView;

  private boolean canSetSearchFilteredMode () {
    return !isEventLog() && chat != null && (searchMessagesSender != null || searchMessagesFilterIndex != 0 || !StringUtils.isEmpty(getLastMessageSearchQuery()));
  }

  private boolean canSearchByUserId () {
    return !isEventLog() && chat != null && !tdlib.isDirectMessagesChat(chat.id) && (tdlib.isMultiChat(chat.id) || tdlib.isUserChat(chat.id));
  }

  private void checkSearchByVisible () {
    setSearchByVisible(canSearchByUserId());
  }

  private void checkSearchFilteredModeButton (boolean animated) {
    boolean isVisible = canSetSearchFilteredMode();
    if (searchShowOnlyFoundButton != null && searchCounterView != null && searchProgressView != null) {
      searchShowOnlyFoundButton.setVisibility(isVisible ? View.VISIBLE : View.GONE);
      searchCounterView.setTranslationX(isVisible ? 0 : Screen.dp(42.5f));
      searchProgressView.setTranslationX(isVisible ? 0 : Screen.dp(42.5f));
      if (nggramSearchLoading != null) {
        nggramSearchLoading.setTranslationX(searchProgressView.getTranslationX()); // NGgram
      }
    }
    if (!isVisible) {
      onSetSearchFilteredShowMode(false);
    }
  }

  private void setSearchByVisible (boolean isVisible) {
    searchByButton.setVisibility(isVisible ? View.VISIBLE : View.GONE);
    searchSetTypeFilterButton.setTranslationX(isVisible ? 0 : Screen.dp(-42.5f));
  }

  private TdApi.Function<?> jumpToDateRequest;

  private void cancelJumpToDate () {
    jumpToDateRequest = null;
  }

  private void jumpToDate () {
    TGMessage msg = manager.findBottomMessage();

    long currentTime = msg != null ? msg.getDate() * 1000l : System.currentTimeMillis();
    Calendar c = Calendar.getInstance();

    c.set(Calendar.YEAR, 2013);
    c.set(Calendar.MONTH, Calendar.AUGUST);
    c.set(Calendar.DAY_OF_MONTH, 14);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    long sourceMinDate = c.getTimeInMillis();

    long minDate = manager.getMinimumDate();
    long maxDate = System.currentTimeMillis(); // manager.getMaximumDate();

    if (minDate == -1) {
      minDate = sourceMinDate;
    } else {
      minDate *= 1000l;
    }

    /*if (maxDate == -1) {
      maxDate = System.currentTimeMillis();
    } else {
      maxDate *= 1000l;
    }*/


    c.setTimeInMillis(Math.max(minDate, Math.min(maxDate, currentTime)));

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram M3E: the Compose material3 date picker (Beginning, Cancel, Go) instead of the platform dialog
      final long nggramMinDate = Math.min(minDate, maxDate);
      boolean shown = com.dpkydv.nggram.compose.NggramR5ChatPickers.showDatePicker(context(), c.getTimeInMillis(), nggramMinDate, maxDate, (year1, month, dayOfMonth1) -> {
        Calendar c1 = Calendar.getInstance();
        c1.set(Calendar.YEAR, year1);
        c1.set(Calendar.MONTH, month);
        c1.set(Calendar.DAY_OF_MONTH, dayOfMonth1);
        c1.set(Calendar.HOUR_OF_DAY, 0);
        c1.set(Calendar.MINUTE, 0);
        c1.set(Calendar.SECOND, 0);
        c1.set(Calendar.MILLISECOND, 0);
        jumpToDate((int) (c1.getTimeInMillis() / 1000l));
      }, () -> jumpToDate(0));
      if (shown) {
        return;
      }
    }

    int year = c.get(Calendar.YEAR);
    int monthOfYear = c.get(Calendar.MONTH);
    int dayOfMonth = c.get(Calendar.DAY_OF_MONTH);
    final DatePickerDialog datePickerDialog = new DatePickerDialog(context(), Theme.dialogTheme(), (view, year1, month, dayOfMonth1) -> {
      Calendar c1 = Calendar.getInstance();
      c1.set(Calendar.YEAR, year1);
      c1.set(Calendar.MONTH, month);
      c1.set(Calendar.DAY_OF_MONTH, dayOfMonth1);
      c1.set(Calendar.HOUR_OF_DAY, 0);
      c1.set(Calendar.MINUTE, 0);
      c1.set(Calendar.SECOND, 0);
      c1.set(Calendar.MILLISECOND, 0);
      jumpToDate((int) (c1.getTimeInMillis() / 1000l));
    }, year, monthOfYear, dayOfMonth);
    datePickerDialog.setButton(DialogInterface.BUTTON_NEUTRAL, Lang.getString(R.string.Beginning), (dialog, which) -> jumpToDate(0));

    datePickerDialog.getDatePicker().setMaxDate(maxDate);
    try {
      datePickerDialog.getDatePicker().setMinDate(minDate);
    } catch (Throwable ignored) {
      if (minDate != sourceMinDate) {
        try { datePickerDialog.getDatePicker().setMinDate(sourceMinDate); } catch (Throwable ignored1) { }
      }
    }

    ViewSupport.showDatePicker(datePickerDialog);
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (needTabs()) {
      if (pagerContentView != null) {
        pagerContentView.checkRtl();
      }
    }
    if (inputView != null) {
      inputView.checkRtl();
    }
    Views.setScrollBarPosition(messagesView);
    if (wallpapersList != null) {
      ((LinearLayoutManager) wallpapersList.getLayoutManager()).setReverseLayout(Lang.rtl());
      wallpapersList.invalidateItemDecorations();
      ((WallpaperAdapter) wallpapersList.getAdapter()).centerWallpapers(false);
    }
  }

  @Override
  public void onTimeFormatChanged () {
    if (chat == null) {
      return;
    }
    manager.updateDateSeparators();
    manager.updateTimeFormat();
    if (headerCell != null) {
      headerCell.setChat(tdlib, chat, messageThread);
      if (nggramInChannelTopic()) {
        nggramBindTopicHeader(); // NGgram: the person, not the channel
      }
      if (messageThread != null) {
        updateMessageThreadSubtitle();
      }
    }
  }

  @Override
  public void handleLanguagePackEvent (int event, int arg1) {
    if (emojiLayout != null) {
      emojiLayout.onLanguagePackEvent(event, arg1);
    }
    if (isFocused() && !inPreviewMode()) {
      manager.rebuildLayouts();
      if (headerCell != null) {
        headerCell.setChat(tdlib, chat, messageThread);
        nggramBindTopicHeader();
        if (messageThread != null) {
          updateMessageThreadSubtitle();
        }
      }
    }
  }

  public void jumpToBeginningOfTheDay (int date) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis((long) date * 1000l);
    c.set(Calendar.HOUR_OF_DAY, 0);
    c.set(Calendar.MINUTE, 0);
    c.set(Calendar.SECOND, 0);
    c.set(Calendar.MILLISECOND, 0);
    jumpToDate((int) (c.getTimeInMillis() / 1000l));
  }

  public void jumpToDate (int date) {
    final boolean inSearchMode = canSetSearchFilteredMode();
    if (date == 0) {
      MessageId messageId = new MessageId(getChatId(), MessageId.MIN_VALID_ID);
      jumpToDateRequest = null;
      setSearchInProgress(false, true);
      if (inSearchMode) {
        manager.searchMoveToMessage(messageId);
        return;
      }
      manager.highlightMessage(messageId, MessagesManager.HIGHLIGHT_MODE_NORMAL, null, true);
      return;
    }
    final TdApi.Function<?> request = nggramInChannelTopic() ? // NGgram: this person's message, not anybody's
      new TdApi.GetDirectMessagesChatTopicMessageByDate(getChatId(), ((TdApi.MessageTopicDirectMessages) messageTopicId).directMessagesChatTopicId, date) :
      new TdApi.GetChatMessageByDate(getChatId(), date);
    jumpToDateRequest = request;
    setSearchInProgress(true, true);
    tdlib.client().send(request, object -> {
      final MessageId messageId;
      final TdApi.Message message;
      if (object.getConstructor() == TdApi.Message.CONSTRUCTOR) {
        message = (TdApi.Message) object;
        messageId = new MessageId(message.chatId, message.id);
      } else {
        message = null;
        messageId = new MessageId(getChatId(), MessageId.MIN_VALID_ID);
      }
      tdlib.ui().post(() -> {
        if (jumpToDateRequest == request) {
          jumpToDateRequest = null;
          setSearchInProgress(false, true);
          if (inSearchMode) {
            manager.searchMoveToMessage(messageId);
            return;
          }
          manager.highlightMessage(messageId, messageId.isHistoryStart() ? MessagesManager.HIGHLIGHT_MODE_NORMAL : MessagesManager.HIGHLIGHT_MODE_NORMAL_NEXT, null, true);
        }
      });
    });
  }

  private void initSearchControls () {
    if (searchControlsLayout != null) {
      return;
    }

    final View.OnClickListener onClickListener = v -> {
      final int viewId = v.getId();
      if (viewId == R.id.btn_search_setTypeFilter) {
        showSearchTypeOptions();
      } else if (viewId == R.id.btn_search_by) {
        showSearchByUserView(true, true);
      } else if (viewId == R.id.btn_search_counter) {
        // TODO open search by text
      } else if (viewId == R.id.btn_search_jump) {
        jumpToDate();
      } else if (viewId == R.id.btn_search_onlyResult) {
        toggleSearchFilteredShowMode();
      }
    };

    Context context = context();

    RelativeLayout.LayoutParams rp;
    FrameLayoutFix.LayoutParams fp;

    rp = new RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    rp.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
    rp.addRule(RelativeLayout.ALIGN_BOTTOM, R.id.msg_bottom);

    searchControlsLayout = new FrameLayoutFix(context) {
      @Override
      public boolean onInterceptTouchEvent (MotionEvent ev) {
        return getSearchTransformFactor() == 0f || super.onInterceptTouchEvent(ev);
      }

      @Override
      public boolean onTouchEvent (MotionEvent event) {
        return getSearchTransformFactor() > 0f;
      }

      /*@Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(heightMeasureSpec), MeasureSpec.EXACTLY));
      }*/
    };
    searchControlsLayout.setMinimumHeight(Screen.dp(49f));
    searchControlsLayout.setLayoutParams(rp);
    nggramSetStartInset(searchControlsLayout, nggramRailInset()); // NGgram: beside the side tabs' column

    searchControlsReveal = new RippleRevealView(context);
    searchControlsReveal.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    searchControlsLayout.addView(searchControlsReveal);
    Views.setPaddingBottom(searchControlsReveal, nggramBarInset());
    addThemeInvalidateListener(searchControlsReveal);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
    fp.leftMargin = Screen.dp(42.5f);
    searchByButton = Views.newImageButton(context, R.drawable.baseline_person_24, ColorId.icon, this);
    searchByButton.setId(R.id.btn_search_by);
    searchByButton.setOnClickListener(onClickListener);
    searchByButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchByButton);

    searchByAvatarView = new AvatarView(context);
    searchByAvatarView.setId(R.id.btn_search_by);
    searchByAvatarView.setOnClickListener(onClickListener);
    searchByAvatarView.setLayoutParams(fp);
    searchByAvatarView.setPadding(Screen.dp(16), Screen.dp(14.5f), Screen.dp(16), Screen.dp(14.5f));
    searchControlsLayout.addView(searchByAvatarView);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
    searchJumpToDateButton = Views.newImageButton(context, R.drawable.baseline_date_range_24, ColorId.icon, this);
    searchJumpToDateButton.setId(R.id.btn_search_jump);
    searchJumpToDateButton.setOnClickListener(onClickListener);
    searchJumpToDateButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchJumpToDateButton);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.LEFT | Gravity.CENTER_VERTICAL);
    fp.leftMargin = Screen.dp(42.5f * 2);
    searchSetTypeFilterButton = Views.newImageButton(context, R.drawable.baseline_filter_variant_remove_24, ColorId.icon, this);
    searchSetTypeFilterButton.setId(R.id.btn_search_setTypeFilter);
    searchSetTypeFilterButton.setOnClickListener(onClickListener);
    searchSetTypeFilterButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchSetTypeFilterButton);

    fp = FrameLayoutFix.newParams(Screen.dp(52f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    searchShowOnlyFoundButton = Views.newImageButton(context, R.drawable.baseline_text_search_variant_24, ColorId.icon, this);
    searchShowOnlyFoundButton.setId(R.id.btn_search_onlyResult);
    searchShowOnlyFoundButton.setOnClickListener(onClickListener);
    searchShowOnlyFoundButton.setPadding(0, 0, Screen.dp(12f), 0);
    searchShowOnlyFoundButton.setLayoutParams(fp);
    searchControlsLayout.addView(searchShowOnlyFoundButton);

    final int padding = Screen.dp(22f);
    fp = FrameLayoutFix.newParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    fp.rightMargin = Screen.dp(60);
    fp.leftMargin = Screen.dp(5f) + padding;
    searchCounterView = new NoScrollTextView(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        setPivotX(getMeasuredWidth() - padding);
        setPivotY(getMeasuredHeight() / 2);
      }
    };
    searchCounterView.setId(R.id.btn_search_counter);
    // TODO searchCounterView.setOnClickListener(onClickListener);
    searchCounterView.setSingleLine(true);
    searchCounterView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    searchCounterView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
    searchCounterView.setTypeface(Fonts.getRobotoMedium());
    searchCounterView.setTextColor(Theme.textAccentColor());
    addThemeTextAccentColorListener(searchCounterView);
    searchCounterView.setLayoutParams(fp);
    searchControlsLayout.addView(searchCounterView);

    fp = FrameLayoutFix.newParams(Screen.dp(49f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
    fp.rightMargin = Screen.dp(60);
    searchProgressView = new ProgressComponentView(context);
    searchProgressView.initCustom(4.5f, 0f, 10f);
    searchProgressView.setLayoutParams(fp);
    searchProgressView.forceFactor(1f);
    searchControlsLayout.addView(searchProgressView);
    addThemeInvalidateListener(searchProgressView);

    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      // NGgram: Material 3 Expressive in-chat search bar: a surfaceContainer bar that fades in over the composer (no
      // ripple reveal), standard icon buttons, the "x of y" counter in labelLarge and the contained loading indicator.
      nggramSearchBackground = new com.dpkydv.nggram.appearance.NggramM3Composer.RoleDrawable(com.dpkydv.nggram.appearance.NggramExpressive.SURFACE_CONTAINER);
      nggramSearchBackground.setFactor(0f);
      searchControlsLayout.setBackground(nggramSearchBackground);
      addThemeInvalidateListener(searchControlsLayout);
      searchControlsReveal.setVisibility(View.GONE);
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(searchByButton);
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(searchJumpToDateButton);
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(searchSetTypeFilterButton);
      // The results-only toggle and the chosen sender's avatar press like the others. The toggle's icon sat 12dp off its
      // centre (its end padding): the padding becomes a 6dp end margin, so the icon and its 40dp state layer share their
      // centre, 32dp from the end as before
      searchShowOnlyFoundButton.setPadding(0, 0, 0, 0);
      ((FrameLayoutFix.LayoutParams) searchShowOnlyFoundButton.getLayoutParams()).rightMargin = Screen.dp(6f);
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(searchShowOnlyFoundButton);
      com.dpkydv.nggram.appearance.NggramAppMotion.iconButton(searchByAvatarView);
      com.dpkydv.nggram.appearance.NggramExpressive.applyText(searchCounterView, com.dpkydv.nggram.appearance.NggramExpressive.TS_LABEL_L, false);
      FrameLayoutFix.LayoutParams loadingParams = FrameLayoutFix.newParams(Screen.dp(49f), Screen.dp(49f), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
      loadingParams.rightMargin = Screen.dp(60);
      nggramSearchLoading = new com.dpkydv.nggram.appearance.NggramM3Composer.ContainedLoadingView(context, com.dpkydv.nggram.appearance.NggramExpressiveC.ICON_BUTTON_BOX);
      nggramSearchLoading.setLayoutParams(loadingParams);
      nggramSearchLoading.setAlpha(0f);
      searchControlsLayout.addView(nggramSearchLoading);
      searchProgressView.setVisibility(View.GONE);
    }

    setSearchInProgress(0f);
    setSearchControlsFactor(0f);
    updateSearchControlsInset();
  }

  private boolean searchControlsForChannel;

  private void resetSearchControls () {
    resetSearchControls(false);
  }

  private void resetSearchControls (boolean animated) {
    lastMessageSearchQuery = "";
    lastMembersSearchQuery = "";
    onSetSearchTypeFilter(0);
    onSetSearchMessagesSenderId(null);
    onSetSearchFilteredShowMode(false);
    showSearchByUserView(false, animated);
    if (searchControlsLayout != null) {
      searchCounterView.setText("");
      setSearchInProgress(false, animated);
      checkSearchByVisible();
      checkSearchFilteredModeButton(animated);
      setSearchControlsFactor(0f);
      updateSearchNavigation();

      boolean isChannel = tdlib.isChannelChat(chat);
      if (searchControlsForChannel != isChannel) {
        searchControlsForChannel = isChannel;

        RelativeLayout.LayoutParams rp = (RelativeLayout.LayoutParams) searchControlsLayout.getLayoutParams();
        if (isChannel) {
          rp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
          rp.addRule(RelativeLayout.ALIGN_BOTTOM, 0);
          rp.addRule(RelativeLayout.ALIGN_TOP, 0);
          rp.height = Screen.dp(48f) + nggramBarInset();
        } else {
          rp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM, 0);
          rp.addRule(RelativeLayout.ALIGN_BOTTOM, R.id.msg_bottom);
          rp.addRule(RelativeLayout.ALIGN_TOP, R.id.msg_bottom);
          rp.height = ViewGroup.LayoutParams.MATCH_PARENT;
        }

        searchControlsLayout.setLayoutParams(rp);
      }
    }
    if (goToPrevFoundMessageButtonBadge != null && goToNextFoundMessageButtonBadge != null) {
      goToNextFoundMessageButtonBadge.setEnabled(false, animated);
      goToPrevFoundMessageButtonBadge.setEnabled(false, animated);
      goToNextFoundMessageButtonBadge.setInProgress(false);
      goToPrevFoundMessageButtonBadge.setInProgress(false);
    }
    searchNavigationButtonVisibleAnimator.setValue(false, animated);
  }

  private boolean searchInProgress;
  private FactorAnimator searchProgressAnimator;
  private static final int ANIMATOR_SEARCH_PROGRESS = 11;

  private boolean setSearchInProgress (boolean inProgress, boolean animated) {
    if (this.searchInProgress != inProgress || !animated) {
      boolean oldValue = this.searchInProgress;
      this.searchInProgress = inProgress;
      final float toFactor = inProgress ? 1f : 0f;
      if (animated) {
        if (searchProgressAnimator == null) {
          searchProgressAnimator = new FactorAnimator(ANIMATOR_SEARCH_PROGRESS, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 90l, this.searchInProgressFactor);
        }
        searchProgressAnimator.animateTo(toFactor);
      } else {
        if (searchProgressAnimator != null) {
          searchProgressAnimator.forceFactor(toFactor);
        }
        setSearchInProgress(toFactor);
      }
      return oldValue != inProgress;
    }
    return false;
  }

  private float searchInProgressFactor = -1f;

  private void setSearchInProgress (float factor) {
    if (this.searchInProgressFactor != factor) {
      this.searchInProgressFactor = factor;
      updateSearchNavigation();
    }
  }

  private void updateSearchNavigation () {
    if (searchControlsLayout != null) {
      float maxAlpha = searchControlsFactor;

      float counterAlpha = maxAlpha * (1f - searchInProgressFactor);
      float counterScale = .6f + .4f * (1f - searchInProgressFactor);
      float progressAlpha = maxAlpha * searchInProgressFactor;
      float progressScale = .6f + .4f * searchInProgressFactor;

      searchCounterView.setAlpha(counterAlpha);
      searchCounterView.setScaleX(counterScale);
      searchCounterView.setScaleY(counterScale);

      searchProgressView.setAlpha(progressAlpha);
      searchProgressView.setScaleX(progressScale);
      searchProgressView.setScaleY(progressScale);
      if (nggramSearchLoading != null) {
        nggramSearchLoading.setTranslationX(searchProgressView.getTranslationX());
        nggramSearchLoading.setShown(progressAlpha, progressScale);
      }
    }
  }

  private float searchControlsFactor = -1f;

  private void setSearchControlsFactor (float factor) {
    setBadgesButtonsTranslationX(factor, searchNavigationButtonVisibleAnimator.getFloatValue());
    updateBottomBarStyle();
    if (this.searchControlsLayout != null) {
      if (searchControlsFactor != factor) {
        searchControlsFactor = factor;
        searchJumpToDateButton.setAlpha(factor);
        searchByButton.setAlpha(factor);
        searchShowOnlyFoundButton.setAlpha(factor);
        searchByAvatarView.setAlpha(factor);
        searchSetTypeFilterButton.setAlpha(factor);
        updateSearchNavigation();
      }
      boolean translate = needSearchControlsTranslate();
      searchControlsReveal.setRevealFactor(translate ? 1f : factor);
      if (nggramSearchBackground != null) {
        nggramSearchBackground.setFactor(translate ? 1f : factor); // NGgram: the M3E bar fades in instead
      }
      searchControlsLayout.setTranslationY(translate ? (Screen.dp(49f) + nggramBarInset()) * (1f - factor) : nggramImeOffset);
      if (translate) {
        checkScrollButtonOffsets();
      }
    }
  }

  private boolean needSearchControlsTranslate () {
    return tdlib.isChannelChat(chat) && !canWriteMessages();
  }

  private float getSearchControlsOffset () {
    if (!needSearchControlsTranslate() || searchControlsFactor == -1f) {
      return 0f;
    }
    // NGgram: up to the search bar's own top. getButtonsOffset counts the room under it already while there is no message
    // box: added twice, the next / previous result buttons floated that much too high
    final int counted = bottomWrap.getVisibility() == View.VISIBLE ? 0 : nggramBarInsetWithoutIme();
    return (Screen.dp(49f) + nggramBarInset() - counted) * searchControlsFactor;
  }

  @Override
  protected int getSearchMenuId () {
    return R.id.menu_clear;
  }

  @Override
  protected boolean useGraySearchHeader () {
    return true;
  }

  private static final float DISABLED_BUTTON_ALPHA = .6f;

  @Override
  protected void applySearchTransformFactor (float factor, boolean isOpening) {
    super.applySearchTransformFactor(factor, isOpening);
    topBar.setGlobalVisibility(1f - factor, false);
    updateReplyView();
    setSearchControlsFactor(factor);
    nggramInvalidateAppBarColor(); // NGgram: the corners and the backing follow the app bar into the search bar's colour
    // checkBottomOffsetFactor();
  }

  @Override
  protected void onEnterSearchMode () {
    super.onEnterSearchMode();
    checkAttachedFiles(true);
    nggramPostQuickResultRefresh(); // NGgram
    manager.onPrepareToSearch();
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.prepare();
    }
  }

  @Override
  protected void onLeaveSearchMode () {
    if (nggramSavedTag != null) { // NGgram: leaving the search shows all of Saved Messages again
      nggramSavedTag = null;
      if (nggramSavedTags != null) {
        nggramSavedTags.setSelected(null);
      }
      nggramLoadSavedTags(); // counts may have changed
    }
    if (searchFromUserMessageId != null) {
      manager.setHighlightMessageId(searchFromUserMessageId, MessagesManager.HIGHLIGHT_MODE_WITHOUT_HIGHLIGHT);
    }
    onSetSearchFilteredShowMode(false);
    manager.onDestroySearch();
    manager.getAdapter().checkAllMessages();
    searchMedia(null);
  }

  @Override
  protected int getHeaderColorId () {
    if (previewSearchSender != null) {
      return ColorId.filling;
    }
    return super.getHeaderColorId();
  }

  @Override
  protected void onAfterLeaveSearchMode () {
    super.onAfterLeaveSearchMode();
    checkAttachedFiles(true);
    nggramPostQuickResultRefresh(); // NGgram
    resetSearchControls(true);
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.dismiss();
    }
    com.dpkydv.nggram.chats.NggramUndoSend.retryPending(this); // NGgram: Undo send, files that couldn't go back during search
  }

  private void moveSearchSelection (boolean next) {
    manager.moveToNextResult(next);
  }

  // Search counter

  private boolean showingSearchIndex;
  private int lastSearchIndex = -1, lastSearchTotalCount = -1;

  public void onChatSearchStarted () {
    if (setSearchInProgress(true, true)) {
      lastSearchIndex = lastSearchTotalCount = -1;
    }
  }

  public void onChatSearchAwaitNext (boolean next) {
    goToNextFoundMessageButtonBadge.setInProgress(next);
    goToPrevFoundMessageButtonBadge.setInProgress(!next);
  }

  public void onChatSearchFinished (String counter, int index, int totalCount) {
    lastSearchIndex = index;
    lastSearchTotalCount = totalCount;
    searchCounterView.setText(counter);
    setSearchInProgress(false, true);
    updateSearchNavigation();
    goToNextFoundMessageButtonBadge.setEnabled(manager.canSearchNext(), true);
    goToPrevFoundMessageButtonBadge.setEnabled(manager.canSearchPrev(), true);
    goToNextFoundMessageButtonBadge.setInProgress(false);
    goToPrevFoundMessageButtonBadge.setInProgress(false);
    searchNavigationButtonVisibleAnimator.setValue((index < totalCount) || (index > 0), true);
    manager.getAdapter().checkAllMessages();
  }

  private String lastMediaSearchQuery;

  private void iterateMediaTabs (RunnableData<SharedBaseController<?>> callback) {
    if (pagerContentAdapter != null) {
      final int size = pagerContentAdapter.cachedItems.size();
      for (int i = 0; i < size; i++) {
        SharedBaseController<?> c = pagerContentAdapter.cachedItems.valueAt(i);
        if (c != null) {
          callback.runWithData(c);
        }
      }
    }
  }

  private void searchMedia (String query) {
    if (pagerContentAdapter != null && !StringUtils.equalsOrBothEmpty(lastMediaSearchQuery, query)) {
      lastMediaSearchQuery = query;
      iterateMediaTabs(c ->
        c.search(query)
      );
    }
  }

  private void clearChatSearchInput () {
    clearSearchInput();
    // TODO clear input on first tap, clear "From: " on second tap
  }

  private boolean triggerOneShot;

  @Override
  protected boolean allowLeavingSearchMode () {
    return triggerOneShot;
  }

  @Override
  protected void modifySearchHeaderView (HeaderEditText headerEditText) {
    headerEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    int padding = Screen.dp(112f);
    if (Lang.rtl()) {
      headerEditText.setPadding(padding, headerEditText.getPaddingTop(), headerEditText.getPaddingRight(), headerEditText.getPaddingBottom());
    } else {
      headerEditText.setPadding(headerEditText.getPaddingLeft(), headerEditText.getPaddingTop(), padding, headerEditText.getPaddingBottom());
    }
  }

  // Locale change


  /*TODO LANG
  @Override
  public void onLocaleChange () {
    super.onLocaleChange();
    if (chat != null) {
      if (headerCell != null) {
        headerCell.setChat(tdlib, chat);
      }
    }
    if (manager != null) {
      MessagesAdapter adapter = manager.getAdapter();
      if (adapter != null && adapter.updateLocale()) {
        messagesView.invalidateAll();
      }
    }
  }*/

  // Force preview

  @Override
  public void onPrepareForceTouchContext (ForceTouchView.ForceTouchContext context) {
    ThreadInfo messageThread = getMessageThread();
    long boundChatId = messageThread != null ? messageThread.getContextChatId() : getChatId();
    context.setIsMatchParent(true);
    context.setBoundChatId(boundChatId, messageThread);
    context.setAllowFullscreen(true);
    context.setAnimationType(ForceTouchView.ForceTouchContext.ANIMATION_TYPE_EXPAND_VERTICALLY);
  }

  public static boolean maximizeFrom (final Tdlib tdlib, final Context context, final FactorAnimator target, final float animateToWhenReady, final MessagesController controller, final RunnableData<MessagesController> modifier) {
    MessagesController c = new MessagesController(context, tdlib);
    c.setArguments(controller.getArgumentsStrict());
    c.forceFastAnimationOnce();
    if (modifier != null) {
      modifier.runWithData(c);
    }
    c.postOnAnimationReady(() -> target.animateTo(animateToWhenReady));
    UI.getContext(context).navigation().navigateTo(c);
    return true;
  }




  public @Nullable TdApi.MessageSender getChatMessageSender () {
    return chat.messageSenderId;
  }

  public boolean canSelectSender () {
    return chat != null && chat.messageSenderId != null;
  }

  public boolean isCameraButtonVisibleOnAttachPanel () {
    // NGgram: a camera button the user hid moves into the gallery, as when the sender button takes its place.
    return !canSelectSender() && nggramInputButtonShown(com.dpkydv.nggram.NggramSettings.INPUT_BUTTON_CAMERA);
  }

  public HapticMenuHelper.MenuItem createHapticSenderItem (int id, TdApi.MessageSender sender, boolean useUsername, boolean isLocked) {
    String title = useUsername ? tdlib.senderName(sender) : Lang.getString(R.string.SendAs);
    if (tdlib.isSelfSender(sender)) {
      return new HapticMenuHelper.MenuItem(id, title, Lang.getString(R.string.YourAccount), R.drawable.dot_baseline_acc_personal_24, tdlib, sender, false);
    } else if (!tdlib.isChannel(sender)) {
      return new HapticMenuHelper.MenuItem(id, title, Lang.getString(R.string.AnonymousAdmin), R.drawable.dot_baseline_acc_anon_24, tdlib, sender, false);
    } else {
      String username = tdlib.chatUsername(Td.getSenderId(sender));
      String subtitle = useUsername && !StringUtils.isEmpty(username) ? ("@" + username) : tdlib.getMessageSenderTitle(sender);
      return new HapticMenuHelper.MenuItem(id, title, subtitle, 0, tdlib, sender, isLocked);
    }
  }

  // Call methods

  public static void getChatAvailableMessagesSenders (Tdlib tdlib, long chatId, @NonNull RunnableData<TdApi.ChatMessageSenders> callback) {
    tdlib.send(new TdApi.GetChatAvailableMessageSenders(chatId), (result, error) -> UI.post(() -> {
      if (error != null) {
        UI.showError(error);
      } else {
        callback.runWithData(result);
      }
    }));
  }

  public static void setNewMessageSender (Tdlib tdlib, long chatId, TdApi.ChatMessageSender sender, @Nullable Runnable after) {
    com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, chatId); // NGgram: waiting messages keep the sender they were written as
    tdlib.send(new TdApi.SetChatMessageSender(chatId, sender.sender), tdlib.typedOkHandler(after));
  }

  private void setNewMessageSender (TdApi.ChatMessageSender sender) {
    com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, getChatId()); // NGgram: waiting messages keep the sender they were written as
    tdlib.send(new TdApi.SetChatMessageSender(getChatId(), sender.sender), tdlib.typedOkHandler());
  }

  private void setNewMessageSender (TdApi.MessageSender sender) {
    com.dpkydv.nggram.chats.NggramUndoSend.flushBefore(tdlib, getChatId()); // NGgram: waiting messages keep the sender they were written as
    tdlib.send(new TdApi.SetChatMessageSender(getChatId(), sender), tdlib.typedOkHandler());
  }

  private void getChatAvailableMessagesSenders (Runnable after) {
    getChatAvailableMessagesSenders(tdlib, getChatId(), result -> {
      onUpdateChatAvailableMessagesSenders(result.senders);
      if (after != null) {
        tdlib.ui().post(after);
      }
    });
  }


  // Interface

  private void updateSelectMessageSenderInterface (boolean animated) {
    boolean cameraVisible = isCameraButtonVisibleOnAttachPanel();
    boolean canSetSender = canSelectSender();
    if (cameraButton != null) {
      cameraButton.setVisibility(cameraVisible ? View.VISIBLE : View.GONE);  //.setVisible(cameraVisible);
    }

    messageSenderButton.setVisibility((canSetSender && attachButtons.getVisibility() == View.VISIBLE) ? View.VISIBLE : View.GONE);
    if (canSetSender) {
      messageSenderButton.update(getChatMessageSender(), animated);
    }
  }


  private CancellableRunnable clearCurrentNonAnonymousActionHash;
  private long currentNonAnonymousActionHash;


  public boolean callNonAnonymousProtection (long hash, TGMessage message, @NonNull TooltipOverlayView.LocationProvider locationProvider) {
    return callNonAnonymousProtection(hash, message.findCurrentView(), locationProvider);
  }

  public boolean callNonAnonymousProtection (long hash, View view, @NonNull TooltipOverlayView.LocationProvider locationProvider) {
    return callNonAnonymousProtection(hash, context.tooltipManager().builder(view).locate(locationProvider));
  }

  public boolean callNonAnonymousProtection (long hash, @Nullable TooltipOverlayView.TooltipBuilder tooltipBuilder) {
    if (chat == null || tdlib.isSelfSender(chat.messageSenderId) || (chat.messageSenderId == null && !tdlib.isAnonymousAdmin(chat.id))) {
      return true;
    }

    if (currentNonAnonymousActionHash == hash) {
      currentNonAnonymousActionHash = 0;
      if (clearCurrentNonAnonymousActionHash != null) {
        clearCurrentNonAnonymousActionHash.cancel();
        clearCurrentNonAnonymousActionHash = null;
      }
      return true;
    }

    if (clearCurrentNonAnonymousActionHash != null) {
      clearCurrentNonAnonymousActionHash.cancel();
      clearCurrentNonAnonymousActionHash = null;
    }

    currentNonAnonymousActionHash = hash;
    clearCurrentNonAnonymousActionHash = new CancellableRunnable() {
      @Override
      public void act () {
        currentNonAnonymousActionHash = 0;
        clearCurrentNonAnonymousActionHash = null;
      }
    };

    tdlib.ui().postDelayed(clearCurrentNonAnonymousActionHash, 10000);

    if (tooltipBuilder != null) {
      tooltipBuilder
        .show(tdlib, Lang.getString(R.string.AnonWarning))
        .hideDelayed(2000, TimeUnit.MILLISECONDS);
    } else {
      UI.showToast(Lang.getString(R.string.AnonWarning), Toast.LENGTH_LONG);
    }

    return false;
  }





  // Updates

  private TdApi.ChatMessageSender[] chatAvailableSenders;
  private void onUpdateChatAvailableMessagesSenders (TdApi.ChatMessageSender[] senders) {
    tdlib.ui().post(() -> {
      this.chatAvailableSenders = senders;
    });
  }



  //

  private void openSetSenderPopup () {
    getChatAvailableMessagesSenders(() -> {
      final SetSenderController c = new SetSenderController(context, tdlib);
      c.setArguments(new SetSenderController.Args(chat, chatAvailableSenders, chat.messageSenderId));
      c.setDelegate(this::setNewMessageSender);
      c.show();
      hideCursorsForInputView();
    });
  }



  //

  private final HapticMenuHelper.Provider hapticSendAsMenuProvider = new HapticMenuHelper.Provider() {
    @Override
    public List<HapticMenuHelper.MenuItem> onCreateHapticMenu (View view) {
      if (chatAvailableSenders == null || chatAvailableSenders.length == 0) return new ArrayList<>();

      final int maxCount = 5;
      final boolean needMoreButton = chatAvailableSenders.length > maxCount;
      final int senderButtonsCount = needMoreButton ? maxCount - 1 : chatAvailableSenders.length;
      List<HapticMenuHelper.MenuItem> items = new ArrayList<>(Math.min(chatAvailableSenders.length, maxCount));

      for (int i = 0; i < senderButtonsCount; i++) {
        items.add(0, createHapticSenderItem(R.id.btn_setMsgSender, chatAvailableSenders[i].sender, true, chatAvailableSenders[i].needsPremium && !tdlib.hasPremium()));
      }

      if (needMoreButton) {
        items.add(0, new HapticMenuHelper.MenuItem(R.id.btn_openSendersMenu, Lang.getString(R.string.MoreMessageSenders), R.drawable.baseline_more_horiz_24));
      }

      hideCursorsForInputView();
      return items;
    }

    @Override
    public int getAnchorMode (View view) {
      return MenuMoreWrap.ANCHOR_MODE_CENTER;
    }
  };

  public boolean isMessageFound (TdApi.Message message) {
    if (foundMessageId != null && foundMessageId.getMessageId() == message.id) {
      return true;
    }
    return manager.isMessageFound(message);
  }

  // Search Input Callbacks

  private String lastMessageSearchQuery = "";
  private String lastMembersSearchQuery = "";

  public String getLastMessageSearchQuery () {
    return !StringUtils.isEmpty(previewSearchQuery) ? previewSearchQuery : lastMessageSearchQuery;
  }

  public String getLastMembersSearchQuery () {
    return lastMembersSearchQuery;
  }

  @Override
  protected void onSearchInputChanged (String query) {
    if (searchMode == SEARCH_MODE_MESSAGES) {
      if (!query.equals(lastMessageSearchQuery)) {
        searchChatMessages(query);
      }
      lastMessageSearchQuery = query;
      checkSearchFilteredModeButton(false);
    } else if (searchMode == SEARCH_MODE_USERS) {
      if (!query.equals(lastMembersSearchQuery)) {
        searchChatMembers(query);
      }
      lastMembersSearchQuery = query;
    }
  }

  private void searchChatMessages (final String query) {
    if (chat == null) return;
    if (searchMessagesFilterMode) {
      applyQueryForManagerInFilteredShowMode(query);
    }

    manager.search(chat.id, messageThread, messageTopicId, searchMessagesSender, searchFiltersTdApi[searchMessagesFilterIndex], chat.type.getConstructor() == TdApi.ChatTypeSecret.CONSTRUCTOR, query, foundMessageId);
    foundMessageId = null;
    searchMedia(query);
    manager.getAdapter().checkAllMessages();
  }

  private void searchChatMembers (final String query) {
    searchByUserViewWrapper.search(query);
  }



  private static final int SEARCH_MODE_MESSAGES = 0;
  private static final int SEARCH_MODE_USERS = 1;
  private int searchMode = 0;

  private ChatSearchMembersView searchByUserViewWrapper;
  private boolean isSearchByUserContentVisible;
  private float searchByUserTransformFactor;
  private static final int ANIMATOR_SEARCH_BY_USER = 21;
  private static final int ANIMATOR_SEARCH_NAVIGATION = 22;
  private final BoolAnimator searchByUserTransformAnimator = new BoolAnimator(ANIMATOR_SEARCH_BY_USER, this, com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, 200l));
  private final BoolAnimator searchNavigationButtonVisibleAnimator = new BoolAnimator(ANIMATOR_SEARCH_NAVIGATION, this, com.dpkydv.nggram.appearance.NggramAppMotion.interpClamped(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, AnimatorUtils.DECELERATE_INTERPOLATOR), com.dpkydv.nggram.appearance.NggramAppMotion.duration(com.dpkydv.nggram.appearance.NggramExpressive.SPATIAL_DEFAULT, 200l));

  private void showSearchByUserView (boolean show, boolean animated) {
    searchByUserTransformAnimator.setValue(show, animated);
    searchMode = show ? SEARCH_MODE_USERS : SEARCH_MODE_MESSAGES;
    if (show) {
      setSearchInput(getLastMembersSearchQuery());
    } else {
      setSearchInput(getLastMessageSearchQuery());
    }
  }

  private final void setSearchByUserTransformFactor (float factor) {
    if (this.searchByUserTransformFactor != factor) {
      this.searchByUserTransformFactor = factor;
      applySearchByUserTransformFactor(factor);
    }
  }

  private void applySearchByUserTransformFactor (float factor) {
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.setAlpha(factor);
      setSearchContentVisible(factor != 0f);
    }
  }

  private void setSearchContentVisible (boolean isVisible) {
    if (this.isSearchByUserContentVisible != isVisible) {
      this.isSearchByUserContentVisible = isVisible;
      if (searchByUserViewWrapper != null) {
        searchByUserViewWrapper.setVisibility(isVisible ? View.VISIBLE : View.GONE);
      }
    }
  }

  private void showSearchTypeOptions () {
    showOptions(null, searchFilterIds, searchFilterTexts, null, searchFilterIcons, (View v, int id) -> {
      int index = ArrayUtils.indexOf(searchFilterIds, id);
      if (index >= 0) {
        onSetSearchTypeFilter(index);
        searchChatMessages(getLastMessageSearchQuery());
      }
      return true;
    });
  }

  private void setBadgesButtonsTranslationX (float searchFactor, float navVisible) {
    final float translationX = CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH * searchFactor;
    final float translationX2 = CircleCounterBadgeView.BUTTON_WRAPPER_WIDTH * (1f - Math.min(searchFactor, navVisible));

    if (scrollToBottomButtonWrap != null) {
      scrollToBottomButtonWrap.setTranslationX(translationX);
    }
    if (mentionButtonWrap != null) {
      mentionButtonWrap.setTranslationX(translationX);
    }
    if (reactionsButtonWrap != null) {
      reactionsButtonWrap.setTranslationX(translationX);
    }
    if (goToNextFoundMessageButtonBadge != null) {
      goToNextFoundMessageButtonBadge.setTranslationX(translationX2);
    }
    if (goToPrevFoundMessageButtonBadge != null) {
      goToPrevFoundMessageButtonBadge.setTranslationX(translationX2);
    }
  }



  // Search Callbacks

  private TdApi.MessageSender searchMessagesSender = null;
  private int searchMessagesFilterIndex = 0;
  private boolean searchMessagesFilterMode = false;

  private void onSetSearchMessagesSenderId (TdApi.MessageSender sender) {
    searchMessagesSender = sender;
    if (searchByUserViewWrapper != null) {
      searchByUserViewWrapper.setMessageSender(sender);
    }
    if (searchByAvatarView != null && searchByButton != null) {
      searchByAvatarView.setMessageSender(tdlib, sender);
      searchByAvatarView.setVisibility((sender != null && canSearchByUserId()) ? View.VISIBLE : View.GONE);
      searchByButton.setVisibility((sender == null && canSearchByUserId()) ? View.VISIBLE : View.GONE);
    };
    checkSearchFilteredModeButton(false);
  }

  private void onSetSearchTypeFilter (int index) {
    searchMessagesFilterIndex = index;

    if (searchSetTypeFilterButton != null && index < searchFilterIcons.length && index >= 0) {
      searchSetTypeFilterButton.setImageResource(com.dpkydv.nggram.appearance.NggramIconPack.map(searchFilterIcons[index]));
      searchSetTypeFilterButton.setColorFilter(Theme.getColor(index == 0 ? ColorId.icon : ColorId.iconActive));
    }
    checkSearchFilteredModeButton(false);
  }

  private void toggleSearchFilteredShowMode () {
    onSetSearchFilteredShowMode(!searchMessagesFilterMode);
  }

  public boolean inOnlyFoundMode () {
    return searchMessagesFilterMode;
  }

  private void onSetSearchFilteredShowMode (boolean inSearchMode) {
    // Reopen chat if needed
    if (!inSearchMode && searchMessagesFilterMode) {
      manager.openChat(chat, messageThread, messageTopicId, previewSearchFilter, this, areScheduled, !inPreviewMode && !isInForceTouchMode());
    } else if (inSearchMode && !searchMessagesFilterMode) {
      applyQueryForManagerInFilteredShowMode(getLastMessageSearchQuery());
    }

    searchMessagesFilterMode = inSearchMode;
    if (searchShowOnlyFoundButton != null) {
      searchShowOnlyFoundButton.setColorFilter(Theme.getColor(inSearchMode ? ColorId.iconActive : ColorId.icon));
    }
  }

  public boolean inSearchFilteredShowMode () {
    return searchMessagesFilterMode;
  }

  private void applyQueryForManagerInFilteredShowMode (String query) {
    manager.openSearch(chat, query, searchMessagesSender, searchFiltersTdApi[searchMessagesFilterIndex]);
  }



  // Controller Callbacks

  @Override
  public boolean onBeforeLeaveSearchMode () {
    if (searchMode == SEARCH_MODE_USERS) {
      showSearchByUserView(false, true);
      return false;
    }
    if (previewSearchSender != null) {
      navigateBack();
      return false;
    }
    return true;
  }

  @Override
  protected boolean needHideKeyboardOnTouchBackButton () {
    return searchMode != SEARCH_MODE_USERS;
  }



  // Filter Type Utils

  public static final int MESSAGE_TYPE_UNKNOWN = -1;
  public static final int MESSAGE_TYPE_TEXT = MessagesSearchManagerMiddleware.SearchMessagesFilterTextPolyfill.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_PHOTO = TdApi.SearchMessagesFilterPhoto.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_VIDEO = TdApi.SearchMessagesFilterVideo.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_VOICE = TdApi.SearchMessagesFilterVoiceNote.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_ROUND = TdApi.SearchMessagesFilterVideoNote.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_FILE = TdApi.SearchMessagesFilterDocument.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_MUSIC = TdApi.SearchMessagesFilterAudio.CONSTRUCTOR;
  public static final int MESSAGE_TYPE_GIF = TdApi.SearchMessagesFilterAnimation.CONSTRUCTOR;

  public static int getMessageType (Tdlib tdlib, TdApi.Message msg, TdApi.MessageContent content) {
    try {
      if (content == null) {
        return MESSAGE_TYPE_TEXT;
      }
      if (Td.hasRestriction(msg.restrictionInfo, Settings.instance().needRestrictContent())) {
        return MESSAGE_TYPE_TEXT;
      }
      switch (content.getConstructor()) {
        case TdApi.MessageAnimatedEmoji.CONSTRUCTOR: {
          TdApi.MessageAnimatedEmoji emoji = (TdApi.MessageAnimatedEmoji) content;
          TdApi.MessageContent pendingContent = tdlib.getPendingMessageText(msg.chatId, msg.id);
          if (pendingContent != null) {
            if (pendingContent.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR && !Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_EMOJI)) {
              return MESSAGE_TYPE_UNKNOWN;
            } else {
              return MESSAGE_TYPE_TEXT;
            }
          }
          if (Settings.instance().getNewSetting(Settings.SETTING_FLAG_NO_ANIMATED_EMOJI)) {
            return MESSAGE_TYPE_TEXT;
          } else {
            return MESSAGE_TYPE_UNKNOWN;
          }
        }

        case TdApi.MessageText.CONSTRUCTOR: {
          TdApi.MessageContent pendingContent = tdlib.getPendingMessageText(msg.chatId, msg.id);
          if (pendingContent != null && pendingContent.getConstructor() == TdApi.MessageAnimatedEmoji.CONSTRUCTOR) {
            return MESSAGE_TYPE_UNKNOWN;
          }
          return MESSAGE_TYPE_TEXT;
        }
        case TdApi.MessagePhoto.CONSTRUCTOR: {
          return MESSAGE_TYPE_PHOTO;
        }
        case TdApi.MessageVideo.CONSTRUCTOR: {
          return MESSAGE_TYPE_VIDEO;
        }
        case TdApi.MessageAnimation.CONSTRUCTOR: {
          return MESSAGE_TYPE_GIF;
        }
        case TdApi.MessageVideoNote.CONSTRUCTOR: {
          return MESSAGE_TYPE_ROUND;
        }
        case TdApi.MessageVoiceNote.CONSTRUCTOR: {
          return MESSAGE_TYPE_VOICE;
        }
        case TdApi.MessageAudio.CONSTRUCTOR: {
          return MESSAGE_TYPE_MUSIC;
        }
        case TdApi.MessageDocument.CONSTRUCTOR: {
          return MESSAGE_TYPE_FILE;
        }
        default: {
          return MESSAGE_TYPE_UNKNOWN;
        }
      }
    } catch (Throwable t) {
      return MESSAGE_TYPE_UNKNOWN;
    }
  }

  private static int[] searchFilterIds = new int[]{
    R.id.btn_messageSearchFilterAll,
    R.id.btn_messageSearchFilterText,
    R.id.btn_messageSearchFilterPhoto,
    R.id.btn_messageSearchFilterVideo,
    R.id.btn_messageSearchFilterVoice,
    R.id.btn_messageSearchFilterRound,
    R.id.btn_messageSearchFilterFiles,
    R.id.btn_messageSearchFilterMusic,
    R.id.btn_messageSearchFilterGif
  };

  private static final int[] searchFilterIcons = new int[] {
    R.drawable.baseline_filter_variant_remove_24,
    R.drawable.baseline_format_text_24,
    R.drawable.baseline_image_24,
    R.drawable.baseline_videocam_24,
    R.drawable.baseline_mic_24,
    R.drawable.deproko_baseline_msg_video_24,
    R.drawable.baseline_insert_drive_file_24,
    R.drawable.baseline_music_note_24,
    R.drawable.deproko_baseline_gif_filled_24
  };

  private static final String[] searchFilterTexts = new String[] {
    Lang.getString(R.string.MessageSearchFilterAll),
    Lang.getString(R.string.MessageSearchFilterText),
    Lang.getString(R.string.MessageSearchFilterPhoto),
    Lang.getString(R.string.MessageSearchFilterVideo),
    Lang.getString(R.string.MessageSearchFilterVoice),
    Lang.getString(R.string.MessageSearchFilterRound),
    Lang.getString(R.string.MessageSearchFilterFiles),
    Lang.getString(R.string.MessageSearchFilterMusic),
    Lang.getString(R.string.MessageSearchFilterGif)
  };

  private static final TdApi.SearchMessagesFilter[] searchFiltersTdApi = new TdApi.SearchMessagesFilter[] {
    null,
    new MessagesSearchManagerMiddleware.SearchMessagesFilterTextPolyfill(),
    new TdApi.SearchMessagesFilterPhoto(),
    new TdApi.SearchMessagesFilterVideo(),
    new TdApi.SearchMessagesFilterVoiceNote(),
    new TdApi.SearchMessagesFilterVideoNote(),
    new TdApi.SearchMessagesFilterDocument(),
    new TdApi.SearchMessagesFilterAudio(),
    new TdApi.SearchMessagesFilterAnimation()
  };

  // Translate

  TranslationControllerV2.Wrapper translationPopup;

  public void startTranslateMessages (TGMessage message) {
    startTranslateMessages(message, false);
  }

  public void startTranslateMessages (TGMessage message, boolean forcePopup) {
    if (message.translationStyleMode() == Settings.TRANSLATE_MODE_INLINE && !(message instanceof TGMessageBotInfo) && !forcePopup) {
      message.startTranslated();
    } else {
      translationPopup = new TranslationControllerV2.Wrapper(context, tdlib, this);
      translationPopup.setArguments(new TranslationControllerV2.Args(message));
      translationPopup.setClickCallback(message.clickCallback());
      translationPopup.setTextColorSet(TextColorSets.Regular.NORMAL);
      translationPopup.show();
      translationPopup.setDismissListener(popup -> translationPopup = null);
      hideCursorsForInputView();
    }
  }

  public void stopTranslateMessages (TGMessage message) {
    message.stopTranslated();
  }

  /**/

  private boolean textInputHasSelection;
  private boolean textFormattingVisible;

  @Override
  public void onInputSelectionChanged (InputView v, int start, int end) {
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSelectionChanged(start, end);
    }
  }

  @Override
  public void onInputSelectionExistChanged (InputView v, boolean hasSelection) {
    textInputHasSelection = hasSelection;
    if (!emojiShown) {
      nggramSwapEmojiIcon(com.dpkydv.nggram.appearance.NggramIconPack.map(getTargetIcon(true)));
    }
  }

  /**
   * NGgram: the selection toolbar's Formatting: the same panel as the T button beside the field, which Android's start
   * selection handle can lie over when the selection starts at the beginning of the text.
   */
  public void nggramOpenTextFormatting () {
    if (!textInputHasSelection || inputView == null) {
      return;
    }
    if (!emojiShown) {
      openEmojiKeyboard(); // with a selection it opens on the formatting panel
    } else if (!textFormattingVisible) {
      setTextFormattingLayoutVisible(true);
    }
  }

  public void onInputSpansChanged (InputView view) {
    if (textFormattingLayout != null) {
      textFormattingLayout.onInputViewSpansChanged();
    }
  }

  private void setTextFormattingLayoutVisible (boolean visible) {
    textFormattingVisible = emojiKeyboardFrameLayout != null && emojiKeyboardFrameLayout.contentView.setTextFormattingLayoutVisible(visible);
  }

  private void closeTextFormattingKeyboard () {
    if (textFormattingVisible && emojiShown) {
      closeEmojiKeyboard(false, true);
    }
  }

  public @DrawableRes int getTargetIcon (boolean isMessage) {
    return (textInputHasSelection || (textFormattingVisible && emojiShown)) ? R.drawable.baseline_format_text_24 : EmojiLayout.getTargetIcon(isMessage);
  }

  @Override
  protected void onCreatePopupLayout (PopupLayout popupLayout) {
    hideCursorsForInputView();
  }

  public void hideCursorsForInputView () {
    if (inputView != null) {
      inputView.hideSelectionCursors();
    }
  }

  /* * */


  private ArrayList<InlineResult<?>> stickerSuggestionItems;
  private boolean canShowEmojiSuggestions;
  private boolean isStickerSuggestionsTemporarilyHidden;

  public void showStickerSuggestions (@Nullable ArrayList<TGStickerObj> stickers, boolean isMore) {
    nggramPostQuickResultRefresh(); // NGgram: the quick result steps aside for the stickers
    ArrayList<InlineResult<?>> items;
    if (stickers != null) {
      items = new ArrayList<>(stickers.size());
      for (TGStickerObj sticker : stickers) {
        items.add(new InlineResultSticker(context, tdlib, "x", new TdApi.InlineQueryResultSticker("x", sticker.getSticker())));
      }
    } else {
      items = null;
    }

    if (!isMore) {
      stickerSuggestionItems = items;
      context.showInlineResults(this, tdlib, items, true, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
    } else {
      if (items != null && stickerSuggestionItems != null) {
        stickerSuggestionItems.addAll(items);
      }
      context.addInlineResults(this, items, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
    }
  }

  private String lastFoundByEmoji;
  private boolean needSkipMoreEmojiSuggestions;

  public void showEmojiSuggestions (@Nullable ArrayList<TGStickerObj> stickers, String foundByEmoji,  boolean isMore) {
    nggramPostQuickResultRefresh(); // NGgram: the quick result steps aside for the emoji
    if (StringUtils.equalsOrBothEmpty(lastFoundByEmoji, foundByEmoji)) {
      if (!isMore || needSkipMoreEmojiSuggestions) {
        if (context.hasEmojiSuggestions()) {
          if (isFocused() && pagerScrollOffset < 1f) {
            context.setEmojiSuggestionsVisible(true);
          }
          canShowEmojiSuggestions = true;
        }
        return;
      }
      needSkipMoreEmojiSuggestions = true;
    } else {
      lastFoundByEmoji = foundByEmoji;
      needSkipMoreEmojiSuggestions = false;
    }

    if (stickers == null || stickers.isEmpty()) {
      if (!isMore) {
        context.setEmojiSuggestions(this, null, getInlineEmojiStickerScrollListener(), this::notifyChoosingEmoji);
        context().setEmojiSuggestionsVisible(false);
        canShowEmojiSuggestions = false;
      }
      return;
    }

    if (isMore && context.hasEmojiSuggestions() && context.isEmojiSuggestionsVisible()) {
      context.addEmojiSuggestions(this, stickers);
    } else {
      context.setEmojiSuggestions(this, stickers, getInlineEmojiStickerScrollListener(), this::notifyChoosingEmoji);
    }
    if (isFocused() && pagerScrollOffset < 1f) {
      context.setEmojiSuggestionsVisible(true);
    }

    canShowEmojiSuggestions = true;
  }

  private void showStickersSuggestionsIfTemporarilyHidden () {
    if (isStickerSuggestionsTemporarilyHidden && stickerSuggestionItems != null) {
      isStickerSuggestionsTemporarilyHidden = false;
      context.showInlineResults(this, tdlib, stickerSuggestionItems, true, null, getInlineResultsStickerScrollListener(), getInlineResultsStickerMovementsCallback());
    }
  }

  private void hideStickersSuggestionsTemporarily () {
    isStickerSuggestionsTemporarilyHidden = true;
    context.showInlineResults(this, tdlib, null, true, null);
  }

  private void showEmojiSuggestionsIfTemporarilyHidden () {
    if (canShowEmojiSuggestions) {
      context().setEmojiSuggestionsVisible(true);
    }
  }

  private void hideEmojiSuggestionsTemporarily () {
    context().setEmojiSuggestionsVisible(false);
  }

  private void hideEmojiAndStickerSuggestionsFinally () {
    onHideEmojiAndStickerSuggestionsFinally();
    context.showInlineResults(this, tdlib, null, false, null);
  }

  public void onHideEmojiAndStickerSuggestionsFinally () {
    nggramPostQuickResultRefresh(); // NGgram
    canShowEmojiSuggestions = false;
    stickerSuggestionItems = null;
    hideEmojiSuggestionsTemporarily();
  }

  private StickerSmallView.StickerMovementCallback getInlineResultsStickerMovementsCallback () {
    return new StickerSmallView.StickerMovementCallback() {
      @Override
      public boolean onStickerClick (StickerSmallView view, View clickView, TGStickerObj sticker, boolean isMenuClick, TdApi.MessageSendOptions sendOptions) {
        if (onSendStickerSuggestion(clickView, sticker, sendOptions)) {
          hideEmojiAndStickerSuggestionsFinally();
          return true;
        }

        return false;
      }

      @Override
      public long getStickerOutputChatId () {
        return getOutputChatId();
      }

      @Override
      public void setStickerPressed (StickerSmallView view, TGStickerObj sticker, boolean isPressed) {
        InlineResultsWrap inlineResultsWrap = context.getInlineResultsView();
        if (inlineResultsWrap != null) {
          inlineResultsWrap.setStickerPressed(view, sticker, isPressed);
        }
      }

      @Override
      public boolean canFindChildViewUnder (StickerSmallView view, int recyclerX, int recyclerY) {
        return true;
      }

      @Override
      public boolean needsLongDelay (StickerSmallView view) {
        return true;
      }

      @Override
      public int getStickersListTop () {
        return -getInputOffset(false);
      }

      @Override
      public int getViewportHeight () {
        return getStickerSuggestionPreviewViewportHeight();
      }

      @Override
      public void onStickerPreviewOpened (StickerSmallView view, TGStickerObj sticker) {
        notifyChoosingEmoji(EmojiMediaType.STICKER, stickerPreviewIsVisible = true);
      }

      @Override
      public void onStickerPreviewChanged (StickerSmallView view, TGStickerObj otherOrThisSticker) {
        notifyChoosingEmoji(EmojiMediaType.STICKER, stickerPreviewIsVisible = true);
      }

      @Override
      public void onStickerPreviewClosed (StickerSmallView view, TGStickerObj thisSticker) {
        notifyChoosingEmoji(EmojiMediaType.STICKER, stickerPreviewIsVisible = false);
      }
    };
  }

  private int suggestionXDiff = 0;
  private int suggestionYDiff = 0;
  private boolean stickerPreviewIsVisible;

  private RecyclerView.OnScrollListener getInlineResultsStickerScrollListener () {
    suggestionYDiff = 0;
    return new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (dy == 0) return;
        suggestionYDiff = recyclerView.computeVerticalScrollOffset();
        notifyChoosingEmoji(EmojiMediaType.STICKER, true);
      }
    };
  }

  private RecyclerView.OnScrollListener getInlineEmojiStickerScrollListener () {
    suggestionYDiff = 0;
    return new RecyclerView.OnScrollListener() {
      @Override
      public void onScrolled (@NonNull RecyclerView recyclerView, int dx, int dy) {
        if (dx == 0) return;
        suggestionXDiff = recyclerView.computeHorizontalScrollOffset();
        notifyChoosingEmoji(EmojiMediaType.EMOJI, true);
      }
    };
  }

  @Override
  public boolean onSendStickerSuggestion (View view, TGStickerObj sticker, TdApi.MessageSendOptions initialSendOptions) {
    if (lastJunkTime == 0l || SystemClock.uptimeMillis() - lastJunkTime >= JUNK_MINIMUM_DELAY) {
      if (sticker.isCustomEmoji()) {
        inputView.onCustomEmojiSelected(sticker, true);
        return true;
      }
      if (showGifRestriction(view))
        return false;
      final boolean nggramNoPack = sticker.getSticker() != null && com.dpkydv.nggram.chats.NggramStickerNoPack.applies(sticker.getSticker()); // NGgram: read now, a date may be picked first
      pickDateOrProceed(initialSendOptions, (modifiedSendOptions, disableMarkdown) -> {
        final Runnable send = () -> {
          if (sendSticker(view, sticker.getSticker(), sticker.getFoundByEmoji(), true, modifiedSendOptions)) {
            lastJunkTime = SystemClock.uptimeMillis();
            inputView.setInput("", false, true);
          }
        };
        if (nggramNoPack) {
          com.dpkydv.nggram.chats.NggramStickerNoPack.once(send);
        } else {
          send.run();
        }
      });
      return true;
    }
    return false;
  }

  @Override
  public int getStickerSuggestionsTop (boolean isEmoji) {
    View v = context().getEmojiSuggestionsView();
    return v != null ? Views.getLocationInWindow(v)[1] : 0;
  }

  @Override
  public int getStickerSuggestionPreviewViewportHeight () {
    return HeaderView.getSize(true) + messagesView.getMeasuredHeight() - nggramUnderBox; // NGgram
  }

  @Override
  public long getCurrentChatId () {
    return getChatId();
  }

  private void checkAttachedFiles (boolean animated) {
    final boolean hasAttachedFiles = hasAttachedFiles();
    final boolean nggramHasPictures = nggramHasPictures();

    if (attachedFiles != null) {
      attachedFiles.setHidden(!hasAttachedFiles, animated);
    }
    if (nggramPictures != null) {
      nggramPictures.setShown(nggramHasPictures, animated && isFocused()); // NGgram
      updateReplyView();
    }

    setCustomCaptionPlaceholder(hasAttachedFiles || nggramHasPictures ? Lang.getString(R.string.Caption) : null);
    if (inputView != null) {
      inputView.getInlineSearchContext().setIsCaption(hasAttachedFiles || nggramHasPictures);
      checkSendButton(animated);
    }
    if (emojiLayout != null) {
      emojiLayout.setAllowMedia(!hasAttachedFiles);
    }
  }

  private float getAttachedFilesOffset () {
    return attachedFilesLastHeight * (1f - getSearchTransformFactor()) * (attachedFiles != null ? attachedFiles.getVisibleFactor() : 0f);
  }

  public boolean hasAttachedFiles () {
    return !needHideAttachedFiles() && attachedFiles != null && attachedFiles.isDisplayingItems();
  }

  private void discardAttachedFiles (boolean animated) {
    if (attachedFiles != null) {
      attachedFiles.showItems(this, null, false, null, null, null, !isFocused());
      checkAttachedFiles(animated);
    }
  }

  private boolean needHideAttachedFiles () {
    return inSearchMode() || isEditingMessage();
  }

  @Override
  public void onThemeColorsChanged (boolean areTemp, ColorState state) {
    super.onThemeColorsChanged(areTemp, state);
    if (attachedFiles != null) {
      attachedFiles.getThemeProvider().onThemeColorsChanged(areTemp);
    }
    if (nggramPictures != null) {
      nggramPictures.updateColors(); // NGgram
    }
    if (nggramSavedTags != null && !areTemp) {
      nggramSavedTags.updateColors(); // NGgram
    }
    if (chat != null && !areTemp) {
      // NGgram: the chat theme's light or dark colors and background follow the app's night mode
      nggramApplyChatTheme();
      nggramUpdateChatWallpaper(chat.id);
    }
  }

  private InlineResultsWrap attachedFiles;
  private CustomItemAnimator attachedFilesAnimator;
  private ClickHelper.Delegate attachedFilesClickHelperDelegate;
  private int attachedFilesLastHeight;

  private ClickHelper.Delegate getAttachedFilesClickHelperDelegate () {
    if (attachedFilesClickHelperDelegate == null) {
      attachedFilesClickHelperDelegate = new ClickHelper.Delegate() {
        @Override
        public boolean needClickAt (View view, float x, float y) {
          return true;
        }

        @Override
        public void onClickAt (View view, float x, float y) {
          if (x < view.getMeasuredWidth() - Screen.dp(36)) {
            return;
          }

          Object tag = view.getTag();
          if (tag instanceof InlineResult<?>) {
            if (attachedFiles.getRecyclerView().getItemAnimator() == null) {
              attachedFiles.getRecyclerView().setItemAnimator(attachedFilesAnimator);
            }

            attachedFiles.removeItem((InlineResult<?>) tag);
            scheduleRemoveAttachedFilesAnimator();
            checkAttachedFiles(true);
          }
        }
      };
    }
    return attachedFilesClickHelperDelegate;
  }

  private Runnable attachedFilesAnimatorRemoveRunnable;

  private void scheduleRemoveAttachedFilesAnimator () {
    if (attachedFilesAnimatorRemoveRunnable != null) {
      UI.cancel(attachedFilesAnimatorRemoveRunnable);
    }
    attachedFilesAnimatorRemoveRunnable = this::removeAttachedFilesAnimator;
    UI.post(attachedFilesAnimatorRemoveRunnable, 500);
  }

  private void removeAttachedFilesAnimator () {
    attachedFilesAnimatorRemoveRunnable = null;
    final RecyclerView recyclerView = attachedFiles.getRecyclerView();
    if (recyclerView.getItemAnimator() != null && recyclerView.getItemAnimator().isRunning()) {
      scheduleRemoveAttachedFilesAnimator();
      return;
    }
    recyclerView.setItemAnimator(null);
  }

  public void setFilesToAttach (ArrayList<InlineResult<?>> results, boolean needShowKeyboard) {
    if (results == null || results.isEmpty()) {
      discardAttachedFiles(true);
      return;
    }

    for (InlineResult<?> result : results) {
      if (result instanceof InlineResultCommon) {
        ((InlineResultCommon) result).setNeedCloseButton(true);
        ((InlineResultCommon) result).setClickHelper(new ClickHelper(getAttachedFilesClickHelperDelegate()));
        ((InlineResultCommon) result).rebuildLayout();
      }
    }

    if (attachedFiles == null) {
      attachedFiles = new InlineResultsWrap(context) {
        private int checkTopEdge (int top) {
          int height = Math.min(getHeightLimit(), Math.max(getMinItemsHeight(), getRecyclerView().getMeasuredHeight() - top));
          if (attachedFilesLastHeight != height) {
            attachedFilesLastHeight = height;
            UI.post(MessagesController.this::updateReplyView);
          }
          return top;
        }

        @Override
        public int detectRecyclerTopEdge () {
          final RecyclerView recyclerView = getRecyclerView();
          final LinearLayoutManager manager = (LinearLayoutManager) recyclerView.getLayoutManager();
          int i = manager.findFirstVisibleItemPosition();
          if (i != 0) {
            return checkTopEdge(0);
          }

          int topA = 0;
          if (i == 0) {
            View view = manager.findViewByPosition(0);
            if (view != null) {
              topA = view.getMeasuredHeight();
              topA += view.getTop();
            }
          }

          int top = recyclerView.getMeasuredHeight();
          for (int a = 0; a < recyclerView.getChildCount(); a++) {
            View view = recyclerView.getChildAt(a);
            if (view instanceof ShadowView) {
              continue;
            }
            top = Math.min(top, (int) (view.getTop() + view.getTranslationY() + (view.getMeasuredHeight() * (1f - view.getAlpha()))));
          }
          return checkTopEdge(Math.min(top, topA));

        }

        @Override
        public void onFactorChanged (int id, float factor, float fraction, FactorAnimator callee) {
          super.onFactorChanged(id, factor, fraction, callee);
          updateReplyView();
          if (factor == 0f) {
            if (getParent() != null) {
              context.removeFromRoot(this);
            }
          } else {
            if (getParent() == null) {
              context.addToRoot(this, false);
            }
          }
        }
      };
      attachedFiles.nggramSetMenuStyle(false); // NGgram: the files to send keep their full-width sheet (it sizes the reply bar's offset)
      attachedFilesAnimator = new CustomItemAnimator(AnimatorUtils.DECELERATE_INTERPOLATOR, 150L);
      attachedFiles.getRecyclerView().setItemAnimator(null);
      attachedFiles.setListener(new InlineResultsWrap.PickListener() {});
    }

    if (attachedFiles.getParent() == null) {
      context().addToRoot(attachedFiles, false);
    }

    attachedFiles.showItems(this, results, false, null, null, null, needHideAttachedFiles());
    checkAttachedFiles(true);
    if (inputView != null && needShowKeyboard) {
      showKeyboard();
    }
  }
}
