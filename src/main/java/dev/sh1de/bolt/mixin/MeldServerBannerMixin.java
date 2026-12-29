package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sh1de.bolt.client.MeldServerListExtras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Favorite heart toggle, subtle drag-grip indicator, and live drag highlight on server list entries. */
@Mixin(ServerSelectionList.OnlineServerEntry.class)
abstract class MeldServerBannerMixin {
    @Shadow @Final private JoinMultiplayerScreen screen;
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private ServerData serverData;

    @Unique
    private ServerSelectionList.Entry meld$self() {
        return (ServerSelectionList.Entry) (Object) this;
    }

    @Inject(
            method = "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZF)V",
            at = @At("HEAD")
    )
    private void meld$drawDragHighlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                        boolean hovered, float delta, CallbackInfo ci) {
        if (MeldServerListExtras.dragData == null) return;
        MouseButtonInfo activeBtn = ((MeldMouseHandlerAccessor) minecraft.mouseHandler).meld$getActiveButton();
        boolean leftHeld = activeBtn != null && activeBtn.button() == InputConstants.MOUSE_BUTTON_LEFT;
        if (!leftHeld) {
            MeldServerListExtras.finishDrag(screen.getServers());
            return;
        }
        if (MeldServerListExtras.dragActive && MeldServerListExtras.dragData == serverData) {
            ServerSelectionList.Entry self = meld$self();
            int x = self.getContentX() - 2;
            int y = self.getContentY() - 2;
            int w = self.getContentWidth() + 4;
            int h = self.getContentHeight() + 4;
            graphics.fill(x, y, x + w, y + h, 0x5518181B);
            graphics.fill(x, y, x + w, y + 1, 0xFFF4F4F5);
            graphics.fill(x, y + h - 1, x + w, y + h, 0xFFF4F4F5);
            graphics.fill(x, y, x + 1, y + h, 0xFFF4F4F5);
            graphics.fill(x + w - 1, y, x + w, y + h, 0xFFF4F4F5);
        }
    }

    @Inject(
            method = "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZF)V",
            at = @At("TAIL")
    )
    private void meld$drawFavoriteHeartAndGrip(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                               boolean hovered, float delta, CallbackInfo ci) {
        ServerSelectionList.Entry self = meld$self();
        int hx = self.getContentX() + self.getContentWidth() - 14;
        int hy = self.getContentY() + self.getContentHeight() - 11;
        boolean fav = MeldServerListExtras.isFavorite(serverData.ip);
        boolean overHeart = mouseX >= hx - 2 && mouseX <= hx + 12 && mouseY >= hy - 2 && mouseY <= hy + 12;
        int tint = fav ? 0xFFFFFFFF : (overHeart ? 0xEEFFFFFF : 0x66FFFFFF);
        Identifier icon = fav ? MeldServerListExtras.HEART_ON : MeldServerListExtras.HEART_OFF;
        graphics.blit(RenderPipelines.GUI_TEXTURED, icon, hx, hy, 0.0f, 0.0f, 10, 10, 10, 10, tint);

        // Subtle 2x3 drag grip cue on hover or while actively dragging this row
        if (hovered || (MeldServerListExtras.dragActive && MeldServerListExtras.dragData == serverData)) {
            int gx = hx - 9;
            int gy = hy + 1;
            int dotColor = (MeldServerListExtras.dragActive && MeldServerListExtras.dragData == serverData)
                    ? 0xFFF4F4F5 : 0x88E4E4E7;
            for (int row = 0; row < 3; row++) {
                int dy = gy + row * 3;
                graphics.fill(gx, dy, gx + 1, dy + 1, dotColor);
                graphics.fill(gx + 3, dy, gx + 4, dy + 1, dotColor);
            }
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void meld$handleHeartAndDragStart(MouseButtonEvent event, boolean doubleClick,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;

        ServerSelectionList.Entry self = meld$self();
        double mx = event.x();
        double my = event.y();
        int hx = self.getContentX() + self.getContentWidth() - 14;
        int hy = self.getContentY() + self.getContentHeight() - 11;
        ServerSelectionList list = ((MeldMultiplayerScreenAccessor) screen).meld$getServerSelectionList();
        ServerList servers = screen.getServers();

        if (mx >= hx - 2 && mx <= hx + 12 && my >= hy - 2 && my <= hy + 12) {
            MeldServerListExtras.toggleFavorite(serverData.ip, servers);
            MeldServerListExtras.clearDrag();
            list.updateOnlineServers(servers);
            cir.setReturnValue(true);
            return;
        }

        // Start tracking drag everywhere on the row except the left 32px icon (play/up/down arrows)
        if (!doubleClick && mx >= self.getContentX() + 32) {
            int idx = MeldServerListExtras.indexOf(servers, serverData);
            if (idx >= 0) {
                MeldServerListExtras.dragData = serverData;
                MeldServerListExtras.dragFromIndex = idx;
                MeldServerListExtras.dragStartY = my;
                MeldServerListExtras.dragCurrentY = my;
                MeldServerListExtras.dragActive = false;
                MeldServerListExtras.dragDirty = false;
                list.setSelected(self);
                cir.setReturnValue(true);
            }
        }
    }
}
