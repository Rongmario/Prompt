/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/**
 * A block whose block entity takes part in a kinetic network.
 */
public abstract class KineticBlock extends BaseBlock implements IRotate, IWrenchable {

    protected KineticBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return false;
    }

    /**
     * Whether a state change leaves the network alone. A block that only changed its appearance
     * does not need the whole tree re-walked.
     */
    public boolean areStatesKineticallyEquivalent(IBlockState oldState, IBlockState newState) {
        if (oldState.getBlock() != newState.getBlock()) {
            return false;
        }
        return this.getRotationAxis(newState) == this.getRotationAxis(oldState);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (world.isRemote) {
            return;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof KineticBlockEntity kinetic)) {
            return;
        }
        if (kinetic.preventSpeedUpdate > 0) {
            return;
        }
        // Whatever was here before is gone, so the component starts from nothing and asks the
        // propagator for a speed on its next tick.
        kinetic.warnOfMovement();
        kinetic.clearKineticInformation();
        kinetic.updateSpeed = true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof SmartBlockEntity smart) {
            smart.destroy();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, net.minecraft.block.Block block,
                                BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof SmartBlockEntity smart) {
            smart.onNeighborChanged(fromPos);
        }
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }
}
