package mc.sayda.creraces.item;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.faith.Believers;
import mc.sayda.creraces.race.RaceFaith;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * A charm to convert villagers, for races with faith. A better reputation improves the odds. Called
 * by IncidentResolver, before the villager opens its trades.
 */
@SuppressWarnings("null")
public class OmamoriItem extends Item {

    public OmamoriItem(Properties properties) {
        super(properties);
    }

    /** {@code mob} has to be in #creraces:believers. */
    public static void offer(ServerPlayer player, LivingEntity mob, ItemStack stack) {
        if (RaceFaith.of(player) == null) {
            player.displayClientMessage(Component.translatable("msg.creraces.omamori.no_faith")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        // Before the age check, for babies that already believe
        UUID owner = Believers.ownerOf(mob);
        if (owner != null) {
            player.displayClientMessage(Component.translatable(player.getUUID().equals(owner)
                    ? "msg.creraces.omamori.already_yours" : "msg.creraces.omamori.believes_another"), true);
            return;
        }
        if (!Believers.isEligible(mob)) {
            player.displayClientMessage(Component.translatable("msg.creraces.omamori.too_young"), true);
            return;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        if (player.getRandom().nextDouble() < conversionChance(player, mob)) {
            Believers.convert(mob, player.getUUID());
            player.displayClientMessage(Component.translatable("msg.creraces.omamori.converted")
                    .withStyle(ChatFormatting.GREEN), true);
        } else {
            player.serverLevel().sendParticles(ParticleTypes.ANGRY_VILLAGER, mob.getX(), mob.getY() + 1.8, mob.getZ(),
                    3, 0.3, 0.2, 0.3, 0.0);
            player.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.VILLAGER_NO,
                    SoundSource.NEUTRAL, 1.0f, 1.0f);
            player.displayClientMessage(Component.translatable("msg.creraces.omamori.refused"), true);
        }
    }

    /** The config's chance plus the villager's reputation bonus. */
    public static double conversionChance(Player player, LivingEntity mob) {
        int reputation = mob instanceof Villager villager ? villager.getPlayerReputation(player) : 0;
        return Mth.clamp(CreRacesConfig.FAITH_CONVERSION_CHANCE.get()
                + CreRacesConfig.FAITH_CONVERSION_REPUTATION_FACTOR.get() * reputation, 0.0, 1.0);
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, @Nullable Level level, @Nonnull List<Component> tooltip,
            @Nonnull TooltipFlag flag) {
        tooltip.add(Component.translatable("item.creraces.omamori.desc").withStyle(ChatFormatting.GRAY));
    }
}
