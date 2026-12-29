package mc.sayda.creraces.item;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.List;

public class DryadAppleItem extends Item {
    // For nymphs and their sub-races (dryads, oreads, aurai, naiads)
    private static final Identifier NYMPH = Identifier.fromNamespaceAndPath(CreRaces.MODID, "nymph");

    private final Variant variant;

    public enum Variant {
        DEFAULT(4, 0.3f, Rarity.COMMON),
        GOLDEN(4, 1.2f, Rarity.RARE),
        ENCHANTED(4, 1.2f, Rarity.EPIC);

        final int nutrition;
        final float saturationModifier;
        final Rarity rarity;

        Variant(int nutrition, float saturationModifier, Rarity rarity) {
            this.nutrition = nutrition;
            this.saturationModifier = saturationModifier;
            this.rarity = rarity;
        }

        public FoodProperties getFoodProperties() {
            return new FoodProperties.Builder()
                    .nutrition(this.nutrition)
                    .saturationModifier(this.saturationModifier)
                    .alwaysEdible()
                    .build();
        }

        /** The golden ones have the effects of vanilla's golden apples. */
        public Consumable getConsumable() {
            Consumable.Builder builder = Consumables.defaultFood();
            if (this == GOLDEN) {
                builder.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                        new MobEffectInstance(MobEffects.REGENERATION, 100, 1),
                        new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0))));
            } else if (this == ENCHANTED) {
                builder.onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                        new MobEffectInstance(MobEffects.REGENERATION, 400, 1),
                        new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3),
                        new MobEffectInstance(MobEffects.RESISTANCE, 6000, 0),
                        new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0))));
            }
            return builder.build();
        }
    }

    public DryadAppleItem(Variant variant, Properties properties) {
        super(properties.rarity(variant.rarity).food(variant.getFoodProperties(), variant.getConsumable()));
        this.variant = variant;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return variant == Variant.ENCHANTED || super.isFoil(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, @Nonnull LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);

        if (!level.isClientSide() && entity instanceof Player player
                && RaceUtils.isRaceOrDescendant(RaceUtils.raceOf(player), NYMPH)) {
            player.addEffect(new MobEffectInstance(ModMobEffects.NYMPH_CALL, 18000, 0, false, false, true));
        }

        return result;
    }
}
