/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.blueprint;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;

/** The ghost slots of one section: the crafting grid and the two items shown on the sheet. */
public class BlueprintContainer extends GhostItemContainer {

    private final BlueprintEntity blueprint;

    private final int section;

    private boolean inferred;

    public BlueprintContainer(EntityPlayer player, BlueprintEntity blueprint, int section) {
        super(player, BlueprintEntity.SLOTS);
        this.blueprint = blueprint;
        this.section = section;
        this.inferred = blueprint.isInferred(section);
        ItemStackHandler saved = blueprint.getSection(section);
        for (int slot = 0; slot < BlueprintEntity.SLOTS; slot++) {
            this.ghosts.setStackInSlot(slot, saved.getStackInSlot(slot));
        }

        for (int slot = 0; slot < BlueprintEntity.DISPLAY; slot++) {
            this.addSlotToContainer(new SlotItemHandler(this.ghosts, slot, 29 + slot % 3 * 18,
                21 + slot / 3 * 18));
        }
        this.addSlotToContainer(
            new SlotItemHandler(this.ghosts, BlueprintEntity.DISPLAY, 123, 40));
        this.addSlotToContainer(
            new SlotItemHandler(this.ghosts, BlueprintEntity.SECONDARY, 135, 57));
        this.addPlayerSlots(player.inventory, 8, 131);
    }

    public BlueprintEntity blueprint() {
        return this.blueprint;
    }

    public boolean isInferred() {
        return this.inferred;
    }

    @Override
    public void setGhost(int slot, ItemStack stack) {
        if (slot == BlueprintEntity.DISPLAY) {
            this.inferred = false;
        }
        super.setGhost(slot, stack);
        if (slot < BlueprintEntity.DISPLAY) {
            this.infer();
        }
    }

    /** Shows what the grid makes, and takes that away again once it makes nothing. */
    private void infer() {
        InventoryCrafting grid = new InventoryCrafting(this, 3, 3);
        for (int slot = 0; slot < BlueprintEntity.DISPLAY; slot++) {
            grid.setInventorySlotContents(slot, this.ghosts.getStackInSlot(slot).copy());
        }
        IRecipe recipe = CraftingManager.findMatchingRecipe(grid, this.player.world);
        if (recipe != null) {
            this.ghosts.setStackInSlot(BlueprintEntity.DISPLAY, recipe.getCraftingResult(grid));
            this.inferred = true;
        } else if (this.inferred) {
            this.ghosts.setStackInSlot(BlueprintEntity.DISPLAY, ItemStack.EMPTY);
            this.inferred = false;
        }
        this.save();
    }

    @Override
    protected int shiftTarget() {
        int slot = super.shiftTarget();
        return slot < BlueprintEntity.DISPLAY ? slot : -1;
    }

    @Override
    protected void save() {
        if (!this.player.world.isRemote) {
            this.blueprint.setSection(this.section, this.ghosts, this.inferred);
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.blueprint.isEntityAlive() && player.getDistanceSq(this.blueprint) < 64;
    }
}
