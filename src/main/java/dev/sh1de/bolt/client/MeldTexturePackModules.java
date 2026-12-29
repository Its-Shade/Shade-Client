package dev.sh1de.bolt.client;

import dbrighthd.elytratrails.config.ClientConfig;
import dbrighthd.elytratrails.config.ConfigManager;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import pl.smpessentials.Config;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;
import pl.smpessentials.module.Setting;

/** Registers Meld feature modules, wires grouped sub-settings, and controls built-in resource packs. */
public final class MeldTexturePackModules {
    private static final String CONNECTED_GLASS_KEY = "connected_glass";
    private static final String CLEAN_GLASS_KEY = "clean_connected_glass";
    private static final String SMOOTH_FONT_PACK_ID = "dev_sh1de:smooth_font";

    private static Module armorHud;
    private static Setting.BoolSetting armorHudDimOption;
    private static Module eatingParticles;
    private static Module totemGroup;
    private static Setting.BoolSetting totemCounterOption;
    private static Setting.NumberSetting totemScaleOption;
    private static Setting.BoolSetting totemShowTextOption;
    private static Setting.BoolSetting totemColorOption;
    private static Setting.BoolSetting smallTotemOption;
    private static Module soulFireVisuals;
    private static Setting.BoolSetting soulFireRespectLowFireOption;
    private static Module inventoryCrouch;
    private static Module windBurstVisuals;
    private static Module freshArmorHud;
    private static Module mouseTweaks;
    private static Module obviousString;
    private static Module mapInSlot;
    private static Module noSignGui;
    private static Module boatItemView;
    private static Module glowingTrims;
    private static Module consumableOptimizer;
    private static Module clickThrough;
    private static Module elytraGroup;
    private static Setting.BoolSetting elytraPitchOption;
    private static Setting.BoolSetting elytraContrailsOption;
    private static Setting.NumberSetting elytraTrailWidthOption;
    private static Setting.NumberSetting elytraTrailLifetimeOption;
    private static Setting.BoolSetting elytraTrailGlowOption;
    private static Setting.BoolSetting elytraTrailTranslucentOption;
    private static Setting.BoolSetting elytraTrailWireframeOption;
    private static Setting.BoolSetting elytraTrailSpeedDepOption;
    private static boolean elytraTrailSnapshotReady;
    private static double lastTrailWidth;
    private static double lastTrailLifetime;
    private static boolean lastTrailGlow;
    private static boolean lastTrailTranslucent;
    private static boolean lastTrailWireframe;
    private static boolean lastTrailSpeedDep;
    private static Module shieldsGroup;
    private static Setting.BoolSetting shieldRaiseOption;
    private static Setting.BoolSetting sideShieldOption;
    private static Setting.BoolSetting shieldFixesOption;
    private static Setting.BoolSetting shieldStatusOption;
    private static Module breakingPlace;
    private static Setting.BoolSetting blockPlaceParticlesOption;
    private static Setting.BoolSetting blockBreakParticlesOption;
    private static Module betterF1;
    private static Module totemPop;
    private static Setting.NumberSetting totemPopScaleOption;
    private static Setting.NumberSetting totemPopYOffsetOption;
    private static Module xpGroup;
    private static Setting.BoolSetting fastXpOption;
    private static Setting.BoolSetting chatCopyOption;
    private static Setting.BoolSetting chatStackOption;
    private static Module glassUi;
    private static Setting.ModeSetting uiThemeOption;
    private static Setting.ModeSetting glassUiCornerOption;
    private static Module titleScreen;
    private static Setting.BoolSetting titleScreenBlurOption;
    private static Setting.NumberSetting titleScreenDimOption;
    private static Module smoothFont;
    private static boolean lastSmoothFontEnabled;
    private static Module menuScale;
    private static Setting.NumberSetting scaleHudOption;
    private static Setting.NumberSetting scaleTitleOption;
    private static Setting.NumberSetting scaleMeldOption;
    private static Setting.NumberSetting scalePauseOption;
    private static Setting.NumberSetting scaleInventoryOption;
    private static Setting.NumberSetting scaleMultiplayerOption;
    private static Setting.NumberSetting scaleKeybindsOption;
    private static Module betterKeybinds;
    private static Module nametagLogo;
    private static Module hideSelfNametag;
    private static boolean registered;

    private MeldTexturePackModules() {
    }

    /** Called by the merged SMP Essentials initializer after its config loads. */
    public static void register() {
        if (registered) return;

        armorHud = findOrAdd("meld_armor_hud", "Uku Armor HUD",
                "Displays Shade's draggable Uku armor durability HUD.", Items.IRON_CHESTPLATE, BOLTClient.armorHudEnabled);
        armorHudDimOption = armorHud.bool("dim_in_menus", "Dim In Menus", BOLTClient.armorHudDimInMenus);

        boolean hasDayCounter = Modules.ALL.stream().anyMatch(m -> "meld_day_counter".equals(m.id));
        if (!hasDayCounter) {
            Modules.add(new DayCounterHud(), Items.CLOCK);
        }

        eatingParticles = findOrAdd("meld_eating_particles", "Eating Particles",
                "Removes eating and drinking particles.", Items.GOLDEN_APPLE, BOLTClient.removeEatingParticles);

        totemGroup = findOrAdd("meld_totem", "Totem",
                "Totem inventory counter and compact totem display, with full controls.",
                Items.TOTEM_OF_UNDYING, true);
        totemCounterOption = totemGroup.bool("inventory_counter", "Inventory Counter", BOLTClient.totemCounterEnabled);
        totemScaleOption = totemGroup.number("counter_scale", "Counter Scale",
                0.5, 1.5, 0.1, clamp(BOLTClient.totemCounterScale, 0.5, 1.5), "x");
        totemShowTextOption = totemGroup.bool("show_count_text", "Show Count Text", BOLTClient.totemShowCountText);
        totemColorOption = totemGroup.bool("color_by_amount", "Color By Amount", BOLTClient.totemColorByAmount);
        smallTotemOption = totemGroup.bool("small_totem", "Small Totem", Modules.SMALL_TOTEM.enabled);
        attachSettings(totemGroup, Modules.SMALL_TOTEM.settings);

        shieldsGroup = findOrAdd("meld_shields", "Shields",
                "Combined shield height, side offset, fixes, and status indicator settings.",
                Items.SHIELD, true);
        shieldRaiseOption = shieldsGroup.bool("shield_raise", "Shield Raise", Modules.SHIELD_RAISE.enabled);
        attachSettings(shieldsGroup, Modules.SHIELD_RAISE.settings);
        sideShieldOption = shieldsGroup.bool("side_shield", "Side Shield", Modules.SIDE_SHIELD.enabled);
        attachSettings(shieldsGroup, Modules.SIDE_SHIELD.settings);
        shieldFixesOption = shieldsGroup.bool("shield_fixes", "Shield Fixes", Modules.SHIELD_FIXES.enabled);
        attachSettings(shieldsGroup, Modules.SHIELD_FIXES.settings);
        shieldStatusOption = shieldsGroup.bool("shield_status", "Shield Status", Modules.SHIELD_STATUS.enabled);
        attachSettings(shieldsGroup, Modules.SHIELD_STATUS.settings);

        elytraGroup = findOrAdd("meld_elytra", "Elytra",
                "Elytra pitch HUD and wingtip contrails, with full controls.",
                Items.ELYTRA, true);
        elytraPitchOption = elytraGroup.bool("elytra_pitch", "Elytra Pitch", Modules.ELYTRA_PITCH.enabled);
        attachSettings(elytraGroup, Modules.ELYTRA_PITCH.settings);
        elytraContrailsOption = elytraGroup.bool("elytra_contrails", "Elytra Contrails", BOLTClient.elytraContrailsEnabled);
        ClientConfig trailCfg = ConfigManager.getConfig().clientPlayerConfig;
        elytraTrailWidthOption = elytraGroup.number("trail_width", "Trail Width",
                0.1, 2.0, 0.05, clamp(trailCfg.maxWidth, 0.1, 2.0), "");
        elytraTrailLifetimeOption = elytraGroup.number("trail_lifetime", "Trail Lifetime",
                0.2, 5.0, 0.1, clamp(trailCfg.trailLifetime, 0.2, 5.0), "s");
        elytraTrailGlowOption = elytraGroup.bool("trail_glow", "Glowing Trails", trailCfg.glowingTrails);
        elytraTrailTranslucentOption = elytraGroup.bool("trail_translucent", "Translucent Trails", trailCfg.translucentTrails);
        elytraTrailWireframeOption = elytraGroup.bool("trail_wireframe", "Wireframe Trails", trailCfg.wireframeTrails);
        elytraTrailSpeedDepOption = elytraGroup.bool("trail_speed_dep", "Speed Dependent", trailCfg.speedDependentTrail);
        snapshotTrailOptions(trailCfg);

        soulFireVisuals = findOrAdd("meld_soul_fire_visuals", "Soul Fire Visuals",
                "Changes the fire overlay when burning from soul fire.", Items.SOUL_CAMPFIRE,
                BOLTClient.soulFireVisualsEnabled);
        soulFireRespectLowFireOption = soulFireVisuals.bool("respect_low_fire", "Respect Low Fire",
                BOLTClient.soulFireRespectLowFire);

        inventoryCrouch = findOrAdd("meld_inventory_crouch", "Inventory Crouch",
                "Allows crouching while an inventory screen is open.", Items.CHEST,
                BOLTClient.inventoryCrouchEnabled);
        windBurstVisuals = findOrAdd("meld_wind_burst_visuals", "Wind Burst Visuals",
                "Removes Wind Burst visual effects.", Items.WIND_CHARGE, BOLTClient.removeWindBurstVisuals);
        freshArmorHud = findOrAdd("meld_fresh_armor_hud", "Fresh Armor HUD",
                "Toggles the integrated Fresh Armor HUD.", Items.DIAMOND_CHESTPLATE,
                BOLTClient.freshArmorHudEnabled);
        mouseTweaks = findOrAdd("meld_mouse_tweaks", "Mouse Tweaks",
                "Toggles the integrated Mouse Tweaks inventory controls.", Items.REDSTONE,
                BOLTClient.mouseTweaksEnabled);
        mapInSlot = findOrAdd("meld_map_in_slot", "Map In Slot",
                "Displays filled map previews in inventory slots.", Items.FILLED_MAP,
                BOLTClient.mapInSlotEnabled);
        noSignGui = findOrAdd("meld_no_sign_gui", "NoSignGUI",
                "Skips the sign editing screen after placing a sign.", Items.OAK_SIGN,
                BOLTClient.noSignGuiEnabled);
        boatItemView = findOrAdd("meld_boat_item_view", "Boat Item View",
                "Shows selected held items while rowing a moving boat.", Items.OAK_BOAT,
                BOLTClient.boatItemViewEnabled);
        glowingTrims = findOrAdd("meld_glowing_trims", "Glowing Trims",
                "Makes armor trims glow or pulse with customizable styles.", Items.GLOWSTONE,
                BOLTClient.glowingTrimsEnabled);
        consumableOptimizer = findOrAdd("meld_consumable_optimizer", "Consumable Optimizer",
                "Optimizes client-side item consumption and hand animations.", Items.GOLDEN_APPLE,
                BOLTClient.consumableOptimizerEnabled);
        clickThrough = findOrAdd("meld_click_through", "ClickThrough Plus",
                "Click through signs and item frames to access containers behind them.", Items.ITEM_FRAME,
                BOLTClient.clickThroughEnabled);
        breakingPlace = findOrAdd("meld_breaking_place", "Block Particles",
                "Toggle block place and block break particles independently.", Items.STONE,
                BOLTClient.breakingPlaceEnabled);
        blockPlaceParticlesOption = breakingPlace.bool("block_place_particles", "Block Place Particles",
                BOLTClient.blockPlaceParticlesEnabled);
        blockBreakParticlesOption = breakingPlace.bool("block_break_particles", "Block Break Particles",
                BOLTClient.blockBreakParticlesEnabled);
        betterF1 = findOrAdd("meld_better_f1", "Better F1 Reborn",
                "Cycles between normal HUD, hidden HUD and fully hidden HUD with F1.", Items.ENDER_EYE,
                BOLTClient.betterF1Enabled);

        glassUi = findOrAdd("meld_glass_ui", "UI Theme",
                "Switch between Default (vanilla grey), Dark (opaque charcoal), or Glass UI (frosted translucent) for menus and inventories.",
                Items.TINTED_GLASS, BOLTClient.uiTheme != 0);
        uiThemeOption = glassUi.mode("ui_theme", "Style",
                BOLTClient.uiTheme, "Default", "Dark", "Glass UI");
        glassUiCornerOption = glassUi.mode("corner_style", "Corner Style",
                BOLTClient.glassUiRounded ? 1 : 0, "Sharp", "Rounded");

        titleScreen = findOrAdd("meld_title_screen", "Title Screen",
                "Minimal left-sidebar panorama layout with player chip and top-right utility bar.",
                Items.BEACON, BOLTClient.modernTitleScreenEnabled);
        titleScreenBlurOption = titleScreen.bool("blur_panorama", "Blur Panorama",
                BOLTClient.titleScreenBlurPanorama);
        titleScreenDimOption = titleScreen.number("dim_strength", "Dim Strength",
                0.0, 0.6, 0.05, clamp(BOLTClient.titleScreenDimStrength, 0.0, 0.6), "");

        smoothFont = findOrAdd("meld_smooth_font", "Smooth Font",
                "Crisp high-resolution sans-serif UI font (Poppins Medium, 6x oversampled).",
                Items.NAME_TAG, BOLTClient.smoothFontEnabled);

        menuScale = findOrAdd("meld_menu_scale", "Menu GUI Scale",
                "Custom GUI scale per menu & in-game HUD/hotbar/armor (0 = Use Game guiScale, 1-5 = Override).",
                Items.AMETHYST_CLUSTER, MeldMenuScale.enabled);
        scaleHudOption = menuScale.number("hud_scale", "In-Game HUD & Hotbar", 0.0, 5.0, 1.0, MeldMenuScale.hudScale, "x");
        scaleTitleOption = menuScale.number("title_scale", "Title Screen", 0.0, 5.0, 1.0, MeldMenuScale.titleScale, "x");
        scaleMeldOption = menuScale.number("meld_scale", "Shade Menu", 0.0, 5.0, 1.0, MeldMenuScale.meldScale, "x");
        scalePauseOption = menuScale.number("pause_scale", "Pause & Options", 0.0, 5.0, 1.0, MeldMenuScale.pauseScale, "x");
        scaleInventoryOption = menuScale.number("inventory_scale", "Inventory & Chests", 0.0, 5.0, 1.0, MeldMenuScale.inventoryScale, "x");
        scaleMultiplayerOption = menuScale.number("multiplayer_scale", "Multiplayer & Packs", 0.0, 5.0, 1.0, MeldMenuScale.multiplayerScale, "x");
        scaleKeybindsOption = menuScale.number("keybinds_scale", "Keybinds Menu", 0.0, 5.0, 1.0, MeldMenuScale.keybindsScale, "x");

        betterKeybinds = findOrAdd("meld_better_keybinds", "Better Keybinds",
                "Clean multi-column Keybinds screen with search, conflict filter, and tactile keycaps.",
                Items.WRITABLE_BOOK, BOLTClient.betterKeybindsEnabled);

        nametagLogo = findOrAdd("meld_nametag_logo", "Nametag Logo",
                "Renders a subtle monochrome Shade logo beside player nametags in-world.",
                Items.NAME_TAG, BOLTClient.nametagLogoEnabled);
        hideSelfNametag = findOrAdd("meld_hide_self_nametag", "Hide Self Nametag",
                "Hides your own nametag in 3rd-person views without affecting other players.",
                Items.ARMOR_STAND, BOLTClient.hideSelfNametagEnabled);

        totemPop = findOrAdd("meld_totem_pop", "Totem Pop",
                "Configures the totem pop animation size and vertical offset (keeps MasEffects particles).",
                Items.TOTEM_OF_UNDYING, BOLTClient.totemPopEnabled);
        totemPopScaleOption = totemPop.number("pop_size", "Size",
                0.2, 2.0, 0.05, clamp(BOLTClient.totemPopScale, 0.2, 2.0), "x");
        totemPopYOffsetOption = totemPop.number("pop_y_offset", "Y Offset",
                -0.5, 0.5, 0.05, clamp(BOLTClient.totemPopYOffset, -0.5, 0.5), "");

        xpGroup = findOrAdd("meld_xp", "XP",
                "Combined XP utilities: Fast XP throwing and Mend IQ armor mending calculator.",
                Items.EXPERIENCE_BOTTLE, true);
        fastXpOption = xpGroup.bool("fast_xp", "Fast XP", BOLTClient.fastXpEnabled);
        MeldIntegratedMods.registerMendIq(xpGroup);

        // Merge Copy Chat and Stack Chat into Custom Chat.
        chatCopyOption = Modules.CHAT.bool("copy_chat", "Copy Chat", Modules.COPY_CHAT.enabled);
        chatStackOption = Modules.CHAT.bool("stack_chat", "Stack Chat", Modules.STACK_CHAT.enabled);
        attachSettings(Modules.CHAT, Modules.STACK_CHAT.settings);

        // Reuse SMP Essentials' existing module instead of registering a duplicate.
        obviousString = Modules.OBVIOUS_STRING;

        // Simplify Cobweb Outline: remove the Thick/Lite selector and keep thin lined outline only.
        Modules.COBWEB_OUTLINE.settings.remove(Modules.COBWEB_OUTLINE_STYLE);
        Modules.COBWEB_OUTLINE_STYLE.index = 1;

        MeldIntegratedMods.register();
        removeLegacyModules();
        registerBuiltinPacks();
        ClientTickEvents.END_CLIENT_TICK.register(client -> syncFeatureModules());
        Config.load();
        Modules.COBWEB_OUTLINE_STYLE.index = 1;
        lastSmoothFontEnabled = smoothFont.enabled;
        syncFeatureModules();
        registered = true;
    }

    private static Module findOrAdd(String id, String name, String description, Item icon, boolean defaultEnabled) {
        for (Module module : Modules.ALL) {
            if (module.id.equals(id)) return module;
        }
        return Modules.add(new Module(id, name, description, defaultEnabled), icon);
    }

    private static void attachSettings(Module target, List<Setting> source) {
        for (Setting setting : source) {
            if (!target.settings.contains(setting)) {
                target.settings.add(setting);
            }
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void snapshotTrailOptions(ClientConfig cfg) {
        lastTrailWidth = clamp(cfg.maxWidth, 0.1, 2.0);
        lastTrailLifetime = clamp(cfg.trailLifetime, 0.2, 5.0);
        lastTrailGlow = cfg.glowingTrails;
        lastTrailTranslucent = cfg.translucentTrails;
        lastTrailWireframe = cfg.wireframeTrails;
        lastTrailSpeedDep = cfg.speedDependentTrail;
        elytraTrailSnapshotReady = true;
    }

    private static void removeLegacyModules() {
        boolean removed = Modules.ALL.removeIf(module ->
                module.id.equals("meld_connected_glass")
                        || module.id.equals("meld_clean_connected_glass")
                        || module.id.equals("meld_wavey_capes")
                        || module.id.equals("meld_flowing_capes"));
        if (removed) Config.save();
    }

    private static void registerBuiltinPacks() {
        FabricLoader.getInstance().getModContainer("dev_sh1de").ifPresent(container -> {
            registerPack("connected_glass", "resourcepacks/meld_connected_glass_pack", container);
            registerPack("clean_connected_glass", "resourcepacks/meld_clean_connected_glass_pack", container);
            ResourceManagerHelper.registerBuiltinResourcePack(
                    Identifier.fromNamespaceAndPath("dev_sh1de", "smooth_font"),
                    container,
                    Component.literal("Shade Smooth Font"),
                    ResourcePackActivationType.DEFAULT_ENABLED);
        });
    }

    private static void registerPack(String id, String path, ModContainer container) {
        boolean success = ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.fromNamespaceAndPath("dev_sh1de", id), path, container, false);
        if (!success) System.err.println("Shade: Failed to register internal pack " + path);
    }

    /** Hide Meld-controlled packs in both vanilla resource-pack lists. */
    public static boolean isHiddenPackId(String id) {
        String value = id.toLowerCase(Locale.ROOT);
        return value.equals("continuity")
                || value.equals("continuity:default")
                || value.equals("continuity:glass_pane_culling_fix")
                || value.contains(CONNECTED_GLASS_KEY)
                || value.contains(CLEAN_GLASS_KEY)
                || value.contains("smooth_font")
                || value.contains("meld connected glass.zip")
                || value.contains("clean connected glass.zip");
    }

    /** Keep Continuity's pane-face culling fix enabled alongside either glass mode. */
    public static void ensureGlassPaneCullingFix(PackSelectionModel model) {
        final String packId = "continuity:glass_pane_culling_fix";
        boolean selected = model.getSelected().anyMatch(entry -> entry.getId().equalsIgnoreCase(packId));
        if (selected) return;
        model.getUnselected()
                .filter(entry -> entry.getId().equalsIgnoreCase(packId))
                .findFirst()
                .ifPresent(PackSelectionModel.Entry::select);
    }

    public static boolean setPackEnabled(PackSelectionModel model, String key, boolean enabled) {
        boolean changed = false;
        for (PackSelectionModel.Entry entry : model.getSelected().toList()) {
            if (matches(entry.getId(), key)) {
                entry.unselect();
                changed = true;
            }
        }
        if (!enabled) return changed;

        List<PackSelectionModel.Entry> available = model.getUnselected().toList();
        for (PackSelectionModel.Entry entry : available) {
            if (isEmbeddedPack(entry.getId(), key)) {
                entry.select();
                return true;
            }
        }
        for (PackSelectionModel.Entry entry : model.getUnselected().toList()) {
            if (matches(entry.getId(), key)) {
                entry.select();
                return true;
            }
        }
        return changed;
    }

    public static boolean isPackEnabled(PackSelectionModel model, String key) {
        return model.getSelected().anyMatch(entry -> matches(entry.getId(), key));
    }

    public static int getGlassMode(PackSelectionModel model) {
        if (isPackEnabled(model, CLEAN_GLASS_KEY)) return 2;
        if (isPackEnabled(model, CONNECTED_GLASS_KEY)) return 1;
        return 0;
    }

    /** Advance the glass mode from the selection model, never from stale UI state. */
    public static int advanceGlassMode(PackSelectionModel model) {
        int next = (getGlassMode(model) + 1) % 3;
        applyGlassMode(model, next);
        int actual = getGlassMode(model);
        if (actual != next) {
            System.err.println("Shade: Clear Glass requested mode " + next + " but selection model reports " + actual);
        }
        return actual;
    }

    public static void applyGlassMode(PackSelectionModel model, int mode) {
        setPackEnabled(model, CONNECTED_GLASS_KEY, false);
        setPackEnabled(model, CLEAN_GLASS_KEY, false);
        if (mode == 1) setPackEnabled(model, CONNECTED_GLASS_KEY, true);
        if (mode == 2) setPackEnabled(model, CLEAN_GLASS_KEY, true);
    }

    public static boolean toggleObviousString() {
        if (obviousString == null) obviousString = Modules.OBVIOUS_STRING;
        obviousString.enabled = !obviousString.enabled;
        Config.save();
        return obviousString.enabled;
    }

    public static boolean isObviousStringEnabled() {
        if (obviousString == null) obviousString = Modules.OBVIOUS_STRING;
        return obviousString.enabled;
    }

    public static void setTitleScreenMode(int mode) {
        int clamped = Math.max(0, Math.min(2, mode));
        BOLTClient.titleScreenMode = clamped;
        BOLTClient.modernTitleScreenEnabled = clamped != 0;
        if (titleScreen != null) {
            titleScreen.enabled = clamped != 0;
            Config.save();
        }
        BOLTClient.saveSettings();
    }

    public static void setModernTitleScreen(boolean enabled) {
        setTitleScreenMode(enabled ? (BOLTClient.titleScreenMode == 0 ? 2 : BOLTClient.titleScreenMode) : 0);
    }

    public static void setBetterKeybinds(boolean enabled) {
        BOLTClient.betterKeybindsEnabled = enabled;
        if (betterKeybinds != null) {
            betterKeybinds.enabled = enabled;
            Config.save();
        }
        BOLTClient.saveSettings();
    }

    private static void applySmoothFontPack(boolean enabled) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        PackRepository repo = mc.getResourcePackRepository();
        boolean changed;
        if (enabled) {
            changed = repo.addPack(SMOOTH_FONT_PACK_ID);
            if (changed && !mc.options.resourcePacks.contains(SMOOTH_FONT_PACK_ID)) {
                mc.options.resourcePacks.add(SMOOTH_FONT_PACK_ID);
            }
        } else {
            changed = repo.removePack(SMOOTH_FONT_PACK_ID);
            mc.options.resourcePacks.remove(SMOOTH_FONT_PACK_ID);
        }
        if (changed) {
            mc.options.save();
            mc.reloadResourcePacks();
        }
    }

    public static void toggleArmorHud() {
        if (armorHud == null) {
            BOLTClient.armorHudEnabled = !BOLTClient.armorHudEnabled;
            BOLTClient.saveSettings();
            return;
        }
        armorHud.enabled = !armorHud.enabled;
        BOLTClient.armorHudEnabled = armorHud.enabled;
        Config.save();
        BOLTClient.saveSettings();
    }

    private static boolean isEmbeddedPack(String id, String key) {
        return id.equalsIgnoreCase("dev_sh1de:" + key);
    }

    private static boolean matches(String id, String key) {
        String value = id.toLowerCase(Locale.ROOT);
        if (value.equals(key) || value.endsWith("/" + key) || value.endsWith(":" + key)) {
            return true;
        }
        return switch (key) {
            case CONNECTED_GLASS_KEY -> value.equals("file/meld connected glass.zip");
            case CLEAN_GLASS_KEY -> value.equals("file/clean connected glass.zip");
            default -> false;
        };
    }

    private static void syncFeatureModules() {
        if (armorHud == null) return;
        BOLTClient.armorHudEnabled = armorHud.enabled;
        BOLTClient.armorHudDimInMenus = armorHudDimOption.value;
        BOLTClient.removeEatingParticles = eatingParticles.enabled;
        BOLTClient.totemCounterEnabled = totemCounterOption.value;
        BOLTClient.totemCounterScale = clamp(totemScaleOption.value, 0.5, 1.5);
        BOLTClient.totemShowCountText = totemShowTextOption.value;
        BOLTClient.totemColorByAmount = totemColorOption.value;
        Modules.SMALL_TOTEM.enabled = smallTotemOption.value;
        Modules.SHIELD_RAISE.enabled = shieldRaiseOption.value;
        Modules.SIDE_SHIELD.enabled = sideShieldOption.value;
        Modules.SHIELD_FIXES.enabled = shieldFixesOption.value;
        Modules.SHIELD_STATUS.enabled = shieldStatusOption.value;
        Modules.ELYTRA_PITCH.enabled = elytraPitchOption.value;
        BOLTClient.elytraContrailsEnabled = elytraContrailsOption.value;

        if (elytraTrailSnapshotReady) {
            ClientConfig trailCfg = ConfigManager.getConfig().clientPlayerConfig;
            boolean changed = false;
            if (Math.abs(elytraTrailWidthOption.value - lastTrailWidth) > 1e-6) {
                trailCfg.maxWidth = lastTrailWidth = elytraTrailWidthOption.value;
                changed = true;
            }
            if (Math.abs(elytraTrailLifetimeOption.value - lastTrailLifetime) > 1e-6) {
                trailCfg.trailLifetime = lastTrailLifetime = elytraTrailLifetimeOption.value;
                changed = true;
            }
            if (elytraTrailGlowOption.value != lastTrailGlow) {
                trailCfg.glowingTrails = lastTrailGlow = elytraTrailGlowOption.value;
                changed = true;
            }
            if (elytraTrailTranslucentOption.value != lastTrailTranslucent) {
                trailCfg.translucentTrails = lastTrailTranslucent = elytraTrailTranslucentOption.value;
                changed = true;
            }
            if (elytraTrailWireframeOption.value != lastTrailWireframe) {
                trailCfg.wireframeTrails = lastTrailWireframe = elytraTrailWireframeOption.value;
                changed = true;
            }
            if (elytraTrailSpeedDepOption.value != lastTrailSpeedDep) {
                trailCfg.speedDependentTrail = lastTrailSpeedDep = elytraTrailSpeedDepOption.value;
                changed = true;
            }
            if (changed) {
                ConfigManager.save();
            }
        }

        BOLTClient.soulFireVisualsEnabled = soulFireVisuals.enabled;
        BOLTClient.soulFireRespectLowFire = soulFireRespectLowFireOption.value;
        BOLTClient.inventoryCrouchEnabled = inventoryCrouch.enabled;
        BOLTClient.removeWindBurstVisuals = windBurstVisuals.enabled;
        BOLTClient.freshArmorHudEnabled = freshArmorHud.enabled;
        BOLTClient.mapInSlotEnabled = mapInSlot.enabled;
        BOLTClient.noSignGuiEnabled = noSignGui.enabled;
        BOLTClient.boatItemViewEnabled = boatItemView.enabled;
        BOLTClient.glowingTrimsEnabled = glowingTrims.enabled;
        BOLTClient.consumableOptimizerEnabled = consumableOptimizer.enabled;
        walksy.consumableoptimizer.config.ConsumableOptimizerConfig.modEnabled = consumableOptimizer.enabled;
        BOLTClient.clickThroughEnabled = clickThrough.enabled;
        BOLTClient.breakingPlaceEnabled = breakingPlace.enabled;
        BOLTClient.blockPlaceParticlesEnabled = blockPlaceParticlesOption.value;
        BOLTClient.blockBreakParticlesEnabled = blockBreakParticlesOption.value;
        BOLTClient.betterF1Enabled = betterF1.enabled;
        MeldBackgroundReload.tick();
        int effectiveTheme = glassUi.enabled ? uiThemeOption.index : 0;
        BOLTClient.uiTheme = Math.max(0, Math.min(2, effectiveTheme));
        BOLTClient.glassUiEnabled = BOLTClient.uiTheme == 2;
        BOLTClient.glassUiRounded = glassUiCornerOption.index == 1;
        if (!titleScreen.enabled && BOLTClient.titleScreenMode != 0) {
            BOLTClient.titleScreenMode = 0;
        } else if (titleScreen.enabled && BOLTClient.titleScreenMode == 0) {
            BOLTClient.titleScreenMode = 2;
        }
        BOLTClient.modernTitleScreenEnabled = BOLTClient.titleScreenMode != 0;
        BOLTClient.titleScreenBlurPanorama = titleScreenBlurOption.value;
        BOLTClient.titleScreenDimStrength = clamp(titleScreenDimOption.value, 0.0, 0.6);
        BOLTClient.smoothFontEnabled = smoothFont.enabled;
        if (smoothFont.enabled != lastSmoothFontEnabled) {
            lastSmoothFontEnabled = smoothFont.enabled;
            applySmoothFontPack(smoothFont.enabled);
        }
        MeldMenuScale.enabled = menuScale.enabled;
        MeldMenuScale.hudScale = (int) Math.round(clamp(scaleHudOption.value, 0.0, 5.0));
        MeldMenuScale.titleScale = (int) Math.round(clamp(scaleTitleOption.value, 0.0, 5.0));
        MeldMenuScale.meldScale = (int) Math.round(clamp(scaleMeldOption.value, 0.0, 5.0));
        MeldMenuScale.pauseScale = (int) Math.round(clamp(scalePauseOption.value, 0.0, 5.0));
        MeldMenuScale.inventoryScale = (int) Math.round(clamp(scaleInventoryOption.value, 0.0, 5.0));
        MeldMenuScale.multiplayerScale = (int) Math.round(clamp(scaleMultiplayerOption.value, 0.0, 5.0));
        MeldMenuScale.keybindsScale = (int) Math.round(clamp(scaleKeybindsOption.value, 0.0, 5.0));
        BOLTClient.betterKeybindsEnabled = betterKeybinds.enabled;
        BOLTClient.nametagLogoEnabled = nametagLogo.enabled;
        ShadeUsers.setNametagLogoEnabled(nametagLogo.enabled);
        BOLTClient.hideSelfNametagEnabled = hideSelfNametag.enabled;
        BOLTClient.totemPopEnabled = totemPop.enabled;
        BOLTClient.totemPopScale = clamp(totemPopScaleOption.value, 0.2, 2.0);
        BOLTClient.totemPopYOffset = clamp(totemPopYOffsetOption.value, -0.5, 0.5);
        BOLTClient.fastXpEnabled = xpGroup.enabled && fastXpOption.value;
        Modules.COPY_CHAT.enabled = Modules.CHAT.enabled && chatCopyOption.value;
        Modules.STACK_CHAT.enabled = Modules.CHAT.enabled && chatStackOption.value;

        if (!betterF1.enabled) {
            com.movtery.betterf1.BetterF1.state = com.movtery.betterf1.client.HUDState.ALL_VISIBLE;
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui != null && mc.gui.hud != null) {
                ((dev.sh1de.bolt.mixin.MeldBetterF1HudAccessor) mc.gui.hud).meld$setHidden(false);
            }
        }
        me.coolaid.nosigngui.NoSignGUI.setSignGuiEnabled(!noSignGui.enabled);
        Modules.COBWEB_OUTLINE_STYLE.index = 1;
        MeldIntegratedMods.sync();
        if (BOLTClient.mouseTweaksEnabled != mouseTweaks.enabled) {
            BOLTClient.setMouseTweaksEnabled(mouseTweaks.enabled);
        }
    }
}
