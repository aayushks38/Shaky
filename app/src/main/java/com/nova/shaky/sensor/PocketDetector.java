package com.nova.shaky.sensor;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import timber.log.Timber;

/**
 * Detects if the phone is inside a pocket or bag using the proximity sensor.
 * Disables shake detection while the phone is covered to prevent accidental triggers.
 */
public class PocketDetector implements SensorEventListener {

    private boolean isPhoneInPocket = false;
    private Sensor proximitySensor;

    public void start(SensorManager sensorManager) {
        if (sensorManager == null) return;
        
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        if (proximitySensor != null) {
            boolean registered = sensorManager.registerListener(
                this,
                proximitySensor,
                SensorManager.SENSOR_DELAY_NORMAL
            );
            if (registered) {
                Timber.d("PocketDetector registered successfully");
            } else {
                Timber.w("Failed to register Proximity sensor for PocketDetector");
            }
        } else {
            Timber.i("Proximity sensor not available on this device");
        }
    }

    public void stop(SensorManager sensorManager) {
        if (sensorManager != null && proximitySensor != null) {
            sensorManager.unregisterListener(this, proximitySensor);
            Timber.d("PocketDetector unregistered");
        }
        isPhoneInPocket = false;
    }

    public boolean isPhoneInPocket() {
        return isPhoneInPocket;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_PROXIMITY) return;

        float distance = event.values[0];
        float maxRange = event.sensor.getMaximumRange();
        
        // If distance is less than maxRange or less than 5cm, we assume it's covered (in pocket)
        // Usually, proximity sensor returns 0 for near and maxRange for far.
        boolean covered = distance < maxRange && distance < 5.0f;
        
        if (covered != isPhoneInPocket) {
            isPhoneInPocket = covered;
            Timber.i("Pocket state changed: isPhoneInPocket = %b (distance = %.1f, maxRange = %.1f)", 
                     isPhoneInPocket, distance, maxRange);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No-op
    }
}
