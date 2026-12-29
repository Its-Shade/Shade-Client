package dev.sh1de.bolt.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import pl.smpessentials.Config;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;

/** Persistent per-module toggle keybinds stored in config/meld-keybinds.properties. */
public final class MeldKeybinds {
    private static final Map<String, InputConstants.Key> BINDS = new HashMap<>();
    private static final Set<String> DOWN_KEYS = new HashSet<>();
    private static boolean loaded;

    private MeldKeybinds() { }

    public static void load() {
        BINDS.clear();
        DOWN_KEYS.clear();
        loaded = true;
        Path path = configPath();
        if (!Files.isRegularFile(path)) return;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to load keybinds: " + err);
            return;
        }
        for (String id : props.stringPropertyNames()) {
            String raw = props.getProperty(id);
            if (raw == null || raw.isBlank()) continue;
            try {
                InputConstants.Key key = InputConstants.getKey(raw.trim());
                if (key != null && key != InputConstants.UNKNOWN && key.getType() == InputConstants.Type.KEYBOARD) {
                    BINDS.put(id, key);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public static void save() {
        Properties props = new Properties();
        for (Map.Entry<String, InputConstants.Key> entry : BINDS.entrySet()) {
            props.setProperty(entry.getKey(), entry.getValue().getName());
        }
        Path path = configPath();
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Shade per-module toggle keybinds");
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to save keybinds: " + err);
        }
    }

    public static InputConstants.Key get(String moduleId) {
        if (!loaded) load();
        return moduleId == null ? null : BINDS.get(moduleId);
    }

    public static void set(String moduleId, InputConstants.Key key) {
        if (!loaded) load();
        if (moduleId == null) return;
        if (key == null || key == InputConstants.UNKNOWN || key.getType() != InputConstants.Type.KEYBOARD) {
            BINDS.remove(moduleId);
            DOWN_KEYS.remove(moduleId);
        } else {
            BINDS.put(moduleId, key);
            if (InputConstants.isKeyDown(key.getValue())) {
                DOWN_KEYS.add(moduleId);
            } else {
                DOWN_KEYS.remove(moduleId);
            }
        }
        save();
    }

    public static String label(String moduleId) {
        InputConstants.Key key = get(moduleId);
        if (key == null) return "None";
        return key.getDisplayName().getString();
    }

    public static String shortLabel(String moduleId) {
        InputConstants.Key key = get(moduleId);
        if (key == null) return null;
        String name = key.getName();
        return switch (name) {
            case "key.keyboard.left.shift" -> "LSH";
            case "key.keyboard.right.shift" -> "RSH";
            case "key.keyboard.left.control" -> "LCT";
            case "key.keyboard.right.control" -> "RCT";
            case "key.keyboard.left.alt" -> "LAL";
            case "key.keyboard.right.alt" -> "RAL";
            case "key.keyboard.caps.lock" -> "CAP";
            case "key.keyboard.space" -> "SPC";
            case "key.keyboard.grave.accent" -> "`";
            default -> {
                String disp = key.getDisplayName().getString().toUpperCase(Locale.ROOT).replace(" ", "");
                yield disp.length() > 4 ? disp.substring(0, 4) : disp;
            }
        };
    }

    public static String findConflict(String moduleId) {
        if (!loaded) load();
        InputConstants.Key key = moduleId == null ? null : BINDS.get(moduleId);
        if (key == null) return null;
        for (Map.Entry<String, InputConstants.Key> entry : BINDS.entrySet()) {
            String otherId = entry.getKey();
            if (otherId.equals(moduleId)) continue;
            if (!entry.getValue().equals(key)) continue;
            for (Module m : Modules.ALL) {
                if (m.id.equals(otherId) && !m.menu) return m.name;
            }
            return otherId;
        }
        return null;
    }

    public static void tick(Minecraft client) {
        if (!loaded) load();
        if (BINDS.isEmpty()) return;
        boolean inWorld = client.gui.screen() == null && client.player != null;
        for (Map.Entry<String, InputConstants.Key> entry : BINDS.entrySet()) {
            String id = entry.getKey();
            InputConstants.Key key = entry.getValue();
            boolean pressed = InputConstants.isKeyDown(key.getValue());
            boolean wasDown = DOWN_KEYS.contains(id);
            if (pressed) {
                DOWN_KEYS.add(id);
            } else {
                DOWN_KEYS.remove(id);
            }
            if (inWorld && pressed && !wasDown) {
                toggleModule(client, id);
            }
        }
    }

    private static void toggleModule(Minecraft client, String id) {
        for (Module m : Modules.ALL) {
            if (!m.id.equals(id) || m.menu) continue;
            m.enabled = !m.enabled;
            Config.save();
            MeldIntegratedMods.sync();
            Component state = Component.literal(m.enabled ? "ON" : "OFF")
                    .withStyle(m.enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
            client.player.sendOverlayMessage(
                    Component.literal(m.name + ": ").withStyle(ChatFormatting.WHITE).append(state));
            return;
        }
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("meld-keybinds.properties");
    }
}
