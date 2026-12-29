package dev.sh1de.bolt.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sh1de.bolt.mixin.MeldMouseHandlerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import pl.smpessentials.gui.ModulesScreen;

/**
 * Centered Right-Shift quick overlay floating directly over the blurred background:
 * "SHADE [Logo] CLIENT" wordmark, "MOD MENU" button (with initial cursor spawn),
 * and 5 evenly spaced square icon-only action buttons underneath.
 */
public final class MeldQuickMenuScreen extends Screen {
    private static final float WORDMARK_SCALE = 1.65f;
    private static final int SQUARE_BTN_SIZE = 36;
    private static final int SQUARE_GAP = 5;
    private static final int MOD_BTN_W = 5 * SQUARE_BTN_SIZE + 4 * SQUARE_GAP; // 200px
    private static final int MOD_BTN_H = 25;
    private static final int HEADER_GAP = 12;
    private static final int ROW_GAP = 6;

    private static final String[] ACTION_TOOLTIPS = {
            "Friends",
            "Skin Changer",
            "Cosmetics",
            "Emotes",
            "Addons"
    };

    private int wordmarkY;
    private int modBtnX, modBtnY;
    private final int[] btnX = new int[ACTION_TOOLTIPS.length];
    private final int[] btnY = new int[ACTION_TOOLTIPS.length];

    private int warpedW = -1;
    private int warpedH = -1;
    private long openedAtNanos;
    private String statusText = "";
    private long statusUntilNanos;

    public MeldQuickMenuScreen() {
        super(Component.literal("Shade Menu"));
    }

    @Override
    public void added() {
        super.added();
        this.openedAtNanos = System.nanoTime();
        this.warpedW = -1;
        this.warpedH = -1;
    }

    @Override
    protected void init() {
        super.init();
        int wordmarkH = MeldShadeWordmark.height(WORDMARK_SCALE);
        int totalH = wordmarkH + HEADER_GAP + MOD_BTN_H + ROW_GAP + SQUARE_BTN_SIZE;
        int centerX = this.width / 2;

        this.wordmarkY = Math.max(12, (this.height - totalH) / 2);
        this.modBtnX = centerX - MOD_BTN_W / 2;
        this.modBtnY = this.wordmarkY + wordmarkH + HEADER_GAP;

        int rowY = this.modBtnY + MOD_BTN_H + ROW_GAP;
        for (int i = 0; i < ACTION_TOOLTIPS.length; i++) {
            this.btnX[i] = this.modBtnX + i * (SQUARE_BTN_SIZE + SQUARE_GAP);
            this.btnY[i] = rowY;
        }

        if (this.warpedW != this.width || this.warpedH != this.height) {
            this.warpedW = this.width;
            this.warpedH = this.height;
            warpCursorToModMenu();
        }
    }

    private void warpCursorToModMenu() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.getWindow() == null || this.width <= 0 || this.height <= 0) {
            return;
        }
        double targetGuiX = this.modBtnX + MOD_BTN_W / 2.0;
        double targetGuiY = this.modBtnY + MOD_BTN_H / 2.0;
        double rawX = targetGuiX * mc.getWindow().getScreenWidth() / (double) this.width;
        double rawY = targetGuiY * mc.getWindow().getScreenHeight() / (double) this.height;
        ((MeldMouseHandlerAccessor) mc.mouseHandler).meld$setXpos(rawX);
        ((MeldMouseHandlerAccessor) mc.mouseHandler).meld$setYpos(rawY);
        InputConstants.releaseMouse(mc.getWindow(), rawX, rawY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.extractBlurredBackground(graphics);
        }
        graphics.fill(0, 0, this.width, this.height, 0x4C08080A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int centerX = this.width / 2;

        MeldShadeWordmark.drawCentered(graphics, this.font, centerX, this.wordmarkY, WORDMARK_SCALE, 0xFF);

        boolean modHover = inside(mouseX, mouseY, this.modBtnX, this.modBtnY, MOD_BTN_W, MOD_BTN_H);
        MeldRoundedGui.roundedPanel(graphics, this.modBtnX, this.modBtnY, MOD_BTN_W, MOD_BTN_H, 6,
                modHover ? 0xBA24242B : 0x90141418,
                modHover ? 0xFFF4F4F5 : 0x88F4F4F5);
        graphics.centeredText(this.font, "MOD MENU",
                this.modBtnX + MOD_BTN_W / 2, this.modBtnY + (MOD_BTN_H - 8) / 2,
                modHover ? 0xFFFFFFFF : 0xFFE4E4E7);

        for (int i = 0; i < ACTION_TOOLTIPS.length; i++) {
            int bx = this.btnX[i];
            int by = this.btnY[i];
            boolean hov = inside(mouseX, mouseY, bx, by, SQUARE_BTN_SIZE, SQUARE_BTN_SIZE);
            MeldRoundedGui.roundedPanel(graphics, bx, by, SQUARE_BTN_SIZE, SQUARE_BTN_SIZE, 6,
                    hov ? 0xBA24242B : 0x90141418,
                    hov ? 0xFFF4F4F5 : 0x6671717A);

            int iconColor = hov ? 0xFFFFFFFF : 0xFFE4E4E7;
            drawActionIcon(graphics, i, bx + SQUARE_BTN_SIZE / 2, by + SQUARE_BTN_SIZE / 2, iconColor);

            if (hov) {
                graphics.setTooltipForNextFrame(this.font, Component.literal(ACTION_TOOLTIPS[i]), mouseX, mouseY);
            }
        }

        if (!this.statusText.isEmpty() && System.nanoTime() < this.statusUntilNanos) {
            int statusY = this.btnY[0] + SQUARE_BTN_SIZE + 10;
            graphics.centeredText(this.font, this.statusText, centerX, statusY, 0xFFD4D4D8);
        }
    }

    private static void drawActionIcon(GuiGraphicsExtractor graphics, int index, int cx, int cy, int color) {
        int ox = cx - 8;
        int oy = cy - 8;
        switch (index) {
            case 0 -> drawFriendsIcon(graphics, ox, oy, color);
            case 1 -> drawSkinChangerIcon(graphics, ox, oy, color);
            case 2 -> graphics.blit(RenderPipelines.GUI_TEXTURED, MeldShadeWordmark.SHADE_LOGO,
                    cx - 7, cy - 7, 0.0f, 0.0f, 14, 14, 14, 14, color);
            case 3 -> drawEmotesIcon(graphics, ox, oy, color);
            case 4 -> drawAddonsIcon(graphics, ox, oy, color);
            default -> {
            }
        }
    }

    private static void drawFriendsIcon(GuiGraphicsExtractor g, int ox, int oy, int c) {
        g.fill(ox + 5, oy + 2, ox + 9, oy + 6, c);
        g.fill(ox + 4, oy + 7, ox + 10, oy + 12, c);
        g.fill(ox + 4, oy + 12, ox + 6, oy + 15, c);
        g.fill(ox + 8, oy + 12, ox + 10, oy + 15, c);
        g.fill(ox + 2, oy + 7, ox + 4, oy + 12, c);
        g.fill(ox + 10, oy + 7, ox + 12, oy + 9, c);
        g.fill(ox + 12, oy + 4, ox + 14, oy + 8, c);
        g.fill(ox + 14, oy + 2, ox + 15, oy + 4, c);
        g.fill(ox + 11, oy + 2, ox + 12, oy + 4, c);
    }

    private static void drawSkinChangerIcon(GuiGraphicsExtractor g, int ox, int oy, int c) {
        g.fill(ox + 1, oy + 4, ox + 4, oy + 9, c);
        g.fill(ox + 12, oy + 4, ox + 15, oy + 9, c);
        g.fill(ox + 3, oy + 2, ox + 6, oy + 5, c);
        g.fill(ox + 10, oy + 2, ox + 13, oy + 5, c);
        g.fill(ox + 6, oy + 4, ox + 10, oy + 5, c);
        g.fill(ox + 4, oy + 5, ox + 12, oy + 14, c);
    }

    private static void drawEmotesIcon(GuiGraphicsExtractor g, int ox, int oy, int c) {
        g.fill(ox + 6, oy + 1, ox + 10, oy + 5, c);
        g.fill(ox + 7, oy + 5, ox + 9, oy + 10, c);
        g.fill(ox + 4, oy + 4, ox + 7, oy + 6, c);
        g.fill(ox + 2, oy + 2, ox + 4, oy + 5, c);
        g.fill(ox + 9, oy + 6, ox + 12, oy + 8, c);
        g.fill(ox + 12, oy + 7, ox + 14, oy + 9, c);
        g.fill(ox + 5, oy + 10, ox + 7, oy + 13, c);
        g.fill(ox + 3, oy + 13, ox + 5, oy + 15, c);
        g.fill(ox + 9, oy + 10, ox + 11, oy + 12, c);
        g.fill(ox + 11, oy + 11, ox + 13, oy + 14, c);
    }

    private static void drawAddonsIcon(GuiGraphicsExtractor g, int ox, int oy, int c) {
        g.fill(ox + 2, oy + 5, ox + 8, oy + 6, c);
        g.fill(ox + 2, oy + 5, ox + 3, oy + 14, c);
        g.fill(ox + 2, oy + 13, ox + 11, oy + 14, c);
        g.fill(ox + 10, oy + 9, ox + 11, oy + 14, c);
        g.fill(ox + 5, oy + 8, ox + 8, oy + 11, c);
        g.fill(ox + 9, oy + 3, ox + 15, oy + 5, c);
        g.fill(ox + 11, oy + 1, ox + 13, oy + 7, c);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int mx = (int) event.x();
            int my = (int) event.y();
            if (inside(mx, my, this.modBtnX, this.modBtnY, MOD_BTN_W, MOD_BTN_H)) {
                if (this.minecraft != null && this.minecraft.gui != null) {
                    this.minecraft.gui.setScreen(new ModulesScreen(null, null));
                }
                return true;
            }
            for (int i = 0; i < ACTION_TOOLTIPS.length; i++) {
                if (inside(mx, my, this.btnX[i], this.btnY[i], SQUARE_BTN_SIZE, SQUARE_BTN_SIZE)) {
                    this.statusText = ACTION_TOOLTIPS[i] + " — Coming soon";
                    this.statusUntilNanos = System.nanoTime() + 2_500_000_000L;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int input = event.input();
        if (input == InputConstants.KEY_ESCAPE
                || (input == InputConstants.KEY_RSHIFT && System.nanoTime() - this.openedAtNanos > 180_000_000L)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null && this.minecraft.gui != null) {
            this.minecraft.gui.setScreen(null);
        }
    }
}
