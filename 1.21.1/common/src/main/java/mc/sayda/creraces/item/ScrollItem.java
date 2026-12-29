package mc.sayda.creraces.item;

import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.ClientAccess;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.util.ItemNbt;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

public class ScrollItem extends Item {

    public ScrollItem(Properties properties) {
        super(properties);
    }

    /** Null if it's empty. */
    @Nullable
    public static ResourceLocation abilityOf(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        return tag.contains("Ability") ? ResourceLocation.tryParse(tag.getString("Ability")) : null;
    }

    public static boolean isEmptyScroll(ItemStack stack) {
        return stack.getItem() instanceof ScrollItem && !ItemNbt.get(stack).contains("Ability");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            CompoundTag tag = ItemNbt.get(stack);
            ResourceLocation abilityId = tag.contains("Ability")
                    ? ResourceLocation.tryParse(tag.getString("Ability"))
                    : null;
            Ability ability = abilityId != null ? AbilityRegistry.get(abilityId) : null;

            if (ability != null) {
                ServerPlayer serverPlayer = (ServerPlayer) player;
                int scrollLevel = tag.contains("Level") ? tag.getInt("Level") : 1;
                DataUtils.getVariables(serverPlayer).ifPresent(
                        vars -> tryLearn(serverPlayer, vars, stack, ability, abilityId, scrollLevel));
            } else {
                player.sendSystemMessage(
                        Component.translatable("msg.creraces.ability_invalid").withStyle(ChatFormatting.RED));
            }
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void tryLearn(ServerPlayer player, IPlayerVariables vars, ItemStack stack, Ability ability,
            ResourceLocation abilityId, int scrollLevel) {
        List<ResourceLocation> allowed = ability.allowedRaces();
        if (!allowed.isEmpty()) {
            boolean isAllowed = allowed.stream().anyMatch(rId -> RaceUtils.matchesRace(player, rId));
            if (!isAllowed) {
                List<ResourceLocation> loaded = loadedRaces(ability);
                MutableComponent message = loaded.isEmpty()
                        ? Component.translatable("msg.creraces.ability_no_loaded_race")
                        : Component.translatable("msg.creraces.race_restricted",
                                loaded.stream().map(ScrollItem::raceDisplayName).collect(Collectors.joining(", ")));
                player.sendSystemMessage(message.withStyle(ChatFormatting.RED));
                return;
            }
        }

        boolean wasAlreadyLearned = vars.isAbilityUnlocked(abilityId);
        if (wasAlreadyLearned && vars.getAbilityLevel(abilityId) >= scrollLevel) {
            player.sendSystemMessage(
                    Component.translatable("msg.creraces.ability_already_learned").withStyle(ChatFormatting.YELLOW));
            return;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        vars.unlockAbility(abilityId);
        vars.setAbilityLevel(abilityId, scrollLevel);

        MutableComponent learnedMsg = wasAlreadyLearned
                ? Component.translatable("msg.creraces.ability_upgraded", ability.name().getString(), scrollLevel)
                : Component.translatable("msg.creraces.ability_learned", ability.name().getString());
        player.sendSystemMessage(learnedMsg.withStyle(ChatFormatting.GREEN));
        playLearnEffects(player);
    }

    private static void playLearnEffects(ServerPlayer player) {
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    player.getX(), player.getY() + 1.5, player.getZ(),
                    50, 0.5, 0.5, 0.5, 0.1);
            serverLevel.sendParticles(ParticleTypes.ENCHANTED_HIT,
                    player.getX(), player.getY() + 1.2, player.getZ(),
                    20, 0.3, 0.3, 0.3, 0.1);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag isAdvanced) {
        CompoundTag tag = ItemNbt.get(stack);
        if (tag.contains("Ability")) {
            ResourceLocation abilityId = ResourceLocation.tryParse(tag.getString("Ability"));
            Ability ability = abilityId != null ? AbilityRegistry.get(abilityId) : null;
            if (ability != null) {
                tooltipComponents.add(Component.translatable("tooltip.creraces.scroll_ability", ability.name())
                        .withStyle(ChatFormatting.GRAY));
                // TooltipContext has no level. Null on the server
                Player localPlayer = ClientAccess.getPlayer();
                addRaceRestrictionLine(ability, localPlayer, tooltipComponents);
            } else {
                tooltipComponents.add(Component.translatable("tooltip.creraces.scroll_unknown_ability",
                        String.valueOf(abilityId)).withStyle(ChatFormatting.RED));
            }
        }
        super.appendHoverText(stack, context, tooltipComponents, isAdvanced);
    }

    /** Lists the races that can learn the ability, green if the player is one of them, otherwise red. */
    private static void addRaceRestrictionLine(Ability ability, @Nullable Player localPlayer, List<Component> tooltip) {
        if (ability.allowedRaces().isEmpty()) {
            return;
        }
        List<ResourceLocation> allowed = loadedRaces(ability);
        if (allowed.isEmpty()) {
            tooltip.add(Component.translatable("msg.creraces.ability_no_loaded_race").withStyle(ChatFormatting.RED));
            return;
        }

        MutableComponent raceList = Component.literal("(").withStyle(ChatFormatting.DARK_GRAY);
        for (int i = 0; i < allowed.size(); i++) {
            ResourceLocation rId = allowed.get(i);
            ChatFormatting color = localPlayer != null && RaceUtils.matchesRace(localPlayer, rId)
                    ? ChatFormatting.GREEN : ChatFormatting.RED;
            raceList.append(Component.literal(raceDisplayName(rId)).withStyle(color));
            if (i < allowed.size() - 1) {
                raceList.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        raceList.append(Component.literal(")").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(raceList);
    }

    /** The ability's categories and races, without races that aren't loaded. */
    private static List<ResourceLocation> loadedRaces(Ability ability) {
        return ability.allowedRaces().stream()
                .filter(rId -> categoryName(rId) != null || RaceRegistry.get(rId) != null)
                .toList();
    }

    /** The name of a category (see RaceUtils.CATEGORY_SPIRIT), or null. */
    @Nullable
    private static String categoryName(ResourceLocation rId) {
        if (rId.equals(RaceUtils.CATEGORY_SPIRIT)) return "Spirit";
        if (rId.equals(RaceUtils.CATEGORY_MINI)) return "Mini";
        if (rId.equals(RaceUtils.CATEGORY_LARGE)) return "Large";
        if (rId.equals(RaceUtils.CATEGORY_AQUATIC)) return "Aquatic";
        if (rId.equals(RaceUtils.CATEGORY_UNDEAD)) return "Undead";
        if (rId.equals(RaceUtils.CATEGORY_ARTHROPOD)) return "Arthropod";
        return null;
    }

    private static String raceDisplayName(ResourceLocation rId) {
        String category = categoryName(rId);
        if (category != null) return category;
        Race race = RaceRegistry.get(rId);
        return race != null ? race.name().getString() : rId.getPath();
    }

    public static ItemStack create(ResourceLocation abilityId, int level) {
        ItemStack stack = new ItemStack(ModItems.ABILITY_SCROLL.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("Ability", abilityId.toString());
        tag.putInt("Level", level);
        ItemNbt.set(stack, tag);
        return stack;
    }

    public static ItemStack create(ResourceLocation abilityId) {
        return create(abilityId, 1);
    }

    public static int getLevel(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        return tag.contains("Level") ? tag.getInt("Level") : 0;
    }
}
