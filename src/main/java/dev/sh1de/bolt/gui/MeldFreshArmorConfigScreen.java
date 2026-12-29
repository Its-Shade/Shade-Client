package dev.sh1de.bolt.gui;

import com.fresharmorbar.client.config.FreshArmorBarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Meld-styled translucent configuration screen for Fresh Armor Bar. */
public final class MeldFreshArmorConfigScreen extends Screen {
    private final Screen parent;
    private int panelX, panelY, panelW, panelH;
    private int leftX, leftW;
    private int previewX, previewY, previewW, previewH;

    public MeldFreshArmorConfigScreen(Screen parent) {
        super(Component.literal("Fresh Armor Bar"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        FreshArmorBarConfig.load();
        this.panelW = Math.min(520, this.width - 24);
        this.panelH = Math.min(244, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        this.previewW = Math.max(120, Math.min(168, (this.panelW - 34) * 34 / 100));
        this.leftX = this.panelX + 12;
        this.leftW = this.panelW - 24 - this.previewW - 10;
        this.previewX = this.leftX + this.leftW + 10;
        this.previewY = this.panelY + 36;
        this.previewH = this.panelH - 46;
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
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 12, 0xA8141417, 0xAAF4F4F5);
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 7, panelW - 16, 22, 7, 0x8818181B, 0x6652525B);
        MeldRoundedGui.roundedFill(graphics, panelX + 16, panelY + 15, 6, 6, 3, 0xFFF4F4F5);
        graphics.text(this.font, "Fresh Armor Bar", panelX + 26, panelY + 14, 0xFFFFFFFF, false);
        String meta = FreshArmorBarConfig.damageEffectEnabled() ? "Feedback: ON" : "Feedback: OFF";
        graphics.text(this.font, meta, panelX + panelW - 16 - this.font.width(meta), panelY + 14, 0xFFB8C2D4, false);

        String[] labels = {
                "Damage Effects (Master)", "Generic Damage Flash",
                "Fire Damage Effect", "Blast Damage Effect",
                "Projectile Damage", "Fall Damage Effect",
                "Mending Shimmer", "Bar Animations"
        };
        boolean[] values = {
                FreshArmorBarConfig.damageEffectEnabled(),
                FreshArmorBarConfig.genericDamageEffectSelected(),
                FreshArmorBarConfig.fireDamageEffectSelected(),
                FreshArmorBarConfig.blastDamageEffectSelected(),
                FreshArmorBarConfig.projectileDamageEffectSelected(),
                FreshArmorBarConfig.fallDamageEffectSelected(),
                FreshArmorBarConfig.mendingEffectEnabled(),
                FreshArmorBarConfig.animationEffectEnabled()
        };

        int topY = panelY + 38;
        int colGap = 6;
        int cellW = (leftW - colGap) / 2;
        int cellH = 26;
        int rowGap = 6;
        for (int i = 0; i < labels.length; i++) {
            int cx = leftX + (i % 2) * (cellW + colGap);
            int cy = topY + (i / 2) * (cellH + rowGap);
            boolean disabledByMaster = (i >= 1 && i <= 5 && !values[0]);
            boolean hovered = inside(mouseX, mouseY, cx, cy, cellW, cellH);
            drawToggleCell(graphics, cx, cy, cellW, cellH, labels[i], values[i], disabledByMaster, hovered);
        }

        int footerY = panelY + panelH - 26;
        int btnW = (leftW - 6) / 2;
        drawActionButton(graphics, leftX, footerY, btnW, 18, "Enable All", mouseX, mouseY, false);
        drawActionButton(graphics, leftX + btnW + 6, footerY, btnW, 18, "Done", mouseX, mouseY, true);

        // Right live preview card
        drawPreview(graphics);
    }

    private void drawPreview(GuiGraphicsExtractor graphics) {
        MeldModulePreviews.drawLivePreviewFrame(graphics, this.font, previewX, previewY, previewW, previewH, "Bar Preview");
        int vx = previewX + 8;
        int vy = previewY + 27;
        int vw = previewW - 16;
        int vh = previewH - 35;
        MeldRoundedGui.roundedPanel(graphics, vx, vy, vw, vh, 6, 0xCC0D1016, 0x66495264);

        double t = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0;
        boolean anim = FreshArmorBarConfig.animationEffectEnabled();
        boolean dmg = FreshArmorBarConfig.damageEffectEnabled();
        boolean mend = FreshArmorBarConfig.mendingEffectEnabled();

        int iconSize = 10;
        int gap = 2;
        int count = 8;
        int rowW = count * (iconSize + gap) - gap;
        int startX = vx + (vw - rowW) / 2;
        int midY = vy + vh / 2 - 10;

        int flashColor = 0xFF3FD5E6;
        String status = "Steady";
        if (dmg && anim) {
            int phase = ((int) Math.floor(t * 0.9)) % 5;
            if (phase == 0 && FreshArmorBarConfig.fireDamageEffectSelected()) {
                flashColor = 0xFFFF8638;
                status = "Fire Hit";
            } else if (phase == 1 && FreshArmorBarConfig.blastDamageEffectSelected()) {
                flashColor = 0xFFFF4A4A;
                status = "Blast Hit";
            } else if (phase == 2 && FreshArmorBarConfig.projectileDamageEffectSelected()) {
                flashColor = 0xFFFFD85A;
                status = "Arrow Hit";
            } else if (phase == 3 && mend) {
                flashColor = 0xFF6EF57A;
                status = "Mending";
            } else if (phase == 4 && FreshArmorBarConfig.fallDamageEffectSelected()) {
                flashColor = 0xFFC5CDD8;
                status = "Fall Hit";
            }
        } else if (mend && anim) {
            flashColor = 0xFF6EF57A;
            status = "Mending";
        }

        for (int i = 0; i < count; i++) {
            int ix = startX + i * (iconSize + gap);
            int bounce = (anim && Math.sin(t * 6.0 - i * 0.5) > 0.72) ? -2 : 0;
            int col = (i < 6) ? flashColor : 0xFF3E4656;
            MeldRoundedGui.roundedPanel(graphics, ix, midY + bounce, iconSize, iconSize, 2, col, 0xFF1A202B);
        }
        graphics.centeredText(this.font, status, vx + vw / 2, vy + vh - 16, 0xFFDDE3EE);
    }

    private void drawToggleCell(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                String label, boolean on, boolean dimmed, boolean hovered) {
        int fill = dimmed ? 0x44141417 : (on ? (hovered ? 0xAA27272A : 0x881C1C20) : (hovered ? 0x88202024 : 0x66141417));
        int border = dimmed ? 0x443F3F46 : (on ? (hovered ? 0xFFF4F4F5 : 0xBBF4F4F5) : (hovered ? 0xAAA1A1AA : 0x5552525B));
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 5, fill, border);
        String clipped = this.font.plainSubstrByWidth(label, w - 34);
        graphics.text(this.font, clipped, x + 6, y + (h - 8) / 2,
                dimmed ? 0xFF6C7484 : (on ? 0xFFFFFFFF : 0xFFA1A1AA), false);
        int pillX = x + w - 26;
        int pillY = y + (h - 11) / 2;
        MeldRoundedGui.roundedFill(graphics, pillX, pillY, 20, 11, 5,
                dimmed ? 0xFF27272A : (on ? 0xFFF4F4F5 : 0xFF27272A));
        int knobX = on ? pillX + 10 : pillX + 2;
        MeldRoundedGui.roundedFill(graphics, knobX, pillY + 2, 7, 7, 3,
                dimmed ? 0xFF52525B : (on ? 0xFF18181B : 0xFFA1A1AA));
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
        double mouseX = event.x();
        double mouseY = event.y();

        int topY = panelY + 38;
        int colGap = 6;
        int cellW = (leftW - colGap) / 2;
        int cellH = 26;
        int rowGap = 6;
        for (int i = 0; i < 8; i++) {
            int cx = leftX + (i % 2) * (cellW + colGap);
            int cy = topY + (i / 2) * (cellH + rowGap);
            if (inside(mouseX, mouseY, cx, cy, cellW, cellH)) {
                toggleIndex(i);
                return true;
            }
        }

        int footerY = panelY + panelH - 26;
        int btnW = (leftW - 6) / 2;
        if (inside(mouseX, mouseY, leftX, footerY, btnW, 18)) {
            FreshArmorBarConfig.setDamageEffectsEnabled(true);
            FreshArmorBarConfig.setGenericDamageEffectEnabled(true);
            FreshArmorBarConfig.setFireDamageEffectEnabled(true);
            FreshArmorBarConfig.setBlastDamageEffectEnabled(true);
            FreshArmorBarConfig.setProjectileDamageEffectEnabled(true);
            FreshArmorBarConfig.setFallDamageEffectEnabled(true);
            FreshArmorBarConfig.setMendingEffectEnabled(true);
            FreshArmorBarConfig.setAnimationEffectEnabled(true);
            return true;
        }
        if (inside(mouseX, mouseY, leftX + btnW + 6, footerY, btnW, 18)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static void toggleIndex(int i) {
        switch (i) {
            case 0 -> FreshArmorBarConfig.setDamageEffectsEnabled(!FreshArmorBarConfig.damageEffectEnabled());
            case 1 -> FreshArmorBarConfig.setGenericDamageEffectEnabled(!FreshArmorBarConfig.genericDamageEffectSelected());
            case 2 -> FreshArmorBarConfig.setFireDamageEffectEnabled(!FreshArmorBarConfig.fireDamageEffectSelected());
            case 3 -> FreshArmorBarConfig.setBlastDamageEffectEnabled(!FreshArmorBarConfig.blastDamageEffectSelected());
            case 4 -> FreshArmorBarConfig.setProjectileDamageEffectEnabled(!FreshArmorBarConfig.projectileDamageEffectSelected());
            case 5 -> FreshArmorBarConfig.setFallDamageEffectEnabled(!FreshArmorBarConfig.fallDamageEffectSelected());
            case 6 -> FreshArmorBarConfig.setMendingEffectEnabled(!FreshArmorBarConfig.mendingEffectEnabled());
            case 7 -> FreshArmorBarConfig.setAnimationEffectEnabled(!FreshArmorBarConfig.animationEffectEnabled());
            default -> { }
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
