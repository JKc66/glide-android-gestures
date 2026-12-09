package com.local.gesturerestorer.core;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

public final class HapticHelper {
    private HapticHelper() {}

    public static void pulse(Context ctx, boolean strong) {
        if (!GesturePrefs.isHapticEnabled(ctx)) return;
        Vibrator vib = getVibrator(ctx);
        if (vib == null || !vib.hasVibrator()) return;

        VibrationEffect effect;
        if (Build.VERSION.SDK_INT >= 30) {
            int effectId = strong ? VibrationEffect.EFFECT_CLICK : VibrationEffect.EFFECT_TICK;
            if (vib.areAllEffectsSupported(effectId) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES) {
                effect = VibrationEffect.createPredefined(effectId);
            } else {
                effect = VibrationEffect.createOneShot(strong ? 22L : 12L, strong ? 220 : 150);
            }
        } else {
            effect = VibrationEffect.createOneShot(strong ? 22L : 12L, strong ? 220 : 150);
        }

        try {
            if (Build.VERSION.SDK_INT >= 33) {
                VibrationAttributes attrs = VibrationAttributes.createForUsage(
                        VibrationAttributes.USAGE_ACCESSIBILITY);
                vib.vibrate(effect, attrs);
            } else {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .build();
                vib.vibrate(effect, attrs);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Vibrator getVibrator(Context ctx) {
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return vm != null ? vm.getDefaultVibrator() : null;
        }
        return (Vibrator) ctx.getSystemService(Context.VIBRATOR_SERVICE);
    }
}
