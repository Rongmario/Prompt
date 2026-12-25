/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.graph;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.observer.TrackObserver;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.content.trains.station.GlobalStation;

/**
 * One kind of thing that can sit on a track edge. The type is what an edge point is stored and
 * looked up by, and what builds a fresh one when the save data is read back.
 */
public class EdgePointType<T extends TrackEdgePoint> {

    public static final Map<ResourceLocation, EdgePointType<?>> TYPES = new LinkedHashMap<>();

    public static final EdgePointType<SignalBoundary> SIGNAL =
        register(new ResourceLocation(Prompt.ID, "signal"), SignalBoundary::new);
    public static final EdgePointType<GlobalStation> STATION =
        register(new ResourceLocation(Prompt.ID, "station"), GlobalStation::new);
    public static final EdgePointType<TrackObserver> OBSERVER =
        register(new ResourceLocation(Prompt.ID, "observer"), TrackObserver::new);

    private final ResourceLocation id;
    private final Supplier<T> factory;

    public EdgePointType(ResourceLocation id, Supplier<T> factory) {
        this.id = id;
        this.factory = factory;
    }

    public static <T extends TrackEdgePoint> EdgePointType<T> register(ResourceLocation id,
                                                                       Supplier<T> factory) {
        EdgePointType<T> type = new EdgePointType<>(id, factory);
        TYPES.put(id, type);
        return type;
    }

    public static @Nullable EdgePointType<?> get(ResourceLocation id) {
        return TYPES.get(id);
    }

    public T create() {
        T point = this.factory.get();
        point.setType(this);
        return point;
    }

    public ResourceLocation getId() {
        return this.id;
    }
}
