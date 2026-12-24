package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudRenderable;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

public class BlockInfoModule extends Module implements HudRenderable {

    private final Setting<Integer> posX = register(Setting.sliderInt("X Position", "Horizontal offset", 4, 0, 3840));
    private final Setting<Integer> posY = register(Setting.sliderInt("Y Position", "Vertical offset", 208, 0, 2160));
    private final Setting<Integer> textColor = register(Setting.color("Text Color", "Text color", 0xFFFFFFFF));

    public BlockInfoModule() {
        super("Block Information", "Shows the name and hardness of the block under your crosshair", Category.PVP);
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled() || client.world == null) {
            return;
        }
        if (!(client.crosshairTarget instanceof BlockHitResult blockHit) || client.crosshairTarget.getType() == HitResult.Type.MISS) {
            return;
        }
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = client.world.getBlockState(pos);
        if (state.isAir()) {
            return;
        }

        String name = state.getBlock().getName().getString();
        float hardness = state.getHardness(client.world, pos);
        String hardnessText = hardness < 0 ? "unbreakable" : String.format("%.1f", hardness);

        context.drawTextWithShadow(client.textRenderer, name, posX.get(), posY.get(), textColor.get());
        context.drawTextWithShadow(client.textRenderer, "Hardness: " + hardnessText,
                posX.get(), posY.get() + client.textRenderer.fontHeight + 2, textColor.get());
    }
}
