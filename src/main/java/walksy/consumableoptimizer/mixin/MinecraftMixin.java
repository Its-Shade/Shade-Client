package walksy.consumableoptimizer.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import walksy.consumableoptimizer.config.ConsumableOptimizerConfig;
import walksy.consumableoptimizer.handler.ConsumableHandler;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    public LocalPlayer player;

    @Inject(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"), cancellable = true)
    private void doItemUse(final CallbackInfo ci, @Local final InteractionHand hand) {
        if (!ConsumableOptimizerConfig.shouldOptimize()) {
            return;
        }
        final ItemStack stack = this.player.getItemInHand(hand);
        if (ConsumableHandler.isConsumable(stack) && !ConsumableHandler.canConsume(this.player, stack)) {
            ci.cancel();
        }
    }
}
