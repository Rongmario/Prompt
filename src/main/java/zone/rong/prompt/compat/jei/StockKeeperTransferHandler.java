/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import mezz.jei.api.gui.IGuiIngredient;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.client.StockKeeperRequestScreen;
import zone.rong.prompt.content.logistics.stockTicker.CraftableBigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperContainer;

/** Puts a crafting recipe's ingredients on the stock keeper's order. */
final class StockKeeperTransferHandler implements IRecipeTransferHandler<StockKeeperContainer> {

    private static final int CELLS = 9;

    private final IRecipeTransferHandlerHelper helper;

    StockKeeperTransferHandler(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    @Override
    public Class<StockKeeperContainer> getContainerClass() {
        return StockKeeperContainer.class;
    }

    @Override
    public @Nullable IRecipeTransferError transferRecipe(StockKeeperContainer menu,
                                                         IRecipeLayout layout,
                                                         EntityPlayer player, boolean maxTransfer,
                                                         boolean doTransfer) {
        if (!(menu.screen instanceof StockKeeperRequestScreen screen)) {
            return this.helper.createInternalError();
        }
        // Slot 0 is the result and the nine after it are the grid.
        Map<Integer, ? extends IGuiIngredient<ItemStack>> slots =
            layout.getItemStacks().getGuiIngredients();
        IGuiIngredient<ItemStack> output = slots.get(0);
        if (output == null || output.getDisplayedIngredient() == null) {
            return this.helper.createInternalError();
        }
        List<List<ItemStack>> grid = new ArrayList<>();
        for (int cell = 0; cell < CELLS; cell++) {
            IGuiIngredient<ItemStack> slot = slots.get(cell + 1);
            grid.add(slot == null ? List.of()
                : slot.getAllIngredients().stream().filter(stack -> stack != null).toList());
        }
        CraftableBigItemStack recipe =
            new CraftableBigItemStack(output.getDisplayedIngredient().copy(), grid);
        return screen.takeRecipe(recipe, this.helper, maxTransfer, doTransfer);
    }
}
