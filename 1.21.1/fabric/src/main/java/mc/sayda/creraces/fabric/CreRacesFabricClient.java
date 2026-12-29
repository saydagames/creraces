package mc.sayda.creraces.fabric;

import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.client.particle.DamageCritParticle;
import mc.sayda.creraces.client.particle.EssenceParticle;
import mc.sayda.creraces.client.particle.MarkerParticle;
import mc.sayda.creraces.client.particle.PoisonEmitterParticle;
import mc.sayda.creraces.client.particle.SpriteParticle;
import mc.sayda.creraces.client.particle.VeilEmberParticle;
import mc.sayda.creraces.client.particle.VeilMistParticle;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.registry.ModFluids;
import mc.sayda.creraces.registry.ModParticles;
import mc.sayda.creraces.worldgen.VeilwoodBiomeInjector;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;

public class CreRacesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // After TerraBlender has loaded its config, see CreRacesFabric
        VeilwoodBiomeInjector.init();
        registerParticleProviders();
        registerScaledBlockModels();

        FluidRenderHandlerRegistry.INSTANCE.register(
                ModFluids.FAIRY_SOURCE.get(),
                ModFluids.FAIRY_SOURCE_FLOWING.get(),
                new SimpleFluidRenderHandler(
                        ResourceLocation.fromNamespaceAndPath("creraces", "block/fairy_source_still"),
                        ResourceLocation.fromNamespaceAndPath("creraces", "block/fairy_source_flow"),
                        ResourceLocation.fromNamespaceAndPath("creraces", "block/fairy_source_overlay")));

        FluidRenderHandlerRegistry.INSTANCE.register(
                ModFluids.ETERVEIL.get(),
                ModFluids.ETERVEIL_FLOWING.get(),
                new SimpleFluidRenderHandler(
                        ResourceLocation.fromNamespaceAndPath("creraces", "block/eterveil_still"),
                        ResourceLocation.fromNamespaceAndPath("creraces", "block/eterveil_flow")));

        // Also for the fluids' render layer and item model predicates
        CreRacesClient.init();
    }

    /** Large and mini blocks drawn with the chunk, see LargeChunkMesh and MiniChunkMesh. */
    private static void registerScaledBlockModels() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            ModelResourceLocation id = context.topLevelId();
            if (model == null || id == null) {
                return model;
            }
            if (LargeChunkMesh.isPlaceholderModel(id.id())) {
                return new LargeBlockModel(model);
            }
            return MiniChunkMesh.isPlaceholderModel(id.id()) ? new MiniBlockModel(model) : model;
        }));
    }

    // ParticleProviderRegistry does nothing in Architectury 13.
    private static void registerParticleProviders() {
        ParticleFactoryRegistry particles = ParticleFactoryRegistry.getInstance();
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
