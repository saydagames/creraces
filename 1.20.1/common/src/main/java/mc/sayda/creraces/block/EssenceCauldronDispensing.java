package mc.sayda.creraces.block;

import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.mixin.DispenserBlockAccessor;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets dispensers use buckets and bottles on an Essence Cauldron. Anywhere else the items keep
 * their usual behaviour.
 */
@SuppressWarnings("null")
public final class EssenceCauldronDispensing {
    private EssenceCauldronDispensing() {
    }

    /** Must run after vanilla has registered its dispenser behaviours. */
    public static void register() {
        List<Item> items = new ArrayList<>(List.of(Items.WATER_BUCKET, Items.BUCKET, Items.GLASS_BOTTLE, Items.POTION,
                ModItems.ESSENCE_BUCKET.get()));
        EssenceRegistry.BOTTLES.values().forEach(bottle -> items.add(bottle.get()));
        for (Item item : items) {
            DispenseItemBehavior current = DispenserBlockAccessor.creraces$getRegistry().get(item);
            DispenserBlock.registerBehavior(item, new CauldronFirst(current));
        }
    }

    /** Uses the item on a cauldron in front, or falls back to the wrapped behaviour. */
    private record CauldronFirst(DispenseItemBehavior otherwise) implements DispenseItemBehavior {
        private static final DefaultDispenseItemBehavior SPIT_OUT = new DefaultDispenseItemBehavior();

        @Override
        public ItemStack dispense(BlockSource source, ItemStack stack) {
            BlockPos front = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
            ItemStack result = EssenceCauldronBlock.useFromDispenser(source.getLevel(), front, stack);
            if (result == null) {
                return otherwise.dispense(source, stack);
            }
            source.getLevel().levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, source.getPos(), 0);
            stack.shrink(1);
            if (stack.isEmpty()) {
                return result;
            }
            // The slot still holds the rest of the stack, so this goes elsewhere
            if (source.<DispenserBlockEntity>getEntity().addItem(result) < 0) {
                SPIT_OUT.dispense(source, result);
            }
            return stack;
        }
    }
}
