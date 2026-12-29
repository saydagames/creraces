package mc.sayda.creraces.fabric;

import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.item.SpiritCompassItem;
import mc.sayda.creraces.item.ThermometerItem;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.worldgen.VeilwoodBiomeInjector;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

public class CreRacesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // After TerraBlender has loaded its config, see CreRacesFabric
        VeilwoodBiomeInjector.init();
        // Large and mini blocks drawn with the chunk, see LargeChunkMesh and MiniChunkMesh
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            if (model == null) {
                return null;
            }
            if (LargeChunkMesh.isPlaceholderModel(context.id())) {
                return new LargeBlockModel(model);
            }
            return MiniChunkMesh.isPlaceholderModel(context.id()) ? new MiniBlockModel(model) : model;
        }));

        FluidRenderHandlerRegistry.INSTANCE.register(
                ModFluids.FAIRY_SOURCE.get(),
                ModFluids.FAIRY_SOURCE_FLOWING.get(),
                new SimpleFluidRenderHandler(
                        new ResourceLocation("creraces", "block/fairy_source_still"),
                        new ResourceLocation("creraces", "block/fairy_source_flow"),
                        new ResourceLocation("creraces", "block/fairy_source_overlay")));

        FluidRenderHandlerRegistry.INSTANCE.register(
                ModFluids.ETERVEIL.get(),
                ModFluids.ETERVEIL_FLOWING.get(),
                new SimpleFluidRenderHandler(
                        new ResourceLocation("creraces", "block/eterveil_still"),
                        new ResourceLocation("creraces", "block/eterveil_flow")));

        // Fluids need this as well as their blocks
        BlockRenderLayerMap.INSTANCE.putFluids(
                RenderType.translucent(),
                ModFluids.FAIRY_SOURCE.get(),
                ModFluids.FAIRY_SOURCE_FLOWING.get(),
                ModFluids.ETERVEIL.get(),
                ModFluids.ETERVEIL_FLOWING.get());

        CreRacesClient.init();

        // For overrides in item models
        ItemProperties.register(
                ModItems.SPIRIT_COMPASS.get(),
                new ResourceLocation("creraces", "angle"),
                (stack, level, entity, seed) -> SpiritCompassItem.needleAngle(stack, level, entity));
        ItemProperties.register(
                ModItems.THERMOMETER.get(),
                new ResourceLocation("creraces", "temperature"),
                (stack, level, entity, seed) -> ThermometerItem.stage(stack, level, entity));
        ItemProperties.register(ModItems.FAIRY_STAIRS.get(), new ResourceLocation("creraces", "left"),
                (stack, level, entity, seed) -> FairyStairsItem.sideOf(stack) == FairyStairsBlock.Side.LEFT ? 1 : 0);

        // Glyphs look different for areas and functions, pages if they are written
        for (ComponentKind kind : ComponentKind.values()) {
            ItemProperties.register(
                    ModItems.SPELL_GLYPH.get(),
                    new ResourceLocation("creraces", kind.id()),
                    (stack, level, entity, seed) -> SpellGlyphItem.kindOf(stack) == kind ? 1 : 0);
        }
        ItemProperties.register(
                ModItems.SPELL_PAGE.get(),
                new ResourceLocation("creraces", "written"),
                (stack, level, entity, seed) -> SpellPageItem.isEmptyPage(stack) ? 0 : 1);
    }
}
