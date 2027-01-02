package mc.sayda.creraces.faith;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;

import javax.annotation.Nullable;

import java.util.UUID;

/** Mobs that believe in a player. Any type in #creraces:believers can, saved in their persistent data. */
@SuppressWarnings("null")
public final class Believers {
    public static final TagKey<EntityType<?>> TAG = TagKey.create(Registries.ENTITY_TYPE, CreRaces.id("believers"));
    public static final String BELIEVER_OF = "creraces:believer_of";
    public static final String PRAYED_DAY = "creraces:prayed_day";
    // The owner's believer generation when it came to believe
    private static final String GENERATION = "creraces:believer_generation";

    private Believers() {
    }

    /** Living adults with a type in the tag. */
    public static boolean isEligible(LivingEntity mob) {
        return mob.is(TAG) && mob.isAlive() && !mob.isBaby();
    }

    /** Null if the mob isn't a believer, or its owner has let their believers go since. */
    @Nullable
    public static UUID ownerOf(Entity mob) {
        CompoundTag data = data(mob);
        UUID owner = DataUtils.loadUUID(data, BELIEVER_OF);
        if (owner != null && mob.level() instanceof ServerLevel level
                && data.getIntOr(GENERATION, 0) != FaithLedger.get(level.getServer()).believerGeneration(owner)) {
            data.remove(BELIEVER_OF);
            data.remove(GENERATION);
            return null;
        }
        return owner;
    }

    public static void convert(LivingEntity mob, UUID owner) {
        believe(mob, owner);
        if (mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + 1, mob.getZ(),
                    15, 0.4, 0.5, 0.4, 0.05);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.VILLAGER_CELEBRATE,
                    SoundSource.NEUTRAL, 1.0f, 1.0f);
        }
    }

    /** From villager gossip, 0 for other mobs. */
    public static int opinionOf(Entity mob, UUID player) {
        return mob instanceof Villager villager ? villager.getGossips().getReputation(player, type -> true) : 0;
    }

    /** Multiplier for prayers, from the believer's opinion of its owner. */
    public static double devotion(Entity mob, UUID owner) {
        double range = CreRacesConfig.FAITH_OPINION_RANGE.get();
        return Mth.clamp(1 + opinionOf(mob, owner) * CreRacesConfig.FAITH_OPINION_FACTOR.get(), 1 - range, 1 + range);
    }

    /** Too much to believe in them. */
    public static boolean dislikes(Entity mob, UUID player) {
        return opinionOf(mob, player) <= CreRacesConfig.FAITH_RENOUNCE_OPINION.get();
    }

    /** Removes the faith if the believer dislikes its owner, and tells them. Returns true if it did. */
    public static boolean renounceIfSoured(LivingEntity mob) {
        UUID owner = ownerOf(mob);
        if (owner == null || !dislikes(mob, owner) || !(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        data(mob).remove(BELIEVER_OF);
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(), mob.getY() + 1.8, mob.getZ(),
                5, 0.3, 0.2, 0.3, 0.0);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL,
                1.0f, 1.0f);
        ServerPlayer ownerPlayer = level.getServer().getPlayerList().getPlayer(owner);
        if (ownerPlayer != null) {
            ownerPlayer.sendOverlayMessage(Component.translatable("msg.creraces.faith.renounced")
                    .withStyle(ChatFormatting.RED));
        }
        return true;
    }

    public static boolean hasPrayedOn(Entity mob, long day) {
        CompoundTag data = data(mob);
        return data.contains(PRAYED_DAY) && data.getLongOr(PRAYED_DAY, 0L) >= day;
    }

    public static void markPrayed(Entity mob, long day) {
        data(mob).putLong(PRAYED_DAY, day);
    }

    /** With one believing parent there is a chance to get their faith, with two it's always one of theirs. */
    public static void inherit(Entity child, Entity parent, Entity partner, RandomSource random) {
        UUID fromParent = ownerOf(parent);
        UUID fromPartner = ownerOf(partner);
        UUID inherited;
        if (fromParent != null && fromPartner != null) {
            inherited = random.nextBoolean() ? fromParent : fromPartner;
        } else if (fromParent == null && fromPartner == null) {
            return;
        } else if (random.nextDouble() < CreRacesConfig.FAITH_INHERIT_CHANCE.get()) {
            inherited = fromParent != null ? fromParent : fromPartner;
        } else {
            return;
        }
        believe(child, inherited);
    }

    /** For mobs that turn into others, like zombie villagers. */
    public static void copyMarks(Entity from, Entity to) {
        CompoundTag source = data(from);
        CompoundTag target = data(to);
        source.read(BELIEVER_OF, UUIDUtil.CODEC).ifPresent(owner -> target.store(BELIEVER_OF, UUIDUtil.CODEC, owner));
        if (source.contains(GENERATION)) {
            target.putInt(GENERATION, source.getIntOr(GENERATION, 0));
        }
        if (source.contains(PRAYED_DAY)) {
            target.putLong(PRAYED_DAY, source.getLongOr(PRAYED_DAY, 0L));
        }
    }

    private static void believe(Entity mob, UUID owner) {
        CompoundTag data = data(mob);
        data.store(BELIEVER_OF, UUIDUtil.CODEC, owner);
        if (mob.level() instanceof ServerLevel level) {
            data.putInt(GENERATION, FaithLedger.get(level.getServer()).believerGeneration(owner));
        }
    }

    private static CompoundTag data(Entity entity) {
        return ((IPersistentDataAccessor) entity).creraces$getPersistentData();
    }
}
