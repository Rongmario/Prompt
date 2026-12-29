/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import zone.rong.prompt.content.trains.track.TrackPlacement;
import zone.rong.prompt.content.trains.track.TrackBlockItem;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumFacing;
import net.minecraft.item.ItemStack;
import com.mojang.authlib.GameProfile;
import java.util.UUID;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.TrackTargetingBehaviour;
import zone.rong.prompt.content.trains.track.TrackTargetingBlockItem;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.content.trains.track.TrackPropagator;
import zone.rong.prompt.content.trains.track.TrackShape;
import zone.rong.prompt.foundation.utility.Couple;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A quarter turn between two stubs of track: one curved edge, gone again with either end. */
public final class CurvedTrackCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("5b0c9d1e-7a2f-4c3b-8d6e-1f2a3b4c5d6e"), "platelayer");

    private static final Vec3d UP = new Vec3d(0, 1, 0);

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 1; x <= 14; x++) {
            for (int z = 1; z <= 34; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
        place(world, plot.add(2, 1, 2), TrackShape.XO);
        place(world, plot.add(10, 1, 10), TrackShape.ZO);

        BlockPos first = plot.add(2, 1, 2);
        BlockPos second = plot.add(10, 1, 10);
        TrackBlockEntity track = TrackBlockEntity.getOrCreate(world, first);
        track.addConnection(new BezierConnection(new Couple<>(first, second),
            new Couple<>(new Vec3d(first).add(1, 0, 0.5D), new Vec3d(second).add(0.5D, 0, 0)),
            new Couple<>(new Vec3d(1, 0, 0), new Vec3d(0, 0, -1)), new Couple<>(UP, UP), true,
            false));
        track.validateConnections();

        place(world, plot.add(2, 1, 20), TrackShape.XO);
        for (int x = 2; x <= 6; x++) {
            place(world, plot.add(x, 1, 32), TrackShape.XO);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos first = plot.add(2, 1, 2);
        BlockPos second = plot.add(10, 1, 10);
        // Other checks clear the railway, so the graph is built here.
        TrackPropagator.onRailAdded(world, first, world.getBlockState(first));
        TrackEdge curve = curveFrom(world, new Vec3d(first).add(1, 0, 0.5D));
        if (curve == null) {
            failures.add("no curved edge in the graph");
            return;
        }
        // A quarter circle of radius 7.5 is 11.78 long.
        if (Math.abs(curve.getLength() - 11.78D) > 0.2D) {
            failures.add("curve length " + curve.getLength());
        }
        if (curve.getDirection(true).x < 0.95D || curve.getDirection(false).z < 0.95D) {
            failures.add("curve headings " + curve.getDirection(true) + " and "
                + curve.getDirection(false));
        }
        roundTrip(world, curve, failures);
        if (!curve.getTurn().slowsTrains()) {
            failures.add("a quarter turn is taken at full speed");
        }
        placement(world, plot, failures);
        targeting(world, plot, failures);
        bogeyCycling(world, plot, failures);

        world.setBlockToAir(second);
        IBlockState left = world.getBlockState(first);
        if (left.getBlock() != AllBlocks.TRACK.get()
            || left.getValue(TrackBlock.SHAPE) != TrackShape.XO) {
            failures.add("the other end did not turn back into plain track: " + left);
        }
        if (curveFrom(world, new Vec3d(first).add(1, 0, 0.5D)) != null) {
            failures.add("the curve outlived its end");
        }
    }

    /** Track laid by two clicks: a quarter turn, then a refusal for too tight a one. */
    private static void placement(WorldServer world, BlockPos plot, List<String> failures) {
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.inventory.clear();
        BlockPos start = plot.add(2, 1, 20);
        ItemStack stack = new ItemStack(AllBlocks.TRACK.get(), 64);
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        TrackBlockItem item = (TrackBlockItem) stack.getItem();

        player.rotationYaw = -90;
        player.rotationPitch = 30;
        stack.onItemUse(player, world, start, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        if (!item.hasEffect(stack)) {
            failures.add("clicking track did not pick a start");
            return;
        }

        player.rotationYaw = 0;
        BlockPos end = plot.add(11, 1, 29);
        IBlockState along = AllBlocks.TRACK.getDefaultState()
            .withProperty(TrackBlock.SHAPE, TrackShape.ZO);
        TrackPlacement.Info tight = TrackPlacement.tryConnect(world, player, plot.add(5, 1, 23),
            along, stack, false, false);
        if (tight.valid || !"prompt.track.too_sharp".equals(tight.message)) {
            failures.add("a three block turn: " + tight.message);
        }

        player.setHeldItem(EnumHand.OFF_HAND, new ItemStack(AllBlocks.METAL_GIRDER.get()));
        TrackPlacement.Info shortfall = TrackPlacement.tryConnect(world, player, end, along, stack, false, false);
        if (shortfall.curve == null || !shortfall.curve.girder
            || !"prompt.track.not_enough_pavement".equals(shortfall.message)) {
            failures.add("one girder for a whole girder curve: " + shortfall.message);
        }

        ItemStack paving = new ItemStack(Blocks.STONE, 64);
        player.setHeldItem(EnumHand.OFF_HAND, paving);
        world.setBlockToAir(start.east().down());
        stack.onItemUse(player, world, end.down(), EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F,
            0.5F);
        if (world.getBlockState(start.east().down()).getBlock() != Blocks.STONE
            || paving.getCount() >= 64) {
            failures.add("nothing was paved under the new track");
        }
        player.setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);
        if (item.hasEffect(stack) || stack.getCount() >= 64) {
            failures.add("the second click laid nothing, " + stack.getCount() + " tracks left");
        }
        // One straight piece leads out of each end before the curve starts.
        if (curveFrom(world, new Vec3d(start).add(2, 0, 0.5D)) == null) {
            failures.add("no curve from a placed connection");
            return;
        }

        BlockPos curved = start.east();
        TrackBlockEntity track = (TrackBlockEntity) world.getTileEntity(curved);
        BlockPos far = track.getConnections().keySet().iterator().next();
        track.breakCurve(far, false);
        if (world.getBlockState(curved).getBlock() != AllBlocks.TRACK.get()
            || world.getBlockState(far).getBlock() != AllBlocks.TRACK.get()) {
            failures.add("a broken curve did not leave plain track at both ends");
        }
        if (curveFrom(world, new Vec3d(start).add(2, 0, 0.5D)) != null) {
            failures.add("a broken curve stayed in the graph");
        }
    }

    /** A spot picked with a signal in hand, on straight track and then on the curve. */
    private static void targeting(WorldServer world, BlockPos plot, List<String> failures) {
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.inventory.clear();
        player.rotationYaw = -90;
        player.rotationPitch = 30;
        ItemStack stack = new ItemStack(AllBlocks.TRACK_SIGNAL.get(), 8);
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        TrackTargetingBlockItem item = (TrackTargetingBlockItem) stack.getItem();
        BlockPos target = plot.add(3, 1, 32);
        TrackPropagator.onRailAdded(world, target, world.getBlockState(target));

        stack.onItemUse(player, world, target, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F,
            0.5F);
        if (!item.hasEffect(stack)) {
            failures.add("a signal could not pick straight track");
            return;
        }
        stack.onItemUse(player, world, plot.add(12, 0, 14), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1.0F, 0.5F);
        if (!world.isAirBlock(plot.add(12, 1, 14))) {
            failures.add("a signal was placed eighteen blocks from its track");
        }
        stack.onItemUse(player, world, plot.add(12, 0, 32), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1.0F, 0.5F);
        TrackTargetingBehaviour<?> behaviour = BlockEntityBehaviour.get(world,
            plot.add(12, 1, 32), TrackTargetingBehaviour.TYPE);
        if (behaviour == null || !target.equals(behaviour.getGlobalPosition())) {
            failures.add("the placed signal is not bound to the picked track");
            return;
        }
        TrackGraphLocation location = behaviour.determineGraphLocation();
        // Picked looking east, so the edge runs west from its first node.
        if (location == null
            || location.node1.getLocation().x <= location.node2.getLocation().x
            || Math.abs(location.node1.getLocation().x - location.position
                - (target.getX() + 0.5D)) > 0.01D) {
            failures.add("the signal's point is not on the picked track");
        }
        behaviour.tick();
        if (behaviour.getEdgePoint() == null) {
            failures.add("the signal put no point on the track");
        }
        UUID before = behaviour.getEdgePoint().getId();
        behaviour.flipDirection();
        behaviour.tick();
        if (behaviour.getEdgePoint() == null || behaviour.getEdgePoint().getId().equals(before)) {
            failures.add("turning a signal round left its old point");
        }

        // Another signal would share the point, but a station finds no room.
        ItemStack station = new ItemStack(AllBlocks.TRACK_STATION.get());
        if (((TrackTargetingBlockItem) station.getItem()).select(world, player, station, target,
            true, null)) {
            failures.add("a station could pick the signal's spot");
        }

        BlockPos first = plot.add(2, 1, 2);
        BezierTrackPointLocation spot = new BezierTrackPointLocation(plot.add(10, 1, 10), 10);
        if (!item.select(world, player, stack, first, true, spot)) {
            failures.add("a signal could not pick a curve");
            return;
        }
        stack.onItemUse(player, world, plot.add(12, 0, 6), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1.0F, 0.5F);
        behaviour = BlockEntityBehaviour.get(world, plot.add(12, 1, 6),
            TrackTargetingBehaviour.TYPE);
        if (behaviour == null || !spot.equals(behaviour.getTargetCurve())) {
            failures.add("the placed signal forgot its curve");
            return;
        }
        behaviour.tick();
        if (behaviour.getEdgePoint() == null) {
            failures.add("the signal put no point on the curve");
        }
    }

    private static void bogeyCycling(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos pos = plot.add(6, 2, 32);
        world.setBlockState(pos, AllBlocks.SMALL_BOGEY.getDefaultState()
            .withProperty(AbstractBogeyBlock.AXIS, EnumFacing.Axis.X));
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        for (AbstractBogeyBlock expected : new AbstractBogeyBlock[] {
            AllBlocks.LARGE_BOGEY.get(), AllBlocks.SMALL_BOGEY.get() }) {
            IBlockState state = world.getBlockState(pos);
            ((AbstractBogeyBlock) state.getBlock()).onWrenched(state, world, pos, EnumFacing.UP,
                player);
            IBlockState turned = world.getBlockState(pos);
            if (turned.getBlock() != expected
                || turned.getValue(AbstractBogeyBlock.AXIS) != EnumFacing.Axis.X) {
                failures.add("a wrenched bogey became " + turned);
                return;
            }
        }
    }

    private static void roundTrip(WorldServer world, TrackEdge curve, List<String> failures) {
        for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
            TrackNode node = graph.locateNode(curve.node1.getLocation());
            if (node == null) {
                continue;
            }
            TrackGraph copy = TrackGraph.read(graph.write());
            TrackNode from = copy.locateNode(curve.node1.getLocation());
            TrackNode to = copy.locateNode(curve.node2.getLocation());
            TrackEdge read = from == null || to == null ? null : copy.getConnection(from, to);
            if (read == null || read.getTurn() == null
                || Math.abs(read.getLength() - curve.getLength()) > 1.0E-6D) {
                failures.add("the curve did not survive saving");
            }
        }
    }

    private static TrackEdge curveFrom(WorldServer world, Vec3d start) {
        TrackNodeLocation location = new TrackNodeLocation(start).in(world);
        for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
            TrackNode node = graph.locateNode(location);
            if (node == null) {
                continue;
            }
            for (TrackEdge edge : graph.getConnectionsFrom(node).values()) {
                if (edge.getTurn() != null) {
                    return edge;
                }
            }
        }
        return null;
    }

    private static void place(WorldServer world, BlockPos pos, TrackShape shape) {
        world.setBlockState(pos,
            AllBlocks.TRACK.getDefaultState().withProperty(TrackBlock.SHAPE, shape));
    }
}
