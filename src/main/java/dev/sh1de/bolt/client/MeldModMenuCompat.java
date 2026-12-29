package dev.sh1de.bolt.client;

import net.minecraft.client.gui.screens.Screen;
import pl.smpessentials.gui.ModulesScreen;

/** Opens Meld's own module screen; no external Mod Menu dependency is required. */
public final class MeldModMenuCompat {
    private MeldModMenuCompat() {
    }

    public static Screen createModsScreen(Screen previous) {
        return new ModulesScreen(previous, null);
    }
}