/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The track a player moving a train points at, either to see the train there or to set it down. */
public class TrainRelocationPacket extends PromptPacket {

    private BlockPos pos = BlockPos.ORIGIN;
    private @Nullable BezierTrackPointLocation curve;
    private boolean place;

    public TrainRelocationPacket() {}

    public TrainRelocationPacket(BlockPos pos, @Nullable BezierTrackPointLocation curve, boolean place) {
        this.pos = pos;
        this.curve = curve;
        this.place = place;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBoolean(this.place);
        buffer.writeBoolean(this.curve != null);
        if (this.curve != null) {
            buffer.writeBlockPos(this.curve.curveTarget());
            buffer.writeVarInt(this.curve.segment());
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.place = buffer.readBoolean();
        this.curve = buffer.readBoolean()
            ? new BezierTrackPointLocation(buffer.readBlockPos(), buffer.readVarInt()) : null;
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender instanceof EntityPlayerMP player && player.world.isBlockLoaded(this.pos)) {
            TrainRelocator.point(player, this.pos, this.curve, this.place);
        }
    }
}
