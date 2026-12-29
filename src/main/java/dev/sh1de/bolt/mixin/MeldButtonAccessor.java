package dev.sh1de.bolt.mixin;

import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes a vanilla Button's onPress callback so Meld can re-skin title buttons cleanly. */
@Mixin(Button.class)
public interface MeldButtonAccessor {
    @Accessor("onPress")
    Button.OnPress meld$getOnPress();
}
