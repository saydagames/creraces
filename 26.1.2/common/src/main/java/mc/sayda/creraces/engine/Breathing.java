package mc.sayda.creraces.engine;

import mc.sayda.creraces.item.TubItem;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.IntUnaryOperator;

/**
 * Breathing for races that don't breathe like humans, set by the can_breathe passives. These rules
 * replace vanilla's: LivingEntityMixin ignores vanilla's air changes for the player during baseTick
 * and applies them afterwards. Runs on both sides for the air bar.
 */
public final class Breathing {
    /** The entity whose vanilla air changes are ignored, per thread. */
    private static final ThreadLocal<LivingEntity> TAKEN_OVER = new ThreadLocal<>();

    private enum Medium { AIR, WATER, LAVA }

    private Breathing() {
    }

    /** Called when baseTick starts. */
    public static void beginBaseTick(LivingEntity entity) {
        TAKEN_OVER.set(entity.isAlive() && passives(entity) != null ? entity : null);
    }

    /** Whether a setAirSupply call should be ignored. */
    public static boolean ignoresVanillaAir(Entity entity) {
        return TAKEN_OVER.get() == entity;
    }

    /** Called when baseTick ends, with vanilla's own drain (Respiration) and refill. */
    public static void endBaseTick(LivingEntity entity, IntUnaryOperator drain, IntUnaryOperator refill) {
        if (TAKEN_OVER.get() != entity) {
            return;
        }
        TAKEN_OVER.remove();
        Race.Passives passives = passives(entity);
        if (passives != null && entity instanceof Player player && player.isAlive()) {
            tick(player, passives, drain, refill);
        }
    }

    private static void tick(Player player, Race.Passives passives, IntUnaryOperator drain, IntUnaryOperator refill) {
        Medium medium = medium(player);
        int air = player.getAirSupply();
        if (canBreathe(player, passives, medium)) {
            if (air < player.getMaxAirSupply()) {
                player.setAirSupply(refill.applyAsInt(air));
            }
            return;
        }

        // Air drains at the race's own rate, liquids as fast as water does
        int interval = medium == Medium.AIR ? Math.max(1, passives.landSuffocationInterval()) : 1;
        if (player.tickCount % interval == 0) {
            air = drain.applyAsInt(air);
            player.setAirSupply(air);
        }
        if (air <= -20) {
            player.setAirSupply(0);
            if (medium == Medium.WATER) {
                spawnDrowningBubbles(player);
            }
            if (!player.level().isClientSide()) {
                player.hurtOrSimulate(player.damageSources().drown(), 2.0F);
            }
        }
    }

    private static boolean canBreathe(Player player, Race.Passives passives, Medium medium) {
        if (player.getAbilities().invulnerable) {
            return true;
        }
        boolean waterBreathing = MobEffectUtil.hasWaterBreathing(player);
        return switch (medium) {
            // Asks the player too, since undead don't drown
            case WATER -> player.canBreatheUnderwater() || waterBreathing;
            // Lava doesn't drown anyone in vanilla
            case LAVA -> passives.canBreatheInLava() || passives.canBreatheOnLand();
            // Water Breathing and Fire Resistance also help on land, as does standing in the liquid
            // or in rain, or wearing a water tub. The eyes can only be in water here inside a bubble column
            case AIR -> passives.canBreatheOnLand()
                    || passives.canBreatheUnderwater() && (waterBreathing || player.isEyeInFluid(FluidTags.WATER))
                    || passives.canBreatheInWater() && (player.isInWaterOrRain()
                            || touches(player, FluidTags.WATER) || TubItem.keepsWet(player))
                    || passives.canBreatheInLava()
                            && (touches(player, FluidTags.LAVA) || player.hasEffect(MobEffects.FIRE_RESISTANCE));
        };
    }

    /**
     * Whether the turtle helmet should act as if the player is underwater. It tops up Water
     * Breathing out of water, so for races that only breathe water this is reversed.
     */
    public static boolean turtleHelmetSeesWater(Player player, boolean eyesInWater) {
        Race.Passives passives = passives(player);
        boolean breathesOnlyWater = passives != null && passives.canBreatheUnderwater() && !passives.canBreatheOnLand();
        return breathesOnlyWater ? !eyesInWater : eyesInWater;
    }

    /** What the player's eyes are in. Bubble columns count as air, as in vanilla. */
    private static Medium medium(Player player) {
        if (player.isEyeInFluid(FluidTags.LAVA)) {
            return Medium.LAVA;
        }
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        if (player.isEyeInFluid(FluidTags.WATER) && !player.level().getBlockState(eyes).is(Blocks.BUBBLE_COLUMN)) {
            return Medium.WATER;
        }
        return Medium.AIR;
    }

    /**
     * Whether the player's feet or waist are in the fluid. Not isInWater/isInLava, which are always
     * false for races that ignore the fluid.
     */
    private static boolean touches(Player player, TagKey<Fluid> fluid) {
        BlockPos waist = BlockPos.containing(player.getX(), player.getY() + player.getBbHeight() / 2, player.getZ());
        return player.level().getFluidState(player.blockPosition()).is(fluid)
                || player.level().getFluidState(waist).is(fluid);
    }

    /** Like in vanilla when drowning. */
    private static void spawnDrowningBubbles(Player player) {
        RandomSource random = player.getRandom();
        Vec3 motion = player.getDeltaMovement();
        for (int i = 0; i < 8; i++) {
            player.level().addParticle(ParticleTypes.BUBBLE,
                    player.getX() + random.nextDouble() - random.nextDouble(),
                    player.getY() + random.nextDouble() - random.nextDouble(),
                    player.getZ() + random.nextDouble() - random.nextDouble(),
                    motion.x, motion.y, motion.z);
        }
    }

    /** Null for players that breathe like humans. */
    @Nullable
    private static Race.Passives passives(LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return null;
        }
        Race.Passives passives = RacePassives.of(player);
        return passives.hasCustomBreathing() ? passives : null;
    }
}
