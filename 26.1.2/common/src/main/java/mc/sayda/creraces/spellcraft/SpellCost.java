package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonObject;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calculates a spell's cost. All parts add to or lower the total, and a spell is allowed if total
 * plus spell balance is at most 0 and there are no problems. The server checks this when writing,
 * learning, casting or putting it in a Spell Stone, the composer uses it for the breakdown.
 */
@SuppressWarnings("null")
public final class SpellCost {
    private static final double EPSILON = 1e-6;
    private static final int MIN_GESTURE_POINTS = 8;
    private static final int MAX_GESTURE_POINTS = 256;
    private static final int MAX_PHRASE_LENGTH = 64;
    private static final int MAX_RITUAL_STROKES = 16;
    private static final int MAX_RITUAL_POINTS = 1024;
    private static final int MIN_RITUAL_CANDLES = 2;
    private static final int MAX_RITUAL_CANDLES = 12;

    /** The caster's spell balance, pool points (null to skip them), and maximum areas and functions per spell. */
    public record Limits(double balance, @Nullable Map<SpellPool, Integer> pools, int maxComponents) {
        public static Limits unlimited(double balance) {
            return new Limits(balance, null, Integer.MAX_VALUE);
        }
    }

    public record Line(Component label, double value) {
    }

    public record Result(double total, List<Line> lines, Map<SpellPool, Integer> poolUse, List<Component> problems) {
        public boolean castable() {
            return problems.isEmpty() && total <= EPSILON;
        }
    }

    private final Spell spell;
    private final SpellcraftingData data;
    private final Limits limits;
    private final List<Line> lines = new ArrayList<>();
    private final List<Component> problems = new ArrayList<>();
    private final Map<SpellPool, Integer> poolUse = new EnumMap<>(SpellPool.class);
    private double total;

    private SpellCost(Spell spell, SpellcraftingData data, Limits limits) {
        this.spell = spell;
        this.data = data;
        this.limits = limits;
    }

    public static Result evaluate(Spell spell, SpellcraftingData data, Limits limits) {
        return new SpellCost(spell, data, limits).run();
    }

    private Result run() {
        priceAreas();
        priceFunctions();
        priceSetting(SpellPool.TIME, spell.time(), "time");
        priceSetting(SpellPool.MANA, spell.mana(), "mana");
        priceSacrifices();
        priceDesign();
        priceConduit();
        priceTrigger();
        if (limits.balance() != 0) {
            add(line("balance"), limits.balance());
        }
        checkPools();
        return new Result(total, List.copyOf(lines), Map.copyOf(poolUse), List.copyOf(problems));
    }

    private void priceAreas() {
        if (spell.areas().isEmpty()) {
            problem("needs_area");
        } else if (spell.areas().size() > limits.maxComponents()) {
            problem("too_many_areas", limits.maxComponents());
        }
        CostTable table = data.table("areas");
        StepRange originRange = data.steps(SpellPool.ORIGIN);
        double stacking = data.stacking("areas");

        for (int i = 0; i < spell.areas().size(); i++) {
            Spell.AreaPart part = spell.areas().get(i);
            AreaDefinition definition = data.area(part.area());
            if (definition == null) {
                problem("unknown_area", part.area().toString());
                continue;
            }
            Component label = Component.translatable(definition.name());
            if (data.blacklist().denies("areas", part.area())) {
                problem("blacklisted", label);
            }
            if (!definition.size().allows(part.size())) {
                problem("out_of_range", label);
            }
            int sizeSteps = definition.size().steps(part.size());
            use(SpellPool.AREA, Math.abs(sizeSteps));

            Spell.Origin origin = part.origin();
            if (origin.isAimed() && !definition.aimed()) {
                problem("cannot_aim", label);
            } else if (origin.isMoved() && !definition.relative()) {
                problem("cannot_move", label);
            }
            double distance = origin.distance();
            if (distance > originRange.max() + EPSILON) {
                problem("origin_too_far", originRange.max());
            }
            int originSteps = (int) Math.ceil(distance / originRange.step() - EPSILON);
            use(SpellPool.ORIGIN, originSteps);

            JsonObject entry = table.entry(part.area());
            double cost = CostTable.number(entry, "cost", 0)
                    + sizeSteps * CostTable.number(entry, "size_step", 0)
                    + originSteps * data.stepCost(SpellPool.ORIGIN);
            add(label, stacked(cost, stacking, i));
        }
    }

    private void priceFunctions() {
        if (spell.functions().isEmpty()) {
            problem("needs_function");
        } else if (spell.functions().size() > limits.maxComponents()) {
            problem("too_many_functions", limits.maxComponents());
        }
        int durationSteps;
        if (spell.lastsForever()) {
            // Forever uses the whole pool, and at least one step
            durationSteps = Math.max(1, Spellcasting.poolCap(SpellPool.DURATION));
        } else {
            StepRange durationRange = data.steps(SpellPool.DURATION);
            if (!durationRange.allows(spell.duration())) {
                problem("out_of_range", line("duration"));
            }
            durationSteps = durationRange.steps(spell.duration());
        }
        use(SpellPool.DURATION, Math.abs(durationSteps));

        CostTable table = data.table("functions");
        double stacking = data.stacking("functions");
        for (int i = 0; i < spell.functions().size(); i++) {
            Spell.FunctionPart part = spell.functions().get(i);
            FunctionDefinition definition = data.function(part.function());
            if (definition == null) {
                problem("unknown_function", part.function().toString());
                continue;
            }
            Component label = Component.translatable(definition.name());
            if (data.blacklist().denies("functions", part.function())) {
                problem("blacklisted", label);
            }

            JsonObject entry = new JsonObject();
            RegistryKind registry = definition.registry();
            if (registry != null) {
                if (part.entry() == null) {
                    problem("missing_entry", label);
                } else if (!registry.exists(part.entry())) {
                    problem("unknown_id", part.entry().toString());
                } else {
                    label = label.copy().append(": ").append(entryName(registry, part.entry()));
                    if (data.blacklist().denies(registry.section(), part.entry())) {
                        problem("blacklisted", entryName(registry, part.entry()));
                    }
                    entry = data.table(registry.section()).entry(part.entry());
                }
            }

            if (definition.coordinates() && part.destination() == null) {
                problem("missing_destination", label);
            }
            if (!definition.strength().allows(part.strength())) {
                problem("out_of_range", label);
            }
            int strengthSteps = definition.strength().steps(part.strength());
            use(SpellPool.STRENGTH, Math.abs(strengthSteps));

            JsonObject function = table.entry(part.function());
            double cost = CostTable.number(function, "cost", 0) + CostTable.number(entry, "cost", 0)
                    + strengthSteps * stepCost(entry, function, "strength_step")
                    + priceToggles(part, definition, function, label);
            if (definition.timed()) {
                if (spell.lastsForever() && !definition.canLastForever()) {
                    problem("cannot_last_forever", label);
                }
                cost += durationSteps * stepCost(entry, function, "duration_step");
            }
            add(label, stacked(cost, stacking, i));
        }
    }

    /** Prices of active toggles. Unknown and conflicting ones are problems. */
    private double priceToggles(Spell.FunctionPart part, FunctionDefinition definition, JsonObject function,
            Component label) {
        JsonObject prices = function.has("toggles") && function.get("toggles").isJsonObject()
                ? function.getAsJsonObject("toggles") : new JsonObject();
        double cost = 0;
        boolean clash = false;
        for (String id : part.toggles()) {
            FunctionDefinition.Toggle toggle = definition.toggle(id);
            if (toggle == null) {
                problem("unknown_toggle", id);
                continue;
            }
            clash |= toggle.excludes().stream().anyMatch(part.toggles()::contains);
            cost += CostTable.number(prices, id, 0);
        }
        if (clash) {
            problem("toggles_clash", label);
        }
        return cost;
    }

    /** For settings with steps, like channel time and mana. */
    private void priceSetting(SpellPool pool, double value, String name) {
        StepRange range = data.steps(pool);
        if (!range.allows(value)) {
            problem("out_of_range", line(name));
        }
        int steps = range.steps(value);
        use(pool, Math.abs(steps));
        if (steps != 0) {
            add(line(name), steps * data.stepCost(pool));
        }
    }

    private void priceSacrifices() {
        // Not twice, since each sacrifice is checked on its own and might not cover both
        Set<String> listed = new HashSet<>();
        for (Spell.Sacrifice sacrifice : spell.sacrifices()) {
            if (sacrifice.amount() < 1) {
                problem("bad_amount", line("sacrifice"));
                continue;
            }
            if (!listed.add(sacrifice.kind() + " " + sacrifice.id())) {
                problem("same_sacrifice");
                continue;
            }
            switch (sacrifice.kind()) {
                case HEALTH -> add(line("sacrifice_health"),
                        sacrifice.amount() * CostTable.number(data.sacrifice("health"), "cost", 0));
                case HUNGER -> add(line("sacrifice_hunger"),
                        sacrifice.amount() * CostTable.number(data.sacrifice("hunger"), "cost", 0));
                case EXPERIENCE -> add(line("sacrifice_experience"),
                        sacrifice.amount() * CostTable.number(data.sacrifice("experience"), "cost", 0));
                case ITEM -> {
                    if (checkEntry(RegistryKind.ITEMS, sacrifice.id())) {
                        double each = CostTable.number(data.sacrificeTable("items").entry(sacrifice.id()), "cost", 0);
                        add(line("sacrifice_item", entryName(RegistryKind.ITEMS, sacrifice.id())),
                                sacrifice.amount() * each);
                    }
                }
                case TAMED -> {
                    if (checkEntry(RegistryKind.ENTITIES, sacrifice.id())) {
                        double cost = CostTable.number(data.sacrificeTable("tamed").entry(sacrifice.id()), "cost", 0);
                        add(line("sacrifice_tamed", entryName(RegistryKind.ENTITIES, sacrifice.id())), cost);
                    }
                }
            }
        }
    }

    private void priceDesign() {
        // Particles are drawn for every area, so limit both lists
        int maxParticles = CreRacesConfig.SPELL_MAX_PARTICLES.get();
        if (spell.particles().size() > maxParticles) {
            problem("too_many_particles", maxParticles);
        }
        int maxSounds = CreRacesConfig.SPELL_MAX_SOUNDS.get();
        if (spell.sounds().size() > maxSounds) {
            problem("too_many_sounds", maxSounds);
        }
        priceDesignList(RegistryKind.PARTICLES, spell.particles(), "particle");
        priceDesignList(RegistryKind.SOUNDS, spell.sounds(), "sound");
    }

    private void priceDesignList(RegistryKind kind, List<Identifier> ids, String name) {
        CostTable table = data.table(kind.section());
        Set<Identifier> seen = new HashSet<>();
        for (Identifier id : ids) {
            if (!seen.add(id) || !checkEntry(kind, id)) {
                continue;
            }
            double cost = CostTable.number(table.entry(id), "cost", 0);
            if (cost != 0) {
                add(line(name, id.toString()), cost);
            }
        }
    }

    private void priceConduit() {
        // Rituals don't need a conduit
        if (spell.trigger() instanceof Spell.Ritual) {
            return;
        }
        CostTable table = data.conduitTable();
        Identifier conduit = spell.conduit();
        if (conduit == null) {
            add(line("conduit_empty"), CostTable.number(table.entry(Spell.EMPTY_HAND), "cost", 0));
        } else if (checkEntry(RegistryKind.ITEMS, conduit)) {
            add(line("conduit", entryName(RegistryKind.ITEMS, conduit)),
                    CostTable.number(table.entry(conduit), "cost", 0));
        }
    }

    private void priceTrigger() {
        Spell.Trigger trigger = spell.trigger();
        JsonObject prices = data.trigger(trigger.type());
        double cost = CostTable.number(prices, "cost", 0);
        if (trigger instanceof Spell.Gesture gesture) {
            int points = gesture.points().size();
            if (points < MIN_GESTURE_POINTS || points > MAX_GESTURE_POINTS) {
                problem("gesture_length", MIN_GESTURE_POINTS, MAX_GESTURE_POINTS);
            }
            cost += CostTable.number(prices, "per_effort", 0) * effort(List.of(gesture.points()));
        } else if (trigger instanceof Spell.Vocal vocal) {
            if (vocal.phrase().isEmpty() || vocal.phrase().length() > MAX_PHRASE_LENGTH) {
                problem("phrase_length", MAX_PHRASE_LENGTH);
            }
            cost += CostTable.number(prices, "per_word", 0) * words(vocal.phrase());
        } else if (trigger instanceof Spell.Ritual ritual) {
            checkRitual(ritual);
            cost += CostTable.number(prices, "per_candle", 0) * ritual.candles().size()
                    + CostTable.number(prices, "per_effort", 0) * effort(ritual.strokes());
        }
        Double floor = CostTable.number(prices, "min");
        add(line("trigger_" + trigger.type()), floor != null ? Math.max(floor, cost) : cost);
    }

    private void checkRitual(Spell.Ritual ritual) {
        int points = 0;
        for (List<Spell.Point> stroke : ritual.strokes()) {
            points += stroke.size();
        }
        int candles = ritual.candles().size();
        boolean drawn = !ritual.strokes().isEmpty() && effort(ritual.strokes()) > 0;
        if (!drawn || ritual.strokes().size() > MAX_RITUAL_STROKES || points > MAX_RITUAL_POINTS
                || candles < MIN_RITUAL_CANDLES || candles > MAX_RITUAL_CANDLES) {
            problem("ritual_shape", MAX_RITUAL_STROKES, MIN_RITUAL_CANDLES, MAX_RITUAL_CANDLES);
        }
    }

    private void checkPools() {
        Map<SpellPool, Integer> pools = limits.pools();
        if (pools == null) {
            return;
        }
        poolUse.forEach((pool, used) -> {
            int available = pools.getOrDefault(pool, 0);
            if (used > available) {
                problem("pool_exceeded", Component.translatable("spellcraft.creraces.pool." + pool.key()),
                        used, available);
            }
        });
    }

    /** Length of all strokes relative to their bounding box's diagonal, so a straight line is 1. */
    static double effort(List<List<Spell.Point>> strokes) {
        double length = 0;
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (List<Spell.Point> points : strokes) {
            for (int i = 0; i < points.size(); i++) {
                Spell.Point point = points.get(i);
                if (i > 0) {
                    Spell.Point previous = points.get(i - 1);
                    length += Math.hypot(point.x() - previous.x(), point.y() - previous.y());
                }
                minX = Math.min(minX, point.x());
                minY = Math.min(minY, point.y());
                maxX = Math.max(maxX, point.x());
                maxY = Math.max(maxY, point.y());
            }
        }
        if (length <= 0) {
            return 0;
        }
        double diagonal = Math.hypot(maxX - minX, maxY - minY);
        return diagonal < EPSILON ? 0 : length / diagonal;
    }

    private static int words(String phrase) {
        return phrase.isBlank() ? 0 : phrase.strip().split("\\s+").length;
    }

    /** False if the id is unknown or blacklisted, which is added as a problem. */
    private boolean checkEntry(RegistryKind kind, @Nullable Identifier id) {
        if (id == null || !kind.exists(id)) {
            problem("unknown_id", String.valueOf(id));
            return false;
        }
        if (data.blacklist().denies(kind.section(), id)) {
            problem("blacklisted", entryName(kind, id));
            return false;
        }
        return true;
    }

    /** From the entry, otherwise the function, otherwise 0. */
    private static double stepCost(JsonObject entry, JsonObject function, String key) {
        Double cost = CostTable.number(entry, key);
        return cost != null ? cost : CostTable.number(function, key, 0);
    }

    /** Multiplied by {@code stacking} for each one before it, but not discounts. */
    private static double stacked(double cost, double stacking, int index) {
        return cost > 0 ? cost * Math.pow(stacking, index) : cost;
    }

    /** Uses the id if there is no name. */
    public static Component entryName(RegistryKind kind, Identifier id) {
        return switch (kind) {
            case EFFECTS -> {
                MobEffect effect = BuiltInRegistries.MOB_EFFECT.getValue(id);
                yield effect != null ? effect.getDisplayName() : Component.literal(id.toString());
            }
            case ENTITIES -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(EntityType::getDescription)
                    .orElse(Component.literal(id.toString()));
            case BLOCKS -> BuiltInRegistries.BLOCK.getOptional(id).map(Block::getName)
                    .orElse(Component.literal(id.toString()));
            case ITEMS -> BuiltInRegistries.ITEM.getOptional(id).map(Item::getDefaultInstance)
                    .map(ItemStack::getItemName)
                    .orElse(Component.literal(id.toString()));
            default -> Component.literal(id.toString());
        };
    }

    private void use(SpellPool pool, int points) {
        poolUse.merge(pool, points, Integer::sum);
    }

    private void add(Component label, double value) {
        lines.add(new Line(label, value));
        total += value;
    }

    private void problem(String key, Object... args) {
        problems.add(Component.translatable("spellcraft.creraces.problem." + key, args));
    }

    private static Component line(String key, Object... args) {
        return Component.translatable("spellcraft.creraces.line." + key, args);
    }
}
