package dev.sh1de.bolt.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MeldMouseHandlerAccessor {
    @Accessor("activeButton")
    MouseButtonInfo meld$getActiveButton();

    @Accessor("xpos")
    void meld$setXpos(double xpos);

    @Accessor("ypos")
    void meld$setYpos(double ypos);
}
