package mc.sayda.creraces.spellcraft;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Locale;

/** What a spell glyph has on it. */
public enum ComponentKind {
    AREA,
    FUNCTION;

    /** "area" or "function", for item data and research recipes. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static ComponentKind byId(String id) {
        for (ComponentKind kind : values()) {
            if (kind.id().equals(id)) {
                return kind;
            }
        }
        return null;
    }

    /** Lang key of the component's name, or null if it doesn't exist. */
    @Nullable
    public String nameKey(SpellcraftingData data, ResourceLocation component) {
        if (this == AREA) {
            AreaDefinition area = data.area(component);
            return area == null ? null : area.name();
        }
        FunctionDefinition function = data.function(component);
        return function == null ? null : function.name();
    }

    /** Uses the id if it doesn't exist. */
    public Component displayName(SpellcraftingData data, ResourceLocation component) {
        String key = nameKey(data, component);
        return key == null ? Component.literal(component.toString()) : Component.translatable(key);
    }
}
