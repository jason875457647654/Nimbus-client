package com.nimbusclient.mod;

import com.nimbusclient.mod.config.ModuleConfigIO;
import com.nimbusclient.mod.gui.ClickGui;
import com.nimbusclient.mod.module.ModuleManager;
import com.nimbusclient.mod.module.hud.HudRenderDispatcher;
import com.nimbusclient.mod.network.CosmeticSync;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint. Registers every module, loads saved config, wires the
 * ClickGUI keybind, and makes sure config is written back out on shutdown.
 */
public class NimbusClientMod implements ClientModInitializer {

    public static final String MOD_ID = "nimbusclient";
    public static final Logger LOGGER = LoggerFactory.getLogger("Nimbus Client");

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initializing Nimbus Client");

        ModuleManager.get().registerAll();
        ModuleConfigIO.load();

        ClickGui.registerKeybind();
        HudRenderDispatcher.register();
        CosmeticSync.init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModuleManager.get().tickAllKeybinds();
            ClickGui.tick(client);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ModuleConfigIO.save());

        LOGGER.info("Nimbus Client ready ({} modules loaded)", ModuleManager.get().all().size());
    }
}
