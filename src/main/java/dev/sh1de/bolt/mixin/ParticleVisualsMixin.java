package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class ParticleVisualsMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void bolt$removeUnwantedParticles(
            ParticleOptions options,
            double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir
    ) {
        if (BOLTClient.removeEatingParticles && options.getType() == ParticleTypes.ITEM) {
            cir.setReturnValue(null);
            return;
        }

        if (BOLTClient.removeWindBurstVisuals) {
            var type = options.getType();
            if (type == ParticleTypes.GUST
                    || type == ParticleTypes.SMALL_GUST
                    || type == ParticleTypes.GUST_EMITTER_LARGE
                    || type == ParticleTypes.GUST_EMITTER_SMALL) {
                cir.setReturnValue(null);
            }
        }
    }
}
