package dev.sh1de.bolt.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persistent client-side Meld settings. */
public final class BOLTConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bolt.properties");

    private BOLTConfig() {
    }

    public static void load() {
        Properties properties = new Properties();
        if (Files.exists(FILE)) {
            try (InputStream input = Files.newInputStream(FILE)) {
                properties.load(input);
            } catch (IOException exception) {
                System.err.println("Shade: Could not load config: " + exception.getMessage());
            }
        }

        BOLTClient.removeEatingParticles = getBoolean(properties, "removeEatingParticles", true);
        BOLTClient.removeWindBurstVisuals = getBoolean(properties, "removeWindBurstVisuals", true);
        BOLTClient.soulFireVisualsEnabled = getBoolean(properties, "soulFireVisualsEnabled", true);
        BOLTClient.soulFireRespectLowFire = getBoolean(properties, "soulFireRespectLowFire", true);
        BOLTClient.armorHudEnabled = getBoolean(properties, "armorHudEnabled", true);
        BOLTClient.armorHudDimInMenus = getBoolean(properties, "armorHudDimInMenus", true);
        BOLTClient.totemCounterEnabled = getBoolean(properties, "totemCounterEnabled", true);
        BOLTClient.totemCounterScale = Math.max(0.5, Math.min(1.5, getDouble(properties, "totemCounterScale", 1.0)));
        BOLTClient.totemShowCountText = getBoolean(properties, "totemShowCountText", true);
        BOLTClient.totemColorByAmount = getBoolean(properties, "totemColorByAmount", true);
        BOLTClient.freshArmorHudEnabled = getBoolean(properties, "freshArmorHudEnabled", true);
        BOLTClient.mouseTweaksEnabled = getBoolean(properties, "mouseTweaksEnabled", false);
        BOLTClient.inventoryCrouchEnabled = getBoolean(properties, "inventoryCrouchEnabled", true);
        BOLTClient.glassUiEnabled = getBoolean(properties, "glassUiEnabled", true);
        BOLTClient.uiTheme = Math.max(0, Math.min(2, getInt(properties, "uiTheme", BOLTClient.glassUiEnabled ? 2 : 0)));
        BOLTClient.glassUiEnabled = BOLTClient.uiTheme == 2;
        BOLTClient.glassUiRounded = getBoolean(properties, "glassUiRounded", true);
        BOLTClient.modernTitleScreenEnabled = getBoolean(properties, "modernTitleScreenEnabled", true);
        BOLTClient.titleScreenMode = Math.max(0, Math.min(2,
                getInt(properties, "titleScreenMode", BOLTClient.modernTitleScreenEnabled ? 2 : 0)));
        BOLTClient.modernTitleScreenEnabled = BOLTClient.titleScreenMode != 0;
        BOLTClient.activeProfileSlug = properties.getProperty("activeProfile", "default");
        BOLTClient.titleScreenBlurPanorama = getBoolean(properties, "titleScreenBlurPanorama", true);
        BOLTClient.titleScreenDimStrength = Math.max(0.0, Math.min(0.6, getDouble(properties, "titleScreenDimStrength", 0.30)));
        BOLTClient.smoothFontEnabled = getBoolean(properties, "smoothFontEnabled", true);
        BOLTClient.betterKeybindsEnabled = getBoolean(properties, "betterKeybindsEnabled", true);
        BOLTClient.glassMode = Math.max(0, Math.min(2, getInt(properties, "glassMode", 0)));

        BOLTClient.mapInSlotEnabled = getBoolean(properties, "mapInSlotEnabled", true);
        BOLTClient.boatItemViewEnabled = getBoolean(properties, "boatItemViewEnabled", false);
        BOLTClient.glowingTrimsEnabled = getBoolean(properties, "glowingTrimsEnabled", true);
        BOLTClient.consumableOptimizerEnabled = getBoolean(properties, "consumableOptimizerEnabled", true);
        BOLTClient.clickThroughEnabled = getBoolean(properties, "clickThroughEnabled", true);
        BOLTClient.elytraContrailsEnabled = getBoolean(properties, "elytraContrailsEnabled", true);
        BOLTClient.breakingPlaceEnabled = getBoolean(properties, "breakingPlaceEnabled", true);
        BOLTClient.blockPlaceParticlesEnabled = getBoolean(properties, "blockPlaceParticlesEnabled", true);
        BOLTClient.blockBreakParticlesEnabled = getBoolean(properties, "blockBreakParticlesEnabled", true);
        BOLTClient.betterF1Enabled = getBoolean(properties, "betterF1Enabled", true);
        BOLTClient.nametagLogoEnabled = getBoolean(properties, "nametagLogoEnabled", true);
        BOLTClient.hideSelfNametagEnabled = getBoolean(properties, "hideSelfNametagEnabled", true);
        BOLTClient.fastXpEnabled = getBoolean(properties, "fastXpEnabled", false);
        BOLTClient.favoriteModules.clear();
        String favs = properties.getProperty("favoriteModules", "");
        if (!favs.isBlank()) {
            for (String token : favs.split(",")) {
                String trimmed = token.trim();
                if (!trimmed.isEmpty()) {
                    BOLTClient.favoriteModules.add(trimmed);
                }
            }
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("removeEatingParticles", Boolean.toString(BOLTClient.removeEatingParticles));
        properties.setProperty("removeWindBurstVisuals", Boolean.toString(BOLTClient.removeWindBurstVisuals));
        properties.setProperty("soulFireVisualsEnabled", Boolean.toString(BOLTClient.soulFireVisualsEnabled));
        properties.setProperty("soulFireRespectLowFire", Boolean.toString(BOLTClient.soulFireRespectLowFire));
        properties.setProperty("armorHudEnabled", Boolean.toString(BOLTClient.armorHudEnabled));
        properties.setProperty("armorHudDimInMenus", Boolean.toString(BOLTClient.armorHudDimInMenus));
        properties.setProperty("totemCounterEnabled", Boolean.toString(BOLTClient.totemCounterEnabled));
        properties.setProperty("totemCounterScale", Double.toString(BOLTClient.totemCounterScale));
        properties.setProperty("totemShowCountText", Boolean.toString(BOLTClient.totemShowCountText));
        properties.setProperty("totemColorByAmount", Boolean.toString(BOLTClient.totemColorByAmount));
        properties.setProperty("freshArmorHudEnabled", Boolean.toString(BOLTClient.freshArmorHudEnabled));
        properties.setProperty("mouseTweaksEnabled", Boolean.toString(BOLTClient.mouseTweaksEnabled));
        properties.setProperty("inventoryCrouchEnabled", Boolean.toString(BOLTClient.inventoryCrouchEnabled));
        properties.setProperty("uiTheme", Integer.toString(BOLTClient.uiTheme));
        properties.setProperty("glassUiEnabled", Boolean.toString(BOLTClient.uiTheme == 2));
        properties.setProperty("glassUiRounded", Boolean.toString(BOLTClient.glassUiRounded));
        properties.setProperty("modernTitleScreenEnabled", Boolean.toString(BOLTClient.titleScreenMode != 0));
        properties.setProperty("titleScreenMode", Integer.toString(BOLTClient.titleScreenMode));
        properties.setProperty("activeProfile", BOLTClient.activeProfileSlug == null ? "default" : BOLTClient.activeProfileSlug);
        properties.setProperty("titleScreenBlurPanorama", Boolean.toString(BOLTClient.titleScreenBlurPanorama));
        properties.setProperty("titleScreenDimStrength", Double.toString(BOLTClient.titleScreenDimStrength));
        properties.setProperty("smoothFontEnabled", Boolean.toString(BOLTClient.smoothFontEnabled));
        properties.setProperty("betterKeybindsEnabled", Boolean.toString(BOLTClient.betterKeybindsEnabled));
        properties.setProperty("glassMode", Integer.toString(BOLTClient.glassMode));

        properties.setProperty("mapInSlotEnabled", Boolean.toString(BOLTClient.mapInSlotEnabled));
        properties.setProperty("boatItemViewEnabled", Boolean.toString(BOLTClient.boatItemViewEnabled));
        properties.setProperty("glowingTrimsEnabled", Boolean.toString(BOLTClient.glowingTrimsEnabled));
        properties.setProperty("consumableOptimizerEnabled", Boolean.toString(BOLTClient.consumableOptimizerEnabled));
        properties.setProperty("clickThroughEnabled", Boolean.toString(BOLTClient.clickThroughEnabled));
        properties.setProperty("elytraContrailsEnabled", Boolean.toString(BOLTClient.elytraContrailsEnabled));
        properties.setProperty("breakingPlaceEnabled", Boolean.toString(BOLTClient.breakingPlaceEnabled));
        properties.setProperty("blockPlaceParticlesEnabled", Boolean.toString(BOLTClient.blockPlaceParticlesEnabled));
        properties.setProperty("blockBreakParticlesEnabled", Boolean.toString(BOLTClient.blockBreakParticlesEnabled));
        properties.setProperty("betterF1Enabled", Boolean.toString(BOLTClient.betterF1Enabled));
        properties.setProperty("nametagLogoEnabled", Boolean.toString(BOLTClient.nametagLogoEnabled));
        properties.setProperty("hideSelfNametagEnabled", Boolean.toString(BOLTClient.hideSelfNametagEnabled));

        properties.setProperty("fastXpEnabled", Boolean.toString(BOLTClient.fastXpEnabled));
        properties.setProperty("favoriteModules", String.join(",", BOLTClient.favoriteModules));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Shade client settings");
            }
        } catch (IOException exception) {
            System.err.println("Shade: Could not save config: " + exception.getMessage());
        }
    }

    private static boolean getBoolean(Properties properties, String key, boolean fallback) {
        return Boolean.parseBoolean(properties.getProperty(key, Boolean.toString(fallback)));
    }

    private static int getInt(Properties properties, String key, int fallback) {
        try {
            return Integer.parseInt(properties.getProperty(key, Integer.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double getDouble(Properties properties, String key, double fallback) {
        try {
            return Double.parseDouble(properties.getProperty(key, Double.toString(fallback)));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}

