package com.shaky.service;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import timber.log.Timber;

/**
 * A floating overlay bubble that shows the live shake count as the user shakes.
 *
 * <p>Shows "✦ 1", "✦ 2", "✦ 3" etc. centred on screen, then fades away
 * automatically after the shake sequence is dispatched.</p>
 *
 * <p>Requires {@link android.Manifest.permission#SYSTEM_ALERT_WINDOW}.</p>
 */
public final class ShakeCounterOverlay {

    /** How long (ms) the bubble lingers after the last update before auto-hiding. */
    private static final long AUTO_HIDE_MS = 1_500L;

    /** Delay (ms) after hide() is called before the view is actually removed. */
    private static final long HIDE_DELAY_MS = 400L;

    private final Context       appContext;
    private final Handler       mainHandler  = new Handler(Looper.getMainLooper());
    private       WindowManager windowManager;
    private       FrameLayout   rootView;
    private       TextView      counterText;

    private final Runnable hideRunnable = this::removeView;

    public ShakeCounterOverlay(Context context) {
        this.appContext = context.getApplicationContext();
    }

    // ── Public API ───────────────────────────────────────────────────────────

    /**
     * Updates the displayed shake count. Creates the overlay if it is not yet visible.
     *
     * @param count Current shake count (≥ 1)
     */
    public void showCount(int count) {
        mainHandler.post(() -> {
            mainHandler.removeCallbacks(hideRunnable); // cancel any pending hide
            ensureViewCreated();
            if (counterText != null) {
                counterText.setText("✦ " + count);
                // Pulse scale animation on each increment
                counterText.setScaleX(1.3f);
                counterText.setScaleY(1.3f);
                counterText.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(150)
                        .start();
            }
            // Auto-hide after inactivity so counter never gets stuck
            mainHandler.postDelayed(hideRunnable, AUTO_HIDE_MS);
        });
    }

    /**
     * Hides the counter bubble after a short delay.
     * Call this when the shake sequence has been dispatched.
     */
    public void hide() {
        mainHandler.postDelayed(hideRunnable, HIDE_DELAY_MS);
    }

    /**
     * Immediately removes the overlay without delay. Call on service destroy.
     */
    public void dismiss() {
        mainHandler.removeCallbacks(hideRunnable);
        mainHandler.post(this::removeView);
    }

    // ── Internals ────────────────────────────────────────────────────────────

    private void ensureViewCreated() {
        if (rootView != null) return; // already showing

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && !Settings.canDrawOverlays(appContext)) {
            Timber.w("ShakeCounterOverlay: SYSTEM_ALERT_WINDOW not granted");
            return;
        }

        windowManager = (WindowManager) appContext.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager == null) return;

        // ── Build the bubble view ──────────────────────────────────────────

        rootView = new FrameLayout(appContext);

        // Pill-shaped semi-transparent dark background
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(80f);
        bg.setColor(Color.argb(140, 20, 20, 30));       // dark, ~55% opacity
        bg.setStroke(3, Color.argb(180, 130, 80, 255)); // purple border

        counterText = new TextView(appContext);
        counterText.setBackground(bg);
        counterText.setTextColor(Color.WHITE);
        counterText.setTextSize(32f);               // sp — big and readable
        counterText.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        counterText.setGravity(Gravity.CENTER);
        int padH = dpToPx(28);
        int padV = dpToPx(14);
        counterText.setPadding(padH, padV, padH, padV);

        FrameLayout.LayoutParams textParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        rootView.addView(counterText, textParams);

        // Position: lower quarter of screen so it doesn't block the main UI
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = dpToPx(120); // 120dp from the bottom edge

        try {
            windowManager.addView(rootView, params);
            Timber.d("ShakeCounterOverlay: shown");
        } catch (Exception e) {
            Timber.e(e, "ShakeCounterOverlay: failed to add view");
            rootView = null;
            counterText = null;
        }
    }

    private void removeView() {
        if (rootView != null && windowManager != null) {
            try {
                windowManager.removeView(rootView);
                Timber.d("ShakeCounterOverlay: hidden");
            } catch (Exception e) {
                Timber.w(e, "ShakeCounterOverlay: error removing view");
            }
            rootView    = null;
            counterText = null;
        }
    }

    private int dpToPx(int dp) {
        float density = appContext.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
