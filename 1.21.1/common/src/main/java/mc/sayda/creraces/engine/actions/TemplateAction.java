package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.TemplateManager;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs the action "template" with "args" (see TemplateManager). If an entry of a list is only a
 * placeholder for a list, its entries are added, so templates can take actions. Built on first use
 * and again after a reload.
 */
public class TemplateAction implements ActionRegistry.RaceAction {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\(([a-z0-9_]+)\\)");

    private final ResourceLocation templateId;
    private final JsonObject args;
    @Nullable
    private List<ActionRegistry.RaceAction> actions;
    private int builtFor = -1;

    public TemplateAction(ResourceLocation templateId, JsonObject args) {
        this.templateId = templateId;
        this.args = args;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        // Only log a missing template once per reload
        if (builtFor != TemplateManager.generation()) {
            actions = build();
            builtFor = TemplateManager.generation();
        }
        return actions != null && ActionRegistry.runChain(actions, player, target, slot, interactPos);
    }

    @Nullable
    private List<ActionRegistry.RaceAction> build() {
        JsonObject template = TemplateManager.get(templateId);
        if (template == null) {
            CreRaces.LOGGER.error("Unknown action template '{}'", templateId);
            return null;
        }
        JsonObject filled = new JsonObject();
        try {
            filled.add("actions", fill(template.get("actions"), args));
        } catch (IllegalArgumentException e) {
            CreRaces.LOGGER.error("Template '{}': {}", templateId, e.getMessage());
            return null;
        }
        return ActionRegistry.listFromJson(filled, "actions");
    }

    /** Copies {@code element} with every "$(name)" replaced. Throws if an argument is missing. */
    public static JsonElement fill(JsonElement element, JsonObject args) {
        if (element.isJsonObject()) {
            JsonObject copy = new JsonObject();
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                copy.add(entry.getKey(), fill(entry.getValue(), args));
            }
            return copy;
        }
        if (element.isJsonArray()) {
            JsonArray copy = new JsonArray();
            for (JsonElement child : element.getAsJsonArray()) {
                JsonElement filled = fill(child, args);
                // Insert the entries of a list argument
                if (isWholePlaceholder(child) && filled.isJsonArray()) {
                    copy.addAll(filled.getAsJsonArray());
                } else {
                    copy.add(filled);
                }
            }
            return copy;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            String text = element.getAsString();
            Matcher whole = PLACEHOLDER.matcher(text);
            if (whole.matches()) {
                return argument(args, whole.group(1)).deepCopy();
            }
            Matcher matcher = PLACEHOLDER.matcher(text);
            StringBuilder result = new StringBuilder();
            while (matcher.find()) {
                matcher.appendReplacement(result, Matcher.quoteReplacement(argument(args, matcher.group(1))
                        .getAsString()));
            }
            matcher.appendTail(result);
            return new JsonPrimitive(result.toString());
        }
        return element.deepCopy();
    }

    private static boolean isWholePlaceholder(JsonElement element) {
        return element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()
                && PLACEHOLDER.matcher(element.getAsString()).matches();
    }

    private static JsonElement argument(JsonObject args, String name) {
        if (!args.has(name)) {
            throw new IllegalArgumentException("no argument \"" + name + "\" given");
        }
        return args.get(name);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("template"), json -> {
            ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "template"));
            if (id == null) {
                throw new IllegalArgumentException("malformed template id");
            }
            return new TemplateAction(id, json.has("args") ? json.getAsJsonObject("args") : new JsonObject());
        });
    }
}
