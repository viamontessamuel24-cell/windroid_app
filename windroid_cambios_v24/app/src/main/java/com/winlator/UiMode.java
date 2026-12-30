package com.winlator;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Apariencia: Windroid (clásico), Ahorro energético (negro y blanco, sin efectos) y LiquidGlass (efectos gamer). */
public abstract class UiMode {
    public static final int WINDROID = 0, ECO = 1, GLASS = 2;
    private static final String PREFS = "windroid_ui";
    private static final String KEY = "ui_mode";

    public static int get(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY, WINDROID);
    }

    public static void set(Context context, int mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, mode).apply();
    }

    public static void applyTheme(Activity activity) {
        int mode = get(activity);
        activity.setTheme(mode == ECO ? R.style.WindroidEco : (mode == GLASS ? R.style.WindroidGlass : R.style.AppThemeDark));
    }

    public static boolean animationsEnabled(Context context) {
        return get(context) != ECO;
    }

    /** Ahorro: fondo neutro en vez de degradados de color. */
    public static void applyEco(View root, int... ids) {
        for (int id : ids) {
            View view = root.findViewById(id);
            if (view != null) view.setBackgroundResource(R.drawable.windroid_panel_bg);
        }
    }

    /** Efectos de LiquidGlass: entrada con rebote, brillo que cruza la tarjeta y rebote al pulsar. */
    public static void decorate(View root, int... ids) {
        if (get(root.getContext()) != GLASS) return;
        float density = root.getResources().getDisplayMetrics().density;
        for (int i = 0; i < ids.length; i++) {
            final View view = root.findViewById(ids[i]);
            if (view == null) continue;
            view.setBackgroundResource(R.drawable.windroid_glass_card);
            view.setAlpha(0f);
            view.setTranslationY(28f * density);
            view.animate().alpha(1f).translationY(0f).setStartDelay(i * 70L).setDuration(460)
                .setInterpolator(new OvershootInterpolator(1.1f)).start();
            view.setOnTouchListener((v, e) -> {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90).start();
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.animate().scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(new OvershootInterpolator(2.2f)).start();
                        break;
                }
                return false;
            });
            if (ids[i] == R.id.CardCreate) view.post(() -> view.getOverlay().add(new Shimmer(view.getWidth(), view.getHeight())));
        }
    }

    /** Brillo diagonal que cruza la tarjeta cada pocos segundos. */
    private static class Shimmer extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float progress = 0f;
        private final int width;

        Shimmer(int width, int height) {
            this.width = Math.max(1, width);
            setBounds(0, 0, width, height);
            paint.setShader(new LinearGradient(0, 0, this.width * 0.5f, 0,
                new int[]{Color.TRANSPARENT, 0x40FFFFFF, Color.TRANSPARENT}, null, Shader.TileMode.CLAMP));
            ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(2200);
            animator.setStartDelay(1400);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setRepeatMode(ValueAnimator.RESTART);
            animator.addUpdateListener((a) -> {
                progress = (float)a.getAnimatedValue();
                invalidateSelf();
            });
            animator.start();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            canvas.save();
            canvas.translate(b.left + (progress * 2f - 0.5f) * width, b.top);
            canvas.drawRect(0, 0, width * 0.5f, b.height(), paint);
            canvas.restore();
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(android.graphics.ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
