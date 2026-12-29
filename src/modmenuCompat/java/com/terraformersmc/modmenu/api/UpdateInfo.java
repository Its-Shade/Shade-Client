package com.terraformersmc.modmenu.api;

import net.minecraft.network.chat.Component;

/**
 * Minimal MIT-licensed compatibility interface matching TerraformersMC Mod Menu's UpdateInfo.
 */
public interface UpdateInfo {
    boolean isUpdateAvailable();

    default Component getUpdateMessage() {
        return null;
    }

    String getDownloadLink();

    UpdateChannel getUpdateChannel();
}
