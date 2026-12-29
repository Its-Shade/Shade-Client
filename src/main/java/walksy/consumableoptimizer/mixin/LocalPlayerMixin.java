package walksy.consumableoptimizer.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import walksy.consumableoptimizer.config.ConsumableOptimizerConfig;
import walksy.consumableoptimizer.handler.ConsumableHandler;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {

    @Redirect(method = "modifyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean applyMovementSpeedFactors(final LocalPlayer player) {
        if (ConsumableOptimizerConfig.shouldOptimize() && ConsumableHandler.isWaitingForServer()) {
            player.setSprinting(false);
            return true;
        }
        return player.isUsingItem();
    }
}
