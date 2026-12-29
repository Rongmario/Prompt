/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.client.WorldshaperRenderHandler;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A zapper fired, so its beam is to be drawn. */
public class ZapperBeamPacket extends PromptPacket {

    private int shooter;
    private Vec3d start;
    private Vec3d end;

    public ZapperBeamPacket() {}

    public ZapperBeamPacket(int shooter, Vec3d start, Vec3d end) {
        this.shooter = shooter;
        this.start = start;
        this.end = end;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.shooter);
        buffer.writeDouble(this.start.x).writeDouble(this.start.y).writeDouble(this.start.z);
        buffer.writeDouble(this.end.x).writeDouble(this.end.y).writeDouble(this.end.z);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.shooter = buffer.readVarInt();
        this.start = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        this.end = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        WorldshaperRenderHandler.fire(this.shooter, this.start, this.end);
    }
}
