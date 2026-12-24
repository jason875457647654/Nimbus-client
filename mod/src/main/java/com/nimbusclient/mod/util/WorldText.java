package com.nimbusclient.mod.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Draws a short line of billboarded text at a point in the world - the same
 * technique vanilla uses for entity name tags, scaled down so it reads
 * clearly at typical PvP distances. Used by {@code DamageIndicatorsModule}
 * and {@code WaypointsModule}.
 * <p>
 * This mirrors the well-documented "world text" pattern used by nametag and
 * waypoint mods (push the matrix stack, translate to the point relative to
 * the camera, apply the camera's billboard rotation so the text always
 * faces the player, scale down, draw through the text renderer's
 * {@code VertexConsumerProvider}). It has not been visually verified against
 * a running game in this environment - if text appears mirrored or
 * oversized/undersized when you first test it, that is almost certainly
 * just the {@code SCALE} constant or the Y-flip below needing a tweak, not
 * a sign that the overall approach is wrong.
 */
public final class WorldText {

    private static final float SCALE = 0.025f;

    private WorldText() {
    }

    public static void draw(MatrixStack matrices, VertexConsumerProvider.Immediate consumers,
                             Camera camera, Vec3d worldPos, String text, int color, boolean withBackground) {
        MinecraftClient client = MinecraftClient.getInstance();
        Vec3d relative = worldPos.subtract(camera.getPos());

        matrices.push();
        matrices.translate(relative.x, relative.y, relative.z);
        matrices.multiply(camera.getRotation());
        matrices.scale(-SCALE, -SCALE, SCALE);

        Matrix4f pose = matrices.peek().getPositionMatrix();
        float textWidth = client.textRenderer.getWidth(text);
        int background = withBackground ? (int) (0.25f * 255) << 24 : 0;

        client.textRenderer.draw(text, -textWidth / 2f, 0, color, false, pose, consumers,
                net.minecraft.client.font.TextRenderer.TextLayerType.NORMAL, background, 0xF000F0);

        matrices.pop();
    }
}
