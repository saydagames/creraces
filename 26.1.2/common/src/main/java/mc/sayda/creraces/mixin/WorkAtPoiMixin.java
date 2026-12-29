package mc.sayda.creraces.mixin;

import com.google.common.collect.ImmutableMap;
import net.minecraft.world.entity.ai.behavior.WorkAtPoi;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;

/**
 * Villagers only have the memories their behaviours ask for. Adds the one for when they last
 * worked, for LivingConditions.
 */
@Mixin(WorkAtPoi.class)
public abstract class WorkAtPoiMixin {

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/behavior/Behavior;<init>(Ljava/util/Map;)V"))
    private static Map<MemoryModuleType<?>, MemoryStatus> creraces$rememberWork(
            Map<MemoryModuleType<?>, MemoryStatus> entryCondition) {
        return ImmutableMap.<MemoryModuleType<?>, MemoryStatus>builder()
                .putAll(entryCondition)
                .put(MemoryModuleType.LAST_WORKED_AT_POI, MemoryStatus.REGISTERED)
                .build();
    }
}
