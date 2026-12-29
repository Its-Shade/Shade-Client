package dev.sh1de.bolt.client;

import com.mojang.blaze3d.platform.Window;
import dev.sh1de.bolt.gui.MeldKeybindsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import pl.smpessentials.gui.EditorScreen;
import pl.smpessentials.gui.ModulesScreen;

/** Applies per-menu custom GUI scale overrides while keeping the in-game HUD locked to its own scale behind every menu. */
public final class MeldMenuScale {
    public static boolean enabled = true;
    /** 0 = Use game default, 1..5 = Override GUI scale. */
    public static int hudScale = 0;
    public static int titleScale = 0;
    public static int meldScale = 0;
    public static int pauseScale = 0;
    public static int inventoryScale = 0;
    public static int multiplayerScale = 0;
    public static int keybindsScale = 0;

    private static boolean applying;

    // Independent HUD render-pass scaling state (keeps HUD size locked behind Pause/Meld/Inventory/Options)
    public static boolean hudScaleActive;
    public static int hudOverrideW;
    public static int hudOverrideH;
    public static int hudOverridePx;
    private static boolean hudPosePushed;

    private MeldMenuScale() {
    }

    public static int effectiveGuiScale(Screen screen, int vanillaScale) {
        if (!enabled) return vanillaScale;
        int override = overrideFor(screen);
        return override > 0 ? override : vanillaScale;
    }

    private static int overrideFor(Screen screen) {
        if (screen == null
                || screen instanceof ChatScreen
                || screen instanceof GameModeSwitcherScreen
                || screen instanceof LevelLoadingScreen
                || screen instanceof ProgressScreen
                || screen instanceof GenericMessageScreen
                || screen instanceof ConnectScreen) {
            return hudScale;
        }
        if (screen instanceof TitleScreen) return titleScale;
        if (screen instanceof ModulesScreen || screen instanceof EditorScreen) return meldScale;
        String cls = screen.getClass().getName();
        if (cls.startsWith("dev.sh1de.bolt.gui.Meld") && !(screen instanceof MeldKeybindsScreen)) return meldScale;
        if (cls.startsWith("dev.sh1de.bolt.resourcify.")) return meldScale;
        if (screen instanceof MeldKeybindsScreen || screen instanceof KeyBindsScreen) return keybindsScale;
        if (screen instanceof JoinMultiplayerScreen || screen instanceof PackSelectionScreen) return multiplayerScale;
        if (screen instanceof AbstractContainerScreen<?>) return inventoryScale;
        if (screen instanceof PauseScreen || screen instanceof OptionsScreen || screen instanceof OptionsSubScreen) {
            return pauseScale;
        }
        return 0;
    }

    public static void beginHudScale(GuiGraphicsExtractor graphics) {
        hudScaleActive = false;
        hudPosePushed = false;
        if (!enabled || graphics == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null || mc.options == null) return;

        Window win = mc.getWindow();
        int desiredHud = hudScale > 0 ? hudScale : mc.options.guiScale().get();
        int hudPx = win.calculateScale(desiredHud, mc.isEnforceUnicode());
        int curPx = win.getGuiScale();
        if (hudPx <= 0 || curPx <= 0 || hudPx == curPx) return;

        float ratio = hudPx / (float) curPx;
        hudOverridePx = hudPx;
        hudOverrideW = (int) Math.ceil(win.getWidth() / (double) hudPx);
        hudOverrideH = (int) Math.ceil(win.getHeight() / (double) hudPx);
        hudScaleActive = true;
        hudPosePushed = true;
        graphics.pose().pushMatrix();
        graphics.pose().scale(ratio, ratio);
    }

    /** Ensures in-game window GUI scale never stays stuck at vanilla default after joining a world/server or Essential resizing. */
    public static void tick(Minecraft mc) {
        if (!enabled || applying || mc == null || mc.getWindow() == null || mc.options == null || mc.gui == null) return;
        Screen screen = mc.gui.screen();
        if (screen != null) return;
        int desired = effectiveGuiScale(null, mc.options.guiScale().get());
        int targetPx = mc.getWindow().calculateScale(desired, mc.isEnforceUnicode());
        if (targetPx > 0 && targetPx != mc.getWindow().getGuiScale()) {
            applying = true;
            try {
                mc.resizeGui();
            } finally {
                applying = false;
            }
        }
    }

    public static void endHudScale(GuiGraphicsExtractor graphics) {
        if (hudPosePushed && graphics != null) {
            graphics.pose().popMatrix();
        }
        hudPosePushed = false;
        hudScaleActive = false;
    }

    public static void onScreenChanged(Minecraft mc, Screen screen) {
        if (applying || mc == null || mc.getWindow() == null || mc.options == null) return;
        int vanilla = mc.options.guiScale().get();
        int desired = effectiveGuiScale(screen, vanilla);
        int targetPx = mc.getWindow().calculateScale(desired, mc.isEnforceUnicode());
        if (targetPx != mc.getWindow().getGuiScale()) {
            applying = true;
            try {
                mc.resizeGui();
            } finally {
                applying = false;
            }
        }
    }
}
