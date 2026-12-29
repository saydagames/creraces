package mc.sayda.creraces.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.jetbrains.annotations.Nullable;

/** CreRaces Classic's "Holy Water". Heals the living and withers the undead. */
public class EterveilBlock extends LiquidBlock {

    public EterveilBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    /** Can't be picked up with a bucket. */
    @Override
    public ItemStack pickupBlock(@Nullable LivingEntity user, LevelAccessor level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (level.isClientSide()) return;
        if (!(entity instanceof LivingEntity living) || entity.tickCount % 40 != 0) return;

        // Also true for undead races, see LivingEntityMixin
        if (living.isInvertedHealAndHarm()) {
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            living.hurtOrSimulate(level.damageSources().magic(), 4.0f);
        } else {
            living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, false, false, false));
        }
    }
}
