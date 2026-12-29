package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.engine.IdRef;
import net.minecraft.resources.ResourceLocation;

/** Ids for traits with timers, cooldowns or flags. */
final class TraitIds {
    private TraitIds() {
    }

    /** Defaults to the creraces namespace. Without an "id" TraitRegistry adds one from the trait's position. */
    static ResourceLocation of(JsonObject json) {
        String id = json.get("id").getAsString();
        ResourceLocation location = IdRef.parse(id);
        if (location == null) {
            throw new IllegalArgumentException("trait id '" + id + "' is not a valid id");
        }
        return location;
    }
}
