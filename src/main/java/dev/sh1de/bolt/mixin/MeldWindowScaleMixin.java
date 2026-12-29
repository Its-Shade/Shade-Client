package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.sh1de.bolt.client.MeldMenuScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reports the locked HUD scaled dimensions/factor strictly during Hud.extractRenderState so every HUD element stays fixed in place. */
@Mixin(Window.class)
abstract class MeldWindowScaleMixin {
    @Inject(method = "getGuiScaledWidth()I", at = @At("HEAD"), cancellable = true)
    private void meld$hudScaledWidth(CallbackInfoReturnable<Integer> cir) {
        if (MeldMenuScale.hudScaleActive) {
            cir.setReturnValue(MeldMenuScale.hudOverrideW);
        }
    }

    @Inject(method = "getGuiScaledHeight()I", at = @At("HEAD"), cancellable = true)
    private void meld$hudScaledHeight(CallbackInfoReturnable<Integer> cir) {
        if (MeldMenuScale.hudScaleActive) {
            cir.setReturnValue(MeldMenuScale.hudOverrideH);
        }
    }

    @Inject(method = "getGuiScale()I", at = @At("HEAD"), cancellable = true)
    private void meld$hudScaleFactor(CallbackInfoReturnable<Integer> cir) {
        if (MeldMenuScale.hudScaleActive) {
            cir.setReturnValue(MeldMenuScale.hudOverridePx);
        }
    }
}
