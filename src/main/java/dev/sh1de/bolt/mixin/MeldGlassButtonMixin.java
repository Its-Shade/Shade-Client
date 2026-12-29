package dev.sh1de.bolt.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.sh1de.bolt.client.MeldGlassUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws Meld's translucent dark glass frame for vanilla buttons and SpriteIconButtons. */
@Mixin(AbstractButton.class)
abstract class MeldGlassButtonMixin {
    @Redirect(
            method = "extractDefaultSprite(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"
            )
    )
    private void meld$glassButtonSprite(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
                                        Identifier sprite, int x, int y, int width, int height, int color) {
        if (MeldGlassUi.isEnabled()) {
            AbstractButton self = (AbstractButton) (Object) this;
            boolean highlighted = sprite.getPath().contains("highlighted");
            MeldGlassUi.drawButton(graphics, x, y, width, height, self.isActive(), highlighted, color);
            return;
        }
        graphics.blitSprite(pipeline, sprite, x, y, width, height, color);
    }
}
