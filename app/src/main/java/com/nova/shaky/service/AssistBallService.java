package com.nova.shaky.service;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.lifecycle.Observer;

import com.nova.shaky.R;
import com.nova.shaky.settings.SettingsManager;
import com.nova.shaky.ui.MainActivity;
import com.nova.shaky.utils.NotificationHelper;

import timber.log.Timber;

/**
 * Service that displays a draggable floating assist ball overlay.
 * Tapping it toggles the ShakeMonitorService.
 * Long pressing it opens MainActivity.
 */
public class AssistBallService extends Service {

    private static final int NOTIFICATION_ID = 1002;
    private WindowManager windowManager;
    private ImageView assistBallView;
    private SettingsManager settingsManager;
    private boolean isMonitoringActive = false;

    // Track state of observer to prevent leaks
    private final Observer<Boolean> monitoringStateObserver = new Observer<Boolean>() {
        @Override
        public void onChanged(Boolean active) {
            isMonitoringActive = Boolean.TRUE.equals(active);
            updateBallAppearance();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        Timber.i("AssistBallService :: onCreate");
        settingsManager = new SettingsManager(this);
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        // Start foreground immediately
        startForeground(NOTIFICATION_ID, buildNotification());

        // Create the floating view
        createAssistBallView();

        // Observe shake monitor running state
        ServiceBridge.getInstance().isServiceRunning().observeForever(monitoringStateObserver);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Timber.i("AssistBallService :: onDestroy");

        // Unobserve to prevent memory leaks
        ServiceBridge.getInstance().isServiceRunning().removeObserver(monitoringStateObserver);

        // Remove floating view
        if (assistBallView != null && windowManager != null) {
            try {
                windowManager.removeView(assistBallView);
            } catch (Exception e) {
                Timber.w(e, "Failed to remove assist ball view");
            }
            assistBallView = null;
        }
    }

    private Notification buildNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 2, notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
            .setContentTitle("Shaky Assist Ball")
            .setContentText("Assist Ball is active. Tap to toggle shake monitoring.")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build();
    }

    private void createAssistBallView() {
        assistBallView = new ImageView(this);
        assistBallView.setImageResource(R.drawable.ic_assist_ball);
        assistBallView.setBackgroundResource(R.drawable.bg_assist_ball);
        
        // Convert 48dp to pixels
        int sizePx = dpToPx(48);
        int paddingPx = dpToPx(10);
        assistBallView.setPadding(paddingPx, paddingPx, paddingPx, paddingPx);

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        
        // Position at middle right by default
        DisplayMetrics displayMetrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);
        params.x = displayMetrics.widthPixels - sizePx - dpToPx(8);
        params.y = displayMetrics.heightPixels / 2 - sizePx / 2;

        // Apply appearance based on current state
        updateBallAppearance();

        // Drag & Touch listener
        assistBallView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;
            private long touchStartTime;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        touchStartTime = System.currentTimeMillis();
                        // Bring ball to active alpha
                        assistBallView.setAlpha(1.0f);
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        
                        // Bound check within screen limits
                        DisplayMetrics metrics = new DisplayMetrics();
                        windowManager.getDefaultDisplay().getMetrics(metrics);
                        params.x = Math.max(0, Math.min(params.x, metrics.widthPixels - sizePx));
                        params.y = Math.max(0, Math.min(params.y, metrics.heightPixels - sizePx));

                        windowManager.updateViewLayout(assistBallView, params);
                        return true;

                    case MotionEvent.ACTION_UP:
                        long duration = System.currentTimeMillis() - touchStartTime;
                        float deltaX = event.getRawX() - initialTouchX;
                        float deltaY = event.getRawY() - initialTouchY;
                        double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY);

                        // Snapping mechanism to nearest edge (left or right)
                        DisplayMetrics upMetrics = new DisplayMetrics();
                        windowManager.getDefaultDisplay().getMetrics(upMetrics);
                        int middle = upMetrics.widthPixels / 2;
                        if (params.x + sizePx / 2 < middle) {
                            params.x = dpToPx(8); // Left snap
                        } else {
                            params.x = upMetrics.widthPixels - sizePx - dpToPx(8); // Right snap
                        }
                        windowManager.updateViewLayout(assistBallView, params);

                        // Differentiate Tap, Long Press, Drag
                        if (distance < 10) {
                            if (duration > 500) {
                                // Long press -> Open MainActivity
                                launchMainActivity();
                            } else {
                                // Tap -> Toggle shake monitoring service
                                toggleShakeMonitoring();
                            }
                        }

                        // Restore idle transparency
                        assistBallView.setAlpha(0.6f);
                        return true;
                }
                return false;
            }
        });

        // Set initial idle alpha
        assistBallView.setAlpha(0.6f);

        try {
            windowManager.addView(assistBallView, params);
            Timber.i("Assist Ball view successfully added to WindowManager");
        } catch (Exception e) {
            Timber.e(e, "Failed to add assist ball view to WindowManager");
            stopSelf();
        }
    }

    private void updateBallAppearance() {
        if (assistBallView == null) return;

        // Change background tint based on service state
        // Active = Green (#00C853), Inactive = Red (#FF1744)
        int color = isMonitoringActive ? Color.parseColor("#00C853") : Color.parseColor("#FF1744");
        assistBallView.getBackground().setTint(color);
    }

    private void toggleShakeMonitoring() {
        Intent serviceIntent = new Intent(this, ShakeMonitorService.class);
        if (isMonitoringActive) {
            Timber.i("Assist Ball: Stopping ShakeMonitorService");
            stopService(serviceIntent);
        } else {
            Timber.i("Assist Ball: Starting ShakeMonitorService");
            startForegroundService(serviceIntent);
        }
    }

    private void launchMainActivity() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
