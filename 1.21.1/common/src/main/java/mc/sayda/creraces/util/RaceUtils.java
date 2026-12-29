package mc.sayda.creraces.util;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.effect.SizeShiftEffect;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.FoodMultiplierTrait;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RaceUtils {
    private static final ResourceLocation KITSUNE = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "kitsune");

    /** Food categories for allowed and blocked food, with their common and Farmer's Delight tags. */
    private static final Map<String, List<String>> FOOD_KEYWORD_TAGS = Map.of(
            "vegetable", List.of("#forge:vegetables", "#farmersdelight:vegetables", "#forge:salad_ingredients",
                    "#c:foods/vegetable"),
            "fruit", List.of("#forge:fruits", "#farmersdelight:fruits", "#forge:berries", "#c:foods/fruit",
                    "#c:foods/berry"),
            "grain", List.of("#forge:grain", "#forge:grains", "#farmersdelight:grains", "#forge:bread",
                    "#forge:pasta", "#c:foods/bread", "#c:foods/pasta"),
            "sweet", List.of("#forge:sweets", "#forge:desserts", "#farmersdelight:desserts", "#c:foods/candy",
                    "#c:foods/cookie", "#c:foods/chocolate"),
            "dairy", List.of("#forge:dairy", "#forge:milk", "#farmersdelight:milk", "#c:foods/milk",
                    "#c:foods/cheese"),
            "seafood", List.of("#minecraft:fishes", "#forge:raw_fishes", "#forge:cooked_fishes",
                    "#farmersdelight:fish", "#c:foods/raw_fish", "#c:foods/cooked_fish"),
            "fishes", List.of("#minecraft:fishes", "#forge:raw_fishes", "#forge:cooked_fishes",
                    "#farmersdelight:fish", "#c:foods/raw_fish", "#c:foods/cooked_fish"));

    /** Null if the player has no data yet. */
    @Nullable
    public static ResourceLocation raceOf(Player player) {
        return DataUtils.getVariables(player).map(IPlayerVariables::getRace).orElse(null);
    }

    /** Kitsune and their sub-races can use torii gates and waypoints. */
    public static boolean isKitsune(Player player) {
        return isRaceOrDescendant(raceOf(player), KITSUNE);
    }

    /** From the race (creraces:is_spirit) or the player's is_spirit flag. Not whether they are in the spirit realm. */
    public static boolean isSpirit(Player player) {
        return DataUtils.getVariables(player).map(RaceUtils::isSpirit).orElse(false);
    }

    public static boolean isSpirit(IPlayerVariables vars) {
        if (vars.isSpirit()) return true;
        Race race = RaceRegistry.get(vars.getRace());
        return race != null && race.isSpirit();
    }

    // Relative to humans. Mini is 1:4, Large 2:1
    private static final float MINI_SIZE = 0.25F;
    private static final float LARGE_SIZE = 2.0F;

    /** Ids for all races with a flag, e.g. "creraces:spirit" in an ability's race list. */
    public static final ResourceLocation CATEGORY_SPIRIT = CreRaces.id("spirit");
    public static final ResourceLocation CATEGORY_MINI = CreRaces.id("mini");
    public static final ResourceLocation CATEGORY_LARGE = CreRaces.id("large");
    public static final ResourceLocation CATEGORY_AQUATIC = CreRaces.id("aquatic");
    public static final ResourceLocation CATEGORY_UNDEAD = CreRaces.id("undead");
    public static final ResourceLocation CATEGORY_ARTHROPOD = CreRaces.id("arthropod");

    /** True for the race itself, its sub-races, or a category it's in (see CATEGORY_SPIRIT). */
    public static boolean matchesRace(@Nullable ResourceLocation raceId, ResourceLocation wanted) {
        if (isRaceOrDescendant(raceId, wanted)) return true;
        Race race = raceId != null ? RaceRegistry.get(raceId) : null;
        if (race == null) return false;
        if (wanted.equals(CATEGORY_SPIRIT)) return race.isSpirit();
        if (wanted.equals(CATEGORY_MINI)) return race.isMini();
        if (wanted.equals(CATEGORY_LARGE)) return race.isLarge();
        if (wanted.equals(CATEGORY_AQUATIC)) return race.isAquatic();
        if (wanted.equals(CATEGORY_UNDEAD)) return race.isUndead();
        if (wanted.equals(CATEGORY_ARTHROPOD)) return race.isArthropod();
        return false;
    }

    /** Same as for races, but mini and large also check the player (see isMini and isLarge). */
    public static boolean matchesRace(Player player, ResourceLocation wanted) {
        if (wanted.equals(CATEGORY_MINI)) {
            return isMini(player);
        }
        if (wanted.equals(CATEGORY_LARGE)) {
            return isLarge(player);
        }
        return DataUtils.getVariables(player).map(vars -> matchesRace(vars.getRace(), wanted)).orElse(false);
    }

    /** Mini (a quarter of a human's size) by race, creraces:passives, flag or potion. */
    public static boolean isMini(Player player) {
        return RacePassives.of(player).isMini()
                || DataUtils.getVariables(player).map(IPlayerVariables::isMini).orElse(false)
                || SizeShiftEffect.shiftedTo(player, MINI_SIZE);
    }

    /** Large (twice a human's size) by race, creraces:passives, flag or potion. */
    public static boolean isLarge(Player player) {
        return RacePassives.of(player).isLarge()
                || DataUtils.getVariables(player).map(IPlayerVariables::isLarge).orElse(false)
                || SizeShiftEffect.shiftedTo(player, LARGE_SIZE);
    }

    /** Whether it's {@code ancestorId} or one of its sub-races. */
    public static boolean isRaceOrDescendant(@Nullable ResourceLocation raceId, ResourceLocation ancestorId) {
        if (raceId == null) return false;
        if (raceId.equals(ancestorId)) return true;
        Race race = RaceRegistry.get(raceId);
        if (race == null) return false;
        for (ResourceLocation parentId : race.parentRaces()) {
            if (isRaceOrDescendant(parentId, ancestorId)) return true;
        }
        return false;
    }

    /** All matching food_multiplier traits multiplied. Conditions see {@code eaten} as the event's item. */
    public static double getFoodMultiplier(Player player, ItemStack eaten) {
        int foodPoints = foodPoints(eaten);
        return EventContext.ofItem(eaten).call(() -> {
            double multiplier = 1.0;
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
                if (trait instanceof FoodMultiplierTrait foodTrait && foodTrait.applies(player)) {
                    multiplier *= foodTrait.factor(player, foodPoints);
                }
            }
            return multiplier;
        });
    }

    private static int foodPoints(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null ? food.nutrition() : 0;
    }

    /**
     * Whether the player's race blocks the effect, with creraces:negate_effects or
     * creraces:allowed_effects. Both can have ids with or without a namespace.
     */
    @SuppressWarnings("null")
    public static boolean isImmuneToEffect(LivingEntity entity, ResourceLocation effectId) {
        if (!(entity instanceof Player player))
            return false;

        String idStr = effectId.toString();
        String path = effectId.getPath();
        Race.Passives passives = RacePassives.of(player);
        if (!passives.allowedEffects().isEmpty() && passives.allowedEffects().stream()
                .noneMatch(allowed -> allowed.equalsIgnoreCase(idStr) || allowed.equalsIgnoreCase(path))) {
            return true;
        }
        for (String blocked : passives.immuneToPotionEffects()) {
            if (blocked.equalsIgnoreCase(idStr) || blocked.equalsIgnoreCase(path)
                    || blocked.equalsIgnoreCase("creraces:" + path)) {
                return true;
            }
        }
        return false;
    }

    /** Checks the race's allowed and blocked food. */
    @SuppressWarnings("null")
    public static boolean isFoodBlocked(Player player, ItemStack stack) {
        if (stack.isEmpty() || stack.get(DataComponents.FOOD) == null)
            return false;

        Race.Passives passives = RacePassives.of(player);
        List<String> allowed = passives.allowedFoodTypes();
        // Only allowed food can be eaten
        if (!allowed.isEmpty() && allowed.stream().noneMatch(filter -> stackMatchesFilter(stack, filter))) {
            return true;
        }
        return passives.blockedFoodTypes().stream().anyMatch(filter -> stackMatchesFilter(stack, filter));
    }

    @SuppressWarnings("null")
    private static boolean stackMatchesFilter(ItemStack stack, String filter) {
        // Keywords first, they can also start with # or creraces:
        if (stackMatchesNativeKeyword(stack, filter)) return true;

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (filter.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(filter.substring(1));
            if (tagId != null) {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
                return stack.is(tag);
            }
        } else if (filter.contains(":")) {
            return filter.equals(itemId.toString());
        } else {
            return filter.equals(itemId.getPath());
        }
        return false;
    }

    private static boolean stackMatchesNativeKeyword(ItemStack stack, String keyword) {
        String stripped = keyword.startsWith("#") ? keyword.substring(1) : keyword;
        if (stripped.startsWith("creraces:")) stripped = stripped.substring(9);

        if (stripped.equalsIgnoreCase("meat")) {
            // FoodProperties has no flag for meat
            return stack.is(ItemTags.MEAT);
        }

        // Tags are never keywords, so this only goes one level deep
        for (String tagFilter : FOOD_KEYWORD_TAGS.getOrDefault(stripped.toLowerCase(Locale.ROOT), List.of())) {
            if (stackMatchesFilter(stack, tagFilter)) return true;
        }
        return false;
    }
}
