package mc.sayda.creraces.engine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.faith.Faith;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/**
 * A number in JSON: a plain number, the name of a stat, or an object:
 * <pre>{ "base": 2, "scales_with": "creraces:ability_power", "factor": 0.05, "entity": "target",
 *   "scales": [{ "stat": "...", "factor": ..., "entity": "..." }], "math": "floor", "min": 0, "max": 10 }</pre>
 * Each term adds stat * factor to the base. Then "math" is applied, one operation or a list in
 * order, and "min" and "max" last. A factor can be a scaling value too, to multiply two stats. <p>
 * Stats are:
 * <ul>
 * <li>attribute ids</li>
 * <li>random, light_level, brightness, experience_level and experience_points</li>
 * <li>resource:, state:, total_state:, cooldown:, ability_level:, custom:, config:, race: and
 * entity_set: with a name</li>
 * <li>flag: with a flag, 0 or 1</li>
 * <li>event: with a value of the event</li>
 * <li>effect(), enchantment() and position()</li>
 * </ul>
 */
@SuppressWarnings("null")
public class ScalingValue {
    private static final Set<String> KEYS =
            Set.of("base", "scales_with", "factor", "entity", "scales", "math", "min", "max");

    private final double base;
    private final List<Term> terms;
    private final List<MathOp> math;
    @Nullable
    private final Double min;
    @Nullable
    private final Double max;

    public enum MathOp {
        NONE, ROUND, FLOOR, CEIL, SQRT, ABS;

        public double apply(double value) {
            return switch (this) {
                case ROUND -> Math.round(value);
                case FLOOR -> Math.floor(value);
                case CEIL -> Math.ceil(value);
                case SQRT -> Math.sqrt(Math.max(0, value));
                case ABS -> Math.abs(value);
                case NONE -> value;
            };
        }
    }

    /** Reads a stat from the caster or target, depending on "entity". */
    @FunctionalInterface
    public interface Evaluator {
        double evaluate(LivingEntity subject, Player player, @Nullable LivingEntity target,
                @Nullable AbilitySlot slot, @Nullable BlockPos interactPos);
    }

    private record Term(Evaluator stat, ScalingValue factor, boolean onTarget) {
    }

    private ScalingValue(double base, List<Term> terms, List<MathOp> math, @Nullable Double min, @Nullable Double max) {
        this.base = base;
        this.terms = terms;
        this.math = math;
        this.min = min;
        this.max = max;
    }

    public static ScalingValue fixed(double value) {
        return new ScalingValue(value, List.of(), List.of(), null, null);
    }

    public boolean isConstant() {
        return terms.isEmpty();
    }

    public double evaluate(Player player) {
        return evaluate(player, null, null, null);
    }

    public double evaluate(Player player, @Nullable LivingEntity target) {
        return evaluate(player, target, null, null);
    }

    public double evaluate(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot) {
        return evaluate(player, target, slot, null);
    }

    public double evaluate(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        double result = base;
        for (Term term : terms) {
            // Without a target its terms add nothing
            LivingEntity subject = term.onTarget() ? target : player;
            if (subject != null) {
                result += term.stat().evaluate(subject, player, target, slot, interactPos)
                        * term.factor().evaluate(player, target, slot, interactPos);
            }
        }

        for (MathOp step : math) {
            result = step.apply(result);
        }
        if (min != null) {
            result = Math.max(min, result);
        }
        if (max != null) {
            result = Math.min(max, result);
        }
        return result;
    }

    public static ScalingValue fromJson(JsonObject json, String key, double defaultBase) {
        if (!json.has(key)) {
            return fixed(defaultBase);
        }
        return fromElement(json.get(key), defaultBase);
    }

    private static ScalingValue fromElement(JsonElement element, double defaultBase) {
        if (element.isJsonPrimitive()) {
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isNumber()) {
                return fixed(primitive.getAsDouble());
            }
            if (primitive.isString()) {
                return new ScalingValue(0, List.of(new Term(parseStat(primitive.getAsString()), fixed(1), false)),
                        List.of(), null, null);
            }
        }
        if (!element.isJsonObject()) {
            CreRaces.LOGGER.error("Expected a number, stat or scaling object, got {}", element);
            return fixed(defaultBase);
        }

        JsonObject obj = element.getAsJsonObject();
        for (String member : obj.keySet()) {
            if (!KEYS.contains(member)) {
                CreRaces.LOGGER.warn("Unknown key '{}' in scaling value {}", member, obj);
            }
        }

        List<Term> terms = new ArrayList<>();
        if (obj.has("scales_with")) {
            terms.add(new Term(parseStat(GsonHelper.getAsString(obj, "scales_with")), fromJson(obj, "factor", 1.0),
                    readsTarget(obj)));
        }
        if (obj.has("scales") && obj.get("scales").isJsonArray()) {
            for (JsonElement entry : obj.getAsJsonArray("scales")) {
                if (entry.isJsonObject() && entry.getAsJsonObject().has("stat")) {
                    JsonObject scale = entry.getAsJsonObject();
                    terms.add(new Term(parseStat(GsonHelper.getAsString(scale, "stat")), fromJson(scale, "factor", 1.0),
                            readsTarget(scale)));
                }
            }
        }
        Double min = obj.has("min") ? obj.get("min").getAsDouble() : null;
        Double max = obj.has("max") ? obj.get("max").getAsDouble() : null;
        return new ScalingValue(GsonHelper.getAsDouble(obj, "base", defaultBase), terms, parseMathSteps(obj),
                min, max);
    }

    private static boolean readsTarget(JsonObject term) {
        return EntitySelector.fromJson(term, EntitySelector.SELF) == EntitySelector.TARGET;
    }

    /** Reads a single "math" mode, or {@code fallback} if it's missing or unknown. */
    public static MathOp parseMath(JsonObject json, MathOp fallback) {
        if (!json.has("math")) {
            return fallback;
        }
        if (!json.get("math").isJsonPrimitive()) {
            CreRaces.LOGGER.error("Only one math mode is allowed here, in {}", json);
            return fallback;
        }
        MathOp mode = parseMode(json.get("math").getAsString(), json);
        return mode != null ? mode : fallback;
    }

    /** Reads "math" as one mode or a list. Unknown ones are skipped. */
    private static List<MathOp> parseMathSteps(JsonObject json) {
        if (!json.has("math")) {
            return List.of();
        }
        JsonElement math = json.get("math");
        Iterable<JsonElement> names = math.isJsonArray() ? math.getAsJsonArray() : List.of(math);
        List<MathOp> steps = new ArrayList<>();
        for (JsonElement name : names) {
            MathOp mode = parseMode(name.getAsString(), json);
            if (mode != null && mode != MathOp.NONE) {
                steps.add(mode);
            }
        }
        return List.copyOf(steps);
    }

    @Nullable
    private static MathOp parseMode(String name, JsonObject json) {
        try {
            return MathOp.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            CreRaces.LOGGER.error("Unknown math mode '{}' in {}", name, json);
            return null;
        }
    }

    private static Evaluator parseStat(String text) {
        String stat = text.trim().toLowerCase(Locale.ROOT);
        Evaluator function = parseFunction(stat);
        if (function != null) {
            return function;
        }

        switch (stat) {
            case "random" -> {
                return (s, p, t, sl, ip) -> p.getRandom().nextDouble();
            }
            case "creraces:ability_haste" -> {
                return (s, p, t, sl, ip) -> Math.min(
                        attributeValue(s, ModAttributes.resolve(ModAttributes.ABILITY_HASTE)),
                        CreRacesConfig.ABILITY_HASTE_CAP.get());
            }
            case "event:damage" -> {
                return (s, p, t, sl, ip) -> EventContext.current().damage();
            }
            case "event:fall_distance" -> {
                return (s, p, t, sl, ip) -> EventContext.current().fallDistance();
            }
            case "event:item_count" -> {
                return (s, p, t, sl, ip) -> EventContext.current().item().getCount();
            }
            case "light_level" -> {
                return (s, p, t, sl, ip) -> s.level().getMaxLocalRawBrightness(BlockPos.containing(s.getEyePosition()));
            }
            case "brightness" -> {
                // Brightness at the eyes from 0 to 1
                return (s, p, t, sl, ip) -> {
                    float light = s.level().getMaxLocalRawBrightness(BlockPos.containing(s.getEyePosition())) / 15.0F;
                    float curved = light / (4.0F - 3.0F * light);
                    float ambient = s.level().dimensionType().ambientLight();
                    return curved + ambient * (1 - curved);
                };
            }
            case "experience_level" -> {
                return (s, p, t, sl, ip) -> s instanceof Player player ? player.experienceLevel : 0;
            }
            case "experience_points" -> {
                return (s, p, t, sl, ip) -> s instanceof Player player ? player.totalExperience : 0;
            }
            default -> {
            }
        }

        int colon = stat.indexOf(':');
        String prefix = colon > 0 ? stat.substring(0, colon) : "";
        String rest = colon > 0 ? stat.substring(colon + 1) : stat;
        switch (prefix) {
            case "resource" -> {
                Resources.Resource resource = Resources.get(rest);
                if (resource == null) {
                    CreRaces.LOGGER.error("Unknown resource '{}' in scaling value; known: {}", rest,
                            Resources.knownNames());
                    return (s, p, t, sl, ip) -> 0.0;
                }
                return (s, p, t, sl, ip) -> resource.read(s);
            }
            case "state" -> {
                Evaluator real = playerNumber(rest, IPlayerVariables::getPersistentState);
                ResourceLocation id = rest.equals("self") ? null : IdRef.parse(rest);
                if (id == null) {
                    return real;
                }
                // Bodies use their own value
                return (s, p, t, sl, ip) -> {
                    Double carried = CarriedStates.get(s, id);
                    return carried != null ? carried : real.evaluate(s, p, t, sl, ip);
                };
            }
            case "total_state" -> {
                // The player's value plus those of their loaded bodies
                ResourceLocation id = IdRef.parse(rest);
                if (id == null) {
                    CreRaces.LOGGER.error("Invalid id '{}' in scaling value", rest);
                    return (s, p, t, sl, ip) -> 0.0;
                }
                return (s, p, t, sl, ip) -> {
                    if (!(s instanceof Player player)) {
                        return 0.0;
                    }
                    double total = DataUtils.getVariables(player).map(vars -> vars.getPersistentState(id)).orElse(0.0);
                    for (BodyEntity body : BodyManager.bodiesOf(player)) {
                        total += body.carriedState(id);
                    }
                    return total;
                };
            }
            case "flag" -> {
                EntityFlag flag = EntityFlag.byId(rest);
                if (flag == null) {
                    CreRaces.LOGGER.error("Unknown flag '{}' in scaling value; known: {}", rest, EntityFlag.knownIds());
                    return (s, p, t, sl, ip) -> 0.0;
                }
                return (s, p, t, sl, ip) -> flag.get(s) ? 1.0 : 0.0;
            }
            case "cooldown" -> {
                return playerNumber(rest, IPlayerVariables::getCooldown);
            }
            case "entity_set" -> {
                // The size of the player's named list, see EntitySets
                String set = EntitySets.name(rest);
                return (s, p, t, sl, ip) -> s instanceof Player player
                        ? DataUtils.getVariables(player).map(vars -> (double) vars.getEntitySets().size(set))
                                .orElse(0.0)
                        : 0.0;
            }
            case "ability_level" -> {
                return playerNumber(rest, IPlayerVariables::getAbilityLevel);
            }
            case "custom" -> {
                return customizationEvaluator(rest);
            }
            case "config" -> {
                return configEvaluator(rest.toUpperCase(Locale.ROOT));
            }
            case "race" -> {
                return raceEvaluator(rest);
            }
            case "event" -> {
                CreRaces.LOGGER.error("Unknown stat '{}' in scaling value", stat);
                return (s, p, t, sl, ip) -> 0.0;
            }
            default -> {
            }
        }

        // Everything else is an attribute, minecraft: by default. Ours use the ones from Apothic
        // Attributes if it's installed
        ResourceLocation attributeId = ResourceLocation.tryParse(stat.contains(":") ? stat : "minecraft:" + stat);
        if (attributeId == null || !BuiltInRegistries.ATTRIBUTE.containsKey(attributeId)) {
            // Could belong to a mod that isn't installed
            CreRaces.LOGGER.warn("Stat '{}' is not a known attribute; it reads as 0 unless that attribute exists",
                    stat);
        }
        return (s, p, t, sl, ip) -> {
            Holder<Attribute> attribute = attributeId != null ? ModAttributes.getAttribute(attributeId) : null;
            return attribute != null && s.getAttributes().hasAttribute(attribute) ? attributeValue(s, attribute) : 0.0;
        };
    }

    /** effect(id, property), enchantment(id, slot) and position(from, axis). Null if it isn't a function. */
    @Nullable
    private static Evaluator parseFunction(String stat) {
        int open = stat.indexOf('(');
        if (open <= 0 || !stat.endsWith(")")) {
            return null;
        }
        String name = stat.substring(0, open);
        String[] args = stat.substring(open + 1, stat.length() - 1).split(",");
        if (args.length != 2) {
            CreRaces.LOGGER.error("Stat '{}' needs exactly two arguments", stat);
            return (s, p, t, sl, ip) -> 0.0;
        }
        String first = args[0].trim();
        String second = args[1].trim();
        return switch (name) {
            case "effect" -> effectEvaluator(first, second);
            case "enchantment" -> enchantmentEvaluator(first, second);
            case "position" -> positionEvaluator(first, second);
            default -> {
                CreRaces.LOGGER.error("Unknown stat function '{}' in '{}'", name, stat);
                yield (s, p, t, sl, ip) -> 0.0;
            }
        };
    }

    /** Attributes in percent, like crit chance, are from 0 to 100. */
    private static double attributeValue(LivingEntity subject, @Nullable Holder<Attribute> attribute) {
        if (attribute == null) {
            return 0.0;
        }
        double value = subject.getAttributeValue(attribute);
        return ModAttributes.isPercentAttribute(attribute) ? value * 100.0 : value;
    }

    /** Reads a state, cooldown or ability level by id. */
    @FunctionalInterface
    private interface PlayerNumber {
        double read(IPlayerVariables vars, ResourceLocation id);
    }

    /** 0 for other entities. "self" is the ability being cast. */
    private static Evaluator playerNumber(String key, PlayerNumber number) {
        boolean self = key.equals("self");
        ResourceLocation fixedId = self ? null : IdRef.parse(key);
        if (!self && fixedId == null) {
            CreRaces.LOGGER.error("Invalid id '{}' in scaling value", key);
            return (s, p, t, sl, ip) -> 0.0;
        }
        return (s, p, t, sl, ip) -> {
            ResourceLocation id = self ? IdRef.resolve(key, p, sl) : fixedId;
            IPlayerVariables vars = s instanceof Player sp ? DataUtils.getVariables(sp).orElse(null) : null;
            return id != null && vars != null ? number.read(vars, id) : 0.0;
        };
    }

    private static Evaluator customizationEvaluator(String key) {
        return (s, p, t, sl, ip) -> {
            String value = s instanceof Player sp
                    ? DataUtils.getVariables(sp).map(vars -> vars.getCustomization(key)).orElse(null)
                    : null;
            if (value == null) {
                return 0.0;
            }
            try {
                return Double.parseDouble(value);
            } catch (NumberFormatException e) {
                // Not a number, like a colour
                return 0.0;
            }
        };
    }

    private static Evaluator raceEvaluator(String key) {
        if (key.equals("age")) {
            // Days online as the current race
            return (s, p, t, sl, ip) -> s instanceof Player sp
                    ? DataUtils.getVariables(sp).map(vars -> vars.getRaceAgeTicks() / (double) Level.TICKS_PER_DAY)
                            .orElse(0.0)
                    : 0.0;
        }
        if (key.equals("faith_rank")) {
            // Only known on the server
            return (s, p, t, sl, ip) -> s instanceof ServerPlayer sp ? Faith.rank(sp) : 0.0;
        }
        if (key.equals("maiden_worked")) {
            // Only known on the server
            return (s, p, t, sl, ip) -> s instanceof ServerPlayer sp ? Faith.maidenWorked(sp) : 0.0;
        }
        int axis = switch (key) {
            case "respawn_x" -> 0;
            case "respawn_y" -> 1;
            case "respawn_z" -> 2;
            default -> -1;
        };
        if (axis < 0) {
            CreRaces.LOGGER.error("Unknown race stat 'race:{}'; known: age, faith_rank, maiden_worked, respawn_x,"
                    + " respawn_y, respawn_z", key);
            return (s, p, t, sl, ip) -> 0.0;
        }
        return (s, p, t, sl, ip) -> {
            if (!(s instanceof Player sp)) {
                return 0.0;
            }
            Race race = DataUtils.getVariables(sp).map(vars -> RaceRegistry.get(vars.getRace())).orElse(null);
            return race != null && race.respawnPos() != null ? race.respawnPos()[axis] : 0.0;
        };
    }

    private static Evaluator effectEvaluator(String idText, String property) {
        ResourceLocation effectId = ResourceLocation.tryParse(idText.contains(":") ? idText : "minecraft:" + idText);
        if (effectId == null) {
            CreRaces.LOGGER.error("Invalid effect id '{}' in scaling value", idText);
            return (s, p, t, sl, ip) -> 0.0;
        }
        return (s, p, t, sl, ip) -> {
            Holder<MobEffect> effect = BuiltInRegistries.MOB_EFFECT.getHolder(effectId).orElse(null);
            MobEffectInstance instance = effect != null ? s.getEffect(effect) : null;
            if (instance == null) {
                return 0.0;
            }
            return switch (property) {
                case "duration" -> instance.getDuration();
                case "amplifier" -> instance.getAmplifier();
                case "visible" -> instance.isVisible() ? 1.0 : 0.0;
                case "ambient" -> instance.isAmbient() ? 1.0 : 0.0;
                default -> 0.0;
            };
        };
    }

    private static Evaluator enchantmentEvaluator(String idText, String slot) {
        ResourceLocation enchantmentId = ResourceLocation.tryParse(idText.contains(":") ? idText
                : "minecraft:" + idText);
        if (enchantmentId == null) {
            CreRaces.LOGGER.error("Invalid enchantment id '{}' in scaling value", idText);
            return (s, p, t, sl, ip) -> 0.0;
        }
        return (s, p, t, sl, ip) -> {
            Holder<Enchantment> enchantment = s.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                    .getHolder(enchantmentId).orElse(null);
            if (enchantment == null) {
                return 0.0;
            }
            int best = 0;
            for (var stack : ItemSlots.stacks(s, slot)) {
                best = Math.max(best, EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack));
            }
            return best;
        };
    }

    private static Evaluator positionEvaluator(String from, String axis) {
        Position.Source source = Position.parseSource(from);
        int index = switch (axis) {
            case "x" -> 0;
            case "y" -> 1;
            case "z" -> 2;
            default -> -1;
        };
        if (source == null || index < 0) {
            CreRaces.LOGGER.error("position({}, {}) needs a source (self, eyes, target, block, look, aim, origin, "
                    + "spawn) and x, y or z",
                    from, axis);
            return (s, p, t, sl, ip) -> 0.0;
        }
        return (s, p, t, sl, ip) -> {
            Vec3 point = Position.base(source, p, t, ip);
            if (point == null) {
                return 0.0;
            }
            return index == 0 ? point.x : index == 1 ? point.y : point.z;
        };
    }

    private static Evaluator configEvaluator(String fieldName) {
        Field field;
        try {
            field = CreRacesConfig.class.getField(fieldName);
        } catch (NoSuchFieldException e) {
            CreRaces.LOGGER.error("Unknown config value '{}' in scaling value", fieldName);
            return (s, p, t, sl, ip) -> 0.0;
        }
        return (s, p, t, sl, ip) -> {
            try {
                // Read it each time, loading the config replaces the suppliers
                if (field.get(null) instanceof Supplier<?> supplier) {
                    Object value = supplier.get();
                    if (value instanceof Number number) {
                        return number.doubleValue();
                    } else if (value instanceof Boolean bool) {
                        return bool ? 1.0 : 0.0;
                    }
                }
            } catch (Exception e) {
                CreRaces.LOGGER.error("Failed to read config value '{}' in scaling value", fieldName);
            }
            return 0.0;
        };
    }
}
