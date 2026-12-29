package dev.sh1de.bolt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

/** Normal client-side repeated use for Bottles o' Enchanting. */
public final class FastXpModule {
    private static int tickDelay;

    private FastXpModule() {
    }

    public static void tick(Minecraft client) {
        if (!BOLTClient.fastXpEnabled
                || client.player == null
                || client.level == null
                || client.gameMode == null
                || client.gui.screen() != null
                || !client.options.keyUse.isDown()
                || !client.player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE)) {
            tickDelay = 0;
            return;
        }

        // One additional normal use attempt every two game ticks (10 attempts/sec at 20 TPS).
        // Vanilla right-click handling remains active; the server still validates each use.
        // tickDelay == 1 skips the next tick; a post-decrement check against 0 would fire every tick.
        if (tickDelay > 0) {
            tickDelay--;
            return;
        }
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        tickDelay = 1;
    }
}
