package walksy.consumableoptimizer.handler;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;

public class ConsumptionStateHandler {
    private static final long SERVER_WAIT_TIMEOUT_MS = 500L;
    private boolean suppressServerBurp;
    private boolean suppressEquipmentAnimation;
    private SoundEvent soundToSuppress;
    private volatile boolean waitingForServer;
    private volatile long serverWaitStartTime;

    public void startServerWait() {
        this.waitingForServer = true;
        this.serverWaitStartTime = System.currentTimeMillis();
    }

    public boolean isWaitingForServer() {
        if (this.waitingForServer && System.currentTimeMillis() - this.serverWaitStartTime > SERVER_WAIT_TIMEOUT_MS) {
            this.waitingForServer = false;
        }
        return this.waitingForServer;
    }

    public void stopServerWait() {
        this.waitingForServer = false;
    }

    public void suppressBurp() {
        this.suppressServerBurp = true;
    }

    public void suppressEquipmentAnimation() {
        this.suppressEquipmentAnimation = true;
    }

    public boolean shouldSuppressBurp() {
        return this.suppressServerBurp;
    }

    public boolean shouldSuppressEquipmentAnimation() {
        return this.suppressEquipmentAnimation;
    }

    public void resetBurpSuppression() {
        this.suppressServerBurp = false;
    }

    public void setSoundSuppression(final SoundEvent sound) {
        this.soundToSuppress = sound;
    }

    public boolean isSoundSuppressed(final SoundEvent sound) {
        return this.soundToSuppress != null && this.soundToSuppress.equals(sound);
    }

    public void clearSoundSuppression() {
        this.soundToSuppress = null;
    }

    public boolean updateTrack(final SynchedEntityData.DataValue<?> entry, final LocalPlayer player) {
        final int value = extractTrackerValue(entry);
        final boolean stopConsuming = value == 1 || value == 3;
        if (stopConsuming) {
            this.stopServerWait();
        }
        if (player.isUsingItem() && ConsumableHandler.canConsume(player, player.getUseItem())) {
            return true;
        }
        if (stopConsuming) {
            this.suppressEquipmentAnimation = false;
        }
        return false;
    }

    private static int extractTrackerValue(final SynchedEntityData.DataValue<?> entry) {
        final Object value = entry.value();
        if (value instanceof final Number number) {
            return number.intValue();
        }
        if (value instanceof final Boolean bool) {
            return bool ? 1 : 0;
        }
        return -1;
    }
}
