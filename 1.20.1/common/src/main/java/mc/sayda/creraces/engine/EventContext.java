package mc.sayda.creraces.engine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * The event that triggered the running actions, such as the damage for on_hurt or the item for
 * on_item_pickup. Set by traits and read by event: values and event conditions. Delayed actions
 * keep a copy.
 */
public record EventContext(float damage, @Nullable DamageSource damageSource, ItemStack item,
        @Nullable ResourceLocation ability, float fallDistance) {

    public static final EventContext NONE = new EventContext(0, null, ItemStack.EMPTY, null, 0);

    private static final ThreadLocal<EventContext> CURRENT = ThreadLocal.withInitial(() -> NONE);

    public static EventContext current() {
        return CURRENT.get();
    }

    public static EventContext ofDamage(DamageSource source, float amount) {
        return new EventContext(amount, source, ItemStack.EMPTY, null, 0);
    }

    public static EventContext ofItem(ItemStack stack) {
        return new EventContext(0, null, stack, null, 0);
    }

    public static EventContext ofAbility(ResourceLocation ability) {
        return new EventContext(0, null, ItemStack.EMPTY, ability, 0);
    }

    public static EventContext ofFall(float distance) {
        return new EventContext(0, null, ItemStack.EMPTY, null, distance);
    }

    /** Runs {@code body} with this event, then restores the previous one. */
    public <T> T call(Supplier<T> body) {
        EventContext previous = CURRENT.get();
        CURRENT.set(this);
        try {
            return body.get();
        } finally {
            CURRENT.set(previous);
        }
    }

    public void run(Runnable body) {
        call(() -> {
            body.run();
            return null;
        });
    }
}
