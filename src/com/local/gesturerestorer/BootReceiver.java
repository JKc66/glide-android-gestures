package com.local.gesturerestorer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.local.gesturerestorer.core.GestureHelper;
import com.local.gesturerestorer.core.GesturePrefs;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            if (!GesturePrefs.isUserEnabled(context)) {
                GestureHelper.cancelJobs(context);
                return;
            }
            int mode = GesturePrefs.getAutoRestoreMode(context);
            if (mode == GesturePrefs.RESTORE_OFF) {
                GestureHelper.syncPeriodicJob(context);
                return;
            }
            GestureHelper.applyIfNeeded(context, "boot");
            GestureHelper.scheduleDelayedBootCheck(context);
            GestureHelper.syncPeriodicJob(context);
        }
    }
}
