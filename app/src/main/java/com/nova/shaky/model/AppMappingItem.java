package com.nova.shaky.model;

/**
 * Represents an association between a shake count and an action target.
 *
 * <p>The action target can be a special keyword (like `"assistant"` or `"gitam"`)
 * or a fully qualified package name (like `"com.whatsapp"`).</p>
 */
public final class AppMappingItem {

    private final int shakeCount;
    private final String packageName;
    private final String appName;

    public AppMappingItem(int shakeCount, String packageName, String appName) {
        this.shakeCount = shakeCount;
        this.packageName = packageName;
        this.appName = appName;
    }

    public int getShakeCount() {
        return shakeCount;
    }

    public String getPackageName() {
        return packageName;
    }

    public String getAppName() {
        return appName;
    }

    @Override
    public String toString() {
        return "AppMappingItem{" +
                "shakeCount=" + shakeCount +
                ", packageName='" + packageName + '\'' +
                ", appName='" + appName + '\'' +
                '}';
    }
}
