package dev.sh1de.bolt.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.sh1de.bolt.client.MeldNametagLogoAccess;
import dev.sh1de.bolt.client.MeldNametagLogoRenderer;
import dev.sh1de.bolt.client.MeldSelfNametagHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Handles server-side Display.TextDisplay nametags (e.g. Minemen): suppresses local player's
 * self nametag when Hide Self Nametag is ON, extends the matched username line width with
 * plain ASCII space padding so the background covers Shade's logo, and renders the logo inside.
 */
@Mixin(value = DisplayRenderer.TextDisplayRenderer.class, priority = 5000)
abstract class MeldSelfTextDisplayMixin {
    @Shadow @Final private Font font;

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Display$TextDisplay;Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void meld$processSelfTextDisplay(Display.TextDisplay entity, TextDisplayEntityRenderState state,
                                             float tickDelta, CallbackInfo ci) {
        MeldNametagLogoAccess access = (MeldNametagLogoAccess) state;
        access.meld$setHasShadeLogo(false);
        access.meld$setShadeLogoLine(-1);
        access.meld$setShadePadWidth(0);

        Component text = state.textRenderState != null ? state.textRenderState.text() : entity.getText();
        if (MeldSelfNametagHelper.shouldHideServerSelfTag(entity, text, entity.getCustomName())) {
            state.textRenderState = null;
            state.cachedInfo = null;
            state.nameTag = null;
            state.scoreText = null;
            return;
        }
        if (state.cachedInfo == null) {
            return;
        }
        List<Display.TextDisplay.CachedLine> lines = state.cachedInfo.lines();
        for (int i = 0; i < lines.size(); i++) {
            String plainLine = MeldSelfNametagHelper.toPlainString(lines.get(i).contents());
            if (MeldSelfNametagHelper.matchesTrackedPlayerLine(entity, plainLine)) {
                String pad = MeldNametagLogoRenderer.nametagPadding(this.font);
                int padW = this.font.width(pad);
                Display.TextDisplay.CachedLine orig = lines.get(i);
                FormattedCharSequence paddedSeq = FormattedCharSequence.composite(
                        FormattedCharSequence.forward(pad, Style.EMPTY),
                        orig.contents());
                Display.TextDisplay.CachedLine widened =
                        new Display.TextDisplay.CachedLine(paddedSeq, orig.width() + padW);
                List<Display.TextDisplay.CachedLine> updated = new ArrayList<>(lines);
                updated.set(i, widened);
                state.cachedInfo = new Display.TextDisplay.CachedInfo(
                        updated, Math.max(state.cachedInfo.width(), widened.width()));
                access.meld$setShadeLogoLine(i);
                break;
            }
        }
    }

    @Inject(
            method = "submitInner(Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V",
            at = @At("TAIL")
    )
    private void meld$submitTextDisplayShadeLogo(TextDisplayEntityRenderState state, PoseStack poseStack,
                                                 SubmitNodeCollector collector, int lightCoords,
                                                 float partialTicks, CallbackInfo ci) {
        if (state.cachedInfo == null || state.textRenderState == null
                || !(state instanceof MeldNametagLogoAccess access)) {
            return;
        }
        int matchedIndex = access.meld$getShadeLogoLine();
        List<Display.TextDisplay.CachedLine> lines = state.cachedInfo.lines();
        if (matchedIndex < 0 || matchedIndex >= lines.size()) {
            return;
        }

        byte opacityByte = (byte) state.textRenderState.textOpacity().get(partialTicks);
        int alpha = opacityByte & 0xFF;
        if (alpha < 4) {
            return;
        }
        int argbColor = (alpha << 24) | 0x00FFFFFF;

        byte flags = state.textRenderState.flags();
        boolean seeThrough = (flags & 2) != 0;
        Display.TextDisplay.Align align = Display.TextDisplay.getAlign(flags);
        int totalWidth = state.cachedInfo.width();
        Display.TextDisplay.CachedLine line = lines.get(matchedIndex);

        float lineX = switch (align) {
            case LEFT -> 0.0f;
            case RIGHT -> (float) (totalWidth - line.width());
            case CENTER -> totalWidth / 2.0f - line.width() / 2.0f;
        };
        float lineY = matchedIndex * (float) (this.font.lineHeight + 1);

        MeldNametagLogoRenderer.submitTextDisplayLineLogo(
                this.font, poseStack, collector, lineX, lineY, seeThrough, argbColor, lightCoords);
    }
}
