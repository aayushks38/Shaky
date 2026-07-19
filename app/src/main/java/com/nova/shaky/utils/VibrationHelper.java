package com.nova.shaky.utils;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import timber.log.Timber;

/**
 * Abstracts the vibration API differences across API levels.
 *
 * <ul>
 *   <li>API 31+ (S) — uses {@link VibratorManager} to obtain the default vibrator</li>
 *   <li>API 28–30   — uses the legacy {@link Vibrator} service directly</li>
 *   <li>All paths   — uses {@link VibrationEffect} (API 26+) which is safe here
 *                     because our minSdk is 28</li>
 * </ul>
 */
public class VibrationHelper {

    /**
     * Double-buzz pattern: short pause, two 100 ms pulses with a 50 ms gap.
     * Pattern: [delay, on, off, on] in milliseconds.
     */
    private static final long[] DOUBLE_BUZZ_PATTERN = {0L, 100L, 60L, 100L};

    private final Vibrator vibrator;

    /**
     * @param context Any context — application context is used to obtain the system service.
     */
    public VibrationHelper(Context context) {
        Context appCtx = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager =
                    (VibratorManager) appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = (manager != null) ? manager.getDefaultVibrator() : null;
        } else {
            vibrator = (Vibrator) appCtx.getSystemService(Context.VIBRATOR_SERVICE);
        }
    }

    /**
     * Triggers a short double-buzz to confirm gesture detection.
     * Does nothing if the device has no vibrator.
     */
    public void vibrateOnGesture() {
        if (vibrator == null || !vibrator.hasVibrator()) {
            Timber.w("Vibrator not available — skipping haptic feedback");
            return;
        }

        // Repeat = -1 means play once (do not loop)
        VibrationEffect effect = VibrationEffect.createWaveform(DOUBLE_BUZZ_PATTERN, -1);
        vibrator.vibrate(effect);
        Timber.d("Haptic feedback triggered");
    }

    /**
     * Cancels any ongoing vibration.
     * Call from {@code onDestroy} of the service to avoid stuck vibration.
     */
    public void cancel() {
        if (vibrator != null) {
            vibrator.cancel();
        }
    }
}
