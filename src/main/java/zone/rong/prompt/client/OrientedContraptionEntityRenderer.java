/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * Turns the structure about two axes, and follows whatever is carrying it.
 *
 * <p>A minecart is not drawn at the position it reports: vanilla interpolates it along the rail,
 * including over a slope. The structure has to make the same correction or it floats off the cart.
 */
@SideOnly(Side.CLIENT)
public final class OrientedContraptionEntityRenderer
    extends ContraptionEntityRenderer<OrientedContraptionEntity> {

    @Override
    protected void applyLocalTransforms(OrientedContraptionEntity entity, PoseStack pose,
                                        float partialTick) {
        pose.translate(-0.5F, 0.0F, -0.5F);

        Entity vehicle = entity.getRidingEntity();
        if (vehicle instanceof EntityMinecart cart) {
            this.repositionOnCart(pose, partialTick, cart);
        } else if (vehicle instanceof AbstractContraptionEntity parent) {
            if (parent.getRidingEntity() instanceof EntityMinecart cart) {
                this.repositionOnCart(pose, partialTick, cart);
            } else {
                this.repositionOnContraption(entity, pose, partialTick, parent);
            }
        }

        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(entity.getViewYaw(partialTick)))
            .rotateZ(AngleHelper.rad(entity.getViewPitch(partialTick)))
            .rotateY(AngleHelper.rad(entity.getInitialYaw())));
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    private void repositionOnContraption(OrientedContraptionEntity entity, PoseStack pose,
                                         float partialTick, AbstractContraptionEntity parent) {
        Vec3d position = parent.getPassengerPosition(entity, partialTick);
        if (position == null) {
            return;
        }
        pose.translate((float) (position.x - lerp(partialTick, entity.prevPosX, entity.posX)),
            (float) (position.y - lerp(partialTick, entity.prevPosY, entity.posY)),
            (float) (position.z - lerp(partialTick, entity.prevPosZ, entity.posZ)));
    }

    private void repositionOnCart(PoseStack pose, float partialTick, EntityMinecart cart) {
        double cartX = lerp(partialTick, cart.prevPosX, cart.posX);
        double cartY = lerp(partialTick, cart.prevPosY, cart.posY);
        double cartZ = lerp(partialTick, cart.prevPosZ, cart.posZ);

        Vec3d onRail = cart.getPos(cartX, cartY, cartZ);
        if (onRail == null) {
            return;
        }

        // The height is taken either side of the cart and averaged, which is how vanilla levels a
        // cart on a slope.
        Vec3d front = cart.getPosOffset(cartX, cartY, cartZ, 0.3D);
        Vec3d back = cart.getPosOffset(cartX, cartY, cartZ, -0.3D);
        double height = ((front == null ? onRail : front).y + (back == null ? onRail : back).y) / 2;

        pose.translate((float) (onRail.x - cartX), (float) (height - cartY),
            (float) (onRail.z - cartZ));
    }

    private static double lerp(float partialTick, double previous, double current) {
        return previous + (current - previous) * partialTick;
    }
}
