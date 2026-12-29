package mc.sayda.creraces.block;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.territory.TerritoryManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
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

    private static final Identifier NODE_X = Identifier.fromNamespaceAndPath(CreRaces.MODID, "node_x");
    private static final Identifier NODE_Y = Identifier.fromNamespaceAndPath(CreRaces.MODID, "node_y");
    private static final Identifier NODE_Z = Identifier.fromNamespaceAndPath(CreRaces.MODID, "node_z");

    public RootBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
            boolean movedByPiston) {
        TerritoryManager.get().removeRootBlock(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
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
