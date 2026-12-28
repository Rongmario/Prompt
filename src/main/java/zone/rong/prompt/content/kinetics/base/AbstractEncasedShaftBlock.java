/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * A full-block component that carries rotation along its axis.
 *
 * <p>Unlike a bare shaft it fills its cube, so it occludes and does not need its own shape.
 */
public abstract class AbstractEncasedShaftBlock extends RotatedPillarKineticBlock {

    protected AbstractEncasedShaftBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    /**
     * Prefers the axis a neighbour already offers, and falls back to the face that was clicked.
     * Sneaking skips the preference, which is how you force an axis.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        if (placer != null && placer.isSneaking()) {
            return this.getDefaultState().withProperty(AXIS, facing.getAxis());
        }
        EnumFacing.Axis preferred = getPreferredAxis(world, pos);
        return this.getDefaultState()
            .withProperty(AXIS, preferred == null ? facing.getAxis() : preferred);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, AXIS);
    }
}
