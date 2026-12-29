package dev.sh1de.bolt.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Styles all vanilla container, inventory, and Creative tab/scroller textures in Dark (opaque charcoal) and Glass UI (translucent frosted). */
@Mixin(GuiGraphicsExtractor.class)
abstract class MeldContainerThemeMixin {
    @Inject(
            method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void meld$tintContainerTexture(RenderPipeline pipeline, Identifier texture,
                                           int x, int y, float u, float v, int w, int h,
                                           int texW, int texH, CallbackInfo ci) {
        int mode = BOLTClient.uiTheme;
        if (mode == 0 || texture == null) return;
        String path = texture.getPath();
        if (!path.startsWith("textures/gui/container/")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || !(mc.gui.screen() instanceof AbstractContainerScreen<?>)) return;

        int tint = mode == 2 ? 0xC83A3A40 : 0xFF4A4A52;
        ((GuiGraphicsExtractor) (Object) this).blit(pipeline, texture, x, y, u, v, w, h, w, h, texW, texH, tint);
        ci.cancel();
    }

    @Inject(
            method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void meld$tintContainerSprite(RenderPipeline pipeline, Identifier sprite,
                                          int x, int y, int w, int h, CallbackInfo ci) {
        int mode = BOLTClient.uiTheme;
        if (mode == 0 || sprite == null) return;
        String path = sprite.getPath();
        if (!shouldTintSprite(path)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null || !(mc.gui.screen() instanceof AbstractContainerScreen<?>)) return;

        int tint = mode == 2 ? 0xCE424248 : 0xFF52525A;
        ((GuiGraphicsExtractor) (Object) this).blitSprite(pipeline, sprite, x, y, w, h, tint);
        ci.cancel();
    }

    private static boolean shouldTintSprite(String path) {
        return path.startsWith("container/creative_inventory/tab_")
                || path.startsWith("container/creative_inventory/scroller")
                || path.startsWith("container/slot")
                || path.contains("text_field")
                || path.startsWith("recipe_book/");
    }
}
