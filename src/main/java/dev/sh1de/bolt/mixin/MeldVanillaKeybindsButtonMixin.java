package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldTexturePackModules;
import dev.sh1de.bolt.gui.MeldKeybindsScreen;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a compact top-right "Shade UI" button to vanilla KeyBindsScreen to switch back effortlessly. */
@Mixin(KeyBindsScreen.class)
abstract class MeldVanillaKeybindsButtonMixin extends OptionsSubScreen {
    @Unique
    private Button meld$switchBtn;

    private MeldVanillaKeybindsButtonMixin(Screen lastScreen, Options options, Component title) {
        super(lastScreen, options, title);
    }

    @Inject(method = "addFooter", at = @At("TAIL"))
    private void meld$addMeldSwitchButton(CallbackInfo ci) {
        meld$switchBtn = Button.builder(Component.literal("Shade UI"), b -> {
            MeldTexturePackModules.setBetterKeybinds(true);
            this.minecraft.gui.setScreen(new MeldKeybindsScreen(this.lastScreen, this.options));
        }).bounds(this.width - 62, 6, 56, 18).build();
        this.addRenderableWidget(meld$switchBtn);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void meld$repositionMeldSwitchButton(CallbackInfo ci) {
        if (meld$switchBtn != null) {
            meld$switchBtn.setPosition(this.width - 62, 6);
        }
    }
}
