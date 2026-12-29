package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.atomic.AtomicInteger;

/** Assigns pocket plots by index, the next one is saved with the overworld. */
public class PocketManager {
    private static final String DATA_ID = "creraces_pockets";

    private static final int FIRST_INDEX = 1;
    /** In a grid with POCKET_DIM_SPACING blocks between them. */
    private static final int PLOTS_PER_ROW = 1000;

    private static final AtomicInteger NEXT_POCKET_INDEX = new AtomicInteger(FIRST_INDEX);
    private static volatile MinecraftServer currentServer = null;
    /** Only for saving, the value is NEXT_POCKET_INDEX. */
    private static Data currentData;

    private static class Data extends SavedData {
        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("next_pocket_index", NEXT_POCKET_INDEX.get());
            return tag;
        }
    }

    public static int getNextIndex() {
        int index = NEXT_POCKET_INDEX.getAndIncrement();
        if (currentData != null) currentData.setDirty();
        MinecraftServer srv = currentServer;
        if (srv != null) {
            save(srv);
        }
        return index;
    }

    public static Vec3 plotCorner(int index) {
        double spacing = CreRacesConfig.POCKET_DIM_SPACING.get();
        return new Vec3(spacing * (index % PLOTS_PER_ROW), CreRacesConfig.POCKET_DIM_Y.get(),
                spacing * (index / PLOTS_PER_ROW));
    }

    public static void onServerStop() {
        currentServer = null;
    }

    /** Saves right away, so a crash can't assign the same pocket twice. */
    public static void save(MinecraftServer server) {
        if (currentData != null) {
            currentData.setDirty();
            server.overworld().getDataStorage().save();
        }
    }

    public static void load(MinecraftServer server) {
        currentServer = server;
        // Reset for worlds without pockets, as another one could have been open before
        NEXT_POCKET_INDEX.set(FIRST_INDEX);
        ServerLevel overworld = server.overworld();
        // No datafixer, NeoForge and Fabric API allow null here
        SavedData.Factory<Data> factory = new SavedData.Factory<>(
                Data::new,
                (tag, registries) -> {
                    NEXT_POCKET_INDEX.set(tag.getInt("next_pocket_index"));
                    return new Data();
                },
                null);
        currentData = overworld.getDataStorage().computeIfAbsent(factory, DATA_ID);
        CreRaces.LOGGER.info("Loaded pocket registry (next index: {}).", NEXT_POCKET_INDEX.get());
    }
}
