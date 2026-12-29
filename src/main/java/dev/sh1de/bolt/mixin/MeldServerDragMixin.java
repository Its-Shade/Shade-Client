package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sh1de.bolt.client.MeldServerListExtras;
import java.util.List;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Handles live drag-and-drop server row reordering inside ServerSelectionList without re-pinging entries. */
@Mixin(AbstractContainerWidget.class)
abstract class MeldServerDragMixin {
    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void meld$dragServerRow(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerSelectionList list)) return;
        if (MeldServerListExtras.dragData == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;

        double y = event.y();
        MeldServerListExtras.dragCurrentY = y;
        if (!MeldServerListExtras.dragActive) {
            if (Math.abs(y - MeldServerListExtras.dragStartY) < 4.0) {
                cir.setReturnValue(true);
                return;
            }
            MeldServerListExtras.dragActive = true;
        }

        // Smooth edge auto-scroll when dragging near top or bottom of list
        if (y < list.getY() + 20) {
            list.setScrollAmount(list.scrollAmount() - 6.0);
        } else if (y > list.getBottom() - 20) {
            list.setScrollAmount(list.scrollAmount() + 6.0);
        }

        MeldServerSelectionListAccessor acc = (MeldServerSelectionListAccessor) list;
        JoinMultiplayerScreen screen = acc.meld$getScreen();
        ServerList servers = screen.getServers();
        List<ServerSelectionList.OnlineServerEntry> online = acc.meld$getOnlineServers();
        int count = Math.min(servers.size(), online.size());
        if (count <= 1) {
            cir.setReturnValue(true);
            return;
        }

        int from = MeldServerListExtras.indexOf(servers, MeldServerListExtras.dragData);
        if (from < 0 || from >= count) {
            MeldServerListExtras.clearDrag();
            return;
        }

        int target = count - 1;
        for (int i = 0; i < count; i++) {
            int mid = (list.getRowTop(i) + list.getRowBottom(i)) / 2;
            if (y < mid) {
                target = i;
                break;
            }
        }

        if (target != from) {
            MeldServerListExtras.moveServerNoSave(servers, from, target);
            MeldServerListExtras.moveEntry(online, from, target);
            acc.meld$refreshEntries();
            list.setSelected(online.get(target));
            MeldServerListExtras.dragFromIndex = target;
            MeldServerListExtras.dragDirty = true;
        }

        cir.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void meld$releaseServerRow(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerSelectionList list)) return;
        if (MeldServerListExtras.dragData == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;

        JoinMultiplayerScreen screen = ((MeldServerSelectionListAccessor) list).meld$getScreen();
        MeldServerListExtras.finishDrag(screen.getServers());
    }
}
