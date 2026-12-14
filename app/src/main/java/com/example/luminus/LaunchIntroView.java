package com.example.luminus;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.LinearInterpolator;

final class LaunchIntroView extends View {
    private static final int DURATION_MS = 1550;
    private static final float ART_SIZE = 1000f;

    private final Bitmap logo;
    private final String title;
    private final float density;
    private final float titleSize;
    private final int background;
    private final int halo;
    private final int gold;
    private final int ivory;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF artwork = new RectF(0, 0, ART_SIZE, ART_SIZE);
    private final Path frame = new Path();
    private final Path trail = new Path();
    private final PathMeasure spiral;
    private final float[] tip = new float[2];
    private final ValueAnimator animation = ValueAnimator.ofInt(0, DURATION_MS);
    private Shader backdrop;
    private int elapsed;

    LaunchIntroView(Context context) {
        super(context);
        logo = BitmapFactory.decodeResource(getResources(), R.drawable.luminus_logo);
        title = context.getString(R.string.app_name);
        density = getResources().getDisplayMetrics().density;
        titleSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 36,
                getResources().getDisplayMetrics());
        background = context.getColor(R.color.launch_background);
        halo = context.getColor(R.color.launch_halo);
        gold = context.getColor(R.color.launch_gold);
        ivory = context.getColor(R.color.launch_ivory);
        titlePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setColor(ivory);
        frame.addRoundRect(8, 7, 990, 980, 286, 286, Path.Direction.CW);
        paint.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(true);

        // Coordenadas da espiral na imagem, em uma área de 1000 por 1000.
        Path route = new Path();
        route.moveTo(445, 896);
        route.cubicTo(470, 765, 657, 736, 760, 682);
        route.cubicTo(911, 598, 801, 527, 647, 496);
        route.cubicTo(545, 474, 348, 458, 267, 423);
        route.cubicTo(160, 374, 232, 284, 392, 245);
        route.cubicTo(504, 219, 623, 225, 697, 244);
        spiral = new PathMeasure(route, false);
    }

    void prepare(Runnable onFinished) {
        animation.setDuration(DURATION_MS);
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(animator -> {
            elapsed = (int) animator.getAnimatedValue();
            setAlpha(1f - phase(1280, DURATION_MS));
            invalidate();
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animator) {
                onFinished.run();
            }
        });
    }

    void play() {
        if (!animation.isStarted()) animation.start();
    }

    void finish() {
        animation.end();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width > 0 && height > 0) {
            backdrop = new RadialGradient(width / 2f, height * 0.45f,
                    Math.max(width, height) * 0.62f, halo, background, Shader.TileMode.CLAMP);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(background);
        paint.setShader(backdrop);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setShader(null);

        float size = Math.min(224 * density, Math.min(getWidth() * 0.62f, getHeight() * 0.43f));
        float centerX = getWidth() / 2f;
        float centerY = getHeight() * 0.45f;
        float arrival = phase(0, 360);
        float sweep = phase(210, 870);

        canvas.save();
        canvas.translate(centerX - size / 2f, centerY - size / 2f);
        canvas.scale(size / ART_SIZE, size / ART_SIZE);
        canvas.rotate(-10f * (1f - arrival) + 8f * (float) Math.sin(Math.PI * sweep), 402, 681);
        float scale = 0.88f + 0.12f * arrival;
        canvas.scale(scale, scale, 500, 500);
        // Limita o desenho do logotipo e do rastro ao contorno da moldura.
        canvas.clipPath(frame);
        paint.setAlpha((int) (195 + 60 * phase(0, 190)));
        canvas.drawBitmap(logo, null, artwork, paint);
        drawTrail(canvas, sweep);
        canvas.restore();

        float reveal = phase(880, 1180);
        titlePaint.setTextSize(Math.min(titleSize, Math.min(getWidth() * 0.13f, getHeight() * 0.16f)));
        titlePaint.setAlpha((int) (255 * reveal));
        canvas.drawText(title, centerX, centerY + size / 2f + 17 * density
                - titlePaint.ascent() + (1f - reveal) * 9 * density, titlePaint);
    }

    private void drawTrail(Canvas canvas, float sweep) {
        if (elapsed <= 210 || elapsed >= 1030) return;

        float length = spiral.getLength();
        float head = length * sweep;
        float fade = 1f - phase(870, 1030);
        trail.rewind();
        // Desenha apenas o trecho da espiral atrás do ponto luminoso.
        spiral.getSegment(Math.max(0, head - length * 0.24f), head, trail, true);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(gold);
        paint.setAlpha((int) (100 * fade));
        paint.setStrokeWidth(25);
        canvas.drawPath(trail, paint);
        paint.setColor(ivory);
        paint.setAlpha((int) (230 * fade));
        paint.setStrokeWidth(6);
        canvas.drawPath(trail, paint);

        spiral.getPosTan(head, tip, null);
        paint.setStyle(Paint.Style.FILL);
        float glint = 1f + 1.8f * phase(695, 870);
        canvas.drawCircle(tip[0], tip[1], 10 * glint, paint);
    }

    private float phase(int start, int end) {
        float fraction = Math.max(0f, Math.min(1f, (float) (elapsed - start) / (end - start)));
        // Suaviza a transição no início e no fim de cada etapa.
        return fraction * fraction * (3f - 2f * fraction);
    }
}
