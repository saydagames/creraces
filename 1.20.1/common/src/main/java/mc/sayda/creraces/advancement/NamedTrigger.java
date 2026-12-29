package mc.sayda.creraces.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import org.jetbrains.annotations.Nullable;

/**
 * An advancement trigger that fires with a name, such as a race or a race event. A criterion
 * without a name matches any.
 */
public class NamedTrigger extends SimpleCriterionTrigger<NamedTrigger.Instance> {
    private final ResourceLocation id;
    private final String field;

    /** {@code field} is the condition's key in advancement JSON, like "race" or "event". */
    public NamedTrigger(ResourceLocation id, String field) {
        this.id = id;
        this.field = field;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        return new Instance(id, player, field, json.has(field) ? GsonHelper.getAsString(json, field) : null);
    }

    public void trigger(ServerPlayer player, String name) {
        trigger(player, instance -> instance.name == null || instance.name.equals(name));
    }

    public static class Instance extends AbstractCriterionTriggerInstance {
        private final String field;
        @Nullable
        private final String name;

        Instance(ResourceLocation id, ContextAwarePredicate player, String field, @Nullable String name) {
            super(id, player);
            this.field = field;
            this.name = name;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            if (name != null) {
                json.addProperty(field, name);
            }
            return json;
        }
    }
}
