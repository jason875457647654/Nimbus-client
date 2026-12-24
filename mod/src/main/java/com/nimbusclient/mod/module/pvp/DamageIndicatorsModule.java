package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.util.WorldText;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Floating damage numbers above any living entity that loses health, purely
 * client-side: since the client doesn't receive a generic "X took N damage"
 * packet for arbitrary entities, this tracks each tracked entity's health
 * once per tick and reports the drop as damage taken. That means it can't
 * distinguish "hit for 3" from "regenerated -3 then got hit for 6" within
 * the same tick, and it can't show damage dealt by you specifically if
 * something else also hurt the target in the same tick - a reasonable,
 * honestly-scoped approximation rather than a true damage-event hook.
 */
public class DamageIndicatorsModule extends Module {

    private final Setting<Integer> displayMillis = register(Setting.sliderInt("Display Time", "Milliseconds a number stays visible", 1000, 300, 3000));
    private final Setting<Integer> damageColor = register(Setting.color("Color", "Damage number color", 0xFFFF5555));
    private final Setting<Double> riseSpeed = register(Setting.sliderFloat("Rise Speed", "Blocks per second the number floats upward", 0.6, 0.0, 2.0, 0.1));

    private final Map<Integer, Float> lastHealth = new HashMap<>();
    private final List<Indicator> active = new ArrayList<>();

    private record Indicator(Vec3d origin, float amount, long createdAt) {
    }

    public DamageIndicatorsModule() {
        super("Damage Indicators", "Shows floating numbers above entities that take damage", Category.PVP);
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        WorldRenderEvents.AFTER_ENTITIES.register(this::onRender);
    }

    @Override
    protected void onEnable() {
        lastHealth.clear();
        active.clear();
    }

    private void onTick(net.minecraft.client.MinecraftClient mc) {
        if (!isEnabled() || mc.world == null) {
            return;
        }
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living.isDead()) {
                continue;
            }
            float health = living.getHealth();
            Float previous = lastHealth.put(entity.getId(), health);
            if (previous != null && health < previous - 0.01f) {
                active.add(new Indicator(living.getPos().add(0, living.getHeight() + 0.3, 0), previous - health, System.currentTimeMillis()));
            }
        }
    }

    private void onRender(WorldRenderContext context) {
        if (!isEnabled() || active.isEmpty()) {
            return;
        }
        VertexConsumerProvider.Immediate consumers = context.consumers() instanceof VertexConsumerProvider.Immediate immediate
                ? immediate
                : client.getBufferBuilders().getEntityVertexConsumers();

        long now = System.currentTimeMillis();
        Iterator<Indicator> it = active.iterator();
        while (it.hasNext()) {
            Indicator indicator = it.next();
            long age = now - indicator.createdAt();
            if (age > displayMillis.get()) {
                it.remove();
                continue;
            }
            double rise = riseSpeed.get() * (age / 1000.0);
            Vec3d pos = indicator.origin().add(0, rise, 0);
            String text = (indicator.amount() >= 10 ? "%.0f" : "%.1f").formatted(indicator.amount());
            WorldText.draw(context.matrixStack(), consumers, context.camera(), pos, text, damageColor.get(), false);
        }
        consumers.draw();
    }
}
