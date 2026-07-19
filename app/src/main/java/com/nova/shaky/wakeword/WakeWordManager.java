package com.nova.shaky.wakeword;

import android.content.Context;

import timber.log.Timber;

public class WakeWordManager {

    private final WakeWordDetector detector;

    public WakeWordManager(Context context) {
        // Use default placeholder implementation
        this.detector = new DefaultWakeWordDetector();
    }

    public boolean isWakeWordSupported() {
        return detector.isSupported();
    }

    public void startListening(WakeWordDetector.WakeWordListener listener) {
        Timber.d("WakeWordManager: start listening");
        detector.startDetection(listener);
    }

    public void stopListening() {
        Timber.d("WakeWordManager: stop listening");
        detector.stopDetection();
    }

    public void destroy() {
        detector.destroy();
    }
}
