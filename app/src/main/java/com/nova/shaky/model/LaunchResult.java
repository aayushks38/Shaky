package com.nova.shaky.model;

/**
 * Sealed-class-style result type for app launch operations.
 *
 * <p>Uses the Result pattern instead of exceptions so callers can handle every
 * outcome explicitly without try/catch clutter.</p>
 *
 * <p>Possible outcomes:
 * <ul>
 *   <li>{@link Success}        — App launched successfully</li>
 *   <li>{@link AppNotInstalled}— Target package not found on device</li>
 *   <li>{@link Error}          — Unexpected launch failure</li>
 *   <li>{@link Cooldown}       — Launch blocked; cooldown still active</li>
 * </ul>
 * </p>
 */
public abstract class LaunchResult {

    // Private constructor prevents subclassing outside this file.
    private LaunchResult() {}



    /** App was launched successfully. */
    public static final class Success extends LaunchResult {
        private final String appName;

        public Success(String appName) {
            this.appName = appName;
        }

        public String getAppName() { return appName; }

        @Override
        public String toString() { return "LaunchResult.Success(" + appName + ")"; }
    }



    /** The target package could not be found on the device. */
    public static final class AppNotInstalled extends LaunchResult {
        private final String appName;

        public AppNotInstalled(String appName) {
            this.appName = appName;
        }

        public String getAppName() { return appName; }

        @Override
        public String toString() { return "LaunchResult.AppNotInstalled(" + appName + ")"; }
    }



    /** An unexpected error occurred during launch. */
    public static final class Error extends LaunchResult {
        private final String message;

        public Error(String message) {
            this.message = message;
        }

        public String getMessage() { return message; }

        @Override
        public String toString() { return "LaunchResult.Error(" + message + ")"; }
    }



    /** Launch was suppressed because the cooldown period has not yet elapsed. */
    public static final class Cooldown extends LaunchResult {
        private final long remainingMs;

        public Cooldown(long remainingMs) {
            this.remainingMs = remainingMs;
        }

        public long getRemainingMs() { return remainingMs; }

        @Override
        public String toString() {
            return "LaunchResult.Cooldown(" + remainingMs + "ms remaining)";
        }
    }
}
