package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.ability.HexRecipe;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.world.inventory.ResearchTableMenu;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * JEI's Move Items for research recipes. JEI moves the quill and blank, then the pattern is passed
 * on to the research screen.
 */
class ResearchTransferHandler implements IRecipeTransferHandler<ResearchTableMenu, HexRecipe> {
    private final IRecipeTransferHandler<ResearchTableMenu, HexRecipe> items;

    ResearchTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.items = helper.createUnregisteredRecipeTransferHandler(helper.createBasicRecipeTransferInfo(
                ResearchTableMenu.class, ModMenuTypes.RESEARCH_TABLE.get(), ResearchRecipeCategory.TYPE,
                0, ResearchTableMenu.TABLE_SLOTS, ResearchTableMenu.TABLE_SLOTS, 36));
    }

    @Override
    public Class<? extends ResearchTableMenu> getContainerClass() {
        return ResearchTableMenu.class;
    }

    @Override
    public Optional<MenuType<ResearchTableMenu>> getMenuType() {
        return Optional.of(ModMenuTypes.RESEARCH_TABLE.get());
    }

    @Override
    public RecipeType<HexRecipe> getRecipeType() {
        return ResearchRecipeCategory.TYPE;
    }

    /** JEI returns null once the items can be moved. */
    @Override
    @Nullable
    public IRecipeTransferError transferRecipe(ResearchTableMenu menu, HexRecipe recipe, IRecipeSlotsView slots,
            Player player, boolean maxTransfer, boolean doTransfer) {
        IRecipeTransferError error = items.transferRecipe(menu, recipe, slots, player, maxTransfer, doTransfer);
        if (doTransfer && error == null) {
            menu.requestPattern(recipe.gridPattern());
        }
        return error;
    }
}
