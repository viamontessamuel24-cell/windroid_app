package com.winlator.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** Onda animada que flota unos 5 segundos cuando empieza la música y luego se desvanece. */
public class WaveView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private ValueAnimator animator;
    private final Runnable hide = () -> animate().alpha(0f).setDuration(600).withEndAction(this::stopAnimation).start();

    public WaveView(Context context) { super(context); init(); }
    public WaveView(Context context, AttributeSet attrs) { super(context, attrs); init(); }

    private void init() {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4f * getResources().getDisplayMetrics().density);
        setAlpha(0f);
        setVisibility(GONE);
    }

    public void showFor5Seconds() {
        removeCallbacks(hide);
        setVisibility(VISIBLE);
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, (float)(Math.PI * 2));
            animator.setDuration(1400);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(null);
            animator.addUpdateListener((a) -> invalidate());
            animator.start();
        }
        animate().alpha(1f).setDuration(400).start();
        postDelayed(hide, 5000);
    }

    /** Onda continua mientras suena la música. */
    public void setContinuous(boolean on) {
        removeCallbacks(hide);
        if (on) {
            setVisibility(VISIBLE);
            setAlpha(1f);
            if (animator == null) {
                animator = ValueAnimator.ofFloat(0f, (float)(Math.PI * 2));
                animator.setDuration(1400);
                animator.setRepeatCount(ValueAnimator.INFINITE);
                animator.setInterpolator(null);
                animator.addUpdateListener((a) -> invalidate());
                animator.start();
            }
        }
        else stopAnimation();
    }

    private void stopAnimation() {
        if (animator != null) { animator.cancel(); animator = null; }
        setVisibility(GONE);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        paint.setShader(new LinearGradient(0, 0, w, 0, new int[]{Color.parseColor("#7C3AED"), Color.parseColor("#F472B6"), Color.parseColor("#C084FC")}, null, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float phase = animator != null ? (float)animator.getAnimatedValue() : 0f;
        float w = getWidth(), h = getHeight(), mid = h / 2f;
        float amp = h * 0.35f;
        path.reset();
        for (int x = 0; x <= (int)w; x += 4) {
            float y = mid + (float)Math.sin(x / w * Math.PI * 4 + phase) * amp * (0.6f + 0.4f * (float)Math.sin(x / w * Math.PI * 2 - phase));
            if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        canvas.drawPath(path, paint);
    }
}
