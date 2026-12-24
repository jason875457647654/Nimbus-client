package com.nimbusclient.launcher.install;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Everything {@link com.nimbusclient.launcher.launch.GameLauncher} needs to build a launch command. */
public class ResolvedVersion {
    public String minecraftVersion;
    public String assetIndexId;
    public Path assetsDir;
    public Path nativesDir;
    public List<Path> classpath = new ArrayList<>();
    public String mainClass = "net.minecraft.client.main.Main";
    public List<String> extraGameArgs = new ArrayList<>();
    public List<String> extraJvmArgs = new ArrayList<>();
}
