/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.content.logistics.filter.FilterItem;

/**
 * The category editor. Its one slot holds the filter of the category being edited, which the
 * server moves out of the ticker while it is out and back when the edit ends.
 */
public class StockKeeperCategoryContainer extends Container {

    /** Where {@link #editing} points while the slot is for a category that does not exist yet. */
    private static final int NEW = -1;

    public final StockTickerBlockEntity ticker;

    public final ItemStackHandler slot = new ItemStackHandler(1) {
        @Override
        public int getSlotLimit(int index) {
            return 1;
        }
    };

    /** The client's screen shows the slot and inventory only while a category is edited. */
    public boolean slotsActive;

    private final EntityPlayer player;

    private @Nullable Integer editing;

    public StockKeeperCategoryContainer(EntityPlayer player, StockTickerBlockEntity ticker) {
        this.player = player;
        this.ticker = ticker;
        this.addSlotToContainer(new SlotItemHandler(this.slot, 0, 16, 24) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return stack.getItem() instanceof FilterItem;
            }

            @Override
            @SideOnly(Side.CLIENT)
            public boolean isEnabled() {
                return StockKeeperCategoryContainer.this.slotsActive;
            }
        });
        for (int index = 9; index < 36; index++) {
            this.addPlayerSlot(index, 18 + (index % 9) * 18, 106 + (index / 9 - 1) * 18);
        }
        for (int index = 0; index < 9; index++) {
            this.addPlayerSlot(index, 18 + index * 18, 164);
        }
    }

    private void addPlayerSlot(int index, int x, int y) {
        this.addSlotToContainer(new Slot(this.player.inventory, index, x, y) {
            @Override
            @SideOnly(Side.CLIENT)
            public boolean isEnabled() {
                return StockKeeperCategoryContainer.this.slotsActive;
            }
        });
    }

    /** Opens the category at {@code index}, or a new one for a negative index. */
    public void startEditing(int index) {
        this.finishEditing("");
        if (index >= this.ticker.categories.size()) {
            return;
        }
        this.editing = Math.max(index, NEW);
        if (index >= 0) {
            this.slot.setStackInSlot(0, this.ticker.categories.get(index));
            this.ticker.categories.set(index, ItemStack.EMPTY);
        }
        this.detectAndSendChanges();
    }

    /**
     * Files the slot's filter as the category being edited. An empty slot removes the category.
     *
     * @param name what to call it, where blank keeps the filter's own name
     */
    public void finishEditing(String name) {
        if (this.editing == null) {
            return;
        }
        int index = this.editing;
        this.editing = null;
        ItemStack filter = this.slot.getStackInSlot(0);
        this.slot.setStackInSlot(0, ItemStack.EMPTY);
        if (!filter.isEmpty() && !name.trim().isEmpty()
            && !name.equals(filter.getDisplayName())) {
            filter.setStackDisplayName(name);
        }
        if (this.ticker.isInvalid()) {
            if (!filter.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(this.player, filter);
            }
            return;
        }
        // Another player may have changed the list meanwhile.
        boolean placeholder = index != NEW && index < this.ticker.categories.size()
            && this.ticker.categories.get(index).isEmpty();
        if (placeholder) {
            if (filter.isEmpty()) {
                this.ticker.categories.remove(index);
            } else {
                this.ticker.categories.set(index, filter);
            }
        } else if (!filter.isEmpty()) {
            this.ticker.categories.add(filter);
        }
        this.ticker.notifyUpdate();
        this.detectAndSendChanges();
    }

    /** Removes a category and hands its filter back. */
    public void delete(int index) {
        if (this.editing != null || index < 0 || index >= this.ticker.categories.size()) {
            return;
        }
        ItemStack filter = this.ticker.categories.remove(index);
        if (!filter.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(this.player, filter);
        }
        this.ticker.notifyUpdate();
    }

    public void move(int from, int to) {
        int size = this.ticker.categories.size();
        if (this.editing != null || from < 0 || from >= size || to < 0 || to >= size) {
            return;
        }
        this.ticker.categories.add(to, this.ticker.categories.remove(from));
        this.ticker.notifyUpdate();
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!player.world.isRemote) {
            this.finishEditing("");
        }
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot from = this.inventorySlots.get(index);
        if (from == null || !from.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = from.getStack();
        if (index == 0) {
            if (this.mergeItemStack(stack, 1, this.inventorySlots.size(), true)) {
                from.onSlotChanged();
            }
        } else if (stack.getItem() instanceof FilterItem
            && this.slot.getStackInSlot(0).isEmpty()) {
            this.slot.setStackInSlot(0, stack.splitStack(1));
            from.onSlotChanged();
        }
        // Nothing is left to move a second time.
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.ticker.isInvalid() && player.getDistanceSqToCenter(this.ticker.getPos()) <= 64;
    }
}
