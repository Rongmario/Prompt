/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.trains.signal.SignalType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.TravellingPoint.IEdgePointListener;
import zone.rong.prompt.content.trains.entity.TravellingPoint.ITrackSelector;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgeData;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.content.trains.station.GlobalStation;

/**
 * Where a train is going, and how it gets there.
 *
 * <p>A destination is a station, found by searching the graph outwards from whichever end of the
 * train leads. The search weighs distance against penalties for red signals, occupied stations and
 * other trains, so a train routes around a blocked line rather than queueing on it.
 *
 * <p>Once under way the train brakes to stop at the destination, and a scout point runs ahead of
 * it reading the signals so it stops at a red one instead of entering an occupied block.
 */
public class Navigation {

    private static final Vec3d UP = new Vec3d(0, 1, 0);

    public final Train train;

    public @Nullable GlobalStation destination;
    public double distanceToDestination;
    public double distanceStartedAt;
    public boolean destinationBehindTrain;
    /** Set on setting out on a long run, so the train sounds its tune as it arrives. */
    public boolean announceArrival;

    /** The edges still to take, as node pairs, in order. Consumed as the train crosses them. */
    public final List<TrackNode[]> currentPath = new ArrayList<>();

    private final TravellingPoint signalScout = new TravellingPoint();

    public @Nullable SignalWait waitingForSignal;
    private double distanceToNextCurve = -1;
    public double distanceToSignal = Double.MAX_VALUE;
    public int ticksWaitingForSignal;

    /** Set for the duration of one signal scan, because the scan's listener reads them. */
    private double scanDistance;
    private double brakingDistanceNoFlicker;

    public Navigation(Train train) {
        this.train = train;
    }

    /** Which signal a train is held at, and which of that signal's two sides it faces. */
    public static class SignalWait {

        public final UUID id;
        public final boolean primary;

        public SignalWait(UUID id, boolean primary) {
            this.id = id;
            this.primary = primary;
        }
    }

    private record ChainedGroup(SignalBoundary signal, boolean primary) {}

    /** The groups past the cross signal the scout is following, claimed together or not at all. */
    private final Map<UUID, ChainedGroup> waitingForChainedGroups = new HashMap<>();

    public boolean isActive() {
        return this.destination != null;
    }

    public void tick(World world) {
        if (this.destination == null) {
            return;
        }
        if (!this.checkDriver()) {
            this.cancelNavigation();
            return;
        }

        this.destination.reserveFor(this.train);

        double acceleration = this.train.acceleration();
        double brakingDistance = (this.train.speed * this.train.speed) / (2 * acceleration);
        double speedMod = this.destinationBehindTrain ? -1 : 1;
        // A train at a station looks a little way ahead before it pulls out, so it does not creep
        // out of the platform only to stop at a red signal right outside it.
        double preDepartureLookAhead = this.train.getCurrentStation() != null ? 4.5D : 0;

        if (this.train.graph != null) {
            this.distanceToNextCurve = -1;
            this.tickSignals(brakingDistance, speedMod, preDepartureLookAhead);
        }

        double targetDistance =
            this.waitingForSignal != null ? this.distanceToSignal : this.distanceToDestination;
        // Always overshoot a little, so the travelling point actually crosses the target and the
        // listener that reports arrival fires.
        targetDistance += 0.25D;

        if (targetDistance > 1 / 32.0D && this.train.getCurrentStation() != null) {
            if (this.waitingForSignal != null && this.distanceToSignal < preDepartureLookAhead) {
                this.ticksWaitingForSignal++;
                return;
            }
            this.train.leaveStation();
        }

        this.train.currentlyBackwards = this.destinationBehindTrain;

        if (targetDistance < -10) {
            this.cancelNavigation();
            return;
        }

        if (targetDistance - Math.abs(this.train.speed) < 1 / 32.0D) {
            this.train.speed = Math.max(targetDistance, 1 / 32.0D) * speedMod;
            return;
        }

        this.train.burnFuel();

        double topSpeed = this.train.maxSpeed();

        if (targetDistance < 10) {
            double maxApproachSpeed = topSpeed * (targetDistance / 10);
            if (this.train.speed * speedMod > maxApproachSpeed) {
                this.train.speed +=
                    (maxApproachSpeed - Math.abs(this.train.speed)) * 0.5D * speedMod;
                return;
            }
        }

        topSpeed *= this.train.throttle;
        double targetSpeed = targetDistance > brakingDistance ? topSpeed * speedMod : 0;

        if (this.distanceToNextCurve != -1) {
            double turnSpeed = Math.min(topSpeed, this.train.maxTurnSpeed());
            double slowingDistance =
                brakingDistance - turnSpeed * turnSpeed / (2 * acceleration);
            double approach =
                (this.distanceToNextCurve > slowingDistance ? topSpeed : turnSpeed) * speedMod;
            if (Math.abs(approach) < Math.abs(targetSpeed)) {
                targetSpeed = approach;
            }
        }

        this.train.targetSpeed = targetSpeed;
        this.train.approachTargetSpeed(1);
    }

    /**
     * Runs a scout point along the path ahead, claiming each signal block it can enter and
     * stopping at the first one it cannot.
     */
    private void tickSignals(double brakingDistance, double speedMod,
                             double preDepartureLookAhead) {
        if (this.waitingForSignal != null && this.currentSignalResolved()) {
            SignalBoundary signal = this.train.graph.getPoint(EdgePointType.SIGNAL,
                this.waitingForSignal.id);
            if (signal != null
                && signal.getType(this.waitingForSignal.primary) == SignalType.CROSS_SIGNAL) {
                this.waitingForChainedGroups.clear();
            }
            this.waitingForSignal = null;
        }

        TravellingPoint leadingPoint = this.destinationBehindTrain
            ? this.train.carriages.get(this.train.carriages.size() - 1).getTrailingPoint()
            : this.train.carriages.get(0).getLeadingPoint();

        if (this.waitingForSignal == null) {
            this.distanceToSignal = Double.MAX_VALUE;
            this.ticksWaitingForSignal = 0;
        }

        if (this.distanceToSignal <= 1 / 16.0D) {
            this.ticksWaitingForSignal++;
            return;
        }

        this.signalScout.node1 = leadingPoint.node1;
        this.signalScout.node2 = leadingPoint.node2;
        this.signalScout.edge = leadingPoint.edge;
        this.signalScout.position = leadingPoint.position;

        // Rounded up to a multiple of three so the scan distance does not jitter with the speed,
        // which would make a signal flicker between claimed and not.
        this.brakingDistanceNoFlicker = brakingDistance + 3 - (brakingDistance % 3);
        this.scanDistance = MathHelper.clamp(this.brakingDistanceNoFlicker, preDepartureLookAhead,
            this.distanceToDestination);

        SignalChain chain = new SignalChain();
        this.waitingForChainedGroups.clear();
        // The extra 50 blocks cover the inaccuracy of stepping along edges one at a time.
        this.signalScout.travel(this.train.graph, (this.distanceToDestination + 50) * speedMod,
            this.controlSignalScout(), this.signalScoutListener(chain));
        if (chain.start != null && this.waitingForSignal == null) {
            this.reserveChain();
        }
    }

    /** The cross signal the scout is past, while it has not reached an entry signal. */
    private static final class SignalChain {

        private @Nullable SignalWait start;
        private double distance;
    }

    private IEdgePointListener signalScoutListener(SignalChain chain) {
        Map<UUID, SignalEdgeGroup> groups = GlobalRailwayManager.get().getSignalEdgeGroups();
        return (distance, point, node1, node2) -> {
            boolean chained = chain.start != null;
            if (!chained && distance > this.scanDistance) {
                return true;
            }
            if (point == this.destination && this.destination.canApproachFrom(node2)) {
                return true;
            }
            if (!(point instanceof SignalBoundary signal)) {
                return false;
            }

            UUID entering = signal.getGroup(node2);
            SignalEdgeGroup group = entering == null ? null : groups.get(entering);
            if (group == null) {
                return false;
            }

            boolean primary = entering.equals(signal.getGroup(true));
            boolean cross = signal.getType(primary) == SignalType.CROSS_SIGNAL;
            boolean occupied = !this.train.manualTick
                && (signal.isForcedRed(node2) || group.isOccupiedUnless(this.train));

            if (!chained) {
                if (cross) {
                    chain.start = new SignalWait(signal.getId(), primary);
                    chain.distance = distance;
                    this.waitingForChainedGroups.put(entering, new ChainedGroup(signal, primary));
                }
                if (occupied) {
                    this.waitingForSignal = new SignalWait(signal.getId(), primary);
                    this.distanceToSignal = distance;
                    return !cross;
                }
                if (!cross && distance < this.distanceToSignal + 0.25D
                    && distance < this.brakingDistanceNoFlicker) {
                    group.reserved = signal;
                }
                return false;
            }

            this.waitingForChainedGroups.put(entering, new ChainedGroup(signal, primary));
            if (occupied) {
                // The train waits at the signal that started the chain.
                this.waitingForSignal = chain.start;
                this.distanceToSignal = chain.distance;
                if (!cross) {
                    return true;
                }
            }
            if (!cross) {
                if (distance < this.distanceToSignal + 0.25D) {
                    chain.start = null;
                    this.reserveChain();
                    return false;
                }
                return true;
            }
            return false;
        };
    }

    private void reserveChain() {
        Map<UUID, SignalEdgeGroup> groups = GlobalRailwayManager.get().getSignalEdgeGroups();
        this.train.reservedSignalBlocks.addAll(this.waitingForChainedGroups.keySet());
        this.waitingForChainedGroups.forEach((id, chained) -> {
            SignalEdgeGroup group = groups.get(id);
            if (group != null) {
                group.reserved = chained.signal();
            }
        });
        this.waitingForChainedGroups.clear();
    }

    private boolean currentSignalResolved() {
        if (this.train.manualTick || this.distanceToDestination < 0.5D
            || this.train.graph == null) {
            return true;
        }
        SignalBoundary signal =
            this.train.graph.getPoint(EdgePointType.SIGNAL, this.waitingForSignal.id);
        if (signal == null) {
            return true;
        }
        if (signal.getType(this.waitingForSignal.primary) == SignalType.CROSS_SIGNAL) {
            Map<UUID, SignalEdgeGroup> groups =
                GlobalRailwayManager.get().getSignalEdgeGroups();
            for (Map.Entry<UUID, ChainedGroup> entry : this.waitingForChainedGroups.entrySet()) {
                SignalEdgeGroup group = groups.get(entry.getKey());
                // The track changed, so the chain is walked again.
                if (group == null) {
                    return true;
                }
                if (entry.getValue().signal().isForcedRed(entry.getValue().primary())) {
                    this.train.reservedSignalBlocks.clear();
                    return false;
                }
                if (group.isOccupiedUnless(this.train)) {
                    return false;
                }
            }
            return true;
        }
        UUID groupId = signal.getGroup(this.waitingForSignal.primary);
        if (groupId == null) {
            return true;
        }
        SignalEdgeGroup group = GlobalRailwayManager.get().getSignalEdgeGroups().get(groupId);
        return group == null || !group.isOccupiedUnless(this.train);
    }

    /** Reports, and returns false, when a schedule has nobody facing the way it must drive. */
    private boolean checkDriver() {
        if (this.train.runtime.paused) {
            return true;
        }
        boolean front = this.train.hasForwardConductor();
        boolean back = this.train.hasBackwardConductor();
        if (this.destinationBehindTrain ? back : front) {
            this.train.status.foundConductor();
            return true;
        }
        if (front || back) {
            this.train.status.missingCorrectConductor();
        } else {
            this.train.status.missingConductor();
        }
        return false;
    }

    /** Starts along a route, and reports its cost, or -1 when there was nothing to start. */
    public double startNavigation(@Nullable DiscoveredPath path) {
        if (path == null) {
            this.distanceToDestination = this.distanceStartedAt = 0;
            this.currentPath.clear();
            if (this.destination != null) {
                this.cancelNavigation();
            }
            return -1;
        }

        double distance = Math.abs(path.distance);
        this.distanceToDestination = distance;
        if (distance > 100) {
            this.announceArrival = true;
        }
        this.currentPath.clear();
        this.currentPath.addAll(path.path);
        this.destinationBehindTrain = path.distance < 0;
        this.train.reservedSignalBlocks.clear();
        this.waitingForSignal = null;

        if (!this.checkDriver()) {
            return -1;
        }

        if (this.destination == null) {
            this.distanceStartedAt = distance;
        }
        if (this.destination == path.destination) {
            return 0;
        }

        this.destination = path.destination;
        return path.cost;
    }

    public void cancelNavigation() {
        this.distanceToDestination = 0;
        this.currentPath.clear();
        if (this.destination == null) {
            return;
        }
        this.destination.cancelReservation(this.train);
        this.destination = null;
        this.train.runtime.transitInterrupted();
        this.train.reservedSignalBlocks.clear();
    }

    /**
     * How a free end of the train chooses at a junction: along the path when there is one, and
     * otherwise whichever way the driver is leaning.
     */
    public ITrackSelector control(TravellingPoint point) {
        if (this.destination == null) {
            return point.steer(this.train.manualSteer, UP);
        }
        return (graph, forward, targets) -> navigateOptions(this.currentPath, graph, targets);
    }

    /** Steers {@code point} along {@code path}, or as the driver asks without a destination. */
    ITrackSelector control(List<TrackNode[]> path, TravellingPoint point) {
        if (this.destination == null) {
            return point.steer(this.train.manualSteer, UP);
        }
        return (graph, forward, targets) -> navigateOptions(path, graph, targets);
    }

    /** The scout walks a copy of the path, so reading ahead does not consume it. */
    private ITrackSelector controlSignalScout() {
        if (this.destination == null) {
            return this.signalScout.steer(this.train.manualSteer, UP);
        }
        List<TrackNode[]> copy = new ArrayList<>(this.currentPath);
        return (graph, forward, targets) -> navigateOptions(copy, graph, targets);
    }

    private static Map.Entry<TrackNode, TrackEdge> navigateOptions(List<TrackNode[]> path,
                                                                   TrackGraph graph,
                                                                   List<Map.Entry<TrackNode, TrackEdge>> options) {
        if (path.isEmpty()) {
            return options.get(0);
        }
        TrackNode[] nodes = path.get(0);
        TrackEdge target = graph.getConnection(nodes[0], nodes[1]);
        for (Map.Entry<TrackNode, TrackEdge> entry : options) {
            if (entry.getValue() != target) {
                continue;
            }
            path.remove(0);
            return entry;
        }
        return options.get(0);
    }

    public @Nullable DiscoveredPath findPathTo(GlobalStation destination, double maxCost) {
        List<GlobalStation> list = new ArrayList<>();
        list.add(destination);
        return this.findPathTo(list, maxCost);
    }

    /**
     * The cheapest route to any of {@code destinations}, searched from both ends of the train.
     * Reversing is only considered when the train can be driven that way.
     */
    public @Nullable DiscoveredPath findPathTo(List<GlobalStation> destinations, double maxCost) {
        TrackGraph graph = this.train.graph;
        if (graph == null || destinations.isEmpty()) {
            return null;
        }

        boolean paused = this.train.runtime.paused;
        boolean canDriveForward = paused || this.train.hasForwardConductor();
        boolean canDriveBackward = paused
            || this.train.doubleEnded && this.train.hasBackwardConductor();
        if (!canDriveForward && !canDriveBackward) {
            this.train.status.missingConductor();
            return null;
        }

        DiscoveredPath[] results = new DiscoveredPath[2];

        for (boolean forward : new boolean[] { true, false }) {
            // Changing destination mid journey must not turn the train around on the spot.
            if (this.destination != null && this.destinationBehindTrain == forward) {
                continue;
            }

            TravellingPoint initialPoint = forward ? this.train.carriages.get(0).getLeadingPoint()
                : this.train.carriages.get(this.train.carriages.size() - 1).getTrailingPoint();
            TrackEdge initialEdge = forward ? initialPoint.edge
                : graph.getConnection(initialPoint.node2, initialPoint.node1);
            if (initialEdge == null) {
                continue;
            }

            boolean searchForward = forward;
            this.search(graph, Double.MAX_VALUE, maxCost, forward, destinations,
                (distance, cost, reachedVia, node1, node2, edge, station) -> {
                    if (!destinations.contains(station)) {
                        return false;
                    }
                    List<TrackNode[]> path =
                        backtrack(graph, reachedVia, initialEdge, node1, node2, edge);
                    double position = edge.getLength() - station.getLocationOn(edge);
                    double toDestination = distance - position;
                    results[searchForward ? 0 : 1] = new DiscoveredPath(
                        (searchForward ? 1 : -1) * toDestination, cost, path, station);
                    return true;
                });
        }

        DiscoveredPath front = results[0];
        DiscoveredPath back = results[1];
        if (back == null || !this.train.doubleEnded || !canDriveBackward) {
            return canDriveForward ? front : null;
        }
        if (front == null || !canDriveForward) {
            return canDriveBackward ? back : null;
        }
        boolean frontBetter = maxCost < 0 ? -back.distance > front.distance : back.cost > front.cost;
        return frontBetter ? front : back;
    }

    /** Walks the search's record of how each edge was reached back into a list of turns to take. */
    private static List<TrackNode[]> backtrack(TrackGraph graph, Map<TrackEdge, PathStep> reachedVia,
                                               TrackEdge initialEdge, TrackNode node1,
                                               TrackNode node2, TrackEdge edge) {
        List<TrackNode[]> path = new ArrayList<>();
        PathStep step = reachedVia.get(edge);
        TrackNode[] toReach = { node1, node2 };
        TrackEdge reached = edge;

        while (step != null) {
            if (reached == initialEdge) {
                break;
            }
            // Only branches need recording. Everywhere else there is one way on.
            if (step.branching) {
                path.add(0, toReach);
            }
            toReach = new TrackNode[] { step.node1, step.node2 };
            reached = graph.getConnection(step.node1, step.node2);
            step = reached == null ? null : reachedVia.get(reached);
        }
        return path;
    }

    /** The nearest station a train rolling freely could still stop at. */
    public @Nullable GlobalStation findNearestApproachable(boolean forward) {
        TrackGraph graph = this.train.graph;
        if (graph == null) {
            return null;
        }

        double acceleration = this.train.acceleration();
        double minDistance = 0.75D * (this.train.speed * this.train.speed) / (2 * acceleration);
        double maxDistance =
            Math.max(32, 1.5D * (this.train.speed * this.train.speed) / (2 * acceleration));
        GlobalStation[] result = new GlobalStation[1];

        this.search(graph, maxDistance, -1, forward, null,
            (distance, cost, reachedVia, node1, node2, edge, station) -> {
                if (distance < minDistance) {
                    return false;
                }
                double position = edge.getLength() - station.getLocationOn(edge);
                if (distance - position < minDistance) {
                    return false;
                }
                Train present = station.getPresentTrain();
                if (present != null && present != this.train) {
                    return false;
                }
                result[0] = station;
                return true;
            });

        return result[0];
    }

    /**
     * A cost-first walk outwards from one end of the train. Every station reached is offered to
     * {@code stationTest}, which stops the search when it accepts one.
     */
    private void search(TrackGraph graph, double maxDistance, double maxCost, boolean forward,
                        @Nullable List<GlobalStation> destinations, StationTest stationTest) {
        boolean costRelevant = maxCost >= 0;
        Map<TrackEdge, Integer> penalties = new IdentityHashMap<>();

        if (costRelevant) {
            for (Train other : GlobalRailwayManager.get().getTrains()) {
                if (other.graph != graph || other == this.train) {
                    continue;
                }
                int penalty = other.getNavigationPenalty();
                for (TrackNode[] nodes : other.getEndpointEdges()) {
                    if (nodes[0] == null || nodes[1] == null) {
                        continue;
                    }
                    for (boolean flip : new boolean[] { false, true }) {
                        TrackEdge edge = flip ? graph.getConnection(nodes[1], nodes[0])
                            : graph.getConnection(nodes[0], nodes[1]);
                        if (edge != null) {
                            penalties.merge(edge, penalty / 2, Integer::sum);
                        }
                    }
                }
            }
        }

        Set<ResourceLocation> validTypes = new HashSet<>();
        for (Carriage carriage : this.train.carriages) {
            for (CarriageBogey bogey : new CarriageBogey[] { carriage.leadingBogey(), carriage.trailingBogey() }) {
                ResourceLocation type = bogey.getType().getTrackType(bogey.getStyle());
                if (carriage == this.train.carriages.getFirst() && bogey == carriage.leadingBogey()) {
                    validTypes.add(type);
                } else {
                    validTypes.retainAll(Set.of(type));
                }
            }
        }

        TravellingPoint startingPoint = forward ? this.train.carriages.get(0).getLeadingPoint()
            : this.train.carriages.get(this.train.carriages.size() - 1).getTrailingPoint();

        TrackNode initialNode1 = forward ? startingPoint.node1 : startingPoint.node2;
        TrackNode initialNode2 = forward ? startingPoint.node2 : startingPoint.node1;
        TrackEdge initialEdge = graph.getConnection(initialNode1, initialNode2);
        if (initialEdge == null) {
            return;
        }

        double distanceToNode2 = forward ? initialEdge.getLength() - startingPoint.position
            : startingPoint.position;

        Set<TrackEdge> visited = new HashSet<>();
        Map<TrackEdge, PathStep> reachedVia = new IdentityHashMap<>();
        PriorityQueue<FrontierEntry> frontier = new PriorityQueue<>();
        int[] signalWeight = {
            MathHelper.clamp(this.ticksWaitingForSignal * 2, Train.Penalties.RED_SIGNAL, 200) };

        // The stretch the train is already standing on, from the leading point onwards.
        int initialPenalty = costRelevant ? penalties.getOrDefault(initialEdge, 0) : 0;
        EdgeData initialData = initialEdge.getEdgeData();

        for (TrackEdgePoint point : initialData.getPoints()) {
            if (point.getLocationOn(initialEdge) < initialEdge.getLength() - distanceToNode2) {
                continue;
            }
            if (costRelevant && distanceToNode2 + initialPenalty > maxCost) {
                return;
            }
            if (!point.canNavigateVia(initialNode2)) {
                return;
            }
            initialPenalty += this.pointPenalty(point, initialNode2, signalWeight);
            if (point instanceof GlobalStation station) {
                if (station.canApproachFrom(initialNode2)
                    && stationTest.test(distanceToNode2, distanceToNode2 + initialPenalty,
                        reachedVia, initialNode1, initialNode2, initialEdge, station)) {
                    return;
                }
                initialPenalty += this.passingPenalty(station);
            }
        }

        if (costRelevant && distanceToNode2 + initialPenalty > maxCost) {
            return;
        }

        frontier.add(new FrontierEntry(distanceToNode2, initialPenalty, 0, false, initialNode1,
            initialNode2, initialEdge));

        while (!frontier.isEmpty()) {
            FrontierEntry entry = frontier.poll();
            if (!visited.add(entry.edge) || entry.distance > maxDistance) {
                continue;
            }

            if (entry.hasDestination) {
                for (TrackEdgePoint point : entry.edge.getEdgeData().getPoints()) {
                    if (point instanceof GlobalStation station
                        && station.canApproachFrom(entry.node2)
                        && stationTest.test(entry.distance, entry.penalty, reachedVia, entry.node1,
                            entry.node2, entry.edge, station)) {
                        return;
                    }
                }
            }

            List<Map.Entry<TrackNode, TrackEdge>> validTargets = new ArrayList<>();
            for (Map.Entry<TrackNode, TrackEdge> connection
                : graph.getConnectionsFrom(entry.node2).entrySet()) {
                if (connection.getKey() == entry.node1) {
                    continue;
                }
                if (entry.edge.canTravelTo(connection.getValue())
                    && validTypes.contains(connection.getValue().getMaterial().type())) {
                    validTargets.add(connection);
                }
            }

            search:
            for (Map.Entry<TrackNode, TrackEdge> target : validTargets) {
                TrackNode newNode = target.getKey();
                TrackEdge newEdge = target.getValue();
                double edgeLength = newEdge.getLength();
                double newDistance = entry.distance + edgeLength;
                int newPenalty = entry.penalty
                    + (costRelevant ? penalties.getOrDefault(newEdge, 0) : 0);
                boolean hasDestination = false;

                for (TrackEdgePoint point : newEdge.getEdgeData().getPoints()) {
                    if (entry.node2 == initialNode1
                        && point.getLocationOn(newEdge) < edgeLength - distanceToNode2) {
                        continue;
                    }
                    if (costRelevant && newDistance + newPenalty > maxCost) {
                        continue search;
                    }
                    if (!point.canNavigateVia(newNode)) {
                        continue search;
                    }
                    newPenalty += this.pointPenalty(point, newNode, signalWeight);
                    if (point instanceof GlobalStation station) {
                        if (station.canApproachFrom(newNode)
                            && stationTest.test(newDistance, newDistance + newPenalty, reachedVia,
                                entry.node2, newNode, newEdge, station)) {
                            hasDestination = true;
                            break;
                        }
                        newPenalty += this.passingPenalty(station);
                    }
                }

                if (costRelevant && newDistance + newPenalty > maxCost) {
                    continue;
                }

                double remaining =
                    destinations == null ? 0 : estimateRemaining(destinations, newNode);
                reachedVia.putIfAbsent(newEdge,
                    new PathStep(validTargets.size() > 1, entry.node1, entry.node2));
                frontier.add(new FrontierEntry(newDistance, newPenalty, remaining, hasDestination,
                    entry.node2, newNode, newEdge));
            }
        }
    }

    /** What reaching {@code point} from {@code side} adds to a route's cost. */
    private int pointPenalty(TrackEdgePoint point, TrackNode side, int[] signalWeight) {
        if (point instanceof SignalBoundary signal) {
            if (signal.isForcedRed(side)) {
                return Train.Penalties.REDSTONE_RED_SIGNAL;
            }
            UUID group = signal.getGroup(side);
            SignalEdgeGroup edgeGroup =
                group == null ? null : GlobalRailwayManager.get().getSignalEdgeGroups().get(group);
            if (edgeGroup != null && edgeGroup.isOccupiedUnless(signal)) {
                int penalty = signalWeight[0];
                // Each further red signal counts for less, because a line of them is one queue.
                signalWeight[0] /= 2;
                return penalty;
            }
            return 0;
        }

        if (point instanceof GlobalStation station) {
            Train present = station.getPresentTrain();
            return present != null && present != this.train
                ? Train.Penalties.STATION_WITH_TRAIN : 0;
        }

        return 0;
    }

    /** What going on past a station adds, which the station a route ends at does not cost. */
    private int passingPenalty(GlobalStation station) {
        return station.getPresentTrain() == this.train ? 0 : Train.Penalties.STATION;
    }

    /** An optimistic distance still to cover, which is what makes the search cost-first. */
    private static double estimateRemaining(List<GlobalStation> destinations, TrackNode node) {
        double best = Double.MAX_VALUE;
        Vec3d from = node.getLocation().getLocation();
        for (GlobalStation destination : destinations) {
            TrackNodeLocation location = destination.edgeLocation[0];
            // Distance says nothing across a portal, so such a route is searched by cost alone.
            if (location != null && location.getDimension() != node.getLocation().getDimension()) {
                return 0;
            }
            if (location == null) {
                continue;
            }
            Vec3d to = location.getLocation();
            double[] apart = {
                Math.abs(from.x - to.x), Math.abs(from.y - to.y), Math.abs(from.z - to.z) };
            Arrays.sort(apart);
            // Octile distance, because track also runs diagonally.
            best = Math.min(best, (Math.sqrt(3) - Math.sqrt(2)) * apart[0]
                + (Math.sqrt(2) - 1) * apart[1] + apart[2] + destination.position);
        }
        return best == Double.MAX_VALUE ? 0 : best;
    }

    /** How the search arrived at an edge, and whether that was a choice it has to remember. */
    private static class PathStep {

        final boolean branching;
        final TrackNode node1;
        final TrackNode node2;

        PathStep(boolean branching, TrackNode node1, TrackNode node2) {
            this.branching = branching;
            this.node1 = node1;
            this.node2 = node2;
        }
    }

    private static class FrontierEntry implements Comparable<FrontierEntry> {

        final double distance;
        final int penalty;
        final double remaining;
        final boolean hasDestination;
        final TrackNode node1;
        final TrackNode node2;
        final TrackEdge edge;

        FrontierEntry(double distance, int penalty, double remaining, boolean hasDestination,
                      TrackNode node1, TrackNode node2, TrackEdge edge) {
            this.distance = distance;
            this.penalty = penalty;
            this.remaining = remaining;
            this.hasDestination = hasDestination;
            this.node1 = node1;
            this.node2 = node2;
            this.edge = edge;
        }

        @Override
        public int compareTo(FrontierEntry other) {
            return Double.compare(this.distance + this.penalty + this.remaining,
                other.distance + other.penalty + other.remaining);
        }
    }

    /** Offered every station the search reaches. Returning true ends the search. */
    private interface StationTest {

        boolean test(double distance, double cost, Map<TrackEdge, PathStep> reachedVia,
                     TrackNode node1, TrackNode node2, TrackEdge edge, GlobalStation station);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("DistanceToDestination", this.distanceToDestination);
        tag.setDouble("DistanceStartedAt", this.distanceStartedAt);
        tag.setBoolean("BehindTrain", this.destinationBehindTrain);
        tag.setBoolean("AnnounceArrival", this.announceArrival);
        if (this.destination != null && this.destination.getId() != null) {
            tag.setUniqueId("Destination", this.destination.getId());
        }

        NBTTagList pathList = new NBTTagList();
        for (TrackNode[] nodes : this.currentPath) {
            NBTTagCompound pair = new NBTTagCompound();
            pair.setTag("Node1", nodes[0].getLocation().write());
            pair.setTag("Node2", nodes[1].getLocation().write());
            pathList.appendTag(pair);
        }
        tag.setTag("Path", pathList);
        if (this.waitingForSignal != null) {
            tag.setUniqueId("WaitingSignal", this.waitingForSignal.id);
            tag.setBoolean("WaitingSide", this.waitingForSignal.primary);
            tag.setDouble("DistanceToSignal", this.distanceToSignal);
            tag.setInteger("TicksWaiting", this.ticksWaitingForSignal);
        }
        return tag;
    }

    public void read(NBTTagCompound tag, @Nullable TrackGraph graph) {
        this.distanceToDestination = tag.getDouble("DistanceToDestination");
        this.distanceStartedAt = tag.getDouble("DistanceStartedAt");
        this.destinationBehindTrain = tag.getBoolean("BehindTrain");
        this.announceArrival = tag.getBoolean("AnnounceArrival");
        this.currentPath.clear();
        this.destination = null;
        this.waitingForSignal = null;
        if (tag.hasUniqueId("WaitingSignal")) {
            this.waitingForSignal = new SignalWait(tag.getUniqueId("WaitingSignal"),
                tag.getBoolean("WaitingSide"));
            this.distanceToSignal = tag.getDouble("DistanceToSignal");
            this.ticksWaitingForSignal = tag.getInteger("TicksWaiting");
        }
        if (graph == null) {
            return;
        }
        if (tag.hasUniqueId("Destination")) {
            this.destination =
                graph.getPoint(EdgePointType.STATION, tag.getUniqueId("Destination"));
        }

        NBTTagList pathList = tag.getTagList("Path", 10);
        for (int i = 0; i < pathList.tagCount(); i++) {
            NBTTagCompound pair = pathList.getCompoundTagAt(i);
            TrackNode node1 =
                graph.locateNode(TrackNodeLocation.read(pair.getCompoundTag("Node1")));
            TrackNode node2 =
                graph.locateNode(TrackNodeLocation.read(pair.getCompoundTag("Node2")));
            if (node1 == null || node2 == null) {
                this.currentPath.clear();
                return;
            }
            this.currentPath.add(new TrackNode[] { node1, node2 });
        }
    }
}
