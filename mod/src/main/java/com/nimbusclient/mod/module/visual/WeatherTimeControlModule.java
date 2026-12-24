package com.nimbusclient.mod.module.visual;

import com.nimbusclient.mod.module.Category;
import com.nimbusclient.mod.module.Module;
import com.nimbusclient.mod.module.Setting;
import net.minecraft.client.option.CloudRenderMode;

import java.util.List;

/**
 * Covers the brief's "custom skies", "weather customization" and "time
 * customization" items as one module, since all three are variations on
 * "change how the sky/world looks or behaves right now".
 * <p>
 * Two different mechanisms are used here, deliberately:
 * <ul>
 *   <li><b>Cloud visibility</b> is a real client-only visual change - it
 *   just flips Minecraft's own existing cloud-rendering option, so it works
 *   everywhere, instantly, with no permissions.</li>
 *   <li><b>Weather and time</b> are server-authoritative game state in
 *   survival, not just a client render setting. A purely client-side
 *   illusion of different weather/time would need to override the world
 *   renderer's sky/precipitation code (deep mixins into {@code WorldRenderer}
 *   whose exact method signatures weren't confirmable without a compiler
 *   here - see the project README), while a reliable, honestly-working
 *   alternative is to send the same {@code /time set} / {@code /weather}
 *   commands any player with permission can already type, just from a
 *   button or keybind instead. That's what this module does; it will say
 *   so (via the normal "Unknown command" / "you do not have permission"
 *   chat feedback the server already gives) if you don't have permission,
 *   rather than silently pretending to change anything.
 * </ul>
 */
public class WeatherTimeControlModule extends Module {

    private final Setting<Boolean> hideClouds = register(Setting.bool("Hide Clouds", "Turns off cloud rendering", false));
    private final Setting<String> weatherPreset = register(Setting.mode("Weather Preset", "Weather to request with the Apply Weather keybind", "clear",
            List.of("clear", "rain", "thunder")));
    private final Setting<String> timePreset = register(Setting.mode("Time Preset", "Time to request with the Apply Time keybind", "day",
            List.of("day", "noon", "night", "midnight")));

    private CloudRenderMode previousCloudMode;

    public WeatherTimeControlModule() {
        super("Sky, Weather & Time", "Client-side cloud control plus quick weather/time commands", Category.VISUAL);
    }

    @Override
    protected void onEnable() {
        if (hideClouds.get()) {
            applyCloudSetting();
        }
    }

    @Override
    protected void onDisable() {
        restoreCloudSetting();
    }

    /** Called by the ClickGUI when the "Hide Clouds" checkbox changes while this module is already enabled. */
    public void onHideCloudsChanged() {
        if (!isEnabled()) {
            return;
        }
        if (hideClouds.get()) {
            applyCloudSetting();
        } else {
            restoreCloudSetting();
        }
    }

    private void applyCloudSetting() {
        if (previousCloudMode == null) {
            previousCloudMode = client.options.getCloudRenderMode().getValue();
        }
        client.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
    }

    private void restoreCloudSetting() {
        if (previousCloudMode != null) {
            client.options.getCloudRenderMode().setValue(previousCloudMode);
            previousCloudMode = null;
        }
    }

    /** Sends the configured weather preset as a chat command; requires server permission (singleplayer cheats or op). */
    public void applyWeather() {
        if (client.player == null) {
            return;
        }
        client.player.networkHandler.sendChatCommand("weather " + weatherPreset.get());
    }

    /** Sends the configured time preset as a chat command; requires server permission (singleplayer cheats or op). */
    public void applyTime() {
        if (client.player == null) {
            return;
        }
        client.player.networkHandler.sendChatCommand("time set " + timePreset.get());
    }
}
