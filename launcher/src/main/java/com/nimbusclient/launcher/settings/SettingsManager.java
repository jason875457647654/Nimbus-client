package com.nimbusclient.launcher.settings;

import com.nimbusclient.common.util.JsonIO;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class SettingsManager {

    private static final SettingsManager INSTANCE = new SettingsManager();

    private final Path launcherDir;
    private LauncherSettings settings;

    private SettingsManager() {
        this.launcherDir = resolveLauncherDir();
        try {
            Files.createDirectories(launcherDir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create launcher directory " + launcherDir, e);
        }
        this.settings = JsonIO.readOrDefault(settingsPath(), LauncherSettings.class, new LauncherSettings());
    }

    public static SettingsManager get() {
        return INSTANCE;
    }

    private static Path resolveLauncherDir() {
        String os = System.getProperty("os.name", "").toLowerCase();
        String home = System.getProperty("user.home");
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return Paths.get(appData != null ? appData : home, "NimbusClient");
        } else if (os.contains("mac")) {
            return Paths.get(home, "Library", "Application Support", "NimbusClient");
        } else {
            return Paths.get(home, ".nimbusclient");
        }
    }

    public Path launcherDir() {
        return launcherDir;
    }

    public Path instancesDir() {
        return launcherDir.resolve("instances");
    }

    public Path metaDir() {
        return launcherDir.resolve("meta"); // shared version manifests/libraries/assets cache
    }

    private Path settingsPath() {
        return launcherDir.resolve("launcher-settings.json");
    }

    public LauncherSettings settings() {
        return settings;
    }

    public void save() {
        try {
            JsonIO.write(settingsPath(), settings);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save launcher settings", e);
        }
    }
}
