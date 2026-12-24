package com.nimbusclient.common.modpack;

import java.util.ArrayList;
import java.util.List;

/**
 * On-disk format for a Nimbus Client modpack (`.nimbuspack`, a zip whose
 * root contains this file as {@code manifest.json} plus an {@code overrides/}
 * directory for config files).
 * <p>
 * This is intentionally simple (no server-side "project id" indirection the
 * way Modrinth/CurseForge packs use) so packs are fully self-describing and
 * portable: every mod is referenced by a direct, content-hashed download URL.
 */
public class ModpackManifest {

    public int formatVersion = 1;
    public String name = "New Modpack";
    public String author = "";
    public String description = "";
    public String minecraftVersion = "1.21.11";
    public String loaderVersion = "";
    public String fabricApiVersion = "";

    public List<ModEntry> mods = new ArrayList<>();

    public static class ModEntry {
        public String name;
        public String fileName;
        /** Direct HTTPS download URL for the mod jar. */
        public String downloadUrl;
        /** SHA-512 hex digest, verified after download before the file is trusted. */
        public String sha512;
        public Side side = Side.CLIENT;
        public boolean required = true;

        public ModEntry() {
        }

        public ModEntry(String name, String fileName, String downloadUrl, String sha512, Side side, boolean required) {
            this.name = name;
            this.fileName = fileName;
            this.downloadUrl = downloadUrl;
            this.sha512 = sha512;
            this.side = side;
            this.required = required;
        }
    }

    public enum Side {
        CLIENT, SERVER, BOTH
    }
}
