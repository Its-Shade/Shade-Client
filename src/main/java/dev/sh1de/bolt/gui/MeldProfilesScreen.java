package dev.sh1de.bolt.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Shade-styled translucent 1-click profile switcher screen with wrapped descriptions. */
public final class MeldProfilesScreen extends Screen {
    private final Screen parent;
    private int panelX, panelY, panelW, panelH;
    private String statusText = "";
    private long statusUntilNanos;

    public MeldProfilesScreen(Screen parent) {
        super(Component.literal("Shade Profiles"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.panelW = Math.min(500, this.width - 24);
        this.panelH = Math.min(242, this.height - 20);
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
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 12, 0xA8141417, 0xAAF4F4F5);
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 7, panelW - 16, 22, 7, 0x8818181B, 0x6652525B);
        MeldRoundedGui.roundedFill(graphics, panelX + 16, panelY + 15, 6, 6, 3, 0xFFF4F4F5);
        graphics.text(this.font, "Shade Profiles", panelX + 26, panelY + 14, 0xFFFFFFFF, false);
        if (!statusText.isEmpty() && System.nanoTime() < statusUntilNanos) {
            graphics.text(this.font, statusText, panelX + panelW - 16 - this.font.width(statusText),
                    panelY + 14, 0xFF7CE8A8, false);
        }

        int x = panelX + 12;
        int w = panelW - 24;
        int colGap = 8;
        int cardW = (w - colGap) / 2;
        int cardH = 66;
        int topY = panelY + 38;
        MeldProfiles.Preset[] presets = MeldProfiles.Preset.values();
        for (int i = 0; i < presets.length; i++) {
            int cx = x + (i % 2) * (cardW + colGap);
            int cy = topY + (i / 2) * (cardH + 8);
            boolean active = (MeldProfiles.activePreset == presets[i]);
            boolean hovered = inside(mouseX, mouseY, cx, cy, cardW, cardH);
            MeldRoundedGui.roundedPanel(graphics, cx, cy, cardW, cardH, 7,
                    active ? 0xBB27272A : (hovered ? 0xAA202024 : 0x77141417),
                    (active || hovered) ? 0xEEF4F4F5 : 0x6652525B);
            graphics.text(this.font, presets[i].title, cx + 10, cy + 8,
                    (active || hovered) ? 0xFFFFFFFF : 0xFFF4F4F5, false);
            List<FormattedCharSequence> lines = this.font.split(
                    Component.literal(presets[i].description), cardW - 20);
            int maxLines = Math.min(3, lines.size());
            for (int li = 0; li < maxLines; li++) {
                graphics.text(this.font, lines.get(li), cx + 10, cy + 21 + li * 10, 0xFFA1A1AA, false);
            }
            graphics.text(this.font, active ? "Active profile" : "Click to apply", cx + 10, cy + cardH - 12,
                    active ? 0xFFFFFFFF : (hovered ? 0xFFF4F4F5 : 0xFF71717A), false);
        }

        int customY = panelY + panelH - 28;
        boolean hasCustom = MeldProfiles.hasCustomProfile();
        int btnW = (w - 12) / 3;
        drawActionButton(graphics, x, customY, btnW, 20, "Save Custom", mouseX, mouseY, false, true);
        drawActionButton(graphics, x + btnW + 6, customY, btnW, 20, "Load Custom", mouseX, mouseY, false, hasCustom);
        drawActionButton(graphics, x + (btnW + 6) * 2, customY, btnW, 20, "Done", mouseX, mouseY, true, true);
    }

    private void drawActionButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                  String label, int mouseX, int mouseY, boolean primary, boolean enabled) {
        boolean hovered = enabled && inside(mouseX, mouseY, x, y, w, h);
        int fill = !enabled ? 0x44141417
                : (primary ? (hovered ? 0xFFFFFFFF : 0xFFF4F4F5) : (hovered ? 0x8827272A : 0x6618181B));
        int border = !enabled ? 0x443F3F46
                : (primary ? 0xFFFFFFFF : (hovered ? 0xEEF4F4F5 : 0x5552525B));
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 6, fill, border);
        graphics.centeredText(this.font, label, x + w / 2, y + 6,
                !enabled ? 0xFF52525B : (primary ? 0xFF18181B : (hovered ? 0xFFFFFFFF : 0xFFF4F4F5)));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int x = panelX + 12;
        int w = panelW - 24;
        int colGap = 8;
        int cardW = (w - colGap) / 2;
        int cardH = 66;
        int topY = panelY + 38;

        MeldProfiles.Preset[] presets = MeldProfiles.Preset.values();
        for (int i = 0; i < presets.length; i++) {
            int cx = x + (i % 2) * (cardW + colGap);
            int cy = topY + (i / 2) * (cardH + 8);
            if (inside(mx, my, cx, cy, cardW, cardH)) {
                int on = MeldProfiles.applyPreset(presets[i]);
                showStatus("Applied " + presets[i].title + " (" + on + " on)");
                return true;
            }
        }

        int customY = panelY + panelH - 28;
        int btnW = (w - 12) / 3;
        if (inside(mx, my, x, customY, btnW, 20)) {
            int on = MeldProfiles.saveCustom();
            showStatus(on >= 0 ? "Saved custom (" + on + " on)" : "Save failed");
            return true;
        }
        if (inside(mx, my, x + btnW + 6, customY, btnW, 20) && MeldProfiles.hasCustomProfile()) {
            int on = MeldProfiles.loadCustom();
            showStatus(on >= 0 ? "Loaded custom (" + on + " on)" : "Load failed");
            return true;
        }
        if (inside(mx, my, x + (btnW + 6) * 2, customY, btnW, 20)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void showStatus(String msg) {
        this.statusText = msg;
        this.statusUntilNanos = System.nanoTime() + 3_000_000_000L;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
