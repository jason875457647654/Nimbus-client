package com.nimbusclient.mod.network;

import com.nimbusclient.common.config.CosmeticSelection;
import com.nimbusclient.common.util.JsonIO;
import com.nimbusclient.mod.NimbusClientMod;
import net.minecraft.client.MinecraftClient;

import java.nio.file.Path;

/**
 * Reads the cosmetic selection the launcher's Cosmetics page wrote to
 * {@code config/nimbusclient/cosmetics.json} so the rest of the mod can
 * query "what did the local player pick".
 * <p>
 * <b>Scope note:</b> actually showing a cape/wings/emote <i>on other
 * players</i> needs a matching server-side component to relay each
 * player's selection to everyone else on the server - this mod's
 * {@code fabric.mod.json} declares a client-only environment, so it has no
 * such server component, and one isn't included here (that's real,
 * non-trivial extra scope: a server mod jar, a network protocol between
 * them, and a decision about what happens on servers that don't have it).
 * What's implemented now is the local half - loading your own selection and
 * making it available to render in your own cosmetics preview - which is
 * honest, working groundwork rather than a networking layer that was
 * guessed at and never verified.
 */
public final class CosmeticSync {

    private static CosmeticSelection localSelection = new CosmeticSelection();

    private CosmeticSync() {
    }

    public static void init() {
        reload();
    }

    public static void reload() {
        Path path = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("nimbusclient").resolve("cosmetics.json");
        localSelection = JsonIO.readOrDefault(path, CosmeticSelection.class, new CosmeticSelection());
        NimbusClientMod.LOGGER.info("Loaded cosmetic selection: cape={}, wings={}, emotes={}",
                localSelection.capeId, localSelection.wingsId, localSelection.equippedEmotes);
    }

    public static CosmeticSelection localSelection() {
        return localSelection;
    }
}
