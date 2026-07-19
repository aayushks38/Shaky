package com.nova.shaky.viewmodel;

import android.app.Application;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;

import com.nova.shaky.model.GestureEvent;
import com.nova.shaky.service.ServiceBridge;
import com.nova.shaky.service.ShakeMonitorService;
import com.nova.shaky.settings.SettingsManager;

import timber.log.Timber;

/**
 * ViewModel for {@link com.nova.shaky.ui.MainActivity}.
 *
 * <h3>Responsibilities</h3>
 * <ul>
 *   <li>Expose observable state to the Activity (service running, status text, gesture events)</li>
 *   <li>Provide {@link #startMonitoring} and {@link #stopMonitoring} commands</li>
 *   <li>Bridge {@link ServiceBridge} LiveData into derived LiveData consumers need</li>
 * </ul>
 *
 * <h3>LiveData bridging</h3>
 * The ViewModel observes {@link ServiceBridge} using {@code observeForever}, because
 * ViewModels are not {@link androidx.lifecycle.LifecycleOwner}s. Observers are
 * removed in {@link #onCleared()} to prevent leaks.
 */
public class MainViewModel extends AndroidViewModel {

    // ── Exposed LiveData ───────────────────────────────────────────

    private final MutableLiveData<String> statusMessage =
            new MutableLiveData<>("Ready to monitor");

    // ── ServiceBridge observers (registered forever, removed in onCleared) ──

    private final Observer<Boolean> serviceStateObserver;
    private final Observer<GestureEvent> gestureObserver;
    private final Observer<String> errorObserver;

    private final SettingsManager settingsManager;

    public MainViewModel(@NonNull Application application) {
        super(application);

        settingsManager = new SettingsManager(application);
        ServiceBridge bridge = ServiceBridge.getInstance();

        // Derive status text from service running state
        serviceStateObserver = running -> {
            if (Boolean.TRUE.equals(running)) {
                statusMessage.postValue("Listening for gestures…");
            } else {
                statusMessage.postValue("Monitoring stopped");
            }
            Timber.d("Service running state → %b", running);
        };

        // Update status text on every gesture event
        gestureObserver = event -> {
            if (event != null) {
                statusMessage.postValue(event.getLaunchMessage());
                Timber.d("Gesture event received: %s", event);
            }
        };

        // Surface errors to the UI
        errorObserver = error -> {
            if (error != null) {
                statusMessage.postValue("Error: " + error);
            }
        };

        bridge.isServiceRunning().observeForever(serviceStateObserver);
        bridge.getLatestGesture().observeForever(gestureObserver);
        bridge.getErrorMessage().observeForever(errorObserver);
    }

    // ── Observable API (read) ──────────────────────────────────────

    /** {@code true} while {@link ShakeMonitorService} is running. */
    public LiveData<Boolean> getServiceRunning() {
        return ServiceBridge.getInstance().isServiceRunning();
    }

    /** Latest detected gesture, or {@code null} if no gesture yet. */
    public LiveData<GestureEvent> getLastGestureEvent() {
        return ServiceBridge.getInstance().getLatestGesture();
    }

    /** Human-readable status text derived from service and gesture state. */
    public LiveData<String> getStatusMessage() {
        return statusMessage;
    }

    // ── Commands (write) ───────────────────────────────────────────

    /**
     * Starts the foreground monitoring service.
     *
     * @param context Caller context (Activity is fine — startForegroundService is safe)
     */
    public void startMonitoring(Context context) {
        Timber.i("startMonitoring() called");
        statusMessage.setValue("Starting…");
        Intent intent = new Intent(context, ShakeMonitorService.class);
        context.startForegroundService(intent);
    }

    /**
     * Stops the foreground monitoring service.
     *
     * @param context Caller context
     */
    public void stopMonitoring(Context context) {
        Timber.i("stopMonitoring() called");
        Intent intent = new Intent(context, ShakeMonitorService.class);
        context.stopService(intent);
        // ServiceBridge will post false via onDestroy; this is a local fast-path
        statusMessage.setValue("Monitoring stopped");
    }

    // ── Helpers ────────────────────────────────────────────────────

    /**
     * Returns a display label for the current sensitivity setting.
     */
    public String getSensitivityLabel() {
        float s = settingsManager.getSensitivity();
        if (s >= 16f) return "Low";
        if (s >= 13f) return "Medium";
        if (s >= 10f) return "High";
        return "Custom";
    }

    // ── Cleanup ────────────────────────────────────────────────────

    @Override
    protected void onCleared() {
        super.onCleared();
        ServiceBridge bridge = ServiceBridge.getInstance();
        bridge.isServiceRunning().removeObserver(serviceStateObserver);
        bridge.getLatestGesture().removeObserver(gestureObserver);
        bridge.getErrorMessage().removeObserver(errorObserver);
        Timber.d("MainViewModel cleared — observers removed");
    }
}
