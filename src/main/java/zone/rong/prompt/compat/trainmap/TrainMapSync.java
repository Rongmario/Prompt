/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.Car;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.State;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.Wait;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.Navigation;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.entity.TravellingPoint;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.content.trains.signal.SignalType;
import zone.rong.prompt.content.trains.station.GlobalStation;

/** Where the trains are, for whoever has a map open. */
public final class TrainMapSync {

    private TrainMapSync() {}

    public static Map<UUID, TrainMapEntry> snapshot(MinecraftServer server) {
        Map<UUID, TrainMapEntry> entries = new HashMap<>();
        for (Train train : GlobalRailwayManager.get().getTrains()) {
            entries.put(train.id, entry(server, train));
        }
        return entries;
    }

    private static TrainMapEntry entry(MinecraftServer server, Train train) {
        List<Car> cars = new ArrayList<>();
        for (Carriage carriage : train.carriages) {
            TravellingPoint leading = carriage.getLeadingPoint();
            TravellingPoint trailing = carriage.getTrailingPoint();
            boolean placed = train.graph != null && leading.edge != null && trailing.edge != null
                && !leading.edge.isInterDimensional() && !trailing.edge.isInterDimensional()
                && leading.node1.getLocation().getDimension() == trailing.node1.getLocation().getDimension();
            cars.add(placed
                ? new Car(leading.getPosition(), trailing.getPosition(),
                    leading.node1.getLocation().getDimension(), carriage.bogeySpacing)
                : new Car(Vec3d.ZERO, Vec3d.ZERO, TrainMapEntry.NOWHERE, carriage.bogeySpacing));
        }

        EntityPlayerMP owner = train.owner == null ? null : server.getPlayerList().getPlayerByUUID(train.owner);
        boolean stopped = Math.abs(train.speed) < 0.05;
        ScheduleRuntime runtime = train.runtime;
        GlobalStation current = train.getCurrentStation();
        GlobalStation target = current != null ? current
            : runtime.paused ? null : train.navigation.destination;
        int distance = current != null || target == null
            ? 0 : Math.max(0, MathHelper.floor(train.navigation.distanceToDestination));

        State state = State.RUNNING;
        if (train.derailed) {
            state = State.DERAILED;
        } else if (runtime.getSchedule() != null && stopped && runtime.paused) {
            state = State.SCHEDULE_INTERRUPTED;
        } else if (runtime.getSchedule() != null && stopped && train.status.lacksConductor()) {
            state = State.CONDUCTOR_MISSING;
        } else if (runtime.getSchedule() != null && stopped && train.status.lostItsWay()) {
            state = State.NAVIGATION_FAILED;
        } else if ((runtime.getSchedule() == null || runtime.paused) && train.speed != 0) {
            state = State.RUNNING_MANUALLY;
        }

        Wait wait = Wait.NOT_WAITING;
        UUID waitingFor = null;
        Navigation.SignalWait held = train.navigation.waitingForSignal;
        if (stopped && held != null && train.graph != null) {
            SignalBoundary signal = train.graph.getPoint(EdgePointType.SIGNAL, held.id);
            if (signal != null) {
                wait = signal.isForcedRed(held.primary) ? Wait.FOR_REDSTONE
                    : signal.getType(held.primary) == SignalType.CROSS_SIGNAL
                        ? Wait.AT_CHAIN_SIGNAL : Wait.AT_BLOCK_SIGNAL;
                SignalEdgeGroup group =
                    GlobalRailwayManager.get().getSignalEdgeGroups().get(signal.getGroup(held.primary));
                if (group != null && wait != Wait.FOR_REDSTONE) {
                    waitingFor = group.trains.stream().filter(other -> other != train)
                        .map(other -> other.id).findFirst().orElse(null);
                }
            }
        }

        return new TrainMapEntry(train.name, train.mapColorIndex, cars, state, wait,
            train.fuelTicks > 0 && !stopped, train.currentlyBackwards, distance,
            owner == null ? "" : owner.getName(), target == null ? "" : target.name, waitingFor);
    }
}
