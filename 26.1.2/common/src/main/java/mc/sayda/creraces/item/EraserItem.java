package mc.sayda.creraces.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Erases only the part of a chalk line the player looks at, by left-click. See ChalkDrawing. */
public class EraserItem extends Item {
    /** In blocks. */
    public static final double REACH = 0.35;

    public EraserItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity user) {
        return false;
    }
}
