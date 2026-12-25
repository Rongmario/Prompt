/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Whether a powered latch was last seen powered from the side. Its facing, output and back input
 * already fill 1.12.2's four metadata bits. See {@code docs/divergences.md}.
 */
public class PoweredLatchBlockEntity extends TileEntity {

    private boolean poweredSide;

    public boolean isPoweredSide() {
        return this.poweredSide;
    }

    public void setPoweredSide(boolean poweredSide) {
        this.poweredSide = poweredSide;
        this.markDirty();
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState,
                                 IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.poweredSide = tag.getBoolean("PoweredSide");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag.setBoolean("PoweredSide", this.poweredSide);
        return super.writeToNBT(tag);
    }
}
