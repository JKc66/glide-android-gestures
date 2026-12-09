package com.local.gesturerestorer.core;

import android.Manifest;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.quicksettings.TileService;

import com.local.gesturerestorer.GestureCheckJobService;
import com.local.gesturerestorer.GestureService;
import com.local.gesturerestorer.GestureTileService;

import java.util.ArrayList;
import java.util.List;

public final class GestureHelper {
    public static final String OUR_SERVICE = "com.local.gesturerestorer/com.local.gesturerestorer.GestureService";
    public static final String OUR_SERVICE_SHORT = "com.local.gesturerestorer/.GestureService";
    private static final String LEGACY_FNG_PREFIX = "com.fb.fluid/";

    public static final String KEY_FORCE_FSG = "force_fsg_nav_bar";
    public static final String KEY_HIDE_GESTURE_LINE = "hide_gesture_line";
    public static final String KEY_ENABLED_A11Y = "enabled_accessibility_services";
    public static final String KEY_A11Y_ENABLED = "accessibility_enabled";
    public static final String KEY_SYSUI_QS_TILES = "sysui_qs_tiles";

    public static final int JOB_ID_PERIODIC = 1001;
    public static final int JOB_ID_BOOT_DELAYED = 1002;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public enum ApplyResult {
        ALREADY_ACTIVE,
        RESTORED,
        MISSING_PERMISSION,
        PAUSED_BY_USER,
        FAILED
    }

    public static final class Status {
        public final boolean hasPermission;
        public final int forceFsg;
        public final int hideGestureLine;
        public final boolean serviceInA11y;
        public final int a11yEnabled;
        public final boolean serviceRunning;
        public final boolean tileAdded;
        public final String rawServices;

        public Status(boolean hasPermission, int forceFsg, int hideGestureLine,
                      boolean serviceInA11y, int a11yEnabled, boolean serviceRunning,
                      boolean tileAdded, String rawServices) {
            this.hasPermission = hasPermission;
            this.forceFsg = forceFsg;
            this.hideGestureLine = hideGestureLine;
            this.serviceInA11y = serviceInA11y;
            this.a11yEnabled = a11yEnabled;
            this.serviceRunning = serviceRunning;
            this.tileAdded = tileAdded;
            this.rawServices = rawServices;
        }

        public boolean gesturesRunning() {
            return serviceInA11y && a11yEnabled == 1 && serviceRunning;
        }

        public int activeBarStyle() {
            if (forceFsg != 1) return GesturePrefs.BAR_BUTTONS;
            return hideGestureLine == 1 ? GesturePrefs.BAR_HIDDEN : GesturePrefs.BAR_LINE;
        }

        public boolean allActive() {
            return gesturesRunning();
        }
    }

    private GestureHelper() {}

    public static boolean hasWriteSecureSettings(Context ctx) {
        return ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static Status readStatus(Context ctx) {
        ContentResolver cr = ctx.getContentResolver();
        boolean perm = hasWriteSecureSettings(ctx);
        int forceFsg = Settings.Global.getInt(cr, KEY_FORCE_FSG, 0);
        int hideLine = Settings.Global.getInt(cr, KEY_HIDE_GESTURE_LINE, 0);
        String raw = Settings.Secure.getString(cr, KEY_ENABLED_A11Y);
        int a11yEnabled = Settings.Secure.getInt(cr, KEY_A11Y_ENABLED, 0);
        boolean serviceInA11y = containsOurService(raw);
        boolean running = GestureService.isRunning();
        boolean tileAdded = isQsTileAdded(ctx, cr);
        return new Status(perm, forceFsg, hideLine, serviceInA11y, a11yEnabled, running, tileAdded, raw == null ? "" : raw);
    }

    public static boolean isQsTileAdded(Context ctx) {
        return isQsTileAdded(ctx, ctx.getContentResolver());
    }

    private static boolean isQsTileAdded(Context ctx, ContentResolver cr) {
        try {
            String tiles = Settings.Secure.getString(cr, KEY_SYSUI_QS_TILES);
            if (tiles != null && !tiles.isEmpty()) {
                boolean found = tiles.contains("com.local.gesturerestorer/.GestureTileService")
                        || tiles.contains("com.local.gesturerestorer/com.local.gesturerestorer.GestureTileService");
                GesturePrefs.setTileAdded(ctx, found);
                return found;
            }
        } catch (Throwable ignored) {
        }
        return GesturePrefs.isTileAdded(ctx);
    }

    private static boolean containsOurService(String raw) {
        if (raw == null || raw.isEmpty()) return false;
        for (String part : raw.split(":")) {
            String trimmed = part.trim();
            if (OUR_SERVICE.equals(trimmed) || OUR_SERVICE_SHORT.equals(trimmed)) {
                return true;
            }
        }
        return false;
    }

    private static String mergeOurService(String raw) {
        List<String> list = new ArrayList<>();
        boolean hasOurs = false;
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split(":")) {
                String trimmed = part.trim();
                if (trimmed.isEmpty() || trimmed.startsWith(LEGACY_FNG_PREFIX)) continue;
                if (OUR_SERVICE.equals(trimmed) || OUR_SERVICE_SHORT.equals(trimmed)) {
                    if (!hasOurs) {
                        list.add(OUR_SERVICE);
                        hasOurs = true;
                    }
                } else if (!list.contains(trimmed)) {
                    list.add(trimmed);
                }
            }
        }
        if (!hasOurs) list.add(OUR_SERVICE);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(':');
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    private static String removeOurService(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        List<String> list = new ArrayList<>();
        for (String part : raw.split(":")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            if (!OUR_SERVICE.equals(trimmed) && !OUR_SERVICE_SHORT.equals(trimmed)) {
                list.add(trimmed);
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(':');
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    public static boolean applyNavBarStyle(Context ctx, int style) {
        GesturePrefs.setNavBarStyle(ctx, style);
        if (!hasWriteSecureSettings(ctx)) return false;
        return writeNavBarStyle(ctx, style);
    }

    private static boolean writeNavBarStyle(Context ctx, int style) {
        ContentResolver cr = ctx.getContentResolver();
        int fsg = (style == GesturePrefs.BAR_BUTTONS) ? 0 : 1;
        int hide = (style == GesturePrefs.BAR_HIDDEN) ? 1 : 0;
        try {
            Settings.Global.putInt(cr, KEY_FORCE_FSG, fsg);
            Settings.Global.putInt(cr, KEY_HIDE_GESTURE_LINE, hide);
            requestTileUpdate(ctx);
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    public static boolean toggleAll(Context ctx) {
        Status st = readStatus(ctx);
        if (st.gesturesRunning()) {
            disableGestures(ctx);
            return false;
        } else {
            return applyIfNeeded(ctx, "toggle") != ApplyResult.MISSING_PERMISSION;
        }
    }

    public static void disableGestures(Context ctx) {
        GesturePrefs.setUserEnabled(ctx, false);
        cancelJobs(ctx);
        if (hasWriteSecureSettings(ctx)) {
            ContentResolver cr = ctx.getContentResolver();
            try {
                Settings.Global.putInt(cr, KEY_FORCE_FSG, 0);
                Settings.Global.putInt(cr, KEY_HIDE_GESTURE_LINE, 0);
                String raw = Settings.Secure.getString(cr, KEY_ENABLED_A11Y);
                Settings.Secure.putString(cr, KEY_ENABLED_A11Y, removeOurService(raw));
            } catch (SecurityException ignored) {
            }
        }
        GestureService.requestDisableSelf();
        requestTileUpdate(ctx);
    }

    public static ApplyResult applyIfNeeded(Context ctx, String source) {
        boolean isBg = "boot".equals(source) || "boot+15s".equals(source) || "periodic".equals(source);
        if (isBg && !GesturePrefs.isUserEnabled(ctx)) {
            return ApplyResult.PAUSED_BY_USER;
        }
        if (!isBg) {
            GesturePrefs.setUserEnabled(ctx, true);
        }

        if (!hasWriteSecureSettings(ctx)) {
            requestTileUpdate(ctx);
            return ApplyResult.MISSING_PERMISSION;
        }

        Status before = readStatus(ctx);
        int targetBar = GesturePrefs.getNavBarStyle(ctx);
        boolean barMatches = (before.activeBarStyle() == targetBar);
        if (before.gesturesRunning() && barMatches) {
            requestTileUpdate(ctx);
            return ApplyResult.ALREADY_ACTIVE;
        }

        ContentResolver cr = ctx.getContentResolver();
        try {
            if (!barMatches) {
                writeNavBarStyle(ctx, targetBar);
            }
            if (before.serviceInA11y && !before.serviceRunning) {
                final String withoutOurs = removeOurService(before.rawServices);
                final String withOurs = mergeOurService(before.rawServices);
                Settings.Secure.putString(cr, KEY_ENABLED_A11Y, withoutOurs);
                final Context appCtx = ctx.getApplicationContext();
                MAIN.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!GesturePrefs.isUserEnabled(appCtx)) return;
                        try {
                            ContentResolver appCr = appCtx.getContentResolver();
                            Settings.Secure.putString(appCr, KEY_ENABLED_A11Y, withOurs);
                            Settings.Secure.putInt(appCr, KEY_A11Y_ENABLED, 1);
                        } catch (SecurityException ignored) {
                        }
                        requestTileUpdate(appCtx);
                    }
                }, 150L);
                requestTileUpdate(ctx);
                syncPeriodicJob(ctx);
                return ApplyResult.RESTORED;
            }
            if (!before.serviceInA11y) {
                String merged = mergeOurService(before.rawServices);
                Settings.Secure.putString(cr, KEY_ENABLED_A11Y, merged);
            }
            if (before.a11yEnabled != 1) {
                Settings.Secure.putInt(cr, KEY_A11Y_ENABLED, 1);
            }
        } catch (SecurityException e) {
            requestTileUpdate(ctx);
            return ApplyResult.MISSING_PERMISSION;
        }

        syncPeriodicJob(ctx);
        Status after = readStatus(ctx);
        requestTileUpdate(ctx);
        return (after.serviceInA11y && after.a11yEnabled == 1)
                ? ApplyResult.RESTORED
                : ApplyResult.FAILED;
    }

    public static void requestTileUpdate(Context ctx) {
        try {
            TileService.requestListeningState(
                    ctx.getApplicationContext(),
                    new ComponentName(ctx, GestureTileService.class));
        } catch (Throwable ignored) {
        }
    }

    public static void cancelJobs(Context ctx) {
        JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js != null) {
            js.cancel(JOB_ID_PERIODIC);
            js.cancel(JOB_ID_BOOT_DELAYED);
        }
    }

    public static void syncPeriodicJob(Context ctx) {
        JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        js.cancel(JOB_ID_PERIODIC);
        if (!GesturePrefs.isUserEnabled(ctx)) return;
        int mode = GesturePrefs.getAutoRestoreMode(ctx);
        long intervalMs = 0L;
        if (mode == GesturePrefs.RESTORE_15M) {
            intervalMs = 15L * 60L * 1000L;
        } else if (mode == GesturePrefs.RESTORE_1H) {
            intervalMs = 60L * 60L * 1000L;
        }
        if (intervalMs > 0L) {
            JobInfo info = new JobInfo.Builder(
                    JOB_ID_PERIODIC,
                    new ComponentName(ctx, GestureCheckJobService.class))
                    .setPeriodic(intervalMs)
                    .setPersisted(true)
                    .build();
            js.schedule(info);
        }
    }

    public static void scheduleDelayedBootCheck(Context ctx) {
        if (!GesturePrefs.isUserEnabled(ctx)) return;
        JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        JobInfo info = new JobInfo.Builder(
                JOB_ID_BOOT_DELAYED,
                new ComponentName(ctx, GestureCheckJobService.class))
                .setMinimumLatency(15_000L)
                .setOverrideDeadline(30_000L)
                .build();
        js.schedule(info);
    }
}
