package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "pl.smpessentials.gui.ModulesScreen", remap = false)
abstract class TransparentModulesScreenMixin {
    @Shadow @Final public Screen parent;

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void meld$transparentBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (parent instanceof TitleScreen) {
            ((ScreenPanoramaInvoker) parent).meld$extractPanorama(graphics, delta);
            if (!BOLTClient.glassUiEnabled) {
                Screen self = (Screen) (Object) this;
                graphics.fill(0, 0, self.width, self.height, 0x66000000);
            }
        }
        ci.cancel();
    }
}
