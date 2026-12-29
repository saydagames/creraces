package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Runs just before a block is broken, while it's still there. event_item checks the tool. */
public class OnBlockBreakTrait extends EventTrait {
    OnBlockBreakTrait(JsonObject json) {
        super(json, null);
    }

    @Override
    public void onBlockBreak(Player player, BlockPos pos, ItemStack tool) {
        fire(player, null, pos, EventContext.ofItem(tool));
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_block_break"), OnBlockBreakTrait::new);
    }
}
