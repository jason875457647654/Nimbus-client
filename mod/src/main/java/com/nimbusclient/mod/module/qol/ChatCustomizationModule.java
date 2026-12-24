package com.nimbusclient.mod.module.qol;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;

/**
 * A ClickGUI-accessible wrapper around vanilla's own chat display options
 * (opacity, scale, line spacing), so they're reachable without leaving the
 * game's regular controls flow buried in the options menu - applied live as
 * sliders move, exactly like the vanilla Chat Settings screen already does.
 */
public class ChatCustomizationModule extends Module {

    private final Setting<Double> opacity = register(Setting.sliderFloat("Opacity", "Chat background opacity", 1.0, 0.0, 1.0, 0.05));
    private final Setting<Double> scale = register(Setting.sliderFloat("Scale", "Chat text scale", 1.0, 0.0, 1.0, 0.05));
    private final Setting<Double> lineSpacing = register(Setting.sliderFloat("Line Spacing", "Extra space between chat lines", 0.0, 0.0, 1.0, 0.05));

    public ChatCustomizationModule() {
        super("Chat Customization", "Quick access to chat opacity, scale and line spacing", Category.QOL);
    }

    @Override
    protected void onEnable() {
        apply();
    }

    /** Called by the ClickGUI whenever one of this module's sliders moves. */
    public void apply() {
        client.options.getChatOpacity().setValue(opacity.get());
        client.options.getChatScale().setValue(scale.get());
        client.options.getChatLineSpacing().setValue(lineSpacing.get());
    }
}
