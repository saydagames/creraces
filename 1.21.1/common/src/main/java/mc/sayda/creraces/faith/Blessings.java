package mc.sayda.creraces.faith;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** Random effects for donating or praying at a donation box. */
@SuppressWarnings("null")
public final class Blessings {
    /** Coin value needed for a dime's blessing. */
    private static final int DIME_VALUE = 10;

    private Blessings() {
    }

    /** Stronger and longer for a dime. */
    public static void forDonation(Player player, int coinValue) {
        if (coinValue >= DIME_VALUE) {
            bless(player, CreRacesConfig.FAITH_BLESSING_DIME_AMPLIFIER.get(),
                    CreRacesConfig.FAITH_BLESSING_DIME_SECONDS.get());
        } else {
            bless(player, 0, CreRacesConfig.FAITH_BLESSING_PENNY_SECONDS.get());
        }
    }

    /** A penny's blessing, for a quarter of the time. */
    public static void forPrayer(Player player) {
        bless(player, 0, CreRacesConfig.FAITH_BLESSING_PENNY_SECONDS.get() / 4);
    }

    private static void bless(Player player, int amplifier, int seconds) {
        List<String> effects = CreRacesConfig.FAITH_BLESSING_EFFECTS.get();
        if (effects.isEmpty()) {
            return;
        }
        String id = effects.get(player.getRandom().nextInt(effects.size()));
        ResourceLocation effectId = ResourceLocation.tryParse(id);
        Holder<MobEffect> effect = effectId != null ? BuiltInRegistries.MOB_EFFECT.getHolder(effectId)
                .orElse(null) : null;
        if (effect == null) {
            CreRaces.LOGGER.warn("Unknown effect '{}' in faith_blessing_effects", id);
            return;
        }
        // Give or take a quarter
        double spread = 0.75 + player.getRandom().nextDouble() * 0.5;
        int ticks = Math.max(20, (int) (seconds * 20 * spread));
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }
}
