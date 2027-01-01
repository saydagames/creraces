package mc.sayda.creraces.compat.ftb;

import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.Protection;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

/** Claims from FTB Chunks. Only load this class if FTB Chunks is installed. */
public class FtbChunks {
    /**
     * Whether claims let the player change the block. Outside claims, with FTB Chunks' no-wilderness rule
     * on, a refusal also puts its own message in the action bar; BlockProtection's message, sent after it,
     * replaces it.
     */
    public static boolean mayEdit(ServerPlayer player, BlockPos pos) {
        return !FTBChunksAPI.api().isManagerLoaded() || !FTBChunksAPI.api().getManager()
                .shouldPreventInteraction(player, InteractionHand.MAIN_HAND, pos, Protection.EDIT_BLOCK, null);
    }

    /** FTB Chunks' rule for players: no fighting while either side stands in a claim with PvP off. */
    public static boolean allowsPvp(Entity victim, Entity attacker) {
        return !inPeacefulClaim(victim) && !inPeacefulClaim(attacker);
    }

    private static boolean inPeacefulClaim(Entity entity) {
        if (!FTBChunksAPI.api().isManagerLoaded()) {
            return false;
        }
        ClaimedChunk chunk = FTBChunksAPI.api().getManager().getChunk(new ChunkDimPos(entity));
        return chunk != null && !chunk.getTeamData().allowPVP();
    }
}
