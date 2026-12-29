package mc.sayda.creraces.worldgen;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * Biomes of the fairy realm, one season for each quarter. Uses {@link FairyRealmTerrain}, to match
 * the terrain.
 *
 *   Island      fairy_tree
 *   North-east  spring_forest (cherry grove)
 *   South-east  summer_forest (forest)
 *   North-west  winter_forest (snowy taiga)
 *   South-west  autumn_forest (oaks in autumn colours)
 *
 * Water is river, or frozen_river on the winter side.
 */
public class FairyRealmBiomeSource extends BiomeSource {

    private final Holder<Biome> center;
    private final Holder<Biome> spring;
    private final Holder<Biome> summer;
    private final Holder<Biome> winter;
    private final Holder<Biome> autumn;
    private final Holder<Biome> river;
    private final Holder<Biome> frozenRiver;

    public static final MapCodec<FairyRealmBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Biome.CODEC.fieldOf("center").forGetter(b -> b.center),
                    Biome.CODEC.fieldOf("spring").forGetter(b -> b.spring),
                    Biome.CODEC.fieldOf("summer").forGetter(b -> b.summer),
                    Biome.CODEC.fieldOf("winter").forGetter(b -> b.winter),
                    Biome.CODEC.fieldOf("autumn").forGetter(b -> b.autumn),
                    Biome.CODEC.fieldOf("river").forGetter(b -> b.river),
                    Biome.CODEC.fieldOf("frozen_river").forGetter(b -> b.frozenRiver)
            ).apply(instance, FairyRealmBiomeSource::new)
    );

    public FairyRealmBiomeSource(Holder<Biome> center, Holder<Biome> spring, Holder<Biome> summer,
            Holder<Biome> winter, Holder<Biome> autumn, Holder<Biome> river, Holder<Biome> frozenRiver) {
        this.center = center;
        this.spring = spring;
        this.summer = summer;
        this.winter = winter;
        this.autumn = autumn;
        this.river = river;
        this.frozenRiver = frozenRiver;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(center, spring, summer, winter, autumn, river, frozenRiver);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        // The middle of the 4 block wide cell
        int bx = (x << 2) + 2;
        int bz = (z << 2) + 2;

        if (FairyRealmTerrain.isIsland(bx, bz)) {
            return center;
        }

        FairyRealmTerrain.Season season = FairyRealmTerrain.seasonAt(bx, bz);
        if (FairyRealmTerrain.isWater(bx, bz)) {
            return season == FairyRealmTerrain.Season.WINTER ? frozenRiver : river;
        }
        return switch (season) {
            case SPRING -> spring;
            case SUMMER -> summer;
            case WINTER -> winter;
            case AUTUMN -> autumn;
        };
    }
}
