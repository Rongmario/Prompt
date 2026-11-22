/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.gearbox;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;

/**
 * Takes rotation in on one of the four faces around its axis and hands it out on the other three,
 * reversed where the geometry demands it. The ratios are in
 * {@code RotationPropagator#getAxisModifier}.
 */
public class GearboxBlock extends RotatedPillarKineticBlock {

    public GearboxBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() != state.getValue(AXIS);
    }

    /**
     * Upright unless placed while sneaking, which is Create's behaviour. Create reaches a
     * horizontal gearbox through a separate item, which is not ported, so sneaking stands in.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        if (placer != null && placer.isSneaking()) {
            return this.getDefaultState().withProperty(AXIS, facing.getAxis());
        }
        return this.getDefaultState().withProperty(AXIS, EnumFacing.Axis.Y);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new GearboxBlockEntity();
    }
}
