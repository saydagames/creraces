package mc.sayda.creraces.registry;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.advancement.NamedTrigger;
import net.minecraft.advancements.CriteriaTriggers;

/** Advancement triggers for races and datapacks. */
public final class ModTriggers {
    /** When a player gets a race, and on login. Condition: "race". */
    public static final NamedTrigger RACE_CHOSEN = new NamedTrigger(CreRaces.id("race_chosen"), "race");
    /** From creraces:trigger_advancement and ShoulderRiding. Condition: "event". */
    public static final NamedTrigger RACE_EVENT = new NamedTrigger(CreRaces.id("race_event"), "event");

    private ModTriggers() {
    }

    public static void register() {
        CriteriaTriggers.register(RACE_CHOSEN);
        CriteriaTriggers.register(RACE_EVENT);
    }
}
