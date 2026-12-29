package com.movtery.betterf1.mixin;

import com.movtery.betterf1.BetterF1;
import com.movtery.betterf1.client.HUDState;
import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Redirect(
            method = "renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;isHudHidden:Z"
            )
    )
    private boolean meld$keepHandVisibleInHudOnlyMode(GuiRenderState state) {
        if (!BOLTClient.betterF1Enabled) {
            return state.isHudHidden;
        }
        return state.isHudHidden && BetterF1.state == HUDState.ALL_HIDDEN;
    }
}
