package com.nimbusclient.mod.module.hud;

import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

/** The classic WASD + mouse-button "keystrokes" overlay used in PvP recordings. */
public class KeystrokesModule extends HudModule {

    private final Setting<Integer> keySize = register(Setting.sliderInt("Key Size", "Size in pixels of each key box", 20, 12, 40));
    private final Setting<Integer> activeColor = register(Setting.color("Active Color", "Color of a key while held", 0x80FFFFFF));
    private final Setting<Integer> idleColor = register(Setting.color("Idle Color", "Color of a key while not held", 0x40000000));

    public KeystrokesModule() {
        super("Keystrokes", "Shows WASD and mouse buttons as they're pressed", 4, 40);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        int s = keySize.get();
        int gap = 2;

        drawKey(context, client.options.forwardKey, x + s + gap, y, s);
        drawKey(context, client.options.leftKey, x, y + s + gap, s);
        drawKey(context, client.options.backKey, x + s + gap, y + s + gap, s);
        drawKey(context, client.options.rightKey, x + 2 * (s + gap), y + s + gap, s);

        int rowY = y + 2 * (s + gap);
        drawWideKey(context, client.options.attackKey, x, rowY, (int) (s * 1.5), s, "LMB");
        drawWideKey(context, client.options.useKey, x + (int) (s * 1.5) + gap, rowY, (int) (s * 1.5), s, "RMB");
    }

    private void drawKey(DrawContext context, KeyBinding bind, int x, int y, int size) {
        boolean down = bind.isPressed();
        context.fill(x, y, x + size, y + size, down ? activeColor.get() : idleColor.get());
        String label = bind.getBoundKeyLocalizedText().getString();
        if (label.length() > 2) {
            label = label.substring(0, 2);
        }
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + size / 2, y + size / 2 - 4, textColor.get());
    }

    private void drawWideKey(DrawContext context, KeyBinding bind, int x, int y, int width, int height, String label) {
        boolean down = bind.isPressed();
        context.fill(x, y, x + width, y + height, down ? activeColor.get() : idleColor.get());
        context.drawCenteredTextWithShadow(client.textRenderer, label, x + width / 2, y + height / 2 - 4, textColor.get());
    }
}
