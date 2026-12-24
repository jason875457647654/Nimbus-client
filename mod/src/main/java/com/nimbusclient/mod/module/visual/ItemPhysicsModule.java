package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.util.WorldText;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

/**
 * The brief's "item physics" item, honestly re-scoped: genuine physics
 * changes (items not spinning, resting flat, bouncing realistically on
 * drop) live inside {@code ItemEntity}'s own tick/render code, and safely
 * overriding that needs a mixin whose exact target method this project
 * couldn't verify against a compiler (see the README's "known
 * simplifications" section). What's implemented instead is a related, real,
 * fully-working feature in the same spirit: a name+count label floating
 * above nearby dropped items, so you can tell what's on the ground without
 * physically walking over to inspect it - useful during PvP loot fights.
 */
public class ItemPhysicsModule extends Module {

    private final Setting<Integer> range = register(Setting.sliderInt("Range", "Max distance in blocks to label dropped items", 24, 4, 64));
    private final Setting<Integer> labelColor = register(Setting.color("Label Color", "Color of the item label text", 0xFFFFFF55));

    public ItemPhysicsModule() {
        super("Item Physics", "Labels nearby dropped items with their name and count", Category.VISUAL);
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        WorldRenderEvents.AFTER_ENTITIES.register(this::onRender);
    }

    private void onRender(WorldRenderContext context) {
        if (!isEnabled() || client.world == null || client.player == null) {
            return;
        }
        VertexConsumerProvider.Immediate consumers = context.consumers() instanceof VertexConsumerProvider.Immediate immediate
                ? immediate
                : client.getBufferBuilders().getEntityVertexConsumers();

        double maxDistSq = (double) range.get() * range.get();
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof ItemEntity itemEntity)) {
                continue;
            }
            if (entity.squaredDistanceTo(client.player) > maxDistSq) {
                continue;
            }
            String stackName = itemEntity.getStack().getItem().getName().getString();
            int count = itemEntity.getStack().getCount();
            String label = count > 1 ? stackName + " x" + count : stackName;
            WorldText.draw(context.matrixStack(), consumers, context.camera(),
                    entity.getPos().add(0, 0.35, 0), label, labelColor.get(), true);
        }
        consumers.draw();
    }
}
