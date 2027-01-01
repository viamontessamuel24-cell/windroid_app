package com.winlator;

import android.content.Context;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.Random;

/** Música de fondo: las pistas de Windroid y la del usuario. Suena en el Inicio y se apaga al entrar a un contenedor. */
public abstract class MusicPlayer {
    private static final int START_MS = 15000, FADE_MS = 2500;
    private static final int[] RES = {
        R.raw.windroid_lobby1, R.raw.windroid_lobby2, R.raw.windroid_lobby3,
        R.raw.windroid_lobby4, R.raw.windroid_lobby5, R.raw.windroid_lobby6
    };
    private static final String[] NAMES = {"Lobby 1", "Lobby 2", "Lobby 3", "Lobby 4", "Lobby 5", "Lobby 6"};
    private static final String PREFS = "windroid_music";
    private static MediaPlayer player;
    private static int track = -1;
    private static final Handler handler = new Handler(Looper.getMainLooper());

    public static String getCustomUri(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("custom_uri", null);
    }

    public static void setCustomUri(Context context, String uri) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("custom_uri", uri).apply();
    }

    public static int count(Context context) {
        return RES.length + (getCustomUri(context) != null ? 1 : 0);
    }

    public static String name(Context context, int index) {
        return index < RES.length ? NAMES[index] : "Mi música";
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("on", true);
    }

    public static void setEnabled(Context context, boolean on) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply();
    }

    public static boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public static int getTrack() {
        return track;
    }

    public static void setTrack(int index) {
        track = index;
    }

    private static Uri uriFor(Context context, int index) {
        if (index < RES.length) return Uri.parse("android.resource://" + context.getPackageName() + "/" + RES[index]);
        return Uri.parse(getCustomUri(context));
    }

    public static void start(Context context) {
        if (player != null || !isEnabled(context) || !UiMode.animationsEnabled(context)) return;
        // La primera vez que suena en esta sesión, elige una pista al azar (nunca siempre la misma al abrir la app).
        if (track < 0) track = new Random().nextInt(count(context));

        Context app = context.getApplicationContext();
        try {
            player = MediaPlayer.create(app, uriFor(app, track));
        }
        catch (Exception e) {
            player = null;
        }
        if (player == null) return;
        player.setLooping(false);
        player.setVolume(0f, 0f);
        if (player.getDuration() > START_MS + 5000) player.seekTo(START_MS);
        player.start();
        ramp(player, 0f, 0.6f, FADE_MS, null);
        final Context appContext = app;
        player.setOnCompletionListener((mp) -> {
            if (player != mp) return;
            player = null;
            mp.release();
            track = (track + 1) % count(appContext);
            start(appContext);
        });
    }

    /** Apaga con fade out. */
    public static void stop() {
        if (player == null) return;
        final MediaPlayer old = player;
        player = null;
        ramp(old, 0.6f, 0f, FADE_MS, () -> release(old));
    }

    /** Apaga al instante (al entrar a un contenedor o acceso directo). */
    public static void stopNow() {
        if (player == null) return;
        MediaPlayer old = player;
        player = null;
        release(old);
    }

    private static void release(MediaPlayer old) {
        try { old.stop(); } catch (Exception e) {}
        old.release();
    }

    /** Cambia de pista con crossfade si estaba sonando. */
    public static void nextTrack(Context context) {
        boolean wasPlaying = isPlaying();
        track = (track + 1) % count(context);
        if (wasPlaying) {
            stop();
            start(context);
        }
    }

    private static void ramp(final MediaPlayer target, final float from, final float to, final int ms, final Runnable done) {
        final long t0 = SystemClock.uptimeMillis();
        handler.post(new Runnable() {
            @Override
            public void run() {
                float k = Math.min(1f, (SystemClock.uptimeMillis() - t0) / (float)ms);
                float v = from + (to - from) * k;
                try { target.setVolume(v, v); } catch (Exception e) { return; }
                if (k < 1f) handler.postDelayed(this, 30);
                else if (done != null) done.run();
            }
        });
    }
}
