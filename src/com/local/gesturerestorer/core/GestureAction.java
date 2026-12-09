package com.local.gesturerestorer.core;

import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import com.local.gesturerestorer.R;

public enum GestureAction {
    NONE(0, "Off", -1, R.drawable.ic_act_off),
    BACK(1, "Back", AccessibilityService.GLOBAL_ACTION_BACK, R.drawable.ic_act_back),
    HOME(2, "Home", AccessibilityService.GLOBAL_ACTION_HOME, R.drawable.ic_act_home),
    RECENTS(3, "Recent Apps", AccessibilityService.GLOBAL_ACTION_RECENTS, R.drawable.ic_act_recents),
    LAST_APP(10, "Last App", -2, R.drawable.ic_act_last_app),
    ALL_APPS(11, "App Drawer", 14, R.drawable.ic_act_apps),
    NOTIFICATIONS(4, "Notifications", AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, R.drawable.ic_act_notifications),
    QUICK_SETTINGS(5, "Quick Settings", AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, R.drawable.ic_act_quick_settings),
    LOCK_SCREEN(6, "Lock Screen", 8, R.drawable.ic_act_lock),
    SCREENSHOT(7, "Screenshot", 9, R.drawable.ic_act_screenshot),
    SPLIT_SCREEN(8, "Split Screen", AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN, R.drawable.ic_act_split),
    POWER_MENU(9, "Power Menu", AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, R.drawable.ic_act_power);

    public final int id;
    public final String label;
    public final int globalAction;
    public final int iconRes;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    GestureAction(int id, String label, int globalAction, int iconRes) {
        this.id = id;
        this.label = label;
        this.globalAction = globalAction;
        this.iconRes = iconRes;
    }

    public static GestureAction fromId(int id) {
        for (GestureAction a : values()) {
            if (a.id == id) return a;
        }
        return NONE;
    }

    public static String[] allLabels() {
        GestureAction[] vals = values();
        String[] out = new String[vals.length];
        for (int i = 0; i < vals.length; i++) {
            out[i] = vals[i].label;
        }
        return out;
    }

    public boolean perform(final AccessibilityService svc) {
        if (svc == null || this == NONE) return false;
        if (this == LAST_APP) {
            boolean first = svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
            MAIN.postDelayed(new Runnable() {
                @Override
                public void run() {
                    svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
                }
            }, 160L);
            return first;
        }
        if (this == ALL_APPS && Build.VERSION.SDK_INT < 31) {
            return svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
        }
        if ((this == LOCK_SCREEN || this == SCREENSHOT) && Build.VERSION.SDK_INT < 28) {
            return false;
        }
        return svc.performGlobalAction(globalAction);
    }
}
