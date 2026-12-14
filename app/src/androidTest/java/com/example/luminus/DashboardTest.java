package com.example.luminus;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DashboardTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();

    @Test
    public void sensorMonitorAcceptsUnavailableManager() {
        LightSensorMonitor monitor = new LightSensorMonitor(null, lux -> fail("Unexpected reading"));
        assertFalse(monitor.hasSensor());
        assertFalse(monitor.start());
        monitor.stop();
    }

    @Test
    public void sensorMonitorReceivesValidValuesAndCanRestart() throws InterruptedException {
        SensorManager manager = instrumentation.getTargetContext().getSystemService(SensorManager.class);
        LinkedBlockingQueue<Float> readings = new LinkedBlockingQueue<>();
        LightSensorMonitor monitor = new LightSensorMonitor(manager, readings::offer);

        assertEquals(manager.getDefaultSensor(Sensor.TYPE_LIGHT) != null, monitor.hasSensor());
        try {
            instrumentation.runOnMainSync(() -> assertEquals(monitor.hasSensor(), monitor.start()));
            if (monitor.hasSensor()) {
                assertValidReading(readings);
                instrumentation.runOnMainSync(monitor::stop);
                readings.clear();
                assertNull(readings.poll(400, TimeUnit.MILLISECONDS));
                instrumentation.runOnMainSync(() -> assertTrue(monitor.start()));
                assertValidReading(readings);
            }
        } finally {
            instrumentation.runOnMainSync(monitor::stop);
        }
    }

    @Test
    public void dashboardReflectsSensorAvailabilityAfterPauseAndResume() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(this::assertSensorState);
            scenario.moveToState(Lifecycle.State.CREATED);
            scenario.moveToState(Lifecycle.State.RESUMED);
            scenario.onActivity(this::assertSensorState);
        }
    }

    @Test
    public void dashboardRendersStatsAndPreservesPausedReadingAcrossRecreation() {
        SensorManager manager = instrumentation.getTargetContext().getSystemService(SensorManager.class);
        if (manager.getDefaultSensor(Sensor.TYPE_LIGHT) == null) return;

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            boolean[] ready = new boolean[1];
            long deadline = SystemClock.uptimeMillis() + 6000;
            while (!ready[0] && SystemClock.uptimeMillis() < deadline) {
                scenario.onActivity(activity -> {
                    TextView lux = activity.findViewById(R.id.lux);
                    TextView average = activity.findViewById(R.id.avg);
                    ready[0] = !activity.getText(R.string.no_value).equals(lux.getText())
                            && average.getText().toString().endsWith(" lux");
                });
                if (!ready[0]) SystemClock.sleep(100);
            }
            assertTrue("O painel não exibiu leitura e estatísticas", ready[0]);
            String[] frozen = new String[2];
            String[][] frozenRecommendations = new String[1][];
            scenario.onActivity(activity -> {
                View pause = activity.findViewById(R.id.pause_button);
                assertTrue(pause.isEnabled());
                pause.performClick();
                frozen[0] = ((TextView) activity.findViewById(R.id.lux)).getText().toString();
                frozen[1] = ((TextView) activity.findViewById(R.id.avg)).getText().toString();
                frozenRecommendations[0] = visibleRecommendations(activity);
            });
            scenario.recreate();
            scenario.onActivity(activity -> {
                TextView pause = activity.findViewById(R.id.pause_button);
                assertEquals(activity.getText(R.string.resume_measurement), pause.getText());
                assertEquals(frozen[0], ((TextView) activity.findViewById(R.id.lux)).getText());
                assertEquals(frozen[1], ((TextView) activity.findViewById(R.id.avg)).getText());
                assertArrayEquals(frozenRecommendations[0], visibleRecommendations(activity));
                pause.performClick();
                assertEquals(activity.getText(R.string.pause_measurement), pause.getText());
            });
        }
    }

    private String[] visibleRecommendations(MainActivity activity) {
        LinearLayout recommendations = activity.findViewById(R.id.recommendations);
        assertEquals(View.VISIBLE, recommendations.getVisibility());
        assertEquals(3, recommendations.getChildCount());
        String[] copy = new String[6];
        for (int index = 0; index < recommendations.getChildCount(); index++) {
            View row = recommendations.getChildAt(index);
            TextView title = row.findViewById(R.id.recommendation_title);
            TextView description = row.findViewById(R.id.recommendation_description);
            copy[index * 2] = title.getText().toString();
            copy[index * 2 + 1] = description.getText().toString();
            assertFalse(copy[index * 2].isEmpty());
            assertFalse(copy[index * 2 + 1].isEmpty());
        }
        return copy;
    }

    @Test
    public void toggledThemePersistsAcrossLaunches() {
        SharedPreferences preferences = instrumentation.getTargetContext()
                .getSharedPreferences("luminus", Context.MODE_PRIVATE);
        int originalMode = preferences.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        boolean hadPreference = preferences.contains("night_mode");
        int[] selected = new int[1];
        try {
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
                scenario.onActivity(activity -> {
                    selected[0] = isDark(activity) ? AppCompatDelegate.MODE_NIGHT_NO
                            : AppCompatDelegate.MODE_NIGHT_YES;
                    activity.findViewById(R.id.theme_button).performClick();
                });
                scenario.onActivity(activity -> {
                    assertEquals(selected[0] == AppCompatDelegate.MODE_NIGHT_YES, isDark(activity));
                    int nextAction = isDark(activity) ? R.string.theme_light : R.string.theme_dark;
                    assertEquals(activity.getText(nextAction),
                            activity.findViewById(R.id.theme_button).getContentDescription());
                });
            }

            assertEquals(selected[0], preferences.getInt("night_mode", -1));
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
                scenario.onActivity(activity ->
                        assertEquals(selected[0] == AppCompatDelegate.MODE_NIGHT_YES, isDark(activity)));
            }
        } finally {
            SharedPreferences.Editor editor = preferences.edit();
            if (hadPreference) editor.putInt("night_mode", originalMode);
            else editor.remove("night_mode");
            editor.apply();
            instrumentation.runOnMainSync(() -> AppCompatDelegate.setDefaultNightMode(originalMode));
        }
    }

    private void assertValidReading(LinkedBlockingQueue<Float> readings) throws InterruptedException {
        Float reading = readings.poll(5, TimeUnit.SECONDS);
        assertNotNull(reading);
        assertTrue(LightSession.isValid(reading));
    }

    private void assertSensorState(MainActivity activity) {
        SensorManager manager = activity.getSystemService(SensorManager.class);
        boolean available = manager.getDefaultSensor(Sensor.TYPE_LIGHT) != null;
        int visibility = available ? View.VISIBLE : View.GONE;
        assertEquals(visibility, activity.findViewById(R.id.gauge).getVisibility());
        assertEquals(visibility, activity.findViewById(R.id.history_card).getVisibility());
        assertEquals(visibility, activity.findViewById(R.id.analysis_card).getVisibility());
        if (!available) {
            TextView level = activity.findViewById(R.id.level);
            assertEquals(activity.getText(R.string.unavailable), level.getText());
        }
    }

    private boolean isDark(Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }
}
