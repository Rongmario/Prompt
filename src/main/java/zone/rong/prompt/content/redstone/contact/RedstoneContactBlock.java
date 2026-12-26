/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.contact;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlock;

/**
 * Half of a redstone pair. Two contacts facing each other both emit a signal, which is how a
 * contraption carrying one triggers whatever a fixed one is wired to.
 */
public class RedstoneContactBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final int POWERED_BIT = 1 << 3;

    public RedstoneContactBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(POWERED, false));
    }

    public static boolean isContact(IBlockState state) {
        return state.getBlock() instanceof RedstoneContactBlock
            || state.getBlock() instanceof ElevatorContactBlock;
    }

    /** Whether something facing {@code direction} meets a contact looking back at it. */
    public static boolean hasValidContact(IBlockAccess world, BlockPos pos, EnumFacing direction) {
        IBlockState state = world.getBlockState(pos.offset(direction));
        return isContact(state) && facingOf(state) == direction.getOpposite();
    }

    public static EnumFacing facingOf(IBlockState state) {
        if (state.getBlock() instanceof ElevatorContactBlock) {
            return state.getValue(ElevatorContactBlock.FACING);
        }
        return state.getValue(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing looking = placer == null ? facing
            : EnumFacing.getDirectionFromEntityLiving(pos, placer).getOpposite();
        IBlockState state = this.getDefaultState().withProperty(FACING, looking);

        // A contact placed straight onto another one faces it, which is almost always the intent.
        EnumFacing placeDirection = facing.getOpposite();
        if ((placer != null && placer.isSneaking())
            || hasValidContact(world, pos, placeDirection)) {
            state = state.withProperty(FACING, placeDirection);
        }
        return state.withProperty(POWERED,
            hasValidContact(world, pos, state.getValue(FACING)));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote || !fromPos.equals(pos.offset(state.getValue(FACING)))) {
            return;
        }
        boolean hasValidContact = hasValidContact(world, pos, state.getValue(FACING));
        if (state.getValue(POWERED) != hasValidContact) {
            world.setBlockState(pos, state.withProperty(POWERED, hasValidContact));
        }
    }

    /**
     * The scheduled path, used by a contraption's own contact to release a block it powered as it
     * passed, once it is no longer there to hold it.
     */
    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        boolean hasValidContact = hasValidContact(world, pos, state.getValue(FACING));
        if (state.getValue(POWERED) != hasValidContact) {
            world.setBlockState(pos, state.withProperty(POWERED, hasValidContact));
        }
    }

    @Override
    public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return false;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return state.getValue(POWERED);
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      @Nullable EnumFacing side) {
        return side != null && state.getValue(FACING) != side.getOpposite();
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.getValue(POWERED) && side != state.getValue(FACING).getOpposite() ? 15 : 0;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERED, (meta & POWERED_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? POWERED_BIT : 0);
    }
}
