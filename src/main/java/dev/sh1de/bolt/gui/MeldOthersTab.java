package dev.sh1de.bolt.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sh1de.bolt.client.MeldEssentialCompat;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import pl.smpessentials.gui.ModulesScreen;
import pl.smpessentials.gui.Sounds;
import pl.smpessentials.gui.Theme;

/**
 * Renders and handles input for Shade's "Mod Menu" tab (externally installed Fabric mods).
 * Preserves the clean single-column row layout: Mod Icon | Mod Name | Status | Config.
 */
public final class MeldOthersTab {
    private static final int ROW_HEIGHT = 22;
    private static final int ROW_GAP = 5;
    private static final int ICON_SIZE = 20;
    private static final int ICON_GAP = 6;
    private static final int BUTTON_GAP = 5;
    private static final int STATUS_WIDTH = 54;
    private static final int CONFIG_WIDTH = 50;

    private static final Set<String> HIDDEN_MOD_IDS = Set.of(
            "dev_sh1de", "minecraft", "java", "fabricloader", "mixinextras",
            "fabric-language-kotlin", "continuity", "fresh-armor-bar", "glowing_trims",
            "mousetweaks", "walksylib", "placeholder-api",
            "essential-container", "essential-loader", "annotations", "elementa",
            "universalcraft", "vigilance", "cloth-config", "xaerolib", "modmenu",
            "maseffects", "mending_info", "speareffects", "stfu", "ukulib",
            "visuality", "yet_another_config_lib_v3", "screenshot_overhaul",
            "explosiveenhancement", "spear_damage_indicator", "axolotlbuckets"
    );

    private static final Set<String> CORE_PROTECTED_IDS = Set.of(
            "dev_sh1de", "minecraft", "java", "fabricloader", "fabric-api", "fabric",
            "fabric-language-kotlin", "mixinextras", "essential", "essential-container", "essential-loader"
    );

    private static final Map<Path, Path> PENDING_RENAMES = new ConcurrentHashMap<>();
    private static final AtomicBoolean SHUTDOWN_HOOK_REGISTERED = new AtomicBoolean(false);
    private static Map<String, Object> configFactories;

    private List<ModEntry> cachedEntries;
    private int page;
    private String lastQuery = "";

    public void resetPage() {
        page = 0;
        cachedEntries = null;
    }

    public void render(ModulesScreen screen, GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        String query = normalizedQuery(screen);
        if (!query.equals(lastQuery)) {
            lastQuery = query;
            page = 0;
        }

        List<ModEntry> mods = filterCachedMods(query);
        int x = screen.contentX();
        int y = screen.contentY();
        int width = screen.contentWidth();
        int height = screen.contentHeight();

        if (mods.isEmpty()) {
            drawEmptyState(graphics, font, x, y, width, height, query);
            return;
        }

        Layout layout = computeLayout(screen, mods.size());
        page = Math.max(0, Math.min(page, layout.pageCount - 1));
        int start = page * layout.perPage;
        int visible = Math.min(layout.perPage, mods.size() - start);

        for (int i = 0; i < visible; i++) {
            ModEntry mod = mods.get(start + i);
            drawRow(graphics, font, mod, x, layout.startY + i * (ROW_HEIGHT + ROW_GAP), layout, mouseX, mouseY);
        }

        if (layout.pageCount > 1) {
            drawPagination(graphics, font, x + width / 2, y + height - 16, layout.pageCount, mouseX, mouseY);
        }
    }

    public boolean handleClick(ModulesScreen screen, double mouseX, double mouseY) {
        List<ModEntry> mods = filterCachedMods(normalizedQuery(screen));
        Layout layout = computeLayout(screen, mods.size());

        if (layout.pageCount > 1) {
            int navY = screen.contentY() + screen.contentHeight() - 16;
            int centerX = screen.contentX() + screen.contentWidth() / 2;
            if (Theme.inside(mouseX, mouseY, centerX - 58, navY, 22, 14)) {
                page = Math.max(0, page - 1);
                Sounds.click();
                return true;
            }
            if (Theme.inside(mouseX, mouseY, centerX + 36, navY, 22, 14)) {
                page = Math.min(layout.pageCount - 1, page + 1);
                Sounds.click();
                return true;
            }
        }

        page = Math.max(0, Math.min(page, layout.pageCount - 1));
        int start = page * layout.perPage;
        int visible = Math.min(layout.perPage, mods.size() - start);

        for (int i = 0; i < visible; i++) {
            int rowY = layout.startY + i * (ROW_HEIGHT + ROW_GAP);
            ModEntry entry = mods.get(start + i);

            if (Theme.inside(mouseX, mouseY, layout.statusX, rowY, STATUS_WIDTH, ROW_HEIGHT)) {
                handleStatusClick(entry);
                return true;
            }

            boolean hitConfig = Theme.inside(mouseX, mouseY, layout.configX, rowY, CONFIG_WIDTH, ROW_HEIGHT);
            boolean hitRow = Theme.inside(mouseX, mouseY, layout.nameX, rowY, layout.nameWidth, ROW_HEIGHT);
            if ((hitConfig || hitRow) && entry.configurable) {
                Sounds.click();
                openModConfig(entry.id, screen);
                return true;
            }
            if (hitConfig) {
                return true;
            }
        }
        return false;
    }

    public boolean handleScroll(ModulesScreen screen, double mouseX, double mouseY, double scrollY) {
        if (!Theme.inside(mouseX, mouseY, screen.contentX(), screen.contentY(),
                screen.contentWidth(), screen.contentHeight())) {
            return false;
        }
        int pages = computeLayout(screen, filterCachedMods(normalizedQuery(screen)).size()).pageCount;
        if (pages <= 1) return true;

        if (scrollY < 0) page = Math.min(pages - 1, page + 1);
        else if (scrollY > 0) page = Math.max(0, page - 1);
        return true;
    }

    private void handleStatusClick(ModEntry entry) {
        if (entry.protectedMod || entry.jarPath == null || entry.disabledPath == null) {
            Sounds.click();
            return;
        }
        switch (entry.status) {
            case ENABLED -> {
                if (Files.exists(entry.disabledPath)) {
                    Sounds.click();
                    return;
                }
                try {
                    Files.move(entry.jarPath, entry.disabledPath);
                    PENDING_RENAMES.remove(entry.jarPath);
                    Sounds.toggle(false);
                } catch (Throwable lockedOrFailed) {
                    PENDING_RENAMES.put(entry.jarPath, entry.disabledPath);
                    ensureShutdownHook();
                    Sounds.toggle(false);
                }
            }
            case PENDING_DISABLE -> {
                PENDING_RENAMES.remove(entry.jarPath);
                Sounds.toggle(true);
            }
            case DISABLED_RESTART -> {
                try {
                    if (Files.exists(entry.disabledPath) && !Files.exists(entry.jarPath)) {
                        Files.move(entry.disabledPath, entry.jarPath);
                    }
                    PENDING_RENAMES.remove(entry.jarPath);
                    Sounds.toggle(true);
                } catch (Throwable ignored) {
                    Sounds.click();
                }
            }
            case DISABLED -> {
                if (Files.exists(entry.jarPath)) {
                    Sounds.click();
                    return;
                }
                try {
                    Files.move(entry.disabledPath, entry.jarPath);
                    PENDING_RENAMES.remove(entry.disabledPath);
                    Sounds.toggle(true);
                } catch (Throwable lockedOrFailed) {
                    PENDING_RENAMES.put(entry.disabledPath, entry.jarPath);
                    ensureShutdownHook();
                    Sounds.toggle(true);
                }
            }
            case ENABLED_RESTART -> {
                if (PENDING_RENAMES.containsKey(entry.disabledPath)) {
                    PENDING_RENAMES.remove(entry.disabledPath);
                    Sounds.toggle(false);
                } else {
                    try {
                        if (Files.exists(entry.jarPath) && !Files.exists(entry.disabledPath)) {
                            Files.move(entry.jarPath, entry.disabledPath);
                        }
                        Sounds.toggle(false);
                    } catch (Throwable ignored) {
                        Sounds.click();
                    }
                }
            }
        }
        cachedEntries = null;
    }

    private static void ensureShutdownHook() {
        if (!SHUTDOWN_HOOK_REGISTERED.compareAndSet(false, true)) return;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            for (Map.Entry<Path, Path> entry : PENDING_RENAMES.entrySet()) {
                Path src = entry.getKey();
                Path dst = entry.getValue();
                try {
                    if (Files.exists(src) && !Files.exists(dst)) {
                        Files.move(src, dst);
                    }
                } catch (Throwable ignored) {
                }
            }
        }, "Shade-ModToggle-Shutdown"));
    }

    private static void drawRow(GuiGraphicsExtractor graphics, Font font, ModEntry mod,
                                int contentX, int rowY, Layout layout, int mouseX, int mouseY) {
        int iconX = contentX + 1;
        int iconY = rowY + (ROW_HEIGHT - ICON_SIZE) / 2;

        boolean nameHover = Theme.inside(mouseX, mouseY, layout.nameX, rowY, layout.nameWidth, ROW_HEIGHT);
        boolean iconHover = Theme.inside(mouseX, mouseY, iconX, rowY, ICON_SIZE, ROW_HEIGHT);
        boolean statusHover = Theme.inside(mouseX, mouseY, layout.statusX, rowY, STATUS_WIDTH, ROW_HEIGHT);
        boolean configAreaHover = Theme.inside(mouseX, mouseY, layout.configX, rowY, CONFIG_WIDTH, ROW_HEIGHT);
        boolean configHover = mod.configurable && configAreaHover;

        MeldModIcons.drawIcon(graphics, font, mod.id, mod.name, mod.iconId, iconX, iconY, ICON_SIZE);

        int barFill = (nameHover || configHover) ? 0x8827272A : 0x6618181B;
        int barBorder = (nameHover || configHover) ? 0xEEF4F4F5 : 0x6652525B;
        MeldRoundedGui.roundedPanel(graphics, layout.nameX, rowY, layout.nameWidth, ROW_HEIGHT, 6, barFill, barBorder);

        String labelText = mod.version.isBlank() ? mod.name : (mod.name + ": v" + mod.version);
        String display = font.plainSubstrByWidth(labelText, Math.max(24, layout.nameWidth - 14));
        graphics.centeredText(font, display, layout.nameX + layout.nameWidth / 2, rowY + (ROW_HEIGHT - 8) / 2,
                (nameHover || configHover) ? 0xFFFFFFFF : (mod.loaded ? 0xFFF4F4F5 : 0xFFA1A1AA));

        drawStatusButton(graphics, font, mod, layout.statusX, rowY, statusHover);

        if (mod.configurable) {
            MeldRoundedGui.roundedPanel(graphics, layout.configX, rowY, CONFIG_WIDTH, ROW_HEIGHT, 6,
                    configHover ? 0x9927272A : 0x6618181B,
                    configHover ? 0xEEF4F4F5 : 0x7771717A);
            graphics.centeredText(font, "Config", layout.configX + CONFIG_WIDTH / 2, rowY + (ROW_HEIGHT - 8) / 2,
                    configHover ? 0xFFFFFFFF : 0xFFF4F4F5);
        } else {
            MeldRoundedGui.roundedPanel(graphics, layout.configX, rowY, CONFIG_WIDTH, ROW_HEIGHT, 6, 0x44141417, 0x443F3F46);
            graphics.centeredText(font, "Config", layout.configX + CONFIG_WIDTH / 2, rowY + (ROW_HEIGHT - 8) / 2, 0xFF71717A);
        }

        if (configAreaHover && !mod.configurable) {
            graphics.setTooltipForNextFrame(font, Component.literal("No config available for this mod"), mouseX, mouseY);
        } else if (statusHover) {
            graphics.setComponentTooltipForNextFrame(font, buildStatusTooltip(mod), mouseX, mouseY);
        } else if (iconHover || nameHover || configHover) {
            drawTooltip(graphics, font, mod, mouseX, mouseY);
        }
    }

    private static void drawStatusButton(GuiGraphicsExtractor graphics, Font font, ModEntry mod,
                                         int x, int y, boolean hovered) {
        String text = switch (mod.status) {
            case ENABLED -> "Enabled";
            case PENDING_DISABLE, ENABLED_RESTART -> "Restart";
            case DISABLED, DISABLED_RESTART -> "Disabled";
        };
        int fill;
        int border;
        int fg;
        switch (mod.status) {
            case ENABLED -> {
                boolean interactive = !mod.protectedMod && mod.jarPath != null;
                fill = (hovered && interactive) ? 0x8829382E : 0x661F2622;
                border = (hovered && interactive) ? 0xAA689976 : 0x664C6654;
                fg = mod.protectedMod ? 0xFF88D488 : 0xFF6FE86F;
            }
            case PENDING_DISABLE, ENABLED_RESTART -> {
                fill = hovered ? 0x883D3220 : 0x662B2418;
                border = hovered ? 0xCCFFAA33 : 0x88AA7A30;
                fg = 0xFFFFC15E;
            }
            case DISABLED, DISABLED_RESTART -> {
                fill = hovered ? 0x883A252A : 0x66291D20;
                border = hovered ? 0xAAAD656F : 0x66784C52;
                fg = 0xFFE87E7E;
            }
            default -> {
                fill = 0x661F2622;
                border = 0x664C6654;
                fg = 0xFF6FE86F;
            }
        }
        MeldRoundedGui.roundedPanel(graphics, x, y, STATUS_WIDTH, ROW_HEIGHT, 6, fill, border);
        graphics.centeredText(font, text, x + STATUS_WIDTH / 2, y + (ROW_HEIGHT - 8) / 2, fg);
    }

    private static List<Component> buildStatusTooltip(ModEntry mod) {
        List<Component> lines = new ArrayList<>();
        if (mod.protectedMod) {
            lines.add(Component.literal("§eRequired runtime mod"));
            lines.add(Component.literal("§7Protected so Minecraft stays launchable"));
            return lines;
        }
        if (mod.jarPath == null || mod.disabledPath == null) {
            lines.add(Component.literal("§7Managed externally (no direct JAR in mods/)"));
            return lines;
        }
        switch (mod.status) {
            case ENABLED -> {
                lines.add(Component.literal("§aEnabled"));
                lines.add(Component.literal("§7Click to disable (.jar.disabled)"));
            }
            case PENDING_DISABLE -> {
                lines.add(Component.literal("§6Restart pending"));
                lines.add(Component.literal("§7JAR locked by Windows; queued to disable on exit"));
                lines.add(Component.literal("§8Click to cancel"));
            }
            case DISABLED_RESTART -> {
                lines.add(Component.literal("§cDisabled on disk"));
                lines.add(Component.literal("§7Restart Minecraft to finish unloading"));
                lines.add(Component.literal("§8Click to re-enable"));
            }
            case DISABLED -> {
                lines.add(Component.literal("§cDisabled (.jar.disabled)"));
                lines.add(Component.literal("§7Click to enable"));
            }
            case ENABLED_RESTART -> {
                lines.add(Component.literal("§6Restart required"));
                lines.add(Component.literal("§7Re-enabled on disk; restart Minecraft to load"));
                lines.add(Component.literal("§8Click to undo"));
            }
        }
        return lines;
    }

    private static void drawTooltip(GuiGraphicsExtractor graphics, Font font, ModEntry mod, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("§f" + mod.name + (mod.version.isBlank() ? "" : " §7v" + mod.version)));
        lines.add(Component.literal(mod.authors.isBlank() ? "§8" + mod.id : "§7by " + mod.authors + " §8(" + mod.id + ")"));
        if (!mod.description.isBlank()) {
            for (FormattedCharSequence seq : font.split(Component.literal(mod.description), 220)) {
                StringBuilder text = new StringBuilder();
                seq.accept((idx, style, codePoint) -> {
                    text.appendCodePoint(codePoint);
                    return true;
                });
                lines.add(Component.literal("§7" + text));
            }
        }
        lines.add(Component.literal(mod.configurable
                ? "§bClick Config or row to open settings"
                : "§8No config available for this mod"));
        graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    private static void drawEmptyState(GuiGraphicsExtractor graphics, Font font,
                                       int x, int y, int width, int height, String query) {
        int boxW = Math.min(width - 12, 260);
        int boxH = 54;
        int boxX = x + (width - boxW) / 2;
        int boxY = y + Math.max(0, (height - boxH) / 2);

        MeldRoundedGui.roundedPanel(graphics, boxX, boxY, boxW, boxH, 7, 0x66171A21, 0x66565F70);
        String title = query.isEmpty()
                ? "No external mods installed"
                : "No mods match \"" + font.plainSubstrByWidth(query, Math.max(30, boxW - 110)) + "\"";
        String hint = query.isEmpty() ? "Add Fabric mods to your mods folder" : "Try a different search term";
        graphics.centeredText(font, title, boxX + boxW / 2, boxY + 16, 0xFFE8EAF0);
        graphics.centeredText(font, hint, boxX + boxW / 2, boxY + 31, 0xFF9EA5B5);
    }

    private void drawPagination(GuiGraphicsExtractor graphics, Font font, int centerX, int navY,
                                int pageCount, int mouseX, int mouseY) {
        boolean canPrev = page > 0;
        boolean canNext = page < pageCount - 1;
        boolean prevHover = canPrev && Theme.inside(mouseX, mouseY, centerX - 58, navY, 22, 14);
        boolean nextHover = canNext && Theme.inside(mouseX, mouseY, centerX + 36, navY, 22, 14);

        MeldRoundedGui.roundedPanel(graphics, centerX - 58, navY, 22, 14, 5,
                prevHover ? 0x9927272A : 0x6618181B, prevHover ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(font, "<", centerX - 47, navY + 3,
                canPrev ? (prevHover ? 0xFFFFFFFF : 0xFFF4F4F5) : 0xFF52525B);

        MeldRoundedGui.roundedPanel(graphics, centerX - 30, navY, 60, 14, 5, 0x6618181B, 0x5552525B);
        graphics.centeredText(font, (page + 1) + " / " + pageCount, centerX, navY + 3, 0xFFF4F4F5);

        MeldRoundedGui.roundedPanel(graphics, centerX + 36, navY, 22, 14, 5,
                nextHover ? 0x9927272A : 0x6618181B, nextHover ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(font, ">", centerX + 47, navY + 3,
                canNext ? (nextHover ? 0xFFFFFFFF : 0xFFF4F4F5) : 0xFF52525B);
    }

    private static Layout computeLayout(ModulesScreen screen, int modCount) {
        int perPage = Math.max(4, Math.min(7, (screen.contentHeight() - 22) / (ROW_HEIGHT + ROW_GAP)));
        int pageCount = Math.max(1, (modCount + perPage - 1) / perPage);
        int nameX = screen.contentX() + ICON_SIZE + ICON_GAP;
        int nameWidth = Math.max(70,
                screen.contentWidth() - ICON_SIZE - ICON_GAP - BUTTON_GAP - STATUS_WIDTH - BUTTON_GAP - CONFIG_WIDTH - 2);
        int statusX = nameX + nameWidth + BUTTON_GAP;
        int configX = statusX + STATUS_WIDTH + BUTTON_GAP;
        return new Layout(perPage, pageCount, screen.contentY() + 2, nameX, nameWidth, statusX, configX);
    }

    private List<ModEntry> filterCachedMods(String query) {
        if (cachedEntries == null) {
            cachedEntries = buildEntries();
        }
        if (query.isEmpty()) return cachedEntries;
        List<ModEntry> filtered = new ArrayList<>();
        for (ModEntry entry : cachedEntries) {
            if (matchesQuery(entry, query)) {
                filtered.add(entry);
            }
        }
        return filtered;
    }

    private static List<ModEntry> buildEntries() {
        Map<String, Object> factories = getConfigFactories();
        Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods").toAbsolutePath().normalize();
        Set<String> protectedIds = computeProtectedModIds();
        Set<Path> coveredDisabledPaths = new HashSet<>();
        Set<String> loadedIds = new HashSet<>();
        List<ModEntry> entries = new ArrayList<>();

        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            Path jarPath = findModJarInDir(mod, modsDir);
            String id = mod.getMetadata().getId();
            if (jarPath == null && !"essential".equalsIgnoreCase(id)) continue;
            if (isHiddenLibrary(mod)) continue;

            ModMetadata meta = mod.getMetadata();
            String rawName = (meta.getName() == null || meta.getName().isBlank()) ? id : meta.getName();
            String version = meta.getVersion().getFriendlyString();
            String authors = formatAuthors(meta);
            String desc = meta.getDescription() == null ? "" : meta.getDescription().replace('\n', ' ').trim();
            boolean configurable = isConfigurable(id, factories);
            boolean isProtected = protectedIds.contains(id.toLowerCase(Locale.ROOT));

            Path disabledPath = jarPath != null
                    ? jarPath.resolveSibling(jarPath.getFileName().toString() + ".disabled")
                    : null;
            if (disabledPath != null) {
                coveredDisabledPaths.add(disabledPath);
            }

            ToggleStatus status = ToggleStatus.ENABLED;
            if (jarPath != null && PENDING_RENAMES.containsKey(jarPath)) {
                status = ToggleStatus.PENDING_DISABLE;
            } else if (jarPath != null && disabledPath != null
                    && !Files.exists(jarPath) && Files.exists(disabledPath)) {
                status = ToggleStatus.DISABLED_RESTART;
            }

            loadedIds.add(id.toLowerCase(Locale.ROOT));
            Identifier iconId = MeldModIcons.getOrLoad(mod);
            entries.add(new ModEntry(
                    id, rawName, version, authors, desc, iconId,
                    true, configurable, isProtected, jarPath, disabledPath, status
            ));
        }

        if (Files.isDirectory(modsDir)) {
            try (Stream<Path> stream = Files.list(modsDir)) {
                List<Path> disabledFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar.disabled"))
                        .toList();
                for (Path disabledPath : disabledFiles) {
                    Path normalized = disabledPath.toAbsolutePath().normalize();
                    if (coveredDisabledPaths.contains(normalized)) continue;
                    ModEntry disabledEntry = readDisabledModEntry(normalized, loadedIds);
                    if (disabledEntry != null) {
                        entries.add(disabledEntry);
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        entries.sort(Comparator
                .comparing((ModEntry e) -> !e.loaded)
                .thenComparing(e -> !e.configurable)
                .thenComparing(e -> e.name, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private static ModEntry readDisabledModEntry(Path disabledPath, Set<String> loadedIds) {
        String fileName = disabledPath.getFileName().toString();
        String enabledName = fileName.substring(0, fileName.length() - ".disabled".length());
        Path jarPath = disabledPath.resolveSibling(enabledName);

        try (ZipFile zip = new ZipFile(disabledPath.toFile())) {
            ZipEntry jsonEntry = zip.getEntry("fabric.mod.json");
            if (jsonEntry == null) return null;
            JsonObject json;
            try (InputStreamReader reader = new InputStreamReader(zip.getInputStream(jsonEntry), StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) return null;
                json = parsed.getAsJsonObject();
            }

            String id = getJsonString(json, "id");
            if (id.isBlank()) return null;
            String lowerId = id.toLowerCase(Locale.ROOT);
            if (loadedIds.contains(lowerId)) return null;

            boolean libraryBadge = hasLibraryBadge(json);
            if (isHiddenIdOrLibrary(lowerId, libraryBadge)) return null;

            String name = getJsonString(json, "name");
            if (name.isBlank()) name = id;
            String version = getJsonString(json, "version");
            String desc = getJsonString(json, "description").replace('\n', ' ').trim();
            String authors = readAuthors(json);

            List<String> iconCandidates = collectIconCandidates(json, id);
            Identifier iconId = MeldModIcons.getOrLoadFromZip(id, disabledPath, iconCandidates);

            ToggleStatus status = (PENDING_RENAMES.containsKey(disabledPath) || Files.exists(jarPath))
                    ? ToggleStatus.ENABLED_RESTART
                    : ToggleStatus.DISABLED;

            return new ModEntry(
                    id, name, version, authors, desc, iconId,
                    false, false, false, jarPath, disabledPath, status
            );
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Set<String> computeProtectedModIds() {
        Set<String> protectedIds = new HashSet<>(CORE_PROTECTED_IDS);
        FabricLoader loader = FabricLoader.getInstance();
        loader.getModContainer("dev_sh1de").ifPresent(shade -> addDependsTargets(shade.getMetadata(), protectedIds));
        for (ModContainer mod : loader.getAllMods()) {
            String id = mod.getMetadata().getId().toLowerCase(Locale.ROOT);
            if ("dev_sh1de".equals(id)) continue;
            addDependsTargets(mod.getMetadata(), protectedIds);
        }
        return protectedIds;
    }

    private static void addDependsTargets(ModMetadata meta, Set<String> out) {
        String selfId = meta.getId().toLowerCase(Locale.ROOT);
        for (ModDependency dep : meta.getDependencies()) {
            if (dep.getKind() == ModDependency.Kind.DEPENDS) {
                String target = dep.getModId().toLowerCase(Locale.ROOT);
                if (!target.equals(selfId)) {
                    out.add(target);
                }
            }
        }
    }

    /** Matches Modrinth App's instance mods list: top-level JARs directly inside mods/. */
    private static Path findModJarInDir(ModContainer mod, Path modsDir) {
        if (mod.getContainingMod().isPresent()) return null;
        ModOrigin origin = mod.getOrigin();
        if (origin.getKind() != ModOrigin.Kind.PATH) return null;
        for (Path p : origin.getPaths()) {
            Path norm = p.toAbsolutePath().normalize();
            Path parent = norm.getParent();
            if (parent != null && parent.equals(modsDir)
                    && norm.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
                return norm;
            }
        }
        return null;
    }

    private static boolean isHiddenLibrary(ModContainer mod) {
        ModMetadata meta = mod.getMetadata();
        String id = meta.getId().toLowerCase(Locale.ROOT);
        return isHiddenIdOrLibrary(id, hasLibraryBadge(meta));
    }

    private static boolean isHiddenIdOrLibrary(String lowerId, boolean hasLibraryBadge) {
        if ("essential".equals(lowerId)) return false;
        if ("fabric-api".equals(lowerId)) return false;
        if (HIDDEN_MOD_IDS.contains(lowerId)) return true;
        if (lowerId.startsWith("fabric-")) return true;
        if (hasLibraryBadge) return true;
        return lowerId.endsWith("-library") || lowerId.endsWith("-lib")
                || lowerId.endsWith("-api") || lowerId.endsWith("-loader");
    }

    private static boolean hasLibraryBadge(ModMetadata meta) {
        try {
            CustomValue mm = meta.getCustomValue("modmenu");
            if (mm != null && mm.getType() == CustomValue.CvType.OBJECT) {
                CustomValue badges = mm.getAsObject().get("badges");
                if (badges != null && badges.getType() == CustomValue.CvType.ARRAY) {
                    for (CustomValue b : badges.getAsArray()) {
                        if (b != null && b.getType() == CustomValue.CvType.STRING
                                && "library".equalsIgnoreCase(b.getAsString())) {
                            return true;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean hasLibraryBadge(JsonObject json) {
        try {
            JsonObject custom = json.getAsJsonObject("custom");
            if (custom == null) return false;
            JsonObject mm = custom.getAsJsonObject("modmenu");
            if (mm == null) return false;
            JsonArray badges = mm.getAsJsonArray("badges");
            if (badges == null) return false;
            for (JsonElement el : badges) {
                if (el.isJsonPrimitive() && "library".equalsIgnoreCase(el.getAsString())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static List<String> collectIconCandidates(JsonObject json, String modId) {
        List<String> out = new ArrayList<>();
        JsonElement iconEl = json.get("icon");
        if (iconEl != null) {
            if (iconEl.isJsonPrimitive()) {
                out.add(iconEl.getAsString());
            } else if (iconEl.isJsonObject()) {
                JsonObject obj = iconEl.getAsJsonObject();
                for (String key : new String[]{"64", "128", "32", "256", "512"}) {
                    if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
                        out.add(obj.get(key).getAsString());
                    }
                }
                for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        out.add(entry.getValue().getAsString());
                    }
                }
            }
        }
        out.add("assets/" + modId + "/icon.png");
        out.add("icon.png");
        return out;
    }

    private static String readAuthors(JsonObject json) {
        JsonElement authorsEl = json.get("authors");
        if (authorsEl == null || !authorsEl.isJsonArray()) return "";
        List<String> names = new ArrayList<>();
        for (JsonElement el : authorsEl.getAsJsonArray()) {
            if (el.isJsonPrimitive()) {
                names.add(el.getAsString());
            } else if (el.isJsonObject() && el.getAsJsonObject().has("name")) {
                names.add(getJsonString(el.getAsJsonObject(), "name"));
            }
            if (names.size() >= 2) break;
        }
        return String.join(", ", names);
    }

    private static String getJsonString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        return (el != null && el.isJsonPrimitive()) ? el.getAsString() : "";
    }

    private static boolean isConfigurable(String modId, Map<String, Object> factories) {
        if (factories.containsKey(modId)) return true;
        if ("essential".equalsIgnoreCase(modId) && MeldEssentialCompat.isInstalled()) return true;
        return "sodium".equalsIgnoreCase(modId) && FabricLoader.getInstance().isModLoaded("sodium");
    }

    private static boolean matchesQuery(ModEntry mod, String query) {
        return mod.id.toLowerCase(Locale.ROOT).contains(query)
                || mod.name.toLowerCase(Locale.ROOT).contains(query)
                || mod.description.toLowerCase(Locale.ROOT).contains(query)
                || mod.version.toLowerCase(Locale.ROOT).contains(query);
    }

    private static String normalizedQuery(ModulesScreen screen) {
        return screen.query == null ? "" : screen.query.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatAuthors(ModMetadata meta) {
        return meta.getAuthors().stream()
                .map(Person::getName)
                .filter(name -> name != null && !name.isBlank())
                .limit(2)
                .collect(Collectors.joining(", "));
    }

    private static Map<String, Object> getConfigFactories() {
        if (configFactories != null) return configFactories;
        Map<String, Object> factories = new HashMap<>();
        Class<?> apiClass = null;
        Method getOwn = null;
        Method getProvided = null;
        try {
            apiClass = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
            getOwn = apiClass.getMethod("getModConfigScreenFactory");
            getProvided = apiClass.getMethod("getProvidedConfigScreenFactories");
        } catch (Throwable ignored) {
        }

        for (EntrypointContainer<Object> entrypoint :
                FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
            ModContainer provider = entrypoint.getProvider();
            try {
                Object api = entrypoint.getEntrypoint();
                String providerId = provider.getMetadata().getId();
                if (!isHiddenLibrary(provider) && hasOverriddenMethod(api, apiClass, "getModConfigScreenFactory")) {
                    Object ownFactory = invokeSafe(getOwn, api, "getModConfigScreenFactory");
                    if (ownFactory != null) {
                        factories.put(providerId, ownFactory);
                    }
                }

                Object provided = invokeSafe(getProvided, api, "getProvidedConfigScreenFactories");
                if (provided instanceof Map<?, ?> map) {
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        if (entry.getKey() instanceof String id && entry.getValue() != null) {
                            factories.putIfAbsent(id, entry.getValue());
                        }
                    }
                }
            } catch (Throwable err) {
                System.err.println("[Shade] Skipping broken modmenu entrypoint from "
                        + provider.getMetadata().getId() + ": " + err);
            }
        }
        configFactories = factories;
        return factories;
    }

    private static boolean hasOverriddenMethod(Object target, Class<?> apiClass, String methodName) {
        try {
            Method m = target.getClass().getMethod(methodName);
            return apiClass == null || m.getDeclaringClass() != apiClass;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object invokeSafe(Method ifaceMethod, Object target, String name) throws Exception {
        if (ifaceMethod != null && ifaceMethod.getDeclaringClass().isInstance(target)) {
            return ifaceMethod.invoke(target);
        }
        Method m = target.getClass().getMethod(name);
        m.setAccessible(true);
        return m.invoke(target);
    }

    private static void openModConfig(String id, Screen parent) {
        Object factory = getConfigFactories().get(id);
        if (factory != null) {
            try {
                Method create;
                try {
                    Class<?> iface = Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory");
                    create = iface.getMethod("create", Screen.class);
                } catch (Throwable ignored) {
                    create = factory.getClass().getMethod("create", Screen.class);
                    create.setAccessible(true);
                }
                if (create.invoke(factory, parent) instanceof Screen configScreen) {
                    Minecraft.getInstance().gui.setScreen(configScreen);
                    return;
                }
            } catch (Throwable err) {
                System.err.println("[Shade] Failed to open ModMenu config for " + id + ": " + err);
                return;
            }
        }
        if ("essential".equalsIgnoreCase(id)) {
            try {
                Screen screen = MeldEssentialCompat.createConfigScreen(parent);
                if (screen != null) {
                    Minecraft.getInstance().gui.setScreen(screen);
                    return;
                }
            } catch (Throwable err) {
                System.err.println("[Shade] Failed to open Essential config: " + err);
                return;
            }
        }
        if ("sodium".equalsIgnoreCase(id)) {
            try {
                Class<?> screenClass = Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen");
                Object result = screenClass.getMethod("createScreen", Screen.class).invoke(null, parent);
                if (result instanceof Screen configScreen) {
                    Minecraft.getInstance().gui.setScreen(configScreen);
                }
            } catch (Throwable err) {
                System.err.println("[Shade] Failed to open Sodium config: " + err);
            }
        }
    }

    private enum ToggleStatus {
        ENABLED,
        PENDING_DISABLE,
        DISABLED_RESTART,
        DISABLED,
        ENABLED_RESTART
    }

    private record ModEntry(
            String id,
            String name,
            String version,
            String authors,
            String description,
            Identifier iconId,
            boolean loaded,
            boolean configurable,
            boolean protectedMod,
            Path jarPath,
            Path disabledPath,
            ToggleStatus status
    ) {
    }

    private record Layout(int perPage, int pageCount, int startY, int nameX, int nameWidth, int statusX, int configX) {
    }
}
