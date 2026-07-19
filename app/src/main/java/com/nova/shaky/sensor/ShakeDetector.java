package com.nova.shaky.sensor;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.nova.shaky.model.ShakeSettings;

import timber.log.Timber;

/**
 * Detects shake gestures using the device's accelerometer.
 * It filters out gravity, checks magnitude thresholds, debounces events,
 * and counts shakes within a configurable time window.
 */
public class ShakeDetector implements SensorEventListener {

    /** Callback invoked on the main looper when a shake sequence completes. */
    public interface OnShakeListener {
        void onShakeDetected(int shakeCount);
    }

    // Low-pass filter smoothing factor (0 < α < 1).
    // Higher = more lag but smoother gravity estimate.
    private static final float ALPHA = 0.75f;

    // Warmup period (ms) to let sensor values stabilize and gravity estimate converge
    private static final long WARMUP_MS = 500L;

    private final OnShakeListener listener;
    private ShakeSettings settings;

    // Low-pass filter state (gravity estimate)
    private float gravX = 0f;
    private float gravY = 0f;
    private float gravZ = 0f;

    // Shake accumulation state
    private int   shakeCount     = 0;
    private long  firstShakeTime = 0L;
    private long  lastShakeTime  = 0L;

    // Warmup tracking
    private long  activationTime = 0L;

    // Whether the detector is accepting sensor events
    private boolean active = false;

    /**
     * @param listener Callback that receives the final shake count
     * @param settings Initial settings snapshot
     */
    public ShakeDetector(OnShakeListener listener, ShakeSettings settings) {
        this.listener = listener;
        this.settings = settings;
    }

    // Settings and configuration

    /**
     * Replaces the current settings. Resets accumulated state so a settings
     * change does not produce a spurious dispatch.
     */
    public void updateSettings(ShakeSettings settings) {
        this.settings = settings;
        reset();
        Timber.d("ShakeDetector settings updated: threshold=%.1f, window=%dms",
                settings.getSensitivityThreshold(), settings.getShakeWindowMs());
    }

    /**
     * Enables or disables event processing.
     * When deactivated, accumulated state is also reset.
     */
    public void setActive(boolean active) {
        this.active = active;
        if (!active) {
            reset();
            activationTime = 0L;
            Timber.d("ShakeDetector deactivated");
        } else {
            activationTime = System.currentTimeMillis();
            Timber.d("ShakeDetector activated with warmup");
        }
    }

    // Sensor event callbacks

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!active) return;

        int sensorType = event.sensor.getType();
        if (sensorType != Sensor.TYPE_ACCELEROMETER && sensorType != Sensor.TYPE_LINEAR_ACCELERATION) {
            return;
        }

        long now = System.currentTimeMillis();

        // Step 1 — Extract user linear acceleration
        float linX, linY, linZ;
        if (sensorType == Sensor.TYPE_LINEAR_ACCELERATION) {
            // OEM sensor fusion already removed gravity
            linX = event.values[0];
            linY = event.values[1];
            linZ = event.values[2];
        } else {
            // TYPE_ACCELEROMETER: update low-pass filter to estimate gravity
            gravX = ALPHA * gravX + (1f - ALPHA) * event.values[0];
            gravY = ALPHA * gravY + (1f - ALPHA) * event.values[1];
            gravZ = ALPHA * gravZ + (1f - ALPHA) * event.values[2];

            // Subtract gravity to get linear (user-induced) acceleration
            linX = event.values[0] - gravX;
            linY = event.values[1] - gravY;
            linZ = event.values[2] - gravZ;
        }

        // Ignore sensor events during the warmup period to prevent false shake detections
        // caused by initial sensor noise or low-pass filter convergence
        if (now - activationTime < WARMUP_MS) {
            return;
        }

        // Step 2 — Compute magnitude of linear acceleration vector
        float magnitude = (float) Math.sqrt(linX * linX + linY * linY + linZ * linZ);

        // Discard sub-threshold events
        if (magnitude < settings.getSensitivityThreshold()) return;

        // Discard events too close to the previous shake (debounce)
        if (now - lastShakeTime < settings.getShakeIntervalMs()) return;

        // Step 3 — Accumulate within window
        if (shakeCount == 0) {
            // First shake of a new sequence
            firstShakeTime = now;
        } else if (now - firstShakeTime > settings.getShakeWindowMs()) {
            // Window expired before this shake arrived — dispatch what we had
            // and start a fresh sequence with the current shake as the first.
            dispatchShake();
            firstShakeTime = now;
        }

        lastShakeTime = now;
        shakeCount++;
        Timber.d("Shake #%d registered (magnitude=%.2f, sensor=%d)", shakeCount, magnitude, sensorType);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Accuracy changes do not affect shake detection logic
    }

    // Flush logic

    /**
     * Checks whether the current shake window has expired and, if so,
     * dispatches the accumulated count.
     *
     * <p>Called periodically from a {@link android.os.Handler} loop inside
     * {@link com.nova.shaky.service.ShakeMonitorService} at ~500 ms intervals.
     * This ensures a completed shake sequence is dispatched even if the user
     * stops shaking and no further sensor events arrive.</p>
     */
    public void checkAndFlush() {
        if (!active || shakeCount == 0) return;

        long now = System.currentTimeMillis();
        if (now - lastShakeTime >= settings.getShakeWindowMs()) {
            Timber.d("Flush triggered after window expiry");
            dispatchShake();
        }
    }

    // Helper methods

    /**
     * Dispatches the accumulated shake count to the listener, then resets state.
     * Counts of exactly 1 are silently discarded per the product specification.
     */
    private void dispatchShake() {
        int count = shakeCount;
        reset(); // Reset before callback to prevent re-entrancy issues

        if (count <= 1) {
            Timber.d("Single shake ignored (count=%d)", count);
            return;
        }

        Timber.i("Shake sequence dispatched: count=%d", count);
        listener.onShakeDetected(count);
    }

    /** Resets all accumulated shake state without touching settings or active flag. */
    public void reset() {
        shakeCount     = 0;
        firstShakeTime = 0L;
        lastShakeTime  = 0L;
    }
}
