package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import pl.smpessentials.gui.Theme;

/** Applies Default (vanilla stone grey), Dark (opaque charcoal), or Glass UI palette dynamically. */
@Mixin(Theme.class)
abstract class MeldThemePaletteMixin {
    @ModifyConstant(method = "button", constant = @Constant(intValue = -11559425), require = 0)
    private static int meld$skinAccent(int original) { return 0xFFF4F4F5; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -15065306), require = 0)
    private static int meld$skinPanelHeader(int original) { return BOLTClient.uiTheme == 0 ? 0xFF484848 : 0xFF18181B; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -13880515), require = 0)
    private static int meld$skinBorder(int original) { return BOLTClient.uiTheme == 0 ? 0xFF333333 : 0xFF52525B; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -14933463), require = 0)
    private static int meld$skinCard(int original) { return BOLTClient.uiTheme == 0 ? 0xFF686868 : 0xFF141417; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -14340810), require = 0)
    private static int meld$skinCardHover(int original) { return BOLTClient.uiTheme == 0 ? 0xFF7B7B7B : 0xFF27272A; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -15723496), require = 0)
    private static int meld$skinBadgeBackground(int original) { return BOLTClient.uiTheme == 0 ? 0xFF424242 : 0xFF27272A; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -854793), require = 0)
    private static int meld$skinText(int original) { return BOLTClient.uiTheme == 0 ? 0xFFFFFFFF : 0xFFF4F4F5; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -7497819), require = 0)
    private static int meld$skinTextDim(int original) { return BOLTClient.uiTheme == 0 ? 0xFFD8D8D8 : 0xFFA1A1AA; }

    @ModifyConstant(method = "gear", constant = @Constant(intValue = -3617323), require = 0)
    private static int meld$gearIconTint(int original) { return 0xFFF4F4F5; }
}
