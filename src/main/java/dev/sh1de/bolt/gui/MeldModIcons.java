package dev.sh1de.bolt.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Loads mod icons directly from each ModContainer (supports cross-namespace paths like Fabric API's assets/fabric/icon.png). */
public final class MeldModIcons {
    private static final int[] ICON_SIZES = {64, 128, 32, 256, 512};
    private static final int[] FALLBACK_ACCENTS = {
            0xFF4A6FA5, 0xFF5B8C6E, 0xFF8C6B4A, 0xFF7B5B8C, 0xFF4A858C, 0xFF8C5B65
    };
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static final Identifier MISSING = Identifier.fromNamespaceAndPath("dev_sh1de", "mod_icon/__missing__");

    private MeldModIcons() {
    }

    public static Identifier getOrLoad(ModContainer mod) {
        String id = mod.getMetadata().getId();
        Identifier cached = CACHE.get(id);
        if (cached != null) return cached == MISSING ? null : cached;

        Identifier loaded = loadFromContainer(mod, id);
        CACHE.put(id, loaded != null ? loaded : MISSING);
        return loaded;
    }

    public static Identifier getOrLoadFromZip(String modId, Path zipPath, List<String> iconCandidates) {
        Identifier cached = CACHE.get(modId);
        if (cached != null) return cached == MISSING ? null : cached;

        Identifier loaded = loadFromZip(modId, zipPath, iconCandidates);
        CACHE.put(modId, loaded != null ? loaded : MISSING);
        return loaded;
    }

    private static Identifier loadFromContainer(ModContainer mod, String modId) {
        Path iconPath = findIconPath(mod);
        if (iconPath == null) return null;
        try (InputStream in = Files.newInputStream(iconPath)) {
            return registerNativeImage(modId, in);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Identifier loadFromZip(String modId, Path zipPath, List<String> iconCandidates) {
        if (zipPath == null || !Files.isRegularFile(zipPath)) return null;
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            for (String candidate : iconCandidates) {
                String clean = normalizePath(candidate);
                if (clean.isEmpty()) continue;
                ZipEntry entry = zip.getEntry(clean);
                if (entry == null || entry.isDirectory()) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    byte[] bytes = in.readAllBytes();
                    Identifier id = registerNativeImage(modId, new ByteArrayInputStream(bytes));
                    if (id != null) return id;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Identifier registerNativeImage(String modId, InputStream in) {
        String safeId = sanitizeId(modId);
        Identifier texId = Identifier.fromNamespaceAndPath("dev_sh1de", "mod_icon/" + safeId);
        NativeImage image = null;
        try {
            image = NativeImage.read(in);
            if (image.getWidth() <= 0 || image.getHeight() <= 0) {
                image.close();
                return null;
            }
            DynamicTexture texture = new DynamicTexture(() -> "meld_mod_icon/" + safeId, image);
            Minecraft.getInstance().getTextureManager().register(texId, texture);
            return texId;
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

    private static String normalizePath(String pathStr) {
        if (pathStr == null) return "";
        String clean = pathStr.trim().replace('\\', '/');
        while (clean.startsWith("/")) clean = clean.substring(1);
        return clean;
    }

    private static Path findIconPath(ModContainer mod) {
        for (int size : ICON_SIZES) {
            Optional<String> declared = mod.getMetadata().getIconPath(size);
            if (declared.isPresent() && !declared.get().isBlank()) {
                String pathStr = normalizePath(declared.get());
                Optional<Path> resolved = mod.findPath(pathStr);
                if (resolved.isPresent() && Files.isRegularFile(resolved.get())) {
                    return resolved.get();
                }
            }
        }
        String modId = mod.getMetadata().getId();
        String[] candidates = {
                "assets/" + modId + "/icon.png",
                "icon.png"
        };
        for (String candidate : candidates) {
            Optional<Path> resolved = mod.findPath(candidate);
            if (resolved.isPresent() && Files.isRegularFile(resolved.get())) {
                return resolved.get();
            }
        }
        return null;
    }

    public static void drawIcon(GuiGraphicsExtractor graphics, Font font, ModContainer mod,
                                int x, int y, int size) {
        ModMetadataHolder meta = new ModMetadataHolder(mod.getMetadata().getId(), mod.getMetadata().getName());
        drawIcon(graphics, font, meta.id, meta.name, getOrLoad(mod), x, y, size);
    }

    public static void drawIcon(GuiGraphicsExtractor graphics, Font font, String modId, String modName,
                                Identifier icon, int x, int y, int size) {
        if (icon != null) {
            graphics.blit(icon, x, y, x + size, y + size, 0.0F, 1.0F, 0.0F, 1.0F);
            return;
        }
        String initial = modName == null || modName.isBlank()
                ? "?" : modName.substring(0, 1).toUpperCase(Locale.ROOT);
        int bg = FALLBACK_ACCENTS[Math.floorMod(modId.hashCode(), FALLBACK_ACCENTS.length)];
        MeldRoundedGui.roundedPanel(graphics, x, y, size, size, 5, bg, 0x66FFFFFF);
        graphics.centeredText(font, initial, x + size / 2, y + (size - 8) / 2, 0xFFFFFFFF);
    }

    private record ModMetadataHolder(String id, String name) {
    }

    private static String sanitizeId(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        return sb.isEmpty() ? "unknown" : sb.toString();
    }
}
