package com.nova.shaky.wakeword;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

import timber.log.Timber;

public class WakeWordService extends Service {

    private WakeWordManager manager;

    @Override
    public void onCreate() {
        super.onCreate();
        manager = new WakeWordManager(this);
        Timber.i("WakeWordService created (placeholder)");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Timber.i("WakeWordService starting (placeholder)");
        if (manager.isWakeWordSupported()) {
            manager.startListening(new WakeWordDetector.WakeWordListener() {
                @Override
                public void onWakeWordDetected() {
                    Timber.i("Wake word detected! Launching assistant...");
                    Intent assistantIntent = new Intent(WakeWordService.this, com.nova.shaky.assistant.AssistantActivity.class);
                    assistantIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(assistantIntent);
                }

                @Override
                public void onError(String errorMsg) {
                    Timber.e("WakeWordService: detector error: %s", errorMsg);
                }
            });
        } else {
            Timber.i("WakeWordService: Wake word detection not supported in this build.");
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (manager != null) {
            manager.stopListening();
            manager.destroy();
        }
        Timber.i("WakeWordService destroyed");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
