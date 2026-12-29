package dev.sh1de.bolt.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import pl.smpessentials.module.hud.TitleHud;

@Mixin(TitleHud.class)
abstract class MeldTitleDefaultMixin {
    @ModifyArg(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lpl/smpessentials/module/HudModule;<init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ZII)V"),
            index = 3)
    private static boolean meld$titleDisabledByDefault(boolean defaultEnabled) {
        return false;
    }
}
