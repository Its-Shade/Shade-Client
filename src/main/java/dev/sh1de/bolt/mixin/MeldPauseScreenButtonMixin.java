package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldEssentialCompat;
import dev.sh1de.bolt.resourcify.MeldResourcifyScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.smpessentials.gui.ModulesScreen;

/**
 * Keeps vanilla's pause-menu icon row (Bug Report, Feedback, Friends, Player Reporting),
 * appends matching 20x20 Meld and Resourcepack Download icon buttons,
 * hides Essential's Wardrobe button beneath Social on PauseScreen,
 * and adds a compact 20x20 Wardrobe icon button directly beneath Essential's 3D player model.
 */
@Mixin(PauseScreen.class)
abstract class MeldPauseScreenButtonMixin extends Screen {
    @Unique
    private static final Identifier MELD_SPRITE =
            Identifier.fromNamespaceAndPath("dev_sh1de", "pause_menu/meld");
    @Unique
    private static final Identifier RESOURCIFY_SPRITE =
            Identifier.fromNamespaceAndPath("dev_sh1de", "pause_menu/resourcify");
    @Unique
    private static final Identifier WARDROBE_SPRITE =
            Identifier.fromNamespaceAndPath("dev_sh1de", "title/wardrobe");
    @Unique
    private SpriteIconButton meld$pauseWardrobeBtn;

    protected MeldPauseScreenButtonMixin(Component title) {
        super(title);
    }

    @Redirect(
            method = "createPauseMenu",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/layouts/GridLayout$RowHelper;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;ILnet/minecraft/client/gui/layouts/LayoutSettings;)Lnet/minecraft/client/gui/layouts/LayoutElement;",
                    ordinal = 1
            )
    )
    private LayoutElement meld$appendSquareButtonToShortcutRow(
            GridLayout.RowHelper rowHelper,
            LayoutElement vanillaRow,
            int columnSpan,
            LayoutSettings settings) {
        Screen parent = (Screen) (Object) this;
        SpriteIconButton meldButton = SpriteIconButton.builder(
                        Component.literal("Shade"),
                        button -> Minecraft.getInstance().gui.setScreen(new ModulesScreen(parent, null)),
                        true)
                .width(20)
                .sprite(MELD_SPRITE, 15, 15)
                .withTootip()
                .build();

        SpriteIconButton resourcifyButton = SpriteIconButton.builder(
                        Component.literal("Resourcepack Download"),
                        button -> Minecraft.getInstance().gui.setScreen(new MeldResourcifyScreen(parent)),
                        true)
                .width(20)
                .sprite(RESOURCIFY_SPRITE, 15, 15)
                .withTootip()
                .build();
        resourcifyButton.setTooltip(Tooltip.create(Component.literal("Resourcepack Download")));

        if (vanillaRow instanceof LinearLayout row) {
            row.addChild(meldButton);
            row.addChild(resourcifyButton);
            return rowHelper.addChild(row, columnSpan, settings);
        }

        LinearLayout fallback = LinearLayout.horizontal().spacing(4);
        fallback.addChild(vanillaRow);
        fallback.addChild(meldButton);
        fallback.addChild(resourcifyButton);
        return rowHelper.addChild(fallback, columnSpan, settings);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void meld$initEssentialPauseWardrobe(CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        MeldEssentialCompat.applyPauseMenuFixes(self);
        if (MeldEssentialCompat.isInstalled()) {
            SpriteIconButton btn = SpriteIconButton.builder(
                            Component.literal("Wardrobe"),
                            b -> MeldEssentialCompat.openWardrobe(self),
                            true)
                    .width(20)
                    .sprite(WARDROBE_SPRITE, 12, 12)
                    .withTootip()
                    .build();
            btn.setTooltip(Tooltip.create(Component.literal("Wardrobe")));
            btn.visible = false;
            this.meld$pauseWardrobeBtn = btn;
            this.addRenderableWidget(btn);
            meld$syncPauseWardrobe();
        } else {
            this.meld$pauseWardrobeBtn = null;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void meld$hideEssentialPauseWardrobeOnTick(CallbackInfo ci) {
        MeldEssentialCompat.applyPauseMenuFixes((Screen) (Object) this);
        meld$syncPauseWardrobe();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD")
    )
    private void meld$syncEssentialPauseWardrobeOnRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                       float delta, CallbackInfo ci) {
        MeldEssentialCompat.applyPauseMenuFixes((Screen) (Object) this);
        meld$syncPauseWardrobe();
    }

    @Unique
    private void meld$syncPauseWardrobe() {
        SpriteIconButton btn = this.meld$pauseWardrobeBtn;
        if (btn == null) return;
        int[] b = MeldEssentialCompat.getPausePlayerBounds((Screen) (Object) this);
        if (b == null) {
            btn.visible = false;
            btn.active = false;
            return;
        }
        int wx = Math.max(4, Math.min(this.width - 24, b[0] + (b[2] - 20) / 2));
        int wy = Math.max(4, Math.min(this.height - 24, b[1] + b[3] + 4));
        btn.setPosition(wx, wy);
        btn.visible = true;
        btn.active = true;
    }
}
