package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldBackgroundReload;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Intercepts post-boot LoadingOverlay so resource pack reloads run silently in the background with zero black screen. */
@Mixin(Gui.class)
abstract class MeldBackgroundReloadMixin {
    @Shadow private Overlay overlay;

    @Inject(method = "setOverlay(Lnet/minecraft/client/gui/screens/Overlay;)V", at = @At("HEAD"), cancellable = true)
    private void meld$redirectPackReloadToBackground(Overlay next, CallbackInfo ci) {
        if (next instanceof LoadingOverlay lo) {
            if (MeldBackgroundReload.initialBootDone) {
                MeldLoadingOverlayAccessor acc = (MeldLoadingOverlayAccessor) lo;
                MeldBackgroundReload.startBackground(acc.meld$getReload(), acc.meld$getOnFinish());
                ci.cancel();
            }
        } else if (next == null && this.overlay instanceof LoadingOverlay) {
            MeldBackgroundReload.initialBootDone = true;
        }
    }
}
