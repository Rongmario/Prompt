/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.content.equipment.blueprint.BlueprintContainer;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.foundation.gui.menu.GhostItemSubmitPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Copies a crafting recipe into a blueprint's ghost grid and result. */
final class BlueprintTransferHandler implements IRecipeTransferHandler<BlueprintContainer> {

    @Override
    public Class<BlueprintContainer> getContainerClass() {
        return BlueprintContainer.class;
    }

    @Override
    public @Nullable IRecipeTransferError transferRecipe(BlueprintContainer menu, IRecipeLayout layout,
                                                         EntityPlayer player, boolean maxTransfer, boolean doTransfer) {
        if (!doTransfer) {
            return null;
        }
        // A crafting layout holds the result at 0 and the grid at 1 to 9.
        layout.getItemStacks().getGuiIngredients().forEach((index, ingredient) -> {
            int slot = index == 0 ? BlueprintEntity.DISPLAY : index - 1;
            ItemStack shown = ingredient.getDisplayedIngredient();
            ItemStack stack = shown == null ? ItemStack.EMPTY : shown;
            menu.setGhost(slot, stack);
            PromptNetwork.sendToServer(new GhostItemSubmitPacket(slot, stack));
        });
        return null;
    }
}
