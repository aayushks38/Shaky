package com.shaky.sensor;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;

import com.shaky.model.ShakeSettings;

import timber.log.Timber;

/**
 * Detects shake gestures using the device's accelerometer.
 *
 * <h3>How counting works</h3>
 * Each time the magnitude of linear acceleration crosses the threshold (and the
 * debounce gap has passed), the internal counter increments and
 * {@link OnShakeListener#onShakeProgress} fires with the running total so the
 * UI can show live feedback ("× 1", "× 2", …).
 *
 * Once the user stops shaking and {@link #checkAndFlush} sees that
 * {@code FLUSH_WINDOW_MS} has elapsed since the last shake, the final count is
 * dispatched via {@link OnShakeListener#onShakeDetected} and the counter resets.
 */
public class ShakeDetector implements SensorEventListener {

    /** Callbacks for shake progress and final detection. */
    public interface OnShakeListener {
        /**
         * Called immediately after each individual shake is registered.
         * Use this to show real-time feedback to the user.
         *
         * @param currentCount Running shake count in the current sequence
         */
        void onShakeProgress(int currentCount);

        /**
         * Called once the shake sequence is complete (after the flush window
         * expires with no new shakes).
         *
         * @param shakeCount Total shakes in the completed sequence
         */
        void onShakeDetected(int shakeCount);
    }

    // Low-pass filter smoothing factor (0 < α < 1).
    // Higher = more lag but smoother gravity estimate.
    private static final float ALPHA = 0.75f;

    // Warmup period (ms) to let sensor values stabilise after activation
    private static final long WARMUP_MS = 500L;

    /**
     * How long (ms) after the LAST shake before we flush the accumulated count
     * to the listener. Shorter = faster response; longer = more time to add shakes.
     */
    private static final long FLUSH_WINDOW_MS = 700L;

    private final OnShakeListener listener;
    private ShakeSettings settings;

    // Low-pass filter state (gravity estimate)
    private float gravX = 0f;
    private float gravY = 0f;
    private float gravZ = 0f;

    // Shake accumulation state
    private int  shakeCount    = 0;
    private long lastShakeTime = 0L;

    // Warmup tracking
    private long activationTime = 0L;

    // Whether the detector is accepting sensor events
    private boolean active = false;

    /**
     * @param listener Callback that receives progress ticks and the final shake count
     * @param settings Initial settings snapshot
     */
    public ShakeDetector(OnShakeListener listener, ShakeSettings settings) {
        this.listener = listener;
        this.settings = settings;
    }

    // ── Settings ────────────────────────────────────────────────────────────

    /**
     * Replaces the current settings. Resets accumulated state so a settings
     * change does not produce a spurious dispatch.
     */
    public void updateSettings(ShakeSettings settings) {
        this.settings = settings;
        reset();
        Timber.d("ShakeDetector settings updated: threshold=%.1f", settings.getSensitivityThreshold());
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
            Timber.d("ShakeDetector activated (warmup %dms)", WARMUP_MS);
        }
    }

    // ── Sensor callbacks ─────────────────────────────────────────────────────

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!active) return;

        int sensorType = event.sensor.getType();
        if (sensorType != Sensor.TYPE_ACCELEROMETER && sensorType != Sensor.TYPE_LINEAR_ACCELERATION) {
            return;
        }

        long now = System.currentTimeMillis();

        // Step 1 — Extract linear (user-induced) acceleration
        float linX, linY, linZ;
        if (sensorType == Sensor.TYPE_LINEAR_ACCELERATION) {
            linX = event.values[0];
            linY = event.values[1];
            linZ = event.values[2];
        } else {
            // Estimate and remove gravity via low-pass filter
            gravX = ALPHA * gravX + (1f - ALPHA) * event.values[0];
            gravY = ALPHA * gravY + (1f - ALPHA) * event.values[1];
            gravZ = ALPHA * gravZ + (1f - ALPHA) * event.values[2];
            linX = event.values[0] - gravX;
            linY = event.values[1] - gravY;
            linZ = event.values[2] - gravZ;
        }

        // Skip events during warmup to avoid false positives
        if (now - activationTime < WARMUP_MS) return;

        // Step 2 — Magnitude of linear acceleration
        float magnitude = (float) Math.sqrt(linX * linX + linY * linY + linZ * linZ);

        // Below threshold → not a shake
        if (magnitude < settings.getSensitivityThreshold()) return;

        // Too close to the previous shake → debounce
        long gap = now - lastShakeTime;
        if (gap < settings.getShakeIntervalMs()) return;

        // Step 3 — Register this shake in the running sequence.
        // If the gap is too long (> 450ms), the user is likely walking or making casual movement.
        // We reset the sequence to a count of 1.
        if (shakeCount > 0 && gap > 450L) {
            Timber.d("Shake interval too slow (%dms) — resetting sequence to count=1", gap);
            shakeCount = 1;
        } else {
            shakeCount++;
        }
        lastShakeTime = now;
        Timber.d("Shake #%d (magnitude=%.2f)", shakeCount, magnitude);

        // Notify listener immediately so UI can show live count
        listener.onShakeProgress(shakeCount);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used
    }

    // ── Flush ────────────────────────────────────────────────────────────────

    /**
     * Called periodically (~every 200 ms) from the service's Handler loop.
     * Once the user stops shaking for {@link #FLUSH_WINDOW_MS} ms, the
     * accumulated count is dispatched and the state is reset.
     */
    public void checkAndFlush() {
        if (!active || shakeCount == 0) return;

        long now = System.currentTimeMillis();
        if (now - lastShakeTime >= FLUSH_WINDOW_MS) {
            Timber.d("Flush: dispatching shake count=%d", shakeCount);
            dispatchShake();
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void dispatchShake() {
        int count = shakeCount;
        reset(); // reset before callback to avoid re-entrancy
        Timber.i("Shake sequence complete: count=%d", count);
        listener.onShakeDetected(count);
    }

    /** Resets accumulated shake state (does not touch settings or active flag). */
    public void reset() {
        shakeCount    = 0;
        lastShakeTime = 0L;
    }
}
