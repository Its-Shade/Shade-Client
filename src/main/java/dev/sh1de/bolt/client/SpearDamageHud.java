package dev.sh1de.bolt.client;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.KineticWeapon;

/**
 * Meld-native live spear charge damage indicator (MIT-safe replacement).
 * Uses vanilla KineticWeapon.damageEntities math and persists personal best in config/meld-spear-record.properties.
 */
public final class SpearDamageHud {
    private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
    private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
    private static final long HOLD_MS = 450L;
    private static final long BANNER_MS = 2500L;

    private static float lastDamage;
    private static long lastChargingMs;
    private static int lastHurtTimestamp = -1;
    private static boolean recordLoaded;
    private static float personalBest;
    private static long newRecordAtMs;

    private SpearDamageHud() { }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!MeldIntegratedMods.isSpearDamageEnabled()) return;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.gui.screen() != null) return;

        long now = System.currentTimeMillis();
        ensureRecordLoaded();

        KineticWeapon kw = null;
        ItemStack stack = ItemStack.EMPTY;
        if (player.isUsingItem()) {
            ItemStack active = player.getUseItem();
            KineticWeapon found = active.get(DataComponents.KINETIC_WEAPON);
            if (found != null) {
                kw = found;
                stack = active;
            }
        }

        boolean activeNow = false;
        boolean ready = false;
        if (kw != null) {
            double forward = player.getLookAngle().dot(KineticWeapon.getMotion(player));
            double relSpeed = Math.max(0.0, forward);
            float baseDamage = computeWeaponBaseDamage(player, stack);
            int bonus = (int) Math.floor(relSpeed * kw.damageMultiplier());
            lastDamage = baseDamage + bonus;
            lastChargingMs = now;
            activeNow = true;

            int usedTicks = Math.max(0, stack.getUseDuration(player) - player.getUseItemRemainingTicks() - kw.delayTicks());
            ready = usedTicks >= 0 && kw.damageConditions()
                    .map(c -> c.test(usedTicks, forward, relSpeed, 1.0))
                    .orElse(true);
        }

        int hurtTs = player.getLastHurtMobTimestamp();
        if (lastHurtTimestamp != -1 && hurtTs != lastHurtTimestamp && now - lastChargingMs <= 600L && lastDamage > 0.0f) {
            if (lastDamage > personalBest + 0.01f) {
                personalBest = lastDamage;
                newRecordAtMs = now;
                saveRecord();
            }
        }
        lastHurtTimestamp = hurtTs;

        Font font = client.font;
        int centerX = graphics.guiWidth() / 2;
        int centerY = graphics.guiHeight() / 2;

        if (activeNow || now - lastChargingMs <= HOLD_MS) {
            int yOffset = MeldIntegratedMods.getSpearIndicatorYOffset();
            int color = pickColor(lastDamage, activeNow && !ready);
            String text = formatDamage(lastDamage);
            int textW = font.width(text);
            boolean showHearts = MeldIntegratedMods.isSpearIndicatorHearts();
            int totalW = showHearts ? textW + 11 : textW;
            int x = centerX - totalW / 2;
            int y = centerY + yOffset;

            if (showHearts) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, x, y - 1, 9, 9);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL, x, y - 1, 9, 9);
                graphics.text(font, text, x + 11, y, color, true);
            } else {
                graphics.text(font, text, x, y, color, true);
            }
        }

        if (MeldIntegratedMods.isSpearIndicatorRecord() && newRecordAtMs > 0L && now - newRecordAtMs <= BANNER_MS) {
            String banner = "New Record: " + formatDamage(personalBest);
            graphics.centeredText(font, banner, centerX, centerY - 22, 0xFFFFD84D);
        }
    }

    private static float computeWeaponBaseDamage(LocalPlayer player, ItemStack stack) {
        double base = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        ItemAttributeModifiers mods = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (mods == null) return (float) base;
        double add = 0.0;
        double multBase = 0.0;
        double multTotal = 1.0;
        for (ItemAttributeModifiers.Entry entry : mods.modifiers()) {
            if (!entry.attribute().equals(Attributes.ATTACK_DAMAGE)) continue;
            EquipmentSlotGroup slot = entry.slot();
            if (slot != EquipmentSlotGroup.MAINHAND && slot != EquipmentSlotGroup.HAND && slot != EquipmentSlotGroup.ANY) {
                continue;
            }
            AttributeModifier mod = entry.modifier();
            switch (mod.operation()) {
                case ADD_VALUE -> add += mod.amount();
                case ADD_MULTIPLIED_BASE -> multBase += mod.amount();
                case ADD_MULTIPLIED_TOTAL -> multTotal *= 1.0 + mod.amount();
            }
        }
        return (float) ((base + add) * (1.0 + multBase) * multTotal);
    }

    private static int pickColor(float dmg, boolean warmingUp) {
        if (warmingUp) return 0xFFB0B8C8;
        if (dmg >= 28.0f) return 0xFFFF5C5C;
        if (dmg >= 18.0f) return 0xFFFFA94D;
        if (dmg >= 10.0f) return 0xFFFFE066;
        return 0xFFFFFFFF;
    }

    private static String formatDamage(float dmg) {
        if (Math.abs(dmg - Math.round(dmg)) < 0.05f) {
            return Integer.toString(Math.round(dmg));
        }
        return String.format(Locale.ROOT, "%.1f", dmg);
    }

    private static void ensureRecordLoaded() {
        if (recordLoaded) return;
        recordLoaded = true;
        Path path = recordPath();
        if (!Files.isRegularFile(path)) return;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            personalBest = Float.parseFloat(props.getProperty("best", "0"));
        } catch (Throwable ignored) {
            personalBest = 0.0f;
        }
    }

    private static void saveRecord() {
        Properties props = new Properties();
        props.setProperty("best", Float.toString(personalBest));
        Path path = recordPath();
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Shade spear charge personal record");
            }
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to save spear record: " + err);
        }
    }

    private static Path recordPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("meld-spear-record.properties");
    }
}
