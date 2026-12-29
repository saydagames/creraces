package mc.sayda.creraces.forge.migration;

import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.MissingMappingsEvent;

import java.util.Map;

/**
 * Maps ids from CreRaces Classic to the ones here, for old chunks and inventories. Some blocks have
 * the same id in both (oceanic_statue, angelic_sculpture, volcanic_idol).
 */
public final class LegacyBlockRemaps {
    private static final Map<String, RegistrySupplier<Block>> BLOCK_REMAPS = Map.of(
            "tori_bell", ModBlocks.TORII_BELL,
            "weathered_tori_bell", ModBlocks.WEATHERED_TORII_BELL,
            "blue_mushroom", ModBlocks.VEIL_MUSHROOM,
            // Holy Water and dryad totem
            "blessed_water", ModBlocks.ETERVEIL_BLOCK,
            "dryad_totem", ModBlocks.DRYAD_TOTEM,
            // Classic had separate blocks for these, here it's a block state
            "runic_altar_active", ModBlocks.RUNIC_ALTAR,
            "runic_enhancer_active", ModBlocks.RUNIC_ENHANCER
    );

    private static final Map<String, RegistrySupplier<Item>> ITEM_REMAPS = Map.of(
            "blessed_water_bucket", ModItems.ETERVEIL_BUCKET,
            // Runes start with rune_ here
            "clear_rune", ModItems.RUNE_CLEAR,
            "fire_rune", ModItems.RUNE_FIRE,
            "water_rune", ModItems.RUNE_WATER,
            "earth_rune", ModItems.RUNE_EARTH,
            "air_rune", ModItems.RUNE_AIR,
            "runic_altar_active", ModItems.RUNIC_ALTAR_ITEM,
            "runic_enhancer_active", ModItems.RUNIC_ENHANCER_ITEM
    );

    private LegacyBlockRemaps() {}

    /** Not a static field, since TORII_BELL_ENTITY isn't set yet when this class loads. */
    private static Map<String, RegistrySupplier<? extends BlockEntityType<?>>> blockEntityRemaps() {
        return Map.of("tori_bell", ModBlocks.TORII_BELL_ENTITY);
    }

    /** Only a method to match blockEntityRemaps(). */
    private static Map<String, RegistrySupplier<? extends Fluid>> fluidRemaps() {
        return Map.of(
                "blessed_water", ModFluids.ETERVEIL,
                "blessed_water_flowing", ModFluids.ETERVEIL_FLOWING
        );
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(LegacyBlockRemaps::onMissingMappings);
    }

    private static void onMissingMappings(MissingMappingsEvent event) {
        for (MissingMappingsEvent.Mapping<Block> mapping : event.<Block>getAllMappings(Registries.BLOCK)) {
            ResourceLocation key = mapping.getKey();
            if (!CreRaces.MODID.equals(key.getNamespace())) continue;

            var replacement = BLOCK_REMAPS.get(key.getPath());
            if (replacement != null) {
                mapping.remap(replacement.get());
                CreRaces.LOGGER.info("Remapped legacy block {} -> {}", key, replacement.get());
            }
        }

        for (MissingMappingsEvent.Mapping<BlockEntityType<?>> mapping
                : event.<BlockEntityType<?>>getAllMappings(Registries.BLOCK_ENTITY_TYPE)) {
            ResourceLocation key = mapping.getKey();
            if (!CreRaces.MODID.equals(key.getNamespace())) continue;

            var replacement = blockEntityRemaps().get(key.getPath());
            if (replacement != null) {
                BlockEntityType<?> target = replacement.get();
                mapping.remap(target);
                CreRaces.LOGGER.info("Remapped legacy block entity {} -> {}", key, target);
            }
        }

        for (MissingMappingsEvent.Mapping<Item> mapping : event.<Item>getAllMappings(Registries.ITEM)) {
            ResourceLocation key = mapping.getKey();
            if (!CreRaces.MODID.equals(key.getNamespace())) continue;

            var replacement = ITEM_REMAPS.get(key.getPath());
            if (replacement != null) {
                mapping.remap(replacement.get());
                CreRaces.LOGGER.info("Remapped legacy item {} -> {}", key, replacement.get());
            }
        }

        for (MissingMappingsEvent.Mapping<Fluid> mapping : event.<Fluid>getAllMappings(Registries.FLUID)) {
            ResourceLocation key = mapping.getKey();
            if (!CreRaces.MODID.equals(key.getNamespace())) continue;

            var replacement = fluidRemaps().get(key.getPath());
            if (replacement != null) {
                Fluid target = replacement.get();
                mapping.remap(target);
                CreRaces.LOGGER.info("Remapped legacy fluid {} -> {}", key, target);
            }
        }
    }
}
