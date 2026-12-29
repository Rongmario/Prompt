/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.trains.track.TrackVoxelShapes;
import zone.rong.prompt.content.trains.track.TrackPropagator;
import zone.rong.prompt.content.trains.track.TrackMaterial;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.trains.signal.TrackCrossings;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.trains.bogey.BogeySizes;
import zone.rong.prompt.content.trains.entity.TrainMigration;
import zone.rong.prompt.content.trains.entity.TravellingPoint;
import zone.rong.prompt.content.trains.graph.EdgeData;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import zone.rong.prompt.content.trains.observer.TrackObserver;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleEntry;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.condition.ScheduleWaitCondition;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.track.TrackShape;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Covers the track graph, which is pure geometry and bookkeeping once the walk has handed it node
 * locations. The walk itself reads block states out of a world, so it is verified in game.
 */
public final class TrainsSelfCheck {

    private TrainsSelfCheck() {}

    public static void main(String[] args) {
        if (!TrainsSelfCheck.class.desiredAssertionStatus()) {
            throw new IllegalStateException("Run with -ea, the checks are assertions");
        }
        shapes();
        nodeLocations();
        edges();
        graphs();
        bogeySizes();
        travelling();
        migration();
        lineIntersection();
        edgePoints();
        signalGroups();
        schedules();
        System.out.println("  ok Trains");
        System.out.println("trains self-checks passed");
    }

    /** Fifteen values is what makes the shape fit 1.12.2's four metadata bits. */
    private static void shapes() {
        assert TrackShape.values().length == 15;

        for (TrackShape shape : TrackShape.values()) {
            assert shape.rotate(Rotation.NONE) == shape;
            assert shape.mirror(Mirror.NONE) == shape;
            TrackShape turned = shape;
            for (int i = 0; i < 4; i++) {
                turned = turned.rotate(Rotation.CLOCKWISE_90);
            }
            assert turned == shape : "four quarter turns are not a full turn: " + shape;
        }

        assert TrackShape.ZO.rotate(Rotation.CLOCKWISE_90) == TrackShape.XO;
        assert TrackShape.AS.rotate(Rotation.CLOCKWISE_90) == TrackShape.AW;
        assert TrackShape.PD.mirror(Mirror.FRONT_BACK) == TrackShape.ND;

        assert TrackShape.CR_O.isJunction();
        assert !TrackShape.ZO.isJunction();
        assert TrackShape.AN.isAscending();
        assert !TrackShape.CR_D.isAscending();

        assert TrackShape.combine(TrackShape.ZO, TrackShape.XO) == TrackShape.CR_O;
        assert TrackShape.combine(TrackShape.XO, TrackShape.ZO) == TrackShape.CR_O;
        assert TrackShape.combine(TrackShape.PD, TrackShape.ND) == TrackShape.CR_D;
        assert TrackShape.combine(TrackShape.ZO, TrackShape.PD) == TrackShape.CR_PDZ;
        assert TrackShape.combine(TrackShape.ZO, TrackShape.ZO) == null;
        assert TrackShape.combine(TrackShape.AN, TrackShape.XO) == null;
    }

    /**
     * Locations are stored doubled, so a node on a block's centre and a node on its edge are both
     * whole numbers and can be looked up without rounding.
     */
    private static void nodeLocations() {
        TrackNodeLocation center = new TrackNodeLocation(new Vec3d(4.5D, 7.0D, -2.5D)).in(0);
        assert center.getX() == 9 && center.getY() == 14 && center.getZ() == -5;
        assert center.getLocation().equals(new Vec3d(4.5D, 7.0D, -2.5D));

        TrackNodeLocation same = new TrackNodeLocation(new Vec3d(4.5D, 7.0D, -2.5D)).in(0);
        assert center.equals(same) && center.hashCode() == same.hashCode();

        TrackNodeLocation elsewhere = new TrackNodeLocation(new Vec3d(4.5D, 7.0D, -2.5D)).in(1);
        assert !center.equals(elsewhere) : "two dimensions share a node";

        NBTTagCompound tag = center.write();
        TrackNodeLocation read = TrackNodeLocation.read(tag);
        assert read.equals(center) && read.getDimension() == 0;

        // Eight blocks meet at a node on a block corner. A node on a block's own centre reaches
        // only that block and the one under it, which is where an ascending piece joins on.
        assert new TrackNodeLocation(new Vec3d(4.0D, 7.0D, 4.0D)).in(0).allAdjacent().size() == 8;
        assert new TrackNodeLocation(new Vec3d(4.5D, 7.0D, 4.5D)).in(0).allAdjacent().size() == 2;
    }

    private static void edges() {
        TrackEdge edge = edgeBetween(new Vec3d(0.5D, 1.0D, 0.5D), new Vec3d(0.5D, 1.0D, 8.5D));
        assert Math.abs(edge.getLength() - 8.0D) < 1.0E-6D;
        // Both ends of a straight edge face the way travel goes; the reverse is its own edge.
        assert edge.getDirection(true).equals(new Vec3d(0, 0, 1));
        assert edge.getDirection(false).equals(new Vec3d(0, 0, 1));
        assert edge.getPosition(0.5D).equals(new Vec3d(0.5D, 1.0D, 4.5D));

        // Travelling two blocks along an eight block edge is a quarter of the way.
        assert Math.abs(edge.incrementT(0, 2) - 0.25D) < 1.0E-6D;

        TrackEdge onwards = edgeBetween(new Vec3d(0.5D, 1.0D, 8.5D), new Vec3d(0.5D, 1.0D, 16.5D));
        assert edge.canTravelTo(onwards);

        TrackEdge sideways = edgeBetween(new Vec3d(0.5D, 1.0D, 8.5D), new Vec3d(8.5D, 1.0D, 8.5D));
        assert !edge.canTravelTo(sideways) : "a right angle is not a through route";

        // A wheel point rides a block above its rail, or a block under it when the bogey hangs.
        TravellingPoint wheel = new TravellingPoint(edge.node1, edge.node2, edge, 4);
        assert wheel.getPosition().y == 2.0D;
        wheel.upsideDown = true;
        assert wheel.getPosition().y == 0.0D;

        // A node on leaning track stands above its block, and is found again through its block.
        TrackNodeLocation raised = new TrackNodeLocation(0.5D, 3.0D, 0).raised(6);
        assert raised.getLocation().y == 3.375D;
        assert !raised.equals(new TrackNodeLocation(0.5D, 3.0D, 0));
        assert TrackNodeLocation.read(raised.write()).equals(raised);
        assert raised.allAdjacent().contains(new BlockPos(0, 3, 0));

        // A crossing is outlined as one plus-shaped solid, with no lines where its halves meet.
        int[] edges = { 0 };
        TrackVoxelShapes.of(TrackShape.CR_O)
            .forAllEdges((x0, y0, z0, x1, y1, z1) -> edges[0]++);
        assert edges[0] == 36 : edges[0];
    }

    private static void graphs() {
        TrackGraph graph = new TrackGraph();
        DiscoveredLocation first = location(0.5D, 1.0D, 0.5D);
        DiscoveredLocation second = location(0.5D, 1.0D, 8.5D);
        DiscoveredLocation third = location(0.5D, 1.0D, 16.5D);

        assert graph.createNodeIfAbsent(first);
        assert !graph.createNodeIfAbsent(location(0.5D, 1.0D, 0.5D)) : "same place, second node";
        graph.createNodeIfAbsent(second);
        graph.createNodeIfAbsent(third);
        graph.connectNodes(first, second);
        graph.connectNodes(second, third);

        assert graph.getNodes().size() == 3;
        TrackNode middle = graph.locateNode(second);
        assert middle != null;
        assert graph.getConnectionsFrom(middle).size() == 2 : "an edge is missing one direction";
        assert graph.findDisconnectedGraphs().isEmpty() : "a connected run split";

        // Breaking the middle leaves two runs that no longer reach each other.
        graph.removeNode(second);
        Set<TrackGraph> split = graph.findDisconnectedGraphs();
        assert split.size() == 1 : "a severed run did not split";
        TrackGraph other = split.iterator().next();
        assert graph.getNodes().size() == 1 && other.getNodes().size() == 1;

        roundTrip();
        crossing();
    }

    /** Two lines crossing in plan find each other, unless one passes well over the other. */
    private static void crossing() {
        TrackGraph along = straight(location(0.5D, 1.0D, 0.5D), location(0.5D, 1.0D, 8.5D));
        TrackGraph across = straight(location(-3.5D, 1.0D, 4.5D), location(4.5D, 1.0D, 4.5D));
        TrackGraph above = straight(location(-3.5D, 5.0D, 2.5D), location(4.5D, 5.0D, 2.5D));
        List<TrackCrossings.Crossing> found =
            TrackCrossings.find(List.of(along, across, above));
        assert found.size() == 1 : found.size();
        assert Math.abs(found.get(0).position() - 4) < 1.0E-6D;

        SignalEdgeGroup first = new SignalEdgeGroup(along.id);
        SignalEdgeGroup second = new SignalEdgeGroup(across.id);
        first.crossing.add(second);
        second.reserved = new SignalBoundary();
        assert first.isOccupiedUnless(new SignalBoundary());
    }

    private static TrackGraph straight(DiscoveredLocation from, DiscoveredLocation to) {
        TrackGraph graph = new TrackGraph();
        graph.createNodeIfAbsent(from);
        graph.createNodeIfAbsent(to);
        graph.connectNodes(from, to);
        return graph;
    }

    private static void roundTrip() {
        TrackGraph graph = new TrackGraph();
        DiscoveredLocation first = location(0.5D, 1.0D, 0.5D);
        DiscoveredLocation second = location(0.5D, 1.0D, 8.5D);
        graph.createNodeIfAbsent(first);
        graph.createNodeIfAbsent(second);
        graph.connectNodes(first, second);

        TrackGraph read = TrackGraph.read(graph.write());
        assert read.id.equals(graph.id);
        assert read.getNodes().size() == 2;
        TrackNode node = read.locateNode(first);
        assert node != null;
        assert read.getConnectionsFrom(node).size() == 1;
        assert node.getNormal().equals(new Vec3d(0, 1, 0));
        materials();
    }

    /** An edge keeps its material through a save, and a change of material takes a node. */
    private static void materials() {
        TrackMaterial narrow = TrackMaterial.register(new TrackMaterial(
            new ResourceLocation("prompt_check", "narrow"), new ResourceLocation("prompt_check", "narrow"),
            () -> null));
        DiscoveredLocation first = location(0.5D, 1.0D, 0.5D);
        DiscoveredLocation second = location(0.5D, 1.0D, 8.5D).withMaterial(narrow);
        TrackGraph read = TrackGraph.read(straight(first, second).write());
        TrackNode node = read.locateNode(first);
        assert node != null;
        assert read.getConnectionsFrom(node).values().iterator().next().getMaterial() == narrow;
        assert TrackPropagator.isValidGraphNodeLocation(first, List.of(second), false);
        assert !TrackPropagator.isValidGraphNodeLocation(second,
            List.of(location(0.5D, 1.0D, 9.5D).withMaterial(narrow)), false);
    }

    /** The large bogey's wheels are the bigger pair, and cycling wraps back round to the small. */
    private static void bogeySizes() {
        assert BogeySizes.SMALL.wheelRadius() < BogeySizes.LARGE.wheelRadius();
        assert BogeySizes.allSortedIncreasing().get(0) == BogeySizes.SMALL;
        assert BogeySizes.SMALL.nextBySize() == BogeySizes.LARGE;
        assert BogeySizes.LARGE.nextBySize() == BogeySizes.SMALL;
    }

    /**
     * A point walking a straight run of three nodes. Travel crosses a node without help, stops at
     * the end of the run, and reversing turns the point around in place.
     */
    private static void travelling() {
        TrackGraph graph = new TrackGraph();
        DiscoveredLocation first = location(0.5D, 1.0D, 0.5D);
        DiscoveredLocation second = location(0.5D, 1.0D, 8.5D);
        DiscoveredLocation third = location(0.5D, 1.0D, 16.5D);
        graph.createNodeIfAbsent(first);
        graph.createNodeIfAbsent(second);
        graph.createNodeIfAbsent(third);
        graph.connectNodes(first, second);
        graph.connectNodes(second, third);

        TrackNode node1 = graph.locateNode(first);
        TrackNode node2 = graph.locateNode(second);
        TravellingPoint point =
            new TravellingPoint(node1, node2, graph.getConnection(node1, node2), 0);

        assert Math.abs(point.travel(graph, 4, point.random()) - 4) < 1.0E-6D;
        assert Math.abs(point.position - 4) < 1.0E-6D;
        assert !point.blocked;

        // Four more blocks puts the point on the second edge, two blocks along it.
        point.travel(graph, 10, point.random());
        assert point.node1 == node2 : "the point did not cross the middle node";
        assert Math.abs(point.position - 6) < 1.0E-6D;

        double traveled = point.travel(graph, 10, point.random());
        assert point.blocked : "the point ran off the end without noticing";
        assert Math.abs(traveled - 2) < 1.0E-6D : "a blocked point reported the wrong distance";

        Vec3d before = point.getPosition();
        point.reverse(graph);
        assert point.getPosition().equals(before) : "reversing moved the point";
        assert point.node1 == graph.locateNode(third);

        // Backwards is now forwards, so the run ends at the other end of the track.
        point.travel(graph, 20, point.random());
        assert point.blocked;
        assert point.node2 == node1 : "the point stopped short of the far node";
        assert Math.abs(point.position - 8) < 1.0E-6D;
    }

    /**
     * A point lifted off a graph and put back on another. The same two nodes are the easy case;
     * a graph rebuilt with different nodes along the same line has to be matched by position.
     */
    private static void migration() {
        TrackGraph graph = new TrackGraph();
        DiscoveredLocation first = location(0.5D, 1.0D, 0.5D);
        DiscoveredLocation second = location(0.5D, 1.0D, 8.5D);
        graph.createNodeIfAbsent(first);
        graph.createNodeIfAbsent(second);
        graph.connectNodes(first, second);

        TrackNode node1 = graph.locateNode(first);
        TrackNode node2 = graph.locateNode(second);
        TravellingPoint point =
            new TravellingPoint(node1, node2, graph.getConnection(node1, node2), 3);
        TrainMigration migration = new TrainMigration(point);

        TrackGraphLocation sameGraph = migration.tryMigratingTo(graph);
        assert sameGraph != null && Math.abs(sameGraph.position - 3) < 1.0E-6D;

        // The run now ends halfway along, so the point lands on the near piece at the same spot.
        TrackGraph rebuilt = new TrackGraph();
        DiscoveredLocation middle = location(0.5D, 1.0D, 4.5D);
        rebuilt.createNodeIfAbsent(first);
        rebuilt.createNodeIfAbsent(middle);
        rebuilt.connectNodes(first, middle);

        TrackGraphLocation moved = migration.tryMigratingTo(rebuilt);
        assert moved != null : "the point did not find the rebuilt run";
        assert Math.abs(moved.position - 3) < 1.0E-3D : "the point moved along the run";

        // Nothing within reach that runs the same way, so there is nowhere to put it.
        TrackGraph elsewhere = new TrackGraph();
        DiscoveredLocation far1 = location(0.5D, 1.0D, 200.5D);
        DiscoveredLocation far2 = location(0.5D, 1.0D, 208.5D);
        elsewhere.createNodeIfAbsent(far1);
        elsewhere.createNodeIfAbsent(far2);
        elsewhere.connectNodes(far1, far2);
        assert migration.tryMigratingTo(elsewhere) == null;

        TrainMigration read = TrainMigration.read(migration.write());
        TrackGraphLocation afterRead = read.tryMigratingTo(graph);
        assert afterRead != null && Math.abs(afterRead.position - 3) < 1.0E-6D;
    }

    /** What train collision is built on: where two spans of track cross, flattened onto the ground. */
    private static void lineIntersection() {
        Vec3d alongZ = new Vec3d(0, 0, 1);
        Vec3d alongX = new Vec3d(1, 0, 0);

        double[] crossing = VecHelper.intersect(new Vec3d(0, 0, 0), new Vec3d(-4, 0, 6), alongZ,
            alongX, EnumFacing.Axis.Y);
        assert crossing != null;
        assert Math.abs(crossing[0] - 6) < 1.0E-6D : "wrong distance along the first line";
        assert Math.abs(crossing[1] - 4) < 1.0E-6D : "wrong distance along the second line";

        assert VecHelper.intersect(new Vec3d(0, 0, 0), new Vec3d(4, 0, 0), alongZ, alongZ,
            EnumFacing.Axis.Y) == null : "two parallel lines reported a crossing";

        // Behind the start counts as a negative distance, which is what rules a meeting out.
        double[] behind = VecHelper.intersect(new Vec3d(0, 0, 0), new Vec3d(-4, 0, -6), alongZ,
            alongX, EnumFacing.Axis.Y);
        assert behind != null && behind[0] < 0;
    }


    /**
     * Points sit on both directions of an edge, in order, and a signal is what makes the edge stop
     * answering with one group for the whole span.
     */
    private static void edgePoints() {
        TrackGraph graph = new TrackGraph();
        DiscoveredLocation first = location(0.5D, 1.0D, 0.5D);
        DiscoveredLocation second = location(0.5D, 1.0D, 8.5D);
        graph.createNodeIfAbsent(first);
        graph.createNodeIfAbsent(second);
        graph.connectNodes(first, second);

        TrackNode node1 = graph.locateNode(first);
        TrackNode node2 = graph.locateNode(second);
        assert node1 != null && node2 != null;
        TrackEdge forward = graph.getConnection(node1, node2);
        TrackEdge backward = graph.getConnection(node2, node1);
        assert forward != null && backward != null;

        EdgeData data = forward.getEdgeData();
        assert !data.hasSignalBoundaries();
        assert EdgeData.PASSIVE_GROUP.equals(data.getSingleSignalGroup());
        assert graph.id.equals(data.getEffectiveEdgeGroupId(graph))
            : "a passive edge did not fall back to the graph's own group";

        GlobalStation far = station(graph, first, second, 6);
        GlobalStation near = station(graph, first, second, 2);
        assert data.getPoints().size() == 2;
        assert data.getPoints().get(0) == near : "points are not ordered along the edge";
        assert data.next(EdgePointType.STATION, 0) == near;
        assert data.get(EdgePointType.STATION, 6) == far;

        // The far point from one end is the near one from the other.
        assert backward.getEdgeData().getPoints().get(0) == far
            : "the other direction of the edge is out of order";
        assert Math.abs(far.getLocationOn(backward) - 2) < 1.0E-6D;

        TrackObserver observer = EdgePointType.OBSERVER.create();
        observer.setId(UUID.randomUUID());
        observer.setLocation(first, second, 4);
        graph.addPoint(EdgePointType.OBSERVER, observer);
        assert data.next(EdgePointType.STATION, 2) == far : "the observer answered as a station";
        assert data.next(2) == observer;

        SignalBoundary boundary = EdgePointType.SIGNAL.create();
        boundary.setId(UUID.randomUUID());
        boundary.setLocation(first, second, 5);
        graph.addPoint(EdgePointType.SIGNAL, boundary);
        assert data.hasSignalBoundaries() : "a signal left the edge on one group";
        assert data.getEffectiveEdgeGroupId(graph) == null;

        UUID beforeSignal = UUID.randomUUID();
        UUID afterSignal = UUID.randomUUID();
        boundary.setGroup(true, beforeSignal);
        boundary.setGroup(false, afterSignal);
        assert afterSignal.equals(data.getGroupAtPosition(graph, 1));
        assert beforeSignal.equals(data.getGroupAtPosition(graph, 7));

        graph.removePoint(EdgePointType.SIGNAL, boundary.getId());
        assert !data.hasSignalBoundaries() : "the last signal left the edge split";
        assert graph.getPoints(EdgePointType.STATION).size() == 2;
        assert graph.getPoint(EdgePointType.STATION, near.getId()) == near;
    }

    /** A block is free only when no train stands in it and no signal has claimed it. */
    private static void signalGroups() {
        SignalEdgeGroup group = new SignalEdgeGroup(UUID.randomUUID());
        SignalBoundary claiming = EdgePointType.SIGNAL.create();
        SignalBoundary other = EdgePointType.SIGNAL.create();

        assert !group.isOccupiedUnless(claiming);
        group.reserved = claiming;
        assert !group.isOccupiedUnless(claiming) : "a signal was blocked by its own claim";
        assert group.isOccupiedUnless(other);

        UUID neighbour = UUID.randomUUID();
        group.putAdjacent(neighbour);
        assert group.adjacent.contains(neighbour);
        group.removeAdjacent(neighbour);
        assert group.adjacent.isEmpty();

        // Only the identity is saved. Trains, claims and neighbours are rebuilt every tick.
        group.putAdjacent(neighbour);
        SignalEdgeGroup read = SignalEdgeGroup.read(group.asFallback().write());
        assert read.id.equals(group.id);
        assert read.fallbackGroup;
        assert read.adjacent.isEmpty();
        assert read.reserved == null && read.trains.isEmpty();
    }

    /** A schedule is only ever read back out of a stack, so the whole shape has to survive NBT. */
    private static void schedules() {
        Schedule schedule = new Schedule();
        ScheduleEntry entry = new ScheduleEntry(new DestinationInstruction("Coal *"));
        entry.add(new ScheduledDelay(60));
        schedule.entries.add(entry);
        schedule.cyclic = false;
        schedule.savedProgress = 1;

        Schedule read = Schedule.fromTag(schedule.write());
        assert !read.cyclic;
        assert read.savedProgress == 1;
        assert read.entries.size() == 1;

        ScheduleEntry readEntry = read.entries.get(0);
        assert readEntry.instruction instanceof DestinationInstruction;
        assert "Coal *".equals(((DestinationInstruction) readEntry.instruction).getFilter());
        assert readEntry.instruction.supportsConditions();
        assert readEntry.conditionCount() == 1;

        ScheduleWaitCondition condition = readEntry.columns.get(0).get(0);
        assert condition instanceof ScheduledDelay;
        assert ((ScheduledDelay) condition).totalWaitTicks() == 60;
    }

    private static GlobalStation station(TrackGraph graph, TrackNodeLocation node1,
                                         TrackNodeLocation node2, double position) {
        GlobalStation station = EdgePointType.STATION.create();
        station.setId(UUID.randomUUID());
        station.setLocation(node1, node2, position);
        graph.addPoint(EdgePointType.STATION, station);
        return station;
    }

    private static DiscoveredLocation location(double x, double y, double z) {
        return new DiscoveredLocation(0, new Vec3d(x, y, z));
    }

    private static TrackEdge edgeBetween(Vec3d from, Vec3d to) {
        TrackNode node1 = new TrackNode(location(from.x, from.y, from.z), 1, new Vec3d(0, 1, 0));
        TrackNode node2 = new TrackNode(location(to.x, to.y, to.z), 2, new Vec3d(0, 1, 0));
        return new TrackEdge(node1, node2);
    }
}
