package com.nimbusclient.mod.module.hud;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.gui.DrawContext;

/**
 * Base class for every module in {@link Category#HUD}. Handles the bits
 * every one of them needs: a draggable screen position (so the ClickGUI's
 * "draggable HUD elements" requirement works for free) and a text color,
 * and funnels rendering through {@link #renderContent}.
 */
public abstract class HudModule extends Module implements HudRenderable {

    protected final Setting<Integer> posX;
    protected final Setting<Integer> posY;
    protected final Setting<Integer> textColor;

    protected HudModule(String name, String description, int defaultX, int defaultY) {
        this(name, description, defaultX, defaultY, false);
    }

    protected HudModule(String name, String description, int defaultX, int defaultY, boolean enabledByDefault) {
        super(name, description, Category.HUD, enabledByDefault);
        this.posX = register(Setting.sliderInt("X Position", "Horizontal offset from the top-left of the screen", defaultX, 0, 3840));
        this.posY = register(Setting.sliderInt("Y Position", "Vertical offset from the top-left of the screen", defaultY, 0, 2160));
        this.textColor = register(Setting.color("Text Color", "Color of this element's text", 0xFFFFFFFF));
    }

    @Override
    public final void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled() || client.player == null) {
            return;
        }
        renderContent(context, tickDelta, posX.get(), posY.get(), textColor.get());
    }

    /** Called only while enabled and in-world. Coordinates are this module's current (possibly dragged) position. */
    protected abstract void renderContent(DrawContext context, float tickDelta, int x, int y, int color);

    protected void drawLine(DrawContext context, String text, int x, int y, int color) {
        context.drawTextWithShadow(client.textRenderer, text, x, y, color);
    }

    /** Height in pixels of one line of HUD text, for modules that stack multiple lines. */
    protected int lineHeight() {
        return client.textRenderer.fontHeight + 2;
    }
}
