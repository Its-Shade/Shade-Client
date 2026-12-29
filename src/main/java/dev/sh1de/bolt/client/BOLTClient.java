package dev.sh1de.bolt.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

public final class BOLTClient implements ClientModInitializer {
    public static boolean removeEatingParticles = true;
    public static boolean removeWindBurstVisuals = true;
    public static boolean soulFireVisualsEnabled = true;
    public static boolean soulFireRespectLowFire = true;
    public static boolean soulFireBurning = false;
    public static boolean armorHudEnabled = true;
    public static boolean armorHudDimInMenus = true;
    public static boolean totemCounterEnabled = true;
    public static double totemCounterScale = 1.0;
    public static boolean totemShowCountText = true;
    public static boolean totemColorByAmount = true;
    public static boolean totemPopEnabled = true;
    public static double totemPopScale = 1.0;
    public static double totemPopYOffset = 0.0;
    public static boolean freshArmorHudEnabled = true;
    public static boolean mouseTweaksEnabled = false;
    public static boolean inventoryCrouchEnabled = true;
    public static boolean inventoryCrouchWasSneaking = false;

    public static boolean mapInSlotEnabled = true;
    public static boolean noSignGuiEnabled = false;
    public static boolean boatItemViewEnabled = false;
    public static boolean glowingTrimsEnabled = true;
    public static boolean consumableOptimizerEnabled = true;
    public static boolean clickThroughEnabled = true;
    public static boolean elytraContrailsEnabled = true;
    public static boolean breakingPlaceEnabled = true;
    public static boolean blockPlaceParticlesEnabled = true;
    public static boolean blockBreakParticlesEnabled = true;
    public static final ThreadLocal<Boolean> allowPlaceParticles = ThreadLocal.withInitial(() -> Boolean.FALSE);
    public static boolean betterF1Enabled = true;
    public static boolean nametagLogoEnabled = true;
    public static boolean hideSelfNametagEnabled = true;

    public static boolean fastXpEnabled = false;
    public static final java.util.Set<String> favoriteModules = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** 0 = Default (Vanilla Grey), 1 = Dark (Opaque Charcoal), 2 = Glass UI (Translucent Frosted). */
    public static int uiTheme = 2;
    public static boolean glassUiEnabled = true;
    public static boolean glassUiRounded = true;
    public static boolean modernTitleScreenEnabled = true;
    /** 0 = Vanilla, 1 = V1 (classic modern), 2 = V2 (Phase 7 redesigned panorama). */
    public static int titleScreenMode = 2;
    public static String activeProfileSlug = "default";
    public static boolean titleScreenBlurPanorama = true;
    public static double titleScreenDimStrength = 0.30;
    public static boolean smoothFontEnabled = true;
    public static boolean betterKeybindsEnabled = true;
    /** 0 = Off, 1 = Connected Glass, 2 = Clean Connected Glass. */
    public static int glassMode = 0;

    private static boolean mouseTweaksSettingApplied;

    @Override
    public void onInitializeClient() {
        BOLTConfig.load();
        MeldKeybinds.load();
        me.coolaid.nosigngui.NoSignGUI.init(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        noSignGuiEnabled = !me.coolaid.nosigngui.NoSignGUI.isSignGuiEnabled();

        // Initialize the merged SMP Essentials systems before registering Meld modules.
        new pl.smpessentials.SMPEssentials().onInitializeClient();
        // Server List module remains enabled by default.
        cc.cassian.clickthrough.config.ModLists.loadLists();
        MeldTexturePackModules.register();
        dev.sh1de.bolt.waypoints.ShadeWaypoints.register();
        ShadeUsers.init();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(
                client -> ShadeUsers.shutdown());
        dev.sh1de.bolt.gui.MeldShadeProfiles.ensureInitialized();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> {
                    MeldQuickPlay.recordCurrentSession(client);
                    dev.sh1de.bolt.waypoints.ShadeWaypoints.onJoin(client);
                    ShadeUsers.onJoin(client);
                });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> {
                    dev.sh1de.bolt.waypoints.ShadeWaypoints.onDisconnect();
                    ShadeUsers.onDisconnect();
                });



        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bolt", "totem_counter"),
                TotemCounterRenderer::render);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("dev_sh1de", "spear_damage"),
                SpearDamageHud::render);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("dev_sh1de", "waypoints"),
                dev.sh1de.bolt.waypoints.ShadeWaypointRenderer::render);

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            updateSoulFireState(client);
            FastXpModule.tick(client);
            TotemCounterRenderer.update(client);
            MeldKeybinds.tick(client);
            MeldMenuScale.tick(client);
            dev.sh1de.bolt.waypoints.ShadeWaypoints.tick(client);
            ShadeUsers.tick(client);
            if (!mouseTweaksSettingApplied) {
                mouseTweaksSettingApplied = MouseTweaksCompat.apply(mouseTweaksEnabled);
            }
        });
    }

    public static void setMouseTweaksEnabled(boolean enabled) {
        mouseTweaksEnabled = enabled;
        mouseTweaksSettingApplied = MouseTweaksCompat.apply(enabled);
        saveSettings();
    }

    public static void saveSettings() {
        BOLTConfig.save();
    }

    public static boolean isFavoriteModule(String moduleId) {
        return moduleId != null && favoriteModules.contains(moduleId);
    }

    public static boolean toggleFavoriteModule(String moduleId) {
        if (moduleId == null || moduleId.isEmpty()) return false;
        boolean added;
        if (!favoriteModules.remove(moduleId)) {
            favoriteModules.add(moduleId);
            added = true;
        } else {
            added = false;
        }
        saveSettings();
        return added;
    }

    private static void updateSoulFireState(net.minecraft.client.Minecraft client) {
        if (!soulFireVisualsEnabled || client.player == null || client.level == null) {
            soulFireBurning = false;
            return;
        }
        if (!client.player.isOnFire()) {
            soulFireBurning = false;
            return;
        }

        var box = client.player.getBoundingBox().inflate(0.02);
        boolean touchingSoulFire = false;
        boolean touchingNormalFire = false;
        int minX = (int) Math.floor(box.minX);
        int minY = (int) Math.floor(box.minY);
        int minZ = (int) Math.floor(box.minZ);
        int maxX = (int) Math.floor(box.maxX);
        int maxY = (int) Math.floor(box.maxY);
        int maxZ = (int) Math.floor(box.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    var block = client.level.getBlockState(new BlockPos(x, y, z)).getBlock();
                    if (block == Blocks.SOUL_FIRE || block == Blocks.SOUL_CAMPFIRE) {
                        touchingSoulFire = true;
                    } else if (block == Blocks.FIRE || block == Blocks.CAMPFIRE) {
                        touchingNormalFire = true;
                    }
                }
            }
        }
        if (touchingSoulFire) {
            soulFireBurning = true;
        } else if (touchingNormalFire) {
            soulFireBurning = false;
        }
    }
}


