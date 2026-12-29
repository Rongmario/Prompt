/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import java.util.Map;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;

import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.fluids.PipeConnection;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** A pipe's joins, which it remembers rather than reads off its neighbours each time. */
public class FluidPipeBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

    private static final int UNSET = -1;

    /** One bit a side, by {@link EnumFacing#getIndex()}. */
    private int openSides = UNSET;

    /** An encased pipe keeps the joins it was encased with. */
    private boolean locked;

    private Transport transport;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.WATER_SUPPLY, AllAdvancements.CROSS_STREAMS);
        behaviours.add(this.transport = new Transport(this));
        behaviours.add(new BracketedBlockEntityBehaviour(this));
    }

    public boolean isBracketed() {
        return this.getBehaviour(BracketedBlockEntityBehaviour.TYPE).getBracket() != null;
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        if (this.openSides != UNSET) {
            int turned = 0;
            for (EnumFacing side : EnumFacing.VALUES) {
                if (this.isOpenAt(side)) {
                    turned |= 1 << transform.rotateFacing(transform.mirrorFacing(side)).getIndex();
                }
            }
            this.setOpenSides(turned);
        }
        this.getBehaviour(BracketedBlockEntityBehaviour.TYPE).transform(transform);
    }

    public boolean hasOpenSides() {
        return this.openSides != UNSET;
    }

    public int getOpenSides() {
        return Math.max(0, this.openSides);
    }

    public boolean isOpenAt(EnumFacing side) {
        return (this.openSides & 1 << side.getIndex()) != 0;
    }

    public boolean isLocked() {
        return this.locked;
    }

    public void setOpenSides(int openSides) {
        if (this.openSides == openSides) {
            return;
        }
        this.openSides = openSides;
        this.markDirty();
        this.sendData();
    }

    public void lock(int openSides) {
        this.locked = true;
        this.setOpenSides(openSides);
    }

    public Map<EnumFacing, PipeConnection> takeFlows() {
        return this.transport.takeFlows();
    }

    @Override
    public void initialize() {
        if (!this.world.isRemote && this.openSides == UNSET) {
            FluidPipeBlock.updateOpenSides(this.world, this.pos, null, null);
        }
        super.initialize();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.openSides != UNSET) {
            tag.setByte("OpenSides", (byte) this.openSides);
        }
        tag.setBoolean("Locked", this.locked);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        int previous = this.openSides;
        this.openSides = tag.hasKey("OpenSides") ? tag.getByte("OpenSides") : UNSET;
        this.locked = tag.getBoolean("Locked");
        super.read(tag, clientPacket);
        if (clientPacket && previous != this.openSides && this.world != null) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    private final class Transport extends FluidTransportBehaviour {

        private Transport(SmartBlockEntity blockEntity) {
            super(blockEntity);
        }

        @Override
        public boolean canHaveFlowToward(IBlockState state, EnumFacing side) {
            return !FluidPipeBlockEntity.this.hasOpenSides() || FluidPipeBlockEntity.this.isOpenAt(side);
        }
    }
}
