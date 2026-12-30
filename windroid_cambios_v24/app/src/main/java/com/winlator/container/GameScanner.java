package com.winlator.container;

import com.winlator.core.FileUtils;
import com.winlator.core.WineUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;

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
    // Utilidades que ya trae Windows/Wine por defecto: no son juegos ni programas instalados por el usuario.
    private static final String[] IGNORE_EXACT = {
        "wmplayer", "wordpad", "iexplore", "notepad", "mspaint", "write", "explorer", "taskmgr",
        "regedit", "control", "cmd", "wscript", "cscript", "mshta", "rundll32", "dxdiag", "osk",
        "charmap", "magnify", "narrator", "snippingtool", "calc", "winecfg", "wine", "start"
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
        String bare = lowerName.endsWith(".exe") ? lowerName.substring(0, lowerName.length() - 4) : lowerName;
        for (String exact : IGNORE_EXACT) if (bare.equals(exact)) return true;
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
                        if (path != null && !path.isEmpty()) paths.add(path.toLowerCase(Locale.ENGLISH).replace('\\', '/'));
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
        HashSet<String> seenPaths = new HashSet<>();
        HashSet<String> seenNames = new HashSet<>();
        ArrayList<Found> missing = new ArrayList<>();
        for (Found found : all) {
            String pathKey = found.exe.getPath().toLowerCase(Locale.ENGLISH);
            if (!seenPaths.add(pathKey)) continue;
            String nameKey = found.name.toLowerCase(Locale.ENGLISH);
            if (!seenNames.add(nameKey)) continue; // evita duplicados visuales (misma app en Program Files y (x86))

            String dosPath = WineUtils.unixToDOSPath(found.exe.getPath(), container).toLowerCase(Locale.ENGLISH).replace('\\', '/');
            if (!existing.contains(dosPath)) missing.add(found);
        }
        return missing;
    }

    /**
     * Crea el acceso directo en el Escritorio. El nombre del archivo ES el nombre que se ve en
     * Accesos (Shortcut no admite un campo "Name=" aparte), así que debe quedar limpio, sin sufijos.
     * El Exec= usa barras normales en vez de contrabarras: es justo lo que la clase Shortcut espera
     * tras quitarle el escape (unescapeDOSPath), y Wine acepta las dos igual.
     */
    public static boolean createShortcut(Container container, Found found) {
        String dosPath = WineUtils.unixToDOSPath(found.exe.getPath(), container).replace('\\', '/');
        String content = "[Desktop Entry]\nExec=wine start.exe " + dosPath + "\n";

        File desktopDir = new File(container.getUserDir(), "Desktop");
        desktopDir.mkdirs();
        String safeName = found.name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (safeName.isEmpty()) safeName = "programa";

        File file = new File(desktopDir, safeName + ".desktop");
        int n = 2;
        while (file.exists()) {
            file = new File(desktopDir, safeName + " (" + n + ").desktop");
            n++;
        }
        return FileUtils.writeString(file, content);
    }
}
