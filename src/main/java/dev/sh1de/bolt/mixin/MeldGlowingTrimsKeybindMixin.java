package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.gui.MeldGlowConfigScreen;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import uwu.terex.client.GlowingTrimsClient;

/** Opens Meld's translucent Glow Config screen when pressing the Glowing Trims keybind. */
@Mixin(value = GlowingTrimsClient.class, remap = false)
public abstract class MeldGlowingTrimsKeybindMixin {
    @Redirect(
            method = "lambda$onInitializeClient$0",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private static void meld$openMeldGlowConfig(Gui gui, Screen original) {
        gui.setScreen(new MeldGlowConfigScreen(null));
    }
}
