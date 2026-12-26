/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.client.ContraptionRiderSync;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** How fast a rider walks across a structure, which their movement through the world does not show. */
public class LimbSwingUpdatePacket extends PromptPacket {

    private int entityId;
    private Vec3d position;
    private float limbSwing;

    public LimbSwingUpdatePacket() {}

    public LimbSwingUpdatePacket(int entityId, Vec3d position, float limbSwing) {
        this.entityId = entityId;
        this.position = position;
        this.limbSwing = limbSwing;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.entityId);
        buffer.writeDouble(this.position.x);
        buffer.writeDouble(this.position.y);
        buffer.writeDouble(this.position.z);
        buffer.writeFloat(this.limbSwing);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.entityId = buffer.readVarInt();
        this.position = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        this.limbSwing = buffer.readFloat();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ContraptionRiderSync.limbSwing(this.entityId, this.position, this.limbSwing);
    }
}
