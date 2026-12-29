package dev.sh1de.bolt.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.smpessentials.gui.EditorScreen;

/** Repositions and brands the HUD editor's direct Mods shortcut for Meld. */
@Mixin(value = EditorScreen.class, remap = false)
abstract class MeldEditorBrandingMixin extends Screen {
    protected MeldEditorBrandingMixin(Component title) { super(title); }


    @Inject(method = "init", at = @At("TAIL"))
    private void meld$removeModMenuButton(CallbackInfo ci) {
        this.clearWidgets();
    }

}
