package com.nimbusclient.mod.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.nimbusclient.common.util.JsonIO;
import com.nimbusclient.mod.NimbusClientMod;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.ModuleManager;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists every module's enabled state, keybind and settings to
 * {@code <gameDir>/config/nimbusclient/modules.json}. One flat JSON object
 * keyed by module name keeps the format easy to hand-edit or diff, which
 * matters for a config people will back up/share between profiles via the
 * launcher's modpack export.
 */
public final class ModuleConfigIO {

    private ModuleConfigIO() {
    }

    private static Path configPath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("nimbusclient").resolve("modules.json");
    }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Module module : ModuleManager.get().all()) {
            JsonObject moduleJson = new JsonObject();
            moduleJson.addProperty("enabled", module.isEnabled());
            if (module.keyBinding() != null) {
                moduleJson.addProperty("key", module.keyBinding().getBoundKeyTranslationKey());
                moduleJson.addProperty("keyCode", module.keyBinding().getDefaultKey().getCode());
            }
            JsonObject settingsJson = new JsonObject();
            for (Setting<?> setting : module.settings()) {
                settingsJson.add(setting.name(), toJsonPrimitive(setting));
            }
            moduleJson.add("settings", settingsJson);
            root.add(module.name(), moduleJson);
        }

        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, JsonIO.GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            NimbusClientMod.LOGGER.error("Failed to save module config", e);
        }
    }

    public static void load() {
        Path path = configPath();
        if (!Files.isRegularFile(path)) {
            return;
        }

        JsonObject root;
        try {
            root = JsonIO.GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), JsonObject.class);
        } catch (IOException | RuntimeException e) {
            NimbusClientMod.LOGGER.error("Failed to load module config, using defaults", e);
            return;
        }
        if (root == null) {
            return;
        }

        for (Module module : ModuleManager.get().all()) {
            if (!root.has(module.name())) {
                continue;
            }
            JsonObject moduleJson = root.getAsJsonObject(module.name());

            if (moduleJson.has("enabled") && moduleJson.get("enabled").getAsBoolean()) {
                // setEnabled (not the field directly) so onEnable() hooks still run.
                module.setEnabled(true);
            }

            if (moduleJson.has("keyCode") && module.keyBinding() != null) {
                int code = moduleJson.get("keyCode").getAsInt();
                module.keyBinding().setBoundKey(InputUtil.Type.KEYSYM.createFromCode(code));
                KeyBinding.updateKeysByCode();
            }

            if (moduleJson.has("settings")) {
                JsonObject settingsJson = moduleJson.getAsJsonObject("settings");
                for (Setting<?> setting : module.settings()) {
                    if (settingsJson.has(setting.name())) {
                        applyJsonPrimitive(setting, settingsJson.get(setting.name()).getAsJsonPrimitive());
                    }
                }
            }
        }
    }

    private static JsonPrimitive toJsonPrimitive(Setting<?> setting) {
        return switch (setting.kind()) {
            case BOOLEAN -> new JsonPrimitive((Boolean) setting.get());
            case SLIDER_INT, COLOR -> new JsonPrimitive((Integer) setting.get());
            case SLIDER_FLOAT -> new JsonPrimitive((Double) setting.get());
            case MODE -> new JsonPrimitive((String) setting.get());
            case KEYBIND -> new JsonPrimitive(String.valueOf(setting.get()));
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applyJsonPrimitive(Setting<?> setting, JsonPrimitive value) {
        Setting raw = setting;
        switch (setting.kind()) {
            case BOOLEAN -> raw.set(value.getAsBoolean());
            case SLIDER_INT, COLOR -> raw.set(value.getAsInt());
            case SLIDER_FLOAT -> raw.set(value.getAsDouble());
            case MODE -> raw.set(value.getAsString());
            case KEYBIND -> {
                // Keybind display values aren't restored from here - the real
                // keybind is persisted via Minecraft's own options.txt through
                // KeyBinding.setBoundKey above.
            }
        }
    }
}
