package dev.sh1de.bolt.gui;

import com.mojang.authlib.GameProfile;
import dev.sh1de.bolt.client.BOLTClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ResolvableProfile;

/** Top-right borderless player chip (username + skin face) that opens Shade Profiles. */
public final class MeldTitleProfileButton extends Button {
    private final String username;
    private final ResolvableProfile profile;

    public MeldTitleProfileButton(int x, int y, int width, int height, String username, OnPress onPress) {
        super(x, y, width, height, Component.literal(username), onPress, DEFAULT_NARRATION);
        this.username = username;
        Minecraft mc = Minecraft.getInstance();
        GameProfile gp = mc != null ? mc.getGameProfile() : null;
        this.profile = gp != null ? ResolvableProfile.createResolved(gp) : ResolvableProfile.createUnresolved(username);
        this.setTooltip(Tooltip.create(Component.literal("Shade Profiles")));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        drawChip(graphics);
    }

    private void drawChip(GuiGraphicsExtractor graphics) {
        boolean highlighted = this.isHovered() || this.isFocused();
        int alphaByte = Math.max(0, Math.min(255, Math.round(this.alpha * 255.0f)));
        if (alphaByte <= 3) return;

        if (highlighted) {
            int bgAlpha = Math.round(alphaByte * 0.16f);
            MeldRoundedGui.roundedFill(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                    4, (bgAlpha << 24) | 0xFFFFFF);
        } else if (BOLTClient.titleScreenMode == 1 && BOLTClient.uiTheme != 0) {
            int bgAlpha = Math.round(alphaByte * 0.08f);
            MeldRoundedGui.roundedFill(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                    4, (bgAlpha << 24) | 0xFFFFFF);
        }

        Font font = Minecraft.getInstance().font;
        int textY = this.getY() + (this.getHeight() - font.lineHeight) / 2 + 1;
        int rgb = highlighted ? 0xFFFFFF : 0xE6EAF2;
        int faceSize = 14;
        int faceX = this.getX() + this.getWidth() - faceSize - 3;
        int faceY = this.getY() + (this.getHeight() - faceSize) / 2;
        graphics.text(font, this.username, this.getX() + 5, textY, (alphaByte << 24) | rgb, true);
        PlayerFaceExtractor.extractRenderState(graphics, this.profile, faceX, faceY, faceSize);
    }
}
