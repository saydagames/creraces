package mc.sayda.creraces.engine.actions;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** A pickaxe for spells that break blocks, for loot tables to see its enchantments. */
final class MiningTool {
    private MiningTool() {
    }

    /** {@code level} is only used on 1.21. */
    static ItemStack of(Level level, boolean silkTouch, int fortune) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (silkTouch) {
            tool.enchant(Enchantments.SILK_TOUCH, 1);
        }
        if (fortune > 0) {
            tool.enchant(Enchantments.BLOCK_FORTUNE, fortune);
        }
        return tool;
    }
}
