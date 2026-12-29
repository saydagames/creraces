package mc.sayda.creraces.worldgen;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.mixin.TreeDecoratorTypeAccessor;
import mc.sayda.creraces.world.tree.VeilDrapeDecorator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;

/**
 * Registers the fairy realm's biome source and density functions, the jigsaw structure with an
 * offset and the veil drapes. Called from each loader's BootstrapMixin at the end of vanilla's
 * bootstrap.
 */
public class ModWorldgen {
    public static final ResourceKey<Level> FAIRY_REALM =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(CreRaces.MODID, "fairy_realm"));

    private static boolean registered = false;

    public static void registerCodecs() {
        if (registered) return;
        registered = true;

        Registry.register(
                BuiltInRegistries.BIOME_SOURCE,
                new ResourceLocation(CreRaces.MODID, "fairy_realm_biomes"),
                FairyRealmBiomeSource.CODEC
        );

        // Used by the fairy realm's noise settings
        Registry.register(
                BuiltInRegistries.DENSITY_FUNCTION_TYPE,
                new ResourceLocation(CreRaces.MODID, "fairy_realm_offset"),
                FairyRealmOffset.DATA_CODEC.codec()
        );
        Registry.register(
                BuiltInRegistries.DENSITY_FUNCTION_TYPE,
                new ResourceLocation(CreRaces.MODID, "fairy_realm_ground"),
                FairyRealmGround.DATA_CODEC.codec()
        );
        Registry.register(
                BuiltInRegistries.DENSITY_FUNCTION_TYPE,
                new ResourceLocation(CreRaces.MODID, "fairy_realm_water_table"),
                FairyRealmWaterTable.DATA_CODEC.codec()
        );

        SurfaceOffsetJigsawStructure.TYPE = Registry.register(
                BuiltInRegistries.STRUCTURE_TYPE,
                new ResourceLocation(CreRaces.MODID, "surface_jigsaw"),
                () -> SurfaceOffsetJigsawStructure.CODEC.codec()
        );

        registerVeilDrapeDecoratorType();

        CreRaces.LOGGER.info("CreRaces: Registered the fairy realm biome source and density functions, "
                + "surface_jigsaw and veil_drape.");
    }

    private static void registerVeilDrapeDecoratorType() {
        // TreeDecoratorType's constructor is private
        TreeDecoratorType<VeilDrapeDecorator> decoratorType =
                TreeDecoratorTypeAccessor.creraces$callNew(VeilDrapeDecorator.CODEC);
        Registry.register(BuiltInRegistries.TREE_DECORATOR_TYPE,
                new ResourceLocation(CreRaces.MODID, "veil_drape"), decoratorType);
        VeilDrapeDecorator.TYPE = decoratorType;
    }
}
