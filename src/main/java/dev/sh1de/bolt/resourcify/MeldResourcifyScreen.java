package dev.sh1de.bolt.resourcify;

import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.gui.MeldRoundedGui;
import dev.sh1de.bolt.resourcify.ModrinthPackClient.CachedTex;
import dev.sh1de.bolt.resourcify.ModrinthPackClient.GalleryImage;
import dev.sh1de.bolt.resourcify.ModrinthPackClient.PackHit;
import dev.sh1de.bolt.resourcify.ModrinthPackClient.PackVersion;
import dev.sh1de.bolt.resourcify.ModrinthPackClient.ProjectDetail;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * Meld-styled Modrinth-only Resource Pack browser with full Modrinth-like project detail view:
 * Description (rendered Markdown), Gallery (preview images), Versions, Author, Downloads, License & Tags.
 */
public final class MeldResourcifyScreen extends Screen {
    private static final int LIMIT = 18;
    private static final String[] SORT_IDS = {"downloads", "relevance", "follows", "newest", "updated"};
    private static final String[] SORT_LABELS = {"Downloads", "Relevance", "Follows", "Newest", "Updated"};
    private static final String[] CAT_IDS = {"all", "combat", "16x", "32x", "64x", "tweaks", "gui", "simplistic", "utility"};
    private static final String[] CAT_LABELS = {"All", "PvP", "16x", "32x", "64x", "Tweaks", "GUI", "Simple", "Utility"};
    private static final int[] ICON_ACCENTS = {
            0xFF3E6C8F, 0xFF4F7D63, 0xFF83634B, 0xFF6B5387, 0xFF3D7D82, 0xFF805462
    };

    private final Screen parent;
    private EditBox searchBox;

    private int panelX, panelY, panelW, panelH;
    private int sortIndex = 0;
    private int catIndex = 0;
    private boolean filterMcVersion = true;
    private int page = 0;
    private int totalHits = 0;
    private int searchSeq = 0;

    private boolean loading = false;
    private String errorMessage = "";
    private List<PackHit> hits = List.of();
    private String lastQuery = "";
    private long searchDebounceAtNanos = 0L;

    private final Map<String, Double> downloadProgress = new ConcurrentHashMap<>();
    private String statusToast = "";
    private long statusToastUntilNanos = 0L;

    // Detail modal state (0=Description, 1=Gallery, 2=Versions)
    private PackHit detailPack = null;
    private ProjectDetail detailInfo = null;
    private boolean detailInfoLoading = false;
    private List<PackVersion> detailVersions = List.of();
    private boolean detailVersLoading = false;
    private String detailError = "";
    private int detailTab = 0;
    private int detailVersionIndex = 0;
    private int detailScroll = 0;
    private int galleryIndex = 0;
    private List<String> cachedBodyLines = List.of();
    private String cachedBodySource = "";
    private int cachedBodyWidth = -1;

    public MeldResourcifyScreen(Screen parent) {
        super(Component.literal("Resourcepack Download"));
        this.parent = parent;
        ModrinthPackClient.ensureIndexLoaded();
    }

    @Override
    protected void init() {
        this.panelW = Math.min(580, this.width - 20);
        this.panelH = Math.min(286, this.height - 16);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        String prev = searchBox != null ? searchBox.getValue() : lastQuery;
        this.searchBox = new EditBox(this.font, panelX + 10, panelY + 34, panelW - 148, 16,
                Component.literal("Search Modrinth resource packs"));
        this.searchBox.setMaxLength(100);
        this.searchBox.setValue(prev);
        this.searchBox.setHint(Component.literal("Search Modrinth resource packs..."));
        this.searchBox.setResponder(text -> {
            if (!text.equals(lastQuery)) {
                lastQuery = text;
                page = 0;
                searchDebounceAtNanos = System.nanoTime() + 350_000_000L;
            }
        });
        this.addRenderableWidget(this.searchBox);

        if (hits.isEmpty() && !loading && errorMessage.isEmpty()) {
            triggerSearch();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (searchDebounceAtNanos != 0L && System.nanoTime() >= searchDebounceAtNanos) {
            searchDebounceAtNanos = 0L;
            triggerSearch();
        }
    }

    private void triggerSearch() {
        final int seq = ++searchSeq;
        loading = true;
        errorMessage = "";
        ModrinthPackClient.search(lastQuery, CAT_IDS[catIndex], SORT_IDS[sortIndex], filterMcVersion, page * LIMIT, LIMIT)
                .whenComplete((result, err) -> Minecraft.getInstance().execute(() -> {
                    if (seq != searchSeq) return;
                    loading = false;
                    if (err != null) {
                        errorMessage = cleanErr(err);
                        hits = List.of();
                        totalHits = 0;
                    } else {
                        hits = result.hits();
                        totalHits = result.totalHits();
                    }
                }));
    }

    private void openDetail(PackHit hit) {
        this.detailPack = hit;
        this.detailInfo = null;
        this.detailInfoLoading = true;
        this.detailVersions = List.of();
        this.detailVersLoading = true;
        this.detailError = "";
        this.detailTab = 0;
        this.detailVersionIndex = 0;
        this.detailScroll = 0;
        this.galleryIndex = 0;
        this.cachedBodyLines = List.of();
        this.cachedBodySource = "";
        if (searchBox != null) searchBox.setFocused(false);
        final String pid = hit.projectId();

        ModrinthPackClient.fetchProject(pid)
                .whenComplete((info, err) -> Minecraft.getInstance().execute(() -> {
                    if (detailPack == null || !detailPack.projectId().equals(pid)) return;
                    detailInfoLoading = false;
                    if (err == null) detailInfo = info;
                }));

        ModrinthPackClient.fetchVersions(pid, filterMcVersion)
                .thenCompose(vers -> (vers.isEmpty() && filterMcVersion)
                        ? ModrinthPackClient.fetchVersions(pid, false)
                        : CompletableFuture.completedFuture(vers))
                .whenComplete((versions, err) -> Minecraft.getInstance().execute(() -> {
                    if (detailPack == null || !detailPack.projectId().equals(pid)) return;
                    detailVersLoading = false;
                    if (err != null) detailError = cleanErr(err);
                    else detailVersions = versions;
                }));
    }

    private void quickInstall(PackHit hit, boolean enableNow) {
        String pid = hit.projectId();
        if (downloadProgress.containsKey(pid)) return;
        downloadProgress.put(pid, 0.01);
        ModrinthPackClient.fetchVersions(pid, filterMcVersion)
                .thenCompose(vers -> vers.isEmpty()
                        ? ModrinthPackClient.fetchVersions(pid, false)
                        : CompletableFuture.completedFuture(vers))
                .thenCompose(vers -> {
                    if (vers.isEmpty()) throw new RuntimeException("No downloadable files found");
                    return ModrinthPackClient.downloadAndInstall(pid, vers.get(0), enableNow,
                            p -> downloadProgress.put(pid, p));
                })
                .whenComplete((file, err) -> Minecraft.getInstance().execute(() -> {
                    downloadProgress.remove(pid);
                    toast(err != null ? ("Failed: " + cleanErr(err)) : ((enableNow ? "Enabled " : "Downloaded ") + file));
                }));
    }

    private void installSpecificVersion(PackHit hit, PackVersion version, boolean enableNow) {
        String pid = hit.projectId();
        if (downloadProgress.containsKey(pid)) return;
        downloadProgress.put(pid, 0.01);
        ModrinthPackClient.downloadAndInstall(pid, version, enableNow, p -> downloadProgress.put(pid, p))
                .whenComplete((file, err) -> Minecraft.getInstance().execute(() -> {
                    downloadProgress.remove(pid);
                    toast(err != null ? ("Failed: " + cleanErr(err)) : ((enableNow ? "Enabled " : "Downloaded ") + file));
                }));
    }

    private void openPackSelectionScreen() {
        Minecraft mc = this.minecraft;
        mc.getResourcePackRepository().reload();
        if (this.parent instanceof PackSelectionScreen) {
            mc.gui.setScreen(this.parent);
            return;
        }
        mc.gui.setScreen(new PackSelectionScreen(
                mc.getResourcePackRepository(),
                repo -> {
                    mc.options.resourcePacks.clear();
                    mc.options.resourcePacks.addAll(repo.getSelectedIds());
                    mc.options.save();
                    mc.reloadResourcePacks();
                },
                mc.getResourcePackDirectory(),
                Component.translatable("resourcePack.title")
        ));
    }

    private void toast(String msg) {
        this.statusToast = msg;
        this.statusToastUntilNanos = System.nanoTime() + 3_500_000_000L;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) {
            this.extractPanorama(graphics, delta);
        }
        graphics.fill(0, 0, this.width, this.height, BOLTClient.uiTheme == 2 ? 0x55080A0F : 0x88080A0F);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int mode = BOLTClient.uiTheme;
        int outerFill = mode == 0 ? 0xFF585858 : (mode == 1 ? 0xFF23262B : 0xA811131A);
        int outerBorder = mode == 0 ? 0xFF323232 : (mode == 1 ? 0xFF585E6A : 0xAA6A7385);
        int headerFill = mode == 0 ? 0xFF484848 : (mode == 1 ? 0xFF1A1D22 : 0x881A1E28);
        int headerBorder = mode == 0 ? 0xFF333333 : (mode == 1 ? 0xFF444A56 : 0x665D6678);

        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 12, outerFill, outerBorder);
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 6, panelW - 16, 22, 7, headerFill, headerBorder);

        MeldRoundedGui.roundedFill(graphics, panelX + 15, panelY + 14, 6, 6, 3, 0xFF1BD96A);
        graphics.text(this.font, "Resourcepack Download", panelX + 25, panelY + 13, 0xFFFFFFFF, false);
        int badgeX = panelX + 29 + this.font.width("Resourcepack Download");
        MeldRoundedGui.roundedPanel(graphics, badgeX, panelY + 10, 50, 14, 4, 0x88163A24, 0xAA1BD96A);
        graphics.centeredText(this.font, "Modrinth", badgeX + 25, panelY + 13, 0xFF6EF5A1);

        int closeW = 42, closeX = panelX + panelW - 12 - closeW;
        int packsW = 68, packsX = closeX - 4 - packsW;
        drawMiniBtn(graphics, packsX, panelY + 9, packsW, 16, "Open Packs", mouseX, mouseY, false, detailPack == null);
        drawMiniBtn(graphics, closeX, panelY + 9, closeW, 16, "Done", mouseX, mouseY, true, detailPack == null);

        if (!statusToast.isEmpty() && System.nanoTime() < statusToastUntilNanos) {
            int maxW = Math.max(40, packsX - (badgeX + 58) - 8);
            String t = this.font.plainSubstrByWidth(statusToast, maxW);
            graphics.text(this.font, t, packsX - 8 - this.font.width(t), panelY + 13, 0xFF7CE8A8, false);
        }

        int verBtnW = 72, verBtnX = panelX + panelW - 10 - verBtnW;
        int searchBtnW = 54, searchBtnX = verBtnX - 4 - searchBtnW;
        drawMiniBtn(graphics, searchBtnX, panelY + 34, searchBtnW, 16, "Search", mouseX, mouseY, false, detailPack == null);
        String verLabel = filterMcVersion ? ("MC " + ModrinthPackClient.currentMcVersion()) : "All Versions";
        drawPill(graphics, verBtnX, panelY + 34, verBtnW, 16, verLabel, filterMcVersion,
                detailPack == null && inside(mouseX, mouseY, verBtnX, panelY + 34, verBtnW, 16));

        int pillY = panelY + 54, px = panelX + 10;
        graphics.text(this.font, "Sort:", px, pillY + 3, 0xFFB0B8C8, false);
        px += this.font.width("Sort:") + 6;
        for (int i = 0; i < SORT_LABELS.length; i++) {
            int pw = this.font.width(SORT_LABELS[i]) + 10;
            drawPill(graphics, px, pillY, pw, 14, SORT_LABELS[i], i == sortIndex,
                    detailPack == null && inside(mouseX, mouseY, px, pillY, pw, 14));
            px += pw + 4;
        }

        int catY = panelY + 71, cx = panelX + 10;
        for (int i = 0; i < CAT_LABELS.length; i++) {
            int cw = this.font.width(CAT_LABELS[i]) + 10;
            if (cx + cw > panelX + panelW - 10) break;
            drawPill(graphics, cx, catY, cw, 14, CAT_LABELS[i], i == catIndex,
                    detailPack == null && inside(mouseX, mouseY, cx, catY, cw, 14));
            cx += cw + 4;
        }

        int gridX = panelX + 10, gridY = panelY + 90, gridW = panelW - 20, gridH = panelH - 116;
        if (loading) {
            drawCenterMessage(graphics, gridX, gridY, gridW, gridH, "Searching Modrinth...", "Fetching resource packs");
        } else if (!errorMessage.isEmpty()) {
            drawCenterMessage(graphics, gridX, gridY, gridW, gridH, "Failed to reach Modrinth", errorMessage);
            drawMiniBtn(graphics, gridX + gridW / 2 - 28, gridY + gridH / 2 + 22, 56, 16, "Retry", mouseX, mouseY, false, detailPack == null);
        } else if (hits.isEmpty()) {
            drawCenterMessage(graphics, gridX, gridY, gridW, gridH, "No resource packs found",
                    filterMcVersion ? "Try switching to All Versions or another query" : "Try a different search query");
        } else {
            GridLayout gl = computeGrid(gridW, gridH);
            graphics.enableScissor(gridX, gridY, gridX + gridW, gridY + gridH);
            for (int i = 0; i < hits.size() && i < gl.visibleCount; i++) {
                PackHit hit = hits.get(i);
                int cardX = gridX + (i % gl.cols) * (gl.cardW + gl.gap);
                int cardY = gridY + (i / gl.cols) * (gl.cardH + gl.gap);
                drawPackCard(graphics, hit, cardX, cardY, gl.cardW, gl.cardH, mouseX, mouseY, detailPack == null);
            }
            graphics.disableScissor();
        }

        int totalPages = Math.max(1, (totalHits + LIMIT - 1) / LIMIT);
        int footY = panelY + panelH - 22, midX = panelX + panelW / 2;
        drawMiniBtn(graphics, midX - 60, footY, 22, 15, "<", mouseX, mouseY, false, detailPack == null && page > 0);
        MeldRoundedGui.roundedPanel(graphics, midX - 34, footY, 68, 15, 5, 0x661E222A, 0x55565F70);
        graphics.centeredText(this.font, (page + 1) + " / " + totalPages, midX, footY + 4, 0xFFD5D9E2);
        drawMiniBtn(graphics, midX + 38, footY, 22, 15, ">", mouseX, mouseY, false, detailPack == null && page < totalPages - 1);
        if (totalHits > 0) {
            graphics.text(this.font, ModrinthPackClient.formatCount(totalHits) + " packs", panelX + 12, footY + 4, 0xFF9EA5B5, false);
        }

        if (searchBox != null) searchBox.visible = (detailPack == null);
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        if (detailPack != null) renderDetailModal(graphics, mouseX, mouseY);
    }

    private void drawPackCard(GuiGraphicsExtractor graphics, PackHit hit, int x, int y, int w, int h,
                              int mouseX, int mouseY, boolean interactive) {
        int mode = BOLTClient.uiTheme;
        boolean hov = interactive && inside(mouseX, mouseY, x, y, w, h);
        int fill = mode == 0 ? (hov ? 0xFF7B7B7B : 0xFF686868)
                : (mode == 1 ? (hov ? 0xFF27272A : 0xFF18181B) : (hov ? 0x8827272A : 0x6618181B));
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 7, fill, hov ? 0xEEF4F4F5 : (mode == 0 ? 0xFF333333 : 0x6652525B));

        int iconSize = 30, ix = x + 6, iy = y + (h - iconSize) / 2;
        Identifier icon = ModrinthPackClient.getOrFetchIcon(hit.projectId(), hit.iconUrl());
        if (icon != null) {
            graphics.blit(icon, ix, iy, ix + iconSize, iy + iconSize, 0.0F, 1.0F, 0.0F, 1.0F);
        } else {
            int bg = ICON_ACCENTS[Math.floorMod(hit.projectId().hashCode(), ICON_ACCENTS.length)];
            MeldRoundedGui.roundedPanel(graphics, ix, iy, iconSize, iconSize, 5, bg, 0x55FFFFFF);
            String init = hit.title().isEmpty() ? "?" : hit.title().substring(0, 1).toUpperCase(Locale.ROOT);
            graphics.centeredText(this.font, init, ix + iconSize / 2, iy + (iconSize - 8) / 2, 0xFFFFFFFF);
        }

        int btnW = 52, btnH = 16, bx = x + w - btnW - 6, by = y + (h - btnH) / 2;
        String installed = ModrinthPackClient.getInstalledFilename(hit.projectId());
        Double prog = downloadProgress.get(hit.projectId());
        if (prog != null) {
            MeldRoundedGui.roundedPanel(graphics, bx, by, btnW, btnH, 5, 0x88141417, 0xEEF4F4F5);
            int barW = Math.max(2, (int) Math.round((btnW - 4) * Math.max(0.0, Math.min(1.0, prog))));
            MeldRoundedGui.roundedFill(graphics, bx + 2, by + 2, barW, btnH - 4, 3, 0xCC1BD96A);
            graphics.centeredText(this.font, (int) Math.round(prog * 100) + "%", bx + btnW / 2, by + 4, 0xFFFFFFFF);
        } else if (installed != null) {
            boolean enabled = ModrinthPackClient.isPackEnabledInOptions(installed);
            boolean bHov = interactive && inside(mouseX, mouseY, bx, by, btnW, btnH);
            MeldRoundedGui.roundedPanel(graphics, bx, by, btnW, btnH, 5,
                    enabled ? (bHov ? 0xAA1F4D32 : 0x88183A26) : (bHov ? 0x9927272A : 0x6618181B),
                    enabled ? 0xCC6EF5A1 : (bHov ? 0xEEF4F4F5 : 0x7752525B));
            graphics.centeredText(this.font, enabled ? "Active" : "Enable", bx + btnW / 2, by + 4,
                    enabled ? 0xFF7CF5A8 : 0xFFE5E9F0);
        } else {
            boolean bHov = interactive && inside(mouseX, mouseY, bx, by, btnW, btnH);
            MeldRoundedGui.roundedPanel(graphics, bx, by, btnW, btnH, 5,
                    bHov ? 0xBB23593B : 0x881B3F2B, bHov ? 0xEE6EF5A1 : 0x991BD96A);
            graphics.centeredText(this.font, "Install", bx + btnW / 2, by + 4, 0xFFFFFFFF);
        }

        int textX = ix + iconSize + 7, textW = Math.max(40, bx - textX - 6);
        graphics.text(this.font, this.font.plainSubstrByWidth(hit.title(), textW), textX, y + 6, 0xFFFFFFFF, false);
        graphics.text(this.font, this.font.plainSubstrByWidth(
                "by " + hit.author() + " \u00b7 " + ModrinthPackClient.formatCount(hit.downloads()), textW),
                textX, y + 17, 0xFF9FB0C4, false);
        graphics.text(this.font, this.font.plainSubstrByWidth(hit.description().replace('\n', ' '), textW),
                textX, y + 28, 0xFFC5CBD6, false);
    }

    private void renderDetailModal(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, this.width, this.height, 0x9904060A);
        int mw = Math.min(540, panelW - 12);
        int mh = Math.min(268, panelH - 8);
        int mx = (this.width - mw) / 2;
        int my = (this.height - mh) / 2;

        MeldRoundedGui.roundedPanel(graphics, mx, my, mw, mh, 10, 0xF0141821, 0xCC8A96AC);
        drawMiniBtn(graphics, mx + mw - 46, my + 8, 36, 15, "Close", mouseX, mouseY, false, true);

        // Header: Icon + Title + Author + Stats + Categories
        int iconSize = 36;
        Identifier icon = ModrinthPackClient.getOrFetchIcon(detailPack.projectId(), detailPack.iconUrl());
        if (icon != null) {
            graphics.blit(icon, mx + 12, my + 10, mx + 12 + iconSize, my + 10 + iconSize, 0.0F, 1.0F, 0.0F, 1.0F);
        } else {
            int bg = ICON_ACCENTS[Math.floorMod(detailPack.projectId().hashCode(), ICON_ACCENTS.length)];
            MeldRoundedGui.roundedPanel(graphics, mx + 12, my + 10, iconSize, iconSize, 6, bg, 0x66FFFFFF);
            String init = detailPack.title().isEmpty() ? "?" : detailPack.title().substring(0, 1).toUpperCase(Locale.ROOT);
            graphics.centeredText(this.font, init, mx + 30, my + 24, 0xFFFFFFFF);
        }

        int tx = mx + 55, tw = mw - 110;
        graphics.text(this.font, this.font.plainSubstrByWidth(detailPack.title(), tw), tx, my + 10, 0xFFFFFFFF, false);
        long dl = detailInfo != null ? detailInfo.downloads() : detailPack.downloads();
        long fl = detailInfo != null ? detailInfo.followers() : detailPack.follows();
        String authorLine = "by " + detailPack.author() + "  \u00b7  "
                + ModrinthPackClient.formatCount(dl) + " downloads  \u00b7  "
                + ModrinthPackClient.formatCount(fl) + " followers"
                + (detailInfo != null && !detailInfo.licenseId().isBlank() ? ("  \u00b7  " + detailInfo.licenseId()) : "");
        graphics.text(this.font, this.font.plainSubstrByWidth(authorLine, tw), tx, my + 21, 0xFF9FB0C4, false);
        graphics.text(this.font, this.font.plainSubstrByWidth(detailPack.description().replace('\n', ' '), tw),
                tx, my + 32, 0xFFC5CBD6, false);

        // Tabs: Description | Gallery (N) | Versions (N)
        int tabY = my + 51;
        int galCount = detailInfo != null ? detailInfo.gallery().size() : 0;
        String[] tabLabels = {
                "Description",
                "Gallery" + (detailInfo != null ? " (" + galCount + ")" : ""),
                "Versions" + (!detailVersLoading ? " (" + detailVersions.size() + ")" : "")
        };
        int tabX = mx + 12;
        for (int i = 0; i < tabLabels.length; i++) {
            int tabW = this.font.width(tabLabels[i]) + 14;
            drawPill(graphics, tabX, tabY, tabW, 15, tabLabels[i], detailTab == i, inside(mouseX, mouseY, tabX, tabY, tabW, 15));
            tabX += tabW + 5;
        }

        // Content box
        int boxX = mx + 12, boxY = my + 70, boxW = mw - 24, boxH = mh - 102;
        MeldRoundedGui.roundedPanel(graphics, boxX, boxY, boxW, boxH, 6, 0xAA0E1117, 0x664D5566);

        if (detailTab == 0) {
            renderDescriptionTab(graphics, boxX, boxY, boxW, boxH);
        } else if (detailTab == 1) {
            renderGalleryTab(graphics, boxX, boxY, boxW, boxH, mouseX, mouseY);
        } else {
            renderVersionsTab(graphics, boxX, boxY, boxW, boxH, mouseX, mouseY);
        }

        // Footer download controls
        int by = my + mh - 26;
        String installed = ModrinthPackClient.getInstalledFilename(detailPack.projectId());
        boolean canInstall = !detailVersions.isEmpty() && !downloadProgress.containsKey(detailPack.projectId());
        Double prog = downloadProgress.get(detailPack.projectId());
        if (prog != null) {
            MeldRoundedGui.roundedPanel(graphics, mx + 12, by, mw - 24, 18, 5, 0x88141417, 0xEEF4F4F5);
            int bw = Math.max(4, (int) Math.round((mw - 28) * prog));
            MeldRoundedGui.roundedFill(graphics, mx + 14, by + 2, bw, 14, 3, 0xCC1BD96A);
            graphics.centeredText(this.font, "Downloading " + (int) Math.round(prog * 100) + "%", mx + mw / 2, by + 5, 0xFFFFFFFF);
        } else {
            int btnW = 92;
            drawMiniBtn(graphics, mx + 12, by, btnW, 18, "Download", mouseX, mouseY, false, canInstall);
            drawMiniBtn(graphics, mx + 12 + btnW + 6, by, btnW + 22, 18, "Download & Enable", mouseX, mouseY, true, canInstall);
            if (installed != null) {
                int delX = mx + mw - 70;
                boolean delHov = inside(mouseX, mouseY, delX, by, 58, 18);
                MeldRoundedGui.roundedPanel(graphics, delX, by, 58, 18, 5,
                        delHov ? 0xBB6A2226 : 0x8846191D, delHov ? 0xEEFF8080 : 0x88C85555);
                graphics.centeredText(this.font, "Delete", delX + 29, by + 5, 0xFFFFD0D0);
            }
        }
    }

    private void renderDescriptionTab(GuiGraphicsExtractor graphics, int bx, int by, int bw, int bh) {
        if (detailInfoLoading) {
            graphics.centeredText(this.font, "Loading description from Modrinth...", bx + bw / 2, by + bh / 2 - 4, 0xFFBAC3D4);
            return;
        }
        String raw = detailInfo != null && !detailInfo.body().isBlank() ? detailInfo.body() : detailPack.description();
        int wrapW = bw - 18;
        if (!raw.equals(cachedBodySource) || wrapW != cachedBodyWidth) {
            cachedBodySource = raw;
            cachedBodyWidth = wrapW;
            cachedBodyLines = wrapMarkdown(raw, wrapW);
        }
        int lineH = 10;
        int maxLines = Math.max(1, (bh - 10) / lineH);
        detailScroll = Math.max(0, Math.min(detailScroll, Math.max(0, cachedBodyLines.size() - maxLines)));
        graphics.enableScissor(bx + 2, by + 2, bx + bw - 2, by + bh - 2);
        for (int i = 0; i < maxLines && detailScroll + i < cachedBodyLines.size(); i++) {
            String line = cachedBodyLines.get(detailScroll + i);
            int color = line.startsWith("\u00a7f\u00a7l") ? 0xFFFFFFFF : 0xFFD2D8E4;
            graphics.text(this.font, line, bx + 8, by + 6 + i * lineH, color, false);
        }
        graphics.disableScissor();
    }

    private void renderGalleryTab(GuiGraphicsExtractor graphics, int bx, int by, int bw, int bh, int mouseX, int mouseY) {
        if (detailInfoLoading) {
            graphics.centeredText(this.font, "Loading gallery from Modrinth...", bx + bw / 2, by + bh / 2 - 4, 0xFFBAC3D4);
            return;
        }
        List<GalleryImage> gallery = detailInfo != null ? detailInfo.gallery() : List.of();
        if (gallery.isEmpty()) {
            graphics.centeredText(this.font, "No gallery images provided for this pack", bx + bw / 2, by + bh / 2 - 4, 0xFF9EA5B5);
            return;
        }
        galleryIndex = Math.max(0, Math.min(galleryIndex, gallery.size() - 1));
        GalleryImage img = gallery.get(galleryIndex);
        int imgAreaY = by + 6;
        int imgAreaH = bh - 28;
        int imgAreaW = bw - 60;
        int imgAreaX = bx + 30;

        CachedTex tex = ModrinthPackClient.getOrFetchGalleryTex(
                detailPack.projectId() + "_" + galleryIndex, img.rawUrl(), img.url());
        if (tex != null && tex.width() > 0 && tex.height() > 0) {
            double scale = Math.min(imgAreaW / (double) tex.width(), imgAreaH / (double) tex.height());
            int dw = Math.max(1, (int) Math.round(tex.width() * scale));
            int dh = Math.max(1, (int) Math.round(tex.height() * scale));
            int dx = imgAreaX + (imgAreaW - dw) / 2;
            int dy = imgAreaY + (imgAreaH - dh) / 2;
            graphics.blit(tex.id(), dx, dy, dx + dw, dy + dh, 0.0F, 1.0F, 0.0F, 1.0F);
        } else {
            graphics.centeredText(this.font, "Loading preview image...", imgAreaX + imgAreaW / 2, imgAreaY + imgAreaH / 2 - 4, 0xFFBAC3D4);
        }

        drawMiniBtn(graphics, bx + 6, by + bh / 2 - 12, 18, 22, "<", mouseX, mouseY, false, gallery.size() > 1);
        drawMiniBtn(graphics, bx + bw - 24, by + bh / 2 - 12, 18, 22, ">", mouseX, mouseY, false, gallery.size() > 1);

        String cap = (img.title() != null && !img.title().isBlank() ? img.title() : ("Image " + (galleryIndex + 1)))
                + "  (" + (galleryIndex + 1) + "/" + gallery.size() + ")";
        graphics.centeredText(this.font, this.font.plainSubstrByWidth(cap, bw - 24), bx + bw / 2, by + bh - 16, 0xFFE5EAF2);
    }

    private void renderVersionsTab(GuiGraphicsExtractor graphics, int bx, int by, int bw, int bh, int mouseX, int mouseY) {
        if (detailVersLoading) {
            graphics.centeredText(this.font, "Loading versions from Modrinth...", bx + bw / 2, by + bh / 2 - 4, 0xFFBAC3D4);
        } else if (!detailError.isEmpty()) {
            graphics.centeredText(this.font, this.font.plainSubstrByWidth(detailError, bw - 20), bx + bw / 2, by + bh / 2 - 4, 0xFFFF8888);
        } else if (detailVersions.isEmpty()) {
            graphics.centeredText(this.font, "No versions available", bx + bw / 2, by + bh / 2 - 4, 0xFFBAC3D4);
        } else {
            int rowH = 20;
            int maxRows = Math.max(1, (bh - 6) / rowH);
            detailScroll = Math.max(0, Math.min(detailScroll, Math.max(0, detailVersions.size() - maxRows)));
            for (int i = 0; i < maxRows && detailScroll + i < detailVersions.size(); i++) {
                int idx = detailScroll + i;
                PackVersion v = detailVersions.get(idx);
                int ry = by + 3 + i * rowH;
                boolean sel = idx == detailVersionIndex;
                boolean hov = inside(mouseX, mouseY, bx + 4, ry, bw - 8, rowH - 2);
                if (sel || hov) {
                    MeldRoundedGui.roundedPanel(graphics, bx + 4, ry, bw - 8, rowH - 2, 4,
                            sel ? 0xBB23593B : 0x662C3340, sel ? 0xCC6EF5A1 : 0x555E687B);
                }
                String left = this.font.plainSubstrByWidth((v.name().isBlank() ? v.versionNumber() : v.name()), bw - 140);
                graphics.text(this.font, left, bx + 10, ry + 5, sel ? 0xFFFFFFFF : 0xFFD9DCE4, false);
                String right = ModrinthPackClient.formatBytes(v.fileSize());
                graphics.text(this.font, right, bx + bw - 10 - this.font.width(right), ry + 5, 0xFF9EB0C6, false);
            }
        }
    }

    private List<String> wrapMarkdown(String md, int maxWidth) {
        String cleaned = md
                .replaceAll("(?s)<style.*?</style>", "")
                .replaceAll("(?s)<script.*?</script>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>|</div>|</h[1-6]>|</li>|</summary>", "\n")
                .replaceAll("<[^>]+>", "")
                .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "")
                .replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1")
                .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("**", "").replace("__", "").replace("`", "")
                .replace("\r", "");
        List<String> out = new ArrayList<>();
        for (String rawLine : cleaned.split("\n")) {
            String t = rawLine.trim();
            if (t.isEmpty()) {
                if (!out.isEmpty() && !out.get(out.size() - 1).isEmpty()) out.add("");
                continue;
            }
            boolean heading = t.startsWith("#");
            if (heading) {
                t = t.replaceFirst("^#+\\s*", "");
            } else if (t.startsWith("- ") || t.startsWith("* ")) {
                t = "\u2022 " + t.substring(2);
            }
            String prefix = heading ? "\u00a7f\u00a7l" : "";
            for (FormattedCharSequence seq : this.font.split(Component.literal(t), maxWidth)) {
                StringBuilder sb = new StringBuilder(prefix);
                seq.accept((idx, style, cp) -> {
                    sb.appendCodePoint(cp);
                    return true;
                });
                out.add(sb.toString());
            }
        }
        return out;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (detailPack != null) {
            int mw = Math.min(540, panelW - 12), mh = Math.min(268, panelH - 8);
            int ox = (this.width - mw) / 2, oy = (this.height - mh) / 2;
            if (!inside(mx, my, ox, oy, mw, mh) || inside(mx, my, ox + mw - 46, oy + 8, 36, 15)) {
                detailPack = null;
                return true;
            }
            int tabY = oy + 51, tabX = ox + 12;
            int galCount = detailInfo != null ? detailInfo.gallery().size() : 0;
            String[] tabLabels = {
                    "Description",
                    "Gallery" + (detailInfo != null ? " (" + galCount + ")" : ""),
                    "Versions" + (!detailVersLoading ? " (" + detailVersions.size() + ")" : "")
            };
            for (int i = 0; i < tabLabels.length; i++) {
                int tabW = this.font.width(tabLabels[i]) + 14;
                if (inside(mx, my, tabX, tabY, tabW, 15)) {
                    detailTab = i;
                    detailScroll = 0;
                    return true;
                }
                tabX += tabW + 5;
            }

            int boxX = ox + 12, boxY = oy + 70, boxW = mw - 24, boxH = mh - 102;
            if (detailTab == 1 && galCount > 1) {
                if (inside(mx, my, boxX + 6, boxY + boxH / 2 - 12, 18, 22)) {
                    galleryIndex = (galleryIndex - 1 + galCount) % galCount;
                    return true;
                }
                if (inside(mx, my, boxX + boxW - 24, boxY + boxH / 2 - 12, 18, 22)) {
                    galleryIndex = (galleryIndex + 1) % galCount;
                    return true;
                }
            } else if (detailTab == 2 && !detailVersions.isEmpty() && inside(mx, my, boxX, boxY, boxW, boxH)) {
                int clicked = detailScroll + (int) ((my - boxY - 3) / 20);
                if (clicked >= 0 && clicked < detailVersions.size()) detailVersionIndex = clicked;
                return true;
            }

            int by = oy + mh - 26, btnW = 92;
            String installed = ModrinthPackClient.getInstalledFilename(detailPack.projectId());
            if (!detailVersions.isEmpty() && !downloadProgress.containsKey(detailPack.projectId())) {
                PackVersion v = detailVersions.get(Math.min(detailVersionIndex, detailVersions.size() - 1));
                if (inside(mx, my, ox + 12, by, btnW, 18)) { installSpecificVersion(detailPack, v, false); return true; }
                if (inside(mx, my, ox + 12 + btnW + 6, by, btnW + 22, 18)) { installSpecificVersion(detailPack, v, true); return true; }
            }
            if (installed != null && inside(mx, my, ox + mw - 70, by, 58, 18)) {
                ModrinthPackClient.deleteInstalled(detailPack.projectId());
                toast("Removed pack");
                return true;
            }
            return true;
        }

        int closeW = 42, closeX = panelX + panelW - 12 - closeW;
        int packsW = 68, packsX = closeX - 4 - packsW;
        if (inside(mx, my, closeX, panelY + 9, closeW, 16)) { this.onClose(); return true; }
        if (inside(mx, my, packsX, panelY + 9, packsW, 16)) { openPackSelectionScreen(); return true; }

        int verBtnW = 72, verBtnX = panelX + panelW - 10 - verBtnW;
        int searchBtnW = 54, searchBtnX = verBtnX - 4 - searchBtnW;
        if (inside(mx, my, searchBtnX, panelY + 34, searchBtnW, 16)) {
            lastQuery = searchBox != null ? searchBox.getValue() : "";
            searchDebounceAtNanos = 0L; page = 0; triggerSearch(); return true;
        }
        if (inside(mx, my, verBtnX, panelY + 34, verBtnW, 16)) {
            filterMcVersion = !filterMcVersion; page = 0; triggerSearch(); return true;
        }

        int pillY = panelY + 54, px = panelX + 10 + this.font.width("Sort:") + 6;
        for (int i = 0; i < SORT_LABELS.length; i++) {
            int pw = this.font.width(SORT_LABELS[i]) + 10;
            if (inside(mx, my, px, pillY, pw, 14)) { sortIndex = i; page = 0; triggerSearch(); return true; }
            px += pw + 4;
        }
        int catY = panelY + 71, cx = panelX + 10;
        for (int i = 0; i < CAT_LABELS.length; i++) {
            int cw = this.font.width(CAT_LABELS[i]) + 10;
            if (cx + cw > panelX + panelW - 10) break;
            if (inside(mx, my, cx, catY, cw, 14)) { catIndex = i; page = 0; triggerSearch(); return true; }
            cx += cw + 4;
        }

        int gridX = panelX + 10, gridY = panelY + 90, gridW = panelW - 20, gridH = panelH - 116;
        if (!errorMessage.isEmpty() && inside(mx, my, gridX + gridW / 2 - 28, gridY + gridH / 2 + 22, 56, 16)) {
            triggerSearch(); return true;
        }
        if (!loading && errorMessage.isEmpty() && !hits.isEmpty()) {
            GridLayout gl = computeGrid(gridW, gridH);
            for (int i = 0; i < hits.size() && i < gl.visibleCount; i++) {
                PackHit hit = hits.get(i);
                int cardX = gridX + (i % gl.cols) * (gl.cardW + gl.gap);
                int cardY = gridY + (i / gl.cols) * (gl.cardH + gl.gap);
                if (!inside(mx, my, cardX, cardY, gl.cardW, gl.cardH)) continue;
                int bx = cardX + gl.cardW - 58, by = cardY + (gl.cardH - 16) / 2;
                if (inside(mx, my, bx, by, 52, 16)) {
                    String installed = ModrinthPackClient.getInstalledFilename(hit.projectId());
                    if (installed != null) {
                        boolean enabled = ModrinthPackClient.isPackEnabledInOptions(installed);
                        ModrinthPackClient.enablePack(installed, !enabled);
                        toast((enabled ? "Disabled " : "Enabled ") + hit.title());
                    } else quickInstall(hit, false);
                    return true;
                }
                openDetail(hit);
                return true;
            }
        }

        int totalPages = Math.max(1, (totalHits + LIMIT - 1) / LIMIT);
        int footY = panelY + panelH - 22, midX = panelX + panelW / 2;
        if (page > 0 && inside(mx, my, midX - 60, footY, 22, 15)) { page--; triggerSearch(); return true; }
        if (page < totalPages - 1 && inside(mx, my, midX + 38, footY, 22, 15)) { page++; triggerSearch(); return true; }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (detailPack != null) {
            if (detailTab == 0 || detailTab == 2) {
                if (scrollY < 0) detailScroll += 2;
                else if (scrollY > 0) detailScroll = Math.max(0, detailScroll - 2);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            if (detailPack != null) { detailPack = null; return true; }
            this.onClose(); return true;
        }
        if (detailPack == null && searchBox != null && searchBox.isFocused()
                && (event.input() == 257 || event.input() == 335)) {
            lastQuery = searchBox.getValue(); searchDebounceAtNanos = 0L; page = 0; triggerSearch(); return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() { this.minecraft.gui.setScreen(this.parent); }

    private void drawCenterMessage(GuiGraphicsExtractor graphics, int x, int y, int w, int h, String title, String sub) {
        int bw = Math.min(w - 20, 280), bh = 46, bx = x + (w - bw) / 2, by = y + (h - bh) / 2 - 6;
        MeldRoundedGui.roundedPanel(graphics, bx, by, bw, bh, 7, 0x77171A21, 0x66565F70);
        graphics.centeredText(this.font, title, bx + bw / 2, by + 12, 0xFFFFFFFF);
        graphics.centeredText(this.font, this.font.plainSubstrByWidth(sub, bw - 16), bx + bw / 2, by + 26, 0xFF9EA5B5);
    }

    private void drawPill(GuiGraphicsExtractor graphics, int x, int y, int w, int h, String label, boolean active, boolean hov) {
        int fill = active ? 0xBB1E4F33 : (hov ? 0x8827272A : 0x5518181B);
        int border = active ? 0xEE1BD96A : (hov ? 0xEEF4F4F5 : 0x4452525B);
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 4, fill, border);
        graphics.centeredText(this.font, label, x + w / 2, y + (h - 8) / 2, active ? 0xFF8FFFC0 : 0xFFD4D4D8);
    }

    private void drawMiniBtn(GuiGraphicsExtractor graphics, int x, int y, int w, int h, String label,
                             int mouseX, int mouseY, boolean primary, boolean enabled) {
        boolean hov = enabled && inside(mouseX, mouseY, x, y, w, h);
        int fill = !enabled ? 0x44141417 : (primary ? (hov ? 0xCC2E6346 : 0xAA1F4731) : (hov ? 0x9927272A : 0x6618181B));
        int border = !enabled ? 0x443F3F46 : (primary ? (hov ? 0xFF7CF5A8 : 0xBB1BD96A) : (hov ? 0xEEF4F4F5 : 0x6652525B));
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 5, fill, border);
        graphics.centeredText(this.font, label, x + w / 2, y + (h - 8) / 2, !enabled ? 0xFF52525B : (hov ? 0xFFFFFFFF : 0xFFF4F4F5));
    }

    private GridLayout computeGrid(int w, int h) {
        int cols = w >= 420 ? 2 : 1, gap = 6, cardW = (w - gap * (cols - 1)) / cols, cardH = 42;
        int rows = Math.max(1, (h + gap) / (cardH + gap));
        return new GridLayout(cols, rows, cardW, cardH, gap, cols * rows);
    }

    private static String cleanErr(Throwable err) {
        Throwable cur = err;
        while (cur.getCause() != null) cur = cur.getCause();
        String msg = cur.getMessage();
        return (msg == null || msg.isBlank()) ? cur.getClass().getSimpleName() : msg;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private record GridLayout(int cols, int rows, int cardW, int cardH, int gap, int visibleCount) {
    }
}
