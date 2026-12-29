package mc.sayda.creraces.worldgen;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.mixin.TreeDecoratorTypeAccessor;
import mc.sayda.creraces.world.tree.VeilDrapeDecorator;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Registers the fairy realm's biome source and density functions, the jigsaw structure with an
 * offset and the veil drapes. Uses DeferredRegister, since the built-in registries are frozen after
 * bootstrap.
 */
public class ModWorldgen {
    public static final ResourceKey<Level> FAIRY_REALM =
            ResourceKey.create(Registries.DIMENSION, CreRaces.id("fairy_realm"));

    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(CreRaces.MODID, Registries.BIOME_SOURCE);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTION_TYPES =
            DeferredRegister.create(CreRaces.MODID, Registries.DENSITY_FUNCTION_TYPE);
    private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(CreRaces.MODID, Registries.STRUCTURE_TYPE);
    private static final DeferredRegister<TreeDecoratorType<?>> TREE_DECORATOR_TYPES =
            DeferredRegister.create(CreRaces.MODID, Registries.TREE_DECORATOR_TYPE);

    static {
        BIOME_SOURCES.register("fairy_realm_biomes", () -> FairyRealmBiomeSource.CODEC);
        // Used by the fairy realm's noise settings
        DENSITY_FUNCTION_TYPES.register("fairy_realm_offset", () -> FairyRealmOffset.DATA_CODEC);
        DENSITY_FUNCTION_TYPES.register("fairy_realm_ground", () -> FairyRealmGround.DATA_CODEC);
        DENSITY_FUNCTION_TYPES.register("fairy_realm_water_table", () -> FairyRealmWaterTable.DATA_CODEC);

        // Set here for their type() methods
        STRUCTURE_TYPES.register("surface_jigsaw", () -> {
            StructureType<SurfaceOffsetJigsawStructure> type = () -> SurfaceOffsetJigsawStructure.CODEC;
            SurfaceOffsetJigsawStructure.TYPE = type;
            return type;
        });
        // TreeDecoratorType's constructor is private
        TREE_DECORATOR_TYPES.register("veil_drape", () -> {
            TreeDecoratorType<VeilDrapeDecorator> type =
                    TreeDecoratorTypeAccessor.creraces$callNew(VeilDrapeDecorator.CODEC);
            VeilDrapeDecorator.TYPE = type;
            return type;
        });
    }

    private static boolean registered = false;

    public static void registerCodecs() {
        if (registered) return;
        registered = true;

        BIOME_SOURCES.register();
        DENSITY_FUNCTION_TYPES.register();
        STRUCTURE_TYPES.register();
        TREE_DECORATOR_TYPES.register();

        CreRaces.LOGGER.info("CreRaces: Registered the fairy realm biome source and density functions, "
                + "surface_jigsaw and veil_drape.");
    }
}
