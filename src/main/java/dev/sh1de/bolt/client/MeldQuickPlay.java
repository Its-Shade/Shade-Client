package dev.sh1de.bolt.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;

/**
 * Tracks the last played world or multiplayer server, loads its icon once into a DynamicTexture,
 * and launches it directly from the Title Screen Quick Play card.
 */
public final class MeldQuickPlay {
    public enum Type {
        SERVER,
        WORLD
    }

    public record Entry(Type type, String id, String name) {
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("shade-quick-play.properties");
    private static final Identifier ICON_TEX_ID = Identifier.fromNamespaceAndPath("dev_sh1de", "dynamic/quick_play_icon");

    private static volatile Entry cachedEntry;
    private static volatile boolean loadedFromDisk;
    private static volatile String loadedIconKey;
    private static volatile byte[] pendingIconBytes;
    private static volatile boolean iconReady;
    private static volatile boolean iconFetching;
    private static DynamicTexture registeredTexture;

    private MeldQuickPlay() {
    }

    public static void recordCurrentSession(Minecraft mc) {
        if (mc == null) return;
        try {
            ServerData server = mc.getCurrentServer();
            if (server != null && server.ip != null && !server.ip.isBlank()) {
                String name = (server.name == null || server.name.isBlank()) ? server.ip : server.name;
                save(new Entry(Type.SERVER, server.ip.trim(), name.trim()));
                return;
            }
            IntegratedServer integrated = mc.getSingleplayerServer();
            if (integrated != null) {
                Path dir = integrated.getServerDirectory();
                String levelId = dir != null && dir.getFileName() != null ? dir.getFileName().toString() : null;
                if (levelId != null && !levelId.isBlank()) {
                    String name = levelId;
                    try {
                        String worldName = integrated.getWorldData().getLevelName();
                        if (worldName != null && !worldName.isBlank()) {
                            name = worldName;
                        }
                    } catch (Throwable ignored) {
                    }
                    save(new Entry(Type.WORLD, levelId, name.trim()));
                }
            }
        } catch (Throwable err) {
            System.err.println("[Shade] QuickPlay record failed: " + err);
        }
    }

    private static void save(Entry entry) {
        cachedEntry = entry;
        loadedFromDisk = true;
        loadedIconKey = null;
        iconReady = false;
        Properties props = new Properties();
        props.setProperty("type", entry.type == Type.SERVER ? "server" : "world");
        props.setProperty("id", entry.id);
        props.setProperty("name", entry.name);
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                props.store(out, "Shade Quick Play last played world/server");
            }
        } catch (Throwable err) {
            System.err.println("[Shade] QuickPlay save failed: " + err);
        }
    }

    public static Entry getEntry() {
        if (!loadedFromDisk) {
            loadedFromDisk = true;
            cachedEntry = readFromDiskOrDiscover();
        }
        return cachedEntry;
    }

    public static void refreshIconIfNeeded() {
        Entry entry = getEntry();
        if (entry == null) return;
        String key = entry.type.name() + ":" + entry.id;
        if (key.equals(loadedIconKey) || iconFetching) return;
        iconFetching = true;
        CompletableFuture.runAsync(() -> {
            byte[] bytes = null;
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc != null) {
                    if (entry.type == Type.SERVER) {
                        ServerList list = new ServerList(mc);
                        list.load();
                        ServerData data = list.get(entry.id);
                        if (data != null && data.getIconBytes() != null && data.getIconBytes().length > 0) {
                            bytes = data.getIconBytes();
                        }
                    } else {
                        Path iconPath = mc.getLevelSource().getLevelPath(entry.id).resolve("icon.png");
                        if (Files.isRegularFile(iconPath)) {
                            bytes = Files.readAllBytes(iconPath);
                        }
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                loadedIconKey = key;
                pendingIconBytes = bytes;
                iconReady = false;
                iconFetching = false;
            }
        });
    }

    public static Identifier getIconTexture() {
        byte[] bytes = pendingIconBytes;
        if (bytes != null) {
            pendingIconBytes = null;
            uploadIconTexture(bytes);
        }
        return iconReady ? ICON_TEX_ID : null;
    }

    private static void uploadIconTexture(byte[] pngBytes) {
        NativeImage image = null;
        try (InputStream in = new ByteArrayInputStream(pngBytes)) {
            image = NativeImage.read(in);
            if (image.getWidth() <= 0 || image.getHeight() <= 0) {
                image.close();
                return;
            }
            if (registeredTexture != null) {
                try {
                    registeredTexture.close();
                } catch (Throwable ignored) {
                }
            }
            registeredTexture = new DynamicTexture(() -> "shade/quick_play_icon", image);
            Minecraft.getInstance().getTextureManager().register(ICON_TEX_ID, registeredTexture);
            iconReady = true;
        } catch (Throwable ignored) {
            iconReady = false;
            if (image != null && !image.isClosed()) {
                image.close();
            }
        }
    }

    public static void launch(Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        Entry entry = getEntry();
        if (entry == null) {
            mc.gui.setScreen(new SelectWorldScreen(parent));
            return;
        }
        try {
            if (entry.type == Type.SERVER) {
                ServerData data = null;
                try {
                    ServerList list = new ServerList(mc);
                    list.load();
                    data = list.get(entry.id);
                } catch (Throwable ignored) {
                }
                if (data == null) {
                    data = new ServerData(entry.name, entry.id, ServerData.Type.OTHER);
                }
                ServerAddress address = ServerAddress.parseString(entry.id);
                ConnectScreen.startConnecting(parent, mc, address, data, false, null);
            } else {
                mc.createWorldOpenFlows().openWorld(entry.id, () -> mc.gui.setScreen(parent));
            }
        } catch (Throwable err) {
            System.err.println("[Shade] QuickPlay launch failed: " + err);
            mc.gui.setScreen(new SelectWorldScreen(parent));
        }
    }

    private static Entry readFromDiskOrDiscover() {
        if (Files.isRegularFile(FILE)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(FILE)) {
                props.load(in);
                String typeStr = props.getProperty("type", "");
                String id = props.getProperty("id", "").trim();
                String name = props.getProperty("name", "").trim();
                if (!id.isEmpty()) {
                    Type t = "world".equalsIgnoreCase(typeStr) ? Type.WORLD : Type.SERVER;
                    return new Entry(t, id, name.isEmpty() ? id : name);
                }
            } catch (Throwable ignored) {
            }
        }
        // First-launch discovery: prefer most recently played local world vs first saved server
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return null;
        try {
            LevelStorageSource source = mc.getLevelSource();
            List<LevelSummary> worlds = source.loadLevelSummaries(source.findLevelCandidates()).join();
            LevelSummary latest = worlds.stream()
                    .filter(w -> !w.isDisabled())
                    .max(Comparator.comparingLong(LevelSummary::getLastPlayed))
                    .orElse(null);
            if (latest != null && latest.getLevelId() != null && !latest.getLevelId().isBlank()) {
                String nm = latest.getLevelName();
                return new Entry(Type.WORLD, latest.getLevelId(), (nm == null || nm.isBlank()) ? latest.getLevelId() : nm);
            }
        } catch (Throwable ignored) {
        }
        try {
            ServerList list = new ServerList(mc);
            list.load();
            if (list.size() > 0) {
                ServerData first = list.get(0);
                if (first != null && first.ip != null && !first.ip.isBlank()) {
                    String nm = (first.name == null || first.name.isBlank()) ? first.ip : first.name;
                    return new Entry(Type.SERVER, first.ip.trim(), nm.trim());
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
