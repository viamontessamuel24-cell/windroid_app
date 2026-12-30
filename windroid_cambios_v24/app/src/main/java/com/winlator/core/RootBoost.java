package com.winlator.core;

import android.content.Context;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.InputStreamReader;

/** Modo root (solo si el teléfono está rooteado y el usuario lo activa): sube la prioridad de los procesos de Wine y los fija a los núcleos más rápidos. */
public abstract class RootBoost {
    private static final String PREFS = "windroid_root";
    private static Boolean rooted = null;

    public static boolean isRooted() {
        if (rooted == null) {
            rooted = false;
            try {
                Process process = Runtime.getRuntime().exec(new String[]{"su", "-c", "id -u"});
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line = reader.readLine();
                process.waitFor();
                rooted = line != null && line.trim().equals("0");
            }
            catch (Exception e) {
                rooted = false;
            }
        }
        return rooted;
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("on", false);
    }

    public static void setEnabled(Context context, boolean on) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("on", on).apply();
    }

    /** Máscara de CPU con los núcleos de mayor frecuencia (los "grandes" del SoC). */
    public static String bigCoreMask() {
        int cores = Runtime.getRuntime().availableProcessors();
        long[] maxFreq = new long[cores];
        long top = 0;
        for (int i = 0; i < cores; i++) {
            maxFreq[i] = readLong(new File("/sys/devices/system/cpu/cpu" + i + "/cpufreq/cpuinfo_max_freq"));
            top = Math.max(top, maxFreq[i]);
        }
        long mask = 0;
        for (int i = 0; i < cores && top > 0; i++) {
            if (maxFreq[i] >= top * 0.75) mask |= 1L << i;
        }
        return Long.toHexString(mask == 0 ? (1L << cores) - 1 : mask);
    }

    private static long readLong(File file) {
        try (BufferedReader reader = new BufferedReader(new java.io.FileReader(file))) {
            return Long.parseLong(reader.readLine().trim());
        }
        catch (Exception e) {
            return 0;
        }
    }

    /** Aplica prioridad alta y núcleos grandes a los procesos de Wine. Llamar desde un hilo de fondo. */
    public static void apply() {
        String mask = bigCoreMask();
        String script = "for p in $(ps -A | grep -iE 'wine|box64' | awk '{print $2}'); do "
            + "renice -n -10 -p $p 2>/dev/null; taskset -p " + mask + " $p 2>/dev/null; done";
        try {
            Process process = Runtime.getRuntime().exec("su");
            try (DataOutputStream out = new DataOutputStream(process.getOutputStream())) {
                out.writeBytes(script + "\nexit\n");
                out.flush();
            }
            process.waitFor();
        }
        catch (Exception e) {}
    }
}
