package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.entity.LargeBlockEntity;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.LargeBuild;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Outlines the slot in a mini block, and the whole block for large ones. */
@Mixin(LevelRenderer.class)
public class SlotOutlineMixin {

    @WrapOperation(method = "renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape creraces$outlineLookedAt(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, Operation<VoxelShape> original) {
        if (state.is(ModBlocks.LARGE_BLOCK.get())
                && level.getBlockEntity(LargeBuild.cornerOf(pos)) instanceof LargeBlockEntity large) {
            VoxelShape whole = large.wholeShapeFrom(pos, false);
            if (!whole.isEmpty()) {
                return whole;
            }
        }
        if (state.is(ModBlocks.MINI_BLOCK.get()) && level.getBlockEntity(pos) instanceof MiniBlockEntity mini
                && Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos)) {
            Vec3i aimed = MiniBlockEntity.slotHit(hit);
            VoxelShape slot = mini.slotShape(aimed.getX(), aimed.getY(), aimed.getZ(), false, level);
            // A shape can reach into an empty slot, outline everything then
            if (!slot.isEmpty()) {
                return slot;
            }
        }
        return original.call(state, level, pos, context);
    }
}
