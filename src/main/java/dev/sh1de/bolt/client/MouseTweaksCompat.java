package dev.sh1de.bolt.client;

import yalter.mousetweaks.Config;
import yalter.mousetweaks.Main;

/**
 * Controls the merged Mouse Tweaks feature through its public configuration.
 */
public final class MouseTweaksCompat {
    private MouseTweaksCompat() {
    }

    /**
     * Enables or disables all four Mouse Tweaks behaviors as one Meld module.
     *
     * @return true once Mouse Tweaks has initialized and the setting was applied.
     */
    public static boolean apply(boolean enabled) {
        Config config = Main.config;
        if (config == null) {
            return false;
        }

        config.rmbTweak = enabled;
        config.lmbTweakWithItem = enabled;
        config.lmbTweakWithoutItem = enabled;
        config.wheelTweak = enabled;
        config.save();
        return true;
    }
}
