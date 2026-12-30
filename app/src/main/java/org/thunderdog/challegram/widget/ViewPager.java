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
 * File created on 27/02/2017
 */
package org.thunderdog.challegram.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;

import androidx.annotation.CheckResult;
import androidx.annotation.Nullable;

import com.dpkydv.nggram.appearance.NggramExpressive;
import com.dpkydv.nggram.appearance.NggramPagerScroller;

import org.thunderdog.challegram.Log;

import me.vkryl.core.MathUtils;

public class ViewPager extends androidx.viewpager.widget.ViewPager {
  public ViewPager (Context context) {
    super(context);
    nggramInstallScroller(context);
  }

  public ViewPager (Context context, AttributeSet attrs) {
    super(context, attrs);
    nggramInstallScroller(context);
  }

  // NGgram: Expressive design settles pages on a spring with the finger's velocity.

  private NggramPagerScroller nggramScroller;
  private VelocityTracker nggramVelocityTracker;
  private int nggramMaxFling;

  /** NGgram: settle on a fixed spring (no fling velocity), see {@link NggramPagerScroller#setFixedSpring}. */
  public void nggramSetFixedSpring (float stiffness, float damping) {
    if (nggramScroller != null) {
      nggramScroller.setFixedSpring(stiffness, damping);
    }
  }

  private void nggramInstallScroller (Context context) {
    if (!NggramExpressive.isEnabled()) {
      return;
    }
    try {
      java.lang.reflect.Field field = androidx.viewpager.widget.ViewPager.class.getDeclaredField("mScroller");
      field.setAccessible(true);
      NggramPagerScroller scroller = new NggramPagerScroller(context, this);
      field.set(this, scroller);
      nggramScroller = scroller;
      nggramMaxFling = ViewConfiguration.get(context).getScaledMaximumFlingVelocity();
    } catch (Throwable t) {
      Log.w(t);
      nggramScroller = null;
    }
  }

  @Override
  public boolean dispatchTouchEvent (MotionEvent ev) {
    if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
      nggramReservedSide = 0;
      nggramReservedX = ev.getX();
      nggramReservedY = ev.getY();
    }
    if (nggramPastEnd != null && nggramTrackPastEnd(ev)) {
      return true; // NGgram M3E: the drag went on past the last page: the toolbar's tab pager has it
    }
    if (nggramScroller != null) {
      nggramTrackVelocity(ev);
    }
    return super.dispatchTouchEvent(ev);
  }

  /** A child (a chat's row with its own swipe) takes the sideways drags of this gesture that go to {@code side} (-1 left, 1 right). */
  private int nggramReservedSide;
  private float nggramReservedX, nggramReservedY;

  /** Called by the child as the finger goes down: the pages, and the tab after the last one, leave such a drag to it. */
  public void nggramReserveSwipe (int side) {
    nggramReservedSide = side;
    if (side < 0) {
      nggramPastEndTracking = false;
    } else {
      nggramPastStartTracking = false;
    }
  }

  private boolean nggramIsReserved (MotionEvent ev) {
    final float dx = ev.getX() - nggramReservedX;
    return nggramReservedSide != 0 && dx * nggramReservedSide > 0f && Math.abs(dx) >= Math.abs(ev.getY() - nggramReservedY);
  }

  // NGgram M3E: a drag on past the last page (the chat list's last folder, or Calls without folders) goes on to the
  // floating navigation toolbar's next tab, as seamless as the pages: past the touch slop the pager lets go (its own
  // drag is cancelled) and the toolbar's tab pager moves the chat list and the next tab's screen with the finger. The
  // pages always come first: only from the last page at rest, leftwards. Left to right languages only.

  public interface NggramPastEndListener {
    /** A drag past the last page may begin now (the toolbar on screen with a tab after this one). */
    boolean nggramCanSwipePastEnd ();

    /** The drag goes on past the last page: true once the next tab's screen moves with it. */
    boolean nggramBeginPastEnd ();

    /** The finger moved {@code dx} (px, negative: on, leftwards) since the drag began. */
    void nggramDragPastEnd (float dx);

    /** Released ({@code cancel}: taken away), {@code velocityX} in px/s. */
    void nggramEndPastEnd (float dx, float velocityX, boolean cancel);

    /** A drag back past the first page may begin now (a tab before this one). The same drag and end follow. */
    default boolean nggramCanSwipePastStart () {
      return false;
    }

    /** The drag goes back past the first page: true once the previous tab's screen moves with it. */
    default boolean nggramBeginPastStart () {
      return false;
    }
  }

  private @Nullable NggramPastEndListener nggramPastEnd;
  /** A press that may go on past the last page; past the slop the toolbar's drag (nggramPastEndActive). */
  private boolean nggramPastEndTracking, nggramPastEndActive;
  /** A press on the first page that may go back past it, to the tab before (the same drag once active). */
  private boolean nggramPastStartTracking;
  /** In screen coordinates: the chat list moves with the drag, its own coordinates with it. */
  private float nggramPastEndX, nggramPastEndY;
  private @Nullable VelocityTracker nggramPastEndVelocity;
  /** The pager's own drag runs (its scroll state): only then is the gesture the pager's, not a child's (a list's row). */
  private boolean nggramDragging;
  private boolean nggramStateListened;

  public void nggramSetPastEndListener (@Nullable NggramPastEndListener listener) {
    this.nggramPastEnd = listener;
    if (listener != null && !nggramStateListened) {
      nggramStateListened = true;
      super.addOnPageChangeListener(new SimpleOnPageChangeListener() {
        @Override
        public void onPageScrollStateChanged (int state) {
          nggramDragging = state == SCROLL_STATE_DRAGGING;
        }
      });
    }
  }

  private void nggramAddPastEndMovement (MotionEvent ev) {
    if (nggramPastEndVelocity == null) {
      return;
    }
    final MotionEvent raw = MotionEvent.obtain(ev);
    raw.offsetLocation(ev.getRawX() - ev.getX(), ev.getRawY() - ev.getY());
    nggramPastEndVelocity.addMovement(raw);
    raw.recycle();
  }

  /** A child took this gesture (requestDisallowInterceptTouchEvent): a one-page swipe on leaves it alone. */
  private boolean nggramChildClaimed;

  @Override
  public void requestDisallowInterceptTouchEvent (boolean disallowIntercept) {
    if (disallowIntercept) {
      nggramChildClaimed = true;
    }
    super.requestDisallowInterceptTouchEvent(disallowIntercept);
  }

  private boolean nggramSinglePage () {
    androidx.viewpager.widget.PagerAdapter adapter = getAdapter();
    return adapter != null && adapter.getCount() == 1;
  }

  /** On the last page, at rest (not between two pages). */
  private boolean nggramOnLastPage () {
    androidx.viewpager.widget.PagerAdapter adapter = getAdapter();
    return adapter != null && adapter.getCount() > 0 && getCurrentItem() == adapter.getCount() - 1 && getWidth() > 0 && getScrollX() == getCurrentItem() * (getWidth() + getPageMargin());
  }

  /** True: the event is the toolbar drag's (the pager doesn't see it). */
  private boolean nggramTrackPastEnd (MotionEvent ev) {
    final NggramPastEndListener listener = nggramPastEnd;
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        if (nggramPastEndActive) {
          listener.nggramEndPastEnd(0f, 0f, true); // the last gesture's end never came: back to the chat list
        }
        nggramPastEndActive = false;
        nggramChildClaimed = false;
        // One page only (no folders, or folders hidden): the pager has nothing to drag, so the swipe on is ours alone
        nggramPastEndTracking = (pagingEnabled || nggramSinglePage()) && !org.thunderdog.challegram.core.Lang.rtl() && nggramOnLastPage() && listener.nggramCanSwipePastEnd();
        nggramPastStartTracking = !org.thunderdog.challegram.core.Lang.rtl() && nggramOnFirstPage() && listener.nggramCanSwipePastStart();
        nggramPastEndX = ev.getRawX();
        nggramPastEndY = ev.getRawY();
        if (nggramPastEndVelocity != null) {
          nggramPastEndVelocity.clear();
        }
        if (nggramPastEndTracking || nggramPastStartTracking) {
          if (nggramPastEndVelocity == null) {
            nggramPastEndVelocity = VelocityTracker.obtain();
          }
          nggramAddPastEndMovement(ev);
        }
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        if (nggramPastEndTracking || nggramPastStartTracking || nggramPastEndActive) {
          nggramAddPastEndMovement(ev);
        }
        if (nggramPastEndActive) {
          listener.nggramDragPastEnd(ev.getRawX() - nggramPastEndX);
          return true;
        }
        final float dx = ev.getRawX() - nggramPastEndX, dy = ev.getRawY() - nggramPastEndY;
        final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        if (nggramPastStartTracking) {
          // Back past the first page: the pager has nothing to drag that way, so a clearly rightward move (twice the
          // slop) that no child claimed goes to the tab before
          if (nggramChildClaimed || dx < -slop || (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx))) {
            nggramPastStartTracking = false;
          } else if (dx > slop * 2 && Math.abs(dy) <= dx / 2f) {
            nggramPastStartTracking = false;
            nggramPastEndTracking = false;
            if (!nggramOnFirstPage() || !listener.nggramBeginPastStart()) {
              return false;
            }
            return nggramActivatePastDrag(ev);
          }
        }
        if (!nggramPastEndTracking) {
          return false;
        }
        if (Math.abs(dy) > slop && Math.abs(dy) > Math.abs(dx)) {
          nggramPastEndTracking = false; // a list scroll
          return false;
        }
        if (dx > slop) {
          nggramPastEndTracking = false; // back to the pages before: the pager's
          return false;
        }
        if (nggramSinglePage()) {
          // No drag of the pager's own to wait for: a clearly sideways move (twice the slop) that no child claimed
          // (a chat row's swipe action, a sideways list) goes on to the next tab
          if (nggramChildClaimed) {
            nggramPastEndTracking = false;
            return false;
          }
          if (-dx <= slop * 2 || Math.abs(dy) > -dx / 2f) {
            return false;
          }
        } else if (-dx <= slop || Math.abs(dy) > -dx / 2f || !nggramDragging) {
          return false; // not yet the pager's own drag (a child's, such as a sideways list, keeps it)
        }
        nggramPastEndTracking = false;
        if (!nggramOnLastPage() || !listener.nggramBeginPastEnd()) {
          return false;
        }
        return nggramActivatePastDrag(ev);
      }
      case MotionEvent.ACTION_POINTER_DOWN: {
        nggramPastStartTracking = false;
        nggramPastEndTracking = false;
        if (nggramPastEndActive) {
          nggramPastEndActive = false;
          listener.nggramEndPastEnd(ev.getRawX() - nggramPastEndX, 0f, true); // a second finger: back to the chat list
          return true;
        }
        return false;
      }
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL: {
        nggramPastStartTracking = false;
        nggramPastEndTracking = false;
        if (!nggramPastEndActive) {
          return false;
        }
        nggramPastEndActive = false;
        float vx = 0f;
        if (nggramPastEndVelocity != null) {
          nggramAddPastEndMovement(ev);
          nggramPastEndVelocity.computeCurrentVelocity(1000);
          vx = nggramPastEndVelocity.getXVelocity();
          nggramPastEndVelocity.clear();
        }
        listener.nggramEndPastEnd(ev.getRawX() - nggramPastEndX, vx, ev.getActionMasked() == MotionEvent.ACTION_CANCEL);
        return true;
      }
    }
    return nggramPastEndActive;
  }

  /** The toolbar's tab drag took this gesture (on past the last page, or back past the first). */
  private boolean nggramActivatePastDrag (MotionEvent ev) {
    nggramPastEndActive = true;
    nggramPastEndX = ev.getRawX(); // the screens start moving where the slop ends: no jump
    if (getParent() != null) {
      // The navigation intercepts every touch while a transition runs: the rest of this gesture stays here
      getParent().requestDisallowInterceptTouchEvent(true);
    }
    // The pager lets go: its own drag (and its edge effect) end here
    final MotionEvent cancel = MotionEvent.obtain(ev);
    cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);
    cancel.recycle();
    return true;
  }

  /** On the first page, at rest. */
  private boolean nggramOnFirstPage () {
    androidx.viewpager.widget.PagerAdapter adapter = getAdapter();
    return adapter != null && adapter.getCount() > 0 && getCurrentItem() == 0 && getScrollX() == 0;
  }

  private void nggramTrackVelocity (MotionEvent ev) {
    int action = ev.getActionMasked();
    if (action == MotionEvent.ACTION_DOWN) {
      if (nggramVelocityTracker != null) {
        nggramVelocityTracker.clear();
      }
    }
    if (nggramVelocityTracker == null) {
      nggramVelocityTracker = VelocityTracker.obtain();
    }
    nggramVelocityTracker.addMovement(ev);
    if (action == MotionEvent.ACTION_UP) {
      nggramVelocityTracker.computeCurrentVelocity(1000, nggramMaxFling);
      // A finger moving right scrolls back (scrollX decreases).
      nggramScroller.setPendingVelocity(-nggramVelocityTracker.getXVelocity());
      nggramVelocityTracker.clear();
    } else if (action == MotionEvent.ACTION_CANCEL) {
      nggramVelocityTracker.clear();
    }
  }

  @Override
  protected void onDetachedFromWindow () {
    super.onDetachedFromWindow();
    if (nggramVelocityTracker != null) {
      nggramVelocityTracker.recycle();
      nggramVelocityTracker = null;
    }
    if (nggramPastEndVelocity != null) {
      nggramPastEndVelocity.recycle();
      nggramPastEndVelocity = null;
    }
  }

  private boolean oneShot;
  private java.lang.reflect.Field mFirstLayoutField;

  @Override
  protected void onAttachedToWindow () {
    super.onAttachedToWindow();
    if (oneShot) {
      try {
        if (mFirstLayoutField == null) {
          mFirstLayoutField = androidx.viewpager.widget.ViewPager.class.getDeclaredField("mFirstLayout");
          mFirstLayoutField.setAccessible(true);
        }
        mFirstLayoutField.set(this, false);
      } catch (Throwable t) {
        Log.w(t);
      }
    } else {
      oneShot = true;
    }
  }

  @Override
  public boolean onInterceptTouchEvent (MotionEvent ev) {
    try {
      return pagingEnabled && !nggramIsReserved(ev) && super.onInterceptTouchEvent(ev);
    } catch (Throwable ignored) {
      return false;
    }
  }

  private boolean pagingEnabled = true;

  public void setPagingEnabled (boolean isEnabled) {
    this.pagingEnabled = isEnabled;
  }

  public boolean isPagingEnabled () {
    return pagingEnabled;
  }

  @Override
  public boolean onTouchEvent (MotionEvent ev) {
    return pagingEnabled && super.onTouchEvent(ev);
  }

  // NGgram: a horizontal mouse wheel or sideways trackpad scroll turns the page
  @Override
  public boolean onGenericMotionEvent (MotionEvent event) {
    if (pagingEnabled && com.dpkydv.nggram.layout.NggramPointer.onPagerScroll(this, event)) {
      return true;
    }
    return super.onGenericMotionEvent(event);
  }

  @CheckResult
  public static float clampPositionOffset (float positionOffset) {
    if (Float.isNaN(positionOffset)) return 0f;
    return MathUtils.clamp(positionOffset);
  }
}
