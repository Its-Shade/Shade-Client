package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldNametagLogoAccess;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Stores per-frame Shade nametag logo flags directly on EntityRenderState. */
@Mixin(EntityRenderState.class)
abstract class MeldEntityRenderStateMixin implements MeldNametagLogoAccess {
    @Unique
    private boolean meld$hasShadeLogo;
    @Unique
    private int meld$shadeLogoLine = -1;
    @Unique
    private int meld$shadePadWidth;

    @Override
    public boolean meld$hasShadeLogo() {
        return this.meld$hasShadeLogo;
    }

    @Override
    public void meld$setHasShadeLogo(boolean hasLogo) {
        this.meld$hasShadeLogo = hasLogo;
    }

    @Override
    public int meld$getShadeLogoLine() {
        return this.meld$shadeLogoLine;
    }

    @Override
    public void meld$setShadeLogoLine(int lineIndex) {
        this.meld$shadeLogoLine = lineIndex;
    }

    @Override
    public int meld$getShadePadWidth() {
        return this.meld$shadePadWidth;
    }

    @Override
    public void meld$setShadePadWidth(int padWidth) {
        this.meld$shadePadWidth = padWidth;
    }
}
