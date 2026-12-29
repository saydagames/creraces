package mc.sayda.creraces.item;

import mc.sayda.creraces.client.ClientAccess;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Opens the spellbook. */
public class SpellbookItem extends Item {
    public SpellbookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            ClientAccess.openSpellbook();
        }
        return InteractionResult.SUCCESS;
    }
}
