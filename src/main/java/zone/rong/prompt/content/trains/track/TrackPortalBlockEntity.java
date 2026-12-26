/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import org.jspecify.annotations.Nullable;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** Where the track on the far side of the portal is, and which way it faces. */
public class TrackPortalBlockEntity extends SmartBlockEntity {

    private @Nullable BlockPos partner;
    private int partnerDimension;
    private EnumFacing partnerFacing = EnumFacing.NORTH;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public void bind(int dimension, BlockPos pos, EnumFacing facing) {
        this.partnerDimension = dimension;
        this.partner = pos;
        this.partnerFacing = facing;
        this.markDirty();
    }

    public @Nullable BlockPos getPartner() {
        return this.partner;
    }

    public int getPartnerDimension() {
        return this.partnerDimension;
    }

    public EnumFacing getPartnerFacing() {
        return this.partnerFacing;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.partner != null) {
            tag.setLong("Partner", this.partner.toLong());
            tag.setInteger("PartnerDimension", this.partnerDimension);
            tag.setInteger("PartnerFacing", this.partnerFacing.getHorizontalIndex());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.partner = tag.hasKey("Partner") ? BlockPos.fromLong(tag.getLong("Partner")) : null;
        this.partnerDimension = tag.getInteger("PartnerDimension");
        this.partnerFacing = EnumFacing.byHorizontalIndex(tag.getInteger("PartnerFacing"));
    }
}
