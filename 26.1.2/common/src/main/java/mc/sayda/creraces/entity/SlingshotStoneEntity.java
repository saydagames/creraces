package mc.sayda.creraces.entity;

import mc.sayda.creraces.registry.ModEntities;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nonnull;

/** A stone button from a slingshot, with little damage and some knockback. */
public class SlingshotStoneEntity extends ThrowableItemProjectile {
    private static final float DAMAGE = 1.0f;

    public SlingshotStoneEntity(EntityType<? extends SlingshotStoneEntity> type, Level level) {
        super(type, level);
    }

    public SlingshotStoneEntity(Level level, LivingEntity shooter) {
        super(ModEntities.SLINGSHOT_STONE.get(), shooter, level, new ItemStack(Items.STONE_BUTTON));
    }

    @Override
    @Nonnull
    protected Item getDefaultItem() {
        return Items.STONE_BUTTON;
    }

    @Override
    protected void onHitEntity(@Nonnull EntityHitResult result) {
        super.onHitEntity(result);
        Entity shooter = getOwner();
        result.getEntity().hurtOrSimulate(damageSources().thrown(this, shooter), DAMAGE);
    }

    @Override
    protected void onHit(@Nonnull HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            playSound(SoundEvents.STONE_HIT, 0.6f, 1.4f);
            discard();
        }
    }
}
