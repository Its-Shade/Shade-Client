package dev.sh1de.bolt.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Hud.class)
public interface ArmorHudAccessor {
    @Accessor("HOTBAR_SPRITE")
    static Identifier bolt$getHotbarSprite() {
        throw new AssertionError();
    }

    @Invoker("extractSlot")
    void bolt$extractSlot(GuiGraphicsExtractor graphics, int x, int y, DeltaTracker deltaTracker,
                          Player player, ItemStack stack, int seed);
}
