package dev.sh1de.bolt.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Borderless white utility-bar icon button for Shade's Phase 7 Title Screen.
 * Draws crisp vector/pixel glyphs or high-res sprites with subtle translucent hover highlight.
 */
public final class MeldTitleBarIconButton extends Button {
    public enum Kind {
        DOWNLOAD,
        SHADE_STAR,
        SETTINGS,
        PANORAMA_DROPDOWN,
        MORE_VERTICAL,
        MINIMIZE,
        CLOSE
    }

    private static final Identifier SHADE_LOGO =
            Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/title/shade_logo.png");

    private final Kind kind;
    private boolean forceActiveHighlight;

    public MeldTitleBarIconButton(int x, int y, int width, int height, Kind kind, String tooltip, OnPress onPress) {
        super(x, y, width, height, Component.literal(tooltip), onPress, DEFAULT_NARRATION);
        this.kind = kind;
        this.setTooltip(Tooltip.create(Component.literal(tooltip)));
    }

    public void setForceActiveHighlight(boolean active) {
        this.forceActiveHighlight = active;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        boolean hovered = this.isHovered() || this.isFocused() || this.forceActiveHighlight;
        int alphaByte = Math.max(0, Math.min(255, Math.round(this.alpha * 255.0f)));
        if (alphaByte <= 3) return;

        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();

        if (hovered) {
            int bgRgb = (kind == Kind.CLOSE) ? 0xD94343 : 0xFFFFFF;
            int bgAlpha = (kind == Kind.CLOSE) ? Math.round(alphaByte * 0.72f) : Math.round(alphaByte * 0.16f);
            MeldRoundedGui.roundedFill(g, x, y, w, h, 4, (bgAlpha << 24) | bgRgb);
        }

        int rgb = hovered ? 0xFFFFFF : 0xE6EAF2;
        int color = (alphaByte << 24) | rgb;
        int cx = x + w / 2;
        int cy = y + h / 2;

        switch (kind) {
            case DOWNLOAD -> drawDownload(g, cx, cy, color);
            case SHADE_STAR -> g.blit(RenderPipelines.GUI_TEXTURED, SHADE_LOGO,
                    cx - 7, cy - 7, 0.0f, 0.0f, 14, 14, 14, 14, ARGB.white(this.alpha * (hovered ? 1.0f : 0.92f)));
            case SETTINGS -> drawGear(g, cx, cy, color);
            case PANORAMA_DROPDOWN -> drawPanoramaDropdown(g, cx, cy, color);
            case MORE_VERTICAL -> drawMoreDots(g, cx, cy, color);
            case MINIMIZE -> g.fill(cx - 4, cy + 2, cx + 4, cy + 3, color);
            case CLOSE -> drawCloseX(g, cx, cy, color);
        }
    }

    private static void drawDownload(GuiGraphicsExtractor g, int cx, int cy, int c) {
        g.fill(cx - 1, cy - 5, cx + 1, cy + 1, c);
        g.fill(cx - 3, cy - 1, cx + 3, cy, c);
        g.fill(cx - 2, cy, cx + 2, cy + 1, c);
        g.fill(cx - 1, cy + 1, cx + 1, cy + 2, c);
        g.fill(cx - 5, cy + 4, cx + 5, cy + 5, c);
        g.fill(cx - 5, cy + 2, cx - 4, cy + 5, c);
        g.fill(cx + 4, cy + 2, cx + 5, cy + 5, c);
    }

    private static void drawGear(GuiGraphicsExtractor g, int cx, int cy, int c) {
        g.fill(cx - 1, cy - 5, cx + 1, cy - 3, c);
        g.fill(cx - 1, cy + 3, cx + 1, cy + 5, c);
        g.fill(cx - 5, cy - 1, cx - 3, cy + 1, c);
        g.fill(cx + 3, cy - 1, cx + 5, cy + 1, c);
        g.fill(cx - 3, cy - 3, cx + 3, cy + 3, c);
        g.fill(cx - 4, cy - 4, cx - 2, cy - 2, c);
        g.fill(cx + 2, cy - 4, cx + 4, cy - 2, c);
        g.fill(cx - 4, cy + 2, cx - 2, cy + 4, c);
        g.fill(cx + 2, cy + 2, cx + 4, cy + 4, c);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0x00000000);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0x88141820);
    }

    private static void drawPanoramaDropdown(GuiGraphicsExtractor g, int cx, int cy, int c) {
        int fx = cx - 8;
        int fy = cy - 4;
        g.fill(fx, fy, fx + 10, fy + 1, c);
        g.fill(fx, fy + 7, fx + 10, fy + 8, c);
        g.fill(fx, fy, fx + 1, fy + 8, c);
        g.fill(fx + 9, fy, fx + 10, fy + 8, c);
        g.fill(fx + 2, fy + 5, fx + 4, fy + 6, c);
        g.fill(fx + 3, fy + 4, fx + 5, fy + 5, c);
        g.fill(fx + 5, fy + 5, fx + 8, fy + 6, c);
        int dx = cx + 5;
        int dy = cy - 1;
        g.fill(dx - 2, dy, dx + 3, dy + 1, c);
        g.fill(dx - 1, dy + 1, dx + 2, dy + 2, c);
        g.fill(dx, dy + 2, dx + 1, dy + 3, c);
    }

    private static void drawMoreDots(GuiGraphicsExtractor g, int cx, int cy, int c) {
        g.fill(cx - 1, cy - 5, cx + 1, cy - 3, c);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, c);
        g.fill(cx - 1, cy + 3, cx + 1, cy + 5, c);
    }

    private static void drawCloseX(GuiGraphicsExtractor g, int cx, int cy, int c) {
        for (int i = -4; i <= 4; i++) {
            g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
            g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
        }
    }
}
