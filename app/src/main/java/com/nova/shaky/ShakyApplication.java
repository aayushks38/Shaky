package com.nova.shaky;

import android.app.Application;

import timber.log.Timber;

/**
 * Custom {@link Application} subclass for the Nova / Shaky app.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Plants a {@link Timber.DebugTree} in debug builds so all log calls
 *       produce Logcat output during development.</li>
 *   <li>In release builds nothing is planted, so Timber calls become
 *       zero-cost no-ops — no log leakage in production.</li>
 * </ul>
 * </p>
 */
public class ShakyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        if (BuildConfig.DEBUG) {
            Timber.plant(new Timber.DebugTree());
            Timber.i("Nova application started (debug build)");
        }
    }
}
