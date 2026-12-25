/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.gantry;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;

/**
 * The pinion that rides a gantry shaft. It faces away from the shaft it is mounted on, and what it
 * carries is whatever is attached to its free face.
 *
 * <p>Its own rotation axis cannot be the shaft's, so a placement that would line the two up is
 * cycled to the other free axis instead.
 */
public class GantryCarriageBlock extends DirectionalAxisKineticBlock {

    public GantryCarriageBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        IBlockState state = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta,
            placer, hand);
        EnumFacing opposite = state.getValue(FACING).getOpposite();
        return cycleAxisIfNecessary(state, opposite, world.getBlockState(pos.offset(opposite)));
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new GantryCarriageBlockEntity();
    }

    /** A carriage with no shaft behind it has nothing to ride, so it breaks rather than float. */
    public boolean canSurvive(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing direction = state.getValue(FACING);
        IBlockState shaft = world.getBlockState(pos.offset(direction.getOpposite()));
        return GantryShaftBlock.isGantryShaft(shaft)
            && shaft.getValue(GantryShaftBlock.FACING).getAxis() != direction.getAxis();
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (fromPos.equals(pos.offset(state.getValue(FACING).getOpposite()))
            && !this.canSurvive(state, world, pos)) {
            world.destroyBlock(pos, true);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (player.isSneaking() || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote
            && world.getTileEntity(pos) instanceof GantryCarriageBlockEntity carriage) {
            carriage.checkValidGantryShaft();
        }
        return true;
    }

    protected static IBlockState cycleAxisIfNecessary(IBlockState state, EnumFacing direction,
                                                      IBlockState otherState) {
        if (!GantryShaftBlock.isGantryShaft(otherState)) {
            return state;
        }
        if (otherState.getValue(GantryShaftBlock.FACING).getAxis() == direction.getAxis()) {
            return state;
        }
        if (isValidGantryShaftAxis(state, otherState)) {
            return state;
        }
        return state.cycleProperty(AXIS_ALONG_FIRST_COORDINATE);
    }

    public static boolean isValidGantryShaftAxis(IBlockState carriageState, IBlockState shaftState) {
        return getValidGantryShaftAxis(carriageState)
            == shaftState.getValue(GantryShaftBlock.FACING).getAxis();
    }

    /** The one axis left over once the carriage's own rotation and its facing are taken. */
    public static EnumFacing.Axis getValidGantryShaftAxis(IBlockState state) {
        if (!(state.getBlock() instanceof GantryCarriageBlock block)) {
            return EnumFacing.Axis.Y;
        }
        return remainingAxis(block.getRotationAxis(state), state.getValue(FACING).getAxis());
    }

    public static EnumFacing.Axis getValidGantryPinionAxis(IBlockState state,
                                                           EnumFacing.Axis shaftAxis) {
        return remainingAxis(shaftAxis, state.getValue(FACING).getAxis());
    }

    private static EnumFacing.Axis remainingAxis(EnumFacing.Axis first, EnumFacing.Axis second) {
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            if (axis != first && axis != second) {
                return axis;
            }
        }
        return EnumFacing.Axis.Y;
    }
}
