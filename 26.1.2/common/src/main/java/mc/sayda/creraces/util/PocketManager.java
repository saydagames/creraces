package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.atomic.AtomicInteger;

/** Assigns pocket plots by index, the next one is saved with the server. */
public class PocketManager {
    private static final int FIRST_INDEX = 1;
    /** In a grid with POCKET_DIM_SPACING blocks between them. */
    private static final int PLOTS_PER_ROW = 1000;

    private static final AtomicInteger NEXT_POCKET_INDEX = new AtomicInteger(FIRST_INDEX);

    // Saved as <world>/data/creraces/pockets.dat, without DataFixTypes
    private static final SavedDataType<Data> TYPE = new SavedDataType<>(CreRaces.id("pockets"), Data::new,
            CompoundTag.CODEC.xmap(tag -> {
                NEXT_POCKET_INDEX.set(tag.getIntOr("next_pocket_index", 1));
                return new Data();
            }, Data::toTag), null);

    private static volatile MinecraftServer currentServer = null;
    /** Only for saving, the value is NEXT_POCKET_INDEX. */
    private static Data currentData;

    private static class Data extends SavedData {
        private CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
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
            server.getDataStorage().scheduleSave();
        }
    }

    public static void load(MinecraftServer server) {
        currentServer = server;
        // Reset for worlds without pockets, as another one could have been open before
        NEXT_POCKET_INDEX.set(FIRST_INDEX);
        currentData = server.getDataStorage().computeIfAbsent(TYPE);
        CreRaces.LOGGER.info("Loaded pocket registry (next index: {}).", NEXT_POCKET_INDEX.get());
    }
}
