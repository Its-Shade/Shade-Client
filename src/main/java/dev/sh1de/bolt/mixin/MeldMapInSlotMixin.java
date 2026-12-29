package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Meld integration of Map In Slot (Crec0, MIT).
 * The module state gates the feature without registering a second Fabric mod.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class MeldMapInSlotMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    public abstract Matrix3x2fStack pose();

    @Shadow
    public abstract void map(MapRenderState mapRenderState);

    @Unique
    private final MapRenderState meld$mapRenderState = new MapRenderState();

    @Inject(
            method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("HEAD")
    )
    private void meld$drawMapInSlot(Font font, ItemStack itemStack, int x, int y,
                                    String countText, CallbackInfo ci) {
        if (!BOLTClient.mapInSlotEnabled || !itemStack.is(Items.FILLED_MAP)
                || this.minecraft.level == null) {
            return;
        }

        var mapId = itemStack.get(DataComponents.MAP_ID);
        if (mapId == null) return;

        var savedData = MapItem.getSavedData(mapId, this.minecraft.level);
        if (savedData == null) return;

        Matrix3x2fStack pose = this.pose();
        pose.pushMatrix();
        try {
            pose.translate(x, y);
            pose.scale(0.125F, 0.125F);
            this.minecraft.getMapRenderer().extractRenderState(mapId, savedData, this.meld$mapRenderState);
            this.map(this.meld$mapRenderState);
        } finally {
            pose.popMatrix();
        }
    }
}
