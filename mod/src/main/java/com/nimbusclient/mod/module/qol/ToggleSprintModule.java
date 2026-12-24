package com.nimbusclient.mod.module.qol;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * Makes sprint a press-to-toggle action instead of hold-to-sprint. Vanilla
 * recalculates the sprinting flag from scratch most ticks based on actual
 * key state, hunger, and movement, so rather than fight that logic with a
 * mixin, this re-asserts {@code setSprinting(true)} every tick the toggle is
 * on and the player is moving forward - simple, uses only public API, and
 * vanilla's own hunger/sprint-stopping rules (e.g. not enough hunger) still
 * apply normally since we're not bypassing the attribute/food checks, just
 * the "is the key currently held" requirement.
 */
public class ToggleSprintModule extends Module {

    private boolean sprintToggledOn;

    public ToggleSprintModule() {
        super("Toggle Sprint", "Press once to start sprinting, press again to stop", Category.QOL);
        registerToggleKeybind("key.nimbusclient.toggle_sprint");
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!isEnabled() || mc.player == null) {
                return;
            }
            if (sprintToggledOn && mc.options.forwardKey.isPressed() && !mc.player.isSneaking()) {
                mc.player.setSprinting(true);
            }
        });
    }

    @Override
    public void tickKeybind() {
        if (keyBinding() != null && keyBinding().wasPressed()) {
            sprintToggledOn = !sprintToggledOn;
            if (!sprintToggledOn && client.player != null) {
                client.player.setSprinting(false);
            }
        }
    }
}
