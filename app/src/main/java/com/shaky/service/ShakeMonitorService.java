package com.shaky.service;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.content.SharedPreferences;
import android.os.Looper;

import androidx.annotation.Nullable;


import com.shaky.model.GestureEvent;
import com.shaky.model.LaunchResult;
import com.shaky.model.ShakeSettings;
import com.shaky.repository.AppLauncherRepository;
import com.shaky.sensor.PocketDetector;
import com.shaky.sensor.ShakeDetector;
import com.shaky.settings.SettingsManager;
import com.shaky.utils.NotificationHelper;
import com.shaky.utils.PermissionHelper;
import com.shaky.utils.VibrationHelper;

import timber.log.Timber;

/**
 * Foreground service that continuously monitors the device accelerometer
 * for shake gestures and launches configured applications upon detection.
 *
 * <h3>Lifecycle</h3>
 * <pre>
 * onCreate()        — initialise dependencies, create notification channel
 * onStartCommand()  — start foreground, register sensor listener, begin flush loop
 * onDestroy()       — unregister sensor, stop flush loop, broadcast stopped state
 * </pre>
 *
 * <h3>Communication</h3>
 * Events are published to {@link ServiceBridge} (singleton LiveData holder),
 * which ViewModels observe directly. This avoids deprecated LocalBroadcastManager
 * and keeps IPC lightweight and type-safe.
 *
 * <h3>Restart behaviour</h3>
 * Returns {@link #START_STICKY} so the system restarts this service after
 * it is killed due to memory pressure, maintaining background monitoring.
 */
public class ShakeMonitorService extends Service
        implements ShakeDetector.OnShakeListener {

    /**
     * How often (ms) the service checks whether the shake window has expired
     * and there are un-dispatched shakes. ~500 ms is a good balance between
     * responsiveness and CPU usage.
     */
    /** Poll the shake detector every 200 ms for fast flush response. */
    private static final long FLUSH_INTERVAL_MS = 200L;

    // Dependencies

    private SensorManager        sensorManager;
    private ShakeDetector        shakeDetector;
    private AppLauncherRepository launcherRepository;
    private VibrationHelper      vibrationHelper;
    private SettingsManager      settingsManager;
    private NotificationHelper   notificationHelper;
    private OverlayWindowHelper  overlayWindowHelper;
    private ShakeCounterOverlay  shakeCounterOverlay;
    private PocketDetector       pocketDetector;
    private int                  gestureCount = 0;
    private boolean              isPaused = false;
    private SharedPreferences.OnSharedPreferenceChangeListener preferenceChangeListener;

    // Flush loop

    private final Handler     flushHandler  = new Handler(Looper.getMainLooper());
    private final Runnable    flushRunnable = new Runnable() {
        @Override
        public void run() {
            if (shakeDetector != null) {
                shakeDetector.checkAndFlush();
            }
            flushHandler.postDelayed(this, FLUSH_INTERVAL_MS);
        }
    };

    private final BroadcastReceiver screenStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_ON.equals(action) || Intent.ACTION_SCREEN_OFF.equals(action)) {
                Timber.d("Screen state changed: %s. Re-registering shake sensor.", action);
                unregisterShakeSensor();
                registerShakeSensor();
            }
        }
    };

    private int getBatteryLevel() {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                batteryStatus = registerReceiver(null, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                batteryStatus = registerReceiver(null, filter);
            }
        } catch (Exception e) {
            Timber.w(e, "Failed to query battery level via receiver");
        }
        if (batteryStatus != null) {
            int level = batteryStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batteryStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level != -1 && scale != -1) {
                return (int) ((level / (float) scale) * 100);
            }
        }
        return 100;
    }

    // Service lifecycle

    @Override
    public void onCreate() {
        super.onCreate();
        Timber.d("ShakeMonitorService :: onCreate");

        // Instantiate dependencies
        sensorManager      = (SensorManager) getSystemService(SENSOR_SERVICE);
        settingsManager    = new SettingsManager(this);
        launcherRepository = new AppLauncherRepository(this);
        vibrationHelper    = new VibrationHelper(this);
        notificationHelper = new NotificationHelper(this);
        overlayWindowHelper  = new OverlayWindowHelper(this);
        shakeCounterOverlay  = new ShakeCounterOverlay(this);
        pocketDetector       = new PocketDetector();

        // Ensure notification channel exists before startForeground
        notificationHelper.createNotificationChannel();

        // Build ShakeDetector with current user settings
        ShakeSettings settings = settingsManager.getSettings();
        shakeDetector = new ShakeDetector(this, settings);

        // Dynamic preference listener to update detector settings on the fly
        preferenceChangeListener = (sharedPreferences, key) -> {
            if (shakeDetector != null && settingsManager != null) {
                Timber.d("Preferences updated, applying new settings to ShakeDetector");
                shakeDetector.updateSettings(settingsManager.getSettings());
            }
        };
        settingsManager.registerListener(preferenceChangeListener);

        // Register screen state receiver to ensure sensor stays registered/alive across screen state changes
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(screenStateReceiver, filter);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            if (NotificationHelper.ACTION_STOP.equals(action)) {
                Timber.i("Stop action received from notification");
                stopSelf();
                return START_NOT_STICKY;
            } else if (NotificationHelper.ACTION_PAUSE.equals(action)) {
                Timber.i("Pause action received");
                if (!isPaused) {
                    isPaused = true;
                    unregisterShakeSensor();
                    updateNotification();
                }
                return START_STICKY;
            } else if (NotificationHelper.ACTION_RESUME.equals(action)) {
                Timber.i("Resume action received");
                if (isPaused) {
                    isPaused = false;
                    registerShakeSensor();
                    updateNotification();
                }
                return START_STICKY;
            }
        }

        Timber.i("ShakeMonitorService :: starting foreground");

        isPaused = false;
        gestureCount = 0;

        // Start foreground with correct service type (required on API 29+)
        updateNotification();

        // Show the tiny overlay so that the system recognises this UID
        // as having a visible window — required for BAL on API 34+.
        overlayWindowHelper.show();

        // Activate sensor listener
        registerShakeSensor();

        // Start the periodic flush loop
        flushHandler.postDelayed(flushRunnable, FLUSH_INTERVAL_MS);

        // Publish running state to UI
        ServiceBridge.getInstance().postServiceState(true);

        return START_STICKY; // Restart automatically if killed by the system
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Timber.i("ShakeMonitorService :: onDestroy");

        try {
            unregisterReceiver(screenStateReceiver);
        } catch (Exception e) {
            Timber.w("Failed to unregister screenStateReceiver: %s", e.getMessage());
        }

        unregisterShakeSensor();
        flushHandler.removeCallbacks(flushRunnable);
        vibrationHelper.cancel();
        overlayWindowHelper.dismiss();
        shakeCounterOverlay.dismiss();

        // Notify UI that the service has stopped
        ServiceBridge.getInstance().postServiceState(false);

        if (settingsManager != null && preferenceChangeListener != null) {
            settingsManager.unregisterListener(preferenceChangeListener);
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // Called when the user swipes away the app from recents.
        // The service intentionally continues (START_STICKY handles restart).
        Timber.w("Task removed — foreground service will continue");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Not a bound service
    }

    // Sensor registration and management

    private void registerShakeSensor() {
        Sensor targetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION);
        boolean isLinear = true;

        if (targetSensor == null) {
            Timber.i("Linear acceleration sensor not available, falling back to standard accelerometer");
            targetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            isLinear = false;
        }

        if (targetSensor == null) {
            Timber.e("No suitable accelerometer sensor available on this device");
            ServiceBridge.getInstance().postError(
                "Accelerometer sensor is not available on this device."
            );
            stopSelf();
            return;
        }

        shakeDetector.setActive(true);

        // Determine rate based on battery level (below 15% drops rate to save battery)
        int batteryLevel = getBatteryLevel();
        int sensorDelay = SensorManager.SENSOR_DELAY_GAME;
        if (batteryLevel < 15) {
            sensorDelay = SensorManager.SENSOR_DELAY_NORMAL;
            Timber.i("Low battery (%d%%). Using SENSOR_DELAY_NORMAL to conserve power.", batteryLevel);
        } else {
            Timber.d("Battery level: %d%%. Using SENSOR_DELAY_GAME.", batteryLevel);
        }

        boolean registered = sensorManager.registerListener(
            shakeDetector,
            targetSensor,
            sensorDelay
        );

        if (!registered) {
            Timber.e("Failed to register sensor listener");
            stopSelf();
            return;
        }

        pocketDetector.start(sensorManager);

        Timber.d("Sensor listener registered. Sensor: %s, Delay: %d",
                isLinear ? "Linear Acceleration" : "Accelerometer", sensorDelay);
    }

    private void unregisterShakeSensor() {
        if (shakeDetector != null) {
            sensorManager.unregisterListener(shakeDetector);
            shakeDetector.setActive(false);
        }
        if (pocketDetector != null) {
            pocketDetector.stop(sensorManager);
        }
    }

    private void updateNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.NOTIFICATION_ID,
                notificationHelper.buildServiceNotification(gestureCount, isPaused),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            );
        } else {
            startForeground(
                NotificationHelper.NOTIFICATION_ID,
                notificationHelper.buildServiceNotification(gestureCount, isPaused)
            );
        }
    }

    // Shake event listener callbacks

    /**
     * Called by {@link ShakeDetector} on the main thread when a complete
     * shake sequence has been dispatched.
     *
     * @param shakeCount Number of shakes in the sequence
     */
    /**
     * Called by {@link ShakeDetector} on every individual shake so the UI can
     * show a live running count to help users understand the shake system.
     */
    @Override
    public void onShakeProgress(int currentCount) {
        shakeCounterOverlay.showCount(currentCount);
    }

    @Override
    public void onShakeDetected(int shakeCount) {
        Timber.i("onShakeDetected: count=%d", shakeCount);

        if (pocketDetector != null && pocketDetector.isPhoneInPocket()) {
            Timber.i("Shake gesture ignored because the phone is detected to be in a pocket/bag.");
            return;
        }

        // Find the mapping for this shake count from active mappings
        com.shaky.model.AppMappingItem matchedItem = null;
        java.util.List<com.shaky.model.AppMappingItem> mappings = settingsManager.getActiveMappings();
        for (com.shaky.model.AppMappingItem item : mappings) {
            if (item.getShakeCount() == shakeCount) {
                matchedItem = item;
                break;
            }
        }

        if (matchedItem == null) {
            Timber.d("No action registered for shake count %d", shakeCount);
            shakeCounterOverlay.hide();
            return;
        }

        // Check if this mapping is for the assistant
        if ("assistant".equals(matchedItem.getPackageName())) {
            shakeCounterOverlay.hide();
            if (settingsManager.getAssistantSettings().isAssistantEnabled()) {
                Timber.i("Launching Shaky Assistant Activity...");
                Intent assistantIntent = new Intent(this, com.shaky.assistant.AssistantActivity.class);
                PermissionHelper.startActivityFromBackground(this, assistantIntent);

                gestureCount++;
                updateNotification();

                ShakeSettings settings = settingsManager.getSettings();
                if (settings.isVibrationEnabled()) {
                    vibrationHelper.vibrateOnGesture();
                }

                GestureEvent event = new GestureEvent(
                    shakeCount,
                    System.currentTimeMillis(),
                    matchedItem.getAppName(),
                    "Launching Shaky Assistant..."
                );
                ServiceBridge.getInstance().postGesture(event);
            } else {
                Timber.w("Assistant triggered but it is disabled in settings");
            }
            return;
        }

        // Regular app launch
        String appName = matchedItem.getAppName();
        ShakeSettings settings = settingsManager.getSettings();

        // Haptic feedback
        if (settings.isVibrationEnabled()) {
            vibrationHelper.vibrateOnGesture();
        }

        // Hide the live counter bubble now that the sequence is resolved
        shakeCounterOverlay.hide();

        // Launch the mapped application
        LaunchResult result = launcherRepository.launch(shakeCount);

        if (result instanceof LaunchResult.Success) {
            gestureCount++;
            updateNotification();
        }

        // Build a human-readable result message
        String launchMessage = buildLaunchMessage(appName, result);
        Timber.i("Launch result for %s: %s", appName, result);

        // Publish the gesture event to all UI observers
        GestureEvent event = new GestureEvent(
            shakeCount,
            System.currentTimeMillis(),
            appName,
            launchMessage
        );
        ServiceBridge.getInstance().postGesture(event);
    }

    // Helper methods

    private String buildLaunchMessage(String appName, LaunchResult result) {
        if (result instanceof LaunchResult.Success) {
            return "Launching " + appName + "…";
        } else if (result instanceof LaunchResult.AppNotInstalled) {
            return appName + " is not installed.";
        } else if (result instanceof LaunchResult.Cooldown) {
            return "Please wait before shaking again.";
        } else if (result instanceof LaunchResult.Error) {
            return "Error: " + ((LaunchResult.Error) result).getMessage();
        }
        return "Unknown result";
    }
}
