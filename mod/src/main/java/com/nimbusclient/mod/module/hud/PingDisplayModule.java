package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

public class PingDisplayModule extends HudModule {

    public PingDisplayModule() {
        super("Ping Display", "Shows your connection latency to the server", 4, 28);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        if (client.getNetworkHandler() == null || client.player == null) {
            return;
        }
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        int ping = entry != null ? entry.getLatency() : -1;
        drawLine(context, ping >= 0 ? ping + " ms" : "-- ms", x, y, color);
    }
}
