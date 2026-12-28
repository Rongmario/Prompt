/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.waterwheel;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A three by three wheel. The block itself is the middle of the nine; the other eight are
 * {@link WaterWheelStructuralBlock}, placed and kept in step by this one's scheduled tick.
 *
 * <p>{@code EXTENSION} marks a wheel with another wheel behind it along its axis, which drops the
 * near side of its model so a row of them reads as one wide wheel.
 */
public class LargeWaterWheelBlock extends RotatedPillarKineticBlock {

    public static final PropertyBool EXTENSION = PropertyBool.create("extension");

    private static final int EXTENSION_BIT = 1 << 2;

    public LargeWaterWheelBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState().withProperty(EXTENSION, false));
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        return world.getTileEntity(pos) instanceof WaterWheelBlockEntity wheel
            && wheel.applyMaterialIfValid(player.getHeldItem(hand));
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        this.scheduleStructureCheck(world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }
        // A wheel behind this one along the axis makes this one an extension of it.
        EnumFacing behind = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.NEGATIVE,
            state.getValue(AXIS));
        boolean extension = world.getBlockState(pos.offset(behind)).getBlock() == this;
        if (state.getValue(EXTENSION) != extension) {
            world.setBlockState(pos, state.withProperty(EXTENSION, extension), 3);
        }
        this.scheduleStructureCheck(world, pos);
    }

    private void scheduleStructureCheck(World world, BlockPos pos) {
        if (world.isRemote || world.isUpdateScheduled(pos, this)) {
            return;
        }
        world.scheduleUpdate(pos, this, 1);
    }

    /**
     * Fills the eight blocks around the wheel with structural blocks pointing back at it, and
     * breaks the wheel if any of those blocks is taken by something else.
     */
    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        EnumFacing.Axis axis = state.getValue(AXIS);

        for (EnumFacing side : AxisHelper.DIRECTIONS) {
            if (side.getAxis() == axis) {
                continue;
            }
            for (int pass = 0; pass < 2; pass++) {
                boolean diagonal = pass == 1;
                EnumFacing target = diagonal ? rotateAround(side, axis) : side;
                BlockPos structurePos = (diagonal ? pos.offset(side) : pos).offset(target);
                IBlockState occupied = world.getBlockState(structurePos);
                IBlockState required = AllBlocks.WATER_WHEEL_STRUCTURAL.getDefaultState()
                    .withProperty(WaterWheelStructuralBlock.FACING, target.getOpposite());
                if (occupied == required) {
                    continue;
                }
                if (!occupied.getBlock().isReplaceable(world, structurePos)) {
                    world.destroyBlock(pos, false);
                    return;
                }
                world.setBlockState(structurePos, required, 3);
            }
        }

        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof WaterWheelBlockEntity wheel) {
            wheel.determineAndApplyFlowScore();
        }
    }

    /**
     * The next face a quarter turn clockwise about the wheel's axis, which is how the four
     * diagonals of the ring are reached from the four sides.
     */
    private static EnumFacing rotateAround(EnumFacing face, EnumFacing.Axis axis) {
        return switch (axis) {
            case X -> face.rotateAround(EnumFacing.Axis.X);
            case Y -> face.rotateY();
            case Z -> face.rotateAround(EnumFacing.Axis.Z);
        };
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == this.getRotationAxis(state);
    }

    /**
     * Nothing is drawn by the chunk renderer. The wheel is three blocks across, so it all comes
     * from the block entity renderer.
     */
    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new LargeWaterWheelBlockEntity();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS, EXTENSION);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return super.getStateFromMeta(meta & 3)
            .withProperty(EXTENSION, (meta & EXTENSION_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return super.getMetaFromState(state) | (state.getValue(EXTENSION) ? EXTENSION_BIT : 0);
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 2.25F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 2.5F;
    }
}
