/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;

/**
 * A girder with a shaft running through it. The shaft lies across the girder, so it turns about
 * the horizontal axis the girder does not run along.
 */
public class GirderEncasedShaftBlock extends AbstractSimpleShaftBlock {

    public static final PropertyBool TOP = PropertyBool.create("top");

    public static final PropertyBool BOTTOM = PropertyBool.create("bottom");

    public GirderEncasedShaftBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(AXIS, EnumFacing.Axis.X)
            .withProperty(TOP, false)
            .withProperty(BOTTOM, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS, TOP, BOTTOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, EnumFacing.Axis.values()[Math.min(meta & 3, 2)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state
            .withProperty(TOP, !isGirder(world, pos.up()))
            .withProperty(BOTTOM, !isGirder(world, pos.down()));
    }

    private static boolean isGirder(IBlockAccess world, BlockPos pos) {
        net.minecraft.block.Block block = world.getBlockState(pos).getBlock();
        return block instanceof GirderBlock || block instanceof GirderEncasedShaftBlock;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }
}
