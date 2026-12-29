package mc.sayda.creraces.spellcraft;

import com.google.gson.JsonParseException;
import mc.sayda.creraces.ability.AbilityIncidents;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ChannelingManager;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.Resources;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * Casts spells: checks if the player can, channels, takes mana and sacrifices, then runs the
 * actions. Checks everything again after channelling.
 */
@SuppressWarnings("null")
public final class SpellCaster {
    private static final double TAMED_SACRIFICE_RANGE = 8;
    private static final int CHANNEL_PARTICLE_INTERVAL = 4;

    private SpellCaster() {
    }

    /**
     * {@code ritualCenter} is the middle of a ritual's drawing, or null. Rituals don't need a
     * conduit. If the player can't cast it they get a message, and this returns false.
     */
    public static boolean cast(ServerPlayer player, SpellBook.Entry entry, @Nullable BlockPos ritualCenter) {
        Spell spell = checkCastable(player, entry, ritualCenter != null);
        if (spell == null) {
            return false;
        }
        int ticks = (int) Math.round(spell.time() * 20);
        if (ticks <= 0) {
            return finish(player, entry, ritualCenter);
        }
        if (ChannelingManager.isChanneling(player.getUUID())) {
            tell(player, Component.translatable("msg.creraces.spell_busy"));
            return false;
        }
        long doneAt = player.level().getGameTime() + ticks;
        ActionRegistry.RaceAction complete = (caster, target, slot, interactPos) -> finish(player, entry, ritualCenter);
        ActionRegistry.RaceAction whileChanneling = (caster, target, slot, interactPos) -> {
            ((ServerLevel) player.level()).sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.2,
                    player.getZ(), 6, 0.4, 0.5, 0.4, 0.4);
            double secondsLeft = Math.max(0, doneAt - player.level().getGameTime()) / 20.0;
            player.displayClientMessage(Component.translatable("msg.creraces.spell_channeling", spell.name(),
                    String.format("%.1f", secondsLeft)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return true;
        };
        // Without waiting for the first interval
        whileChanneling.execute(player, null, null, ritualCenter);
        ChannelingManager.start(player, ticks, new ChannelingManager.Channel(List.of(complete), List.of(), List.of(),
                List.of(whileChanneling), CHANNEL_PARTICLE_INTERVAL, true, false, null, null, ritualCenter,
                EventContext.NONE));
        return true;
    }

    private static boolean finish(ServerPlayer player, SpellBook.Entry entry, @Nullable BlockPos ritualCenter) {
        Spell spell = checkCastable(player, entry, ritualCenter != null);
        if (spell == null) {
            return false;
        }
        List<ActionRegistry.RaceAction> actions = SpellCompiler.compile(spell, SpellcraftingData.current(),
                ritualCenter != null ? SpellCompiler.Start.BLOCK : SpellCompiler.Start.CASTER);
        if (actions == null) {
            tell(player, Component.translatable("msg.creraces.spell_broken", spell.name()));
            return false;
        }
        payFor(player, spell);
        player.displayClientMessage(Component.translatable("msg.creraces.spell_cast", spell.name())
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        ActionRegistry.runAll(actions, player, null, null, ritualCenter);
        Spellcasting.grantXp(player, spell.mana() * CreRacesConfig.SPELL_XP_PER_MANA.get());
        return true;
    }

    /** Returns null if the player can't cast it now, with a message for most reasons. */
    @Nullable
    private static Spell checkCastable(ServerPlayer player, SpellBook.Entry entry, boolean ritual) {
        if (!AbilityIncidents.canAct(player)) {
            return null;
        }
        if (!Spellcasting.canUseMagic(player)) {
            tell(player, Component.translatable("msg.creraces.spell_no_magic"));
            return null;
        }
        SpellcraftingData data = SpellcraftingData.current();
        Spell spell;
        try {
            spell = entry.spell(data);
        } catch (JsonParseException | IllegalStateException e) {
            tell(player, Component.translatable("msg.creraces.spell_broken", entry.name()));
            return null;
        }
        SpellCost.Result result = SpellCost.evaluate(spell, data, Spellcasting.limits(player));
        if (!result.problems().isEmpty()) {
            tell(player, Component.translatable("msg.creraces.spell_illegal", spell.name(), result.problems().get(0)));
            return null;
        }
        if (!result.castable()) {
            tell(player, Component.translatable("msg.creraces.spell_too_complex", spell.name(),
                    String.format("%+.1f", result.total())));
            return null;
        }
        if (!ritual && !holdsConduit(player, spell.conduit())) {
            Component conduit = spell.conduit() == null ? Component.translatable("msg.creraces.spell_empty_hand")
                    : SpellCost.entryName(RegistryKind.ITEMS, spell.conduit());
            tell(player, Component.translatable("msg.creraces.spell_needs_conduit", spell.name(), conduit));
            return null;
        }
        if (Resources.get("mana").read(player) < spell.mana()) {
            tell(player, Component.translatable("msg.creraces.spell_no_mana", spell.name()));
            return null;
        }
        for (Spell.Sacrifice sacrifice : spell.sacrifices()) {
            if (!canSacrifice(player, sacrifice)) {
                tell(player, Component.translatable("msg.creraces.spell_no_sacrifice", spell.name()));
                return null;
            }
        }
        return spell;
    }

    public static boolean holdsConduit(Player player, @Nullable ResourceLocation conduit) {
        ItemStack held = player.getMainHandItem();
        return conduit == null ? held.isEmpty() : BuiltInRegistries.ITEM.getKey(held.getItem()).equals(conduit);
    }

    private static boolean canSacrifice(ServerPlayer player, Spell.Sacrifice sacrifice) {
        return switch (sacrifice.kind()) {
            // Can't kill the caster
            case HEALTH -> player.getHealth() > sacrifice.amount();
            case HUNGER -> player.getFoodData().getFoodLevel() >= sacrifice.amount();
            case EXPERIENCE -> player.experienceLevel >= sacrifice.amount();
            case ITEM -> player.isCreative() || countItems(player, sacrifice.id()) >= sacrifice.amount();
            case TAMED -> findTamed(player, sacrifice.id()).isPresent();
        };
    }

    private static void payFor(ServerPlayer player, Spell spell) {
        Resources.Resource mana = Resources.get("mana");
        mana.write(player, mana.read(player) - spell.mana());
        for (Spell.Sacrifice sacrifice : spell.sacrifices()) {
            switch (sacrifice.kind()) {
                case HEALTH -> player.setHealth(player.getHealth() - sacrifice.amount());
                case HUNGER -> {
                    FoodData food = player.getFoodData();
                    food.setFoodLevel(food.getFoodLevel() - sacrifice.amount());
                    // Saturation can't be above the food level
                    food.setSaturation(Math.min(food.getSaturationLevel(), food.getFoodLevel()));
                }
                case EXPERIENCE -> player.giveExperienceLevels(-sacrifice.amount());
                case ITEM -> {
                    if (!player.isCreative()) {
                        player.getInventory().clearOrCountMatchingItems(stack -> isItem(stack, sacrifice.id()),
                                sacrifice.amount(), player.inventoryMenu.getCraftSlots());
                    }
                }
                case TAMED -> findTamed(player, sacrifice.id()).ifPresent(animal -> {
                    ((ServerLevel) player.level()).sendParticles(ParticleTypes.SOUL, animal.getX(), animal.getY(0.5),
                            animal.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
                    animal.kill();
                });
            }
        }
    }

    private static int countItems(ServerPlayer player, @Nullable ResourceLocation item) {
        return player.getInventory().clearOrCountMatchingItems(stack -> isItem(stack, item), 0,
                player.inventoryMenu.getCraftSlots());
    }

    private static boolean isItem(ItemStack stack, @Nullable ResourceLocation item) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(item);
    }

    /** A tamed animal of the player nearby. */
    private static Optional<LivingEntity> findTamed(ServerPlayer player, @Nullable ResourceLocation type) {
        return player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(TAMED_SACRIFICE_RANGE),
                entity -> entity instanceof OwnableEntity owned && player.getUUID().equals(owned.getOwnerUUID())
                        && BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(type))
                .stream().findFirst();
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), true);
    }
}
