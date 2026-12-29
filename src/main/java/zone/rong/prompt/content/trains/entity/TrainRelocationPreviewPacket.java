/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.client.TrainRelocationClient;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Where the wheels of a train being moved would land, and whether it may be set down there. */
public class TrainRelocationPreviewPacket extends PromptPacket {

    private List<Vec3d> wheels = new ArrayList<>();
    private boolean valid;

    public TrainRelocationPreviewPacket() {}

    public TrainRelocationPreviewPacket(List<Vec3d> wheels, boolean valid) {
        this.wheels = wheels;
        this.valid = valid;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.valid);
        buffer.writeVarInt(this.wheels.size());
        for (Vec3d wheel : this.wheels) {
            buffer.writeDouble(wheel.x);
            buffer.writeDouble(wheel.y);
            buffer.writeDouble(wheel.z);
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.valid = buffer.readBoolean();
        for (int left = buffer.readVarInt(); left > 0; left--) {
            this.wheels.add(new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        TrainRelocationClient.show(this.wheels, this.valid);
    }
}
