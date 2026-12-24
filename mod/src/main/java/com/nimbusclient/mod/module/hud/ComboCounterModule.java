package com.nimbusclient.mod.module.hud;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.ActionResult;

/** Tracks consecutive hits on the same entity within a short window, PvP-recording style. */
public class ComboCounterModule extends HudModule {

    private static final long COMBO_TIMEOUT_MS = 2500;

    private Entity lastTarget;
    private long lastHitAt;
    private int combo;

    public ComboCounterModule() {
        super("Combo Counter", "Counts consecutive hits on the same target", 4, 172);
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!isEnabled() || !world.isClient) {
                return ActionResult.PASS;
            }
            long now = System.currentTimeMillis();
            if (entity == lastTarget && now - lastHitAt < COMBO_TIMEOUT_MS) {
                combo++;
            } else {
                combo = 1;
            }
            lastTarget = entity;
            lastHitAt = now;
            return ActionResult.PASS;
        });
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        if (combo <= 0 || System.currentTimeMillis() - lastHitAt > COMBO_TIMEOUT_MS) {
            return;
        }
        drawLine(context, combo + "x combo", x, y, color);
    }
}
