/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.PatternSyntaxException;
import javax.annotation.Nullable;

import dan200.computercraft.api.lua.LuaException;
import static dan200.computercraft.api.lua.ArgumentHelper.getBoolean;
import static dan200.computercraft.api.lua.ArgumentHelper.getString;
import static dan200.computercraft.api.lua.ArgumentHelper.getTable;

import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.observer.TrackObserver;
import zone.rong.prompt.content.trains.observer.TrackObserverBlockEntity;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.signal.SignalBlock;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.foundation.utility.Glob;

/** The peripherals of the things beside the track. */
final class TrainPeripherals {

    private TrainPeripherals() {}

    static PromptPeripheral of(StationBlockEntity blockEntity) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_Station", blockEntity);
        peripheral.act("assemble", arguments -> {
            if (!blockEntity.isAssembling()) {
                throw new LuaException("station must be in assembly mode");
            }
            blockEntity.assemble(null);
            if (station(blockEntity).getPresentTrain() == null) {
                throw new LuaException("failed to assemble train");
            }
            if (!blockEntity.exitAssemblyMode()) {
                throw new LuaException("failed to exit assembly mode");
            }
            return null;
        });
        peripheral.act("disassemble", arguments -> {
            if (blockEntity.isAssembling()) {
                throw new LuaException("station must not be in assembly mode");
            }
            train(blockEntity);
            if (!blockEntity.enterAssemblyMode(null)) {
                throw new LuaException("could not disassemble train");
            }
            return null;
        });
        peripheral.act("setAssemblyMode", arguments -> {
            boolean assembling = getBoolean(arguments, 0);
            if (assembling ? !blockEntity.enterAssemblyMode(null) : !blockEntity.exitAssemblyMode()) {
                throw new LuaException("failed to " + (assembling ? "enter" : "exit") + " assembly mode");
            }
            return null;
        });
        peripheral.act("isInAssemblyMode", arguments -> LuaMethods.of(blockEntity.isAssembling()));
        peripheral.act("getStationName", arguments -> LuaMethods.of(station(blockEntity).name));
        peripheral.act("setStationName", arguments -> {
            if (!blockEntity.updateName(getString(arguments, 0))) {
                throw new LuaException("could not set station name");
            }
            return null;
        });
        peripheral.act("isTrainPresent", arguments ->
            LuaMethods.of(station(blockEntity).getPresentTrain() != null));
        peripheral.act("isTrainImminent", arguments ->
            LuaMethods.of(station(blockEntity).getImminentTrain() != null));
        peripheral.act("isTrainEnroute", arguments ->
            LuaMethods.of(station(blockEntity).getNearestTrain() != null));
        peripheral.act("getTrainName", arguments -> LuaMethods.of(train(blockEntity).name));
        peripheral.act("setTrainName", arguments -> {
            train(blockEntity).name = getString(arguments, 0);
            GlobalRailwayManager.get().markTracksDirty();
            return null;
        });
        peripheral.act("hasSchedule", arguments ->
            LuaMethods.of(train(blockEntity).runtime.getSchedule() != null));
        peripheral.act("getSchedule", arguments -> {
            Schedule schedule = train(blockEntity).runtime.getSchedule();
            if (schedule == null) {
                throw new LuaException("train doesn't have a schedule");
            }
            return LuaMethods.of(LuaNbt.toLua(schedule.write()));
        });
        peripheral.act("setSchedule", arguments -> {
            Train train = train(blockEntity);
            Schedule schedule = Schedule.fromTag(LuaNbt.fromLua(getTable(arguments, 0)));
            if (schedule.entries.isEmpty()) {
                throw new LuaException("Schedule must have at least one entry");
            }
            boolean auto = train.runtime.getSchedule() == null || train.runtime.isAutoSchedule;
            train.runtime.setSchedule(schedule, auto);
            return null;
        });
        peripheral.act("canTrainReach", arguments -> {
            Route route = route(blockEntity, getString(arguments, 0));
            return route.path == null ? LuaMethods.of(false, route.failure()) : LuaMethods.of(true, null);
        });
        peripheral.act("distanceTo", arguments -> {
            Route route = route(blockEntity, getString(arguments, 0));
            return route.path == null
                ? LuaMethods.of(null, route.failure()) : LuaMethods.of(route.path.distance, null);
        });
        return peripheral;
    }

    private static GlobalStation station(StationBlockEntity blockEntity) throws LuaException {
        GlobalStation station = blockEntity.getStation();
        if (station == null) {
            throw new LuaException("station is not connected to a track");
        }
        return station;
    }

    private static Train train(StationBlockEntity blockEntity) throws LuaException {
        Train train = station(blockEntity).getPresentTrain();
        if (train == null) {
            throw new LuaException("there is no train present");
        }
        return train;
    }

    private record Route(@Nullable DiscoveredPath path, boolean exists) {

        String failure() {
            return this.exists ? "cannot-reach" : "no-target";
        }
    }

    /** The way from the waiting train to the nearest station whose name the glob matches. */
    private static Route route(StationBlockEntity blockEntity, String glob) throws LuaException {
        Train train = train(blockEntity);
        String regex = Glob.toRegexPattern(glob, "");
        List<GlobalStation> matching = new ArrayList<>();
        try {
            for (GlobalStation station : train.graph.getPoints(EdgePointType.STATION)) {
                if (station.name.matches(regex)) {
                    matching.add(station);
                }
            }
        } catch (PatternSyntaxException ignored) {
            return new Route(null, false);
        }
        return new Route(train.navigation.findPathTo(matching, Double.MAX_VALUE), !matching.isEmpty());
    }

    static PromptPeripheral of(SignalBlockEntity blockEntity) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_Signal", blockEntity);
        peripheral.read("getState", arguments -> LuaMethods.of(blockEntity.getState().name()));
        peripheral.act("isForcedRed", arguments ->
            LuaMethods.of(blockEntity.getBlockState().getValue(SignalBlock.POWERED)));
        peripheral.act("setForcedRed", arguments -> {
            blockEntity.getWorld().setBlockState(blockEntity.getPos(), blockEntity.getBlockState()
                .withProperty(SignalBlock.POWERED, getBoolean(arguments, 0)), 2);
            return null;
        });
        peripheral.act("listBlockingTrainNames", arguments -> {
            SignalBoundary signal = signal(blockEntity);
            Map<Integer, String> names = new HashMap<>();
            for (boolean primary : new boolean[] { true, false }) {
                if (!signal.blockEntities(primary).containsKey(blockEntity.getPos())) {
                    continue;
                }
                SignalEdgeGroup group =
                    GlobalRailwayManager.get().getSignalEdgeGroups().get(signal.getGroup(primary));
                if (group != null) {
                    group.trains.forEach(train -> names.put(names.size() + 1, train.name));
                }
            }
            return LuaMethods.of(names);
        });
        peripheral.act("getSignalType", arguments ->
            LuaMethods.of(signal(blockEntity).getTypeFor(blockEntity.getPos()).name()));
        peripheral.act("cycleSignalType", arguments -> {
            signal(blockEntity).cycleSignalType(blockEntity.getPos());
            GlobalRailwayManager.get().markTracksDirty();
            return null;
        });
        return peripheral;
    }

    private static SignalBoundary signal(SignalBlockEntity blockEntity) throws LuaException {
        SignalBoundary signal = blockEntity.getSignal();
        if (signal == null) {
            throw new LuaException("no signal");
        }
        return signal;
    }

    static PromptPeripheral of(TrackObserverBlockEntity blockEntity) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_TrainObserver", blockEntity);
        peripheral.act("isTrainPassing", arguments -> LuaMethods.of(passing(blockEntity) != null));
        peripheral.act("getPassingTrainName", arguments -> {
            Train train = passing(blockEntity);
            return LuaMethods.of(train == null ? null : train.name);
        });
        return peripheral;
    }

    private static @Nullable Train passing(TrackObserverBlockEntity blockEntity) {
        TrackObserver observer = blockEntity.getObserver();
        UUID train = observer == null ? null : observer.getCurrentTrain();
        return train == null ? null : GlobalRailwayManager.get().getTrain(train);
    }
}
