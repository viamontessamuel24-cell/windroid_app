package com.winlator.core;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;

/**
 * Windroid usa el paquete com.windroid, pero los componentes externos de Winlator (Wine, Box64,
 * drivers) llevan grabada la ruta /data/data/com.winlator/... Como ambos nombres miden lo mismo
 * (12 caracteres), se reemplazan byte a byte sin alterar el tamaño ni la estructura de los archivos.
 */
public abstract class PathPatcher {
    public static final String OLD_PACKAGE = "com.winlator";
    public static final String NEW_PACKAGE = "com.windroid";
    private static final byte[] OLD = OLD_PACKAGE.getBytes(StandardCharsets.US_ASCII);
    private static final byte[] NEW = NEW_PACKAGE.getBytes(StandardCharsets.US_ASCII);
    private static final int CHUNK_SIZE = 1 << 20;

    public static String patchString(String value) {
        return value != null ? value.replace(OLD_PACKAGE, NEW_PACKAGE) : null;
    }

    private static boolean matchesAt(byte[] buffer, int index) {
        for (int i = 1; i < OLD.length; i++) {
            if (buffer[index + i] != OLD[i]) return false;
        }
        return true;
    }

    public static boolean patchFile(File file) {
        if (file == null || !file.isFile() || file.length() < OLD.length) return false;

        boolean modified = false;
        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            final long length = raf.length();
            final byte[] buffer = new byte[CHUNK_SIZE + OLD.length - 1];
            long position = 0;

            while (position < length) {
                int toRead = (int)Math.min(buffer.length, length - position);
                raf.seek(position);
                raf.readFully(buffer, 0, toRead);

                for (int i = 0; i + OLD.length <= toRead; i++) {
                    if (buffer[i] == OLD[0] && matchesAt(buffer, i)) {
                        raf.seek(position + i);
                        raf.write(NEW);
                        modified = true;
                        i += OLD.length - 1;
                    }
                }
                position += CHUNK_SIZE;
            }
        }
        catch (IOException e) {
            return modified;
        }
        return modified;
    }
}
