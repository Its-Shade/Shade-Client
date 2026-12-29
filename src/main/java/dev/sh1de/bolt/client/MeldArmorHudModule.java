package dev.sh1de.bolt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import pl.smpessentials.module.HudModule;

public final class MeldArmorHudModule extends HudModule {
    public static final MeldArmorHudModule INSTANCE = new MeldArmorHudModule();

    private MeldArmorHudModule() {
        super("meld_armor_hud", "Uku Armor HUD",
                "Shade's draggable armor durability HUD.", true, -1, -1);
    }

    @Override
    public int width(boolean preview) {
        return ArmorHudRenderer.width(preview);
    }

    @Override
    public int height(boolean preview) {
        return ArmorHudRenderer.height(preview);
    }

    @Override
    public int defaultLeft(int guiWidth, int scaledWidth) {
        int offhandOffset = Minecraft.getInstance().player != null
                && !Minecraft.getInstance().player.getOffhandItem().isEmpty() ? 29 : 0;
        return guiWidth / 2 - 98 - offhandOffset - scaledWidth;
    }

    @Override
    public int defaultTop(int guiHeight, int scaledHeight) {
        return guiHeight - scaledHeight;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, boolean preview) {
        ArmorHudRenderer.renderContent(graphics, Minecraft.getInstance().getDeltaTracker(), preview);
    }
}
