package mc.sayda.creraces.registry;

import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.entity.CloneEntity;
import mc.sayda.creraces.entity.FeatherProjectile;
import mc.sayda.creraces.entity.FloatingMoteEntity;
import mc.sayda.creraces.entity.GoblinTurretEntity;
import mc.sayda.creraces.entity.PoisonEmitterEntity;
import mc.sayda.creraces.entity.PoisonEmitterMobileEntity;
import mc.sayda.creraces.entity.RemainsEntity;
import mc.sayda.creraces.entity.SlingshotStoneEntity;
import mc.sayda.creraces.entity.TornadoEntity;
import mc.sayda.creraces.entity.TrollPillarEntity;
import mc.sayda.creraces.entity.TurretBulletEntity;
import mc.sayda.creraces.entity.UndeadRemainsEntity;
import mc.sayda.creraces.mixin.SpawnPlacementsAccessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.function.Supplier;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(CreRaces.MODID,
            Registries.ENTITY_TYPE);

    public static final RegistrySupplier<EntityType<FeatherProjectile>> FEATHER_PROJECTILE = ENTITIES.register(
            "feather_projectile",
            () -> EntityType.Builder.<FeatherProjectile>of(FeatherProjectile::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(key("feather_projectile")));

    // Lines never move, so only send the position once. Candles are entity data
    public static final RegistrySupplier<EntityType<ChalkStrokeEntity>> CHALK_STROKE = ENTITIES.register(
            "chalk_stroke",
            () -> EntityType.Builder.<ChalkStrokeEntity>of(ChalkStrokeEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.1F)
                    .clientTrackingRange(8)
                    .updateInterval(Integer.MAX_VALUE)
                    .build(key("chalk_stroke")));

    // Both Goblin turrets, see GoblinTurretEntity.Kind
    public static final RegistrySupplier<EntityType<GoblinTurretEntity>> GOBLIN_TURRET = turret("goblin_turret");
    public static final RegistrySupplier<EntityType<GoblinTurretEntity>> GOBLIN_TURRET_ADVANCED =
            turret("goblin_turret_advanced");

    public static final RegistrySupplier<EntityType<TurretBulletEntity>> TURRET_BULLET = ENTITIES.register(
            "turret_bullet",
            () -> EntityType.Builder.<TurretBulletEntity>of(TurretBulletEntity::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(key("turret_bullet")));

    public static final RegistrySupplier<EntityType<SlingshotStoneEntity>> SLINGSHOT_STONE = ENTITIES.register(
            "slingshot_stone",
            () -> EntityType.Builder.<SlingshotStoneEntity>of(SlingshotStoneEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(key("slingshot_stone")));

    public static final RegistrySupplier<EntityType<TrollPillarEntity>> TROLL_PILLAR = ENTITIES.register(
            "troll_pillar",
            () -> EntityType.Builder.<TrollPillarEntity>of(TrollPillarEntity::new, MobCategory.MISC)
                    .sized(0.8F, 2.0F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(key("troll_pillar")));

    public static final RegistrySupplier<EntityType<PoisonEmitterEntity>> POISON_EMITTER = ENTITIES.register(
            "poison_emitter",
            () -> EntityType.Builder.<PoisonEmitterEntity>of(PoisonEmitterEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.0F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(key("poison_emitter")));

    public static final RegistrySupplier<EntityType<PoisonEmitterMobileEntity>> POISON_EMITTER_MOBILE = ENTITIES
            .register(
                    "poison_emitter_mobile",
                    () -> EntityType.Builder
                            .<PoisonEmitterMobileEntity>of(PoisonEmitterMobileEntity::new,
                                    MobCategory.MISC)
                            .sized(0.8F, 1.2F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
                            .build(key("poison_emitter_mobile")));

    public static final RegistrySupplier<EntityType<TornadoEntity>> TORNADO = ENTITIES
            .register(
                    "tornado",
                    () -> EntityType.Builder.<TornadoEntity>of(
                            TornadoEntity::new,
                            MobCategory.MISC)
                            .sized(1.2F, 3.0F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
                            .build(key("tornado")));

    public static final RegistrySupplier<EntityType<RemainsEntity>> REMAINS = ENTITIES
            .register(
                    "remains",
                    () -> EntityType.Builder.<RemainsEntity>of(
                            RemainsEntity::new,
                            MobCategory.MISC)
                            .sized(0.6F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
                            .build(key("remains")));

    public static final RegistrySupplier<EntityType<UndeadRemainsEntity>> REMAINS_UNDEAD = ENTITIES
            .register(
                    "remains_undead",
                    () -> EntityType.Builder.<UndeadRemainsEntity>of(
                            UndeadRemainsEntity::new,
                            MobCategory.MISC)
                            .sized(0.6F, 0.4F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
                            .build(key("remains_undead")));

    public static final RegistrySupplier<EntityType<CloneEntity>> CLONE = ENTITIES.register(
            "clone",
            () -> EntityType.Builder.<CloneEntity>of(CloneEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(key("clone")));

    public static final RegistrySupplier<EntityType<BodyEntity>> BODY = ENTITIES.register(
            "body",
            () -> EntityType.Builder.<BodyEntity>of(BodyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(key("body")));

    public static final RegistrySupplier<EntityType<Boat>> DRYAD_BOAT =
            boat("dryad_boat", () -> ModItems.DRYAD_BOAT_ITEM.get());
    public static final RegistrySupplier<EntityType<ChestBoat>> DRYAD_CHEST_BOAT =
            chestBoat("dryad_chest_boat", () -> ModItems.DRYAD_CHEST_BOAT_ITEM.get());
    public static final RegistrySupplier<EntityType<Boat>> VEIL_WILLOW_BOAT =
            boat("veil_willow_boat", () -> ModItems.VEIL_WILLOW_BOAT_ITEM.get());

    public static final RegistrySupplier<EntityType<FloatingMoteEntity>> FLOATING_MOTE = ENTITIES.register(
            "floating_mote",
            () -> EntityType.Builder.<FloatingMoteEntity>of(FloatingMoteEntity::new, MobCategory.AMBIENT)
                    .sized(0.3F, 0.3F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(key("floating_mote")));

    public static final RegistrySupplier<EntityType<ChestBoat>> VEIL_WILLOW_CHEST_BOAT =
            chestBoat("veil_willow_chest_boat", () -> ModItems.VEIL_WILLOW_CHEST_BOAT_ITEM.get());

    // Never spawned, only for entity tags. See StandInEntityTypes
    public static final RegistrySupplier<EntityType<Entity>> UNDEAD_PLAYER = registerStandIn("undead_player");
    public static final RegistrySupplier<EntityType<Entity>> AQUATIC_PLAYER = registerStandIn("aquatic_player");
    public static final RegistrySupplier<EntityType<Entity>> ARTHROPOD_PLAYER = registerStandIn("arthropod_player");

    private static RegistrySupplier<EntityType<Entity>> registerStandIn(String name) {
        return ENTITIES.register(name,
                () -> EntityType.Builder.<Entity>of((type, level) -> null, MobCategory.MISC)
                        .noSave()
                        .noSummon()
                        .build(key(name)));
    }

    private static RegistrySupplier<EntityType<GoblinTurretEntity>> turret(String name) {
        return ENTITIES.register(name,
                () -> EntityType.Builder.<GoblinTurretEntity>of(GoblinTurretEntity::new, MobCategory.MISC)
                        .sized(0.6F, 0.6F)
                        .clientTrackingRange(8)
                        .build(key(name)));
    }

    private static RegistrySupplier<EntityType<Boat>> boat(String name, Supplier<Item> item) {
        return ENTITIES.register(name,
                () -> EntityType.Builder
                        .<Boat>of((type, level) -> new Boat(type, level, item), MobCategory.MISC)
                        .sized(1.375F, 0.5625F)
                        .clientTrackingRange(10)
                        .build(key(name)));
    }

    private static RegistrySupplier<EntityType<ChestBoat>> chestBoat(String name, Supplier<Item> item) {
        return ENTITIES.register(name,
                () -> EntityType.Builder
                        .<ChestBoat>of((type, level) -> new ChestBoat(type, level, item), MobCategory.MISC)
                        .sized(1.375F, 0.5625F)
                        .clientTrackingRange(10)
                        .build(key(name)));
    }

    private static ResourceKey<EntityType<?>> key(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, CreRaces.id(name));
    }

    public static void registerAttributes() {
        EntityAttributeRegistry.register(GOBLIN_TURRET,
                () -> GoblinTurretEntity.createAttributes(GoblinTurretEntity.Kind.BASIC));
        EntityAttributeRegistry.register(GOBLIN_TURRET_ADVANCED,
                () -> GoblinTurretEntity.createAttributes(GoblinTurretEntity.Kind.ADVANCED));
        EntityAttributeRegistry.register(TROLL_PILLAR,
                TrollPillarEntity::createAttributes);
        EntityAttributeRegistry.register(POISON_EMITTER,
                PoisonEmitterEntity::createAttributes);
        EntityAttributeRegistry.register(POISON_EMITTER_MOBILE,
                PoisonEmitterMobileEntity::createAttributes);
        EntityAttributeRegistry.register(TORNADO,
                TornadoEntity::createAttributes);
        EntityAttributeRegistry.register(REMAINS,
                RemainsEntity::createAttributes);
        EntityAttributeRegistry.register(REMAINS_UNDEAD,
                RemainsEntity::createAttributes);
        EntityAttributeRegistry.register(FLOATING_MOTE,
                FloatingMoteEntity::createAttributes);
        EntityAttributeRegistry.register(CLONE,
                CloneEntity::createAttributes);
        EntityAttributeRegistry.register(BODY,
                BodyEntity::createAttributes);
    }

    /**
     * Allows floating motes to spawn anywhere. That's the default, but NeoForge logs an error
     * without it. Called in SETUP, since FLOATING_MOTE isn't registered before. See
     * CreRaces.registerStrippables for why it uses an accessor.
     */
    public static void registerSpawnPlacements() {
        SpawnPlacementsAccessor.creraces$callRegister(FLOATING_MOTE.get(),
                SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> true);
    }

    public static void register() {
        ENTITIES.register();
        registerAttributes();
    }
}
