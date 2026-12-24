package com.nimbusclient.mod.module.qol;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Automatically sends a configurable chat message the moment your player dies. */
public class AutoGgModule extends Module {

    private final Setting<String> message = register(Setting.mode("Message", "Message to send on death", "gg",
            java.util.List.of("gg", "gg wp", "ez", "glhf")));

    private boolean wasDead;

    public AutoGgModule() {
        super("Auto GG", "Sends a chat message automatically when you die", Category.QOL);
        // See CpsCounterModule's constructor comment: registered once, gated by isEnabled() inside.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!isEnabled() || mc.player == null) {
                wasDead = false;
                return;
            }
            boolean dead = !mc.player.isAlive() || mc.player.getHealth() <= 0;
            if (dead && !wasDead) {
                mc.player.networkHandler.sendChatMessage(message.get());
            }
            wasDead = dead;
        });
    }
}
