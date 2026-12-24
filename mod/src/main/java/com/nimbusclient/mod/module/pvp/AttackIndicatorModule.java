package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudRenderable;
import net.minecraft.client.gui.DrawContext;

/**
 * An enhanced attack-cooldown bar under the crosshair, drawn in addition to
 * (not replacing) vanilla's own attack indicator. If you don't want both,
 * set Minecraft's own "Attack Indicator" video option to Off.
 */
public class AttackIndicatorModule extends Module implements HudRenderable {

    private final Setting<Integer> width = register(Setting.sliderInt("Width", "Bar width in pixels", 48, 16, 128));
    private final Setting<Integer> height = register(Setting.sliderInt("Height", "Bar height in pixels", 4, 2, 12));
    private final Setting<Integer> yOffset = register(Setting.sliderInt("Y Offset", "Distance below the crosshair", 16, 4, 64));
    private final Setting<Integer> readyColor = register(Setting.color("Ready Color", "Bar color once fully charged", 0xFF55FF55));
    private final Setting<Integer> chargingColor = register(Setting.color("Charging Color", "Bar color while recharging", 0xFFFFAA00));
    private final Setting<Integer> backgroundColor = register(Setting.color("Background", "Bar background color", 0x80000000));

    public AttackIndicatorModule() {
        super("Attack Indicator", "An enhanced attack-cooldown bar under the crosshair", Category.PVP);
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled() || client.player == null || client.options.hudHidden) {
            return;
        }
        float progress = client.player.getAttackCooldownProgress(0.0f);
        int w = width.get();
        int h = height.get();
        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2 + yOffset.get();

        context.fill(cx - w / 2, cy, cx + w / 2, cy + h, backgroundColor.get());
        int filled = (int) (w * Math.min(1.0f, progress));
        int barColor = progress >= 1.0f ? readyColor.get() : chargingColor.get();
        context.fill(cx - w / 2, cy, cx - w / 2 + filled, cy + h, barColor);
    }
}
