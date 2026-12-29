package cc.cassian.clickthrough.config;

import java.util.List;

public final class ModConfig {
    public boolean onlycontainers = true;
    public boolean sneaktodye = false;
    public boolean displayActiveTextAsTitle = true;
    public List<String> containers = List.of(
            "minecraft:ender_chest", "minecraft:vault", "minecraft:composter",
            "minecraft:respawn_anchor", "minecraft:jukebox", "minecraft:decorated_pot",
            "minecraft:chiseled_bookshelf", "minecraft:beacon", "minecraft:stonecutter",
            "minecraft:grindstone", "minecraft:crafting_table"
    );
}
