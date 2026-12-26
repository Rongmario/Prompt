/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Picks the point on a curve the player is looking at, for the station or signal in hand. */
public class CurvedTrackSelectionPacket extends PromptPacket {

    private BlockPos pos;
    private BlockPos target;
    private int segment;
    private boolean front;

    public CurvedTrackSelectionPacket() {}

    public CurvedTrackSelectionPacket(BlockPos pos, BlockPos target, int segment, boolean front) {
        this.pos = pos;
        this.target = target;
        this.segment = segment;
        this.front = front;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeBlockPos(this.target);
        buffer.writeVarInt(this.segment);
        buffer.writeBoolean(this.front);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.target = buffer.readBlockPos();
        this.segment = buffer.readVarInt();
        this.front = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !sender.world.isBlockLoaded(this.pos)
            || !(sender.world.getTileEntity(this.pos) instanceof TrackBlockEntity track)) {
            return;
        }
        BezierConnection curve = track.getConnections().get(this.target);
        ItemStack stack = sender.getHeldItem(EnumHand.MAIN_HAND);
        if (curve == null || this.segment < 0 || this.segment > curve.getSegmentCount()
            || !(stack.getItem() instanceof TrackTargetingBlockItem item)) {
            return;
        }
        Vec3d at = curve.getPosition(curve.getSegmentT(this.segment));
        double reach = sender.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 3;
        if (sender.getPositionEyes(1).squareDistanceTo(at) > reach * reach) {
            return;
        }
        item.select(sender.world, sender, stack, this.pos, this.front,
            new BezierTrackPointLocation(this.target, this.segment));
    }
}
