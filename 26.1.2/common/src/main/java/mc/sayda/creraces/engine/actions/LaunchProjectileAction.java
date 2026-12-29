package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.CastSource;
import mc.sayda.creraces.engine.ProjectileHooks;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.entity.FeatherProjectile;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Shoots a projectile where the caster looks. Takes any projectile's id, or an item's id to throw
 * it like a feather. "on_hit" runs with the entity it hurts as the target, "on_hit_block" with the
 * block it hits.
 */
public class LaunchProjectileAction implements ActionRegistry.RaceAction {
    private final String projectileType;
    private final ScalingValue damage;
    private final ScalingValue speed;
    private final ScalingValue inaccuracy;
    private final List<ActionRegistry.RaceAction> onHit;
    private final List<ActionRegistry.RaceAction> onHitBlock;

    public LaunchProjectileAction(String projectileType, ScalingValue damage, ScalingValue speed,
            ScalingValue inaccuracy, List<ActionRegistry.RaceAction> onHit,
            List<ActionRegistry.RaceAction> onHitBlock) {
        this.projectileType = projectileType;
        this.damage = damage;
        this.speed = speed;
        this.inaccuracy = inaccuracy;
        this.onHit = onHit;
        this.onHitBlock = onHitBlock;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Level level = player.level();
        if (level.isClientSide()) {
            return true;
        }

        float dmg = (float) damage.evaluate(player, target, slot, interactPos);
        float spd = (float) speed.evaluate(player, target, slot, interactPos);
        float spread = (float) inaccuracy.evaluate(player, target, slot, interactPos);
        String type = projectileType.contains(":") ? projectileType : "minecraft:" + projectileType;

        switch (type) {
            case "minecraft:arrow" -> {
                Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), ItemStack.EMPTY);
                arrow.setBaseDamage(dmg);
                shoot(player, arrow, spd, spread, slot);
            }
            case "minecraft:spectral_arrow" -> {
                SpectralArrow arrow = new SpectralArrow(level, player, new ItemStack(Items.SPECTRAL_ARROW),
                        ItemStack.EMPTY);
                arrow.setBaseDamage(dmg);
                shoot(player, arrow, spd, spread, slot);
            }
            case "minecraft:snowball" -> shoot(player, new Snowball(level, player, new ItemStack(Items.SNOWBALL)),
                    spd, spread, slot);
            case "minecraft:egg" -> shoot(player, new ThrownEgg(level, player, new ItemStack(Items.EGG)),
                    spd, spread, slot);
            case "minecraft:ender_pearl" -> shoot(player,
                    new ThrownEnderpearl(level, player, new ItemStack(Items.ENDER_PEARL)), spd, spread, slot);
            case "minecraft:fireball" -> {
                // Vanilla normalizes this vector for fireballs, so "speed" has no effect. Damage is the explosion power
                Vec3 power = CastSource.self(player).getLookAngle().scale(spd);
                LargeFireball fireball = new LargeFireball(level, player, power, (int) dmg);
                placeAtSource(player, fireball);
                ProjectileHooks.attach(fireball, onHit, onHitBlock, slot);
                level.addFreshEntity(fireball);
            }
            case "minecraft:small_fireball" -> {
                Vec3 power = CastSource.self(player).getLookAngle().scale(spd);
                SmallFireball fireball = new SmallFireball(level, player, power);
                placeAtSource(player, fireball);
                ProjectileHooks.attach(fireball, onHit, onHitBlock, slot);
                level.addFreshEntity(fireball);
            }
            default -> {
                Identifier id = Identifier.tryParse(type);
                if (id == null) {
                    return false;
                }
                launchById(player, id, dmg, spd, spread, slot);
            }
        }
        return true;
    }

    private void launchById(Player player, Identifier id, float dmg, float spd, float spread,
            @Nullable AbilitySlot slot) {
        Level level = player.level();
        Optional<EntityType<?>> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (entityType.isPresent()) {
            Entity entity = entityType.get().create(level, EntitySpawnReason.TRIGGERED);
            if (entity instanceof Projectile projectile) {
                projectile.setPos(player.getX(), player.getEyeY(), player.getZ());
                if (projectile instanceof AbstractArrow arrow) {
                    arrow.setBaseDamage(dmg);
                }
                shoot(player, projectile, spd, spread, slot);
            }
            return;
        }
        // Not an entity, so throw it as an item
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item != null) {
            FeatherProjectile feather = new FeatherProjectile(level, player);
            feather.setDamage(dmg);
            feather.setItem(new ItemStack(item));
            shoot(player, feather, spd, spread, slot);
        }
    }

    /** At the eyes of the caster or the clone. */
    private static void placeAtSource(Player player, Projectile projectile) {
        LivingEntity source = CastSource.self(player);
        projectile.setPos(source.getX(), source.getEyeY() - 0.1, source.getZ());
    }

    private void shoot(Player player, Projectile projectile, float speed, float inaccuracy,
            @Nullable AbilitySlot slot) {
        // Clones only aim, the player still owns the projectile
        LivingEntity source = CastSource.self(player);
        if (source != player) {
            placeAtSource(player, projectile);
        }
        projectile.shootFromRotation(source, source.getXRot(), source.getYRot(), 0.0F, speed, inaccuracy);
        ProjectileHooks.attach(projectile, onHit, onHitBlock, slot);
        player.level().addFreshEntity(projectile);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("launch_projectile"),
                json -> new LaunchProjectileAction(
                        GsonHelper.getAsString(json, "projectile", "minecraft:arrow"),
                        ScalingValue.fromJson(json, "damage", 1.0),
                        ScalingValue.fromJson(json, "speed", 1.0),
                        ScalingValue.fromJson(json, "inaccuracy", 1.0),
                        ActionRegistry.listFromJson(json, "on_hit"),
                        ActionRegistry.listFromJson(json, "on_hit_block")));
    }
}
