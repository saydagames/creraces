package mc.sayda.creraces.mixin;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** For reading an item's cooldown in creraces:item_cooldown, see CooldownInstanceAccessor. */
@Mixin(ItemCooldowns.class)
public interface ItemCooldownsAccessor {
    @Accessor("cooldowns")
    Map<Identifier, Object> creraces$getCooldowns();

    @Accessor("tickCount")
    int creraces$getTickCount();
}
