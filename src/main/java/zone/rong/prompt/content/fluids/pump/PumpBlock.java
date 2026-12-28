/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pump;

import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;

/**
 * The mechanical pump. It faces the way it pushes fluid, and a wrench turns it around. The pipes take
 * both its ends, so a cogwheel at its side turns it.
 */
public class PumpBlock extends DirectionalKineticBlock implements ICogWheel, IWrenchable {

    private static final AxisAlignedBB SHAPE_X =
        new AxisAlignedBB(0, 2 / 16.0D, 2 / 16.0D, 1, 14 / 16.0D, 14 / 16.0D);
    private static final AxisAlignedBB SHAPE_Y =
        new AxisAlignedBB(2 / 16.0D, 0, 2 / 16.0D, 14 / 16.0D, 1, 14 / 16.0D);
    private static final AxisAlignedBB SHAPE_Z =
        new AxisAlignedBB(2 / 16.0D, 2 / 16.0D, 0, 14 / 16.0D, 14 / 16.0D, 1);

    public PumpBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, FACING);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return switch (state.getValue(FACING).getAxis()) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    /**
     * Faces the player, or a pipe to the side when there is none that way. Sneaking points it away
     * from the player and ignores the pipes.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        if (placer == null) {
            return this.getDefaultState().withProperty(FACING, facing);
        }
        Vec3d look = placer.getLookVec();
        EnumFacing looking =
            EnumFacing.getFacingFromVector((float) look.x, (float) look.y, (float) look.z);
        if (placer.isSneaking()) {
            return this.getDefaultState().withProperty(FACING, looking);
        }

        EnumFacing pushing = looking.getOpposite();
        if (!FluidPipeBlock.canConnectTo(world, pos, pushing)) {
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side.getAxis() != looking.getAxis() && FluidPipeBlock.canConnectTo(world, pos, side)) {
                    pushing = side;
                }
            }
        }
        return this.getDefaultState().withProperty(FACING, pushing);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PumpBlockEntity();
    }

    /** A wrench flips which way the pump pushes. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos,
                state.withProperty(FACING, state.getValue(FACING).getOpposite()));
        }
        return EnumActionResult.SUCCESS;
    }
}
