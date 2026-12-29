package dev.sh1de.bolt.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Gives the title HUD preview and live background Meld's matte-black surface. */
@Mixin(targets = "pl.smpessentials.module.hud.TitleHud", remap = false)
abstract class MeldTitleHudPaletteMixin {
    @ModifyConstant(method = "render", constant = @Constant(intValue = 1879048192), require = 0)
    private int meld$titleHudBackground(int original) { return 0x80111114; }
}