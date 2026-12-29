package mc.sayda.creraces.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function creraces:fairy_realm_offset, changes the overworld's terrain offset to form the
 * island, lake and rivers.
 */
public record FairyRealmOffset(DensityFunction argument) implements DensityFunction {

    public static final MapCodec<FairyRealmOffset> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").forGetter(FairyRealmOffset::argument)
    ).apply(instance, FairyRealmOffset::new));
    private static final KeyDispatchDataCodec<FairyRealmOffset> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

    @Override
    public double compute(FunctionContext context) {
        return FairyRealmTerrain.shapeOffset(argument.compute(context), context.blockX(), context.blockZ());
    }

    @Override
    public void fillArray(double[] values, ContextProvider contexts) {
        argument.fillArray(values, contexts);
        for (int i = 0; i < values.length; i++) {
            FunctionContext context = contexts.forIndex(i);
            values[i] = FairyRealmTerrain.shapeOffset(values[i], context.blockX(), context.blockZ());
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new FairyRealmOffset(argument.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return Math.min(argument.minValue(), FairyRealmTerrain.offsetFor(FairyRealmTerrain.LOWEST_SHAPED_GROUND));
    }

    @Override
    public double maxValue() {
        return Math.max(argument.maxValue(), FairyRealmTerrain.offsetFor(FairyRealmTerrain.HIGHEST_SHAPED_GROUND));
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
