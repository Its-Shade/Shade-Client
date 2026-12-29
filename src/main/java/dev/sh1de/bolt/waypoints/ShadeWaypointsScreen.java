package dev.sh1de.bolt.waypoints;

import dev.sh1de.bolt.gui.MeldRoundedGui;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import pl.smpessentials.gui.Sounds;

/** Dark Glass Waypoints Manager list screen (toggle, TP, edit, delete, add). */
public final class ShadeWaypointsScreen extends Screen {
    private final Screen parent;
    private boolean showAllDims;
    private double scroll;
    private int panelX, panelY, panelW, panelH;

    public ShadeWaypointsScreen(Screen parent) {
        super(Component.literal("Shade Waypoints"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.panelW = Math.min(540, this.width - 24);
        this.panelH = Math.min(300, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
    }

    private List<ShadeWaypoint> filteredList() {
        String dim = ShadeWaypoints.currentDimension(Minecraft.getInstance());
        List<ShadeWaypoint> out = new ArrayList<>();
        for (ShadeWaypoint wp : ShadeWaypoints.all()) {
            if (showAllDims || dim.equals(wp.dimension)) {
                out.add(wp);
            }
        }
        return out;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) {
            this.extractPanorama(graphics, delta);
        }
        graphics.fill(0, 0, this.width, this.height, 0x6606090F);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 10, 0xCC141417, 0xAAF4F4F5);
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 7, panelW - 16, 22, 6, 0x8818181B, 0x5552525B);
        MeldRoundedGui.roundedFill(graphics, panelX + 16, panelY + 14, 7, 7, 3, 0xFFF4F4F5);
        graphics.text(this.font, "Shade Waypoints", panelX + 28, panelY + 14, 0xFFFFFFFF, false);

        int lx = panelX + 12;
        int innerW = panelW - 24;
        int topY = panelY + 36;

        boolean masterOn = ShadeWaypoints.isEnabled();
        drawBtn(graphics, lx, topY, 64, 18, masterOn ? "ON" : "OFF", inside(mouseX, mouseY, lx, topY, 64, 18), masterOn);
        drawBtn(graphics, lx + 70, topY, 60, 18, "+ NEW", inside(mouseX, mouseY, lx + 70, topY, 60, 18), true);
        String dimLabel = showAllDims ? "Dim: All" : "Dim: Current";
        drawBtn(graphics, lx + 136, topY, 84, 18, dimLabel, inside(mouseX, mouseY, lx + 136, topY, 84, 18), false);
        drawBtn(graphics, lx + innerW - 56, topY, 56, 18, "Done", inside(mouseX, mouseY, lx + innerW - 56, topY, 56, 18), false);

        int chkY = topY + 24;
        int chkH = 16;
        int chkGap = 6;
        int colW = (innerW - chkGap) / 2;
        String[] labels = {
                "Switch to Auto on Death", "Deathpoints",
                "Old Deathpoints", "Delete Reached Deathpoints"
        };
        boolean[] values = {
                ShadeWaypoints.switchToAutoOnDeath != null && ShadeWaypoints.switchToAutoOnDeath.value,
                ShadeWaypoints.autoDeath != null && ShadeWaypoints.autoDeath.value,
                ShadeWaypoints.oldDeathpoints != null && ShadeWaypoints.oldDeathpoints.value,
                ShadeWaypoints.deleteReachedDeathpoints != null && ShadeWaypoints.deleteReachedDeathpoints.value
        };
        for (int i = 0; i < 4; i++) {
            int tx = lx + (i % 2) * (colW + chkGap);
            int ty = chkY + (i / 2) * (chkH + 4);
            boolean hov = inside(mouseX, mouseY, tx, ty, colW, chkH);
            MeldRoundedGui.roundedPanel(graphics, tx, ty, colW, chkH, 4,
                    hov ? 0x8827272A : 0x66141417, values[i] ? 0xAAF4F4F5 : 0x4452525B);
            graphics.text(this.font, labels[i], tx + 6, ty + 4, values[i] ? 0xFFF4F4F5 : 0xFFA1A1AA, false);
            int boxX = tx + colW - 15;
            int boxY = ty + 3;
            MeldRoundedGui.roundedPanel(graphics, boxX, boxY, 10, 10, 2,
                    values[i] ? 0xFFF4F4F5 : 0x6627272A, values[i] ? 0xFFFFFFFF : 0xAA71717A);
            if (values[i]) {
                graphics.centeredText(this.font, "\u2713", boxX + 5, boxY + 1, 0xFF18181B);
            }
        }

        int listY = chkY + (chkH + 4) * 2 + 6;
        int listH = panelY + panelH - listY - 12;
        List<ShadeWaypoint> list = filteredList();
        if (list.isEmpty()) {
            graphics.centeredText(this.font, "No waypoints yet \u2014 click + Add Waypoint or press B in-game",
                    panelX + panelW / 2, listY + listH / 2 - 4, 0xFF9EA8BC);
            return;
        }

        int rowH = 30;
        int gap = 4;
        int totalH = list.size() * (rowH + gap) - gap;
        scroll = Mth.clamp(scroll, 0, Math.max(0, totalH - listH));

        graphics.enableScissor(lx, listY, lx + innerW, listY + listH);
        Minecraft mc = Minecraft.getInstance();
        for (int i = 0; i < list.size(); i++) {
            ShadeWaypoint wp = list.get(i);
            int ry = listY + i * (rowH + gap) - (int) scroll;
            if (ry + rowH < listY || ry > listY + listH) continue;

            MeldRoundedGui.roundedPanel(graphics, lx, ry, innerW, rowH, 6,
                    wp.enabled ? 0x881A2230 : 0x55141820,
                    wp.enabled ? 0x775E6E8A : 0x44454E5E);

            MeldRoundedGui.roundedPanel(graphics, lx + 6, ry + 6, 18, 18, 4,
                    wp.enabled ? wp.color : 0xFF3E4656, 0x88000000);
            graphics.centeredText(this.font, wp.symbol, lx + 15, ry + 11, 0xFFFFFFFF);

            String distStr = "";
            if (mc.player != null && ShadeWaypoints.currentDimension(mc).equals(wp.dimension)) {
                double d = Math.sqrt(mc.player.distanceToSqr(wp.x + 0.5, wp.y + 0.5, wp.z + 0.5));
                distStr = " \u00b7 " + Math.round(d) + "m";
            }
            graphics.text(this.font, wp.name, lx + 30, ry + 6, wp.enabled ? 0xFFFFFFFF : 0xFF8C96AA, false);
            String sub = wp.x + ", " + wp.y + ", " + wp.z + "  (" + ShadeWaypoint.shortDimension(wp.dimension) + ")" + distStr;
            graphics.text(this.font, sub, lx + 30, ry + 17, 0xFF9EA8BC, false);

            int by = ry + 6;
            int delX = lx + innerW - 24;
            int togX = delX - 22;
            int editX = togX - 22;
            int tpX = editX - 30;
            drawBtn(graphics, tpX, by, 26, 18, "TP", inside(mouseX, mouseY, tpX, by, 26, 18), false);
            drawBtn(graphics, editX, by, 18, 18, "\u270e", inside(mouseX, mouseY, editX, by, 18, 18), false);
            drawBtn(graphics, togX, by, 18, 18, wp.enabled ? "\u25a0" : "\u25a1",
                    inside(mouseX, mouseY, togX, by, 18, 18), wp.enabled);
            drawBtn(graphics, delX, by, 18, 18, "\u00d7", inside(mouseX, mouseY, delX, by, 18, 18), false);
        }
        graphics.disableScissor();
    }

    private void drawBtn(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hov, boolean accent) {
        int bg = accent ? (hov ? 0xFFFFFFFF : 0xFFF4F4F5) : (hov ? 0xAA27272A : 0x7718181B);
        int bd = accent ? 0xFFFFFFFF : (hov ? 0xEEF4F4F5 : 0x5552525B);
        int fg = accent ? 0xFF18181B : 0xFFF4F4F5;
        MeldRoundedGui.roundedPanel(g, x, y, w, h, 4, bg, bd);
        g.centeredText(this.font, label, x + w / 2, y + 5, fg);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int lx = panelX + 12;
        int innerW = panelW - 24;
        int topY = panelY + 36;

        if (inside(mx, my, lx, topY, 64, 18) && ShadeWaypoints.module != null) {
            ShadeWaypoints.module.enabled = !ShadeWaypoints.module.enabled;
            pl.smpessentials.Config.save();
            Sounds.toggle(ShadeWaypoints.module.enabled);
            return true;
        }
        if (inside(mx, my, lx + 70, topY, 60, 18)) {
            Sounds.click();
            Minecraft.getInstance().gui.setScreen(new ShadeWaypointEditScreen(this, null));
            return true;
        }
        if (inside(mx, my, lx + 136, topY, 84, 18)) {
            showAllDims = !showAllDims;
            scroll = 0;
            Sounds.click();
            return true;
        }
        if (inside(mx, my, lx + innerW - 56, topY, 56, 18)) {
            Sounds.click();
            onClose();
            return true;
        }

        int chkY = topY + 24;
        int chkH = 16;
        int chkGap = 6;
        int colW = (innerW - chkGap) / 2;
        for (int i = 0; i < 4; i++) {
            int tx = lx + (i % 2) * (colW + chkGap);
            int ty = chkY + (i / 2) * (chkH + 4);
            if (inside(mx, my, tx, ty, colW, chkH)) {
                pl.smpessentials.module.Setting.BoolSetting setting = switch (i) {
                    case 0 -> ShadeWaypoints.switchToAutoOnDeath;
                    case 1 -> ShadeWaypoints.autoDeath;
                    case 2 -> ShadeWaypoints.oldDeathpoints;
                    default -> ShadeWaypoints.deleteReachedDeathpoints;
                };
                if (setting != null) {
                    setting.value = !setting.value;
                    pl.smpessentials.Config.save();
                    Sounds.toggle(setting.value);
                }
                return true;
            }
        }

        int listY = chkY + (chkH + 4) * 2 + 6;
        int listH = panelY + panelH - listY - 12;
        if (!inside(mx, my, lx, listY, innerW, listH)) {
            return super.mouseClicked(event, doubleClick);
        }

        List<ShadeWaypoint> list = filteredList();
        int rowH = 30;
        int gap = 4;
        for (int i = 0; i < list.size(); i++) {
            ShadeWaypoint wp = list.get(i);
            int ry = listY + i * (rowH + gap) - (int) scroll;
            if (!inside(mx, my, lx, ry, innerW, rowH)) continue;

            int by = ry + 6;
            int delX = lx + innerW - 24;
            int togX = delX - 22;
            int editX = togX - 22;
            int tpX = editX - 30;

            if (inside(mx, my, togX, by, 18, 18)) {
                ShadeWaypoints.toggle(wp.id);
                Sounds.toggle(!wp.enabled);
                return true;
            }
            if (inside(mx, my, tpX, by, 26, 18)) {
                ShadeWaypoints.teleport(wp);
                Sounds.click();
                onClose();
                return true;
            }
            if (inside(mx, my, editX, by, 18, 18)) {
                Sounds.click();
                Minecraft.getInstance().gui.setScreen(new ShadeWaypointEditScreen(this, wp.copy()));
                return true;
            }
            if (inside(mx, my, delX, by, 18, 18)) {
                ShadeWaypoints.delete(wp.id);
                Sounds.click();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        this.scroll = Math.max(0, this.scroll - sy * 18.0);
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
