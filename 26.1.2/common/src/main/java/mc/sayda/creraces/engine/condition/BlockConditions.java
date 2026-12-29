package mc.sayda.creraces.engine.condition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.engine.AreaSearch;
import mc.sayda.creraces.engine.Comparison;
import mc.sayda.creraces.engine.DataValue;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import mc.sayda.creraces.engine.traits.FluidDefinitionMatcher;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Conditions about blocks at a "position", plus has_entities and smeltable. */
@SuppressWarnings("null")
final class BlockConditions {
    private BlockConditions() {
    }

    private static final Set<String> FLAG_PROPERTIES = Set.of("replaceable", "solid", "opaque", "sturdy", "sky",
            "block_entity", "waterlogged", "waterloggable", "attachable");
    private static final Set<String> NUMBER_PROPERTIES = Set.of("hardness", "blast_resistance", "light", "block_light",
            "sky_light", "slipperiness", "y");

    private static Position position(JsonObject json, String key) {
        return Position.fromJson(json, key, Position.of(Position.Source.SELF));
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    /** Takes one id or #tag, or a list. */
    static List<String> blockList(JsonObject json, String key) {
        JsonElement element = json.get(key);
        if (element == null) {
            throw new IllegalArgumentException("needs \"" + key + "\"");
        }
        List<String> blocks = new ArrayList<>();
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(entry -> blocks.add(entry.getAsString()));
        } else {
            blocks.add(element.getAsString());
        }
        return blocks;
    }

    /** Whether a neighbour has a sturdy face towards {@code pos}. */
    private static boolean attachable(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (level.isLoaded(next) && level.getBlockState(next).isFaceSturdy(level, next, side.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    static boolean matchesAny(BlockState state, List<String> blocks) {
        for (String block : blocks) {
            if (BlockDefinitionMatcher.matches(state, block)) {
                return true;
            }
        }
        return false;
    }

    static void register() {
        // Takes one id or #tag, or a list
        ConditionRegistry.register(ConditionRegistry.id("block"), json -> {
            List<String> block = blockList(json, "block");
            Position position = position(json, "position");
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                return at != null && matchesAny(player.level().getBlockState(at), block);
            };
        });

        // Counts the six neighbours that match "block"
        ConditionRegistry.register(ConditionRegistry.id("adjacent_blocks"), json -> {
            List<String> block = blockList(json, "block");
            Position position = position(json, "position");
            Comparison comparison = ConditionRegistry.operator(json);
            ScalingValue count = ScalingValue.fromJson(json, "count", 1.0);
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                if (at == null) {
                    return false;
                }
                int matching = 0;
                for (Direction side : Direction.values()) {
                    if (matchesAny(player.level().getBlockState(at.relative(side)), block)) {
                        matching++;
                    }
                }
                return comparison.test(matching, count.evaluate(player, target, slot, pos));
            };
        });

        // Compares a property of the block. "sturdy" is about its top, "sky" means open to it,
        // "waterloggable" that it can hold water, and "attachable" that a torch could be placed
        // there
        ConditionRegistry.register(ConditionRegistry.id("block_property"), json -> {
            String property = GsonHelper.getAsString(json, "property");
            Position position = position(json, "position");
            boolean flag = FLAG_PROPERTIES.contains(property);
            if (!flag && !NUMBER_PROPERTIES.contains(property)) {
                throw new IllegalArgumentException("unknown block property '" + property + "'");
            }
            boolean expected = flag && GsonHelper.getAsBoolean(json, "value", true);
            Comparison comparison = flag ? null : ConditionRegistry.operator(json);
            ScalingValue value = flag ? null : ScalingValue.fromJson(json, "value", 0.0);
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                if (at == null) {
                    return false;
                }
                Level level = player.level();
                BlockState state = level.getBlockState(at);
                if (flag) {
                    boolean actual = switch (property) {
                        case "replaceable" -> state.canBeReplaced();
                        case "solid" -> state.blocksMotion();
                        case "opaque" -> state.canOcclude();
                        case "sturdy" -> state.isFaceSturdy(level, at, Direction.UP);
                        case "sky" -> level.canSeeSky(at);
                        case "block_entity" -> state.hasBlockEntity();
                        case "waterlogged" -> state.getOptionalValue(BlockStateProperties.WATERLOGGED).orElse(false);
                        case "waterloggable" -> state.getBlock() instanceof SimpleWaterloggedBlock;
                        default -> attachable(level, at);
                    };
                    return actual == expected;
                }
                double actual = switch (property) {
                    case "hardness" -> state.getDestroySpeed(level, at);
                    case "blast_resistance" -> state.getBlock().getExplosionResistance();
                    case "light" -> level.getMaxLocalRawBrightness(at);
                    case "block_light" -> level.getBrightness(LightLayer.BLOCK, at);
                    case "sky_light" -> level.getBrightness(LightLayer.SKY, at);
                    case "slipperiness" -> state.getBlock().getFriction();
                    default -> at.getY();
                };
                return comparison.test(actual, value.evaluate(player, target, slot, pos));
            };
        });

        // For example { "lit": "true" }
        ConditionRegistry.register(ConditionRegistry.id("block_state"), json -> {
            Position position = position(json, "position");
            JsonObject properties = json.getAsJsonObject("properties");
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                if (at == null) {
                    return false;
                }
                BlockState state = player.level().getBlockState(at);
                for (String name : properties.keySet()) {
                    Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
                    if (property == null || !valueName(state, property).equals(properties.get(name).getAsString())) {
                        return false;
                    }
                }
                return true;
            };
        });

        // Any "fluid" without one. "source" is true for source blocks, false for flowing
        ConditionRegistry.register(ConditionRegistry.id("fluid"), json -> {
            Predicate<FluidState> fluid = json.has("fluid")
                    ? FluidDefinitionMatcher.of(GsonHelper.getAsString(json, "fluid")) : state -> true;
            Boolean source = json.has("source") ? GsonHelper.getAsBoolean(json, "source", true) : null;
            Position position = position(json, "position");
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                if (at == null) {
                    return false;
                }
                FluidState state = player.level().getFluidState(at);
                return !state.isEmpty() && fluid.test(state) && (source == null || state.isSource() == source);
            };
        });

        // Air or replaceable, without entities except for the caster
        ConditionRegistry.register(ConditionRegistry.id("can_place_block"), json -> {
            Position position = position(json, "position");
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                if (at == null) {
                    return false;
                }
                BlockState state = player.level().getBlockState(at);
                return (state.isAir() || state.canBeReplaced())
                        && player.level().getEntitiesOfClass(Entity.class, new AABB(at), e -> e != player).isEmpty();
            };
        });

        // Whether both are the same block, like the clicked one and a saved node
        ConditionRegistry.register(ConditionRegistry.id("same_position"), json -> {
            Position position = position(json, "position");
            if (!json.has("to")) {
                throw new IllegalArgumentException("same_position needs \"to\"");
            }
            Position to = position(json, "to");
            return (player, target, slot, pos) -> {
                BlockPos first = position.resolveBlock(player, target, slot, pos);
                return first != null && first.equals(to.resolveBlock(player, target, slot, pos));
            };
        });

        // Compares a "key" with "value", or checks for "nbt" (SNBT)
        ConditionRegistry.register(ConditionRegistry.id("block_data"), json -> {
            Position position = position(json, "position");
            CompoundTag wanted = json.has("nbt") ? GsonHelper.getAsCompound(json, "nbt") : null;
            String key = wanted == null ? GsonHelper.getAsString(json, "key") : null;
            Comparison comparison = wanted == null ? ConditionRegistry.operator(json) : null;
            DataValue value = wanted == null ? DataValue.fromJson(json, "value", DataValue.DataType.DOUBLE) : null;
            if (wanted == null && value == null) {
                throw new IllegalArgumentException("block_data needs a \"value\" or \"nbt\"");
            }
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                BlockEntity blockEntity = at != null ? player.level().getBlockEntity(at) : null;
                if (blockEntity == null) {
                    return false;
                }
                CompoundTag tag = blockEntity.saveWithFullMetadata(player.level().registryAccess());
                if (wanted != null) {
                    return NbtUtils.compareNbt(wanted, tag, true);
                }
                return comparison.test(DataValue.readTag(tag, key, value.type()),
                        value.resolve(player, target, slot, pos));
            };
        });

        // At least 1 by default
        ConditionRegistry.register(ConditionRegistry.id("has_entities"), json -> {
            AreaSearch search = AreaSearch.fromJson(json, 5.0, Set.of("enemies"));
            Comparison comparison = json.has("operator") ? ConditionRegistry.operator(json)
                    : Comparison.GREATER_OR_EQUAL;
            ScalingValue count = ScalingValue.fromJson(json, "count", 1.0);
            return (player, target, slot, pos) -> {
                List<LivingEntity> found = search.find(player, target, slot, pos);
                return found != null && comparison.test(found.size(), count.evaluate(player, target, slot, pos));
            };
        });

        // Checks the item in "slot", or the event's with "event_item"
        ConditionRegistry.register(ConditionRegistry.id("smeltable"), json -> {
            String slotName = GsonHelper.getAsString(json, "slot", "mainhand");
            boolean eventItem = GsonHelper.getAsBoolean(json, "event_item", false);
            return (player, target, slot, pos) -> {
                ItemStack stack = eventItem ? EventContext.current().item() : ItemSlots.stack(player, slotName);
                return !stack.isEmpty() && player.level() instanceof ServerLevel level && level.recipeAccess()
                        .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).isPresent();
            };
        });
    }
}
