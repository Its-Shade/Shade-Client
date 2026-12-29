package dbrighthd.elytratrails;

import dbrighthd.elytratrails.config.ConfigManager;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.config.pack.TrailPackConfigManager;
import dbrighthd.elytratrails.handler.ParticleHandler;
import dbrighthd.elytratrails.network.RegisterPacketsClient;
import dbrighthd.elytratrails.rendering.TrailPipelines;
import dbrighthd.elytratrails.rendering.TrailSystem;
import dbrighthd.elytratrails.rendering.TrailTextureRegistry;
import dbrighthd.elytratrails.twirling.EaseTypes;
import dbrighthd.elytratrails.util.ElytraTimeUtil;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

public final class ElytraTrailsClient implements ClientModInitializer {
    private static ModConfig modConfig;

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        refreshConfig();
        ElytraTimeUtil.init();
        EaseTypes.registerTypes();
        TrailPipelines.init();
        TrailSystem.init();
        ParticleHandler.init();
        dbrighthd.elytratrails.network.ClientPlayerConfigStore.refreshLocalConfigs();
        RegisterPacketsClient.initClient();
        TrailPackConfigManager.setDefaultSampleSettings();
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public Identifier getFabricId() {
                return Identifier.fromNamespaceAndPath("elytratrails", "trail_pack_configs");
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                TrailTextureRegistry.reloadNow(manager);
                TrailPackConfigManager.reloadPresets(manager);
                TrailPackConfigManager.reload(manager);
                TrailSystem.getTrailManager().removeAllTrails();
            }
        });
    }

    public static ModConfig getConfig() {
        return modConfig;
    }

    public static void setConfig(ModConfig config) {
        ConfigManager.save(config);
        refreshConfig();
    }

    public static void refreshConfig() {
        modConfig = ConfigManager.getConfig();
    }
}


