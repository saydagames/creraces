package mc.sayda.creraces.engine.actions;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** A pickaxe for spells that break blocks, for loot tables to see its enchantments. */
final class MiningTool {
    private MiningTool() {
    }

    static ItemStack of(Level level, boolean silkTouch, int fortune) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        // Enchantments are data, so look them up in the level
        Registry<Enchantment> enchantments = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        if (silkTouch) {
            tool.enchant(enchantments.getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        }
        if (fortune > 0) {
            tool.enchant(enchantments.getHolderOrThrow(Enchantments.FORTUNE), fortune);
        }
        return tool;
    }
}
