package dev.sh1de.bolt.gui;

import dev.sh1de.bolt.client.MeldIntegratedMods;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import pl.smpessentials.Config;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;

/** Built-in and custom 1-click module profiles for Meld. */
public final class MeldProfiles {
    public enum Preset {
        CRYSTAL_PVP("Crystal PvP", "Turns on PvP HUD, shields, totem pop, MasEffects, fast XP & clear view."),
        SWORD_MACE("Sword / Mace", "Turns on mace & spear visuals, combat HUD, hitboxes & clean crosshair."),
        SMP("SMP / Survival", "Enables QoL, screenshots, map preview, connected glass & chat tools."),
        MINIMAL("Minimal FPS", "Keeps only 12 light essentials. Turns off heavy particles & trails.");

        public final String title;
        public final String description;

        Preset(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    public static Preset activePreset;

    private static final Set<String> CRYSTAL_DISABLE = Set.of(
            "meld_boat_item_view", "meld_no_sign_gui", "meld_map_in_slot", "meld_better_f1"
    );
    private static final Set<String> SWORD_DISABLE = Set.of(
            "meld_boat_item_view", "meld_no_sign_gui", "meld_map_in_slot"
    );
    private static final Set<String> SMP_ENABLE = Set.of(
            "meld_armor_hud", "meld_fresh_armor_hud", "meld_totem",
            "meld_map_in_slot", "meld_better_f1", "meld_screenshot_overhaul",
            "meld_click_through", "meld_mouse_tweaks", "meld_xp", "custom_chat",
            "clear_water", "clear_lava", "clear_fog", "fullbright", "saturation",
            "low_fire", "meld_glowing_trims", "meld_stfu"
    );
    private static final Set<String> MINIMAL_KEEP = Set.of(
            "fps", "ping", "low_fire", "meld_armor_hud", "meld_totem",
            "fullbright", "clear_fog", "clear_water", "clear_lava", "meld_stfu",
            "server_list", "custom_chat"
    );

    private MeldProfiles() { }

    public static int applyPreset(Preset preset) {
        int enabledCount = 0;
        for (Module m : Modules.ALL) {
            boolean next = switch (preset) {
                case CRYSTAL_PVP -> !CRYSTAL_DISABLE.contains(m.id);
                case SWORD_MACE -> !SWORD_DISABLE.contains(m.id);
                case SMP -> SMP_ENABLE.contains(m.id) || m.id.equals("fps") || m.id.equals("ping")
                        || m.id.equals("coordinates") || m.id.equals("server_list")
                        || m.id.equals("meld_connected_glass");
                case MINIMAL -> MINIMAL_KEEP.contains(m.id);
            };
            m.enabled = next;
            if (next) enabledCount++;
        }
        activePreset = preset;
        Config.save();
        MeldIntegratedMods.sync();
        return enabledCount;
    }

    public static boolean hasCustomProfile() {
        return Files.isRegularFile(customPath());
    }

    public static int saveCustom() {
        Properties props = new Properties();
        int enabledCount = 0;
        for (Module m : Modules.ALL) {
            props.setProperty(m.id, Boolean.toString(m.enabled));
            if (m.enabled) enabledCount++;
        }
        Path path = customPath();
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Shade custom module profile");
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to save custom profile: " + err);
            return -1;
        }
        return enabledCount;
    }

    public static int loadCustom() {
        Path path = customPath();
        if (!Files.isRegularFile(path)) return -1;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to load custom profile: " + err);
            return -1;
        }
        int enabledCount = 0;
        for (Module m : Modules.ALL) {
            String raw = props.getProperty(m.id);
            if (raw != null) {
                m.enabled = Boolean.parseBoolean(raw);
            }
            if (m.enabled) enabledCount++;
        }
        activePreset = null;
        Config.save();
        MeldIntegratedMods.sync();
        return enabledCount;
    }

    private static Path customPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("meld-custom-profile.properties");
    }
}
