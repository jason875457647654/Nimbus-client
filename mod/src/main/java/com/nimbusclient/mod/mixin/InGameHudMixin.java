package com.nimbusclient.mod.mixin;

import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.ModuleManager;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels the vanilla crosshair render when {@code CustomCrosshairModule} is
 * enabled, so the two don't draw on top of each other.
 * <p>
 * <b>Mapping risk note:</b> the exact name of {@code InGameHud}'s
 * crosshair-rendering method has changed signature a few times across
 * versions (float tickDelta -&gt; RenderTickCounter). The method name used
 * here, {@code renderCrosshair}, matches the convention used since 1.20.4-era
 * Yarn mappings. If this mixin fails to apply on your build (Mixin will log
 * an error naming this class at startup), open
 * {@code InGameHud.class} in a decompiler/IDE with the project's mappings
 * applied, search for "crosshair", and update the {@code method} value below
 * to match - nothing else in this mixin needs to change.
 */
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void nimbusclient$cancelVanillaCrosshair(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        java.util.Optional<Module> module = ModuleManager.get().byName("Custom Crosshair");
        if (module.isPresent() && module.get().isEnabled()) {
            ci.cancel();
        }
    }
}
