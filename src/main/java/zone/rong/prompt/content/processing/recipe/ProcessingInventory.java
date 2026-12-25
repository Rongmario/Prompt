/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import java.util.function.Consumer;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.ItemStackHandler;

/**
 * A machine's working buffer. Slot zero is the input, the rest hold what a recipe produced.
 *
 * <p>Nothing can be pulled out of it, because a machine ejects its own results. The countdown
 * lives here too, so it is saved and synced with the contents it belongs to.
 */
public class ProcessingInventory extends ItemStackHandler {

    public float remainingTime;
    public float recipeDuration;
    public boolean appliedRecipe;

    private final Consumer<ItemStack> callback;

    public ProcessingInventory(Consumer<ItemStack> callback) {
        super(32);
        this.callback = callback;
    }

    public void clear() {
        for (int slot = 0; slot < this.getSlots(); slot++) {
            this.setStackInSlot(slot, ItemStack.EMPTY);
        }
        this.remainingTime = 0;
        this.recipeDuration = 0;
        this.appliedRecipe = false;
    }

    public boolean isEmpty() {
        for (int slot = 0; slot < this.getSlots(); slot++) {
            if (!this.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        ItemStack remainder = super.insertItem(slot, stack, simulate);
        if (slot == 0 && !simulate && remainder.getCount() != stack.getCount()) {
            this.callback.accept(this.getStackInSlot(slot));
        }
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && this.isEmpty();
    }

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = super.serializeNBT();
        tag.setFloat("ProcessingTime", this.remainingTime);
        tag.setFloat("RecipeTime", this.recipeDuration);
        tag.setBoolean("AppliedRecipe", this.appliedRecipe);
        return tag;
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        this.remainingTime = tag.getFloat("ProcessingTime");
        this.recipeDuration = tag.getFloat("RecipeTime");
        this.appliedRecipe = tag.getBoolean("AppliedRecipe");
        super.deserializeNBT(tag);
        if (this.isEmpty()) {
            this.appliedRecipe = false;
        }
    }
}
