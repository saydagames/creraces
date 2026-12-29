package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import mc.sayda.creraces.race.LargeMining;
import mc.sayda.creraces.race.MiningRules;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Per-player rules for blocks: creraces:mining, Large Mine and creraces:unselectable_blocks. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateRulesMixin {
    @Unique
    private static final ThreadLocal<BlockPos> creraces$minedBefore = new ThreadLocal<>();

    @Inject(method = "getDestroyProgress", at = @At("HEAD"))
    private void creraces$startMining(Player player, BlockGetter level, BlockPos pos,
            CallbackInfoReturnable<Float> cir) {
        creraces$minedBefore.set(MiningRules.begin(pos));
    }

    @ModifyReturnValue(method = "getDestroyProgress", at = @At("RETURN"))
    private float creraces$miningSpeed(float progress, Player player, BlockGetter level, BlockPos pos) {
        MiningRules.end(creraces$minedBefore.get());
        return LargeMining.slowest(player, level, pos, MiningRules.speed(player, pos, progress));
    }

    // The crosshair uses the outline, so make it empty
    @ModifyReturnValue(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at = @At("RETURN"))
    private VoxelShape creraces$unselectable(VoxelShape shape, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        if (shape.isEmpty() || !(context instanceof EntityCollisionContext entityContext)
                || !(entityContext.getEntity() instanceof Player player)) {
            return shape;
        }
        BlockState state = (BlockState) (Object) this;
        for (String block : RacePassives.of(player).unselectableBlocks()) {
            if (BlockDefinitionMatcher.matches(state, block)) {
                return Shapes.empty();
            }
        }
        return shape;
    }
}
