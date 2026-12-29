package dev.sh1de.bolt.waypoints;

import dev.sh1de.bolt.gui.MeldRoundedGui;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import pl.smpessentials.gui.Sounds;

/**
 * Dark Glass Add / Edit Waypoint modal matching Image 3 & 4:
 * - Name + Dimension dropdown button + X / Y / Z row
 * - Expandable > COLOR / v COLOR accordion with full 2D HSV picker + rainbow hue bar + #RRGGBB hex box
 * - CANCEL / OKAY footer buttons + top-right X close
 */
public final class ShadeWaypointEditScreen extends Screen {
    private static final String[] DIMS = {
            "minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"
    };

    private final Screen parent;
    private final ShadeWaypoint editing;

    private EditBox nameBox, xBox, yBox, zBox, hexBox;
    private int dimIndex;
    private boolean wpEnabled = true;

    private boolean colorExpanded;
    private float hue;        // 0..1
    private float saturation; // 0..1
    private float brightness; // 0..1
    private int draggingPicker; // 0=none, 1=SV square, 2=hue bar
    private boolean updatingHex;

    private int panelX, panelY, panelW, panelH;
    private int colorToggleX, colorToggleY, colorToggleW;
    private int swatchX, swatchY, swatchSize;
    private int svX, svY, svW, svH;
    private int hueX, hueY, hueW, hueH;

    public ShadeWaypointEditScreen(Screen parent, ShadeWaypoint existing) {
        super(Component.literal(existing == null ? "Add Waypoint" : "Edit Waypoint"));
        this.parent = parent;
        this.editing = existing;
        int startColor;
        if (existing != null) {
            startColor = existing.color;
            this.wpEnabled = existing.enabled;
            this.dimIndex = dimToIndex(existing.dimension);
        } else {
            startColor = ShadeWaypoint.COLOR_PRESETS[
                    (int) (Math.abs(System.nanoTime()) % ShadeWaypoint.COLOR_PRESETS.length)];
            this.dimIndex = dimToIndex(ShadeWaypoints.currentDimension(Minecraft.getInstance()));
        }
        loadRgbIntoHsv(startColor);
    }

    @Override
    protected void init() {
        rebuildLayout();
        int lx = panelX + 14;
        int innerW = panelW - 28;
        int dimW = 86;

        Minecraft mc = Minecraft.getInstance();
        int px = mc.player != null ? (int) Math.floor(mc.player.getX()) : 0;
        int py = mc.player != null ? (int) Math.floor(mc.player.getY()) : 64;
        int pz = mc.player != null ? (int) Math.floor(mc.player.getZ()) : 0;

        String prevName = nameBox != null ? nameBox.getValue() : (editing != null ? editing.name : "");
        String prevX = xBox != null ? xBox.getValue() : Integer.toString(editing != null ? editing.x : px);
        String prevY = yBox != null ? yBox.getValue() : Integer.toString(editing != null ? editing.y : py);
        String prevZ = zBox != null ? zBox.getValue() : Integer.toString(editing != null ? editing.z : pz);

        this.clearWidgets();

        nameBox = new EditBox(this.font, lx, panelY + 38, innerW - dimW - 6, 18, Component.literal("Name"));
        nameBox.setMaxLength(32);
        nameBox.setValue(prevName);
        nameBox.setHint(Component.literal("Waypoint name..."));
        nameBox.setFocused(true);

        int cw = (innerW - 12) / 3;
        xBox = new EditBox(this.font, lx, panelY + 64, cw, 18, Component.literal("X"));
        yBox = new EditBox(this.font, lx + cw + 6, panelY + 64, cw, 18, Component.literal("Y"));
        zBox = new EditBox(this.font, lx + (cw + 6) * 2, panelY + 64, cw, 18, Component.literal("Z"));
        xBox.setValue(prevX);
        yBox.setValue(prevY);
        zBox.setValue(prevZ);

        hexBox = new EditBox(this.font, swatchX, hueY + hueH + 8, 86, 18, Component.literal("Hex"));
        hexBox.setMaxLength(7);
        hexBox.setValue(toHex(currentColor()));
        hexBox.visible = colorExpanded;
        hexBox.setResponder(val -> {
            if (updatingHex) return;
            Integer parsed = parseHex(val);
            if (parsed != null) {
                loadRgbIntoHsv(parsed);
            }
        });

        this.addRenderableWidget(nameBox);
        this.addRenderableWidget(xBox);
        this.addRenderableWidget(yBox);
        this.addRenderableWidget(zBox);
        this.addRenderableWidget(hexBox);
    }

    private void rebuildLayout() {
        this.panelW = Math.min(310, this.width - 24);
        this.panelH = colorExpanded ? 236 : 148;
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        int lx = panelX + 14;
        this.colorToggleX = lx;
        this.colorToggleY = panelY + 90;
        this.colorToggleW = 90;

        this.swatchX = lx + 4;
        this.swatchY = colorToggleY + 30;
        this.swatchSize = 44;

        this.svX = swatchX + swatchSize + 8;
        this.svY = swatchY;
        this.svW = 94;
        this.svH = 44;

        this.hueX = swatchX;
        this.hueY = swatchY + swatchSize + 6;
        this.hueW = swatchSize + 8 + svW;
        this.hueH = 8;

        if (nameBox != null) {
            int innerW = panelW - 28;
            int dimW = 86;
            nameBox.setPosition(lx, panelY + 38);
            nameBox.setWidth(innerW - dimW - 6);
            int cw = (innerW - 12) / 3;
            xBox.setPosition(lx, panelY + 64);
            yBox.setPosition(lx + cw + 6, panelY + 64);
            zBox.setPosition(lx + (cw + 6) * 2, panelY + 64);
        }
        if (hexBox != null) {
            hexBox.setPosition(swatchX, hueY + hueH + 8);
            hexBox.visible = colorExpanded;
        }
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
        int col = currentColor();
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 10, 0xD9161A22, 0xBB7A8499);

        graphics.text(this.font, editing == null ? "Add Waypoint" : "Edit Waypoint",
                panelX + 14, panelY + 12, 0xFFFFFFFF, false);
        int closeX = panelX + panelW - 26;
        int closeY = panelY + 8;
        boolean closeHov = inside(mouseX, mouseY, closeX, closeY, 16, 16);
        MeldRoundedGui.roundedPanel(graphics, closeX, closeY, 16, 16, 3,
                closeHov ? 0xAAD94343 : 0x55222834, closeHov ? 0xEEFF6B6B : 0x886A7385);
        graphics.centeredText(this.font, "\u00d7", closeX + 8, closeY + 4, 0xFFFFFFFF);
        graphics.fill(panelX + 14, panelY + 28, panelX + panelW - 14, panelY + 29, 0x668A94A8);

        int lx = panelX + 14;
        int innerW = panelW - 28;
        int dimW = 86;
        int dimX = lx + innerW - dimW;
        boolean dimHov = inside(mouseX, mouseY, dimX, panelY + 38, dimW, 18);
        MeldRoundedGui.roundedPanel(graphics, dimX, panelY + 38, dimW, 18, 4,
                dimHov ? 0xAA303848 : 0x771E2430, dimHov ? 0xAA8894AA : 0x776A7385);
        graphics.text(this.font, ShadeWaypoint.shortDimension(DIMS[dimIndex]), dimX + 6, panelY + 43, 0xFFFFFFFF, false);
        graphics.text(this.font, "\u25be", dimX + dimW - 11, panelY + 43, 0xFFD0D6E2, false);

        boolean cHov = inside(mouseX, mouseY, colorToggleX, colorToggleY, colorToggleW, 14);
        String arrow = colorExpanded ? "\u25be COLOR" : "\u25b8 COLOR";
        graphics.text(this.font, arrow, colorToggleX, colorToggleY + 3, cHov ? 0xFFFFFFFF : 0xFFDCE2EE, false);
        MeldRoundedGui.roundedPanel(graphics, colorToggleX + 60, colorToggleY + 1, 14, 12, 3, col, 0xAAFFFFFF);

        if (colorExpanded) {
            graphics.text(this.font, "COLOR PICKER", swatchX, colorToggleY + 19, 0xFFD0D6E2, false);

            MeldRoundedGui.roundedPanel(graphics, swatchX, swatchY, swatchSize, swatchSize, 2, col, 0xFFFFFFFF);

            drawSvSquare(graphics);

            drawHueBar(graphics);
        }

        int btnW = 72;
        int fy = panelY + panelH - 28;
        int cx = panelX + panelW / 2 - btnW - 4;
        int ox = panelX + panelW / 2 + 4;
        drawBtn(graphics, cx, fy, btnW, 18, "CANCEL", inside(mouseX, mouseY, cx, fy, btnW, 18), false);
        drawBtn(graphics, ox, fy, btnW, 18, "OKAY", inside(mouseX, mouseY, ox, fy, btnW, 18), true);

        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void drawSvSquare(GuiGraphicsExtractor g) {
        int step = 2;
        for (int py = 0; py < svH; py += step) {
            float v = 1.0f - (py / (float) Math.max(1, svH - 1));
            for (int px = 0; px < svW; px += step) {
                float s = px / (float) Math.max(1, svW - 1);
                g.fill(svX + px, svY + py,
                        Math.min(svX + svW, svX + px + step),
                        Math.min(svY + svH, svY + py + step),
                        hsvToArgb(hue, s, v));
            }
        }
        drawBorder(g, svX - 1, svY - 1, svW + 2, svH + 2, 0xAAFFFFFF);
        int cx = svX + Math.round(saturation * (svW - 1));
        int cy = svY + Math.round((1.0f - brightness) * (svH - 1));
        drawBorder(g, cx - 2, cy - 2, 5, 5, 0xFFFFFFFF);
    }

    private void drawHueBar(GuiGraphicsExtractor g) {
        for (int px = 0; px < hueW; px++) {
            float h = px / (float) Math.max(1, hueW - 1);
            g.fill(hueX + px, hueY, hueX + px + 1, hueY + hueH, hsvToArgb(h, 1.0f, 1.0f));
        }
        drawBorder(g, hueX - 1, hueY - 1, hueW + 2, hueH + 2, 0x88FFFFFF);
        int hx = hueX + Math.round(hue * (hueW - 1));
        drawBorder(g, hx - 2, hueY - 1, 5, hueH + 2, 0xFFFFFFFF);
    }

    private void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawBtn(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hov, boolean accent) {
        int bg = accent ? (hov ? 0xFFFFFFFF : 0xFFF4F4F5) : (hov ? 0xAA27272A : 0x7718181B);
        int bd = accent ? 0xFFFFFFFF : (hov ? 0xEEF4F4F5 : 0x7752525B);
        int fg = accent ? 0xFF18181B : 0xFFF4F4F5;
        MeldRoundedGui.roundedPanel(g, x, y, w, h, 3, bg, bd);
        g.centeredText(this.font, label, x + w / 2, y + 5, fg);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();

        if (inside(mx, my, panelX + panelW - 26, panelY + 8, 16, 16)) {
            Sounds.click();
            onClose();
            return true;
        }

        int lx = panelX + 14;
        int innerW = panelW - 28;
        int dimW = 86;
        if (inside(mx, my, lx + innerW - dimW, panelY + 38, dimW, 18)) {
            dimIndex = (dimIndex + 1) % DIMS.length;
            Sounds.click();
            return true;
        }

        if (inside(mx, my, colorToggleX, colorToggleY, colorToggleW, 14)) {
            colorExpanded = !colorExpanded;
            rebuildLayout();
            Sounds.click();
            return true;
        }

        if (colorExpanded) {
            if (inside(mx, my, svX, svY, svW, svH)) {
                draggingPicker = 1;
                updateSv(mx, my);
                return true;
            }
            if (inside(mx, my, hueX, hueY - 2, hueW, hueH + 4)) {
                draggingPicker = 2;
                updateHue(mx);
                return true;
            }
        }

        int btnW = 72;
        int fy = panelY + panelH - 28;
        int cx = panelX + panelW / 2 - btnW - 4;
        int ox = panelX + panelW / 2 + 4;
        if (inside(mx, my, cx, fy, btnW, 18)) {
            Sounds.click();
            onClose();
            return true;
        }
        if (inside(mx, my, ox, fy, btnW, 18)) {
            saveAndClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingPicker == 1) {
            updateSv(event.x(), event.y());
            return true;
        }
        if (draggingPicker == 2) {
            updateHue(event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingPicker != 0) {
            draggingPicker = 0;
            return true;
        }
        return super.mouseReleased(event);
    }

    private void updateSv(double mx, double my) {
        saturation = Mth.clamp((float) ((mx - svX) / Math.max(1, svW - 1)), 0.0f, 1.0f);
        brightness = Mth.clamp(1.0f - (float) ((my - svY) / Math.max(1, svH - 1)), 0.0f, 1.0f);
        syncHexFromHsv();
    }

    private void updateHue(double mx) {
        hue = Mth.clamp((float) ((mx - hueX) / Math.max(1, hueW - 1)), 0.0f, 1.0f);
        syncHexFromHsv();
    }

    private void syncHexFromHsv() {
        if (hexBox == null) return;
        updatingHex = true;
        hexBox.setValue(toHex(currentColor()));
        updatingHex = false;
    }

    private int currentColor() {
        return hsvToArgb(hue, saturation, brightness);
    }

    private void loadRgbIntoHsv(int argb) {
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        brightness = max;
        saturation = max <= 0.0001f ? 0.0f : d / max;
        if (d <= 0.0001f) {
            hue = 0.0f;
        } else if (max == r) {
            hue = ((g - b) / d + (g < b ? 6.0f : 0.0f)) / 6.0f;
        } else if (max == g) {
            hue = ((b - r) / d + 2.0f) / 6.0f;
        } else {
            hue = ((r - g) / d + 4.0f) / 6.0f;
        }
    }

    private static int hsvToArgb(float h, float s, float v) {
        float r = v, g = v, b = v;
        if (s > 0.0001f) {
            float hh = (h - (float) Math.floor(h)) * 6.0f;
            int sector = (int) Math.floor(hh);
            float f = hh - sector;
            float p = v * (1.0f - s);
            float q = v * (1.0f - s * f);
            float t = v * (1.0f - s * (1.0f - f));
            switch (sector) {
                case 0 -> { r = v; g = t; b = p; }
                case 1 -> { r = q; g = v; b = p; }
                case 2 -> { r = p; g = v; b = t; }
                case 3 -> { r = p; g = q; b = v; }
                case 4 -> { r = t; g = p; b = v; }
                default -> { r = v; g = p; b = q; }
            }
        }
        int ri = Mth.clamp(Math.round(r * 255.0f), 0, 255);
        int gi = Mth.clamp(Math.round(g * 255.0f), 0, 255);
        int bi = Mth.clamp(Math.round(b * 255.0f), 0, 255);
        return 0xFF000000 | (ri << 16) | (gi << 8) | bi;
    }

    private static String toHex(int argb) {
        return String.format(Locale.ROOT, "#%06X", argb & 0x00FFFFFF);
    }

    private static Integer parseHex(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() != 6) return null;
        try {
            return 0xFF000000 | Integer.parseInt(s, 16);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private void saveAndClose() {
        String name = ShadeWaypoint.sanitizeName(nameBox.getValue());
        String sym = ShadeWaypoint.sanitizeSymbol("", name);
        int col = currentColor();
        int x = parseInt(xBox.getValue(), 0);
        int y = parseInt(yBox.getValue(), 64);
        int z = parseInt(zBox.getValue(), 0);
        if (editing != null) {
            editing.name = name;
            editing.symbol = sym;
            editing.x = x;
            editing.y = y;
            editing.z = z;
            editing.color = col;
            editing.dimension = DIMS[dimIndex];
            editing.enabled = wpEnabled;
            ShadeWaypoints.addOrUpdate(editing);
        } else {
            ShadeWaypoints.addOrUpdate(new ShadeWaypoint(name, sym, x, y, z, col, DIMS[dimIndex], wpEnabled));
        }
        Sounds.toggle(true);
        onClose();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static int dimToIndex(String dim) {
        for (int i = 0; i < DIMS.length; i++) {
            if (DIMS[i].equals(dim)) return i;
        }
        return 0;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
