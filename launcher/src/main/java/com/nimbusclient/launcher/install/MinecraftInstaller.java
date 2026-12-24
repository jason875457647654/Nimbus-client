package com.nimbusclient.launcher.install;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nimbusclient.launcher.settings.SettingsManager;
import com.nimbusclient.launcher.util.Downloads;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Downloads and resolves vanilla Minecraft: the version manifest, the
 * version's own JSON, its client jar, its libraries (native and plain), and
 * its asset index + objects. This mirrors what the official launcher does,
 * using the same public Mojang endpoints every third-party launcher uses.
 * <p>
 * Known simplification: this only understands the modern "arguments" version
 * JSON format (every release since well before 1.21), not the pre-2018
 * "minecraftArguments" string format - fine for anything Fabric 1.21.x
 * targets, not fine for ancient versions, which this launcher doesn't offer.
 */
public class MinecraftInstaller {

    private static final String VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

    private final Path metaDir = SettingsManager.get().metaDir();
    private final Path librariesDir = metaDir.resolve("libraries");
    private final Path versionsDir = metaDir.resolve("versions");
    private final Path assetsDir = metaDir.resolve("assets");

    public interface ProgressListener {
        void onStep(String description);
    }

    /** Fetches and caches the version manifest, returning the version detail JSON for {@code minecraftVersion}. */
    public JsonObject fetchVersionDetail(String minecraftVersion) throws IOException {
        String manifestJson = Downloads.get(VERSION_MANIFEST_URL);
        JsonObject manifest = JsonParser.parseString(manifestJson).getAsJsonObject();
        String versionUrl = null;
        for (JsonElement el : manifest.getAsJsonArray("versions")) {
            JsonObject v = el.getAsJsonObject();
            if (v.get("id").getAsString().equals(minecraftVersion)) {
                versionUrl = v.get("url").getAsString();
                break;
            }
        }
        if (versionUrl == null) {
            throw new IOException("Minecraft version " + minecraftVersion + " was not found in Mojang's version manifest. "
                    + "It may be mistyped, or it may have been an old snapshot that's since been removed.");
        }
        Path cached = versionsDir.resolve(minecraftVersion).resolve(minecraftVersion + ".json");
        if (!Files.isRegularFile(cached)) {
            Files.createDirectories(cached.getParent());
            Files.writeString(cached, Downloads.get(versionUrl));
        }
        return JsonParser.parseString(Files.readString(cached)).getAsJsonObject();
    }

    /** Downloads everything vanilla needs to run (client jar, libraries, natives, assets) and returns the resolved classpath. */
    public ResolvedVersion install(String minecraftVersion, ProgressListener progress) throws IOException {
        JsonObject detail = fetchVersionDetail(minecraftVersion);
        ResolvedVersion resolved = new ResolvedVersion();
        resolved.minecraftVersion = minecraftVersion;

        progress.onStep("Downloading " + minecraftVersion + " client jar...");
        JsonObject clientDownload = detail.getAsJsonObject("downloads").getAsJsonObject("client");
        Path clientJar = versionsDir.resolve(minecraftVersion).resolve("client.jar");
        Downloads.downloadIfNeeded(clientDownload.get("url").getAsString(), clientJar,
                clientDownload.get("sha1").getAsString(), null);
        resolved.classpath.add(clientJar);

        Path nativesDir = versionsDir.resolve(minecraftVersion).resolve("natives");
        Files.createDirectories(nativesDir);
        resolved.nativesDir = nativesDir;

        progress.onStep("Downloading libraries...");
        for (JsonElement el : detail.getAsJsonArray("libraries")) {
            JsonObject library = el.getAsJsonObject();
            if (!rulesAllow(library)) {
                continue;
            }
            JsonObject downloads = library.has("downloads") ? library.getAsJsonObject("downloads") : null;
            if (downloads == null) {
                continue; // no concrete artifact to fetch (shouldn't happen for modern versions)
            }
            if (downloads.has("artifact")) {
                JsonObject artifact = downloads.getAsJsonObject("artifact");
                Path dest = librariesDir.resolve(artifact.get("path").getAsString());
                Downloads.downloadIfNeeded(artifact.get("url").getAsString(), dest, artifact.get("sha1").getAsString(), null);
                resolved.classpath.add(dest);
            }
            if (downloads.has("classifiers")) {
                // Legacy natives-classifier layout (pre ~1.19). Kept as a defensive fallback;
                // modern versions (including 1.21.11) ship natives as their own rule-gated
                // library entries instead, handled by the artifact branch above.
                String osKey = "natives-" + currentOsKey();
                JsonObject classifiers = downloads.getAsJsonObject("classifiers");
                if (classifiers.has(osKey)) {
                    JsonObject nativeArtifact = classifiers.getAsJsonObject(osKey);
                    Path dest = librariesDir.resolve(nativeArtifact.get("path").getAsString());
                    Downloads.downloadIfNeeded(nativeArtifact.get("url").getAsString(), dest, nativeArtifact.get("sha1").getAsString(), null);
                    NativeExtractor.extractNatives(dest, nativesDir);
                }
            }
            if (isNativesLibrary(library) && downloads.has("artifact")) {
                Path artifactPath = librariesDir.resolve(downloads.getAsJsonObject("artifact").get("path").getAsString());
                NativeExtractor.extractNatives(artifactPath, nativesDir);
            }
        }

        progress.onStep("Downloading assets...");
        JsonObject assetIndexInfo = detail.getAsJsonObject("assetIndex");
        String assetIndexId = assetIndexInfo.get("id").getAsString();
        resolved.assetIndexId = assetIndexId;
        resolved.assetsDir = assetsDir;
        Path indexFile = assetsDir.resolve("indexes").resolve(assetIndexId + ".json");
        Downloads.downloadIfNeeded(assetIndexInfo.get("url").getAsString(), indexFile, assetIndexInfo.get("sha1").getAsString(), null);
        JsonObject assetIndex = JsonParser.parseString(Files.readString(indexFile)).getAsJsonObject();
        JsonObject objects = assetIndex.getAsJsonObject("objects");
        int i = 0;
        int total = objects.size();
        for (var entry : objects.entrySet()) {
            JsonObject obj = entry.getValue().getAsJsonObject();
            String hash = obj.get("hash").getAsString();
            String prefix = hash.substring(0, 2);
            Path dest = assetsDir.resolve("objects").resolve(prefix).resolve(hash);
            String url = "https://resources.download.minecraft.net/" + prefix + "/" + hash;
            Downloads.downloadIfNeeded(url, dest, hash, null);
            i++;
            if (i % 200 == 0) {
                progress.onStep("Downloading assets... (" + i + "/" + total + ")");
            }
        }

        resolved.mainClass = detail.get("mainClass").getAsString();
        return resolved;
    }

    private boolean rulesAllow(JsonObject libraryOrArgument) {
        if (!libraryOrArgument.has("rules")) {
            return true;
        }
        boolean allowed = false;
        for (JsonElement ruleEl : libraryOrArgument.getAsJsonArray("rules")) {
            JsonObject rule = ruleEl.getAsJsonObject();
            boolean matches = true;
            if (rule.has("os")) {
                JsonObject os = rule.getAsJsonObject("os");
                if (os.has("name") && !os.get("name").getAsString().equals(currentOsKey())) {
                    matches = false;
                }
            }
            if (matches) {
                allowed = rule.get("action").getAsString().equals("allow");
            }
        }
        return allowed;
    }

    private boolean isNativesLibrary(JsonObject library) {
        String name = library.has("name") ? library.get("name").getAsString() : "";
        return name.contains("natives-" + currentOsKey()) || name.contains(":natives-");
    }

    private static String currentOsKey() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            return "windows";
        } else if (os.contains("mac") || os.contains("darwin")) {
            return "macos";
        } else {
            return "linux";
        }
    }
}
