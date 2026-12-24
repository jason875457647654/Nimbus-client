package com.nimbusclient.launcher.launch;

import com.nimbusclient.launcher.install.ResolvedVersion;
import com.nimbusclient.launcher.model.Account;
import com.nimbusclient.launcher.model.LauncherProfile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Builds the real `java ...` command line (classpath, natives path, auth args) and starts the game process. */
public class GameLauncher {

    public Process launch(LauncherProfile profile, Path gameDir, ResolvedVersion resolved,
                           Account account, String minecraftAccessToken, Consumer<String> onOutputLine) throws IOException {
        Files.createDirectories(gameDir);
        applyFullscreenPreference(gameDir, profile.fullscreen);

        List<String> command = new ArrayList<>();
        command.add(resolveJavaExecutable(profile.customJavaPath));
        command.add("-Xmx" + profile.ramMb + "M");
        command.add("-Xms" + Math.min(profile.ramMb, 1024) + "M");
        command.add("-Djava.library.path=" + resolved.nativesDir.toAbsolutePath());
        command.add("-Dnimbusclient.launched=true");
        if (profile.extraJvmArgs != null && !profile.extraJvmArgs.isBlank()) {
            for (String arg : profile.extraJvmArgs.trim().split("\\s+")) {
                command.add(arg);
            }
        }
        command.add("-cp");
        command.add(buildClasspath(resolved));
        command.add(resolved.mainClass);

        command.add("--username");
        command.add(account.username);
        command.add("--version");
        command.add("Nimbus-" + resolved.minecraftVersion);
        command.add("--gameDir");
        command.add(gameDir.toAbsolutePath().toString());
        command.add("--assetsDir");
        command.add(resolved.assetsDir.toAbsolutePath().toString());
        command.add("--assetIndex");
        command.add(resolved.assetIndexId);
        command.add("--uuid");
        command.add(account.minecraftUuid);
        command.add("--accessToken");
        command.add(minecraftAccessToken);
        command.add("--userType");
        command.add("msa");
        command.add("--versionType");
        command.add("Nimbus Client");
        command.add("--width");
        command.add(String.valueOf(profile.resolutionWidth));
        command.add("--height");
        command.add(String.valueOf(profile.resolutionHeight));
        // clientId/xuid are only used by Mojang for anonymous telemetry; vanilla accepts
        // any string here, so a harmless placeholder avoids relying on undocumented defaults.
        command.add("--clientId");
        command.add("nimbus-client");
        command.add("--xuid");
        command.add("0");

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(gameDir.toFile());
        builder.redirectErrorStream(true);
        Process process = builder.start();

        Thread pump = new Thread(() -> {
            try (var reader = process.inputReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    onOutputLine.accept(line);
                }
            } catch (IOException ignored) {
                // process pipe closed, normal on exit
            }
        }, "nimbus-game-output");
        pump.setDaemon(true);
        pump.start();

        return process;
    }

    private String buildClasspath(ResolvedVersion resolved) {
        return resolved.classpath.stream()
                .map(p -> p.toAbsolutePath().toString())
                .collect(Collectors.joining(File.pathSeparator));
    }

    private String resolveJavaExecutable(String customPath) {
        if (customPath != null && !customPath.isBlank()) {
            return customPath;
        }
        String javaHome = System.getProperty("java.home");
        String exe = System.getProperty("os.name", "").toLowerCase().contains("win") ? "java.exe" : "java";
        Path candidate = Path.of(javaHome, "bin", exe);
        return Files.isExecutable(candidate) ? candidate.toString() : exe;
    }

    /**
     * Vanilla doesn't take a `--fullscreen` launch argument in current versions; fullscreen is a
     * setting in options.txt. We set it there directly rather than pretending a launch flag works.
     */
    private void applyFullscreenPreference(Path gameDir, boolean fullscreen) {
        try {
            Path optionsFile = gameDir.resolve("options.txt");
            List<String> lines = Files.isRegularFile(optionsFile)
                    ? new ArrayList<>(Files.readAllLines(optionsFile))
                    : new ArrayList<>();
            boolean replaced = false;
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).startsWith("fullscreen:")) {
                    lines.set(i, "fullscreen:" + fullscreen);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                lines.add("fullscreen:" + fullscreen);
            }
            Files.write(optionsFile, lines);
        } catch (IOException e) {
            // Non-fatal: the game will just use whatever options.txt already had, or its own defaults.
        }
    }
}
