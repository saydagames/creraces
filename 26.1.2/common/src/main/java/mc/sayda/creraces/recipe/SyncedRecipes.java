package mc.sayda.creraces.recipe;

import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncRecipesPacket;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The mod's own recipes on both sides. Vanilla doesn't send recipes to clients, so this does it for
 * the Runic Control Panel and JEI.
 */
public final class SyncedRecipes {
    private static final List<Runnable> SYNC_LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile List<RecipeHolder<?>> fromServer = List.of();

    private SyncedRecipes() {
    }

    /** All recipes of a type, on clients the ones they received. */
    public static <T extends Recipe<?>> List<RecipeHolder<T>> all(Level level, RecipeType<T> type) {
        return level instanceof ServerLevel serverLevel
                ? ofType(serverLevel.recipeAccess().getRecipes(), type) : received(type);
    }

    /** Recipes of a type that the server sent. */
    public static <T extends Recipe<?>> List<RecipeHolder<T>> received(RecipeType<T> type) {
        return ofType(fromServer, type);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Recipe<?>> List<RecipeHolder<T>> ofType(Collection<RecipeHolder<?>> recipes,
            RecipeType<T> type) {
        return recipes.stream()
                .filter(holder -> holder.value().getType() == type)
                .map(holder -> (RecipeHolder<T>) holder)
                .toList();
    }

    public static void send(ServerPlayer player) {
        Set<RecipeType<?>> types = Set.of(ModRecipes.FAIRY_SOURCE_TYPE.get(), ModRecipes.RUNIC_ALTAR_TYPE.get(),
                ModRecipes.RUNIC_RITUAL_TYPE.get());
        List<RecipeHolder<?>> recipes = player.level().getServer().getRecipeManager().getRecipes().stream()
                .filter(holder -> types.contains(holder.value().getType()))
                .toList();
        BoundaryHandler.syncRecipesToPlayer(player, new SyncRecipesPacket(recipes));
    }

    /** Replaces the client's recipes and notifies listeners (JEI). */
    public static void receive(List<RecipeHolder<?>> recipes) {
        fromServer = List.copyOf(recipes);
        SYNC_LISTENERS.forEach(Runnable::run);
    }

    public static void addSyncListener(Runnable listener) {
        SYNC_LISTENERS.add(listener);
    }
}
