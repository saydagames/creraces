package mc.sayda.creraces.block;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.entity.RunicEnhancerBlockEntity;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.item.EssenceBottleItem;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.recipe.RuneRing;
import mc.sayda.creraces.recipe.RunicRitualRecipe;
import mc.sayda.creraces.recipe.SyncedRecipes;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The ritual that changes a player's race. The items in the eight enhancers, as seen from the
 * panel, pick the RunicRitualRecipe. It uses up a relic and drains an Arcane and a Soul Essence
 * Bottle.
 */
@SuppressWarnings("null")
public final class RunicRitual {
    /** Blocks between the panel and the stepping stone. */
    public static final int PANEL_DISTANCE = 7;
    /** In ticks. */
    public static final int DURATION = 200;
    public static final int RELIC_SLOT = 0;
    public static final int ARCANE_SLOT = 1;
    public static final int SOUL_SLOT = 2;
    public static final int PANEL_SLOTS = 3;

    /** What stops a ritual from starting, in the order the screen lists them. */
    public enum Problem {
        DISABLED, NO_CIRCLE, NO_RECIPE, NO_RELIC, NO_FUEL;

        public String translationKey() {
            return "gui.creraces.runic_control_panel." + name().toLowerCase(Locale.ROOT);
        }
    }

    /** The recipe the enhancers make, if any, and what is missing. */
    public record Check(Set<Problem> problems, @Nullable RunicRitualRecipe recipe) {
        public boolean ready() {
            return problems.isEmpty();
        }
    }

    /** A ritual circle. {@code panelSide} is the panel's side of the stepping stone. */
    public record Circle(BlockPos stone, Direction panelSide) {
        /** The eight enhancers in RuneRing order. The bottom row is the side nearest the panel. */
        public List<BlockPos> towers() {
            Direction right = panelSide.getOpposite().getClockWise();
            List<BlockPos> towers = new ArrayList<>(RuneRing.SPOTS);
            for (int[] spot : RuneRing.LAYOUT) {
                int across = spot[0] - 1;
                int toPanel = spot[1] - 1;
                // Four blocks out on the sides, three by three on the diagonals
                int distance = across != 0 && toPanel != 0 ? 3 : 4;
                towers.add(stone.relative(right, across * distance).relative(panelSide, toPanel * distance));
            }
            return towers;
        }

        public boolean complete(BlockGetter level) {
            return RunicStructures.ritualCircleComplete(level, stone);
        }
    }

    private RunicRitual() {
    }

    /** The circle for the panel at {@code panel}, if there is a stepping stone in the right place. */
    @Nullable
    public static Circle circleOf(BlockGetter level, BlockPos panel) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos stone = panel.relative(side.getOpposite(), PANEL_DISTANCE);
            if (level.getBlockState(stone).getBlock() instanceof RunicSteppingStoneBlock) {
                return new Circle(stone, side);
            }
        }
        return null;
    }

    /** The enhancers' items in RuneRing order. */
    public static List<ItemStack> towerStacks(BlockGetter level, Circle circle) {
        List<ItemStack> stacks = new ArrayList<>(RuneRing.SPOTS);
        for (BlockPos tower : circle.towers()) {
            stacks.add(level.getBlockEntity(tower) instanceof RunicEnhancerBlockEntity enhancer
                    ? enhancer.held() : ItemStack.EMPTY);
        }
        return stacks;
    }

    /** The first matching recipe by id whose race is loaded. */
    @Nullable
    public static RunicRitualRecipe recipe(Level level, List<ItemStack> towers) {
        List<RecipeHolder<RunicRitualRecipe>> fitting = SyncedRecipes.all(level, ModRecipes.RUNIC_RITUAL_TYPE.get())
                .stream()
                .filter(holder -> holder.value().matches(towers) && RaceRegistry.exists(holder.value().race()))
                .sorted(Comparator.comparing(holder -> holder.id().identifier().toString()))
                .toList();
        if (fitting.size() > 1) {
            CreRaces.LOGGER.warn("Runic ritual recipes {} and {} both fit the same enhancers; using the first",
                    fitting.get(0).id().identifier(), fitting.get(1).id().identifier());
        }
        return fitting.isEmpty() ? null : fitting.get(0).value();
    }

    /** Checks whether a ritual could start now. */
    public static Check check(Level level, BlockPos panel, Container panelSlots) {
        Set<Problem> problems = EnumSet.noneOf(Problem.class);
        if (!CreRacesConfig.RITUAL_ENABLED.get()) {
            problems.add(Problem.DISABLED);
        }
        Circle circle = circleOf(level, panel);
        RunicRitualRecipe recipe = null;
        if (circle == null || !circle.complete(level)) {
            problems.add(Problem.NO_CIRCLE);
        } else {
            recipe = recipe(level, towerStacks(level, circle));
            if (recipe == null) {
                problems.add(Problem.NO_RECIPE);
            }
        }
        ItemStack relic = panelSlots.getItem(RELIC_SLOT);
        if (recipe != null ? !recipe.relic().test(relic) : !relic.is(RunicRitualRecipe.RELICS)) {
            problems.add(Problem.NO_RELIC);
        }
        if (!fullBottle(panelSlots.getItem(ARCANE_SLOT), EssenceType.ARCANE)
                || !fullBottle(panelSlots.getItem(SOUL_SLOT), EssenceType.SOUL)) {
            problems.add(Problem.NO_FUEL);
        }
        return new Check(problems, recipe);
    }

    /** The essence a slot burns, or null for the relic slot. */
    @Nullable
    public static EssenceType fuelOf(int slot) {
        return switch (slot) {
            case ARCANE_SLOT -> EssenceType.ARCANE;
            case SOUL_SLOT -> EssenceType.SOUL;
            default -> null;
        };
    }

    public static boolean bottleOf(ItemStack stack, EssenceType type) {
        return EssenceBottleItem.isBottleOf(stack, type);
    }

    /** Rituals need an unused bottle. */
    public static boolean fullBottle(ItemStack stack, EssenceType type) {
        return bottleOf(stack, type) && stack.getDamageValue() == 0;
    }

    /** The player on the stepping stone, or the nearest one to its middle. */
    @Nullable
    public static ServerPlayer playerOn(ServerLevel level, BlockPos stone) {
        AABB above = new AABB(stone).expandTowards(0, 1, 0);
        return level.getEntitiesOfClass(ServerPlayer.class, above, player -> player.isAlive() && !player.isSpectator())
                .stream()
                .min(Comparator.comparingDouble(player -> player.distanceToSqr(stone.getCenter())))
                .orElse(null);
    }
}
