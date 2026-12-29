package dev.sh1de.bolt.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Darkens the native offhand slot while a GUI is open, matching Meld's armor HUD.
 */
@Mixin(Hud.class)
abstract class OffhandHotbarDarkenMixin {
    @Inject(method = "extractHotbarAndDecorations", at = @At("TAIL"))
    private void meld$darkenOffhandSlot(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker,
            CallbackInfo ci
    ) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() == null || client.player == null
                || client.gui.screen() instanceof GameModeSwitcherScreen) {
            return;
        }

        var player = client.player;
        if (player.getOffhandItem().isEmpty()) {
            return;
        }

        int centerX = graphics.guiWidth() / 2;
        boolean offhandLeft = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        int slotX = offhandLeft ? centerX - 91 - 29 : centerX + 91 + 7;
        int slotY = graphics.guiHeight() - 22;

        graphics.fill(slotX, slotY, slotX + 22, slotY + 22, 0x33000000);
    }
}
