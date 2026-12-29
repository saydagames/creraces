package mc.sayda.creraces.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The thermometer from Classic. The model shows the temperature (see models/item/thermometer.json). */
public class ThermometerItem extends Item {
    // Biome temperature times 100: cool, mild, warm and hot
    private static final float[] MARKS = {15, 50, 90, 200};
    // Vanilla lowers the temperature above this height
    private static final int COOLING_START_Y = 80;
    private static final float COOLING_PER_BLOCK = 0.05f / 40.0f;

    public ThermometerItem(Properties properties) {
        super(properties);
    }

    /** Shows the temperature as biome temperature x 100, like in Classic. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            int reading = Math.round(temperatureAt(level, player.blockPosition()) * 100);
            player.displayClientMessage(Component.translatable("msg.creraces.thermometer.reading", reading), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    /** The model's stage, from 0 (cold) to 1 (scorching). Also 0 outside of a world. */
    public static float stage(ItemStack stack, @Nullable Level level, @Nullable Entity holder) {
        Entity where = holder != null ? holder : stack.getEntityRepresentation();
        if (where == null) {
            return 0;
        }
        float temperature = temperatureAt(level != null ? level : where.level(), where.blockPosition());
        int reached = 0;
        for (float mark : MARKS) {
            if (temperature * 100 >= mark) {
                reached++;
            }
        }
        return reached / 4.0f;
    }

    /** Lower above Y 80. */
    private static float temperatureAt(Level level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature()
                - Math.max(0, pos.getY() - COOLING_START_Y) * COOLING_PER_BLOCK;
    }
}
