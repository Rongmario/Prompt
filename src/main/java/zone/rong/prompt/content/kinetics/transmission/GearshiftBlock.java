/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission;

import java.util.Random;

import net.minecraft.block.Block;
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
import zone.rong.prompt.content.kinetics.RotationPropagator;
import zone.rong.prompt.content.kinetics.base.AbstractEncasedShaftBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * Reverses rotation on its far side while powered.
 *
 * <p>Flipping has to tear the network down and build it again, because every component downstream
 * now turns the other way. The rebuild happens on the next tick rather than immediately, so the
 * block state change has landed before anything reads it.
 */
public class GearshiftBlock extends AbstractEncasedShaftBlock {

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final int POWERED_BIT = 1 << 2;

    public GearshiftBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(AXIS, EnumFacing.Axis.Y)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, AxisHelper.AXES[meta % AxisHelper.AXES.length])
            .withProperty(POWERED, (meta & POWERED_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal() | (state.getValue(POWERED) ? POWERED_BIT : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand)
            .withProperty(POWERED, world.isBlockPowered(pos));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }
        boolean previouslyPowered = state.getValue(POWERED);
        if (previouslyPowered == world.isBlockPowered(pos)) {
            return;
        }
        this.detachKinetics(world, pos, true);
        world.setBlockState(pos, state.withProperty(POWERED, !previouslyPowered), 2);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof KineticBlockEntity kinetic) {
            kinetic.updateSpeed = true;
        }
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new GearshiftBlockEntity();
    }

    /**
     * @param reAttachNextTick whether to ask the propagator for a speed again once the state change
     *                         has landed
     */
    protected void detachKinetics(World world, BlockPos pos, boolean reAttachNextTick) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof KineticBlockEntity kinetic)) {
            return;
        }
        RotationPropagator.handleRemoved(world, pos, kinetic);

        if (reAttachNextTick) {
            world.scheduleUpdate(pos, this, 1);
        }
    }
}
