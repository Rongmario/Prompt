/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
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
            .withProperty(AXIS, EnumFacing.Axis.values()[Math.min(meta & 3, 2)])
            .withProperty(TOP, (meta & 4) != 0)
            .withProperty(BOTTOM, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal() | (state.getValue(TOP) ? 4 : 0) | (state.getValue(BOTTOM) ? 8 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing.Axis along = facing.getAxis().isHorizontal() ? facing.getAxis()
            : placer == null ? EnumFacing.Axis.X : placer.getHorizontalFacing().getAxis();
        return this.getDefaultState()
            .withProperty(AXIS, along == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
    }

    /** The shaft stays level, so the wrench only swaps which way it runs. */
    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        return face.getAxis() != EnumFacing.Axis.Y ? state : state.withProperty(AXIS,
            state.getValue(AXIS) == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }
}
