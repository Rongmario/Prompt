/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nonnull;
import net.minecraft.block.Block;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Eight compartments of four stacks. The first item to land in a compartment becomes its filter,
 * and nothing else gets in until a player clears that filter in the window.
 */
public class ToolboxInventory extends ItemStackHandler {

    public static final int STACKS_PER_COMPARTMENT = 4;

    public static final int COMPARTMENTS = 8;

    public final List<ItemStack> filters = new ArrayList<>();

    private final ToolboxBlockEntity blockEntity;

    /** Set while a compartment is being filled on behalf of a player holding its tool. */
    private boolean limited;

    public ToolboxInventory(ToolboxBlockEntity blockEntity) {
        super(COMPARTMENTS * STACKS_PER_COMPARTMENT);
        this.blockEntity = blockEntity;
        for (int compartment = 0; compartment < COMPARTMENTS; compartment++) {
            this.filters.add(ItemStack.EMPTY);
        }
    }

    /** Tools share by kind alone, so a borrowed one can come back worn. */
    public static boolean canItemsShareCompartment(ItemStack a, ItemStack b) {
        if (!a.isStackable() && !b.isStackable() && a.isItemStackDamageable()
            && b.isItemStackDamageable()) {
            return a.getItem() == b.getItem();
        }
        return !a.isEmpty() && !b.isEmpty() && a.getItem() == b.getItem()
            && a.getMetadata() == b.getMetadata() && ItemStack.areItemStackTagsEqual(a, b);
    }

    public void inLimitedMode(Consumer<ToolboxInventory> action) {
        this.limited = true;
        action.accept(this);
        this.limited = false;
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block instanceof BlockShulkerBox || block instanceof ToolboxBlock) {
            return false;
        }
        ItemStack filter = this.filters.get(slot / STACKS_PER_COMPARTMENT);
        if (filter.isEmpty()) {
            return !this.limited;
        }
        return canItemsShareCompartment(filter, stack);
    }

    @Nonnull
    @Override
    public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
        if (!this.isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack remainder = super.insertItem(slot, stack, simulate);
        if (!simulate && remainder.getCount() != stack.getCount()) {
            this.setFilter(slot / STACKS_PER_COMPARTMENT, stack);
            this.settle(slot / STACKS_PER_COMPARTMENT);
        }
        return remainder;
    }

    @Nonnull
    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemStack extracted = super.extractItem(slot, amount, simulate);
        if (!simulate && !extracted.isEmpty()) {
            this.settle(slot / STACKS_PER_COMPARTMENT);
        }
        return extracted;
    }

    @Override
    public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
        super.setStackInSlot(slot, stack);
        this.setFilter(slot / STACKS_PER_COMPARTMENT, stack);
    }

    private void setFilter(int compartment, ItemStack sample) {
        if (sample.isEmpty() || !this.filters.get(compartment).isEmpty()) {
            return;
        }
        ItemStack filter = sample.copy();
        filter.setCount(1);
        this.filters.set(compartment, filter);
    }

    public void clearFilter(int compartment) {
        this.filters.set(compartment, ItemStack.EMPTY);
    }

    /**
     * Pushes a compartment's stacks together, so the last one is the part stack a player draws
     * from and the rest are full. Stacks already in that order are left alone, and items that do
     * not stack are moved whole, because each may be worn differently.
     */
    public void settle(int compartment) {
        int base = compartment * STACKS_PER_COMPARTMENT;
        int total = 0;
        boolean shouldBeEmpty = false;
        ItemStack sample = ItemStack.EMPTY;
        for (int i = 0; i < STACKS_PER_COMPARTMENT; i++) {
            ItemStack stack = this.getStackInSlot(base + i);
            total += stack.getCount();
            if (shouldBeEmpty && !stack.isEmpty()) {
                sample = stack;
            }
            shouldBeEmpty |= stack.isEmpty() || stack.getCount() != stack.getMaxStackSize();
        }
        if (sample.isEmpty()) {
            return;
        }

        if (!sample.isStackable()) {
            for (int from = 0, to = 0; from < STACKS_PER_COMPARTMENT; from++) {
                ItemStack stack = this.getStackInSlot(base + from);
                if (!stack.isEmpty()) {
                    this.setStackInSlot(base + from, ItemStack.EMPTY);
                    this.setStackInSlot(base + to++, stack);
                }
            }
            return;
        }
        for (int i = 0; i < STACKS_PER_COMPARTMENT; i++) {
            int count = Math.min(total, sample.getMaxStackSize());
            this.setStackInSlot(base + i, ItemHandlerHelper.copyStackWithSize(sample, count));
            total -= count;
        }
    }

    /** Draws up to {@code amount} out of one compartment. */
    public ItemStack takeFromCompartment(int amount, int compartment, boolean simulate) {
        ItemStack taken = ItemStack.EMPTY;
        int base = compartment * STACKS_PER_COMPARTMENT;
        for (int i = STACKS_PER_COMPARTMENT - 1; i >= 0 && amount > 0; i--) {
            ItemStack extracted = this.extractItem(base + i, amount, simulate);
            if (extracted.isEmpty()) {
                continue;
            }
            amount -= extracted.getCount();
            if (taken.isEmpty()) {
                taken = extracted;
            } else {
                taken.grow(extracted.getCount());
            }
        }
        return taken;
    }

    /** Puts a stack back into one compartment, and returns what did not fit. */
    public ItemStack distributeToCompartment(ItemStack stack, int compartment, boolean simulate) {
        ItemStack remainder = stack;
        int base = compartment * STACKS_PER_COMPARTMENT;
        for (int i = 0; i < STACKS_PER_COMPARTMENT && !remainder.isEmpty(); i++) {
            remainder = this.insertItem(base + i, remainder, simulate);
        }
        return remainder;
    }

    @Override
    protected void onContentsChanged(int slot) {
        if (this.blockEntity != null) {
            this.blockEntity.markDirty();
            this.blockEntity.sendData();
        }
    }

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = super.serializeNBT();
        NBTTagList filterList = new NBTTagList();
        for (ItemStack filter : this.filters) {
            filterList.appendTag(filter.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("Filters", filterList);
        return tag;
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        super.deserializeNBT(tag);
        NBTTagList filterList = tag.getTagList("Filters", 10);
        for (int compartment = 0; compartment < COMPARTMENTS; compartment++) {
            this.filters.set(compartment, compartment < filterList.tagCount()
                ? new ItemStack(filterList.getCompoundTagAt(compartment)) : ItemStack.EMPTY);
        }
    }
}
