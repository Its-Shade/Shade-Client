package dev.sh1de.bolt.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;
import pl.smpessentials.module.Setting;

/**
 * Registers MasEffects v2, Spear Effects, Visuality, Stfu, and Mend IQ as native Meld modules
 * with all key settings exposed inside Meld's translucent rounded settings screen.
 * Uses runtime reflection so optional/upstream config classes never break loading if unavailable.
 */
public final class MeldIntegratedMods {
    private static boolean registered;

    // MasEffects v2
    private static Module masEffects;
    private static Object masConfig;
    private static Object masManager;
    private static Method masGetConfig;
    private static boolean masBound;
    private static Setting.BoolSetting masMaceShock, masMaceSpark, masMaceFlash, masLegacyShock;
    private static Setting.NumberSetting masShockSize, masShockOp, masTotemOp, masPearlOp, masMobHbOp, masPlHbOp, masHbFade;
    private static Setting.BoolSetting masShield, masArmorPart, masWindPart, masTotem, masDeath, masGlide;
    private static Setting.BoolSetting masPearlTrail, masCustomHb, masPearlHbCol, masUkuButton;
    private static Object ukuConfig;
    private static Object ukuManager;
    private static Method ukuSetBtn;
    private static int masLastHash;

    // Spear (combined Spear Effects + Spear Damage Indicator)
    private static Module spearEffects;
    private static Class<?> spearCfgClass;
    private static Setting.BoolSetting spEffectsMaster, spDamageIndicator, spIndHearts, spIndRecord;
    private static Setting.NumberSetting spIndYOffset;
    private static Setting.BoolSetting spShowOwn, spHideFirst, spLungeGhost, spChargeGhost, spGhostFade, spUseSkin, spDisperse;
    private static Setting.BoolSetting spFilled, spWire, spLungeFx, spLungeWind, spLungeDrop, spLungeHeart, spLungeRing, spLungeStar, spLungeArc;
    private static Setting.BoolSetting spChargeFx, spChargeWind, spChargeDrop, spChargeHeart, spChargeRing, spChargeStar, spChargeArc;
    private static int spLastHash;

    // Visuality
    private static Module visuality;
    private static Object visConfig;
    private static Object visWaterCircles;
    private static Setting.BoolSetting visSlime, visCharge, visSparkle, visSoul, visWater, visWaterColor, visHit, visArmor, visBlocks;
    private static Setting.NumberSetting visWaterDensity, visWaterRadius;
    private static int visLastHash;

    // Stfu
    private static Module stfu;
    private static Object stfuConfig;
    private static Object stfuHandler;
    private static Setting.NumberSetting stfuMaxChat, stfuUnfocusedVol;
    private static Setting.BoolSetting stfuAdvChat, stfuAdvToast, stfuRecipeToast;
    private static Setting.ModeSetting stfuAdminChat, stfuCompactChat;
    private static Setting.BoolSetting stfuNoWidgetFade, stfuNoFade, stfuNoSplash, stfuNoTerrain, stfuNoAdvice;
    private static Setting.BoolSetting stfuNightVision, stfuNoParticles, stfuAnimTex, stfuWeather, stfuCombineBars, stfuTrash;
    private static int stfuLastHash;

    // Screenshot Overhaul
    private static Module shotOverhaul;
    private static Object shotConfig;
    private static Method shotTrySave;
    private static Setting.BoolSetting shotPreview, shotChatMsg, shotSound, shotFlash;
    private static Setting.BoolSetting shotHideChat, shotHideHud, shotHideHand, shotAdvShot, shotCustomRes;
    private static Setting.ModeSetting shotPlacement, shotTitleBtn, shotPauseBtn;
    private static int shotLastHash;
    private static boolean shotBound;

    // Mend IQ (26.3 only until an official 26.4 release exists; hosted inside the XP module)
    private static Module mendHost;
    private static Setting.BoolSetting mendIqEnabled;
    private static Setting.BoolSetting mendAboveUku;
    private static Field mendCfgField;
    private static Field mendLoadoutField;
    private static Object mendConfig;
    private static Method mendSetEnabled;
    private static Method mendBottlesFor;
    private static Method mendBottleCounts;
    private static Method mendTrackedPiece;
    private static Method mendColorAt;
    private static Method mendRemaining;
    private static Method mendPriorityColor;
    private static Setting.BoolSetting mendShowArmorHud, mendHudBottles, mendInvVis, mendArmorHl, mendGreenHl, mendHudHl;
    private static Setting.BoolSetting mendPriority, mendStacked, mendGlint;
    private static Setting.NumberSetting mendOpacity;
    private static Setting.ModeSetting mendScaleMode;
    private static int mendLastHash;
    private static boolean mendBound;

    // Explosive Enhancement
    private static Module explosiveMod;
    private static Object explosiveConfig;
    private static Setting.BoolSetting eeBlastWave, eeFireball, eeSparks, eeMushroom, eeEmissive, eeDefExp, eeDefSmoke;
    private static Setting.NumberSetting eeSparkSize, eeSparkOp;
    private static Setting.BoolSetting eeUwOn, eeUwBlast, eeShockwave, eeUwSparks, eeUwEmissive, eeUwDefExp, eeUwDefSmoke;
    private static Setting.NumberSetting eeUwSparkSize, eeUwSparkOp, eeBubbles;
    private static Setting.BoolSetting eeDynSize, eeDynUw, eeExtraPow, eeSmallFix, eeAlways, eeStrict;
    private static Setting.NumberSetting eeBigPow, eeSmallPow;
    private static int eeLastHash;

    // Spear Damage Indicator (Meld-native MIT-safe implementation on both 26.3 and 26.4)

    private MeldIntegratedMods() {
    }

    public static void register() {
        if (registered) return;
        registered = true;

        registerMasEffects();
        registerSpearEffects();
        registerVisuality();
        registerStfu();
        registerScreenshotOverhaul();
        registerExplosiveEnhancement();
    }

    public static void sync() {
        syncMasEffects();
        syncSpearEffects();
        syncVisuality();
        syncStfu();
        syncMendIq();
        syncScreenshotOverhaul();
        syncExplosiveEnhancement();
    }

    private static Module findOrAdd(String id, String name, String description, Item icon, boolean defaultEnabled) {
        for (Module m : Modules.ALL) {
            if (m.id.equals(id)) return m;
        }
        return Modules.add(new Module(id, name, description, defaultEnabled), icon);
    }

    private static void registerMasEffects() {
        try {
            Class<?> entry = Class.forName("net.masuno.MasEffects");
            masManager = entry.getField("manager").get(null);
            masGetConfig = masManager.getClass().getMethod("getConfig");
            masConfig = masGetConfig.invoke(masManager);
            masEffects = findOrAdd("meld_mas_effects", "MasEffects v2",
                    "Enhanced PvP visuals: mace shockwaves, totem/death/shield effects, pearl trails, and hitboxes.",
                    Items.MACE, true);

            masMaceShock = masEffects.bool("mace_shockwave", "Mace Shockwave", getBool(masConfig, "MaceShockwave", true));
            masShockSize = masEffects.number("mace_shockwave_size", "Shockwave Size", 0.5, 3.0, 0.1,
                    clamp(getFloat(masConfig, "MaceShockwaveSize", 1.0f), 0.5, 3.0), "x");
            masShockOp = masEffects.number("mace_shockwave_opacity", "Shockwave Opacity", 0, 100, 5,
                    clamp(getFloat(masConfig, "MaceShockwaveOpacity", 1.0f) * 100.0, 0, 100), "%");
            masMaceSpark = masEffects.bool("mace_spark", "Mace Spark", getBool(masConfig, "MaceSpark", true));
            masMaceFlash = masEffects.bool("mace_flash", "Mace Flash", getBool(masConfig, "MaceFlash", true));
            masLegacyShock = masEffects.bool("legacy_mace_shockwave", "Legacy Shockwave", getBool(masConfig, "LegacyMaceShockwave", false));
            masShield = masEffects.bool("shield_effect", "Shield Effect", getBool(masConfig, "ShieldEffect", true));
            masArmorPart = masEffects.bool("armor_particles", "Armor Particles", getBool(masConfig, "ArmorParticles", true));
            masWindPart = masEffects.bool("wind_particles", "Wind Particles", getBool(masConfig, "WindParticles", true));
            masTotem = masEffects.bool("custom_totem_effect", "Custom Totem Effect", getBool(masConfig, "CustomTotemEffect", true));
            masTotemOp = masEffects.number("totem_opacity", "Totem Opacity", 0, 100, 5,
                    clamp(getFloat(masConfig, "TotemEffectOpacity", 1.0f) * 100.0, 0, 100), "%");
            masDeath = masEffects.bool("player_death_effect", "Player Death Effect", getBool(masConfig, "PlayerDeathEffect", true));
            masGlide = masEffects.bool("glide_icon", "Glide Icon", getBool(masConfig, "GlideIcon", true));
            masPearlTrail = masEffects.bool("pearl_trail", "Pearl Trail Particles", getBool(masConfig, "PearlTrailParticles", true));
            masPearlOp = masEffects.number("pearl_trail_opacity", "Pearl Trail Opacity", 0, 100, 5,
                    clamp(getFloat(masConfig, "PearlTrailOpacity", 1.0f) * 100.0, 0, 100), "%");
            masCustomHb = masEffects.bool("custom_hitbox", "Custom Hitbox", getBool(masConfig, "CustomHitbox", false));
            masPearlHbCol = masEffects.bool("pearl_hitbox_colors", "Pearl Hitbox Colors", getBool(masConfig, "PearlHitboxColors", true));
            masMobHbOp = masEffects.number("mob_hitbox_opacity", "Mob Hitbox Opacity", 0, 100, 5,
                    clamp(getFloat(masConfig, "MobHitboxOpacity", 1.0f) * 100.0, 0, 100), "%");
            masPlHbOp = masEffects.number("player_hitbox_opacity", "Player Hitbox Opacity", 0, 100, 5,
                    clamp(getFloat(masConfig, "PlayerHitboxOpacity", 1.0f) * 100.0, 0, 100), "%");
            masHbFade = masEffects.number("hitbox_fade_distance", "Hitbox Fade Dist", 10, 128, 2,
                    clamp(getFloat(masConfig, "HitboxFadeDistance", 32.0f), 10, 128), "m");
            try {
                Class<?> ukuCfgCls = Class.forName("net.uku3lig.ukulib.config.impl.UkulibConfig");
                ukuConfig = ukuCfgCls.getMethod("get").invoke(null);
                ukuManager = ukuCfgCls.getMethod("getManager").invoke(null);
                ukuSetBtn = ukuCfgCls.getMethod("setButtonInOptions", boolean.class);
                // Keep UkuLib's pause/title button hidden by default; access it from MasEffects v2 instead.
                masUkuButton = masEffects.bool("ukulib_pause_button", "UkuLib Pause Button", false);
                ukuSetBtn.invoke(ukuConfig, false);
                invokeNoArg(ukuManager, "saveConfig");
            } catch (Throwable ignored) {
                ukuConfig = null;
            }
            masLastHash = masHash();
        } catch (Throwable ignored) {
            masConfig = null;
        }
    }

    private static void syncMasEffects() {
        if (masManager == null || masGetConfig == null || masEffects == null) return;
        try {
            masConfig = masGetConfig.invoke(masManager);
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to read MasEffects config: " + err);
            return;
        }
        if (masConfig == null) return;
        int h = masHash();
        if (masBound && h == masLastHash) return;
        masBound = true;
        masLastHash = h;
        boolean on = masEffects.enabled;
        setField(masConfig, "MaceShockwave", on && masMaceShock.value);
        setFloat(masConfig, "MaceShockwaveSize", (float) masShockSize.value);
        setFloat(masConfig, "MaceShockwaveOpacity", (float) (masShockOp.value / 100.0));
        setField(masConfig, "MaceSpark", on && masMaceSpark.value);
        setField(masConfig, "MaceFlash", on && masMaceFlash.value);
        setField(masConfig, "LegacyMaceShockwave", on && masLegacyShock.value);
        setField(masConfig, "ShieldEffect", on && masShield.value);
        setField(masConfig, "ArmorParticles", on && masArmorPart.value);
        setField(masConfig, "WindParticles", on && masWindPart.value);
        setField(masConfig, "CustomTotemEffect", on && masTotem.value);
        setFloat(masConfig, "TotemEffectOpacity", (float) (masTotemOp.value / 100.0));
        setField(masConfig, "PlayerDeathEffect", on && masDeath.value);
        setField(masConfig, "GlideIcon", on && masGlide.value);
        setField(masConfig, "PearlTrailParticles", on && masPearlTrail.value);
        setFloat(masConfig, "PearlTrailOpacity", (float) (masPearlOp.value / 100.0));
        setField(masConfig, "CustomHitbox", on && masCustomHb.value);
        setField(masConfig, "PearlHitboxColors", on && masPearlHbCol.value);
        setFloat(masConfig, "MobHitboxOpacity", (float) (masMobHbOp.value / 100.0));
        setFloat(masConfig, "PlayerHitboxOpacity", (float) (masPlHbOp.value / 100.0));
        setFloat(masConfig, "HitboxFadeDistance", (float) masHbFade.value);
        invokeNoArg(masManager, "saveConfig");
        if (ukuConfig != null && ukuSetBtn != null && masUkuButton != null) {
            try {
                ukuSetBtn.invoke(ukuConfig, masUkuButton.value);
                invokeNoArg(ukuManager, "saveConfig");
            } catch (Throwable ignored) { }
        }
    }

    private static int masHash() {
        return Objects.hash(masEffects.enabled, masMaceShock.value, masShockSize.value, masShockOp.value,
                masMaceSpark.value, masMaceFlash.value, masLegacyShock.value, masShield.value,
                masArmorPart.value, masWindPart.value, masTotem.value, masTotemOp.value, masDeath.value,
                masGlide.value, masPearlTrail.value, masPearlOp.value, masCustomHb.value, masPearlHbCol.value,
                masMobHbOp.value, masPlHbOp.value, masHbFade.value,
                masUkuButton != null && masUkuButton.value);
    }

    private static void registerSpearEffects() {
        try {
            spearCfgClass = Class.forName("walksy.speareffects.config.SpearEffectsConfig");
        } catch (Throwable ignored) {
            spearCfgClass = null;
        }

        boolean defaultEnabled = spearCfgClass == null || getStaticBool(spearCfgClass, "modEnabled", true);
        spearEffects = findOrAdd("meld_spear_effects", "Spear",
                "All spear visuals and live charge damage indicator. Hover any feature to preview it.",
                Items.NETHERITE_SPEAR, defaultEnabled);

        spDamageIndicator = spearEffects.bool("spear_damage_indicator", "Damage Indicator", true);
        spIndYOffset = spearEffects.number("sp_ind_y_offset", "Indicator Y Offset", 6, 32, 1, 10, "px");
        spIndHearts = spearEffects.bool("sp_ind_hearts", "Show Hearts", true);
        spIndRecord = spearEffects.bool("sp_ind_record", "Show Personal Record", true);

        if (spearCfgClass != null) {
            spEffectsMaster = spearEffects.bool("spear_effects_enabled", "Spear Effects",
                    getStaticBool(spearCfgClass, "modEnabled", true));
            spShowOwn = spearEffects.bool("show_own", "Show Own Effects", getStaticBool(spearCfgClass, "showOwnEffects", true));
            spHideFirst = spearEffects.bool("hide_first_person", "Hide Own Pops (1st)", getStaticBool(spearCfgClass, "hideOwnPopsInFirstPerson", false));
            spLungeGhost = spearEffects.bool("lunge_ghost", "Lunge Ghost", getStaticBool(spearCfgClass, "lungeGhostEnabled", true));
            spChargeGhost = spearEffects.bool("charge_ghost", "Charge Ghost", getStaticBool(spearCfgClass, "chargeGhostEnabled", true));
            spGhostFade = spearEffects.bool("ghost_fade", "Ghost Fade Out", getStaticBool(spearCfgClass, "ghostFadeOut", true));
            spUseSkin = spearEffects.bool("use_skin", "Use Player Skin", getStaticBool(spearCfgClass, "useSkin", true));
            spDisperse = spearEffects.bool("disperse", "Disperse", getStaticBool(spearCfgClass, "disperse", false));
            spFilled = spearEffects.bool("filled_model", "Filled Model", getStaticBool(spearCfgClass, "filledModelEnabled", true));
            spWire = spearEffects.bool("wireframe", "Wireframe", getStaticBool(spearCfgClass, "wireframeEnabled", false));
            spLungeFx = spearEffects.bool("lunge_effects", "Lunge Effects", getStaticBool(spearCfgClass, "lungeEffectsEnabled", true));
            spLungeWind = spearEffects.bool("lunge_wind", "Lunge Wind Streak", getStaticBool(spearCfgClass, "lungeWindStreakEnabled", true));
            spLungeDrop = spearEffects.bool("lunge_droplets", "Lunge Droplets", getStaticBool(spearCfgClass, "lungeDropletsEnabled", false));
            spLungeHeart = spearEffects.bool("lunge_heart", "Lunge Heart", getStaticBool(spearCfgClass, "lungeHeartEnabled", false));
            spLungeRing = spearEffects.bool("lunge_ring", "Lunge Ring", getStaticBool(spearCfgClass, "lungeRingEnabled", true));
            spLungeStar = spearEffects.bool("lunge_star", "Lunge Star", getStaticBool(spearCfgClass, "lungeStarEnabled", false));
            spLungeArc = spearEffects.bool("lunge_arc", "Lunge Lightning Arc", getStaticBool(spearCfgClass, "lungeLightningArcEnabled", false));
            spChargeFx = spearEffects.bool("charge_effects", "Charge Effects", getStaticBool(spearCfgClass, "chargeEffectsEnabled", true));
            spChargeWind = spearEffects.bool("charge_wind", "Charge Wind Streak", getStaticBool(spearCfgClass, "chargeWindStreakEnabled", true));
            spChargeDrop = spearEffects.bool("charge_droplets", "Charge Droplets", getStaticBool(spearCfgClass, "chargeDropletsEnabled", false));
            spChargeHeart = spearEffects.bool("charge_heart", "Charge Heart", getStaticBool(spearCfgClass, "chargeHeartEnabled", false));
            spChargeRing = spearEffects.bool("charge_ring", "Charge Ring", getStaticBool(spearCfgClass, "chargeRingEnabled", true));
            spChargeStar = spearEffects.bool("charge_star", "Charge Star", getStaticBool(spearCfgClass, "chargeStarEnabled", false));
            spChargeArc = spearEffects.bool("charge_arc", "Charge Lightning Arc", getStaticBool(spearCfgClass, "chargeLightningArcEnabled", false));
            spLastHash = spearHash();
        }
    }

    private static void syncSpearEffects() {
        if (spearCfgClass == null || spearEffects == null || spEffectsMaster == null) return;
        int h = spearHash();
        if (h == spLastHash) return;
        spLastHash = h;
        setStatic(spearCfgClass, "modEnabled", spearEffects.enabled && spEffectsMaster.value);
        setStatic(spearCfgClass, "showOwnEffects", spShowOwn.value);
        setStatic(spearCfgClass, "hideOwnPopsInFirstPerson", spHideFirst.value);
        setStatic(spearCfgClass, "lungeGhostEnabled", spLungeGhost.value);
        setStatic(spearCfgClass, "chargeGhostEnabled", spChargeGhost.value);
        setStatic(spearCfgClass, "ghostFadeOut", spGhostFade.value);
        setStatic(spearCfgClass, "useSkin", spUseSkin.value);
        setStatic(spearCfgClass, "disperse", spDisperse.value);
        setStatic(spearCfgClass, "filledModelEnabled", spFilled.value);
        setStatic(spearCfgClass, "wireframeEnabled", spWire.value);
        setStatic(spearCfgClass, "lungeEffectsEnabled", spLungeFx.value);
        setStatic(spearCfgClass, "lungeWindStreakEnabled", spLungeWind.value);
        setStatic(spearCfgClass, "lungeDropletsEnabled", spLungeDrop.value);
        setStatic(spearCfgClass, "lungeHeartEnabled", spLungeHeart.value);
        setStatic(spearCfgClass, "lungeRingEnabled", spLungeRing.value);
        setStatic(spearCfgClass, "lungeStarEnabled", spLungeStar.value);
        setStatic(spearCfgClass, "lungeLightningArcEnabled", spLungeArc.value);
        setStatic(spearCfgClass, "chargeEffectsEnabled", spChargeFx.value);
        setStatic(spearCfgClass, "chargeWindStreakEnabled", spChargeWind.value);
        setStatic(spearCfgClass, "chargeDropletsEnabled", spChargeDrop.value);
        setStatic(spearCfgClass, "chargeHeartEnabled", spChargeHeart.value);
        setStatic(spearCfgClass, "chargeRingEnabled", spChargeRing.value);
        setStatic(spearCfgClass, "chargeStarEnabled", spChargeStar.value);
        setStatic(spearCfgClass, "chargeLightningArcEnabled", spChargeArc.value);
    }

    private static int spearHash() {
        return Objects.hash(spearEffects.enabled,
                spEffectsMaster != null && spEffectsMaster.value,
                spDamageIndicator != null && spDamageIndicator.value,
                spShowOwn.value, spHideFirst.value, spLungeGhost.value,
                spChargeGhost.value, spGhostFade.value, spUseSkin.value, spDisperse.value, spFilled.value,
                spWire.value, spLungeFx.value, spLungeWind.value, spLungeDrop.value, spLungeHeart.value,
                spLungeRing.value, spLungeStar.value, spLungeArc.value, spChargeFx.value, spChargeWind.value,
                spChargeDrop.value, spChargeHeart.value, spChargeRing.value, spChargeStar.value, spChargeArc.value);
    }

    private static void registerVisuality() {
        try {
            Class<?> mod = Class.forName("visuality.VisualityMod");
            visConfig = mod.getField("config").get(null);
            visWaterCircles = getObj(visConfig, "waterCircles");
            visuality = findOrAdd("meld_visuality", "Visuality",
                    "Ambient particles: slime blobs, charge sparkles, water circles, hit particles, and shiny gear.",
                    Items.AMETHYST_SHARD, true);

            visSlime = visuality.bool("slime", "Slime Blobs", getBool(visConfig, "slimeEnabled", true));
            visCharge = visuality.bool("charge", "Charge Sparkles", getBool(visConfig, "chargeEnabled", true));
            visSparkle = visuality.bool("sparkle", "Sparkles", getBool(visConfig, "sparkleEnabled", true));
            visSoul = visuality.bool("soul", "Soul Particles", getBool(visConfig, "soulEnabled", true));
            visWater = visuality.bool("water_circles", "Water Circles", getBool(visWaterCircles, "enabled", true));
            visWaterDensity = visuality.number("water_density", "Circle Density", 1, 20, 1,
                    clamp(getInt(visWaterCircles, "density", 10), 1, 20), "");
            visWaterRadius = visuality.number("water_radius", "Circle Radius", 1, 32, 1,
                    clamp(getInt(visWaterCircles, "radius", 16), 1, 32), "");
            visWaterColor = visuality.bool("water_colored", "Colored Circles", getBool(visWaterCircles, "colored", true));
            visHit = visuality.bool("hit_particles", "Hit Particles", getBool(visConfig, "hitParticlesEnabled", true));
            visArmor = visuality.bool("shiny_armor", "Shiny Armor", getBool(visConfig, "shinyArmorEnabled", true));
            visBlocks = visuality.bool("shiny_blocks", "Shiny Blocks", getBool(visConfig, "shinyBlocksEnabled", true));
            visLastHash = visHash();
        } catch (Throwable ignored) {
            visConfig = null;
        }
    }

    private static void syncVisuality() {
        if (visConfig == null || visuality == null) return;
        int h = visHash();
        if (h == visLastHash) return;
        visLastHash = h;
        boolean on = visuality.enabled;
        setField(visConfig, "slimeEnabled", on && visSlime.value);
        setField(visConfig, "chargeEnabled", on && visCharge.value);
        setField(visConfig, "sparkleEnabled", on && visSparkle.value);
        setField(visConfig, "soulEnabled", on && visSoul.value);
        if (visWaterCircles != null) {
            setField(visWaterCircles, "enabled", on && visWater.value);
            setInt(visWaterCircles, "density", (int) Math.round(visWaterDensity.value));
            setInt(visWaterCircles, "radius", (int) Math.round(visWaterRadius.value));
            setField(visWaterCircles, "colored", visWaterColor.value);
        }
        setField(visConfig, "hitParticlesEnabled", on && visHit.value);
        setField(visConfig, "shinyArmorEnabled", on && visArmor.value);
        setField(visConfig, "shinyBlocksEnabled", on && visBlocks.value);
        try {
            Class<?> autoCfg = Class.forName("me.shedaniel.autoconfig.AutoConfig");
            Class<?> cls = Class.forName("visuality.config.VisualityClothConfig");
            Object holder = autoCfg.getMethod("getConfigHolder", Class.class).invoke(null, cls);
            invokeNoArg(holder, "save");
        } catch (Throwable ignored) { }
    }

    private static int visHash() {
        return Objects.hash(visuality.enabled, visSlime.value, visCharge.value, visSparkle.value,
                visSoul.value, visWater.value, visWaterDensity.value, visWaterRadius.value,
                visWaterColor.value, visHit.value, visArmor.value, visBlocks.value);
    }

    private static void registerStfu() {
        try {
            Class<?> cfgClass = Class.forName("stfu.config.Config");
            stfuHandler = cfgClass.getField("HANDLER").get(null);
            stfuConfig = cfgClass.getMethod("get").invoke(null);
            stfu = findOrAdd("meld_stfu", "Stfu",
                    "Removes chat spam, toasts, loading terrain, fades, weather, night vision flicker, and more.",
                    Items.GOAT_HORN, true);

            stfuMaxChat = stfu.number("max_chat_history", "Max Chat History", 100, 5000, 100,
                    clamp(getInt(stfuConfig, "maxChatHistory", 100), 100, 5000), "");
            stfuAdvChat = stfu.bool("announce_advancements", "Announce Advancements", getBool(stfuConfig, "announceAdvancements", true));
            stfuAdvToast = stfu.bool("advancement_toasts", "Advancement Toasts", getBool(stfuConfig, "advancementToasts", true));
            stfuRecipeToast = stfu.bool("recipe_toasts", "Recipe Toasts", getBool(stfuConfig, "recipeToasts", true));
            stfuAdminChat = stfu.mode("admin_chat", "Admin Chat", enumIndex(stfuConfig, "adminChat"),
                    "Enabled", "Only Players", "Disabled");
            stfuCompactChat = stfu.mode("compact_chat", "Compact Chat", enumIndex(stfuConfig, "compactChat"),
                    "All", "Consecutive", "Never");
            stfuNoWidgetFade = stfu.bool("disable_widget_fade", "Disable Widget Fade", getBool(stfuConfig, "disableWidgetFade", false));
            stfuNoFade = stfu.bool("disable_fade", "Disable Screen Fade", getBool(stfuConfig, "disableFade", false));
            stfuNoSplash = stfu.bool("disable_splash", "Disable Splash", getBool(stfuConfig, "disableSplash", false));
            stfuNoTerrain = stfu.bool("disable_loading_terrain", "Disable Loading Terrain", getBool(stfuConfig, "disableLoadingTerrain", false));
            stfuNoAdvice = stfu.bool("disable_world_advice", "Disable World Advice", getBool(stfuConfig, "disableWorldAdvice", false));
            stfuNightVision = stfu.bool("night_vision_flicker", "Night Vision Flicker", getBool(stfuConfig, "nightVisionFlicker", true));
            stfuNoParticles = stfu.bool("disable_particles", "Disable Particles", getBool(stfuConfig, "disableParticles", false));
            stfuAnimTex = stfu.bool("animate_textures", "Animate Textures", getBool(stfuConfig, "animateTextures", true));
            stfuWeather = stfu.bool("render_weather", "Render Weather", getBool(stfuConfig, "renderWeather", true));
            stfuCombineBars = stfu.bool("combine_bars", "Combine Bars", getBool(stfuConfig, "combineBars", false));
            stfuTrash = stfu.bool("delete_to_trash", "Delete To Trash", getBool(stfuConfig, "deleteToTrash", false));
            stfuUnfocusedVol = stfu.number("unfocused_volume", "Unfocused Volume", 0, 100, 5,
                    clamp(getFloat(stfuConfig, "unfocusedVolume", 1.0f) * 100.0, 0, 100), "%");
            stfuLastHash = stfuHash();
        } catch (Throwable ignored) {
            stfuConfig = null;
        }
    }

    private static void syncStfu() {
        if (stfuConfig == null || stfu == null) return;
        int h = stfuHash();
        if (h == stfuLastHash) return;
        stfuLastHash = h;
        setInt(stfuConfig, "maxChatHistory", (int) Math.round(stfuMaxChat.value));
        setField(stfuConfig, "announceAdvancements", stfuAdvChat.value);
        setField(stfuConfig, "advancementToasts", stfuAdvToast.value);
        setField(stfuConfig, "recipeToasts", stfuRecipeToast.value);
        setEnum(stfuConfig, "adminChat", stfuAdminChat.index);
        setEnum(stfuConfig, "compactChat", stfuCompactChat.index);
        setField(stfuConfig, "disableWidgetFade", stfuNoWidgetFade.value);
        setField(stfuConfig, "disableFade", stfuNoFade.value);
        setField(stfuConfig, "disableSplash", stfuNoSplash.value);
        setField(stfuConfig, "disableLoadingTerrain", stfuNoTerrain.value);
        setField(stfuConfig, "disableWorldAdvice", stfuNoAdvice.value);
        setField(stfuConfig, "nightVisionFlicker", stfuNightVision.value);
        setField(stfuConfig, "disableParticles", stfuNoParticles.value);
        setField(stfuConfig, "animateTextures", stfuAnimTex.value);
        setField(stfuConfig, "renderWeather", stfuWeather.value);
        setField(stfuConfig, "combineBars", stfuCombineBars.value);
        setField(stfuConfig, "deleteToTrash", stfuTrash.value);
        setFloat(stfuConfig, "unfocusedVolume", (float) (stfuUnfocusedVol.value / 100.0));
        invokeNoArg(stfuHandler, "save");
    }

    private static int stfuHash() {
        return Objects.hash(stfu.enabled, stfuMaxChat.value, stfuAdvChat.value, stfuAdvToast.value,
                stfuRecipeToast.value, stfuAdminChat.index, stfuCompactChat.index, stfuNoWidgetFade.value,
                stfuNoFade.value, stfuNoSplash.value, stfuNoTerrain.value, stfuNoAdvice.value,
                stfuNightVision.value, stfuNoParticles.value, stfuAnimTex.value, stfuWeather.value,
                stfuCombineBars.value, stfuTrash.value, stfuUnfocusedVol.value);
    }

    private static void registerScreenshotOverhaul() {
        try {
            Class<?> cfgCls = Class.forName("me.Azz_9.screenshot_overhaul.client.config.Config");
            shotConfig = cfgCls.getMethod("getInstance").invoke(null);
            Class<?> loaderCls = Class.forName("me.Azz_9.screenshot_overhaul.client.config.ConfigLoader");
            shotTrySave = loaderCls.getMethod("trySave");

            shotOverhaul = findOrAdd("meld_screenshot_overhaul", "Screenshot Overhaul",
                    "Built-in screenshot gallery, previews, metadata, panoramas, sounds, and custom names.",
                    Items.PAINTING, getOptBool(shotConfig, "enableWholeMod", true));

            shotPreview = shotOverhaul.bool("show_preview", "Show Preview",
                    getOptBool(shotConfig, "showPreview", true));
            shotPlacement = shotOverhaul.mode("preview_placement", "Preview Placement",
                    getOptEnumIndex(shotConfig, "previewPlacement", 2),
                    "Top Left", "Top Right", "Bottom Right", "Bottom Left");
            shotChatMsg = shotOverhaul.bool("show_chat_message", "Show Chat Message",
                    getOptBool(shotConfig, "showChatMessage", true));
            shotSound = shotOverhaul.bool("screenshot_sound", "Screenshot Sound",
                    getOptBool(shotConfig, "screenshotSound", true));
            shotFlash = shotOverhaul.bool("screenshot_flash", "Screenshot Flash",
                    getOptBool(shotConfig, "screenshotFlash", false));
            shotHideChat = shotOverhaul.bool("hide_chat", "Hide Chat On Capture",
                    getOptBool(shotConfig, "hideChatOnScreenshot", false));
            shotHideHud = shotOverhaul.bool("hide_hud", "Hide HUD On Capture",
                    getOptBool(shotConfig, "hideHudOnScreenshot", false));
            shotHideHand = shotOverhaul.bool("hide_hand", "Hide Hand On Capture",
                    getOptBool(shotConfig, "hideHandOnScreenshot", false));
            shotAdvShot = shotOverhaul.bool("advancement_shot", "Advancement Screenshots",
                    getOptBool(shotConfig, "grabScreenshotOnAdvancement", false));
            shotCustomRes = shotOverhaul.bool("use_custom_res", "Custom Resolution",
                    getOptBool(shotConfig, "useCustomResolution", false));
            shotTitleBtn = shotOverhaul.mode("title_btn_style", "Title Button Style",
                    getOptEnumIndex(shotConfig, "titleScreenButtonStyle", 0), "Icon", "Classic");
            shotPauseBtn = shotOverhaul.mode("pause_btn_style", "Pause Button Style",
                    getOptEnumIndex(shotConfig, "pauseScreenButtonStyle", 0), "Icon", "Classic");
            shotLastHash = shotHash();
            shotBound = true;
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to bind Screenshot Overhaul: " + err);
            shotConfig = null;
        }
    }

    private static void syncScreenshotOverhaul() {
        if (shotOverhaul == null || shotConfig == null) return;
        int h = shotHash();
        if (shotBound && h == shotLastHash) return;
        shotBound = true;
        shotLastHash = h;
        setOptValue(shotConfig, "enableWholeMod", shotOverhaul.enabled);
        setOptValue(shotConfig, "showPreview", shotPreview.value);
        setOptEnum(shotConfig, "previewPlacement", shotPlacement.index);
        setOptValue(shotConfig, "showChatMessage", shotChatMsg.value);
        setOptValue(shotConfig, "screenshotSound", shotSound.value);
        setOptValue(shotConfig, "screenshotFlash", shotFlash.value);
        setOptValue(shotConfig, "hideChatOnScreenshot", shotHideChat.value);
        setOptValue(shotConfig, "hideHudOnScreenshot", shotHideHud.value);
        setOptValue(shotConfig, "hideHandOnScreenshot", shotHideHand.value);
        setOptValue(shotConfig, "grabScreenshotOnAdvancement", shotAdvShot.value);
        setOptValue(shotConfig, "useCustomResolution", shotCustomRes.value);
        setOptEnum(shotConfig, "titleScreenButtonStyle", shotTitleBtn.index);
        setOptEnum(shotConfig, "pauseScreenButtonStyle", shotPauseBtn.index);
        try {
            if (shotTrySave != null) shotTrySave.invoke(null);
        } catch (Throwable ignored) { }
    }

    private static int shotHash() {
        return Objects.hash(shotOverhaul.enabled, shotPreview.value, shotPlacement.index, shotChatMsg.value,
                shotSound.value, shotFlash.value, shotHideChat.value, shotHideHud.value, shotHideHand.value,
                shotAdvShot.value, shotCustomRes.value, shotTitleBtn.index, shotPauseBtn.index);
    }

    private static boolean getOptBool(Object cfg, String fieldName, boolean fallback) {
        try {
            Object opt = getObj(cfg, fieldName);
            if (opt == null) return fallback;
            Object val = opt.getClass().getMethod("getValue").invoke(opt);
            return val instanceof Boolean b ? b : fallback;
        } catch (Throwable ignored) { return fallback; }
    }

    private static int getOptEnumIndex(Object cfg, String fieldName, int fallback) {
        try {
            Object opt = getObj(cfg, fieldName);
            if (opt == null) return fallback;
            Object val = opt.getClass().getMethod("getValue").invoke(opt);
            return val instanceof Enum<?> e ? e.ordinal() : fallback;
        } catch (Throwable ignored) { return fallback; }
    }

    private static void setOptValue(Object cfg, String fieldName, Object value) {
        try {
            Object opt = getObj(cfg, fieldName);
            if (opt == null) return;
            opt.getClass().getMethod("setValue", Object.class).invoke(opt, value);
        } catch (Throwable ignored) { }
    }

    private static void setOptEnum(Object cfg, String fieldName, int index) {
        try {
            Object opt = getObj(cfg, fieldName);
            if (opt == null) return;
            Class<?> type = (Class<?>) opt.getClass().getMethod("getValueType").invoke(opt);
            Object[] constants = type != null ? type.getEnumConstants() : null;
            if (constants != null && constants.length > 0) {
                Object chosen = constants[Math.max(0, Math.min(constants.length - 1, index))];
                opt.getClass().getMethod("setValue", Object.class).invoke(opt, chosen);
            }
        } catch (Throwable ignored) { }
    }

    /** Attaches Mend IQ settings directly inside the combined XP module (26.3). */
    public static void registerMendIq(Module xpHost) {
        if (xpHost == null || mendHost != null) return;
        mendHost = xpHost;
        try {
            Class<?> client = Class.forName("dev.mendinginfo.MendingInfoClient");
            mendCfgField = client.getDeclaredField("config");
            mendCfgField.setAccessible(true);
            mendLoadoutField = client.getDeclaredField("LOADOUT");
            mendLoadoutField.setAccessible(true);
            mendSetEnabled = client.getDeclaredMethod("setEnabled", boolean.class);
            mendSetEnabled.setAccessible(true);

            Class<?> loadoutCls = Class.forName("dev.mendinginfo.MendingLoadout");
            mendBottlesFor = loadoutCls.getDeclaredMethod("bottlesFor", Player.class, int.class);
            mendBottlesFor.setAccessible(true);
            mendBottleCounts = loadoutCls.getDeclaredMethod("bottleCounts", Player.class);
            mendBottleCounts.setAccessible(true);
            mendTrackedPiece = loadoutCls.getDeclaredMethod("trackedPiece", Player.class, ItemStack.class);
            mendTrackedPiece.setAccessible(true);

            Class<?> cfgCls = Class.forName("dev.mendinginfo.MendingConfig");
            mendColorAt = cfgCls.getDeclaredMethod("colorAt", int.class);
            mendColorAt.setAccessible(true);

            Class<?> planCls = Class.forName("dev.mendinginfo.MendingPlan");
            mendRemaining = planCls.getDeclaredMethod("remaining", ItemStack.class);
            mendRemaining.setAccessible(true);

            Class<?> hudCls = Class.forName("dev.mendinginfo.MendingHud");
            mendPriorityColor = hudCls.getDeclaredMethod("priorityColor", int[].class, int.class, cfgCls);
            mendPriorityColor.setAccessible(true);

            mendConfig = mendCfgField.get(null);

            mendIqEnabled = xpHost.bool("mend_iq_enabled", "Mend IQ", true);
            mendAboveUku = xpHost.bool("mend_above_uku", "Show Above Armor HUD", true);
            mendHudBottles = xpHost.bool("hud_bottles", "HUD Bottles", true);
            mendHudHl = xpHost.bool("hud_highlights", "HUD Highlights", true);
            mendInvVis = xpHost.bool("inventory_visible", "Inventory Overlay", true);
            mendArmorHl = xpHost.bool("armor_highlights", "Armor Highlights", true);
            mendGreenHl = xpHost.bool("green_highlights", "Green Highlights", true);
            mendPriority = xpHost.bool("xp_priority", "Use XP Priority", false);
            mendStacked = xpHost.bool("stacked_bottles", "Stacked Bottles", true);
            mendGlint = xpHost.bool("bottle_glint", "Bottle Glint", true);
            mendOpacity = xpHost.number("highlight_opacity", "Highlight Opacity", 10, 100, 5, 29, "%");
            mendShowArmorHud = xpHost.bool("show_mend_armor_hud", "Standalone Mend HUD", false);
            mendScaleMode = xpHost.mode("hud_scale_mode", "Standalone HUD Scale", 0,
                    "Auto", "1", "2", "3", "4", "5", "6");
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to bind Mend IQ: " + err);
            mendCfgField = null;
        }
    }

    private static void syncMendIq() {
        if (mendHost == null || mendCfgField == null || mendIqEnabled == null) return;
        try {
            mendConfig = mendCfgField.get(null);
        } catch (Throwable ignored) {
            return;
        }
        if (mendConfig == null) return;
        int h = mendHash();
        if (mendBound && h == mendLastHash) return;
        mendBound = true;
        mendLastHash = h;
        try {
            boolean active = mendHost.enabled && mendIqEnabled.value;
            mendSetEnabled.invoke(null, active);
            boolean standaloneHud = active && mendShowArmorHud.value;
            setField(mendConfig, "visible", standaloneHud);
            setField(mendConfig, "hudBottlesVisible", standaloneHud && mendHudBottles.value);
            setField(mendConfig, "inventoryVisible", mendInvVis.value);
            setField(mendConfig, "armorHighlights", mendArmorHl.value);
            setField(mendConfig, "greenHighlights", mendGreenHl.value);
            setField(mendConfig, "hudHighlights", mendHudHl.value);
            setField(mendConfig, "useXpPriority", mendPriority.value);
            setField(mendConfig, "stackedBottles", mendStacked.value);
            setField(mendConfig, "bottleGlint", mendGlint.value);
            setInt(mendConfig, "highlightOpacity", (int) Math.round(mendOpacity.value));
            setInt(mendConfig, "hudGuiScale", Math.max(0, Math.min(6, mendScaleMode.index)));
            Method save = mendConfig.getClass().getDeclaredMethod("save");
            save.setAccessible(true);
            save.invoke(mendConfig);
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to sync Mend IQ config: " + err);
        }
    }

    private static int mendHash() {
        return Objects.hash(mendHost.enabled, mendIqEnabled.value, mendAboveUku.value,
                mendShowArmorHud.value, mendHudBottles.value, mendInvVis.value,
                mendArmorHl.value, mendGreenHl.value, mendHudHl.value, mendPriority.value,
                mendStacked.value, mendGlint.value, mendOpacity.value, mendScaleMode.index);
    }

    public static boolean showMendAboveUku() {
        return mendHost != null && mendHost.enabled && mendIqEnabled != null && mendIqEnabled.value
                && mendAboveUku != null && mendAboveUku.value
                && (mendShowArmorHud == null || !mendShowArmorHud.value)
                && mendConfig != null && mendLoadoutField != null;
    }

    public static boolean showMendHudBottles() {
        return mendHudBottles != null && mendHudBottles.value;
    }

    public static boolean showMendHudHighlights() {
        return mendHudHl != null && mendHudHl.value;
    }

    public static boolean isMendBottleGlint() {
        return mendGlint == null || mendGlint.value;
    }

    /** Maps EquipmentSlot to MendingLoadout.SLOTS index (0=FEET, 1=LEGS, 2=CHEST, 3=HEAD). */
    private static int mendSlotIndex(EquipmentSlot slot) {
        return switch (slot) {
            case FEET -> 0;
            case LEGS -> 1;
            case CHEST -> 2;
            case HEAD -> 3;
            default -> -1;
        };
    }

    public static int getMendBottles(Player player, EquipmentSlot slot) {
        if (player == null || mendLoadoutField == null || mendBottlesFor == null) return 0;
        int idx = mendSlotIndex(slot);
        if (idx < 0) return 0;
        try {
            Object loadout = mendLoadoutField.get(null);
            if (loadout == null) return 0;
            return (Integer) mendBottlesFor.invoke(loadout, player, idx);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int getMendRemaining(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageableItem()) return -1;
        try {
            if (mendRemaining != null) return (Integer) mendRemaining.invoke(null, stack);
        } catch (Throwable ignored) { }
        return Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
    }

    public static boolean isMendPercentDisplay() {
        Object disp = getObj(mendConfig, "display");
        return disp != null && "PERCENT".equals(disp.toString());
    }

    public static int getMendPieceColor(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageableItem()) return 0xFFFFFFFF;
        try {
            Object loadout = mendLoadoutField != null ? mendLoadoutField.get(null) : null;
            int tracked = (loadout != null && mendTrackedPiece != null && player != null)
                    ? (Integer) mendTrackedPiece.invoke(loadout, player, stack) : -1;
            if (tracked >= 0 && mendPriority != null && mendPriority.value
                    && mendBottleCounts != null && mendPriorityColor != null && mendConfig != null) {
                int[] counts = (int[]) mendBottleCounts.invoke(loadout, player);
                if (counts != null) {
                    return (Integer) mendPriorityColor.invoke(null, counts, tracked, mendConfig);
                }
            }
            if (mendConfig != null && Boolean.TRUE.equals(getObj(mendConfig, "customColors")) && mendColorAt != null) {
                int rem = getMendRemaining(stack);
                int pct = (int) ((100L * rem) / Math.max(1, stack.getMaxDamage()));
                return (Integer) mendColorAt.invoke(mendConfig, pct);
            }
        } catch (Throwable ignored) { }
        return 0xFF000000 | stack.getBarColor();
    }

    public static int getMendHighlightTint(int pieceColor, int bottleCount) {
        if (!showMendHudHighlights() || mendOpacity == null) return 0;
        int opacity = (int) Math.round(mendOpacity.value);
        if (opacity <= 0) return 0;
        if (bottleCount == 0 && mendGreenHl != null && !mendGreenHl.value) return 0;
        int alpha = Math.round(255.0F * opacity / 100.0F);
        return (alpha << 24) | (pieceColor & 0x00FFFFFF);
    }

    private static void registerExplosiveEnhancement() {
        try {
            Class<?> cfgCls = Class.forName("net.superkat.explosiveenhancement.config.ExplosiveConfig");
            explosiveConfig = cfgCls.getField("INSTANCE").get(null);
            if (explosiveConfig == null) return;

            explosiveMod = findOrAdd("meld_explosive_enhancement", "Explosive Enhancement",
                    "Enhanced surface and underwater explosion blast waves, fireballs, sparks, and bubbles.",
                    Items.TNT, getBool(explosiveConfig, "modEnabled", true));

            eeBlastWave = explosiveMod.bool("ee_blast_wave", "Blast Wave", getBool(explosiveConfig, "showBlastWave", true));
            eeFireball = explosiveMod.bool("ee_fireball", "Fireball", getBool(explosiveConfig, "showFireball", true));
            eeSparks = explosiveMod.bool("ee_sparks", "Sparks", getBool(explosiveConfig, "showSparks", true));
            eeSparkSize = explosiveMod.number("ee_spark_size", "Spark Size", 0.5, 10.0, 0.1,
                    clamp(getFloat(explosiveConfig, "sparkSize", 5.3f), 0.5, 10.0), "");
            eeSparkOp = explosiveMod.number("ee_spark_opacity", "Spark Opacity", 0, 100, 5,
                    clamp(getFloat(explosiveConfig, "sparkOpacity", 0.7f) * 100.0, 0, 100), "%");
            eeMushroom = explosiveMod.bool("ee_mushroom", "Mushroom Cloud", getBool(explosiveConfig, "showMushroomCloud", true));
            eeEmissive = explosiveMod.bool("ee_emissive", "Emissive Explosion", getBool(explosiveConfig, "emissiveExplosion", true));
            eeDefExp = explosiveMod.bool("ee_default_exp", "Default Explosion", getBool(explosiveConfig, "showDefaultExplosion", false));
            eeDefSmoke = explosiveMod.bool("ee_default_smoke", "Default Smoke", getBool(explosiveConfig, "showDefaultSmoke", false));

            eeUwOn = explosiveMod.bool("ee_uw_enabled", "Underwater Explosions", getBool(explosiveConfig, "underwaterExplosions", true));
            eeUwBlast = explosiveMod.bool("ee_uw_blast", "Underwater Blast Wave", getBool(explosiveConfig, "showUnderwaterBlastWave", true));
            eeShockwave = explosiveMod.bool("ee_uw_shockwave", "Underwater Shockwave", getBool(explosiveConfig, "showShockwave", true));
            eeUwSparks = explosiveMod.bool("ee_uw_sparks", "Underwater Sparks", getBool(explosiveConfig, "showUnderwaterSparks", false));
            eeUwSparkSize = explosiveMod.number("ee_uw_spark_size", "UW Spark Size", 0.5, 10.0, 0.1,
                    clamp(getFloat(explosiveConfig, "underwaterSparkSize", 4.0f), 0.5, 10.0), "");
            eeUwSparkOp = explosiveMod.number("ee_uw_spark_opacity", "UW Spark Opacity", 0, 100, 5,
                    clamp(getFloat(explosiveConfig, "underwaterSparkOpacity", 0.3f) * 100.0, 0, 100), "%");
            eeBubbles = explosiveMod.number("ee_bubbles", "Bubble Amount", 0, 200, 5,
                    clamp(getInt(explosiveConfig, "bubbleAmount", 50), 0, 200), "");
            eeUwEmissive = explosiveMod.bool("ee_uw_emissive", "Emissive Underwater", getBool(explosiveConfig, "emissiveWaterExplosion", true));
            eeUwDefExp = explosiveMod.bool("ee_uw_default_exp", "Default UW Explosion", getBool(explosiveConfig, "showDefaultExplosionUnderwater", false));
            eeUwDefSmoke = explosiveMod.bool("ee_uw_default_smoke", "Default UW Smoke", getBool(explosiveConfig, "showDefaultSmokeUnderwater", false));

            eeDynSize = explosiveMod.bool("ee_dynamic_size", "Dynamic Size", getBool(explosiveConfig, "dynamicSize", true));
            eeDynUw = explosiveMod.bool("ee_dynamic_uw", "Dynamic Underwater", getBool(explosiveConfig, "dynamicUnderwater", true));
            eeExtraPow = explosiveMod.bool("ee_extra_power", "Extra Power", getBool(explosiveConfig, "extraPower", false));
            eeBigPow = explosiveMod.number("ee_big_power", "Big Extra Power", -4.0, 4.0, 0.1,
                    clamp(getFloat(explosiveConfig, "bigExtraPower", 0.0f), -4.0, 4.0), "");
            eeSmallPow = explosiveMod.number("ee_small_power", "Small Extra Power", -4.0, 4.0, 0.1,
                    clamp(getFloat(explosiveConfig, "smallExtraPower", 0.0f), -4.0, 4.0), "");
            eeSmallFix = explosiveMod.bool("ee_small_fix", "Better Small Explosions", getBool(explosiveConfig, "attemptBetterSmallExplosions", true));
            eeAlways = explosiveMod.bool("ee_always_show", "Always Show", getBool(explosiveConfig, "alwaysShow", false));
            eeStrict = explosiveMod.bool("ee_strict", "Strict Detection", getBool(explosiveConfig, "strictExplosionDetection", false));

            syncExplosiveEnhancement();
        } catch (Throwable err) {
            System.err.println("[Shade] Explosive Enhancement integration skipped: " + err);
        }
    }

    private static void syncExplosiveEnhancement() {
        if (explosiveMod == null || explosiveConfig == null) return;
        int hash = Objects.hash(explosiveMod.enabled, eeBlastWave.value, eeFireball.value, eeSparks.value,
                eeSparkSize.value, eeSparkOp.value, eeMushroom.value, eeEmissive.value, eeDefExp.value, eeDefSmoke.value,
                eeUwOn.value, eeUwBlast.value, eeShockwave.value, eeUwSparks.value, eeUwSparkSize.value, eeUwSparkOp.value,
                eeBubbles.value, eeUwEmissive.value, eeUwDefExp.value, eeUwDefSmoke.value,
                eeDynSize.value, eeDynUw.value, eeExtraPow.value, eeBigPow.value, eeSmallPow.value,
                eeSmallFix.value, eeAlways.value, eeStrict.value);
        if (hash == eeLastHash) return;
        eeLastHash = hash;

        setField(explosiveConfig, "modEnabled", explosiveMod.enabled);
        setField(explosiveConfig, "showBlastWave", eeBlastWave.value);
        setField(explosiveConfig, "showFireball", eeFireball.value);
        setField(explosiveConfig, "showSparks", eeSparks.value);
        setFloat(explosiveConfig, "sparkSize", (float) eeSparkSize.value);
        setFloat(explosiveConfig, "sparkOpacity", (float) (eeSparkOp.value / 100.0));
        setField(explosiveConfig, "showMushroomCloud", eeMushroom.value);
        setField(explosiveConfig, "emissiveExplosion", eeEmissive.value);
        setField(explosiveConfig, "showDefaultExplosion", eeDefExp.value);
        setField(explosiveConfig, "showDefaultSmoke", eeDefSmoke.value);
        setField(explosiveConfig, "underwaterExplosions", eeUwOn.value);
        setField(explosiveConfig, "showUnderwaterBlastWave", eeUwBlast.value);
        setField(explosiveConfig, "showShockwave", eeShockwave.value);
        setField(explosiveConfig, "showUnderwaterSparks", eeUwSparks.value);
        setFloat(explosiveConfig, "underwaterSparkSize", (float) eeUwSparkSize.value);
        setFloat(explosiveConfig, "underwaterSparkOpacity", (float) (eeUwSparkOp.value / 100.0));
        setInt(explosiveConfig, "bubbleAmount", (int) Math.round(eeBubbles.value));
        setField(explosiveConfig, "emissiveWaterExplosion", eeUwEmissive.value);
        setField(explosiveConfig, "showDefaultExplosionUnderwater", eeUwDefExp.value);
        setField(explosiveConfig, "showDefaultSmokeUnderwater", eeUwDefSmoke.value);
        setField(explosiveConfig, "dynamicSize", eeDynSize.value);
        setField(explosiveConfig, "dynamicUnderwater", eeDynUw.value);
        setField(explosiveConfig, "extraPower", eeExtraPow.value);
        setFloat(explosiveConfig, "bigExtraPower", (float) eeBigPow.value);
        setFloat(explosiveConfig, "smallExtraPower", (float) eeSmallPow.value);
        setField(explosiveConfig, "attemptBetterSmallExplosions", eeSmallFix.value);
        setField(explosiveConfig, "alwaysShow", eeAlways.value);
        setField(explosiveConfig, "strictExplosionDetection", eeStrict.value);
        invokeNoArg(explosiveConfig, "save");
    }

    public static boolean isSpearDamageEnabled() {
        return spearEffects == null || (spearEffects.enabled && (spDamageIndicator == null || spDamageIndicator.value));
    }

    public static int getSpearIndicatorYOffset() {
        return spIndYOffset == null ? 10 : (int) Math.round(spIndYOffset.value);
    }

    public static boolean isSpearIndicatorHearts() {
        return spIndHearts == null || spIndHearts.value;
    }

    public static boolean isSpearIndicatorRecord() {
        return spIndRecord == null || spIndRecord.value;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Object getObj(Object target, String name) {
        if (target == null) return null;
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (Throwable ignored) { return null; }
    }

    private static boolean getBool(Object target, String name, boolean fallback) {
        Object v = getObj(target, name);
        return v instanceof Boolean b ? b : fallback;
    }

    private static int getInt(Object target, String name, int fallback) {
        Object v = getObj(target, name);
        return v instanceof Number n ? n.intValue() : fallback;
    }

    private static float getFloat(Object target, String name, float fallback) {
        Object v = getObj(target, name);
        return v instanceof Number n ? n.floatValue() : fallback;
    }

    private static boolean getStaticBool(Class<?> cls, String name, boolean fallback) {
        try { return cls.getField(name).getBoolean(null); } catch (Throwable ignored) { return fallback; }
    }

    private static void setField(Object target, String name, Object val) {
        if (target == null) return;
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, val);
        } catch (Throwable ignored) { }
    }

    private static void setInt(Object target, String name, int val) {
        if (target == null) return;
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.setInt(target, val);
        } catch (Throwable ignored) { }
    }

    private static void setFloat(Object target, String name, float val) {
        if (target == null) return;
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.setFloat(target, val);
        } catch (Throwable ignored) { }
    }

    private static void setStatic(Class<?> cls, String name, Object val) {
        try { cls.getField(name).set(null, val); } catch (Throwable ignored) { }
    }

    private static int enumIndex(Object target, String name) {
        Object v = getObj(target, name);
        return v instanceof Enum<?> e ? e.ordinal() : 0;
    }

    private static void setEnum(Object target, String name, int index) {
        if (target == null) return;
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            Object[] constants = f.getType().getEnumConstants();
            if (constants != null && constants.length > 0) {
                f.set(target, constants[Math.max(0, Math.min(constants.length - 1, index))]);
            }
        } catch (Throwable ignored) { }
    }

    private static void invokeNoArg(Object target, String name) {
        if (target == null) return;
        try {
            Method m = target.getClass().getMethod(name);
            m.invoke(target);
        } catch (Throwable ignored) { }
    }
}
