package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldNametagLogoAccess;
import dev.sh1de.bolt.client.MeldNametagLogoRenderer;
import dev.sh1de.bolt.client.MeldSelfNametagHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Handles server-side custom ArmorStand nametags: suppresses local player's self nametag
 * when Hide Self Nametag is ON, or adds the textured Shade logo beside active players' username lines.
 */
@Mixin(value = ArmorStandRenderer.class, priority = 5000)
abstract class MeldSelfArmorStandMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/decoration/ArmorStand;D)Z", at = @At("HEAD"), cancellable = true)
    private void meld$hideSelfArmorStandHead(ArmorStand entity, double distSq,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (MeldSelfNametagHelper.shouldHideServerSelfTag(entity, entity.getCustomName(), entity.getDisplayName())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/decoration/ArmorStand;D)Z", at = @At("RETURN"), cancellable = true)
    private void meld$hideSelfArmorStandReturn(ArmorStand entity, double distSq,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (MeldSelfNametagHelper.shouldHideServerSelfTag(entity, entity.getCustomName(), entity.getDisplayName())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ArmorStand;Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;F)V",
            at = @At("TAIL")
    )
    private void meld$processServerArmorStandTag(ArmorStand entity, ArmorStandRenderState state, float tickDelta,
                                                 CallbackInfo ci) {
        MeldNametagLogoAccess access = (MeldNametagLogoAccess) state;
        access.meld$setHasShadeLogo(false);
        access.meld$setShadeLogoLine(-1);
        access.meld$setShadePadWidth(0);

        if (MeldSelfNametagHelper.shouldHideServerSelfTag(entity, entity.getCustomName(), entity.getDisplayName())) {
            state.nameTag = null;
            state.scoreText = null;
            return;
        }
        if (state.nameTag != null && MeldSelfNametagHelper.matchesTrackedPlayerLine(entity, state.nameTag)) {
            Minecraft mc = Minecraft.getInstance();
            var font = mc != null ? mc.font : null;
            String pad = MeldNametagLogoRenderer.nametagPadding(font);
            state.nameTag = Component.literal(pad).append(state.nameTag);
            access.meld$setShadePadWidth(font != null ? font.width(pad) : 8);
            access.meld$setHasShadeLogo(true);
        }
    }
}
