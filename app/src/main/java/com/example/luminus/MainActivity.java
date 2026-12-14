package com.example.luminus;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final String PREFERENCES = "luminus";
    private static final String NIGHT_MODE = "night_mode";
    private static final Locale PORTUGUESE = Locale.forLanguageTag("pt-BR");

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final NumberFormat decimal = NumberFormat.getNumberInstance(PORTUGUESE);
    private final DecimalFormat scientific = (DecimalFormat) NumberFormat.getNumberInstance(PORTUGUESE);
    private LightSensorMonitor sensor;
    private LightSession session;
    private LightMeterView meter;
    private LightChartView chart;
    private TextView lux;
    private TextView level;
    private TextView note;
    private Button pauseButton;
    private long pausedAt = -1;
    private TextView analysisLevel;
    private TextView analysis;
    private LinearLayout recommendations;
    private View analysisNote;
    private TextView chartScale;
    private TextView minimum;
    private TextView maximum;
    private TextView average;
    private float latestLux = Float.NaN;
    private LightSession.Level currentLevel;
    private LaunchIntroView launchIntro;

    // O medidor responde ao sensor de imediato. O gráfico registra uma amostra por segundo.
    private final Runnable sample = new Runnable() {
        @Override
        public void run() {
            long now = SystemClock.elapsedRealtime();
            session.record(now, latestLux);
            renderHistory(now);
            handler.postDelayed(this, LightSession.SAMPLE_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_Luminus);
        SharedPreferences preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE);
        AppCompatDelegate.setDefaultNightMode(
                preferences.getInt(NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        findViewById(R.id.brand_logo).setClipToOutline(true);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets safeArea = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        decimal.setMaximumFractionDigits(2);
        scientific.applyPattern("0.##E0");
        Object retained = getLastCustomNonConfigurationInstance();
        session = retained instanceof LightSession ? (LightSession) retained : new LightSession();
        sensor = new LightSensorMonitor(getSystemService(SensorManager.class), this::showReading);
        meter = findViewById(R.id.meter);
        chart = findViewById(R.id.chart);
        lux = findViewById(R.id.lux);
        level = findViewById(R.id.level);
        note = findViewById(R.id.reading_note);
        pauseButton = findViewById(R.id.pause_button);
        if (retained instanceof LightSession && savedInstanceState != null) {
            pausedAt = savedInstanceState.getLong("pausedAt", -1);
            latestLux = savedInstanceState.getFloat("pausedLux", Float.NaN);
        }
        pauseButton.setOnClickListener(view -> {
            if (pausedAt >= 0) {
                pausedAt = -1;
                startMeasurement();
            } else if (LightSession.isValid(latestLux)) {
                pausedAt = SystemClock.elapsedRealtime();
                stopMeasurement();
                session.prune(pausedAt);
                renderPaused();
            }
        });
        analysisLevel = findViewById(R.id.analysis_level);
        analysis = findViewById(R.id.analysis);
        recommendations = findViewById(R.id.recommendations);
        analysisNote = findViewById(R.id.analysis_note);
        for (int index = 0; index < 3; index++) {
            getLayoutInflater().inflate(R.layout.recommendation_row, recommendations, true);
        }
        chartScale = findViewById(R.id.chart_scale);
        minimum = findViewById(R.id.min);
        maximum = findViewById(R.id.max);
        average = findViewById(R.id.avg);

        Configuration config = getResources().getConfiguration();
        if (config.screenWidthDp < 480 && config.fontScale >= 1.5f) {
            LinearLayout stats = findViewById(R.id.session_stats);
            stats.setOrientation(LinearLayout.VERTICAL);
            for (int index = 0; index < stats.getChildCount(); index++) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (index > 0) {
                    params.topMargin = getResources()
                            .getDimensionPixelSize(R.dimen.stacked_stat_spacing);
                }
                stats.getChildAt(index).setLayoutParams(params);
            }
        }

        ImageButton themeButton = findViewById(R.id.theme_button);
        boolean dark = (config.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        int themeAction = dark ? R.string.theme_light : R.string.theme_dark;
        themeButton.setImageResource(dark ? R.drawable.ic_sun : R.drawable.ic_moon);
        themeButton.setContentDescription(getText(themeAction));
        themeButton.setTooltipText(getText(themeAction));
        themeButton.setOnClickListener(view -> {
            int next = dark ? AppCompatDelegate.MODE_NIGHT_NO : AppCompatDelegate.MODE_NIGHT_YES;
            preferences.edit().putInt(NIGHT_MODE, next).apply();
            AppCompatDelegate.setDefaultNightMode(next);
        });

        if (savedInstanceState == null && ValueAnimator.areAnimatorsEnabled()) {
            WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(
                    getWindow(), getWindow().getDecorView());
            boolean lightStatusBar = bars.isAppearanceLightStatusBars();
            boolean lightNavigationBar = bars.isAppearanceLightNavigationBars();
            bars.setAppearanceLightStatusBars(false);
            bars.setAppearanceLightNavigationBars(false);

            View dashboard = findViewById(R.id.main);
            dashboard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            launchIntro = new LaunchIntroView(this);
            addContentView(launchIntro, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            launchIntro.prepare(() -> {
                ((ViewGroup) launchIntro.getParent()).removeView(launchIntro);
                launchIntro = null;
                dashboard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
                bars.setAppearanceLightStatusBars(lightStatusBar);
                bars.setAppearanceLightNavigationBars(lightNavigationBar);
            });
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSplashScreen().setOnExitAnimationListener(splash -> {
                    splash.remove();
                    playLaunchIntro();
                });
            } else {
                launchIntro.postOnAnimation(this::playLaunchIntro);
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && launchIntro != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Some launches have no system splash screen and receive no exit callback.
            handler.postDelayed(this::playLaunchIntro, 500);
        }
    }

    private void playLaunchIntro() {
        if (launchIntro != null) launchIntro.play();
    }

    @Override
    public Object onRetainCustomNonConfigurationInstance() {
        // Preserva o histórico e as estatísticas quando a tela é recriada, por exemplo, após uma rotação.
        return session;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pausedAt >= 0) {
            renderPaused();
        } else {
            startMeasurement();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (pausedAt >= 0) {
            state.putLong("pausedAt", pausedAt);
            state.putFloat("pausedLux", latestLux);
        }
    }

    private void renderPaused() {
        showReading(latestLux);
        meter.snapToTarget();
        note.setText(R.string.measurement_paused);
        pauseButton.setText(R.string.resume_measurement);
        pauseButton.setEnabled(true);
        // Mantém a janela do gráfico ancorada no instante em que a medição foi pausada.
        renderHistory(pausedAt);
    }

    private void startMeasurement() {
        boolean started = sensor.start();
        pauseButton.setVisibility(started ? View.VISIBLE : View.GONE);
        pauseButton.setText(R.string.pause_measurement);
        pauseButton.setEnabled(false);
        findViewById(R.id.gauge).setVisibility(started ? View.VISIBLE : View.GONE);
        findViewById(R.id.analysis_card).setVisibility(started ? View.VISIBLE : View.GONE);
        findViewById(R.id.history_card).setVisibility(started ? View.VISIBLE : View.GONE);
        if (!started) {
            level.setText(R.string.unavailable);
            note.setText(sensor.hasSensor() ? R.string.sensor_start_failed : R.string.unavailable_note);
            return;
        }

        // Deixa o painel em espera até o sensor enviar uma nova leitura.
        latestLux = Float.NaN;
        currentLevel = null;
        meter.reset();
        lux.setText(R.string.no_value);
        lux.setContentDescription(getText(R.string.waiting_lux));
        level.setText(R.string.awaiting);
        note.setText(R.string.meter_scale);
        analysisLevel.setVisibility(View.GONE);
        analysis.setText(R.string.analysis_waiting);
        recommendations.setVisibility(View.GONE);
        analysisNote.setVisibility(View.GONE);
        long now = SystemClock.elapsedRealtime();
        session.prune(now);
        renderHistory(now);
        handler.postDelayed(sample, LightSession.SAMPLE_MS);
    }

    @Override
    protected void onPause() {
        if (launchIntro != null) launchIntro.finish();
        stopMeasurement();
        super.onPause();
    }

    private void stopMeasurement() {
        sensor.stop();
        // Cancela a próxima coleta agendada ao interromper a medição.
        handler.removeCallbacks(sample);
        meter.snapToTarget();
        for (int index = 0; index < recommendations.getChildCount(); index++) {
            resetRecommendationMotion(recommendations.getChildAt(index));
        }
    }

    private void showReading(float value) {
        latestLux = value;
        pauseButton.setEnabled(true);
        String label = format(value);
        if (!label.contentEquals(lux.getText())) {
            lux.setText(label);
            lux.setContentDescription(getString(R.string.value_lux, label));
        }
        meter.showLux(value);
        LightSession.Level next = LightSession.classify(value);
        // Atualiza as recomendações somente quando a leitura muda de faixa.
        if (currentLevel == next) return;
        currentLevel = next;
        switch (next) {
            case DARK:
                showLevel(R.string.level_dark, R.string.analysis_dark, R.array.recommendations_dark);
                break;
            case LOW:
                showLevel(R.string.level_low, R.string.analysis_low, R.array.recommendations_low);
                break;
            case MODERATE:
                showLevel(R.string.level_moderate, R.string.analysis_moderate,
                        R.array.recommendations_moderate);
                break;
            case INTENSE:
                showLevel(R.string.level_intense, R.string.analysis_intense,
                        R.array.recommendations_intense);
                break;
        }
    }

    private void showLevel(int title, int description, int recommendationSet) {
        level.setText(title);
        analysisLevel.setText(title);
        analysis.setText(description);
        String[] entries = getResources().getStringArray(recommendationSet);
        boolean animate = pausedAt < 0 && ValueAnimator.areAnimatorsEnabled();
        for (int index = 0; index < recommendations.getChildCount(); index++) {
            View row = recommendations.getChildAt(index);
            TextView rowTitle = row.findViewById(R.id.recommendation_title);
            TextView rowDescription = row.findViewById(R.id.recommendation_description);
            // Os recursos guardam cada recomendação em um par de título e descrição.
            rowTitle.setText(entries[index * 2]);
            rowDescription.setText(entries[index * 2 + 1]);
            resetRecommendationMotion(row);
            if (animate) {
                row.setAlpha(0.78f);
                row.setTranslationY(5f * getResources().getDisplayMetrics().density);
                row.animate().alpha(1f).translationY(0f)
                        .setStartDelay(45L * index).setDuration(240).start();
            }
        }
        analysisLevel.setVisibility(View.VISIBLE);
        recommendations.setVisibility(View.VISIBLE);
        analysisNote.setVisibility(View.VISIBLE);
    }

    private void resetRecommendationMotion(View row) {
        row.animate().cancel();
        row.setAlpha(1f);
        row.setTranslationY(0f);
    }

    private void renderHistory(long now) {
        double scale = chart.update(session.history, now);
        chartScale.setText(session.history.isEmpty() ? getText(R.string.chart_empty)
                : getString(R.string.chart_scale, format(scale)));
        showStat(minimum, R.string.stat_min, session.min());
        showStat(maximum, R.string.stat_max, session.max());
        showStat(average, R.string.stat_avg, session.average());
    }

    private void showStat(TextView view, int name, double value) {
        CharSequence label = Double.isNaN(value) ? getText(R.string.no_value)
                : getString(R.string.value_lux, format(value));
        if (!label.equals(view.getText())) {
            view.setText(label);
        }
        String accessibleLabel = getString(R.string.stat_accessible, getText(name), label);
        if (!accessibleLabel.equals(view.getContentDescription())) {
            view.setContentDescription(accessibleLabel);
        }
    }

    private String format(double value) {
        // Usa notação científica para facilitar a leitura de valores muito grandes ou muito pequenos.
        return value >= 1_000_000 || (value > 0 && value < 0.01)
                ? scientific.format(value) : decimal.format(value);
    }
}
