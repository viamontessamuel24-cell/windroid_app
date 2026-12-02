package com.winlator;

import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** Música de fondo: arranca en el segundo 15, fade in al empezar y fade out al apagar. */
public abstract class MusicPlayer {
    private static final int START_MS = 15000, FADE_MS = 2500;
    private static MediaPlayer player;
    private static final Handler handler = new Handler(Looper.getMainLooper());

    public static boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    public static void start(Context context) {
        if (player != null || !UiMode.animationsEnabled(context)) return;
        player = MediaPlayer.create(context.getApplicationContext(), R.raw.windroid_trap);
        if (player == null) return;
        player.setLooping(true);
        player.setVolume(0f, 0f);
        player.seekTo(START_MS);
        player.start();
        ramp(player, 0f, 0.6f, FADE_MS, null);
    }

    public static void stop() {
        if (player == null) return;
        final MediaPlayer old = player;
        player = null;
        ramp(old, 0.6f, 0f, FADE_MS, () -> {
            try { old.stop(); } catch (Exception e) {}
            old.release();
        });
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
