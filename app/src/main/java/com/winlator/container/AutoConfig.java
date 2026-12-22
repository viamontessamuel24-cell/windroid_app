package com.winlator.container;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.winlator.R;
import com.winlator.box64.Box64Preset;
import com.winlator.core.WineUtils;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Autoconfiguración de juegos: analiza el .exe (tabla de importaciones del PE y carpeta del juego)
 * para elegir DXVK / VKD3D / etc. y, si el juego se cierra al arrancar, prueba la siguiente combinación.
 * En Snapdragon el driver gráfico siempre es Turnip.
 */
public abstract class AutoConfig {
    public static final long SUCCESS_MS = 25000;

    public static class Profile {
        public final String dxwrapper;
        public final String preset;
        public final String extraArgs;
        public final boolean virgl;

        public Profile(String dxwrapper, String preset, String extraArgs, boolean virgl) {
            this.dxwrapper = dxwrapper;
            this.preset = preset;
            this.extraArgs = extraArgs;
            this.virgl = virgl;
        }
    }

    private static class Analysis {
        boolean d3d12, d3d11, d3d10, d3d9, d3d8, d3d7, ddraw, opengl, unity, unreal, source;
    }

    public static boolean isSnapdragon() {
        String hardware = Build.HARDWARE != null ? Build.HARDWARE.toLowerCase(Locale.ENGLISH) : "";
        if (hardware.contains("qcom")) return true;
        if (Build.VERSION.SDK_INT >= 31) {
            String manufacturer = Build.SOC_MANUFACTURER != null ? Build.SOC_MANUFACTURER.toLowerCase(Locale.ENGLISH) : "";
            return manufacturer.equals("qti") || manufacturer.contains("qualcomm");
        }
        return false;
    }

    private static long rvaToOffset(long rva, long[][] sections) {
        for (long[] section : sections) {
            long size = Math.max(section[1], section[3]);
            if (rva >= section[0] && rva < section[0] + size) return rva - section[0] + section[2];
        }
        return -1;
    }

    private static int readInt(RandomAccessFile raf) throws java.io.IOException {
        return Integer.reverseBytes(raf.readInt());
    }

    private static int readShort(RandomAccessFile raf) throws java.io.IOException {
        return Short.reverseBytes(raf.readShort()) & 0xFFFF;
    }

    private static void collectImports(File file, Analysis analysis) {
        if (file == null || !file.isFile() || file.length() < 0x200) return;
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            raf.seek(0x3C);
            int peOffset = readInt(raf);
            if (peOffset <= 0 || peOffset > raf.length() - 256) return;

            raf.seek(peOffset);
            if (raf.readInt() != 0x50450000) return;
            readShort(raf);
            int sectionCount = readShort(raf);
            raf.skipBytes(12);
            int optionalSize = readShort(raf);
            raf.skipBytes(2);

            long optionalStart = raf.getFilePointer();
            boolean pe32plus = readShort(raf) == 0x20B;
            raf.seek(optionalStart + (pe32plus ? 112 : 96) + 8);
            long importRva = readInt(raf) & 0xFFFFFFFFL;
            if (importRva == 0 || sectionCount <= 0 || sectionCount > 96) return;

            long[][] sections = new long[sectionCount][4];
            long sectionStart = optionalStart + optionalSize;
            for (int i = 0; i < sectionCount; i++) {
                raf.seek(sectionStart + i * 40L + 8);
                sections[i][1] = readInt(raf) & 0xFFFFFFFFL;
                sections[i][0] = readInt(raf) & 0xFFFFFFFFL;
                sections[i][3] = readInt(raf) & 0xFFFFFFFFL;
                sections[i][2] = readInt(raf) & 0xFFFFFFFFL;
            }

            long importOffset = rvaToOffset(importRva, sections);
            if (importOffset < 0) return;

            for (int i = 0; i < 256; i++) {
                raf.seek(importOffset + i * 20L + 12);
                long nameRva = readInt(raf) & 0xFFFFFFFFL;
                if (nameRva == 0) break;

                long nameOffset = rvaToOffset(nameRva, sections);
                if (nameOffset < 0) continue;
                raf.seek(nameOffset);
                StringBuilder name = new StringBuilder();
                for (int c = 0; c < 64; c++) {
                    int b = raf.read();
                    if (b <= 0) break;
                    name.append((char)b);
                }
                classifyDll(name.toString().toLowerCase(Locale.ENGLISH), analysis);
            }
        }
        catch (Exception e) {}
    }

    private static void classifyDll(String name, Analysis analysis) {
        if (name.startsWith("d3d12")) analysis.d3d12 = true;
        else if (name.startsWith("d3d11") || name.startsWith("d3dx11")) analysis.d3d11 = true;
        else if (name.startsWith("d3d10") || name.startsWith("d3dx10")) analysis.d3d10 = true;
        else if (name.startsWith("d3d9") || name.startsWith("d3dx9")) analysis.d3d9 = true;
        else if (name.startsWith("d3d8")) analysis.d3d8 = true;
        else if (name.startsWith("d3dim")) analysis.d3d7 = true;
        else if (name.startsWith("ddraw")) analysis.ddraw = true;
        else if (name.startsWith("opengl32")) analysis.opengl = true;
    }

    private static Analysis analyze(File exe) {
        Analysis analysis = new Analysis();
        collectImports(exe, analysis);

        File dir = exe != null ? exe.getParentFile() : null;
        if (dir != null && dir.isDirectory()) {
            String[] names = dir.list();
            if (names != null) {
                int scanned = 0;
                for (String name : names) {
                    String lower = name.toLowerCase(Locale.ENGLISH);
                    if (lower.equals("unityplayer.dll")) analysis.unity = true;
                    if (lower.endsWith("_data") && new File(dir, name+"/Managed").isDirectory()) analysis.unity = true;
                    if (lower.equals("engine.dll") || new File(dir, "Engine").isDirectory()) analysis.unreal = true;
                    if (lower.startsWith("engine") && lower.endsWith(".dll") && dir.getName().equalsIgnoreCase("bin")) analysis.unreal = true;
                    if (lower.contains("hl2") || lower.equals("server.dll") && new File(dir, "../hl2.exe").exists()) analysis.source = true;
                    if (lower.endsWith(".dll") && scanned < 30) {
                        collectImports(new File(dir, name), analysis);
                        scanned++;
                    }
                }
            }
        }
        return analysis;
    }

    private static String pickWrapper(Analysis a) {
        if (a.d3d12) return DXWrappers.VKD3D;
        if (a.d3d11 || a.d3d10 || a.d3d9 || a.d3d8) return DXWrappers.DXVK;
        if (a.d3d7) return DXWrappers.D7VK;
        if (a.ddraw) return DXWrappers.CNC_DDRAW;
        return DXWrappers.DXVK;
    }

    private static LaunchArgsCatalog.Engine detectEngine(Analysis a) {
        if (a.unity) return LaunchArgsCatalog.Engine.UNITY;
        if (a.unreal) return LaunchArgsCatalog.Engine.UNREAL;
        if (a.source) return LaunchArgsCatalog.Engine.SOURCE;
        return LaunchArgsCatalog.Engine.GENERIC;
    }

    public static List<Profile> buildLadder(Container container, Shortcut shortcut) {
        Analysis analysis = new Analysis();
        if (!shortcut.isLinkPath()) {
            try {
                analysis = analyze(new File(WineUtils.dosToUnixPath(shortcut.path, container)));
            }
            catch (Exception e) {}
        }

        String dx = pickWrapper(analysis);
        String alt = dx.equals(DXWrappers.DXVK) ? DXWrappers.WINED3D : (dx.equals(DXWrappers.VKD3D) ? DXWrappers.DXVK : (dx.equals(DXWrappers.CNC_DDRAW) ? DXWrappers.WINED3D : DXWrappers.DXVK));
        LaunchArgsCatalog.Engine engine = detectEngine(analysis);
        String unityArgs = engine == LaunchArgsCatalog.Engine.UNITY ? "-force-gfx-direct"
            : engine == LaunchArgsCatalog.Engine.SOURCE ? "-novid"
            : "";

        List<Profile> ladder = new ArrayList<>();
        ladder.add(new Profile(dx, Box64Preset.PERFORMANCE, "", false));
        ladder.add(new Profile(dx, Box64Preset.STABILITY, unityArgs, false));
        ladder.add(new Profile(alt, Box64Preset.PERFORMANCE, "", false));
        ladder.add(new Profile(alt, Box64Preset.STABILITY, unityArgs, false));
        ladder.add(new Profile(DXWrappers.DXVK, Box64Preset.CONSERVATIVE, unityArgs, !isSnapdragon()));
        return ladder;
    }

    private static void apply(Shortcut shortcut, Profile profile) {
        String vulkan = isSnapdragon() ? GraphicsDrivers.TURNIP : GraphicsDrivers.DEFAULT_VULKAN_DRIVER;
        String opengl = isSnapdragon() ? GraphicsDrivers.ZINK : (profile.virgl ? GraphicsDrivers.VIRGL : GraphicsDrivers.DEFAULT_OPENGL_DRIVER);
        shortcut.putExtra("graphicsDriver", vulkan+","+opengl);
        shortcut.putExtra("dxwrapper", profile.dxwrapper);
        shortcut.putExtra("box64Preset", profile.preset);

        if (!profile.extraArgs.isEmpty()) {
            String execArgs = shortcut.getExtra("execArgs");
            if (!execArgs.contains(profile.extraArgs)) shortcut.putExtra("execArgs", (execArgs+" "+profile.extraArgs).trim());
        }
        shortcut.saveData();
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        }
        catch (Exception e) {
            return fallback;
        }
    }

    /** Devuelve true si la autoconfiguración está activa en esta sesión (y ya dejó aplicados los ajustes). */
    public static boolean prepare(Context context, Container container, Shortcut shortcut) {
        if (shortcut.getExtra("autoconfig_ok").equals("1") || shortcut.getExtra("autoconfig").equals("0")) return false;

        if (shortcut.getExtra("autoconfig").isEmpty()) {
            // Accesos ya configurados a mano: no se tocan
            if (!shortcut.getExtra("graphicsDriver").isEmpty() || !shortcut.getExtra("dxwrapper").isEmpty() || !shortcut.getExtra("box64Preset").isEmpty()) {
                shortcut.putExtra("autoconfig", "0");
                shortcut.saveData();
                return false;
            }
            shortcut.putExtra("autoconfig", "1");
        }

        List<Profile> ladder = buildLadder(container, shortcut);
        int attempt = parseInt(shortcut.getExtra("autoconfig_attempt", "0"), 0);
        if (attempt >= ladder.size()) {
            shortcut.putExtra("autoconfig", "0");
            shortcut.saveData();
            return false;
        }

        shortcut.putExtra("autoconfig_total", String.valueOf(ladder.size()));
        apply(shortcut, ladder.get(attempt));
        return true;
    }

    private static void toast(final Context context, final String message) {
        new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_LONG).show());
    }

    /** El juego se cerró. Devuelve true si hay que reintentar con la siguiente combinación. */
    public static boolean onGameExited(Context context, Shortcut shortcut, long elapsedMs) {
        if (elapsedMs >= SUCCESS_MS) return false;

        int total = parseInt(shortcut.getExtra("autoconfig_total", "0"), 0);
        int attempt = parseInt(shortcut.getExtra("autoconfig_attempt", "0"), 0) + 1;
        shortcut.putExtra("autoconfig_attempt", String.valueOf(attempt));
        if (attempt >= total) {
            shortcut.putExtra("autoconfig", "0");
            shortcut.saveData();
            return false;
        }

        shortcut.saveData();
        toast(context, String.format(Locale.getDefault(), context.getString(R.string.autoconfig_retry), attempt + 1, total));
        return true;
    }

    public static void markSuccess(Context context, Shortcut shortcut) {
        shortcut.putExtra("autoconfig_ok", "1");
        shortcut.saveData();
        toast(context, context.getString(R.string.autoconfig_ok));
    }
}
