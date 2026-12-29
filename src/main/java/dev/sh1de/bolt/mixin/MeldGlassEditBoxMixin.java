package dev.sh1de.bolt.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.sh1de.bolt.client.MeldGlassUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws Meld's translucent dark glass frame for vanilla EditBox text inputs. */
@Mixin(EditBox.class)
abstract class MeldGlassEditBoxMixin {
    @Redirect(
            method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
            )
    )
    private void meld$glassEditBoxFrame(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
                                        Identifier sprite, int x, int y, int width, int height) {
        if (MeldGlassUi.isEnabled()) {
            EditBox self = (EditBox) (Object) this;
            boolean hovered = self.isHovered() || sprite.getPath().contains("highlighted");
            MeldGlassUi.drawTextBox(graphics, x, y, width, height, self.isActive(), self.isFocused(), hovered);
            return;
        }
        graphics.blitSprite(pipeline, sprite, x, y, width, height);
    }
}
