package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;

public class StopwatchModule extends HudModule {

    private long startedAtMillis = -1;
    private long accumulatedMillis = 0;

    public StopwatchModule() {
        super("Stopwatch", "A start/stop/reset timer, toggled by this module's keybind", 4, 136);
        registerToggleKeybind("key.nimbusclient.stopwatch_toggle");
    }

    @Override
    public void tickKeybind() {
        boolean wasRunning = startedAtMillis >= 0;
        super.tickKeybind(); // toggles isEnabled() via the keybind; we repurpose enabled = "running"
        if (isEnabled() && !wasRunning) {
            startedAtMillis = System.currentTimeMillis();
        } else if (!isEnabled() && wasRunning) {
            accumulatedMillis += System.currentTimeMillis() - startedAtMillis;
            startedAtMillis = -1;
        }
    }

    public void reset() {
        accumulatedMillis = 0;
        startedAtMillis = isEnabled() ? System.currentTimeMillis() : -1;
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        long elapsed = accumulatedMillis + (startedAtMillis >= 0 ? System.currentTimeMillis() - startedAtMillis : 0);
        long totalSeconds = elapsed / 1000;
        drawLine(context, String.format("%02d:%02d:%02d.%d", totalSeconds / 3600, (totalSeconds / 60) % 60,
                totalSeconds % 60, (elapsed % 1000) / 100), x, y, color);
    }
}
