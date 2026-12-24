package com.nimbusclient.mod.module;

/**
 * Top-level grouping shown as tabs in the ClickGUI, matching section 5 of
 * the project brief.
 */
public enum Category {
    HUD("HUD"),
    PVP("PvP"),
    VISUAL("Visual"),
    QOL("Quality of Life");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
