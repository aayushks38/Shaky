package com.nova.shaky.repository;

import com.nova.shaky.model.ShakeSettings;
import com.nova.shaky.settings.SettingsManager;

/**
 * Repository that mediates between ViewModels and {@link SettingsManager}.
 *
 * <p>Provides a clean API boundary so ViewModels are decoupled from
 * the underlying {@link android.content.SharedPreferences} implementation.
 * Swapping the storage backend (e.g. to DataStore) requires changes only here.</p>
 */
public class SettingsRepository {

    private final SettingsManager settingsManager;

    public SettingsRepository(SettingsManager settingsManager) {
        this.settingsManager = settingsManager;
    }

    // ── Read ───────────────────────────────────────────────────────

    /** Returns a full settings snapshot. */
    public ShakeSettings getSettings() {
        return settingsManager.getSettings();
    }

    public com.nova.shaky.model.AssistantSettings getAssistantSettings() {
        return settingsManager.getAssistantSettings();
    }

    // ── Write ──────────────────────────────────────────────────────

    public void setSensitivity(float value) {
        settingsManager.setSensitivity(value);
    }

    public void setVibrationEnabled(boolean enabled) {
        settingsManager.setVibrationEnabled(enabled);
    }

    public void setToastEnabled(boolean enabled) {
        settingsManager.setToastEnabled(enabled);
    }

    public void setAnimationEnabled(boolean enabled) {
        settingsManager.setAnimationEnabled(enabled);
    }

    public void setAssistBallEnabled(boolean enabled) {
        settingsManager.setAssistBallEnabled(enabled);
    }

    public void setPerformanceModeEnabled(boolean enabled) {
        settingsManager.setPerformanceModeEnabled(enabled);
    }

    public void setShakeWindowMs(long ms) {
        settingsManager.setShakeWindowMs(ms);
    }

    // Assistant Settings
    public void setAssistantEnabled(boolean enabled) {
        settingsManager.setAssistantEnabled(enabled);
    }

    public void setSpeechRate(float value) {
        settingsManager.setSpeechRate(value);
    }

    public void setVoicePitch(float value) {
        settingsManager.setVoicePitch(value);
    }

    public void setAutoListen(boolean enabled) {
        settingsManager.setAutoListen(enabled);
    }

    public void setSpeakResponses(boolean enabled) {
        settingsManager.setSpeakResponses(enabled);
    }

    public void setPreferredVoice(String voice) {
        settingsManager.setPreferredVoice(voice);
    }

    public void setFutureAiProvider(String provider) {
        settingsManager.setFutureAiProvider(provider);
    }

    public void resetToDefaults() {
        settingsManager.resetToDefaults();
    }

    // ── Gesture Mapping ───────────────────────────────────────────

    public java.util.List<com.nova.shaky.model.AppMappingItem> getActiveMappings() {
        return settingsManager.getActiveMappings();
    }

    public void saveMapping(int count, String packageName, String appName) {
        settingsManager.saveMapping(count, packageName, appName);
    }

    public void removeMapping(int count) {
        settingsManager.removeMapping(count);
    }
}
