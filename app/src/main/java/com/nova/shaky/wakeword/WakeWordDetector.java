package com.nova.shaky.wakeword;

public interface WakeWordDetector {
    interface WakeWordListener {
        void onWakeWordDetected();
        void onError(String errorMsg);
    }

    boolean isSupported();
    void startDetection(WakeWordListener listener);
    void stopDetection();
    void destroy();
}
