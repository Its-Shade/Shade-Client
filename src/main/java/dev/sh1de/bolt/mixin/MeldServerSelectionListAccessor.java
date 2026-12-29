package dev.sh1de.bolt.mixin;

import java.util.List;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ServerSelectionList.class)
public interface MeldServerSelectionListAccessor {
    @Accessor("onlineServers")
    List<ServerSelectionList.OnlineServerEntry> meld$getOnlineServers();

    @Accessor("screen")
    JoinMultiplayerScreen meld$getScreen();

    @Invoker("refreshEntries")
    void meld$refreshEntries();
}
