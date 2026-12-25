/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * A block entity that knows how to send itself to the client.
 *
 * <p>The split between the disk form and the network form is {@link #readClient} and
 * {@link #writeClient}, which is what lets a subclass send less than it saves.
 */
public abstract class SyncedBlockEntity extends TileEntity {

    @Override
    public NBTTagCompound getUpdateTag() {
        return this.writeClient(super.getUpdateTag());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1, this.getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        this.readClient(packet.getNbtCompound());
    }

    public void readClient(NBTTagCompound tag) {
        this.readFromNBT(tag);
    }

    public NBTTagCompound writeClient(NBTTagCompound tag) {
        return this.writeToNBT(tag);
    }

    /**
     * Resends this block entity to every client watching it.
     */
    public void sendData() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.notifyBlockUpdate(this.pos, state, state, 3);
    }

    public void notifyUpdate() {
        this.markDirty();
        this.sendData();
    }
}
