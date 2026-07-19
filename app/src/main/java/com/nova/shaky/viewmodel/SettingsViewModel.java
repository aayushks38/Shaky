package com.nova.shaky.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.nova.shaky.model.ShakeSettings;
import com.nova.shaky.repository.SettingsRepository;
import com.nova.shaky.settings.SettingsManager;

import timber.log.Timber;

/**
 * ViewModel for {@link com.nova.shaky.ui.SettingsActivity}.
 *
 * <p>Provides reactive access to the current settings snapshot and exposes
 * mutation methods. Every mutation triggers a LiveData refresh so the Activity
 * always displays up-to-date values without polling.</p>
 */
public class SettingsViewModel extends AndroidViewModel {

    private final SettingsRepository repository;

    /** LiveData carrying the latest settings snapshot. */
    private final MutableLiveData<ShakeSettings> settings = new MutableLiveData<>();

    /** LiveData carrying the latest assistant settings snapshot. */
    private final MutableLiveData<com.nova.shaky.model.AssistantSettings> assistantSettings = new MutableLiveData<>();

    /** LiveData carrying the list of active dynamic mappings. */
    private final MutableLiveData<java.util.List<com.nova.shaky.model.AppMappingItem>> activeMappings = new MutableLiveData<>();

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        SettingsManager manager = new SettingsManager(application);
        repository = new SettingsRepository(manager);
        // Emit the initial snapshot immediately
        settings.setValue(repository.getSettings());
        assistantSettings.setValue(repository.getAssistantSettings());
        activeMappings.setValue(repository.getActiveMappings());
        Timber.d("SettingsViewModel initialised");
    }

    // ── Observable ─────────────────────────────────────────────────

    public LiveData<ShakeSettings> getSettings() {
        return settings;
    }

    public LiveData<com.nova.shaky.model.AssistantSettings> getAssistantSettings() {
        return assistantSettings;
    }

    public LiveData<java.util.List<com.nova.shaky.model.AppMappingItem>> getActiveMappings() {
        return activeMappings;
    }

    // ── Mutators ───────────────────────────────────────────────────

    public void setSensitivity(float value) {
        repository.setSensitivity(value);
        refresh();
        Timber.d("Sensitivity set to %.1f", value);
    }

    public void setVibrationEnabled(boolean enabled) {
        repository.setVibrationEnabled(enabled);
        refresh();
    }

    public void setToastEnabled(boolean enabled) {
        repository.setToastEnabled(enabled);
        refresh();
    }

    public void setAnimationEnabled(boolean enabled) {
        repository.setAnimationEnabled(enabled);
        refresh();
    }

    public void setAssistBallEnabled(boolean enabled) {
        repository.setAssistBallEnabled(enabled);
        refresh();
    }

    public void setPerformanceModeEnabled(boolean enabled) {
        repository.setPerformanceModeEnabled(enabled);
        refresh();
    }

    public void setShakeWindowMs(long ms) {
        repository.setShakeWindowMs(ms);
        refresh();
    }

    // Assistant Settings Mutators
    public void setAssistantEnabled(boolean enabled) {
        repository.setAssistantEnabled(enabled);
        refresh();
    }

    public void setSpeechRate(float value) {
        repository.setSpeechRate(value);
        refresh();
    }

    public void setVoicePitch(float value) {
        repository.setVoicePitch(value);
        refresh();
    }

    public void setAutoListen(boolean enabled) {
        repository.setAutoListen(enabled);
        refresh();
    }

    public void setSpeakResponses(boolean enabled) {
        repository.setSpeakResponses(enabled);
        refresh();
    }

    public void setPreferredVoice(String voice) {
        repository.setPreferredVoice(voice);
        refresh();
    }

    public void setFutureAiProvider(String provider) {
        repository.setFutureAiProvider(provider);
        refresh();
    }

    public void resetToDefaults() {
        repository.resetToDefaults();
        refresh();
        Timber.i("Settings reset to defaults via ViewModel");
    }

    // ── Dynamic App Mapping Mutators ───────────────────────────────

    public void saveMapping(int count, String packageName, String appName) {
        int oldC = -1;
        String replacedPkg = null;
        String replacedName = null;

        java.util.List<com.nova.shaky.model.AppMappingItem> current = repository.getActiveMappings();
        for (com.nova.shaky.model.AppMappingItem item : current) {
            if (item.getPackageName().equals(packageName)) {
                oldC = item.getShakeCount();
            }
            if (item.getShakeCount() == count) {
                replacedPkg = item.getPackageName();
                replacedName = item.getAppName();
            }
        }

        // True two-way swap
        if (oldC != -1 && replacedPkg != null && !replacedPkg.equals(packageName)) {
            repository.saveMapping(oldC, replacedPkg, replacedName);
        }
        
        repository.saveMapping(count, packageName, appName);
        refresh();
    }

    public void removeMapping(int count) {
        repository.removeMapping(count);
        refresh();
    }

    // ── Internal ───────────────────────────────────────────────────

    /** Re-reads from persistence and posts the updated snapshot to LiveData. */
    private void refresh() {
        settings.setValue(repository.getSettings());
        assistantSettings.setValue(repository.getAssistantSettings());
        activeMappings.setValue(repository.getActiveMappings());
    }
}
