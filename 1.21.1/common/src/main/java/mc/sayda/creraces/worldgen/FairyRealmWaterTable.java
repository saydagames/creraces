package mc.sayda.creraces.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function creraces:fairy_realm_water_table, changes the density that aquifers use to fill
 * rivers and the lake.
 */
public record FairyRealmWaterTable(DensityFunction argument) implements DensityFunction {

    public static final MapCodec<FairyRealmWaterTable> DATA_CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").forGetter(FairyRealmWaterTable::argument)
            ).apply(instance, FairyRealmWaterTable::new));
    private static final KeyDispatchDataCodec<FairyRealmWaterTable> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

    @Override
    public double compute(FunctionContext context) {
        double density = argument.compute(context);
        return FairyRealmTerrain.waterTable(density, context.blockX(), context.blockY(), context.blockZ());
    }

    @Override
    public void fillArray(double[] values, ContextProvider contexts) {
        argument.fillArray(values, contexts);
        for (int i = 0; i < values.length; i++) {
            FunctionContext context = contexts.forIndex(i);
            values[i] = FairyRealmTerrain.waterTable(values[i], context.blockX(), context.blockY(), context.blockZ());
        }
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new FairyRealmWaterTable(argument.mapAll(visitor)));
    }

    // Can lower the density to -1
    @Override
    public double minValue() {
        return Math.min(argument.minValue(), -1);
    }

    @Override
    public double maxValue() {
        return argument.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
