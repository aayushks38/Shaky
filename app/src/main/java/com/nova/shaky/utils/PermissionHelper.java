package com.nova.shaky.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.app.ActivityOptions;
import android.app.PendingIntent;
import timber.log.Timber;

/**
 * Utility class for checking and requesting runtime permissions.
 *
 * <p>Only permissions actually required by this application are handled here.
 * No logic lives in Activities — they delegate to this class.</p>
 */
public final class PermissionHelper {

    /** Request code used when asking for POST_NOTIFICATIONS via Activity. */
    public static final int REQUEST_CODE_NOTIFICATIONS = 100;

    // Prevent instantiation
    private PermissionHelper() {}

    // ── Notification permission (API 33+) ──────────────────────────

    /**
     * Returns {@code true} if the app has permission to post notifications.
     * Always returns {@code true} below API 33 (permission not required).
     */
    public static boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    /**
     * Requests {@code POST_NOTIFICATIONS} permission on API 33+.
     * Does nothing on earlier API levels.
     *
     * @param activity The calling activity (used as the permission request host)
     */
    public static void requestNotificationPermission(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                activity,
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQUEST_CODE_NOTIFICATIONS
            );
        }
    }

    /**
     * Returns {@code true} if the user has permanently denied the permission
     * (i.e. "Don't ask again" was selected). At this point the app must direct
     * the user to Settings manually.
     */
    public static boolean shouldShowRationale(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return activity.shouldShowRequestPermissionRationale(
                Manifest.permission.POST_NOTIFICATIONS
            );
        }
        return false;
    }

    // ── Settings navigation ────────────────────────────────────────

    /**
     * Opens the system app settings screen for this application, allowing the
     * user to manually grant permissions that were permanently denied.
     */
    public static void openAppSettings(Context context) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    /**
     * Returns {@code true} if the app has permission to draw over other apps.
     * Required on Android 10+ to launch activities from a background service.
     */
    public static boolean hasDrawOverlaysPermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.canDrawOverlays(context);
        }
        return true;
    }

    /**
     * Opens the system settings screen for drawing over other apps.
     */
    public static void requestDrawOverlaysPermission(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + activity.getPackageName())
            );
            activity.startActivity(intent);
        }
    }

    /**
     * Safely starts an activity from a background context (like a Service) on all Android versions.
     *
     * <p>With the overlay window from {@link com.nova.shaky.service.OverlayWindowHelper},
     * the UID has a visible window and the system allows direct {@code startActivity}.
     * A PendingIntent fallback is included for edge cases on Android 14+.</p>
     */
    public static void startActivityFromBackground(Context context, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        
        try {
            // Direct launch — works when overlay window is present
            context.startActivity(intent);
            Timber.i("Background activity started via direct startActivity.");
        } catch (Exception directFail) {
            Timber.w(directFail, "Direct startActivity failed, trying PendingIntent fallback…");

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                try {
                    ActivityOptions options = ActivityOptions.makeBasic();
                    options.setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    );

                    PendingIntent pendingIntent = PendingIntent.getActivity(
                        context,
                        (int) System.currentTimeMillis(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE,
                        options.toBundle()
                    );

                    pendingIntent.send(context, 0, null, null, null, null, options.toBundle());
                    Timber.i("Background activity started via PendingIntent fallback.");
                    return;
                } catch (Exception piFail) {
                    Timber.e(piFail, "PendingIntent fallback also failed");
                }
            }
        }
    }
}
