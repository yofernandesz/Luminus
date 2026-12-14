package com.example.luminus;

import java.util.ArrayDeque;

final class LightSession {
    static final long WINDOW_MS = 60_000;
    static final long SAMPLE_MS = 1_000;

    enum Level {
        DARK, LOW, MODERATE, INTENSE
    }

    static final class Sample {
        final long time;
        final float lux;

        Sample(long time, float lux) {
            this.time = time;
            this.lux = lux;
        }
    }

    final ArrayDeque<Sample> history = new ArrayDeque<>();
    private long count;
    private double sum;
    private float min = Float.NaN;
    private float max = Float.NaN;

    static boolean isValid(float lux) {
        return Float.isFinite(lux) && lux >= 0;
    }

    static Level classify(float lux) {
        if (lux < 100) return Level.DARK;
        if (lux < 300) return Level.LOW;
        if (lux < 750) return Level.MODERATE;
        return Level.INTENSE;
    }

    void record(long time, float lux) {
        prune(time);
        if (!isValid(lux)) return;

        history.addLast(new Sample(time, lux));
        // A primeira leitura válida define o mínimo e o máximo iniciais.
        min = count == 0 ? lux : Math.min(min, lux);
        max = count == 0 ? lux : Math.max(max, lux);
        // Acumula a soma e a quantidade para calcular a média da sessão.
        sum += lux;
        count++;
    }

    void prune(long now) {
        // A janela de 60 segundos limita o gráfico. As estatísticas abrangem toda a sessão.
        while (!history.isEmpty() && now - history.getFirst().time > WINDOW_MS) {
            history.removeFirst();
        }
    }

    float min() {
        return min;
    }

    float max() {
        return max;
    }

    double average() {
        return count == 0 ? Double.NaN : sum / count;
    }
}
