package dev.sh1de.bolt.client;

import dev.sh1de.bolt.mixin.ArmorHudAccessor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorHudRenderer {
    private static final int SLOT_SIZE = 22;
    private static final int SLOT_STEP = 20;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final ItemStack[] ARMOR_STACKS = new ItemStack[ARMOR_SLOTS.length];
    private static final EquipmentSlot[] RENDERED_SLOTS = new EquipmentSlot[ARMOR_SLOTS.length];
    private static ItemStack[] previewStacks;
    private static ItemStack bottleGlintStack;
    private static ItemStack bottlePlainStack;

    private static ItemStack bottleIcon(boolean glint) {
        if (glint) {
            if (bottleGlintStack == null) {
                bottleGlintStack = new ItemStack(Items.EXPERIENCE_BOTTLE);
                bottleGlintStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
            return bottleGlintStack;
        }
        if (bottlePlainStack == null) {
            bottlePlainStack = new ItemStack(Items.EXPERIENCE_BOTTLE);
            bottlePlainStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        }
        return bottlePlainStack;
    }

    private static ItemStack[] previewStacks() {
        if (previewStacks == null) {
            previewStacks = new ItemStack[] {
                    new ItemStack(Items.DIAMOND_HELMET),
                    new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS),
                    new ItemStack(Items.DIAMOND_BOOTS)
            };
        }
        return previewStacks;
    }

    private ArmorHudRenderer() {}

    public static int width(boolean preview) {
        if (preview) return SLOT_SIZE + (ARMOR_SLOTS.length - 1) * SLOT_STEP;
        Player player = Minecraft.getInstance().player;
        if (player == null) return 0;
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!player.getItemBySlot(slot).isEmpty()) count++;
        }
        return count == 0 ? 0 : SLOT_SIZE + (count - 1) * SLOT_STEP;
    }

    public static int height(boolean preview) {
        return SLOT_SIZE;
    }

    public static void renderContent(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, boolean preview) {
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (!preview && player == null) return;

        ItemStack[] stacks;
        int count = 0;
        if (preview) {
            stacks = previewStacks();
            count = stacks.length;
            System.arraycopy(ARMOR_SLOTS, 0, RENDERED_SLOTS, 0, ARMOR_SLOTS.length);
        } else {
            stacks = ARMOR_STACKS;
            for (int i = 0; i < ARMOR_SLOTS.length; i++) {
                ItemStack stack = player.getItemBySlot(ARMOR_SLOTS[i]);
                stacks[i] = stack.isEmpty() ? null : stack;
                RENDERED_SLOTS[i] = stack.isEmpty() ? null : ARMOR_SLOTS[i];
                if (stacks[i] != null) count++;
            }
        }
        if (count == 0) return;

        int textureWidth = SLOT_SIZE + (count - 1) * SLOT_STEP;
        Identifier hotbarSprite = ArmorHudAccessor.bolt$getHotbarSprite();
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, hotbarSprite,
                182, 22, 0, 0, 0, 0, textureWidth - 3, SLOT_SIZE);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, hotbarSprite,
                182, 22, 179, 0, textureWidth - 3, 0, 3, SLOT_SIZE);

        ArmorHudAccessor hud = player != null ? (ArmorHudAccessor) client.gui.hud : null;
        boolean mendAbove = !preview && MeldIntegratedMods.showMendAboveUku();
        boolean mendBottles = mendAbove && MeldIntegratedMods.showMendHudBottles();
        boolean mendPercent = mendAbove && MeldIntegratedMods.isMendPercentDisplay();
        Font font = client.font;
        boolean dimmed = !preview && BOLTClient.armorHudDimInMenus && client.gui.screen() != null
                && !(client.gui.screen() instanceof GameModeSwitcherScreen);

        int renderedIndex = 0;
        for (int i = 0; i < stacks.length; i++) {
            ItemStack stack = stacks[i];
            if (stack == null || stack.isEmpty()) continue;
            int slotX = 3 + renderedIndex * SLOT_STEP;
            if (player == null) {
                graphics.fakeItem(stack, slotX, 3);
            } else {
                hud.bolt$extractSlot(graphics, slotX, 3,
                        deltaTracker, player, stack, renderedIndex + 1);
            }

            if (mendAbove && stack.isDamageableItem() && RENDERED_SLOTS[i] != null) {
                int bottles = MeldIntegratedMods.getMendBottles(player, RENDERED_SLOTS[i]);
                int pieceColor = MeldIntegratedMods.getMendPieceColor(player, stack);
                int tint = MeldIntegratedMods.getMendHighlightTint(pieceColor, bottles);
                if (tint != 0) {
                    int bx = 1 + renderedIndex * SLOT_STEP;
                    graphics.fill(bx, 2, bx + 18, 20, tint);
                }

                int rem = MeldIntegratedMods.getMendRemaining(stack);
                if (rem >= 0) {
                    String label = mendPercent
                            ? ((100L * rem) / Math.max(1, stack.getMaxDamage())) + "%"
                            : Integer.toString(rem);
                    drawScaledCentered(graphics, font, label, slotX + 8, -7, 0.65F, pieceColor, dimmed);
                }

                if (mendBottles && bottles > 0) {
                    var pose = graphics.pose();
                    pose.pushMatrix();
                    pose.translate(slotX + 3.0F, -19.0F);
                    pose.scale(0.625F, 0.625F);
                    graphics.fakeItem(bottleIcon(MeldIntegratedMods.isMendBottleGlint()), 0, 0);
                    pose.popMatrix();
                    drawScaledCentered(graphics, font, Integer.toString(bottles),
                            slotX + 12, -16, 0.6F, 0xFFFFFFFF, dimmed);
                }
            }
            renderedIndex++;
        }
        if (dimmed) {
            graphics.fill(0, 0, textureWidth, SLOT_SIZE, 0xD0101010);
        }
    }

    private static void drawScaledCentered(GuiGraphicsExtractor graphics, Font font, String text,
                                           int centerX, int y, float scale, int color, boolean dimmed) {
        int drawColor = color;
        if (dimmed) {
            int r = (int) (((color >> 16) & 0xFF) * 0.45F);
            int g = (int) (((color >> 8) & 0xFF) * 0.45F);
            int b = (int) ((color & 0xFF) * 0.45F);
            drawColor = (color & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
        int tw = font.width(text);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX - (tw * scale) / 2.0F, y);
        pose.scale(scale, scale);
        graphics.text(font, text, 0, 0, drawColor, true);
        pose.popMatrix();
    }
}
