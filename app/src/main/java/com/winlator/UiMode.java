package com.winlator;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Tres modos de apariencia: Windroid (clásico), Ahorro energético (sin animaciones) y LiquidGlass (translúcido + animaciones). */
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

    /** Entrada escalonada con rebote suave (solo LiquidGlass). */
    public static void animateIn(View root, int... ids) {
        if (get(root.getContext()) != GLASS) return;
        float density = root.getResources().getDisplayMetrics().density;
        for (int i = 0; i < ids.length; i++) {
            View view = root.findViewById(ids[i]);
            if (view == null) continue;
            view.setAlpha(0f);
            view.setTranslationY(28f * density);
            view.animate().alpha(1f).translationY(0f).setStartDelay(i * 70L).setDuration(460)
                .setInterpolator(new OvershootInterpolator(1.1f)).start();
        }
    }
}
