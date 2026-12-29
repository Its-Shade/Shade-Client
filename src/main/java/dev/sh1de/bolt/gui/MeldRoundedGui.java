package dev.sh1de.bolt.gui;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Silky bilinear-filtered SDF 9-slice renderer supporting Default (vanilla grey), Dark (opaque charcoal), and Glass UI (translucent frosted). */
public final class MeldRoundedGui {
    private static final Identifier TEX_FILL = Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/glass/rounded_fill.png");
    private static final Identifier TEX_BORDER = Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/glass/rounded_border.png");
    private static final Identifier TEX_HANDLE_FILL = Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/glass/handle_fill.png");
    private static final Identifier TEX_HANDLE_BORDER = Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/glass/handle_border.png");

    private MeldRoundedGui() {
    }

    public static void roundedFill(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) return;
        int mode = BOLTClient.uiTheme;
        if (mode == 0) {
            graphics.fill(x, y, x + width, y + height, 0xFF484848);
            return;
        }
        if (mode == 1 || radius <= 0) {
            graphics.fill(x, y, x + width, y + height, (color & 0x00FFFFFF) | 0xFF000000);
            return;
        }
        boolean small = radius <= 3 || width < 14 || height < 14;
        int texSize = small ? 64 : 128;
        int srcCorner = small ? 12 : 24;
        int dstCorner = Math.min(small ? 3 : Math.min(6, radius), Math.min(width / 2, height / 2));
        drawNineSlice(graphics, small ? TEX_HANDLE_FILL : TEX_FILL, x, y, width, height, dstCorner, srcCorner, texSize, color);
    }

    public static void roundedPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                    int radius, int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) return;
        int mode = BOLTClient.uiTheme;
        if (mode == 0) {
            vanillaPanel(graphics, x, y, width, height, 0xFF6A6A6A, 0xFF9B9B9B, 0xFF363636);
            return;
        }
        if (mode == 1) {
            sharpHollowPanel(graphics, x, y, width, height,
                    (fillColor & 0x00FFFFFF) | 0xFF000000,
                    (borderColor & 0x00FFFFFF) | 0xFF000000);
            return;
        }
        roundedHollowPanel(graphics, x, y, width, height, radius, fillColor, borderColor);
    }

    /** Draws a silky bilinear-filtered 9-slice rounded translucent fill with a crisp hollow border (Glass UI) or sharp fallback. */
    public static void roundedHollowPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                          int radius, int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) return;
        if (BOLTClient.uiTheme != 2 || radius <= 0) {
            sharpHollowPanel(graphics, x, y, width, height, fillColor, borderColor);
            return;
        }
        boolean small = radius <= 3 || width < 14 || height < 14;
        int texSize = small ? 64 : 128;
        int srcCorner = small ? 12 : 24;
        int dstCorner = Math.min(small ? 3 : Math.min(6, radius), Math.min(width / 2, height / 2));
        if (dstCorner <= 0) {
            sharpHollowPanel(graphics, x, y, width, height, fillColor, borderColor);
            return;
        }
        drawNineSlice(graphics, small ? TEX_HANDLE_FILL : TEX_FILL, x, y, width, height, dstCorner, srcCorner, texSize, fillColor);
        drawNineSlice(graphics, small ? TEX_HANDLE_BORDER : TEX_BORDER, x, y, width, height, dstCorner, srcCorner, texSize, borderColor);
    }

    /** Draws a sharp 1px hollow border with a non-overlapping interior fill. */
    public static void sharpHollowPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                        int fillColor, int borderColor) {
        if (width <= 0 || height <= 0) return;
        graphics.fill(x, y, x + width, y + 1, borderColor);
        if (height > 1) {
            graphics.fill(x, y + height - 1, x + width, y + height, borderColor);
        }
        if (height > 2) {
            graphics.fill(x, y + 1, x + 1, y + height - 1, borderColor);
            if (width > 1) {
                graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, borderColor);
            }
            if (width > 2) {
                graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fillColor);
            }
        }
    }

    /** Draws a classic opaque Minecraft beveled container panel (Default vanilla grey or opaque Dark). */
    public static void vanillaPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                    int fillColor, int topLeftBevel, int bottomRightBevel) {
        if (width <= 0 || height <= 0) return;
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        if (width <= 2 || height <= 2) return;
        int ix = x + 1, iy = y + 1, iw = width - 2, ih = height - 2;
        graphics.fill(ix, iy, ix + iw, iy + 1, topLeftBevel);
        graphics.fill(ix, iy, ix + 1, iy + ih, topLeftBevel);
        graphics.fill(ix, iy + ih - 1, ix + iw, iy + ih, bottomRightBevel);
        graphics.fill(ix + iw - 1, iy, ix + iw, iy + ih, bottomRightBevel);
        if (iw > 2 && ih > 2) {
            graphics.fill(ix + 1, iy + 1, ix + iw - 1, iy + ih - 1, fillColor);
        }
    }

    private static void drawNineSlice(GuiGraphicsExtractor g, Identifier tex, int x, int y, int w, int h,
                                      int c, int srcC, int texSize, int color) {
        if ((color >>> 24) == 0) return;
        int midW = w - c * 2;
        int midH = h - c * 2;
        int srcMid = texSize - srcC * 2;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0.0f, 0.0f, c, c, srcC, srcC, texSize, texSize, color);
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x + w - c, y, (float) (texSize - srcC), 0.0f, c, c, srcC, srcC, texSize, texSize, color);
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y + h - c, 0.0f, (float) (texSize - srcC), c, c, srcC, srcC, texSize, texSize, color);
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x + w - c, y + h - c, (float) (texSize - srcC), (float) (texSize - srcC), c, c, srcC, srcC, texSize, texSize, color);
        if (midW > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x + c, y, (float) srcC, 0.0f, midW, c, srcMid, srcC, texSize, texSize, color);
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x + c, y + h - c, (float) srcC, (float) (texSize - srcC), midW, c, srcMid, srcC, texSize, texSize, color);
        }
        if (midH > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y + c, 0.0f, (float) srcC, c, midH, srcC, srcMid, texSize, texSize, color);
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x + w - c, y + c, (float) (texSize - srcC), (float) srcC, c, midH, srcC, srcMid, texSize, texSize, color);
        }
        if (midW > 0 && midH > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, tex, x + c, y + c, (float) srcC, (float) srcC, midW, midH, srcMid, srcMid, texSize, texSize, color);
        }
    }
}
