/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.sync;

import zone.rong.prompt.infrastructure.network.PromptNetwork;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * The client's own motion, after a contraption pushed it around.
 *
 * <p>Collision against a moving structure is resolved on both sides, and the client's answer is
 * the one that counts, because it is the one the player sees. Without this the server pulls the
 * player back off the platform it just carried them onto.
 */
public class ClientMotionPacket extends PromptPacket {

    private Vec3d motion;
    private boolean onGround;
    private float limbSwing;

    public ClientMotionPacket() {}

    public ClientMotionPacket(Vec3d motion, boolean onGround, float limbSwing) {
        this.motion = motion;
        this.onGround = onGround;
        this.limbSwing = limbSwing;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeDouble(this.motion.x);
        buffer.writeDouble(this.motion.y);
        buffer.writeDouble(this.motion.z);
        buffer.writeBoolean(this.onGround);
        buffer.writeFloat(this.limbSwing);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.motion = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        this.onGround = buffer.readBoolean();
        this.limbSwing = buffer.readFloat();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        sender.motionX = this.motion.x;
        sender.motionY = this.motion.y;
        sender.motionZ = this.motion.z;
        sender.onGround = this.onGround;
        if (this.onGround) {
            // Standing on a platform is not falling, and the server has no idea the platform is
            // there, so it would otherwise accumulate fall damage the whole ride.
            sender.fall(sender.fallDistance, 1.0F);
            sender.fallDistance = 0;
        }
        PromptNetwork.sendToClientsTracking(sender,
            new LimbSwingUpdatePacket(sender.getEntityId(), sender.getPositionVector(), this.limbSwing));
    }
}
