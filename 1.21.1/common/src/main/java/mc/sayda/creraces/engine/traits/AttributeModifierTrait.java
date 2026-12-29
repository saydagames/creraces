package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import javax.annotation.Nullable;

/**
 * An attribute modifier of a race, updated every second. "operation" is one of vanilla's, or set,
 * at_least or at_most for the attribute's final value. The trait's "id" identifies the modifier.
 */
public class AttributeModifierTrait implements TraitRegistry.RaceTrait {
    private final ResourceLocation attributeId;
    private final ScalingValue value;
    private final AttributeModifier.Operation operation;
    private final Bound bound;
    @Nullable
    private final Condition condition;
    private String traitId = "";

    AttributeModifierTrait(JsonObject json) {
        String attribute = GsonHelper.getAsString(json, "attribute");
        this.attributeId = ResourceLocation.tryParse(attribute);
        if (attributeId == null) {
            throw new IllegalArgumentException("malformed attribute id '" + attribute + "'");
        }
        this.value = ScalingValue.fromJson(json, "value", 0.0);
        String operationName = GsonHelper.getAsString(json, "operation", "add_value");
        this.bound = Bound.byName(operationName);
        this.operation = bound != Bound.NONE ? AttributeModifier.Operation.ADD_VALUE : parseOperation(operationName);
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    /** Uses the names from 1.21 on all versions. */
    public static AttributeModifier.Operation parseOperation(String name) {
        return switch (name) {
            case "add_value" -> AttributeModifier.Operation.ADD_VALUE;
            case "add_multiplied_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
            case "add_multiplied_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            default -> throw new IllegalArgumentException(
                    "unknown operation '" + name + "' (add_value, add_multiplied_base, add_multiplied_total)");
        };
    }

    /** Resolved later, since Apothic Attributes can replace it. Null if it doesn't exist. */
    @Nullable
    public Holder<Attribute> getAttribute() {
        return ModAttributes.getAttribute(attributeId);
    }

    public ScalingValue getValue() {
        return value;
    }

    public AttributeModifier.Operation getOperation() {
        return operation;
    }

    public Bound getBound() {
        return bound;
    }

    /** Operations on the final value, NONE for vanilla's. */
    public enum Bound {
        NONE, SET, AT_LEAST, AT_MOST;

        static Bound byName(String operation) {
            return switch (operation) {
                case "set" -> SET;
                case "at_least" -> AT_LEAST;
                case "at_most" -> AT_MOST;
                default -> NONE;
            };
        }

        public double apply(double value, double to) {
            return switch (this) {
                case NONE -> value;
                case SET -> to;
                case AT_LEAST -> Math.max(value, to);
                case AT_MOST -> Math.min(value, to);
            };
        }
    }

    @Nullable
    public Condition getCondition() {
        return condition;
    }

    @Override
    public void setTraitId(String id) {
        this.traitId = id;
    }

    @Override
    public String getTraitId() {
        return traitId;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("attribute_modifier"), AttributeModifierTrait::new);
    }
}
