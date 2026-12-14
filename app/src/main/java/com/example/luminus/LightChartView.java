package com.example.luminus;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayDeque;

public final class LightChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final Path area = new Path();
    private final float density = getResources().getDisplayMetrics().density;
    private final int blue = getContext().getColor(R.color.aurora_blue);
    private final int purple = getContext().getColor(R.color.aurora_purple);
    private final int grid = getContext().getColor(R.color.track);
    private ArrayDeque<LightSession.Sample> history;
    private Shader gradient;
    private Shader areaGradient;
    private long now;
    private double scale = 100;

    public LightChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    double update(ArrayDeque<LightSession.Sample> samples, long time) {
        history = samples;
        now = time;
        double peak = 0;
        for (LightSession.Sample sample : samples) {
            peak = Math.max(peak, sample.lux);
        }
        // Round up to 1, 2, 5 or 10 times a power of ten.
        double magnitude = Math.pow(10, Math.floor(Math.log10(Math.max(100, peak))));
        double normalized = peak / magnitude;
        scale = magnitude * (normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10);
        invalidate();
        return scale;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        gradient = new LinearGradient(0, 0, Math.max(1, w), 0, purple, blue, Shader.TileMode.CLAMP);
        areaGradient = new LinearGradient(0, 0, 0, Math.max(1, h),
                (purple & 0x00ffffff) | 0x42000000, purple & 0x00ffffff, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float inset = 4 * density;
        float width = getWidth() - 2 * inset;
        float height = getHeight() - 2 * inset;
        if (width <= 0 || height <= 0) return;

        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeWidth(density);
        paint.setColor(grid);
        for (int index = 0; index <= 2; index++) {
            float y = inset + height * index / 2f;
            canvas.drawLine(inset, y, inset + width, y, paint);
        }
        if (history == null || history.isEmpty()) return;

        line.reset();
        area.reset();
        float baseline = inset + height;
        paint.setColor(android.graphics.Color.WHITE);
        paint.setShader(gradient);
        LightSession.Sample previous = null;
        float previousX = 0;
        float previousY = 0;
        for (LightSession.Sample sample : history) {
            // Posiciona as amostras recentes à direita e as leituras mais altas acima.
            float x = inset + width * (1f - (now - sample.time) / (float) LightSession.WINDOW_MS);
            float y = inset + height * (1f - (float) (sample.lux / scale));
            // Inicia um novo trecho quando há uma lacuna superior a 1,5 segundo entre amostras.
            if (previous == null || sample.time - previous.time > 1500) {
                if (previous != null) {
                    area.lineTo(previousX, baseline);
                    area.close();
                }
                area.moveTo(x, baseline);
                area.lineTo(x, y);
                line.moveTo(x, y);
                canvas.drawCircle(x, y, 2 * density, paint);
            } else {
                // Usa o ponto médio no eixo horizontal para suavizar a curva entre as amostras.
                float middle = (previousX + x) / 2f;
                line.cubicTo(middle, previousY, middle, y, x, y);
                area.cubicTo(middle, previousY, middle, y, x, y);
            }
            previous = sample;
            previousX = x;
            previousY = y;
        }
        area.lineTo(previousX, baseline);
        area.close();
        paint.setShader(areaGradient);
        canvas.drawPath(area, paint);
        paint.setShader(gradient);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        canvas.drawPath(line, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(previousX, previousY, 3 * density, paint);
        paint.setShader(null);
    }
}
