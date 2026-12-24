package com.nimbusclient.launcher.mods;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Scans a profile's {@code mods/} folder and lets the user enable, disable,
 * install, and remove Fabric mod jars. "Disabled" mods are kept on disk with
 * a {@code .disabled} suffix rather than touched in any destructive way -
 * nothing here deletes a file the user didn't explicitly ask to remove.
 */
public class ModManager {

    private final Path modsDir;

    public ModManager(Path gameDir) {
        this.modsDir = gameDir.resolve("mods");
    }

    public List<ModInfo> scan() throws IOException {
        List<ModInfo> result = new ArrayList<>();
        Files.createDirectories(modsDir);
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir)) {
            for (Path file : stream) {
                String name = file.getFileName().toString();
                if (Files.isRegularFile(file) && (name.endsWith(".jar") || name.endsWith(".jar.disabled"))) {
                    result.add(readModInfo(file));
                }
            }
        }
        result.sort(Comparator.comparing(ModInfo::displayName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private ModInfo readModInfo(Path file) {
        ModInfo info = new ModInfo();
        info.file = file;
        info.enabled = !file.getFileName().toString().endsWith(".disabled");
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipEntry entry = zip.getEntry("fabric.mod.json");
            if (entry == null) {
                info.couldNotRead = true;
                return info;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                JsonObject json = JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                info.id = json.has("id") ? json.get("id").getAsString() : null;
                info.name = json.has("name") ? json.get("name").getAsString() : info.id;
                info.version = json.has("version") ? json.get("version").getAsString() : "?";
                info.description = json.has("description") ? json.get("description").getAsString() : "";
            }
        } catch (IOException | RuntimeException e) {
            info.couldNotRead = true;
        }
        return info;
    }

    public void setEnabled(ModInfo mod, boolean enabled) throws IOException {
        if (mod.enabled == enabled) {
            return;
        }
        Path target = enabled
                ? mod.file.resolveSibling(stripDisabledSuffix(mod.file.getFileName().toString()))
                : mod.file.resolveSibling(mod.file.getFileName().toString() + ".disabled");
        Files.move(mod.file, target, StandardCopyOption.REPLACE_EXISTING);
        mod.file = target;
        mod.enabled = enabled;
    }

    public ModInfo install(Path sourceJar) throws IOException {
        Files.createDirectories(modsDir);
        Path dest = modsDir.resolve(sourceJar.getFileName());
        Files.copy(sourceJar, dest, StandardCopyOption.REPLACE_EXISTING);
        return readModInfo(dest);
    }

    /** Permanently deletes a mod's jar. Only ever call this after the UI has confirmed with the user. */
    public void remove(ModInfo mod) throws IOException {
        Files.deleteIfExists(mod.file);
    }

    private static String stripDisabledSuffix(String fileName) {
        return fileName.endsWith(".disabled") ? fileName.substring(0, fileName.length() - ".disabled".length()) : fileName;
    }
}
