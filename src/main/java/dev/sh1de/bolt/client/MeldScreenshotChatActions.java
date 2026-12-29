package dev.sh1de.bolt.client;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Formats Minecraft's screenshot-saved chat message into:
 * "Screenshot taken ! [Copy Image] [Open Image]" with colors,
 * delegating Copy/Open to Screenshot Overhaul's native APIs (zero per-frame overhead).
 */
public final class MeldScreenshotChatActions {
    public static final Identifier COPY_ID = Identifier.fromNamespaceAndPath("dev_sh1de", "so_copy_screenshot");
    public static final Identifier OPEN_ID = Identifier.fromNamespaceAndPath("dev_sh1de", "so_open_screenshot");

    private MeldScreenshotChatActions() {
    }

    public static Component rewriteIfScreenshot(Component message) {
        if (message == null) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gameDirectory == null) return message;
        Path screenshotsDir = mc.gameDirectory.toPath().resolve("screenshots").toAbsolutePath().normalize();

        final Path[] found = {null};
        message.visit((style, text) -> {
            if (found[0] != null) return Optional.empty();
            ClickEvent ev = style.getClickEvent();
            if (ev instanceof ClickEvent.OpenFile openFile) {
                Path candidate = validatePath(openFile.file().toPath(), screenshotsDir);
                if (candidate != null) {
                    found[0] = candidate;
                    return Optional.of(Boolean.TRUE);
                }
            }
            return Optional.empty();
        }, Style.EMPTY);

        if (found[0] == null) return message;
        String abs = found[0].toAbsolutePath().toString();
        String fileName = found[0].getFileName().toString();

        MutableComponent copyBtn = Component.literal("[Copy Image]")
                .withStyle(style -> style
                        .withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent.Custom(COPY_ID, Optional.of(StringTag.valueOf(abs))))
                        .withHoverEvent(new HoverEvent.ShowText(
                                Component.literal("Copy ").withStyle(ChatFormatting.GRAY)
                                        .append(Component.literal(fileName).withStyle(ChatFormatting.WHITE))
                                        .append(Component.literal(" to clipboard").withStyle(ChatFormatting.GRAY)))));

        MutableComponent openBtn = Component.literal("[Open Image]")
                .withStyle(style -> style
                        .withColor(ChatFormatting.AQUA)
                        .withClickEvent(new ClickEvent.Custom(OPEN_ID, Optional.of(StringTag.valueOf(abs))))
                        .withHoverEvent(new HoverEvent.ShowText(
                                Component.literal("Open ").withStyle(ChatFormatting.GRAY)
                                        .append(Component.literal(fileName).withStyle(ChatFormatting.WHITE))
                                        .append(Component.literal(" in gallery").withStyle(ChatFormatting.GRAY)))));

        return Component.literal("Screenshot taken ! ")
                .withStyle(ChatFormatting.GOLD)
                .append(copyBtn)
                .append(Component.literal(" "))
                .append(openBtn);
    }

    public static boolean handleClick(Style style, Screen parent) {
        if (style == null || !(style.getClickEvent() instanceof ClickEvent.Custom custom)) return false;
        Identifier id = custom.id();
        if (!COPY_ID.equals(id) && !OPEN_ID.equals(id)) return false;

        String rawPath = custom.payload()
                .flatMap(tag -> tag instanceof StringTag s ? s.asString() : Optional.empty())
                .orElse(null);
        if (rawPath == null || rawPath.isBlank()) return true;

        Minecraft mc = Minecraft.getInstance();
        Path screenshotsDir = mc.gameDirectory.toPath().resolve("screenshots").toAbsolutePath().normalize();
        Path filePath = validatePath(Path.of(rawPath), screenshotsDir);
        if (filePath == null) return true;

        if (COPY_ID.equals(id)) {
            copyViaScreenshotOverhaul(mc, filePath.toFile());
        } else {
            openViaScreenshotOverhaul(mc, parent, filePath);
        }
        return true;
    }

    private static void copyViaScreenshotOverhaul(Minecraft mc, File file) {
        try {
            Class<?> copyCls = Class.forName("me.Azz_9.screenshot_overhaul.client.screenshot.CopyScreenshot");
            Method copy = copyCls.getMethod("copyToClipboardWithToastError", File.class, Runnable.class, Runnable.class);
            Runnable onOk = () -> mc.execute(() -> {
                if (mc.gui != null && mc.gui.hud != null) {
                    mc.gui.hud.getChat().addClientSystemMessage(
                            Component.literal("Image copied to clipboard!").withStyle(ChatFormatting.GREEN));
                }
            });
            Runnable onFail = () -> mc.execute(() -> {
                if (mc.gui != null && mc.gui.hud != null) {
                    mc.gui.hud.getChat().addClientSystemMessage(
                            Component.literal("Failed to copy screenshot.").withStyle(ChatFormatting.RED));
                }
            });
            copy.invoke(null, file, onOk, onFail);
        } catch (Throwable err) {
            System.err.println("[Shade] CopyScreenshot failed: " + err);
        }
    }

    private static void openViaScreenshotOverhaul(Minecraft mc, Screen parent, Path target) {
        try {
            Class<?> galleryCls = Class.forName("me.Azz_9.screenshot_overhaul.client.gui.screen.ScreenshotGalleryScreen");
            Screen gallery = (Screen) galleryCls.getConstructor(Screen.class).newInstance(parent);
            mc.gui.setScreen(gallery);

            Class<?> listCls = Class.forName("me.Azz_9.screenshot_overhaul.client.screenshot.ScreenshotList");
            Class<?> shotCls = Class.forName("me.Azz_9.screenshot_overhaul.client.screenshot.Screenshot");
            Method openFull = galleryCls.getMethod("openFullView", shotCls);
            Method fileMethod = shotCls.getMethod("file");

            Consumer<List<?>> callback = shots -> mc.execute(() -> {
                if (mc.gui.screen() != gallery) return;
                for (Object shot : shots) {
                    try {
                        File f = (File) fileMethod.invoke(shot);
                        if (f != null && f.toPath().toAbsolutePath().normalize().equals(target)) {
                            openFull.invoke(gallery, shot);
                            return;
                        }
                    } catch (Throwable ignored) { }
                }
            });
            listCls.getMethod("whenScreenshotsLoaded", Consumer.class).invoke(null, callback);
        } catch (Throwable err) {
            System.err.println("[Shade] Failed to open ScreenshotGalleryScreen: " + err);
        }
    }

    private static Path validatePath(Path candidate, Path screenshotsDir) {
        try {
            Path norm = candidate.toAbsolutePath().normalize();
            String lower = norm.getFileName().toString().toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".png") && !lower.endsWith(".jpg") && !lower.endsWith(".jpeg")) return null;
            if (!norm.startsWith(screenshotsDir)) return null;
            return Files.isRegularFile(norm) ? norm : null;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
