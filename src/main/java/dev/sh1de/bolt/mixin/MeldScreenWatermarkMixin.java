package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.gui.MeldShadeWordmark;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the subtle monochrome "SHADE [Logo] CLIENT" wordmark watermark in the bottom-right corner
 * of open GUI screens, strictly excluded on GameMode Switcher.
 */
@Mixin(Screen.class)
abstract class MeldScreenWatermarkMixin {
    @Unique
    private static final float WATERMARK_SCALE = 0.85f;
    @Unique
    private static final int WATERMARK_MARGIN_X = 9;
    @Unique
    private static final int WATERMARK_MARGIN_Y = 7;
    @Unique
    private static final int WATERMARK_ALPHA = 0xAA;

    @Inject(
            method = "extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V"
            )
    )
    private void meld$drawCornerWatermark(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                          float delta, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        if (self instanceof GameModeSwitcherScreen) {
            return;
        }
        if (self.width < 120 || self.height < 50) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc != null ? mc.font : null;
        if (font == null) {
            return;
        }
        int wordmarkW = MeldShadeWordmark.width(font, WATERMARK_SCALE);
        int wordmarkH = MeldShadeWordmark.height(WATERMARK_SCALE);
        int x = self.width - wordmarkW - WATERMARK_MARGIN_X;
        int y = self.height - wordmarkH - WATERMARK_MARGIN_Y;
        MeldShadeWordmark.draw(graphics, font, x, y, WATERMARK_SCALE, WATERMARK_ALPHA);
    }
}
