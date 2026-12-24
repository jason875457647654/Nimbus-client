package com.nimbusclient.launcher.mods;

import java.nio.file.Path;

public class ModInfo {
    public Path file;
    public String id;
    public String name;
    public String version;
    public String description;
    public boolean enabled;
    public boolean couldNotRead; // true if fabric.mod.json was missing/unparseable - still listed, honestly, as "unknown mod"

    public String displayName() {
        return name != null && !name.isBlank() ? name : file.getFileName().toString();
    }
}
