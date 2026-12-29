package dev.sh1de.bolt.gui;

import dbrighthd.elytratrails.config.ClientConfig;
import dbrighthd.elytratrails.config.ConfigManager;
import dev.sh1de.bolt.client.BOLTClient;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;
import uwu.terex.client.config.GlowConfig;
import uwu.terex.client.config.PulseEngine;

/**
 * Live Meld-styled visual previews for module settings.
 * Works both in-world (paired with SMP's 3D FramePreview where applicable) and on the TitleScreen.
 */
public final class MeldModulePreviews {
    private static final Identifier TEX_DEBRIS_SIDE = Identifier.withDefaultNamespace("textures/block/ancient_debris_side.png");
    private static final Identifier TEX_DEBRIS_TOP = Identifier.withDefaultNamespace("textures/block/ancient_debris_top.png");
    private static final Identifier TEX_NETHERRACK = Identifier.withDefaultNamespace("textures/block/netherrack.png");
    private static final Identifier TEX_WATER_STILL = Identifier.withDefaultNamespace("textures/block/water_still.png");
    private static final Identifier TEX_LAVA_STILL = Identifier.withDefaultNamespace("textures/block/lava_still.png");
    private static final Identifier TEX_KELP = Identifier.withDefaultNamespace("textures/block/kelp.png");
    private static final Identifier TEX_SAND = Identifier.withDefaultNamespace("textures/block/sand.png");
    private static final Identifier TEX_OBSIDIAN = Identifier.withDefaultNamespace("textures/block/obsidian.png");
    private static final Identifier TEX_POWDER_SNOW = Identifier.withDefaultNamespace("textures/block/powder_snow.png");
    private static final Identifier TEX_FIRE = Identifier.withDefaultNamespace("textures/block/fire_1.png");
    private static final Identifier TEX_SOUL_FIRE = Identifier.withDefaultNamespace("textures/block/soul_fire_1.png");
    private static final Identifier TEX_GRASS_TOP = Identifier.withDefaultNamespace("textures/block/grass_block_top.png");
    private static final Identifier TEX_GRASS_SIDE = Identifier.withDefaultNamespace("textures/block/grass_block_side.png");
    private static final Identifier TEX_DIRT = Identifier.withDefaultNamespace("textures/block/dirt.png");
    private static String hoveredSettingId;

    private static final Set<String> SMP_WORLD_PREVIEW_IDS = Set.of(
            "low_fire", "meld_soul_fire_visuals", "meld_shields", "shield_raise", "side_shield",
            "pumpkin_blur", "clear_fog", "fullbright", "crosshair_addons", "player_hitbox"
    );

    private static final Set<String> SUPPORTED_IDS = Set.of(
            "low_fire", "meld_soul_fire_visuals", "meld_shields", "shield_raise", "side_shield",
            "shield_status", "pumpkin_blur", "meld_glowing_trims", "meld_totem", "meld_totem_pop", "meld_elytra",
            "meld_armor_hud", "clear_water", "clear_lava", "clear_fog",
            "powder_snow", "blue_debris", "saturation", "crosshair_addons", "player_hitbox",
            "block_outline", "fullbright", "meld_map_in_slot",
            "meld_better_f1", "meld_eating_particles", "meld_wind_burst_visuals",
            "meld_no_sign_gui"
    );

    private MeldModulePreviews() {
    }

    public static void setHoveredSetting(String settingId) {
        hoveredSettingId = settingId;
    }

    public static boolean hasPreview(Module module) {
        return module != null && SUPPORTED_IDS.contains(module.id);
    }

    public static boolean usesSmpWorldPreview(Module module) {
        return module != null && SMP_WORLD_PREVIEW_IDS.contains(module.id)
                && Minecraft.getInstance().level != null;
    }

    /** Renders a compact Meld overlay strip beneath SMP's live 3D in-world preview. */
    public static void renderWorldOverlay(GuiGraphicsExtractor graphics, Font font, Module module,
                                          int x, int y, int w, int h) {
        String id = module.id;
        if ("low_fire".equals(id)) {
            String label = Modules.LOW_FIRE_HIDE.value
                    ? "Fire: Hidden"
                    : String.format(Locale.ROOT, "Lowering: %d%%", Math.round(Modules.LOW_FIRE_AMOUNT.value));
            drawFooterBadge(graphics, font, x, y, w, h, label, 0xFFFF9B4A);
        } else if ("meld_soul_fire_visuals".equals(id)) {
            String label = BOLTClient.soulFireVisualsEnabled ? "Soul Fire: ON" : "Vanilla Fire";
            drawFooterBadge(graphics, font, x, y, w, h, label, BOLTClient.soulFireVisualsEnabled ? 0xFF7BE8FF : 0xFFFFB266);
        } else if ("pumpkin_blur".equals(id)) {
            String label = String.format(Locale.ROOT, "Blur Opacity: %d%%", Math.round(Modules.PUMPKIN_BLUR_OPACITY.value));
            drawFooterBadge(graphics, font, x, y, w, h, label, 0xFFFFA83A);
        } else if ("clear_fog".equals(id)) {
            drawFooterBadge(graphics, font, x, y, w, h,
                    Modules.CLEAR_FOG.enabled ? "Clear Fog: ON" : "Vanilla Fog", 0xFF8CEBFF);
        } else if ("fullbright".equals(id)) {
            drawFooterBadge(graphics, font, x, y, w, h,
                    Modules.FULLBRIGHT.enabled ? "Gamma Boost: ON" : "Vanilla Lighting", 0xFFFFE57A);
        } else if ("crosshair_addons".equals(id)) {
            drawFooterBadge(graphics, font, x, y, w, h,
                    "Crosshair Gap: " + Math.round(Modules.CROSSHAIR_GAP.value) + "px", 0xFFD9E2F2);
        } else if ("player_hitbox".equals(id)) {
            drawFooterBadge(graphics, font, x, y, w, h,
                    Modules.PLAYER_HITBOX_HIDE_LINES.value ? "Hitbox: Box Only" : "Hitbox: Box + Eye Line", 0xFFD9E2F2);
        }
    }

    /** Shared Meld translucent preview card frame with header pill (used by cards and world previews). */
    public static void drawLivePreviewFrame(GuiGraphicsExtractor graphics, Font font,
                                            int x, int y, int w, int h, String title) {
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 8, 0xAA141417, 0x99F4F4F5);
        MeldRoundedGui.roundedPanel(graphics, x + 6, y + 6, w - 12, 16, 5, 0x8818181B, 0x5552525B);
        MeldRoundedGui.roundedFill(graphics, x + 11, y + 11, 5, 5, 2, 0xFFF4F4F5);
        graphics.text(font, title, x + 20, y + 10, 0xFFF4F4F5, false);
    }

    /** Renders a full Meld translucent preview card for modules without an active 3D world frame. */
    public static void renderCard(GuiGraphicsExtractor graphics, Font font, Module module,
                                  int x, int y, int w, int h) {
        if (module == null || w < 80 || h < 80) return;

        if ("meld_glowing_trims".equals(module.id)) {
            drawGlowingTrimsPreview(graphics, font, x, y, w, h, GlowConfig.getInstance());
            return;
        }

        drawLivePreviewFrame(graphics, font, x, y, w, h, "Live Preview");

        int vx = x + 8;
        int vy = y + 27;
        int vw = w - 16;
        int vh = h - 35;
        MeldRoundedGui.roundedPanel(graphics, vx, vy, vw, vh, 6, 0xCC0D1016, 0x66495264);

        double t = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0;
        switch (module.id) {
            case "low_fire" -> drawFirePreview(graphics, font, vx, vy, vw, vh, t, false);
            case "meld_soul_fire_visuals" -> drawFirePreview(graphics, font, vx, vy, vw, vh, t, true);
            case "meld_shields", "shield_raise", "side_shield", "shield_status" ->
                    drawShieldSchematic(graphics, font, vx, vy, vw, vh, t);
            case "pumpkin_blur" -> drawPumpkinPreview(graphics, font, vx, vy, vw, vh);
            case "meld_totem" -> drawTotemPreview(graphics, font, vx, vy, vw, vh, t);
            case "meld_totem_pop" -> drawTotemPopPreview(graphics, font, vx, vy, vw, vh, t);
            case "meld_elytra" -> drawElytraPreview(graphics, font, vx, vy, vw, vh, t);
            case "meld_armor_hud" -> drawArmorHudPreview(graphics, font, vx, vy, vw, vh);
            case "clear_water" -> drawFluidPreview(graphics, font, vx, vy, vw, vh, t, true);
            case "clear_lava" -> drawFluidPreview(graphics, font, vx, vy, vw, vh, t, false);
            case "clear_fog" -> drawFogPreview(graphics, font, vx, vy, vw, vh);
            case "powder_snow" -> drawPowderSnowPreview(graphics, font, vx, vy, vw, vh);
            case "blue_debris" -> drawBlueDebrisPreview(graphics, font, vx, vy, vw, vh, t);
            case "saturation" -> drawSaturationPreview(graphics, font, vx, vy, vw, vh, t);
            case "crosshair_addons" -> drawCrosshairPreview(graphics, font, vx, vy, vw, vh, t);
            case "player_hitbox" -> drawHitboxPreview(graphics, font, vx, vy, vw, vh);
            case "block_outline" -> drawBlockOutlinePreview(graphics, font, vx, vy, vw, vh);
            case "fullbright" -> drawFullbrightPreview(graphics, font, vx, vy, vw, vh);
            case "meld_map_in_slot" -> drawMapInSlotPreview(graphics, font, vx, vy, vw, vh);
            case "meld_better_f1" -> drawBetterF1Preview(graphics, font, vx, vy, vw, vh, t);
            case "meld_eating_particles" -> drawParticlesComparison(graphics, font, vx, vy, vw, vh, t,
                    BOLTClient.removeEatingParticles, 0xFFD99A4E, "Eating Crumbs");
            case "meld_wind_burst_visuals" -> drawParticlesComparison(graphics, font, vx, vy, vw, vh, t,
                    BOLTClient.removeWindBurstVisuals, 0xFFB8E2FF, "Wind Burst");
            case "meld_no_sign_gui" -> drawNoSignGuiPreview(graphics, font, vx, vy, vw, vh);
            default -> graphics.centeredText(font, module.name, vx + vw / 2, vy + vh / 2 - 4, 0xFF9AA3B5);
        }
    }

    /** Shared live Glowing Trims armor pulse + waveform oscilloscope preview (used by both screens). */
    public static void drawGlowingTrimsPreview(GuiGraphicsExtractor graphics, Font font,
                                               int x, int y, int w, int h, GlowConfig config) {
        MeldRoundedGui.roundedPanel(graphics, x, y, w, h, 8, 0xAA11141B, 0x995F697D);
        MeldRoundedGui.roundedPanel(graphics, x + 6, y + 6, w - 12, 16, 5, 0x881A1F2A, 0x55586274);
        MeldRoundedGui.roundedFill(graphics, x + 11, y + 11, 5, 5, 2, 0xFF5CE1E6);
        graphics.text(font, "Trim Pulse", x + 20, y + 10, 0xFFE8ECF4, false);

        GlowConfig.Preset style = config.style != null ? config.style : new GlowConfig.Preset();
        int packedLight = BOLTClient.glowingTrimsEnabled ? PulseEngine.apply(0) : 0;
        int blockLight = (packedLight >> 4) & 0xF;
        float glow = BOLTClient.glowingTrimsEnabled ? Mth.clamp(blockLight / 15.0f, 0.0f, 1.0f) : 0.0f;

        // Stylized chestplate silhouette with live emissive armor trim lines
        int cx = x + w / 2;
        int cy = y + 32;
        int bodyW = Math.min(54, w - 40);
        int bodyH = Math.min(52, Math.max(36, h - 102));
        int bx = cx - bodyW / 2;
        // Chestplate shoulders + torso
        MeldRoundedGui.roundedPanel(graphics, bx - 9, cy, 12, bodyH * 4 / 10, 3, 0xFF28303E, 0xFF4C5668);
        MeldRoundedGui.roundedPanel(graphics, bx + bodyW - 3, cy, 12, bodyH * 4 / 10, 3, 0xFF28303E, 0xFF4C5668);
        MeldRoundedGui.roundedPanel(graphics, bx, cy, bodyW, bodyH, 4, 0xFF323C4D, 0xFF59657B);

        int glowAlpha = Math.round(60 + glow * 195);
        int trimColor = (glowAlpha << 24) | mixRgb(0x2D5F6E, 0x7FF5FF, glow);
        int haloAlpha = Math.round(glow * 70);
        if (haloAlpha > 4) {
            MeldRoundedGui.roundedFill(graphics, bx - 2, cy - 2, bodyW + 4, bodyH + 4, 6, (haloAlpha << 24) | 0x5CE1E6);
        }
        // Emissive trim pattern
        graphics.fill(bx + 6, cy + 5, bx + bodyW - 6, cy + 8, trimColor);
        graphics.fill(cx - 2, cy + 8, cx + 2, cy + bodyH - 6, trimColor);
        graphics.fill(bx + 6, cy + bodyH - 9, bx + bodyW - 6, cy + bodyH - 6, trimColor);
        graphics.fill(bx + 6, cy + 16, bx + 12, cy + 20, trimColor);
        graphics.fill(bx + bodyW - 12, cy + 16, bx + bodyW - 6, cy + 20, trimColor);

        // Live waveform oscilloscope box
        int graphX = x + 10;
        int graphW = w - 20;
        int graphH = Math.max(24, Math.min(36, h - (cy + bodyH - y) - 36));
        int graphY = y + h - 30 - graphH;
        MeldRoundedGui.roundedPanel(graphics, graphX, graphY, graphW, graphH, 4, 0xCC0D1016, 0x554E586B);

        int samples = Math.max(20, graphW - 8);
        for (int i = 0; i < samples; i++) {
            double p = i / (double) (samples - 1);
            float wave = samplePreviewWave(style, config.mode, p);
            int px = graphX + 4 + i;
            int py = graphY + graphH - 4 - Math.round(wave * (graphH - 8));
            graphics.fill(px, py, px + 1, py + 2, 0xCC6ADDF0);
        }
        // Moving playhead indicator
        double periodMs = Math.max(100.0, style.period);
        double phase = (System.currentTimeMillis() % (long) periodMs) / periodMs;
        int playX = graphX + 4 + (int) Math.round(phase * (samples - 1));
        graphics.fill(playX, graphY + 2, playX + 1, graphY + graphH - 2, 0x88FFFFFF);

        String modeText = (config.mode == null ? "glow" : config.mode).toUpperCase(Locale.ROOT);
        graphics.centeredText(font, modeText + "  •  " + blockLight + "/15",
                x + w / 2, y + h - 22, BOLTClient.glowingTrimsEnabled ? 0xFFA3F5FF : 0xFFFF8888);
        String pInfo = String.format(Locale.ROOT, "%.1fs  %s", style.period / 1000.0f, style.waveform);
        graphics.centeredText(font, pInfo, x + w / 2, y + h - 12, 0xFF9EA8BC);
    }

    private static float samplePreviewWave(GlowConfig.Preset s, String mode, double phase) {
        if ("off".equalsIgnoreCase(mode)) return 0.0f;
        if ("glow".equalsIgnoreCase(mode)) return 1.0f;
        double u = switch (s.asymmetry == null ? "symmetric" : s.asymmetry) {
            case "fast-rise" -> phase < 0.25 ? phase * 2.0 : 0.5 + (phase - 0.25) / 1.5;
            case "slow-rise" -> phase < 0.75 ? phase / 1.5 : 0.5 + (phase - 0.75) * 2.0;
            default -> phase;
        };
        double v = switch (s.waveform == null ? "sin" : s.waveform) {
            case "triangle" -> 1.0 - Math.abs(2.0 * u - 1.0);
            case "sawtooth" -> u;
            case "square" -> u < s.squareDuty ? 1.0 : 0.0;
            case "half-sine" -> Math.sin(u * Math.PI);
            case "exponential" -> Math.exp(-s.expDecay * u);
            case "gaussian" -> Math.exp(-s.gaussWidth * Math.pow(u - 0.5, 2.0) * 4.0);
            default -> 0.5 - 0.5 * Math.cos(u * Math.PI * 2.0);
        };
        v = Math.pow(Mth.clamp(v, 0.0, 1.0), Math.max(0.5, s.curve));
        float minN = Math.min(s.minLight, s.maxLight) / 15.0f;
        float maxN = Math.max(s.minLight, s.maxLight) / 15.0f;
        return Mth.clamp((float) (minN + (maxN - minN) * v), 0.0f, 1.0f);
    }

    private static void drawFirePreview(GuiGraphicsExtractor graphics, Font font,
                                        int vx, int vy, int vw, int vh, double t, boolean soulFire) {
        // Sky/ground horizon backdrop
        graphics.fill(vx + 2, vy + 2, vx + vw - 2, vy + vh / 2, soulFire ? 0xFF1A2230 : 0xFF233044);
        graphics.fill(vx + 2, vy + vh / 2, vx + vw - 2, vy + vh - 2, 0xFF252A22);

        boolean hide = !soulFire && Modules.LOW_FIRE_HIDE.value;
        double loweringPct = (!soulFire || BOLTClient.soulFireRespectLowFire)
                ? (Modules.LOW_FIRE.enabled ? Mth.clamp(Modules.LOW_FIRE_AMOUNT.value, 0.0, 100.0) : 0.0)
                : 0.0;
        if (Modules.LOW_FIRE_HIDE.value && soulFire && BOLTClient.soulFireRespectLowFire) hide = true;
        double heightScale = Mth.clamp(1.0 - (loweringPct / 100.0) * 0.78, 0.16, 1.0);

        if (!hide) {
            int maxFlameH = Math.max(10, (int) Math.round((vh - 24) * heightScale));
            Identifier fireTex = soulFire ? TEX_SOUL_FIRE : TEX_FIRE;
            int frame = ((int) (t * 14.0)) % 32;
            float v0 = frame / 32.0f;
            float v1 = (frame + 1) / 32.0f;
            int tileW = Math.max(16, (vw - 8) / 4);
            for (int fx = vx + 4; fx < vx + vw - 4; fx += tileW) {
                int x1 = Math.min(vx + vw - 4, fx + tileW);
                graphics.blit(fireTex, fx, vy + vh - 16 - maxFlameH, x1, vy + vh - 16, 0.0f, 1.0f, v0, v1);
            }
        }
        String text = hide
                ? (soulFire ? "Soul Fire: Hidden" : "Fire: Hidden")
                : String.format(Locale.ROOT, "%s  -%d%%", soulFire ? "Soul Fire" : "Lowering", Math.round(loweringPct));
        graphics.centeredText(font, text, vx + vw / 2, vy + vh - 12, soulFire ? 0xFF7BE8FF : 0xFFFFB266);
    }

    private static void drawShieldSchematic(GuiGraphicsExtractor graphics, Font font,
                                            int vx, int vy, int vw, int vh, double t) {
        graphics.fill(vx + 2, vy + 2, vx + vw - 2, vy + vh / 2, 0xFF28364A);
        graphics.fill(vx + 2, vy + vh / 2, vx + vw - 2, vy + vh - 2, 0xFF2A3327);

        // Mini crosshair
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 12;
        graphics.fill(cx - 4, cy, cx + 5, cy + 1, 0xAAFFFFFF);
        graphics.fill(cx, cy - 4, cx + 1, cy + 5, 0xAAFFFFFF);

        double idleShift = Modules.SHIELD_RAISE.enabled ? Modules.SHIELD_RAISE_HEIGHT.value / 100.0 : 0.0;
        double sideShift = Modules.SIDE_SHIELD.enabled ? Modules.SIDE_SHIELD_DISTANCE.value / 100.0 : 0.0;
        int shieldW = Math.min(34, vw / 3);
        int shieldH = Math.min(48, vh / 2);
        int sx = vx + 10 + (int) Math.round(sideShift * 24.0);
        int sy = vy + vh - 30 - shieldH - (int) Math.round(idleShift * 22.0) + (int) Math.round(Math.sin(t * 2.0) * 1.5);
        sx = Mth.clamp(sx, vx + 4, vx + vw - 4 - shieldW);
        sy = Mth.clamp(sy, vy + 8, vy + vh - 28 - shieldH);

        MeldRoundedGui.roundedPanel(graphics, sx, sy, shieldW, shieldH, 3, 0xFF7E5835, 0xFF9BA4B5);
        graphics.fill(sx + 4, sy + 4, sx + shieldW - 4, sy + shieldH - 4, 0xFF9B6E43);

        drawShieldStatusStrip(graphics, font, vx + 4, vy + vh - 21, vw - 8);
    }

    private static void drawShieldStatusStrip(GuiGraphicsExtractor graphics, Font font, int x, int y, int w) {
        MeldRoundedGui.roundedPanel(graphics, x, y, w, 17, 4, 0xCC131720, 0x66505A6E);
        int sw = (w - 10) / 4;
        int[] colors = {
                opaque(Modules.SHIELD_STATUS_ENABLED_COLOR.argb()),
                opaque(Modules.SHIELD_STATUS_DISABLED_COLOR.argb()),
                opaque(Modules.SHIELD_STATUS_RISING_COLOR.argb()),
                opaque(Modules.SHIELD_STATUS_ACTIVE_COLOR.argb())
        };
        String[] labels = {"ON", "OFF", "UP", "ACT"};
        boolean[] flags = {
                Modules.SHIELD_STATUS_ENABLED.value,
                Modules.SHIELD_STATUS_DISABLED.value,
                Modules.SHIELD_STATUS_RISING.value,
                Modules.SHIELD_STATUS_ACTIVE.value
        };
        for (int i = 0; i < 4; i++) {
            int sx = x + 2 + i * (sw + 2);
            int bg = flags[i] ? colors[i] : 0xFF3A3F4B;
            MeldRoundedGui.roundedFill(graphics, sx, y + 3, sw, 11, 3, bg);
            graphics.centeredText(font, labels[i], sx + sw / 2, y + 5, 0xFFFFFFFF);
        }
    }

    private static void drawTotemPreview(GuiGraphicsExtractor graphics, Font font,
                                         int vx, int vy, int vw, int vh, double t) {
        int cy = vy + vh / 2 - 12;
        int leftCx = vx + vw / 3;
        int rightCx = vx + vw * 2 / 3;

        // Normal totem vs Small Totem
        drawTotemIcon(graphics, leftCx, cy, 26);
        graphics.centeredText(font, "Normal", leftCx, cy + 20, 0xFFB0B7C6);

        int smallSize = Modules.SMALL_TOTEM.enabled ? 16 : 26;
        drawTotemIcon(graphics, rightCx, cy, smallSize);
        graphics.centeredText(font, Modules.SMALL_TOTEM.enabled ? "Small" : "Same", rightCx, cy + 20,
                Modules.SMALL_TOTEM.enabled ? 0xFF7CE8A8 : 0xFFB0B7C6);

        // Counter readout at bottom
        int count = 3 + (int) Math.floor((t * 0.8) % 6);
        int color = BOLTClient.totemColorByAmount ? totemColor(count) : 0xFFFFFFFF;
        String counterInfo = BOLTClient.totemCounterEnabled
                ? (BOLTClient.totemShowCountText
                    ? String.format(Locale.ROOT, "Counter: %d  (%.1fx)", count, BOLTClient.totemCounterScale)
                    : String.format(Locale.ROOT, "Icon Only (%.1fx)", BOLTClient.totemCounterScale))
                : "Counter: OFF";
        graphics.centeredText(font, counterInfo, vx + vw / 2, vy + vh - 14, color);
    }

    private static void drawTotemPopPreview(GuiGraphicsExtractor graphics, Font font,
                                            int vx, int vy, int vw, int vh, double t) {
        double phase = (t * 0.75) % 1.0;
        double pulse = Math.sin(phase * Math.PI);
        int base = 36;
        int size = (int) Math.max(8, Math.min(Math.min(vw, vh) - 24,
                Math.round(base * BOLTClient.totemPopScale * (0.65 + 0.35 * pulse))));
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 6 - (int) Math.round(BOLTClient.totemPopYOffset * 36.0);
        drawTotemIcon(graphics, cx, cy, size);
        String label = BOLTClient.totemPopEnabled
                ? String.format(Locale.ROOT, "Pop Size: %.2fx  Y: %+.2f",
                    BOLTClient.totemPopScale, BOLTClient.totemPopYOffset)
                : "Totem Pop: OFF";
        graphics.centeredText(font, label, vx + vw / 2, vy + vh - 14,
                BOLTClient.totemPopEnabled ? 0xFFE8C868 : 0xFF9EA5B5);
    }

    private static void drawTotemIcon(GuiGraphicsExtractor graphics, int cx, int cy, int size) {
        int half = size / 2;
        MeldRoundedGui.roundedPanel(graphics, cx - half, cy - half, size, size, 3, 0xFFE6C24A, 0xFF8C6B1F);
        int eye = Math.max(2, size / 7);
        graphics.fill(cx - half / 2, cy - eye, cx - 1, cy, 0xFF28C76F);
        graphics.fill(cx + 1, cy - eye, cx + half / 2, cy, 0xFF28C76F);
    }

    private static void drawElytraPreview(GuiGraphicsExtractor graphics, Font font,
                                          int vx, int vy, int vw, int vh, double t) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 4;

        // Animated twin contrail ribbons
        if (BOLTClient.elytraContrailsEnabled) {
            ClientConfig cfg = ConfigManager.getConfig().clientPlayerConfig;
            int trailColor = cfg.glowingTrails ? 0xDD8CEBFF : 0xAA9ED0EE;
            int ribbonH = Math.max(2, (int) Math.round(cfg.maxWidth * 4.0));
            for (int i = 0; i < 12; i++) {
                int rx = cx - 42 + i * 3;
                int dy = (int) Math.round(Math.sin(t * 5.0 - i * 0.5) * 5.0);
                int alpha = Math.round(35 + i * 16);
                int c = (alpha << 24) | (trailColor & 0x00FFFFFF);
                graphics.fill(rx, cy - 10 + dy, rx + 3, cy - 10 + dy + ribbonH, c);
                graphics.fill(rx, cy + 8 + dy, rx + 3, cy + 8 + dy + ribbonH, c);
            }
        }
        // Stylized wings
        MeldRoundedGui.roundedPanel(graphics, cx - 6, cy - 12, 18, 10, 3, 0xFF7B8599, 0xFFAAB3C5);
        MeldRoundedGui.roundedPanel(graphics, cx - 6, cy + 2, 18, 10, 3, 0xFF7B8599, 0xFFAAB3C5);

        String pitch = Modules.ELYTRA_PITCH.enabled ? "Pitch HUD: ON" : "Pitch HUD: OFF";
        graphics.centeredText(font, pitch, cx, vy + vh - 22, Modules.ELYTRA_PITCH.enabled ? 0xFF8CEBFF : 0xFF9EA6B6);
        String trail = BOLTClient.elytraContrailsEnabled ? "Contrails: ON" : "Contrails: OFF";
        graphics.centeredText(font, trail, cx, vy + vh - 12, BOLTClient.elytraContrailsEnabled ? 0xFF7CE8A8 : 0xFF9EA6B6);
    }

    private static void drawPumpkinPreview(GuiGraphicsExtractor graphics, Font font,
                                           int vx, int vy, int vw, int vh) {
        graphics.fill(vx + 2, vy + 2, vx + vw - 2, vy + vh - 2, 0xFF334A66);
        double op = Modules.PUMPKIN_BLUR.enabled ? Modules.PUMPKIN_BLUR_OPACITY.value / 100.0 : 1.0;
        int a = Math.round((float) Mth.clamp(op, 0.0, 1.0) * 200);
        int shade = (a << 24) | 0x1A1004;
        graphics.fill(vx + 2, vy + 2, vx + vw - 2, vy + vh / 4, shade);
        graphics.fill(vx + 2, vy + vh * 3 / 4, vx + vw - 2, vy + vh - 2, shade);
        graphics.fill(vx + 2, vy + vh / 4, vx + vw / 5, vy + vh * 3 / 4, shade);
        graphics.fill(vx + vw * 4 / 5, vy + vh / 4, vx + vw - 2, vy + vh * 3 / 4, shade);
        graphics.centeredText(font, String.format(Locale.ROOT, "Opacity: %d%%", Math.round(op * 100.0)),
                vx + vw / 2, vy + vh - 12, 0xFFFFC166);
    }

    private static void drawArmorHudPreview(GuiGraphicsExtractor graphics, Font font,
                                            int vx, int vy, int vw, int vh) {
        int slot = 18;
        int totalW = slot * 4 + 6;
        int sx = vx + (vw - totalW) / 2;
        int sy = vy + vh / 2 - 12;
        MeldRoundedGui.roundedPanel(graphics, sx, sy, totalW, slot + 4, 4, 0xCC1E222B, 0xAA6A7385);
        int[] dur = {15, 11, 14, 7};
        for (int i = 0; i < 4; i++) {
            int ix = sx + 3 + i * slot;
            MeldRoundedGui.roundedPanel(graphics, ix + 1, sy + 2, 14, 14, 2, 0xFF3AD8DF, 0xFF1F7F87);
            graphics.fill(ix + 2, sy + 17, ix + 14, sy + 19, 0xFF000000);
            int barW = Math.max(1, dur[i] * 12 / 15);
            graphics.fill(ix + 2, sy + 17, ix + 2 + barW, sy + 18, dur[i] > 9 ? 0xFF55FF55 : 0xFFFFAA00);
        }
        graphics.centeredText(font, BOLTClient.armorHudDimInMenus ? "Dims in menus" : "Always bright",
                vx + vw / 2, vy + vh - 14, 0xFFB8C2D4);
    }

    private static void drawFluidPreview(GuiGraphicsExtractor graphics, Font font,
                                         int vx, int vy, int vw, int vh, double t, boolean water) {
        int topY = vy + 2;
        int bottomY = vy + vh - 16;
        int leftX = vx + 2;
        int rightX = vx + vw - 2;
        int areaW = Math.max(10, rightX - leftX);
        int sweepX = leftX + (int) Math.round(areaW * (0.28 + 0.44 * (0.5 + 0.5 * Math.sin(t * 1.0))));

        // Background seabed / Nether floor rendered with real Minecraft block textures
        Identifier floorTex = water ? TEX_SAND : TEX_OBSIDIAN;
        drawTiledBlock(graphics, floorTex, leftX, topY, rightX, bottomY, 20);
        if (water) {
            int kelpFrame = ((int) (t * 6.0)) % 20;
            float kv0 = kelpFrame / 20.0f;
            float kv1 = (kelpFrame + 1) / 20.0f;
            for (int k = 0; k < 3; k++) {
                int kx = leftX + 18 + k * (areaW / 3);
                graphics.blit(TEX_KELP, kx, bottomY - 46, kx + 18, bottomY - 2, 0.0f, 1.0f, kv0, kv1);
            }
        }

        // Animated water/lava surface strip (real Minecraft frame strip)
        Identifier fluidTex = water ? TEX_WATER_STILL : TEX_LAVA_STILL;
        int frames = water ? 32 : 20;
        int frame = ((int) (t * 7.0)) % frames;
        float v0 = frame / (float) frames;
        float v1 = (frame + 1) / (float) frames;
        drawTiledAnimatedBlock(graphics, fluidTex, leftX, topY, rightX, Math.min(bottomY, topY + 24), 24, v0, v1);

        // Left side: Vanilla fog/opacity | Right side: Live module settings
        boolean enabled = water ? Modules.CLEAR_WATER.enabled : Modules.CLEAR_LAVA.enabled;
        int vanillaColor = water ? 0xD01B4C96 : 0xEBCC4B14;
        float modOpacity = water
                ? (enabled ? (float) (Modules.CLEAR_WATER_OPACITY.value / 100.0) : 0.85f)
                : (enabled ? 0.18f : 0.90f);
        int modAlpha = Math.round(Mth.clamp(modOpacity, 0.0f, 1.0f) * 210);
        int modColor = (modAlpha << 24) | (water ? 0x1E6AC4 : 0xD9581A);
        if (water && enabled && Modules.CLEAR_WATER_FOG.value) {
            modColor = (Math.round(modAlpha * 0.55f) << 24) | 0x3A8CE6;
        }
        graphics.fill(leftX, topY + 12, sweepX, bottomY, vanillaColor);
        graphics.fill(sweepX, topY + 12, rightX, bottomY, modColor);
        graphics.fill(sweepX, topY, sweepX + 1, bottomY, 0xCCFFFFFF);

        graphics.text(font, "OFF", leftX + 4, topY + 3, 0xDDFFFFFF, true);
        graphics.text(font, "ON", rightX - 16, topY + 3, 0xFF7CE8A8, true);

        String status = water
                ? String.format(Locale.ROOT, "Water  %d%%  %s",
                    Math.round(Modules.CLEAR_WATER_OPACITY.value),
                    Modules.CLEAR_WATER_FOG.value ? "No Fog" : "Fog")
                : (enabled ? "Lava: Clear View" : "Lava: Vanilla");
        graphics.centeredText(font, status, vx + vw / 2, vy + vh - 12, water ? 0xFF8CD9FF : 0xFFFFB266);
    }

    private static void drawFogPreview(GuiGraphicsExtractor graphics, Font font,
                                       int vx, int vy, int vw, int vh) {
        int mid = vx + vw / 2;
        graphics.fill(vx + 2, vy + 2, mid, vy + vh - 16, 0xFF7E8A9E);
        graphics.fill(mid, vy + 2, vx + vw - 2, vy + vh - 16, 0xFF3E6BA8);
        graphics.fill(vx + 2, vy + vh / 2, vx + vw - 2, vy + vh - 16, 0xFF34452B);
        graphics.fill(mid, vy + 2, mid + 1, vy + vh - 16, 0x88FFFFFF);
        graphics.centeredText(font, "Fog", vx + vw / 4, vy + 8, 0xFFFFFFFF);
        graphics.centeredText(font, "Clear", vx + vw * 3 / 4, vy + 8, 0xFFFFFFFF);
        graphics.centeredText(font, Modules.CLEAR_FOG.enabled ? "Clear Fog: ON" : "Clear Fog: OFF",
                mid, vy + vh - 12, 0xFF8CEBFF);
    }

    private static void drawPowderSnowPreview(GuiGraphicsExtractor graphics, Font font,
                                              int vx, int vy, int vw, int vh) {
        int cx = vx + vw / 2;
        drawTiledBlock(graphics, TEX_POWDER_SNOW, vx + 2, vy + 2, vx + vw - 2, vy + vh - 16, 20);
        double bluePct = Modules.POWDER_SNOW.enabled ? Modules.POWDER_SNOW_BLUE.value : 0.0;
        int tint = mixRgb(0xDCEBFF, 0x4CAEFF, (float) Mth.clamp(bluePct / 200.0, 0.0, 1.0));
        graphics.fill(vx + 2, vy + 2, vx + vw - 2, vy + vh - 16, 0x55000000 | tint);
        graphics.fill(vx + 12, vy + 18, vx + vw - 12, vy + vh - 32, 0xFF28384A);
        graphics.fill(vx + 2, vy + 2, vx + vw - 2, vy + 18, 0x99000000 | tint);
        graphics.fill(vx + 2, vy + vh - 32, vx + vw - 2, vy + vh - 16, 0x99000000 | tint);
        graphics.centeredText(font, String.format(Locale.ROOT, "Blueness: %d%%", Math.round(bluePct)),
                cx, vy + vh - 12, 0xFFB8E4FF);
    }

    private static void drawBlueDebrisPreview(GuiGraphicsExtractor graphics, Font font,
                                              int vx, int vy, int vw, int vh, double t) {
        int leftX = vx + 2;
        int topY = vy + 2;
        int rightX = vx + vw - 2;
        int bottomY = vy + vh - 16;
        int cx = vx + vw / 2;
        int cy = (topY + bottomY) / 2 + (int) Math.round(Math.sin(t * 2.2) * 3.0);

        drawTiledBlock(graphics, TEX_NETHERRACK, leftX, topY, rightX, bottomY, 20);
        graphics.fill(leftX, topY, rightX, bottomY, 0x551A0909);

        // 3D-shaded Ancient Debris block with animated Vanilla -> Blue Debris showcase sweep
        int s = Math.min(44, Math.min(vw - 36, bottomY - topY - 26));
        int bx = cx - s / 2 - 4;
        int by = cy - s / 2 + 4;
        int d = 10;

        graphics.blit(TEX_DEBRIS_TOP, bx + d, by - d, bx + s + d, by, 0.0f, 1.0f, 0.0f, 1.0f);
        graphics.fill(bx + d, by - d, bx + s + d, by, 0x22FFFFFF);
        graphics.blit(TEX_DEBRIS_SIDE, bx + s, by, bx + s + d, by + s - d, 0.0f, 0.4f, 0.0f, 1.0f);
        graphics.fill(bx + s, by, bx + s + d, by + s - d, 0x55000000);
        graphics.blit(TEX_DEBRIS_SIDE, bx, by, bx + s, by + s, 0.0f, 1.0f, 0.0f, 1.0f);

        // Animated sweep dividing Vanilla vs Blue Debris highlight
        boolean on = Modules.BLUE_DEBRIS.enabled;
        if (on) {
            int sweepX = leftX + (int) Math.round((rightX - leftX) * (0.28 + 0.44 * (0.5 + 0.5 * Math.sin(t * 1.15))));
            int hlLeft = Math.max(bx, sweepX);
            if (hlLeft < bx + s + d) {
                graphics.fill(hlLeft, by, Math.min(bx + s, rightX), by + s, 0xA820A0FF);
                if (hlLeft < bx + s + d) {
                    graphics.fill(Math.max(bx + s, hlLeft), by, bx + s + d, by + s - d, 0x991278CC);
                }
                if (hlLeft < bx + s + d) {
                    graphics.fill(Math.max(bx + d, hlLeft), by - d, bx + s + d, by, 0xBB56C8FF);
                }
            }
            if (Modules.BLUE_DEBRIS_GLOW.value) {
                int glowA = (int) (175 + Math.sin(t * 4.5) * 75);
                drawWireRect(graphics, bx - 1, by - 1, s + 2, s + 2, (glowA << 24) | 0x8CEBFF);
            }
            graphics.fill(sweepX, topY, sweepX + 1, bottomY, 0xCCFFFFFF);
            graphics.text(font, "OFF", leftX + 4, topY + 3, 0xDDFFFFFF, true);
            graphics.text(font, "ON", rightX - 16, topY + 3, 0xFF7CE8A8, true);
        }

        graphics.centeredText(font, on ? (Modules.BLUE_DEBRIS_GLOW.value ? "Blue Debris + Glow" : "Blue Debris: ON") : "Vanilla Debris",
                cx, vy + vh - 12, 0xFF8CEBFF);
    }

    private static void drawSaturationPreview(GuiGraphicsExtractor graphics, Font font,
                                              int vx, int vy, int vw, int vh, double t) {
        int barW = Math.min(vw - 20, 100);
        int sx = vx + (vw - barW) / 2;
        int sy = vy + vh / 2 - 8;
        int seg = barW / 10;
        for (int i = 0; i < 10; i++) {
            int bx = sx + i * seg;
            graphics.fill(bx, sy, bx + seg - 2, sy + 8, i < 7 ? 0xFFC94A38 : 0xFF3A3F4A);
            if (Modules.SATURATION_OVERLAY.value && i < 6) {
                graphics.fill(bx, sy - 1, bx + seg - 2, sy + 9, 0x66FFD94A);
            }
            if (Modules.SATURATION_FOOD_PREVIEW.value && i >= 7 && i < 9) {
                int pulse = (int) (120 + Math.sin(t * 5.0) * 80);
                graphics.fill(bx, sy, bx + seg - 2, sy + 8, (pulse << 24) | 0x5CE67A);
            }
        }
        graphics.centeredText(font, Modules.SATURATION_OVERLAY.value ? "Saturation ON" : "Overlay OFF",
                vx + vw / 2, vy + vh - 14, 0xFFFFE066);
    }

    private static void drawCrosshairPreview(GuiGraphicsExtractor graphics, Font font,
                                             int vx, int vy, int vw, int vh, double t) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 6;
        int rawGap = (int) Math.round(Modules.CROSSHAIR_GAP.value);
        int gap = Math.max(1, Math.min(14, rawGap + 4));
        graphics.fill(cx - gap - 6, cy, cx - gap, cy + 1, 0xFFFFFFFF);
        graphics.fill(cx + gap + 1, cy, cx + gap + 7, cy + 1, 0xFFFFFFFF);
        graphics.fill(cx, cy - gap - 6, cx + 1, cy - gap, 0xFFFFFFFF);
        graphics.fill(cx, cy + gap + 1, cx + 1, cy + gap + 7, 0xFFFFFFFF);
        if (Modules.CROSSHAIR_HITMARKER.value && Math.sin(t * 4.0) > 0.2) {
            graphics.fill(cx - 5, cy - 5, cx - 3, cy - 3, 0xFFFF5555);
            graphics.fill(cx + 4, cy - 5, cx + 6, cy - 3, 0xFFFF5555);
            graphics.fill(cx - 5, cy + 4, cx - 3, cy + 6, 0xFFFF5555);
            graphics.fill(cx + 4, cy + 4, cx + 6, cy + 6, 0xFFFF5555);
        }
        graphics.centeredText(font, "Gap: " + rawGap + "px", cx, vy + vh - 12, 0xFFD9E2F2);
    }

    private static void drawHitboxPreview(GuiGraphicsExtractor graphics, Font font,
                                          int vx, int vy, int vw, int vh) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 6;
        int boxCol = opaque(Modules.PLAYER_HITBOX_COLOR.argb());
        int rangeCol = opaque(Modules.PLAYER_HITBOX_RANGE_COLOR.argb());
        drawWireRect(graphics, cx - 16, cy - 26, 32, 52, boxCol);
        if (!Modules.PLAYER_HITBOX_HIDE_LINES.value) {
            graphics.fill(cx - 16, cy - 16, cx + 16, cy - 15, 0xFFFF4444);
            graphics.fill(cx, cy - 16, cx + 12, cy - 15, rangeCol);
        }
        graphics.centeredText(font, Modules.PLAYER_HITBOX_HIDE_LINES.value ? "Box Only" : "Box + Eye Line",
                cx, vy + vh - 12, 0xFFD9E2F2);
    }

    private static void drawBlockOutlinePreview(GuiGraphicsExtractor graphics, Font font,
                                                int vx, int vy, int vw, int vh) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 6;
        int c = opaque(Modules.BLOCK_OUTLINE_COLOR.argb());
        graphics.fill(cx - 20, cy - 20, cx + 20, cy + 20, 0xFF3E4652);
        drawWireRect(graphics, cx - 21, cy - 21, 42, 42, c);
        graphics.centeredText(font, "Custom Outline", cx, vy + vh - 12, c);
    }

    private static void drawFullbrightPreview(GuiGraphicsExtractor graphics, Font font,
                                              int vx, int vy, int vw, int vh) {
        int mid = vx + vw / 2;
        graphics.fill(vx + 2, vy + 2, mid, vy + vh - 16, 0xFF0A0B0F);
        graphics.fill(mid, vy + 2, vx + vw - 2, vy + vh - 16, 0xFF6A7078);
        graphics.fill(mid, vy + 2, mid + 1, vy + vh - 16, 0x88FFFFFF);
        graphics.centeredText(font, "OFF", vx + vw / 4, vy + vh / 2 - 8, 0xFF8C94A6);
        graphics.centeredText(font, "ON", vx + vw * 3 / 4, vy + vh / 2 - 8, 0xFFFFFFFF);
        graphics.centeredText(font, Modules.FULLBRIGHT.enabled ? "Gamma Boost: ON" : "Vanilla Lighting",
                mid, vy + vh - 12, 0xFFFFE57A);
    }

    private static void drawMapInSlotPreview(GuiGraphicsExtractor graphics, Font font,
                                             int vx, int vy, int vw, int vh) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 8;
        MeldRoundedGui.roundedPanel(graphics, cx - 22, cy - 22, 44, 44, 4, 0xFF3E424D, 0xFF7B8292);
        graphics.fill(cx - 16, cy - 16, cx + 16, cy + 16, 0xFFDCCEA8);
        graphics.fill(cx - 12, cy - 12, cx + 4, cy + 4, 0xFF5FA14B);
        graphics.fill(cx + 2, cy - 6, cx + 12, cy + 12, 0xFF3E78C9);
        graphics.centeredText(font, BOLTClient.mapInSlotEnabled ? "Preview ON" : "Icon Only",
                cx, vy + vh - 12, 0xFFD9E2F2);
    }

    private static void drawBetterF1Preview(GuiGraphicsExtractor graphics, Font font,
                                            int vx, int vy, int vw, int vh, double t) {
        int leftX = vx + 2;
        int topY = vy + 2;
        int rightX = vx + vw - 2;
        int bottomY = vy + vh - 16;
        int cx = vx + vw / 2;
        int horizonY = topY + (bottomY - topY) * 48 / 100;
        int stage = (int) Math.floor((t * 0.65) % 3);
        String[] labels = {"1. Normal HUD", "2. No HUD", "3. Fully Hidden"};

        // 3D-textured miniature Minecraft world scene
        graphics.fillGradient(leftX, topY, rightX, horizonY, 0xFF5A97E0, 0xFFAAD4FF);
        drawTiledBlock(graphics, TEX_DIRT, leftX, horizonY, rightX, bottomY, 16);
        graphics.fill(leftX, horizonY, rightX, horizonY + 4, 0xFF5E9F3E);

        int s = Math.min(28, vw / 4);
        int bx = cx - s / 2 - 12;
        int by = horizonY - s / 2;
        int d = 7;
        graphics.blit(TEX_GRASS_TOP, bx + d, by - d, bx + s + d, by, 0.0f, 1.0f, 0.0f, 1.0f);
        graphics.fill(bx + d, by - d, bx + s + d, by, 0x445BA83A);
        graphics.blit(TEX_GRASS_SIDE, bx + s, by, bx + s + d, by + s - d, 0.0f, 0.4f, 0.0f, 1.0f);
        graphics.fill(bx + s, by, bx + s + d, by + s - d, 0x55000000);
        graphics.blit(TEX_GRASS_SIDE, bx, by, bx + s, by + s, 0.0f, 1.0f, 0.0f, 1.0f);

        if (stage <= 1) {
            int bob = (int) Math.round(Math.sin(t * 2.5) * 2.0);
            int hx = rightX - 24;
            int hy = bottomY - 26 + bob;
            graphics.fill(hx + 4, hy - 3, hx + 18, hy + 26, 0xFF9C6C4C);
            graphics.fill(hx, hy, hx + 14, hy + 26, 0xFFC8926B);
        }

        if (stage == 0) {
            int barW = Math.min(vw - 24, 92);
            int sx = cx - barW / 2;
            int sy = bottomY - 13;
            MeldRoundedGui.roundedPanel(graphics, sx, sy, barW, 11, 2, 0xBB1E222A, 0xAA88909E);
            for (int i = 0; i < 6; i++) {
                graphics.fill(sx + 2 + i * 7, sy - 6, sx + 6 + i * 7, sy - 2, 0xFFE53835);
            }
            graphics.fill(cx - 2, (topY + bottomY) / 2, cx + 3, (topY + bottomY) / 2 + 1, 0xCCFFFFFF);
            graphics.fill(cx, (topY + bottomY) / 2 - 2, cx + 1, (topY + bottomY) / 2 + 3, 0xCCFFFFFF);
        }

        graphics.centeredText(font, labels[stage], cx, vy + vh - 12, 0xFFF4F4F5);
    }

    private static void drawParticlesComparison(GuiGraphicsExtractor graphics, Font font,
                                                int vx, int vy, int vw, int vh, double t,
                                                boolean removed, int color, String label) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 8;
        if (!removed) {
            for (int i = 0; i < 10; i++) {
                double p = (t * 1.2 + i * 0.1) % 1.0;
                int px = cx + (int) Math.round(Math.sin(i * 2.1) * 26 * p);
                int py = cy + (int) Math.round(Math.cos(i * 1.7) * 20 * p);
                graphics.fill(px - 2, py - 2, px + 2, py + 2, color);
            }
        } else {
            graphics.centeredText(font, "Clean View", cx, cy, 0xFF7CE8A8);
        }
        graphics.centeredText(font, label + (removed ? ": Hidden" : ": Shown"), cx, vy + vh - 12, 0xFFD9E2F2);
    }

    private static void drawNoSignGuiPreview(GuiGraphicsExtractor graphics, Font font,
                                             int vx, int vy, int vw, int vh) {
        int cx = vx + vw / 2;
        int cy = vy + vh / 2 - 10;
        MeldRoundedGui.roundedPanel(graphics, cx - 26, cy - 12, 52, 24, 3, 0xFFB88F56, 0xFF6B4F28);
        graphics.fill(cx - 3, cy + 12, cx + 3, cy + 26, 0xFF6B4F28);
        graphics.centeredText(font, BOLTClient.noSignGuiEnabled ? "Skips Editor" : "Opens Editor",
                cx, vy + vh - 14, BOLTClient.noSignGuiEnabled ? 0xFF7CE8A8 : 0xFFFFB266);
    }

    private static void drawFooterBadge(GuiGraphicsExtractor graphics, Font font,
                                        int x, int y, int w, int h, String label, int color) {
        MeldRoundedGui.roundedPanel(graphics, x + 6, y + h - 20, w - 12, 15, 4, 0xCC12161E, 0x66565F70);
        graphics.centeredText(font, label, x + w / 2, y + h - 16, color);
    }

    private static void drawTiledBlock(GuiGraphicsExtractor graphics, Identifier tex,
                                       int x0, int y0, int x1, int y1, int tileSize) {
        for (int y = y0; y < y1; y += tileSize) {
            int ty1 = Math.min(y1, y + tileSize);
            float v1 = (ty1 - y) / (float) tileSize;
            for (int x = x0; x < x1; x += tileSize) {
                int tx1 = Math.min(x1, x + tileSize);
                float u1 = (tx1 - x) / (float) tileSize;
                graphics.blit(tex, x, y, tx1, ty1, 0.0f, u1, 0.0f, v1);
            }
        }
    }

    private static void drawTiledAnimatedBlock(GuiGraphicsExtractor graphics, Identifier tex,
                                               int x0, int y0, int x1, int y1, int tileSize,
                                               float v0, float v1) {
        for (int x = x0; x < x1; x += tileSize) {
            int tx1 = Math.min(x1, x + tileSize);
            float u1 = (tx1 - x) / (float) tileSize;
            graphics.blit(tex, x, y0, tx1, y1, 0.0f, u1, v0, v1);
        }
    }

    private static void drawWireRect(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static int opaque(int argb) {
        return (argb & 0x00FFFFFF) | 0xFF000000;
    }

    private static int mixRgb(int c1, int c2, float t) {
        float k = Mth.clamp(t, 0.0f, 1.0f);
        int r = Math.round(((c1 >> 16) & 0xFF) * (1.0f - k) + ((c2 >> 16) & 0xFF) * k);
        int g = Math.round(((c1 >> 8) & 0xFF) * (1.0f - k) + ((c2 >> 8) & 0xFF) * k);
        int b = Math.round((c1 & 0xFF) * (1.0f - k) + (c2 & 0xFF) * k);
        return (r << 16) | (g << 8) | b;
    }

    private static int totemColor(int amount) {
        return switch (amount) {
            case 1, 2 -> 0xFFFF5555;
            case 3, 4 -> 0xFFFFAA00;
            case 5, 6 -> 0xFFFFFF55;
            case 7, 8 -> 0xFF00AA00;
            default -> 0xFF55FF55;
        };
    }
}
