/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsMovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The cover and levers of train controls on a carriage. */
@SideOnly(Side.CLIENT)
public final class ControlsRenderer {

    private ControlsRenderer() {}

    public static void renderInContraption(MovementContext context, PoseStack pose,
                                           MultiBufferSource buffer, float partialTick,
                                           int packedLight) {
        if (!(context.contraption.entity instanceof CarriageContraptionEntity carriage)) {
            return;
        }
        EnumFacing facing = context.state.getValue(ControlsBlock.FACING);
        ControlsMovementBehaviour.LeverAngles angles = ControlsMovementBehaviour.angles(context);
        EntityPlayerSP player = Minecraft.getMinecraft().player;

        if (player != null && carriage.getDriver() == player
            && context.localPos.equals(carriage.getControlsSeat())) {
            // The driver looks the opposite way to the block's facing.
            double along = context.relativeMotion.dotProduct(new Vec3d(facing.getDirectionVec()));
            double speed = Math.min(context.motion.length(), 0.5D) * (along > 0 ? -1 : 1);
            angles.equip.chase(1, 0.2F, LerpedFloat.Chaser.EXP);
            angles.steering.chase(-Math.signum(player.movementInput.moveStrafe), 0.2F, LerpedFloat.Chaser.EXP);
            angles.speed.chase(speed, 0.2F, LerpedFloat.Chaser.EXP);
        } else {
            angles.equip.chase(0, 0.2F, LerpedFloat.Chaser.EXP);
            angles.steering.chase(0, 0, LerpedFloat.Chaser.EXP);
            angles.speed.chase(0, 0, LerpedFloat.Chaser.EXP);
        }

        float yRot = 180 + AngleHelper.horizontalAngle(facing);
        float equip = angles.equip.getValue(partialTick);
        float yOffset = -0.15F + equip * equip * 0.2F;

        pose.pushPose();
        turn(pose, yRot);
        emit(AllPartialModels.TRAIN_CONTROLS_COVER, pose, buffer, packedLight);
        pose.popPose();

        for (boolean first : new boolean[] { true, false }) {
            float degrees = MathHelper.clamp(first ? angles.speed.getValue(partialTick) * 70 - 25
                : angles.steering.getValue(partialTick) * 15, -45, 45);
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(yRot)));
            pose.translate(0, 4 / 16.0F, 4 / 16.0F);
            pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(degrees - 45)));
            pose.translate(0, yOffset, 0);
            pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(45)));
            pose.translate(-0.5F, -0.5F, -0.5F);
            pose.translate(first ? 0 : 6 / 16.0F, -6 / 16.0F, -3 / 16.0F);
            emit(AllPartialModels.TRAIN_CONTROLS_LEVER, pose, buffer, packedLight);
            pose.popPose();
        }
    }

    private static void turn(PoseStack pose, float yRot) {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(yRot)));
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    private static void emit(PartialModel model, PoseStack pose, MultiBufferSource buffer, int packedLight) {
        ModelBuffer.emit(model.get(), pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            packedLight, 0);
    }
}
