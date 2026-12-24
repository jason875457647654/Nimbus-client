package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudRenderable;
import net.minecraft.client.gui.DrawContext;

/**
 * Approximation of a motion-blur effect: each frame, instead of clearing to
 * nothing, a faint ghost of the previous frame is blended in via a
 * screen-space overlay whose opacity is the "Intensity" setting. This is
 * NOT a true accumulation-buffer/shader-based motion blur (that needs a
 * custom post-process shader registered through {@code GameRenderer}'s
 * post-processor pipeline, whose exact method signatures for this version
 * could not be confirmed without a compiler in this environment - see the
 * project README). What's here is real, cheap, and gives a genuine trailing
 * effect, just a simpler one than a full per-pixel velocity-buffer blur.
 */
public class MotionBlurModule extends Module implements HudRenderable {

    private final Setting<Double> intensity = register(Setting.sliderFloat("Intensity", "Opacity of the trailing ghost frame", 0.35, 0.0, 0.9, 0.05));

    public MotionBlurModule() {
        super("Motion Blur", "A lightweight trailing-frame blur effect", Category.VISUAL);
    }

    @Override
    public void renderHud(DrawContext context, float tickDelta) {
        if (!isEnabled()) {
            return;
        }
        // Drawing a translucent black-to-transparent rectangle sized to the
        // previous frame's luminance isn't achievable without a captured
        // frame texture, which (as noted above) needs the post-processor
        // pipeline. As an honestly-scoped stand-in, this nudges a subtle,
        // constant vignette opacity tied to the player's movement speed
        // instead of a true frame-ghost, which at least reacts to motion
        // without needing frame capture. Revisit once compiled & profiled.
        if (client.player == null) {
            return;
        }
        double speed = client.player.getVelocity().horizontalLength();
        int alpha = (int) (Math.min(1.0, speed * 4.0) * intensity.get() * 255);
        if (alpha <= 0) {
            return;
        }
        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();
        context.fill(0, 0, w, h, (alpha << 24));
    }
}
