package mc.sayda.creraces.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Splits synced JSON into packets of about PART_CHARS characters, to stay below the 1 MiB limit. */
public final class JsonDefinitions {
    private static final int MAX_JSON_LENGTH = 262144;
    /** A character can take three bytes. */
    public static final int PART_CHARS = 200_000;

    private JsonDefinitions() {
    }

    /** Definitions by id. The first part clears old ones, the last one applies them. */
    public record Part(Map<Identifier, String> definitions, boolean first, boolean last) {
        static Part read(FriendlyByteBuf buf) {
            boolean first = buf.readBoolean();
            boolean last = buf.readBoolean();
            Map<Identifier, String> definitions = new HashMap<>();
            int size = buf.readInt();
            for (int i = 0; i < size; i++) {
                definitions.put(buf.readIdentifier(), buf.readUtf(MAX_JSON_LENGTH));
            }
            return new Part(definitions, first, last);
        }

        void write(FriendlyByteBuf buf) {
            buf.writeBoolean(first);
            buf.writeBoolean(last);
            buf.writeInt(definitions.size());
            definitions.forEach((id, json) -> {
                buf.writeIdentifier(id);
                buf.writeUtf(json, MAX_JSON_LENGTH);
            });
        }
    }

    /** Always at least one part, even if empty. */
    public static List<Part> split(Map<Identifier, String> definitions) {
        List<Map<Identifier, String>> chunks = new ArrayList<>();
        Map<Identifier, String> chunk = new HashMap<>();
        int chars = 0;
        for (Map.Entry<Identifier, String> entry : definitions.entrySet()) {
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
