package com.nimbusclient.launcher.modpack;

import com.nimbusclient.common.modpack.ModpackManifest;
import com.nimbusclient.common.util.JsonIO;
import com.nimbusclient.launcher.util.Downloads;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Reads/writes the {@code .nimbuspack} format defined by {@link ModpackManifest}.
 * Exported packs bundle the actual mod jars inside the zip (downloadUrl is a
 * path relative to the archive root, e.g. "mods/sodium.jar") so a pack is
 * fully self-contained and doesn't depend on any mod-hosting site staying up;
 * importing also accepts a manifest whose entries point at real http(s) URLs,
 * for packs built by hand or by another tool.
 */
public class ModpackManager {

    public ModpackManifest export(String name, String author, String description, String minecraftVersion,
                                   String loaderVersion, String fabricApiVersion, Path modsDir, Path outputPack) throws IOException {
        ModpackManifest manifest = new ModpackManifest();
        manifest.name = name;
        manifest.author = author;
        manifest.description = description;
        manifest.minecraftVersion = minecraftVersion;
        manifest.loaderVersion = loaderVersion;
        manifest.fabricApiVersion = fabricApiVersion;

        Files.createDirectories(outputPack.getParent());
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(outputPack))) {
            if (Files.isDirectory(modsDir)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir, "*.jar")) {
                    for (Path modJar : stream) {
                        String entryPath = "mods/" + modJar.getFileName();
                        zos.putNextEntry(new ZipEntry(entryPath));
                        Files.copy(modJar, zos);
                        zos.closeEntry();

                        ModpackManifest.ModEntry entry = new ModpackManifest.ModEntry();
                        entry.name = modJar.getFileName().toString();
                        entry.fileName = modJar.getFileName().toString();
                        entry.downloadUrl = entryPath;
                        entry.sha512 = Downloads.hashOf(modJar, "SHA-512");
                        entry.side = ModpackManifest.Side.CLIENT;
                        entry.required = true;
                        manifest.mods.add(entry);
                    }
                }
            }
            zos.putNextEntry(new ZipEntry("manifest.json"));
            zos.write(JsonIO.GSON.toJson(manifest).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return manifest;
    }

    public ModpackManifest readManifest(Path pack) throws IOException {
        try (ZipFile zip = new ZipFile(pack.toFile())) {
            ZipEntry entry = zip.getEntry("manifest.json");
            if (entry == null) {
                throw new IOException(pack.getFileName() + " doesn't contain a manifest.json - it isn't a valid Nimbus modpack.");
            }
            try (InputStream in = zip.getInputStream(entry)) {
                String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                return JsonIO.GSON.fromJson(json, ModpackManifest.class);
            }
        }
    }

    public void importPack(Path pack, Path destModsDir, Consumer<String> progress) throws IOException {
        ModpackManifest manifest = readManifest(pack);
        Files.createDirectories(destModsDir);
        try (ZipFile zip = new ZipFile(pack.toFile())) {
            for (ModpackManifest.ModEntry mod : manifest.mods) {
                if (mod.side == ModpackManifest.Side.SERVER) {
                    continue;
                }
                progress.accept("Installing " + mod.name + "...");
                Path dest = destModsDir.resolve(mod.fileName);
                if (mod.downloadUrl.startsWith("mods/")) {
                    ZipEntry entry = zip.getEntry(mod.downloadUrl);
                    if (entry == null) {
                        throw new IOException("Modpack manifest references " + mod.downloadUrl + " but it isn't in the archive.");
                    }
                    try (InputStream in = zip.getInputStream(entry); OutputStream out = Files.newOutputStream(dest)) {
                        in.transferTo(out);
                    }
                } else {
                    Downloads.downloadIfNeeded(mod.downloadUrl, dest, mod.sha512, "SHA-512", null);
                }
            }
        }
    }

    /** Copies an existing profile's whole game directory to a new one - the brief's "duplicate profiles". */
    public void duplicateProfileFiles(Path sourceGameDir, Path destGameDir) throws IOException {
        if (!Files.isDirectory(sourceGameDir)) {
            return;
        }
        Files.createDirectories(destGameDir);
        try (var walk = Files.walk(sourceGameDir)) {
            for (Path source : (Iterable<Path>) walk::iterator) {
                Path relative = sourceGameDir.relativize(source);
                Path target = destGameDir.resolve(relative.toString());
                if (Files.isDirectory(source)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
