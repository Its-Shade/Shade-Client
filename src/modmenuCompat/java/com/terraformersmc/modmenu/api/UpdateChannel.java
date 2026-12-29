package com.terraformersmc.modmenu.api;

/**
 * Minimal MIT-licensed compatibility enum matching TerraformersMC Mod Menu's UpdateChannel.
 */
public enum UpdateChannel {
    ALPHA,
    BETA,
    RELEASE;

    public static UpdateChannel getUserPreference() {
        return RELEASE;
    }
}
