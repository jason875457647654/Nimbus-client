package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;

public class MemoryUsageModule extends HudModule {

    public MemoryUsageModule() {
        super("Memory Usage", "Shows JVM heap memory used / allocated", 4, 148);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / 1024 / 1024;
        long maxMb = rt.maxMemory() / 1024 / 1024;
        drawLine(context, usedMb + " MB / " + maxMb + " MB", x, y, color);
    }
}
