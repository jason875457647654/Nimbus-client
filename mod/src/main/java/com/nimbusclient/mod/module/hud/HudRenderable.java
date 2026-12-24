package com.nimbusclient.mod.module.hud;

import net.minecraft.client.gui.DrawContext;

/** Implemented by every HUD module; dispatched once per frame from {@link HudRenderDispatcher}. */
public interface HudRenderable {
    void renderHud(DrawContext context, float tickDelta);
}
