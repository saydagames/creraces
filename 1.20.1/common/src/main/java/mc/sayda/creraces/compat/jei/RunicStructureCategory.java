package mc.sayda.creraces.compat.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.RunicAltarBlock;
import mc.sayda.creraces.block.RunicEnhancerBlock;
import mc.sayda.creraces.block.RunicPillarBlock;
import mc.sayda.creraces.block.RunicRitual;
import mc.sayda.creraces.block.RunicStructures;
import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shows the Runic Altar and the ritual circle as slowly turning models, with a list of the blocks they need. */
public class RunicStructureCategory implements IRecipeCategory<RunicStructureCategory.Structure> {
    public static final RecipeType<Structure> TYPE =
            RecipeType.create(CreRaces.MODID, "runic_structure", Structure.class);

    private static final int WIDTH = 150;
    private static final int HEIGHT = 100;
    // Below the name, left of the materials
    private static final int VIEW_Y = 10;
    private static final int VIEW_WIDTH = 124;
    private static final int VIEW_HEIGHT = HEIGHT - VIEW_Y;
    private static final int MATERIALS_X = WIDTH - 17;
    private static final float TILT_DEGREES = 30;
    private static final long TURN_MILLIS = 12_000;
    private static final int NAME_COLOR = 0xFF404040;

    /** A structure's name and its blocks by position. */
    public record Structure(Component name, Map<BlockPos, BlockState> blocks) {
        /** The items needed. A pillar is two blocks but one item. */
        List<ItemStack> materials() {
            Map<Item, Integer> counts = new LinkedHashMap<>();
            for (BlockState state : blocks.values()) {
                if (!isUpperHalf(state)) {
                    counts.merge(state.getBlock().asItem(), 1, Integer::sum);
                }
            }
            return counts.entrySet().stream().map(entry -> new ItemStack(entry.getKey(), entry.getValue())).toList();
        }

        int pillars() {
            return (int) blocks.values().stream()
                    .filter(state -> state.getBlock() instanceof RunicPillarBlock && !isUpperHalf(state))
                    .count();
        }
    }

    private final IDrawable background;
    private final IDrawable slot;
    private final IDrawable icon;

    public RunicStructureCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.slot = guiHelper.getSlotDrawable();
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.RUNIC_PILLAR_ITEM.get()));
    }

    /** Uses the same offsets as the blocks themselves. */
    public static List<Structure> all() {
        Map<BlockPos, BlockState> altar = new LinkedHashMap<>();
        altar.put(BlockPos.ZERO,
                ModBlocks.RUNIC_ALTAR.get().defaultBlockState().setValue(RunicAltarBlock.ACTIVE, true));
        RunicStructures.ALTAR_PILLARS.forEach(pos -> placePillar(altar, pos));

        Map<BlockPos, BlockState> circle = new LinkedHashMap<>();
        circle.put(BlockPos.ZERO, ModBlocks.RUNIC_STEPPING_STONE.get().defaultBlockState());
        for (BlockPos pos : RunicStructures.RITUAL_ENHANCERS) {
            circle.put(pos,
                    ModBlocks.RUNIC_ENHANCER.get().defaultBlockState().setValue(RunicEnhancerBlock.ACTIVE, true));
            placePillar(circle, pos.above());
        }
        circle.put(new BlockPos(0, 0, RunicRitual.PANEL_DISTANCE),
                ModBlocks.RUNIC_CONTROL_PANEL.get().defaultBlockState());

        return List.of(new Structure(ModBlocks.RUNIC_ALTAR.get().getName(), altar),
                new Structure(Component.translatable("jei.creraces.ritual_circle"), circle));
    }

    private static void placePillar(Map<BlockPos, BlockState> blocks, BlockPos pos) {
        BlockState pillar = ModBlocks.RUNIC_PILLAR.get().defaultBlockState();
        blocks.put(pos, pillar.setValue(RunicPillarBlock.HALF, DoubleBlockHalf.LOWER));
        blocks.put(pos.above(), pillar.setValue(RunicPillarBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static boolean isUpperHalf(BlockState state) {
        return state.hasProperty(RunicPillarBlock.HALF)
                && state.getValue(RunicPillarBlock.HALF) == DoubleBlockHalf.UPPER;
    }

    @Override
    public RecipeType<Structure> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.creraces.runic_structures");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Structure structure, IFocusGroup focuses) {
        int y = VIEW_Y + 1;
        for (ItemStack material : structure.materials()) {
            builder.addSlot(RecipeIngredientRole.INPUT, MATERIALS_X, y)
                    .setBackground(slot, -1, -1)
                    .addItemStack(material);
            y += 18;
        }
        // Then the fuel, one per pillar
        int pillars = structure.pillars();
        List<ItemStack> fuel = Arrays.stream(Ingredient.of(RunicPillarBlockEntity.FUEL).getItems())
                .map(stack -> stack.copyWithCount(pillars))
                .toList();
        builder.addSlot(RecipeIngredientRole.CATALYST, MATERIALS_X, y)
                .setBackground(slot, -1, -1)
                .addItemStacks(fuel);
    }

    @Override
    public void draw(Structure structure, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        g.drawString(Minecraft.getInstance().font, structure.name(), 0, 0, NAME_COLOR, false);
        drawModel(structure, g);
    }

    /** Turns once every TURN_MILLIS, scaled to fit the view from every angle. */
    private static void drawModel(Structure structure, GuiGraphics g) {
        BoundingBox box = BoundingBox.encapsulatingPositions(structure.blocks().keySet()).orElseThrow();
        float spanX = box.getXSpan();
        float spanY = box.getYSpan();
        float spanZ = box.getZSpan();
        // The diagonal is the widest it gets, and the tilt shows some of the top
        float across = Mth.sqrt(spanX * spanX + spanZ * spanZ);
        float tilt = TILT_DEGREES * Mth.DEG_TO_RAD;
        float tall = spanY * Mth.cos(tilt) + across * Mth.sin(tilt);
        float scale = Math.min(VIEW_WIDTH / across, VIEW_HEIGHT / tall);
        float turn = (Util.getMillis() % TURN_MILLIS) * 360f / TURN_MILLIS;

        PoseStack pose = g.pose();
        pose.pushPose();
        // Far enough in front of the background to not get cut off
        pose.translate(VIEW_WIDTH / 2f, VIEW_Y + VIEW_HEIGHT / 2f, 100 + across * scale / 2);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(TILT_DEGREES));
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.translate(-(box.minX() + spanX / 2), -(box.minY() + spanY / 2), -(box.minZ() + spanZ / 2));
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        structure.blocks().forEach((pos, state) -> {
            pose.pushPose();
            pose.translate(pos.getX(), pos.getY(), pos.getZ());
            renderer.renderSingleBlock(state, pose, g.bufferSource(),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        });
        g.flush();
        pose.popPose();
    }
}
