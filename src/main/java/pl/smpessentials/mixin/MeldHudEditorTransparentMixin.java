package pl.smpessentials.mixin;

import dev.sh1de.bolt.mixin.ScreenPanoramaInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Edit HUD transparent in-world and renders the panorama background on the Title Screen. */
@Mixin(targets = "pl.smpessentials.gui.EditorScreen", remap = false)
abstract class MeldHudEditorTransparentMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void meld$transparentHudEditorBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                     float delta, CallbackInfo ci) {
        if (Minecraft.getInstance().level == null) {
            ((ScreenPanoramaInvoker) (Object) this).meld$extractPanorama(graphics, delta);
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), 0x44080A0F);
        }
        ci.cancel();
    }
}
