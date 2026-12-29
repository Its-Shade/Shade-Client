package dev.sh1de.bolt.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Renders the horizontal "SHADE [Logo] CLIENT" monochrome wordmark:
 * bold solid white SHADE on the left, the Shade emblem centered,
 * and hollow outlined white CLIENT lettering on the right.
 */
public final class MeldShadeWordmark {
    public static final Identifier SHADE_LOGO =
            Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/title/shade_logo.png");

    private static final Component SHADE_TEXT =
            Component.literal("SHADE").withStyle(Style.EMPTY.withBold(true));
    private static final String CLIENT_TEXT = "CLIENT";

    private static final int LOGO_BASE = 12;
    private static final int GAP_BASE = 5;
    private static final int BASE_HEIGHT = 12;
    private static final float OUTLINE_ORTHO = 0.50f;
    private static final float OUTLINE_DIAG = 0.36f;

    private MeldShadeWordmark() {
    }

    public static int width(Font font, float scale) {
        int baseW = font.width(SHADE_TEXT) + GAP_BASE + LOGO_BASE + GAP_BASE + font.width(CLIENT_TEXT);
        return Math.round(baseW * scale);
    }

    public static int height(float scale) {
        return Math.round(BASE_HEIGHT * scale);
    }

    public static void drawCentered(GuiGraphicsExtractor graphics, Font font, int centerX, int topY,
                                    float scale, int alpha) {
        int w = width(font, scale);
        draw(graphics, font, centerX - w / 2, topY, scale, alpha);
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, int x, int y,
                            float scale, int alpha) {
        int clampedAlpha = Math.max(0, Math.min(255, alpha));
        int solidWhite = (clampedAlpha << 24) | 0x00FFFFFF;
        int outlineWhite = (clampedAlpha << 24) | 0x00F4F4F5;
        int hollowAlpha = Math.min(238, Math.max(150, clampedAlpha));
        int hollowFill = (hollowAlpha << 24) | 0x00121216;

        int shadeW = font.width(SHADE_TEXT);
        int logoX = shadeW + GAP_BASE;
        int clientX = logoX + LOGO_BASE + GAP_BASE;
        int textY = 2;

        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);

        graphics.text(font, SHADE_TEXT, 0, textY, solidWhite, false);

        graphics.blit(RenderPipelines.GUI_TEXTURED, SHADE_LOGO,
                logoX, 0, 0.0f, 0.0f, LOGO_BASE, LOGO_BASE, LOGO_BASE, LOGO_BASE, outlineWhite);

        drawOutlinedText(graphics, font, clientX, textY, OUTLINE_ORTHO, 0.0f, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, -OUTLINE_ORTHO, 0.0f, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, 0.0f, OUTLINE_ORTHO, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, 0.0f, -OUTLINE_ORTHO, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, OUTLINE_DIAG, OUTLINE_DIAG, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, -OUTLINE_DIAG, OUTLINE_DIAG, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, OUTLINE_DIAG, -OUTLINE_DIAG, outlineWhite);
        drawOutlinedText(graphics, font, clientX, textY, -OUTLINE_DIAG, -OUTLINE_DIAG, outlineWhite);
        graphics.text(font, CLIENT_TEXT, clientX, textY, hollowFill, false);

        graphics.pose().popMatrix();
    }

    private static void drawOutlinedText(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                         float dx, float dy, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(dx, dy);
        graphics.text(font, CLIENT_TEXT, x, y, color, false);
        graphics.pose().popMatrix();
    }
}
