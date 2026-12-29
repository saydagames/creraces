package mc.sayda.creraces.fabric.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Uses getType() for the check in BlockEntity's constructor. BellBlockEntity always sets its own
 * type, so ToriiBellBlockEntity would crash, since it isn't on a vanilla bell.
 * <p>Not in common, because NeoForge already does this itself and the redirect would fail.
 */
@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin {
    @Redirect(method = "isValidBlockState", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;type:Lnet/minecraft/world/level/block/entity/BlockEntityType;"))
    private BlockEntityType<?> creraces$useReportedType(BlockEntity instance) {
        return instance.getType();
    }
}
