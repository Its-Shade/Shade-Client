package dev.sh1de.bolt.client;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.fabricmc.loader.impl.launch.FabricLauncherBase;

/**
 * Loads minimal MIT-licensed ModMenuApi compatibility interfaces onto the Knot classpath
 * only when standalone Mod Menu is not installed, preventing duplicate-class conflicts.
 */
public final class MeldModMenuCompatPreLaunch implements PreLaunchEntrypoint {
    private static final String RESOURCE_PATH = "/META-INF/shade-compat/modmenu-api.jar";

    @Override
    public void onPreLaunch() {
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            return;
        }
        try (InputStream in = MeldModMenuCompatPreLaunch.class.getResourceAsStream(RESOURCE_PATH)) {
            if (in == null) {
                return;
            }
            byte[] bytes = in.readAllBytes();
            Path cacheDir = FabricLoader.getInstance().getConfigDir().resolve("shade_cache");
            Files.createDirectories(cacheDir);
            Path compatJar = cacheDir.resolve("modmenu-api-compat.jar");
            if (!Files.isRegularFile(compatJar) || !Arrays.equals(Files.readAllBytes(compatJar), bytes)) {
                Files.write(compatJar, bytes);
            }
            FabricLauncherBase.getLauncher().addToClassPath(compatJar);
        } catch (Throwable error) {
            System.err.println("[Shade] Failed to load built-in ModMenuApi compatibility: " + error);
        }
    }
}
