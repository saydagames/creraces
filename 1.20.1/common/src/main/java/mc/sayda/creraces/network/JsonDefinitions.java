package mc.sayda.creraces.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wire format shared by the race, ability and quest syncs. The definitions go out in parts of at most
 * PART_CHARS characters of JSON, so no number of racepacks pushes a packet past the 1 MiB limit.
 */
public final class JsonDefinitions {
    private static final int MAX_JSON_LENGTH = 262144;
    /** Kept well under the packet limit, as one character can take three bytes. */
    public static final int PART_CHARS = 200_000;

    private JsonDefinitions() {
    }

    /**
     * One packet's worth of definitions: an int count, then id/JSON pairs. The receiver starts over at
     * a first part and uses what it has collected once the last one is in.
     */
    public record Part(Map<ResourceLocation, String> definitions, boolean first, boolean last) {
        static Part read(FriendlyByteBuf buf) {
            boolean first = buf.readBoolean();
            boolean last = buf.readBoolean();
            Map<ResourceLocation, String> definitions = new HashMap<>();
            int size = buf.readInt();
            for (int i = 0; i < size; i++) {
                definitions.put(buf.readResourceLocation(), buf.readUtf(MAX_JSON_LENGTH));
            }
            return new Part(definitions, first, last);
        }

        void write(FriendlyByteBuf buf) {
            buf.writeBoolean(first);
            buf.writeBoolean(last);
            buf.writeInt(definitions.size());
            definitions.forEach((id, json) -> {
                buf.writeResourceLocation(id);
                buf.writeUtf(json, MAX_JSON_LENGTH);
            });
        }
    }

    /** Splits the definitions into parts. There is always at least one, so an empty set still arrives. */
    public static List<Part> split(Map<ResourceLocation, String> definitions) {
        List<Map<ResourceLocation, String>> chunks = new ArrayList<>();
        Map<ResourceLocation, String> chunk = new HashMap<>();
        int chars = 0;
        for (Map.Entry<ResourceLocation, String> entry : definitions.entrySet()) {
            int length = entry.getValue().length();
            if (!chunk.isEmpty() && chars + length > PART_CHARS) {
                chunks.add(chunk);
                chunk = new HashMap<>();
                chars = 0;
            }
            chunk.put(entry.getKey(), entry.getValue());
            chars += length;
        }
        chunks.add(chunk);

        List<Part> parts = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            parts.add(new Part(chunks.get(i), i == 0, i == chunks.size() - 1));
        }
        return parts;
    }
}
