package dev.sh1de.bolt.waypoints;

import dev.sh1de.bolt.gui.MeldRoundedGui;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Renders clean floating 3D-projected Shade Waypoints:
 * compact colorful symbol badge above stacked Name / XXm distance (no comma/dot, no lines by default).
 * Uses MC 26.3's native Camera.getViewRotationProjectionMatrix(...) for exact projection.
 */
public final class ShadeWaypointRenderer {
    private static final float CLOSE_HIDE_DIST = 2.5f;
    private static final Matrix4f VP_MATRIX = new Matrix4f();

    private ShadeWaypointRenderer() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!ShadeWaypoints.isEnabled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gui.screen() != null) return;
        if (mc.gui.hud.isHidden()) return;

        List<ShadeWaypoint> list = ShadeWaypoints.snapshotForRender();
        if (list.isEmpty()) return;

        Camera camera = mc.gameRenderer.mainCamera();
        if (camera == null) return;

        int guiW = graphics.guiWidth();
        int guiH = graphics.guiHeight();
        Vec3 camPos = camera.position();
        Vector3fc forward = camera.forwardVector();
        camera.getViewRotationProjectionMatrix(VP_MATRIX);
        String dim = ShadeWaypoints.currentDimension(mc);

        double maxDist = ShadeWaypoints.maxDistance != null ? ShadeWaypoints.maxDistance.value : 512.0;
        boolean showDist = ShadeWaypoints.showDistance == null || ShadeWaypoints.showDistance.value;
        boolean showBeam = ShadeWaypoints.showBeam != null && ShadeWaypoints.showBeam.value;
        float userScale = ShadeWaypoints.markerScale != null ? (float) ShadeWaypoints.markerScale.value : 1.0f;
        Font font = mc.font;

        for (int i = 0; i < list.size(); i++) {
            ShadeWaypoint wp = list.get(i);
            if (!wp.enabled || !dim.equals(wp.dimension)) continue;

            double wx = wp.x + 0.5;
            double wy = wp.y + 1.2;
            double wz = wp.z + 0.5;
            double dx = wx - camPos.x;
            double dy = wy - camPos.y;
            double dz = wz - camPos.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist < CLOSE_HIDE_DIST || dist > maxDist) continue;

            if (showBeam) {
                drawBeam(graphics, camPos, forward, wp.x + 0.5, wp.y - 2.0, wp.y + 42.0, wp.z + 0.5,
                        wp.color, guiW, guiH, dist);
            }

            double dot = dx * forward.x() + dy * forward.y() + dz * forward.z();
            if (dot <= 0.1) continue;

            Vector3f ndc = VP_MATRIX.transformProject((float) dx, (float) dy, (float) dz, new Vector3f());
            if (!Float.isFinite(ndc.x) || !Float.isFinite(ndc.y) || ndc.z < -1.0f || ndc.z > 1.0f) continue;

            float sx = (ndc.x + 1.0f) * 0.5f * guiW;
            float sy = (1.0f - ndc.y) * 0.5f * guiH;
            if (sx < -64 || sx > guiW + 64 || sy < -64 || sy > guiH + 64) continue;

            float distScale = Mth.clamp(1.10f - (float) (dist / Math.max(120.0, maxDist * 1.1)) * 0.32f, 0.75f, 1.08f);
            float scale = Mth.clamp(distScale * userScale, 0.5f, 1.8f);
            int rgb = wp.color & 0x00FFFFFF;

            int badgeSize = 13;
            int nameW = font.width(wp.name);
            String distText = showDist ? (Math.round(dist) + "m") : "";
            int distW = distText.isEmpty() ? 0 : font.width(distText);

            Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(sx, sy);
            pose.scale(scale, scale);

            MeldRoundedGui.roundedPanel(graphics, -badgeSize / 2, -badgeSize - 2, badgeSize, badgeSize, 3,
                    0xCC111622, 0xEE000000 | rgb);
            MeldRoundedGui.roundedFill(graphics, -badgeSize / 2 + 2, -badgeSize, badgeSize - 4, badgeSize - 4,
                    2, 0xCC000000 | rgb);
            graphics.centeredText(font, wp.symbol, 0, -badgeSize + 1, 0xFFFFFFFF);

            int nw = nameW + 8;
            graphics.fill(-nw / 2, 0, nw / 2, 11, 0xB8000000 | rgb);
            graphics.centeredText(font, wp.name, 0, 2, 0xFFFFFFFF);

            if (!distText.isEmpty()) {
                int dw = distW + 8;
                graphics.fill(-dw / 2, 11, dw / 2, 22, 0x88000000);
                graphics.centeredText(font, distText, 0, 13, 0xFFFFFFFF);
            }

            pose.popMatrix();
        }
    }

    private static void drawBeam(GuiGraphicsExtractor graphics, Vec3 camPos, Vector3fc forward,
                                 double x, double yBottom, double yTop, double z,
                                 int color, int guiW, int guiH, double dist) {
        double bx = x - camPos.x;
        double bz = z - camPos.z;
        double by0 = yBottom - camPos.y;
        double by1 = yTop - camPos.y;

        double dot0 = bx * forward.x() + by0 * forward.y() + bz * forward.z();
        double dot1 = bx * forward.x() + by1 * forward.y() + bz * forward.z();
        if (dot0 <= 0.2 || dot1 <= 0.2) return;

        Vector3f n0 = VP_MATRIX.transformProject((float) bx, (float) by0, (float) bz, new Vector3f());
        Vector3f n1 = VP_MATRIX.transformProject((float) bx, (float) by1, (float) bz, new Vector3f());
        if (!Float.isFinite(n0.x) || !Float.isFinite(n0.y) || !Float.isFinite(n1.x) || !Float.isFinite(n1.y)) return;

        int x0 = Math.round((n0.x + 1.0f) * 0.5f * guiW);
        int y0 = Math.round((1.0f - n0.y) * 0.5f * guiH);
        int y1 = Math.round((1.0f - n1.y) * 0.5f * guiH);
        int top = Math.max(-10, Math.min(y0, y1));
        int bot = Math.min(guiH + 10, Math.max(y0, y1));
        if (bot - top < 2 || x0 < -16 || x0 > guiW + 16) return;

        int alpha = Mth.clamp((int) Math.round(72 - dist * 0.06), 24, 72);
        int outer = ((alpha / 2) << 24) | (color & 0x00FFFFFF);
        int core = (alpha << 24) | (color & 0x00FFFFFF);
        graphics.fill(x0 - 2, top, x0 + 3, bot, outer);
        graphics.fill(x0, top, x0 + 1, bot, core);
    }
}
