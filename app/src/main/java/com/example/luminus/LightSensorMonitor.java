package com.example.luminus;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

final class LightSensorMonitor implements SensorEventListener {
    interface Listener {
        void onLux(float lux);
    }

    private final SensorManager manager;
    private final Sensor sensor;
    private final Listener listener;
    private boolean active;

    LightSensorMonitor(SensorManager manager, Listener listener) {
        this.manager = manager;
        this.listener = listener;
        sensor = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_LIGHT);
    }

    boolean hasSensor() {
        return sensor != null;
    }

    boolean start() {
        // Registra o monitor apenas uma vez e somente se o aparelho tiver um sensor de luz.
        if (!active && hasSensor()) {
            active = manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
        }
        return active;
    }

    void stop() {
        if (active) {
            active = false;
            manager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        // Reutiliza a validação da sessão para manter o medidor e o histórico consistentes.
        if (active && event.values.length > 0 && LightSession.isValid(event.values[0])) {
            listener.onLux(event.values[0]);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
