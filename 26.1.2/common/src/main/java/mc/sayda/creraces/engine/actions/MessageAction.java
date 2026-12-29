package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IllegalFormatException;
import java.util.List;

/**
 * Shows a message in chat or on the action bar. Text without spaces or '&' is a translation key,
 * other text is literal with '&' colour codes, and objects are text components. "values" are its
 * arguments, rounded to whole numbers without "decimals".
 * <p>With "toast" the text is the title of a toast, with a "description", an "icon" and a
 * "duration" in ticks.
 */
public class MessageAction implements ActionRegistry.RaceAction {
    public static final Identifier ID = CreRaces.id("message");
    private static final Identifier NO_ICON = Identifier.withDefaultNamespace("air");

    private final Text text;
    private final boolean actionbar;
    private final List<ScalingValue> values;
    private final boolean decimals;
    private final EntitySelector entity;
    @Nullable
    private final Toast toast;

    /** A toast's other fields. */
    private record Toast(Text description, Identifier icon, int duration) {
    }

    private MessageAction(Text text, boolean actionbar, List<ScalingValue> values, boolean decimals,
            EntitySelector entity, @Nullable Toast toast) {
        this.text = text;
        this.actionbar = actionbar;
        this.values = values;
        this.decimals = decimals;
        this.entity = entity;
        this.toast = toast;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (text.isEmpty() || !(entity.resolve(player, target) instanceof Player receiver)) {
            return true;
        }
        Object[] args = new Object[values.size()];
        for (int i = 0; i < args.length; i++) {
            args[i] = boxed(values.get(i).evaluate(player, target, slot, interactPos), decimals);
        }
        if (toast == null) {
            Component message = text.build(args);
            if (actionbar) {
                receiver.sendOverlayMessage(message);
            } else {
                receiver.sendSystemMessage(message);
            }
        } else if (receiver instanceof ServerPlayer serverPlayer) {
            BoundaryHandler.sendToast(serverPlayer, text.build(args), toast.description().build(args), toast.icon(),
                    toast.duration());
        }
        return true;
    }

    /** Text as a string or a text component. */
    private record Text(String raw, @Nullable Component component) {
        static Text fromJson(@Nullable JsonElement element) {
            if (element == null || element.isJsonNull()) {
                return new Text("", null);
            }
            if (element.isJsonPrimitive()) {
                return new Text(element.getAsString(), null);
            }
            return new Text("", GsonHelper.asText(element, ""));
        }

        boolean isEmpty() {
            return component == null && raw.isEmpty();
        }

        Component build(Object[] args) {
            if (component != null) {
                return component;
            }
            boolean translatable = !raw.contains(" ") && !raw.contains("&");
            if (translatable) {
                return Component.translatable(raw, args);
            }

            String literal = raw.replace('&', ChatFormatting.PREFIX_CODE);
            if (args.length == 0) {
                return Component.literal(literal);
            }
            if (literal.contains("%")) {
                try {
                    literal = String.format(literal, args);
                } catch (IllegalFormatException e) {
                    // Show it as is if the format doesn't fit the arguments
                }
            } else {
                for (Object arg : args) {
                    literal += arg;
                }
            }
            return Component.literal(literal);
        }
    }

    /** A Long prints as "3", a Double as "3.0". Not a ternary, that would turn the long into a double. */
    private static Object boxed(double value, boolean asDouble) {
        if (asDouble) {
            return value;
        }
        return Math.round(value);
    }

    public static void register() {
        ActionRegistry.register(ID, json -> {
            List<ScalingValue> values = new ArrayList<>();
            if (json.has("values")) {
                JsonArray array = json.getAsJsonArray("values");
                for (int i = 0; i < array.size(); i++) {
                    JsonObject holder = new JsonObject();
                    holder.add("value", array.get(i));
                    values.add(ScalingValue.fromJson(holder, "value", 0.0));
                }
            }
            if (!json.has("text")) {
                throw new IllegalArgumentException("a message needs \"text\"");
            }
            Toast toast = null;
            if (GsonHelper.getAsBoolean(json, "toast", false)) {
                Identifier icon = Identifier.tryParse(GsonHelper.getAsString(json, "icon", "minecraft:air"));
                toast = new Toast(Text.fromJson(json.get("description")), icon != null ? icon : NO_ICON,
                        GsonHelper.getAsInt(json, "duration", 100));
            }
            return new MessageAction(Text.fromJson(json.get("text")),
                    GsonHelper.getAsBoolean(json, "actionbar", false),
                    values,
                    GsonHelper.getAsBoolean(json, "decimals", false),
                    EntitySelector.fromJson(json, EntitySelector.SELF),
                    toast);
        });
    }
}
