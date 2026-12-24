package com.nimbusclient.common.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Small helper around Gson for reading/writing config-style JSON files
 * safely (write-to-temp-then-atomic-move, so a crash mid-write never
 * corrupts an existing config file).
 */
public final class JsonIO {

    public static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .serializeNulls()
            .create();

    private JsonIO() {
    }

    public static <T> T read(Path path, Class<T> type) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            T value = GSON.fromJson(reader, type);
            if (value == null) {
                throw new IOException("File " + path + " parsed to null (empty or literal 'null')");
            }
            return value;
        }
    }

    public static <T> T readOrDefault(Path path, Class<T> type, T fallback) {
        if (!Files.isRegularFile(path)) {
            return fallback;
        }
        try {
            return read(path, type);
        } catch (Exception e) {
            return fallback;
        }
    }

    public static void write(Path path, Object value) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = parent == null
                ? Path.of(path.getFileName() + ".tmp")
                : parent.resolve(path.getFileName() + ".tmp");

        try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            GSON.toJson(value, writer);
        }

        try {
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.FileSystemException unsupportedAtomicMove) {
            // Some filesystems (notably certain network shares) don't support
            // atomic moves across the rename boundary - fall back to a plain
            // replace rather than failing the whole write.
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
