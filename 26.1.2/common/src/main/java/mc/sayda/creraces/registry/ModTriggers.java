package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.advancement.NamedTrigger;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;

/** Advancement triggers for races and datapacks. */
public final class ModTriggers {
    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(CreRaces.MODID, Registries.TRIGGER_TYPE);

    /** When a player gets a race, and on login. Condition: "race". */
    public static final NamedTrigger RACE_CHOSEN = new NamedTrigger("race");
    /** From creraces:trigger_advancement and ShoulderRiding. Condition: "event". */
    public static final NamedTrigger RACE_EVENT = new NamedTrigger("event");

    static {
        TRIGGERS.register("race_chosen", () -> RACE_CHOSEN);
        TRIGGERS.register("race_event", () -> RACE_EVENT);
    }

    private ModTriggers() {
    }

    public static void register() {
        TRIGGERS.register();
    }
}
