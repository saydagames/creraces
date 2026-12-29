package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import mc.sayda.creraces.race.BlockPhasing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Removes collision for creraces:phasing. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStatePhasingMixin {

    @ModifyReturnValue(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"))
    private VoxelShape creraces$phaseThrough(VoxelShape shape, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        if (shape.isEmpty() || !(context instanceof EntityCollisionContext entityContext)
                || !(entityContext.getEntity() instanceof Player player)) {
            return shape;
        }
        return BlockPhasing.passesThrough(player, (BlockState) (Object) this, pos, shape) ? Shapes.empty() : shape;
    }

    // No slowdown or damage from inside them either
    @WrapWithCondition(method = "entityInside", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;entityInside(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/InsideBlockEffectApplier;Z)V"))
    private boolean creraces$skipPhasedBlock(Block block, BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        return !(entity instanceof Player player) || !BlockPhasing.phases(player, state);
    }
}
