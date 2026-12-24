package com.nimbusclient.launcher.ui.pages;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * Makes sure a freshly-created profile's {@code mods/} folder has the Nimbus
 * Client mod itself in it, so "Play" doesn't just launch stock Fabric with no
 * client mod loaded. This only ever copies the jar in when the profile has
 * neither an enabled nor a disabled copy already - once a profile exists, the
 * Mods page (and the user's enable/disable choice there) is left alone,
 * exactly like every other mod.
 * <p>
 * The jar itself has to come from somewhere real: this looks next to the
 * launcher's own jar for a {@code bundled-mod/} folder (how the packaged
 * release ships it - see BUILD.md), and falls back to the Gradle build
 * output ({@code mod/build/libs/}) for developers running the launcher
 * straight from the project with {@code ./gradlew :launcher:run}. If neither
 * is found - e.g. the mod hasn't been built yet - this does nothing and says
 * so, rather than pretending a mod got installed that didn't.
 */
final class ModInstaller {

    private ModInstaller() {
    }

    static void ensureBundledModInstalled(Path gameDir) {
        try {
            Path modsDir = gameDir.resolve("mods");
            Files.createDirectories(modsDir);
            if (alreadyPresent(modsDir)) {
                return;
            }
            Optional<Path> source = locateBuiltModJar();
            if (source.isEmpty()) {
                return; // Nothing to install yet - the user hasn't built mod/build/libs/*.jar on this machine.
            }
            Path dest = modsDir.resolve(source.get().getFileName());
            Files.copy(source.get(), dest, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // Best-effort convenience only; the user can always install the mod jar manually from the Mods page.
        }
    }

    private static boolean alreadyPresent(Path modsDir) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir)) {
            for (Path file : stream) {
                String name = file.getFileName().toString();
                if (name.startsWith("nimbus-client") && (name.endsWith(".jar") || name.endsWith(".jar.disabled"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Optional<Path> locateBuiltModJar() {
        try {
            Path launcherJar = Path.of(ModInstaller.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path bundled = launcherJar.getParent() != null ? launcherJar.getParent().resolve("bundled-mod") : null;
            if (bundled != null && Files.isDirectory(bundled)) {
                Optional<Path> found = newestJar(bundled);
                if (found.isPresent()) {
                    return found;
                }
            }
        } catch (URISyntaxException ignored) {
            // fall through to the dev-mode search below
        }

        Path cwd = Path.of("").toAbsolutePath();
        for (Path candidateRoot = cwd; candidateRoot != null; candidateRoot = candidateRoot.getParent()) {
            Path libs = candidateRoot.resolve("mod").resolve("build").resolve("libs");
            if (Files.isDirectory(libs)) {
                Optional<Path> found = newestJar(libs);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<Path> newestJar(Path dir) {
        try (var stream = Files.list(dir)) {
            return stream
                    .filter(p -> p.getFileName().toString().endsWith(".jar"))
                    .filter(p -> !p.getFileName().toString().endsWith("-sources.jar"))
                    .max(java.util.Comparator.comparingLong(p -> p.toFile().lastModified()));
        } catch (IOException e) {
            return Optional.empty();
        }
    }
}
