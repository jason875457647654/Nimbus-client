package com.nimbusclient.mod.module.hud;

import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

/**
 * Registers a single {@link HudRenderCallback} that fans out to every
 * enabled module implementing {@link HudRenderable} - not just
 * {@code Category.HUD} ones, since several PvP/Visual modules (hit-color
 * flash, custom crosshair, reach display, block info, zoom indicator) also
 * draw a 2D overlay and reuse this same dispatcher rather than registering
 * their own listener. This keeps draw order deterministic (declaration
 * order in {@link ModuleManager#registerAll()}) and makes it trivial to add
 * a "render order" setting later if needed.
 * <p>
 * Note: {@code HudRenderCallback} has been marked deprecated in favor of
 * {@code HudElementRegistry} in newer Fabric API releases. At the time this
 * project was generated, the replacement API's exact signature could not be
 * confirmed against documentation (the Fabric docs for it were internally
 * inconsistent), while {@code HudRenderCallback} is still present and
 * consistently documented for the 1.21.x branch this project targets. If
 * you're reading this after upgrading past 1.21.11, migrate this one class
 * to {@code HudElementRegistry} - no other code needs to change.
 */
public final class HudRenderDispatcher {

    private HudRenderDispatcher() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            for (Module module : ModuleManager.get().all()) {
                if (module.isEnabled() && module instanceof HudRenderable renderable) {
                    renderable.renderHud(drawContext, tickDelta);
                }
            }
        });
    }
}
