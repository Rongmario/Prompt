/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;

/**
 * A fork in the track: the straight carries on the way the block faces, and a branch leaves it to
 * one side.
 *
 * <p>This block is Prompt's own. Create forks a line with a bezier curve, which is not ported, and
 * the shapes that are leave no room for a fork: a node sits half a block along the track's own
 * axis, so an ortho end lands in the middle of a block face and a diagonal end lands on a corner,
 * and the two never share one. All three ends here are face centres, so plain track joins the
 * switch on every side and the graph needs nothing new. See {@code docs/divergences.md}.
 *
 * <p>The three ends are the entry behind the block, the straight end in front, and the branch end
 * at one side. Both edges leave the entry, one running straight through the block and one cutting
 * across to the side, so the entry is the fork and the branch leaves it at forty five degrees.
 */
public class TrackSwitchBlock extends BaseBlock implements ITrackBlock {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    /** Which hand the branch leaves on, as seen by a train running the straight. */
    public static final PropertyBool RIGHT = PropertyBool.create("right");

    private static final AxisAlignedBB FLAT_BOX = new AxisAlignedBB(0, 0, 0, 1, 4 / 16.0D, 1);
    private static final AxisAlignedBB COLLISION_BOX = new AxisAlignedBB(0, 0, 0, 1, 2 / 16.0D, 1);

    public TrackSwitchBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.SOUTH)
            .withProperty(RIGHT, true));
    }

    public static EnumFacing branchFacing(IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        return state.getValue(RIGHT) ? facing.rotateY() : facing.rotateYCCW();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        EnumFacing straight = placer == null ? EnumFacing.SOUTH : placer.getHorizontalFacing();
        return this.getDefaultState().withProperty(FACING, straight);
    }

    /** An empty hand sends the branch the other way, which is the only thing to set here. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        IBlockState flipped = state.withProperty(RIGHT, !state.getValue(RIGHT));
        world.setBlockState(pos, flipped, 3);
        TrackPropagator.onRailRemoved(world, pos, state);
        TrackPropagator.onRailAdded(world, pos, flipped);
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote) {
            TrackPropagator.onRailAdded(world, pos, state);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (!world.isRemote) {
            TrackPropagator.onRailRemoved(world, pos, state);
        }
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos)
            && !TrackBlock.isTrack(world.getBlockState(pos.down()));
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
        Vec3d straight = new Vec3d(state.getValue(FACING).getDirectionVec());
        return Arrays.asList(straight, branchAxis(state));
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
    public boolean trackEquals(IBlockState first, IBlockState second) {
        return first.getBlock() == second.getBlock()
            && first.getValue(FACING) == second.getValue(FACING)
            && first.getValue(RIGHT).equals(second.getValue(RIGHT));
    }

    @Override
    public Collection<DiscoveredLocation> getConnected(IBlockAccess world, BlockPos pos,
                                                       IBlockState state, int dimension,
                                                       @Nullable TrackNodeLocation fromEnd) {
        Vec3d center = new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        Vec3d straight = new Vec3d(state.getValue(FACING).getDirectionVec());
        Vec3d entry = center.add(straight.scale(-0.5D));
        Vec3d ahead = center.add(straight.scale(0.5D));
        Vec3d branch = center.add(new Vec3d(branchFacing(state).getDirectionVec()).scale(0.5D));
        Vec3d chord = branch.subtract(entry);

        List<DiscoveredLocation> list = new ArrayList<>();
        if (fromEnd == null) {
            list.add(end(dimension, entry, straight).forceNode());
            list.add(end(dimension, ahead, straight));
            list.add(end(dimension, branch, chord));
            return list;
        }

        if (fromEnd.equals(new TrackNodeLocation(entry).in(dimension))) {
            list.add(end(dimension, ahead, straight));
            list.add(end(dimension, branch, chord));
        } else if (fromEnd.equals(new TrackNodeLocation(ahead).in(dimension))) {
            list.add(end(dimension, entry, straight).forceNode());
        } else if (fromEnd.equals(new TrackNodeLocation(branch).in(dimension))) {
            list.add(end(dimension, entry, chord).forceNode());
        }
        return list;
    }

    private static DiscoveredLocation end(int dimension, Vec3d at, Vec3d direction) {
        return new DiscoveredLocation(dimension, at)
            .withNormal(new Vec3d(0, 1, 0))
            .withDirection(direction);
    }

    /** The branch leaves the entry at forty five degrees, towards the side it is on. */
    private static Vec3d branchAxis(IBlockState state) {
        Vec3d straight = new Vec3d(state.getValue(FACING).getDirectionVec());
        Vec3d side = new Vec3d(branchFacing(state).getDirectionVec());
        return side.add(straight).normalize();
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(FACING, mirror.mirror(state.getValue(FACING)))
            .withProperty(RIGHT, !state.getValue(RIGHT));
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(RIGHT, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(RIGHT) ? 4 : 0);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, RIGHT);
    }
}
