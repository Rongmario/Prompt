/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import net.minecraft.util.EnumHand;
import zone.rong.prompt.AllItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.RayTraceResult;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn.ColumnCoords;
import zone.rong.prompt.content.redstone.contact.RedstoneContactBlock;

/**
 * A redstone contact that has been claimed by an elevator shaft. Powering one calls the platform to
 * that floor, and the platform arriving powers it back.
 *
 * <p>Facing times powering already fills the metadata, so {@code powered} and {@code calling} live
 * in {@link ElevatorContactBlockEntity} and reach the state through {@link #getActualState}.
 * {@code powering} stays in the state because every redstone lookup reads it.
 */
public class ElevatorContactBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyBool POWERING = PropertyBool.create("powering");
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyBool CALLING = PropertyBool.create("calling");

    private static final int POWERING_BIT = 1 << 3;

    public ElevatorContactBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.SOUTH)
            .withProperty(POWERING, false)
            .withProperty(POWERED, false)
            .withProperty(CALLING, false));
    }

    /** Null when the block is no contact at all, which is how a gather pass skips a position. */
    public static @Nullable ColumnCoords getColumnCoords(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!RedstoneContactBlock.isContact(state)) {
            return null;
        }
        return new ColumnCoords(pos.getX(), pos.getZ(), RedstoneContactBlock.facingOf(state));
    }

    /** Swaps a plain contact for this one, keeping the way it faces. */
    public static void convertToElevatorContact(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ElevatorContactBlock) {
            return;
        }
        world.setBlockState(pos, AllBlocks.ELEVATOR_CONTACT.getDefaultState()
            .withProperty(FACING, RedstoneContactBlock.facingOf(state)), 3);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (world.getTileEntity(pos) instanceof ElevatorContactBlockEntity contact) {
            return state.withProperty(POWERED, contact.isPowered())
                .withProperty(CALLING, contact.isCalling());
        }
        return state;
    }

    /**
     * A rising signal calls the platform here, and clears whatever floor was called before. The
     * platform arriving is the other direction, and comes in through {@link #scheduleActivation}.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote
            || !(world.getTileEntity(pos) instanceof ElevatorContactBlockEntity contact)) {
            return;
        }

        EnumFacing facing = state.getValue(FACING);
        if (fromPos.equals(pos.offset(facing))
            && state.getValue(POWERING) != RedstoneContactBlock.hasValidContact(world, pos, facing)) {
            this.scheduleActivation(world, pos);
        }

        boolean wasPowered = contact.isPowered();
        boolean powered = world.isBlockPowered(pos);
        if (wasPowered == powered) {
            return;
        }
        contact.setPowered(powered);

        if (wasPowered || contact.isCalling()) {
            return;
        }
        ColumnCoords coords = getColumnCoords(world, pos);
        if (coords != null) {
            this.callToContact(ElevatorColumn.getOrCreate(world, coords), world, pos);
        }
    }

    /** Makes this the called floor, and takes the call off every other contact in the column. */
    public void callToContact(ElevatorColumn column, World world, BlockPos pos) {
        for (BlockPos otherPos : column.getContacts()) {
            if (otherPos.equals(pos)) {
                continue;
            }
            if (world.getTileEntity(otherPos) instanceof ElevatorContactBlockEntity other) {
                other.setCalling(false);
                this.scheduleActivation(world, otherPos);
            }
        }

        if (world.getTileEntity(pos) instanceof ElevatorContactBlockEntity contact) {
            contact.setCalling(true);
        }
        world.notifyNeighborsOfStateChange(pos, this, false);

        column.target(pos.getY());
        column.markDirty();
    }

    public void scheduleActivation(World world, BlockPos pos) {
        if (!world.isUpdateScheduled(pos, this)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    /**
     * Recomputes the output signal. The platform having arrived is a one-shot flag on the block
     * entity, so reading it here is what consumes it.
     */
    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        boolean wasPowering = state.getValue(POWERING);
        boolean shouldPower = false;

        if (world.getTileEntity(pos) instanceof ElevatorContactBlockEntity contact) {
            shouldPower = contact.consumeActivation();
        }
        shouldPower |= RedstoneContactBlock.hasValidContact(world, pos, state.getValue(FACING));

        if (wasPowering || shouldPower) {
            world.setBlockState(pos, state.withProperty(POWERING, shouldPower), 2);
        }
        world.notifyNeighborsOfStateChange(pos, this, false);
    }

    @Override
    public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return false;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return state.getValue(POWERING);
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      @Nullable EnumFacing side) {
        return side == null || state.getValue(FACING) != side.getOpposite();
    }

    /** A contact never powers another one, or a column would hold itself called. */
    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (world.getBlockState(pos.offset(side.getOpposite())).getBlock() == this) {
            return 0;
        }
        return state.getValue(POWERING) ? 15 : 0;
    }

    /** Turns it, and back into a plain redstone contact wherever no elevator column uses it. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        EnumActionResult result = IWrenchable.super.onWrenched(state, world, pos, face, player);
        IBlockState turned = world.getBlockState(pos);
        if (world.isRemote || turned.getBlock() != this) {
            return result;
        }
        EnumFacing facing = turned.getValue(FACING);
        if (facing.getAxis().isVertical()
            || ElevatorColumn.get(world, new ColumnCoords(pos.getX(), pos.getZ(), facing)) == null) {
            world.setBlockState(pos, AllBlocks.REDSTONE_CONTACT.getDefaultState().withProperty(FACING, facing));
        }
        return result;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return new ItemStack(AllBlocks.REDSTONE_CONTACT.get());
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {
        drops.add(new ItemStack(AllBlocks.REDSTONE_CONTACT.get()));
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
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (player.getHeldItem(hand).getItem() == AllItems.WRENCH.get()) {
            return false;
        }
        if (world.isRemote) {
            ElevatorContactScreens.open(player, pos);
        }
        return true;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ElevatorContactBlockEntity();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERING, POWERED, CALLING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERING, (meta & POWERING_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERING) ? POWERING_BIT : 0);
    }
}
