package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonElement;
import dev.architectury.utils.GameInstance;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncSpellcraftingPacket;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nonnull;
import java.util.Collection;
import java.util.Map;

/** Loads data/&lt;namespace&gt;/spellcrafting/. File names don't matter, all files in a folder are used. */
public class SpellcraftingManager extends SimplePreparableReloadListener<SpellcraftingManager.Files> {
    private static final String FOLDER = "spellcrafting/";

    record Files(Collection<JsonElement> modifiers, Collection<JsonElement> blacklists,
            Map<ResourceLocation, JsonElement> areas, Map<ResourceLocation, JsonElement> functions,
            Map<ResourceLocation, JsonElement> spells) {
    }

    public static SyncSpellcraftingPacket createSyncPacket() {
        return new SyncSpellcraftingPacket(SpellcraftingData.current().toSync());
    }

    /** See {@link SpellcraftingData#toSync}. */
    public static void syncFromServer(Map<ResourceLocation, String> sync) {
        SpellcraftingData.replace(SpellcraftingData.fromSync(sync));
    }

    @Override
    @Nonnull
    protected Files prepare(@Nonnull ResourceManager resourceManager, @Nonnull ProfilerFiller profiler) {
        return new Files(
                GsonHelper.getJsonFiles(resourceManager, FOLDER + "modifiers").values(),
                GsonHelper.getJsonFiles(resourceManager, FOLDER + "blacklist").values(),
                GsonHelper.getJsonFiles(resourceManager, FOLDER + "areas"),
                GsonHelper.getJsonFiles(resourceManager, FOLDER + "functions"),
                GsonHelper.getJsonFiles(resourceManager, FOLDER + "spells"));
    }

    @Override
    protected void apply(@Nonnull Files files, @Nonnull ResourceManager resourceManager,
            @Nonnull ProfilerFiller profiler) {
        SpellcraftingData data = SpellcraftingData.build(files.modifiers(), files.blacklists(), files.areas(),
                files.functions(), files.spells());
        SpellcraftingData.replace(data);
        CreRaces.LOGGER.info("Loaded spellcrafting: {} areas, {} functions, {} premade spells",
                data.areas().size(), data.functions().size(), files.spells().size());

        MinecraftServer server = GameInstance.getServer();
        if (server != null) {
            SyncSpellcraftingPacket packet = createSyncPacket();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                BoundaryHandler.syncSpellcraftingToPlayer(player, packet);
            }
        }
    }
}
