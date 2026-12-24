package com.nimbusclient.mod.module.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.DrawContext;

public class SpeedDisplayModule extends HudModule {

    private double lastX, lastZ;
    private double blocksPerSecond;
    private boolean hasLast;

    public SpeedDisplayModule() {
        super("Speed Display", "Shows your current horizontal movement speed", 4, 160);
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!isEnabled() || mc.player == null) {
                hasLast = false;
                return;
            }
            double x = mc.player.getX();
            double z = mc.player.getZ();
            if (hasLast) {
                double dx = x - lastX;
                double dz = z - lastZ;
                blocksPerSecond = Math.sqrt(dx * dx + dz * dz) * 20.0;
            }
            lastX = x;
            lastZ = z;
            hasLast = true;
        });
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        drawLine(context, String.format("%.1f blocks/s", blocksPerSecond), x, y, color);
    }
}
