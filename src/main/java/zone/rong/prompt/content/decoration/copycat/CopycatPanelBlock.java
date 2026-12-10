/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.copycat;

import net.minecraft.block.BlockDirectional;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A copycat panel. It is a thin slice of a block, placed against the face you click.
 *
 * <p>Create's copycats take on the look of whatever block you put in them, through a model baked
 * per neighbour at render time. Prompt's keep their own copper look. See
 * {@code docs/divergences.md}.
 */
public class CopycatPanelBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockDirectional.FACING;

    private static final double THICKNESS = 2 / 16.0D;

    public CopycatPanelBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing.getOpposite());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(FACING)) {
            case DOWN: return new AxisAlignedBB(0, 0, 0, 1, THICKNESS, 1);
            case UP: return new AxisAlignedBB(0, 1 - THICKNESS, 0, 1, 1, 1);
            case NORTH: return new AxisAlignedBB(0, 0, 0, 1, 1, THICKNESS);
            case SOUTH: return new AxisAlignedBB(0, 0, 1 - THICKNESS, 1, 1, 1);
            case WEST: return new AxisAlignedBB(0, 0, 0, THICKNESS, 1, 1);
            default: return new AxisAlignedBB(1 - THICKNESS, 0, 0, 1, 1, 1);
        }
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
