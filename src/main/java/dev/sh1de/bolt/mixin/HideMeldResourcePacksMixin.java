package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldTexturePackModules;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.stream.Stream;

@Mixin(PackSelectionScreen.class)
abstract class HideMeldResourcePacksMixin {
    @ModifyVariable(
            method = "filterEntries",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private Stream<PackSelectionModel.Entry> meld$hideIntegratedGlassPacks(
            Stream<PackSelectionModel.Entry> entries
    ) {
        return entries.filter(entry -> !MeldTexturePackModules.isHiddenPackId(entry.getId()));
    }
}
