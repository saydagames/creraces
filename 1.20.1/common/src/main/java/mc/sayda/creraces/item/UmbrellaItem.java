package mc.sayda.creraces.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;

/**
 * Protects its holder from rain and sunlight, for soggy wings, burning undead and the
 * exposed_to_rain and in_sunlight conditions. Can be dyed like leather armour.
 */
public class UmbrellaItem extends Item implements DyeableLeatherItem {
    /** Gray wool, like in Classic. */
    public static final int DEFAULT_COLOR = 0x474F52;

    public UmbrellaItem(Properties properties) {
        super(properties);
    }

    /** Whether the entity holds an umbrella. */
    public static boolean shelters(LivingEntity entity) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (entity.getItemInHand(hand).getItem() instanceof UmbrellaItem) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getColor(ItemStack stack) {
        CompoundTag display = stack.getTagElement(TAG_DISPLAY);
        return display != null && display.contains(TAG_COLOR, CompoundTag.TAG_ANY_NUMERIC)
                ? display.getInt(TAG_COLOR)
                : DEFAULT_COLOR;
    }

    /** Gray is the default, so it isn't saved. */
    public ItemStack inColor(DyeColor dye) {
        ItemStack umbrella = new ItemStack(this);
        return dye == DyeColor.GRAY ? umbrella : DyeableLeatherItem.dyeArmor(umbrella, List.of(DyeItem.byColor(dye)));
    }

    /** For the creative menu. */
    public List<ItemStack> colorVariants() {
        return Arrays.stream(DyeColor.values()).map(this::inColor).toList();
    }
}
