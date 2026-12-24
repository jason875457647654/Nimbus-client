package com.nimbusclient.mod.module.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Clicks-per-second. Left/right clicks in survival are the attack/use
 * keybinds, so this works by edge-detecting their pressed state once per
 * tick (polling {@link KeyBinding#isPressed()} directly, not
 * {@code wasPressed()}, since that method consumes the press count that the
 * game itself needs for attacking/using).
 */
public class CpsCounterModule extends HudModule {

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();
    private boolean leftWasDown;
    private boolean rightWasDown;

    public CpsCounterModule() {
        super("CPS Counter", "Shows left/right click clicks-per-second", 4, 16);
        // Registered once here, not in onEnable(): Fabric's event bus has no
        // "unregister", so toggling the module off/on would otherwise stack
        // a duplicate listener on every re-enable. The isEnabled() check
        // inside onTick is what actually gates the behavior.
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(net.minecraft.client.MinecraftClient mc) {
        if (!isEnabled() || mc.player == null) {
            return;
        }
        long now = System.currentTimeMillis();

        boolean leftDown = mc.options.attackKey.isPressed();
        if (leftDown && !leftWasDown) {
            leftClicks.addLast(now);
        }
        leftWasDown = leftDown;

        boolean rightDown = mc.options.useKey.isPressed();
        if (rightDown && !rightWasDown) {
            rightClicks.addLast(now);
        }
        rightWasDown = rightDown;

        prune(leftClicks, now);
        prune(rightClicks, now);
    }

    private void prune(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) {
            clicks.pollFirst();
        }
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        drawLine(context, leftClicks.size() + " / " + rightClicks.size() + " CPS", x, y, color);
    }
}
