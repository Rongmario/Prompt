/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelBlockEntity;

/**
 * The whole wheel, since the block has no chunk geometry at all.
 */
@SideOnly(Side.CLIENT)
public final class CrushingWheelRenderer extends BlockEntityRenderer<CrushingWheelBlockEntity> {

    @Override
    public void render(CrushingWheelBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing.Axis axis = blockEntity.getBlockState().getValue(RotatedPillarKineticBlock.AXIS);
        float speed = blockEntity.getSpeed();

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(KineticBlockEntityRenderer.spin(axis,
            speed == 0 ? 0 : KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed)));
        // The wheel is modelled standing on Y, so it is first laid onto the block's own axis.
        pose.mulPose(aim(axis));
        pose.translate(-0.5F, -0.5F, -0.5F);

        ModelBuffer.emit(AllPartialModels.CRUSHING_WHEEL.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);

        pose.popPose();
    }

    private static Quaternionf aim(EnumFacing.Axis axis) {
        float quarter = (float) Math.toRadians(90);
        return switch (axis) {
            case X -> new Quaternionf().rotateZ(quarter);
            case Y -> new Quaternionf();
            case Z -> new Quaternionf().rotateX(quarter);
        };
    }

    @Override
    public boolean shouldRenderOffScreen(CrushingWheelBlockEntity blockEntity) {
        return true;
    }
}
