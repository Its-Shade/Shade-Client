package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a Meld-level master toggle to the merged Fresh Armor HUD renderer.
 */
@Mixin(targets = "com.fresharmorbar.client.ArmorBarRenderer", remap = false)
abstract class FreshArmorHudToggleMixin {
    @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true, remap = false)
    private static void meld$disableFreshArmorHud(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height,
            boolean renderBackground,
            boolean renderOverlay,
            CallbackInfo ci
    ) {
        if (!BOLTClient.freshArmorHudEnabled) {
            ci.cancel();
        }
    }
}
