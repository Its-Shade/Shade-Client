package walksy.consumableoptimizer;

import main.walksy.lib.api.event.WalksyLibEvents;
import net.fabricmc.api.ClientModInitializer;
import walksy.consumableoptimizer.config.ConsumableOptimizerConfig;
import walksy.consumableoptimizer.handler.ConsumableHandler;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;

public final class ConsumableOptimizer implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        WalksyLibEvents.START_RECEIVE_PACKET.register((packet, listener, ensureRunningOnSameThread, cancellable) -> {
            if (ConsumableOptimizerConfig.shouldOptimize()) {
                ConsumableHandler.handlePacket(packet, cancellable);
            }
        });
        WalksyLibEvents.START_RECEIVE_PACKET_MAIN.register((packet, listener, cancellable) -> {
            if (!ConsumableOptimizerConfig.shouldOptimize()) {
                return;
            }
            if (packet instanceof final ClientboundSoundPacket sound) {
                ConsumableHandler.handleServerSounds(sound.getSound().value(), cancellable);
            } else if (packet instanceof final ClientboundSetEntityDataPacket data) {
                ConsumableHandler.handleEntityTrackerUpdate(data, cancellable);
            }
        });
    }
}
