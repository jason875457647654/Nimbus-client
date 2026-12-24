package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.option.ParticlesMode;

import java.util.List;

/** A friendlier wrapper around vanilla's own particle-density video option. */
public class ParticleCustomizationModule extends Module {

    private final Setting<String> density = register(Setting.mode("Density", "Particle render density", "all",
            List.of("all", "decreased", "minimal")));

    private ParticlesMode previousMode;

    public ParticleCustomizationModule() {
        super("Particle Customization", "Controls how many particles are rendered", Category.VISUAL);
    }

    @Override
    protected void onEnable() {
        previousMode = client.options.getParticles().getValue();
        apply();
    }

    @Override
    protected void onDisable() {
        if (previousMode != null) {
            client.options.getParticles().setValue(previousMode);
        }
    }

    /** Called by the ClickGUI whenever the Density dropdown changes. */
    public void onDensityChanged() {
        if (isEnabled()) {
            apply();
        }
    }

    private void apply() {
        ParticlesMode mode = switch (density.get()) {
            case "decreased" -> ParticlesMode.DECREASED;
            case "minimal" -> ParticlesMode.MINIMAL;
            default -> ParticlesMode.ALL;
        };
        client.options.getParticles().setValue(mode);
    }
}
