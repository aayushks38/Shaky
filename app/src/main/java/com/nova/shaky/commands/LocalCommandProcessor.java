package com.nova.shaky.commands;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.provider.Settings;



import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import timber.log.Timber;

public class LocalCommandProcessor {

    public interface OnLocalActionExecutedListener {
        void onActionExecuted(CommandResult result);
    }

    public CommandResult process(Context context, String input, OnLocalActionExecutedListener listener) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }

        String command = input.toLowerCase(Locale.getDefault()).trim();

        // Remove trailing punctuation like question marks
        if (command.endsWith("?")) {
            command = command.substring(0, command.length() - 1).trim();
        }

        // ── 1. Open App Commands ─────────────────────────────────────
        if (command.startsWith("open ")) {
            String target = command.substring(5).trim();
            return handleOpenApp(context, target);
        }

        // ── 2. Flashlight Commands ───────────────────────────────────
        if (command.equals("turn flashlight on") || command.equals("torch on") || command.equals("flashlight on")) {
            return handleFlashlight(context, true);
        }
        if (command.equals("turn flashlight off") || command.equals("torch off") || command.equals("flashlight off")) {
            return handleFlashlight(context, false);
        }

        // ── 3. Time and Date Commands ────────────────────────────────
        if (command.equals("what time is it") || command.equals("time") || command.equals("what's the time")) {
            return handleTime();
        }
        if (command.equals("what is today's date") || command.equals("date") || command.equals("what's today's date") || command.equals("today's date")) {
            return handleDate();
        }

        // ── 4. Google Search Commands ────────────────────────────────
        if (command.startsWith("search for ")) {
            String query = command.substring(11).trim();
            return handleSearch(context, query);
        }
        if (command.startsWith("search ")) {
            String query = command.substring(7).trim();
            return handleSearch(context, query);
        }

        // Not handled locally
        return null;
    }

    private CommandResult handleOpenApp(Context context, String target) {
        String packageName = null;
        String appLabel = null;
        String[] fallbackPackages = null;

        if (target.contains("whatsapp")) {
            packageName = "com.whatsapp";
            appLabel = "WhatsApp";
        } else if (target.contains("spotify")) {
            packageName = "com.spotify.music";
            appLabel = "Spotify";
        } else if (target.contains("gitam")) {
            fallbackPackages = new String[] {
                "com.gitamapps.mygitam", "com.gitam.student", "in.ac.gitam",
                "com.gitam.app", "com.gitam.engage", "in.gitam.android",
                "com.gitam.gdiner", "com.supersuman.gitamite"
            };
            appLabel = "GITAM";
        } else if (target.contains("camera")) {
            appLabel = "Camera";
            return handleLaunchCamera(context);
        } else if (target.contains("youtube")) {
            packageName = "com.google.android.youtube";
            appLabel = "YouTube";
        } else if (target.contains("chrome")) {
            packageName = "com.android.chrome";
            appLabel = "Chrome";
        } else if (target.contains("settings")) {
            appLabel = "Settings";
            return handleLaunchSettings(context);
        }

        if (appLabel == null) {
            return null; // Let AI try to identify it
        }

        PackageManager pm = context.getPackageManager();
        String resolvedPackage = null;

        if (packageName != null) {
            if (isPackageInstalled(pm, packageName)) {
                resolvedPackage = packageName;
            }
        } else if (fallbackPackages != null) {
            for (String pkg : fallbackPackages) {
                if (isPackageInstalled(pm, pkg)) {
                    resolvedPackage = pkg;
                    break;
                }
            }
        }

        if (resolvedPackage == null) {
            return new CommandResult(
                CommandResult.Type.APP_NOT_INSTALLED,
                "I couldn't find that application.",
                appLabel + " is not installed.",
                null
            );
        }

        final String launchPkg = resolvedPackage;
        final String label = appLabel;
        Runnable launchAction = () -> {
            try {
                Intent intent = pm.getLaunchIntentForPackage(launchPkg);
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                }
            } catch (Exception e) {
                Timber.e(e, "Failed to launch app: %s", launchPkg);
            }
        };

        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "Opening " + appLabel + ".",
            "Opening " + appLabel + "...",
            launchAction
        );
    }

    private CommandResult handleLaunchCamera(Context context) {
        Runnable cameraAction = () -> {
            try {
                Intent intent = new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception e) {
                Timber.e(e, "Failed to launch Camera intent");
            }
        };
        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "Opening Camera.",
            "Opening Camera...",
            cameraAction
        );
    }

    private CommandResult handleLaunchSettings(Context context) {
        Runnable settingsAction = () -> {
            try {
                Intent intent = new Intent(Settings.ACTION_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception e) {
                Timber.e(e, "Failed to launch Settings intent");
            }
        };
        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "Opening Settings.",
            "Opening Settings...",
            settingsAction
        );
    }

    private CommandResult handleFlashlight(Context context, boolean turnOn) {
        Runnable flashlightAction = () -> {
            try {
                CameraManager cameraManager = (CameraManager) context.getSystemService(Context.CAMERA_SERVICE);
                if (cameraManager != null) {
                    String[] cameraIdList = cameraManager.getCameraIdList();
                    if (cameraIdList.length > 0) {
                        String cameraId = cameraIdList[0];
                        cameraManager.setTorchMode(cameraId, turnOn);
                    }
                }
            } catch (Exception e) {
                Timber.e(e, "Failed to set torch mode to %b", turnOn);
            }
        };

        String stateStr = turnOn ? "on" : "off";
        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "Turning flashlight " + stateStr + ".",
            "Flashlight turned " + stateStr + ".",
            flashlightAction
        );
    }

    private CommandResult handleTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a", Locale.getDefault());
        String currentTime = sdf.format(new Date());
        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "The time is " + currentTime + ".",
            "Time: " + currentTime,
            null
        );
    }

    private CommandResult handleDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault());
        String currentDate = sdf.format(new Date());
        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "Today's date is " + currentDate + ".",
            "Date: " + currentDate,
            null
        );
    }

    private CommandResult handleSearch(Context context, String query) {
        if (query.isEmpty()) {
            return null;
        }

        Runnable searchAction = () -> {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
            } catch (Exception e) {
                Timber.e(e, "Failed to launch browser search");
            }
        };

        return new CommandResult(
            CommandResult.Type.SUCCESS,
            "Searching for " + query + ".",
            "Searching: " + query,
            searchAction
        );
    }

    private boolean isPackageInstalled(PackageManager pm, String packageName) {
        try {
            pm.getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
