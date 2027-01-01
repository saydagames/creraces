package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.client.particle.DamageCritParticle;
import mc.sayda.creraces.client.particle.EssenceParticle;
import mc.sayda.creraces.client.particle.MarkerParticle;
import mc.sayda.creraces.client.particle.PoisonEmitterParticle;
import mc.sayda.creraces.client.particle.SpriteParticle;
import mc.sayda.creraces.client.particle.VeilEmberParticle;
import mc.sayda.creraces.client.particle.VeilMistParticle;
import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.MiniChunkMesh;
import mc.sayda.creraces.client.render.ModelLayers;
import mc.sayda.creraces.registry.ModParticles;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = CreRaces.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class CreRacesNeoForgeClient {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ModelLayers.source = new NeoForgeModelLayers();
    }

    /** Large and mini blocks drawn with the chunk, see LargeChunkMesh and MiniChunkMesh. */
    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((id, model) -> {
            if (LargeChunkMesh.isPlaceholderModel(id.id())) {
                return new LargeBlockModel(model);
            }
            return MiniChunkMesh.isPlaceholderModel(id.id()) ? new MiniBlockModel(model) : model;
        });
    }

    // ParticleProviderRegistry does nothing in Architectury 13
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
