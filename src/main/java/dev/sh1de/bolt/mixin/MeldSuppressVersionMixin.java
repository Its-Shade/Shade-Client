package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldEssentialCompat;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses bottom-left version/build text injected by other mods (e.g. ModernFix, Mod Menu)
 * while TitleScreen.extractRenderState is executing so only Meld's version label is shown.
 */
@Mixin(GuiGraphicsExtractor.class)
abstract class MeldSuppressVersionMixin {
    @Inject(
            method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void meld$suppressOtherModTitleVersion(Font font, String text, int x, int y, int color,
                                                   boolean dropShadow, CallbackInfo ci) {
        if (!MeldEssentialCompat.inTitleScreenExtract || text == null) return;
        if (text.equals(MeldEssentialCompat.meldVersionLabel)) return;
        int h = MeldEssentialCompat.activeTitleHeight;
        if (y < h - 30) return;
        String lower = text.toLowerCase(Locale.ROOT);
        if (x <= 180 && (lower.contains("modernfix") || lower.contains("build.") || lower.contains("mc26")
                || lower.contains("fabric") || lower.contains("mods") || lower.contains("forge")
                || lower.contains("minecraft") || lower.contains("essential") || lower.contains("version"))) {
            ci.cancel();
        }
    }
}
