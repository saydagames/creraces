package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Lets trees and other features grow in slots. Mods that hook into feature placement can crash on
 * virtual positions, for example Streams Reflowing, which reads the terrain noise there. In that
 * case the feature is placed without any hooks from then on, or not at all if that fails too.
 */
@Mixin(ConfiguredFeature.class)
public abstract class SlotViewFeatureMixin {
    // Features that failed because of a hook. Weak, for closed worlds
    @Unique
    private static final Set<ConfiguredFeature<?, ?>> creraces$placedDirectly =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    // Features that also failed without the hooks
    @Unique
    private static final Set<ConfiguredFeature<?, ?>> creraces$failedInSlots =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    @WrapMethod(method = "place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z")
    private boolean creraces$growSafelyInSlots(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
            BlockPos origin, Operation<Boolean> original) {
        if (!SlotView.isVirtual(origin)) {
            return original.call(level, generator, random, origin);
        }
        ConfiguredFeature<?, ?> self = (ConfiguredFeature<?, ?>) (Object) this;
        if (creraces$failedInSlots.contains(self)) {
            return false;
        }
        if (!creraces$placedDirectly.contains(self)) {
            try {
                return original.call(level, generator, random, origin);
            } catch (RuntimeException e) {
                creraces$placedDirectly.add(self);
                CreRaces.LOGGER.warn("Placing a feature in a mini or large build failed at its virtual position;"
                        + " it is placed there past other mods' placement hooks until the server restarts", e);
            }
        }
        try {
            return creraces$placeDirectly(self, level, generator, random, origin);
        } catch (RuntimeException e) {
            creraces$failedInSlots.add(self);
            CreRaces.LOGGER.warn("A feature grown in a mini or large build failed at its virtual position; it"
                    + " won't grow in them until the server restarts", e);
            return false;
        }
    }

    /** Same as ConfiguredFeature.place, but without other mods' hooks. */
    @Unique
    private static <C extends FeatureConfiguration, F extends Feature<C>> boolean creraces$placeDirectly(
            ConfiguredFeature<C, F> feature, WorldGenLevel level, ChunkGenerator generator, RandomSource random,
            BlockPos origin) {
        return feature.feature().place(feature.config(), level, generator, random, origin);
    }
}
