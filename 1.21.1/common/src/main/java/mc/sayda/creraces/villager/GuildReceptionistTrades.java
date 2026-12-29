package mc.sayda.creraces.villager;

import mc.sayda.creraces.item.QuestScrollItem;
import mc.sayda.creraces.registry.ModDataComponents;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * Trades of the Guild Receptionist, a completed quest scroll for TIER_DIME_REWARDS[tier] Dimes.
 * ItemCost compares whole components, and CUSTOM_DATA is different for each scroll, so the tier has
 * its own component (QUEST_GRADE). Overriding satisfiedBy wouldn't work, since clients create
 * normal MerchantOffers.
 */
public final class GuildReceptionistTrades {
    private GuildReceptionistTrades() {
    }

    static final int MAX_TIER = 5;

    // By tier, there is no tier 0
    private static final int[] TIER_DIME_REWARDS = {0, 5, 10, 20, 35, 50};

    public static VillagerTrades.ItemListing[] buildOffers(int tier) {
        ItemStack template = QuestScrollItem.createTemplate(tier, QuestScrollItem.State.COMPLETED);
        ItemStack reward = new ItemStack(ModItems.DIME.get(), TIER_DIME_REWARDS[tier]);

        DataComponentPredicate predicate = DataComponentPredicate.builder()
                .expect(ModDataComponents.QUEST_GRADE.get(), tier)
                .build();
        // Clients only get the item, count and QUEST_GRADE, not this stack. QuestScrollItem.getTier
        // and getState use the component to still show the tier and glint
        ItemCost cost = new ItemCost(template.getItemHolder(), template.getCount(), predicate, template);

        return new VillagerTrades.ItemListing[] {
                (trader, random) -> new MerchantOffer(cost, reward, 999999, 0, 0.0f)
        };
    }
}
