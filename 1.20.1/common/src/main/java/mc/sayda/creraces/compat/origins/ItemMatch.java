package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * An Origins item condition as a tree. Can become a list of items, a food rule, an armor rule or
 * CreRaces item conditions.
 */
final class ItemMatch {
    private enum Kind { ITEM, FOOD, MEAT, EMPTY, ARMOR_VALUE, SMELTABLE, FILTER, AND, OR, NOT, ANYTHING }

    /** A FILTER keeps its keys in {@code filter}. */
    private record Node(Kind kind, String item, String operator, double value, List<Node> children,
            @Nullable JsonObject filter) {
        static Node leaf(Kind kind) {
            return new Node(kind, "", "", 0, List.of(), null);
        }

        static Node item(String item) {
            return new Node(Kind.ITEM, item, "", 0, List.of(), null);
        }

        static Node of(Kind kind, List<Node> children) {
            return new Node(kind, "", "", 0, children, null);
        }

        static Node filter(Object... keysAndValues) {
            return new Node(Kind.FILTER, "", "", 0, List.of(), Json.obj(keysAndValues));
        }
    }

    /** An allow or block list of ids, #tags and keywords. */
    record FoodRule(boolean allowList, List<String> foods) {
    }

    /** Banned items, and the highest armor value per piece (-1 for no limit). */
    record ArmorRule(List<String> banned, double maxArmor) {
    }

    private final Node root;

    private ItemMatch(Node root) {
        this.root = root;
    }

    static ItemMatch of(@Nullable JsonElement condition, Context context) {
        if (condition == null || !condition.isJsonObject()) {
            return new ItemMatch(Node.leaf(Kind.ANYTHING));
        }
        return new ItemMatch(parse(condition.getAsJsonObject(), context));
    }

    private static Node parse(JsonObject json, Context context) {
        Node node = parseType(json, context);
        return Json.bool(json, "inverted", false) ? Node.of(Kind.NOT, List.of(node)) : node;
    }

    private static Node parseType(JsonObject json, Context context) {
        String type = Json.type(json);
        switch (type) {
            case "and", "all_of", "or", "any_of" -> {
                List<Node> children = new ArrayList<>();
                Json.objects(json.get("conditions")).forEach(part -> children.add(parse(part, context)));
                boolean all = type.equals("and") || type.equals("all_of");
                return Node.of(all ? Kind.AND : Kind.OR, children);
            }
            case "constant" -> {
                return Json.bool(json, "value", true) ? Node.leaf(Kind.ANYTHING)
                        : Node.of(Kind.NOT, List.of(Node.leaf(Kind.ANYTHING)));
            }
            case "ingredient" -> {
                List<Node> items = new ArrayList<>();
                for (String item : ingredient(json.get("ingredient"))) {
                    items.add(OriginsTags.isMeat(item) ? Node.leaf(Kind.MEAT) : Node.item(item));
                }
                if (items.isEmpty()) {
                    throw Unsupported.unknown("an ingredient condition without items");
                }
                return items.size() == 1 ? items.get(0) : Node.of(Kind.OR, items);
            }
            case "food" -> {
                return Node.leaf(Kind.FOOD);
            }
            case "meat" -> {
                return Node.leaf(Kind.MEAT);
            }
            case "empty" -> {
                return Node.leaf(Kind.EMPTY);
            }
            case "armor_value" -> {
                return new Node(Kind.ARMOR_VALUE, "", Json.string(json, "comparison", ">="),
                        Json.number(json, 0, "compare_to"), List.of(), null);
            }
            case "fireproof", "fire_resistant" -> {
                return Node.filter("fireproof", true);
            }
            case "fuel" -> {
                if (json.has("compare_to")) {
                    context.report.approximated("any fuel counts, however long it burns");
                }
                return Node.filter("fuel", true);
            }
            case "damageable" -> {
                return Node.filter("damageable", true);
            }
            case "equippable" -> {
                if (json.has("equipment_slot")) {
                    context.report.approximated("an item that can be worn anywhere counts");
                }
                return Node.filter("equippable", true);
            }
            case "amount" -> {
                return bounds(json, "min_count", null);
            }
            case "durability" -> {
                return bounds(json, "min_durability", "max_durability");
            }
            case "relative_durability" -> {
                return relativeDurability(json);
            }
            case "harvest_level" -> {
                return bounds(json, "min_harvest_level", "max_harvest_level");
            }
            case "nbt", "custom_data" -> {
                return Node.filter("nbt", Json.snbt(json.get("nbt")));
            }
            case "item_cooldown" -> {
                return Node.filter("on_cooldown", isAboveZero(json));
            }
            case "relative_item_cooldown" -> {
                // A fraction of the cooldown, only 0 and more than 0 can be checked
                double to = Json.number(json, 0, "compare_to");
                if (to != 0) {
                    throw Unsupported.feature("comparing how much of an item's cooldown is left with " + to);
                }
                return Node.filter("on_cooldown", isAboveZero(json));
            }
            case "enchantment" -> {
                return enchantment(json);
            }
            case "enchantable" -> {
                return Node.filter("enchantable", true);
            }
            case "smeltable" -> {
                return Node.leaf(Kind.SMELTABLE);
            }
            case "has_power" -> {
                ResourceLocation power = context.resolvePower(Json.string(json, "power", ""));
                return withPowerSlot(Node.filter("power", power.toString()), json);
            }
            case "power_count" -> {
                return withPowerSlot(bounds(json, "min_powers", "max_powers"), json);
            }
            // Can't be a list of items
            case "chance", "random_chance" ->
                    throw Unsupported.feature("the \"" + Json.fullType(json) + "\" item condition");
            default -> throw Unsupported.unknown("unknown item condition \"" + Json.fullType(json) + "\"");
        }
    }

    /** Only counts the item's powers for the condition's "slot". */
    private static Node withPowerSlot(Node node, JsonObject json) {
        if (json.has("slot")) {
            String slot = Json.string(json, "slot", "");
            node.filter().addProperty("power_slot", switch (slot) {
                case "any", "mainhand", "offhand", "head", "chest", "legs", "feet", "armor" -> slot;
                case "hand" -> "hands";
                default -> throw Unsupported.feature("item powers in the " + slot + " slot");
            });
        }
        return node;
    }

    /** Turns a comparison into an item filter's lowest and highest value. */
    private static Node bounds(JsonObject json, String minKey, @Nullable String maxKey) {
        int to = (int) Json.number(json, 0, "compare_to");
        String comparison = Json.string(json, "comparison", ">=");
        // Without a max key, "below n" becomes "not at least n"
        Node equal = maxKey != null ? Node.filter(minKey, to, maxKey, to)
                : Node.of(Kind.AND, List.of(Node.filter(minKey, to), not(Node.filter(minKey, to + 1))));
        return switch (comparison) {
            case ">=" -> Node.filter(minKey, to);
            case ">" -> Node.filter(minKey, to + 1);
            case "<=" -> maxKey != null ? Node.filter(maxKey, to) : not(Node.filter(minKey, to + 1));
            case "<" -> maxKey != null ? Node.filter(maxKey, to - 1) : not(Node.filter(minKey, to));
            case "==" -> equal;
            case "!=" -> not(equal);
            default -> throw Unsupported.unknown("unknown comparison \"" + comparison + "\"");
        };
    }

    private static Node not(Node node) {
        return Node.of(Kind.NOT, List.of(node));
    }

    /** The remaining durability from 0 to 1. */
    private static Node relativeDurability(JsonObject json) {
        double to = Json.number(json, 0, "compare_to");
        return switch (Json.string(json, "comparison", ">=")) {
            case ">", ">=" -> Node.filter("min_relative_durability", to);
            case "<", "<=" -> Node.filter("max_relative_durability", to);
            case "==" -> Node.filter("min_relative_durability", to, "max_relative_durability", to);
            case "!=" -> not(Node.filter("min_relative_durability", to, "max_relative_durability", to));
            default -> throw Unsupported.unknown("unknown comparison \"" + Json.string(json, "comparison", "") + "\"");
        };
    }

    /** Whether the comparison means "more than 0". */
    private static boolean isAboveZero(JsonObject json) {
        String comparison = Json.string(json, "comparison", ">");
        double to = Json.number(json, 0, "compare_to");
        if ((comparison.equals(">") && to == 0) || (comparison.equals(">=") && to == 1)) {
            return true;
        }
        if (((comparison.equals("==") || comparison.equals("<=")) && to == 0) || (comparison.equals("<") && to == 1)) {
            return false;
        }
        if (comparison.equals("!=") && to == 0) {
            return true;
        }
        throw Unsupported.feature("comparing an item's cooldown with \"" + comparison + " " + to + "\"");
    }

    /** Any enchantment if none is named. */
    private static Node enchantment(JsonObject json) {
        String enchantment = Json.string(json, "enchantment", "");
        if (enchantment.isEmpty()) {
            return Node.filter("enchanted", isAboveZero(json));
        }
        String comparison = Json.string(json, "comparison", ">");
        int to = (int) Json.number(json, 0, "compare_to");
        String id = Json.id(enchantment);
        Node equal = Node.of(Kind.AND, List.of(levelAtLeast(id, to), not(levelAtLeast(id, to + 1))));
        return switch (comparison) {
            case ">=" -> levelAtLeast(id, to);
            case ">" -> levelAtLeast(id, to + 1);
            case "<=" -> not(levelAtLeast(id, to + 1));
            case "<" -> not(levelAtLeast(id, to));
            case "==" -> equal;
            case "!=" -> not(equal);
            default -> throw Unsupported.unknown("unknown comparison \"" + comparison + "\"");
        };
    }

    /** Every item has an enchantment at level 0 or lower. */
    private static Node levelAtLeast(String enchantment, int level) {
        return level <= 0 ? Node.leaf(Kind.ANYTHING) : Node.filter("enchantment", enchantment, "min_level", level);
    }

    /** An id or #tag, an object with "item" or "tag", or a list of these. */
    private static List<String> ingredient(@Nullable JsonElement ingredient) {
        List<String> items = new ArrayList<>();
        if (ingredient == null) {
            return items;
        }
        if (ingredient.isJsonArray()) {
            ingredient.getAsJsonArray().forEach(entry -> items.addAll(ingredient(entry)));
        } else if (ingredient.isJsonPrimitive()) {
            items.add(Json.id(ingredient.getAsString()));
        } else if (ingredient.isJsonObject()) {
            JsonObject json = ingredient.getAsJsonObject();
            if (json.has("item")) {
                items.add(Json.id(json.get("item").getAsString()));
            } else if (json.has("tag")) {
                items.add("#" + Json.id(json.get("tag").getAsString()));
            }
        }
        return items;
    }

    boolean matchesAnything() {
        return root.kind == Kind.ANYTHING || (root.kind == Kind.NOT && root.children.get(0).kind == Kind.EMPTY);
    }

    boolean isEmptyCheck() {
        return root.kind == Kind.EMPTY;
    }

    /** Whether it only checks for food. */
    boolean isAnyFood() {
        return root.kind == Kind.FOOD;
    }

    /**
     * Builds the condition, with {@code leaf} turning item filter keys into a condition for the
     * right stack. Without keys any item passes. Doesn't support smelting.
     */
    JsonObject condition(Function<JsonObject, JsonObject> leaf) {
        return condition(leaf, null);
    }

    /** Like {@link #condition(Function)}, with a condition for smelting, or null without one. */
    JsonObject condition(Function<JsonObject, JsonObject> leaf, @Nullable JsonObject smeltable) {
        return condition(root, leaf, smeltable);
    }

    private static JsonObject condition(Node node, Function<JsonObject, JsonObject> leaf,
            @Nullable JsonObject smeltable) {
        return switch (node.kind) {
            case ANYTHING -> ConditionTranslator.always();
            case EMPTY -> ConditionTranslator.not(leaf.apply(new JsonObject()));
            case FOOD -> leaf.apply(Json.obj("food", true));
            case FILTER -> leaf.apply(node.filter.deepCopy());
            case ITEM, MEAT -> {
                List<JsonObject> any = new ArrayList<>();
                for (String item : OriginsTags.items(node.kind == Kind.MEAT ? "#origins:meat" : node.item)) {
                    any.add(leaf.apply(Json.obj("item", item)));
                }
                yield ConditionTranslator.or(any);
            }
            case SMELTABLE -> {
                if (smeltable == null) {
                    throw Unsupported.feature("checking whether an item can be smelted here");
                }
                yield smeltable.deepCopy();
            }
            case AND, OR -> {
                List<JsonObject> parts = new ArrayList<>();
                node.children.forEach(child -> parts.add(condition(child, leaf, smeltable)));
                if (parts.isEmpty()) {
                    yield node.kind == Kind.AND ? ConditionTranslator.always() : ConditionTranslator.never();
                }
                yield node.kind == Kind.AND ? ConditionTranslator.and(parts) : ConditionTranslator.or(parts);
            }
            case NOT -> ConditionTranslator.not(condition(node.children.get(0), leaf, smeltable));
            case ARMOR_VALUE -> throw Unsupported.feature("an armor value check outside armor rules");
        };
    }

    /** The filter keys if this is a single check, otherwise null. */
    @Nullable
    JsonObject singleFilter() {
        return switch (root.kind) {
            case FOOD -> Json.obj("food", true);
            case FILTER -> root.filter.deepCopy();
            case ITEM -> {
                List<String> items = OriginsTags.items(root.item);
                yield items.size() == 1 ? Json.obj("item", items.get(0)) : null;
            }
            case ANYTHING -> new JsonObject();
            default -> null;
        };
    }

    /** The item ids and #tags, if it is only a list of items. */
    List<String> items() {
        List<String> items = new ArrayList<>();
        collectItems(root, items);
        return items;
    }

    private static void collectItems(Node node, List<String> out) {
        switch (node.kind) {
            case ITEM -> out.addAll(OriginsTags.items(node.item));
            case MEAT -> out.addAll(OriginsTags.items("#origins:meat"));
            case OR -> node.children.forEach(child -> collectItems(child, out));
            default -> throw Unsupported.feature("an item condition that isn't a plain list of items");
        }
    }

    /** Whether it belongs in the race's food lists. */
    boolean isAboutFood() {
        return mentions(root, Set.of(Kind.FOOD, Kind.MEAT));
    }

    private static boolean mentions(Node node, Set<Kind> kinds) {
        return kinds.contains(node.kind) || node.children.stream().anyMatch(child -> mentions(child, kinds));
    }

    /**
     * The rule for foods a race can't eat. "Food that is none of these" becomes an allow list, "any
     * of these" a block list.
     */
    FoodRule foodRule() {
        List<Node> parts = root.kind == Kind.AND ? root.children : List.of(root);
        List<String> allowed = new ArrayList<>();
        List<String> blocked = new ArrayList<>();
        for (Node part : parts) {
            if (part.kind == Kind.FOOD) {
                continue;
            }
            if (part.kind == Kind.NOT) {
                foods(part.children.get(0), allowed);
            } else {
                foods(part, blocked);
            }
        }
        if (!allowed.isEmpty() && blocked.isEmpty()) {
            return new FoodRule(true, allowed);
        }
        if (allowed.isEmpty() && !blocked.isEmpty()) {
            return new FoodRule(false, blocked);
        }
        throw Unsupported.feature(allowed.isEmpty() ? "banning every food" : "a food rule that both allows and bans");
    }

    private static void foods(Node node, List<String> out) {
        switch (node.kind) {
            case ITEM -> out.addAll(OriginsTags.items(node.item));
            case MEAT -> out.addAll(OriginsTags.MEAT_FOODS);
            case OR -> node.children.forEach(child -> foods(child, out));
            default -> throw Unsupported.feature("a food rule that isn't a list of foods");
        }
    }

    /** The rule for armor a race can't wear. */
    ArmorRule armorRule() {
        List<String> banned = new ArrayList<>();
        double[] maxArmor = { -1 };
        armor(root, banned, maxArmor);
        return new ArmorRule(banned, maxArmor[0]);
    }

    private static void armor(Node node, List<String> banned, double[] maxArmor) {
        switch (node.kind) {
            case ITEM -> banned.addAll(OriginsTags.items(node.item));
            case OR -> node.children.forEach(child -> armor(child, banned, maxArmor));
            case ARMOR_VALUE -> {
                // "armor value > n" is banned, so n is the limit. The lowest one counts
                double cap = switch (node.operator) {
                    case ">" -> node.value;
                    case ">=" -> node.value - 1;
                    default -> throw Unsupported.feature("an armor value rule other than \">\" or \">=\"");
                };
                maxArmor[0] = maxArmor[0] < 0 ? cap : Math.min(maxArmor[0], cap);
            }
            case ANYTHING -> throw Unsupported.feature("banning every armor piece");
            default -> throw Unsupported.feature("an armor rule that isn't a list of items or an armor value");
        }
    }
}
