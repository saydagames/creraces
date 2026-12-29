package mc.sayda.creraces.block.entity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.authlib.GameProfile;
import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.SpellStoneBlock;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.AreaDefinition;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellCompiler;
import mc.sayda.creraces.spellcraft.SpellCost;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import mc.sayda.creraces.team.RaceTeamManager;
import mc.sayda.creraces.util.EssenceBeltHelper;
import mc.sayda.creraces.util.PlatformServices;
import mc.sayda.creraces.world.inventory.SpellStoneMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Holds the spell page, the Arcane Essence Bottle, the triggers and who may use the stone.
 * <p>Spells are cast by a stand-in player with the owner's name and race team, looking out of the
 * stone's face. A cast costs one use of the bottle per 50 mana, at least one.
 */
@SuppressWarnings("null")
public class SpellStoneBlockEntity extends SingleItemSlotsBlockEntity implements WorldlyContainer,
        ExtendedMenuProvider {
    public static final int PAGE_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int SIZE = 2;
    /** Mana per use of an Arcane Essence Bottle. */
    public static final double MANA_PER_USE = 50;
    /** Ticks between casts. */
    private static final int COOLDOWN_TICKS = 20;
    /** From the centre to the stand-in's eyes, just past the face. */
    private static final double EYE_DISTANCE = 0.55;
    /** Hoppers can't take the page. */
    private static final int[] HOPPER_SLOTS = { FUEL_SLOT };

    public enum Trigger {
        STEP, CLICK, BREAK, REDSTONE;

        public int bit() {
            return 1 << ordinal();
        }

        public String key() {
            return "gui.creraces.spell_stone.trigger." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Who can trigger the stone. Redstone always can. */
    public enum Access {
        ANYONE, TEAM, OWNER;

        public String key() {
            return "gui.creraces.spell_stone.access." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** Whether the stored spell can be cast, or why not. */
    public enum Status {
        EMPTY, READY, UNREADABLE, RITUAL, SACRIFICES, NEEDS_CASTER, CANNOT_CAST, TOO_COSTLY;

        public String key() {
            return "gui.creraces.spell_stone.status." + name().toLowerCase(Locale.ROOT);
        }
    }

    @Nullable
    private UUID owner;
    private String ownerName = "";
    private int triggers = Trigger.CLICK.bit();
    private Access access = Access.ANYONE;
    private Status status = Status.EMPTY;
    private int usesPerCast;
    private long readyAt;

    // Read live, so an open menu stays up to date
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case SpellStoneMenu.TRIGGERS -> triggers;
                case SpellStoneMenu.ACCESS -> access.ordinal();
                case SpellStoneMenu.STATUS -> status.ordinal();
                case SpellStoneMenu.USES -> usesPerCast;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return SpellStoneMenu.DATA_COUNT;
        }
    };

    public SpellStoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SPELL_STONE_ENTITY.get(), pos, state, SIZE);
    }

    public static boolean isPage(ItemStack stack) {
        return stack.is(ModItems.SPELL_PAGE.get()) && SpellPageItem.spellOf(stack) != null;
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.is(EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get());
    }

    /** One per 50 mana, rounded, at least one. */
    public static int usesFor(double mana) {
        return Math.max(1, (int) Math.round(mana / MANA_PER_USE));
    }

    public ContainerData menuData() {
        return menuData;
    }

    public boolean isOn(Trigger trigger) {
        return (triggers & trigger.bit()) != 0;
    }

    public void toggle(Trigger trigger) {
        triggers ^= trigger.bit();
        setChanged();
    }

    public void cycleAccess() {
        access = Access.values()[(access.ordinal() + 1) % Access.values().length];
        setChanged();
    }

    public Status status() {
        return status;
    }

    public int usesPerCast() {
        return usesPerCast;
    }

    public String ownerName() {
        return ownerName;
    }

    /** Makes {@code loader} the owner. They must be able to cast the spell themselves. */
    public void pageLoadedBy(ServerPlayer loader) {
        owner = loader.getUUID();
        ownerName = loader.getGameProfile().name();
        status = check(loader);
        setChanged();
    }

    private Status check(ServerPlayer loader) {
        JsonObject json = SpellPageItem.spellOf(items.get(PAGE_SLOT));
        if (json == null) {
            return Status.UNREADABLE;
        }
        SpellcraftingData data = SpellcraftingData.current();
        Spell spell;
        try {
            spell = Spell.fromJson(json, data);
        } catch (JsonParseException | IllegalStateException e) {
            return Status.UNREADABLE;
        }
        usesPerCast = usesFor(spell.mana());
        if (spell.trigger() instanceof Spell.Ritual) {
            return Status.RITUAL;
        }
        if (!spell.sacrifices().isEmpty()) {
            return Status.SACRIFICES;
        }
        for (Spell.AreaPart part : spell.areas()) {
            AreaDefinition area = data.area(part.area());
            if (area != null && area.needsCaster()) {
                return Status.NEEDS_CASTER;
            }
        }
        if (usesPerCast > fuelCapacity()) {
            return Status.TOO_COSTLY;
        }
        SpellCost.Result cost = SpellCost.evaluate(spell, data, Spellcasting.limits(loader));
        if (!Spellcasting.canUseMagic(loader) || !cost.problems().isEmpty() || !cost.castable()) {
            return Status.CANNOT_CAST;
        }
        return Status.READY;
    }

    /** Uses in a full bottle. */
    private static int fuelCapacity() {
        return EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get().getDefaultInstance().getMaxDamage();
    }

    /** The owner, their race team and operators, or anyone while the stone is empty. */
    public boolean mayEdit(Player player) {
        return items.get(PAGE_SLOT).isEmpty() || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || isOwnerOrTeammate(player);
    }

    /** {@code by} is null for redstone, which always may. */
    private boolean mayUse(@Nullable Entity by) {
        if (by == null || access == Access.ANYONE) {
            return true;
        }
        // Mobs only trigger stones that are open to everyone
        if (!(by instanceof Player player)) {
            return false;
        }
        return access == Access.OWNER ? player.getUUID().equals(owner) : isOwnerOrTeammate(player);
    }

    private boolean isOwnerOrTeammate(Player player) {
        if (owner == null) {
            return false;
        }
        return owner.equals(player.getUUID()) || RaceTeamManager.teamOf(owner)
                .map(team -> team.getMembers().contains(player.getUUID())).orElse(false);
    }

    /** Casts the stored spell if everything allows it. {@code by} is null for redstone. Returns whether it cast. */
    public boolean trigger(Trigger trigger, @Nullable Entity by) {
        if (!(level instanceof ServerLevel serverLevel) || !isOn(trigger) || level.getGameTime() < readyAt) {
            return false;
        }
        // Stepping would repeat the message every tick
        Player told = trigger != Trigger.STEP && by instanceof Player player ? player : null;
        if (!mayUse(by)) {
            tell(told, Component.translatable("msg.creraces.spell_stone_not_yours", ownerName));
            return false;
        }
        if (status != Status.READY) {
            tell(told, Component.translatable(status.key(), usesPerCast));
            return false;
        }
        if (EssenceBeltHelper.countInContainer(this, EssenceType.ARCANE) < usesPerCast) {
            tell(told, Component.translatable("msg.creraces.spell_stone_no_fuel", usesPerCast));
            return false;
        }
        List<ActionRegistry.RaceAction> actions = compile();
        ServerPlayer caster = standIn(serverLevel);
        if (actions == null || caster == null) {
            tell(told, Component.translatable(Status.UNREADABLE.key()));
            return false;
        }
        EssenceBeltHelper.drainFromContainer(this, EssenceType.ARCANE, usesPerCast);
        readyAt = level.getGameTime() + COOLDOWN_TICKS;
        ActionRegistry.runAll(actions, caster, null, null, worldPosition);
        return true;
    }

    /** Compiled again each time, the spellcrafting data may have been reloaded. */
    @Nullable
    private List<ActionRegistry.RaceAction> compile() {
        JsonObject json = SpellPageItem.spellOf(items.get(PAGE_SLOT));
        if (json == null) {
            return null;
        }
        SpellcraftingData data = SpellcraftingData.current();
        try {
            return SpellCompiler.compile(Spell.fromJson(json, data), data, SpellCompiler.Start.EYES);
        } catch (JsonParseException | IllegalStateException e) {
            return null;
        }
    }

    /** The player the stone casts as. Null without an owner, or if the loader has no fake players. */
    @Nullable
    private ServerPlayer standIn(ServerLevel level) {
        if (owner == null) {
            return null;
        }
        ServerPlayer standIn = PlatformServices.fakePlayer.apply(level, new GameProfile(owner, ownerName));
        if (standIn == null) {
            return null;
        }
        Direction facing = getBlockState().getValue(SpellStoneBlock.FACING);
        Vec3 eyes = Vec3.atCenterOf(worldPosition).add(facing.getUnitVec3().scale(EYE_DISTANCE));
        // South if the stone faces up or down
        float yaw = facing.getAxis().isHorizontal() ? facing.toYRot() : 0;
        float pitch = facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0;
        standIn.snapTo(eyes.x, eyes.y - standIn.getEyeHeight(), eyes.z, yaw, pitch);
        standIn.setYHeadRot(yaw);
        standIn.yHeadRotO = yaw;
        UUID team = RaceTeamManager.teamOf(owner).map(RaceTeamManager.RaceTeam::getId).orElse(null);
        DataUtils.getVariables(standIn).ifPresent(vars -> vars.setTeamId(team));
        return standIn;
    }

    private static void tell(@Nullable Player player, Component message) {
        if (player != null) {
            player.sendOverlayMessage(message.copy().withStyle(ChatFormatting.RED));
        }
    }

    /** Without a page there is nothing to cast. */
    @Override
    protected void contentsChanged(int slot) {
        if (slot == PAGE_SLOT && items.get(PAGE_SLOT).isEmpty()) {
            status = Status.EMPTY;
            usesPerCast = 0;
        }
        super.contentsChanged(slot);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == FUEL_SLOT ? isFuel(stack) : isPage(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return HOPPER_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == FUEL_SLOT && isFuel(stack);
    }

    /** Hoppers can only take out empty glass bottles. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == FUEL_SLOT && stack.is(Items.GLASS_BOTTLE);
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.creraces.spell_stone");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new SpellStoneMenu(syncId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@Nonnull ValueOutput output) {
        super.saveAdditional(output);
        if (owner != null) {
            output.store("Owner", UUIDUtil.CODEC, owner);
            output.putString("OwnerName", ownerName);
        }
        output.putInt("Triggers", triggers);
        output.putString("Access", access.name());
        output.putString("Status", status.name());
        output.putInt("UsesPerCast", usesPerCast);
    }

    @Override
    protected void loadAdditional(@Nonnull ValueInput input) {
        super.loadAdditional(input);
        owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
        ownerName = input.getStringOr("OwnerName", "");
        triggers = input.getIntOr("Triggers", Trigger.CLICK.bit());
        access = named(Access.class, input.getStringOr("Access", ""), Access.ANYONE);
        status = named(Status.class, input.getStringOr("Status", ""), Status.EMPTY);
        usesPerCast = input.getIntOr("UsesPerCast", 0);
    }

    private static <E extends Enum<E>> E named(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
