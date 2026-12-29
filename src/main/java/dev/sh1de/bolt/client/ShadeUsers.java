package dev.sh1de.bolt.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks verified Shade Client users via the async presence backend
 * (https://shade-presence.onrender.com). Always marks the local player locally so
 * Singleplayer and offline fallbacks work immediately, and never blocks tick or render threads.
 */
public final class ShadeUsers {
    private static final String BASE_URL = "https://shade-presence.onrender.com";
    private static final URI HEARTBEAT_URI = URI.create(BASE_URL + "/heartbeat");
    private static final URI CHECK_URI = URI.create(BASE_URL + "/check");
    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final long HEARTBEAT_INITIAL_DELAY_SEC = 2L;
    private static final long HEARTBEAT_INTERVAL_SEC = 60L;
    private static final long CHECK_INTERVAL_NANOS = 15_000_000_000L;
    private static final long JOIN_CHECK_DELAY_NANOS = 2_000_000_000L;
    private static final int MAX_CHECK_BATCH = 200;

    private static final Set<UUID> ACTIVE_UUIDS = ConcurrentHashMap.newKeySet();
    private static final Set<String> ACTIVE_NAMES = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger CONNECTION_GEN = new AtomicInteger();

    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "shade-presence");
        thread.setDaemon(true);
        return thread;
    });
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build();

    private static volatile boolean initialized;
    private static volatile boolean shuttingDown;
    private static volatile boolean lastNametagEnabled = true;
    private static volatile long nextCheckNanos = Long.MAX_VALUE;

    private ShadeUsers() {
    }

    public static void init() {
        if (initialized || shuttingDown) {
            return;
        }
        initialized = true;
        lastNametagEnabled = BOLTClient.nametagLogoEnabled;
        EXECUTOR.scheduleAtFixedRate(
                ShadeUsers::sendHeartbeatQuietly,
                HEARTBEAT_INITIAL_DELAY_SEC,
                HEARTBEAT_INTERVAL_SEC,
                TimeUnit.SECONDS
        );
    }

    public static void onJoin(Minecraft mc) {
        if (shuttingDown) {
            return;
        }
        CONNECTION_GEN.incrementAndGet();
        ACTIVE_UUIDS.clear();
        ACTIVE_NAMES.clear();
        nextCheckNanos = System.nanoTime() + JOIN_CHECK_DELAY_NANOS;
        if (BOLTClient.nametagLogoEnabled) {
            triggerHeartbeatAsync();
        }
    }

    public static void onDisconnect() {
        CONNECTION_GEN.incrementAndGet();
        nextCheckNanos = Long.MAX_VALUE;
        ACTIVE_UUIDS.clear();
        ACTIVE_NAMES.clear();
    }

    public static void setNametagLogoEnabled(boolean enabled) {
        boolean turnedOn = enabled && !lastNametagEnabled;
        lastNametagEnabled = enabled;
        if (turnedOn && !shuttingDown) {
            triggerHeartbeatAsync();
            nextCheckNanos = 0L;
        }
    }

    public static void tick(Minecraft mc) {
        if (shuttingDown || mc == null || !BOLTClient.nametagLogoEnabled) {
            return;
        }
        ClientPacketListener conn = mc.getConnection();
        if (conn == null) {
            return;
        }
        long now = System.nanoTime();
        if (now < nextCheckNanos) {
            return;
        }
        nextCheckNanos = now + CHECK_INTERVAL_NANOS;
        collectAndQueueCheck(mc, conn);
    }

    public static void shutdown() {
        shuttingDown = true;
        CONNECTION_GEN.incrementAndGet();
        ACTIVE_UUIDS.clear();
        ACTIVE_NAMES.clear();
        EXECUTOR.shutdownNow();
    }

    public static boolean isShadeUser(@Nullable UUID uuid) {
        if (uuid == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            if (mc.player != null && uuid.equals(mc.player.getUUID())) {
                return true;
            }
            User user = mc.getUser();
            if (user != null && uuid.equals(user.getProfileId())) {
                return true;
            }
        }
        return ACTIVE_UUIDS.contains(uuid);
    }

    public static boolean isShadeUserName(@Nullable String username) {
        if (username == null || username.isEmpty()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            LocalPlayer self = mc.player;
            if (self != null && username.equalsIgnoreCase(self.getScoreboardName())) {
                return true;
            }
            User user = mc.getUser();
            if (user != null && username.equalsIgnoreCase(user.getName())) {
                return true;
            }
        }
        return ACTIVE_NAMES.contains(username.toLowerCase(Locale.ROOT));
    }

    private static void triggerHeartbeatAsync() {
        if (shuttingDown) {
            return;
        }
        try {
            EXECUTOR.execute(ShadeUsers::sendHeartbeatQuietly);
        } catch (Throwable ignored) {
        }
    }

    private static void sendHeartbeatQuietly() {
        if (shuttingDown || !BOLTClient.nametagLogoEnabled) {
            return;
        }
        try {
            UUID localUuid = resolveLocalUuid(Minecraft.getInstance());
            if (localUuid == null) {
                return;
            }
            JsonObject payload = new JsonObject();
            payload.addProperty("uuid", localUuid.toString().toLowerCase(Locale.ROOT));
            HttpRequest request = HttpRequest.newBuilder(HEARTBEAT_URI)
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                    .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                    .exceptionally(ignored -> null);
        } catch (Throwable ignored) {
        }
    }

    private static void collectAndQueueCheck(Minecraft mc, ClientPacketListener conn) {
        UUID localUuid = resolveLocalUuid(mc);
        Map<String, String> uuidToLowerName = new LinkedHashMap<>();

        if (mc.level != null) {
            List<AbstractClientPlayer> players = mc.level.players();
            for (int i = 0; i < players.size(); i++) {
                if (uuidToLowerName.size() >= MAX_CHECK_BATCH) {
                    break;
                }
                AbstractClientPlayer player = players.get(i);
                if (player == null || player == mc.player) {
                    continue;
                }
                UUID uuid = player.getUUID();
                if (uuid == null || uuid.equals(localUuid) || uuid.version() == 2) {
                    continue;
                }
                PlayerInfo info = conn.getPlayerInfo(uuid);
                GameProfile profile = info != null ? info.getProfile() : null;
                if (profile == null) {
                    continue;
                }
                String nameLower = profile.name() != null ? profile.name().toLowerCase(Locale.ROOT) : "";
                uuidToLowerName.putIfAbsent(uuid.toString().toLowerCase(Locale.ROOT), nameLower);
            }
        }

        if (uuidToLowerName.size() < MAX_CHECK_BATCH) {
            Collection<PlayerInfo> online = conn.getOnlinePlayers();
            for (PlayerInfo info : online) {
                if (uuidToLowerName.size() >= MAX_CHECK_BATCH) {
                    break;
                }
                GameProfile profile = info != null ? info.getProfile() : null;
                if (profile == null || profile.id() == null || profile.id().equals(localUuid)) {
                    continue;
                }
                String uuidLower = profile.id().toString().toLowerCase(Locale.ROOT);
                String nameLower = profile.name() != null ? profile.name().toLowerCase(Locale.ROOT) : "";
                uuidToLowerName.putIfAbsent(uuidLower, nameLower);
            }
        }

        if (uuidToLowerName.isEmpty()) {
            ACTIVE_UUIDS.clear();
            ACTIVE_NAMES.clear();
            return;
        }

        JsonArray uuidArray = new JsonArray(uuidToLowerName.size());
        for (String uuidLower : uuidToLowerName.keySet()) {
            uuidArray.add(uuidLower);
        }
        JsonObject payload = new JsonObject();
        payload.add("uuids", uuidArray);

        String jsonBody = payload.toString();
        int sessionGen = CONNECTION_GEN.get();
        try {
            EXECUTOR.execute(() -> sendCheckQuietly(sessionGen, jsonBody, uuidToLowerName));
        } catch (Throwable ignored) {
        }
    }

    private static void sendCheckQuietly(int sessionGen, String jsonBody, Map<String, String> uuidToLowerName) {
        if (shuttingDown || sessionGen != CONNECTION_GEN.get()) {
            return;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(CHECK_URI)
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .thenAccept(response -> applyCheckResponseQuietly(sessionGen, response, uuidToLowerName))
                    .exceptionally(ignored -> null);
        } catch (Throwable ignored) {
        }
    }

    private static void applyCheckResponseQuietly(int sessionGen, HttpResponse<String> response,
                                                  Map<String, String> uuidToLowerName) {
        try {
            if (response == null || response.statusCode() != 200 || shuttingDown
                    || sessionGen != CONNECTION_GEN.get()) {
                return;
            }
            String body = response.body();
            if (body == null || body.isEmpty()) {
                return;
            }
            JsonElement rootEl = JsonParser.parseString(body);
            if (!rootEl.isJsonObject()) {
                return;
            }
            JsonElement activeEl = rootEl.getAsJsonObject().get("active");
            if (activeEl == null || !activeEl.isJsonArray()) {
                return;
            }

            Set<UUID> nextUuids = new HashSet<>();
            Set<String> nextNames = new HashSet<>();
            for (JsonElement item : activeEl.getAsJsonArray()) {
                if (!item.isJsonPrimitive()) {
                    continue;
                }
                String raw = item.getAsString();
                if (raw == null || raw.isEmpty()) {
                    continue;
                }
                String uuidLower = raw.trim().toLowerCase(Locale.ROOT);
                try {
                    nextUuids.add(UUID.fromString(uuidLower));
                } catch (IllegalArgumentException ignored) {
                    continue;
                }
                String nameLower = uuidToLowerName.get(uuidLower);
                if (nameLower != null && !nameLower.isEmpty()) {
                    nextNames.add(nameLower);
                }
            }

            if (shuttingDown || sessionGen != CONNECTION_GEN.get()) {
                return;
            }
            ACTIVE_UUIDS.addAll(nextUuids);
            ACTIVE_UUIDS.retainAll(nextUuids);
            ACTIVE_NAMES.addAll(nextNames);
            ACTIVE_NAMES.retainAll(nextNames);
        } catch (Throwable ignored) {
        }
    }

    private static @Nullable UUID resolveLocalUuid(@Nullable Minecraft mc) {
        if (mc == null) {
            return null;
        }
        if (mc.player != null) {
            return mc.player.getUUID();
        }
        User user = mc.getUser();
        return user != null ? user.getProfileId() : null;
    }
}
