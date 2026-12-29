package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldScreenshotChatActions;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
abstract class MeldScreenshotChatFormatMixin {
    @ModifyVariable(method = "addClientSystemMessage", at = @At("HEAD"), argsOnly = true)
    private Component meld$formatScreenshotMessage(Component message) {
        return MeldScreenshotChatActions.rewriteIfScreenshot(message);
    }
}
