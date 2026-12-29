package walksy.consumableoptimizer.handler;

import main.walksy.lib.core.platform.WLClient;
import main.walksy.lib.api.event.Cancellable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.consume_effects.PlaySoundConsumeEffect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import walksy.consumableoptimizer.data.EntityDataTrackerValues;

import java.util.List;

public final class ConsumableHandler {
    private static final ConsumptionStateHandler STATE = new ConsumptionStateHandler();
    private static final Minecraft CLIENT = Minecraft.getInstance();

    public static boolean isConsumable(final ItemStack stack) {
        return stack.get(DataComponents.CONSUMABLE) != null;
    }

    public static boolean canConsume(final LivingEntity user, final ItemStack stack) {
        final Consumable component = stack.get(DataComponents.CONSUMABLE);
        return component != null && component.canConsume(user, stack);
    }

    public static boolean hasConsumable() {
        final LocalPlayer player = CLIENT.player;
        return player != null && (isConsumable(player.getMainHandItem()) || isConsumable(player.getOffhandItem()));
    }

    public static boolean isWaitingForServer() {
        return STATE.isWaitingForServer();
    }

    public static void handleItemStackUsage(final ItemStack stack, final CallbackInfo ci) {
        final LocalPlayer player = CLIENT.player;
        final Consumable component = stack.get(DataComponents.CONSUMABLE);
        if (player == null || component == null) {
            return;
        }
        if (!component.canConsume(player, stack) || player.getCooldowns().isOnCooldown(stack)) {
            CLIENT.gameMode.releaseUsingItem(player);
        }
        if (player.getUseItemRemainingTicks() <= 0) {
            processAudio(player, stack, component);
            consume(player);
            ci.cancel();
        }
    }

    public static void handlePacket(final Packet<?> packet, final Cancellable cancellable) {
        if (!(packet instanceof final ClientboundEntityEventPacket status) || status.getEventId() != EntityEvent.USE_ITEM_COMPLETE) {
            return;
        }
        final ClientLevel level = CLIENT.level;
        final LocalPlayer player = CLIENT.player;
        if (level == null || player == null || status.getEntity(level) != player) {
            return;
        }
        if (STATE.isWaitingForServer()) {
            STATE.stopServerWait();
            cancellable.cancel();
        }
    }

    public static void handleEntityTrackerUpdate(final ClientboundSetEntityDataPacket packet, final Cancellable cancellable) {
        final ClientLevel level = CLIENT.level;
        final LocalPlayer player = CLIENT.player;
        if (level == null || player == null) {
            return;
        }
        final Entity entity = level.getEntity(packet.id());
        if (entity != player || !hasConsumable()) {
            return;
        }
        final List<SynchedEntityData.DataValue<?>> values = packet.packedItems();
        if (values == null) {
            return;
        }
        final int id = EntityDataTrackerValues.CONSUMPTION.getId();
        for (final SynchedEntityData.DataValue<?> entry : values) {
            if (entry != null && entry.id() == id) {
                if (STATE.updateTrack(entry, player) && WLClient.screen() == null) {
                    applyFilteredTracker(player, values, id);
                    cancellable.cancel();
                }
                return;
            }
        }
    }

    public static void handleServerSounds(final SoundEvent sound, final Cancellable cancellable) {
        if (STATE.shouldSuppressBurp() && sound == SoundEvents.PLAYER_BURP) {
            STATE.resetBurpSuppression();
            cancellable.cancel();
        } else if (STATE.isSoundSuppressed(sound)) {
            STATE.clearSoundSuppression();
            cancellable.cancel();
        }
    }

    public static boolean shouldSkipHandAnimationOnSwap() {
        return STATE.shouldSuppressEquipmentAnimation();
    }

    private static void processAudio(final LocalPlayer player, final ItemStack stack, final Consumable component) {
        final SoundEvent sound = component.sound().value();
        STATE.setSoundSuppression(sound);
        playSound(player, sound, true);
        if (component.animation() == ItemUseAnimation.EAT || stack.is(Items.HONEY_BOTTLE)) {
            playSound(player, SoundEvents.PLAYER_BURP, 0.5f, Mth.nextFloat(player.getRandom(), 0.9f, 1.0f));
            STATE.suppressBurp();
        }
        for (final ConsumeEffect effect : component.onConsumeEffects()) {
            if (effect instanceof final PlaySoundConsumeEffect soundEffect) {
                playSound(player, soundEffect.sound().value(), false);
            }
        }
    }

    private static void consume(final LocalPlayer player) {
        if (!player.isUsingItem()) {
            return;
        }
        final ItemStack useItem = player.getUseItem();
        if (!useItem.equals(player.getItemInHand(player.getUsedItemHand()))) {
            CLIENT.gameMode.releaseUsingItem(player);
        } else if (!useItem.isEmpty()) {
            finishUsing(player, useItem);
            player.stopUsingItem();
            STATE.startServerWait();
        }
    }

    private static void finishUsing(final LocalPlayer player, final ItemStack stack) {
        final Consumable component = stack.get(DataComponents.CONSUMABLE);
        if (component != null) {
            component.emitParticlesAndSounds(player.getRandom(), player, stack, 16);
            STATE.suppressEquipmentAnimation();
        }
    }

    private static void playSound(final LocalPlayer player, final SoundEvent sound, final boolean randomPitch) {
        playSound(player, sound, 1.0f, randomPitch ? player.getRandom().triangle(1.0f, 0.4f) : 1.0f);
    }

    private static void playSound(final LocalPlayer player, final SoundEvent sound, final float volume, final float pitch) {
        CLIENT.level.playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.NEUTRAL, volume, pitch);
    }

    private static void applyFilteredTracker(final LocalPlayer player, final List<SynchedEntityData.DataValue<?>> values, final int excludeId) {
        player.getEntityData().assignValues(values.stream().filter(e -> e != null && e.id() != excludeId).toList());
    }
}
