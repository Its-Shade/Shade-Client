package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sh1de.bolt.gui.MeldRoundedGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.smpessentials.gui.EditorScreen;
import pl.smpessentials.gui.Theme;
import pl.smpessentials.module.HudModule;

/** Adds center-axis snap guides, arrow nudging (1px/10px), R reset, G grid overlay, and unified top instructions. */
@Mixin(value = EditorScreen.class, remap = false)
abstract class MeldHudEditorSnapNudgeMixin extends Screen {
    @Shadow public HudModule dragging;
    @Shadow public boolean resizing;
    @Shadow public int[] guideX;
    @Shadow public int[] guideY;

    @Unique private HudModule selectedHud;
    @Unique private long nudgeGuideUntilNanos;
    @Unique private boolean showGrid;

    protected MeldHudEditorSnapNudgeMixin(Component title) { super(title); }

    @ModifyConstant(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            constant = @Constant(intValue = 1879048192), require = 0)
    private int meld$hideDefaultHelpBox(int original) { return 0; }

    @ModifyConstant(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            constant = @Constant(stringValue = "Drag to move, drag the corner or scroll to resize"), require = 0)
    private String meld$hideDefaultHelpLine1(String original) { return ""; }

    @ModifyConstant(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            constant = @Constant(stringValue = "Click the gear on an element for its settings"), require = 0)
    private String meld$hideDefaultHelpLine2(String original) { return ""; }

    @Inject(method = "mouseClicked", at = @At("TAIL"))
    private void meld$selectHudOnClick(MouseButtonEvent event, boolean doubleClick,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (this.dragging != null) {
            selectedHud = this.dragging;
        } else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && !cir.getReturnValue()) {
            selectedHud = null;
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void meld$editorShortcuts(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        int input = event.input();
        if (input == InputConstants.KEY_G) {
            showGrid = !showGrid;
            cir.setReturnValue(true);
            return;
        }
        if (selectedHud == null || !selectedHud.enabled || selectedHud.locked()) return;
        if (input == InputConstants.KEY_R) {
            selectedHud.resetPosition();
            nudgeGuideUntilNanos = System.nanoTime() + 1_200_000_000L;
            cir.setReturnValue(true);
            return;
        }
        int step = event.hasShiftDown() ? 10 : 1;
        int dx = 0;
        int dy = 0;
        if (event.isLeft()) dx -= step;
        if (event.isRight()) dx += step;
        if (event.isUp()) dy -= step;
        if (event.isDown()) dy += step;
        if (dx == 0 && dy == 0) return;

        int nx = selectedHud.left(this.width, true) + dx;
        int ny = selectedHud.top(this.height, true) + dy;
        selectedHud.moveTo(nx, ny, this.width, this.height, true);
        nudgeGuideUntilNanos = System.nanoTime() + 1_200_000_000L;
        cir.setReturnValue(true);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"))
    private void meld$drawGuidesGridAndSelection(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                 float delta, CallbackInfo ci) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        if (showGrid) {
            for (int x = 16; x < this.width; x += 16) {
                graphics.fill(x, 0, x + 1, this.height, 0x16FFFFFF);
            }
            for (int y = 16; y < this.height; y += 16) {
                graphics.fill(0, y, this.width, y + 1, 0x16FFFFFF);
            }
            graphics.fill(centerX, 0, centerX + 1, this.height, 0x447CC8FF);
            graphics.fill(0, centerY, this.width, centerY + 1, 0x447CC8FF);
        }

        boolean drawCenterX = false;
        boolean drawCenterY = false;

        if (dragging != null && !resizing) {
            if (guideX != null && guideX[0] == centerX) drawCenterX = true;
            if (guideY != null && guideY[0] == centerY) drawCenterY = true;
        }
        boolean nudging = selectedHud != null && System.nanoTime() < nudgeGuideUntilNanos;
        String selLine = null;
        if (selectedHud != null && selectedHud.enabled && !selectedHud.locked()) {
            int sx = selectedHud.left(this.width, true);
            int sy = selectedHud.top(this.height, true);
            int sw = selectedHud.scaledWidth(true);
            int sh = selectedHud.scaledHeight(true);

            if (nudging) {
                if (sx == centerX || sx + sw / 2 == centerX || sx + sw == centerX) drawCenterX = true;
                if (sy == centerY || sy + sh / 2 == centerY || sy + sh == centerY) drawCenterY = true;
            }
            if (dragging == null) {
                Theme.outline(graphics, sx - 1, sy - 1, sw + 2, sh + 2, 0xDD7CC8FF);
            }
            selLine = selectedHud.name + "  (" + sx + ", " + sy + ")" + (showGrid ? "  •  Grid: ON" : "");
        } else if (showGrid) {
            selLine = "Grid: ON";
        }

        if (drawCenterX) {
            graphics.fill(centerX, 0, centerX + 1, this.height, 0xCC7CC8FF);
        }
        if (drawCenterY) {
            graphics.fill(0, centerY, this.width, centerY + 1, 0xCC7CC8FF);
        }

        // Unified translucent Meld instruction card at top-center (replaces SMP's gray box & bottom pill)
        String l1 = "Drag to move, drag the corner or scroll to resize";
        String l2 = "Click the gear on an element for its settings";
        String l3 = "Arrows: 1px  •  Shift+Arrows: 10px  •  R: Reset  •  G: Grid";
        int maxW = Math.max(Math.max(this.font.width(l1), this.font.width(l2)), this.font.width(l3));
        if (selLine != null) {
            maxW = Math.max(maxW, this.font.width(selLine));
        }
        int boxW = maxW + 18;
        int boxH = selLine != null ? 49 : 38;
        int boxX = centerX - boxW / 2;
        int boxY = 8;
        MeldRoundedGui.roundedPanel(graphics, boxX, boxY, boxW, boxH, 6, 0xAA11141B, 0x775F697D);
        graphics.centeredText(this.font, l1, centerX, boxY + 5, 0xFFD0D6E2);
        graphics.centeredText(this.font, l2, centerX, boxY + 15, 0xFFD0D6E2);
        graphics.centeredText(this.font, l3, centerX, boxY + 25, 0xFFB8E2FF);
        if (selLine != null) {
            graphics.centeredText(this.font, selLine, centerX, boxY + 36, 0xFF7CE8A8);
        }
    }
}
