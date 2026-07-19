package com.nova.shaky.utils;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.nova.shaky.R;
import com.nova.shaky.service.ShakeMonitorService;
import com.nova.shaky.ui.MainActivity;

/**
 * Centralises notification channel creation and foreground service notification building.
 *
 * <p>Must call {@link #createNotificationChannel()} once before the foreground
 * service starts — calling it multiple times is safe (idempotent).</p>
 */
public class NotificationHelper {

    /** Stable channel ID for the gesture monitoring channel. */
    public static final String CHANNEL_ID = "nova_monitoring_channel";

    /** Notification ID used for the foreground service notification. */
    public static final int NOTIFICATION_ID = 1001;

    /** Intent action sent by the "Stop Monitoring" notification action. */
    public static final String ACTION_STOP = "com.nova.shaky.ACTION_STOP";

    /** Intent actions for pause and resume. */
    public static final String ACTION_PAUSE = "com.nova.shaky.ACTION_PAUSE";
    public static final String ACTION_RESUME = "com.nova.shaky.ACTION_RESUME";

    private final Context appContext;

    /**
     * @param context Any context — application context stored internally.
     */
    public NotificationHelper(Context context) {
        this.appContext = context.getApplicationContext();
    }

    // ── Channel ────────────────────────────────────────────────────

    /**
     * Creates the notification channel required on API 26+.
     * Safe to call multiple times — the system ignores duplicate creation.
     */
    public void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW   // Low: no sound, no heads-up
        );
        channel.setDescription(appContext.getString(R.string.notification_channel_desc));
        channel.setShowBadge(false);
        channel.enableVibration(false);
        channel.enableLights(false);

        NotificationManager manager =
                appContext.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    // ── Foreground notification ────────────────────────────────────

    /**
     * Builds and returns the persistent foreground service notification.
     *
     * <p>Tapping the notification opens {@link MainActivity}.
     * The "Stop Monitoring" action sends {@link #ACTION_STOP} to the service.</p>
     */
    public Notification buildServiceNotification() {
        return buildServiceNotification(0, false);
    }

    public Notification buildServiceNotification(int gestureCount, boolean isPaused) {
        // Content intent — tap notification → open MainActivity
        Intent openIntent = new Intent(appContext, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPending = PendingIntent.getActivity(
            appContext, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Stop action intent
        Intent stopIntent = new Intent(appContext, ShakeMonitorService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(
            appContext, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Toggle action (Pause/Resume)
        Intent toggleIntent = new Intent(appContext, ShakeMonitorService.class);
        toggleIntent.setAction(isPaused ? ACTION_RESUME : ACTION_PAUSE);
        PendingIntent togglePending = PendingIntent.getService(
            appContext, 2, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String title = isPaused ? "Shaky is paused" : appContext.getString(R.string.notification_title);
        
        String text;
        if (isPaused) {
            text = "Monitoring is paused.";
        } else {
            text = appContext.getString(R.string.notification_text) + " | Detected: " + gestureCount;
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openPending)
            .setOngoing(true)          // Cannot be dismissed by swiping
            .setSilent(true)           // No sound
            .setShowWhen(false)        // Hide timestamp
            .setForegroundServiceBehavior(
                NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
            );

        // Add Pause or Resume action
        if (isPaused) {
            builder.addAction(
                android.R.drawable.ic_media_play,
                "Resume",
                togglePending
            );
        } else {
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "Pause",
                togglePending
            );
        }

        // Add Stop action
        builder.addAction(
            R.drawable.ic_stop,
            appContext.getString(R.string.notification_action_stop),
            stopPending
        );

        return builder.build();
    }
}
