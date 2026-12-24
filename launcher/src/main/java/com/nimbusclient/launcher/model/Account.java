package com.nimbusclient.launcher.model;

/**
 * A logged-in Microsoft/Minecraft account. {@code microsoftRefreshToken} is
 * the only long-lived secret kept at rest (it's what lets "Remember me"
 * work without asking for a sign-in every launch); the short-lived Xbox/XSTS
 * tokens are never persisted, only kept in memory for the duration of a
 * single sign-in flow.
 */
public class Account {
    public String minecraftUuid;
    public String username;
    public String skinUrl;
    public String microsoftRefreshToken;
    public long addedAtEpochMillis = System.currentTimeMillis();
}
