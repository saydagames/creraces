package mc.sayda.creraces.engine.condition;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.Comparison;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.WorldState;
import mc.sayda.creraces.territory.ClaimData;
import mc.sayda.creraces.territory.DiplomacyStatus;
import mc.sayda.creraces.territory.TerritoryManager;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.WorldUtils;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;

import java.util.function.Predicate;

/**
 * Conditions about weather, time and places, plus compare and modulo for numbers. The ones about
 * places use the target if there is one.
 */
@SuppressWarnings("null")
final class WorldConditions {
    private WorldConditions() {
    }

    /** Takes an id or #tag. */
    private static Predicate<Holder<Biome>> biome(String biome) {
        if (biome.startsWith("#")) {
            Identifier tagId = Identifier.tryParse(biome.substring(1));
            if (tagId == null) {
                throw new IllegalArgumentException("malformed biome tag '" + biome + "'");
            }
            TagKey<Biome> tag = TagKey.create(Registries.BIOME, tagId);
            return holder -> holder.is(tag);
        }
        Identifier biomeId = Identifier.tryParse(biome);
        if (biomeId == null) {
            throw new IllegalArgumentException("malformed biome id '" + biome + "'");
        }
        return holder -> holder.is(biomeId);
    }

    private static Biome.Precipitation precipitation(String name) {
        return switch (name) {
            case "none" -> Biome.Precipitation.NONE;
            case "rain" -> Biome.Precipitation.RAIN;
            case "snow" -> Biome.Precipitation.SNOW;
            default -> throw new IllegalArgumentException("unknown precipitation '" + name + "' (rain, snow, none)");
        };
    }

    static void register() {
        ConditionRegistry.register(ConditionRegistry.id("weather"), json -> {
            String weather = GsonHelper.getAsString(json, "weather");
            return switch (weather) {
                case "rain" -> (player, target, slot, pos) -> player.level().isRaining();
                case "thunder" -> (player, target, slot, pos) -> player.level().isThundering();
                case "clear" -> (player, target, slot, pos) -> !player.level().isRaining();
                default -> throw new IllegalArgumentException("unknown weather '" + weather
                        + "' (rain, thunder, clear)");
            };
        });

        ConditionRegistry.register(ConditionRegistry.id("time"), json -> {
            ScalingValue min = ScalingValue.fromJson(json, "min", 0.0);
            ScalingValue max = ScalingValue.fromJson(json, "max", 24000.0);
            return (player, target, slot, pos) -> {
                long time = player.level().getOverworldClockTime() % SharedConstants.TICKS_PER_GAME_DAY;
                return time >= min.evaluate(player, target, slot, pos)
                        && time <= max.evaluate(player, target, slot, pos);
            };
        });

        ConditionRegistry.register(ConditionRegistry.id("spirit_moon"), json -> {
            boolean expected = GsonHelper.getAsBoolean(json, "value", true);
            return (player, target, slot, pos) -> WorldState.isSpiritMoon(player.level()) == expected;
        });

        ConditionRegistry.register(ConditionRegistry.id("compare"), json -> {
            ScalingValue value = ScalingValue.fromJson(json, "value", 0.0);
            ScalingValue to = ScalingValue.fromJson(json, "to", 0.0);
            Comparison comparison = ConditionRegistry.operator(json);
            return (player, target, slot, pos) -> comparison.test(value.evaluate(player, target, slot, pos),
                    to.evaluate(player, target, slot, pos));
        });

        // value mod divisor == remainder, e.g. for even numbers
        ConditionRegistry.register(ConditionRegistry.id("modulo"), json -> {
            ScalingValue value = ScalingValue.fromJson(json, "value", 0.0);
            ScalingValue divisor = ScalingValue.fromJson(json, "divisor", 2.0);
            ScalingValue remainder = ScalingValue.fromJson(json, "remainder", 0.0);
            return (player, target, slot, pos) -> {
                int div = (int) divisor.evaluate(player, target, slot, pos);
                return div != 0 && Math.floorMod((int) value.evaluate(player, target, slot, pos), div)
                        == (int) remainder.evaluate(player, target, slot, pos);
            };
        });

        // "humid" means a downfall above 0.85, like in jungles and swamps
        EntityConditions.register("biome", EntitySelector.AUTO, json -> {
            Predicate<Holder<Biome>> biome = json.has("biome") ? biome(GsonHelper.getAsString(json, "biome")) : null;
            Biome.Precipitation precipitation = json.has("precipitation")
                    ? precipitation(GsonHelper.getAsString(json, "precipitation")) : null;
            Boolean humid = json.has("humid") ? GsonHelper.getAsBoolean(json, "humid", true) : null;
            if (biome == null && precipitation == null && humid == null) {
                throw new IllegalArgumentException("biome needs \"biome\", \"precipitation\" or \"humid\"");
            }
            return (entity, caster, target, slot, pos) -> {
                BlockPos at = entity.blockPosition();
                Holder<Biome> holder = entity.level().getBiome(at);
                return (biome == null || biome.test(holder))
                        && (precipitation == null || holder.value()
                                .getPrecipitationAt(at, entity.level().getSeaLevel()) == precipitation)
                        && (humid == null || (WorldUtils.downfall(entity.level(), holder.value()) > 0.85F) == humid);
            };
        });

        EntityConditions.register("biome_temperature", EntitySelector.AUTO, json -> {
            ScalingValue min = ScalingValue.fromJson(json, "min", -Double.MAX_VALUE);
            ScalingValue max = ScalingValue.fromJson(json, "max", Double.MAX_VALUE);
            return (entity, caster, target, slot, pos) -> {
                float temperature = entity.level().getBiome(entity.blockPosition()).value().getBaseTemperature();
                return temperature >= min.evaluate(caster, target, slot, pos)
                        && temperature <= max.evaluate(caster, target, slot, pos);
            };
        });

        EntityConditions.register("dimension", EntitySelector.AUTO, json -> {
            Identifier dimension = Identifier.tryParse(GsonHelper.getAsString(json, "dimension"));
            if (dimension == null) {
                throw new IllegalArgumentException("malformed dimension id");
            }
            return (entity, caster, target, slot, pos) -> entity.level().dimension().identifier().equals(dimension);
        });

        // Claimed by the caster's race, an ally's, someone else's or any
        EntityConditions.register("in_claimed_territory", EntitySelector.AUTO, json -> {
            String scope = GsonHelper.getAsString(json, "scope", "own");
            if (!scope.equals("own") && !scope.equals("allied") && !scope.equals("other") && !scope.equals("any")) {
                throw new IllegalArgumentException("unknown scope '" + scope + "' (own, allied, other, any)");
            }
            return (entity, caster, target, slot, pos) -> {
                TerritoryManager territories = TerritoryManager.get();
                ClaimData claim = territories.getClaimAt(entity.level(), ChunkPos.containing(entity.blockPosition()));
                if (claim == null) {
                    return false;
                }
                if (scope.equals("any")) {
                    return true;
                }
                Identifier casterRace = DataUtils.getVariables(caster).map(IPlayerVariables::getRace).orElse(null);
                if (casterRace == null) {
                    return false;
                }
                boolean own = claim.getRaceId().equals(casterRace);
                return switch (scope) {
                    case "own" -> own;
                    case "other" -> !own;
                    default -> own || territories.getDiplomacy(casterRace, claim.getRaceId()) == DiplomacyStatus.ALLY;
                };
            };
        });
    }
}
