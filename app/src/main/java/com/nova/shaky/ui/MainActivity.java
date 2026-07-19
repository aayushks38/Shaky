package com.nova.shaky.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.nova.shaky.R;
import com.nova.shaky.databinding.ActivityMainBinding;
import com.nova.shaky.model.GestureEvent;
import com.nova.shaky.settings.SettingsManager;
import com.nova.shaky.utils.PermissionHelper;
import com.nova.shaky.viewmodel.MainViewModel;

import timber.log.Timber;

/**
 * Main entry point of the Nova application.
 *
 * <h3>Responsibilities</h3>
 * <ul>
 *   <li>Render monitoring status and the last detected gesture</li>
 *   <li>Provide Start / Stop controls</li>
 *   <li>Navigate to Settings and About screens</li>
 *   <li>Request {@code POST_NOTIFICATIONS} permission on first launch</li>
 * </ul>
 *
 * <p><b>All business logic lives in {@link MainViewModel}.</b> This Activity is
 * deliberately thin — it only observes LiveData and updates the view binding.</p>
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private MainViewModel       viewModel;
    private SettingsManager     settingsManager;



    /**
     * Activity Result API launcher for POST_NOTIFICATIONS.
     * Registered during object construction (before onCreate), as required by the API.
     */
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
        registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted) {
                    Timber.i("POST_NOTIFICATIONS permission granted");
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.error_permission_denied),
                        Toast.LENGTH_LONG
                    ).show();
                }
            }
        );



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding        = ActivityMainBinding.inflate(getLayoutInflater());
        viewModel      = new ViewModelProvider(this).get(MainViewModel.class);
        settingsManager = new SettingsManager(this);

        setContentView(binding.getRoot());

        setupClickListeners();
        observeViewModel();
        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        autoStartMonitoringIfNeeded();
        updateGestureMapLabels();
        manageAssistBallService();
    }

    private void manageAssistBallService() {
        if (settingsManager.isAssistBallEnabled()) {
            if (PermissionHelper.hasDrawOverlaysPermission(this)) {
                android.content.Intent intent = new android.content.Intent(this, com.nova.shaky.service.AssistBallService.class);
                try {
                    startForegroundService(intent);
                } catch (Exception e) {
                    Timber.e(e, "Failed to start AssistBallService");
                }
            }
        } else {
            android.content.Intent intent = new android.content.Intent(this, com.nova.shaky.service.AssistBallService.class);
            stopService(intent);
        }
    }



    private void setupClickListeners() {
        binding.btnStartMonitoring.setOnClickListener(v -> {
            if (!PermissionHelper.hasNotificationPermission(this)) {
                PermissionHelper.requestNotificationPermission(this);
                return;
            }
            if (!PermissionHelper.hasDrawOverlaysPermission(this)) {
                Toast.makeText(
                    this,
                    getString(R.string.error_overlay_permission_required),
                    Toast.LENGTH_LONG
                ).show();
                PermissionHelper.requestDrawOverlaysPermission(this);
                return;
            }
            viewModel.startMonitoring(this);
        });

        binding.btnStopMonitoring.setOnClickListener(v ->
            viewModel.stopMonitoring(this)
        );

        binding.btnSettings.setOnClickListener(v ->
            startActivity(new android.content.Intent(this, SettingsActivity.class))
        );

        binding.btnAbout.setOnClickListener(v ->
            startActivity(new android.content.Intent(this, AboutActivity.class))
        );
    }



    private void observeViewModel() {
        // Service running state → button enable/disable + indicator color
        viewModel.getServiceRunning().observe(this, running -> {
            boolean isRunning = Boolean.TRUE.equals(running);

            binding.btnStartMonitoring.setEnabled(!isRunning);
            binding.btnStopMonitoring.setEnabled(isRunning);

            int colorRes = isRunning ? R.color.status_active : R.color.status_inactive;
            int color    = getColor(colorRes);
            binding.ivStatusIndicator.setBackgroundTintList(ColorStateList.valueOf(color));

            // Refresh the sensitivity label whenever service state changes
            binding.tvSensitivity.setText(
                "Sensitivity: " + viewModel.getSensitivityLabel()
            );

            Timber.d("Service running = %b", isRunning);
        });

        // Status text (derived in ViewModel from service state + gesture events)
        viewModel.getStatusMessage().observe(this, message -> {
            if (message != null) {
                binding.tvStatus.setText(message);
            }
        });

        // Gesture events
        viewModel.getLastGestureEvent().observe(this, event -> {
            if (event != null) {
                displayGestureEvent(event);
            }
        });
    }



    /**
     * Reveals the gesture card, populates it, and optionally plays an animation.
     * Also shows a Toast if the user has that option enabled.
     */
    private void displayGestureEvent(GestureEvent event) {
        // Populate gesture card fields
        binding.tvGestureCount.setText(event.getShakeCount() + " Shakes");
        binding.tvGestureApp.setText(
            event.getLaunchMessage() != null
                ? event.getLaunchMessage()
                : "→ " + event.getTargetApp()
        );

        // Make the card visible
        binding.cardGesture.setVisibility(View.VISIBLE);

        // Animate card entrance if enabled and performance mode is disabled
        if (settingsManager.isAnimationEnabled() && !settingsManager.isPerformanceModeEnabled()) {
            Animation anim = AnimationUtils.loadAnimation(this, R.anim.gesture_detected);
            binding.cardGesture.startAnimation(anim);
        }

        // Toast if enabled
        if (settingsManager.isToastEnabled()) {
            String msg = "Detected: " + event.getShakeCount() + " shake"
                + (event.getShakeCount() > 1 ? "s" : "");
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        }

        Timber.d("Gesture event displayed: %s", event);
    }



    private void requestNotificationPermissionIfNeeded() {
        if (!PermissionHelper.hasNotificationPermission(this)) {
            if (PermissionHelper.shouldShowRationale(this)) {
                Toast.makeText(
                    this,
                    getString(R.string.error_permission_denied),
                    Toast.LENGTH_LONG
                ).show();
            }
            notificationPermissionLauncher.launch(
                android.Manifest.permission.POST_NOTIFICATIONS
            );
        }
    }

    /**
     * Automatically starts the shake monitoring service when the app opens
     * if the user has already granted notification and overlay permissions.
     */
    private void autoStartMonitoringIfNeeded() {
        if (PermissionHelper.hasNotificationPermission(this) &&
            PermissionHelper.hasDrawOverlaysPermission(this)) {
            Boolean running = viewModel.getServiceRunning().getValue();
            if (running == null || !running) {
                Timber.i("Permissions already granted. Auto-starting monitoring service...");
                viewModel.startMonitoring(this);
            }
        }
    }

    /**
     * Dynamically updates the text and star icons on the bottom gesture mapping reference card
     * by querying active mappings from SettingsManager.
     */
    private void updateGestureMapLabels() {
        if (binding.containerGestureMap == null) return;
        
        binding.containerGestureMap.removeAllViews();
        java.util.List<com.nova.shaky.model.AppMappingItem> active = settingsManager.getActiveMappings();
        
        // Sort active mappings by shake count
        java.util.Collections.sort(active, new java.util.Comparator<com.nova.shaky.model.AppMappingItem>() {
            @Override
            public int compare(com.nova.shaky.model.AppMappingItem o1, com.nova.shaky.model.AppMappingItem o2) {
                return Integer.compare(o1.getShakeCount(), o2.getShakeCount());
            }
        });

        if (active.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("No active shake gestures configured. Set them up in Settings!");
            emptyTv.setTextSize(14f);
            emptyTv.setTextColor(getColor(R.color.text_secondary));
            emptyTv.setPadding(0, 8, 0, 8);
            binding.containerGestureMap.addView(emptyTv);
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        for (com.nova.shaky.model.AppMappingItem item : active) {
            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int) (6 * density), 0, (int) (6 * density));

            TextView tvStars = new TextView(this);
            android.widget.LinearLayout.LayoutParams starsParams = new android.widget.LinearLayout.LayoutParams(
                (int) (56 * density),
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            );
            tvStars.setLayoutParams(starsParams);
            tvStars.setText(getStars(item.getShakeCount()));
            tvStars.setTextColor(getColor(R.color.color_primary));
            tvStars.setTextSize(15f);

            TextView tvText = new TextView(this);
            tvText.setText(item.getShakeCount() + " Shakes → " + item.getAppName());
            tvText.setTextColor(getColor(R.color.text_primary));
            tvText.setTextSize(14f);
            tvText.setPadding((int) (6 * density), 0, 0, 0);

            row.addView(tvStars);
            row.addView(tvText);
            binding.containerGestureMap.addView(row);
        }
    }

    private String getStars(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append("✦");
        }
        return sb.toString();
    }
}
