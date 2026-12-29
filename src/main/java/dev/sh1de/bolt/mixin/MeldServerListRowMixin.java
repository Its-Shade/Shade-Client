package dev.sh1de.bolt.mixin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ensures non-SpriteIconButton square buttons (such as UkuLib's UkuButton) are included
 * when SMP Essentials centers the pause-menu icon row and appends Server List.
 */
@Mixin(targets = "pl.smpessentials.feature.ServerListButton", remap = false)
abstract class MeldServerListRowMixin {
    @Inject(method = "iconRow", at = @At("HEAD"), cancellable = true)
    private static void meld$includeAllSquarePauseButtons(Screen screen, CallbackInfoReturnable<List<AbstractWidget>> cir) {
        List<AbstractWidget> candidates = new ArrayList<>();
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget.visible && widget.getWidth() > 0 && widget.getWidth() <= 24
                    && widget.getHeight() > 0 && widget.getHeight() <= 24) {
                candidates.add(widget);
            }
        }
        List<AbstractWidget> bestRow = new ArrayList<>();
        for (AbstractWidget base : candidates) {
            List<AbstractWidget> sameY = new ArrayList<>();
            for (AbstractWidget other : candidates) {
                if (other.getY() == base.getY()) {
                    sameY.add(other);
                }
            }
            if (sameY.size() > bestRow.size()) {
                bestRow = sameY;
            }
        }
        bestRow.sort(Comparator.comparingInt(AbstractWidget::getX));
        cir.setReturnValue(bestRow);
    }
}
