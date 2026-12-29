package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(CreRaces.MODID, Registries.PARTICLE_TYPE);

    public static final RegistrySupplier<SimpleParticleType> MARKER =
            PARTICLES.register("marker", () -> new SimpleParticleType(true) {});
    public static final RegistrySupplier<SimpleParticleType> MARKER_MOVE =
            PARTICLES.register("marker_move", () -> new SimpleParticleType(true) {});
    public static final RegistrySupplier<SimpleParticleType> MARKER_ATTACK =
            PARTICLES.register("marker_attack", () -> new SimpleParticleType(true) {});
    public static final RegistrySupplier<SimpleParticleType> POISON_EMITTER =
            PARTICLES.register("poison_emitter", () -> new SimpleParticleType(true) {});
    public static final RegistrySupplier<SimpleParticleType> MAGIC_DAMAGE =
            PARTICLES.register("magic_damage", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> PHYSICAL_DAMAGE =
            PARTICLES.register("physical_damage", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> TRUE_DAMAGE =
            PARTICLES.register("true_damage", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> VEIL_EMBER =
            PARTICLES.register("veil_ember", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> ESSENCE_PARTICLE =
            PARTICLES.register("essence_particle", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> VEIL_MIST =
            PARTICLES.register("veil_mist", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> FAIRY_SPARKLE =
            PARTICLES.register("fairy_sparkle", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> FEATHERSTORM =
            PARTICLES.register("featherstorm", () -> new SimpleParticleType(false) {});
    public static final RegistrySupplier<SimpleParticleType> RAT_VENOM =
            PARTICLES.register("rat_venom", () -> new SimpleParticleType(false) {});

    public static void register() {
        PARTICLES.register();
    }
}
