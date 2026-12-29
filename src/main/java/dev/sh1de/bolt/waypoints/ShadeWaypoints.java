package dev.sh1de.bolt.waypoints;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;
import pl.smpessentials.module.Setting;

/**
 * Native Shade Waypoints manager & persistence (config/shade_waypoints/<world>.json).
 * Zero external deps, zero per-frame file I/O (loads on join, saves only on edit).
 */
public final class ShadeWaypoints {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<ShadeWaypoint>>() { }.getType();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("shade_waypoints");
    private static final List<ShadeWaypoint> WAYPOINTS = new ArrayList<>();

    public static Module module;
    public static Setting.BoolSetting showDistance;
    public static Setting.BoolSetting showBeam;
    public static Setting.BoolSetting switchToAutoOnDeath;
    public static Setting.BoolSetting autoDeath;
    public static Setting.BoolSetting oldDeathpoints;
    public static Setting.BoolSetting deleteReachedDeathpoints;
    public static Setting.NumberSetting maxDistance;
    public static Setting.NumberSetting markerScale;

    public static KeyMapping quickAddKey;
    public static KeyMapping manageKey;

    private static String currentWorldKey;
    private static boolean wasDead;
    private static boolean registered;

    private ShadeWaypoints() {
    }

    public static void register() {
        if (registered) return;
        registered = true;

        KeyMapping.Category cat = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("dev_sh1de", "waypoints"));
        quickAddKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.dev_sh1de.waypoints.add",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_B,
                cat));
        manageKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.dev_sh1de.waypoints.manage",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_U,
                cat));

        module = findOrAdd("meld_waypoints", "Waypoints",
                "Lightweight colorful 3D waypoints with distance, beams, and auto death markers.",
                true);
        showDistance = module.bool("show_distance", "Show Distance", true);
        showBeam = module.bool("show_beam", "Show Beam", false);
        switchToAutoOnDeath = module.bool("switch_auto_death", "Switch to Auto on Death", true);
        autoDeath = module.bool("auto_death", "Deathpoints", true);
        oldDeathpoints = module.bool("old_deathpoints", "Old Deathpoints", true);
        deleteReachedDeathpoints = module.bool("delete_reached_deathpoints", "Delete Reached Deathpoints", true);
        maxDistance = module.number("max_distance", "Max Render Distance", 32.0, 2048.0, 32.0, 512.0, "m");
        markerScale = module.number("marker_scale", "Marker Scale", 0.5, 2.0, 0.05, 1.0, "x");
        module.key("quick_add_key", "Quick Add Key", () -> quickAddKey);
        module.key("manage_key", "Waypoints Manager Key", () -> manageKey);
    }

    private static Module findOrAdd(String id, String name, String desc, boolean defaultEnabled) {
        for (Module m : Modules.ALL) {
            if (m.id.equals(id)) return m;
        }
        return Modules.add(new Module(id, name, desc, defaultEnabled), Items.COMPASS);
    }

    public static boolean isEnabled() {
        return module != null && module.enabled;
    }

    public static void onJoin(Minecraft mc) {
        String key = resolveWorldKey(mc);
        if (key == null) return;
        currentWorldKey = key;
        wasDead = false;
        load();
    }

    public static void onDisconnect() {
        WAYPOINTS.clear();
        currentWorldKey = null;
        wasDead = false;
    }

    public static void tick(Minecraft mc) {
        if (mc == null || mc.player == null || mc.level == null) return;
        if (currentWorldKey == null) {
            onJoin(mc);
        }

        // Handle keybinds only when no screen is open
        if (mc.gui.screen() == null) {
            while (quickAddKey != null && quickAddKey.consumeClick()) {
                mc.gui.setScreen(new ShadeWaypointEditScreen(null, null));
            }
            while (manageKey != null && manageKey.consumeClick()) {
                mc.gui.setScreen(new ShadeWaypointsScreen(null));
            }
        }

        // Auto death waypoint on edge transition
        boolean dead = mc.player.isDeadOrDying();
        if (dead && !wasDead && autoDeath != null && autoDeath.value) {
            if (switchToAutoOnDeath != null && switchToAutoOnDeath.value && module != null) {
                module.enabled = true;
            }
            addDeathWaypoint(mc.player);
        }
        wasDead = dead;

        // Delete reached deathpoints when player returns within 4m
        if (!dead && deleteReachedDeathpoints != null && deleteReachedDeathpoints.value && !WAYPOINTS.isEmpty()) {
            String dim = currentDimension(mc);
            boolean removed = WAYPOINTS.removeIf(wp ->
                    isDeathWaypoint(wp) && dim.equals(wp.dimension)
                            && mc.player.distanceToSqr(wp.x + 0.5, wp.y + 0.5, wp.z + 0.5) <= 16.0);
            if (removed) {
                save();
            }
        }
    }

    private static boolean isDeathWaypoint(ShadeWaypoint wp) {
        return wp != null && wp.name != null
                && (wp.name.equals("Death") || wp.name.startsWith("Death #") || wp.name.startsWith("Death ("));
    }

    private static void addDeathWaypoint(LocalPlayer player) {
        String dim = currentDimension(Minecraft.getInstance());
        boolean keepOld = oldDeathpoints != null && oldDeathpoints.value;
        String label = "Death";
        if (!keepOld) {
            WAYPOINTS.removeIf(wp -> isDeathWaypoint(wp) && dim.equals(wp.dimension));
        } else {
            int count = 0;
            for (ShadeWaypoint wp : WAYPOINTS) {
                if (isDeathWaypoint(wp) && dim.equals(wp.dimension)) count++;
            }
            if (count > 0) label = "Death #" + (count + 1);
        }
        ShadeWaypoint death = new ShadeWaypoint(
                label, "D",
                (int) Math.floor(player.getX()),
                (int) Math.floor(player.getY()),
                (int) Math.floor(player.getZ()),
                0xFFFF4C4C,
                dim,
                true);
        WAYPOINTS.add(0, death);
        save();
    }

    public static String currentDimension(Minecraft mc) {
        if (mc == null || mc.level == null) return "minecraft:overworld";
        return mc.level.dimension().identifier().toString();
    }

    public static List<ShadeWaypoint> all() {
        return new ArrayList<>(WAYPOINTS);
    }

    public static List<ShadeWaypoint> snapshotForRender() {
        return WAYPOINTS;
    }

    public static void addOrUpdate(ShadeWaypoint wp) {
        if (wp == null) return;
        ensureWorldKey();
        for (int i = 0; i < WAYPOINTS.size(); i++) {
            if (WAYPOINTS.get(i).id.equals(wp.id)) {
                WAYPOINTS.set(i, wp);
                save();
                return;
            }
        }
        WAYPOINTS.add(wp);
        save();
    }

    public static void toggle(String id) {
        if (id == null) return;
        for (ShadeWaypoint wp : WAYPOINTS) {
            if (id.equals(wp.id)) {
                wp.enabled = !wp.enabled;
                save();
                return;
            }
        }
    }

    public static void delete(String id) {
        if (id == null) return;
        if (WAYPOINTS.removeIf(wp -> id.equals(wp.id))) {
            save();
        }
    }

    public static void teleport(ShadeWaypoint wp) {
        Minecraft mc = Minecraft.getInstance();
        if (wp == null || mc.player == null || mc.player.connection == null) return;
        String cmd = "tp @s " + wp.x + " " + wp.y + " " + wp.z;
        mc.player.connection.sendCommand(cmd);
    }

    private static void ensureWorldKey() {
        if (currentWorldKey == null) {
            String key = resolveWorldKey(Minecraft.getInstance());
            if (key != null) {
                currentWorldKey = key;
                load();
            }
        }
    }

    private static String resolveWorldKey(Minecraft mc) {
        if (mc == null) return null;
        try {
            ServerData server = mc.getCurrentServer();
            if (server != null && server.ip != null && !server.ip.isBlank()) {
                return "srv_" + slug(server.ip);
            }
            IntegratedServer integrated = mc.getSingleplayerServer();
            if (integrated != null) {
                return "sp_" + slug(integrated.getWorldData().getLevelName());
            }
        } catch (Throwable ignored) {
        }
        return mc.level != null ? "world_default" : null;
    }

    private static String slug(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "default" : (s.length() > 48 ? s.substring(0, 48) : s);
    }

    private static Path fileForCurrent() {
        return DIR.resolve(currentWorldKey + ".json");
    }

    private static void load() {
        WAYPOINTS.clear();
        if (currentWorldKey == null) return;
        Path file = fileForCurrent();
        if (!Files.isRegularFile(file)) return;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<ShadeWaypoint> loaded = GSON.fromJson(reader, LIST_TYPE);
            if (loaded != null) {
                for (ShadeWaypoint wp : loaded) {
                    if (wp == null) continue;
                    wp.name = ShadeWaypoint.sanitizeName(wp.name);
                    wp.symbol = ShadeWaypoint.sanitizeSymbol(wp.symbol, wp.name);
                    wp.color = (wp.color & 0x00FFFFFF) | 0xFF000000;
                    if (wp.dimension == null || wp.dimension.isBlank()) wp.dimension = "minecraft:overworld";
                    if (wp.id == null || wp.id.isBlank()) wp.id = java.util.UUID.randomUUID().toString();
                    WAYPOINTS.add(wp);
                }
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to load waypoints: " + err);
        }
    }

    private static void save() {
        if (currentWorldKey == null) return;
        try {
            Files.createDirectories(DIR);
            try (Writer writer = Files.newBufferedWriter(fileForCurrent(), StandardCharsets.UTF_8)) {
                GSON.toJson(WAYPOINTS, LIST_TYPE, writer);
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to save waypoints: " + err);
        }
    }
}
