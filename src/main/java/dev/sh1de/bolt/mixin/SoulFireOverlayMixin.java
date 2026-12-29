package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ScreenEffectRenderer.class)
public abstract class SoulFireOverlayMixin {
    private static final SpriteId BOLT_SOUL_FIRE = new SpriteId(
            TextureAtlas.LOCATION_BLOCKS,
            Identifier.fromNamespaceAndPath("minecraft", "block/soul_fire_1")
    );

    @ModifyArg(
            method = "submit",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/resources/model/sprite/SpriteGetter;get(Lnet/minecraft/client/resources/model/sprite/SpriteId;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            ),
            index = 0
    )
    private SpriteId bolt$useSoulFireOverlay(SpriteId original) {
        pl.smpessentials.module.Module active = pl.smpessentials.feature.Previews.active();
        boolean previewSoulFire = active != null && "meld_soul_fire_visuals".equals(active.id);
        return BOLTClient.soulFireVisualsEnabled && (BOLTClient.soulFireBurning || previewSoulFire)
                ? BOLT_SOUL_FIRE : original;
    }
}
