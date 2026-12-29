package mc.sayda.creraces.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For moving slots on the client. The server doesn't use their positions. */
@Mixin(Slot.class)
public interface SlotAccessor {
    @Accessor("x")
    @Mutable
    void creraces$setX(int x);

    @Accessor("y")
    @Mutable
    void creraces$setY(int y);
}
