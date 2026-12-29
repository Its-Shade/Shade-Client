package dev.sh1de.bolt.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import uwu.terex.client.config.GlowConfig;

/** Enables Glowing Trims preset/pulse config inside Meld even without a standalone Mod Menu mod. */
@Mixin(value = GlowConfig.class, remap = false)
public abstract class MeldGlowingTrimsConfigMixin {
    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/fabricmc/loader/api/FabricLoader;isModLoaded(Ljava/lang/String;)Z"
            )
    )
    private static boolean meld$enableGlowingTrimsConfig(FabricLoader loader, String modId) {
        if ("modmenu".equals(modId)) {
            return true;
        }
        return loader.isModLoaded(modId);
    }
}
