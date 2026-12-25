/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A kinetic block that faces one of the four horizontal directions.
 */
public abstract class HorizontalKineticBlock extends KineticBlock {

    public static final PropertyDirection HORIZONTAL_FACING = BlockHorizontal.FACING;

    protected HorizontalKineticBlock(BlockProperties properties) {
        super(properties);
    }

    /**
     * The horizontal direction a neighbour's shaft already points along, so a placed component
     * lines up with it. Null when the neighbours disagree or none offers a shaft.
     */
    public static EnumFacing getPreferredHorizontalFacing(World world, BlockPos pos) {
        EnumFacing preferred = null;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            BlockPos neighbourPos = pos.offset(side);
            IBlockState neighbourState = world.getBlockState(neighbourPos);
            if (!(neighbourState.getBlock() instanceof IRotate rotate)) {
                continue;
            }
            if (!rotate.hasShaftTowards(world, neighbourPos, neighbourState, side.getOpposite())) {
                continue;
            }
            if (preferred != null && preferred.getAxis() != side.getAxis()) {
                return null;
            }
            preferred = side;
        }
        return preferred;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(HORIZONTAL_FACING)));
    }
}
