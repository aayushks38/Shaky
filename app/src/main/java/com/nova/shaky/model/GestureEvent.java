package com.nova.shaky.model;

/**
 * Immutable data class representing a single detected shake gesture event.
 *
 * <p>Created by {@link com.nova.shaky.service.ShakeMonitorService} when the
 * {@link com.nova.shaky.sensor.ShakeDetector} dispatches a completed shake sequence,
 * and published to the UI via {@link com.nova.shaky.service.ServiceBridge}.</p>
 */
public final class GestureEvent {

    private final int shakeCount;
    private final long timestampMs;
    private final String targetApp;
    private final String launchMessage;

    /**
     * @param shakeCount    Number of shakes detected in the sequence
     * @param timestampMs   System.currentTimeMillis() at detection time
     * @param targetApp     Display name of the target application (e.g. "WhatsApp")
     * @param launchMessage Human-readable result message (e.g. "Launching WhatsApp...")
     */
    public GestureEvent(int shakeCount, long timestampMs,
                        String targetApp, String launchMessage) {
        this.shakeCount    = shakeCount;
        this.timestampMs   = timestampMs;
        this.targetApp     = targetApp;
        this.launchMessage = launchMessage;
    }

    public int getShakeCount()     { return shakeCount;    }
    public long getTimestampMs()   { return timestampMs;   }
    public String getTargetApp()   { return targetApp;     }
    public String getLaunchMessage() { return launchMessage; }

    @Override
    public String toString() {
        return "GestureEvent{count=" + shakeCount
                + ", app=" + targetApp
                + ", msg=" + launchMessage + "}";
    }
}
