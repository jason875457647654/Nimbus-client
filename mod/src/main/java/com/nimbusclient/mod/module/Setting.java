package com.nimbusclient.mod.module;

import java.util.List;
import java.util.function.Supplier;

/**
 * A single configurable value belonging to a {@link Module}. One class
 * covers every setting kind the ClickGUI needs to render (toggle, slider,
 * color picker, dropdown) so the GUI layer can be written generically
 * against {@code Setting<?>} instead of one widget class per type.
 *
 * @param <T> the Java type of the value this setting holds.
 */
public class Setting<T> {

    public enum Kind { BOOLEAN, SLIDER_INT, SLIDER_FLOAT, COLOR, MODE, KEYBIND }

    private final String name;
    private final String description;
    private final Kind kind;
    private T value;
    private final T defaultValue;

    // Slider bounds (ignored for other kinds)
    private final double min;
    private final double max;
    private final double step;

    // Mode options (ignored for other kinds)
    private final List<String> modeOptions;

    // Visibility predicate - lets a setting hide itself when irrelevant,
    // e.g. "blur radius" only matters when "custom crosshair" shape is "ring".
    private Supplier<Boolean> visiblePredicate = () -> true;

    private Setting(String name, String description, Kind kind, T value,
                     double min, double max, double step, List<String> modeOptions) {
        this.name = name;
        this.description = description;
        this.kind = kind;
        this.value = value;
        this.defaultValue = value;
        this.min = min;
        this.max = max;
        this.step = step;
        this.modeOptions = modeOptions;
    }

    public static Setting<Boolean> bool(String name, String description, boolean def) {
        return new Setting<>(name, description, Kind.BOOLEAN, def, 0, 0, 0, null);
    }

    public static Setting<Integer> sliderInt(String name, String description, int def, int min, int max) {
        return new Setting<>(name, description, Kind.SLIDER_INT, def, min, max, 1, null);
    }

    public static Setting<Double> sliderFloat(String name, String description, double def, double min, double max, double step) {
        return new Setting<>(name, description, Kind.SLIDER_FLOAT, def, min, max, step, null);
    }

    public static Setting<Integer> color(String name, String description, int argbDefault) {
        return new Setting<>(name, description, Kind.COLOR, argbDefault, 0, 0, 0, null);
    }

    public static Setting<String> mode(String name, String description, String def, List<String> options) {
        return new Setting<>(name, description, Kind.MODE, def, 0, 0, 0, options);
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public Kind kind() {
        return kind;
    }

    public T get() {
        return value;
    }

    public void set(T value) {
        this.value = value;
    }

    public T defaultValue() {
        return defaultValue;
    }

    public void resetToDefault() {
        this.value = defaultValue;
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public double step() {
        return step;
    }

    public List<String> modeOptions() {
        return modeOptions;
    }

    public Setting<T> visibleIf(Supplier<Boolean> predicate) {
        this.visiblePredicate = predicate;
        return this;
    }

    public boolean isVisible() {
        return visiblePredicate.get();
    }
}
