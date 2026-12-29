package mc.sayda.creraces.race;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/** Ratings from 0 to 3 for the race page's skill wheel. Only for display. */
public final class RaceRatings {
    public static final int MAX = 3;
    public static final RaceRatings NONE = new RaceRatings(new EnumMap<>(Category.class));

    /** Clockwise from the top. */
    public enum Category {
        DAMAGE, TOUGHNESS, CROWD_CONTROL, MOBILITY, UTILITY;

        /** For creraces:skill_wheel and the lang key. */
        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        private static Category byKey(String key) {
            for (Category category : values()) {
                if (category.key().equals(key)) {
                    return category;
                }
            }
            return null;
        }
    }

    /** Where a race starts and what it can grow into. */
    public record Rating(int base, int potential) {
        private static final Rating NONE = new Rating(0, 0);

        public boolean grows() {
            return potential > base;
        }
    }

    private final Map<Category, Rating> ratings;

    private RaceRatings(Map<Category, Rating> ratings) {
        this.ratings = ratings;
    }

    public Rating get(Category category) {
        return this.ratings.getOrDefault(category, Rating.NONE);
    }

    /** Without a skill wheel there is no Traits button. */
    public boolean isEmpty() {
        return this.ratings.isEmpty();
    }

    /**
     * Reads creraces:skill_wheel with damage, toughness, crowd_control, mobility and utility. Each
     * is a number, or {"base": 1, "potential": 3} if it can grow.
     */
    public static RaceRatings fromJson(ResourceLocation raceId, JsonObject json) {
        JsonObject wheel = GsonHelper.getAsJsonObject(json, "creraces:skill_wheel", null);
        if (wheel == null) {
            return NONE;
        }

        Map<Category, Rating> ratings = new EnumMap<>(Category.class);
        for (Map.Entry<String, JsonElement> entry : wheel.entrySet()) {
            Category category = Category.byKey(entry.getKey());
            if (category == null) {
                CreRaces.LOGGER.warn("Race {} rates {} on its skill wheel, which only has damage, toughness,"
                        + " crowd_control, mobility and utility; skipping it", raceId, entry.getKey());
                continue;
            }
            ratings.put(category, parseRating(raceId, category, entry.getValue()));
        }
        return ratings.isEmpty() ? NONE : new RaceRatings(ratings);
    }

    private static Rating parseRating(ResourceLocation raceId, Category category, JsonElement element) {
        int base;
        int potential;
        if (element.isJsonObject()) {
            JsonObject rating = element.getAsJsonObject();
            base = GsonHelper.getAsInt(rating, "base", 0);
            potential = GsonHelper.getAsInt(rating, "potential", base);
        } else {
            base = potential = GsonHelper.convertToInt(element, category.key());
        }

        int shownBase = Mth.clamp(base, 0, MAX);
        int shownPotential = Mth.clamp(potential, shownBase, MAX);
        if (shownBase != base || shownPotential != potential) {
            CreRaces.LOGGER.warn("Race {} rates {} {} up to {}, but ratings run 0 to {} and potential can't be"
                    + " below the base; showing {} up to {}", raceId, category.key(), base, potential, MAX,
                    shownBase, shownPotential);
        }
        return new Rating(shownBase, shownPotential);
    }
}
