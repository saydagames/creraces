package mc.sayda.creraces.block.entity;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.RunicControlPanelBlock;
import mc.sayda.creraces.block.RunicRitual;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.recipe.RunicRitualRecipe;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.world.inventory.RunicControlPanelMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Holds the relic and fuel and runs the ritual. The items are used up at the end. If a ritual is
 * interrupted, only the fuel burnt so far is lost.
 */
@SuppressWarnings("null")
public class RunicControlPanelBlockEntity extends SingleItemSlotsBlockEntity implements WorldlyContainer,
        ExtendedMenuProvider {
    private static final int[] HOPPER_SLOTS =
            { RunicRitual.RELIC_SLOT, RunicRitual.ARCANE_SLOT, RunicRitual.SOUL_SLOT };
    /** How far away players are told why a ritual stopped. */
    private static final double TELL_RANGE = 24;

    // Null while no ritual is running
    @Nullable
    private ResourceLocation race;
    private int progress;

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case RunicControlPanelMenu.RUNNING -> running() ? 1 : 0;
                case RunicControlPanelMenu.PROGRESS -> progress;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return RunicControlPanelMenu.DATA_COUNT;
        }
    };

    public RunicControlPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RUNIC_CONTROL_PANEL_ENTITY.get(), pos, state, RunicRitual.PANEL_SLOTS);
    }

    public ContainerData menuData() {
        return menuData;
    }

    public boolean running() {
        return race != null;
    }

    /** Returns false if something is missing. */
    public boolean begin() {
        if (!(level instanceof ServerLevel serverLevel) || running()) {
            return false;
        }
        RunicRitual.Check check = RunicRitual.check(level, worldPosition, this);
        if (!check.ready()) {
            level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
            return false;
        }
        race = check.recipe().race();
        progress = 0;
        setRunning(true);
        RunicRitual.Circle circle = RunicRitual.circleOf(level, worldPosition);
        serverLevel.playSound(null, circle.stone(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5f, 0.8f);
        setChanged();
        return true;
    }

    public static void serverTick(ServerLevel level, BlockPos pos, BlockState state,
            RunicControlPanelBlockEntity panel) {
        if (panel.running()) {
            panel.ritualTick(level);
        }
    }

    private void ritualTick(ServerLevel level) {
        RunicRitual.Circle circle = RunicRitual.circleOf(level, worldPosition);
        if (circle == null || !circle.complete(level)) {
            breakOff(level, circle, "circle");
            return;
        }
        RunicRitualRecipe recipe = RunicRitual.recipe(level, RunicRitual.towerStacks(level, circle));
        if (recipe == null || !recipe.race().equals(race)) {
            breakOff(level, circle, "towers");
            return;
        }
        if (!recipe.relic().test(getItem(RunicRitual.RELIC_SLOT))) {
            breakOff(level, circle, "relic");
            return;
        }
        progress++;
        burnFuel(RunicRitual.ARCANE_SLOT);
        burnFuel(RunicRitual.SOUL_SLOT);
        streamRunes(level, circle);
        if (progress >= RunicRitual.DURATION) {
            finish(level, circle);
        }
        setChanged();
    }

    /** Lowers the bottle so that it is empty when the ritual ends. */
    private void burnFuel(int slot) {
        ItemStack bottle = getItem(slot);
        if (!RunicRitual.bottleOf(bottle, RunicRitual.fuelOf(slot))) {
            return;
        }
        int due = bottle.getMaxDamage() * progress / RunicRitual.DURATION;
        if (due >= bottle.getMaxDamage()) {
            setItem(slot, new ItemStack(Items.GLASS_BOTTLE));
        } else if (due > bottle.getDamageValue()) {
            bottle.setDamageValue(due);
            contentsChanged(slot);
        }
    }

    /** Runes flow in from the enhancers and a column of light grows. */
    private void streamRunes(ServerLevel level, RunicRitual.Circle circle) {
        Vec3 stone = Vec3.atBottomCenterOf(circle.stone()).add(0, 0.6, 0);
        if (progress % 2 == 0) {
            for (BlockPos tower : circle.towers()) {
                Vec3 from = Vec3.atBottomCenterOf(tower).add(0, 1.5, 0).subtract(stone);
                // With count 0 the offset is used as motion, and enchant particles fly back to where they were sent
                level.sendParticles(ParticleTypes.ENCHANT, stone.x, stone.y, stone.z, 0, from.x, from.y, from.z, 1.0);
            }
        }
        int sparks = 1 + progress * 4 / RunicRitual.DURATION;
        level.sendParticles(ParticleTypes.END_ROD, stone.x, stone.y, stone.z, sparks, 0.25, 0.1, 0.25, 0.03);
        if (progress % 40 == 0) {
            level.playSound(null, circle.stone(), SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.5f,
                    0.8f + progress * 0.4f / RunicRitual.DURATION);
        }
    }

    private void finish(ServerLevel level, RunicRitual.Circle circle) {
        ServerPlayer player = RunicRitual.playerOn(level, circle.stone());
        if (player == null) {
            breakOff(level, circle, "nobody");
            return;
        }
        ResourceLocation becomes = race;
        if (DataUtils.getVariables(player).map(vars -> becomes.equals(vars.getRace())).orElse(false)) {
            breakOff(level, circle, "same_race");
            return;
        }
        for (BlockPos tower : circle.towers()) {
            if (level.getBlockEntity(tower) instanceof RunicEnhancerBlockEntity enhancer
                    && !enhancer.held().isEmpty()) {
                enhancer.useUp();
            }
        }
        removeItem(RunicRitual.RELIC_SLOT, 1);
        stop();
        RaceIncidents.transformPlayer(player, becomes);
        level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 60,
                0.5, 1.0, 0.5, 0.4);
        Race newRace = RaceRegistry.get(becomes);
        player.displayClientMessage(Component.translatable("ritual.creraces.changed",
                newRace != null ? newRace.name() : Component.literal(becomes.toString())), true);
    }

    /** Stops the ritual and tells nearby players why. */
    private void breakOff(ServerLevel level, @Nullable RunicRitual.Circle circle, String reason) {
        stop();
        BlockPos where = circle != null ? circle.stone() : worldPosition;
        level.playSound(null, where, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.5f, 1.0f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, where.getX() + 0.5, where.getY() + 1, where.getZ() + 0.5, 20,
                0.4, 0.4, 0.4, 0.02);
        Component message = Component.translatable("ritual.creraces.broke_off." + reason);
        List<ServerPlayer> near = level.getPlayers(
                player -> player.distanceToSqr(where.getCenter()) < TELL_RANGE * TELL_RANGE);
        near.forEach(player -> player.displayClientMessage(message, true));
    }

    private void stop() {
        race = null;
        progress = 0;
        setRunning(false);
        setChanged();
    }

    private void setRunning(boolean running) {
        BlockState state = getBlockState();
        if (level != null && state.getValue(RunicControlPanelBlock.RUNNING) != running) {
            level.setBlock(worldPosition, state.setValue(RunicControlPanelBlock.RUNNING, running), Block.UPDATE_ALL);
        }
    }

    /** Relics in the relic slot, matching bottles in the fuel slots. */
    public static boolean fits(int slot, ItemStack stack) {
        EssenceType fuel = RunicRitual.fuelOf(slot);
        return fuel != null ? RunicRitual.bottleOf(stack, fuel) : stack.is(RunicRitualRecipe.RELICS);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !running() && fits(slot, stack);
    }

    @Override
    @Nonnull
    public int[] getSlotsForFace(@Nonnull Direction side) {
        return HOPPER_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @Nonnull ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    /** Hoppers can only take out empty glass bottles. */
    @Override
    public boolean canTakeItemThroughFace(int slot, @Nonnull ItemStack stack, @Nonnull Direction side) {
        return !running() && stack.is(Items.GLASS_BOTTLE);
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    @Nonnull
    public Component getDisplayName() {
        return Component.translatable("container.creraces.runic_control_panel");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new RunicControlPanelMenu(syncId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (race != null) {
            tag.putString("Race", race.toString());
            tag.putInt("Progress", progress);
        }
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        race = tag.contains("Race") ? ResourceLocation.tryParse(tag.getString("Race")) : null;
        progress = tag.getInt("Progress");
    }
}
