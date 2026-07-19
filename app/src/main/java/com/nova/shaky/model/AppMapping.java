package com.nova.shaky.model;

/**
 * Utility class for querying shake-to-app associations.
 *
 * <p>All shake-to-app associations are stored dynamically via
 * {@link com.nova.shaky.settings.SettingsManager}. This class provides
 * convenience methods to query those mappings.</p>
 */
public final class AppMapping {

    // App Names
    public static final String APP_NAME_GITAM = "GITAM";
    public static final String APP_NAME_WHATSAPP = "WhatsApp";
    public static final String APP_NAME_SPOTIFY = "Spotify";
    public static final String APP_NAME_ASSISTANT = "Voice Assistant";

    // Packages
    public static final String PACKAGE_WHATSAPP = "com.whatsapp";
    public static final String PACKAGE_SPOTIFY = "com.spotify.music";
    public static final String[] PACKAGES_GITAM = {
        "com.gitamapps.mygitam",
        "com.gitam.student",
        "in.ac.gitam",
        "com.gitam.app",
        "com.gitam.engage",
        "in.gitam.android",
        "com.gitam.gdiner",
        "com.supersuman.gitamite"
    };

    // Shake Counts
    public static final int SHAKE_COUNT_GITAM = 2;
    public static final int SHAKE_COUNT_WHATSAPP = 3;
    public static final int SHAKE_COUNT_SPOTIFY = 4;
    public static final int SHAKE_COUNT_ASSISTANT = 5;

    // Prevent instantiation — this is a utility class.
    private AppMapping() {}

    /**
     * Returns the human-readable app name for a given shake count,
     * using the dynamic settings configuration.
     * or {@code "Unknown"} if no mapping exists.
     */
    public static String getAppNameForShakeCount(int count, com.nova.shaky.settings.SettingsManager settings) {
        if (count > 1) {
            java.util.List<com.nova.shaky.model.AppMappingItem> items = settings.getActiveMappings();
            for (com.nova.shaky.model.AppMappingItem item : items) {
                if (item.getShakeCount() == count) {
                    return item.getAppName();
                }
            }
        }
        return "Unknown";
    }

    /**
     * Overloaded method returning the default app name for a given shake count.
     */
    public static String getAppNameForShakeCount(int count) {
        if (count == SHAKE_COUNT_GITAM) return APP_NAME_GITAM;
        if (count == SHAKE_COUNT_WHATSAPP) return APP_NAME_WHATSAPP;
        if (count == SHAKE_COUNT_SPOTIFY) return APP_NAME_SPOTIFY;
        if (count == SHAKE_COUNT_ASSISTANT) return APP_NAME_ASSISTANT;
        return "Unknown";
    }

    /**
     * Returns {@code true} if a registered action exists for the given shake count
     * in the dynamic settings.
     * Single shakes (count == 1) are intentionally excluded per the specification.
     */
    public static boolean hasAction(int count, com.nova.shaky.settings.SettingsManager settings) {
        if (count <= 1) return false;
        java.util.List<com.nova.shaky.model.AppMappingItem> items = settings.getActiveMappings();
        for (com.nova.shaky.model.AppMappingItem item : items) {
            if (item.getShakeCount() == count) {
                return true;
            }
        }
        return false;
    }

    /**
     * Overloaded method returning whether an action exists by default for a given shake count.
     */
    public static boolean hasAction(int count) {
        return count >= SHAKE_COUNT_GITAM && count <= SHAKE_COUNT_ASSISTANT;
    }
}


