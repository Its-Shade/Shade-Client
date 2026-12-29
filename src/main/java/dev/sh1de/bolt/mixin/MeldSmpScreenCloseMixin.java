package dev.sh1de.bolt.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces synchronous Minecraft.setScreenAndShow(...) with mc.gui.setScreen(...) across SMP Essentials
 * sub-screens so exiting via ESC never triggers a mid-input PauseScreen render before Essential finishes layout.
 */
@Mixin(targets = {
        "pl.smpessentials.gui.EditorScreen",
        "pl.smpessentials.gui.SettingTweaksScreen",
        "pl.smpessentials.gui.BindCommandsScreen"
}, remap = false)
abstract class MeldSmpScreenCloseMixin {
    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V"
            ),
            require = 0
    )
    private void meld$safeSetScreen(Minecraft mc, Screen next) {
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(next);
        }
    }
}
