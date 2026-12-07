/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;

/**
 * The shaft stub out of the back and the propeller inside. The casing is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class EncasedFanRenderer extends BlockEntityRenderer<EncasedFanBlockEntity> {

    /** The propeller spins five times the network speed, floored and capped so it reads as a fan. */
    private static final float PROPELLER_FACTOR = 5.0F;
    private static final float PROPELLER_MIN = 80.0F;
    private static final float PROPELLER_MAX = 64.0F * 20.0F;

    @Override
    public void render(EncasedFanBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(DirectionalKineticBlock.FACING);
        EnumFacing.Axis axis = facing.getAxis();
        float speed = blockEntity.getSpeed();

        this.part(AllPartialModels.SHAFT_HALF, facing, axis,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed),
            pose, buffer, packedLight, packedOverlay);

        this.part(AllPartialModels.ENCASED_FAN_INNER, facing, axis,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, propellerSpeed(speed)),
            pose, buffer, packedLight, packedOverlay);
    }

    private static float propellerSpeed(float speed) {
        float scaled = speed * PROPELLER_FACTOR;
        if (scaled > 0) {
            return MathHelper.clamp(scaled, PROPELLER_MIN, PROPELLER_MAX);
        }
        if (scaled < 0) {
            return MathHelper.clamp(scaled, -PROPELLER_MAX, -PROPELLER_MIN);
        }
        return 0;
    }

    /**
     * Both models are authored pointing south and sit behind the fan, so they are aimed at the
     * back of the block and then turned about the rotation axis.
     */
    private void part(PartialModel model, EnumFacing facing, EnumFacing.Axis axis, float angle,
                      PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(axis, angle));
        pose.mulPose(DeployerRenderer.aim(facing.getOpposite()));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(model.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}
