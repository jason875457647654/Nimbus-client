package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudRenderable;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Shows the distance from your eyes to whatever is currently under your
 * crosshair (entity or block). This reads {@link net.minecraft.client.MinecraftClient#crosshairTarget},
 * the same up-to-date hit result vanilla itself uses for interaction, rather
 * than trying to read a max-reach attribute directly - simpler and doesn't
 * depend on which attribute identifiers a given version ships.
 */
public class ReachDisplayModule extends Module implements HudRenderable {

    private final Setting<Integer> posX = register(Setting.sliderInt("X Position", "Horizontal offset", 4, 0, 3840));
    private final Setting<Integer> posY = register(Setting.sliderInt("Y Position", "Vertical offset", 192, 0, 2160));
    private final Setting<Integer> textColor = register(Setting.color("Text Color", "Text color", 0xFFFFFFFF));
    private final Setting<Boolean> entitiesOnly = register(Setting.bool("Entities Only", "Only show distance when targeting an entity", true));

    public ReachDisplayModule() {
        super("Reach Display", "Shows the distance to whatever's under your crosshair", Category.PVP);
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled() || client.player == null) {
            return;
        }
        HitResult target = client.crosshairTarget;
        if (target == null || target.getType() == HitResult.Type.MISS) {
            return;
        }
        if (entitiesOnly.get() && !(target instanceof EntityHitResult)) {
            return;
        }

        double distance = client.player.getEyePos().distanceTo(target.getPos());
        String label;
        if (target instanceof EntityHitResult entityHit) {
            Entity entity = entityHit.getEntity();
            label = String.format("%s: %.2f blocks", entity.getName().getString(), distance);
        } else {
            label = String.format("%.2f blocks", distance);
        }

        context.drawTextWithShadow(client.textRenderer, label, posX.get(), posY.get(), textColor.get());
    }
}
