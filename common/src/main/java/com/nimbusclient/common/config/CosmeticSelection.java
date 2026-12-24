package com.nimbusclient.common.config;

import java.util.ArrayList;
import java.util.List;

/**
 * The player's chosen cosmetics. Written by the launcher's Cosmetics page to
 * {@code <gameDir>/config/nimbusclient/cosmetics.json}, and read by the mod
 * at startup so it can advertise the selection over the Nimbus cosmetics
 * network channel (see {@code com.nimbusclient.mod.network.CosmeticSync}).
 * <p>
 * Cosmetics are only ever rendered on a given viewer's screen if <b>both</b>
 * the wearer and the viewer are running the mod and the cosmetics channel
 * handshake succeeds - nothing here is visible to vanilla clients or to
 * servers that don't have the mod, by design (see section 4 "Cosmetics" of
 * the project brief: cosmetics must only show when the infrastructure on
 * both ends actually supports it).
 */
public class CosmeticSelection {
    public String capeId = "none";
    public String wingsId = "none";
    public List<String> equippedEmotes = new ArrayList<>();
}
