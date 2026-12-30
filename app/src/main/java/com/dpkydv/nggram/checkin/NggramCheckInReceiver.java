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
package com.dpkydv.nggram.checkin;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Not exported. Boot and app updates re-arm a running Check In; the alarms and the notification actions (I'm safe,
 * Add 15 min) carry the account and the ref, and a stale ref is ignored.
 */
public final class NggramCheckInReceiver extends BroadcastReceiver {
  static final String ACTION_PROMPT = "com.dpkydv.nggram.checkin.PROMPT";
  static final String ACTION_LAST_CALL = "com.dpkydv.nggram.checkin.LAST_CALL";
  static final String ACTION_AFTER = "com.dpkydv.nggram.checkin.AFTER";
  static final String ACTION_WATCH = "com.dpkydv.nggram.checkin.WATCH";
  static final String ACTION_SAFE = "com.dpkydv.nggram.checkin.SAFE";
  static final String ACTION_ADD15 = "com.dpkydv.nggram.checkin.ADD15";

  static final String EXTRA_ACC = "nggram_checkin_acc", EXTRA_REF = "nggram_checkin_ref";

  @Override
  public void onReceive (Context context, Intent intent) {
    String action = intent != null ? intent.getAction() : null;
    if (action == null) {
      return;
    }
    final boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);
    int acc = intent.getIntExtra(EXTRA_ACC, -1);
    String ref = intent.getStringExtra(EXTRA_REF);
    if (!boot && (acc < 0 || ref == null)) {
      return;
    }
    // The process may have been started just for this broadcast: it is kept until the engine thread is done with it.
    final PendingResult pending = goAsync();
    final AtomicBoolean finished = new AtomicBoolean();
    Runnable finish = () -> {
      if (finished.compareAndSet(false, true)) {
        try {
          pending.finish();
        } catch (Throwable ignored) { }
      }
    };
    new Handler(Looper.getMainLooper()).postDelayed(finish, 8_000);
    if (boot) {
      NggramCheckIn.onBoot(finish);
    } else {
      NggramCheckIn.onAction(action, acc, ref, finish);
    }
  }
}
