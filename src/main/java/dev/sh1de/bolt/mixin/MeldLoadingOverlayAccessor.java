package dev.sh1de.bolt.mixin;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LoadingOverlay.class)
public interface MeldLoadingOverlayAccessor {
    @Accessor("reload")
    ReloadInstance meld$getReload();

    @Accessor("onFinish")
    Consumer<Optional<Throwable>> meld$getOnFinish();
}
