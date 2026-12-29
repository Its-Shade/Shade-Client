package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Remembers whether the local player was sneaking immediately before a GUI opens.
 */
@Mixin(Gui.class)
public abstract class InventoryCrouchScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"))
    private void bolt$captureSneakingBeforeScreenOpens(Screen nextScreen, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();

        if (nextScreen == null) {
            BOLTClient.inventoryCrouchWasSneaking = false;
            return;
        }

        if (client.gui.screen() == null
                && BOLTClient.inventoryCrouchEnabled
                && client.player != null
                && client.player.input != null) {
            BOLTClient.inventoryCrouchWasSneaking =
                    client.player.input.keyPresses.shift() || client.options.keyShift.isDown();
        }
    }
}
