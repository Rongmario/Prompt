/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/** An edge point that exactly one block entity owns, such as a station or an observer. */
public abstract class SingleBlockEntityEdgePoint extends TrackEdgePoint {

    public @Nullable BlockPos blockEntityPos;
    public int blockEntityDimension;

    public @Nullable BlockPos getBlockEntityPos() {
        return this.blockEntityPos;
    }

    public int getBlockEntityDimension() {
        return this.blockEntityDimension;
    }

    @Override
    public void blockEntityAdded(SmartBlockEntity blockEntity, boolean front) {
        this.blockEntityPos = blockEntity.getPos();
        this.blockEntityDimension = blockEntity.getWorld().provider.getDimension();
    }

    @Override
    public void blockEntityRemoved(BlockPos blockEntityPos, boolean front) {
        this.removeFromAllGraphs();
    }

    @Override
    public void invalidate(World world) {
        if (this.blockEntityPos != null) {
            this.invalidateAt(world, this.blockEntityPos);
        }
    }

    @Override
    public boolean canMerge() {
        return false;
    }

    @Override
    public void read(NBTTagCompound tag, boolean migration) {
        super.read(tag, migration);
        if (migration) {
            return;
        }
        this.blockEntityPos = NBTUtil.getPosFromTag(tag.getCompoundTag("BlockEntityPos"));
        this.blockEntityDimension = tag.getInteger("BlockEntityDimension");
    }

    @Override
    public void write(NBTTagCompound tag) {
        super.write(tag);
        if (this.blockEntityPos != null) {
            tag.setTag("BlockEntityPos", NBTUtil.createPosTag(this.blockEntityPos));
        }
        tag.setInteger("BlockEntityDimension", this.blockEntityDimension);
    }
}
