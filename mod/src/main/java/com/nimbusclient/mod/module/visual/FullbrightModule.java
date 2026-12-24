package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import net.minecraft.client.option.SimpleOption;

/**
 * Maxes out the brightness/gamma option while enabled and restores whatever
 * the player had it set to beforehand on disable. This is the same
 * technique every "fullbright" mod uses - it does not touch lighting
 * calculations at all, just the existing gamma post-process vanilla already
 * applies, so there's no risk of it looking different from how the vanilla
 * slider behaves, just pushed past its normal UI-exposed range.
 */
public class FullbrightModule extends Module {

    private double previousGamma = 1.0;

    public FullbrightModule() {
        super("Fullbright", "Maximizes brightness so dark areas are fully lit", Category.VISUAL);
    }

    @Override
    protected void onEnable() {
        SimpleOption<Double> gamma = client.options.getGamma();
        previousGamma = gamma.getValue();
        gamma.setValue(100.0);
    }

    @Override
    protected void onDisable() {
        client.options.getGamma().setValue(previousGamma);
    }
}
