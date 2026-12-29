package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.ItemTooltipTrait;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.power.ItemPowerRegistry;
import mc.sayda.creraces.power.ItemPowers;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Adds item powers and creraces:item_tooltip lines, and removes the "Dyed" line from umbrellas. */
public final class ItemTooltips {
    /** With and without advanced tooltips. */
    private static final Set<String> DYE_LINE_KEYS = Set.of("item.dyed", "item.color");

    private ItemTooltips() {
    }

    public static void append(ItemStack stack, List<Component> lines, TooltipFlag flag) {
        if (stack.getItem() instanceof UmbrellaItem) {
            lines.removeIf(line -> line.getContents() instanceof TranslatableContents key
                    && DYE_LINE_KEYS.contains(key.getKey()));
        }
        appendPowers(stack, lines, flag.isAdvanced());
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof ItemTooltipTrait tooltip) {
                lines.addAll(tooltip.linesFor(stack));
            }
        }
    }

    /** Lists the visible powers by slot, negative ones in red. Advanced tooltips also show their descriptions. */
    private static void appendPowers(ItemStack stack, List<Component> lines, boolean advanced) {
        ItemPowers.Slot heading = null;
        List<ItemPowers.Entry> entries = ItemPowers.of(stack).stream()
                .sorted(Comparator.comparing(ItemPowers.Entry::slot))
                .toList();
        for (ItemPowers.Entry entry : entries) {
            ItemPowerRegistry.ItemPower power = ItemPowerRegistry.get(entry.power());
            if (power == null || entry.hidden()) {
                continue;
            }
            if (entry.slot() != heading) {
                heading = entry.slot();
                lines.add(CommonComponents.EMPTY);
                lines.add(Component.translatable("tooltip.creraces.item_power." + heading.getSerializedName())
                        .withStyle(ChatFormatting.GRAY));
            }
            lines.add(CommonComponents.space().append(power.name())
                    .withStyle(entry.negative() ? ChatFormatting.RED : ChatFormatting.YELLOW));
            if (advanced && !power.description().getString().isEmpty()) {
                lines.add(CommonComponents.space().append(power.description()).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }
}
