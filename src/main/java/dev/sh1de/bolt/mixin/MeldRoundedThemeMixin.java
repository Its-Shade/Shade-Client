package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.gui.MeldRoundedGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import pl.smpessentials.gui.Theme;

@Mixin(Theme.class)
public abstract class MeldRoundedThemeMixin {
    /** @author Meld @reason Style SMP Essentials panels across Default (vanilla grey), Dark (opaque charcoal), and Glass UI (Monochrome White charcoal glass). */
    @Overwrite
    public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fill, int border) {
        int mode = BOLTClient.uiTheme;
        if (mode == 0) {
            MeldRoundedGui.vanillaPanel(graphics, x, y, width, height, 0xFF585858, 0xFF929292, 0xFF323232);
            return;
        }
        if (mode == 1) {
            MeldRoundedGui.vanillaPanel(graphics, x, y, width, height, 0xFF18181B, 0xFF52525B, 0xFF0E0E11);
            return;
        }
        int translucentFill = (fill & 0x00FFFFFF) | 0x9E000000;
        int translucentBorder = ((border & 0x00FFFFFF) == 0xFFFFFF || (border & 0x00FFFFFF) == 0xF4F4F5)
                ? 0xCCF4F4F5
                : ((border & 0x00FFFFFF) | 0xA8000000);
        int radius = height <= 60 && width <= 300 ? 5 : 6;
        MeldRoundedGui.roundedHollowPanel(graphics, x, y, width, height, radius, translucentFill, translucentBorder);
    }

    /** @author Meld @reason High-contrast Monochrome White toggle switch (bright #F4F4F5 track with #18181B knob when ON). */
    @Overwrite
    public static void toggle(GuiGraphicsExtractor graphics, int x, int y, boolean on, boolean hovered) {
        int mode = BOLTClient.uiTheme;
        if (mode == 0) {
            int track = on ? (hovered ? 0xFF61A450 : 0xFF4F8740) : (hovered ? 0xFF545454 : 0xFF404040);
            graphics.fill(x, y + 1, x + 20, y + 9, track);
            graphics.fill(x + 1, y, x + 19, y + 10, track);
            int kx = on ? x + 11 : x + 1;
            graphics.fill(kx, y + 1, kx + 8, y + 9, 0xFFFFFFFF);
            return;
        }
        int track = on
                ? (hovered ? 0xFFFFFFFF : 0xFFF4F4F5)
                : (hovered ? 0xFF3F3F46 : 0xFF27272A);
        int knob = on ? 0xFF18181B : (hovered ? 0xFFD4D4D8 : 0xFFA1A1AA);
        MeldRoundedGui.roundedFill(graphics, x, y, 20, 10, 5, track);
        int kx = on ? x + 12 : x + 2;
        MeldRoundedGui.roundedFill(graphics, kx, y + 2, 6, 6, 3, knob);
    }
}
