package mc.sayda.creraces.forge;

import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.client.render.ModelLayers;
import mc.sayda.creraces.client.render.SlotShading;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.item.SpiritCompassItem;
import mc.sayda.creraces.item.ThermometerItem;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.ComponentKind;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Separate from CreRacesForge, which dedicated servers load too. */
public final class CreRacesForgeClient {
    private CreRacesForgeClient() {
    }

    public static void init(IEventBus modBus) {
        // Forge has its own versions of vanilla's lighting methods
        SlotShading.tesselator = (renderer, smooth, level, model, state, pos, pose, out, random) -> {
            if (smooth) {
                renderer.tesselateWithAO(level, model, state, pos, pose, out, false, random, 0L,
                        OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            } else {
                renderer.tesselateWithoutAO(level, model, state, pos, pose, out, false, random, 0L,
                        OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            }
        };
        ModelLayers.source = new ForgeModelLayers();
        modBus.addListener(CreRacesForgeClient::onModifyBakingResult);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            // Render the fluids as translucent
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FAIRY_SOURCE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FAIRY_SOURCE_FLOWING.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.ETERVEIL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.ETERVEIL_FLOWING.get(), RenderType.translucent());
            ItemProperties.register(ModItems.SPIRIT_COMPASS.get(), new ResourceLocation("creraces", "angle"),
                    (stack, level, entity, seed) -> SpiritCompassItem.needleAngle(stack, level, entity));
            ItemProperties.register(ModItems.THERMOMETER.get(), new ResourceLocation("creraces", "temperature"),
                    (stack, level, entity, seed) -> ThermometerItem.stage(stack, level, entity));
            ItemProperties.register(ModItems.FAIRY_STAIRS.get(), new ResourceLocation("creraces", "left"),
                    (stack, level, entity, seed) ->
                            FairyStairsItem.sideOf(stack) == FairyStairsBlock.Side.LEFT ? 1 : 0);
            // Glyphs look different for areas and functions, pages if they are written
            for (ComponentKind kind : ComponentKind.values()) {
                ItemProperties.register(ModItems.SPELL_GLYPH.get(), new ResourceLocation("creraces", kind.id()),
                        (stack, level, entity, seed) -> SpellGlyphItem.kindOf(stack) == kind ? 1 : 0);
            }
            ItemProperties.register(ModItems.SPELL_PAGE.get(), new ResourceLocation("creraces", "written"),
                    (stack, level, entity, seed) -> SpellPageItem.isEmptyPage(stack) ? 0 : 1);
        }));
    }

    /** Large and mini blocks drawn with the chunk, see LargeChunkMesh and MiniChunkMesh. */
    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((id, model) -> {
            if (LargeChunkMesh.isPlaceholderModel(id)) {
                return new LargeBlockModel(model);
            }
            return MiniChunkMesh.isPlaceholderModel(id) ? new MiniBlockModel(model) : model;
        });
    }
}
