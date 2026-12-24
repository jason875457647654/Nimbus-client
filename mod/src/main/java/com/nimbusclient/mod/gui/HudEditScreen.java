package com.nimbusclient.mod.gui;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.ModuleManager;
import com.nimbusclient.mod.module.Setting;
import com.nimbusclient.mod.module.hud.HudModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-screen overlay for repositioning HUD elements by drag - the "Edit
 * HUD" button in {@link ClickGuiScreen} opens this. Every enabled
 * {@code Category.HUD} module gets a draggable handle box at its current
 * X/Y setting; since this class doesn't know each module's actual rendered
 * text size, the handle is a fixed, generously-sized box rather than a
 * pixel-perfect bounding box around the real content - close enough to grab
 * and drag, even if the highlight doesn't exactly hug the text.
 */
public class HudEditScreen extends Screen {

    private static final int HANDLE_W = 110;
    private static final int HANDLE_H = 14;

    private final Screen parent;
    private HudModule dragging;
    private int dragOffsetX, dragOffsetY;

    protected HudEditScreen(Screen parent) {
        super(Text.literal("Edit HUD"));
        this.parent = parent;
    }

    private List<HudModule> hudModules() {
        List<HudModule> result = new ArrayList<>();
        for (var module : ModuleManager.get().inCategory(Category.HUD)) {
            if (module.isEnabled() && module instanceof HudModule hudModule) {
                result.add(hudModule);
            }
        }
        return result;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.drawTextWithShadow(textRenderer, "Drag elements to reposition - Esc to finish", 8, 8, 0xFFE6E6E6);

        for (HudModule module : hudModules()) {
            Setting<Integer> x = module.setting("X Position");
            Setting<Integer> y = module.setting("Y Position");
            int px = x.get();
            int py = y.get();
            boolean hovered = mouseX >= px && mouseX < px + HANDLE_W && mouseY >= py - 2 && mouseY < py + HANDLE_H;
            context.fill(px - 2, py - 2, px + HANDLE_W, py + HANDLE_H, hovered || module == dragging ? 0x6047A1FF : 0x40FFFFFF);
            context.drawBorder(px - 2, py - 2, HANDLE_W + 2, HANDLE_H + 2, 0xFF7F9CFF);
            context.drawTextWithShadow(textRenderer, module.name(), px, py, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (HudModule module : hudModules()) {
                Setting<Integer> x = module.setting("X Position");
                Setting<Integer> y = module.setting("Y Position");
                int px = x.get();
                int py = y.get();
                if (mouseX >= px && mouseX < px + HANDLE_W && mouseY >= py - 2 && mouseY < py + HANDLE_H) {
                    dragging = module;
                    dragOffsetX = (int) mouseX - px;
                    dragOffsetY = (int) mouseY - py;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging != null) {
            Setting<Integer> x = dragging.setting("X Position");
            Setting<Integer> y = dragging.setting("Y Position");
            x.set(Math.max(0, (int) mouseX - dragOffsetX));
            y.set(Math.max(0, (int) mouseY - dragOffsetY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
