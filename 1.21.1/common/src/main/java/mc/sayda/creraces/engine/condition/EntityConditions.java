package mc.sayda.creraces.engine.condition;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.AttackCharge;
import mc.sayda.creraces.engine.Comparison;
import mc.sayda.creraces.engine.DataValue;
import mc.sayda.creraces.engine.EntityFlag;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.EntitySets;
import mc.sayda.creraces.engine.ItemFilter;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TargetFilter;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.power.ItemPowers;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.race.StandInEntityTypes;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import mc.sayda.creraces.util.ItemUtils;
import mc.sayda.creraces.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/** Conditions about the "entity", the caster or target. Most default to the target if there is one. */
@SuppressWarnings("null")
final class EntityConditions {
    private EntityConditions() {
    }

    @FunctionalInterface
    interface EntityTest {
        boolean test(LivingEntity entity, Player caster, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
                @Nullable BlockPos interactPos);
    }

    /** {@code test} gets the entity from the "entity" field. */
    static void register(String id, EntitySelector defaultEntity, Function<JsonObject, EntityTest> parser) {
        ConditionRegistry.register(ConditionRegistry.id(id), json -> {
            EntitySelector selector = EntitySelector.fromJson(json, defaultEntity);
            EntityTest test = parser.apply(json);
            return (caster, target, slot, pos) -> {
                LivingEntity entity = selector.resolve(caster, target);
                return entity != null && test.test(entity, caster, target, slot, pos);
            };
        });
    }

    /** Compares a yes/no state with "value", true by default. */
    private static void registerState(String id, Predicate<LivingEntity> state) {
        register(id, EntitySelector.AUTO, json -> {
            boolean expected = GsonHelper.getAsBoolean(json, "value", true);
            return (entity, caster, target, slot, pos) -> state.test(entity) == expected;
        });
    }

    /** Conditions about both the caster and the target. */
    private static void registerPairs() {
        ConditionRegistry.register(ConditionRegistry.id("same_entity"), json -> (caster, target, slot, pos) ->
                target == caster);
        ConditionRegistry.register(ConditionRegistry.id("can_see"), json -> (caster, target, slot, pos) ->
                target != null && caster.hasLineOfSight(target));
        // Whether the caster owns the target
        ConditionRegistry.register(ConditionRegistry.id("is_owner"), json -> (caster, target, slot, pos) ->
                target instanceof OwnableEntity owned && owned.getOwner() == caster);
        ConditionRegistry.register(ConditionRegistry.id("targeting"), json -> (caster, target, slot, pos) ->
                target instanceof Mob mob && mob.getTarget() == caster);
        // Whether "entity" was last hurt by the other one
        ConditionRegistry.register(ConditionRegistry.id("last_attacker"), json -> {
            boolean ofCaster = GsonHelper.getAsString(json, "entity", "target").equals("self");
            return (caster, target, slot, pos) -> target != null
                    && (ofCaster ? caster.getLastHurtByMob() == target : target.getLastHurtByMob() == caster);
        });
        // Whether the caster rides the target, or with "recursive" anything on top of it
        ConditionRegistry.register(ConditionRegistry.id("riding_target"), json -> {
            boolean recursive = GsonHelper.getAsBoolean(json, "recursive", false);
            return (caster, target, slot, pos) -> target != null
                    && (recursive ? target.hasIndirectPassenger(caster) : caster.getVehicle() == target);
        });
        // From 1 for facing the same way to -1 for opposite ways
        ConditionRegistry.register(ConditionRegistry.id("facing"), json -> {
            Comparison comparison = ConditionRegistry.operator(json);
            ScalingValue value = ScalingValue.fromJson(json, "value", 0.0);
            return (caster, target, slot, pos) -> {
                if (target == null) {
                    return false;
                }
                Vec3 body = Vec3.directionFromRotation(0, target.yBodyRot);
                return comparison.test(caster.getViewVector(1.0F).dot(body), value.evaluate(caster, target, slot, pos));
            };
        });
    }

    static void register() {
        registerPairs();
        registerState("sneaking", LivingEntity::isCrouching);
        registerState("sprinting", LivingEntity::isSprinting);
        registerState("on_ground", LivingEntity::onGround);
        registerState("burning", LivingEntity::isOnFire);
        registerState("exposed_to_rain", WorldUtils::isExposedToRain);
        registerState("flying", entity -> entity instanceof Player p
                ? p.getAbilities().flying || p.isFallFlying() : entity.isFallFlying());
        registerState("in_sunlight", entity -> entity.level().isDay() && !entity.level().isRaining()
                && entity.level().canSeeSky(entity.blockPosition()) && !UmbrellaItem.shelters(entity));

        registerState("climbing", LivingEntity::onClimbable);
        registerState("horizontal_collision", entity -> entity.horizontalCollision);
        registerState("in_powder_snow", entity -> entity.isInPowderSnow);
        registerState("riding", Entity::isPassenger);
        registerState("possessing", Possession::isPossessing);
        registerState("possessed", Possession::isPossessed);
        registerState("has_passengers", Entity::isVehicle);
        registerState("can_fly", entity -> entity instanceof Player p && p.getAbilities().mayfly);
        registerState("tamed", entity -> entity instanceof TamableAnimal animal && animal.isTame()
                || entity instanceof AbstractHorse horse && horse.isTamed());
        registerState("can_glide", entity -> entity.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                && ElytraItem.isFlyEnabled(entity.getItemBySlot(EquipmentSlot.CHEST))
                && !(entity instanceof Player p && RacePassives.of(p).cannotGlide()));

        registerState("in_water", entity -> entity.isInWater()
                || entity.level().getBlockState(entity.blockPosition()).is(Blocks.BUBBLE_COLUMN));

        register("moving", EntitySelector.AUTO, json -> {
            boolean expected = GsonHelper.getAsBoolean(json, "value", true);
            ScalingValue threshold = ScalingValue.fromJson(json, "threshold", 0.1);
            return (entity, caster, target, slot, pos) -> {
                double t = threshold.evaluate(caster, target, slot, pos);
                return (entity.getDeltaMovement().lengthSqr() > t * t) == expected;
            };
        });

        // In on_hit this is the charge of that swing, see AttackCharge
        register("attack_charged", EntitySelector.SELF, json -> {
            ScalingValue threshold = ScalingValue.fromJson(json, "threshold", 0.9);
            return (entity, caster, target, slot, pos) -> entity instanceof Player p
                    && AttackCharge.of(p) >= threshold.evaluate(caster, target, slot, pos);
        });

        // Whether the entity touches "block", like a cobweb
        register("in_block", EntitySelector.AUTO, json -> {
            List<String> block = BlockConditions.blockList(json, "block");
            return (entity, caster, target, slot, pos) ->
                    BlockPos.betweenClosedStream(entity.getBoundingBox().deflate(1.0E-7))
                            .anyMatch(at -> BlockConditions.matchesAny(entity.level().getBlockState(at), block));
        });

        register("using_item", EntitySelector.AUTO, json -> {
            ItemFilter filter = ItemFilter.fromJson(json);
            return (entity, caster, target, slot, pos) -> entity.isUsingItem()
                    && filter.matches(entity.getUseItem(), entity instanceof Player p ? p : null);
        });

        // For the block the player looks at
        register("using_effective_tool", EntitySelector.AUTO, json -> (entity, caster, target, slot, pos) -> {
            if (!(entity instanceof Player player)) {
                return false;
            }
            BlockHitResult hit = Position.raycast(player.level(), player, 5.0);
            return hit.getType() == HitResult.Type.BLOCK
                    && player.getMainHandItem().isCorrectToolForDrops(player.level().getBlockState(hit.getBlockPos()));
        });

        // Any command tag if "tag" isn't set
        register("command_tag", EntitySelector.AUTO, json -> {
            String tag = GsonHelper.getNullableString(json, "tag", null);
            return (entity, caster, target, slot, pos) -> tag != null ? entity.getTags().contains(tag)
                    : !entity.getTags().isEmpty();
        });

        register("gamemode", EntitySelector.AUTO, json -> {
            String mode = GsonHelper.getAsString(json, "gamemode");
            return (entity, caster, target, slot, pos) -> entity instanceof Player player
                    && gameMode(player).equals(mode);
        });

        // Counts "block" within "radius", in a "cube", "sphere" or "star". At least 1 by default
        register("has_blocks", EntitySelector.AUTO, json -> {
            List<String> block = BlockConditions.blockList(json, "block");
            int radius = GsonHelper.getAsInt(json, "radius", 1);
            String shape = GsonHelper.getAsString(json, "shape", "cube");
            Comparison comparison = atLeast(json);
            ScalingValue count = ScalingValue.fromJson(json, "count", 1.0);
            return (entity, caster, target, slot, pos) -> {
                BlockPos centre = entity.blockPosition();
                int found = 0;
                for (BlockPos at : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius),
                        centre.offset(radius, radius, radius))) {
                    int dx = Math.abs(at.getX() - centre.getX());
                    int dy = Math.abs(at.getY() - centre.getY());
                    int dz = Math.abs(at.getZ() - centre.getZ());
                    boolean inside = switch (shape) {
                        case "sphere" -> dx * dx + dy * dy + dz * dz <= radius * radius;
                        case "star" -> dx + dy + dz <= radius;
                        default -> true;
                    };
                    if (inside && BlockConditions.matchesAny(entity.level().getBlockState(at), block)) {
                        found++;
                    }
                }
                return comparison.test(found, count.evaluate(caster, target, slot, pos));
            };
        });

        // Looks at a block, one of "hit_block", or an entity that passes "hit_entity" within "distance"
        register("looking_at", EntitySelector.AUTO, json -> {
            ScalingValue distance = ScalingValue.fromJson(json, "distance", 5.0);
            List<String> hitBlock = json.has("hit_block") ? BlockConditions.blockList(json, "hit_block") : null;
            Condition hitEntity = ConditionRegistry.optional(json, "hit_entity");
            return (entity, caster, target, slot, pos) -> {
                double range = distance.evaluate(caster, target, slot, pos);
                if (hitEntity != null) {
                    Vec3 eyes = entity.getEyePosition();
                    Vec3 reach = entity.getViewVector(1.0F).scale(range);
                    EntityHitResult hit = ProjectileUtil.getEntityHitResult(entity, eyes, eyes.add(reach),
                            entity.getBoundingBox().expandTowards(reach).inflate(1.0),
                            other -> !other.isSpectator() && other.isPickable(), range * range);
                    return hit != null && hit.getEntity() instanceof LivingEntity living
                            && entity.hasLineOfSight(living) && hitEntity.evaluate(caster, living, slot, pos);
                }
                BlockHitResult hit = Position.raycast(entity.level(), entity, range);
                return hit.getType() == HitResult.Type.BLOCK && (hitBlock == null
                        || BlockConditions.matchesAny(entity.level().getBlockState(hit.getBlockPos()), hitBlock));
            };
        });

        // Whether the entity would hit a block if moved by the offsets, in multiples of its size or
        // in blocks with "offset_in_blocks"
        register("block_collision", EntitySelector.AUTO, json -> {
            double offsetX = GsonHelper.getAsDouble(json, "offset_x", 0);
            double offsetY = GsonHelper.getAsDouble(json, "offset_y", 0);
            double offsetZ = GsonHelper.getAsDouble(json, "offset_z", 0);
            boolean inBlocks = GsonHelper.getAsBoolean(json, "offset_in_blocks", false);
            List<String> block = json.has("block") ? BlockConditions.blockList(json, "block") : null;
            return (entity, caster, target, slot, pos) -> {
                AABB box = entity.getBoundingBox();
                AABB moved = inBlocks ? box.move(offsetX, offsetY, offsetZ)
                        : box.move(offsetX * box.getXsize(), offsetY * box.getYsize(), offsetZ * box.getZsize());
                return BlockPos.betweenClosedStream(moved.deflate(1.0E-7)).anyMatch(at -> {
                    BlockState state = entity.level().getBlockState(at);
                    if (block != null && !BlockConditions.matchesAny(state, block)) {
                        return false;
                    }
                    VoxelShape shape = state.getCollisionShape(entity.level(), at, CollisionContext.of(entity));
                    return !shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move(at.getX(), at.getY(), at.getZ()),
                            Shapes.create(moved), BooleanOp.AND);
                });
            };
        });

        // Like /execute if data
        register("nbt", EntitySelector.AUTO, json -> {
            CompoundTag wanted = GsonHelper.getAsCompound(json, "nbt");
            return (entity, caster, target, slot, pos) ->
                    NbtUtils.compareNbt(wanted, entity.saveWithoutId(new CompoundTag()), true);
        });

        register("has_effect", EntitySelector.AUTO, EntityConditions::hasEffect);
        register("has_item", EntitySelector.AUTO, EntityConditions::hasItem);

        // Any equipped item gives this item power, see ItemPowers
        register("has_power", EntitySelector.AUTO, json -> {
            ResourceLocation power = ResourceLocation.parse(GsonHelper.getAsString(json, "power"));
            return (entity, caster, target, slot, pos) -> ItemPowers.grants(entity, power);
        });
        register("entity_type", EntitySelector.AUTO, EntityConditions::entityType);
        register("entity_data", EntitySelector.AUTO, EntityConditions::entityData);

        // See EntitySets
        register("in_entity_set", EntitySelector.TARGET, json -> {
            String set = EntitySets.name(GsonHelper.getAsString(json, "set"));
            return (entity, caster, target, slot, pos) -> DataUtils.getVariables(caster)
                    .map(vars -> vars.getEntitySets().contains(set, entity.getUUID())).orElse(false);
        });

        // See EntityFlag
        register("flag", EntitySelector.SELF, json -> {
            String name = GsonHelper.getAsString(json, "flag");
            EntityFlag flag = EntityFlag.byId(name);
            if (flag == null) {
                throw new IllegalArgumentException("unknown flag '" + name + "'; known: " + EntityFlag.knownIds());
            }
            boolean expected = GsonHelper.getAsBoolean(json, "value", true);
            return (entity, caster, target, slot, pos) -> flag.get(entity) == expected;
        });

        register("target_filter", EntitySelector.AUTO, json -> {
            TargetFilter filter = TargetFilter.fromJson(json, "targets", Set.of("all"));
            return (entity, caster, target, slot, pos) -> filter.isValid(entity, caster);
        });

        // Checks the distance to "position" with "radius" or with "operator" and "value". "shape"
        // is "sphere" for a straight line, "cube" for the largest axis or "star" for their sum.
        // "axes" can leave some out. "dimension_scaled" treats the position as overworld
        // coordinates
        register("distance", EntitySelector.AUTO, json -> {
            Position position = Position.fromJson(json, "position", Position.of(Position.Source.SELF));
            boolean compared = json.has("value") && !json.has("radius");
            ScalingValue limit = ScalingValue.fromJson(json, compared ? "value" : "radius", 5.0);
            Comparison comparison = compared ? ConditionRegistry.operator(json) : Comparison.LESS_OR_EQUAL;
            String shape = GsonHelper.getAsString(json, "shape", "sphere");
            if (!Set.of("sphere", "cube", "star").contains(shape)) {
                throw new IllegalArgumentException("unknown shape '" + shape + "' (sphere, cube, star)");
            }
            List<String> axes = json.has("axes") ? GsonHelper.getStringList(json, "axes") : List.of("x", "y", "z");
            boolean dimensionScaled = GsonHelper.getAsBoolean(json, "dimension_scaled", false);
            return (entity, caster, target, slot, pos) -> {
                Vec3 point = position.resolve(caster, target, slot, pos);
                if (point == null) {
                    return false;
                }
                double scale = dimensionScaled ? entity.level().dimensionType().coordinateScale() : 1;
                double dx = axes.contains("x") ? Math.abs(entity.getX() - point.x / scale) : 0;
                double dy = axes.contains("y") ? Math.abs(entity.getY() - point.y) : 0;
                double dz = axes.contains("z") ? Math.abs(entity.getZ() - point.z / scale) : 0;
                double distance = switch (shape) {
                    case "cube" -> Math.max(dx, Math.max(dy, dz));
                    case "star" -> dx + dy + dz;
                    default -> Math.sqrt(dx * dx + dy * dy + dz * dz);
                };
                return comparison.test(distance, limit.evaluate(caster, target, slot, pos));
            };
        });
    }

    /** The effect() stat has its level and duration. */
    private static EntityTest hasEffect(JsonObject json) {
        ResourceLocation effectId = ResourceLocation.tryParse(GsonHelper.getAsString(json, "effect"));
        Holder<MobEffect> effect = effectId != null
                ? BuiltInRegistries.MOB_EFFECT.getHolder(effectId).orElse(null) : null;
        if (effect == null) {
            throw new IllegalArgumentException("unknown effect '" + effectId + "'");
        }
        return (entity, caster, target, slot, pos) -> entity.hasEffect(effect);
    }

    /** Whether a stack in "slot" passes all checks (see ItemFilter), and is repaired with "repaired_with". */
    private static EntityTest hasItem(JsonObject json) {
        String slot = GsonHelper.getAsString(json, "slot", "hands");
        ItemFilter filter = ItemFilter.fromJson(json);
        String repairedWith = GsonHelper.getNullableString(json, "repaired_with", null);
        // "count" compares the total number of items
        ScalingValue count = json.has("count") ? ScalingValue.fromJson(json, "count", 1.0) : null;
        Comparison comparison = atLeast(json);
        return (entity, caster, target, slotContext, pos) -> {
            Player holder = entity instanceof Player p ? p : null;
            int total = 0;
            for (ItemStack stack : ItemSlots.stacks(entity, slot)) {
                if (filter.matches(stack, holder)
                        && (repairedWith == null || ItemUtils.repairableWith(stack, repairedWith))) {
                    if (count == null) {
                        return true;
                    }
                    total += stack.getCount();
                }
            }
            return count != null && comparison.test(total, count.evaluate(caster, target, slotContext, pos));
        };
    }

    /** Defaults to at least. */
    private static Comparison atLeast(JsonObject json) {
        return json.has("operator") ? ConditionRegistry.operator(json) : Comparison.GREATER_OR_EQUAL;
    }

    /** The game mode's name. Clients guess it from the player's abilities. */
    private static String gameMode(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.gameMode.getGameModeForPlayer().getName();
        }
        if (player.isSpectator()) {
            return "spectator";
        }
        if (player.isCreative()) {
            return "creative";
        }
        return player.getAbilities().mayBuild ? "survival" : "adventure";
    }

    /**
     * Checks "entity_type" (an id or #tag), "category", "not_category" and "mob_type". All given
     * ones have to match.
     */
    private static EntityTest entityType(JsonObject json) {
        String type = GsonHelper.getNullableString(json, "entity_type", null);
        TagKey<EntityType<?>> tag = null;
        ResourceLocation typeId = null;
        if (type != null && type.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(type.substring(1));
            if (tagId == null) {
                throw new IllegalArgumentException("malformed entity tag '" + type + "'");
            }
            tag = TagKey.create(Registries.ENTITY_TYPE, tagId);
        } else if (type != null) {
            typeId = ResourceLocation.tryParse(type);
            if (typeId == null) {
                throw new IllegalArgumentException("malformed entity type '" + type + "'");
            }
        }
        String category = GsonHelper.getNullableString(json, "category", null);
        String notCategory = GsonHelper.getNullableString(json, "not_category", null);
        String mobTypeName = GsonHelper.getNullableString(json, "mob_type", null);
        TagKey<EntityType<?>> mobType = mobTypeName == null ? null : switch (mobTypeName) {
            case "undead" -> EntityTypeTags.UNDEAD;
            case "aquatic" -> EntityTypeTags.AQUATIC;
            case "illager" -> EntityTypeTags.ILLAGER;
            case "arthropod" -> EntityTypeTags.ARTHROPOD;
            default -> throw new IllegalArgumentException("unknown mob_type '" + mobTypeName + "'");
        };

        TagKey<EntityType<?>> finalTag = tag;
        ResourceLocation finalTypeId = typeId;
        return (entity, caster, target, slot, pos) -> {
            if (finalTypeId != null && !EntityType.getKey(entity.getType()).equals(finalTypeId)) {
                return false;
            }
            if (finalTag != null && !StandInEntityTypes.is(entity, finalTag)) {
                return false;
            }
            String categoryName = entity.getType().getCategory().getName();
            if (category != null && !categoryName.equals(category)) {
                return false;
            }
            if (notCategory != null && categoryName.equals(notCategory)) {
                return false;
            }
            return mobType == null || StandInEntityTypes.is(entity, mobType);
        };
    }

    /** Compares a "key" in the persistent data, or without "value" checks that it exists. */
    private static EntityTest entityData(JsonObject json) {
        String key = GsonHelper.getAsString(json, "key");
        Comparison comparison = ConditionRegistry.operator(json);
        DataValue value = DataValue.fromJson(json, "value", DataValue.DataType.DOUBLE);
        if (value == null && comparison != Comparison.EQUAL && comparison != Comparison.NOT_EQUAL) {
            CreRaces.LOGGER.error("entity_data without a value only supports == (present) and != (absent): {}", json);
        }
        return (entity, caster, target, slot, pos) -> {
            var data = ((IPersistentDataAccessor) entity).creraces$getPersistentData();
            if (value == null) {
                return data.contains(key) == (comparison == Comparison.EQUAL);
            }
            Object current = DataValue.readTag(data, key, value.type());
            return comparison.test(current, value.resolve(caster, target, slot, pos));
        };
    }
}
