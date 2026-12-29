package dev.sh1de.bolt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Meld's inventory totem display, adapted from Uku's TotemCounter (MIT).
 * Inventory counting and text construction happen once per client tick,
 * not once per rendered frame.
 */
public final class TotemCounterRenderer {
    private static final Identifier TOTEM_SPRITE_ID =
            Identifier.withDefaultNamespace("item/totem_of_undying");
    private static ItemStack totemStack;

    private static int cachedCount;
    private static Component cachedText = Component.literal("0");
    private static int cachedTextWidth;
    private static int cachedColor = 0xFFFF5555;

    private TotemCounterRenderer() {}

    public static void update(Minecraft client) {
        Player player = client.player;
        int count = 0;

        if (player != null && !player.isCreative() && BOLTClient.totemCounterEnabled) {
            var inventory = player.getInventory();

            // The player's inventory container already includes the offhand slot.
            // Do not add getOffhandItem() separately or an offhand totem is counted twice.
            for (int i = 0, size = inventory.getContainerSize(); i < size; i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(Items.TOTEM_OF_UNDYING)) {
                    count += stack.getCount();
                }
            }
        }

        if (count != cachedCount || cachedTextWidth <= 0) {
            cachedCount = count;
            cachedText = Component.literal(Integer.toString(count));
            cachedTextWidth = client.font.width(cachedText);
            cachedColor = getTotemColor(count);
        }
    }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        if (!BOLTClient.totemCounterEnabled || cachedCount <= 0) return;

        Minecraft client = Minecraft.getInstance();
        if (client.gui != null && client.gui.screen() != null
                && !(client.gui.screen() instanceof pl.smpessentials.gui.EditorScreen)) {
            return;
        }
        Player player = client.player;
        if (player == null || client.level == null || player.isCreative()) return;

        Font font = client.font;
        int x = graphics.guiWidth() / 2 - 8;
        int y = graphics.guiHeight() - 42 - font.lineHeight;
        if (player.experienceLevel > 0) y -= 8;

        int textX = x + 8 - cachedTextWidth / 2;
        int textY = y + 16 - font.lineHeight + 1;
        float scale = (float) Math.max(0.5, Math.min(1.5, BOLTClient.totemCounterScale));
        boolean dimmed = client.gui.screen() != null
                && !(client.gui.screen() instanceof GameModeSwitcherScreen);

        var pose = graphics.pose();
        pose.pushMatrix();
        if (Math.abs(scale - 1.0F) > 0.01F) {
            pose.translate(x + 8.0F, y + 8.0F);
            pose.scale(scale, scale);
            pose.translate(-(x + 8.0F), -(y + 8.0F));
        }

        // Render the stitched items-atlas sprite so animated/HD totem packs never squish into one frame,
        // and tint the sprite directly so dimming never paints a black rectangle behind it.
        int iconTint = dimmed ? 0xFF6E6E6E : 0xFFFFFFFF;
        TextureAtlas itemsAtlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS);
        TextureAtlasSprite sprite = itemsAtlas.getSprite(TOTEM_SPRITE_ID);
        if (sprite != itemsAtlas.missingSprite()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 16, 16, iconTint);
        } else {
            if (totemStack == null) totemStack = new ItemStack(Items.TOTEM_OF_UNDYING);
            graphics.item(totemStack, x, y);
        }

        if (BOLTClient.totemShowCountText) {
            int color = BOLTClient.totemColorByAmount ? cachedColor : 0xFFFFFFFF;
            if (dimmed) color = dimRgb(color, 0.45F);
            graphics.text(font, cachedText, textX, textY, color, true);
        }
        pose.popMatrix();
    }

    private static int dimRgb(int argb, float factor) {
        int a = argb & 0xFF000000;
        int r = Math.round(((argb >> 16) & 0xFF) * factor);
        int g = Math.round(((argb >> 8) & 0xFF) * factor);
        int b = Math.round((argb & 0xFF) * factor);
        return a | (r << 16) | (g << 8) | b;
    }

    private static int getTotemColor(int amount) {
        return switch (amount) {
            case 1, 2 -> 0xFFFF5555;
            case 3, 4 -> 0xFFFFAA00;
            case 5, 6 -> 0xFFFFFF55;
            case 7, 8 -> 0xFF00AA00;
            default -> 0xFF55FF55;
        };
    }
}
