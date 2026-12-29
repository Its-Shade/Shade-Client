package dev.sh1de.bolt.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Recolors the bundled HUD editor's hover, snap-guide, locked-HUD outlines, and gear icon. */
@Mixin(targets = "pl.smpessentials.gui.EditorScreen", remap = false)
abstract class MeldHudEditorPaletteMixin {
    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -11559425), require = 0)
    private int meld$hudHoverOutline(int original) { return 0xFFF4F4F5; }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -43521), require = 0)
    private int meld$hudSnapGuide(int original) { return 0xFFA1A1AA; }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -9803158), require = 0)
    private int meld$hudLockedOutline(int original) { return 0xFF71717A; }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -1862270977), require = 0)
    private int meld$hudEditorBox(int original) { return 0x00141417; }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 542088703), require = 0)
    private int meld$hudEditorHoverFill(int original) { return 0x4027272A; }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 1615830527), require = 0)
    private int meld$hudEditorGuide(int original) { return 0x80F4F4F5; }
}
