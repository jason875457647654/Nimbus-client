package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.option.SimpleOption;

/**
 * Hold-to-zoom. Unlike most of this mod's modules, this one's "enabled"
 * state means "the feature is available", while the keybind controls a
 * separate hold-driven {@code zooming} flag each tick - that's why it
 * overrides {@link #tickKeybind()} with {@code isPressed()} instead of
 * relying on the toggle-on-press behavior the base class provides.
 */
public class ZoomModule extends Module {

    private final Setting<Integer> zoomFov = register(Setting.sliderInt("Zoom FOV", "Field of view while zoomed in, in degrees", 20, 5, 60));

    private boolean zooming;
    private int previousFov = 70;

    public ZoomModule() {
        super("Zoom", "Hold a key to zoom in, like a spyglass without needing one", Category.VISUAL, true);
        registerToggleKeybind("key.nimbusclient.zoom");
    }

    @Override
    public void tickKeybind() {
        if (keyBinding() == null) {
            return;
        }
        boolean held = keyBinding().isPressed();
        if (held && !zooming) {
            SimpleOption<Integer> fov = client.options.getFov();
            previousFov = fov.getValue();
            fov.setValue(zoomFov.get());
            zooming = true;
        } else if (!held && zooming) {
            client.options.getFov().setValue(previousFov);
            zooming = false;
        } else if (held) {
            // Let changing the slider while holding the key update live.
            client.options.getFov().setValue(zoomFov.get());
        }
    }

    @Override
    protected void onDisable() {
        if (zooming) {
            client.options.getFov().setValue(previousFov);
            zooming = false;
        }
    }
}
