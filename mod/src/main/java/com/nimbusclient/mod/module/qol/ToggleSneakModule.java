package com.nimbusclient.mod.module.qol;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Same idea as {@link ToggleSprintModule}, for sneaking. */
public class ToggleSneakModule extends Module {

    private boolean sneakToggledOn;

    public ToggleSneakModule() {
        super("Toggle Sneak", "Press once to start sneaking, press again to stop", Category.QOL);
        registerToggleKeybind("key.nimbusclient.toggle_sneak");
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!isEnabled() || mc.player == null) {
                return;
            }
            if (sneakToggledOn) {
                mc.player.setSneaking(true);
            }
        });
    }

    @Override
    public void tickKeybind() {
        if (keyBinding() != null && keyBinding().wasPressed()) {
            sneakToggledOn = !sneakToggledOn;
            if (!sneakToggledOn && client.player != null) {
                client.player.setSneaking(false);
            }
        }
    }
}
