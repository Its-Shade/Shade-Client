package dev.sh1de.bolt.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes a widget's tooltip holder so Meld preserves vanilla disabled-button tooltips. */
@Mixin(AbstractWidget.class)
public interface MeldWidgetTooltipAccessor {
    @Accessor("tooltip")
    WidgetTooltipHolder meld$getTooltipHolder();
}
