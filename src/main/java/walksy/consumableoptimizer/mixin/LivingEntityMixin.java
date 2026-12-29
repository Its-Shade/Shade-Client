package walksy.consumableoptimizer.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import walksy.consumableoptimizer.config.ConsumableOptimizerConfig;
import walksy.consumableoptimizer.handler.ConsumableHandler;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {

    @Inject(method = "updateUsingItem", at = @At("HEAD"), cancellable = true)
    private void tickItemStackUsage(final ItemStack useItem, final CallbackInfo ci) {
        if (ConsumableOptimizerConfig.shouldOptimize() && (Object) this == Minecraft.getInstance().player) {
            ConsumableHandler.handleItemStackUsage(useItem, ci);
        }
    }
}
