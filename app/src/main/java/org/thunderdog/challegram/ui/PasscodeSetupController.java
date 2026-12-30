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
 * File created on 06/08/2015 at 19:53
 */
package org.thunderdog.challegram.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.component.base.SettingView;
import org.thunderdog.challegram.core.BiometricAuthentication;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.BackHeaderButton;
import org.thunderdog.challegram.navigation.DoubleHeaderView;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.telegram.ChatPasscode;
import org.thunderdog.challegram.telegram.Tdlib;
import org.thunderdog.challegram.telegram.TdlibManager;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Fonts;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.UI;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.unsorted.Passcode;
import org.thunderdog.challegram.util.StringList;
import org.thunderdog.challegram.v.CustomRecyclerView;
import org.thunderdog.challegram.widget.NoScrollTextView;
import org.thunderdog.challegram.widget.SeparatorView;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import me.vkryl.core.collection.IntList;
import me.vkryl.core.lambda.RunnableInt;

public class PasscodeSetupController extends ViewController<PasscodeSetupController.Args> implements View.OnClickListener, Runnable {
  public static class Args {
    public final TdApi.Chat chat;
    public final ChatPasscode passcode;

    public Args (TdApi.Chat chat, ChatPasscode passcode) {
      this.chat = chat;
      this.passcode = passcode;
    }
  }

  private ScrollView contentView;
  private LinearLayout autoLockWrap;

  private SettingView passcodeView;
  private SettingView changeView;
  private @Nullable SettingView autoLockView;
  private SettingView visibilityView;
  private @Nullable SeparatorView visibilitySeparator;
  private @Nullable SettingView screenshotView, notificationsView, callsView;
  private SettingView biometricsView;
  private SeparatorView biometricsSeparator;
  private ShadowView topShadowView, bottomShadowView;

  public PasscodeSetupController (Context context, Tdlib tdlib) {
    super(context, tdlib);
  }

  @Override
  public CharSequence getName () {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return com.dpkydv.nggram.appearance.NggramR5Lists.sentence(R.string.PasscodeTitle, R.string.NggramR6B8PasscodeLock); // NGgram M3E r6
    }
    return Lang.getString(R.string.PasscodeTitle);
  }

  @Override
  public int getId () {
    return R.id.controller_passcodeSetup;
  }

  private static TextView newDescription (ViewController<?> context) {
    TextView textView = new NoScrollTextView(context.context());
    textView.setGravity(Lang.gravity() | Gravity.CENTER_VERTICAL);
    textView.setPadding(Screen.dp(16f), Screen.dp(6f), Screen.dp(16f), Screen.dp(12f));
    textView.setTypeface(Fonts.getRobotoRegular());
    textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
    textView.setTextColor(Theme.textDecent2Color());
    context.addThemeTextColorListener(textView, ColorId.background_textLight);
    return textView;
  }

  private void checkItemsAvailability () {
    if (nggramAdapter != null) {
      nggramSyncLockItems(); // NGgram M3E r6
      return;
    }
    boolean isAvailable = getPasscodeMode() != Passcode.MODE_BIOMETRICS && BiometricAuthentication.isAvailable();
    biometricsSeparator.setVisibility(isAvailable ? View.VISIBLE : View.GONE);
    biometricsView.setVisibility(isAvailable ? View.VISIBLE : View.GONE);
    boolean canChangeVisibility = getPasscodeMode() != Passcode.MODE_BIOMETRICS;
    visibilityView.setVisibility(canChangeVisibility ? View.VISIBLE : View.GONE);
    if (visibilitySeparator != null) {
      visibilitySeparator.setVisibility(canChangeVisibility ? View.VISIBLE : View.GONE);
    }
    if (specificChat != null) {
      int shadowVisibility = isAvailable || canChangeVisibility ? View.VISIBLE : View.GONE;
      if (topShadowView != null) {
        topShadowView.setVisibility(shadowVisibility);
      }
      if (bottomShadowView != null) {
        bottomShadowView.setVisibility(shadowVisibility);
      }
    }
  }

  private TdApi.Chat specificChat;
  private ChatPasscode chatPasscode;

  @Override
  public void setArguments (Args args) {
    super.setArguments(args);
    this.specificChat = args.chat;
    this.chatPasscode = args.passcode;
  }

  private DoubleHeaderView headerCell;
  private LinearLayout settingsList;

  @Override
  public View getCustomHeaderCell () {
    return headerCell;
  }

  // NGgram M3E r6: the page as a SettingsAdapter list (the same ids and handlers) in segmented groups, under the large
  // title: switches for the lock, biometrics, hidden input, notification content and screen capture, the change and
  // auto-lock rows, icon-pack icons and sentence-case labels. The secret chat page names the chat in its note instead
  // of a two-line header.

  private @Nullable SettingsAdapter nggramAdapter;
  private @Nullable RecyclerView nggramList;
  /** NGgram M3E r6: the list drawn in Compose (TgxPagesBatch1); null keeps the classic list. */
  private @Nullable com.dpkydv.nggram.compose.tgx.TgxSettingsRenderer nggramCompose;
  /** The rows of the lock group and the note under it; the rest only while a passcode is set. */
  private static final int NGGRAM_BASE_COUNT = 5;

  private String nggramLabel (@StringRes int tgxRes, @StringRes int sentenceRes) {
    return com.dpkydv.nggram.appearance.NggramR5Lists.sentence(tgxRes, sentenceRes);
  }

  private View nggramCreateView (Context context) {
    FrameLayoutFix wrapper = new FrameLayoutFix(context);
    ViewSupport.setThemedBackground(wrapper, ColorId.background, this);
    CustomRecyclerView list = (CustomRecyclerView) Views.inflate(context(), R.layout.recycler_custom, null);
    list.setItemAnimator(com.dpkydv.nggram.appearance.NggramAppMotion.listAnimator());
    list.setLayoutManager(new LinearLayoutManager(context, RecyclerView.VERTICAL, false));
    list.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    com.dpkydv.nggram.appearance.NggramMotion.stretch(list, com.dpkydv.nggram.appearance.NggramMotion.EDGE_BOTH);
    nggramAdapter = new SettingsAdapter(this) {
      @Override
      protected void setValuedSetting (ListItem item, SettingView view, boolean isUpdate) {
        nggramBind(item, view, isUpdate);
      }
    };
    nggramAdapter.setItems(nggramItems(), false);
    list.setAdapter(nggramAdapter);
    wrapper.addView(list);
    nggramList = list;
    lastEnabledStatus = isPasscodeEnabled();
    com.dpkydv.nggram.appearance.NggramM3Bars.attachLargeTitle(this, list);
    com.dpkydv.nggram.appearance.NggramMotion.attachScrollLink(this, list, 0);
    nggramCompose = com.dpkydv.nggram.compose.tgx.TgxSettingsRenderer.attachIfAllowed(this, wrapper, list, -1, 0);
    return wrapper;
  }

  private ArrayList<ListItem> nggramItems () {
    ArrayList<ListItem> items = new ArrayList<>();
    items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
    items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_passcode, R.drawable.baseline_lock_24, nggramLabel(R.string.PasscodeItem, R.string.NggramR6B8PasscodeLock)));
    items.add(new ListItem(ListItem.TYPE_SETTING, R.id.btn_passcode_change, R.drawable.mrgrigri_baseline_textbox_password_24, nggramLabel(R.string.ChangePasscode, R.string.NggramR6B8ChangePasscode)));
    items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
    items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, specificChat != null ? Lang.getStringBold(R.string.SecretPasscodeInfo, tdlib.chatTitle(specificChat)) : Lang.getString(R.string.ChangePasscodeInfo), false));
    if (isPasscodeEnabled()) {
      items.addAll(nggramLockItems());
    }
    return items;
  }

  /** The options of a set passcode (the rows TGX shows in its auto-lock part). */
  private ArrayList<ListItem> nggramLockItems () {
    ArrayList<ListItem> items = new ArrayList<>();
    final boolean biometrics = getPasscodeMode() != Passcode.MODE_BIOMETRICS && BiometricAuthentication.isAvailable();
    final boolean visibility = getPasscodeMode() != Passcode.MODE_BIOMETRICS;
    final boolean autoLock = specificChat == null;
    if (biometrics || visibility || autoLock) {
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      if (biometrics) {
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT_WITH_TOGGLER, R.id.btn_biometrics, R.drawable.baseline_fingerprint_24, BiometricAuthentication.ONLY_FINGERPRINT ?
          nggramLabel(R.string.passcode_fingerprint, R.string.NggramR6B8UnlockFingerprint) :
          nggramLabel(R.string.passcode_biometrics, R.string.NggramR6B8UnlockBiometrics)));
      }
      if (visibility) {
        items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_pattern, R.drawable.baseline_eye_off_24, nggramLabel(R.string.passcode_passcodeInvisibility, R.string.NggramR6B8PasscodeInvisibility)));
      }
      if (autoLock) {
        items.add(new ListItem(ListItem.TYPE_VALUED_SETTING_COMPACT, R.id.btn_passcode_auto, R.drawable.nggram_r6_b8_timer_24, nggramLabel(R.string.AutoLock, R.string.NggramR6B8AutoLock)));
      }
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      if (autoLock) {
        // NGgram: and where the lock button's switch is (NGgram › Chat list › Header buttons, its only one)
        items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, Lang.getString(R.string.passcode_auto_hint) + "\n\n" + Lang.getString(R.string.NggramLockButtonMoved), false));
      }
    }
    if (specificChat == null) {
      // NGgram: as on Telegram X's page (it is on Calls too): incoming calls wait for the passcode
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_passcodeCalls, R.drawable.baseline_call_24, com.dpkydv.nggram.appearance.NggramR5Lists.label(R.string.PasscodeRequireForCalls)));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.PasscodeRequireForCallsInfo));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_notificationContent, R.drawable.baseline_notifications_24, nggramLabel(R.string.AllowNotifications, R.string.NggramR6B8NotificationsContent)));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.AllowNotificationsInfo));
      items.add(new ListItem(ListItem.TYPE_SHADOW_TOP));
      items.add(new ListItem(ListItem.TYPE_RADIO_SETTING, R.id.btn_screenCapture, R.drawable.nggram_r6_b8_screenshot_24, nggramLabel(R.string.ScreenCapture, R.string.NggramR6B8ScreenCapture)));
      items.add(new ListItem(ListItem.TYPE_SHADOW_BOTTOM));
      items.add(new ListItem(ListItem.TYPE_DESCRIPTION, 0, 0, R.string.ScreenCaptureInfo));
    }
    return items;
  }

  private void nggramBind (ListItem item, SettingView view, boolean isUpdate) {
    final int id = item.getId();
    if (id == R.id.btn_passcode) {
      view.getToggler().setRadioEnabled(isPasscodeEnabled(), isUpdate);
    } else if (id == R.id.btn_passcode_change) {
      view.setIgnoreEnabled(true);
      view.setVisuallyEnabled(isPasscodeEnabled(), isUpdate);
    } else if (id == R.id.btn_biometrics) {
      final boolean enabled = needUnlockWithBiometrics();
      view.getToggler().setRadioEnabled(enabled, isUpdate);
      view.setData(Lang.getMarkdownString(this, useStrongBiometrics(enabled) ? R.string.BiometricsStrong : R.string.BiometricsWeak));
    } else if (id == R.id.btn_pattern) {
      view.getToggler().setRadioEnabled(!isPasscodeVisible(), isUpdate);
    } else if (id == R.id.btn_passcode_auto) {
      if (autoLockOptions == null) {
        autoLockOptions = Passcode.instance().getAutolockModeNames();
      }
      view.setData(autoLockOptions[Passcode.instance().getAutolockMode()]);
    } else if (id == R.id.btn_passcodeCalls) {
      view.getToggler().setRadioEnabled(Passcode.instance().requireForIncomingCalls(), isUpdate);
    } else if (id == R.id.btn_notificationContent) {
      view.getToggler().setRadioEnabled(Passcode.instance().displayNotifications(), isUpdate);
    } else if (id == R.id.btn_screenCapture) {
      view.getToggler().setRadioEnabled(Passcode.instance().allowScreenshots(), isUpdate);
    }
  }

  /** The lock options in or out (exact ranges), or rebuilt when the ones that apply changed (another passcode type). */
  private void nggramSyncLockItems () {
    if (nggramAdapter == null) {
      return;
    }
    List<ListItem> items = nggramAdapter.getItems();
    final int shownCount = Math.max(0, items.size() - NGGRAM_BASE_COUNT);
    if (!isPasscodeEnabled()) {
      if (shownCount > 0) {
        nggramAdapter.removeRange(NGGRAM_BASE_COUNT, shownCount);
      }
      return;
    }
    ArrayList<ListItem> lock = nggramLockItems();
    if (shownCount == 0) {
      items.addAll(lock);
      nggramAdapter.notifyItemRangeInserted(NGGRAM_BASE_COUNT, lock.size());
      return;
    }
    boolean same = shownCount == lock.size();
    for (int i = 0; same && i < lock.size(); i++) {
      ListItem now = items.get(NGGRAM_BASE_COUNT + i);
      same = now.getId() == lock.get(i).getId() && now.getViewType() == lock.get(i).getViewType();
    }
    if (same) {
      for (ListItem row : lock) {
        if (row.getId() != 0) {
          nggramAdapter.updateValuedSettingById(row.getId());
        }
      }
    } else {
      nggramAdapter.removeRange(NGGRAM_BASE_COUNT, shownCount);
      items.addAll(lock);
      nggramAdapter.notifyItemRangeInserted(NGGRAM_BASE_COUNT, lock.size());
    }
  }

  private void nggramOnClick (View v) {
    final int viewId = v.getId();
    if (viewId == R.id.btn_passcode) {
      if (!isPasscodeEnabled()) {
        showPasscodeOptions(v);
      } else {
        disablePasscode();
        updateEnabledStatus(true);
      }
    } else if (viewId == R.id.btn_passcode_change) {
      if (isPasscodeEnabled()) {
        showPasscodeOptions(v);
      }
    } else if (viewId == R.id.btn_biometrics) {
      if (needUnlockWithBiometrics()) {
        disableUnlockByBiometrics();
        nggramAdapter.updateValuedSettingById(R.id.btn_biometrics);
      } else if (!BiometricAuthentication.isAvailable() || BiometricAuthentication.isMissingEnrolledData(useStrongBiometrics(false))) {
        int errorRes = BiometricAuthentication.ONLY_FINGERPRINT ? R.string.fingerprint_hint3 : R.string.biometrics_hint3;
        context.tooltipManager().builder(v).icon(R.drawable.baseline_error_24).show(tdlib, errorRes).hideDelayed();
      } else {
        PasscodeController c = new PasscodeController(context, tdlib);
        if (specificChat != null) {
          c.setArguments(new PasscodeController.Args(specificChat, chatPasscode, null));
        }
        c.setPasscodeMode(PasscodeController.MODE_SETUP);
        c.setInBiometricsSetup();
        navigateTo(c);
      }
    } else if (viewId == R.id.btn_pattern) {
      setPasscodeVisible(!nggramAdapter.toggleView(v));
    } else if (viewId == R.id.btn_passcodeCalls) {
      Passcode.instance().setRequireForIncomingCalls(nggramAdapter.toggleView(v));
    } else if (viewId == R.id.btn_notificationContent) {
      Passcode.instance().setDisplayNotifications(nggramAdapter.toggleView(v));
      TdlibManager.instance().onUpdateAllNotifications();
    } else if (viewId == R.id.btn_screenCapture) {
      Passcode.instance().setAllowScreenshots(nggramAdapter.toggleView(v));
      UI.checkDisallowScreenshots();
    } else if (viewId == R.id.btn_passcode_auto) {
      showAutoLockOptions();
    }
  }

  @Override
  protected View onCreateView (Context context) {
    if (com.dpkydv.nggram.appearance.NggramExpressive.isEnabled()) {
      return nggramCreateView(context);
    }
    if (specificChat != null) {
      headerCell = new DoubleHeaderView(context);
      headerCell.setThemedTextColor(this);
      headerCell.initWithMargin(Screen.dp(49f), true);
      headerCell.setTitle(getName());
      headerCell.setSubtitle(Lang.getStringBold(R.string.SecretChatWithUser, tdlib.chatTitle(specificChat)));
    }

    contentView = new ScrollView(context);

    settingsList = new LinearLayout(context);
    settingsList.setOrientation(LinearLayout.VERTICAL);

    passcodeView = new SettingView(context, tdlib);
    passcodeView.setId(R.id.btn_passcode);
    passcodeView.setType(SettingView.TYPE_RADIO);
    passcodeView.getToggler().setRadioEnabled(isPasscodeEnabled(), false);
    passcodeView.setName(R.string.PasscodeItem);
    passcodeView.setOnClickListener(this);
    passcodeView.addThemeListeners(this);
    settingsList.addView(passcodeView);

    SeparatorView view = SeparatorView.simpleSeparator(context, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(1f)), true);
    addThemeInvalidateListener(view);
    settingsList.addView(view);

    changeView = new SettingView(context, tdlib);
    changeView.setId(R.id.btn_passcode_change);
    changeView.setType(SettingView.TYPE_SETTING);
    changeView.setName(R.string.ChangePasscode);
    changeView.setOnClickListener(this);
    changeView.addThemeListeners(this);
    settingsList.addView(changeView);

    ShadowView shadow;
    shadow = new ShadowView(context);
    addThemeInvalidateListener(shadow);
    shadow.setSimpleBottomTransparentShadow(true);
    settingsList.addView(shadow);

    TextView textView;
    textView = newDescription(this);
    if (specificChat != null) {
      textView.setText(Lang.getStringBold(R.string.SecretPasscodeInfo, tdlib.chatTitle(specificChat)));
    } else {
      textView.setText(Lang.getString(R.string.ChangePasscodeInfo));
    }
    settingsList.addView(textView);

    // Autolock wrap

    autoLockWrap = new LinearLayout(context);
    autoLockWrap.setOrientation(LinearLayout.VERTICAL);

    shadow = new ShadowView(context);
    addThemeInvalidateListener(shadow);
    shadow.setSimpleTopShadow(true, this);
    autoLockWrap.addView(shadow);

    if (specificChat != null) {
      topShadowView = shadow;
    }

    // Biometrics

    boolean biometricsEnabled = needUnlockWithBiometrics();
    biometricsView = new SettingView(context, tdlib);
    biometricsView.setId(R.id.btn_biometrics);
    biometricsView.setType(SettingView.TYPE_INFO_COMPACT);
    biometricsView.addToggler();
    biometricsView.setSwapDataAndName();
    biometricsView.setName(BiometricAuthentication.ONLY_FINGERPRINT ?
      R.string.passcode_fingerprint :
      R.string.passcode_biometrics
    );
    biometricsView.getToggler().setRadioEnabled(biometricsEnabled, false);
    biometricsView.setData(Lang.getMarkdownString(this, useStrongBiometrics(biometricsEnabled) ? R.string.BiometricsStrong : R.string.BiometricsWeak));
    biometricsView.setOnClickListener(this);
    biometricsView.addThemeListeners(this);
    autoLockWrap.addView(biometricsView);

    biometricsSeparator = SeparatorView.simpleSeparator(context, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(1f)), true);
    addThemeInvalidateListener(biometricsSeparator);
    autoLockWrap.addView(biometricsSeparator);

    // Visibility

    visibilityView = new SettingView(context, tdlib);
    visibilityView.setId(R.id.btn_pattern);
    visibilityView.setType(SettingView.TYPE_RADIO);
    visibilityView.setName(R.string.passcode_passcodeInvisibility);
    visibilityView.getToggler().setRadioEnabled(!isPasscodeVisible(), false);
    visibilityView.setOnClickListener(this);
    visibilityView.addThemeListeners(this);
    autoLockWrap.addView(visibilityView);

    if (specificChat == null) {
      visibilitySeparator = SeparatorView.simpleSeparator(context, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(1f)), true);
      addThemeInvalidateListener(visibilitySeparator);
      autoLockWrap.addView(visibilitySeparator);

      // Autolock

      autoLockView = new SettingView(context, tdlib);
      autoLockView.setId(R.id.btn_passcode_auto);
      autoLockView.setType(SettingView.TYPE_INFO);
      autoLockView.setSwapDataAndName();
      autoLockView.setName(R.string.AutoLock);
      updateAutoLockInfo();
      autoLockView.setOnClickListener(this);
      autoLockView.addThemeListeners(this);
      autoLockWrap.addView(autoLockView);

      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleBottomTransparentShadow(true);
      autoLockWrap.addView(shadow);

      textView = newDescription(this);
      // NGgram: and where the lock button's switch is (NGgram › Chat list › Header buttons, its only one)
      textView.setText(Lang.getString(R.string.passcode_auto_hint) + "\n\n" + Lang.getString(R.string.NggramLockButtonMoved));
      autoLockWrap.addView(textView);

      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleTopShadow(true, this);
      autoLockWrap.addView(shadow);

      callsView = new SettingView(context, tdlib);
      callsView.setId(R.id.btn_passcodeCalls);
      callsView.setType(SettingView.TYPE_RADIO);
      callsView.setName(R.string.PasscodeRequireForCalls);
      callsView.getToggler().setRadioEnabled(Passcode.instance().requireForIncomingCalls(), false);
      callsView.setOnClickListener(this);
      callsView.addThemeListeners(this);
      autoLockWrap.addView(callsView);

      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleBottomTransparentShadow(true);
      autoLockWrap.addView(shadow);

      textView = newDescription(this);
      textView.setText(Lang.getString(R.string.PasscodeRequireForCallsInfo));
      autoLockWrap.addView(textView);

      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleTopShadow(true, this);
      autoLockWrap.addView(shadow);

      notificationsView = new SettingView(context, tdlib);
      notificationsView.setId(R.id.btn_notificationContent);
      notificationsView.setType(SettingView.TYPE_RADIO);
      notificationsView.setName(R.string.AllowNotifications);
      notificationsView.getToggler().setRadioEnabled(Passcode.instance().displayNotifications(), false);
      notificationsView.setOnClickListener(this);
      notificationsView.addThemeListeners(this);
      autoLockWrap.addView(notificationsView);

      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleBottomTransparentShadow(true);
      autoLockWrap.addView(shadow);

      textView = newDescription(this);
      textView.setText(Lang.getString(R.string.AllowNotificationsInfo));
      autoLockWrap.addView(textView);

      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleTopShadow(true, this);
      autoLockWrap.addView(shadow);

      screenshotView = new SettingView(context, tdlib);
      screenshotView.setId(R.id.btn_screenCapture);
      screenshotView.setType(SettingView.TYPE_RADIO);
      screenshotView.setName(R.string.ScreenCapture);
      screenshotView.getToggler().setRadioEnabled(Passcode.instance().allowScreenshots(), false);
      screenshotView.setOnClickListener(this);
      screenshotView.addThemeListeners(this);
      autoLockWrap.addView(screenshotView);


      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleBottomTransparentShadow(true);
      autoLockWrap.addView(shadow);

      textView = newDescription(this);
      textView.setText(Lang.getString(R.string.ScreenCaptureInfo));
      autoLockWrap.addView(textView);
    } else {
      shadow = new ShadowView(context);
      addThemeInvalidateListener(shadow);
      shadow.setSimpleBottomTransparentShadow(true);
      autoLockWrap.addView(shadow);
      bottomShadowView = shadow;
    }

    // Setup

    checkItemsAvailability();

    updateEnabledStatus(false);

    settingsList.addView(autoLockWrap);
    contentView.addView(settingsList);

    FrameLayoutFix wrapper = new FrameLayoutFix(context);
    ViewSupport.setThemedBackground(wrapper, ColorId.background, this);
    contentView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    wrapper.addView(contentView);

    return wrapper;
  }

  private void updateAutolockVisibility (boolean animated) {
    if (nggramAdapter != null) {
      nggramSyncLockItems(); // NGgram M3E r6: the rows in or out, the list animator moves the rest
      return;
    }
    boolean isEnabled = isPasscodeEnabled();

    if (!animated) {
      checkItemsAvailability();
      autoLockWrap.setAlpha(1f);
      autoLockWrap.setVisibility(isEnabled ? View.VISIBLE : View.GONE);
      return;
    }

    if (isEnabled) {
      checkItemsAvailability();
      autoLockWrap.setAlpha(0f);
      autoLockWrap.setVisibility(View.VISIBLE);
    }

    Views.animateAlpha(autoLockWrap, isEnabled ? 1f : 0f, 150l, AnimatorUtils.DECELERATE_INTERPOLATOR, isEnabled ? null : new AnimatorListenerAdapter() {
      @Override
      public void onAnimationEnd (Animator animation) {
        autoLockWrap.setVisibility(View.INVISIBLE);
      }
    });
  }

  private void updateAutoLockInfo () {
    if (nggramAdapter != null) {
      nggramAdapter.updateValuedSettingById(R.id.btn_passcode_auto); // NGgram M3E r6
      return;
    }
    if (autoLockView != null) {
      if (autoLockOptions == null) {
        autoLockOptions = Passcode.instance().getAutolockModeNames();
      }
      autoLockView.setData(autoLockOptions[Passcode.instance().getAutolockMode()]);
    }
  }

  private boolean lastEnabledStatus;

  public void updateEnabledStatus (boolean animated) {
    lastEnabledStatus = isPasscodeEnabled();
    if (nggramAdapter != null) { // NGgram M3E r6
      nggramAdapter.updateValuedSettingById(R.id.btn_passcode);
      nggramAdapter.updateValuedSettingById(R.id.btn_passcode_change);
      nggramSyncLockItems();
      return;
    }
    passcodeView.getToggler().setRadioEnabled(lastEnabledStatus, animated);
    if (animated) {
      changeView.setEnabledAnimated(lastEnabledStatus);
    } else {
      changeView.setEnabled(lastEnabledStatus);
    }
    updateAutolockVisibility(animated);
  }

  private boolean removedPasscodeItem;

  @Override
  public void onFocus () {
    super.onFocus();
    if (nggramCompose != null) {
      nggramCompose.onFocus();
    }
    if (specificChat != null) {
      chatPasscode = tdlib.chatPasscode(specificChat);
    }
    if (nggramAdapter != null) {
      nggramAdapter.updateValuedSettingById(R.id.btn_biometrics); // NGgram M3E r6
    } else {
      boolean biometricsEnabled = needUnlockWithBiometrics();
      biometricsView.getToggler().setRadioEnabled(biometricsEnabled, biometricsView.getVisibility() == View.VISIBLE && isFocused());
      biometricsView.setData(Lang.getMarkdownString(this, useStrongBiometrics(biometricsEnabled) ? R.string.BiometricsStrong : R.string.BiometricsWeak));
    }
    if (!removedPasscodeItem && isAttachedToNavigationController()) {
      removedPasscodeItem = true;
      if (isPasscodeEnabled()) {
        int index = stackSize() - 2;
        ViewController<?> c = stackItemAt(index);
        if (c instanceof PasscodeController) {
          destroyStackItemAt(index);
        }
      }
    }
    if (lastEnabledStatus != isPasscodeEnabled()) {
      UI.post(this, 150l);
    }
  }

  @Override
  public void run () {
    updateEnabledStatus(true);
  }

  @Override
  public void onPrepareToShow () {
    super.onPrepareToShow();
    checkItemsAvailability();
  }

  private void showPasscodeOptions (View v) {
    showPasscodeOptions(this, v, null, mode -> {
      PasscodeController c = new PasscodeController(context, tdlib);
      if (specificChat != null) {
        c.setArguments(new PasscodeController.Args(specificChat, chatPasscode, null));
      }
      c.setPasscodeMode(PasscodeController.MODE_SETUP);
      c.forceMode(mode);
      navigateTo(c);
    });
  }

  public void showPasscodeOptions (ViewController<?> context, View v, CharSequence info, RunnableInt callback) {
    boolean biometricsAvailable = BiometricAuthentication.isAvailable();
    int size = biometricsAvailable ? 5 : 4;
    IntList ids = new IntList(size);
    StringList strings = new StringList(size);
    IntList icons = new IntList(size);

    ids.append(R.id.btn_passcodeType_pin);
    strings.append(R.string.PasscodePIN);
    icons.append(R.drawable.vkryl_baseline_lock_pin_24);

    ids.append(R.id.btn_passcodeType_password);
    strings.append(R.string.login_Password);
    icons.append(R.drawable.mrgrigri_baseline_textbox_password_24);

    ids.append(R.id.btn_passcodeType_pattern);
    strings.append(R.string.PasscodePattern);
    icons.append(R.drawable.itsspelledhaley_baseline_lock_pattern_24);

    ids.append(R.id.btn_passcodeType_gesture);
    strings.append(R.string.PasscodeGesture);
    icons.append(R.drawable.baseline_gesture_24);

    if (biometricsAvailable) {
      ids.append(R.id.btn_passcodeType_biometrics);
      strings.append(BiometricAuthentication.ONLY_FINGERPRINT ? R.string.PasscodeFingerprint : R.string.PasscodeBiometrics);
      icons.append(R.drawable.baseline_fingerprint_24);
    }

    context.showOptions(info, ids.get(), strings.get(), null, icons.get(), (itemView, id) -> {
      int mode;
      if (id == R.id.btn_passcodeType_pin) {
        mode = Passcode.MODE_PINCODE;
      } else if (id == R.id.btn_passcodeType_password) {
        mode = Passcode.MODE_PASSWORD;
      } else if (id == R.id.btn_passcodeType_pattern) {
        mode = Passcode.MODE_PATTERN;
      } else if (id == R.id.btn_passcodeType_gesture) {
        mode = Passcode.MODE_GESTURE;
      } else if (id == R.id.btn_passcodeType_biometrics) {
        mode = Passcode.MODE_BIOMETRICS;
      } else {
        mode = 0;
      }
      if (mode == 0) {
        return true;
      }
      if (mode == Passcode.MODE_BIOMETRICS && (!BiometricAuthentication.isAvailable() || BiometricAuthentication.isMissingEnrolledData(useStrongBiometrics(false)))) {
        @StringRes int errorRes = BiometricAuthentication.ONLY_FINGERPRINT ? R.string.fingerprint_hint3 : R.string.biometrics_hint3;
        context.context().tooltipManager().builder(v).icon(R.drawable.baseline_error_24).show(tdlib, errorRes).hideDelayed();
        return true;
      }
      callback.runWithInt(mode);
      return true;
    });
  }

  @Override
  public void onClick (View v) {
    if (nggramAdapter != null) {
      nggramOnClick(v); // NGgram M3E r6
      return;
    }
    final int viewId = v.getId();
    if (viewId == R.id.btn_passcode) {
      boolean enabled = !isPasscodeEnabled();

      if (enabled) {
        showPasscodeOptions(v);
      } else {
        disablePasscode();
        updateEnabledStatus(true);
      }
    } else if (viewId == R.id.btn_passcode_change) {
      if (isPasscodeEnabled()) {
        showPasscodeOptions(v);
      }
    } else if (viewId == R.id.btn_biometrics) {
      if (biometricsView.getToggler().isEnabled()) {
        biometricsView.toggleRadio();
        biometricsView.setData(Lang.getMarkdownString(this, useStrongBiometrics(false) ? R.string.BiometricsStrong : R.string.BiometricsWeak));
        disableUnlockByBiometrics();
      } else if (!BiometricAuthentication.isAvailable() || BiometricAuthentication.isMissingEnrolledData(useStrongBiometrics(false))) {
        int errorRes = BiometricAuthentication.ONLY_FINGERPRINT ? R.string.fingerprint_hint3 : R.string.biometrics_hint3;
        context.tooltipManager().builder(v).icon(R.drawable.baseline_error_24).show(tdlib, errorRes).hideDelayed();
      } else {
        PasscodeController c = new PasscodeController(context, tdlib);
        if (specificChat != null) {
          c.setArguments(new PasscodeController.Args(specificChat, chatPasscode, null));
        }
        c.setPasscodeMode(PasscodeController.MODE_SETUP);
        c.setInBiometricsSetup();
        navigateTo(c);
      }
    } else if (viewId == R.id.btn_pattern) {
      setPasscodeVisible(!visibilityView.toggleRadio());
    } else if (viewId == R.id.btn_notificationContent) {
      if (notificationsView != null) {
        Passcode.instance().setDisplayNotifications(notificationsView.toggleRadio());
        TdlibManager.instance().onUpdateAllNotifications();
      }
    } else if (viewId == R.id.btn_screenCapture) {
      if (screenshotView != null) {
        Passcode.instance().setAllowScreenshots(screenshotView.toggleRadio());
        UI.checkDisallowScreenshots();
      }
    } else if (viewId == R.id.btn_passcodeCalls) {
      if (callsView != null) {
        Passcode.instance().setRequireForIncomingCalls(callsView.toggleRadio());
      }
    } else if (viewId == R.id.btn_passcode_auto) {
      showAutoLockOptions();
    }
  }

  private String[] autoLockOptions;

  private void showAutoLockOptions () {
    if (autoLockOptions == null) {
      autoLockOptions = Passcode.instance().getAutolockModeNames();
    }
    IntList ids = new IntList(autoLockOptions.length);
    for (int i = 0; i < autoLockOptions.length; i++) {
      ids.append(i);
    }
    showOptions(ids.get(), autoLockOptions, (itemView, id) -> {
      if (!isDestroyed()) {
        Passcode.instance().setAutolockMode(id);
        updateAutoLockInfo();
      }
      return true;
    });
  }

  @Override
  protected int getBackButton () {
    return BackHeaderButton.TYPE_BACK;
  }

  @Override
  public View getViewForApplyingOffsets () {
    if (nggramCompose != null && nggramCompose.getView() != null) {
      return nggramCompose.getView();
    }
    return nggramList != null ? nggramList : contentView;
  }

  @Override
  public void onBlur () {
    super.onBlur();
    if (nggramCompose != null) {
      nggramCompose.onBlur();
    }
  }

  @Override
  public boolean canSlideBackFrom (org.thunderdog.challegram.navigation.NavigationController navigationController, float x, float y) {
    if (nggramCompose != null && !nggramCompose.canSlideBackFrom(navigationController, x, y)) {
      return false;
    }
    return super.canSlideBackFrom(navigationController, x, y);
  }

  @Override
  public void destroy () {
    super.destroy();
    if (nggramCompose != null) {
      nggramCompose.destroy();
      nggramCompose = null;
    }
  }

  // NGgram: the universal settings search points at rows of the M3E list (the classic page: by view id)

  @Override
  public @Nullable RecyclerView nggramSearchList () {
    return nggramList;
  }

  @Override
  public @Nullable com.dpkydv.nggram.compose.tgx.TgxSettingsRenderer nggramSearchRenderer () {
    return nggramCompose;
  }

  // Settings

  private int getPasscodeMode () {
    if (specificChat != null) {
      return chatPasscode != null ? chatPasscode.mode : Passcode.MODE_NONE;
    } else {
      return Passcode.instance().getMode();
    }
  }

  private boolean isPasscodeEnabled () {
    if (specificChat != null) {
      return chatPasscode != null && chatPasscode.mode != Passcode.MODE_NONE;
    } else {
      return Passcode.instance().isEnabled();
    }
  }

  private boolean needUnlockWithBiometrics () {
    if (specificChat != null) {
      return chatPasscode != null && !StringUtils.isEmpty(chatPasscode.biometricsHash);
    } else {
      return Passcode.instance().needUnlockWithBiometrics();
    }
  }

  private boolean useStrongBiometrics (boolean biometricsEnabled) {
    if (biometricsEnabled) {
      if (specificChat != null) {
        return chatPasscode != null && chatPasscode.requireStrongBiometrics();
      } else {
        return Passcode.instance().useStrongBiometrics();
      }
    } else {
      return BiometricAuthentication.isStrongAvailable(false);
    }
  }

  private boolean isPasscodeVisible () {
    if (specificChat != null) {
      return chatPasscode == null || chatPasscode.isVisible();
    } else {
      return Passcode.instance().isVisible();
    }
  }

  private void disablePasscode () {
    if (specificChat != null) {
      chatPasscode = null;
      tdlib.setPasscode(specificChat, null);
    } else {
      Passcode.instance().disable();
    }
  }

  private void disableUnlockByBiometrics () {
    if (specificChat != null) {
      if (chatPasscode != null) {
        chatPasscode.biometricsHash = null;
        tdlib.setPasscode(specificChat, chatPasscode);
      }
    } else {
      Passcode.instance().disableUnlockByBiometrics();
    }
  }

  private void setPasscodeVisible (boolean isVisible) {
    if (specificChat != null) {
      if (chatPasscode != null) {
        chatPasscode.setIsVisible(isVisible);
        tdlib.setPasscode(specificChat, chatPasscode);
      }
    } else {
      Passcode.instance().setVisible(isVisible);
    }
  }

  private static void updateRtl (ViewGroup viewGroup) {
    if (viewGroup != null) {
      int childCount = viewGroup.getChildCount();
      for (int i = 0; i < childCount; i++) {
        View view = viewGroup.getChildAt(i);
        if (view instanceof TextView) {
          ((TextView) view).setGravity(Lang.gravity() | Gravity.CENTER_VERTICAL);
        } else if (view instanceof SettingView) {
          ((SettingView) view).checkRtl(true);
          view.invalidate();
        }
      }
    }
  }

  @Override
  protected void handleLanguageDirectionChange () {
    super.handleLanguageDirectionChange();
    if (nggramCompose != null) {
      nggramCompose.onLanguageChanged();
    }
    updateRtl(settingsList);
    updateRtl(autoLockWrap);
  }
}
