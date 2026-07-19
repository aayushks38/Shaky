package com.shaky.ui;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.shaky.R;
import com.shaky.databinding.ActivitySettingsBinding;
import com.shaky.model.ShakeSettings;
import com.shaky.viewmodel.SettingsViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import timber.log.Timber;

/**
 * Settings screen for configuring shake detection behaviour.
 *
 * <h3>Design</h3>
 * <ul>
 *   <li>All mutations are delegated to {@link SettingsViewModel}.</li>
 *   <li>An {@code isUpdatingUi} flag prevents the observer from triggering
 *       listener callbacks, which would create an infinite update loop.</li>
 * </ul>
 */
public class SettingsActivity extends AppCompatActivity implements SensorEventListener {

    private ActivitySettingsBinding binding;
    private SettingsViewModel       viewModel;

    /**
     * Guards against observer → listener → observer infinite loops.
     */
    private boolean isUpdatingUi = false;

    // Calibration tool fields
    private SensorManager calibSensorManager;
    private float peakMagnitude = 0f;
    private static final float ALPHA_CALIB = 0.75f;
    private float gravCX = 0f, gravCY = 0f, gravCZ = 0f;

    /** Dropdown labels: index 0 = Disabled, index 1 = 2 Shakes, ... index 9 = 10 Shakes */
    private static final String[] MAPPING_OPTIONS = {
        "Disabled", "2 Shakes", "3 Shakes", "4 Shakes", "5 Shakes",
        "6 Shakes", "7 Shakes", "8 Shakes", "9 Shakes", "10 Shakes"
    };



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding   = ActivitySettingsBinding.inflate(getLayoutInflater());
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);

        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.settings_title);
        }

        setupListeners();
        observeViewModel();

        // Init calibration sensor
        calibSensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Register calibration sensor
        if (calibSensorManager != null) {
            Sensor accel = calibSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accel != null) {
                calibSensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Unregister calibration sensor
        if (calibSensorManager != null) {
            calibSensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;

        // Low-pass filter for gravity estimation
        gravCX = ALPHA_CALIB * gravCX + (1f - ALPHA_CALIB) * event.values[0];
        gravCY = ALPHA_CALIB * gravCY + (1f - ALPHA_CALIB) * event.values[1];
        gravCZ = ALPHA_CALIB * gravCZ + (1f - ALPHA_CALIB) * event.values[2];

        float linX = event.values[0] - gravCX;
        float linY = event.values[1] - gravCY;
        float linZ = event.values[2] - gravCZ;

        float magnitude = (float) Math.sqrt(linX * linX + linY * linY + linZ * linZ);

        // Update peak
        if (magnitude > peakMagnitude) {
            peakMagnitude = magnitude;
            binding.tvCalibPeak.setText(String.format(Locale.US, "%.1f", peakMagnitude));
        }

        // Update current value
        binding.tvCalibCurrent.setText(String.format(Locale.US, "%.1f", magnitude));

        // Update threshold display from current slider value
        float threshold = binding.sliderSensitivity.getValue();
        binding.tvCalibThreshold.setText(String.format(Locale.US, "%.1f", threshold));

        // Update status text
        if (magnitude >= threshold) {
            binding.tvCalibrationStatus.setText("TRIGGERED!");
            binding.tvCalibrationStatus.setTextColor(getResources().getColor(R.color.status_active, getTheme()));
        } else {
            binding.tvCalibrationStatus.setText("Ready");
            binding.tvCalibrationStatus.setTextColor(getResources().getColor(R.color.text_secondary, getTheme()));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }



    private void setupListeners() {
        // Sensitivity slider — value is the threshold in m/s² (higher = less sensitive)
        binding.sliderSensitivity.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser && !isUpdatingUi) {
                viewModel.setSensitivity(value);
                updateSensitivityLabel(value);
                Timber.d("Sensitivity slider → %.1f", value);
            }
        });

        // Preset chips override the slider to named presets
        binding.chipLow.setOnClickListener(v -> applyPreset(ShakeSettings.SENSITIVITY_LOW));
        binding.chipMedium.setOnClickListener(v -> applyPreset(ShakeSettings.SENSITIVITY_MEDIUM));
        binding.chipHigh.setOnClickListener(v -> applyPreset(ShakeSettings.SENSITIVITY_HIGH));

        // Toggle switches
        binding.switchVibration.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setVibrationEnabled(checked);
        });
        binding.switchToast.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setToastEnabled(checked);
        });
        binding.switchAnimation.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setAnimationEnabled(checked);
        });

        binding.switchAssistBall.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) {
                viewModel.setAssistBallEnabled(checked);
                android.content.Intent intent = new android.content.Intent(this, com.shaky.service.AssistBallService.class);
                if (checked) {
                    if (com.shaky.utils.PermissionHelper.hasDrawOverlaysPermission(this)) {
                        startForegroundService(intent);
                    } else {
                        Toast.makeText(this, "Overlay permission required to show Assist Ball", Toast.LENGTH_SHORT).show();
                        com.shaky.utils.PermissionHelper.requestDrawOverlaysPermission(this);
                        isUpdatingUi = true;
                        binding.switchAssistBall.setChecked(false);
                        isUpdatingUi = false;
                    }
                } else {
                    stopService(intent);
                }
            }
        });

        binding.switchPerformanceMode.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setPerformanceModeEnabled(checked);
        });

        binding.btnResetCalibration.setOnClickListener(v -> {
            peakMagnitude = 0f;
            binding.tvCalibPeak.setText("0.0");
        });

        // Assistant toggles
        binding.switchEnableAssistant.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setAssistantEnabled(checked);
        });
        binding.switchAutoListen.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setAutoListen(checked);
        });
        binding.switchSpeakResponses.setOnCheckedChangeListener((btn, checked) -> {
            if (!isUpdatingUi) viewModel.setSpeakResponses(checked);
        });

        // Speech rate & pitch sliders
        binding.sliderSpeechRate.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser && !isUpdatingUi) viewModel.setSpeechRate(value);
        });
        binding.sliderVoicePitch.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser && !isUpdatingUi) viewModel.setVoicePitch(value);
        });

        // Shake window slider — slider value is in seconds (float), stored as ms (long)
        binding.sliderShakeWindow.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser && !isUpdatingUi) {
                long windowMs = (long) (value * 1000L);
                viewModel.setShakeWindowMs(windowMs);
                binding.tvShakeWindowValue.setText(
                    String.format(java.util.Locale.getDefault(), "%.1f seconds", value)
                );
            }
        });

        // Reset button
        binding.btnResetDefaults.setOnClickListener(v -> {
            viewModel.resetToDefaults();
            Toast.makeText(this, "Settings reset to defaults", Toast.LENGTH_SHORT).show();
            Timber.i("Reset to defaults triggered by user");
        });

        // Observe active mappings dynamically
        viewModel.getActiveMappings().observe(this, this::populateMappingsList);
    }



    private void observeViewModel() {
        viewModel.getSettings().observe(this, settings -> {
            if (settings == null) return;

            // Guard before programmatic UI update
            isUpdatingUi = true;

            // Clamp to slider range [3.0, 16.0] before setting to avoid IllegalStateException
            float clampedThreshold = Math.max(3.0f, Math.min(16.0f, settings.getSensitivityThreshold()));
            binding.sliderSensitivity.setValue(clampedThreshold);
            updateSensitivityLabel(clampedThreshold);

            binding.switchVibration.setChecked(settings.isVibrationEnabled());
            binding.switchToast.setChecked(settings.isToastEnabled());
            binding.switchAnimation.setChecked(settings.isAnimationEnabled());
            binding.switchAssistBall.setChecked(settings.isAssistBallEnabled());
            binding.switchPerformanceMode.setChecked(settings.isPerformanceMode());

            float windowSecs = settings.getShakeWindowMs() / 1000f;
            // Clamp to slider range [1.0, 5.0] in case persisted value is out of bounds
            float clampedSecs = Math.max(1.0f, Math.min(5.0f, windowSecs));
            binding.sliderShakeWindow.setValue(clampedSecs);
            binding.tvShakeWindowValue.setText(
                String.format(java.util.Locale.getDefault(), "%.1f seconds", clampedSecs)
            );

            isUpdatingUi = false;
        });

        viewModel.getAssistantSettings().observe(this, settings -> {
            if (settings == null) return;

            isUpdatingUi = true;

            binding.switchEnableAssistant.setChecked(settings.isAssistantEnabled());
            binding.switchAutoListen.setChecked(settings.isAutoListen());
            binding.switchSpeakResponses.setChecked(settings.isSpeakResponses());

            // Clamp sliders in case persisted float value is out of range
            float clampedSpeechRate = Math.max(0.5f, Math.min(2.0f, settings.getSpeechRate()));
            binding.sliderSpeechRate.setValue(clampedSpeechRate);

            float clampedVoicePitch = Math.max(0.5f, Math.min(2.0f, settings.getVoicePitch()));
            binding.sliderVoicePitch.setValue(clampedVoicePitch);

            isUpdatingUi = false;
        });
    }



    /**
     * Applies a named sensitivity preset by updating both the ViewModel and the slider UI.
     */
    private void applyPreset(float threshold) {
        viewModel.setSensitivity(threshold);
        isUpdatingUi = true;
        binding.sliderSensitivity.setValue(threshold);
        updateSensitivityLabel(threshold);
        isUpdatingUi = false;
        Timber.d("Sensitivity preset applied: %.1f", threshold);
    }

    /**
     * Updates the label below the sensitivity slider with a human-readable description.
     *
     * @param value Threshold value in m/s² (lower = more sensitive)
     */
    private void updateSensitivityLabel(float value) {
        String label;
        if (value >= 12f) {
            label = "Low — less sensitive to movement";
        } else if (value >= 9f) {
            label = "Medium — recommended";
        } else if (value >= 6.5f) {
            label = "High — very sensitive";
        } else {
            label = "Custom — extremely sensitive";
        }
        binding.tvSensitivityLabel.setText(label);
    }



    private void populateMappingsList(java.util.List<com.shaky.model.AppMappingItem> mappings) {
        binding.containerMappings.removeAllViews();

        for (int count = 2; count <= 10; count++) {
            final int shakeCount = count;
            com.shaky.model.AppMappingItem activeItem = null;
            for (com.shaky.model.AppMappingItem item : mappings) {
                if (item.getShakeCount() == shakeCount) {
                    activeItem = item;
                    break;
                }
            }

            View rowView = getLayoutInflater().inflate(R.layout.item_gesture_mapping_row, binding.containerMappings, false);
            TextView tvCount = rowView.findViewById(R.id.tv_row_shake_count);
            TextView tvStars = rowView.findViewById(R.id.tv_row_stars);
            com.google.android.material.button.MaterialButton btnSelect = rowView.findViewById(R.id.btn_row_select_app);
            View btnClear = rowView.findViewById(R.id.btn_row_clear);

            tvCount.setText(shakeCount + " Shakes");
            
            // Build stars string
            StringBuilder stars = new StringBuilder();
            for (int i = 0; i < shakeCount; i++) {
                stars.append("✦");
            }
            tvStars.setText(stars.toString());

            if (activeItem != null) {
                btnSelect.setText(activeItem.getAppName());
                btnClear.setVisibility(View.VISIBLE);
                btnClear.setOnClickListener(v -> {
                    viewModel.removeMapping(shakeCount);
                    Toast.makeText(this, "Disabled mapping for " + shakeCount + " Shakes", Toast.LENGTH_SHORT).show();
                });
            } else {
                btnSelect.setText("Disabled");
                btnClear.setVisibility(View.GONE);
            }

            btnSelect.setOnClickListener(v -> showAppPicker(shakeCount));

            binding.containerMappings.addView(rowView);
        }
    }

    private void showAppPicker(int shakeCount) {
        java.util.List<AppPickerItem> apps = new java.util.ArrayList<>();
        apps.add(new AppPickerItem("Voice Assistant", "assistant", getDrawable(android.R.drawable.ic_btn_speak_now)));
        apps.add(new AppPickerItem("GITAM", "gitam", getDrawable(android.R.drawable.sym_def_app_icon)));

        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        java.util.List<ResolveInfo> resolveInfos = pm.queryIntentActivities(mainIntent, 0);

        java.util.Collections.sort(resolveInfos, new java.util.Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo o1, ResolveInfo o2) {
                return o1.loadLabel(pm).toString().compareToIgnoreCase(o2.loadLabel(pm).toString());
            }
        });

        for (ResolveInfo ri : resolveInfos) {
            String pkg = ri.activityInfo.packageName;
            String label = ri.loadLabel(pm).toString();
            Drawable icon = ri.loadIcon(pm);
            if (pkg.equals(getPackageName())) continue;
            apps.add(new AppPickerItem(label, pkg, icon));
        }

        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_app_picker, null);
        dialog.setContentView(dialogView);

        RecyclerView rv = dialogView.findViewById(R.id.rv_apps);
        rv.setLayoutManager(new LinearLayoutManager(this));

        AppPickerAdapter adapter = new AppPickerAdapter(apps, app -> {
            viewModel.saveMapping(shakeCount, app.packageName, app.name);
            dialog.dismiss();
            Toast.makeText(this, "Mapped " + app.name + " to " + shakeCount + " Shakes", Toast.LENGTH_SHORT).show();
        });
        rv.setAdapter(adapter);

        EditText etSearch = dialogView.findViewById(R.id.et_search);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        dialog.show();
    }



    private static class AppPickerItem {
        final String name;
        final String packageName;
        final Drawable icon;

        AppPickerItem(String name, String packageName, Drawable icon) {
            this.name = name;
            this.packageName = packageName;
            this.icon = icon;
        }
    }

    private static class AppPickerAdapter extends RecyclerView.Adapter<AppPickerAdapter.ViewHolder> {
        private final java.util.List<AppPickerItem> originalList;
        private final java.util.List<AppPickerItem> filteredList;
        private final OnAppSelectedListener listener;

        interface OnAppSelectedListener {
            void onAppSelected(AppPickerItem app);
        }

        AppPickerAdapter(java.util.List<AppPickerItem> list, OnAppSelectedListener listener) {
            this.originalList = list;
            this.filteredList = new java.util.ArrayList<>(list);
            this.listener = listener;
        }

        void filter(String query) {
            filteredList.clear();
            if (query == null || query.trim().isEmpty()) {
                filteredList.addAll(originalList);
            } else {
                String q = query.toLowerCase(java.util.Locale.getDefault()).trim();
                for (AppPickerItem item : originalList) {
                    if (item.name.toLowerCase(java.util.Locale.getDefault()).contains(q)) {
                        filteredList.add(item);
                    }
                }
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app_picker, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            AppPickerItem item = filteredList.get(position);
            holder.tvName.setText(item.name);
            holder.ivIcon.setImageDrawable(item.icon);
            holder.itemView.setOnClickListener(v -> listener.onAppSelected(item));
        }

        @Override
        public int getItemCount() {
            return filteredList.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivIcon;
            final TextView tvName;

            ViewHolder(View itemView) {
                super(itemView);
                ivIcon = itemView.findViewById(R.id.iv_app_icon);
                tvName = itemView.findViewById(R.id.tv_app_name);
            }
        }
    }
}
