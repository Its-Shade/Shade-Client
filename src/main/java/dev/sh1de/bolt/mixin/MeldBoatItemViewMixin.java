package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldBoatItemView;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keeps held items raised in first-person while actively rowing a moving boat or raft. */
@Mixin(FirstPersonHandsAndItems.class)
abstract class MeldBoatItemViewMixin {
    @Redirect(
            method = "tick(Lnet/minecraft/client/player/LocalPlayer;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;isHandsBusy()Z"
            )
    )
    private boolean meld$allowItemsInMovingBoat(LocalPlayer player) {
        return player.isHandsBusy() && !MeldBoatItemView.shouldShowItemsWhileRowing(player);
    }
}
