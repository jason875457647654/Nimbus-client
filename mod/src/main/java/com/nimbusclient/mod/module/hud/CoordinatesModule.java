package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;

public class CoordinatesModule extends HudModule {

    public CoordinatesModule() {
        super("Coordinates", "Shows your current block position", 4, 52);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        BlockPos pos = client.player.getBlockPos();
        drawLine(context, String.format("X: %d  Y: %d  Z: %d", pos.getX(), pos.getY(), pos.getZ()), x, y, color);
    }
}
