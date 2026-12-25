/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.chainDrive;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlock.Part;

/**
 * Holds which part of a chain row its drive is, which does not fit in block metadata.
 *
 * <p>Create has no block entity of its own here, it reuses the plain encased shaft one and keeps
 * the row in the block state. The fields are the whole reason this class exists.
 */
public class ChainDriveBlockEntity extends KineticBlockEntity {

    private Part part = Part.NONE;
    private boolean connectedAlongFirst;

    public Part getPart() {
        return this.part;
    }

    public boolean isConnectedAlongFirst() {
        return this.connectedAlongFirst;
    }

    public EnumFacing.Axis getConnectionAxis() {
        return ChainDriveBlock.getConnectionAxis(
            this.getBlockState().getValue(ChainDriveBlock.AXIS), this.connectedAlongFirst);
    }

    /**
     * Applies a resolved row. A change rebuilds the network, since the drive now reaches different
     * neighbours, and re-renders, since the state the renderer reads came from here.
     */
    public void setConnection(Part part, boolean connectedAlongFirst) {
        if (this.part == part && this.connectedAlongFirst == connectedAlongFirst) {
            return;
        }

        this.detachKinetics();
        this.removeSource();
        this.part = part;
        this.connectedAlongFirst = connectedAlongFirst;
        this.updateSpeed = true;
        this.markDirty();
        this.sendData();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setByte("Part", (byte) this.part.ordinal());
        tag.setBoolean("AlongFirst", this.connectedAlongFirst);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        Part previousPart = this.part;
        boolean previouslyAlongFirst = this.connectedAlongFirst;

        this.part = Part.values()[tag.getByte("Part")];
        this.connectedAlongFirst = tag.getBoolean("AlongFirst");

        super.read(tag, clientPacket);

        boolean changed = previousPart != this.part || previouslyAlongFirst != this.connectedAlongFirst;
        if (clientPacket && changed) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }
}
