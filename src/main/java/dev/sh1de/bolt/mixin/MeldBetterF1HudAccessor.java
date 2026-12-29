package dev.sh1de.bolt.mixin;

import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface MeldBetterF1HudAccessor {
    @Accessor("isHidden")
    void meld$setHidden(boolean hidden);
}
