/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * Turns the structure about the one axis its controller drives.
 */
@SideOnly(Side.CLIENT)
public final class ControlledContraptionEntityRenderer
    extends ContraptionEntityRenderer<ControlledContraptionEntity> {

    @Override
    protected void applyLocalTransforms(ControlledContraptionEntity entity, PoseStack pose,
                                        float partialTick) {
        EnumFacing.Axis axis = entity.getRotationAxis();
        if (axis == null) {
            return;
        }
        float radians = AngleHelper.rad(entity.getAngle(partialTick));

        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(switch (axis) {
            case X -> new Quaternionf().rotateX(radians);
            case Y -> new Quaternionf().rotateY(radians);
            case Z -> new Quaternionf().rotateZ(radians);
        });
        pose.translate(-0.5F, -0.5F, -0.5F);
    }
}
