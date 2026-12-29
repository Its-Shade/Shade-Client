package dev.sh1de.bolt.client;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.jetbrains.annotations.Nullable;

/**
 * Shared guards for Hide Self Nametag and Nametag Logo across vanilla players and
 * custom server-side nametag entities (ArmorStands / Display.TextDisplay, e.g. Minemen).
 */
public final class MeldSelfNametagHelper {
    private static String cachedNameRaw = "";
    private static String cachedNameLower = "";

    private static int lastSelfTagAnchorTick = Integer.MIN_VALUE;
    private static double lastSelfTagAnchorX;
    private static double lastSelfTagAnchorZ;

    private MeldSelfNametagHelper() {
    }

    public static boolean isThirdPersonSelfHidden() {
        if (!BOLTClient.hideSelfNametagEnabled) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.player != null && mc.options != null
                && !mc.options.getCameraType().isFirstPerson();
    }

    public static boolean shouldHideAvatar(Avatar entity) {
        if (!isThirdPersonSelfHidden()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc != null && entity == mc.player;
    }

    public static boolean shouldHideRenderState(EntityRenderState state) {
        if (!isThirdPersonSelfHidden() || !(state instanceof AvatarRenderState avatarState)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.player != null && avatarState.id == mc.player.getId();
    }

    /**
     * Suppresses invisible ArmorStand / Display.TextDisplay server-side nametags
     * attached to the local player (direct or stacked passenger) or hovering directly
     * locked onto the local player's head containing the player's username/sibling stat stack.
     */
    public static boolean shouldHideServerSelfTag(Entity entity,
                                                  @Nullable Component primaryText,
                                                  @Nullable Component secondaryText) {
        if (!isThirdPersonSelfHidden() || entity == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer self = mc != null ? mc.player : null;
        if (self == null) {
            return false;
        }

        if (entity.getVehicle() == self || entity.getRootVehicle() == self) {
            if (entity instanceof Display.TextDisplay) {
                return true;
            }
            if (entity instanceof ArmorStand armorStand) {
                return armorStand.isInvisible() || armorStand.isMarker() || armorStand.hasCustomName();
            }
        }

        if (entity instanceof ArmorStand armorStand && !armorStand.isInvisible() && !armorStand.isMarker()) {
            return false;
        }

        double dx = entity.getX() - self.getX();
        double dz = entity.getZ() - self.getZ();
        if (dx * dx + dz * dz > 0.75 * 0.75) {
            return false;
        }
        double dy = entity.getY() - self.getY();
        if (dy < 0.4 || dy > self.getBbHeight() + 1.9) {
            return false;
        }

        if (Math.abs(self.tickCount - lastSelfTagAnchorTick) <= 2
                && Math.abs(entity.getX() - lastSelfTagAnchorX) <= 0.14
                && Math.abs(entity.getZ() - lastSelfTagAnchorZ) <= 0.14) {
            return true;
        }

        String selfLower = selfNameLower(self);
        if (selfLower.isEmpty()) {
            return false;
        }
        if (containsNormalized(primaryText, selfLower) || containsNormalized(secondaryText, selfLower)) {
            lastSelfTagAnchorTick = self.tickCount;
            lastSelfTagAnchorX = entity.getX();
            lastSelfTagAnchorZ = entity.getZ();
            return true;
        }
        return false;
    }

    /**
     * Checks whether a custom nametag entity line matches an active online/local player attached to or
     * standing beneath it, ignoring rank/star-only lines (e.g. "28☆") and lobby NPCs/holograms.
     */
    public static boolean matchesTrackedPlayerLine(Entity entity, @Nullable Component component) {
        if (component == null) {
            return false;
        }
        return matchesTrackedPlayerLine(entity, component.getString());
    }

    public static boolean matchesTrackedPlayerLine(Entity entity, @Nullable String rawLine) {
        if (!BOLTClient.nametagLogoEnabled || entity == null || rawLine == null || rawLine.isEmpty()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) {
            return false;
        }
        if (entity instanceof ArmorStand armorStand && !armorStand.isInvisible() && !armorStand.isMarker()) {
            return false;
        }

        String plain = stripFormattingCodes(rawLine).trim();
        if (plain.isEmpty() || plain.length() > 48) {
            return false;
        }
        String lower = plain.toLowerCase(Locale.ROOT);
        if (lower.startsWith("#") || lower.contains("click to") || lower.startsWith("online:")) {
            return false;
        }

        LocalPlayer self = mc.player;
        boolean hideSelf = isThirdPersonSelfHidden();
        List<AbstractClientPlayer> players = mc.level.players();

        for (int i = 0; i < players.size(); i++) {
            AbstractClientPlayer player = players.get(i);
            if (player == null) {
                continue;
            }
            if (!ShadeUsers.isShadeUser(player.getUUID())) {
                continue;
            }
            if (player == self && hideSelf) {
                continue;
            }

            if (!isEntityForPlayer(entity, player)) {
                continue;
            }
            String playerName = player.getScoreboardName();
            if (ShadeUsers.isShadeUserName(playerName) && containsUsernameToken(lower, playerName)) {
                return true;
            }
        }
        return false;
    }

    public static String toPlainString(FormattedCharSequence sequence) {
        if (sequence == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(32);
        sequence.accept((index, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            return true;
        });
        return sb.toString();
    }

    private static boolean isEntityForPlayer(Entity entity, AbstractClientPlayer player) {
        if (entity.getRootVehicle() == player || entity.getVehicle() == player) {
            return true;
        }
        double dx = entity.getX() - player.getX();
        double dz = entity.getZ() - player.getZ();
        if (dx * dx + dz * dz > 1.35 * 1.35) {
            return false;
        }
        double dy = entity.getY() - player.getY();
        return dy >= 0.4 && dy <= player.getBbHeight() + 2.8;
    }

    private static boolean containsUsernameToken(String textLower, @Nullable String username) {
        if (username == null || username.length() < 3) {
            return false;
        }
        String nameLower = username.toLowerCase(Locale.ROOT);
        int idx = 0;
        int len = nameLower.length();
        while ((idx = textLower.indexOf(nameLower, idx)) >= 0) {
            boolean startOk = idx == 0 || !isIdentChar(textLower.charAt(idx - 1));
            int after = idx + len;
            boolean endOk = after >= textLower.length() || !isIdentChar(textLower.charAt(after));
            if (startOk && endOk) {
                return true;
            }
            idx += 1;
        }
        return false;
    }

    private static boolean isIdentChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_';
    }

    private static String selfNameLower(LocalPlayer self) {
        String raw = self.getScoreboardName();
        if (raw == null || raw.isEmpty()) {
            raw = self.getName().getString();
        }
        if (raw == null) {
            return "";
        }
        if (!raw.equals(cachedNameRaw)) {
            cachedNameRaw = raw;
            cachedNameLower = raw.toLowerCase(Locale.ROOT);
        }
        return cachedNameLower;
    }

    private static boolean containsNormalized(@Nullable Component component, String needleLower) {
        if (component == null) {
            return false;
        }
        String raw = component.getString();
        if (raw == null || raw.length() < needleLower.length()) {
            return false;
        }
        String stripped = stripFormattingCodes(raw);
        return stripped.toLowerCase(Locale.ROOT).contains(needleLower);
    }

    private static String stripFormattingCodes(String input) {
        int sectionIdx = input.indexOf('\u00A7');
        if (sectionIdx < 0) {
            return input;
        }
        StringBuilder sb = new StringBuilder(input.length());
        int len = input.length();
        for (int i = 0; i < len; i++) {
            char ch = input.charAt(i);
            if (ch == '\u00A7' && i + 1 < len) {
                i++;
                continue;
            }
            sb.append(ch);
        }
        return sb.toString();
    }
}
