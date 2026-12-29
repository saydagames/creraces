package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;

/** What differs between Minecraft versions. */
final class VersionBits {
    /** Replaces 1.21's generic.jump_strength. */
    static final String JUMP_ATTRIBUTE = "creraces:jump_strength";
    /** Replaces 1.21's player.block_break_speed. */
    static final String BREAK_SPEED_ATTRIBUTE = "creraces:block_break_speed";

    /** Origins for 1.20 moves block_collision's box by its size, 1.21 by whole blocks. */
    static final boolean BLOCK_COLLISION_IN_BLOCKS = false;
    /** A modifier in 1.20, an amount in 1.21. */
    static final boolean FEED_SATURATION_IS_MODIFIER = true;
    /** Defaults to a right click in 1.20, to any click in 1.21. */
    static final boolean ITEM_ON_ITEM_ANY_CLICK_BY_DEFAULT = false;
    /** "components" in 1.21. */
    static final String STACK_DATA = "tag";
    /** An index in 1.20, a name from /item in 1.21. */
    static final boolean STARTING_SLOT_IS_INVENTORY_INDEX = true;
    /** Where files can put powers on items. */
    static final List<String> ITEM_DATA_FOLDERS = List.of("loot_tables", "item_modifiers", "recipes", "functions");

    private VersionBits() {
    }

    /** Adds an Origins stack's data to creraces:give_item. */
    static void giveItemData(JsonObject give, JsonElement data) {
        give.addProperty("nbt", Json.snbt(data));
    }

    /**
     * An Origins particle with options, in vanilla's format. The options are /particle's "params"
     * text in 1.20. Null if they can't be read.
     */
    @Nullable
    static JsonObject particle(String id, JsonObject particle) {
        if (!particle.has("params")) {
            JsonObject full = particle.deepCopy();
            full.addProperty("type", id);
            return ParticleTypes.CODEC.parse(JsonOps.INSTANCE, full).result().isPresent() ? full : null;
        }
        ResourceLocation typeId = ResourceLocation.tryParse(id);
        ParticleType<?> type = typeId != null ? BuiltInRegistries.PARTICLE_TYPE.get(typeId) : null;
        if (type == null) {
            return null;
        }
        try {
            ParticleOptions options = fromCommand(type, " " + Json.string(particle, "params", ""));
            return ParticleTypes.CODEC.encodeStart(JsonOps.INSTANCE, options).result()
                    .filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject).orElse(null);
        } catch (CommandSyntaxException e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static <T extends ParticleOptions> T fromCommand(ParticleType<T> type, String params)
            throws CommandSyntaxException {
        return type.getDeserializer().fromCommand(type, new StringReader(params));
    }

    /** A potion's effects in Origins' format, null if it's unknown. */
    @Nullable
    static List<JsonObject> potionEffects(String potionId) {
        ResourceLocation id = ResourceLocation.tryParse(potionId);
        if (id == null || !BuiltInRegistries.POTION.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.POTION.get(id).getEffects().stream()
                .map(effect -> effect(String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect())),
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
