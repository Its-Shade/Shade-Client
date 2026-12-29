package dev.sh1de.bolt;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entry point for Meld.
 *
 * Feature modules will be registered here as they are implemented.
 */
public final class BOLT implements ModInitializer {
    public static final String MOD_ID = "dev_sh1de";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Shade is loading. Vanilla, but better.");
    }
}
