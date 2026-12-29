package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.client.MeldMenuScale;
import dev.sh1de.bolt.gui.MeldKeybindsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces vanilla KeyBindsScreen with MeldKeybindsScreen (when enabled) and applies per-menu GUI scale. */
@Mixin(Gui.class)
abstract class MeldGuiScreenHooksMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private Screen screen;

    @ModifyVariable(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), argsOnly = true)
    private Screen meld$interceptKeyBindsScreen(Screen next) {
        if (BOLTClient.betterKeybindsEnabled && next instanceof KeyBindsScreen) {
            return new MeldKeybindsScreen(this.screen, this.minecraft.options);
        }
        return next;
    }

    @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("TAIL"))
    private void meld$applyMenuScale(Screen next, CallbackInfo ci) {
        MeldMenuScale.onScreenChanged(this.minecraft, this.screen);
    }
}
