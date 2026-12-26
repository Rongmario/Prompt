/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Asks the server to break the curve the player is looking at. */
public class CurvedTrackDestroyPacket extends PromptPacket {

    private BlockPos pos;
    private BlockPos target;
    private int segment;

    public CurvedTrackDestroyPacket() {}

    public CurvedTrackDestroyPacket(BlockPos pos, BlockPos target, int segment) {
        this.pos = pos;
        this.target = target;
        this.segment = segment;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBlockPos(this.target);
        buffer.writeVarInt(this.segment);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.target = buffer.readBlockPos();
        this.segment = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !sender.isAllowEdit() || !sender.world.isBlockLoaded(this.pos)
            || !(sender.world.getTileEntity(this.pos) instanceof TrackBlockEntity track)) {
            return;
        }
        BezierConnection curve = track.getConnections().get(this.target);
        if (curve == null || this.segment < 0 || this.segment > curve.getSegmentCount()) {
            return;
        }
        Vec3d at = curve.getPosition(curve.getSegmentT(this.segment));
        double reach = sender.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 3;
        if (sender.getPositionEyes(1).squareDistanceTo(at) > reach * reach
            || !sender.world.isBlockModifiable(sender, new BlockPos(at))) {
            return;
        }
        track.breakCurve(this.target, !sender.capabilities.isCreativeMode);
    }
}
