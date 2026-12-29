package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldTexturePackModules;
import dev.sh1de.bolt.resourcify.MeldResourcifyScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PackSelectionScreen.class)
abstract class MeldPackSelectionControlsMixin {
    @Shadow @Final private HeaderAndFooterLayout layout;
    @Shadow @Final private PackSelectionModel model;
    @Shadow private TransferableSelectionList availablePackList;
    @Shadow private TransferableSelectionList selectedPackList;
    @Shadow private EditBox search;

    @Unique private Button meld$glassButton;
    @Unique private Button meld$visibleStringButton;
    @Unique private Button meld$resourcifyButton;
    @Unique private int meld$currentListWidth = 200;

    @Invoker("updateFilteredEntries")
    protected abstract void meld$updateFilteredEntries(String filter);

    @Inject(method = "init", at = @At("TAIL"))
    private void meld$addPackControls(CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;

        meld$glassButton = ((ScreenAddRenderableWidgetInvoker) (Object) screen)
                .meld$addRenderableWidget(Button.builder(
                        Component.empty(), button -> {
                            MeldTexturePackModules.advanceGlassMode(model);
                            meld$refreshPackLists();
                        }).bounds(0, 0, 196, 20).build());

        meld$visibleStringButton = ((ScreenAddRenderableWidgetInvoker) (Object) screen)
                .meld$addRenderableWidget(Button.builder(
                        Component.empty(), button -> {
                            MeldTexturePackModules.toggleObviousString();
                            meld$refreshPackLists();
                        }).bounds(0, 0, 96, 20).build());

        meld$resourcifyButton = ((ScreenAddRenderableWidgetInvoker) (Object) screen)
                .meld$addRenderableWidget(Button.builder(
                        Component.literal("Modrinth"), button ->
                                Minecraft.getInstance().gui.setScreen(new MeldResourcifyScreen(screen)))
                        .bounds(0, 0, 96, 20).build());

        MeldTexturePackModules.ensureGlassPaneCullingFix(model);
        meld$layoutControls();
        meld$refreshPackLists();
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void meld$repositionPackControls(CallbackInfo ci) {
        meld$layoutControls();
        meld$refreshPackLists();
    }

    @Unique
    private void meld$layoutControls() {
        if (selectedPackList == null || meld$glassButton == null
                || meld$visibleStringButton == null || meld$resourcifyButton == null) return;

        Screen screen = (Screen) (Object) this;
        int rightX = screen.width / 2 + 15;
        int availableRight = Math.max(100, screen.width - rightX - 10);
        int listWidth = Math.min(200, availableRight);
        this.meld$currentListWidth = listWidth;

        int top = layout.getHeaderHeight();
        int contentHeight = layout.getContentHeight();
        int controlsHeight = 48;
        int listHeight = Math.max(60, contentHeight - controlsHeight - 6);

        if (availablePackList != null) {
            int leftX = Math.max(10, screen.width / 2 - 15 - listWidth);
            availablePackList.updateSizeAndPosition(listWidth, contentHeight, leftX, top);
        }

        selectedPackList.updateSizeAndPosition(listWidth, listHeight, rightX, top);
        int btnW = Math.max(96, listWidth - 4);
        int halfGap = 4;
        int leftHalfW = (btnW - halfGap) / 2;
        int rightHalfW = btnW - halfGap - leftHalfW;
        int controlsY = top + listHeight + 6;
        meld$glassButton.setWidth(btnW);
        meld$visibleStringButton.setWidth(leftHalfW);
        meld$resourcifyButton.setWidth(rightHalfW);
        meld$glassButton.setPosition(rightX + 2, controlsY);
        meld$visibleStringButton.setPosition(rightX + 2, controlsY + 24);
        meld$resourcifyButton.setPosition(rightX + 2 + leftHalfW + halfGap, controlsY + 24);
    }

    @Unique
    private void meld$refreshPackLists() {
        if (search != null) meld$updateFilteredEntries(search.getValue());

        if (meld$glassButton != null) {
            boolean compact = this.meld$currentListWidth < 190;
            String mode = switch (MeldTexturePackModules.getGlassMode(model)) {
                case 1 -> compact ? "Connected" : "Connected Glass";
                case 2 -> compact ? "Clean" : "Clean Connected Glass";
                default -> "Off";
            };
            String prefix = compact ? "Glass: " : "Clear Glass: ";
            meld$glassButton.setMessage(Component.literal(prefix + mode));
        }

        if (meld$visibleStringButton != null) {
            boolean enabled = MeldTexturePackModules.isObviousStringEnabled();
            String prefix = this.meld$currentListWidth < 190 ? "String: " : "Vis. String: ";
            meld$visibleStringButton.setMessage(Component.literal(
                    prefix + (enabled ? "ON" : "OFF")));
        }

        if (meld$resourcifyButton != null) {
            meld$resourcifyButton.setMessage(Component.literal(
                    this.meld$currentListWidth < 190 ? "Modrinth" : "Browse Modrinth"));
        }
    }
}
