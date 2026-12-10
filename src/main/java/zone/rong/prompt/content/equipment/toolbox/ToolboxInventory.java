/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.toolbox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nonnull;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Eight compartments of four stacks. The first item to land in a compartment becomes its filter,
 * and nothing else gets in until the compartment empties.
 */
public class ToolboxInventory extends ItemStackHandler {

    public static final int STACKS_PER_COMPARTMENT = 4;

    public static final int COMPARTMENTS = 8;

    public final List<ItemStack> filters = new ArrayList<>();

    private final ToolboxBlockEntity blockEntity;

    /** Set while the inventory moves stacks about itself, where filters do not apply. */
    private boolean settling;

    /** Set while a compartment is being filled on behalf of a player holding its tool. */
    private boolean limited;

    public ToolboxInventory(ToolboxBlockEntity blockEntity) {
        super(COMPARTMENTS * STACKS_PER_COMPARTMENT);
        this.blockEntity = blockEntity;
        for (int compartment = 0; compartment < COMPARTMENTS; compartment++) {
            this.filters.add(ItemStack.EMPTY);
        }
    }

    public static boolean canItemsShareCompartment(ItemStack a, ItemStack b) {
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
        if (this.settling) {
            return true;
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
        }
        return remainder;
    }

    private void setFilter(int compartment, ItemStack sample) {
        if (!this.filters.get(compartment).isEmpty()) {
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
     * from and the rest are full.
     */
    public void settle(int compartment) {
        int base = compartment * STACKS_PER_COMPARTMENT;
        int total = 0;
        for (int i = 0; i < STACKS_PER_COMPARTMENT; i++) {
            total += this.getStackInSlot(base + i).getCount();
        }

        ItemStack filter = this.filters.get(compartment);
        if (total == 0) {
            this.clearFilter(compartment);
            return;
        }
        if (filter.isEmpty()) {
            return;
        }

        this.settling = true;
        int left = total;
        for (int i = 0; i < STACKS_PER_COMPARTMENT; i++) {
            int count = Math.min(left, filter.getMaxStackSize());
            ItemStack stack = ItemStack.EMPTY;
            if (count > 0) {
                stack = filter.copy();
                stack.setCount(count);
            }
            this.setStackInSlot(base + i, stack);
            left -= count;
        }
        this.settling = false;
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
