package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldMenuScale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Minecraft.class)
abstract class MeldMenuScaleResizeMixin {
    @Shadow @Final public Gui gui;

    @ModifyArg(
            method = "resizeGui()V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/platform/Window;calculateScale(IZ)I"
            ),
            index = 0
    )
    private int meld$overrideMenuGuiScale(int vanillaScale) {
        return MeldMenuScale.effectiveGuiScale(this.gui != null ? this.gui.screen() : null, vanillaScale);
    }
}
