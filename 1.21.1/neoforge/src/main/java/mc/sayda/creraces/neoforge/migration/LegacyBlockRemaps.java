package mc.sayda.creraces.neoforge.migration;

import mc.sayda.creraces.CreRaces;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Maps ids from CreRaces Classic to the ones here, for old chunks and inventories. Some blocks have
 * the same id in both (oceanic_statue, angelic_sculpture, volcanic_idol). NeoForge has no
 * MissingMappingsEvent, so this uses registry aliases, which only need names.
 */
public final class LegacyBlockRemaps {
    private static final Map<String, String> BLOCK_REMAPS = Map.of(
            "tori_bell", "torii_bell",
            "weathered_tori_bell", "weathered_torii_bell",
            "blue_mushroom", "veil_mushroom",
            // Holy Water and dryad totem
            "blessed_water", "eterveil",
            "dryad_totem", "forest_totem",
            // Classic had separate blocks for these, here it's a block state
            "runic_altar_active", "runic_altar",
            "runic_enhancer_active", "runic_enhancer"
    );

    private static final Map<String, String> BLOCK_ENTITY_REMAPS = Map.of(
            "tori_bell", "torii_bell"
    );

    private static final Map<String, String> ITEM_REMAPS = Map.of(
            "blessed_water_bucket", "eterveil_bucket",
            // Runes start with rune_ here
            "clear_rune", "rune_clear",
            "fire_rune", "rune_fire",
            "water_rune", "rune_water",
            "earth_rune", "rune_earth",
            "air_rune", "rune_air",
            "runic_altar_active", "runic_altar",
            "runic_enhancer_active", "runic_enhancer"
    );

    private static final Map<String, String> FLUID_REMAPS = Map.of(
            "blessed_water", "eterveil",
            "blessed_water_flowing", "eterveil_flowing"
    );

    private LegacyBlockRemaps() {}

    public static void init() {
        addAliases(BuiltInRegistries.BLOCK, BLOCK_REMAPS, "block");
        addAliases(BuiltInRegistries.BLOCK_ENTITY_TYPE, BLOCK_ENTITY_REMAPS, "block entity");
        addAliases(BuiltInRegistries.ITEM, ITEM_REMAPS, "item");
        addAliases(BuiltInRegistries.FLUID, FLUID_REMAPS, "fluid");
    }

    private static void addAliases(Registry<?> registry, Map<String, String> remaps, String kind) {
        remaps.forEach((legacyPath, currentPath) -> {
            ResourceLocation from = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, legacyPath);
            ResourceLocation to = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, currentPath);
            registry.addAlias(from, to);
            CreRaces.LOGGER.debug("Aliased legacy {} {} -> {}", kind, from, to);
        });
    }
}
