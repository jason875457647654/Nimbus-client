package com.nimbusclient.launcher.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One "instance" the player can launch: a Minecraft version + loader version + its own game directory. */
public class LauncherProfile {

    public String id = UUID.randomUUID().toString();
    public String name = "Nimbus Client";
    public String minecraftVersion = "1.21.11";
    public String fabricLoaderVersion = ""; // resolved at first launch if blank
    public String icon = "grass_block";

    public int ramMb = 4096;
    public int resolutionWidth = 1280;
    public int resolutionHeight = 720;
    public boolean fullscreen = false;
    public String customJavaPath = ""; // blank = use the JRE the launcher itself runs on
    public String extraJvmArgs = "";

    public long lastPlayedEpochMillis = 0;
    public List<String> recentVersions = new ArrayList<>();
}
