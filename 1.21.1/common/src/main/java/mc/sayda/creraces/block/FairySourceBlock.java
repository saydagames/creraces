package mc.sayda.creraces.block;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.recipe.FairySourceRecipe;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

@SuppressWarnings("null")
public class FairySourceBlock extends LiquidBlock {

    public FairySourceBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    /** Only when fairy_source_pickup_enabled is on. */
    @Override
    public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        return CreRacesConfig.FAIRY_SOURCE_PICKUP_ENABLED.get()
                ? super.pickupBlock(player, level, pos, state)
                : ItemStack.EMPTY;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide()) return;

        // Fairy source recipes, like sugar into fairy dust. This runs for every fluid block the
        // item touches, so it may be converted already
        if (entity instanceof ItemEntity item && !item.isRemoved()) {
            ItemStack stack = item.getItem();
            Optional<RecipeHolder<FairySourceRecipe>> recipe = level.getRecipeManager()
                    .getAllRecipesFor(ModRecipes.FAIRY_SOURCE_TYPE.get())
                    .stream()
                    .filter(r -> r.value().getIngredient().test(stack))
                    .findFirst();

            if (recipe.isPresent()) {
                ItemStack result = recipe.get().value().craft(stack);
                // The result can be more than one stack
                while (!result.isEmpty()) {
                    ItemEntity output = new ItemEntity(level, item.getX(), item.getY(), item.getZ(),
                            result.split(result.getMaxStackSize()));
                    output.setPickUpDelay(20);
                    level.addFreshEntity(output);
                }
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            item.getX(), item.getY() + 0.2, item.getZ(),
                            12, 0.25, 0.25, 0.25, 0.05);
                }
                item.discard();
                return;
            }
        }

        // At most once every 2 seconds per entity
        if (entity instanceof LivingEntity living && entity.tickCount % 40 == 0) {
            living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, false, false, false));

            living.removeEffect(ModMobEffects.BROKEN_WINGS);
        }
    }
}
