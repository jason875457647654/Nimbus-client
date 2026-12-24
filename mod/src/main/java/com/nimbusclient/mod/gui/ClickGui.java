package com.nimbusclient.mod.gui;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Owns the keybind that opens {@link ClickGuiScreen}. */
public final class ClickGui {

    private static KeyBinding openGuiKey;

    private ClickGui() {
    }

    public static void registerKeybind() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.nimbusclient.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.nimbusclient.binds"
        ));
    }

    public static void tick(MinecraftClient client) {
        if (openGuiKey != null && openGuiKey.wasPressed() && client.currentScreen == null) {
            client.setScreen(new ClickGuiScreen());
        }
    }
}
