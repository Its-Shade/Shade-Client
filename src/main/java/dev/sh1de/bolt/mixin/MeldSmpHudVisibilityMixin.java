package dev.sh1de.bolt.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.smpessentials.feature.HudRenderer;
import pl.smpessentials.gui.EditorScreen;

/**
 * Hides SMP Essentials in-game HUD overlays (Keystrokes, FPS, Ping, Armor HUD, etc.)
 * whenever a GUI Screen is open, except on the Edit HUD screen itself.
 */
@Mixin(value = HudRenderer.class, remap = false)
abstract class MeldSmpHudVisibilityMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void meld$hideHudBehindScreens(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gui != null) {
            Screen screen = mc.gui.screen();
            if (screen != null && !(screen instanceof EditorScreen)) {
                ci.cancel();
            }
        }
    }
}
