package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudRenderable;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.ActionResult;

/**
 * A short, configurable-color flash at the edges of the screen when you land
 * a hit - the "did that register?" feedback PvP players rely on, without
 * needing to tint the target's 3D model (which would require a mixin into
 * the entity renderer; this screen-space version needs none and is cheap).
 */
public class HitColorModule extends Module implements HudRenderable {

    private static final long FLASH_DURATION_MS = 150;

    private final Setting<Integer> flashColor = register(Setting.color("Flash Color", "Color of the hit-confirm flash", 0x60FF3030));
    private final Setting<Integer> edgeThickness = register(Setting.sliderInt("Edge Thickness", "Thickness in pixels of the flash border", 24, 4, 80));

    private long lastHitAt = -1;

    public HitColorModule() {
        super("Hit Color", "Flashes a colored border when you land a hit", Category.PVP);
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (isEnabled() && world.isClient) {
                lastHitAt = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled() || lastHitAt < 0) {
            return;
        }
        long elapsed = System.currentTimeMillis() - lastHitAt;
        if (elapsed > FLASH_DURATION_MS) {
            return;
        }
        float fade = 1.0f - (elapsed / (float) FLASH_DURATION_MS);
        int base = flashColor.get();
        int alpha = (int) (((base >>> 24) & 0xFF) * fade);
        int withFade = (alpha << 24) | (base & 0x00FFFFFF);

        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();
        int t = edgeThickness.get();

        context.fill(0, 0, w, t, withFade);
        context.fill(0, h - t, w, h, withFade);
        context.fill(0, 0, t, h, withFade);
        context.fill(w - t, 0, w, h, withFade);
    }
}
