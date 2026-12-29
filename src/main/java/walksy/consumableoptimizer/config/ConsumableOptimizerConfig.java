package walksy.consumableoptimizer.config;

import main.walksy.lib.api.WalksyLibApi;
import main.walksy.lib.api.config.Config;
import main.walksy.lib.api.config.option.Category;
import main.walksy.lib.api.config.option.OptionGroup;
import main.walksy.lib.api.config.option.Options;
import main.walksy.lib.api.config.PathUtils;
import net.minecraft.client.Minecraft;

public final class ConsumableOptimizerConfig implements WalksyLibApi {
    public static boolean modEnabled = true;
    private static boolean disabledByServer;

    public static boolean shouldOptimize() {
        return modEnabled && !disabledByServer && !Minecraft.getInstance().hasSingleplayerServer();
    }

    @Override
    public Config define() {
        return Config.builder()
            .path(PathUtils.ofConfigDir("consumableoptimizer"))
            .allowOptOutFromServer(disabled -> disabledByServer = disabled)
            .category(Category.builder("General")
                .group(OptionGroup.builder("General Options")
                    .option(Options.ofBoolean("Mod Enabled", () -> modEnabled, true, value -> modEnabled = value).build())
                    .build())
                .build())
            .build();
    }
}
