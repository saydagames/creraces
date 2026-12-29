package mc.sayda.creraces.block.entity;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.block.RunicStructures;
import mc.sayda.creraces.recipe.RunicAltarRecipe;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModRecipes;
import mc.sayda.creraces.world.inventory.RunicAltarMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/** The Runic Altar's eight ingredient slots. A craft uses one of each and one fuel from each pillar. */
@SuppressWarnings("null")
public class RunicAltarBlockEntity extends SingleItemSlotsBlockEntity implements ExtendedMenuProvider {
    /** Particles along each pillar's beam. */
    private static final int BEAM_POINTS = 10;

    public RunicAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RUNIC_ALTAR_ENTITY.get(), pos, state, RunicAltarRecipe.SLOTS);
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    /** The result of the current ingredients and fuel. */
    public ItemStack result() {
        return recipe().map(recipe -> recipe.assemble(input())).orElse(ItemStack.EMPTY);
    }

    /** Always empty on the client, which doesn't get the recipes. */
    private Optional<RunicAltarRecipe> recipe() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return Optional.empty();
        }
        return serverLevel.recipeAccess().getRecipeFor(ModRecipes.RUNIC_ALTAR_TYPE.get(), input(), serverLevel)
                .map(holder -> holder.value());
    }

    private RunicAltarRecipe.Input input() {
        return new RunicAltarRecipe.Input(List.copyOf(items), RunicStructures.altarPillarFuel(level, worldPosition));
    }

    /**
     * Uses up the ingredients and fuel after {@code player} took the result. Returns false if the
     * altar can't craft.
     */
    public boolean craft(Player player) {
        if (recipe().isEmpty()) {
            return false;
        }
        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            // Leaves a bucket behind for a lava bucket
            ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
            removeItem(slot, 1);
            if (remainder != null) {
                ItemStack leftover = remainder.create();
                if (items.get(slot).isEmpty()) {
                    setItem(slot, leftover);
                } else {
                    player.getInventory().placeItemBackInInventory(leftover);
                }
            }
        }
        List<RunicPillarBlockEntity> pillars = RunicStructures.fuelledAltarPillars(level, worldPosition);
        if (level instanceof ServerLevel serverLevel) {
            playCraftEffects(serverLevel, pillars);
        }
        pillars.forEach(RunicPillarBlockEntity::burnFuel);
        return true;
    }

    /** Beams from the pillars, a burst of runes and a chime. */
    private void playCraftEffects(ServerLevel level, List<RunicPillarBlockEntity> pillars) {
        Vec3 altarTop = Vec3.atCenterOf(worldPosition).add(0, 0.6, 0);
        for (RunicPillarBlockEntity pillar : pillars) {
            Vec3 pillarTop = Vec3.atBottomCenterOf(pillar.getBlockPos()).add(0, 2.1, 0);
            for (int i = 0; i <= BEAM_POINTS; i++) {
                Vec3 point = pillarTop.lerp(altarTop, i / (double) BEAM_POINTS);
                level.sendParticles(ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
        level.sendParticles(ParticleTypes.ENCHANT, altarTop.x, altarTop.y + 0.4, altarTop.z, 40, 0.3, 0.3, 0.3, 1.0);
        level.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 0.8f);
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    @Nonnull
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new RunicAltarMenu(syncId, playerInventory, this);
    }
}
