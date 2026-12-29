package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldScreenshotChatActions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class MeldScreenshotChatClickMixin extends Screen {
    protected MeldScreenshotChatClickMixin(Component title) {
        super(title);
    }

    @Inject(method = "handleComponentClicked", at = @At("HEAD"), cancellable = true)
    private void meld$handleScreenshotButtons(Style style, boolean insert, CallbackInfoReturnable<Boolean> cir) {
        if (!insert && MeldScreenshotChatActions.handleClick(style, this)) {
            cir.setReturnValue(true);
        }
    }
}
