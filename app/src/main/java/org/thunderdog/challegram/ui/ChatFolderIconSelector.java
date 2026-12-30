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
 * File created on 16/01/2023
 */
package org.thunderdog.challegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.drinkless.tdlib.TdApi;
import org.thunderdog.challegram.R;
import org.thunderdog.challegram.data.TD;
import org.thunderdog.challegram.navigation.ViewController;
import org.thunderdog.challegram.support.RippleSupport;
import org.thunderdog.challegram.support.ViewSupport;
import org.thunderdog.challegram.theme.ColorId;
import org.thunderdog.challegram.theme.Theme;
import org.thunderdog.challegram.tool.Drawables;
import org.thunderdog.challegram.tool.Paints;
import org.thunderdog.challegram.tool.Screen;
import org.thunderdog.challegram.tool.Views;
import org.thunderdog.challegram.widget.PopupLayout;
import org.thunderdog.challegram.widget.ShadowView;

import java.util.ArrayList;
import java.util.List;

import me.vkryl.android.widget.FrameLayoutFix;
import me.vkryl.core.StringUtils;
import tgx.td.Td;

public class ChatFolderIconSelector {

  private final Context context;
  private final Delegate delegate;
  private final View popupView;
  private final GridLayoutManager layoutManager;
  private final @Nullable String selectedIconName;

  private PopupLayout popupLayout;

  // NGgram M3E: an M3 modal sheet (28dp top corners and the drag handle on the sheet color, at most 640dp wide, a
  // titleLarge "Folder icon" title) holding an adaptive grid of 48dp icon toggle buttons in 64dp cells: the selected
  // one in secondaryContainer under onSecondaryContainer, its shape springing from 16dp corners to full. Icons come
  // through the icon pack. It closes on a choice, a tap outside or a drag down.
  private final boolean nggram = com.dpkydv.nggram.appearance.NggramExpressive.isEnabled();
  private static final float NGGRAM_CELL = 64f, NGGRAM_BUTTON = 48f, NGGRAM_SIDE = 16f, NGGRAM_TITLE_AREA = 64f, NGGRAM_BOTTOM = 16f;
  private @Nullable String nggramChosenIconName;

  public ChatFolderIconSelector (ViewController<?> owner, @Nullable String selectedIconName, boolean isDefault, Delegate delegate) {
    this.context = owner.context();
    this.delegate = delegate;
    this.selectedIconName = selectedIconName;

    List<ListItem> items = new ArrayList<>(TD.ICON_NAMES.length);
    for (String iconName : TD.ICON_NAMES) {
      items.add(new ListItem(ListItem.TYPE_CUSTOM_SINGLE, 0, TD.iconByName(iconName, 0), 0).setStringValue(iconName));
    }
    SettingsAdapter popupAdapter = new SettingsAdapter(owner, null, owner) {
      @Override
      protected SettingHolder initCustom (ViewGroup parent) {
        if (nggram) {
          return new SettingHolder(nggramNewCell(parent.getContext()));
        }
        ImageView imageView = new ImageView(parent.getContext()) {
          @Override
          protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
            int size = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(size, size);
          }

          @Override
          protected void onDraw (Canvas canvas) {
            ListItem item = (ListItem) getTag();
            String iconName = item.getStringValue();
            if (isSelectedIcon(iconName)) {
              canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, Screen.dp(24f), Paints.fillingPaint(Theme.fillingColor()));
            }
            super.onDraw(canvas);
          }
        };
        imageView.setScaleType(ImageView.ScaleType.CENTER);
        Views.setClickable(imageView);
        imageView.setOnClickListener(v -> {
          ListItem item = (ListItem) imageView.getTag();
          String iconName = item.getStringValue();
          TdApi.ChatFolderIcon icon = !StringUtils.isEmpty(iconName) ? new TdApi.ChatFolderIcon(iconName) : null;
          delegate.onIconClick(icon);
          hide(/* animated */ true);
        });
        RippleSupport.setTransparentSelector(imageView);
        return new SettingHolder(imageView);
      }

      @Override
      protected void setCustom (ListItem item, SettingHolder holder, int position) {
        if (nggram) {
          nggramBindCell(owner, (ImageView) holder.itemView, item, isDefault, false);
          return;
        }
        ImageView imageView = (ImageView) holder.itemView;
        int iconResource = item.getIconResource();
        if (iconResource != 0) {
          imageView.setImageDrawable(Drawables.get(imageView.getResources(), iconResource));
          String iconName = item.getStringValue();
          boolean isSelected = !isDefault && isSelectedIcon(iconName);
          int iconColorId = isSelected ? ColorId.iconActive : ColorId.icon;
          imageView.setColorFilter(Theme.getColor(iconColorId));
          owner.removeThemeListenerByTarget(imageView);
          owner.addThemeFilterListener(imageView, iconColorId);
        } else {
          imageView.setImageDrawable(null);
        }
      }
    };

    layoutManager = new GridLayoutManager(context, computeSpanCount(Screen.currentWidth()));
    popupAdapter.setItems(items, false);
    RecyclerView recyclerView = new RecyclerView(context);
    recyclerView.setLayoutManager(layoutManager);
    recyclerView.setAdapter(popupAdapter);
    if (nggram) {
      recyclerView.setItemAnimator(null);
      recyclerView.setOverScrollMode(View.OVER_SCROLL_NEVER);
      this.popupView = nggramBuildSheet(owner, recyclerView);
      return;
    }
    ViewSupport.setThemedBackground(recyclerView, ColorId.background);

    ShadowView shadowView = new ShadowView(context);
    shadowView.setSimpleTopShadow(true);
    owner.addThemeInvalidateListener(shadowView);

    FrameLayoutFix popupView = new FrameLayoutFix(context);
    popupView.addView(shadowView, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(7f), Gravity.TOP));
    popupView.addView(recyclerView, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP, 0, Screen.dp(7f), 0, 0));
    popupView.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    this.popupView = popupView;
  }

  public void show () {
    int itemCount = layoutManager.getItemCount();
    int spanCount = layoutManager.getSpanCount();
    int rowCount = (itemCount + spanCount - 1) / spanCount;
    int popupHeight = nggram ?
      Screen.dp(NGGRAM_TITLE_AREA + NGGRAM_BOTTOM) + rowCount * Screen.dp(NGGRAM_CELL) : // NGgram M3E: the sheet's height
      rowCount * (Screen.currentWidth() / spanCount) + Screen.dp(7f);

    popupLayout = new PopupLayout(context) {
      @Override
      protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
        int popupWidth = getDefaultSize(Screen.currentWidth(), widthMeasureSpec);
        layoutManager.setSpanCount(computeSpanCount(popupWidth));
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      }
    };
    popupLayout.init(true);
    popupLayout.setShowListener(popup -> delegate.onShow());
    popupLayout.setDismissListener(popup -> delegate.onDismiss());
    popupLayout.setHideKeyboard();
    popupLayout.setNeedRootInsets();
    if (nggram) {
      popupLayout.nggramSetSheetDrag(true); // NGgram M3E: the shared sheet drag (NggramSheetDrag), the scrim following it
    }
    popupLayout.showSimplePopupView(popupView, popupHeight);
  }

  public void hide (boolean animated) {
    if (popupLayout != null) {
      popupLayout.hideWindow(animated);
      popupLayout = null;
    }
  }

  private int computeSpanCount (int width) {
    if (nggram) {
      // NGgram M3E: 64dp cells across the sheet (at most 640dp wide) less its 16dp sides
      int sheetWidth = com.dpkydv.nggram.appearance.NggramM3Sheets.sheetWidth(width) - Screen.dp(NGGRAM_SIDE) * 2;
      return Math.max(sheetWidth / Screen.dp(NGGRAM_CELL), 4);
    }
    int itemSize = Screen.dp(56f);
    return Math.max(width / itemSize, 3);
  }

  // NGgram M3E: the sheet

  private View nggramNewCell (Context context) {
    ImageView imageView = new ImageView(context);
    imageView.setScaleType(ImageView.ScaleType.CENTER);
    imageView.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(NGGRAM_CELL)));
    Views.setClickable(imageView);
    // a 48dp icon toggle button: no container at rest (16dp corners), secondaryContainer and full corners selected
    com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable button = com.dpkydv.nggram.appearance.NggramExpressive.attachPressMorph(imageView, 0, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_L, com.dpkydv.nggram.appearance.NggramExpressive.CORNER_S);
    button.setSize(NGGRAM_BUTTON, NGGRAM_BUTTON, Gravity.CENTER);
    imageView.setTag(R.id.nggram_r6b6_status, button);
    imageView.setOnClickListener(v -> {
      Object tag = v.getTag();
      if (!(tag instanceof ListItem)) {
        return;
      }
      String iconName = ((ListItem) tag).getStringValue();
      nggramChosenIconName = iconName;
      RecyclerView parent = v.getParent() instanceof RecyclerView ? (RecyclerView) v.getParent() : null;
      if (parent != null) {
        // the choice springs into the selected shape while the sheet goes away
        for (int i = 0; i < parent.getChildCount(); i++) {
          View child = parent.getChildAt(i);
          if (child instanceof ImageView && child.getTag() instanceof ListItem) {
            nggramBindCell(null, (ImageView) child, (ListItem) child.getTag(), false, true);
          }
        }
      }
      TdApi.ChatFolderIcon icon = !StringUtils.isEmpty(iconName) ? new TdApi.ChatFolderIcon(iconName) : null;
      delegate.onIconClick(icon);
      hide(/* animated */ true);
    });
    return imageView;
  }

  private void nggramBindCell (@Nullable ViewController<?> owner, ImageView imageView, ListItem item, boolean isDefault, boolean animated) {
    int iconResource = item.getIconResource();
    String iconName = item.getStringValue();
    boolean isSelected = nggramChosenIconName != null ? isSameIcon(nggramChosenIconName, iconName) : !isDefault && isSelectedIcon(iconName);
    if (!animated) {
      imageView.setImageDrawable(iconResource != 0 ? Drawables.get(imageView.getResources(), iconResource) : null);
      imageView.setContentDescription(iconName);
    }
    Object tag = imageView.getTag(R.id.nggram_r6b6_status);
    if (tag instanceof com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable) {
      com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable button = (com.dpkydv.nggram.appearance.NggramExpressive.MorphDrawable) tag;
      if (isSelected) {
        button.setColorRole(com.dpkydv.nggram.appearance.NggramExpressive.SECONDARY_CONTAINER);
      } else {
        button.setColor(0);
      }
      button.setCornerTarget(isSelected ? com.dpkydv.nggram.appearance.NggramExpressive.CORNER_FULL : Float.NaN, animated);
    }
    int iconColorId = isSelected ? ColorId.fillingActiveContent : ColorId.icon;
    imageView.setColorFilter(Theme.getColor(iconColorId));
    if (owner != null) {
      owner.removeThemeListenerByTarget(imageView);
      owner.addThemeFilterListener(imageView, iconColorId);
    }
  }

  private View nggramBuildSheet (ViewController<?> owner, RecyclerView recyclerView) {
    final int side = Screen.dp(NGGRAM_SIDE);
    recyclerView.setPadding(side, 0, side, Screen.dp(NGGRAM_BOTTOM));
    recyclerView.setClipToPadding(false);

    android.widget.TextView title = new android.widget.TextView(context) {
      @Override
      protected void onDraw (android.graphics.Canvas c) {
        final int color = com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE);
        if (getCurrentTextColor() != color) {
          setTextColor(color);
        }
        super.onDraw(c);
      }
    };
    com.dpkydv.nggram.appearance.NggramExpressive.applyText(title, com.dpkydv.nggram.appearance.NggramExpressive.TS_TITLE_L, false);
    title.setTextColor(com.dpkydv.nggram.appearance.NggramExpressive.color(com.dpkydv.nggram.appearance.NggramExpressive.ON_SURFACE));
    title.setSingleLine(true);
    title.setEllipsize(android.text.TextUtils.TruncateAt.END);
    title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    title.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
    title.setText(org.thunderdog.challegram.core.Lang.getString(R.string.NggramR6B6FolderIcon));
    title.setPadding(Screen.dp(24f), Screen.dp(20f), Screen.dp(24f), 0);
    owner.addThemeInvalidateListener(title);

    android.widget.LinearLayout sheet = new android.widget.LinearLayout(context);
    sheet.setOrientation(android.widget.LinearLayout.VERTICAL);
    sheet.setBackground(new com.dpkydv.nggram.appearance.NggramR6B6Lists.SheetDrawable());
    sheet.addView(title, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Screen.dp(NGGRAM_TITLE_AREA)));
    sheet.addView(recyclerView, new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    owner.addThemeInvalidateListener(sheet);

    NggramSheetFrame frame = new NggramSheetFrame(context, sheet);
    frame.addView(sheet, FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    frame.setLayoutParams(FrameLayoutFix.newParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    return frame;
  }

  /**
   * The frame PopupLayout slides in and out; the sheet in it is at most 640dp wide and centred. Its drag is the shared
   * sheet drag of PopupLayout (NggramSheetDrag, turned on in show()): the frame moves with the scrim fading, far or fast
   * enough down it closes, otherwise it springs back.
   */
  private static final class NggramSheetFrame extends FrameLayoutFix {
    private final View sheet;

    NggramSheetFrame (Context context, View sheet) {
      super(context);
      this.sheet = sheet;
    }

    @Override
    protected void onMeasure (int widthMeasureSpec, int heightMeasureSpec) {
      ViewGroup.LayoutParams params = sheet.getLayoutParams();
      if (params != null && MeasureSpec.getMode(widthMeasureSpec) != MeasureSpec.UNSPECIFIED) {
        int width = com.dpkydv.nggram.appearance.NggramM3Sheets.sheetWidth(MeasureSpec.getSize(widthMeasureSpec));
        if (params.width != width) {
          params.width = width;
        }
      }
      super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    @Override
    public boolean onTouchEvent (android.view.MotionEvent e) {
      // a touch on the sheet nothing in it took (its title) stays on the sheet: it neither closes it nor reaches the
      // scrim, and still drags it (PopupLayout intercepts the drag)
      final boolean onSheet = e.getY() >= sheet.getTop() + sheet.getTranslationY() && e.getX() >= sheet.getLeft() && e.getX() < sheet.getRight();
      return onSheet || super.onTouchEvent(e);
    }
  }

  private boolean isSelectedIcon (@Nullable String iconName) {
    return isSameIcon(selectedIconName, iconName);
  }

  private static boolean isSameIcon (@Nullable String a, @Nullable String b) {
    return StringUtils.equalsOrBothEmpty(a, b) || (isFolderIcon(a) && isFolderIcon(b));
  }

  private static boolean isFolderIcon (@Nullable String iconName) {
    return StringUtils.isEmpty(iconName) || "Custom".equals(iconName);
  }

  public interface Delegate {
    void onIconClick (@Nullable TdApi.ChatFolderIcon icon);

    default void onShow () {}

    default void onDismiss () {}
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, TdApi.ChatFolder chatFolder, Delegate delegate) {
    TdApi.ChatFolderIcon icon = chatFolder.icon;
    boolean isDefault = false;
    if (Td.isEmpty(icon)) {
      icon = owner.tdlib().chatFolderIcon(chatFolder);
      isDefault = true;
    }
    return show(owner, icon, isDefault, delegate);
  }

  public static ChatFolderIconSelector show (ViewController<?> owner, @Nullable TdApi.ChatFolderIcon selectedIcon, boolean isDefault, Delegate delegate) {
    String iconName = selectedIcon != null && !StringUtils.isEmpty(selectedIcon.name) ? selectedIcon.name : null;
    ChatFolderIconSelector selector = new ChatFolderIconSelector(owner, iconName, isDefault || StringUtils.isEmpty(iconName), delegate);
    selector.show();
    return selector;
  }
}
