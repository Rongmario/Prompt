/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.storage;

import javax.annotation.Nullable;

import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityShulkerBox;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.content.logistics.depot.DepotBehaviour;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlockEntity;

/**
 * One inventory riding a contraption.
 *
 * <p>A block that shares its inventory with others, such as half a double chest or part of a vault,
 * is mounted with its own slots only. The rest of the structure's inventory comes along with the
 * blocks that hold it, so nothing is counted twice.
 *
 * <p>The captured block entity data still holds the same items. This is the authority while the
 * structure moves and on the way back out, so a chest emptied in the air stays empty.
 */
public class MountedStorage {

    private final ItemStackHandler handler;

    public MountedStorage(TileEntity blockEntity) {
        if (blockEntity instanceof ToolboxBlockEntity toolbox) {
            this.handler = new ToolboxInventory(null);
            this.handler.deserializeNBT(toolbox.inventory.serializeNBT());
            return;
        }
        if (blockEntity instanceof DepotBlockEntity depot) {
            this.handler = new ItemStackHandler(1);
            this.handler.setStackInSlot(0, depot.getHeldItem().copy());
            return;
        }
        IItemHandler source = inventoryOf(blockEntity);
        this.handler = new ItemStackHandler(source.getSlots());
        for (int slot = 0; slot < source.getSlots(); slot++) {
            this.handler.setStackInSlot(slot, source.getStackInSlot(slot).copy());
        }
    }

    private MountedStorage(ItemStackHandler handler) {
        this.handler = handler;
    }

    public static boolean canUseAsStorage(TileEntity blockEntity) {
        return blockEntity instanceof ToolboxBlockEntity || blockEntity instanceof DepotBlockEntity
            || inventoryOf(blockEntity) != null;
    }

    public static MountedStorage read(NBTTagCompound tag) {
        ItemStackHandler handler = tag.hasKey("Filters") ? new ToolboxInventory(null)
            : new ItemStackHandler();
        handler.deserializeNBT(tag);
        return new MountedStorage(handler);
    }

    /**
     * The slots this one block holds. Any other block only counts when its handler is a plain
     * {@link ItemStackHandler}, because a subclass has rules of its own that a copy would lose.
     */
    private static @Nullable IItemHandlerModifiable inventoryOf(TileEntity blockEntity) {
        if (blockEntity instanceof TileEntityChest || blockEntity instanceof TileEntityShulkerBox
            || blockEntity instanceof TileEntityDispenser) {
            return new InvWrapper((IInventory) blockEntity);
        }
        if (blockEntity instanceof ItemVaultBlockEntity vault) {
            return vault.getInventoryOfBlock();
        }
        IItemHandler handler =
            blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        return handler != null && handler.getClass() == ItemStackHandler.class
            ? (ItemStackHandler) handler : null;
    }

    public IItemHandlerModifiable getHandler() {
        return this.handler;
    }

    /**
     * Writes what the inventory holds now into the block that has just been placed back. A target
     * of a different size is left alone, which is what happens when a block is swapped mid-flight.
     */
    public void unmount(TileEntity blockEntity) {
        if (blockEntity instanceof ToolboxBlockEntity toolbox
            && this.handler instanceof ToolboxInventory) {
            toolbox.inventory.deserializeNBT(this.handler.serializeNBT());
            return;
        }
        if (blockEntity instanceof DepotBlockEntity depot) {
            if (this.handler.getStackInSlot(0).isEmpty()) {
                depot.getBehaviour(DepotBehaviour.TYPE).removeHeldItem();
            } else {
                depot.setHeldItem(this.handler.getStackInSlot(0));
            }
            return;
        }
        IItemHandlerModifiable target = inventoryOf(blockEntity);
        if (target == null || target.getSlots() != this.handler.getSlots()) {
            return;
        }
        for (int slot = 0; slot < this.handler.getSlots(); slot++) {
            target.setStackInSlot(slot, this.handler.getStackInSlot(slot));
        }
    }

    public NBTTagCompound write() {
        return this.handler.serializeNBT();
    }
}
