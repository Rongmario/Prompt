/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.Map;
import java.util.UUID;

import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.Car;

/** The last two reports of the trains, between which a map draws them. */
final class TrainMapClient {

    /** Client ticks between requests. */
    static final int INTERVAL = 5;

    private static final long INTERVAL_NANOS = INTERVAL * 50_000_000L;

    static Map<UUID, TrainMapEntry> trains = Map.of();
    private static Map<UUID, TrainMapEntry> previous = Map.of();
    private static long received;

    private TrainMapClient() {}

    static void receive(Map<UUID, TrainMapEntry> report) {
        previous = trains;
        trains = report;
        received = System.nanoTime();
    }

    static void clear() {
        trains = Map.of();
        previous = Map.of();
    }

    /** A carriage of a train in {@link #trains}, as far along as it has got by now. */
    static Car now(UUID id, int index) {
        Car car = trains.get(id).cars().get(index);
        TrainMapEntry before = previous.get(id);
        if (before == null || index >= before.cars().size()
            || before.cars().get(index).dimension() != car.dimension()) {
            return car;
        }
        Car from = before.cars().get(index);
        double progress = Math.min(1, (System.nanoTime() - received) / (double) INTERVAL_NANOS);
        return new Car(between(from.front(), car.front(), progress), between(from.back(), car.back(), progress),
            car.dimension(), car.spacing());
    }

    private static Vec3d between(Vec3d from, Vec3d to, double progress) {
        return from.add(to.subtract(from).scale(progress));
    }
}
