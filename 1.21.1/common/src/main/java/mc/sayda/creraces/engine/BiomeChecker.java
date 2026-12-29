package mc.sayda.creraces.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;

import java.util.List;

public final class BiomeChecker {

    private BiomeChecker() {}

    /**
     * Whether the biome matches any of the entries:
     * <ul>
     * <li>"namespace:biome"</li>
     * <li>"#namespace:tag"</li>
     * <li>"temp>=X", "temp<=X", "temp>X", "temp<X" or "temp==X" for the base temperature</li>
     * </ul>
     */
    public static boolean matches(Holder<Biome> holder, List<String> entries) {
        for (String entry : entries) {
            if (matchesEntry(holder, entry)) return true;
        }
        return false;
    }

    /** Samples the chunk every 4 blocks and returns whether at least {@code threshold} of the samples match. */
    @SuppressWarnings("null")
    public static boolean matchesChunk(LevelReader level, ChunkPos cp, int sampleY,
            List<String> entries, float threshold) {
        if (entries.isEmpty()) return true;
        int matched = 0;
        for (int sx = 2; sx < 16; sx += 4) {
            for (int sz = 2; sz < 16; sz += 4) {
                Holder<Biome> h = level.getBiome(new BlockPos(cp.x * 16 + sx, sampleY, cp.z * 16 + sz));
                if (matches(h, entries)) matched++;
            }
        }
        return matched / 16.0f >= threshold;
    }

    @SuppressWarnings("null")
    private static boolean matchesEntry(Holder<Biome> holder, String entry) {
        if (entry.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(entry.substring(1));
            return tagId != null && holder.is(TagKey.create(Registries.BIOME, tagId));
        }
        if (entry.startsWith("temp")) {
            float temp = holder.value().getBaseTemperature();
            try {
                if (entry.startsWith("temp>=")) return temp >= Float.parseFloat(entry.substring(6));
                if (entry.startsWith("temp<=")) return temp <= Float.parseFloat(entry.substring(6));
                if (entry.startsWith("temp>")) return temp > Float.parseFloat(entry.substring(5));
                if (entry.startsWith("temp<")) return temp < Float.parseFloat(entry.substring(5));
                if (entry.startsWith("temp==")) return temp == Float.parseFloat(entry.substring(6));
            } catch (NumberFormatException ignored) {
                // Not logged, this runs for every sample
            }
            return false;
        }
        return holder.unwrapKey().map(k -> k.location().toString().equals(entry)).orElse(false);
    }
}
