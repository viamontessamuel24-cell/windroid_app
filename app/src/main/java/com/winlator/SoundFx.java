package com.winlator;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

/** Sonidos cortos para los toques dentro de Windroid (no es música, son efectos de interfaz). */
public abstract class SoundFx {
    private static SoundPool pool;
    private static int tap, back, toggleOn, toggleOff;
    private static boolean loaded = false;

    public static void init(Context context) {
        if (pool != null) return;
        Context app = context.getApplicationContext();
        AudioAttributes attrs = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();
        pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build();
        pool.setOnLoadCompleteListener((p, id, status) -> loaded = true);
        tap = pool.load(app, R.raw.windroid_sfx_tap, 1);
        back = pool.load(app, R.raw.windroid_sfx_back, 1);
        toggleOn = pool.load(app, R.raw.windroid_sfx_toggle_on, 1);
        toggleOff = pool.load(app, R.raw.windroid_sfx_toggle_off, 1);
    }

    private static void play(int soundId) {
        if (pool == null || !loaded) return;
        pool.play(soundId, 0.5f, 0.5f, 0, 0, 1f);
    }

    public static void tap() { play(tap); }
    public static void back() { play(back); }
    public static void toggleOn() { play(toggleOn); }
    public static void toggleOff() { play(toggleOff); }
}
