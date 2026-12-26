/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/**
 * One visible slot per compartment, with the compartment's other three slots parked off screen.
 * Create does the same, so a compartment reads as one pile.
 */
public class ToolboxContainer extends Container {

    private static final int[] SLOT_X = { 49, 82, 115, 121, 115, 82, 49, 43 };

    private static final int[] SLOT_Y = { 37, 31, 37, 70, 103, 109, 103, 70 };

    public final ToolboxBlockEntity toolbox;

    private final EntityPlayer player;

    public ToolboxContainer(InventoryPlayer playerInventory, ToolboxBlockEntity toolbox) {
        this.toolbox = toolbox;
        this.player = playerInventory.player;

        for (int compartment = 0; compartment < ToolboxInventory.COMPARTMENTS; compartment++) {
            int base = compartment * ToolboxInventory.STACKS_PER_COMPARTMENT;
            this.addSlotToContainer(new SlotItemHandler(toolbox.inventory, base,
                SLOT_X[compartment], SLOT_Y[compartment]));
            for (int hidden = 1; hidden < ToolboxInventory.STACKS_PER_COMPARTMENT; hidden++) {
                this.addSlotToContainer(new SlotItemHandler(toolbox.inventory, base + hidden,
                    -10000, -10000));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new Slot(playerInventory, column + row * 9 + 9,
                    14 + column * 18, 165 + row * 18));
            }
        }
        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++) {
            this.addSlotToContainer(new Slot(playerInventory, hotbarSlot, 14 + hotbarSlot * 18, 223));
        }

        toolbox.onOpened();
    }

    public int compartmentCount(int compartment) {
        int count = 0;
        int base = compartment * ToolboxInventory.STACKS_PER_COMPARTMENT;
        for (int i = 0; i < ToolboxInventory.STACKS_PER_COMPARTMENT; i++) {
            count += this.toolbox.inventory.getStackInSlot(base + i).getCount();
        }
        return count;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.toolbox.isInvalid()
            && player.getDistanceSq(this.toolbox.getPos()) <= 64.0D;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        int toolboxSlots = this.toolbox.inventory.getSlots();
        Slot clicked = this.inventorySlots.get(index);
        if (clicked == null || !clicked.getHasStack()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = clicked.getStack();
        boolean moved = index < toolboxSlots
            ? this.mergeItemStack(stack, toolboxSlots, this.inventorySlots.size(), true)
            : this.mergeItemStack(stack, 0, toolboxSlots, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            clicked.putStack(ItemStack.EMPTY);
        } else {
            clicked.onSlotChanged();
        }
        this.settleAll();
        return ItemStack.EMPTY;
    }

    /**
     * An empty compartment clicked with an empty hand forgets what it held, which is how a filter
     * is cleared. More of what a compartment holds goes to its last stack, so a full first stack
     * does not turn it away.
     */
    @Override
    public ItemStack slotClick(int index, int dragType, ClickType clickType, EntityPlayer player) {
        int toolboxSlots = this.toolbox.inventory.getSlots();
        if (index >= 0 && index < toolboxSlots && clickType == ClickType.PICKUP) {
            int compartment = index / ToolboxInventory.STACKS_PER_COMPARTMENT;
            ItemStack carried = player.inventory.getItemStack();
            ItemStack clicked = this.inventorySlots.get(index).getStack();
            if (carried.isEmpty() && clicked.isEmpty()) {
                this.toolbox.inventory.clearFilter(compartment);
                this.toolbox.sendData();
            } else if (!carried.isEmpty() && !clicked.isEmpty()
                && ToolboxInventory.canItemsShareCompartment(clicked, carried)) {
                index = (compartment + 1) * ToolboxInventory.STACKS_PER_COMPARTMENT - 1;
            }
        }

        ItemStack result = super.slotClick(index, dragType, clickType, player);
        if (index >= 0 && index < toolboxSlots) {
            this.settleAll();
        }
        return result;
    }

    private void settleAll() {
        for (int compartment = 0; compartment < ToolboxInventory.COMPARTMENTS; compartment++) {
            this.toolbox.inventory.settle(compartment);
        }
    }

    /** A dragged stack would skip the compartments' filters and settling. */
    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return slot.slotNumber >= this.toolbox.inventory.getSlots();
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        this.toolbox.onClosed();
    }
}
