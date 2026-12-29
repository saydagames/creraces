package mc.sayda.creraces.block;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.territory.TerritoryManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Anchor for race locations such as the Dryad's tree. ClaimTerritoryAction registers the territory,
 * a block placed by hand claims nothing.
 */
@SuppressWarnings({"null", "deprecation"})
public class RootBlock extends Block {

    private static final ResourceLocation NODE_X = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "node_x");
    private static final ResourceLocation NODE_Y = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "node_y");
    private static final ResourceLocation NODE_Z = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "node_z");

    public RootBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide() && !state.is(newState.getBlock())) {
            TerritoryManager.get().removeRootBlock(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    public static Properties getDefaultProperties() {
        return Properties.of()
                .mapColor(MapColor.DIRT)
                .strength(-1.0f, 3600000.0f)
                .sound(SoundType.GRAVEL)
                .noLootTable();
    }

    /** Whether {@code pos} is saved as the player's node. */
    public static boolean isOwner(Player player, BlockPos pos) {
        return DataUtils.getVariables(player).map(vars -> {
            double tx = vars.getPersistentState(NODE_X);
            double ty = vars.getPersistentState(NODE_Y);
            double tz = vars.getPersistentState(NODE_Z);
            if (tx == 0 && ty == 0 && tz == 0) return false;
            return pos.getX() == (int) Math.floor(tx)
                && pos.getY() == (int) Math.floor(ty)
                && pos.getZ() == (int) Math.floor(tz);
        }).orElse(false);
    }
}
