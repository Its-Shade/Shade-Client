package dev.sh1de.bolt.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import yalter.mousetweaks.Config;
import yalter.mousetweaks.Main;
import yalter.mousetweaks.ScrollItemScaling;
import yalter.mousetweaks.WheelScrollDirection;
import yalter.mousetweaks.WheelSearchOrder;

/** Meld-styled translucent configuration screen for Mouse Tweaks. */
public final class MeldMouseTweaksConfigScreen extends Screen {
    private final Screen parent;
    private int panelX, panelY, panelW, panelH;

    public MeldMouseTweaksConfigScreen(Screen parent) {
        super(Component.literal("Mouse Tweaks"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.panelW = Math.min(430, this.width - 24);
        this.panelH = Math.min(238, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) {
            this.extractPanorama(graphics, delta);
        }
        graphics.fill(0, 0, this.width, this.height, 0x55080A0F);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        Config cfg = Main.config;
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 12, 0xA8141417, 0xAAF4F4F5);
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 7, panelW - 16, 22, 7, 0x8818181B, 0x6652525B);
        MeldRoundedGui.roundedFill(graphics, panelX + 16, panelY + 15, 6, 6, 3, 0xFFF4F4F5);
        graphics.text(this.font, "Mouse Tweaks", panelX + 26, panelY + 14, 0xFFFFFFFF, false);
        if (cfg == null) {
            graphics.centeredText(this.font, "Mouse Tweaks config unavailable",
                    panelX + panelW / 2, panelY + panelH / 2 - 4, 0xFFFF8888);
            return;
        }

        int x = panelX + 12;
        int w = panelW - 24;
        int colW = (w - 6) / 2;
        int rowY = panelY + 38;
        int h = 24;

        drawToggle(graphics, x, rowY, colW, h, "RMB Drag Tweak", cfg.rmbTweak, inside(mouseX, mouseY, x, rowY, colW, h));
        drawToggle(graphics, x + colW + 6, rowY, colW, h, "LMB With Item", cfg.lmbTweakWithItem,
                inside(mouseX, mouseY, x + colW + 6, rowY, colW, h));

        rowY += h + 5;
        drawToggle(graphics, x, rowY, colW, h, "LMB Without Item", cfg.lmbTweakWithoutItem,
                inside(mouseX, mouseY, x, rowY, colW, h));
        drawToggle(graphics, x + colW + 6, rowY, colW, h, "Wheel Tweak", cfg.wheelTweak,
                inside(mouseX, mouseY, x + colW + 6, rowY, colW, h));

        rowY += h + 7;
        drawCycle(graphics, x, rowY, w, 21, "Wheel Search Order: " + searchOrderLabel(cfg.wheelSearchOrder),
                inside(mouseX, mouseY, x, rowY, w, 21));
        rowY += 26;
        drawCycle(graphics, x, rowY, w, 21, "Wheel Scroll Direction: " + scrollDirLabel(cfg.wheelScrollDirection),
                inside(mouseX, mouseY, x, rowY, w, 21));
        rowY += 26;
        drawCycle(graphics, x, rowY, w, 21, "Scroll Item Scaling: " + scalingLabel(cfg.scrollItemScaling),
                inside(mouseX, mouseY, x, rowY, w, 21));

        int footerY = panelY + panelH - 26;
        int btnW = (w - 6) / 2;
        drawActionButton(graphics, x, footerY, btnW, 18, "Reset", mouseX, mouseY, false);
        drawActionButton(graphics, x + btnW + 6, footerY, btnW, 18, "Done", mouseX, mouseY, true);
    }

    private void drawToggle(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                            String label, boolean on, boolean hovered) {
        int fill = on ? (hovered ? 0xAA27272A : 0x881C1C20) : (hovered ? 0x88202024 : 0x66141417);
        int border = on ? (hovered ? 0xFFF4F4F5 : 0xBBF4F4F5) : (hovered ? 0xAAA1A1AA : 0x5552525B);
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 5, fill, border);
        graphics.text(this.font, label, x + 6, y + (h - 8) / 2, on ? 0xFFFFFFFF : 0xFFA1A1AA, false);
        int pillX = x + w - 26;
        int pillY = y + (h - 11) / 2;
        MeldRoundedGui.roundedFill(graphics, pillX, pillY, 20, 11, 5, on ? 0xFFF4F4F5 : 0xFF27272A);
        MeldRoundedGui.roundedFill(graphics, on ? pillX + 10 : pillX + 2, pillY + 2, 7, 7, 3,
                on ? 0xFF18181B : 0xFFA1A1AA);
    }

    private void drawCycle(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                           String label, boolean hovered) {
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 5,
                hovered ? 0x8827272A : 0x6618181B,
                hovered ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(this.font, label, x + w / 2, y + (h - 8) / 2, hovered ? 0xFFFFFFFF : 0xFFF4F4F5);
    }

    private void drawActionButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                  String label, int mouseX, int mouseY, boolean primary) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        int fill = primary ? (hovered ? 0xFFFFFFFF : 0xFFF4F4F5) : (hovered ? 0x8827272A : 0x6618181B);
        int border = primary ? 0xFFFFFFFF : (hovered ? 0xEEF4F4F5 : 0x5552525B);
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 6, fill, border);
        graphics.centeredText(this.font, label, x + w / 2, y + 5,
                primary ? 0xFF18181B : (hovered ? 0xFFFFFFFF : 0xFFF4F4F5));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Config cfg = Main.config;
        if (cfg == null) return super.mouseClicked(event, doubleClick);
        double mx = event.x();
        double my = event.y();

        int x = panelX + 12;
        int w = panelW - 24;
        int colW = (w - 6) / 2;
        int rowY = panelY + 38;
        int h = 24;

        if (inside(mx, my, x, rowY, colW, h)) { cfg.rmbTweak = !cfg.rmbTweak; cfg.save(); return true; }
        if (inside(mx, my, x + colW + 6, rowY, colW, h)) { cfg.lmbTweakWithItem = !cfg.lmbTweakWithItem; cfg.save(); return true; }
        rowY += h + 5;
        if (inside(mx, my, x, rowY, colW, h)) { cfg.lmbTweakWithoutItem = !cfg.lmbTweakWithoutItem; cfg.save(); return true; }
        if (inside(mx, my, x + colW + 6, rowY, colW, h)) { cfg.wheelTweak = !cfg.wheelTweak; cfg.save(); return true; }

        rowY += h + 7;
        if (inside(mx, my, x, rowY, w, 21)) {
            cfg.wheelSearchOrder = (cfg.wheelSearchOrder == WheelSearchOrder.FIRST_TO_LAST)
                    ? WheelSearchOrder.LAST_TO_FIRST : WheelSearchOrder.FIRST_TO_LAST;
            cfg.save();
            return true;
        }
        rowY += 26;
        if (inside(mx, my, x, rowY, w, 21)) {
            WheelScrollDirection[] dirs = WheelScrollDirection.values();
            cfg.wheelScrollDirection = dirs[(cfg.wheelScrollDirection.ordinal() + 1) % dirs.length];
            cfg.save();
            return true;
        }
        rowY += 26;
        if (inside(mx, my, x, rowY, w, 21)) {
            cfg.scrollItemScaling = (cfg.scrollItemScaling == ScrollItemScaling.PROPORTIONAL)
                    ? ScrollItemScaling.ALWAYS_ONE : ScrollItemScaling.PROPORTIONAL;
            cfg.save();
            return true;
        }

        int footerY = panelY + panelH - 26;
        int btnW = (w - 6) / 2;
        if (inside(mx, my, x, footerY, btnW, 18)) {
            cfg.rmbTweak = true;
            cfg.lmbTweakWithItem = true;
            cfg.lmbTweakWithoutItem = true;
            cfg.wheelTweak = true;
            cfg.wheelSearchOrder = WheelSearchOrder.LAST_TO_FIRST;
            cfg.wheelScrollDirection = WheelScrollDirection.NORMAL;
            cfg.scrollItemScaling = ScrollItemScaling.PROPORTIONAL;
            cfg.save();
            return true;
        }
        if (inside(mx, my, x + btnW + 6, footerY, btnW, 18)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        if (Main.config != null) Main.config.save();
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static String searchOrderLabel(WheelSearchOrder o) {
        return o == WheelSearchOrder.FIRST_TO_LAST ? "First to Last" : "Last to First";
    }

    private static String scrollDirLabel(WheelScrollDirection d) {
        if (d == null) return "Normal";
        return switch (d) {
            case NORMAL -> "Normal";
            case INVERTED -> "Inverted";
            case INVENTORY_POSITION_AWARE -> "Position Aware";
            case INVENTORY_POSITION_AWARE_INVERTED -> "Position Aware (Inv)";
        };
    }

    private static String scalingLabel(ScrollItemScaling s) {
        return s == ScrollItemScaling.ALWAYS_ONE ? "Always 1" : "Proportional";
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
