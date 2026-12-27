package com.example.myfitcoach;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;

public class StepCounterService extends Service implements SensorEventListener {

    private static final String TAG = "StepCounterService";
    public static final String ACTION_STEP_UPDATE = "com.example.myfitcoach.STEP_UPDATE";
    public static final String EXTRA_STEP_COUNT = "extra_step_count";

    private SensorManager sensorManager;
    private Sensor stepSensor;
    private int stepCount = 0;
    private float initialCounterValue = -1;

    private final IBinder binder = new StepBinder();

    public class StepBinder extends Binder {
        public StepCounterService getService() {
            return StepCounterService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        if (sensorManager != null) {
            // Prefer STEP_DETECTOR for per-step events, fallback to STEP_COUNTER
            Sensor detectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
            if (detectorSensor != null) {
                stepSensor = detectorSensor;
            } else {
                stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            }

            if (stepSensor != null) {
                sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_UI);
            } else {
                Log.e(TAG, "No step sensor available on this device.");
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            if (event.values[0] == 1.0f) {
                stepCount++;
                broadcastStepCount();
            }
        } else if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            if (initialCounterValue < 0) {
                initialCounterValue = event.values[0];
            }
            stepCount = (int) (event.values[0] - initialCounterValue);
            broadcastStepCount();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not needed for step counter
    }

    private void broadcastStepCount() {
        Intent intent = new Intent(ACTION_STEP_UPDATE);
        intent.putExtra(EXTRA_STEP_COUNT, stepCount);
        sendBroadcast(intent);
    }

    public int getStepCount() {
        return stepCount;
    }

    public void resetStepCount() {
        stepCount = 0;
        initialCounterValue = -1;
        broadcastStepCount();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }
}
