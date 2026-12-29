package walksy.consumableoptimizer.mixin;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import walksy.consumableoptimizer.config.ConsumableOptimizerConfig;
import walksy.consumableoptimizer.handler.ConsumableHandler;

@Mixin(FirstPersonHandsAndItems.class)
public abstract class ItemInHandRendererMixin {

    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void shouldSkipHandAnimationOnSwap(final ItemStack from, final ItemStack to, final LocalPlayer player, final CallbackInfoReturnable<Boolean> cir) {
        if (!ConsumableOptimizerConfig.shouldOptimize() || !ConsumableHandler.hasConsumable()) {
            return;
        }
        if (ConsumableHandler.isConsumable(from) && ConsumableHandler.isConsumable(to) && from.is(to.getItem()) && ConsumableHandler.shouldSkipHandAnimationOnSwap()) {
            cir.setReturnValue(true);
        }
    }
}
