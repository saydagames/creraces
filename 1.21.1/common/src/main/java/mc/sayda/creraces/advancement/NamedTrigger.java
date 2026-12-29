package mc.sayda.creraces.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * An advancement trigger that fires with a name, such as a race or a race event. A criterion
 * without a name matches any.
 */
public class NamedTrigger extends SimpleCriterionTrigger<NamedTrigger.Instance> {
    private final Codec<Instance> codec;

    /** {@code field} is the condition's key in advancement JSON, like "race" or "event". */
    public NamedTrigger(String field) {
        codec = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.STRING.optionalFieldOf(field).forGetter(Instance::name)).apply(instance, Instance::new));
    }

    @Override
    public Codec<Instance> codec() {
        return codec;
    }

    public void trigger(ServerPlayer player, String name) {
        trigger(player, instance -> instance.name().map(name::equals).orElse(true));
    }

    public record Instance(Optional<ContextAwarePredicate> player, Optional<String> name)
            implements SimpleCriterionTrigger.SimpleInstance {
    }
}
