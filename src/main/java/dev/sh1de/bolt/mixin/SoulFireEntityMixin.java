package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.renderer.feature.FlameFeatureRenderer;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(FlameFeatureRenderer.class)
public abstract class SoulFireEntityMixin {
    private static final SpriteId BOLT_SOUL_FIRE_0 = new SpriteId(
            TextureAtlas.LOCATION_BLOCKS,
            Identifier.fromNamespaceAndPath("minecraft", "block/soul_fire_0")
    );
    private static final SpriteId BOLT_SOUL_FIRE_1 = new SpriteId(
            TextureAtlas.LOCATION_BLOCKS,
            Identifier.fromNamespaceAndPath("minecraft", "block/soul_fire_1")
    );

    @ModifyArg(
            method = "buildGroup",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/resources/model/sprite/AtlasManager;get(Lnet/minecraft/client/resources/model/sprite/SpriteId;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            ),
            index = 0,
            require = 2
    )
    private SpriteId bolt$useSoulFireForEntityFlames(SpriteId original) {
        if (!BOLTClient.soulFireVisualsEnabled || !BOLTClient.soulFireBurning) {
            return original;
        }
        if (original.equals(ModelBakery.FIRE_0)) {
            return BOLT_SOUL_FIRE_0;
        }
        if (original.equals(ModelBakery.FIRE_1)) {
            return BOLT_SOUL_FIRE_1;
        }
        return original;
    }
}
