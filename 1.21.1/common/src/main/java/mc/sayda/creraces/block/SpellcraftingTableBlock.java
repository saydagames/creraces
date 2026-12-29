package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.block.entity.SpellcraftingTableBlockEntity;
import mc.sayda.creraces.spellcraft.Spellcasting;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/** Where mana races design spells. Writing one uses up its components and some ink. */
@SuppressWarnings("null")
public class SpellcraftingTableBlock extends BaseEntityBlock {
    public static final MapCodec<SpellcraftingTableBlock> CODEC = simpleCodec(SpellcraftingTableBlock::new);

    public SpellcraftingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends SpellcraftingTableBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!Spellcasting.canUseMagic(player)) {
            if (level.isClientSide()) {
                player.displayClientMessage(Component.translatable("msg.creraces.spell_no_magic")
                        .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof SpellcraftingTableBlockEntity table) {
            MenuRegistry.openExtendedMenu(serverPlayer, table);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof SpellcraftingTableBlockEntity table) {
            Containers.dropContents(level, pos, table.inventory());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpellcraftingTableBlockEntity(pos, state);
    }
}
