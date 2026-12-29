package com.local.gesturerestorer.core;

import android.content.Context;
import android.content.SharedPreferences;

public final class GesturePrefs {
    public static final String PREFS_NAME = "gesture_restorer_prefs";

    public static final String KEY_LEFT_QUICK = "g_left_quick";
    public static final String KEY_LEFT_HOLD = "g_left_hold";
    public static final String KEY_RIGHT_QUICK = "g_right_quick";
    public static final String KEY_RIGHT_HOLD = "g_right_hold";
    public static final String KEY_BOTTOM_QUICK = "g_bottom_quick";
    public static final String KEY_BOTTOM_HOLD = "g_bottom_hold";

    public static final String KEY_BOTTOM_SPLIT3 = "g_bottom_split3";
    public static final String KEY_BOTTOM_LEFT = "g_bottom_left";
    public static final String KEY_BOTTOM_CENTER = "g_bottom_center";
    public static final String KEY_BOTTOM_RIGHT = "g_bottom_right";

    public static final String KEY_SIDE_WIDTH_DP = "g_side_width_dp";
    public static final String KEY_SIDE_HEIGHT_PCT = "g_side_height_pct";
    public static final String KEY_BOTTOM_HEIGHT_DP = "g_bottom_height_dp";
    public static final String KEY_THRESHOLD_DP = "g_threshold_dp";
    public static final String KEY_HOLD_MS = "g_hold_ms";
    public static final String KEY_HAPTIC = "g_haptic";

    public static final String KEY_THEME_ID = "g_theme_id";
    public static final String KEY_HOLD_THEME_ID = "g_hold_theme_id";
    public static final String KEY_ANIM_STYLE = "g_anim_style";
    public static final String KEY_AUTO_RESTORE_MODE = "g_auto_restore_mode";
    public static final String KEY_IME_AVOID = "g_ime_avoid";
    public static final String KEY_LOCKSCREEN_GESTURES = "g_lockscreen_gestures";

    public static final String KEY_USER_ENABLED = "u_user_enabled";
    public static final String KEY_NAV_BAR_STYLE = "u_nav_bar_style";
    public static final String KEY_TILE_ADDED = "u_tile_added";

    public static final int ANIM_FLUID = 0;
    public static final int ANIM_PILL = 1;
    public static final int ANIM_GLOW = 2;

    public static final int RESTORE_OFF = 0;
    public static final int RESTORE_BOOT_ONLY = 1;
    public static final int RESTORE_15M = 2;
    public static final int RESTORE_1H = 3;

    public static final int BAR_BUTTONS = 0;
    public static final int BAR_LINE = 1;
    public static final int BAR_HIDDEN = 2;

    private GesturePrefs() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static GestureAction getAction(Context ctx, String key, GestureAction def) {
        return GestureAction.fromId(prefs(ctx).getInt(key, def.id));
    }

    public static void setAction(Context ctx, String key, GestureAction action) {
        prefs(ctx).edit().putInt(key, action.id).apply();
    }

    public static boolean isBottomSplit3(Context ctx) {
        return prefs(ctx).getBoolean(KEY_BOTTOM_SPLIT3, false);
    }

    public static void setBottomSplit3(Context ctx, boolean split) {
        prefs(ctx).edit().putBoolean(KEY_BOTTOM_SPLIT3, split).apply();
    }

    public static int getSideWidthDp(Context ctx) {
        int val = prefs(ctx).getInt(KEY_SIDE_WIDTH_DP, 12);
        return Math.max(6, Math.min(24, val));
    }

    public static void setSideWidthDp(Context ctx, int dp) {
        prefs(ctx).edit().putInt(KEY_SIDE_WIDTH_DP, dp).apply();
    }

    public static int getSideHeightPct(Context ctx) {
        return prefs(ctx).getInt(KEY_SIDE_HEIGHT_PCT, 62);
    }

    public static int getBottomHeightDp(Context ctx) {
        return prefs(ctx).getInt(KEY_BOTTOM_HEIGHT_DP, 16);
    }

    public static int getThresholdDp(Context ctx) {
        return prefs(ctx).getInt(KEY_THRESHOLD_DP, 24);
    }

    public static void setThresholdDp(Context ctx, int dp) {
        prefs(ctx).edit().putInt(KEY_THRESHOLD_DP, dp).apply();
    }

    public static int getHoldMs(Context ctx) {
        int val = prefs(ctx).getInt(KEY_HOLD_MS, 260);
        return Math.max(150, Math.min(500, val));
    }

    public static void setHoldMs(Context ctx, int ms) {
        prefs(ctx).edit().putInt(KEY_HOLD_MS, ms).apply();
    }

    public static boolean isHapticEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_HAPTIC, true);
    }

    public static void setHapticEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_HAPTIC, enabled).apply();
    }

    public static void resetSensitivityDefaults(Context ctx) {
        prefs(ctx).edit()
                .putInt(KEY_SIDE_WIDTH_DP, 12)
                .putInt(KEY_THRESHOLD_DP, 24)
                .putInt(KEY_HOLD_MS, 260)
                .putBoolean(KEY_HAPTIC, true)
                .apply();
    }

    public static GlideTheme getTheme(Context ctx) {
        return GlideTheme.fromId(prefs(ctx).getInt(KEY_THEME_ID, GlideTheme.STEALTH.id));
    }

    public static void setTheme(Context ctx, GlideTheme theme) {
        prefs(ctx).edit().putInt(KEY_THEME_ID, theme.id).apply();
    }

    public static int getHoldThemeId(Context ctx) {
        return prefs(ctx).getInt(KEY_HOLD_THEME_ID, GlideTheme.EMERALD.id);
    }

    public static void setHoldThemeId(Context ctx, int id) {
        prefs(ctx).edit().putInt(KEY_HOLD_THEME_ID, id).apply();
    }

    public static GlideTheme resolveHoldTheme(Context ctx, GlideTheme swipeTheme) {
        int id = getHoldThemeId(ctx);
        if (id < 0) {
            return swipeTheme != null ? swipeTheme : GlideTheme.STEALTH;
        }
        return GlideTheme.fromId(id);
    }

    public static int getAnimStyle(Context ctx) {
        return prefs(ctx).getInt(KEY_ANIM_STYLE, ANIM_FLUID);
    }

    public static void setAnimStyle(Context ctx, int style) {
        prefs(ctx).edit().putInt(KEY_ANIM_STYLE, style).apply();
    }

    public static int getAutoRestoreMode(Context ctx) {
        return prefs(ctx).getInt(KEY_AUTO_RESTORE_MODE, RESTORE_15M);
    }

    public static void setAutoRestoreMode(Context ctx, int mode) {
        prefs(ctx).edit().putInt(KEY_AUTO_RESTORE_MODE, mode).apply();
    }

    public static boolean isUserEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_USER_ENABLED, true);
    }

    public static void setUserEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_USER_ENABLED, enabled).apply();
    }

    public static int getNavBarStyle(Context ctx) {
        int v = prefs(ctx).getInt(KEY_NAV_BAR_STYLE, BAR_HIDDEN);
        return Math.max(BAR_BUTTONS, Math.min(BAR_HIDDEN, v));
    }

    public static void setNavBarStyle(Context ctx, int style) {
        prefs(ctx).edit().putInt(KEY_NAV_BAR_STYLE, style).apply();
    }

    public static boolean isImeAvoidEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_IME_AVOID, true);
    }

    public static void setImeAvoidEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_IME_AVOID, enabled).apply();
    }

    public static boolean isLockscreenGesturesEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_LOCKSCREEN_GESTURES, true);
    }

    public static void setLockscreenGesturesEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_LOCKSCREEN_GESTURES, enabled).apply();
    }

    public static boolean isTileAdded(Context ctx) {
        return prefs(ctx).getBoolean(KEY_TILE_ADDED, false);
    }

    public static void setTileAdded(Context ctx, boolean added) {
        prefs(ctx).edit().putBoolean(KEY_TILE_ADDED, added).apply();
    }

    public static String autoRestoreLabel(int mode) {
        switch (mode) {
            case RESTORE_OFF: return "Off";
            case RESTORE_BOOT_ONLY: return "Boot Only";
            case RESTORE_1H: return "Every 1 hour";
            default: return "Every 15 min";
        }
    }

    public static String[] autoRestoreLabels() {
        return new String[]{"Off", "Boot Only", "Every 15 min", "Every 1 hour"};
    }
}
