package mc.sayda.creraces.item;

import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.block.FairyStairsBlock.Side;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Fairy stairs with their planks and side, saved as block entity data and block state. The model
 * shows both (see FairyStairsItemRenderMixin).
 */
public class FairyStairsItem extends BlockItem {
    private static final String PLANKS = " Planks";

    public FairyStairsItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** {@code side} is where the small staircase is. */
    public static ItemStack create(Block material, Side side, int count) {
        ItemStack stack = new ItemStack(ModItems.FAIRY_STAIRS.get(), count);
        CompoundTag data = new CompoundTag();
        data.putString(FairyStairsBlockEntity.MATERIAL_KEY, BuiltInRegistries.BLOCK.getKey(material).toString());
        stack.addTagElement(BLOCK_ENTITY_TAG, data);
        CompoundTag state = new CompoundTag();
        state.putString(FairyStairsBlock.SIDE.getName(), side.getSerializedName());
        stack.addTagElement(BLOCK_STATE_TAG, state);
        return stack;
    }

    public static Block materialOf(ItemStack stack) {
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        return FairyStairsBlockEntity.readMaterial(data != null ? data : new CompoundTag());
    }

    public static Side sideOf(ItemStack stack) {
        CompoundTag state = stack.getTagElement(BLOCK_STATE_TAG);
        boolean left = state != null
                && Side.LEFT.getSerializedName().equals(state.getString(FairyStairsBlock.SIDE.getName()));
        return left ? Side.LEFT : Side.RIGHT;
    }

    /** The planks' name without "Planks", e.g. "Dark Oak Fairy Stairs". Other languages use the full name. */
    @Override
    public Component getName(ItemStack stack) {
        String planks = materialOf(stack).getName().getString();
        String wood = planks.endsWith(PLANKS) ? planks.substring(0, planks.length() - PLANKS.length()) : planks;
        return Component.translatable("item.creraces.fairy_stairs.of", wood);
    }
}
