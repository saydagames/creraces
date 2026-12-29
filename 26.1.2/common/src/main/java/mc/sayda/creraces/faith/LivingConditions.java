package mc.sayda.creraces.faith;

import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.SharedConstants;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

/**
 * How well a believer lives, from 0 to 1. Goes by a villager's memories of its bed, job, sleep and
 * work, and is halved when crowded.
 */
@SuppressWarnings("null")
public final class LivingConditions {
    private static final double HOME = 0.3;
    private static final double JOB = 0.2;
    private static final double SLEPT = 0.25;
    private static final double WORKED = 0.25;
    private static final long RECENT_TICKS = 2L * SharedConstants.TICKS_PER_GAME_DAY;
    private static final double CROWDING_RADIUS = 2.0;

    private LivingConditions() {
    }

    public static double score(LivingEntity believer) {
        double score = fromMemories(believer);
        return isCrowded(believer) ? score * 0.5 : score;
    }

    private static double fromMemories(LivingEntity believer) {
        Brain<?> brain = believer.getBrain();
        // Modded villagers might not have these memories
        if (!brain.checkMemory(MemoryModuleType.HOME, MemoryStatus.REGISTERED)) {
            return CreRacesConfig.FAITH_DEFAULT_CONDITIONS.get();
        }

        long now = believer.level().getGameTime();
        double score = 0;
        if (brain.hasMemoryValue(MemoryModuleType.HOME)) {
            score += HOME;
        }
        if (brain.hasMemoryValue(MemoryModuleType.JOB_SITE)) {
            score += JOB;
        }
        if (isRecent(brain, MemoryModuleType.LAST_SLEPT, now)) {
            score += SLEPT;
        }
        if (isRecent(brain, MemoryModuleType.LAST_WORKED_AT_POI, now)) {
            score += WORKED;
        }
        return score;
    }

    private static boolean isRecent(Brain<?> brain, MemoryModuleType<Long> memory, long now) {
        if (!brain.hasMemoryValue(memory)) {
            return false;
        }
        return brain.getMemory(memory).map(time -> now - time <= RECENT_TICKS).orElse(false);
    }

    /** Too many other believers within 2 blocks. */
    private static boolean isCrowded(LivingEntity believer) {
        int neighbours = believer.level().getEntitiesOfClass(LivingEntity.class,
                believer.getBoundingBox().inflate(CROWDING_RADIUS),
                other -> other != believer && other.is(Believers.TAG)).size();
        return neighbours > CreRacesConfig.FAITH_CROWDING_LIMIT.get();
    }
}
