package mc.sayda.creraces.spellcraft;

import dev.architectury.event.events.common.LootEvent;
import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootTableReference;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import java.util.Set;

/**
 * Adds premade spell pages and sometimes a cloning template to some vanilla chests, from the
 * creraces:chests/spell_pages loot table.
 */
@SuppressWarnings("null")
public final class SpellLoot {
    private static final ResourceLocation SPELL_PAGES = CreRaces.id("chests/spell_pages");
    private static final Set<ResourceLocation> CHESTS = Set.of(BuiltInLootTables.SIMPLE_DUNGEON,
            BuiltInLootTables.STRONGHOLD_LIBRARY, BuiltInLootTables.ANCIENT_CITY, BuiltInLootTables.WOODLAND_MANSION,
            BuiltInLootTables.JUNGLE_TEMPLE);
    private static final float CHANCE = 0.2f;

    private SpellLoot() {
    }

    public static void register() {
        LootEvent.MODIFY_LOOT_TABLE.register((lootData, id, context, builtin) -> {
            if (builtin && CHESTS.contains(id)) {
                context.addPool(LootPool.lootPool()
                        .add(LootTableReference.lootTableReference(SPELL_PAGES))
                        .when(LootItemRandomChanceCondition.randomChance(CHANCE)));
            }
        });
    }
}
