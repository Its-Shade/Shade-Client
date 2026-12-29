package dev.sh1de.bolt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Renders the crisp white Shade logo texture inside space-reserved nametag padding
 * directly beside the username (inside the dark nametag background box), balanced cleanly
 * between Essential's outer icon and the username on vanilla servers.
 */
public final class MeldNametagLogoRenderer {
    public static final Identifier SHADE_LOGO =
            Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/title/shade_logo.png");
    public static final boolean ESSENTIAL_LOADED = MeldEssentialCompat.isInstalled();

    private static final float NAMETAG_LOGO_SIZE = 7.0f;
    private static final float ENTITY_INNER_GAP = 0.5f;
    private static final float ESSENTIAL_INNER_GAP = -0.2f;
    private static final float HOLOGRAM_INNER_GAP = 1.0f;
    private static final float QUAD_Z_OFFSET = 0.002f;

    private MeldNametagLogoRenderer() {
    }

    public static String nametagPadding(@Nullable Font font) {
        if (font == null) {
            return "  ";
        }
        if (font.width("  ") >= 8) {
            return "  ";
        }
        if (font.width("   ") >= 8) {
            return "   ";
        }
        return "    ";
    }

    /**
     * Plain ASCII space padding Component without any custom fonts or glyphs.
     * Reserves ~10px on vanilla player tags when Essential is loaded so Shade sits equally
     * distanced between Essential's outer icon and the username, or ~8px without Essential.
     */
    public static Component nametagPaddingComponent(@Nullable Font font, boolean extraLeftClearance) {
        int targetPx = extraLeftClearance ? 10 : 8;
        if (font == null) {
            return extraLeftClearance
                    ? Component.literal("  ").withStyle(Style.EMPTY.withBold(true))
                    : Component.literal("  ");
        }
        if (extraLeftClearance) {
            Component boldTwo = Component.literal("  ").withStyle(Style.EMPTY.withBold(true));
            if (font.width(boldTwo) >= targetPx) {
                return boldTwo;
            }
            if (font.width("   ") >= targetPx) {
                return Component.literal("   ");
            }
            return Component.literal("   ").withStyle(Style.EMPTY.withBold(true));
        }
        return Component.literal(nametagPadding(font));
    }

    public static void submitEntityNametagLogo(EntityRenderState state, PoseStack poseStack,
                                               SubmitNodeCollector collector, CameraRenderState cameraState,
                                               int yOffset) {
        if (state == null || state.nameTag == null || state.nameTagAttachment == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc != null ? mc.font : null;
        if (font == null) {
            return;
        }

        float textLeftX = -font.width(state.nameTag) / 2.0f;
        int padW = (state instanceof MeldNametagLogoAccess access && access.meld$getShadePadWidth() > 0)
                ? access.meld$getShadePadWidth()
                : font.width(nametagPadding(font));
        float innerGap = (ESSENTIAL_LOADED && state instanceof AvatarRenderState)
                ? ESSENTIAL_INNER_GAP
                : ENTITY_INNER_GAP;
        float leftX = textLeftX + Math.max(0.0f, padW - NAMETAG_LOGO_SIZE - innerGap);
        float topY = (float) yOffset + 0.5f;

        float bgOpacity = mc.options != null ? mc.options.getBackgroundOpacity(0.25f) : 0.25f;
        float fadedAlpha = Math.max(0.5f, (bgOpacity + 0.75f) * 0.5f);
        int fadedColor = ARGB.color(fadedAlpha, -1);
        int emittedLight = LightCoordsUtil.lightCoordsWithEmission(state.lightCoords, 2);

        poseStack.pushPose();
        poseStack.translate(state.nameTagAttachment.x, state.nameTagAttachment.y + 0.5, state.nameTagAttachment.z);
        poseStack.rotate(cameraState.orientation);
        poseStack.scale(0.025f, -0.025f, 0.025f);

        if (!state.isDiscrete) {
            submitQuad(poseStack, collector, RenderTypes.textPolygonOffset(SHADE_LOGO),
                    leftX, topY, NAMETAG_LOGO_SIZE, 0xFFFFFFFF, emittedLight);
            submitQuad(poseStack, collector, RenderTypes.textSeeThrough(SHADE_LOGO),
                    leftX, topY, NAMETAG_LOGO_SIZE, fadedColor, emittedLight);
        } else {
            submitQuad(poseStack, collector, RenderTypes.textPolygonOffset(SHADE_LOGO),
                    leftX, topY, NAMETAG_LOGO_SIZE, fadedColor, state.lightCoords);
        }

        poseStack.popPose();
    }

    public static void submitTextDisplayLineLogo(Font font, PoseStack poseStack, SubmitNodeCollector collector,
                                                 float lineX, float lineY, boolean seeThrough,
                                                 int argbColor, int lightCoords) {
        int padW = font != null ? font.width(nametagPadding(font)) : 8;
        float leftX = lineX + Math.max(0.0f, padW - NAMETAG_LOGO_SIZE - HOLOGRAM_INNER_GAP);
        float topY = lineY + 0.5f;
        RenderType renderType = seeThrough
                ? RenderTypes.textSeeThrough(SHADE_LOGO)
                : RenderTypes.textPolygonOffset(SHADE_LOGO);
        submitQuad(poseStack, collector, renderType,
                leftX, topY, NAMETAG_LOGO_SIZE, argbColor, lightCoords);
    }

    private static void submitQuad(PoseStack poseStack, SubmitNodeCollector collector, RenderType renderType,
                                   float x, float y, float size, int color, int light) {
        float x1 = x + size;
        float y1 = y + size;
        collector.submitCustomGeometry(poseStack, renderType, (PoseStack.Pose pose, VertexConsumer consumer) -> {
            Matrix4f mat = pose.pose();
            consumer.addVertex(mat, x, y, QUAD_Z_OFFSET).setColor(color).setUv(0.0f, 0.0f).setLight(light);
            consumer.addVertex(mat, x, y1, QUAD_Z_OFFSET).setColor(color).setUv(0.0f, 1.0f).setLight(light);
            consumer.addVertex(mat, x1, y1, QUAD_Z_OFFSET).setColor(color).setUv(1.0f, 1.0f).setLight(light);
            consumer.addVertex(mat, x1, y, QUAD_Z_OFFSET).setColor(color).setUv(1.0f, 0.0f).setLight(light);
        });
    }
}
