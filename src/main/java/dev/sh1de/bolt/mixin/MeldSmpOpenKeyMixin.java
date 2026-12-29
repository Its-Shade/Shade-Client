package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.gui.MeldQuickMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pl.smpessentials.SMPEssentials;

/**
 * Opens Shade's centered Right-Shift quick overlay instead of the HUD editor when pressing the menu key in-world.
 * Clicking "Edit HUD" inside ModulesScreen still opens EditorScreen directly.
 */
@Mixin(value = SMPEssentials.class, remap = false)
abstract class MeldSmpOpenKeyMixin {
    @Redirect(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private static void meld$openQuickOverlay(Minecraft mc, Screen ignoredOriginal) {
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(new MeldQuickMenuScreen());
        }
    }
}
