package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/**
 * An extra inventory with "columns" and "rows", opened by creraces:open_inventory. Kept on death
 * unless "drop_on_death" is set, which can be limited with "drop_filter". The items are returned
 * when the race no longer has it. See RaceInventories.
 */
public class InventoryTrait implements TraitRegistry.RaceTrait {
    public static final int MAX_COLUMNS = 9;
    public static final int MAX_ROWS = 6;

    private final ResourceLocation inventory;
    private final Component title;
    private final int columns;
    private final int rows;
    private final boolean dropOnDeath;
    private final List<String> dropFilter;

    InventoryTrait(JsonObject json) {
        String id = GsonHelper.getAsString(json, "inventory", "");
        ResourceLocation parsed = id.isEmpty() ? null : IdRef.parse(id);
        if (parsed == null) {
            throw new IllegalArgumentException("\"inventory\" must name the inventory with an id");
        }
        this.inventory = parsed;
        this.title = GsonHelper.getAsText(json, "title", "container.inventory");
        this.columns = Math.max(1, Math.min(MAX_COLUMNS, GsonHelper.getAsInt(json, "columns", MAX_COLUMNS)));
        this.rows = Math.max(1, Math.min(MAX_ROWS, GsonHelper.getAsInt(json, "rows", 3)));
        this.dropOnDeath = GsonHelper.getAsBoolean(json, "drop_on_death", false);
        this.dropFilter = GsonHelper.getStringList(json, "drop_filter");
    }

    /** Null if the race doesn't have it. */
    @Nullable
    public static InventoryTrait find(Player player, ResourceLocation inventory) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof InventoryTrait declared && declared.inventory.equals(inventory)) {
                return declared;
            }
        }
        return null;
    }

    public ResourceLocation inventory() {
        return inventory;
    }

    public Component title() {
        return title;
    }

    public int columns() {
        return columns;
    }

    public int rows() {
        return rows;
    }

    public int size() {
        return columns * rows;
    }

    public boolean dropsOnDeath(ItemStack stack) {
        if (!dropOnDeath) {
            return false;
        }
        if (dropFilter.isEmpty()) {
            return true;
        }
        for (String item : dropFilter) {
            if (ItemUtils.matches(stack, item)) {
                return true;
            }
        }
        return false;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("inventory"), InventoryTrait::new);
    }
}
