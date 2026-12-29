package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.client.MeldNametagLogoAccess;
import dev.sh1de.bolt.client.MeldNametagLogoRenderer;
import dev.sh1de.bolt.client.MeldSelfNametagHelper;
import dev.sh1de.bolt.client.ShadeUsers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Handles Nametag Logo and Hide Self Nametag (3rd person).
 * Runs at high priority (5000) so Hide Self Nametag takes precedence over both Nametag Logo
 * and external mods (such as Essential) that re-enable local player nametags.
 */
@Mixin(value = AvatarRenderer.class, priority = 5000)
abstract class MeldAvatarNametagMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
    private void meld$selfNametagQueryHead(Avatar entity, double distSq,
                                           CallbackInfoReturnable<Boolean> cir) {
        if (MeldSelfNametagHelper.shouldHideAvatar(entity)) {
            cir.setReturnValue(false);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || entity != mc.player || mc.options == null) {
            return;
        }
        if (!mc.options.getCameraType().isFirstPerson()
                && mc.gui != null && mc.gui.screen() == null && !mc.gui.hud.isHidden()
                && !entity.isInvisibleTo(mc.player) && !entity.isVehicle()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("RETURN"), cancellable = true)
    private void meld$selfNametagQueryReturn(Avatar entity, double distSq,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (MeldSelfNametagHelper.shouldHideAvatar(entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL")
    )
    private void meld$applyNametagModules(Avatar entity, AvatarRenderState state, float tickDelta,
                                          CallbackInfo ci) {
        MeldNametagLogoAccess access = (MeldNametagLogoAccess) state;
        access.meld$setHasShadeLogo(false);
        access.meld$setShadeLogoLine(-1);
        access.meld$setShadePadWidth(0);

        if (MeldSelfNametagHelper.shouldHideAvatar(entity)) {
            state.nameTag = null;
            state.scoreText = null;
            return;
        }
        if (BOLTClient.nametagLogoEnabled && state.nameTag != null
                && entity instanceof Player player && ShadeUsers.isShadeUser(player.getUUID())) {
            Minecraft mc = Minecraft.getInstance();
            var font = mc != null ? mc.font : null;
            Component padComp = MeldNametagLogoRenderer.nametagPaddingComponent(
                    font, MeldNametagLogoRenderer.ESSENTIAL_LOADED);
            state.nameTag = Component.empty().append(padComp).append(state.nameTag);
            access.meld$setShadePadWidth(font != null ? font.width(padComp) : 10);
            access.meld$setHasShadeLogo(true);
        }
    }

    @Inject(
            method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void meld$guardSelfNametagSubmit(AvatarRenderState state, PoseStack poseStack,
                                             SubmitNodeCollector collector, CameraRenderState cameraState,
                                             CallbackInfo ci) {
        if (MeldSelfNametagHelper.shouldHideRenderState(state)) {
            ci.cancel();
        }
    }
}
