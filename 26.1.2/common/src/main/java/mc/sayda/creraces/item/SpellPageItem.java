package mc.sayda.creraces.item;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.RegistryKind;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellCost;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import mc.sayda.creraces.util.ItemNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/** A page that teaches a spell. The spell is JSON in "Spell", and loot tables can use a premade one with "SpellId". */
@SuppressWarnings("null")
public class SpellPageItem extends Item {
    public SpellPageItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(JsonObject spell) {
        ItemStack stack = new ItemStack(ModItems.SPELL_PAGE.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("Spell", spell.toString());
        ItemNbt.set(stack, tag);
        return stack;
    }

    public static ItemStack createPremade(Identifier id) {
        ItemStack stack = new ItemStack(ModItems.SPELL_PAGE.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("SpellId", id.toString());
        ItemNbt.set(stack, tag);
        return stack;
    }

    /** Whether it can still be written on. */
    public static boolean isEmptyPage(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        return stack.is(ModItems.SPELL_PAGE.get()) && !tag.contains("Spell") && !tag.contains("SpellId");
    }

    /** Null if it's empty or invalid. */
    @Nullable
    public static JsonObject spellOf(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        if (tag.contains("Spell")) {
            try {
                return JsonParser.parseString(tag.getStringOr("Spell", "")).getAsJsonObject();
            } catch (JsonParseException | IllegalStateException e) {
                return null;
            }
        }
        Identifier premade = tag.contains("SpellId") ? Identifier.tryParse(tag.getStringOr("SpellId", "")) : null;
        return premade != null ? SpellcraftingData.current().premadeSpell(premade) : null;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isEmptyPage(stack)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        JsonObject spell = spellOf(stack);
        if (spell == null) {
            player.sendOverlayMessage(Component.translatable("msg.creraces.spell_unreadable")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer serverPlayer && Spellcasting.learn(serverPlayer, spell)) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            ((ServerLevel) level).sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5,
                    player.getZ(), 40, 0.5, 0.5, 0.5, 0.1);
            level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS,
                    1.0f, 1.2f);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public Component getName(ItemStack stack) {
        return isEmptyPage(stack) ? Component.translatable("item.creraces.spell_page.empty") : super.getName(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return spellOf(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        JsonObject json = spellOf(stack);
        if (json == null) {
            tooltip.accept(Component.translatable("tooltip.creraces.spell_page_blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        Spell spell;
        try {
            spell = Spell.fromJson(json, SpellcraftingData.current());
        } catch (JsonParseException | IllegalStateException e) {
            tooltip.accept(Component.translatable("msg.creraces.spell_unreadable").withStyle(ChatFormatting.RED));
            return;
        }
        tooltip.accept(Component.literal(spell.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.accept(Component.translatable("tooltip.creraces.spell_trigger",
                Component.translatable("spellcraft.creraces.trigger." + spell.trigger().type()))
                        .withStyle(ChatFormatting.GRAY));
        if (!(spell.trigger() instanceof Spell.Ritual)) {
            Component conduit = spell.conduit() == null ? Component.translatable("msg.creraces.spell_empty_hand")
                    : SpellCost.entryName(RegistryKind.ITEMS, spell.conduit());
            tooltip.accept(Component.translatable("tooltip.creraces.spell_conduit", conduit)
                    .withStyle(ChatFormatting.GRAY));
        }
        tooltip.accept(Component.translatable("tooltip.creraces.spell_mana", (int) spell.mana())
                .withStyle(ChatFormatting.GRAY));
    }
}
