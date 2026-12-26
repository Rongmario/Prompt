/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.vault;

import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryWrapper;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;
import zone.rong.prompt.foundation.blockEntity.IMultiBlockEntityContainer;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * One vault block. Vaults merge into a square-section box up to 3x3 across and three times that
 * long, and the controller hands out one inventory covering every part.
 */
public class ItemVaultBlockEntity extends SmartBlockEntity
    implements IMultiBlockEntityContainer.Inventory {

    private final ItemStackHandler inventory = new ItemStackHandler(LogisticsConfig.VAULT_CAPACITY) {
        @Override
        protected void onContentsChanged(int slot) {
            ItemVaultBlockEntity.this.markDirty();
            ItemVaultBlockEntity vault = ItemVaultBlockEntity.this.isController()
                ? ItemVaultBlockEntity.this : ItemVaultBlockEntity.this.getControllerBlockEntity();
            if (vault != null && vault.itemCapability instanceof VersionedInventoryWrapper versioned) {
                versioned.incrementVersion();
            }
            if (vault != null && vault.world != null && !vault.world.isRemote) {
                vault.updateComparators();
            }
        }
    };

    private IItemHandler itemCapability;

    private BlockPos controller;

    private BlockPos lastKnownPos;

    private boolean updateConnectivity;

    private int radius = 1;

    private int length = 1;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public static int getMaxLength(int radius) {
        return radius * 3;
    }

    public ItemStackHandler getInventoryOfBlock() {
        return this.inventory;
    }

    /** A comparator against any part reads the whole vault. */
    private void updateComparators() {
        boolean alongZ = ItemVaultBlock.getVaultAxis(this.getBlockState()) == EnumFacing.Axis.Z;
        BlockPos end = alongZ ? this.pos.add(this.radius - 1, this.radius - 1, this.length - 1)
            : this.pos.add(this.length - 1, this.radius - 1, this.radius - 1);
        for (BlockPos part : BlockPos.getAllInBox(this.pos, end)) {
            this.world.updateComparatorOutputLevel(part, this.getBlockType());
        }
    }

    public void queueConnectivityUpdate() {
        this.updateConnectivity = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.lastKnownPos == null) {
            this.lastKnownPos = this.pos;
        } else if (!this.lastKnownPos.equals(this.pos)) {
            this.removeController(true);
            this.lastKnownPos = this.pos;
            return;
        }
        if (this.updateConnectivity) {
            this.updateConnectivity = false;
            if (!this.world.isRemote && this.isController()) {
                ConnectivityHandler.formMulti(this);
            }
        }
    }

    @Override
    public boolean isController() {
        return this.controller == null || this.controller.equals(this.pos);
    }

    @Override
    public BlockPos getController() {
        return this.isController() ? this.pos : this.controller;
    }

    @Override
    public BlockPos getLastKnownPos() {
        return this.lastKnownPos;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ItemVaultBlockEntity getControllerBlockEntity() {
        if (this.isController()) {
            return this;
        }
        TileEntity blockEntity = this.world.getTileEntity(this.controller);
        return blockEntity instanceof ItemVaultBlockEntity vault ? vault : null;
    }

    @Override
    public void setController(BlockPos controller) {
        if (this.world.isRemote || controller.equals(this.controller)) {
            return;
        }
        this.controller = controller;
        this.itemCapability = null;
        this.markDirty();
        this.sendData();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (this.world.isRemote) {
            return;
        }
        this.updateConnectivity = true;
        this.controller = null;
        this.radius = 1;
        this.length = 1;
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof ItemVaultBlock) {
            this.world.setBlockState(this.pos, state.withProperty(ItemVaultBlock.LARGE, false), 2);
        }
        this.itemCapability = null;
        this.markDirty();
        this.sendData();
    }

    @Override
    public void preventConnectivityUpdate() {
        this.updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof ItemVaultBlock) {
            this.world.setBlockState(this.pos,
                state.withProperty(ItemVaultBlock.LARGE, this.radius > 2), 2);
        }
        this.itemCapability = null;
        this.markDirty();
    }

    @Override
    public EnumFacing.Axis getMainConnectionAxis() {
        return this.getMainAxisOf(this);
    }

    @Override
    public int getMaxLength(EnumFacing.Axis longAxis, int width) {
        return longAxis == EnumFacing.Axis.Y ? this.getMaxWidth() : getMaxLength(width);
    }

    @Override
    public int getMaxWidth() {
        return 3;
    }

    @Override
    public int getHeight() {
        return this.length;
    }

    @Override
    public void setHeight(int height) {
        this.length = height;
    }

    @Override
    public int getWidth() {
        return this.radius;
    }

    @Override
    public void setWidth(int width) {
        this.radius = width;
    }

    @Override
    public boolean hasInventory() {
        return true;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            this.initCapability();
            return (T) this.itemCapability;
        }
        return super.getCapability(capability, side);
    }

    private void initCapability() {
        if (this.itemCapability != null) {
            return;
        }
        if (!this.isController()) {
            ItemVaultBlockEntity controllerBlockEntity = this.getControllerBlockEntity();
            if (controllerBlockEntity == null) {
                return;
            }
            controllerBlockEntity.initCapability();
            this.itemCapability = controllerBlockEntity.itemCapability;
            return;
        }

        boolean alongZ = ItemVaultBlock.getVaultAxis(this.getBlockState()) == EnumFacing.Axis.Z;
        IItemHandlerModifiable[] parts =
            new IItemHandlerModifiable[this.length * this.radius * this.radius];
        for (int along = 0; along < this.length; along++) {
            for (int first = 0; first < this.radius; first++) {
                for (int second = 0; second < this.radius; second++) {
                    BlockPos vaultPos = alongZ ? this.pos.add(first, second, along)
                        : this.pos.add(along, first, second);
                    ItemVaultBlockEntity vaultAt = ConnectivityHandler.partAt(
                        ItemVaultBlockEntity.class, this.world, vaultPos);
                    parts[along * this.radius * this.radius + first * this.radius + second] =
                        vaultAt != null ? vaultAt.inventory : new ItemStackHandler(0);
                }
            }
        }
        this.itemCapability = new VersionedInventoryWrapper(parts);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        BlockPos controllerBefore = this.controller;
        int previousRadius = this.radius;
        int previousLength = this.length;

        this.updateConnectivity = tag.hasKey("Uninitialized");
        this.lastKnownPos = tag.hasKey("LastKnownPos")
            ? NBTUtil.getPosFromTag(tag.getCompoundTag("LastKnownPos")) : null;
        this.controller = tag.hasKey("Controller")
            ? NBTUtil.getPosFromTag(tag.getCompoundTag("Controller")) : null;
        if (this.isController()) {
            this.radius = tag.getInteger("Size");
            this.length = tag.getInteger("Length");
        }
        if (!clientPacket) {
            this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
            return;
        }

        boolean changeOfController = controllerBefore == null
            ? this.controller != null : !controllerBefore.equals(this.controller);
        if (this.world != null
            && (changeOfController || previousRadius != this.radius
            || previousLength != this.length)) {
            this.itemCapability = null;
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.updateConnectivity) {
            tag.setBoolean("Uninitialized", true);
        }
        if (this.lastKnownPos != null) {
            tag.setTag("LastKnownPos", NBTUtil.createPosTag(this.lastKnownPos));
        }
        if (this.isController()) {
            tag.setInteger("Size", this.radius);
            tag.setInteger("Length", this.length);
        } else {
            tag.setTag("Controller", NBTUtil.createPosTag(this.controller));
        }
        super.write(tag, clientPacket);
        if (!clientPacket) {
            tag.setTag("Inventory", this.inventory.serializeNBT());
        }
        return tag;
    }

    public void dropContents() {
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                net.minecraft.block.Block.spawnAsEntity(this.world, this.pos, stack);
            }
        }
    }
}
