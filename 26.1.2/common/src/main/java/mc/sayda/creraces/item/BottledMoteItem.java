package mc.sayda.creraces.item;

import mc.sayda.creraces.entity.FloatingMoteEntity;
import mc.sayda.creraces.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** A mote in a bottle. Use it on a block to release it. */
public class BottledMoteItem extends Item {
    public BottledMoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (level instanceof ServerLevel serverLevel) {
            FloatingMoteEntity mote = ModEntities.FLOATING_MOTE.get().create(serverLevel, EntitySpawnReason.BUCKET);
            if (mote == null) {
                return InteractionResult.FAIL;
            }
            mote.snapTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
            mote.setPersistenceRequired();
            serverLevel.addFreshEntity(mote);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.NEUTRAL, 1.0f, 1.2f);
            Player player = context.getPlayer();
            if (player != null) {
                player.setItemInHand(context.getHand(),
                        ItemUtils.createFilledResult(context.getItemInHand(), player,
                                new ItemStack(Items.GLASS_BOTTLE)));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
