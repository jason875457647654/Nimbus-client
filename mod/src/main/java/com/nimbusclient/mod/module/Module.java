package com.nimbusclient.mod.module;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Base class for every toggleable feature ("module", in Lunar/Feather
 * terminology) the client ships. A module is: a name, a category, a list of
 * {@link Setting}s the ClickGUI renders automatically, an on/off state with
 * an optional keybind, and two lifecycle hooks ({@link #onEnable()} /
 * {@link #onDisable()}).
 * <p>
 * Subclasses that need to run logic every tick or every frame should
 * register their own listener in {@link #onEnable()} and remove it in
 * {@link #onDisable()} (helpers for this are in {@code event.NimbusEvents}),
 * rather than polling a static "is enabled" flag from a central loop - that
 * keeps disabled modules at effectively zero cost.
 */
public abstract class Module {

    protected final MinecraftClient client = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final Map<String, Setting<?>> settings = new LinkedHashMap<>();
    private boolean enabled;
    private KeyBinding keyBinding;

    protected Module(String name, String description, Category category) {
        this(name, description, category, false);
    }

    protected Module(String name, String description, Category category, boolean enabledByDefault) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = enabledByDefault;
    }

    /** Registers an unbound-by-default keybind that toggles this module. */
    protected void registerToggleKeybind(String translationKey) {
        this.keyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                translationKey,
                InputUtil.Type.KEYSYM,
                InputUtil.UNKNOWN_KEY.getCode(),
                "category.nimbusclient.binds"
        ));
    }

    protected <T> Setting<T> register(Setting<T> setting) {
        settings.put(setting.name(), setting);
        return setting;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public Category category() {
        return category;
    }

    public List<Setting<?>> settings() {
        return new ArrayList<>(settings.values());
    }

    @SuppressWarnings("unchecked")
    public <T> Setting<T> setting(String name) {
        return (Setting<T>) settings.get(name);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public KeyBinding keyBinding() {
        return keyBinding;
    }

    /** Called once per client tick while the module is enabled, if it polls its keybind. */
    public void tickKeybind() {
        if (keyBinding != null && keyBinding.wasPressed()) {
            toggle();
        }
    }

    /** Called exactly once, the moment the module transitions from off to on. */
    protected void onEnable() {
    }

    /** Called exactly once, the moment the module transitions from on to off. */
    protected void onDisable() {
    }
}
