package dev.sh1de.bolt.resourcify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleConsumer;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Pure Modrinth-only API client for Meld's built-in Resourcify browser (MC 26.3 DynamicTexture).
 * Normalizes downloaded PNG/JPG/indexed-PNG/GIF/BMP icons and gallery images on background HTTP threads
 * so the render thread only ever passes compact 32-bit RGBA PNG bytes to NativeImage.read().
 */
public final class ModrinthPackClient {
    private static final String API_BASE = "https://api.modrinth.com/v2";
    private static final String USER_AGENT = "Shade-Resourcify/1.1 (https://github.com/r47ankur/BOLT)";
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private static final Path INSTALLED_INDEX = FabricLoader.getInstance()
            .getConfigDir().resolve("meld-resourcify-installed.properties");
    private static final Properties INSTALLED = new Properties();
    private static boolean indexLoaded;

    private static final Map<String, byte[]> IMG_BYTES = new ConcurrentHashMap<>();
    private static final Map<String, int[]> IMG_DIMS = new ConcurrentHashMap<>();
    private static final Set<String> IMG_PENDING = ConcurrentHashMap.newKeySet();
    private static final Map<String, CachedTex> IMG_TEXTURES = new ConcurrentHashMap<>();
    private static final CachedTex MISSING_TEX = new CachedTex(
            Identifier.fromNamespaceAndPath("dev_sh1de", "resourcify/__missing__"), 0, 0);

    public record CachedTex(Identifier id, int width, int height) {
    }

    public record PackHit(
            String projectId,
            String slug,
            String title,
            String description,
            String author,
            String iconUrl,
            long downloads,
            long follows,
            List<String> categories,
            List<String> versions
    ) {
    }

    public record SearchResult(List<PackHit> hits, int totalHits, int offset, int limit) {
    }

    public record GalleryImage(String url, String rawUrl, String title, String description, boolean featured) {
    }

    public record ProjectDetail(
            String body,
            String licenseId,
            long downloads,
            long followers,
            List<String> categories,
            List<String> gameVersions,
            List<GalleryImage> gallery
    ) {
    }

    public record PackVersion(
            String versionId,
            String name,
            String versionNumber,
            String datePublished,
            String fileName,
            String downloadUrl,
            String sha1,
            long fileSize,
            List<String> gameVersions,
            boolean primary
    ) {
    }

    private ModrinthPackClient() {
    }

    public static String currentMcVersion() {
        return SharedConstants.getCurrentVersion().name();
    }

    public static Path resourcePacksDir() {
        return Minecraft.getInstance().getResourcePackDirectory();
    }

    public static synchronized void ensureIndexLoaded() {
        if (indexLoaded) return;
        indexLoaded = true;
        if (!Files.isRegularFile(INSTALLED_INDEX)) return;
        try (InputStream in = Files.newInputStream(INSTALLED_INDEX)) {
            INSTALLED.load(in);
        } catch (IOException ignored) {
        }
    }

    private static synchronized void saveIndex() {
        try {
            Files.createDirectories(INSTALLED_INDEX.getParent());
            try (OutputStream out = Files.newOutputStream(INSTALLED_INDEX)) {
                INSTALLED.store(out, "Shade Resourcify installed Modrinth resource packs (projectId=filename)");
            }
        } catch (IOException ignored) {
        }
    }

    public static synchronized String getInstalledFilename(String projectId) {
        ensureIndexLoaded();
        String name = INSTALLED.getProperty(projectId);
        if (name == null || name.isBlank()) return null;
        Path path = resolveSafePackPath(name);
        if (path == null || !Files.isRegularFile(path)) {
            INSTALLED.remove(projectId);
            saveIndex();
            return null;
        }
        return name;
    }

    public static synchronized boolean isPackEnabledInOptions(String filename) {
        if (filename == null || filename.isBlank()) return false;
        String id = "file/" + filename;
        PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
        for (String selected : repo.getSelectedIds()) {
            if (selected.equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static CompletableFuture<SearchResult> search(String query, String category, String sortIndex,
                                                       boolean filterMcVersion, int offset, int limit) {
        JsonArray facets = new JsonArray();
        JsonArray typeFacet = new JsonArray();
        typeFacet.add("project_type:resourcepack");
        facets.add(typeFacet);

        if (filterMcVersion) {
            JsonArray verFacet = new JsonArray();
            verFacet.add("versions:" + currentMcVersion());
            facets.add(verFacet);
        }
        if (category != null && !category.isBlank() && !category.equalsIgnoreCase("all")) {
            JsonArray catFacet = new JsonArray();
            catFacet.add("categories:" + category.toLowerCase(Locale.ROOT));
            facets.add(catFacet);
        }

        String q = encode(query == null ? "" : query.trim());
        String f = encode(facets.toString());
        String idx = encode(sortIndex == null || sortIndex.isBlank() ? "downloads" : sortIndex);
        String url = API_BASE + "/search?query=" + q + "&facets=" + f + "&index=" + idx
                + "&offset=" + Math.max(0, offset) + "&limit=" + Math.max(1, Math.min(30, limit));

        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    if (resp.statusCode() != 200) {
                        throw new RuntimeException("Modrinth returned HTTP " + resp.statusCode());
                    }
                    JsonObject root = JsonParser.parseString(resp.body()).getAsJsonObject();
                    int total = getInt(root, "total_hits", 0);
                    List<PackHit> hits = new ArrayList<>();
                    JsonArray arr = root.getAsJsonArray("hits");
                    if (arr != null) {
                        for (JsonElement el : arr) {
                            if (!el.isJsonObject()) continue;
                            JsonObject obj = el.getAsJsonObject();
                            hits.add(new PackHit(
                                    getString(obj, "project_id"),
                                    getString(obj, "slug"),
                                    getString(obj, "title"),
                                    getString(obj, "description"),
                                    getString(obj, "author"),
                                    getString(obj, "icon_url"),
                                    getLong(obj, "downloads"),
                                    getLong(obj, "follows"),
                                    getStringList(obj, "categories"),
                                    getStringList(obj, "versions")
                            ));
                        }
                    }
                    return new SearchResult(hits, total, offset, limit);
                });
    }

    public static CompletableFuture<ProjectDetail> fetchProject(String projectId) {
        String url = API_BASE + "/project/" + encode(projectId);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    if (resp.statusCode() != 200) {
                        throw new RuntimeException("Modrinth project HTTP " + resp.statusCode());
                    }
                    JsonObject obj = JsonParser.parseString(resp.body()).getAsJsonObject();
                    String licenseId = "";
                    if (obj.has("license") && obj.get("license").isJsonObject()) {
                        licenseId = getString(obj.getAsJsonObject("license"), "id");
                    }
                    List<GalleryImage> gallery = new ArrayList<>();
                    if (obj.has("gallery") && obj.get("gallery").isJsonArray()) {
                        for (JsonElement el : obj.getAsJsonArray("gallery")) {
                            if (!el.isJsonObject()) continue;
                            JsonObject g = el.getAsJsonObject();
                            gallery.add(new GalleryImage(
                                    getString(g, "url"),
                                    getString(g, "raw_url"),
                                    getString(g, "title"),
                                    getString(g, "description"),
                                    g.has("featured") && !g.get("featured").isJsonNull() && g.get("featured").getAsBoolean()
                            ));
                        }
                    }
                    return new ProjectDetail(
                            getString(obj, "body"),
                            licenseId,
                            getLong(obj, "downloads"),
                            getLong(obj, "followers"),
                            getStringList(obj, "categories"),
                            getStringList(obj, "game_versions"),
                            gallery
                    );
                });
    }

    public static CompletableFuture<List<PackVersion>> fetchVersions(String projectId, boolean filterMcVersion) {
        StringBuilder url = new StringBuilder(API_BASE).append("/project/").append(encode(projectId)).append("/version");
        if (filterMcVersion) {
            JsonArray arr = new JsonArray();
            arr.add(currentMcVersion());
            url.append("?game_versions=").append(encode(arr.toString()));
        }
        HttpRequest req = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(resp -> {
                    if (resp.statusCode() != 200) {
                        throw new RuntimeException("Modrinth versions HTTP " + resp.statusCode());
                    }
                    JsonArray arr = JsonParser.parseString(resp.body()).getAsJsonArray();
                    List<PackVersion> versions = new ArrayList<>();
                    for (JsonElement el : arr) {
                        if (!el.isJsonObject()) continue;
                            JsonObject obj = el.getAsJsonObject();
                        JsonArray files = obj.getAsJsonArray("files");
                        if (files == null || files.isEmpty()) continue;
                        JsonObject chosen = null;
                        for (JsonElement fe : files) {
                            if (!fe.isJsonObject()) continue;
                            JsonObject fo = fe.getAsJsonObject();
                            if (fo.has("primary") && fo.get("primary").getAsBoolean()) {
                                chosen = fo;
                                break;
                            }
                            if (chosen == null) chosen = fo;
                        }
                        if (chosen == null) continue;
                        String fileUrl = getString(chosen, "url");
                        String fileName = sanitizeFilename(getString(chosen, "filename"));
                        if (fileUrl.isBlank() || fileName.isBlank()) continue;
                        if (!isAllowedModrinthCdn(fileUrl)) continue;
                        String sha1 = "";
                        if (chosen.has("hashes") && chosen.get("hashes").isJsonObject()) {
                            sha1 = getString(chosen.getAsJsonObject("hashes"), "sha1");
                        }
                        versions.add(new PackVersion(
                                getString(obj, "id"),
                                getString(obj, "name"),
                                getString(obj, "version_number"),
                                getString(obj, "date_published"),
                                fileName,
                                fileUrl,
                                sha1,
                                getLong(chosen, "size"),
                                getStringList(obj, "game_versions"),
                                true
                        ));
                    }
                    return versions;
                });
    }

    public static CompletableFuture<String> downloadAndInstall(String projectId, PackVersion version,
                                                               boolean enableNow, DoubleConsumer progress) {
        return CompletableFuture.supplyAsync(() -> {
            if (!isAllowedModrinthCdn(version.downloadUrl())) {
                throw new IllegalArgumentException("Blocked non-Modrinth download URL");
            }
            String safeName = sanitizeFilename(version.fileName());
            Path dir = resourcePacksDir();
            Path dest = resolveSafePackPath(safeName);
            if (dest == null) {
                throw new IllegalArgumentException("Invalid pack filename");
            }
            try {
                Files.createDirectories(dir);
                Path tmp = dest.resolveSibling(safeName + ".meld.tmp");
                HttpRequest req = HttpRequest.newBuilder(URI.create(version.downloadUrl()))
                        .timeout(Duration.ofSeconds(60))
                        .header("User-Agent", USER_AGENT)
                        .GET()
                        .build();
                HttpResponse<InputStream> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (resp.statusCode() != 200) {
                    throw new IOException("Download failed (HTTP " + resp.statusCode() + ")");
                }
                long expected = resp.headers().firstValueAsLong("Content-Length").orElse(version.fileSize());
                MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
                long readTotal = 0;
                try (InputStream in = resp.body(); OutputStream out = Files.newOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) >= 0) {
                        out.write(buf, 0, n);
                        sha1.update(buf, 0, n);
                        readTotal += n;
                        if (progress != null && expected > 0) {
                            progress.accept(Math.min(1.0, readTotal / (double) expected));
                        }
                    }
                }
                if (version.sha1() != null && !version.sha1().isBlank()) {
                    String got = HexFormat.of().formatHex(sha1.digest());
                    if (!got.equalsIgnoreCase(version.sha1())) {
                        Files.deleteIfExists(tmp);
                        throw new IOException("Checksum mismatch for " + safeName);
                    }
                }
                String oldName = getInstalledFilename(projectId);
                Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                if (oldName != null && !oldName.equalsIgnoreCase(safeName)) {
                    Path oldPath = resolveSafePackPath(oldName);
                    if (oldPath != null) Files.deleteIfExists(oldPath);
                }
                synchronized (ModrinthPackClient.class) {
                    ensureIndexLoaded();
                    INSTALLED.setProperty(projectId, safeName);
                    saveIndex();
                }
                if (progress != null) progress.accept(1.0);
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> refreshRepository(mc, safeName, enableNow));
                return safeName;
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage() == null ? e.toString() : e.getMessage(), e);
            }
        });
    }

    public static void enablePack(String filename, boolean enable) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            PackRepository repo = mc.getResourcePackRepository();
            repo.reload();
            String id = "file/" + filename;
            boolean changed = enable ? repo.addPack(id) : repo.removePack(id);
            if (changed) syncOptionsAndReload(mc, repo);
        });
    }

    public static boolean deleteInstalled(String projectId) {
        String name = getInstalledFilename(projectId);
        if (name == null) return false;
        Path path = resolveSafePackPath(name);
        boolean deleted = false;
        if (path != null) {
            try {
                deleted = Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
        }
        synchronized (ModrinthPackClient.class) {
            INSTALLED.remove(projectId);
            saveIndex();
        }
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            PackRepository repo = mc.getResourcePackRepository();
            repo.reload();
            if (repo.removePack("file/" + name)) syncOptionsAndReload(mc, repo);
        });
        return deleted;
    }

    private static void refreshRepository(Minecraft mc, String filename, boolean enableNow) {
        PackRepository repo = mc.getResourcePackRepository();
        repo.reload();
        if (enableNow) {
            repo.addPack("file/" + filename);
            syncOptionsAndReload(mc, repo);
        }
    }

    private static void syncOptionsAndReload(Minecraft mc, PackRepository repo) {
        mc.options.resourcePacks.clear();
        mc.options.resourcePacks.addAll(repo.getSelectedIds());
        mc.options.save();
        mc.reloadResourcePacks();
    }

    public static Identifier getOrFetchIcon(String projectId, String iconUrl) {
        if (iconUrl == null || iconUrl.isBlank()) return null;
        // Modrinth serves RIFF/WebP bytes for *_96.webp thumbnails; the sibling .png/.jpg is real PNG/JPG!
        String origPng = iconUrl.replaceFirst("_96\\.webp$", ".png");
        String fallback = origPng.equals(iconUrl) ? null : iconUrl.replaceFirst("_96\\.webp$", ".jpg");
        CachedTex t = getOrFetchImage("icon_" + projectId, origPng, fallback != null ? fallback : iconUrl, 64, 64);
        return t == null ? null : t.id();
    }

    public static CachedTex getOrFetchGalleryTex(String key, String rawUrl, String fallbackUrl) {
        String primary = (rawUrl != null && !rawUrl.isBlank()) ? rawUrl : fallbackUrl;
        String secondary = (rawUrl != null && !rawUrl.isBlank() && fallbackUrl != null && !fallbackUrl.equals(rawUrl))
                ? fallbackUrl : null;
        return getOrFetchImage("gal_" + key, primary, secondary, 640, 360);
    }

    private static CachedTex getOrFetchImage(String key, String url, String fallbackUrl, int maxW, int maxH) {
        if (url == null || url.isBlank()) return null;
        CachedTex cached = IMG_TEXTURES.get(key);
        if (cached != null) return cached == MISSING_TEX ? null : cached;

        byte[] ready = IMG_BYTES.remove(key);
        if (ready != null) {
            int[] dims = IMG_DIMS.remove(key);
            CachedTex reg = registerOnRenderThread(key, ready, dims);
            IMG_TEXTURES.put(key, reg != null ? reg : MISSING_TEX);
            return reg;
        }

        if (IMG_PENDING.add(key)) {
            CompletableFuture.runAsync(() -> {
                byte[] normalized = fetchAndNormalize(url, maxW, maxH);
                if (normalized == null && fallbackUrl != null) {
                    normalized = fetchAndNormalize(fallbackUrl, maxW, maxH);
                }
                if (normalized == null && url.endsWith(".png")) {
                    String base = url.substring(0, url.length() - 4);
                    normalized = fetchAndNormalize(base + ".jpg", maxW, maxH);
                    if (normalized == null) normalized = fetchAndNormalize(base + ".jpeg", maxW, maxH);
                    if (normalized == null) normalized = fetchAndNormalize(base + ".gif", maxW, maxH);
                }
                if (normalized != null) {
                    IMG_BYTES.put(key, normalized);
                } else {
                    IMG_TEXTURES.put(key, MISSING_TEX);
                }
            });
        }
        return null;
    }

    private static byte[] fetchAndNormalize(String url, int maxW, int maxH) {
        if (!url.startsWith("https://")) return null;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "image/png,image/jpeg,image/gif,*/*;q=0.1")
                    .GET()
                    .build();
            HttpResponse<byte[]> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() != 200 || resp.body() == null || resp.body().length < 16) return null;
            byte[] raw = resp.body();

            // Normalize on background thread to pure 32-bit ARGB PNG so NativeImage.read handles every format.
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(raw));
            if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
                if (isPngHeader(raw)) return raw;
                return null;
            }
            int w = img.getWidth();
            int h = img.getHeight();
            double scale = Math.min(1.0, Math.min(maxW / (double) w, maxH / (double) h));
            int tw = Math.max(1, (int) Math.round(w * scale));
            int th = Math.max(1, (int) Math.round(h * scale));
            BufferedImage argb = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = argb.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, tw, th, null);
            g.dispose();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(argb, "png", out);
            IMG_DIMS.put(urlKeyProbe(w, h), new int[]{tw, th});
            return out.toByteArray();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String urlKeyProbe(int w, int h) {
        return w + "x" + h;
    }

    private static CachedTex registerOnRenderThread(String key, byte[] pngBytes, int[] ignoredDims) {
        String safe = sanitizeId(key);
        Identifier texId = Identifier.fromNamespaceAndPath("dev_sh1de", "resourcify_img/" + safe);
        NativeImage image = null;
        try (InputStream in = new ByteArrayInputStream(pngBytes)) {
            image = NativeImage.read(in);
            int w = image.getWidth();
            int h = image.getHeight();
            if (w <= 0 || h <= 0) {
                image.close();
                return null;
            }
            DynamicTexture texture = new DynamicTexture(() -> "meld_resourcify/" + safe, image);
            Minecraft.getInstance().getTextureManager().register(texId, texture);
            return new CachedTex(texId, w, h);
        } catch (Throwable ignored) {
            if (image != null && !image.isClosed()) {
                try {
                    image.close();
                } catch (Throwable ignoredClose) {
                }
            }
            return null;
        }
    }

    private static boolean isPngHeader(byte[] data) {
        return data.length > 8 && (data[0] & 0xFF) == 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47;
    }

    private static boolean isAllowedModrinthCdn(String url) {
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && (host.equalsIgnoreCase("cdn.modrinth.com") || host.toLowerCase(Locale.ROOT).endsWith(".modrinth.com"));
        } catch (Exception e) {
            return false;
        }
    }

    private static Path resolveSafePackPath(String filename) {
        String clean = sanitizeFilename(filename);
        if (clean.isBlank()) return null;
        Path base = resourcePacksDir().toAbsolutePath().normalize();
        Path resolved = base.resolve(clean).normalize();
        if (!resolved.startsWith(base) || !resolved.getParent().equals(base)) return null;
        return resolved;
    }

    private static String sanitizeFilename(String name) {
        if (name == null) return "";
        String base = name.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) base = base.substring(slash + 1);
        base = base.replaceAll("[<>:\"/\\\\|?*\\x00-\\x1F]", "_").trim();
        if (base.isEmpty() || base.equals(".") || base.equals("..")) return "";
        return base;
    }

    private static String sanitizeId(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-') sb.append(c);
            else sb.append('_');
        }
        return sb.isEmpty() ? "pack" : sb.toString();
    }

    public static String formatCount(long count) {
        if (count >= 1_000_000) return String.format(Locale.ROOT, "%.1fM", count / 1_000_000.0);
        if (count >= 1_000) return String.format(Locale.ROOT, "%.1fK", count / 1_000.0);
        return Long.toString(count);
    }

    public static String formatBytes(long bytes) {
        if (bytes >= 1024 * 1024) return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
        if (bytes >= 1024) return String.format(Locale.ROOT, "%.0f KB", bytes / 1024.0);
        return bytes + " B";
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String getString(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : "";
    }

    private static int getInt(JsonObject obj, String key, int def) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsInt() : def;
    }

    private static long getLong(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsLong() : 0L;
    }

    private static List<String> getStringList(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) return Collections.emptyList();
        List<String> list = new ArrayList<>();
        for (JsonElement e : obj.getAsJsonArray(key)) {
            if (e != null && !e.isJsonNull()) list.add(e.getAsString());
        }
        return list;
    }
}
