package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class MeldBreakingPlaceMixin {
    @Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At("RETURN"))
    private void meld$showPlacedBlockParticles(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!BOLTClient.breakingPlaceEnabled || !BOLTClient.blockPlaceParticlesEnabled
                || cir.getReturnValue() == null || !cir.getReturnValue().consumesAction()) {
            return;
        }

        Level level = context.getLevel();
        if (!level.isClientSide()) {
            return;
        }

        BlockPos placedPos = context.getClickedPos();
        BlockState placedState = level.getBlockState(placedPos);
        if (!placedState.isAir()) {
            BOLTClient.allowPlaceParticles.set(Boolean.TRUE);
            try {
                level.addDestroyBlockEffect(placedPos, placedState);
            } finally {
                BOLTClient.allowPlaceParticles.set(Boolean.FALSE);
            }
        }
    }
}
