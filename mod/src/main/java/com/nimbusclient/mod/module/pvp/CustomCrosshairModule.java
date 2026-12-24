package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudRenderable;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/**
 * Replaces the vanilla crosshair with a configurable shape/size/color.
 * Suppressing the vanilla crosshair render is done in
 * {@code mixin.InGameHudMixin#cancelVanillaCrosshair}, which checks
 * {@link #isEnabled()} on this module before cancelling.
 */
public class CustomCrosshairModule extends Module implements HudRenderable {

    private final Setting<String> shape = register(Setting.mode("Shape", "Crosshair shape", "cross",
            List.of("cross", "dot", "circle")));
    private final Setting<Integer> size = register(Setting.sliderInt("Size", "Size in pixels", 8, 2, 24));
    private final Setting<Integer> thickness = register(Setting.sliderInt("Thickness", "Line/ring thickness in pixels", 1, 1, 6));
    private final Setting<Integer> crosshairColor = register(Setting.color("Color", "Crosshair color", 0xFFFFFFFF));

    public CustomCrosshairModule() {
        super("Custom Crosshair", "Replaces the vanilla crosshair with a configurable one", Category.PVP);
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled() || client.options.hudHidden || client.player == null) {
            return;
        }
        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2;
        int s = size.get();
        int t = thickness.get();
        int color = crosshairColor.get();

        switch (shape.get()) {
            case "dot" -> context.fill(cx - t, cy - t, cx + t, cy + t, color);
            case "circle" -> drawRing(context, cx, cy, s, t, color);
            default -> drawCross(context, cx, cy, s, t, color);
        }
    }

    private void drawCross(DrawContext context, int cx, int cy, int s, int t, int color) {
        context.fill(cx - s, cy - t / 2, cx + s, cy + t / 2 + t % 2, color);
        context.fill(cx - t / 2, cy - s, cx + t / 2 + t % 2, cy + s, color);
    }

    private void drawRing(DrawContext context, int cx, int cy, int radius, int thickness, int color) {
        int steps = 32;
        for (int i = 0; i < steps; i++) {
            double angle = (Math.PI * 2 * i) / steps;
            int px = cx + (int) (Math.cos(angle) * radius);
            int py = cy + (int) (Math.sin(angle) * radius);
            context.fill(px - thickness / 2, py - thickness / 2, px + thickness / 2 + 1, py + thickness / 2 + 1, color);
        }
    }
}
