package mc.sayda.creraces.engine;

import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Blocks that can't be placed as mini blocks, from mini_place_blacklist. */
public final class MiniBlockBlacklist {
    private MiniBlockBlacklist() {
    }

    public static boolean isAllowed(Block block) {
        return !CreRacesConfig.MINI_PLACE_BLACKLIST.get().contains(BuiltInRegistries.BLOCK.getKey(block).toString());
    }
}
