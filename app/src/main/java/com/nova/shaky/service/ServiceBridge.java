package com.nova.shaky.service;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nova.shaky.model.GestureEvent;

/**
 * Process-singleton bridge for in-process communication between
 * {@link ShakeMonitorService} and the UI-layer ViewModels.
 *
 * <h3>Why this instead of LocalBroadcastManager?</h3>
 * LocalBroadcastManager is deprecated. This singleton holds
 * {@link MutableLiveData} that the service posts to and the ViewModel
 * observes — providing lifecycle-aware, type-safe, zero-overhead IPC.
 *
 * <h3>Thread safety</h3>
 * {@link MutableLiveData#postValue(Object)} is safe to call from any thread
 * (including the sensor callback thread). The singleton instance is created
 * with double-checked locking.
 */
public final class ServiceBridge {

    private static volatile ServiceBridge instance;

    private final MutableLiveData<GestureEvent> latestGesture =
            new MutableLiveData<>(null);

    private final MutableLiveData<Boolean> serviceRunning =
            new MutableLiveData<>(false);

    private final MutableLiveData<String> errorMessage =
            new MutableLiveData<>(null);

    // Private constructor — use getInstance()
    private ServiceBridge() {}

    /** Returns the process-singleton instance. Thread-safe via double-checked locking. */
    public static ServiceBridge getInstance() {
        if (instance == null) {
            synchronized (ServiceBridge.class) {
                if (instance == null) {
                    instance = new ServiceBridge();
                }
            }
        }
        return instance;
    }



    /** Observable stream of gesture events dispatched by the service. */
    public LiveData<GestureEvent> getLatestGesture() {
        return latestGesture;
    }

    /** Observable boolean: {@code true} while the foreground service is running. */
    public LiveData<Boolean> isServiceRunning() {
        return serviceRunning;
    }

    /** Observable error messages for display in the UI. */
    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }



    /**
     * Posts a newly detected gesture.
     * Safe to call from any thread (uses {@code postValue} internally).
     */
    public void postGesture(GestureEvent event) {
        latestGesture.postValue(event);
    }

    /**
     * Posts the current service running state.
     * Safe to call from any thread.
     */
    public void postServiceState(boolean running) {
        serviceRunning.postValue(running);
    }

    /**
     * Posts a human-readable error message.
     * Safe to call from any thread.
     */
    public void postError(String message) {
        errorMessage.postValue(message);
    }

    /**
     * Resets all LiveData to their idle states.
     * Called when the service is destroyed to ensure UI reflects stopped state.
     */
    public void reset() {
        latestGesture.postValue(null);
        serviceRunning.postValue(false);
        errorMessage.postValue(null);
    }
}
