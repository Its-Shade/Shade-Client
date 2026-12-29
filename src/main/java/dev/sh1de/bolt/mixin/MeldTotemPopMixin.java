package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scales the totem pop activation animation while preserving MasEffects' custom pop particles. */
@Mixin(ScreenEffectRenderer.class)
abstract class MeldTotemPopMixin {
    @Inject(
            method = "renderItemActivationAnimation",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
            )
    )
    private void meld$scaleTotemPop(PlayerRenderState state, PoseStack poseStack, float partialTick,
                                    SubmitNodeCollector collector, CallbackInfo ci) {
        if (!BOLTClient.totemPopEnabled || state.itemActivation == null) return;
        if (!state.itemActivation.item.is(Items.TOTEM_OF_UNDYING)) return;

        float yOffset = (float) BOLTClient.totemPopYOffset;
        if (Math.abs(yOffset) > 1e-4f) {
            poseStack.translate(0.0f, yOffset, 0.0f);
        }
        float scale = (float) Math.max(0.1, Math.min(3.0, BOLTClient.totemPopScale));
        if (Math.abs(scale - 1.0f) > 1e-4f) {
            poseStack.scale(scale, scale, scale);
        }
    }
}
