package dev.sh1de.bolt.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

/**
 * Meld-native Boat Item View helper.
 * Allows held items to stay visible in first-person while the local player rows or moves a boat/raft.
 */
public final class MeldBoatItemView {
    private static final double MIN_SPEED_SQ = 1.0E-5D;

    private MeldBoatItemView() {
    }

    public static boolean shouldShowItemsWhileRowing(LocalPlayer player) {
        if (!BOLTClient.boatItemViewEnabled || player == null || !player.isHandsBusy()) {
            return false;
        }
        Entity vehicle = player.getControlledVehicle();
        if (!(vehicle instanceof AbstractBoat boat)) {
            return false;
        }
        if (boat.getPaddleState(AbstractBoat.PADDLE_LEFT) || boat.getPaddleState(AbstractBoat.PADDLE_RIGHT)) {
            return true;
        }
        Vec3 motion = boat.getDeltaMovement();
        return motion.x * motion.x + motion.z * motion.z > MIN_SPEED_SQ;
    }
}
