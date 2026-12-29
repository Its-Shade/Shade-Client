package dev.sh1de.bolt.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.resources.Identifier;

/** Server list enhancements: persistent favorites and live drag-and-drop reordering state. */
public final class MeldServerListExtras {
    private static final Path FAVORITES_FILE = FabricLoader.getInstance().getConfigDir().resolve("meld-server-favorites.properties");
    private static final Set<String> FAVORITES = new HashSet<>();
    private static boolean loaded;

    public static final Identifier HEART_ON = Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/servers/heart_on.png");
    public static final Identifier HEART_OFF = Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/servers/heart_off.png");

    // Live drag-and-drop state
    public static ServerData dragData;
    public static int dragFromIndex = -1;
    public static double dragStartY;
    public static double dragCurrentY;
    public static boolean dragActive;
    public static boolean dragDirty;

    private MeldServerListExtras() {
    }

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        if (!Files.exists(FAVORITES_FILE)) return;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(FAVORITES_FILE)) {
            props.load(in);
            for (String key : props.stringPropertyNames()) {
                if (Boolean.parseBoolean(props.getProperty(key))) {
                    FAVORITES.add(normalize(key));
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static void save() {
        Properties props = new Properties();
        for (String ip : FAVORITES) {
            props.setProperty(ip, "true");
        }
        try {
            Files.createDirectories(FAVORITES_FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FAVORITES_FILE)) {
                props.store(out, "Shade favorite servers");
            }
        } catch (IOException ignored) {
        }
    }

    private static String normalize(String ip) {
        return ip == null ? "" : ip.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isFavorite(String ip) {
        ensureLoaded();
        return FAVORITES.contains(normalize(ip));
    }

    public static boolean toggleFavorite(String ip, ServerList servers) {
        ensureLoaded();
        String key = normalize(ip);
        if (key.isEmpty()) return false;
        boolean nowFav;
        if (FAVORITES.contains(key)) {
            FAVORITES.remove(key);
            nowFav = false;
        } else {
            FAVORITES.add(key);
            nowFav = true;
        }
        save();
        if (servers != null) {
            sortFavoritesToTop(servers);
        }
        return nowFav;
    }

    /** Stably bubbles favorite servers to the top while preserving relative order in each group. */
    public static void sortFavoritesToTop(ServerList servers) {
        int n = servers.size();
        for (int i = 1; i < n; i++) {
            boolean curFav = isFavorite(servers.get(i).ip);
            if (!curFav) continue;
            int j = i;
            while (j > 0 && !isFavorite(servers.get(j - 1).ip)) {
                servers.swap(j, j - 1);
                j--;
            }
        }
        servers.save();
    }

    public static int indexOf(ServerList servers, ServerData target) {
        if (servers == null || target == null) return -1;
        for (int i = 0; i < servers.size(); i++) {
            if (servers.get(i) == target) return i;
        }
        String key = normalize(target.ip);
        for (int i = 0; i < servers.size(); i++) {
            if (normalize(servers.get(i).ip).equals(key)) return i;
        }
        return -1;
    }

    public static void moveServerNoSave(ServerList servers, int from, int to) {
        if (servers == null || from < 0 || to < 0 || from >= servers.size() || to >= servers.size() || from == to) {
            return;
        }
        if (from < to) {
            for (int i = from; i < to; i++) {
                servers.swap(i, i + 1);
            }
        } else {
            for (int i = from; i > to; i--) {
                servers.swap(i, i - 1);
            }
        }
    }

    public static <T> void moveEntry(List<T> list, int from, int to) {
        if (list == null || from < 0 || to < 0 || from >= list.size() || to >= list.size() || from == to) {
            return;
        }
        if (from < to) {
            for (int i = from; i < to; i++) {
                Collections.swap(list, i, i + 1);
            }
        } else {
            for (int i = from; i > to; i--) {
                Collections.swap(list, i, i - 1);
            }
        }
    }

    public static void finishDrag(ServerList servers) {
        if (dragDirty && servers != null) {
            servers.save();
        }
        clearDrag();
    }

    public static void clearDrag() {
        dragData = null;
        dragFromIndex = -1;
        dragActive = false;
        dragDirty = false;
    }
}
