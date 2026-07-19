package com.nova.shaky.service;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

import timber.log.Timber;

/**
 * Manages a tiny (1×1 pixel) transparent overlay window that keeps the app's
 * UID registered as having a "visible non-app window".
 *
 * <p>On Android 14+ (targetSdk 35), the system blocks background activity
 * launches unless the calling UID has a visible window. By maintaining this
 * minimal overlay while {@link ShakeMonitorService} runs, we satisfy the
 * {@code callingUidHasNonAppVisibleWindow} check in the ActivityTaskManager
 * and allow shake-triggered app launches to proceed from the background.</p>
 *
 * <p>Requires {@link android.Manifest.permission#SYSTEM_ALERT_WINDOW}
 * ("Display over other apps") to be granted by the user.</p>
 */
public final class OverlayWindowHelper {

    private final Context appContext;
    private View overlayView;
    private WindowManager windowManager;

    public OverlayWindowHelper(Context context) {
        this.appContext = context.getApplicationContext();
    }

    /**
     * Creates and attaches the overlay window if the overlay permission is granted.
     * Safe to call multiple times — subsequent calls are no-ops.
     */
    public void show() {
        if (overlayView != null) {
            Timber.d("Overlay already visible — skipping");
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && !Settings.canDrawOverlays(appContext)) {
            Timber.w("SYSTEM_ALERT_WINDOW not granted — cannot create overlay");
            return;
        }

        windowManager = (WindowManager) appContext.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) {
            Timber.e("WindowManager is null — cannot create overlay");
            return;
        }

        overlayView = new View(appContext);
        overlayView.setAlpha(0f); // Fully transparent

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            1,  // width: 1 pixel
            1,  // height: 1 pixel
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Not focusable, not touchable — completely invisible to user
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 0;
        params.y = 0;

        try {
            windowManager.addView(overlayView, params);
            Timber.i("Overlay window created (1×1 transparent)");
        } catch (Exception e) {
            Timber.e(e, "Failed to add overlay window");
            overlayView = null;
        }
    }

    /**
     * Removes the overlay window if it is currently showing.
     * Safe to call multiple times or when no overlay exists.
     */
    public void dismiss() {
        if (overlayView != null && windowManager != null) {
            try {
                windowManager.removeView(overlayView);
                Timber.i("Overlay window removed");
            } catch (Exception e) {
                Timber.w(e, "Failed to remove overlay window (may already be detached)");
            }
            overlayView = null;
        }
    }
}
