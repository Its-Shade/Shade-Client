package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/**
 * Minimal MIT-licensed compatibility interface matching TerraformersMC Mod Menu's ConfigScreenFactory.
 */
@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
