package com.nova.shaky.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.nova.shaky.utils.PermissionHelper;

import timber.log.Timber;

/**
 * BroadcastReceiver that starts the ShakeMonitorService when the device boots up.
 * This keeps the gesture launcher active forever without requiring manual app opens.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            Timber.i("Reboot/update broadcast received: %s", action);

            // Only auto-start if permissions have already been granted by the user.
            if (PermissionHelper.hasNotificationPermission(context) &&
                PermissionHelper.hasDrawOverlaysPermission(context)) {

                Timber.i("Permissions are granted. Auto-starting ShakeMonitorService...");
                Intent serviceIntent = new Intent(context, ShakeMonitorService.class);
                
                context.startForegroundService(serviceIntent);
            } else {
                Timber.w("Auto-start on boot/update skipped: Missing required permissions.");
            }
        }
    }
}
