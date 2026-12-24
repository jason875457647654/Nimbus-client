package com.nimbusclient.mod.module;

import com.nimbusclient.mod.module.hud.*;
import com.nimbusclient.mod.module.pvp.*;
import com.nimbusclient.mod.module.qol.*;
import com.nimbusclient.mod.module.visual.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Central registry of every module in the client. Owns the canonical list,
 * grouping by {@link Category} for the ClickGUI, and dispatches the
 * once-per-tick keybind poll.
 */
public final class ModuleManager {

    private static final ModuleManager INSTANCE = new ModuleManager();

    private final Map<String, Module> byName = new LinkedHashMap<>();
    private final Map<Category, List<Module>> byCategory = new EnumMap<>(Category.class);

    private ModuleManager() {
    }

    public static ModuleManager get() {
        return INSTANCE;
    }

    /** Instantiates and registers every built-in module. Called once from the mod entrypoint. */
    public void registerAll() {
        // --- HUD -------------------------------------------------------
        register(new FpsCounterModule());
        register(new CpsCounterModule());
        register(new KeystrokesModule());
        register(new PingDisplayModule());
        register(new CoordinatesModule());
        register(new DirectionIndicatorModule());
        register(new ArmorStatusModule());
        register(new PotionEffectsModule());
        register(new ClockModule());
        register(new StopwatchModule());
        register(new MemoryUsageModule());
        register(new SpeedDisplayModule());
        register(new ComboCounterModule());

        // --- PvP ---------------------------------------------------------
        register(new HitColorModule());
        register(new CustomCrosshairModule());
        register(new ReachDisplayModule());
        register(new AttackIndicatorModule());
        register(new DamageIndicatorsModule());
        register(new BlockInfoModule());
        register(new PerspectiveSettingsModule());

        // --- Visual ------------------------------------------------------
        register(new MotionBlurModule());
        register(new FullbrightModule());
        register(new ZoomModule());
        register(new WeatherTimeControlModule());
        register(new ParticleCustomizationModule());
        register(new AnimationsModule());
        register(new ItemPhysicsModule());

        // --- Quality of life ----------------------------------------------
        register(new ToggleSprintModule());
        register(new ToggleSneakModule());
        register(new AutoGgModule());
        register(new ChatCustomizationModule());
        register(new InventoryImprovementsModule());
        register(new ScreenshotManagementModule());
        register(new WaypointsModule());
    }

    private void register(Module module) {
        byName.put(module.name(), module);
        byCategory.computeIfAbsent(module.category(), c -> new ArrayList<>()).add(module);
    }

    public Collection<Module> all() {
        return byName.values();
    }

    public List<Module> inCategory(Category category) {
        return byCategory.getOrDefault(category, List.of()).stream()
                .sorted(Comparator.comparing(Module::name))
                .toList();
    }

    public Optional<Module> byName(String name) {
        return Optional.ofNullable(byName.get(name));
    }

    /** Called from the client tick event; lets every enabled module poll its keybind. */
    public void tickAllKeybinds() {
        for (Module module : byName.values()) {
            module.tickKeybind();
        }
    }
}
