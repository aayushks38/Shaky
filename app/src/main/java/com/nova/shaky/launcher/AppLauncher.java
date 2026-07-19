package com.nova.shaky.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;


import com.nova.shaky.model.LaunchResult;

import com.nova.shaky.utils.PermissionHelper;
import timber.log.Timber;

/**
 * Handles launching of third-party applications via {@link PackageManager}.
 *
 * <h3>Responsibilities</h3>
 * <ul>
 *   <li>Resolve installed app packages by name or from a fallback list</li>
 *   <li>Build and fire the correct launch {@link Intent}</li>
 *   <li>Return a typed {@link LaunchResult} for every outcome — never throws</li>
 *   <li>Enforce a 3-second cooldown between launches to prevent accidental
 *       repeated app openings</li>
 * </ul>
 */
public class AppLauncher {

    /** Cooldown period in milliseconds between successive launches. */
    private static final long COOLDOWN_MS = 3_000L;

    private final Context appContext;
    private long lastLaunchTime = 0L;

    /**
     * @param context Any context — the application context is stored internally.
     */
    public AppLauncher(Context context) {
        this.appContext = context.getApplicationContext();
    }

    // ── Public API ─────────────────────────────────────────────────

    /**
     * Attempts to launch the app associated with the given shake count.
     *
     * @param shakeCount Number of shakes in the detected sequence
     * @return A {@link LaunchResult} describing the outcome (never null, never throws)
     */
    public LaunchResult launchForShakeCount(int shakeCount) {
        // Enforce cooldown
        long now     = System.currentTimeMillis();
        long elapsed = now - lastLaunchTime;
        if (lastLaunchTime > 0 && elapsed < COOLDOWN_MS) {
            long remaining = COOLDOWN_MS - elapsed;
            Timber.w("Launch suppressed — cooldown active (%dms remaining)", remaining);
            return new LaunchResult.Cooldown(remaining);
        }

        com.nova.shaky.settings.SettingsManager settings = new com.nova.shaky.settings.SettingsManager(appContext);
        java.util.List<com.nova.shaky.model.AppMappingItem> items = settings.getActiveMappings();
        com.nova.shaky.model.AppMappingItem targetItem = null;
        for (com.nova.shaky.model.AppMappingItem item : items) {
            if (item.getShakeCount() == shakeCount) {
                targetItem = item;
                break;
            }
        }

        LaunchResult result;
        if (targetItem == null) {
            result = new LaunchResult.Error("No action mapped for shake count: " + shakeCount);
        } else if ("gitam".equals(targetItem.getPackageName())) {
            result = launchGitam();
        } else if ("assistant".equals(targetItem.getPackageName())) {
            result = new LaunchResult.Success(targetItem.getAppName());
        } else {
            result = launchByPackage(targetItem.getPackageName(), targetItem.getAppName());
        }

        // Only update cooldown timer on a successful launch
        if (result instanceof LaunchResult.Success) {
            lastLaunchTime = now;
        }

        return result;
    }

    /**
     * Resets the cooldown timer. Primarily intended for testing.
     */
    public void resetCooldown() {
        lastLaunchTime = 0L;
    }

    private LaunchResult launchGitam() {
        PackageManager pm = appContext.getPackageManager();
        String[] packagesGitam = {
            "com.gitamapps.mygitam",
            "com.gitam.student",
            "in.ac.gitam",
            "com.gitam.app",
            "com.gitam.engage",
            "in.gitam.android",
            "com.gitam.gdiner",
            "com.supersuman.gitamite"
        };
        for (String pkg : packagesGitam) {
            if (isPackageInstalled(pkg, pm)) {
                Timber.d("Found GITAM package: %s", pkg);
                return launchByPackage(pkg, "GITAM");
            }
        }
        Timber.w("GITAM not found in any of %d known packages", packagesGitam.length);
        return new LaunchResult.AppNotInstalled("GITAM");
    }



    /**
     * Resolves and fires a launcher intent for the given package.
     *
     * @param packageName Target package identifier
     * @param appName     Human-readable app name for error messages
     */
    private LaunchResult launchByPackage(String packageName, String appName) {
        PackageManager pm = appContext.getPackageManager();

        if (!isPackageInstalled(packageName, pm)) {
            Timber.w("Package not installed: %s", packageName);
            return new LaunchResult.AppNotInstalled(appName);
        }

        Intent launchIntent = pm.getLaunchIntentForPackage(packageName);
        if (launchIntent == null) {
            Timber.e("No launch intent found for package: %s", packageName);
            return new LaunchResult.Error("No launch intent for: " + packageName);
        }

        // FLAG_ACTIVITY_NEW_TASK is required when starting from a non-Activity context
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            PermissionHelper.startActivityFromBackground(appContext, launchIntent);
            Timber.i("Launched %s (%s)", appName, packageName);
            return new LaunchResult.Success(appName);
        } catch (Exception e) {
            Timber.e(e, "Failed to launch %s", appName);
            return new LaunchResult.Error("Launch failed: " + e.getMessage());
        }
    }

    /**
     * Checks whether a package is installed using {@link PackageManager#getPackageInfo}.
     * Returns {@code false} on {@link PackageManager.NameNotFoundException} without
     * propagating the exception.
     */
    private boolean isPackageInstalled(String packageName, PackageManager pm) {
        try {
            pm.getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
