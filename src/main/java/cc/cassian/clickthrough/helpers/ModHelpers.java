package cc.cassian.clickthrough.helpers;

import cc.cassian.clickthrough.ClickThrough;
import cc.cassian.clickthrough.config.ModLists;
import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class ModHelpers {
    private ModHelpers() {
    }

    public static boolean isClickableBlockAt(BlockPos pos, ClientLevel world) {
        if (!ClickThrough.CONFIG.onlycontainers) return true;
        BlockEntity entity = world.getBlockEntity(pos);
        BlockState state = world.getBlockState(pos);
        return entity instanceof BaseContainerBlockEntity
                || state.is(BlockTags.GUARDED_BY_PIGLINS)
                || ModLists.containers.contains(state.getBlock());
    }

    public static HitResult switchCrosshairTarget(HitResult crosshairTarget, LocalPlayer player, ClientLevel world) {
        if (!BOLTClient.clickThroughEnabled || crosshairTarget == null || player == null || world == null) {
            return crosshairTarget;
        }
        ClickThrough.isDyeOnSign = false;
        if (crosshairTarget.getType() == HitResult.Type.ENTITY
                && ((EntityHitResult) crosshairTarget).getEntity() instanceof ItemFrame itemFrame) {
            BlockPos attachedPos = itemFrame.getPos().offset(getOpposite(itemFrame.getDirection()));
            if (!player.isShiftKeyDown() && isClickableBlockAt(attachedPos, world)) {
                return new BlockHitResult(crosshairTarget.getLocation(), itemFrame.getDirection(), attachedPos, false);
            }
        } else if (crosshairTarget instanceof BlockHitResult blockHitResult) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            BlockState state = world.getBlockState(blockPos);
            Block block = state.getBlock();
            if (block instanceof WallSignBlock) {
                BlockPos attachedPos = blockPos.offset(getOpposite(state.getValue(WallSignBlock.FACING)));
                if (!isClickableBlockAt(attachedPos, world)) return crosshairTarget;
                BlockEntity entity = world.getBlockEntity(blockPos);
                if (!(entity instanceof SignBlockEntity)) return crosshairTarget;
                Item item = player.getItemInHand(InteractionHand.MAIN_HAND).getItem();
                if (item instanceof DyeItem || item == Items.GLOW_INK_SAC) {
                    if (ClickThrough.CONFIG.sneaktodye) {
                        ClickThrough.isDyeOnSign = true;
                        if (!player.isShiftKeyDown()) {
                            return new BlockHitResult(crosshairTarget.getLocation(), blockHitResult.getDirection(), attachedPos, false);
                        }
                    }
                } else if (!player.isShiftKeyDown()) {
                    return new BlockHitResult(crosshairTarget.getLocation(), blockHitResult.getDirection(), attachedPos, false);
                }
            } else if (block instanceof WallBannerBlock) {
                BlockPos attachedPos = blockPos.offset(getOpposite(state.getValue(WallBannerBlock.FACING)));
                if (isClickableBlockAt(attachedPos, world)) {
                    return new BlockHitResult(crosshairTarget.getLocation(), blockHitResult.getDirection(), attachedPos, false);
                }
            }
        }
        return crosshairTarget;
    }

    public static Vec3i getOpposite(Direction direction) {
        return direction.getOpposite().getUnitVec3i();
    }
}
