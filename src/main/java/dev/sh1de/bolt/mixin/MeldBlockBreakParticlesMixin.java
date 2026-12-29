package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suppresses block break / mining particles when Block Break Particles is turned OFF inside Block Particles. */
@Mixin(ClientLevel.class)
public abstract class MeldBlockBreakParticlesMixin {
    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void meld$gateBreakParticles(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (Boolean.TRUE.equals(BOLTClient.allowPlaceParticles.get())) {
            return;
        }
        if (BOLTClient.breakingPlaceEnabled && !BOLTClient.blockBreakParticlesEnabled) {
            ci.cancel();
        }
    }

    @Inject(method = "addBreakingBlockEffects", at = @At("HEAD"), cancellable = true)
    private void meld$gateBreakingParticles(BlockPos pos, Direction direction, boolean isFinal, CallbackInfo ci) {
        if (BOLTClient.breakingPlaceEnabled && !BOLTClient.blockBreakParticlesEnabled) {
            ci.cancel();
        }
    }
}
