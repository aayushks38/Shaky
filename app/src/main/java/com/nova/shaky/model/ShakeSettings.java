package com.nova.shaky.model;

/**
 * Immutable snapshot of all user-configurable shake detection settings.
 *
 * <p>Instances are created by {@link com.nova.shaky.settings.SettingsManager}
 * and consumed by {@link com.nova.shaky.sensor.ShakeDetector}
 * and {@link com.nova.shaky.service.ShakeMonitorService}.</p>
 */
public final class ShakeSettings {

    // Default and preset values

    /** Threshold for Low sensitivity preset (harder to trigger) */
    public static final float SENSITIVITY_LOW    = 16.0f; // m/s²

    /** Threshold for Medium sensitivity preset (recommended) */
    public static final float SENSITIVITY_MEDIUM = 13.0f; // m/s²

    /** Threshold for High sensitivity preset (easier to trigger) */
    public static final float SENSITIVITY_HIGH   = 10.0f; // m/s²

    /** Default sensitivity applied on first launch */
    public static final float SENSITIVITY_DEFAULT = SENSITIVITY_MEDIUM;

    /** Default shake detection window in milliseconds */
    public static final long SHAKE_WINDOW_MS_DEFAULT = 2000L;

    /** Minimum time between registered shake events in milliseconds */
    public static final long SHAKE_INTERVAL_MS_DEFAULT = 100L;

    // Settings properties

    /** Minimum acceleration magnitude (m/s²) to register as a shake */
    private final float sensitivityThreshold;

    /** Maximum time window (ms) in which shakes are accumulated */
    private final long shakeWindowMs;

    /** Minimum interval (ms) between consecutive shake registrations */
    private final long shakeIntervalMs;

    private final boolean vibrationEnabled;
    private final boolean toastEnabled;
    private final boolean animationEnabled;
    private final boolean assistBallEnabled;
    private final boolean performanceMode;



    public ShakeSettings(float sensitivityThreshold,
                         long shakeWindowMs,
                         long shakeIntervalMs,
                         boolean vibrationEnabled,
                         boolean toastEnabled,
                         boolean animationEnabled,
                         boolean assistBallEnabled,
                         boolean performanceMode) {
        this.sensitivityThreshold = sensitivityThreshold;
        this.shakeWindowMs        = shakeWindowMs;
        this.shakeIntervalMs      = shakeIntervalMs;
        this.vibrationEnabled     = vibrationEnabled;
        this.toastEnabled         = toastEnabled;
        this.animationEnabled     = animationEnabled;
        this.assistBallEnabled    = assistBallEnabled;
        this.performanceMode      = performanceMode;
    }



    /** Returns a settings object with all values set to their defaults. */
    public static ShakeSettings defaults() {
        return new ShakeSettings(
            SENSITIVITY_DEFAULT,
            SHAKE_WINDOW_MS_DEFAULT,
            SHAKE_INTERVAL_MS_DEFAULT,
            true,   // vibration
            true,   // toast
            true,   // animation
            true,   // assistBallEnabled
            false   // performanceMode
        );
    }



    public float getSensitivityThreshold() { return sensitivityThreshold; }
    public long getShakeWindowMs()         { return shakeWindowMs;        }
    public long getShakeIntervalMs()       { return shakeIntervalMs;      }
    public boolean isVibrationEnabled()    { return vibrationEnabled;     }
    public boolean isToastEnabled()        { return toastEnabled;         }
    public boolean isAnimationEnabled()    { return animationEnabled;     }
    public boolean isAssistBallEnabled()   { return assistBallEnabled;    }
    public boolean isPerformanceMode()     { return performanceMode;      }
}
