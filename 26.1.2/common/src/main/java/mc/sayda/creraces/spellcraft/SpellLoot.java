package mc.sayda.creraces.spellcraft;

import dev.architectury.event.events.common.LootEvent;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.Set;

/**
 * Adds premade spell pages and sometimes a cloning template to some vanilla chests, from the
 * creraces:chests/spell_pages loot table.
 */
@SuppressWarnings("null")
public final class SpellLoot {
    private static final ResourceKey<LootTable> SPELL_PAGES = ResourceKey.create(Registries.LOOT_TABLE,
            CreRaces.id("chests/spell_pages"));
    private static final Set<ResourceKey<LootTable>> CHESTS = Set.of(BuiltInLootTables.SIMPLE_DUNGEON,
            BuiltInLootTables.STRONGHOLD_LIBRARY, BuiltInLootTables.ANCIENT_CITY, BuiltInLootTables.WOODLAND_MANSION,
            BuiltInLootTables.JUNGLE_TEMPLE);
    private static final float CHANCE = 0.2f;

    private SpellLoot() {
    }

    // Architectury marks the event's method for removal
    @SuppressWarnings("removal")
    public static void register() {
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> {
            if (builtin && CHESTS.contains(key)) {
                context.addPool(LootPool.lootPool()
                        .add(NestedLootTable.lootTableReference(SPELL_PAGES))
                        .when(LootItemRandomChanceCondition.randomChance(CHANCE)));
            }
        });
    }
}
