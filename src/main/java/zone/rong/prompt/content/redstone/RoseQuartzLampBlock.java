/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * The rose quartz lamp. Powering one lamp lights it and darkens every other lamp in its cluster,
 * so a row of them works as a one-of-many selector.
 */
public class RoseQuartzLampBlock extends BaseBlock implements IWrenchable {

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public static final PropertyBool POWERING = PropertyBool.create("powering");

    public static final PropertyBool ACTIVATE = PropertyBool.create("activate");

    /** How far a cluster reaches, in steps along the axes. */
    private static final int CLUSTER_RANGE = 16;

    public RoseQuartzLampBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(POWERED, false)
            .withProperty(POWERING, false)
            .withProperty(ACTIVATE, false));
        this.setTickRandomly(false);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, POWERED, POWERING, ACTIVATE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(POWERED, (meta & 1) != 0)
            .withProperty(POWERING, (meta & 2) != 0)
            .withProperty(ACTIVATE, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(POWERED) ? 1 : 0)
            | (state.getValue(POWERING) ? 2 : 0)
            | (state.getValue(ACTIVATE) ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(POWERED, world.isBlockPowered(pos));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean isPowered = state.getValue(POWERED);
        if (isPowered == world.isBlockPowered(pos)) {
            return;
        }
        if (isPowered) {
            world.setBlockState(pos, state.cycleProperty(POWERED), 2);
            return;
        }
        forEachInCluster(world, pos, (clusterPos, clusterState) -> {
            world.setBlockState(clusterPos, clusterState.withProperty(POWERING, false), 2);
            this.scheduleActivation(world, clusterPos);
        });
        world.setBlockState(pos, state.withProperty(POWERED, true)
            .withProperty(POWERING, true)
            .withProperty(ACTIVATE, true), 2);
        world.notifyNeighborsOfStateChange(pos, this, false);
        this.scheduleActivation(world, pos);
    }

    private void scheduleActivation(World world, BlockPos pos) {
        if (!world.isUpdateScheduled(pos, this)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    private void forEachInCluster(World world, BlockPos origin,
                                  BiConsumer<BlockPos, IBlockState> callback) {
        List<BlockPos> frontier = new LinkedList<>();
        Set<BlockPos> visited = new HashSet<>();
        frontier.add(origin);
        visited.add(origin);
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.remove(0);
            for (EnumFacing direction : EnumFacing.values()) {
                BlockPos next = pos.offset(direction);
                if (manhattanDistance(next, origin) > CLUSTER_RANGE || !visited.add(next)) {
                    continue;
                }
                IBlockState state = world.getBlockState(next);
                if (state.getBlock() != this) {
                    continue;
                }
                callback.accept(next, state);
                frontier.add(next);
            }
        }
    }

    private static int manhattanDistance(BlockPos from, BlockPos to) {
        return Math.abs(from.getX() - to.getX()) + Math.abs(from.getY() - to.getY())
            + Math.abs(from.getZ() - to.getZ());
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        boolean wasPowering = state.getValue(POWERING);
        boolean shouldPower = state.getValue(ACTIVATE);
        if (wasPowering || shouldPower) {
            world.setBlockState(pos, state.withProperty(ACTIVATE, false)
                .withProperty(POWERING, shouldPower), 2);
        }
        world.notifyNeighborsOfStateChange(pos, this, false);
    }

    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        return state.cycleProperty(POWERING);
    }

    /** The wrench flips the one lamp and has the rest of the cluster looked at again. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        EnumActionResult result = IWrenchable.super.onWrenched(state, world, pos, face, player);
        if (!world.isRemote) {
            this.forEachInCluster(world, pos, (clusterPos, clusterState) ->
                world.notifyNeighborsOfStateChange(clusterPos, this, false));
        }
        return result;
    }

    /** The lamp is a full block, and without this it would pass on the power it is given. */
    @Override
    public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return false;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (side == null) {
            return 0;
        }
        IBlockState towards = world.getBlockState(pos.offset(side.getOpposite()));
        if (towards.getBlock() == this) {
            return 0;
        }
        // A comparator reads how far away the lit lamp in the row is.
        if (towards.getBlock() == Blocks.UNPOWERED_COMPARATOR
            || towards.getBlock() == Blocks.POWERED_COMPARATOR) {
            return getDistanceToPowered(world, pos, side);
        }
        return state.getValue(POWERING) ? 15 : 0;
    }

    private int getDistanceToPowered(IBlockAccess world, BlockPos pos, EnumFacing column) {
        BlockPos.MutableBlockPos current = new BlockPos.MutableBlockPos(pos);
        for (int power = 15; power > 0; power--) {
            IBlockState state = world.getBlockState(current);
            if (state.getBlock() != this) {
                return 0;
            }
            if (state.getValue(POWERING)) {
                return power;
            }
            current.move(column);
        }
        return 0;
    }
}
