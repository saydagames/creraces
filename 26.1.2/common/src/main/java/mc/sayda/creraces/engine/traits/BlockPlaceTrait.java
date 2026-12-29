package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Runs when the player places "block", or any block without it. "cancel" stops it from being placed. */
public class BlockPlaceTrait extends EventTrait {
    @Nullable
    private final String block;
    private final boolean cancel;

    BlockPlaceTrait(JsonObject json) {
        super(json, null);
        this.block = GsonHelper.getNullableString(json, "block", null);
        this.cancel = GsonHelper.getAsBoolean(json, "cancel", false);
    }

    private boolean matches(BlockState state) {
        return block == null || BlockDefinitionMatcher.matches(state, block);
    }

    @Override
    public boolean onBlockPlace(Player player, BlockPos pos, BlockState state) {
        return !cancel && matches(state) && hasActions() && fire(player, null, pos, EventContext.NONE);
    }

    @Override
    public boolean refusesBlockPlace(Player player, BlockPos pos, BlockState state) {
        if (!cancel || !matches(state) || !allows(player, null, pos, EventContext.NONE)) {
            return false;
        }
        // The client cancels too, but only the server runs the actions
        if (!player.level().isClientSide()) {
            fire(player, null, pos, EventContext.NONE);
        }
        return true;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("block_place"), BlockPlaceTrait::new);
    }
}
