package dev.sh1de.bolt.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.client.MeldIntegratedMods;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import pl.smpessentials.Config;
import pl.smpessentials.module.HudModule;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;
import pl.smpessentials.module.Setting;

/**
 * Phase 4 custom profiles system stored in config/shade_profiles/<slug>.properties.
 * Saves/restores module toggles, all setting values, favorites, and HUD positions/scales live.
 */
public final class MeldShadeProfiles {
    public record ProfileInfo(String slug, String name, int enabledCount, int favoriteCount) {
    }

    public static final String DEFAULT_SLUG = "default";
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("shade_profiles");

    private MeldShadeProfiles() {
    }

    public static void ensureInitialized() {
        try {
            Files.createDirectories(DIR);
            if (!Files.isRegularFile(pathFor(DEFAULT_SLUG))) {
                writeProfile(DEFAULT_SLUG, "Default");
            }
            if (BOLTClient.activeProfileSlug == null || BOLTClient.activeProfileSlug.isBlank()
                    || !Files.isRegularFile(pathFor(BOLTClient.activeProfileSlug))) {
                BOLTClient.activeProfileSlug = DEFAULT_SLUG;
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to init shade_profiles: " + err);
        }
    }

    public static List<ProfileInfo> listProfiles() {
        ensureInitialized();
        List<ProfileInfo> result = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(DIR, "*.properties")) {
            for (Path p : stream) {
                String fileName = p.getFileName().toString();
                String slug = fileName.substring(0, fileName.length() - ".properties".length());
                Properties props = loadProps(p);
                String name = props.getProperty("profile.name", slug);
                int enabled = 0;
                for (Module m : Modules.ALL) {
                    String raw = props.getProperty("mod." + m.id + ".enabled");
                    if (raw != null && Boolean.parseBoolean(raw)) enabled++;
                }
                int favs = 0;
                String favStr = props.getProperty("favorites", "");
                if (!favStr.isBlank()) {
                    for (String t : favStr.split(",")) {
                        if (!t.isBlank()) favs++;
                    }
                }
                result.add(new ProfileInfo(slug, name, enabled, favs));
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to list shade_profiles: " + err);
        }
        result.sort(Comparator
                .<ProfileInfo, Boolean>comparing(info -> !DEFAULT_SLUG.equals(info.slug))
                .thenComparing(ProfileInfo::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public static String activeSlug() {
        ensureInitialized();
        return BOLTClient.activeProfileSlug;
    }

    public static String createProfile(String displayName) {
        ensureInitialized();
        String trimmed = sanitizeName(displayName);
        if (trimmed.isEmpty()) return null;
        String baseSlug = toSlug(trimmed);
        String slug = baseSlug;
        int suffix = 2;
        while (Files.exists(pathFor(slug))) {
            slug = baseSlug + "_" + suffix++;
        }
        if (!writeProfile(slug, trimmed, true)) return null;
        switchProfile(slug);
        return slug;
    }

    public static boolean saveProfile(String slug) {
        ensureInitialized();
        if (slug == null || slug.isBlank()) return false;
        Path path = pathFor(slug);
        String name = DEFAULT_SLUG.equals(slug) ? "Default" : slug;
        if (Files.isRegularFile(path)) {
            name = loadProps(path).getProperty("profile.name", name);
        }
        return writeProfile(slug, name);
    }

    public static boolean renameProfile(String slug, String newDisplayName) {
        ensureInitialized();
        if (slug == null || slug.isBlank()) return false;
        String trimmed = sanitizeName(newDisplayName);
        if (trimmed.isEmpty()) return false;
        Path path = pathFor(slug);
        if (!Files.isRegularFile(path)) return false;
        Properties props = loadProps(path);
        props.setProperty("profile.name", trimmed);
        return storeProps(path, props);
    }

    public static boolean deleteProfile(String slug) {
        ensureInitialized();
        if (slug == null || DEFAULT_SLUG.equals(slug)) return false;
        List<ProfileInfo> all = listProfiles();
        if (all.size() <= 1) return false;
        try {
            Files.deleteIfExists(pathFor(slug));
            if (slug.equals(BOLTClient.activeProfileSlug)) {
                BOLTClient.activeProfileSlug = DEFAULT_SLUG;
                BOLTClient.saveSettings();
            }
            return true;
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to delete profile " + slug + ": " + err);
            return false;
        }
    }

    /** Applies module toggles, settings, favorites, and HUD positions live without restart. */
    public static boolean switchProfile(String slug) {
        ensureInitialized();
        Path path = pathFor(slug);
        if (!Files.isRegularFile(path)) return false;
        Properties props = loadProps(path);

        for (Module m : Modules.ALL) {
            String rawEnabled = props.getProperty("mod." + m.id + ".enabled");
            if (rawEnabled != null) {
                m.enabled = Boolean.parseBoolean(rawEnabled);
            }
            if (m instanceof HudModule hud) {
                hud.x = parseDouble(props.getProperty("hud." + m.id + ".x"), hud.x);
                hud.y = parseDouble(props.getProperty("hud." + m.id + ".y"), hud.y);
                hud.scale = parseDouble(props.getProperty("hud." + m.id + ".scale"), hud.scale);
            }
            for (Setting s : m.settings) {
                String rawVal = props.getProperty("set." + m.id + "." + s.id);
                if (rawVal != null && !rawVal.isBlank()) {
                    try {
                        JsonElement el = JsonParser.parseString(rawVal);
                        s.load(el);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        if (props.containsKey("favorites")) {
            BOLTClient.favoriteModules.clear();
            String favs = props.getProperty("favorites", "");
            if (!favs.isBlank()) {
                for (String token : favs.split(",")) {
                    String t = token.trim();
                    if (!t.isEmpty()) BOLTClient.favoriteModules.add(t);
                }
            }
        }

        BOLTClient.activeProfileSlug = slug;
        MeldProfiles.activePreset = null;
        Config.save();
        MeldIntegratedMods.sync();
        BOLTClient.saveSettings();
        return true;
    }

    private static boolean writeProfile(String slug, String displayName) {
        return writeProfile(slug, displayName, false);
    }

    private static boolean writeProfile(String slug, String displayName, boolean allModulesOff) {
        Properties props = new Properties();
        props.setProperty("profile.name", displayName);
        props.setProperty("favorites", allModulesOff ? "" : String.join(",", BOLTClient.favoriteModules));
        for (Module m : Modules.ALL) {
            props.setProperty("mod." + m.id + ".enabled", Boolean.toString(!allModulesOff && m.enabled));
            if (m instanceof HudModule hud) {
                props.setProperty("hud." + m.id + ".x", Double.toString(hud.x));
                props.setProperty("hud." + m.id + ".y", Double.toString(hud.y));
                props.setProperty("hud." + m.id + ".scale", Double.toString(hud.scale));
            }
            for (Setting s : m.settings) {
                try {
                    JsonElement el = s.save();
                    if (el != null) {
                        props.setProperty("set." + m.id + "." + s.id, el.toString());
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return storeProps(pathFor(slug), props);
    }

    private static Properties loadProps(Path path) {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to read profile " + path.getFileName() + ": " + err);
        }
        return props;
    }

    private static boolean storeProps(Path path, Properties props) {
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Shade custom profile");
            }
            return true;
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to write profile " + path.getFileName() + ": " + err);
            return false;
        }
    }

    private static Path pathFor(String slug) {
        return DIR.resolve(slug + ".properties");
    }

    private static String sanitizeName(String input) {
        if (input == null) return "";
        String s = input.trim().replaceAll("\\s+", " ");
        return s.length() > 28 ? s.substring(0, 28) : s;
    }

    private static String toSlug(String name) {
        String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return s.isEmpty() ? "profile" : s;
    }

    private static double parseDouble(String raw, double fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
