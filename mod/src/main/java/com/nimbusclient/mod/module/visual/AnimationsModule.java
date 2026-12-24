package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;

/**
 * Covers the brief's "animations" item: a single switch for the
 * camera-motion animations vanilla itself exposes (view bobbing), which is
 * the one broadly-used "animations" toggle that's both unambiguous and
 * safely reachable through public options rather than a mixin into the
 * entity-animation system.
 */
public class AnimationsModule extends Module {

    private final Setting<Boolean> disableViewBobbing = register(Setting.bool("Disable View Bobbing", "Turns off the camera bob while walking", true));

    private boolean previousBobView = true;

    public AnimationsModule() {
        super("Animations", "Toggles view-bobbing camera animation", Category.VISUAL);
    }

    @Override
    protected void onEnable() {
        previousBobView = client.options.getBobView().getValue();
        if (disableViewBobbing.get()) {
            client.options.getBobView().setValue(false);
        }
    }

    @Override
    protected void onDisable() {
        client.options.getBobView().setValue(previousBobView);
    }
}
