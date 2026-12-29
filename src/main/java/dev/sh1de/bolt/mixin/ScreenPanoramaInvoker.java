package dev.sh1de.bolt.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Screen.class)
public interface ScreenPanoramaInvoker {
    @Invoker("extractPanorama")
    void meld$extractPanorama(GuiGraphicsExtractor graphics, float delta);
}