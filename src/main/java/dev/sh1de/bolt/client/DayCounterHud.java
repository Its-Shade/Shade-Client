package dev.sh1de.bolt.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import pl.smpessentials.module.Setting;
import pl.smpessentials.module.TextHudModule;

/**
 * Minimal Dark Glass Day Counter HUD matching Shade's FPS/Ping/Coordinates HUD modules.
 * Automatically draggable/scalable in Edit HUD and persisted in smpessentials.json & profiles.
 */
public final class DayCounterHud extends TextHudModule {
    public final Setting.BoolSetting startAtOne;

    public DayCounterHud() {
        super("meld_day_counter", "Day Counter", "Shows the current Minecraft world day.", true, 2, 74);
        this.startAtOne = bool("start_at_one", "Start At Day 1", true);
    }

    @Override
    public List<String> lines(Minecraft client) {
        if (client == null || client.level == null) {
            return preview();
        }
        long ticks = Math.max(0L, client.level.getOverworldClockTime());
        long day = (ticks / 24000L) + (this.startAtOne.value ? 1L : 0L);
        return List.of("Day " + day);
    }

    @Override
    public List<String> preview() {
        return List.of(this.startAtOne.value ? "Day 1" : "Day 0");
    }
}
