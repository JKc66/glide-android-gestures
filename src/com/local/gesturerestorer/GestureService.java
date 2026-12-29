package com.local.gesturerestorer;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import com.local.gesturerestorer.core.GestureAction;
import com.local.gesturerestorer.core.GestureHelper;
import com.local.gesturerestorer.core.GesturePrefs;
import com.local.gesturerestorer.core.GestureWaveView;
import com.local.gesturerestorer.core.GlideTheme;
import com.local.gesturerestorer.core.HapticHelper;

public class GestureService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static volatile boolean running = false;
    private static volatile GestureService instance = null;

    public static boolean isRunning() {
        return running;
    }

    public static void requestDisableSelf() {
        running = false;
        GestureService inst = instance;
        if (inst != null) {
            try {
                inst.disableSelf();
            } catch (Throwable ignored) {
            }
        }
    }

    private WindowManager wm;
    private GestureWaveView waveView;
    private EdgeStripView leftStrip;
    private EdgeStripView rightStrip;
    private EdgeStripView bottomStrip;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int screenW = 1220;
    private int screenH = 2712;
    private float density = 3.0f;
    private float touchSlop = 24f;
    private int currentImeBottom = 0;
    private boolean stripsTouchable = true;
    private long lastTouchOffTime = 0L;

    private final Runnable imeSyncRunnable = new Runnable() {
        @Override
        public void run() {
            syncImeHeight();
        }
    };

    private final Runnable restoreTouchRunnable = new Runnable() {
        @Override
        public void run() {
            restoreStripsTouchable();
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        GesturePrefs.prefs(this).registerOnSharedPreferenceChangeListener(this);
        try {
            setupOverlays();
        } catch (Throwable ignored) {
        }
        instance = this;
        running = true;
        GestureHelper.requestTileUpdate(this);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!stripsTouchable && (SystemClock.uptimeMillis() - lastTouchOffTime) > 1200L) {
            restoreStripsTouchable();
        }
        syncImeHeight();
        handler.removeCallbacks(imeSyncRunnable);
        handler.postDelayed(imeSyncRunnable, 240L);
    }

    @Override
    public void onInterrupt() {
        running = false;
        if (instance == this) instance = null;
        removeOverlays();
        GestureHelper.requestTileUpdate(this);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        running = false;
        if (instance == this) instance = null;
        removeOverlays();
        GestureHelper.requestTileUpdate(this);
        return super.onUnbind(intent);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (wm != null) updateLayout();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        running = false;
        if (instance == this) instance = null;
        GesturePrefs.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        handler.removeCallbacksAndMessages(null);
        removeOverlays();
        GestureHelper.requestTileUpdate(this);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key != null && key.startsWith("g_")) {
            handler.post(new Runnable() {
                @Override
                public void run() {
                    updateLayout();
                }
            });
        }
    }

    private void refreshDisplayMetrics() {
        density = getResources().getDisplayMetrics().density;
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        if (wm == null) return;
        if (Build.VERSION.SDK_INT >= 30) {
            Rect b = wm.getMaximumWindowMetrics().getBounds();
            screenW = Math.max(1, b.width());
            screenH = Math.max(1, b.height());
        } else {
            DisplayMetrics dm = new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(dm);
            screenW = Math.max(1, dm.widthPixels);
            screenH = Math.max(1, dm.heightPixels);
        }
    }

    private int readImeBottomPx() {
        if (!GesturePrefs.isImeAvoidEnabled(this)) return 0;
        if (Build.VERSION.SDK_INT >= 30 && wm != null) {
            try {
                WindowInsets wi = wm.getCurrentWindowMetrics().getWindowInsets();
                if (wi != null && wi.isVisible(WindowInsets.Type.ime())) {
                    return Math.max(0, wi.getInsets(WindowInsets.Type.ime()).bottom);
                }
            } catch (Throwable ignored) {
            }
        }
        return 0;
    }

    private void syncImeHeight() {
        int next = readImeBottomPx();
        if (Math.abs(next - currentImeBottom) > Math.round(4f * density)) {
            currentImeBottom = next;
            updateStripLayoutsOnly();
        }
    }

    private void setupOverlays() {
        if (wm == null) return;
        removeOverlays();
        refreshDisplayMetrics();
        currentImeBottom = readImeBottomPx();
        stripsTouchable = true;

        waveView = new GestureWaveView(this);
        GlideTheme swipeT = GesturePrefs.getTheme(this);
        waveView.applyTheme(swipeT, GesturePrefs.resolveHoldTheme(this, swipeT), GesturePrefs.getAnimStyle(this));
        wm.addView(waveView, makeWaveParams());

        leftStrip = new EdgeStripView(this, GestureWaveView.Edge.LEFT);
        rightStrip = new EdgeStripView(this, GestureWaveView.Edge.RIGHT);
        bottomStrip = new EdgeStripView(this, GestureWaveView.Edge.BOTTOM);

        wm.addView(leftStrip, makeEdgeParams(GestureWaveView.Edge.LEFT));
        wm.addView(rightStrip, makeEdgeParams(GestureWaveView.Edge.RIGHT));
        wm.addView(bottomStrip, makeEdgeParams(GestureWaveView.Edge.BOTTOM));
    }

    private void updateLayout() {
        if (wm == null || waveView == null) return;
        refreshDisplayMetrics();
        currentImeBottom = readImeBottomPx();
        GlideTheme swipeT = GesturePrefs.getTheme(this);
        waveView.applyTheme(swipeT, GesturePrefs.resolveHoldTheme(this, swipeT), GesturePrefs.getAnimStyle(this));
        updateStripLayoutsOnly();
    }

    private void updateStripLayoutsOnly() {
        if (wm == null) return;
        safeUpdateView(leftStrip, makeEdgeParams(GestureWaveView.Edge.LEFT));
        safeUpdateView(rightStrip, makeEdgeParams(GestureWaveView.Edge.RIGHT));
        safeUpdateView(bottomStrip, makeEdgeParams(GestureWaveView.Edge.BOTTOM));
    }

    private void restoreStripsTouchable() {
        if (!stripsTouchable) {
            stripsTouchable = true;
            updateStripLayoutsOnly();
        }
    }

    private void passStrokeThrough(
            final float x1, final float y1,
            final float x2, final float y2,
            final long durationMs) {
        final long dur = Math.max(40L, Math.min(700L, durationMs));
        stripsTouchable = false;
        lastTouchOffTime = SystemClock.uptimeMillis();
        updateStripLayoutsOnly();
        handler.removeCallbacks(restoreTouchRunnable);
        handler.postDelayed(restoreTouchRunnable, 260L + dur);

        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    Path p = new Path();
                    p.moveTo(x1, y1);
                    p.lineTo(x2, y2);
                    GestureDescription.StrokeDescription stroke =
                            new GestureDescription.StrokeDescription(p, 0L, dur);
                    GestureDescription desc = new GestureDescription.Builder()
                            .addStroke(stroke)
                            .build();
                    boolean ok = dispatchGesture(desc, new GestureResultCallback() {
                        @Override
                        public void onCompleted(GestureDescription gestureDescription) {
                            handler.removeCallbacks(restoreTouchRunnable);
                            restoreStripsTouchable();
                        }

                        @Override
                        public void onCancelled(GestureDescription gestureDescription) {
                            handler.removeCallbacks(restoreTouchRunnable);
                            restoreStripsTouchable();
                        }
                    }, null);
                    if (!ok) {
                        handler.removeCallbacks(restoreTouchRunnable);
                        restoreStripsTouchable();
                    }
                } catch (Throwable ignored) {
                    handler.removeCallbacks(restoreTouchRunnable);
                    restoreStripsTouchable();
                }
            }
        }, 42L);
    }

    private void safeUpdateView(View v, WindowManager.LayoutParams lp) {
        if (v != null && v.isAttachedToWindow()) {
            try {
                wm.updateViewLayout(v, lp);
            } catch (Throwable ignored) {}
        }
    }

    private void removeOverlays() {
        safeRemove(leftStrip);
        safeRemove(rightStrip);
        safeRemove(bottomStrip);
        safeRemove(waveView);
        leftStrip = null;
        rightStrip = null;
        bottomStrip = null;
        waveView = null;
    }

    private void safeRemove(View v) {
        if (wm != null && v != null) {
            try {
                wm.removeViewImmediate(v);
            } catch (Throwable ignored) {}
        }
    }

    private WindowManager.LayoutParams makeWaveParams() {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        applyEdgeToEdge(lp);
        return lp;
    }

    private WindowManager.LayoutParams makeEdgeParams(GestureWaveView.Edge edge) {
        int sideW = Math.round(GesturePrefs.getSideWidthDp(this) * density);
        int bottomH = Math.round(GesturePrefs.getBottomHeightDp(this) * density);
        int sidePct = GesturePrefs.getSideHeightPct(this);
        int normalSideH = Math.max(Math.round(120 * density), Math.round(screenH * (sidePct / 100f)) - bottomH);
        int normalTop = Math.max(0, screenH - bottomH - normalSideH);

        boolean imeUp = currentImeBottom > 0;
        int w;
        int h;
        int grav;
        int y = 0;

        if (edge == GestureWaveView.Edge.LEFT || edge == GestureWaveView.Edge.RIGHT) {
            w = sideW;
            int bottomLimit = screenH - bottomH;
            int sideTop = normalTop;
            if (imeUp) {
                bottomLimit = Math.min(bottomLimit, screenH - currentImeBottom - Math.round(10 * density));
                int minAvail = Math.round(140 * density);
                if (bottomLimit - sideTop < minAvail) {
                    sideTop = Math.max(Math.round(48 * density), bottomLimit - minAvail);
                }
            }
            h = Math.max(Math.round(48 * density), bottomLimit - sideTop);
            y = sideTop;
            grav = Gravity.TOP | (edge == GestureWaveView.Edge.LEFT ? Gravity.LEFT : Gravity.RIGHT);
        } else {
            w = screenW;
            h = bottomH;
            grav = Gravity.BOTTOM | Gravity.LEFT;
        }

        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
        if (!stripsTouchable) {
            flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        }

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT);
        lp.gravity = grav;
        lp.x = 0;
        lp.y = y;
        applyEdgeToEdge(lp);
        return lp;
    }

    private void applyEdgeToEdge(WindowManager.LayoutParams lp) {
        if (Build.VERSION.SDK_INT >= 30) {
            lp.setFitInsetsTypes(0);
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
    }

    private boolean isKeyguardLocked() {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        return km != null && km.isKeyguardLocked();
    }

    private boolean isScreenInteractive() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isInteractive();
    }

    private final class EdgeStripView extends View {
        private final GestureWaveView.Edge edge;
        private boolean tracking = false;
        private float startX;
        private float startY;
        private float lastX;
        private float lastY;
        private float lastAnchor;
        private float lastDist = 0f;
        private float maxInward = 0f;
        private float maxOrtho = 0f;
        private float maxTravel = 0f;
        private long downTime = 0L;
        private boolean armed = false;
        private boolean everArmed = false;
        private boolean scrollLock = false;
        private boolean holdArmed = false;
        private GestureAction quickAction = GestureAction.NONE;
        private GestureAction holdAction = GestureAction.NONE;

        private final Runnable holdRunnable = new Runnable() {
            @Override
            public void run() {
                if (!tracking || !armed || holdArmed || scrollLock || holdAction == GestureAction.NONE) {
                    return;
                }
                holdArmed = true;
                HapticHelper.pulse(GestureService.this, true);
                if (waveView != null) {
                    float thresh = GesturePrefs.getThresholdDp(GestureService.this) * density;
                    waveView.updateDrag(edge, lastAnchor, Math.max(1.08f, lastDist / thresh), true, true, holdAction);
                }
            }
        };

        EdgeStripView(Context ctx, GestureWaveView.Edge edge) {
            super(ctx);
            this.edge = edge;
        }

        private void resolveActions(float rawX) {
            if (edge == GestureWaveView.Edge.LEFT) {
                quickAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_LEFT_QUICK, GestureAction.BACK);
                holdAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_LEFT_HOLD, GestureAction.LAST_APP);
            } else if (edge == GestureWaveView.Edge.RIGHT) {
                quickAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_RIGHT_QUICK, GestureAction.BACK);
                holdAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_RIGHT_HOLD, GestureAction.LAST_APP);
            } else {
                if (GesturePrefs.isBottomSplit3(GestureService.this)) {
                    float pct = rawX / Math.max(1f, screenW);
                    if (pct < 0.32f) {
                        quickAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_BOTTOM_LEFT, GestureAction.NOTIFICATIONS);
                    } else if (pct > 0.68f) {
                        quickAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_BOTTOM_RIGHT, GestureAction.RECENTS);
                    } else {
                        quickAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_BOTTOM_CENTER, GestureAction.HOME);
                    }
                    holdAction = GestureAction.NONE;
                } else {
                    quickAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_BOTTOM_QUICK, GestureAction.HOME);
                    holdAction = GesturePrefs.getAction(GestureService.this, GesturePrefs.KEY_BOTTOM_HOLD, GestureAction.RECENTS);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event == null || event.getDeviceId() < 0) return false;
            try {
                return handleTouchEvent(event);
            } catch (Throwable ignored) {
                tracking = false;
                handler.removeCallbacks(holdRunnable);
                if (waveView != null) waveView.springBack();
                return false;
            }
        }

        private boolean handleTouchEvent(MotionEvent event) {
            if (!stripsTouchable) return false;
            int act = event.getActionMasked();
            float rawX = event.getRawX();
            float rawY = event.getRawY();

            if (act == MotionEvent.ACTION_DOWN) {
                if (!isScreenInteractive()) {
                    tracking = false;
                    return false;
                }
                boolean locked = isKeyguardLocked();
                if (locked && !GesturePrefs.isLockscreenGesturesEnabled(GestureService.this)) {
                    tracking = false;
                    return false;
                }
                if (!locked) {
                    syncImeHeight();
                }
                resolveActions(rawX);
                if (locked) {
                    if (quickAction != GestureAction.BACK && quickAction != GestureAction.HOME) {
                        quickAction = GestureAction.NONE;
                    }
                    holdAction = GestureAction.NONE;
                }
                if (quickAction == GestureAction.NONE && holdAction == GestureAction.NONE) {
                    tracking = false;
                    return false;
                }
                tracking = true;
                startX = rawX;
                startY = rawY;
                lastX = rawX;
                lastY = rawY;
                lastAnchor = (edge == GestureWaveView.Edge.BOTTOM) ? startX : startY;
                lastDist = 0f;
                maxInward = 0f;
                maxOrtho = 0f;
                maxTravel = 0f;
                downTime = event.getEventTime();
                armed = false;
                everArmed = false;
                scrollLock = false;
                holdArmed = false;
                handler.removeCallbacks(holdRunnable);
                return true;
            }

            if (!tracking) return false;

            float thresh = GesturePrefs.getThresholdDp(GestureService.this) * density;
            float dist;
            float ortho;
            if (edge == GestureWaveView.Edge.LEFT) {
                dist = Math.max(0f, rawX - startX);
                ortho = Math.abs(rawY - startY);
            } else if (edge == GestureWaveView.Edge.RIGHT) {
                dist = Math.max(0f, startX - rawX);
                ortho = Math.abs(rawY - startY);
            } else {
                dist = Math.max(0f, startY - rawY);
                ortho = Math.abs(rawX - startX);
            }

            if (act == MotionEvent.ACTION_MOVE) {
                lastX = rawX;
                lastY = rawY;
                float travel = (float) Math.hypot(rawX - startX, rawY - startY);
                if (travel > maxTravel) maxTravel = travel;
                float delta = Math.abs(dist - lastDist);
                lastDist = dist;
                if (dist > maxInward) maxInward = dist;
                if (ortho > maxOrtho) maxOrtho = ortho;
                lastAnchor = (edge == GestureWaveView.Edge.BOTTOM) ? startX : rawY;

                if (!armed && !scrollLock && maxOrtho > touchSlop && maxOrtho > maxInward * 1.35f) {
                    scrollLock = true;
                    handler.removeCallbacks(holdRunnable);
                    if (waveView != null) waveView.springBack();
                }

                if (scrollLock) {
                    return true;
                }

                boolean angleValid = (dist > ortho * 0.85f);
                boolean nowArmed = (dist >= thresh) && angleValid;
                if (!holdArmed) {
                    if (nowArmed && !armed) {
                        armed = true;
                        everArmed = true;
                        HapticHelper.pulse(GestureService.this, false);
                        scheduleHoldCheck();
                    } else if (!nowArmed && armed && dist < thresh * 0.65f) {
                        armed = false;
                        handler.removeCallbacks(holdRunnable);
                    } else if (nowArmed && armed && delta > 14f * density) {
                        scheduleHoldCheck();
                    }
                } else if (dist < thresh * 0.65f) {
                    armed = false;
                    holdArmed = false;
                    handler.removeCallbacks(holdRunnable);
                }

                if (waveView != null && dist >= Math.max(6f * density, touchSlop * 0.45f) && (armed || angleValid)) {
                    GestureAction previewAction = holdArmed ? holdAction : quickAction;
                    waveView.updateDrag(edge, lastAnchor, dist / thresh, armed, holdArmed, previewAction);
                }
                return true;
            }

            if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                handler.removeCallbacks(holdRunnable);
                boolean wasArmed = armed;
                boolean wasEverArmed = everArmed;
                boolean wasScroll = scrollLock;
                boolean wasHoldArmed = holdArmed;
                long elapsed = event.getEventTime() - downTime;
                int pointers = event.getPointerCount();
                tracking = false;
                armed = false;
                everArmed = false;
                scrollLock = false;
                holdArmed = false;
                if (waveView != null) waveView.springBack();
                if (act == MotionEvent.ACTION_UP && pointers == 1) {
                    if (wasArmed) {
                        GestureAction toRun = (wasHoldArmed && holdAction != GestureAction.NONE)
                                ? holdAction
                                : quickAction;
                        toRun.perform(GestureService.this);
                    } else if (!wasEverArmed) {
                        if (wasScroll || maxOrtho > touchSlop) {
                            passStrokeThrough(startX, startY, lastX, lastY, elapsed);
                        } else if (maxTravel <= touchSlop * 1.4f && elapsed <= 700L) {
                            passStrokeThrough(startX, startY, startX + 1.0f, startY, elapsed);
                        }
                    }
                }
                return true;
            }
            return true;
        }

        private void scheduleHoldCheck() {
            handler.removeCallbacks(holdRunnable);
            if (holdAction != GestureAction.NONE) {
                handler.postDelayed(holdRunnable, GesturePrefs.getHoldMs(GestureService.this));
            }
        }
    }
}
