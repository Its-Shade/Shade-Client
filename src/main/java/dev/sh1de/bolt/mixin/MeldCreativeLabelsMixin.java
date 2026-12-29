package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Brightens Creative inventory tab labels for Dark and Glass UI themes. */
@Mixin(CreativeModeInventoryScreen.class)
abstract class MeldCreativeLabelsMixin {
    @ModifyConstant(method = "extractLabels", constant = @Constant(intValue = -12566464), require = 0)
    private int meld$creativeLabelColor(int original) {
        return BOLTClient.uiTheme == 0 ? original : 0xFFEAECEF;
    }
}
