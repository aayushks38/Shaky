package com.shaky.settings;

import android.content.Context;
import android.content.SharedPreferences;

import com.shaky.model.ShakeSettings;

import timber.log.Timber;

/**
 * Persists and retrieves user-configurable settings using {@link SharedPreferences}.
 *
 * <p>Provides both individual setters (for granular updates from the Settings screen)
 * and a bulk {@link #getSettings()} snapshot used by {@link com.shaky.sensor.ShakeDetector}.</p>
 *
 * <p>All write operations use {@link SharedPreferences.Editor#apply()} for asynchronous,
 * non-blocking disk persistence.</p>
 */
public class SettingsManager {

    private static final String PREFS_NAME = "nova_settings";

    // SharedPreferences keys
    private static final String KEY_SENSITIVITY     = "sensitivity";
    private static final String KEY_SHAKE_WINDOW    = "shake_window_ms";
    private static final String KEY_SHAKE_INTERVAL  = "shake_interval_ms";
    private static final String KEY_VIBRATION       = "vibration_enabled";
    private static final String KEY_TOAST           = "toast_enabled";
    private static final String KEY_ANIMATION       = "animation_enabled";
    private static final String KEY_ASSIST_BALL     = "assist_ball_enabled";
    private static final String KEY_PERFORMANCE_MODE = "performance_mode";



    // Assistant Keys
    private static final String KEY_ASSISTANT_ENABLED  = "assistant_enabled";
    private static final String KEY_SPEECH_RATE        = "speech_rate";
    private static final String KEY_VOICE_PITCH        = "voice_pitch";
    private static final String KEY_AUTO_LISTEN        = "auto_listen";
    private static final String KEY_SPEAK_RESPONSES    = "speak_responses";
    private static final String KEY_PREFERRED_VOICE    = "preferred_voice";
    private static final String KEY_FUTURE_AI_PROVIDER = "future_ai_provider";

    private final SharedPreferences prefs;

    /**
     * @param context Any context — application context is used internally.
     */
    public SettingsManager(Context context) {
        prefs = context.getApplicationContext()
                       .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void registerListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        prefs.registerOnSharedPreferenceChangeListener(listener);
    }

    public void unregisterListener(SharedPreferences.OnSharedPreferenceChangeListener listener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener);
    }

    // ── Bulk accessor ──────────────────────────────────────────────

    /**
     * Returns an immutable {@link ShakeSettings} snapshot of all current settings.
     * Callers should not cache this indefinitely — re-call after mutations.
     */
    public ShakeSettings getSettings() {
        return new ShakeSettings(
            prefs.getFloat(KEY_SENSITIVITY,    ShakeSettings.SENSITIVITY_DEFAULT),
            prefs.getLong (KEY_SHAKE_WINDOW,   ShakeSettings.SHAKE_WINDOW_MS_DEFAULT),
            prefs.getLong (KEY_SHAKE_INTERVAL, ShakeSettings.SHAKE_INTERVAL_MS_DEFAULT),
            prefs.getBoolean(KEY_VIBRATION,  true),
            prefs.getBoolean(KEY_TOAST,      true),
            prefs.getBoolean(KEY_ANIMATION,  true),
            prefs.getBoolean(KEY_ASSIST_BALL,  true),
            prefs.getBoolean(KEY_PERFORMANCE_MODE, false)
        );
    }

    /**
     * Returns an immutable {@link com.shaky.model.AssistantSettings} snapshot.
     */
    public com.shaky.model.AssistantSettings getAssistantSettings() {
        return new com.shaky.model.AssistantSettings(
            prefs.getBoolean(KEY_ASSISTANT_ENABLED, true),
            prefs.getFloat(KEY_SPEECH_RATE, 1.0f),
            prefs.getFloat(KEY_VOICE_PITCH, 1.0f),
            prefs.getBoolean(KEY_AUTO_LISTEN, true),
            prefs.getBoolean(KEY_SPEAK_RESPONSES, true),
            prefs.getString(KEY_PREFERRED_VOICE, ""),
            prefs.getString(KEY_FUTURE_AI_PROVIDER, "Local Only")
        );
    }

    // ── Individual setters ─────────────────────────────────────────

    /**
     * Updates the shake detection sensitivity threshold (in m/s²).
     * Lower values = higher sensitivity.
     */
    public void setSensitivity(float value) {
        prefs.edit().putFloat(KEY_SENSITIVITY, value).apply();
        Timber.d("Sensitivity updated → %.1f m/s²", value);
    }

    /**
     * Updates the shake accumulation window duration.
     * @param ms Duration in milliseconds (recommended range: 1000–5000)
     */
    public void setShakeWindowMs(long ms) {
        prefs.edit().putLong(KEY_SHAKE_WINDOW, ms).apply();
        Timber.d("Shake window updated → %d ms", ms);
    }

    public void setVibrationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VIBRATION, enabled).apply();
    }

    public void setToastEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TOAST, enabled).apply();
    }

    public void setAnimationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ANIMATION, enabled).apply();
    }

    public void setAssistBallEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ASSIST_BALL, enabled).apply();
    }

    public void setPerformanceModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_PERFORMANCE_MODE, enabled).apply();
    }

    // Assistant Setters
    public void setAssistantEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ASSISTANT_ENABLED, enabled).apply();
    }

    public void setSpeechRate(float value) {
        prefs.edit().putFloat(KEY_SPEECH_RATE, value).apply();
    }

    public void setVoicePitch(float value) {
        prefs.edit().putFloat(KEY_VOICE_PITCH, value).apply();
    }

    public void setAutoListen(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_LISTEN, enabled).apply();
    }

    public void setSpeakResponses(boolean enabled) {
        prefs.edit().putBoolean(KEY_SPEAK_RESPONSES, enabled).apply();
    }

    public void setPreferredVoice(String voice) {
        prefs.edit().putString(KEY_PREFERRED_VOICE, voice).apply();
    }

    public void setFutureAiProvider(String provider) {
        prefs.edit().putString(KEY_FUTURE_AI_PROVIDER, provider).apply();
    }

    // ── Convenience getters ────────────────────────────────────────

    public float getSensitivity() {
        return prefs.getFloat(KEY_SENSITIVITY, ShakeSettings.SENSITIVITY_DEFAULT);
    }

    public boolean isVibrationEnabled() {
        return prefs.getBoolean(KEY_VIBRATION, true);
    }

    public boolean isToastEnabled() {
        return prefs.getBoolean(KEY_TOAST, true);
    }

    public boolean isAnimationEnabled() {
        return prefs.getBoolean(KEY_ANIMATION, true);
    }

    public boolean isAssistBallEnabled() {
        return prefs.getBoolean(KEY_ASSIST_BALL, true);
    }

    public boolean isPerformanceModeEnabled() {
        return prefs.getBoolean(KEY_PERFORMANCE_MODE, false);
    }

    public long getShakeWindowMs() {
        return prefs.getLong(KEY_SHAKE_WINDOW, ShakeSettings.SHAKE_WINDOW_MS_DEFAULT);
    }

    // ── Dynamic Custom Gesture Mapping ────────────────────────────

    public static final String KEY_MAPPING_PKG_PREFIX = "mapping_pkg_";
    public static final String KEY_MAPPING_NAME_PREFIX = "mapping_name_";

    /**
     * Retrieves all active shake mappings (from 2 to 10 shakes).
     * If no customized mappings are saved yet, returns the default presets.
     */
    public java.util.List<com.shaky.model.AppMappingItem> getActiveMappings() {
        java.util.List<com.shaky.model.AppMappingItem> list = new java.util.ArrayList<>();
        boolean hasAnyStored = false;
        for (int count = 2; count <= 10; count++) {
            if (prefs.contains(KEY_MAPPING_PKG_PREFIX + count)) {
                hasAnyStored = true;
                break;
            }
        }

        if (!hasAnyStored) {
            // Default mappings
            list.add(new com.shaky.model.AppMappingItem(2, "gitam", "GITAM"));
            list.add(new com.shaky.model.AppMappingItem(3, "com.whatsapp", "WhatsApp"));
            list.add(new com.shaky.model.AppMappingItem(4, "com.spotify.music", "Spotify"));
            list.add(new com.shaky.model.AppMappingItem(5, "assistant", "Voice Assistant"));
        } else {
            for (int count = 2; count <= 10; count++) {
                String pkg = prefs.getString(KEY_MAPPING_PKG_PREFIX + count, null);
                String name = prefs.getString(KEY_MAPPING_NAME_PREFIX + count, null);
                if (pkg != null && !pkg.isEmpty()) {
                    list.add(new com.shaky.model.AppMappingItem(count, pkg, name));
                }
            }
        }
        return list;
    }

    /**
     * Saves a mapping for a specific shake count.
     * Clears any other count that was previously assigned to this package,
     * and clears any other package that was mapped to the target count.
     */
    public void saveMapping(int count, String packageName, String appName) {
        if (count < 2 || count > 10) return;
        
        SharedPreferences.Editor editor = prefs.edit();

        // 1. Remove this package from any other shake count it was assigned to
        for (int c = 2; c <= 10; c++) {
            String existingPkg = prefs.getString(KEY_MAPPING_PKG_PREFIX + c, null);
            if (packageName.equals(existingPkg)) {
                editor.remove(KEY_MAPPING_PKG_PREFIX + c);
                editor.remove(KEY_MAPPING_NAME_PREFIX + c);
            }
        }

        // 2. Remove any other package mapped to the target count (implicit override)
        editor.putString(KEY_MAPPING_PKG_PREFIX + count, packageName);
        editor.putString(KEY_MAPPING_NAME_PREFIX + count, appName);

        editor.apply();
        Timber.d("Saved mapping: %d -> %s (%s)", count, appName, packageName);
    }

    /**
     * Removes a mapping for a specific shake count.
     */
    public void removeMapping(int count) {
        if (count >= 2 && count <= 10) {
            prefs.edit()
                 .remove(KEY_MAPPING_PKG_PREFIX + count)
                 .remove(KEY_MAPPING_NAME_PREFIX + count)
                 .apply();
            Timber.d("Removed mapping for shake count %d", count);
        }
    }



    // ── Reset ──────────────────────────────────────────────────────

    /**
     * Clears all persisted settings, causing all getters to return their defaults.
     */
    public void resetToDefaults() {
        prefs.edit().clear().apply();
        Timber.i("All settings reset to factory defaults");
    }
}
