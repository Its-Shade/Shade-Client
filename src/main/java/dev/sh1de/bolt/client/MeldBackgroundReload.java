package dev.sh1de.bolt.client;

import dev.sh1de.bolt.gui.MeldRoundedGui;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;

/** Runs post-boot resource pack reloads silently in the background with a compact corner pill instead of the black loading overlay. */
public final class MeldBackgroundReload {
    public static boolean initialBootDone;
    private static ReloadInstance activeReload;
    private static Consumer<Optional<Throwable>> activeOnFinish;
    private static float smoothProgress;

    private MeldBackgroundReload() {
    }

    public static void startBackground(ReloadInstance reload, Consumer<Optional<Throwable>> onFinish) {
        if (reload == null) return;
        // If a previous background reload is still finishing, wait cleanly by replacing the tracker
        activeReload = reload;
        activeOnFinish = onFinish;
        smoothProgress = 0.0f;
    }

    public static boolean isReloading() {
        return activeReload != null;
    }

    public static void tick() {
        if (activeReload == null) return;
        float actual = Mth.clamp(activeReload.getActualProgress(), 0.0f, 1.0f);
        smoothProgress = Mth.clamp(smoothProgress * 0.72f + actual * 0.28f, 0.0f, 1.0f);
        if (activeReload.isDone()) {
            ReloadInstance done = activeReload;
            Consumer<Optional<Throwable>> finish = activeOnFinish;
            activeReload = null;
            activeOnFinish = null;
            smoothProgress = 1.0f;
            if (finish != null) {
                try {
                    done.checkExceptions();
                    finish.accept(Optional.empty());
                } catch (Throwable error) {
                    finish.accept(Optional.of(error));
                }
            }
        }
    }

    public static void renderToast(GuiGraphicsExtractor g) {
        if (activeReload == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) return;
        Font font = mc.font;
        int w = 138;
        int h = 20;
        int x = g.guiWidth() - w - 8;
        int y = 8;

        int pct = Math.round(Mth.clamp(Math.max(smoothProgress, activeReload.getActualProgress()), 0.0f, 1.0f) * 100.0f);
        String label = "Reloading packs... " + pct + "%";

        int mode = BOLTClient.uiTheme;
        if (mode == 2) {
            MeldRoundedGui.roundedHollowPanel(g, x, y, w, h, 5, 0xCC141417, 0xCCF4F4F5);
        } else if (mode == 1) {
            MeldRoundedGui.sharpHollowPanel(g, x, y, w, h, 0xEE18181B, 0xFF52525B);
        } else {
            MeldRoundedGui.vanillaPanel(g, x, y, w, h, 0xFF5C5C5C, 0xFF949494, 0xFF333333);
        }
        g.text(font, label, x + 7, y + 5, 0xFFF4F4F5, true);

        int barX = x + 6;
        int barY = y + h - 4;
        int barW = w - 12;
        int fillW = Math.round(barW * (pct / 100.0f));
        g.fill(barX, barY, barX + barW, barY + 2, 0x55FFFFFF);
        if (fillW > 0) {
            g.fill(barX, barY, barX + fillW, barY + 2, mode == 0 ? 0xFF72C058 : 0xFFF4F4F5);
        }
    }
}
