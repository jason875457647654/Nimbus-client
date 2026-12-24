package com.nimbusclient.mod.module.hud;

import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.gui.DrawContext;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ClockModule extends HudModule {

    private final Setting<Boolean> use24h = register(Setting.bool("24-Hour Format", "Use a 24-hour clock instead of AM/PM", true));

    public ClockModule() {
        super("Clock", "Shows the current real-world time", 4, 124);
    }

    @Override
    protected void renderContent(DrawContext context, float tickDelta, int x, int y, int color) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(use24h.get() ? "HH:mm:ss" : "hh:mm:ss a");
        drawLine(context, LocalTime.now().format(formatter), x, y, color);
    }
}
