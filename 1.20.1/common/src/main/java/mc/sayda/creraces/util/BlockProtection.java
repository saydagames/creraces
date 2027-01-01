package mc.sayda.creraces.util;

import dev.architectury.platform.Platform;
import mc.sayda.creraces.compat.ftb.FtbChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Spawn protection and FTB Chunks claims, checked before an ability changes a block. One serves a
 * whole action, so the player hears only once that blocks were left alone.
 */
public class BlockProtection {
    private static final boolean FTB_CHUNKS = Platform.isModLoaded("ftbchunks");

    private final Player player;
    private boolean refusedAny;

    public BlockProtection(Player player) {
        this.player = player;
    }

    /** Whether the player may change the block at pos. */
    public boolean allows(BlockPos pos) {
        boolean allowed = player.level().mayInteract(player, pos) && (!FTB_CHUNKS
                || !(player instanceof ServerPlayer serverPlayer) || FtbChunks.mayEdit(serverPlayer, pos));
        refusedAny |= !allowed;
        return allowed;
    }

    /** Says so in the action bar if any block was protected. */
    public void tellIfRefused() {
        if (refusedAny) {
            player.displayClientMessage(Component.translatable("msg.creraces.blocks_protected"), true);
        }
    }
}
