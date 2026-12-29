package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySets;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runs "on_add" and "on_remove" when entities join or leave a named list (see EntitySets),
 * including when they expire. Dead entities are removed without "on_remove".
 */
public class EntitySetTrait implements TraitRegistry.RaceTrait {
    private final String set;
    private final List<ActionRegistry.RaceAction> onAdd;
    private final List<ActionRegistry.RaceAction> onRemove;

    EntitySetTrait(JsonObject json) {
        this.set = EntitySets.name(GsonHelper.getAsString(json, "set"));
        this.onAdd = ActionRegistry.listFromJson(json, "on_add");
        this.onRemove = ActionRegistry.listFromJson(json, "on_remove");
    }

    public static void added(Player player, String set, LivingEntity entity) {
        run(player, set, entity, true);
    }

    public static void removed(Player player, String set, @Nullable LivingEntity entity) {
        run(player, set, entity, false);
    }

    private static void run(Player player, String set, @Nullable LivingEntity entity, boolean added) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof EntitySetTrait declared && declared.set.equals(set)) {
                ActionRegistry.runChain(added ? declared.onAdd : declared.onRemove, player, entity, null, null);
            }
        }
    }

    /** Removes expired entries and runs on_remove for them. */
    public static void expire(ServerPlayer player, IPlayerVariables vars) {
        EntitySets sets = vars.getEntitySets();
        if (sets.isEmpty()) {
            return;
        }
        Map<String, List<UUID>> expired = sets.expire(player.level().getGameTime());
        if (expired.isEmpty()) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        expired.forEach((set, entities) -> entities.forEach(id -> removed(player, set, find(server, id))));
        BoundaryHandler.resyncVariables(player, player);
    }

    /** Removes a dead entity from every player's lists. Players stay, since they respawn. */
    public static void forget(LivingEntity entity) {
        MinecraftServer server = entity.level().getServer();
        if (entity instanceof Player || server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
            if (vars != null && vars.getEntitySets().forget(entity.getUUID())) {
                BoundaryHandler.resyncVariables(player, player);
            }
        }
    }

    /** Searches all loaded worlds. */
    @Nullable
    public static LivingEntity find(@Nullable MinecraftServer server, UUID id) {
        if (server == null) {
            return null;
        }
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("entity_set"), EntitySetTrait::new);
    }
}
