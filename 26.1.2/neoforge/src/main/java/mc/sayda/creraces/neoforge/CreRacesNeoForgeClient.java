package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.ItemModelTypes;
import mc.sayda.creraces.client.ModKeyMappings;
import mc.sayda.creraces.client.particle.DamageCritParticle;
import mc.sayda.creraces.client.particle.EssenceParticle;
import mc.sayda.creraces.client.particle.MarkerParticle;
import mc.sayda.creraces.client.particle.PoisonEmitterParticle;
import mc.sayda.creraces.client.particle.SpriteParticle;
import mc.sayda.creraces.client.particle.VeilEmberParticle;
import mc.sayda.creraces.client.particle.VeilMistParticle;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.compat.jei.StructurePictureRenderer;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModParticles;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;

@EventBusSubscriber(modid = CreRaces.MODID, value = Dist.CLIENT)
public class CreRacesNeoForgeClient {

    /**
     * Placeholders of large blocks draw their part of it (see LargeChunkMesh), mini blocks their mesh
     * (see MiniChunkMesh), fairy stairs use their planks (see FairyStairsModels).
     */
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getBakingResult().blockStateModels().replaceAll((state, model) -> {
            if (LargeChunkMesh.isPlaceholder(state)) {
                return new LargeBlockModel(model);
            }
            if (MiniChunkMesh.isPlaceholder(state)) {
                return new MiniBlockModel(model);
            }
            return state.is(ModBlocks.FAIRY_STAIRS.get()) ? new FairyStairsModel(model) : model;
        });
    }

    @SubscribeEvent
    public static void onRegisterRangeSelectProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(ItemModelTypes.SpiritCompassAngle.ID, ItemModelTypes.SpiritCompassAngle.MAP_CODEC);
        event.register(ItemModelTypes.ThermometerStage.ID, ItemModelTypes.ThermometerStage.MAP_CODEC);
    }

    @SubscribeEvent
    public static void onRegisterSelectProperties(RegisterSelectItemModelPropertyEvent event) {
        event.register(ItemModelTypes.SpellGlyphKind.ID, ItemModelTypes.SpellGlyphKind.TYPE);
        event.register(ItemModelTypes.SpellGlyphComponent.ID, ItemModelTypes.SpellGlyphComponent.TYPE);
    }

    @SubscribeEvent
    public static void onRegisterConditionalProperties(RegisterConditionalItemModelPropertyEvent event) {
        event.register(ItemModelTypes.SpellPageWritten.ID, ItemModelTypes.SpellPageWritten.MAP_CODEC);
    }

    @SubscribeEvent
    public static void onRegisterItemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(ItemModelTypes.EssenceTint.ID, ItemModelTypes.EssenceTint.MAP_CODEC);
    }

    @SubscribeEvent
    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        // 0xAA is about 67% opacity
        event.register(new FluidModel.Unbaked(
                new Material(CreRaces.id("block/fairy_source_still")),
                new Material(CreRaces.id("block/fairy_source_flow")),
                null,
                BlockTintSources.constant(0xAAFFFFFF)), ModFluids.FAIRY_SOURCE, ModFluids.FAIRY_SOURCE_FLOWING);
        event.register(new FluidModel.Unbaked(
                new Material(CreRaces.id("block/eterveil_still")),
                new Material(CreRaces.id("block/eterveil_flow")),
                null,
                null), ModFluids.ETERVEIL, ModFluids.ETERVEIL_FLOWING);
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(ModKeyMappings.CATEGORY);
    }

    @SubscribeEvent
    public static void onRegisterPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        event.register(StructurePictureRenderer.State.class, StructurePictureRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.MARKER.get(), MarkerParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MARKER_MOVE.get(), MarkerParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MARKER_ATTACK.get(), MarkerParticle.Provider::new);
        event.registerSpriteSet(ModParticles.POISON_EMITTER.get(), PoisonEmitterParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MAGIC_DAMAGE.get(), DamageCritParticle.Provider::new);
        event.registerSpriteSet(ModParticles.PHYSICAL_DAMAGE.get(), DamageCritParticle.Provider::new);
        event.registerSpriteSet(ModParticles.TRUE_DAMAGE.get(), DamageCritParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VEIL_EMBER.get(), VeilEmberParticle.Provider::new);
        event.registerSpriteSet(ModParticles.VEIL_MIST.get(), VeilMistParticle.Provider::new);
        event.registerSpriteSet(ModParticles.ESSENCE_PARTICLE.get(), EssenceParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FAIRY_SPARKLE.get(), SpriteParticle.SPARKLE::provider);
        event.registerSpriteSet(ModParticles.FEATHERSTORM.get(), SpriteParticle.FEATHER::provider);
        event.registerSpriteSet(ModParticles.RAT_VENOM.get(), SpriteParticle.PUFF::provider);
    }
}
