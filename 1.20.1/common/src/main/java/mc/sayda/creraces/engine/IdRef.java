package mc.sayda.creraces.engine;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * An id of a state, cooldown or ability in JSON. "self" is the ability being cast: from the slot,
 * from use_ability, or the active one. Defaults to the creraces namespace.
 */
public final class IdRef {
    private static final ThreadLocal<ResourceLocation> USED = new ThreadLocal<>();

    private IdRef() {
    }

    /** The running ability that has no slot, if any. */
    @Nullable
    public static ResourceLocation used() {
        return USED.get();
    }

    /** Runs {@code body} as part of this ability, then restores the previous one. */
    public static <T> T whileUsing(@Nullable ResourceLocation ability, Supplier<T> body) {
        ResourceLocation previous = USED.get();
        USED.set(ability);
        try {
            return body.get();
        } finally {
            if (previous == null) {
                USED.remove();
            } else {
                USED.set(previous);
            }
        }
    }

    @Nullable
    public static ResourceLocation resolve(String text, Player caster, @Nullable AbilitySlot slot) {
        if (!text.equals("self")) {
            return parse(text);
        }
        IPlayerVariables vars = DataUtils.getVariables(caster).orElse(null);
        if (vars == null) {
            return null;
        }
        if (slot != null) {
            return vars.getAbilityInSlot(slot);
        }
        if (USED.get() != null) {
            return USED.get();
        }
        return vars.isAbilityActive() ? vars.getActiveAbility() : null;
    }

    /** Null if invalid. Doesn't resolve "self". */
    @Nullable
    public static ResourceLocation parse(String text) {
        return ResourceLocation.tryParse(text.contains(":") ? text : CreRaces.MODID + ":" + text);
    }
}
