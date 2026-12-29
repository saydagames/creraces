package mc.sayda.creraces.item;

import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.block.FairyStairsBlock.Side;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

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
        CompoundTag tag = new CompoundTag();
        tag.putString(FairyStairsBlockEntity.MATERIAL_KEY, BuiltInRegistries.BLOCK.getKey(material).toString());
        BlockEntity.addEntityType(tag, ModBlocks.FAIRY_STAIRS_ENTITY.get());
        stack.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(tag));
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(FairyStairsBlock.SIDE, side));
        return stack;
    }

    public static Block materialOf(ItemStack stack) {
        return FairyStairsBlockEntity.readMaterial(
                stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag());
    }

    public static Side sideOf(ItemStack stack) {
        Side side = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(FairyStairsBlock.SIDE);
        return side != null ? side : Side.RIGHT;
    }

    /** The planks' name without "Planks", e.g. "Dark Oak Fairy Stairs". Other languages use the full name. */
    @Override
    public Component getName(ItemStack stack) {
        String planks = materialOf(stack).getName().getString();
        String wood = planks.endsWith(PLANKS) ? planks.substring(0, planks.length() - PLANKS.length()) : planks;
        return Component.translatable("item.creraces.fairy_stairs.of", wood);
    }
}
