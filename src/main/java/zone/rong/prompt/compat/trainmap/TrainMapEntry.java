/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.Vec3d;

/**
 * One train as a map draws it.
 *
 * @param distance blocks left to {@code station}, or zero when standing there
 */
public record TrainMapEntry(String name, int colour, List<Car> cars, State state, Wait held, boolean fueled,
                            boolean backwards, int distance, String owner, String station,
                            @Nullable UUID waitingFor) {

    public static final int NOWHERE = Integer.MIN_VALUE;

    /**
     * @param front     the leading bogey
     * @param back      the trailing bogey
     * @param dimension where the carriage is, or {@link #NOWHERE} while it is in two places
     * @param spacing   how far apart the bogeys are along the track
     */
    public record Car(Vec3d front, Vec3d back, int dimension, int spacing) {}

    public enum State {
        RUNNING, RUNNING_MANUALLY, DERAILED, SCHEDULE_INTERRUPTED, CONDUCTOR_MISSING, NAVIGATION_FAILED
    }

    public enum Wait {
        NOT_WAITING, FOR_REDSTONE, AT_BLOCK_SIGNAL, AT_CHAIN_SIGNAL
    }

    void write(PacketBuffer buffer) {
        buffer.writeString(this.name);
        buffer.writeByte(this.colour);
        buffer.writeVarInt(this.cars.size());
        for (Car car : this.cars) {
            write(buffer, car.front);
            write(buffer, car.back);
            buffer.writeInt(car.dimension);
            buffer.writeVarInt(car.spacing);
        }
        buffer.writeEnumValue(this.state);
        buffer.writeEnumValue(this.held);
        buffer.writeBoolean(this.fueled);
        buffer.writeBoolean(this.backwards);
        buffer.writeVarInt(this.distance);
        buffer.writeString(this.owner);
        buffer.writeString(this.station);
        buffer.writeBoolean(this.waitingFor != null);
        if (this.waitingFor != null) {
            buffer.writeUniqueId(this.waitingFor);
        }
    }

    static TrainMapEntry read(PacketBuffer buffer) {
        String name = buffer.readString(256);
        int colour = buffer.readByte();
        List<Car> cars = new ArrayList<>();
        for (int i = buffer.readVarInt(); i > 0; i--) {
            cars.add(new Car(readPosition(buffer), readPosition(buffer), buffer.readInt(), buffer.readVarInt()));
        }
        return new TrainMapEntry(name, colour, cars,
            buffer.readEnumValue(State.class), buffer.readEnumValue(Wait.class), buffer.readBoolean(),
            buffer.readBoolean(), buffer.readVarInt(), buffer.readString(256), buffer.readString(256),
            buffer.readBoolean() ? buffer.readUniqueId() : null);
    }

    private static void write(PacketBuffer buffer, Vec3d position) {
        buffer.writeFloat((float) position.x);
        buffer.writeFloat((float) position.y);
        buffer.writeFloat((float) position.z);
    }

    private static Vec3d readPosition(PacketBuffer buffer) {
        return new Vec3d(buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
    }
}
