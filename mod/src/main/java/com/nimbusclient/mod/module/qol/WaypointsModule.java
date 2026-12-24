package com.nimbusclient.mod.module.qol;

import com.google.gson.reflect.TypeToken;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.nimbusclient.common.util.JsonIO;
import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.hud.HudRenderable;
import com.nimbusclient.mod.util.WorldText;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

/** Persistent named markers you can add/remove with a client-side {@code /waypoint} command, rendered as floating labels. */
public class WaypointsModule extends Module implements HudRenderable {

    public static class Waypoint {
        public String name;
        public double x, y, z;
        public int color = 0xFFFFFF55;

        public Waypoint() {
        }

        public Waypoint(String name, double x, double y, double z) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private List<Waypoint> waypoints = new ArrayList<>();

    public WaypointsModule() {
        super("Waypoints", "Persistent named markers you can add via /waypoint", Category.QOL, true);
        load();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(literal("waypoint")
                        .then(literal("add").then(argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    addHere(getString(ctx, "name"));
                                    return 1;
                                })))
                        .then(literal("remove").then(argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    remove(getString(ctx, "name"));
                                    return 1;
                                })))
                        .then(literal("list").executes(ctx -> {
                            listToChat();
                            return 1;
                        }))));
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        // This matters even more here than elsewhere, since this module defaults to enabled -
        // registering in onEnable() would never fire at all on a fresh install, because the
        // enabledByDefault constructor path sets the flag directly without calling onEnable().
        WorldRenderEvents.AFTER_ENTITIES.register(this::onWorldRender);
    }

    private Path storePath() {
        return client.runDirectory.toPath().resolve("config").resolve("nimbusclient").resolve("waypoints.json");
    }

    private void load() {
        Type listType = new TypeToken<List<Waypoint>>() {
        }.getType();
        try {
            if (java.nio.file.Files.isRegularFile(storePath())) {
                List<Waypoint> loaded = JsonIO.GSON.fromJson(java.nio.file.Files.readString(storePath()), listType);
                if (loaded != null) {
                    waypoints = loaded;
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // Start fresh rather than crash the client over a corrupt waypoints file.
        }
    }

    private void save() {
        try {
            JsonIO.write(storePath(), waypoints);
        } catch (IOException e) {
            com.nimbusclient.mod.NimbusClientMod.LOGGER.error("Failed to save waypoints", e);
        }
    }

    private void addHere(String name) {
        if (client.player == null) {
            return;
        }
        waypoints.add(new Waypoint(name, client.player.getX(), client.player.getY(), client.player.getZ()));
        save();
        client.player.sendMessage(Text.literal("[Nimbus] Added waypoint \"" + name + "\""), false);
    }

    private void remove(String name) {
        boolean removed = waypoints.removeIf(w -> w.name.equalsIgnoreCase(name));
        save();
        if (client.player != null) {
            client.player.sendMessage(Text.literal(removed
                    ? "[Nimbus] Removed waypoint \"" + name + "\""
                    : "[Nimbus] No waypoint named \"" + name + "\""), false);
        }
    }

    private void listToChat() {
        if (client.player == null) {
            return;
        }
        if (waypoints.isEmpty()) {
            client.player.sendMessage(Text.literal("[Nimbus] No waypoints set."), false);
            return;
        }
        for (Waypoint w : waypoints) {
            client.player.sendMessage(Text.literal(String.format("[Nimbus] %s: %.0f, %.0f, %.0f", w.name, w.x, w.y, w.z)), false);
        }
    }

    private void onWorldRender(WorldRenderContext context) {
        if (!isEnabled() || waypoints.isEmpty()) {
            return;
        }
        VertexConsumerProvider.Immediate consumers = context.consumers() instanceof VertexConsumerProvider.Immediate immediate
                ? immediate
                : client.getBufferBuilders().getEntityVertexConsumers();

        for (Waypoint w : waypoints) {
            WorldText.draw(context.matrixStack(), consumers, context.camera(),
                    new Vec3d(w.x, w.y + 1.0, w.z), w.name, w.color, true);
        }
        consumers.draw();
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        // Distance readout for the nearest waypoint, in addition to the in-world label.
        if (!isEnabled() || client.player == null || waypoints.isEmpty()) {
            return;
        }
        Waypoint nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Waypoint w : waypoints) {
            double dist = client.player.getPos().squaredDistanceTo(w.x, w.y, w.z);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = w;
            }
        }
        if (nearest != null) {
            context.drawTextWithShadow(client.textRenderer,
                    String.format("%s: %.0f blocks", nearest.name, Math.sqrt(nearestDist)), 4, 220, 0xFFFFFFFF);
        }
    }
}
