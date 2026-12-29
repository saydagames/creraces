package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;

/** What differs between Minecraft versions. */
final class VersionBits {
    static final String JUMP_ATTRIBUTE = "minecraft:generic.jump_strength";
    static final String BREAK_SPEED_ATTRIBUTE = "minecraft:player.block_break_speed";

    /** Origins for 1.21 moves block_collision's box by whole blocks, older versions by its size. */
    static final boolean BLOCK_COLLISION_IN_BLOCKS = true;
    /** A modifier in older versions, an amount in 1.21. */
    static final boolean FEED_SATURATION_IS_MODIFIER = false;
    /** Older versions default to a right click. */
    static final boolean ITEM_ON_ITEM_ANY_CLICK_BY_DEFAULT = true;
    /** "tag" with NBT in older versions. */
    static final String STACK_DATA = "components";
    /** An index in older versions, a name from /item in 1.21. */
    static final boolean STARTING_SLOT_IS_INVENTORY_INDEX = false;
    /** Where files can put powers on items. */
    static final List<String> ITEM_DATA_FOLDERS = List.of("loot_table", "item_modifier", "recipe", "function");

    private VersionBits() {
    }

    /** Adds an Origins stack's data to creraces:give_item. */
    static void giveItemData(JsonObject give, JsonElement data) {
        if (data.isJsonObject()) {
            give.add("components", data);
        }
    }

    /** An Origins particle with options, in vanilla's format. Null if vanilla can't read it. */
    @Nullable
    static JsonObject particle(String id, JsonObject particle) {
        JsonObject full = particle.deepCopy();
        full.addProperty("type", id);
        return ParticleTypes.CODEC.parse(JsonOps.INSTANCE, full).result().isPresent() ? full : null;
    }

    /** A potion's effects in Origins' format, null if it's unknown. */
    @Nullable
    static List<JsonObject> potionEffects(String potionId) {
        ResourceLocation id = ResourceLocation.tryParse(potionId);
        if (id == null || !BuiltInRegistries.POTION.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.POTION.get(id).getEffects().stream()
                .map(effect -> effect(effect.getEffect().unwrapKey().map(key -> key.location().toString()).orElse(""),
                        effect.getDuration(), effect.getAmplifier()))
                .toList();
    }

    private static JsonObject effect(String effect, int duration, int amplifier) {
        JsonObject json = new JsonObject();
        json.addProperty("effect", effect);
        json.addProperty("duration", duration);
        json.addProperty("amplifier", amplifier);
        return json;
    }
}
