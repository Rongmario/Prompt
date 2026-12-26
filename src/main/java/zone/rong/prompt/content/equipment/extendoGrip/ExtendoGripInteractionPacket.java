/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.extendoGrip;

import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A grip's wearer hit or used an entity further off than the game's own packet may say. */
public class ExtendoGripInteractionPacket extends PromptPacket {

    private int target;

    /** Null for a hit. */
    private EnumHand hand;

    private Vec3d local = Vec3d.ZERO;

    public ExtendoGripInteractionPacket() {}

    public ExtendoGripInteractionPacket(int target) {
        this.target = target;
    }

    public ExtendoGripInteractionPacket(int target, EnumHand hand, Vec3d local) {
        this.target = target;
        this.hand = hand;
        this.local = local;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.target);
        buffer.writeByte(this.hand == null ? -1 : this.hand.ordinal());
        buffer.writeDouble(this.local.x);
        buffer.writeDouble(this.local.y);
        buffer.writeDouble(this.local.z);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.target = buffer.readVarInt();
        int ordinal = buffer.readByte();
        this.hand = ordinal < 0 ? null : EnumHand.values()[ordinal & 1];
        this.local = new Vec3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        Entity entity = sender.world.getEntityByID(this.target);
        if (entity == null || entity == sender || !ExtendoGripItem.isHolding(sender)
            || !inReach(sender, entity)) {
            return;
        }
        if (this.hand != null) {
            if (entity.applyPlayerInteraction(sender, this.local, this.hand)
                != EnumActionResult.SUCCESS) {
                sender.interactOn(entity, this.hand);
            }
        } else if (!(entity instanceof EntityItem || entity instanceof EntityXPOrb
            || entity instanceof EntityArrow)) {
            sender.attackTargetEntityWithCurrentItem(entity);
        }
    }

    /** The grip's reach with a block of give, as the two sides may disagree on where things are. */
    private static boolean inReach(EntityPlayer player, Entity target) {
        Vec3d eyes = player.getPositionEyes(1.0F);
        AxisAlignedBB box = target.getEntityBoundingBox();
        Vec3d closest = new Vec3d(MathHelper.clamp(eyes.x, box.minX, box.maxX),
            MathHelper.clamp(eyes.y, box.minY, box.maxY),
            MathHelper.clamp(eyes.z, box.minZ, box.maxZ));
        double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue();
        return eyes.distanceTo(closest) <= reach + 1;
    }
}
