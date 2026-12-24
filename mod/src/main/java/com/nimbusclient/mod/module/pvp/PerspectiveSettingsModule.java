package com.nimbusclient.mod.module.pvp;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.option.Perspective;

/**
 * Quick perspective utilities for PvP: a dedicated keybind to cycle
 * first/third-person (independent of whatever key the player has bound to
 * vanilla's own perspective toggle), and an optional auto-revert to first
 * person the moment you take damage, so you're never caught fighting in
 * third person by accident.
 */
public class PerspectiveSettingsModule extends Module {

    private final Setting<Boolean> revertOnDamage = register(Setting.bool("Revert On Damage", "Switch back to first person automatically when you're hurt", false));

    private float lastHealth = -1;

    public PerspectiveSettingsModule() {
        super("Perspective Settings", "Adds a dedicated perspective-cycle keybind and combat auto-revert", Category.PVP);
        registerToggleKeybind("key.nimbusclient.cycle_perspective");
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!isEnabled() || mc.player == null || !revertOnDamage.get()) {
                return;
            }
            float health = mc.player.getHealth();
            if (lastHealth >= 0 && health < lastHealth && mc.options.getPerspective() != Perspective.FIRST_PERSON) {
                mc.options.setPerspective(Perspective.FIRST_PERSON);
            }
            lastHealth = health;
        });
    }

    @Override
    public void tickKeybind() {
        if (keyBinding() != null && keyBinding().wasPressed()) {
            client.options.setPerspective(client.options.getPerspective().next());
        }
    }
}
