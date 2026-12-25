/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort.frogport;

import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;

/**
 * A frogport. It takes the packages addressed to it and feeds them into the inventory it was
 * placed against.
 *
 * <p>Create's frogport hangs off a chain conveyor, plucks packages from it with an animated arm
 * and serves an inventory the player picks on a map. Prompt's hangs off nothing. It takes
 * deliveries through its item handler and serves the inventory it faces.
 */
public class FrogportBlockEntity extends PackagePortBlockEntity {

    /** Which way the model looks, set from where the player stood. Not a blockstate. */
    public float passiveYaw;

    private EnumFacing targetSide = EnumFacing.DOWN;

    public void setTargetSide(EnumFacing side) {
        this.targetSide = side;
        this.markDirty();
        this.sendData();
    }

    public EnumFacing getTargetSide() {
        return this.targetSide;
    }

    @Override
    @Nullable
    protected IItemHandler getExportTarget() {
        TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(this.targetSide));
        if (blockEntity == null) {
            return null;
        }
        EnumFacing from = this.targetSide.getOpposite();
        return blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from)
            ? blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from)
            : null;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setFloat("PassiveYaw", this.passiveYaw);
        tag.setInteger("TargetSide", this.targetSide.getIndex());
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.passiveYaw = tag.getFloat("PassiveYaw");
        this.targetSide = EnumFacing.byIndex(tag.getInteger("TargetSide"));
    }
}
