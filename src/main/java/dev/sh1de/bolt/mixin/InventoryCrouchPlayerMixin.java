package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the local player's sneak input active while a GUI is open.
 * No forward, backward, strafing, jumping, or sprinting input is enabled.
 */
@Mixin(LocalPlayer.class)
public abstract class InventoryCrouchPlayerMixin {
    @Inject(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/ClientInput;tick()V",
                    shift = At.Shift.AFTER
            )
    )
    private void bolt$maintainSneakWhileScreenOpen(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = (LocalPlayer) (Object) this;

        if (player != client.player
                || !BOLTClient.inventoryCrouchEnabled
                || !BOLTClient.inventoryCrouchWasSneaking
                || client.gui.screen() == null
                || player.isPassenger()
                || player.getAbilities().flying) {
            return;
        }

        client.options.keyShift.setDown(true);

        Input current = player.input.keyPresses;
        player.input.keyPresses = new Input(
                current.forward(),
                current.backward(),
                current.left(),
                current.right(),
                current.jump(),
                true,
                current.sprint()
        );
    }
}
