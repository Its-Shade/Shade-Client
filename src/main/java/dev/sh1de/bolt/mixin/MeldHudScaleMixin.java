package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldMenuScale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Locks the in-game HUD render pass to hud_scale even when a menu behind it uses a different GUI scale. */
@Mixin(Hud.class)
abstract class MeldHudScaleMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
    private void meld$beginHudScale(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        MeldMenuScale.beginHudScale(graphics);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    private void meld$endHudScale(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        MeldMenuScale.endHudScale(graphics);
    }
}
