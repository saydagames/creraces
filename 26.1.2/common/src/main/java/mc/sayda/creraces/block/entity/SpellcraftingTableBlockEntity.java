package mc.sayda.creraces.block.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.item.InkAndQuillItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellCost;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import mc.sayda.creraces.world.inventory.SpellcraftingTableMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.Set;

/** Holds the ink, the empty spell page and the component slots. */
@SuppressWarnings("null")
public class SpellcraftingTableBlockEntity extends BlockEntity implements ExtendedMenuProvider {
    public static final int COMPONENT_SLOTS = 4;
    public static final int INK_SLOT = 0;
    public static final int SCROLL_SLOT = 1;
    public static final int FIRST_AREA_SLOT = 2;
    public static final int FIRST_FUNCTION_SLOT = FIRST_AREA_SLOT + COMPONENT_SLOTS;
    public static final int SIZE = FIRST_FUNCTION_SLOT + COMPONENT_SLOTS;

    private final SimpleContainer inventory = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            SpellcraftingTableBlockEntity.this.setChanged();
        }
    };

    public SpellcraftingTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SPELLCRAFTING_TABLE_ENTITY.get(), pos, state);
    }

    public Container inventory() {
        return inventory;
    }

    /** Drops the contents. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, inventory);
        }
    }

    public static int firstSlot(ComponentKind kind) {
        return kind == ComponentKind.AREA ? FIRST_AREA_SLOT : FIRST_FUNCTION_SLOT;
    }

    /**
     * Writes a spell onto the page if the player could cast it. The JSON names the slot of each
     * component. Uses up the components and one use of ink, or tells the player what is wrong.
     */
    public void writeSpell(ServerPlayer player, JsonObject json) {
        if (!Spellcasting.canUseMagic(player)) {
            refuse(player, Component.translatable("msg.creraces.spell_no_magic"));
            return;
        }
        ItemStack ink = inventory.getItem(INK_SLOT);
        if (!(ink.getItem() instanceof InkAndQuillItem) || !SpellPageItem.isEmptyPage(inventory.getItem(SCROLL_SLOT))) {
            refuse(player, Component.translatable("msg.creraces.spell_needs_materials"));
            return;
        }
        int unlocked = Spellcasting.maxComponents(Spellcasting.book(player));
        Set<Integer> papers = new HashSet<>();
        if (!readPapers(json, ComponentKind.AREA, unlocked, papers)
                || !readPapers(json, ComponentKind.FUNCTION, unlocked, papers)) {
            refuse(player, Component.translatable("msg.creraces.spell_missing_glyph"));
            return;
        }

        SpellcraftingData data = SpellcraftingData.current();
        Spell spell;
        try {
            spell = Spell.fromJson(json, data);
        } catch (JsonParseException | IllegalStateException e) {
            refuse(player, Component.translatable("msg.creraces.spell_unreadable"));
            return;
        }
        SpellCost.Result result = SpellCost.evaluate(spell, data, Spellcasting.limits(player));
        if (!result.problems().isEmpty()) {
            refuse(player, result.problems().get(0));
            return;
        }
        if (!result.castable()) {
            refuse(player, Component.translatable("msg.creraces.spell_too_complex", spell.name(),
                    String.format("%+.1f", result.total())));
            return;
        }

        if (!player.getAbilities().instabuild) {
            papers.forEach(slot -> inventory.removeItem(slot, 1));
            ItemStack used = ink.copy();
            used.setDamageValue(ink.getDamageValue() + 1);
            inventory.setItem(INK_SLOT, used.getDamageValue() >= used.getMaxDamage() ? ItemStack.EMPTY : used);
        }
        inventory.setItem(SCROLL_SLOT, SpellPageItem.create(spell.toJson()));
        player.level().playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f);
        player.sendOverlayMessage(Component.translatable("msg.creraces.spell_written", spell.name())
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /**
     * Replaces the slot numbers in the JSON with the components in them. False if a slot is locked,
     * used twice or holds the wrong kind.
     */
    private boolean readPapers(JsonObject json, ComponentKind kind, int unlocked, Set<Integer> papers) {
        String list = kind == ComponentKind.AREA ? "areas" : "functions";
        JsonArray parts = json.has(list) && json.get(list).isJsonArray() ? json.getAsJsonArray(list) : new JsonArray();
        for (JsonElement element : parts) {
            if (!element.isJsonObject()) {
                return false;
            }
            JsonObject part = element.getAsJsonObject();
            int slot = GsonHelper.getAsInt(part, "slot", -1);
            if (slot < 0 || slot >= Math.min(unlocked, COMPONENT_SLOTS) || !papers.add(firstSlot(kind) + slot)) {
                return false;
            }
            ItemStack held = inventory.getItem(firstSlot(kind) + slot);
            Identifier component = SpellGlyphItem.componentOf(held);
            if (SpellGlyphItem.kindOf(held) != kind || component == null) {
                return false;
            }
            part.remove("slot");
            part.addProperty(kind.id(), component.toString());
        }
        return true;
    }

    private static void refuse(ServerPlayer player, Component message) {
        player.sendSystemMessage(message.copy().withStyle(ChatFormatting.RED));
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.creraces.spellcrafting_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new SpellcraftingTableMenu(syncId, playerInventory, inventory, worldPosition);
    }

    @Override
    protected void saveAdditional(@Nonnull ValueOutput output) {
        super.saveAdditional(output);
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int i = 0; i < SIZE; i++) {
            items.set(i, inventory.getItem(i));
        }
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    protected void loadAdditional(@Nonnull ValueInput input) {
        super.loadAdditional(input);
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        for (int i = 0; i < SIZE; i++) {
            inventory.setItem(i, items.get(i));
        }
    }
}
