package com.nimbusclient.launcher.install;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nimbusclient.launcher.settings.SettingsManager;
import com.nimbusclient.launcher.util.Downloads;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Resolves and installs a Fabric loader version on top of an already-installed
 * vanilla version, using Fabric's public meta API (the same one the official
 * Fabric installer and every Fabric-aware launcher uses - documented at
 * fabricmc.net/develop).
 */
public class FabricInstaller {

    private static final String META_BASE = "https://meta.fabricmc.net/v2";

    private final Path librariesDir = SettingsManager.get().metaDir().resolve("libraries");

    public record LoaderOption(String version, boolean stable) {
        @Override
        public String toString() {
            return version + (stable ? "" : " (beta)");
        }
    }

    /** Available Fabric loader versions for a given Minecraft version, newest first. */
    public List<LoaderOption> fetchAvailableLoaders(String minecraftVersion) throws IOException {
        String json = Downloads.get(META_BASE + "/versions/loader/" + urlEncode(minecraftVersion));
        JsonArray array = JsonParser.parseString(json).getAsJsonArray();
        List<LoaderOption> options = new ArrayList<>();
        for (JsonElement el : array) {
            JsonObject entry = el.getAsJsonObject();
            JsonObject loader = entry.getAsJsonObject("loader");
            options.add(new LoaderOption(loader.get("version").getAsString(), loader.get("stable").getAsBoolean()));
        }
        if (options.isEmpty()) {
            throw new IOException("Fabric has no loader builds listed for Minecraft " + minecraftVersion
                    + " yet. A very new or very old Minecraft version may not be supported by Fabric.");
        }
        return options;
    }

    public String latestStableLoader(String minecraftVersion) throws IOException {
        return fetchAvailableLoaders(minecraftVersion).stream()
                .filter(LoaderOption::stable)
                .findFirst()
                .orElseThrow(() -> new IOException("No stable Fabric loader build is listed for Minecraft " + minecraftVersion))
                .version();
    }

    /** Downloads the Fabric loader + its dependency libraries, folding them into {@code resolved}'s classpath and main class. */
    public void install(String minecraftVersion, String loaderVersion, ResolvedVersion resolved,
                         MinecraftInstaller.ProgressListener progress) throws IOException {
        progress.onStep("Resolving Fabric loader " + loaderVersion + "...");
        String profileUrl = META_BASE + "/versions/loader/" + urlEncode(minecraftVersion) + "/" + urlEncode(loaderVersion) + "/profile/json";
        JsonObject profile = JsonParser.parseString(Downloads.get(profileUrl)).getAsJsonObject();

        progress.onStep("Downloading Fabric loader libraries...");
        for (JsonElement el : profile.getAsJsonArray("libraries")) {
            JsonObject library = el.getAsJsonObject();
            String name = library.get("name").getAsString();
            String baseUrl = library.has("url") ? library.get("url").getAsString() : "https://maven.fabricmc.net/";
            if (!baseUrl.endsWith("/")) {
                baseUrl += "/";
            }
            String relativePath = mavenCoordinateToPath(name);
            Path dest = librariesDir.resolve(relativePath);
            Downloads.downloadIfNeeded(baseUrl + relativePath, dest, null, null);
            resolved.classpath.add(dest);
        }

        resolved.mainClass = profile.get("mainClass").getAsString();
    }

    private static String mavenCoordinateToPath(String coordinate) {
        // group:artifact:version[:classifier]
        String[] parts = coordinate.split(":");
        String group = parts[0].replace('.', '/');
        String artifact = parts[1];
        String version = parts[2];
        String classifier = parts.length > 3 ? "-" + parts[3] : "";
        return group + "/" + artifact + "/" + version + "/" + artifact + "-" + version + classifier + ".jar";
    }

    private static String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }
}
