package dev.sh1de.bolt.gui;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import uwu.terex.client.config.GlowConfig;
import uwu.terex.client.config.PresetManager;
import uwu.terex.client.screens.StyleListScreen;

/** Meld-styled translucent configuration screen for Glowing Trims with live pulse preview. */
public final class MeldGlowConfigScreen extends Screen {
    private static final String[] MODES = {"pulse", "glow", "off"};
    private static final String[] WAVEFORMS = {"sin", "triangle", "sawtooth", "square", "half-sine", "exponential", "gaussian"};
    private static final String[] ASYMMETRIES = {"symmetric", "fast-rise", "slow-rise", "1:2", "2:1", "1:3", "3:1"};

    private final Screen parent;
    private int draggingSlider = -1;

    private int panelX, panelY, panelW, panelH;
    private int leftX, leftW;
    private int previewX, previewY, previewW, previewH;

    public MeldGlowConfigScreen(Screen parent) {
        super(Component.literal("Glowing Trims"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.panelW = Math.min(540, this.width - 24);
        this.panelH = Math.min(256, this.height - 20);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        this.previewW = Math.max(120, Math.min(176, (this.panelW - 34) * 35 / 100));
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
        GlowConfig config = GlowConfig.getInstance();
        GlowConfig.Preset style = config.style;
        if (style == null) {
            style = new GlowConfig.Preset();
            config.style = style;
        }

        // Main translucent rounded panel
        MeldRoundedGui.roundedPanel(graphics, panelX, panelY, panelW, panelH, 12, 0xA8141417, 0xAAF4F4F5);

        // Header bar
        MeldRoundedGui.roundedPanel(graphics, panelX + 8, panelY + 7, panelW - 16, 22, 7, 0x8818181B, 0x6652525B);
        MeldRoundedGui.roundedFill(graphics, panelX + 16, panelY + 15, 6, 6, 3, 0xFFF4F4F5);
        graphics.text(this.font, "Glowing Trims", panelX + 26, panelY + 14, 0xFFFFFFFF, false);
        String presetTag = config.activePreset == null || config.activePreset.isBlank() ? "Custom" : config.activePreset;
        String rightMeta = this.font.plainSubstrByWidth(presetTag, Math.max(40, panelW - 160));
        graphics.text(this.font, rightMeta, panelX + panelW - 16 - this.font.width(rightMeta), panelY + 14, 0xFFB8C2D4, false);

        // Mode pills (Pulse / Glow / Off)
        int modeY = panelY + 36;
        int modeGap = 5;
        int modeW = (leftW - modeGap * 2) / 3;
        for (int i = 0; i < MODES.length; i++) {
            int mx = leftX + i * (modeW + modeGap);
            boolean active = MODES[i].equalsIgnoreCase(config.mode);
            boolean hovered = inside(mouseX, mouseY, mx, modeY, modeW, 18);
            int fill = active ? 0xCC27272A : (hovered ? 0x88202024 : 0x66141417);
            int border = active ? 0xEEF4F4F5 : (hovered ? 0xAAA1A1AA : 0x5552525B);
            MeldRoundedGui.roundedPanel(graphics, mx, modeY, modeW, 18, 5, fill, border);
            String label = capitalize(MODES[i]);
            graphics.centeredText(this.font, label, mx + modeW / 2, modeY + 5, active ? 0xFFFFFFFF : 0xFFD4D4D8);
        }

        // Preset selector row (< Preset >)
        int presetY = modeY + 23;
        boolean prevHover = inside(mouseX, mouseY, leftX, presetY, 20, 18);
        boolean nextHover = inside(mouseX, mouseY, leftX + leftW - 20, presetY, 20, 18);
        MeldRoundedGui.roundedPanel(graphics, leftX, presetY, 20, 18, 5,
                prevHover ? 0x9927272A : 0x6618181B, prevHover ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(this.font, "<", leftX + 10, presetY + 5, prevHover ? 0xFFFFFFFF : 0xFFD4D4D8);

        MeldRoundedGui.roundedPanel(graphics, leftX + 24, presetY, leftW - 48, 18, 5, 0x66141417, 0x5552525B);
        String pLabel = this.font.plainSubstrByWidth("Preset: " + presetTag, Math.max(30, leftW - 58));
        graphics.centeredText(this.font, pLabel, leftX + leftW / 2, presetY + 5, 0xFFF4F4F5);

        MeldRoundedGui.roundedPanel(graphics, leftX + leftW - 20, presetY, 20, 18, 5,
                nextHover ? 0x9927272A : 0x6618181B, nextHover ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(this.font, ">", leftX + leftW - 10, presetY + 5, nextHover ? 0xFFFFFFFF : 0xFFD4D4D8);

        // Waveform & asymmetry cycle pills
        int cycleY = presetY + 23;
        int cycleW = (leftW - 5) / 2;
        boolean waveHover = inside(mouseX, mouseY, leftX, cycleY, cycleW, 18);
        MeldRoundedGui.roundedPanel(graphics, leftX, cycleY, cycleW, 18, 5,
                waveHover ? 0x8827272A : 0x6618181B, waveHover ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(this.font, "Wave: " + style.waveform, leftX + cycleW / 2, cycleY + 5, 0xFFF4F4F5);

        int asymX = leftX + cycleW + 5;
        boolean asymHover = inside(mouseX, mouseY, asymX, cycleY, cycleW, 18);
        MeldRoundedGui.roundedPanel(graphics, asymX, cycleY, cycleW, 18, 5,
                asymHover ? 0x8827272A : 0x6618181B, asymHover ? 0xEEF4F4F5 : 0x5552525B);
        graphics.centeredText(this.font, "Shape: " + style.asymmetry, asymX + cycleW / 2, cycleY + 5, 0xFFF4F4F5);

        // 8 direct sliders (2 columns x 4 rows)
        int sliderTop = cycleY + 24;
        int sliderRowH = 21;
        int sliderGapY = 4;
        int sliderW = (leftW - 6) / 2;
        for (int i = 0; i < 8; i++) {
            int sx = leftX + (i % 2) * (sliderW + 6);
            int sy = sliderTop + (i / 2) * (sliderRowH + sliderGapY);
            drawSlider(graphics, sx, sy, sliderW, sliderRowH, i, style, mouseX, mouseY);
        }

        // Footer action pills
        int footerY = panelY + panelH - 26;
        int footerGap = 6;
        int btnW = (leftW - footerGap * 2) / 3;
        drawActionButton(graphics, leftX, footerY, btnW, 18, "Reset", mouseX, mouseY, false);
        drawActionButton(graphics, leftX + btnW + footerGap, footerY, btnW, 18, "Presets...", mouseX, mouseY, false);
        drawActionButton(graphics, leftX + (btnW + footerGap) * 2, footerY, btnW, 18, "Done", mouseX, mouseY, true);

        // Right live preview card
        MeldModulePreviews.drawGlowingTrimsPreview(graphics, this.font, previewX, previewY, previewW, previewH, config);
    }

    private void drawSlider(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int index,
                            GlowConfig.Preset style, int mouseX, int mouseY) {
        boolean active = (draggingSlider == index);
        boolean hovered = active || inside(mouseX, mouseY, x, y, w, h);
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 5,
                hovered ? 0x88242428 : 0x66141417,
                active ? 0xFFF4F4F5 : (hovered ? 0xAAA1A1AA : 0x5552525B));

        double norm = sliderNorm(index, style);
        int trackX = x + 3;
        int trackW = w - 6;
        int fillW = Math.max(0, (int) Math.round(trackW * norm));
        if (fillW > 0) {
            MeldRoundedGui.roundedFill(graphics, trackX, y + h - 5, fillW, 3, 1, active ? 0xFFFFFFFF : 0xEEF4F4F5);
        }

        String label = sliderLabel(index, style);
        graphics.text(this.font, label, x + 5, y + 4, hovered ? 0xFFFFFFFF : 0xFFF4F4F5, false);
    }

    private void drawActionButton(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                                  String label, int mouseX, int mouseY, boolean primary) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        int fill = primary
                ? (hovered ? 0xFFFFFFFF : 0xFFF4F4F5)
                : (hovered ? 0x8827272A : 0x6618181B);
        int border = primary
                ? 0xFFFFFFFF
                : (hovered ? 0xEEF4F4F5 : 0x5552525B);
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 6, fill, border);
        graphics.centeredText(this.font, label, x + w / 2, y + 5,
                primary ? 0xFF18181B : (hovered ? 0xFFFFFFFF : 0xFFF4F4F5));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        GlowConfig config = GlowConfig.getInstance();
        GlowConfig.Preset style = config.style;
        if (style == null) return super.mouseClicked(event, doubleClick);

        int modeY = panelY + 36;
        int modeGap = 5;
        int modeW = (leftW - modeGap * 2) / 3;
        for (int i = 0; i < MODES.length; i++) {
            int mx = leftX + i * (modeW + modeGap);
            if (inside(mouseX, mouseY, mx, modeY, modeW, 18)) {
                config.mode = MODES[i];
                GlowConfig.save();
                return true;
            }
        }

        int presetY = modeY + 23;
        if (inside(mouseX, mouseY, leftX, presetY, 20, 18)) {
            cyclePreset(config, -1);
            return true;
        }
        if (inside(mouseX, mouseY, leftX + leftW - 20, presetY, 20, 18)) {
            cyclePreset(config, 1);
            return true;
        }

        int cycleY = presetY + 23;
        int cycleW = (leftW - 5) / 2;
        if (inside(mouseX, mouseY, leftX, cycleY, cycleW, 18)) {
            style.waveform = nextIn(WAVEFORMS, style.waveform);
            config.activePreset = "Custom";
            GlowConfig.save();
            return true;
        }
        if (inside(mouseX, mouseY, leftX + cycleW + 5, cycleY, cycleW, 18)) {
            style.asymmetry = nextIn(ASYMMETRIES, style.asymmetry);
            config.activePreset = "Custom";
            GlowConfig.save();
            return true;
        }

        int sliderTop = cycleY + 24;
        int sliderRowH = 21;
        int sliderGapY = 4;
        int sliderW = (leftW - 6) / 2;
        for (int i = 0; i < 8; i++) {
            int sx = leftX + (i % 2) * (sliderW + 6);
            int sy = sliderTop + (i / 2) * (sliderRowH + sliderGapY);
            if (inside(mouseX, mouseY, sx, sy, sliderW, sliderRowH)) {
                draggingSlider = i;
                applySlider(i, style, config, (mouseX - sx) / sliderW);
                return true;
            }
        }

        int footerY = panelY + panelH - 26;
        int footerGap = 6;
        int btnW = (leftW - footerGap * 2) / 3;
        if (inside(mouseX, mouseY, leftX, footerY, btnW, 18)) {
            GlowConfig.Preset reset = PresetManager.loadFactory(style);
            config.applyPreset(reset != null ? reset : new GlowConfig.Preset());
            GlowConfig.save();
            return true;
        }
        if (inside(mouseX, mouseY, leftX + btnW + footerGap, footerY, btnW, 18)) {
            Minecraft.getInstance().gui.setScreen(new StyleListScreen(this));
            return true;
        }
        if (inside(mouseX, mouseY, leftX + (btnW + footerGap) * 2, footerY, btnW, 18)) {
            this.onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingSlider >= 0) {
            GlowConfig config = GlowConfig.getInstance();
            int sliderW = (leftW - 6) / 2;
            int sx = leftX + (draggingSlider % 2) * (sliderW + 6);
            applySlider(draggingSlider, config.style, config, (event.x() - sx) / sliderW);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingSlider >= 0) {
            draggingSlider = -1;
            GlowConfig.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        GlowConfig.save();
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    private static void cyclePreset(GlowConfig config, int delta) {
        List<GlowConfig.Preset> presets = PresetManager.getPresets();
        if (presets == null || presets.isEmpty()) return;
        int current = 0;
        for (int i = 0; i < presets.size(); i++) {
            if (presets.get(i).name != null && presets.get(i).name.equalsIgnoreCase(config.activePreset)) {
                current = i;
                break;
            }
        }
        int next = Math.floorMod(current + delta, presets.size());
        config.applyPreset(presets.get(next));
        GlowConfig.save();
    }

    private static double sliderNorm(int index, GlowConfig.Preset s) {
        return switch (index) {
            case 0 -> Mth.clamp((s.period - 100.0) / 9900.0, 0.0, 1.0);
            case 1 -> Mth.clamp((s.curve - 1.0) / 4.0, 0.0, 1.0);
            case 2 -> Mth.clamp(s.minLight / 15.0, 0.0, 1.0);
            case 3 -> Mth.clamp(s.maxLight / 15.0, 0.0, 1.0);
            case 4 -> Mth.clamp(s.envLight, 0.0, 1.0);
            case 5 -> Mth.clamp(s.flashCount / 8.0, 0.0, 1.0);
            case 6 -> Mth.clamp(s.noise, 0.0, 1.0);
            case 7 -> Mth.clamp(s.dualAmp, 0.0, 1.0);
            default -> 0.0;
        };
    }

    private static String sliderLabel(int index, GlowConfig.Preset s) {
        return switch (index) {
            case 0 -> String.format(Locale.ROOT, "Period: %.1fs", s.period / 1000.0f);
            case 1 -> String.format(Locale.ROOT, "Curve: %.1f", s.curve);
            case 2 -> String.format(Locale.ROOT, "Min Light: %.0f", s.minLight);
            case 3 -> String.format(Locale.ROOT, "Max Light: %.0f", s.maxLight);
            case 4 -> String.format(Locale.ROOT, "Env Light: %d%%", Math.round(s.envLight * 100.0f));
            case 5 -> "Flashes: " + s.flashCount;
            case 6 -> String.format(Locale.ROOT, "Noise: %d%%", Math.round(s.noise * 100.0f));
            case 7 -> String.format(Locale.ROOT, "Dual Amp: %d%%", Math.round(s.dualAmp * 100.0f));
            default -> "";
        };
    }

    private static void applySlider(int index, GlowConfig.Preset s, GlowConfig config, double rawNorm) {
        double t = Mth.clamp(rawNorm, 0.0, 1.0);
        switch (index) {
            case 0 -> s.period = Math.round((100.0 + t * 9900.0) / 100.0) * 100.0f;
            case 1 -> s.curve = Math.round((1.0 + t * 4.0) * 10.0) / 10.0f;
            case 2 -> s.minLight = (float) Math.round(t * 15.0);
            case 3 -> s.maxLight = (float) Math.round(t * 15.0);
            case 4 -> s.envLight = Math.round(t * 20.0) / 20.0f;
            case 5 -> s.flashCount = (int) Math.round(t * 8.0);
            case 6 -> s.noise = Math.round(t * 20.0) / 20.0f;
            case 7 -> s.dualAmp = Math.round(t * 20.0) / 20.0f;
            default -> { }
        }
        s.clamp();
        config.activePreset = "Custom";
    }

    private static String nextIn(String[] values, String current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equalsIgnoreCase(current)) {
                return values[(i + 1) % values.length];
            }
        }
        return values[0];
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
