package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import uwu.terex.client.config.PulseEngine;

@Mixin(PulseEngine.class)
public abstract class MeldGlowingTrimsMixin {
    @Inject(method = "apply(I)I", at = @At("HEAD"), cancellable = true)
    private static void meld$gateGlowingTrims(int packedLight, CallbackInfoReturnable<Integer> cir) {
        if (!BOLTClient.glowingTrimsEnabled) {
            cir.setReturnValue(packedLight);
        }
    }
}
