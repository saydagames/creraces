package mc.sayda.creraces.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function creraces:fairy_realm_ground, for the final density. Flattens the ground around
 * the trees and keeps the noise from filling up rivers and the lake.
 */
public record FairyRealmGround(DensityFunction argument) implements DensityFunction {

    public static final MapCodec<FairyRealmGround> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").forGetter(FairyRealmGround::argument)
    ).apply(instance, FairyRealmGround::new));
    private static final KeyDispatchDataCodec<FairyRealmGround> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

    @Override
    public double compute(FunctionContext context) {
        double density = argument.compute(context);
        return FairyRealmTerrain.ground(density, context.blockX(), context.blockY(), context.blockZ());
    }

    @Override
    public void fillArray(double[] values, ContextProvider contexts) {
        argument.fillArray(values, contexts);
        for (int i = 0; i < values.length; i++) {
            FunctionContext context = contexts.forIndex(i);
            values[i] = FairyRealmTerrain.ground(values[i], context.blockX(), context.blockY(), context.blockZ());
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new FairyRealmGround(argument.mapAll(visitor)));
    }

    // Can blend to any density between -1 and 1
    @Override
    public double minValue() {
        return Math.min(argument.minValue(), -1);
    }

    @Override
    public double maxValue() {
        return Math.max(argument.maxValue(), 1);
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
