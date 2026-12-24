package com.nimbusclient.mod.module.qol;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Doesn't reimplement screenshot capture (vanilla's F2 already does that
 * reliably) - instead organizes the existing {@code screenshots/} folder
 * into dated subfolders as new files appear, and adds a keybind to jump
 * straight to that folder in the OS file browser.
 */
public class ScreenshotManagementModule extends Module {

    private final Setting<Boolean> organizeByDate = register(Setting.bool("Organize By Date", "Move new screenshots into YYYY-MM-DD subfolders", true));

    public ScreenshotManagementModule() {
        super("Screenshot Management", "Automatically organizes screenshots into dated folders", Category.QOL);
        registerToggleKeybind("key.nimbusclient.open_screenshots_folder");
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (isEnabled() && organizeByDate.get() && mc.player != null) {
                organizeNewScreenshots();
            }
        });
    }

    @Override
    public void tickKeybind() {
        if (keyBinding() != null && keyBinding().wasPressed()) {
            openScreenshotsFolder();
        }
    }

    private Path screenshotsDir() {
        return client.runDirectory.toPath().resolve("screenshots");
    }

    private void organizeNewScreenshots() {
        Path dir = screenshotsDir();
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.png")) {
            for (Path file : stream) {
                String dateFolder = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
                // Heuristic: vanilla screenshot filenames start with the date already
                // (yyyy-MM-dd_HH.mm.ss.png); use that instead of "now" when present so
                // screenshots get filed under the day they were actually taken.
                String name = file.getFileName().toString();
                if (name.length() >= 10 && name.charAt(4) == '-' && name.charAt(7) == '-') {
                    dateFolder = name.substring(0, 10);
                }
                Path targetDir = dir.resolve(dateFolder);
                Files.createDirectories(targetDir);
                Files.move(file, targetDir.resolve(file.getFileName()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // Best-effort housekeeping; never worth interrupting gameplay over.
        }
    }

    private void openScreenshotsFolder() {
        try {
            Path dir = screenshotsDir();
            Files.createDirectories(dir);
            net.minecraft.util.Util.getOperatingSystem().open(dir.toFile());
        } catch (IOException ignored) {
            // No-op: worst case the keybind does nothing, which is safe.
        }
    }
}
