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
package com.dpkydv.nggram.layout;

import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.dpkydv.nggram.NggramReorder;
import com.dpkydv.nggram.NggramSettings;
import com.dpkydv.nggram.activity.NggramActivity;
import com.dpkydv.nggram.appearance.NggramChoice;
import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramMenuEditor;
import com.dpkydv.nggram.compose.NggramComposeController;
import com.dpkydv.nggram.compose.NggramPage;

import org.thunderdog.challegram.BaseActivity;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.core.Lang;
import org.thunderdog.challegram.navigation.MenuMoreWrap;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.PopupLayout;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.core.lambda.RunnableBool;

/**
 * NGgram: holding Settings in the bottom bar opens the bar's own menu there: Arrange tabs, the photo in the bar or beside
 * it, Glide, the colors and what scrolling does to it. As every menu of the bar it opens under the finger, which slides on onto a row and lets go there
 * ({@link NggramSlideMenu}). Arrange tabs turns the menu into its editor ({@link NggramMenuEditor}) above the bar, and the bar
 * shows every change at once. The same settings as Chat list › Navigation bar has; in the classic design the bar has only
 * its tabs to arrange.
 */
final class NggramNavBarMenu {
  private NggramNavBarMenu () { }

  /**
   * Whether holding {@code dest} opens the menu: Settings, or while it is no tab, each tab that has no menu of its own (the
   * toolbar's Feed has one, and never asks here). With only Chats and Profile the bar's settings page is left.
   */
  static boolean opensFrom (int dest, boolean hasSettings) {
    return dest == NggramNavRail.DEST_SETTINGS ||
      !hasSettings && dest != NggramNavRail.DEST_CHATS && dest != NggramNavToolbar.DEST_PROFILE;
  }

  /**
   * {@code c}: the screen in front; {@code bar}: what the editor stays clear of; {@code onArranging}: whether the tabs are
   * being arranged. Null: it can't open now.
   */
  @Nullable
  static PopupLayout show (@NonNull BaseActivity activity, @NonNull ViewController<?> c, @NonNull View bar, @Nullable RunnableBool onArranging) {
    final NggramSettings settings = NggramSettings.instance();
    final ViewController.Options.Builder b = new ViewController.Options.Builder();
    b.item(row(R.id.btn_nggramNavArrange, R.string.NggramNavArrange, R.drawable.baseline_drag_handle_24, false));
    if (NggramExpressive.isEnabled()) {
      b.item(ViewController.OptionItem.SEPARATOR);
      b.item(row(R.id.btn_nggramNavBarProfile, R.string.NggramNavPhotoBeside, R.drawable.baseline_account_circle_24, settings.navProfile() == NggramSettings.NAV_PROFILE_BUTTON));
      b.item(row(R.id.btn_nggramNavGlide, R.string.NggramNavGlideHold, R.drawable.baseline_gesture_24, settings.navGlide()));
      b.item(row(R.id.btn_nggramNavBarStyle, R.string.NggramNavVibrant, R.drawable.baseline_palette_24, settings.navStyle() == NggramSettings.NAV_STYLE_VIBRANT));
      b.item(ViewController.OptionItem.SEPARATOR);
      final int scroll = settings.navScroll();
      b.item(row(R.id.btn_nggramNavScrollHide, R.string.NggramNavScrollHides, 0, scroll == NggramSettings.NAV_SCROLL_HIDE));
      b.item(row(R.id.btn_nggramNavScrollShrink, R.string.NggramNavScrollShrinks, 0, scroll == NggramSettings.NAV_SCROLL_SHRINK));
      b.item(row(R.id.btn_nggramNavScrollCollapse, R.string.NggramNavScrollCollapses, 0, scroll == NggramSettings.NAV_SCROLL_COLLAPSE));
      b.item(ViewController.OptionItem.SEPARATOR);
    }
    b.item(row(R.id.btn_nggramBottomNav, R.string.NggramNavBarSettings, R.drawable.baseline_settings_24, false));
    final ViewController.Options options = b.build();
    final NggramMenuEditor.Model tabs = new Tabs(activity, bar, onArranging);
    options.nggramEditor = tabs; // holding a row, as in the other menus
    return c.showOptions(options, (itemView, id) -> {
      if (id == R.id.btn_nggramNavArrange) {
        final MenuMoreWrap card = Views.findAncestor(itemView, MenuMoreWrap.class, false);
        if (card != null) {
          return !NggramMenuEditor.open(card, NggramExpressive.isEnabled() ? Screen.dp(MenuMoreWrap.PADDING) : 0, false, NggramMenuEditor.DIM_NONE, tabs); // it takes the card's place and closes it
        }
        NggramMenuEditor.open(bar, 0, false, NggramMenuEditor.DIM_NONE, tabs); // a sheet slides away, the editor comes out of the bar
        return true;
      }
      if (id == R.id.btn_nggramNavBarProfile) {
        // Out of the bar, or back into it (also when it was hidden: it comes back beside the bar)
        NggramNavToolbar.setProfilePlace(settings.navProfile() == NggramSettings.NAV_PROFILE_BUTTON ? NggramSettings.NAV_PROFILE_TAB : NggramSettings.NAV_PROFILE_BUTTON);
      } else if (id == R.id.btn_nggramNavGlide) {
        settings.setNavGlide(!settings.navGlide());
      } else if (id == R.id.btn_nggramNavBarStyle) {
        settings.setNavStyle(settings.navStyle() == NggramSettings.NAV_STYLE_VIBRANT ? NggramSettings.NAV_STYLE_STANDARD : NggramSettings.NAV_STYLE_VIBRANT);
      } else if (id == R.id.btn_nggramNavScrollHide) {
        settings.setNavScroll(NggramSettings.NAV_SCROLL_HIDE);
      } else if (id == R.id.btn_nggramNavScrollShrink) {
        settings.setNavScroll(NggramSettings.NAV_SCROLL_SHRINK);
      } else if (id == R.id.btn_nggramNavScrollCollapse) {
        settings.setNavScroll(NggramSettings.NAV_SCROLL_COLLAPSE);
      } else if (id == R.id.btn_nggramBottomNav) {
        if (!c.isDestroyed()) {
          c.navigateTo(NggramComposeController.create(activity, c.tdlib(), NggramPage.NAV_BAR));
        }
        return true;
      }
      update(activity);
      return true;
    });
  }

  private static ViewController.OptionItem row (int id, @StringRes int name, @DrawableRes int icon, boolean isOn) {
    final ViewController.OptionItem item = new ViewController.OptionItem(id, Lang.getString(name), ViewController.OptionColor.NORMAL, icon);
    if (isOn) {
      item.nggramTrailing = NggramChoice.check();
    }
    return item;
  }

  private static void update (BaseActivity activity) {
    final NggramTwoPane panes = activity.nggramTwoPane();
    if (panes != null) {
      panes.update();
    }
  }

  /** The bar's tabs as the editor's options: in the bar, or hidden. */
  private static final class Tabs implements NggramMenuEditor.Model {
    private final BaseActivity activity;
    private final View bar;
    private final @Nullable RunnableBool onArranging;

    Tabs (BaseActivity activity, View bar, @Nullable RunnableBool onArranging) {
      this.activity = activity;
      this.bar = bar;
      this.onArranging = onArranging;
    }

    @Override
    public void onArranging (boolean isArranging) {
      if (onArranging != null) {
        onArranging.runWithBool(isArranging);
      }
    }

    @Override
    public View beside () {
      return bar;
    }

    @Override
    public int title () {
      return R.string.NggramNavArrange;
    }

    @Override
    public int partName (int place) {
      return place == NggramMenuEditor.IN_MENU ? R.string.NggramNavBarProfileTab : 0; // "In the bar"
    }

    @Override
    public int resetName (boolean again) {
      return again ? R.string.NggramNavResetTabsAgain : R.string.NggramNavResetTabs;
    }

    @Override
    public int emptyHint (int place) {
      return R.string.NggramNavArrangeEmpty;
    }

    @Override
    public boolean hasMore () {
      return false;
    }

    @NonNull
    @Override
    public List<NggramMenuEditor.Item> items () {
      final NggramSettings settings = NggramSettings.instance();
      final boolean m3 = NggramExpressive.isEnabled();
      final int[] shown = m3 ? NggramNavToolbar.tabDests() : NggramNavBar.classicDestinations();
      final List<NggramMenuEditor.Item> items = new ArrayList<>();
      for (String key : NggramNavToolbar.orderedKeys()) {
        final int dest = NggramNavToolbar.destOf(key);
        if (dest == NggramNavToolbar.DEST_ACTIVITY && !NggramActivity.isOn()) {
          continue;
        }
        if (dest == NggramNavToolbar.DEST_PROFILE && (!m3 || settings.navProfile() == NggramSettings.NAV_PROFILE_BUTTON)) {
          continue; // the classic bar has no photo; beside the bar it is no tab
        }
        items.add(new NggramMenuEditor.Item(key, NggramNavToolbar.tabTitle(key), NggramNavToolbar.tabIcon(key), NggramMenuEditor.IN_MENU,
          NggramChoice.indexOf(shown, dest) != -1 ? NggramMenuEditor.IN_MENU : NggramMenuEditor.HIDDEN, false, dest != NggramNavToolbar.DEST_CHATS));
      }
      return items;
    }

    @Override
    public int refusal (@NonNull NggramMenuEditor.Item item, int place, @NonNull List<NggramMenuEditor.Item> items) {
      if (place == item.place) {
        return 0;
      }
      int count = 0;
      for (NggramMenuEditor.Item other : items) {
        if (other.place != NggramMenuEditor.HIDDEN) {
          count++;
        }
      }
      if (place == NggramMenuEditor.HIDDEN) {
        return count <= NggramNavToolbar.MIN_TABS ? R.string.NggramNavBarMin : 0;
      }
      return count >= NggramNavToolbar.MAX_TABS ? R.string.NggramNavBarMax : 0;
    }

    @Override
    public void save (@NonNull List<NggramMenuEditor.Item> items) {
      final NggramSettings settings = NggramSettings.instance();
      for (NggramMenuEditor.Item item : items) {
        final int dest = NggramNavToolbar.destOf(item.key);
        final boolean on = item.place != NggramMenuEditor.HIDDEN;
        if (dest == NggramNavToolbar.DEST_CHATS) {
          continue;
        }
        if (dest == NggramNavToolbar.DEST_PROFILE) {
          if (on != (settings.navProfile() == NggramSettings.NAV_PROFILE_TAB)) {
            settings.setNavProfile(on ? NggramSettings.NAV_PROFILE_TAB : NggramSettings.NAV_PROFILE_OFF);
          }
        } else if (on != ((settings.navTabs() & (1 << dest)) != 0)) {
          settings.setNavTabOn(dest, on);
        }
      }
      NggramMenuEditor.saveOrder(NggramReorder.NAV_BAR, NggramNavToolbar.orderedKeys(), NggramNavToolbar.DEFAULT_ORDER, items);
      update(activity);
    }

    /** The tabs only: Glide, the colors and scrolling are the menu's. */
    @Override
    public void reset () {
      final NggramSettings settings = NggramSettings.instance();
      NggramReorder.reset(NggramReorder.NAV_BAR);
      for (String key : NggramNavToolbar.DEFAULT_ORDER) {
        final int dest = NggramNavToolbar.destOf(key);
        if (dest != NggramNavToolbar.DEST_CHATS && dest != NggramNavToolbar.DEST_PROFILE) {
          settings.setNavTabOn(dest, (NggramSettings.NAV_TABS_DEFAULT & (1 << dest)) != 0);
        }
      }
      if (NggramExpressive.isEnabled() && settings.navProfile() == NggramSettings.NAV_PROFILE_OFF) {
        settings.setNavProfile(NggramSettings.NAV_PROFILE_TAB); // beside the bar it is no tab: that stays
      }
      update(activity);
    }

    @Override
    public void reopen () { } // the bar is there
  }
}
