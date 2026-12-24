package com.nimbusclient.common.config;

/**
 * Minimal, non-secret view of a logged-in account: just enough to show a
 * name/avatar in the UI. Access tokens and refresh tokens never leave the
 * launcher's {@code auth} package and are never put in a class shaped like
 * this one.
 */
public class GameProfile {
    public String minecraftUuid;
    public String username;
    /** Cached URL of the player's current skin, for display only. */
    public String skinUrl;

    public GameProfile() {
    }

    public GameProfile(String minecraftUuid, String username, String skinUrl) {
        this.minecraftUuid = minecraftUuid;
        this.username = username;
        this.skinUrl = skinUrl;
    }
}
