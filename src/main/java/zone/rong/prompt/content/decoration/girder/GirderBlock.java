/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A metal girder. It grows an arm towards each girder beside it, and caps the run where one sits
 * above or below.
 */
public class GirderBlock extends BaseBlock {

    public static final PropertyBool X = PropertyBool.create("x");
    public static final PropertyBool Z = PropertyBool.create("z");
    public static final PropertyBool TOP = PropertyBool.create("top");
    public static final PropertyBool BOTTOM = PropertyBool.create("bottom");

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 8 / 16.0D, 1);

    public GirderBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(X, false).withProperty(Z, false)
            .withProperty(TOP, false).withProperty(BOTTOM, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, X, Z, TOP, BOTTOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state
            .withProperty(X, isGirder(world, pos.east()) || isGirder(world, pos.west()))
            .withProperty(Z, isGirder(world, pos.north()) || isGirder(world, pos.south()))
            .withProperty(TOP, !isGirder(world, pos.up()))
            .withProperty(BOTTOM, !isGirder(world, pos.down()));
    }

    private static boolean isGirder(IBlockAccess world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof GirderBlock;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return true;
    }
}
