package dev.sh1de.bolt.mixin;

import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.smpessentials.feature.Previews;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;
import pl.smpessentials.module.Setting;

/** Enables SMP Essentials' live 3D in-world FramePreview for Shields, Soul Fire, and visual modules. */
@Mixin(value = Previews.class, remap = false)
abstract class MeldPreviewsMixin {
    @Shadow public static boolean raised;
    @Shadow public static Module raisedModule;

    @Unique
    private static final Set<String> MELD_LIVE_WORLD_IDS = Set.of(
            "meld_shields",
            "meld_soul_fire_visuals",
            "clear_fog",
            "fullbright",
            "crosshair_addons",
            "player_hitbox"
    );

    @Inject(method = "any", at = @At("RETURN"), cancellable = true)
    private static void meld$enableLiveWorldPreviews(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        Module active = Previews.active();
        if (active != null && MELD_LIVE_WORLD_IDS.contains(active.id)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "fire", at = @At("RETURN"), cancellable = true)
    private static void meld$enableSoulFireWorldPreview(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        Module active = Previews.active();
        if (active != null && "meld_soul_fire_visuals".equals(active.id)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "shieldPreview", at = @At("RETURN"), cancellable = true)
    private static void meld$combinedShieldPreviewFlag(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        Module active = Previews.active();
        if (active != null && "meld_shields".equals(active.id)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hover", at = @At("HEAD"), cancellable = true)
    private static void meld$hoverShieldBlockSliders(Setting setting, CallbackInfo ci) {
        Module active = Previews.active();
        if (active != null && "meld_shields".equals(active.id)) {
            raisedModule = active;
            raised = (setting == Modules.SHIELD_RAISE_BLOCK_HEIGHT || setting == Modules.SIDE_SHIELD_DISTANCE);
            ci.cancel();
        }
    }
}
