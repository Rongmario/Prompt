/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.foundation.block.IHaveBigOutline;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.jspecify.annotations.Nullable;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;

/**
 * The end of a run against a nether portal. The graph joins it to its partner in the other
 * dimension with an edge of no length.
 *
 * <p>Create keeps the four portal shapes on the track block itself. All but one of the sixteen
 * metadata values are taken, so this is a block of its own.
 */
public class TrackPortalBlock extends BaseBlock implements ITrackBlock, IHaveBigOutline {

    /** Towards the portal. */
    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB FLAT_BOX = new AxisAlignedBB(0, 0, 0, 1, 4 / 16.0D, 1);
    private static final AxisAlignedBB COLLISION_BOX = new AxisAlignedBB(0, 0, 0, 1, 2 / 16.0D, 1);

    public TrackPortalBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.SOUTH));
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TrackPortalBlockEntity();
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos from) {
        if (!world.isRemote
            && world.getBlockState(pos.offset(state.getValue(FACING))).getBlock() != Blocks.PORTAL) {
            world.destroyBlock(pos, true);
        }
    }

    /** The other side goes with this one, and only this one drops its track. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        super.breakBlock(world, pos, state);
        if (world.isRemote) {
            return;
        }
        TrackPropagator.onRailRemoved(world, pos, state);
        if (!(tile instanceof TrackPortalBlockEntity portal) || portal.getPartner() == null) {
            return;
        }
        WorldServer other = world.getMinecraftServer().getWorld(portal.getPartnerDimension());
        if (other.getTileEntity(portal.getPartner()) instanceof TrackPortalBlockEntity partner
            && pos.equals(partner.getPartner())) {
            other.setBlockToAir(portal.getPartner());
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        TrackPropagator.onRailAdded(world, pos, state);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.TRACK.get());
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(AllBlocks.TRACK.get());
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return FLAT_BOX;
    }

    @Override
    public VoxelShape getOutline(IBlockState state) {
        return TrackVoxelShapes.PORTAL.get(state.getValue(FACING));
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        return this.getOutline(state).bounds().offset(pos);
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return this.getOutline(state).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world,
                                                 BlockPos pos) {
        return COLLISION_BOX;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public Vec3d getUpNormal(IBlockAccess world, BlockPos pos, IBlockState state) {
        return new Vec3d(0, 1, 0);
    }

    @Override
    public List<Vec3d> getTrackAxes(IBlockAccess world, BlockPos pos, IBlockState state) {
        return Collections.singletonList(state.getValue(FACING).getAxis() == EnumFacing.Axis.X
            ? new Vec3d(1, 0, 0) : new Vec3d(0, 0, 1));
    }

    @Override
    public boolean supportsEdgePoints() {
        return false;
    }

    @Override
    public IBlockState getBogeyAnchor(IBlockAccess world, BlockPos pos, IBlockState state) {
        return AllBlocks.SMALL_BOGEY.getDefaultState()
            .withProperty(AbstractBogeyBlock.AXIS, state.getValue(FACING).getAxis());
    }

    @Override
    public double getElevationAtCenter(IBlockAccess world, BlockPos pos, IBlockState state) {
        return 0;
    }

    @Override
    public boolean trackEquals(IBlockState first, IBlockState second) {
        return first.getBlock() == second.getBlock()
            && first.getValue(FACING) == second.getValue(FACING);
    }

    @Override
    public Collection<DiscoveredLocation> getConnected(IBlockAccess world, BlockPos pos,
                                                       IBlockState state, int dimension,
                                                       @Nullable TrackNodeLocation fromEnd) {
        List<DiscoveredLocation> list = new ArrayList<>(
            ITrackBlock.super.getConnected(world, pos, state, dimension, fromEnd));
        TrackNodeLocation gate =
            new TrackNodeLocation(end(pos, state.getValue(FACING))).in(dimension);
        for (DiscoveredLocation end : list) {
            if (end.equals(gate)) {
                end.forceNode();
            }
        }
        if (fromEnd != null && fromEnd.equals(gate)
            && world.getTileEntity(pos) instanceof TrackPortalBlockEntity portal
            && portal.getPartner() != null) {
            list.add(new DiscoveredLocation(portal.getPartnerDimension(),
                end(portal.getPartner(), portal.getPartnerFacing()))
                .withNormal(new Vec3d(0, 1, 0))
                .withDirection(new Vec3d(portal.getPartnerFacing().getDirectionVec()))
                .forceNode());
        }
        return list;
    }

    /** The end of the block at {@code pos} which touches the portal. */
    private static Vec3d end(BlockPos pos, EnumFacing facing) {
        return new Vec3d(pos.getX() + 0.5D + facing.getXOffset() * 0.5D, pos.getY(),
            pos.getZ() + 0.5D + facing.getZOffset() * 0.5D);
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
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }
}
