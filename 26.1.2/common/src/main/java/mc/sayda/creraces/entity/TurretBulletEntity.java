package mc.sayda.creraces.entity;

import mc.sayda.creraces.registry.ModEntities;
import mc.sayda.creraces.team.RaceTeamManager;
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

/** A turret's bullet. Flies straight for a short time, and goes through allies. */
public class TurretBulletEntity extends ThrowableItemProjectile {
    private static final int LIFETIME = 40;

    private float damage = 3.0f;

    public TurretBulletEntity(EntityType<? extends TurretBulletEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public TurretBulletEntity(Level level, LivingEntity turret, float damage) {
        super(ModEntities.TURRET_BULLET.get(), turret, level, new ItemStack(Items.IRON_NUGGET));
        setNoGravity(true);
        this.damage = damage;
    }

    @Override
    @Nonnull
    protected Item getDefaultItem() {
        return Items.IRON_NUGGET;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount > LIFETIME) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(@Nonnull Entity entity) {
        if (!super.canHitEntity(entity)) {
            return false;
        }
        return !(entity instanceof LivingEntity living
                && getOwner() instanceof LivingEntity turret && !RaceTeamManager.canHurt(living, turret));
    }

    @Override
    protected void onHitEntity(@Nonnull EntityHitResult result) {
        super.onHitEntity(result);
        Entity shooter = getOwner();
        result.getEntity().hurtOrSimulate(damageSources().thrown(this, shooter != null ? shooter : this), damage);
    }

    @Override
    protected void onHit(@Nonnull HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            discard();
        }
    }
}
