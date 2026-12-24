package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;

public class DirectionIndicatorModule extends HudModule {

    private static final String[] COMPASS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    public DirectionIndicatorModule() {
        super("Direction Indicator", "Shows the cardinal direction you're facing", 4, 64);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        float yaw = client.player.getYaw() % 360;
        if (yaw < 0) {
            yaw += 360;
        }
        int index = Math.round(yaw / 45f) % 8;
        drawLine(context, COMPASS[index] + " (" + Math.round(yaw) + "\u00B0)", x, y, color);
    }
}
