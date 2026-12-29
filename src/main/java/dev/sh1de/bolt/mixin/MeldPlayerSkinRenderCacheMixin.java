package dev.sh1de.bolt.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents player-head chat glyphs (and other PlayerSkinRenderCache consumers) from handing
 * a closed GpuTextureView to the renderer after a resource pack reload.
 */
@Mixin(PlayerSkinRenderCache.RenderInfo.class)
abstract class MeldPlayerSkinRenderCacheMixin {
    @Shadow
    private GpuTextureView textureView;

    @Inject(method = "textureView", at = @At("HEAD"))
    private void meld$refreshClosedTextureView(CallbackInfoReturnable<GpuTextureView> cir) {
        if (this.textureView != null
                && (this.textureView.isClosed() || this.textureView.texture().isClosed())) {
            this.textureView = null;
        }
    }
}
