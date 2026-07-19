package com.nova.shaky.repository;

import android.content.Context;

import com.nova.shaky.launcher.AppLauncher;
import com.nova.shaky.model.LaunchResult;

/**
 * Repository wrapping {@link AppLauncher}.
 *
 * <p>Separates the service/ViewModel layer from direct {@link AppLauncher} construction,
 * making it straightforward to inject a mock during unit testing.</p>
 */
public class AppLauncherRepository {

    private final AppLauncher appLauncher;

    /**
     * @param context Any context — passed to {@link AppLauncher} which stores appContext.
     */
    public AppLauncherRepository(Context context) {
        this.appLauncher = new AppLauncher(context);
    }

    /**
     * Delegates to {@link AppLauncher#launchForShakeCount(int)}.
     *
     * @param shakeCount The detected shake count
     * @return A {@link LaunchResult} describing the launch outcome
     */
    public LaunchResult launch(int shakeCount) {
        return appLauncher.launchForShakeCount(shakeCount);
    }

    /** Resets the cooldown timer (for testing or manual override). */
    public void resetCooldown() {
        appLauncher.resetCooldown();
    }
}
