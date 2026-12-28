/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.bearing.BearingBlock;
import zone.rong.prompt.content.contraptions.bearing.IBearingBlockEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The bearing's top plate, turned to wherever the structure is, and the shaft half behind it.
 *
 * <p>The plate follows the structure rather than the network, so a stalled bearing's face stops
 * with it. The shaft keeps turning at the network's own speed, which is what a stall looks like.
 */
@SideOnly(Side.CLIENT)
public final class BearingRenderer<T extends KineticBlockEntity & IBearingBlockEntity>
    extends BlockEntityRenderer<T> {

    @Override
    public void render(T blockEntity, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(BearingBlock.FACING);

        float speed = blockEntity.getSpeed();
        if (speed != 0) {
            emitOriented(AllPartialModels.SHAFT_HALF.get(), facing.getOpposite(),
                KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed), facing.getAxis(),
                pose, buffer, packedLight, packedOverlay);
        }

        // One tick behind, because the angle this plate shows is the one the structure was handed
        // last tick.
        float angle = blockEntity.getInterpolatedAngle(partialTick - 1);
        emitOriented(blockEntity.isWoodenTop() ? AllPartialModels.BEARING_TOP_WOODEN.get()
            : AllPartialModels.BEARING_TOP.get(), facing, angle, facing.getAxis(), pose, buffer,
            packedLight, packedOverlay);
    }

    /** A carried bearing's top stays put in the world while the structure turns under it. */
    public static void renderInContraption(MovementContext context, PoseStack pose, MultiBufferSource buffer,
                                           float partialTick, int packedLight) {
        EnumFacing facing = context.state.getValue(BearingBlock.FACING);
        float angle = 0;
        if (context.contraption.canBeStabilized(facing, context.localPos)) {
            if (context.contraption.entity instanceof ControlledContraptionEntity controlled) {
                angle = -controlled.getAngle(partialTick);
            } else if (context.contraption.entity instanceof OrientedContraptionEntity oriented) {
                if (facing.getAxis().isVertical()) {
                    angle = -oriented.getViewYaw(partialTick);
                } else if (oriented.isInitialOrientationPresent()
                    && oriented.getInitialOrientation().getAxis() == facing.getAxis()) {
                    angle = -oriented.getViewPitch(partialTick);
                }
            }
        }
        emitOriented(AllPartialModels.BEARING_TOP.get(), facing, angle, facing.getAxis(), pose, buffer,
            packedLight, 0);
    }

    private static void emitOriented(IBakedModel model, EnumFacing facing, float angle,
                              EnumFacing.Axis spinAxis,
                              PoseStack pose, MultiBufferSource buffer, int packedLight,
                              int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(spinAxis, angle));
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateX(AngleHelper.rad(AngleHelper.verticalAngle(facing) + 90.0F)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(model, pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
            packedLight, packedOverlay);
        pose.popPose();
    }
}
