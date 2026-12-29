package dev.sh1de.bolt.client;

import dev.sh1de.bolt.gui.MeldRoundedGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import pl.smpessentials.gui.EditorScreen;
import pl.smpessentials.gui.ModulesScreen;

/**
 * Meld-native renderer supporting Dark (opaque charcoal) and Glass UI (translucent frosted AA rounded)
 * on vanilla buttons, sliders, and text boxes. Default (0) passes through to vanilla light grey sprites.
 */
public final class MeldGlassUi {
    // Monochrome White Glass UI (dark translucent charcoal + crisp #F4F4F5 outlines)
    private static final int BTN_FILL = 0x8818181B;
    private static final int BTN_FILL_HOVER = 0xAA27272A;
    private static final int BTN_FILL_DISABLED = 0x44121215;
    private static final int BORDER = 0x9971717A;
    private static final int BORDER_HOVER = 0xFFF4F4F5;
    private static final int BORDER_DISABLED = 0x663F3F46;

    private static final int SLIDER_TRACK = 0x77141417;
    private static final int SLIDER_TRACK_HOVER = 0x88202024;
    private static final int SLIDER_TRACK_DISABLED = 0x44121215;
    private static final int SLIDER_HANDLE = 0xCCE4E4E7;
    private static final int SLIDER_HANDLE_HOVER = 0xFFF4F4F5;
    private static final int SLIDER_HANDLE_DISABLED = 0x663F3F46;
    private static final int SLIDER_HANDLE_BORDER = 0xFFF4F4F5;
    private static final int SLIDER_HANDLE_BORDER_HOVER = 0xFFFFFFFF;
    private static final int SLIDER_HANDLE_BORDER_DISABLED = 0x8852525B;

    private static final int EDIT_FILL = 0x99141417;
    private static final int EDIT_FILL_HOVER = 0xAA1E1E22;
    private static final int EDIT_FILL_FOCUS = 0xCC18181B;
    private static final int EDIT_FILL_DISABLED = 0x44121215;
    private static final int EDIT_BORDER_HOVER = 0xFFD4D4D8;
    private static final int EDIT_BORDER_FOCUS = 0xFFF4F4F5;

    private static final int PANEL_RADIUS = 5;
    private static final int HANDLE_RADIUS = 3;

    private MeldGlassUi() {
    }

    public static boolean isEnabled() {
        return BOLTClient.uiTheme != 0 && !isExcludedScreen();
    }

    private static boolean isExcludedScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null) return false;
        Screen screen = mc.gui.screen();
        return screen instanceof ModulesScreen || screen instanceof EditorScreen;
    }

    public static void drawButton(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                  boolean active, boolean highlighted, int refColor) {
        if (BOLTClient.uiTheme == 1) {
            int fill = !active ? 0xFF1F2227 : (highlighted ? 0xFF3E444F : 0xFF2B2E34);
            int border = !active ? 0xFF3E424A : (highlighted ? 0xFFA2AABB : 0xFF585E6A);
            MeldRoundedGui.sharpHollowPanel(graphics, x, y, width, height, applyAlpha(fill, refColor), applyAlpha(border, refColor));
            return;
        }
        int fill = !active ? BTN_FILL_DISABLED : (highlighted ? BTN_FILL_HOVER : BTN_FILL);
        int border = !active ? BORDER_DISABLED : (highlighted ? BORDER_HOVER : BORDER);
        drawBox(graphics, x, y, width, height, applyAlpha(fill, refColor), applyAlpha(border, refColor), PANEL_RADIUS);
    }

    public static void drawSliderTrack(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                       boolean active, boolean highlighted, int refColor) {
        if (BOLTClient.uiTheme == 1) {
            int fill = !active ? 0xFF191B20 : (highlighted ? 0xFF272B32 : 0xFF202328);
            int border = !active ? 0xFF3A3E45 : (highlighted ? 0xFF9EA4B0 : 0xFF525864);
            MeldRoundedGui.sharpHollowPanel(graphics, x, y, width, height, applyAlpha(fill, refColor), applyAlpha(border, refColor));
            return;
        }
        int fill = !active ? SLIDER_TRACK_DISABLED : (highlighted ? SLIDER_TRACK_HOVER : SLIDER_TRACK);
        int border = !active ? BORDER_DISABLED : (highlighted ? BORDER_HOVER : BORDER);
        drawBox(graphics, x, y, width, height, applyAlpha(fill, refColor), applyAlpha(border, refColor), PANEL_RADIUS);
    }

    public static void drawSliderHandle(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                        boolean active, boolean highlighted, int refColor) {
        if (BOLTClient.uiTheme == 1) {
            int fill = !active ? 0xFF2E3239 : (highlighted ? 0xFF5E6674 : 0xFF474E5A);
            int border = !active ? 0xFF4A4F5A : (highlighted ? 0xFFFFFFFF : 0xFFAAB2C0);
            MeldRoundedGui.sharpHollowPanel(graphics, x, y, width, height, applyAlpha(fill, refColor), applyAlpha(border, refColor));
            return;
        }
        int fill = !active ? SLIDER_HANDLE_DISABLED : (highlighted ? SLIDER_HANDLE_HOVER : SLIDER_HANDLE);
        int border = !active ? SLIDER_HANDLE_BORDER_DISABLED : (highlighted ? SLIDER_HANDLE_BORDER_HOVER : SLIDER_HANDLE_BORDER);
        drawBox(graphics, x, y, width, height, applyAlpha(fill, refColor), applyAlpha(border, refColor), HANDLE_RADIUS);
    }

    public static void drawTextBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                   boolean active, boolean focused, boolean hovered) {
        if (BOLTClient.uiTheme == 1) {
            int fill = !active ? 0xFF17191D : (focused ? 0xFF21252C : (hovered ? 0xFF272B33 : 0xFF1C1F25));
            int border = !active ? 0xFF3A3E45 : (focused ? 0xFFD0D6E2 : (hovered ? 0xFF8890A0 : 0xFF525864));
            MeldRoundedGui.sharpHollowPanel(graphics, x, y, width, height, fill, border);
            return;
        }
        int fill = !active ? EDIT_FILL_DISABLED : (focused ? EDIT_FILL_FOCUS : (hovered ? EDIT_FILL_HOVER : EDIT_FILL));
        int border = !active ? BORDER_DISABLED : (focused ? EDIT_BORDER_FOCUS : (hovered ? EDIT_BORDER_HOVER : BORDER));
        drawBox(graphics, x, y, width, height, fill, border, PANEL_RADIUS);
    }

    private static void drawBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                int fill, int border, int maxRadius) {
        if (BOLTClient.glassUiRounded) {
            MeldRoundedGui.roundedHollowPanel(graphics, x, y, width, height, maxRadius, fill, border);
        } else {
            MeldRoundedGui.sharpHollowPanel(graphics, x, y, width, height, fill, border);
        }
    }

    private static int applyAlpha(int color, int refColor) {
        int refAlpha = (refColor >>> 24) & 0xFF;
        if (refAlpha >= 255) return color;
        if (refAlpha <= 0) return color & 0x00FFFFFF;
        int baseAlpha = (color >>> 24) & 0xFF;
        int scaled = (baseAlpha * refAlpha + 127) / 255;
        return (scaled << 24) | (color & 0x00FFFFFF);
    }
}
