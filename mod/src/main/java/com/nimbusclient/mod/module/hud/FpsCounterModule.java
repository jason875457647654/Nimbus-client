package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;

public class FpsCounterModule extends HudModule {

    public FpsCounterModule() {
        super("FPS Counter", "Shows your current frames per second", 4, 4);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        int fps = client.getCurrentFps();
        drawLine(context, fps + " FPS", x, y, color);
    }
}
