package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sh1de.bolt.client.MeldNametagLogoAccess;
import dev.sh1de.bolt.client.MeldNametagLogoRenderer;
import dev.sh1de.bolt.client.MeldSelfNametagHelper;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Early-priority guard on EntityRenderer.submitNameDisplay so any external mod's
 * custom nameplate submission for the local player in 3rd person is cancelled immediately,
 * and submits the textured white Shade logo quad beside approved entity nametags.
 */
@Mixin(value = EntityRenderer.class, priority = 500)
abstract class MeldSelfNametagGuardMixin {
    @Inject(
            method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void meld$blockLocalNametagSubmit(EntityRenderState state, PoseStack poseStack,
                                              SubmitNodeCollector collector, CameraRenderState cameraState,
                                              int yOffset, CallbackInfo ci) {
        if (MeldSelfNametagHelper.shouldHideRenderState(state)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"
            )
    )
    private void meld$submitEntityNametagLogo(EntityRenderState state, PoseStack poseStack,
                                              SubmitNodeCollector collector, CameraRenderState cameraState,
                                              int yOffset, CallbackInfo ci) {
        if (state instanceof MeldNametagLogoAccess access && access.meld$hasShadeLogo()) {
            MeldNametagLogoRenderer.submitEntityNametagLogo(state, poseStack, collector, cameraState, yOffset);
        }
    }
}
