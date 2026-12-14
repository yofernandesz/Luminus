package com.example.luminus;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public final class LightMeterView extends View {
    private static final float SCALE_MAX = 100_000;
    private static final float ARC_START = 140f;
    private static final float ARC_SWEEP = 260f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arc = new RectF();
    private final float density = getResources().getDisplayMetrics().density;
    private final int blue = getContext().getColor(R.color.aurora_blue);
    private final int purple = getContext().getColor(R.color.aurora_purple);
    private final int track = getContext().getColor(R.color.track);
    private final int ticks = getContext().getColor(R.color.meter_ticks);
    private final int glow = getContext().getColor(R.color.meter_glow);
    private final ValueAnimator animator = new ValueAnimator();
    private Shader sweep;
    private Shader halo;
    private float progress;
    private float target;
    private float radius;

    public LightMeterView(Context context, AttributeSet attrs) {
        super(context, attrs);
        animator.setDuration(420);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
        });
    }

    void showLux(float lux) {
        float next = positionForLux(lux);
        if (next == target) return;

        // Usa a posição atual do arco como ponto de partida para a nova animação.
        animator.cancel();
        target = next;
        if (ValueAnimator.areAnimatorsEnabled()) {
            animator.setFloatValues(progress, target);
            animator.start();
        } else {
            snapToTarget();
        }
    }

    static float positionForLux(float lux) {
        // A escala logarítmica dá mais espaço às leituras baixas e limita o arco a 100.000 lux.
        return (float) (Math.log10(1 + Math.min(lux, SCALE_MAX) / 10d)
                / Math.log10(1 + SCALE_MAX / 10d));
    }

    void reset() {
        target = 0;
        snapToTarget();
    }

    void snapToTarget() {
        animator.cancel();
        progress = target;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        radius = Math.max(0, Math.min(w, h) / 2f - 23 * density);
        arc.set(-radius, -radius, radius, radius);
        sweep = new SweepGradient(0, 0, new int[]{blue, purple, blue},
                new float[]{0, ARC_SWEEP / 360f, 1});
        halo = new RadialGradient(0, 0, radius + 19 * density, new int[]{
                glow & 0x00ffffff, glow, glow & 0x00ffffff
        }, new float[]{.56f, .83f, 1}, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (radius <= 0) return;
        canvas.save();
        // Move a origem para o centro do medidor antes de desenhar o arco.
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.rotate(ARC_START);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(android.graphics.Color.WHITE);
        paint.setShader(halo);
        canvas.drawCircle(0, 0, radius + 19 * density, paint);
        paint.setShader(null);

        paint.setStrokeWidth(density);
        paint.setColor(ticks);
        for (int index = 0; index <= 32; index++) {
            float length = (index % 8 == 0 ? 7 : 3) * density;
            canvas.save();
            canvas.rotate(ARC_SWEEP * index / 32f);
            canvas.drawLine(radius + 9 * density, 0, radius + 9 * density + length, 0, paint);
            canvas.restore();
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(8 * density);
        paint.setColor(track);
        canvas.drawArc(arc, 0, ARC_SWEEP, false, paint);
        if (progress > 0) {
            paint.setColor(android.graphics.Color.WHITE);
            paint.setShader(sweep);
            paint.setStrokeCap(Paint.Cap.ROUND);
            float angle = progress * ARC_SWEEP;
            canvas.drawArc(arc, 0, angle, false, paint);
            paint.setShader(null);
            canvas.save();
            canvas.rotate(angle);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(purple);
            canvas.drawCircle(radius, 0, 6 * density, paint);
            paint.setColor(android.graphics.Color.WHITE);
            canvas.drawCircle(radius, 0, 2.5f * density, paint);
            canvas.restore();
        }
        canvas.restore();
    }
}
