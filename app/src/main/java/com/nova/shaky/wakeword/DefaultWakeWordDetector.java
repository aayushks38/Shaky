package com.nova.shaky.wakeword;

import timber.log.Timber;

public class DefaultWakeWordDetector implements WakeWordDetector {

    private boolean isDetecting = false;

    @Override
    public boolean isSupported() {
        // Return false as a placeholder implementation until Porcupine is integrated
        return false;
    }

    @Override
    public void startDetection(WakeWordListener listener) {
        if (!isSupported()) {
            Timber.w("DefaultWakeWordDetector: Always-on wake word is not supported in this placeholder implementation.");
            if (listener != null) {
                listener.onError("Wake word engine not integrated");
            }
            return;
        }
        isDetecting = true;
        Timber.i("DefaultWakeWordDetector: started wake word detection");
    }

    @Override
    public void stopDetection() {
        if (isDetecting) {
            isDetecting = false;
            Timber.i("DefaultWakeWordDetector: stopped wake word detection");
        }
    }

    @Override
    public void destroy() {
        stopDetection();
        Timber.d("DefaultWakeWordDetector destroyed");
    }
}
