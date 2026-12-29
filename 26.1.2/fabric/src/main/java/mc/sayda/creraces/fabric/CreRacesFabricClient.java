package mc.sayda.creraces.fabric;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.CreRacesClient;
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
import mc.sayda.creraces.worldgen.VeilwoodBiomeInjector;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.resources.model.sprite.Material;

public class CreRacesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // After TerraBlender has loaded its config, see CreRacesFabric
        VeilwoodBiomeInjector.init();
        registerParticleProviders();
        registerBlockModels();
        registerItemModelTypes();
        KeyMapping.Category.register(ModKeyMappings.CATEGORY.id());
        PictureInPictureRendererRegistry.register(context -> new StructurePictureRenderer(context.bufferSource()));

        FluidRenderingRegistry.register(
                ModFluids.FAIRY_SOURCE.get(),
                ModFluids.FAIRY_SOURCE_FLOWING.get(),
                new FluidModel.Unbaked(
                        new Material(CreRaces.id("block/fairy_source_still")),
                        new Material(CreRaces.id("block/fairy_source_flow")),
                        new Material(CreRaces.id("block/fairy_source_overlay")),
                        null));

        FluidRenderingRegistry.register(
                ModFluids.ETERVEIL.get(),
                ModFluids.ETERVEIL_FLOWING.get(),
                new FluidModel.Unbaked(
                        new Material(CreRaces.id("block/eterveil_still")),
                        new Material(CreRaces.id("block/eterveil_flow")),
                        null,
                        null));

        CreRacesClient.init();
    }

    /**
     * Placeholders of large blocks draw their part of it (see LargeChunkMesh), mini blocks their mesh
     * (see MiniChunkMesh), fairy stairs use their planks (see FairyStairsModels).
     */
    private static void registerBlockModels() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyBlockModelAfterBake().register((model, context) -> {
            if (LargeChunkMesh.isPlaceholder(context.state())) {
                return new LargeBlockModel(model);
            }
            if (MiniChunkMesh.isPlaceholder(context.state())) {
                return new MiniBlockModel(model);
            }
            return context.state().is(ModBlocks.FAIRY_STAIRS.get()) ? new FairyStairsModel(model) : model;
        }));
    }

    /** Fabric makes vanilla's ID mappers accessible. */
    private static void registerItemModelTypes() {
        RangeSelectItemModelProperties.ID_MAPPER.put(ItemModelTypes.SpiritCompassAngle.ID,
                ItemModelTypes.SpiritCompassAngle.MAP_CODEC);
        RangeSelectItemModelProperties.ID_MAPPER.put(ItemModelTypes.ThermometerStage.ID,
                ItemModelTypes.ThermometerStage.MAP_CODEC);
        SelectItemModelProperties.ID_MAPPER.put(ItemModelTypes.SpellGlyphKind.ID, ItemModelTypes.SpellGlyphKind.TYPE);
        SelectItemModelProperties.ID_MAPPER.put(ItemModelTypes.SpellGlyphComponent.ID,
                ItemModelTypes.SpellGlyphComponent.TYPE);
        ConditionalItemModelProperties.ID_MAPPER.put(ItemModelTypes.SpellPageWritten.ID,
                ItemModelTypes.SpellPageWritten.MAP_CODEC);
        ItemTintSources.ID_MAPPER.put(ItemModelTypes.EssenceTint.ID, ItemModelTypes.EssenceTint.MAP_CODEC);
    }

    private static void registerParticleProviders() {
        ParticleProviderRegistry particles = ParticleProviderRegistry.getInstance();
        particles.register(ModParticles.MARKER.get(), MarkerParticle.Provider::new);
        particles.register(ModParticles.MARKER_MOVE.get(), MarkerParticle.Provider::new);
        particles.register(ModParticles.MARKER_ATTACK.get(), MarkerParticle.Provider::new);
        particles.register(ModParticles.POISON_EMITTER.get(), PoisonEmitterParticle.Provider::new);
        particles.register(ModParticles.MAGIC_DAMAGE.get(), DamageCritParticle.Provider::new);
        particles.register(ModParticles.PHYSICAL_DAMAGE.get(), DamageCritParticle.Provider::new);
        particles.register(ModParticles.TRUE_DAMAGE.get(), DamageCritParticle.Provider::new);
        particles.register(ModParticles.VEIL_EMBER.get(), VeilEmberParticle.Provider::new);
        particles.register(ModParticles.VEIL_MIST.get(), VeilMistParticle.Provider::new);
        particles.register(ModParticles.ESSENCE_PARTICLE.get(), EssenceParticle.Provider::new);
        particles.register(ModParticles.FAIRY_SPARKLE.get(), SpriteParticle.SPARKLE::provider);
        particles.register(ModParticles.FEATHERSTORM.get(), SpriteParticle.FEATHER::provider);
        particles.register(ModParticles.RAT_VENOM.get(), SpriteParticle.PUFF::provider);
    }
}
