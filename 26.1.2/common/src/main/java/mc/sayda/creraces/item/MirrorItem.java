package mc.sayda.creraces.item;

import mc.sayda.creraces.race.MirrorAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/** Opens the Mirror. As long as the player has one the screen stays open, until Done uses it up (see MirrorAccess). */
public class MirrorItem extends Item {
    public MirrorItem(Properties properties) {
        super(properties);
    }

    @Override
    public @Nonnull InteractionResult use(@Nonnull Level level, @Nonnull Player player, @Nonnull InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            MirrorAccess.request(serverPlayer, false);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }
}
