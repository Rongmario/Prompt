/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A component whose only job is to carry rotation along its axis.
 */
public abstract class AbstractSimpleShaftBlock extends RotatedPillarKineticBlock {

    protected AbstractSimpleShaftBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }
}
