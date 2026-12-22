package com.winlator.container;

import com.winlator.core.FileUtils;
import com.winlator.core.WineUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;

/**
 * Busca .exe en las carpetas donde suelen quedar los juegos y programas instalados, y los compara
 * con los accesos directos que ya existen (el Escritorio del contenedor), para ofrecer crear
 * los que falten en un solo paso, sin tener que ir a buscarlos uno por uno.
 */
public abstract class GameScanner {
    private static final String[] SCAN_DIRS = {
        "Program Files", "Program Files (x86)",
        "ProgramData/Microsoft/Windows/Start Menu/Programs",
        "users/xuser/AppData/Roaming/Microsoft/Windows/Start Menu/Programs"
    };
    private static final String[] IGNORE_WORDS = {
        "unins", "setup", "install", "vcredist", "dxsetup", "redist", "crash", "update", "helper", "vc_redist"
    };

    public static class Found {
        public final File exe;
        public final String name;

        public Found(File exe, String name) {
            this.exe = exe;
            this.name = name;
        }
    }

    private static boolean shouldIgnore(String lowerName) {
        for (String word : IGNORE_WORDS) if (lowerName.contains(word)) return true;
        return false;
    }

    private static void scanDir(File dir, int depth, ArrayList<Found> result) {
        if (dir == null || !dir.isDirectory() || depth > 3) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.isDirectory()) {
                scanDir(file, depth + 1, result);
            }
            else {
                String lower = file.getName().toLowerCase(Locale.ENGLISH);
                if (lower.endsWith(".exe") && !shouldIgnore(lower)) {
                    result.add(new Found(file, FileUtils.getBasename(file.getPath())));
                }
            }
        }
    }

    private static HashSet<String> existingDosPaths(Container container) {
        HashSet<String> paths = new HashSet<>();
        File[] files = new File(container.getUserDir(), "Desktop").listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.getName().endsWith(".desktop")) {
                    try {
                        String path = new Shortcut(container, file).path;
                        if (path != null && !path.isEmpty()) paths.add(path.toLowerCase(Locale.ENGLISH));
                    }
                    catch (Exception e) {}
                }
            }
        }
        return paths;
    }

    /** Juegos/programas con .exe que todavía no tienen un acceso directo creado. */
    public static ArrayList<Found> scanMissing(Container container) {
        ArrayList<Found> all = new ArrayList<>();
        File root = container.getRootDir();
        for (String rel : SCAN_DIRS) scanDir(new File(root, ".wine/drive_c/" + rel), 0, all);

        HashSet<String> existing = existingDosPaths(container);
        HashSet<String> seen = new HashSet<>();
        ArrayList<Found> missing = new ArrayList<>();
        for (Found found : all) {
            String key = found.exe.getPath().toLowerCase(Locale.ENGLISH);
            if (!seen.add(key)) continue;
            String dosPath = WineUtils.unixToDOSPath(found.exe.getPath(), container).toLowerCase(Locale.ENGLISH);
            if (!existing.contains(dosPath)) missing.add(found);
        }
        return missing;
    }

    /** Crea el acceso directo en el Escritorio, con el mismo formato .desktop que usa Winlator. */
    public static boolean createShortcut(Container container, Found found) {
        String dosPath = WineUtils.unixToDOSPath(found.exe.getPath(), container);
        String content = "[Desktop Entry]\n"
            + "Exec=wine start.exe /unix \"" + found.exe.getPath() + "\"\n";
        File desktopDir = new File(container.getUserDir(), "Desktop");
        desktopDir.mkdirs();
        String safeName = found.name.replaceAll("[\\/:*?\"<>|]", "_");
        File file = new File(desktopDir, safeName + "-" + UUID.randomUUID().toString().substring(0, 6) + ".desktop");
        return FileUtils.writeString(file, content);
    }
}
