package com.nimbusclient.mod.gui;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.ModuleManager;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The main settings window (bound to Right Shift by default). Deliberately
 * hand-rolled rather than built from vanilla's heavier widget classes, so
 * every row (toggle / slider / color / mode-cycle) is just a rectangle this
 * class knows how to draw and hit-test itself - fewer moving parts to get
 * wrong without being able to compile-check it here.
 */
public class ClickGuiScreen extends Screen {

    private static final int WINDOW_W = 520;
    private static final int WINDOW_H = 340;
    private static final int TAB_W = 110;
    private static final int LIST_W = 170;
    private static final int ROW_H = 18;
    private static final int HEADER_H = 28;

    private static final int COLOR_BG = 0xE0141414;
    private static final int COLOR_PANEL = 0xE01C1C22;
    private static final int COLOR_ACCENT = 0xFF7F9CFF;
    private static final int COLOR_TEXT = 0xFFE6E6E6;
    private static final int COLOR_TEXT_DIM = 0xFF9A9AA5;

    private int windowX, windowY;
    private Category selectedCategory = Category.HUD;
    private Module selectedModule;
    private String search = "";
    private boolean searchFocused;

    private Setting<?> draggingSlider;
    private Setting<?> openColorPopup;
    private Setting<?> listeningForKeybind;

    public ClickGuiScreen() {
        super(Text.literal("Nimbus Client"));
    }

    @Override
    protected void init() {
        windowX = (this.width - WINDOW_W) / 2;
        windowY = (this.height - WINDOW_H) / 2;
        if (selectedModule == null) {
            List<Module> inCat = ModuleManager.get().inCategory(selectedCategory);
            if (!inCat.isEmpty()) {
                selectedModule = inCat.get(0);
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x50000000);
        context.fill(windowX, windowY, windowX + WINDOW_W, windowY + WINDOW_H, COLOR_BG);
        context.drawBorder(windowX, windowY, WINDOW_W, WINDOW_H, 0xFF3A3A46);

        context.drawTextWithShadow(textRenderer, "NIMBUS CLIENT", windowX + 10, windowY + 10, COLOR_ACCENT);
        String editHudLabel = "[ Edit HUD ]";
        context.drawTextWithShadow(textRenderer, editHudLabel, windowX + WINDOW_W - textRenderer.getWidth(editHudLabel) - 10, windowY + 10, COLOR_TEXT_DIM);

        renderTabs(context, mouseX, mouseY);
        renderModuleList(context, mouseX, mouseY);
        renderSettingsPanel(context, mouseX, mouseY);
    }

    // ------------------------------------------------------------------
    // Category tabs (left column)
    // ------------------------------------------------------------------

    private int tabY(int index) {
        return windowY + HEADER_H + index * ROW_H;
    }

    private void renderTabs(DrawContext context, int mouseX, int mouseY) {
        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            Category category = categories[i];
            int y = tabY(i);
            boolean selected = category == selectedCategory;
            boolean hovered = isHovered(mouseX, mouseY, windowX, y, TAB_W, ROW_H);
            if (selected) {
                context.fill(windowX, y, windowX + TAB_W, y + ROW_H, 0x30FFFFFF);
            } else if (hovered) {
                context.fill(windowX, y, windowX + TAB_W, y + ROW_H, 0x18FFFFFF);
            }
            context.drawTextWithShadow(textRenderer, category.displayName(), windowX + 8, y + 5,
                    selected ? COLOR_ACCENT : COLOR_TEXT);
        }
    }

    // ------------------------------------------------------------------
    // Module list (middle column)
    // ------------------------------------------------------------------

    private int listX() {
        return windowX + TAB_W;
    }

    private List<Module> filteredModules() {
        List<Module> all = ModuleManager.get().inCategory(selectedCategory);
        if (search.isBlank()) {
            return all;
        }
        String needle = search.toLowerCase();
        return all.stream().filter(m -> m.name().toLowerCase().contains(needle)).toList();
    }

    private void renderModuleList(DrawContext context, int mouseX, int mouseY) {
        int x = listX();
        context.fill(x, windowY + HEADER_H, x + LIST_W, windowY + WINDOW_H, 0x18000000);

        String searchLabel = search.isEmpty() && !searchFocused ? "Search..." : search;
        int searchColor = search.isEmpty() && !searchFocused ? COLOR_TEXT_DIM : COLOR_TEXT;
        context.fill(x + 4, windowY + HEADER_H + 4, x + LIST_W - 4, windowY + HEADER_H + 16, 0x30FFFFFF);
        context.drawTextWithShadow(textRenderer, searchLabel, x + 8, windowY + HEADER_H + 7, searchColor);

        List<Module> modules = filteredModules();
        int listTop = windowY + HEADER_H + 20;
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int y = listTop + i * ROW_H;
            boolean hovered = isHovered(mouseX, mouseY, x, y, LIST_W, ROW_H);
            boolean selected = module == selectedModule;
            if (selected) {
                context.fill(x, y, x + LIST_W, y + ROW_H, 0x30FFFFFF);
            } else if (hovered) {
                context.fill(x, y, x + LIST_W, y + ROW_H, 0x18FFFFFF);
            }

            // Checkbox
            int boxSize = 10;
            int boxX = x + 6;
            int boxY = y + (ROW_H - boxSize) / 2;
            context.fill(boxX, boxY, boxX + boxSize, boxY + boxSize, module.isEnabled() ? COLOR_ACCENT : 0x50FFFFFF);
            context.drawBorder(boxX, boxY, boxSize, boxSize, 0xFF000000);

            context.drawTextWithShadow(textRenderer, module.name(), boxX + boxSize + 6, y + 5, COLOR_TEXT);
        }
    }

    // ------------------------------------------------------------------
    // Settings panel (right column)
    // ------------------------------------------------------------------

    private int panelX() {
        return listX() + LIST_W;
    }

    private int panelWidth() {
        return WINDOW_W - TAB_W - LIST_W;
    }

    private void renderSettingsPanel(DrawContext context, int mouseX, int mouseY) {
        int x = panelX();
        int w = panelWidth();
        context.fill(x, windowY + HEADER_H, x + w, windowY + WINDOW_H, 0x10000000);

        if (selectedModule == null) {
            return;
        }

        context.drawTextWithShadow(textRenderer, selectedModule.name(), x + 10, windowY + HEADER_H + 6, COLOR_ACCENT);
        context.drawTextWithShadow(textRenderer, selectedModule.description(), x + 10, windowY + HEADER_H + 18, COLOR_TEXT_DIM);

        List<Setting<?>> settings = selectedModule.settings().stream().filter(Setting::isVisible).toList();
        int rowY = windowY + HEADER_H + 36;
        int rowX = x + 10;
        int rowW = w - 20;

        for (Setting<?> setting : settings) {
            renderSettingRow(context, setting, rowX, rowY, rowW, mouseX, mouseY);
            rowY += ROW_H + 6;

            if (setting == openColorPopup) {
                rowY += renderColorPopup(context, setting, rowX, rowY, rowW, mouseX, mouseY) + 4;
            }
        }
    }

    private void renderSettingRow(DrawContext context, Setting<?> setting, int x, int y, int w, int mouseX, int mouseY) {
        switch (setting.kind()) {
            case BOOLEAN -> {
                boolean value = (Boolean) setting.get();
                int boxSize = 10;
                context.fill(x, y + 2, x + boxSize, y + 2 + boxSize, value ? COLOR_ACCENT : 0x50FFFFFF);
                context.drawBorder(x, y + 2, boxSize, boxSize, 0xFF000000);
                context.drawTextWithShadow(textRenderer, setting.name(), x + boxSize + 6, y, COLOR_TEXT);
            }
            case SLIDER_INT, SLIDER_FLOAT -> {
                double fraction = sliderFraction(setting);
                context.drawTextWithShadow(textRenderer, setting.name() + ": " + formatSliderValue(setting), x, y, COLOR_TEXT);
                int trackY = y + 12;
                context.fill(x, trackY, x + w, trackY + 3, 0x50FFFFFF);
                int handleX = x + (int) (fraction * w);
                context.fill(handleX - 2, trackY - 2, handleX + 2, trackY + 5, COLOR_ACCENT);
            }
            case COLOR -> {
                int argb = (Integer) setting.get();
                context.drawTextWithShadow(textRenderer, setting.name(), x, y, COLOR_TEXT);
                int swatchX = x + w - 20;
                context.fill(swatchX, y - 2, swatchX + 18, y + 12, argb);
                context.drawBorder(swatchX, y - 2, 18, 14, 0xFF000000);
            }
            case MODE -> {
                String value = (String) setting.get();
                context.drawTextWithShadow(textRenderer, setting.name() + ": < " + value + " >", x, y, COLOR_TEXT);
            }
            case KEYBIND -> {
                boolean listening = setting == listeningForKeybind;
                context.drawTextWithShadow(textRenderer, setting.name() + ": " + (listening ? "..." : String.valueOf(setting.get())), x, y, COLOR_TEXT);
            }
        }
    }

    /** Draws an inline R/G/B/A slider popup under a color setting; returns the height it used. */
    private int renderColorPopup(DrawContext context, Setting<?> setting, int x, int y, int w, int mouseX, int mouseY) {
        @SuppressWarnings("unchecked")
        Setting<Integer> colorSetting = (Setting<Integer>) setting;
        int argb = colorSetting.get();
        String[] labels = {"A", "R", "G", "B"};
        int[] components = {(argb >>> 24) & 0xFF, (argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF};

        int rowHeight = 14;
        for (int i = 0; i < 4; i++) {
            int rowY = y + i * rowHeight;
            double fraction = components[i] / 255.0;
            context.drawTextWithShadow(textRenderer, labels[i], x, rowY, COLOR_TEXT_DIM);
            int trackX = x + 14;
            int trackW = w - 14;
            context.fill(trackX, rowY + 4, trackX + trackW, rowY + 7, 0x50FFFFFF);
            int handleX = trackX + (int) (fraction * trackW);
            context.fill(handleX - 2, rowY + 2, handleX + 2, rowY + 9, COLOR_ACCENT);
        }
        return 4 * rowHeight;
    }

    private double sliderFraction(Setting<?> setting) {
        double value = ((Number) setting.get()).doubleValue();
        return (value - setting.min()) / (setting.max() - setting.min());
    }

    private String formatSliderValue(Setting<?> setting) {
        return setting.kind() == Setting.Kind.SLIDER_FLOAT
                ? String.format("%.2f", (Double) setting.get())
                : String.valueOf(setting.get());
    }

    private boolean isHovered(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    // ------------------------------------------------------------------
    // Input handling
    // ------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        // Edit HUD button
        String editHudLabel = "[ Edit HUD ]";
        int editHudX = windowX + WINDOW_W - textRenderer.getWidth(editHudLabel) - 10;
        if (isHovered((int) mouseX, (int) mouseY, editHudX, windowY + 8, textRenderer.getWidth(editHudLabel), 10)) {
            this.client.setScreen(new HudEditScreen(this));
            return true;
        }

        // Tabs
        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            if (isHovered((int) mouseX, (int) mouseY, windowX, tabY(i), TAB_W, ROW_H)) {
                selectedCategory = categories[i];
                List<Module> inCat = ModuleManager.get().inCategory(selectedCategory);
                selectedModule = inCat.isEmpty() ? null : inCat.get(0);
                return true;
            }
        }

        int x = listX();
        // Search box
        if (isHovered((int) mouseX, (int) mouseY, x + 4, windowY + HEADER_H + 4, LIST_W - 8, 12)) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        // Module rows
        List<Module> modules = filteredModules();
        int listTop = windowY + HEADER_H + 20;
        for (int i = 0; i < modules.size(); i++) {
            int y = listTop + i * ROW_H;
            if (isHovered((int) mouseX, (int) mouseY, x, y, LIST_W, ROW_H)) {
                Module module = modules.get(i);
                int boxX = x + 6;
                int boxY = y + (ROW_H - 10) / 2;
                if (isHovered((int) mouseX, (int) mouseY, boxX, boxY, 10, 10)) {
                    module.toggle();
                } else {
                    selectedModule = module;
                }
                return true;
            }
        }

        // Settings rows
        if (selectedModule != null && handleSettingsClick(mouseX, mouseY)) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleSettingsClick(double mouseX, double mouseY) {
        int x = panelX() + 10;
        int w = panelWidth() - 20;
        int rowY = windowY + HEADER_H + 36;

        for (Setting<?> setting : selectedModule.settings()) {
            if (!setting.isVisible()) {
                continue;
            }
            boolean clickedRow = isHovered((int) mouseX, (int) mouseY, x, rowY, w, ROW_H);

            switch (setting.kind()) {
                case BOOLEAN -> {
                    if (clickedRow) {
                        @SuppressWarnings("unchecked")
                        Setting<Boolean> bool = (Setting<Boolean>) setting;
                        bool.set(!bool.get());
                        notifyModuleSettingChanged();
                        return true;
                    }
                }
                case SLIDER_INT, SLIDER_FLOAT -> {
                    if (clickedRow) {
                        draggingSlider = setting;
                        applySliderDrag(setting, mouseX, x, w);
                        return true;
                    }
                }
                case COLOR -> {
                    if (clickedRow) {
                        openColorPopup = (openColorPopup == setting) ? null : setting;
                        return true;
                    }
                    if (setting == openColorPopup) {
                        int popupHeight = 4 * 14;
                        if (mouseY >= rowY + ROW_H + 6 && mouseY < rowY + ROW_H + 6 + popupHeight) {
                            handleColorPopupClick(setting, mouseX, mouseY, x, rowY + ROW_H + 6, w);
                            return true;
                        }
                    }
                }
                case MODE -> {
                    if (clickedRow) {
                        @SuppressWarnings("unchecked")
                        Setting<String> mode = (Setting<String>) setting;
                        List<String> options = mode.modeOptions();
                        int idx = options.indexOf(mode.get());
                        mode.set(options.get((idx + 1) % options.size()));
                        notifyModuleSettingChanged();
                        return true;
                    }
                }
                case KEYBIND -> {
                    if (clickedRow) {
                        listeningForKeybind = setting;
                        return true;
                    }
                }
            }

            rowY += ROW_H + 6;
            if (setting == openColorPopup) {
                rowY += 4 * 14 + 4;
            }
        }
        return false;
    }

    private void handleColorPopupClick(Setting<?> setting, double mouseX, double mouseY, int x, int popupY, int w) {
        @SuppressWarnings("unchecked")
        Setting<Integer> colorSetting = (Setting<Integer>) setting;
        int row = (int) ((mouseY - popupY) / 14);
        row = Math.max(0, Math.min(3, row));
        int trackX = x + 14;
        int trackW = w - 14;
        double fraction = Math.max(0, Math.min(1, (mouseX - trackX) / trackW));
        int newComponent = (int) Math.round(fraction * 255);

        int argb = colorSetting.get();
        int a = (argb >>> 24) & 0xFF, r = (argb >>> 16) & 0xFF, g = (argb >>> 8) & 0xFF, b = argb & 0xFF;
        switch (row) {
            case 0 -> a = newComponent;
            case 1 -> r = newComponent;
            case 2 -> g = newComponent;
            case 3 -> b = newComponent;
        }
        colorSetting.set((a << 24) | (r << 16) | (g << 8) | b);
    }

    private void applySliderDrag(Setting<?> setting, double mouseX, int x, int w) {
        double fraction = Math.max(0, Math.min(1, (mouseX - x) / (double) w));
        double raw = setting.min() + fraction * (setting.max() - setting.min());
        if (setting.kind() == Setting.Kind.SLIDER_INT) {
            @SuppressWarnings("unchecked")
            Setting<Integer> intSetting = (Setting<Integer>) setting;
            double step = setting.step();
            int stepped = (int) Math.round(raw / step) * (int) step;
            intSetting.set(stepped);
        } else {
            @SuppressWarnings("unchecked")
            Setting<Double> doubleSetting = (Setting<Double>) setting;
            double step = setting.step();
            double stepped = step > 0 ? Math.round(raw / step) * step : raw;
            doubleSetting.set(stepped);
        }
        notifyModuleSettingChanged();
    }

    /** A few modules re-apply a vanilla option live when one of their settings changes; see their class docs. */
    private void notifyModuleSettingChanged() {
        if (selectedModule instanceof com.nimbusclient.mod.module.visual.ParticleCustomizationModule particles) {
            particles.onDensityChanged();
        } else if (selectedModule instanceof com.nimbusclient.mod.module.visual.WeatherTimeControlModule sky) {
            sky.onHideCloudsChanged();
        } else if (selectedModule instanceof com.nimbusclient.mod.module.qol.ChatCustomizationModule chat) {
            chat.apply();
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingSlider != null) {
            int x = panelX() + 10;
            int w = panelWidth() - 20;
            applySliderDrag(draggingSlider, mouseX, x, w);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingSlider = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused) {
            search += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningForKeybind != null) {
            listeningForKeybind = null;
            return true;
        }
        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchFocused = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
