package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class ArmorStatusModule extends HudModule {

    public ArmorStatusModule() {
        super("Armor Status", "Shows durability of each equipped armor piece", 4, 76);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        int line = 0;
        for (ItemStack stack : client.player.getArmorItems()) {
            if (stack.isEmpty()) {
                continue;
            }
            int lineY = y + line * lineHeight();
            context.drawItem(stack, x, lineY);

            String label = stack.getItem().getName().getString();
            if (stack.isDamageable()) {
                int max = stack.getMaxDamage();
                int remaining = max - stack.getDamage();
                label += " " + remaining + "/" + max;
            }
            drawLine(context, label, x + 20, lineY + 4, color);
            line++;
        }
    }
}
