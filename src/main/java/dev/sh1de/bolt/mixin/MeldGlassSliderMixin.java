package dev.sh1de.bolt.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.sh1de.bolt.client.MeldGlassUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws Meld's translucent dark glass track and handle for vanilla sliders. */
@Mixin(AbstractSliderButton.class)
abstract class MeldGlassSliderMixin {
    @Redirect(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
                    ordinal = 0
            )
    )
    private void meld$glassSliderTrack(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
                                       Identifier sprite, int x, int y, int width, int height, int color) {
        if (MeldGlassUi.isEnabled()) {
            AbstractSliderButton self = (AbstractSliderButton) (Object) this;
            boolean highlighted = sprite.getPath().contains("highlighted");
            MeldGlassUi.drawSliderTrack(graphics, x, y, width, height, self.isActive(), highlighted, color);
            return;
        }
        graphics.blitSprite(pipeline, sprite, x, y, width, height, color);
    }

    @Redirect(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
                    ordinal = 1
            )
    )
    private void meld$glassSliderHandle(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
                                        Identifier sprite, int x, int y, int width, int height, int color) {
        if (MeldGlassUi.isEnabled()) {
            AbstractSliderButton self = (AbstractSliderButton) (Object) this;
            boolean highlighted = sprite.getPath().contains("highlighted");
            MeldGlassUi.drawSliderHandle(graphics, x, y, width, height, self.isActive(), highlighted, color);
            return;
        }
        graphics.blitSprite(pipeline, sprite, x, y, width, height, color);
    }
}
