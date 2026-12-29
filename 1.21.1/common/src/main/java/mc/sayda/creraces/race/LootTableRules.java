package mc.sayda.creraces.race;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.LootTableTrait;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import javax.annotation.Nullable;

/**
 * creraces:loot_table. Uses the player who broke the block, opened the chest or killed the mob. For
 * fishing that's only known on NeoForge.
 */
public final class LootTableRules {
    private static final ThreadLocal<Boolean> REPLACING = ThreadLocal.withInitial(() -> false);

    private LootTableRules() {
    }

    /** Null to use the original table. */
    @Nullable
    public static ResourceLocation replacement(LootContext context, ResourceLocation table) {
        if (REPLACING.get()) {
            return null;
        }
        Player player = playerOf(context);
        if (player == null) {
            return null;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof LootTableTrait loot) {
                ResourceLocation replacement = loot.replacement(player, table);
                if (replacement != null) {
                    return replacement;
                }
            }
        }
        return null;
    }

    /** The replacement table isn't replaced again. */
    public static void rollInstead(Runnable roll) {
        REPLACING.set(true);
        try {
            roll.run();
        } finally {
            REPLACING.set(false);
        }
    }

    @Nullable
    private static Player playerOf(LootContext context) {
        Entity self = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (self instanceof Player player) {
            return player;
        }
        Player killer = context.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
        if (killer != null) {
            return killer;
        }
        return context.getParamOrNull(LootContextParams.ATTACKING_ENTITY) instanceof Player player ? player : null;
    }
}
