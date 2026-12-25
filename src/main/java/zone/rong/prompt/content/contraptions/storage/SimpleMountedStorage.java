/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.storage;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import zone.rong.prompt.AllMountedStorageTypes;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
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

import zone.rong.prompt.api.contraption.storage.MountedItemStorage;
import zone.rong.prompt.api.contraption.storage.MountedItemStorageType;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.content.logistics.depot.DepotBehaviour;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlockEntity;

/**
 * A copy of the slots one block holds.
 *
 * <p>A block that shares its inventory with others, such as half a double chest or part of a vault,
 * is mounted with its own slots only. The rest of the structure's inventory comes along with the
 * blocks that hold it, so nothing is counted twice.
 *
 * <p>The captured block entity data still holds the same items. This is the authority while the
 * structure moves and on the way back out, so a chest emptied in the air stays empty.
 */
public class SimpleMountedStorage extends MountedItemStorage {

    private final ItemStackHandler handler;

    public SimpleMountedStorage(MountedItemStorageType type, ItemStackHandler handler) {
        super(type);
        this.handler = handler;
    }

    /** A copy of the block's own inventory, or null if it has none that survives being copied. */
    public static @Nullable SimpleMountedStorage copyOf(MountedItemStorageType type, TileEntity blockEntity) {
        IItemHandler source = inventoryOf(blockEntity);
        if (source == null) {
            return null;
        }
        ItemStackHandler copy = new ItemStackHandler(source.getSlots());
        for (int slot = 0; slot < source.getSlots(); slot++) {
            copy.setStackInSlot(slot, source.getStackInSlot(slot).copy());
        }
        return new SimpleMountedStorage(type, copy);
    }

    public static SimpleMountedStorage read(MountedItemStorageType type, NBTTagCompound tag) {
        ItemStackHandler handler = tag.hasKey("Filters") ? new ToolboxInventory(null)
            : new ItemStackHandler();
        handler.deserializeNBT(tag);
        return new SimpleMountedStorage(type, handler);
    }

    /**
     * The slots this one block holds. A block outside the known kinds only counts when its handler is
     * a plain {@link ItemStackHandler}, because a subclass has rules of its own that a copy would lose.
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

    /** A target of a different size is left alone, which is what a block swapped mid-flight gets. */
    @Override
    public void unmount(TileEntity blockEntity) {
        if (blockEntity instanceof ToolboxBlockEntity toolbox) {
            if (this.handler instanceof ToolboxInventory) {
                toolbox.inventory.deserializeNBT(this.handler.serializeNBT());
            }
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

    /** A vault holds far more than a screen shows, so it stays shut. */
    @Override
    public boolean handleInteraction(EntityPlayerMP player, AbstractContraptionEntity entity, BlockPos localPos) {
        return this.type() != AllMountedStorageTypes.VAULT
            && super.handleInteraction(player, entity, localPos);
    }

    @Override
    protected IItemHandlerModifiable handlerForMenu(Contraption contraption, BlockPos localPos) {
        if (this.type() != AllMountedStorageTypes.CHEST) {
            return this;
        }
        Block block = contraption.getBlocks().get(localPos).state().getBlock();
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            BlockPos beside = localPos.offset(side);
            StructureBlockInfo info = contraption.getBlocks().get(beside);
            MountedItemStorage other = contraption.getStorage().getItemsAt(beside);
            if (info != null && other != null && info.state().getBlock() == block) {
                // The north or west half fills the top rows, as it does on the ground.
                return side.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE
                    ? new CombinedInvWrapper(other, this) : new CombinedInvWrapper(this, other);
            }
        }
        return this;
    }

    @Override
    public NBTTagCompound write() {
        return this.handler.serializeNBT();
    }

    @Override
    public int getSlots() {
        return this.handler.getSlots();
    }

    @Override
    @Nonnull
    public ItemStack getStackInSlot(int slot) {
        return this.handler.getStackInSlot(slot);
    }

    @Override
    public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
        this.handler.setStackInSlot(slot, stack);
    }

    @Override
    @Nonnull
    public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
        return this.handler.insertItem(slot, stack, simulate);
    }

    @Override
    @Nonnull
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return this.handler.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.handler.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
        return this.handler.isItemValid(slot, stack);
    }
}
