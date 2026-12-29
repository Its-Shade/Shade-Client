package dev.sh1de.bolt.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.uku3lig.ukulib.config.impl.ModListScreen;
import net.uku3lig.ukulib.config.impl.UkulibConfig;

/** Meld-styled translucent configuration screen for UkuLib (hosted inside MasEffects v2). */
public final class MeldUkulibConfigScreen extends Screen {
    private final Screen parent;
    private EditBox headNameBox;
    private int panelX, panelY, panelW, panelH;

    public MeldUkulibConfigScreen(Screen parent) {
        super(Component.literal("UkuLib Config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.panelW = Math.min(390, this.width - 24);
        this.panelH = Math.min(186, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        UkulibConfig cfg = UkulibConfig.get();
        this.headNameBox = new EditBox(this.font, panelX + 126, panelY + 97, panelW - 140, 18, Component.literal("Head Name"));
        this.headNameBox.setMaxLength(16);
        this.headNameBox.setValue(cfg.getHeadName() == null ? "uku3lig" : cfg.getHeadName());
        this.headNameBox.setResponder(text -> {
            String trimmed = text.trim();
            if (!trimmed.isEmpty() && trimmed.toLowerCase(java.util.Locale.ROOT).matches("[a-z0-9_-]+")) {
                cfg.setHeadName(trimmed);
            }
        });
        this.addRenderableWidget(this.headNameBox);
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
        UkulibConfig cfg = UkulibConfig.get();
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 12, 0xA8141417, 0xAAF4F4F5);
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 7, panelW - 16, 22, 7, 0x8818181B, 0x6652525B);
        MeldRoundedGui.roundedFill(graphics, panelX + 16, panelY + 15, 6, 6, 3, 0xFFF4F4F5);
        graphics.text(this.font, "UkuLib Config", panelX + 26, panelY + 14, 0xFFFFFFFF, false);

        int x = panelX + 12;
        int w = panelW - 24;
        drawToggle(graphics, x, panelY + 38, w, 24, "Pause / Title Button", cfg.isButtonInOptions(),
                inside(mouseX, mouseY, x, panelY + 38, w, 24));
        drawToggle(graphics, x, panelY + 67, w, 24, "Mod Menu Integration", cfg.isModMenuIntegration(),
                inside(mouseX, mouseY, x, panelY + 67, w, 24));

        graphics.text(this.font, "Icon Head Name", x + 4, panelY + 102, 0xFFD0D6E2, false);

        int btnY = panelY + 125;
        drawActionButton(graphics, x, btnY, w, 18, "Open UkuLib Mod List...", mouseX, mouseY, false);

        int footerY = panelY + panelH - 26;
        int btnW = (w - 6) / 2;
        drawActionButton(graphics, x, footerY, btnW, 18, "Reset", mouseX, mouseY, false);
        drawActionButton(graphics, x + btnW + 6, footerY, btnW, 18, "Done", mouseX, mouseY, true);

        super.extractRenderState(graphics, mouseX, mouseY, delta);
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
        double mx = event.x();
        double my = event.y();
        int x = panelX + 12;
        int w = panelW - 24;
        UkulibConfig cfg = UkulibConfig.get();

        if (inside(mx, my, x, panelY + 38, w, 24)) {
            cfg.setButtonInOptions(!cfg.isButtonInOptions());
            save();
            return true;
        }
        if (inside(mx, my, x, panelY + 67, w, 24)) {
            cfg.setModMenuIntegration(!cfg.isModMenuIntegration());
            save();
            return true;
        }
        if (inside(mx, my, x, panelY + 125, w, 18)) {
            save();
            Minecraft.getInstance().gui.setScreen(new ModListScreen(this));
            return true;
        }
        int footerY = panelY + panelH - 26;
        int btnW = (w - 6) / 2;
        if (inside(mx, my, x, footerY, btnW, 18)) {
            cfg.setButtonInOptions(false);
            cfg.setModMenuIntegration(true);
            cfg.setHeadName("uku3lig");
            if (this.headNameBox != null) this.headNameBox.setValue("uku3lig");
            save();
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
        save();
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static void save() {
        UkulibConfig.getManager().saveConfig();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
